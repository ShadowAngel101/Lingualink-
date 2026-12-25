package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import android.util.Log
import com.example.data.LanguageCategory
import com.example.data.findLanguageOption
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private const val TAG = "NaturalVoiceSpeaker"
private const val GOOGLE_TTS_ENGINE = "com.google.android.tts"

/**
 * High-clarity speech player for LinguaLink.
 * 1) Plays crystal-clear Gemini Neural TTS PCM/WAV audio via AudioTrack when provided.
 * 2) Falls back seamlessly to the highest-quality natural/neural voice installed on Android
 *    TextToSpeech (never picking flat legacy/compact voices when better ones exist).
 * 3) Strictly refuses to invent spoken voices for ancient/dead, undeciphered, unknown, or sign languages.
 */
class NaturalVoiceSpeaker(context: Context) {

    private var tts: TextToSpeech? = null
    private var isTtsReady = false
    private var activeAudioTrack: AudioTrack? = null
    private var activePlayJob: Job? = null
    private val appContext = context.applicationContext

    private val preferredEngine: String? = runCatching {
        val temp = TextToSpeech(appContext) {}
        val hasGoogle = temp.engines.any { it.name == GOOGLE_TTS_ENGINE }
        temp.shutdown()
        if (hasGoogle) GOOGLE_TTS_ENGINE else null
    }.getOrNull()

    init {
        val listener = TextToSpeech.OnInitListener { status ->
            isTtsReady = status == TextToSpeech.SUCCESS
            if (isTtsReady) {
                tts?.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                applyBestVoice(Locale.US, preferCalmNeutral = true)
            }
        }
        tts = if (preferredEngine != null) {
            TextToSpeech(appContext, listener, preferredEngine)
        } else {
            TextToSpeech(appContext, listener)
        }
    }

    val ready: Boolean
        get() = isTtsReady

    /**
     * Checks whether this language has a real, verifiable spoken voice allowed in LinguaLink.
     */
    fun isSpokenAllowed(languageName: String): Boolean {
        val opt = findLanguageOption(languageName)
        return opt.category != LanguageCategory.ANCIENT_DEAD && opt.code != "und" && opt.code != "ase"
    }

