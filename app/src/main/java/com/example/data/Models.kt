package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Idle : UiState<Nothing>
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class LanguageCategory(val label: String, val description: String) {
    COMMON("Common", "Widely spoken modern languages"),
    LESS_SPOKEN("Less Spoken", "Regional, heritage & endangered languages"),
    ANCIENT_DEAD("Ancient / Dead", "Historical, classical & lost scripts")
}

data class LanguageOption(
    val name: String,
    val code: String,
    val localeTag: String,
    val nativeLabel: String,
    val greeting: String,
    val category: LanguageCategory = LanguageCategory.COMMON,
    val scriptName: String = "Latin"
)

val SUPPORTED_LANGUAGES = listOf(
    // COMMON LANGUAGES
    LanguageOption("English", "en", "en-US", "English", "Hello!", LanguageCategory.COMMON, "Latin"),
    LanguageOption("Spanish", "es", "es-ES", "Español", "¡Hola!", LanguageCategory.COMMON, "Latin"),
    LanguageOption("Mandarin", "zh", "zh-CN", "中文", "你好！", LanguageCategory.COMMON, "Simplified Chinese (Hanzi)"),
    LanguageOption("Hindi", "hi", "hi-IN", "हिन्दी", "नमस्ते!", LanguageCategory.COMMON, "Devanagari"),
    LanguageOption("Arabic", "ar", "ar-SA", "العربية", "مرحبا!", LanguageCategory.COMMON, "Arabic (RTL)"),
    LanguageOption("Portuguese", "pt", "pt-BR", "Português", "Olá!", LanguageCategory.COMMON, "Latin"),
    LanguageOption("French", "fr", "fr-FR", "Français", "Bonjour !", LanguageCategory.COMMON, "Latin"),
    LanguageOption("Russian", "ru", "ru-RU", "Русский", "Привет!", LanguageCategory.COMMON, "Cyrillic"),
    LanguageOption("Japanese", "ja", "ja-JP", "日本語", "こんにちは！", LanguageCategory.COMMON, "Hiragana / Katakana / Kanji"),
    LanguageOption("Korean", "ko", "ko-KR", "한국어", "안녕하세요!", LanguageCategory.COMMON, "Hangul"),
    LanguageOption("German", "de", "de-DE", "Deutsch", "Hallo!", LanguageCategory.COMMON, "Latin"),
    LanguageOption("Italian", "it", "it-IT", "Italiano", "Ciao!", LanguageCategory.COMMON, "Latin"),
    LanguageOption("Cantonese", "yue", "zh-HK", "粵語", "你好！", LanguageCategory.COMMON, "Traditional Chinese"),
    LanguageOption("Turkish", "tr", "tr-TR", "Türkçe", "Merhaba!", LanguageCategory.COMMON, "Latin"),
    LanguageOption("Vietnamese", "vi", "vi-VN", "Tiếng Việt", "Xin chào!", LanguageCategory.COMMON, "Latin (Chữ Quốc ngữ)"),
    LanguageOption("Thai", "th", "th-TH", "ไทย", "สวัสดี!", LanguageCategory.COMMON, "Thai"),
    LanguageOption("Indonesian", "id", "id-ID", "Bahasa Indonesia", "Halo!", LanguageCategory.COMMON, "Latin"),
    LanguageOption("Malay", "ms", "ms-MY", "Bahasa Melayu", "Hai!", LanguageCategory.COMMON, "Latin"),
    LanguageOption("Filipino (Tagalog)", "tl", "fil-PH", "Filipino", "Kumusta!", LanguageCategory.COMMON, "Latin"),
    LanguageOption("Dutch", "nl", "nl-NL", "Nederlands", "Hallo!", LanguageCategory.COMMON, "Latin"),
    LanguageOption("Polish", "pl", "pl-PL", "Polski", "Cześć!", LanguageCategory.COMMON, "Latin"),
    LanguageOption("Ukrainian", "uk", "uk-UA", "Українська", "Привіт!", LanguageCategory.COMMON, "Cyrillic"),
    LanguageOption("Greek", "el", "el-GR", "Ελληνικά", "Γεια σου!", LanguageCategory.COMMON, "Greek"),
    LanguageOption("Hebrew", "he", "he-IL", "עברית", "שלום!", LanguageCategory.COMMON, "Hebrew (RTL)"),
    LanguageOption("Persian (Farsi)", "fa", "fa-IR", "فارسی", "سلام!", LanguageCategory.COMMON, "Persian-Arabic (RTL)"),
    LanguageOption("Urdu", "ur", "ur-PK", "اردو", "السلام علیکم!", LanguageCategory.COMMON, "Nastaliq (RTL)"),
    LanguageOption("Bengali", "bn", "bn-BD", "বাংলা", "নমস্কার!", LanguageCategory.COMMON, "Bengali"),
    LanguageOption("Tamil", "ta", "ta-IN", "தமிழ்", "வணக்கம்!", LanguageCategory.COMMON, "Tamil"),
    LanguageOption("Punjabi", "pa", "pa-IN", "ਪੰਜਾਬੀ", "ਸਤ ਸ੍ਰੀ ਅਕਾਲ!", LanguageCategory.COMMON, "Gurmukhi"),
    LanguageOption("Telugu", "te", "te-IN", "తెలుగు", "నమస్కారం!", LanguageCategory.COMMON, "Telugu"),
    LanguageOption("Swahili", "sw", "sw-KE", "Kiswahili", "Habari!", LanguageCategory.COMMON, "Latin"),
    LanguageOption("Hausa", "ha", "ha-NG", "Hausa", "Sannu!", LanguageCategory.COMMON, "Latin (Boko)"),
    LanguageOption("Swedish", "sv", "sv-SE", "Svenska", "Hej!", LanguageCategory.COMMON, "Latin"),
    LanguageOption("Norwegian", "no", "nb-NO", "Norsk", "Hei!", LanguageCategory.COMMON, "Latin"),
    LanguageOption("Danish", "da", "da-DK", "Dansk", "Hej!", LanguageCategory.COMMON, "Latin"),
    LanguageOption("Finnish", "fi", "fi-FI", "Suomi", "Hei!", LanguageCategory.COMMON, "Latin"),
    LanguageOption("Czech", "cs", "cs-CZ", "Čeština", "Ahoj!", LanguageCategory.COMMON, "Latin"),
    LanguageOption("Hungarian", "hu", "hu-HU", "Magyar", "Szia!", LanguageCategory.COMMON, "Latin"),
    LanguageOption("Romanian", "ro", "ro-RO", "Română", "Salut!", LanguageCategory.COMMON, "Latin"),

    // LESS SPOKEN, REGIONAL & HERITAGE LANGUAGES
    LanguageOption("Yoruba", "yo", "yo-NG", "Yorùbá", "Báwo ni!", LanguageCategory.LESS_SPOKEN, "Latin (with tone marks)"),
    LanguageOption("Igbo", "ig", "ig-NG", "Igbo", "Kedu!", LanguageCategory.LESS_SPOKEN, "Latin (Ọnwụ)"),
    LanguageOption("Amharic", "am", "am-ET", "አማርኛ", "ሰላም!", LanguageCategory.LESS_SPOKEN, "Ge'ez (Fidel)"),
    LanguageOption("Zulu", "zu", "zu-ZA", "isiZulu", "Sawubona!", LanguageCategory.LESS_SPOKEN, "Latin"),
    LanguageOption("Irish", "ga", "ga-IE", "Gaeilge", "Dia dhuit!", LanguageCategory.LESS_SPOKEN, "Latin"),
    LanguageOption("Welsh", "cy", "cy-GB", "Cymraeg", "Shwmae!", LanguageCategory.LESS_SPOKEN, "Latin"),
    LanguageOption("Hawaiian", "haw", "haw-US", "ʻŌlelo Hawaiʻi", "Aloha!", LanguageCategory.LESS_SPOKEN, "Latin (ʻokina/kahakō)"),
    LanguageOption("Quechua", "qu", "qu-PE", "Runasimi", "Allillanchu!", LanguageCategory.LESS_SPOKEN, "Latin"),
    LanguageOption("Navajo", "nv", "nv-US", "Diné bizaad", "Yáʼátʼééh!", LanguageCategory.LESS_SPOKEN, "Latin (Navajo)"),
    LanguageOption("Cherokee", "chr", "chr-US", "ᏣᎳᎩ", "ᎣᏏᏲ!", LanguageCategory.LESS_SPOKEN, "Cherokee Syllabary"),
    LanguageOption("American Sign Language", "ase", "en-US", "ASL", "Hello! (wave)", LanguageCategory.LESS_SPOKEN, "Visual-Manual / Gloss"),
    LanguageOption("Esperanto", "eo", "eo", "Esperanto", "Saluton!", LanguageCategory.LESS_SPOKEN, "Latin"),

    // ANCIENT, CLASSICAL & DEAD / LOST LANGUAGES
    LanguageOption("Sanskrit", "sa", "sa-IN", "संस्कृतम्", "नमः!", LanguageCategory.ANCIENT_DEAD, "Devanagari / IAST"),
    LanguageOption("Ancient Egyptian", "egy", "en-US", "r n kmt (𓂋𓈖𓆎𓅓𓏏𓊖)", "𓇋𓏏𓊪 (htp)", LanguageCategory.ANCIENT_DEAD, "Egyptian Hieroglyphs"),
    LanguageOption("Coptic", "cop", "en-US", "Ⲙⲉⲧⲣⲉⲙⲛ̀ⲭⲏⲙⲓ", "Ⲛⲟϥⲣⲓ / ⲭⲉⲣⲉ", LanguageCategory.ANCIENT_DEAD, "Coptic Alphabet"),
    LanguageOption("Old Norse", "non", "is-IS", "Dǫnsk tunga / ᚦᚢᚱ", "Heill!", LanguageCategory.ANCIENT_DEAD, "Younger Futhark Runes / Latin"),
    LanguageOption("Gothic", "got", "en-US", "𐌲𐌿𐍄𐌹𐍃𐌺", "𐌷𐌰𐌹𐌻𐍃!", LanguageCategory.ANCIENT_DEAD, "Gothic Alphabet"),
    LanguageOption("Sumerian (Cuneiform)", "sux", "en-US", "𒅴𒂠 (eme-ĝir)", "𒊩𒈨 (silim)", LanguageCategory.ANCIENT_DEAD, "Sumero-Akkadian Cuneiform"),
    LanguageOption("Akkadian", "akk", "en-US", "𒀝𒅗𒁺𒌑 (akkadû)", "šulmum", LanguageCategory.ANCIENT_DEAD, "Akkadian Cuneiform"),
    LanguageOption("Elamite", "elx", "en-US", "Haltamti", "ak (partially attested)", LanguageCategory.ANCIENT_DEAD, "Elamite Cuneiform"),
    LanguageOption("Hittite", "hit", "en-US", "𒉈𒅆𒇷 (nešili)", "aššu!", LanguageCategory.ANCIENT_DEAD, "Hittite Cuneiform"),
    LanguageOption("Classical Chinese", "lzh", "zh-TW", "文言文", "子曰 / 善哉", LanguageCategory.ANCIENT_DEAD, "Classical Hanzi / Seal & Oracle Bone"),
    LanguageOption("Ancient Greek", "grc", "el-GR", "Ἀρχαία Ἑλληνική", "Χαῖρε!", LanguageCategory.ANCIENT_DEAD, "Polytonic Greek"),
    LanguageOption("Classic Maya", "myn", "es-MX", "Maya' (Logograms)", "Yutzil / B'aax ka wa'alik", LanguageCategory.ANCIENT_DEAD, "Maya Hieroglyphs"),
    LanguageOption("Latin", "la", "la", "Lingua Latina", "Salve!", LanguageCategory.ANCIENT_DEAD, "Classical Latin"),
    LanguageOption("Old English", "ang", "en-GB", "Ænglisc", "Wes hāl!", LanguageCategory.ANCIENT_DEAD, "Insular Latin / Futhorc Runes"),
    LanguageOption("Biblical Hebrew", "hbo", "he-IL", "עִבְרִית מִקְרָאִית", "שָׁלוֹם!", LanguageCategory.ANCIENT_DEAD, "Square / Paleo-Hebrew (RTL)"),
    LanguageOption("Aramaic", "arc", "he-IL", "ܐܪܡܝܐ / ארמית", "ܫܠܡܐ (šlāmā)", LanguageCategory.ANCIENT_DEAD, "Imperial Aramaic / Syriac"),
    LanguageOption("Phoenician", "phn", "en-US", "𐤃𐤁𐤓𐤉𐤌 𐤊𐤍𐤏𐤍𐤉𐤌", "𐤋𐤌 / šlm", LanguageCategory.ANCIENT_DEAD, "Phoenician Abjad (RTL)"),
    LanguageOption("Etruscan", "ett", "it-IT", "Rasenna", "Mini muluvanice (limited)", LanguageCategory.ANCIENT_DEAD, "Old Italic (Partially attested)"),
    LanguageOption("Linear B (Mycenaean)", "gmy", "el-GR", "𐀁𐀪𐀜 / Linear B", "ko-no-so (tablets)", LanguageCategory.ANCIENT_DEAD, "Linear B Syllabary"),
    LanguageOption("Pali", "pi", "hi-IN", "पालि / Pāli", "Namo!", LanguageCategory.ANCIENT_DEAD, "Brahmi / Devanagari")
)

