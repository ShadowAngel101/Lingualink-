package com.example.util

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.ln
import kotlin.math.sqrt

private const val TAG = "VoicePitchAnalyzer"
private const val SAMPLE_RATE = 16_000
private const val MAX_DURATION_MS = 8_000L
private const val MIN_PITCH_HZ = 70.0
private const val MAX_PITCH_HZ = 420.0
private const val FRAME_SIZE = 640 // 40ms window at 16kHz
private const val HOP_SIZE = 320   // 20ms hop
private const val MIN_VOICED_RMS = 380.0

data class VoiceRecordingAnalysis(
    val wavBytes: ByteArray,
    val durationMs: Long,
    val voicedFrames: Int,
    val avgPitchHz: Int,
    val minPitchHz: Int,
    val maxPitchHz: Int,
    val rangeSemitones: Float,
    val openingTrend: String,
    val endingTrend: String,
    val peakLocation: String,
    val normalizedContour: List<Float>,
    val summaryForCoach: String
)

/**
 * Records a short real microphone clip (<= 8s, 16kHz mono PCM) and extracts fundamental
 * frequency (F0) pitch & intonation contour using normalized autocorrelation.
 * Never fabricates pitch data — reports unvoiced/silent clips honestly.
 */
object VoicePitchAnalyzer {