    /**
     * Plays raw 24kHz 16-bit mono PCM (or WAV) returned by Gemini Neural TTS, stripping any WAV header.
     */
    fun playNeuralPcm(
        scope: CoroutineScope,
        audioBytes: ByteArray,
        sampleRateHz: Int = 24_000,
        onFinished: () -> Unit = {}
    ) {
        stop()
        if (audioBytes.isEmpty()) {
            onFinished()
            return
        }
        val pcmOffset = if (audioBytes.size > 44 &&
            audioBytes[0] == 'R'.code.toByte() &&
            audioBytes[1] == 'I'.code.toByte() &&
            audioBytes[2] == 'F'.code.toByte() &&
            audioBytes[3] == 'F'.code.toByte()
        ) 44 else 0

        val pcmData = if (pcmOffset > 0) audioBytes.copyOfRange(pcmOffset, audioBytes.size) else audioBytes

        activePlayJob = scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val minBuf = AudioTrack.getMinBufferSize(
                        sampleRateHz,
                        AudioFormat.CHANNEL_OUT_MONO,
                        AudioFormat.ENCODING_PCM_16BIT
                    ).coerceAtLeast(4096)

                    val track = AudioTrack.Builder()
                        .setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_ASSISTANT)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                .build()
                        )
                        .setAudioFormat(
                            AudioFormat.Builder()
                                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .setSampleRate(sampleRateHz)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                .build()
                        )
                        .setBufferSizeInBytes(minBuf.coerceAtLeast(pcmData.size.coerceAtMost(minBuf * 4)))
                        .setTransferMode(AudioTrack.MODE_STREAM)
                        .build()

                    activeAudioTrack = track
                    track.play()

                    var offset = 0
                    val chunkSize = 4096
                    while (offset < pcmData.size) {
                        val toWrite = (pcmData.size - offset).coerceAtMost(chunkSize)
                        val written = track.write(pcmData, offset, toWrite)
                        if (written <= 0) break
                        offset += written
                    }
                    track.stop()
                    track.release()
                    if (activeAudioTrack === track) {
                        activeAudioTrack = null
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Neural AudioTrack playback failed", e)
            } finally {
                onFinished()
            }
        }
    }

    /**
     * Speaks clearly using the best natural/neural on-device voice available for the language.
     * Returns false (and speaks nothing) if the language has no verified spoken voice.
     */
    fun speakDeviceNatural(
        text: String,
        languageName: String,
        preferCalmNeutral: Boolean = false,
        rate: Float = 0.91f,
        pitch: Float = if (preferCalmNeutral) 0.97f else 1.0f,
        onUnavailable: (String) -> Unit = {}
    ): Boolean {
        val cleaned = cleanForNaturalSpeech(text)
        if (cleaned.isBlank()) return false

        val option = findLanguageOption(languageName)
        if (option.category == LanguageCategory.ANCIENT_DEAD || option.code == "und" || option.code == "ase") {
            onUnavailable("No verified spoken audio is available for $languageName — we won't invent a spoken voice.")
            return false
        }

        val engine = tts ?: return false
        if (!isTtsReady) return false

        stop()
        val locale = Locale.forLanguageTag(option.localeTag)
        val matched = applyBestVoice(locale, preferCalmNeutral)
        if (!matched) {
            val res = engine.setLanguage(locale)
            if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                onUnavailable("No spoken voice is installed on this device for $languageName.")
                return false
            }
        }

        engine.setSpeechRate(rate.coerceIn(0.75f, 1.15f))
        engine.setPitch(pitch.coerceIn(0.85f, 1.12f))
        engine.speak(cleaned, TextToSpeech.QUEUE_FLUSH, null, "ll_nat_${System.currentTimeMillis()}")
        return true
    }

    /**
     * Speaks an English narration line (e.g. The Architect's greeting) in the clearest natural English voice.
     */
    fun speakEnglishNatural(text: String, preferCalmNeutral: Boolean = true) {
        val cleaned = cleanForNaturalSpeech(text)
        if (cleaned.isBlank() || !isTtsReady) return
        val engine = tts ?: return
        stop()
        val matched = applyBestVoice(Locale.US, preferCalmNeutral)
        if (!matched) {
            engine.language = Locale.US
        }
        engine.setSpeechRate(0.92f)
        engine.setPitch(if (preferCalmNeutral) 0.97f else 1.0f)
        engine.speak(cleaned, TextToSpeech.QUEUE_FLUSH, null, "ll_en_${System.currentTimeMillis()}")
    }

    private fun applyBestVoice(targetLocale: Locale, preferCalmNeutral: Boolean): Boolean {
        val engine = tts ?: return false
        val available = runCatching { engine.voices }.getOrNull().orEmpty()
        if (available.isEmpty()) return false

        val best = available
            .filter { v ->
                v.locale.language.equals(targetLocale.language, ignoreCase = true) &&
                    !v.features.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)
            }
            .maxByOrNull { scoreVoice(it, targetLocale, preferCalmNeutral) }
            ?: return false

        return runCatching {
            engine.voice = best
            true
        }.getOrDefault(false)
    }

    private fun scoreVoice(voice: Voice, targetLocale: Locale, preferCalmNeutral: Boolean): Int {
        var score = 0
        val name = voice.name.lowercase(Locale.ROOT)

        // Strongly prefer exact region match (e.g. en-US vs en-IN)
        if (voice.locale.country.equals(targetLocale.country, ignoreCase = true)) {
            score += 40
        }

        // Strongly prefer high/very high quality voices
        score += when (voice.quality) {
            Voice.QUALITY_VERY_HIGH -> 100
            Voice.QUALITY_HIGH -> 75
            Voice.QUALITY_NORMAL -> 35
            Voice.QUALITY_LOW -> 10
            else -> 0
        }

        // Prefer modern neural / studio / natural voices over robotic legacy synthesizers
        if ("neural" in name) score += 60
        if ("wavenet" in name) score += 55
        if ("studio" in name) score += 55
        if ("natural" in name) score += 50
        if ("journey" in name || "chirp" in name || "hd" in name) score += 50
        if ("local" in name) score += 10
        if ("network" in name) score += 18 // Network voices are usually higher fidelity when online

        // Penalize robotic/compact legacy voices
        if ("compact" in name || "legacy" in name || "espeak" in name || "basic" in name) score -= 70

        // Prefer calm, lower-latency voices
        if (voice.latency <= Voice.LATENCY_NORMAL) score += 15

        // Gentle tie-breaker for clear neutral voices
        if (preferCalmNeutral && ("iog" in name || "iol" in name || "sfg" in name || "tpf" in name)) {
            score += 6
        }

        return score
    }

    fun stop() {
        activePlayJob?.cancel()
        activePlayJob = null
        runCatching {
            activeAudioTrack?.pause()
            activeAudioTrack?.flush()
            activeAudioTrack?.release()
        }
        activeAudioTrack = null
        runCatching { tts?.stop() }
    }

    fun shutdown() {
        stop()
        runCatching { tts?.shutdown() }
        tts = null
        isTtsReady = false
    }

    companion object {
        /**
         * Strips markdown markers, links, brackets, and formatting noise so spoken replies
         * sound like natural human speech instead of reading punctuation aloud.
         */
        fun cleanForNaturalSpeech(raw: String): String {
            return raw
                .replace(Regex("""\[\[[^\]]*]]"""), "")
                .replace(Regex("""https?://\S+"""), "")
                .replace(Regex("""[*_`#~]+"""), "")
                .replace(Regex("""(?m)^\s*[-•▪▸]\s*"""), "")
                .replace(Regex("""(?m)^\s*\d+\.\s+"""), "")
                .replace("|", ", ")
                .replace(Regex("""\s*\n+\s*"""), ". ")
                .replace(Regex("""\.\s*\."""), ".")
                .replace(Regex("""\s{2,}"""), " ")
                .trim()
        }
    }
}