val ANCIENT_LANGUAGES: List<LanguageOption>
    get() = SUPPORTED_LANGUAGES.filter { it.category == LanguageCategory.ANCIENT_DEAD }

val SHARED_INTERESTS = listOf(
    "Travel",
    "Art & Design",
    "Music",
    "Cooking",
    "Cinema",
    "Books",
    "Photography",
    "Technology",
    "Nature",
    "Sports",
    "Gaming",
    "Coffee & Tea",
    "History",
    "Wellness",
    "Fashion"
)

fun findLanguageOption(name: String): LanguageOption {
    val trimmed = name.trim()
    if (trimmed.isEmpty()) return SUPPORTED_LANGUAGES.first()
    return SUPPORTED_LANGUAGES.firstOrNull {
        it.name.equals(trimmed, ignoreCase = true) ||
            it.nativeLabel.equals(trimmed, ignoreCase = true) ||
            it.code.equals(trimmed, ignoreCase = true)
    } ?: LanguageOption(
        name = trimmed,
        code = "und",
        localeTag = "en-US",
        nativeLabel = trimmed,
        greeting = "Hello!",
        category = LanguageCategory.LESS_SPOKEN,
        scriptName = "Custom / Research"
    )
}

@Keep
@IgnoreExtraProperties
data class UserSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val country: String = "",
    val bio: String = "",
    val nativeLanguage: String = "English",
    val targetLanguage: String = "Spanish",
    val interests: List<String> = emptyList(),
    val socialLinks: Map<String, String> = emptyMap(),
    val showSocialLinksPublic: Boolean = true,
    val plusMember: Boolean = false,
    val locationOnlyPosts: Boolean = false,
    val themePreset: String = "TEAL",
    val darkMode: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val recoveryVaultId: String = "",
    val recoveryType: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val country: String = "",
    val bio: String = "",
    val nativeLanguage: String = "English",
    val targetLanguage: String = "Spanish",
    val interests: List<String> = emptyList(),
    val socialLinks: Map<String, String> = emptyMap(),
    val avatarColorIndex: Long = 0L,
    val plusMember: Boolean = false,
    val discoverable: Boolean = true,
    val online: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatRoom(
    @DocumentId val id: String = "",
    val title: String = "",
    val roomType: String = "NATIVE",
    val language: String = "Spanish",
    val topic: String = "",
    val createdBy: String = "",
    val memberUids: List<String> = emptyList(),
    val discoverable: Boolean = true,
    val inviteCode: String = "",
    val lastMessage: String = "",
    val lastSenderName: String = "",
    val videoActiveCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoomInvite(
    @DocumentId val id: String = "",
    val inviteCode: String = "",
    val roomId: String = "",
    val title: String = "",
    val roomType: String = "NATIVE",
    val language: String = "Spanish",
    val discoverable: Boolean = false,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

private const val INVITE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
private val inviteRandom = java.security.SecureRandom()

fun generateRoomInviteCode(length: Int = 8): String =
    buildString(length) {
        repeat(length) {
            append(INVITE_ALPHABET[inviteRandom.nextInt(INVITE_ALPHABET.length)])
        }
    }

fun normalizeInviteCode(raw: String): String =
    raw.uppercase().replace(Regex("[^A-Z0-9]"), "").take(16)

fun formatInviteCode(raw: String): String {
    val clean = normalizeInviteCode(raw)
    return if (clean.length == 8) "${clean.substring(0, 4)}-${clean.substring(4)}" else clean
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderNativeLang: String = "English",
    val englishText: String = "",
    val translatedText: String = "",
    val targetLanguage: String = "Spanish",
    val pronunciationNote: String = "",
    val memberUids: List<String> = emptyList(),
    val discoverable: Boolean = false,
    val encrypted: Boolean = false,
    val encryptionAlgo: String = "",
    val ciphertextBase64: String = "",
    val ivBase64: String = "",
    val wrappedKeys: Map<String, String> = emptyMap(),
    val senderKeyFingerprint: String = "",
    @get:Exclude val decryptionFailed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserPublicKey(
    @DocumentId val id: String = "",
    val userId: String = "",
    val publicKeyBase64: String = "",
    val keyFingerprint: String = "",
    val keyAlgorithm: String = "RSA-2048-OAEP-SHA256",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RecoveryVaultDocument(
    @DocumentId val id: String = "",
    val vaultId: String = "",
    val ownerUid: String = "",
    val recoveryType: String = "CODE",
    val kdfAlgo: String = "PBKDF2-HMAC-SHA256",
    val kdfIterations: Long = 120000L,
    val verifierSaltBase64: String = "",
    val verifierHashBase64: String = "",
    val backupSaltBase64: String = "",
    val backupIvBase64: String = "",
    val encryptedBackupBase64: String = "",
    val recoveryHint: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommunityPost(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorLang: String = "English",
    val caption: String = "",
    val translatedCaption: String = "",
    val mediaType: String = "TEXT",
    val mediaUri: String = "",
    val drawableKey: String = "",
    val authorLocation: String = "Global",
    val locationScope: String = "GLOBAL",
    val locationKey: String = "global",
    val likesCount: Long = 0L,
    val likedByUids: List<String> = emptyList(),
    val repostsCount: Long = 0L,
    val repostedFromPostId: String = "",
    val repostedFromAuthorName: String = "",
    val reportCount: Long = 0L,
    val reported: Boolean = false,
    val hiddenReason: String = "",
    val publicVisible: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ContentReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetType: String = "POST",
    val targetId: String = "",
    val targetAuthorId: String = "",
    val reason: String = "",
    val snippet: String = "",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserModeration(
    @DocumentId val id: String = "",
    val userId: String = "",
    val bannedUntil: Timestamp? = null,
    val reason: String = "",
    val violationCount: Long = 0L,
    val reportedBy: String = "",
    val lastReportId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class ModerationResult(
    val allowed: Boolean,
    val reason: String = ""
)

fun normalizeLocationKey(raw: String): String {
    val cleaned = raw.trim().lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
    return if (cleaned.isBlank() || cleaned == "global" || cleaned == "worldwide") "global" else cleaned.take(60)
}

@Keep
@IgnoreExtraProperties
data class RecentActivity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val activityType: String = "MESSAGE",
    val title: String = "",
    val summary: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedPhrase(
    @DocumentId val id: String = "",
    val userId: String = "",
    val englishText: String = "",
    val translatedText: String = "",
    val targetLanguage: String = "Spanish",
    val phoneticHint: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val peerId: String = "",
    val displayName: String = "",
    val country: String = "Global",
    val bio: String = "",
    val nativeLanguage: String = "English",
    val targetLanguage: String = "Spanish",
    val interests: List<String> = emptyList(),
    val avatarColorIndex: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toPeerCandidate(): PeerCandidate = PeerCandidate(
        id = peerId.ifBlank { id },
        displayName = displayName.ifBlank { "Saved Learner" },
        country = country.ifBlank { "Global" },
        bio = bio,
        nativeLanguage = nativeLanguage,
        targetLanguage = targetLanguage,
        interests = interests,
        avatarColorIndex = avatarColorIndex,
        plusMember = false,
        online = false,
        matchScore = 80,
        sharedInterests = emptyList(),
        isAiPracticePartner = peerId.startsWith("ai_partner_")
    )
}

@Keep
@IgnoreExtraProperties
data class FriendEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val peerId: String = "",
    val displayName: String = "",
    val country: String = "Global",
    val bio: String = "",
    val nativeLanguage: String = "English",
    val targetLanguage: String = "Spanish",
    val interests: List<String> = emptyList(),
    val avatarColorIndex: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toPeerCandidate(): PeerCandidate = PeerCandidate(
        id = peerId.ifBlank { id },
        displayName = displayName.ifBlank { "Friend" },
        country = country.ifBlank { "Global" },
        bio = bio,
        nativeLanguage = nativeLanguage,
        targetLanguage = targetLanguage,
        interests = interests,
        avatarColorIndex = avatarColorIndex,
        plusMember = false,
        online = false,
        matchScore = 90,
        sharedInterests = emptyList(),
        isAiPracticePartner = peerId.startsWith("ai_partner_")
    )
}

@Keep
@IgnoreExtraProperties
data class SavedPost(
    @DocumentId val id: String = "",
    val userId: String = "",
    val postId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorLang: String = "English",
    val caption: String = "",
    val translatedCaption: String = "",
    val mediaType: String = "TEXT",
    val mediaUri: String = "",
    val drawableKey: String = "",
    val authorLocation: String = "Global",
    val locationScope: String = "GLOBAL",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCommunityPost(): CommunityPost = CommunityPost(
        id = postId.ifBlank { id },
        authorId = authorId,
        authorName = authorName,
        authorLang = authorLang,
        caption = caption,
        translatedCaption = translatedCaption,
        mediaType = mediaType,
        mediaUri = mediaUri,
        drawableKey = drawableKey,
        authorLocation = authorLocation,
        locationScope = locationScope,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

data class TranslationResult(
    val englishBase: String,
    val translatedText: String,
    val targetLanguage: String,
    val phoneticGuide: String,
    val cultureTip: String = ""
)

data class QuizQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class PronunciationFeedback(
    val score: Int,
    val verdict: String,
    val tip: String,
    val heardText: String,
    val targetText: String
)

data class PeerCandidate(
    val id: String,
    val displayName: String,
    val country: String,
    val bio: String,
    val nativeLanguage: String,
    val targetLanguage: String,
    val interests: List<String>,
    val avatarColorIndex: Int,
    val plusMember: Boolean,
    val online: Boolean,
    val matchScore: Int,
    val sharedInterests: List<String>,
    val isAiPracticePartner: Boolean = false,
    val socialLinks: Map<String, String> = emptyMap()
)

// Built-in AI language practice partners clearly labeled as AI Partners so matchmaking works immediately
// even before other signed-in learners join the same database.
val AI_PRACTICE_PARTNERS = listOf(
    PeerCandidate(
        id = "ai_partner_sofia",
        displayName = "Sofia (AI Partner)",
        country = "Madrid, Spain",
        bio = "Warm conversation partner for everyday Spanish, tapas culture, and travel phrases.",
        nativeLanguage = "Spanish",
        targetLanguage = "English",
        interests = listOf("Travel", "Cooking", "Art & Design", "Cinema"),
        avatarColorIndex = 1,
        plusMember = false,
        online = true,
        matchScore = 0,
        sharedInterests = emptyList(),
        isAiPracticePartner = true
    ),
    PeerCandidate(
        id = "ai_partner_haruto",
        displayName = "Haruto (AI Partner)",
        country = "Kyoto, Japan",
        bio = "Patient Japanese practice buddy focused on polite phrasing, shrines, food, and photography.",
        nativeLanguage = "Japanese",
        targetLanguage = "English",
        interests = listOf("Photography", "Travel", "Coffee & Tea", "Art & Design"),
        avatarColorIndex = 0,
        plusMember = false,
        online = true,
        matchScore = 0,
        sharedInterests = emptyList(),
        isAiPracticePartner = true
    ),
    PeerCandidate(
        id = "ai_partner_camille",
        displayName = "Camille (AI Partner)",
        country = "Lyon, France",
        bio = "Chat about French literature, cozy cafes, cinema, and natural pronunciation rhythm.",
        nativeLanguage = "French",
        targetLanguage = "English",
        interests = listOf("Cinema", "Books", "Coffee & Tea", "Music"),
        avatarColorIndex = 2,
        plusMember = false,
        online = true,
        matchScore = 0,
        sharedInterests = emptyList(),
        isAiPracticePartner = true
    ),
    PeerCandidate(
        id = "ai_partner_minjun",
        displayName = "Min-jun (AI Partner)",
        country = "Seoul, South Korea",
        bio = "Practice Korean greetings, cafe orders, tech topics, and K-music vocabulary together.",
        nativeLanguage = "Korean",
        targetLanguage = "English",
        interests = listOf("Music", "Technology", "Gaming", "Coffee & Tea"),
        avatarColorIndex = 4,
        plusMember = false,
        online = true,
        matchScore = 0,
        sharedInterests = emptyList(),
        isAiPracticePartner = true
    ),
    PeerCandidate(
        id = "ai_partner_mei",
        displayName = "Mei (AI Partner)",
        country = "Taipei, Taiwan",
        bio = "Friendly Mandarin tone coach who loves hiking, night markets, and tea traditions.",
        nativeLanguage = "Mandarin",
        targetLanguage = "English",
        interests = listOf("Nature", "Cooking", "Wellness", "Travel"),
        avatarColorIndex = 3,
        plusMember = false,
        online = true,
        matchScore = 0,
        sharedInterests = emptyList(),
        isAiPracticePartner = true
    ),
    PeerCandidate(
        id = "ai_partner_amara",
        displayName = "Amara (AI Partner)",
        country = "Nairobi, Kenya",
        bio = "Energetic Swahili conversation host into music, storytelling, sports, and community art.",
        nativeLanguage = "Swahili",
        targetLanguage = "English",
        interests = listOf("Sports", "Music", "History", "Nature"),
        avatarColorIndex = 5,
        plusMember = false,
        online = true,
        matchScore = 0,
        sharedInterests = emptyList(),
        isAiPracticePartner = true
    )
)

data class PronunciationPhrase(
    val language: String,
    val english: String,
    val target: String,
    val phonetic: String
)

val STARTER_PRONUNCIATION_PHRASES = listOf(
    PronunciationPhrase("Spanish", "Nice to meet you, let's practice together!", "Mucho gusto, practiquemos juntos.", "MOO-choh GOOS-toh, prahk-tee-KEH-mohs HOON-tohs"),
    PronunciationPhrase("Spanish", "Where is the best local cafe around here?", "¿Dónde está la mejor cafetería local por aquí?", "DOHN-deh ehs-TAH lah meh-HOHR kah-feh-teh-REE-ah"),
    PronunciationPhrase("Japanese", "Thank you for helping me learn today.", "今日は教えてくれてありがとうございます。", "Kyō wa oshiete kurete arigatō gozaimasu"),
    PronunciationPhrase("French", "I love discovering art and music from your city.", "J'adore découvrir l'art et la musique de votre ville.", "zhah-DOHR day-koo-VREER lahr ay lah mew-ZEEK"),
    PronunciationPhrase("Korean", "Could you speak a little more slowly, please?", "조금 더 천천히 말씀해 주시겠어요?", "Jo-geum deo cheon-cheon-hi mal-sseum-hae ju-si-gess-eo-yo"),
    PronunciationPhrase("Mandarin", "What hobbies do you enjoy on weekends?", "你周末喜欢做什么？", "Nǐ zhōumò xǐhuān zuò shénme?"),
    PronunciationPhrase("German", "Learning a new language opens so many doors.", "Eine neue Sprache zu lernen öffnet viele Türen.", "EYE-nuh NOY-uh SHPRAH-khuh tsoo LEHR-nen"),
    PronunciationPhrase("Swahili", "Welcome my friend, how are you today?", "Karibu rafiki yangu, habari yako leo?", "Kah-REE-boo rah-FEE-kee YAHN-goo"),
    PronunciationPhrase("Portuguese", "Let's practice speaking together every day!", "Vamos praticar conversando todos os dias!", "VAH-moos prah-chee-KAHR kohn-vehr-SAHN-doo"),
    PronunciationPhrase("Italian", "It is a pleasure to learn with you.", "È un piacere imparare con te.", "eh oon pyah-CHEH-reh eem-pah-RAH-reh kohn teh"),
    PronunciationPhrase("Russian", "Hello! Nice to meet you.", "Здравствуйте! Приятно познакомиться.", "ZDRAHST-vooy-tyeh! Pree-YAHT-nah pah-znah-KOH-meet-syah"),
    PronunciationPhrase("Turkish", "Thank you very much, my friend.", "Çok teşekkür ederim, arkadaşım.", "chok teh-shek-KOOR eh-deh-REEM"),
    PronunciationPhrase("Vietnamese", "How are you today?", "Hôm nay bạn khỏe không?", "hohm nay bahn khweh khohm"),
    PronunciationPhrase("Hindi", "Let's learn a new word together.", "चलो साथ में एक नया शब्द सीखें।", "cha-lo saath mein ek na-yaa shabd see-khen"),
    PronunciationPhrase("Arabic", "Welcome! I am happy to practice with you.", "أهلاً! أنا سعيد بالتدرب معك.", "AH-lan! AH-na sa-EED bit-ta-DAR-rub MA-ak"),
    PronunciationPhrase("Greek", "Good morning! How are you?", "Καλημέρα! Τι κάνετε;", "kah-lee-MEH-rah! tee KAH-neh-teh")
)

data class AssistantChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val suggestedRooms: List<ChatRoom> = emptyList(),
    val isStreaming: Boolean = false
)

data class AncientChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false
)

const val ARCHITECT_GREETING = "You've come to learn a new language. How can I help you?"

val ARCHITECT_TOPICS = listOf(
    "Essentials",
    "Greetings",
    "Travel",
    "Numbers & Time",
    "Script & Writing",
    "Culture & Daily Life"
)

data class ArchitectFlashcard(
    val id: String,
    val frontScript: String,
    val readingOrPhonetic: String,
    val englishMeaning: String,
    val scriptDetail: String = "",
    val writingTip: String = "",
    val spokenKnown: Boolean = true
)

data class ArchitectChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false,
    val pitchContour: List<Float> = emptyList(),
    val pitchSummary: String = ""
)

data class PracticeMistake(
    val id: String,
    val language: String,
    val learnerSaid: String,
    val targetPhrase: String,
    val pitchCue: String,
    val gentleNote: String,
    val pitchContour: List<Float> = emptyList(),
    val spokenKnown: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class ArchitectVoiceTurnResult(
    val learnerTranscript: String,
    val architectReply: String,
    val shouldSaveMistake: Boolean,
    val targetPhrase: String,
    val pitchCue: String,
    val gentleNote: String,
    val spokenKnown: Boolean
)