    @SuppressLint("MissingPermission")
    suspend fun recordAndAnalyze(
        shouldStop: () -> Boolean,
        onLevelUpdate: (Float) -> Unit = {}
    ): Result<VoiceRecordingAnalysis> = withContext(Dispatchers.IO) {
        val minBuf = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(SAMPLE_RATE / 4)

        val recorder = try {
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf * 2
            )
        } catch (e: Exception) {
            return@withContext Result.failure(IllegalStateException("Microphone is unavailable right now."))
        }

        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            runCatching { recorder.release() }
            return@withContext Result.failure(IllegalStateException("Could not initialize the microphone."))
        }

        val rawOut = ByteArrayOutputStream()
        val readBuf = ShortArray(HOP_SIZE)
        val startMs = System.currentTimeMillis()
        val pitchSamples = ArrayList<Float>()

        try {
            recorder.startRecording()
            val window = ShortArray(FRAME_SIZE)
            var hasPrev = false

            while (isActive && !shouldStop() && (System.currentTimeMillis() - startMs) < MAX_DURATION_MS) {
                val read = recorder.read(readBuf, 0, readBuf.size)
                if (read > 0) {
                    val byteBuffer = ByteBuffer.allocate(read * 2).order(ByteOrder.LITTLE_ENDIAN)
                    var sumSq = 0.0
                    for (i in 0 until read) {
                        val s = readBuf[i]
                        byteBuffer.putShort(s)
                        sumSq += s.toDouble() * s.toDouble()
                    }
                    rawOut.write(byteBuffer.array())

                    val rms = sqrt(sumSq / read.coerceAtLeast(1))
                    onLevelUpdate((rms / 6000.0).toFloat().coerceIn(0f, 1f))

                    if (read == HOP_SIZE) {
                        if (hasPrev) {
                            System.arraycopy(window, HOP_SIZE, window, 0, HOP_SIZE)
                            System.arraycopy(readBuf, 0, window, HOP_SIZE, HOP_SIZE)
                            if (rms >= MIN_VOICED_RMS) {
                                estimatePitchHz(window)?.let { pitchSamples.add(it) }
                            }
                        } else {
                            System.arraycopy(readBuf, 0, window, HOP_SIZE, HOP_SIZE)
                            hasPrev = true
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Recording failed", e)
            return@withContext Result.failure(e)
        } finally {
            runCatching { recorder.stop() }
            runCatching { recorder.release() }
            onLevelUpdate(0f)
        }

        val durationMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
        val pcmBytes = rawOut.toByteArray()
        if (pcmBytes.size < SAMPLE_RATE / 2) {
            return@withContext Result.failure(IllegalStateException("Recording was very short. Try holding or speaking a full phrase."))
        }

        val wavBytes = wrapPcmAsWav(pcmBytes, SAMPLE_RATE, channels = 1, bitsPerSample = 16)
        Result.success(buildAnalysis(wavBytes, durationMs, pitchSamples))
    }

    /**
     * Normalized autocorrelation F0 estimator across human vocal range (70–420 Hz).
     */
    private fun estimatePitchHz(frame: ShortArray): Float? {
        val n = frame.size
        var mean = 0.0
        for (i in 0 until n) mean += frame[i]
        mean /= n

        val x = DoubleArray(n) { frame[it] - mean }
        val minLag = (SAMPLE_RATE / MAX_PITCH_HZ).toInt()
        val maxLag = (SAMPLE_RATE / MIN_PITCH_HZ).toInt().coerceAtMost(n / 2)

        var bestLag = -1
        var bestCorr = 0.0

        for (lag in minLag..maxLag) {
            var num = 0.0
            var denomA = 0.0
            var denomB = 0.0
            var i = 0
            while (i + lag < n) {
                val a = x[i]
                val b = x[i + lag]
                num += a * b
                denomA += a * a
                denomB += b * b
                i++
            }
            val denom = sqrt(denomA * denomB)
            if (denom > 1e-6) {
                val corr = num / denom
                if (corr > bestCorr) {
                    bestCorr = corr
                    bestLag = lag
                }
            }
        }

        // Require clear periodicity so unvoiced consonants/noise don't pollute the pitch curve
        if (bestLag <= 0 || bestCorr < 0.58) return null
        val hz = SAMPLE_RATE.toFloat() / bestLag.toFloat()
        return if (hz in MIN_PITCH_HZ.toFloat()..MAX_PITCH_HZ.toFloat()) hz else null
    }

    private fun buildAnalysis(
        wavBytes: ByteArray,
        durationMs: Long,
        rawPitches: List<Float>
    ): VoiceRecordingAnalysis {
        if (rawPitches.size < 3) {
            return VoiceRecordingAnalysis(
                wavBytes = wavBytes,
                durationMs = durationMs,
                voicedFrames = rawPitches.size,
                avgPitchHz = 0,
                minPitchHz = 0,
                maxPitchHz = 0,
                rangeSemitones = 0f,
                openingTrend = "unclear",
                endingTrend = "unclear",
                peakLocation = "unclear",
                normalizedContour = emptyList(),
                summaryForCoach = "Clip duration ${durationMs}ms; very soft or mostly unvoiced audio (${rawPitches.size} voiced frames). Base feedback on the actual audio waveform rather than inventing pitch numbers."
            )
        }

        // Simple 3-point median smoothing to remove single-frame octave jumps
        val smoothed = rawPitches.indices.map { i ->
            val window = listOfNotNull(
                rawPitches.getOrNull(i - 1),
                rawPitches[i],
                rawPitches.getOrNull(i + 1)
            ).sorted()
            window[window.size / 2]
        }

        val minHz = smoothed.minOrNull() ?: 0f
        val maxHz = smoothed.maxOrNull() ?: 0f
        val avgHz = smoothed.average().toFloat()
        val semitones = if (minHz > 1f) (12.0 * ln((maxHz / minHz).toDouble()) / ln(2.0)).toFloat() else 0f

        val third = (smoothed.size / 3).coerceAtLeast(1)
        val firstAvg = smoothed.take(third).average()
        val midAvg = smoothed.drop(third).take(third).ifEmpty { smoothed }.average()
        val lastAvg = smoothed.takeLast(third).average()

        val openingDiff = semitoneDiff(firstAvg, midAvg)
        val endingDiff = semitoneDiff(midAvg, lastAvg)

        val openingTrend = trendLabel(openingDiff)
        val endingTrend = trendLabel(endingDiff)

        val peakIdx = smoothed.indices.maxByOrNull { smoothed[it] } ?: 0
        val peakRatio = peakIdx.toFloat() / (smoothed.size - 1).coerceAtLeast(1).toFloat()
        val peakLocation = when {
            peakRatio < 0.34f -> "near the start"
            peakRatio < 0.67f -> "in the middle"
            else -> "near the end"
        }

        // Downsample to <= 24 normalized points for compact visual pitch curve
        val buckets = 24.coerceAtMost(smoothed.size)
        val span = (maxHz - minHz).coerceAtLeast(1f)
        val contour = (0 until buckets).map { b ->
            val start = (b * smoothed.size) / buckets
            val end = (((b + 1) * smoothed.size) / buckets).coerceAtLeast(start + 1).coerceAtMost(smoothed.size)
            val valAvg = smoothed.subList(start, end).average().toFloat()
            ((valAvg - minHz) / span).coerceIn(0f, 1f)
        }

        val summary = "Duration: ${durationMs}ms | Measured F0 pitch avg ${avgHz.toInt()} Hz " +
            "(range ${minHz.toInt()}–${maxHz.toInt()} Hz, ${"%.1f".format(semitones)} semitones) | " +
            "Opening contour: $openingTrend (${"%.1f".format(openingDiff)} st) | " +
            "Ending contour: $endingTrend (${"%.1f".format(endingDiff)} st) | " +
            "Highest pitch: $peakLocation."

        return VoiceRecordingAnalysis(
            wavBytes = wavBytes,
            durationMs = durationMs,
            voicedFrames = smoothed.size,
            avgPitchHz = avgHz.toInt(),
            minPitchHz = minHz.toInt(),
            maxPitchHz = maxHz.toInt(),
            rangeSemitones = semitones,
            openingTrend = openingTrend,
            endingTrend = endingTrend,
            peakLocation = peakLocation,
            normalizedContour = contour,
            summaryForCoach = summary
        )
    }

    private fun semitoneDiff(fromHz: Double, toHz: Double): Double {
        if (fromHz <= 1.0 || toHz <= 1.0) return 0.0
        return 12.0 * ln(toHz / fromHz) / ln(2.0)
    }

    private fun trendLabel(diffSemitones: Double): String = when {
        diffSemitones >= 1.2 -> "rising"
        diffSemitones <= -1.2 -> "falling"
        else -> "steady"
    }

    private fun wrapPcmAsWav(
        pcmData: ByteArray,
        sampleRate: Int,
        channels: Int,
        bitsPerSample: Int
    ): ByteArray {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = channels * bitsPerSample / 8
        val dataSize = pcmData.size
        val totalSize = 36 + dataSize

        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        header.put("RIFF".toByteArray(Charsets.US_ASCII))
        header.putInt(totalSize)
        header.put("WAVE".toByteArray(Charsets.US_ASCII))
        header.put("fmt ".toByteArray(Charsets.US_ASCII))
        header.putInt(16) // PCM chunk size
        header.putShort(1) // PCM format
        header.putShort(channels.toShort())
        header.putInt(sampleRate)
        header.putInt(byteRate)
        header.putShort(blockAlign.toShort())
        header.putShort(bitsPerSample.toShort())
        header.put("data".toByteArray(Charsets.US_ASCII))
        header.putInt(dataSize)

        return header.array() + pcmData
    }
}
