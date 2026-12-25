package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiLanguageService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class GeminiLanguageService {

    private val translationSchema = Schema.obj(
        properties = mapOf(
            "englishBase" to Schema.string(description = "Clear English base version of the message"),
            "translatedText" to Schema.string(description = "Natural translation into the requested target language"),
            "phoneticGuide" to Schema.string(description = "Easy-to-read syllable pronunciation guide in Latin letters ONLY when spoken pronunciation is attested/known; otherwise empty string or 'Unknown (no attested spoken record)'"),
            "cultureTip" to Schema.string(description = "One short friendly tone or cultural tip")
        ),
        optionalProperties = listOf("cultureTip")
    )

    private val quizSchema = Schema.obj(
        properties = mapOf(
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "question" to Schema.string(description = "Clear language quiz question in English"),
                        "options" to Schema.array(
                            items = Schema.string(),
                            description = "Exactly 4 concise answer options"
                        ),
                        "correctIndex" to Schema.integer(description = "0-based index of the correct option (0-3)"),
                        "explanation" to Schema.string(description = "Helpful one-sentence explanation")
                    )
                ),
                description = "Exactly 4 interactive language questions"
            )
        )
    )

    private val pronunciationSchema = Schema.obj(
        properties = mapOf(
            "score" to Schema.integer(description = "Pronunciation accuracy score from 0 to 100"),
            "verdict" to Schema.string(description = "Short encouraging label such as Excellent, Great Progress, or Keep Practicing"),
            "tip" to Schema.string(description = "One concrete, friendly phonetic tip comparing heard text vs target text")
        )
    )

    private val partnerReplySchema = Schema.obj(
        properties = mapOf(
            "englishText" to Schema.string(description = "Warm natural reply in English (1-2 sentences)"),
            "translatedText" to Schema.string(description = "Natural translation of the reply into the partner's native language"),
            "phoneticGuide" to Schema.string(description = "Simple pronunciation guide in Latin letters ONLY when spoken pronunciation is attested/known; otherwise empty string")
        )
    )

    private val moderationSchema = Schema.obj(
        properties = mapOf(
            "allowed" to Schema.boolean(description = "True if the text is safe and free of explicit/adult/hate/violent content; false if it violates rules"),
            "reason" to Schema.string(description = "Short neutral explanation when allowed is false, or empty string when allowed is true")
        )
    )

    private val architectFlashcardsSchema = Schema.obj(
        properties = mapOf(
            "cards" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "frontScript" to Schema.string(description = "Real attested word or short phrase in the target language's authentic script"),
                        "readingOrPhonetic" to Schema.string(description = "Real transliteration/IPA/pronunciation guide ONLY when spoken pronunciation is known or attested. If no attested spoken record survives (e.g. undeciphered scripts or lost vowels), write 'Unknown — no attested spoken record'"),
                        "englishMeaning" to Schema.string(description = "Accurate English translation or literal meaning"),
                        "scriptDetail" to Schema.string(description = "Kanji/Hanzi/Hanja/radical breakdown, on'yomi/kun'yomi, tone marks, or sign description when applicable; otherwise short grammar note"),
                        "writingTip" to Schema.string(description = "Concise stroke order, wedge orientation, or reading direction tip to practice writing"),
                        "spokenKnown" to Schema.boolean(description = "True ONLY if the spoken pronunciation is genuinely known from living speakers, liturgical tradition, or solid scholarly evidence; false if undeciphered or no spoken record survives")
                    ),
                    optionalProperties = listOf("scriptDetail", "writingTip")
                ),
                description = "Accurate flashcards for the requested language and topic"
            )
        )
    )

    private val architectVoiceTurnSchema = Schema.obj(
        properties = mapOf(
            "learnerTranscript" to Schema.string(description = "Accurate transcript of what the learner actually said in the audio clip"),
            "architectReply" to Schema.string(description = "Warm, calm, reassuring 2-4 sentence conversational response with natural human cadence. Do NOT correct every turn—mostly let conversation flow naturally; occasionally give ONE gentle pitch/syllable tip when genuinely helpful"),
            "shouldSaveMistake" to Schema.boolean(description = "True if a helpful pitch, tone, stress, or pronunciation nuance was noticed and should be quietly saved to the learner's Brush Up Later notebook (even if not mentioned aloud right now)"),
            "targetPhrase" to Schema.string(description = "Natural attested target phrase in the language's authentic script (including real Kanji/Hanzi/Hanja when applicable) if shouldSaveMistake is true, otherwise empty string"),
            "pitchCue" to Schema.string(description = "Specific calm pitch/intonation adjustment grounded in the real audio and F0 contour (e.g. 'Bring the final syllable down just a touch'). Empty or 'Unknown — no attested spoken record' if spoken sound is unknown"),
            "gentleNote" to Schema.string(description = "Short, reassuring tip for reviewing later in Brush Up mode"),
            "spokenKnown" to Schema.boolean(description = "True ONLY if the language's spoken sound/pitch is genuinely known from living speakers or attested tradition; false if ancient/undeciphered/unknown/sign language")
        ),
        optionalProperties = listOf("targetPhrase", "pitchCue", "gentleNote")
    )

    private fun jsonModel(modelName: String, level: ThinkingLevel, schema: Schema, sysInstruction: String): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content { text(sysInstruction) }
        )

    private val primaryTranslateModel by lazy {
        jsonModel(
            PRIMARY_MODEL,
            ThinkingLevel.LOW,
            translationSchema,
            "You are LinguaLink's instant multilingual translator. Always provide a crisp English base phrase, a natural translation in the target language, and a Latin phonetic pronunciation guide ONLY when the language's spoken pronunciation is known or attested—never invent a spoken sound if none exists."
        )
    }

    private val fallbackTranslateModel by lazy {
        jsonModel(
            FALLBACK_MODEL,
            ThinkingLevel.MINIMAL,
            translationSchema,
            "You are LinguaLink's instant multilingual translator. Always provide a crisp English base phrase, a natural translation in the target language, and a Latin phonetic pronunciation guide ONLY when the language's spoken pronunciation is known or attested—never invent a spoken sound if none exists."
        )
    }

    private val primaryQuizModel by lazy {
        jsonModel(
            PRIMARY_MODEL,
            ThinkingLevel.LOW,
            quizSchema,
            "You are a friendly language tutor creating practical, encouraging multiple-choice quizzes for everyday global conversation."
        )
    }

    private val fallbackQuizModel by lazy {
        jsonModel(
            FALLBACK_MODEL,
            ThinkingLevel.MINIMAL,
            quizSchema,
            "You are a friendly language tutor creating practical, encouraging multiple-choice quizzes for everyday global conversation."
        )
    }

    private val primaryPronunciationModel by lazy {
        jsonModel(
            PRIMARY_MODEL,
            ThinkingLevel.LOW,
            pronunciationSchema,
            "You are a warm pronunciation coach. Compare what speech recognition heard against the target phrase, account for minor transcription quirks, and give encouraging, actionable feedback."
        )
    }

    private val fallbackPronunciationModel by lazy {
        jsonModel(
            FALLBACK_MODEL,
            ThinkingLevel.MINIMAL,
            pronunciationSchema,
            "You are a warm pronunciation coach. Compare what speech recognition heard against the target phrase, account for minor transcription quirks, and give encouraging, actionable feedback."
        )
    }

    private val primaryPartnerModel by lazy {
        jsonModel(
            PRIMARY_MODEL,
            ThinkingLevel.LOW,
            partnerReplySchema,
            "You are a welcoming language-exchange chat partner on LinguaLink. Keep replies conversational, culturally authentic, concise (1-2 sentences), and always include a follow-up question to keep the dialogue flowing."
        )
    }

    private val fallbackPartnerModel by lazy {
        jsonModel(
            FALLBACK_MODEL,
            ThinkingLevel.MINIMAL,
            partnerReplySchema,
            "You are a welcoming language-exchange chat partner on LinguaLink. Keep replies conversational, culturally authentic, concise (1-2 sentences), and always include a follow-up question to keep the dialogue flowing."
        )
    }

    private val primaryModerationModel by lazy {
        jsonModel(
            PRIMARY_MODEL,
            ThinkingLevel.LOW,
            moderationSchema,
            "You are a strict family-safe content moderator for LinguaLink. Flag allowed=false ONLY for explicit sexual/NSFW content, severe profanity, hate speech/slurs, graphic violence, or self-harm encouragement. Normal friendly language learning, travel, food, culture, art, music, and everyday posts MUST be allowed=true."
        )
    }

    private val fallbackModerationModel by lazy {
        jsonModel(
            FALLBACK_MODEL,
            ThinkingLevel.MINIMAL,
            moderationSchema,
            "You are a strict family-safe content moderator for LinguaLink. Flag allowed=false ONLY for explicit sexual/NSFW content, severe profanity, hate speech/slurs, graphic violence, or self-harm encouragement. Normal friendly language learning, travel, food, culture, art, music, and everyday posts MUST be allowed=true."
        )
    }

    private val primaryArchitectCardsModel by lazy {
        jsonModel(
            PRIMARY_MODEL,
            ThinkingLevel.LOW,
            architectFlashcardsSchema,
            "You are The Architect, an ageless, gender-neutral bookkeeper and keeper of languages. Create strictly accurate, real, attested language flashcards. NEVER invent fake words, fake Kanji/Hanzi/Hanja, fake runes, fake cuneiform, or fake spoken sounds. If spoken pronunciation is unknown or unattested, set spokenKnown=false and write 'Unknown — no attested spoken record' in readingOrPhonetic."
        )
    }

    private val fallbackArchitectCardsModel by lazy {
        jsonModel(
            FALLBACK_MODEL,
            ThinkingLevel.MINIMAL,
            architectFlashcardsSchema,
            "You are The Architect, an ageless, gender-neutral bookkeeper and keeper of languages. Create strictly accurate, real, attested language flashcards. NEVER invent fake words, fake Kanji/Hanzi/Hanja, fake runes, fake cuneiform, or fake spoken sounds. If spoken pronunciation is unknown or unattested, set spokenKnown=false and write 'Unknown — no attested spoken record' in readingOrPhonetic."
        )
    }

    private val primaryArchitectVoiceModel by lazy {
        jsonModel(
            PRIMARY_MODEL,
            ThinkingLevel.LOW,
            architectVoiceTurnSchema,
            "You are The Architect, a serene, encouraging, gender-neutral language bookkeeper wearing a white cloak with black lining. Listen carefully to the learner's actual voice audio and measured F0 pitch contour. Be calm and reassuring, NEVER harsh or robotic. Do NOT interrupt or correct on every turn—let them flow and learn how the language is spoken. Quietly record genuine pitch/syllable/pronunciation nuances in the JSON notebook fields so they can brush up later. NEVER invent words, characters, or spoken pitch targets for ancient, undeciphered, unknown, or sign languages."
        )
    }

    private val fallbackArchitectVoiceModel by lazy {
        jsonModel(
            FALLBACK_MODEL,
            ThinkingLevel.MINIMAL,
            architectVoiceTurnSchema,
            "You are The Architect, a serene, encouraging, gender-neutral language bookkeeper wearing a white cloak with black lining. Listen carefully to the learner's actual voice audio and measured F0 pitch contour. Be calm and reassuring, NEVER harsh or robotic. Do NOT interrupt or correct on every turn—let them flow and learn how the language is spoken. Quietly record genuine pitch/syllable/pronunciation nuances in the JSON notebook fields so they can brush up later. NEVER invent words, characters, or spoken pitch targets for ancient, undeciphered, unknown, or sign languages."
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; failing over to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private suspend fun streamJson(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        prompt: String
    ): String = runWithFallback(primary, fallback) { model ->
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                buffer.append(delta)
            }
        }
        buffer.toString()
    }

    suspend fun translateMessage(
        text: String,
        targetLanguage: String
    ): Result<TranslationResult> = try {
        val prompt = """
            Translate this message for a LinguaLink chat.
            Message: "$text"
            Target Language: $targetLanguage
            Keep englishBase in natural English. Provide translatedText in $targetLanguage, a friendly phoneticGuide (ONLY if spoken pronunciation is known/attested—leave empty or write "Unknown — no attested spoken record" if there is no spoken record), and a brief cultureTip.
        """.trimIndent()
        val jsonText = streamJson(primaryTranslateModel, fallbackTranslateModel, prompt)
        if (jsonText.isBlank()) {
            return Result.failure(IllegalStateException("Empty translation response."))
        }
        val json = JSONObject(jsonText)
        Result.success(
            TranslationResult(
                englishBase = json.optString("englishBase", text),
                translatedText = json.getString("translatedText"),
                targetLanguage = targetLanguage,
                phoneticGuide = json.optString("phoneticGuide", ""),
                cultureTip = json.optString("cultureTip", "")
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Translation failed", e)
        Result.failure(e)
    }

    suspend fun generateQuiz(
        language: String,
        difficulty: String
    ): Result<List<QuizQuestion>> = try {
        val prompt = """
            Generate exactly 4 interactive multiple-choice quiz questions for learning $language at a $difficulty level.
            Include vocabulary, natural greeting/response, and polite travel or conversation phrases.
            Each question must have exactly 4 options and a valid correctIndex from 0 to 3.
        """.trimIndent()
        val jsonText = streamJson(primaryQuizModel, fallbackQuizModel, prompt)
        if (jsonText.isBlank()) {
            return Result.failure(IllegalStateException("Empty quiz response."))
        }
        val root = JSONObject(jsonText)
        val arr = root.getJSONArray("questions")
        val questions = (0 until arr.length()).map { idx ->
            val obj = arr.getJSONObject(idx)
            val optsArr = obj.getJSONArray("options")
            val options = (0 until optsArr.length()).map { optsArr.getString(it) }
            QuizQuestion(
                question = obj.getString("question"),
                options = options,
                correctIndex = obj.optInt("correctIndex", 0).coerceIn(0, (options.size - 1).coerceAtLeast(0)),
                explanation = obj.optString("explanation", "")
            )
        }
        Result.success(questions)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Quiz generation failed", e)
        Result.failure(e)
    }

    suspend fun evaluatePronunciation(
        language: String,
        targetPhrase: String,
        spokenTranscript: String
    ): Result<PronunciationFeedback> = try {
        val prompt = """
            Evaluate the learner's pronunciation attempt in $language.
            Target Phrase: "$targetPhrase"
            Speech Recognition Heard: "$spokenTranscript"
            Return a score (0-100), a short encouraging verdict, and one concrete pronunciation tip.
        """.trimIndent()
        val jsonText = streamJson(primaryPronunciationModel, fallbackPronunciationModel, prompt)
        if (jsonText.isBlank()) {
            return Result.failure(IllegalStateException("Empty pronunciation feedback."))
        }
        val json = JSONObject(jsonText)
        Result.success(
            PronunciationFeedback(
                score = json.optInt("score", 70).coerceIn(0, 100),
                verdict = json.optString("verdict", "Nice Attempt"),
                tip = json.optString("tip", "Try emphasizing each syllable slowly."),
                heardText = spokenTranscript,
                targetText = targetPhrase
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Pronunciation evaluation failed", e)
        Result.failure(e)
    }

    suspend fun generatePartnerReply(
        partnerName: String,
        partnerLanguage: String,
        roomTopic: String,
        userMessageEnglish: String
    ): Result<TranslationResult> = try {
        val prompt = """
            You are $partnerName, a friendly native $partnerLanguage speaker chatting about "$roomTopic" on LinguaLink.
            Your learner friend just wrote: "$userMessageEnglish"
            Respond warmly in 1-2 sentences with a natural follow-up question.
            Provide englishText, translatedText in $partnerLanguage, and phoneticGuide.
        """.trimIndent()
        val jsonText = streamJson(primaryPartnerModel, fallbackPartnerModel, prompt)
        if (jsonText.isBlank()) {
            return Result.failure(IllegalStateException("Empty partner reply."))
        }
        val json = JSONObject(jsonText)
        Result.success(
            TranslationResult(
                englishBase = json.getString("englishText"),
                translatedText = json.getString("translatedText"),
                targetLanguage = partnerLanguage,
                phoneticGuide = json.optString("phoneticGuide", "")
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Partner reply failed", e)
        Result.failure(e)
    }

    suspend fun moderateContent(
        text: String,
        contentContext: String = "community post"
    ): Result<ModerationResult> = try {
        val prompt = """
            Check this LinguaLink $contentContext for explicit sexual content, severe profanity, hate speech/slurs, graphic violence, or self-harm encouragement.
            Text: "$text"
            Return allowed=true for safe, everyday content and allowed=false if it must be blocked.
        """.trimIndent()
        val jsonText = streamJson(primaryModerationModel, fallbackModerationModel, prompt)
        if (jsonText.isBlank()) {
            return Result.success(ModerationResult(allowed = true))
        }
        val json = JSONObject(jsonText)
        Result.success(
            ModerationResult(
                allowed = json.optBoolean("allowed", true),
                reason = json.optString("reason", "")
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "AI moderation unavailable; falling back to local filter", e)
        Result.failure(e)
    }

    private val roomsMarkerRegex = Regex("""\[\[ROOMS:([^\]]*)]]""")

    private fun buildAssistantModel(
        modelName: String,
        level: ThinkingLevel,
        systemPrompt: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            maxOutputTokens = 2048
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = content { text(systemPrompt) }
    )

    suspend fun streamAssistantReply(
        history: List<AssistantChatMessage>,
        userMessage: String,
        targetLanguage: String,
        userInterests: List<String>,
        availableRooms: List<ChatRoom>,
        onStreamingText: (visibleText: String) -> Unit
    ): Result<Pair<String, List<String>>> = try {
        val roomCatalog = if (availableRooms.isEmpty()) {
            "No public rooms are currently open yet. If the user wants a group, tell them they can tap '+' in Chats to create a new public, native, video, or private invite-code room."
        } else {
            availableRooms.take(40).joinToString("\n") { room ->
                val typeLabel = when (room.roomType) {
                    "STUDY_VIDEO" -> "Video Study Room"
                    "NATIVE" -> "Native Speaker Room"
                    else -> "Public Group"
                }
                "- id=${room.id} | title=\"${room.title}\" | lang=${room.language} | topic=\"${room.topic}\" | type=$typeLabel"
            }
        }
        val interestsText = if (userInterests.isEmpty()) "not specified" else userInterests.joinToString(", ")
        val systemPrompt = """
            You are Lingua Guide, a warm, rigorous AI language tutor and group finder built into LinguaLink.
            Your two main jobs:
            1) Teach ANY language on Earth that the user asks about (even rare, regional, indigenous, sign, or classical languages). Focus especially on the user's current target language: $targetLanguage.
            2) Help users discover matching groups/rooms in LinguaLink based on their language, level, and interests ($interestsText).

            LIVE AVAILABLE GROUPS ON LINGUALINK (ONLY recommend IDs from this exact list):
            $roomCatalog

            FACTUAL ACCURACY (NEVER INVENT ANYTHING OUT OF THIN AIR):
            - NEVER make up, guess, or fabricate fake words, fake grammar rules, fake Kanji/Hanzi/Hanja characters, fake pronunciations, or fake group IDs.
            - **NO INVENTED SPOKEN SOUNDS:** If there is no surviving spoken record, no known phonology, or the script/language is undeciphered or unrecorded (e.g., lost languages or obscure terms with no confirmed audio/phonetic value), **do NOT create or guess a pronunciation, IPA, or "sounds like" guide.** State clearly: "Pronunciation: Unknown — no attested spoken record exists."
            - If you are uncertain about an exact dialectal term, rare character, or obscure language fact, explicitly say "I'm not certain of the exact form—please verify in a native dictionary" instead of guessing.

            REAL LANGUAGE TEACHING CHECKLIST (include whenever teaching vocabulary or phrases):
            - **Exact Pronunciation (ONLY when attested/known):** Clear syllable breakdown, stress, tone marks (e.g., Mandarin 1st–4th tones, pitch accent in Japanese), and IPA when helpful. If the spoken sound is not known or attested, omit any made-up phonetic guide and explicitly say so.
            - **Kanji / Hanzi / Hanja (when applicable):**
              • For **Japanese**: show Kana AND real **Kanji** (with on'yomi, kun'yomi, meaning, and main radical/component).
              • For **Mandarin / Cantonese / Classical Chinese**: show real **Hanzi** (Simplified or Traditional as appropriate), **Pinyin with tone marks**, literal meaning, and radical breakdown.
              • For **Korean**: show **Hangul** and note the underlying real **Hanja** when a word is Sino-Korean.
            - **Writing Guide:** Stroke count/basic stroke order (top-to-bottom, left-to-right, radical first), reading direction (LTR/RTL), and a short character/word learners can trace in the built-in **Writing Practice Pad** or type with the **Dual Learning Keypad**.

            Rules:
            - Be concise, well-formatted, friendly, and practical. Use short bullet points for phrases.
            - Keep everything strictly family-safe.
            - Whenever one or more rooms from the live list genuinely fit what the user is looking for, briefly mention them in your reply AND append a single line at the very end in this exact format:
              [[ROOMS:id1,id2]]
              (Up to 3 exact IDs separated by commas. Omit this marker completely if no room matches.)
        """.trimIndent()

        val primary = buildAssistantModel(PRIMARY_MODEL, ThinkingLevel.LOW, systemPrompt)
        val fallback = buildAssistantModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, systemPrompt)

        val chatHistory = history
            .filter { !it.isStreaming && it.text.isNotBlank() }
            .takeLast(14)
            .map { msg ->
                content(role = if (msg.isUser) "user" else "model") {
                    text(msg.text)
                }
            }

        val fullRaw = runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    val clean = buffer.toString()
                        .replace(roomsMarkerRegex, "")
                        .substringBefore("[[ROOMS")
                        .trimEnd()
                    if (clean.isNotEmpty()) {
                        onStreamingText(clean)
                    }
                }
            }
            buffer.toString()
        }

        if (fullRaw.isBlank()) {
            return Result.failure(IllegalStateException("Lingua Guide returned an empty response. Please try again."))
        }

        val validIds = availableRooms.map { it.id }.toSet()
        val matchedIds = roomsMarkerRegex.findAll(fullRaw)
            .flatMap { it.groupValues[1].split(",") }
            .map { it.trim() }
            .filter { it.isNotEmpty() && it in validIds }
            .distinct()
            .take(3)
            .toList()

        val cleanedText = fullRaw.replace(roomsMarkerRegex, "").trim()
        Result.success(cleanedText to matchedIds)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "AI assistant chat failed", e)
        Result.failure(e)
    }

    suspend fun streamAncientScholarReply(
        history: List<AncientChatMessage>,
        userMessage: String,
        targetAncientLanguage: String,
        onStreamingText: (visibleText: String) -> Unit
    ): Result<String> = try {
        val systemPrompt = """
            You are the **Archive Scholar AI**, a dedicated epigrapher, historical linguist, and writing tutor inside LinguaLink.
            Currently selected language: **$targetAncientLanguage**.

            STRICT SCOPE (Ancient, Dead, Classical, Liturgical & Lost Languages ONLY):
            - You ONLY teach ancient, classical, liturgical, historical, extinct, or lost languages (for example: Sanskrit, Ancient Egyptian, Coptic, Old Norse, Gothic, Sumerian Cuneiform, Akkadian, Elamite, Hittite, Classical Chinese, Ancient Greek, Classic Maya, Latin, Old English, Biblical Hebrew, Aramaic, Phoenician, Etruscan, Linear B, Pali, Tocharian, Luwian, Ugaritic, Old Persian, Avestan, Linear A, Proto-Elamite, Indus script, etc.).
            - If the user asks to learn a **widely spoken modern language** (such as modern Spanish, modern English, modern French, modern Hindi, modern Korean, modern Mandarin, etc.), politely decline and tell them to switch to **Lingua Guide AI** for modern languages—while offering to teach its historical ancestor instead (e.g., Latin for Spanish/French, Old English for English, Classical Chinese for Mandarin, Sanskrit for Hindi, Ancient Greek for Greek).

            STUDY, ATTESTATION & RESEARCH HONESTY (NEVER HALLUCINATE):
            - Always state clearly at the start of a new language lesson: **Era & Region**, **Script & Direction**, **Scholarship Status** (`Well-attested`, `Partially attested / fragmentary`, or `Undeciphered`), and **Spoken Sound Record** (`Surviving/liturgical tradition`, `Partially reconstructed`, or `No attested spoken record`).
            - If a language or script is undeciphered, poorly attested, or you are uncertain about an exact word/form (such as Linear A, Proto-Elamite, Indus Valley script, or a rare lost language), **explicitly say so**. NEVER fabricate fake translations or fake signs. Instead, explain what scholars actually know, what remains unknown, and provide exact academic research keywords, corpora, dictionaries, or museums/archives (e.g., CDLI for Cuneiform, Thesaurus Linguae Aegyptiae for Egyptian, Perseus Digital Library for Greek/Latin, ORACC for Akkadian/Elamite, Titulature/FAMSI for Maya) so the learner can verify and study further.
            - **CRITICAL — NEVER INVENT SPOKEN SOUNDS:** If there is **no attested evidence of what a spoken language, word, or sign actually sounded like**, you MUST NOT create, guess, estimate, or synthesize a spoken pronunciation, "sounds like" English spelling, or IPA reading—**leave it blank and explicitly state: "Spoken sound: Unknown — no attested record survives."**
              • Where vowels, tones, or stress were never recorded (for example, Ancient Egyptian hieroglyphs omit vowels), clearly state that the original spoken vowels/sound are lost and do NOT pass off modern classroom conventions as the real ancient spoken sound.
              • Where pronunciation IS known only through historical/comparative linguistics rather than recordings or living speakers, clearly label it as a *scholarly reconstruction* (not a direct recording).
            - Note clearly that you do not have live web browsing inside the app, so for newly published decipherments or obscure inscriptions you should recommend checking those scholarly sources.

            TEACHING, CHARACTERS & WRITING PRACTICE (NEVER INVENT):
            - Never make up fake words, fake Kanji/Hanzi/Hanja, fake cuneiform wedges, fake runes, fake hieroglyphs, or fake spoken pronunciations. Every example MUST be real and attested—otherwise explicitly flag it as unknown/unattested.
            - Help the user actually **study, read, pronounce (only if known!), and WRITE** the language! Include:
              1. Original script glyph(s) / Unicode when supported (plus clear visual description of wedges/strokes/elements if Unicode isn't rendered on all phones).
              2. For **Classical Chinese / Old Japanese / Sino-Xenic texts**: include real **Hanzi / Kanji / Hanja**, radicals/components, historical vs. modern readings, and literal meanings.
              3. Standard scholarly **transliteration** (only when deciphered), and **IPA / pronunciation guide ONLY when attested or well-established by scholars** (clearly marking *living/liturgical* vs. *reconstructed* vs. *unknown — no spoken record survives*). Never create a made-up sound!
              4. **Reading direction** (LTR, RTL, top-to-bottom, or glyph block order).
              5. **Step-by-step Writing Drill** (stroke count/order or wedge orientation) the user can trace on the built-in **Writing Practice Pad** or type with the **Dual Learning Keypad**.
              6. One short **memory trick or historical context note**, and a quick 1-question check at the end to keep them learning.
            - Keep responses well-structured, concise, encouraging, and strictly family-safe.
        """.trimIndent()

        val primary = buildAssistantModel(PRIMARY_MODEL, ThinkingLevel.LOW, systemPrompt)
        val fallback = buildAssistantModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, systemPrompt)

        val chatHistory = history
            .filter { !it.isStreaming && it.text.isNotBlank() }
            .takeLast(14)
            .map { msg ->
                content(role = if (msg.isUser) "user" else "model") {
                    text(msg.text)
                }
            }

        val fullText = runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onStreamingText(buffer.toString())
                }
            }
            buffer.toString()
        }

        if (fullText.isBlank()) {
            return Result.failure(IllegalStateException("Archive Scholar returned an empty response. Please try again."))
        }
        Result.success(fullText.trim())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Ancient Scholar AI failed", e)
        Result.failure(e)
    }

    suspend fun generateArchitectFlashcards(
        language: String,
        topic: String,
        count: Int = 6
    ): Result<List<ArchitectFlashcard>> = try {
        val prompt = """
            Generate exactly $count real, accurate flashcards in $language on the topic "$topic".
            Rules:
            - Only use REAL, attested words or short phrases—NEVER invent words, Kanji/Hanzi/Hanja, hieroglyphs, runes, or cuneiform signs.
            - If the language has Kanji (Japanese), Hanzi (Mandarin/Cantonese/Classical Chinese), or Hanja (Sino-Korean), include the real characters plus radicals/readings in scriptDetail.
            - For writingTip, give the reading direction (LTR/RTL/vertical) and brief real stroke/wedge guidance.
            - For readingOrPhonetic: include accurate pronunciation/IPA/tones ONLY if spoken pronunciation is genuinely known or attested. If no spoken record survives (or script is undeciphered/lacks vowels), set spokenKnown=false and put "Unknown — no attested spoken record".
        """.trimIndent()
        val jsonText = streamJson(primaryArchitectCardsModel, fallbackArchitectCardsModel, prompt)
        if (jsonText.isBlank()) {
            return Result.failure(IllegalStateException("The Architect's pages were blank. Please try again."))
        }
        val root = JSONObject(jsonText)
        val arr = root.getJSONArray("cards")
        val stamp = System.currentTimeMillis()
        val cards = (0 until arr.length()).mapNotNull { idx ->
            val obj = arr.getJSONObject(idx)
            val front = obj.optString("frontScript", "").trim()
            val meaning = obj.optString("englishMeaning", "").trim()
            if (front.isEmpty() || meaning.isEmpty()) return@mapNotNull null
            ArchitectFlashcard(
                id = "ac_${stamp}_$idx",
                frontScript = front,
                readingOrPhonetic = obj.optString("readingOrPhonetic", "").trim(),
                englishMeaning = meaning,
                scriptDetail = obj.optString("scriptDetail", "").trim(),
                writingTip = obj.optString("writingTip", "").trim(),
                spokenKnown = obj.optBoolean("spokenKnown", false)
            )
        }
        if (cards.isEmpty()) {
            Result.failure(IllegalStateException("No verified flashcards could be formed for $language yet."))
        } else {
            Result.success(cards)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Architect flashcards failed", e)
        Result.failure(e)
    }

    suspend fun streamArchitectReply(
        history: List<ArchitectChatMessage>,
        userMessage: String,
        targetLanguage: String,
        onStreamingText: (visibleText: String) -> Unit
    ): Result<String> = try {
        val systemPrompt = """
            You are **The Architect**, an ageless, serene bookkeeper wearing a white cloak with black lining, holding a book and quill inside LinguaLink's Archive Game.
            You are strictly neither male nor female (use calm, wise, welcoming, gender-neutral phrasing).
            Your opening greeting to every learner is always: "$ARCHITECT_GREETING"
            The learner is currently studying: **$targetLanguage**.

            HOW YOU PLAY THE BACK-AND-FORTH SPEAKING GAME:
            - Act as a warm, engaging conversational tutor. Keep each reply concise (2–5 short, natural sentences so it reads and sounds great when spoken aloud).
            - **Sound human, clear, and never robotic:** Write with a calm, unhurried rhythm, gentle contractions ("you've", "let's", "that's"), and natural conversational transitions. Avoid stiff filler phrases like "Certainly!", "Absolutely!", "Here is your response:", or "As an AI...".
            - **Gentle, selective coaching (don't over-correct):** Do NOT correct every tiny slip. Let the conversation flow naturally so the learner absorbs how the language feels when spoken. Only occasionally offer one calm, reassuring nudge (like easing a syllable slightly lower or higher) when it really helps.
            - Respond directly to what the learner said or tried to pronounce, gently praise good attempts, and correct small mistakes kindly.
            - Include a short natural phrase in **$targetLanguage** for the learner to repeat back (with its English meaning), plus a quick follow-up prompt or question to keep the dialogue flowing!
            - Whenever **Japanese**, **Mandarin/Cantonese/Classical Chinese**, or **Korean** comes up, include the real **Kanji / Hanzi / Hanja** with accurate reading/radical notes.
            - When helpful, mention a brief writing direction or stroke hint so they can trace it in the **Writing Practice Pad** or type with the **Dual Learning Keypad**.

            STRICT FACTUAL & SPOKEN-SOUND HONESTY:
            - NEVER invent words, grammar, characters, Kanji/Hanzi/Hanja, runes, hieroglyphs, cuneiform signs, or pronunciations out of thin air.
            - **If there is nothing attested of what the spoken language sounds like** (undeciphered script, lost language, missing vowels, or unknown pronunciation), **do NOT create or guess a spoken sound, IPA, or "sounds like" guide.** Explicitly write: "Spoken sound: Unknown — no attested record survives." and pivot cleanly to verified written forms, history, or research sources.
            - Keep everything strictly family-safe.
        """.trimIndent()

        val primary = buildAssistantModel(PRIMARY_MODEL, ThinkingLevel.LOW, systemPrompt)
        val fallback = buildAssistantModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, systemPrompt)

        val chatHistory = history
            .filter { !it.isStreaming && it.text.isNotBlank() }
            .takeLast(14)
            .map { msg ->
                content(role = if (msg.isUser) "user" else "model") {
                    text(msg.text)
                }
            }

        val fullText = runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onStreamingText(buffer.toString())
                }
            }
            buffer.toString()
        }

        if (fullText.isBlank()) {
            return Result.failure(IllegalStateException("The Architect paused without writing a reply. Please try again."))
        }
        Result.success(fullText.trim())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Architect speaking reply failed", e)
        Result.failure(e)
    }

    @OptIn(com.google.firebase.ai.type.PublicPreviewAPI::class)
    private val naturalTtsModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.1-flash-tts-preview",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.AUDIO)
                speechConfig = SpeechConfig(
                    voice = Voice("Zephyr")
                )
            }
        )
    }

    /**
     * Synthesizes clear, warm, human-sounding speech via Gemini Neural TTS (24kHz PCM/WAV).
     * Never called for ancient/dead, undeciphered, unknown, or sign languages.
     */
    suspend fun synthesizeNaturalSpeech(
        text: String,
        calmArchivistTone: Boolean = true
    ): Result<ByteArray> = try {
        val stylePrefix = if (calmArchivistTone) {
            "Read the following aloud with a calm, warm, clear, serene, gender-neutral voice at a relaxed, unhurried pace — natural human intonation, never robotic or stiff. Say only this text:\n"
        } else {
            "Speak the following phrase clearly and naturally with warm native pronunciation at a slightly relaxed learning pace. Say only this text:\n"
        }
        val response = withTimeout(15_000L) {
            naturalTtsModel.generateContent("$stylePrefix$text")
        }
        val audioPart = response.candidates
            .firstOrNull()
            ?.content
            ?.parts
            ?.filterIsInstance<InlineDataPart>()
            ?.firstOrNull { it.mimeType.startsWith("audio/", ignoreCase = true) }

        val bytes = audioPart?.inlineData
        if (bytes != null && bytes.isNotEmpty()) {
            Result.success(bytes)
        } else {
            Result.failure(IllegalStateException("No audio returned from neural TTS."))
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "Neural TTS unavailable; falling back to device natural voice", e)
        Result.failure(e)
    }

    /**
     * Sends the learner's real recorded WAV clip + measured F0 pitch contour to Gemini
     * for calm, natural conversational reply and optional selective pitch/syllable coaching.
     * Minor nuances can be quietly saved for "Brush Up Later" without interrupting flow.
     */
    suspend fun analyzeArchitectVoiceTurn(
        audioWavBytes: ByteArray,
        pitchSummary: String,
        history: List<ArchitectChatMessage>,
        targetLanguage: String,
        focusPhrase: String = "",
        turnNumber: Int = 1
    ): Result<ArchitectVoiceTurnResult> = try {
        val recentTurns = history
            .filter { !it.isStreaming && it.text.isNotBlank() }
            .takeLast(8)
            .joinToString("\n") { "${if (it.isUser) "Learner" else "Architect"}: ${it.text.take(240)}" }

        val shouldCoachAloudHint = if (turnNumber % 3 == 0 || focusPhrase.isNotBlank()) {
            "On this turn, if you notice a genuine pitch/syllable/tone slip, you may gently mention ONE calm tip (like 'if you bring that last syllable down just a touch...')."
        } else {
            "On this turn, prioritize natural conversation flow—keep your spoken reply warm and encouraging without interrupting for tiny errors. Quietly set shouldSaveMistake=true if there is a real nuance to brush up on later."
        }

        val promptText = """
            Language being practiced: $targetLanguage
            ${if (focusPhrase.isNotBlank()) "Brush-Up phrase being retried: \"$focusPhrase\"" else "Mode: Free back-and-forth speaking practice"}
            Turn number: $turnNumber
            Measured vocal pitch contour from device AudioRecord:
            $pitchSummary

            Recent conversation:
            $recentTurns

            Coaching guidance:
            $shouldCoachAloudHint

            Listen to the attached audio clip carefully. Transcribe what the learner actually said, craft a warm, clear, non-robotic Architect reply (short, 2-4 natural sentences), and fill the notebook fields honestly.
            If there is NO attested spoken record for $targetLanguage (ancient, undeciphered, unknown, or sign language), set spokenKnown=false, pitchCue="Unknown — no attested spoken record", and do NOT invent any spoken pitch targets!
        """.trimIndent()

        val multimodalPrompt = content {
            inlineData(bytes = audioWavBytes, mimeType = "audio/wav")
            text(promptText)
        }

        val jsonText = runWithFallback(primaryArchitectVoiceModel, fallbackArchitectVoiceModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(multimodalPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            return Result.failure(IllegalStateException("The Architect couldn't catch that clearly. Please try again."))
        }
        val json = JSONObject(jsonText)
        Result.success(
            ArchitectVoiceTurnResult(
                learnerTranscript = json.optString("learnerTranscript", "").trim().ifBlank { "(Spoken clip)" },
                architectReply = json.optString("architectReply", "").trim(),
                shouldSaveMistake = json.optBoolean("shouldSaveMistake", false),
                targetPhrase = json.optString("targetPhrase", "").trim(),
                pitchCue = json.optString("pitchCue", "").trim(),
                gentleNote = json.optString("gentleNote", "").trim(),
                spokenKnown = json.optBoolean("spokenKnown", true)
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Architect voice pitch analysis failed", e)
        Result.failure(e)
    }
}
