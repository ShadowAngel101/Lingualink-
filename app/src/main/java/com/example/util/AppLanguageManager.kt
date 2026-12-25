package com.example.util

import android.app.LocaleManager
import android.content.Context
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import java.util.Locale

data class AppLanguageOption(
    val tag: String,
    val nativeName: String,
    val englishName: String,
    val isRtl: Boolean = false
)

val APP_UI_LANGUAGES: List<AppLanguageOption> = listOf(
    AppLanguageOption(tag = "en", nativeName = "English", englishName = "English"),
    AppLanguageOption(tag = "", nativeName = "System default", englishName = "Device language"),
    AppLanguageOption(tag = "es", nativeName = "Español", englishName = "Spanish"),
    AppLanguageOption(tag = "fr", nativeName = "Français", englishName = "French"),
    AppLanguageOption(tag = "de", nativeName = "Deutsch", englishName = "German"),
    AppLanguageOption(tag = "pt", nativeName = "Português", englishName = "Portuguese"),
    AppLanguageOption(tag = "it", nativeName = "Italiano", englishName = "Italian"),
    AppLanguageOption(tag = "ja", nativeName = "日本語", englishName = "Japanese"),
    AppLanguageOption(tag = "ko", nativeName = "한국어", englishName = "Korean"),
    AppLanguageOption(tag = "zh-CN", nativeName = "中文（简体）", englishName = "Chinese (Simplified)"),
    AppLanguageOption(tag = "ar", nativeName = "العربية", englishName = "Arabic", isRtl = true),
    AppLanguageOption(tag = "hi", nativeName = "हिन्दी", englishName = "Hindi"),
    AppLanguageOption(tag = "ru", nativeName = "Русский", englishName = "Russian")
)

object AppLanguageManager {

    private val supportedTags = APP_UI_LANGUAGES.mapNotNull { opt ->
        opt.tag.takeIf { it.isNotBlank() }
    }.toSet()

    fun findOption(tag: String): AppLanguageOption =
        APP_UI_LANGUAGES.firstOrNull { it.tag.equals(tag, ignoreCase = true) }
            ?: APP_UI_LANGUAGES.first()

    /**
     * Resolves the active BCP-47 tag (never blank). When [savedTag] is empty ("System default"),
     * matches the device's preferred locale against the app's supported UI languages.
     */
    fun resolveEffectiveTag(savedTag: String): String {
        val cleaned = normalizeTag(savedTag)
        if (cleaned.isNotBlank()) return cleaned
        val deviceLocale = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            Resources.getSystem().configuration.locales.get(0) ?: Locale.getDefault()
        } else {
            @Suppress("DEPRECATION")
            Resources.getSystem().configuration.locale ?: Locale.getDefault()
        }
        return matchLocaleToSupportedTag(deviceLocale)
    }

    fun isRtl(savedTag: String): Boolean {
        val effective = resolveEffectiveTag(savedTag)
        return findOption(effective).isRtl
    }

    fun normalizeTag(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val exact = supportedTags.firstOrNull { it.equals(trimmed, ignoreCase = true) }
        if (exact != null) return exact
        val locale = Locale.forLanguageTag(trimmed.replace('_', '-'))
        return matchLocaleToSupportedTag(locale)
    }

    private fun matchLocaleToSupportedTag(locale: Locale): String {
        val lang = locale.language.lowercase(Locale.ROOT)
        return when (lang) {
            "zh" -> "zh-CN"
            "es", "fr", "de", "pt", "it", "ja", "ko", "ar", "hi", "ru", "en" -> lang
            else -> "en"
        }
    }

    /**
     * Syncs the user's choice with Android 13+ per-app language settings (LocaleManager)
     * so Settings -> Apps -> LinguaLink -> Language reflects the in-app preference.
     */
    fun applySystemPerAppLocale(context: Context, savedTag: String) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        runCatching {
            val localeManager = context.getSystemService(LocaleManager::class.java) ?: return
            val targetList = if (savedTag.isBlank()) {
                LocaleList.getEmptyLocaleList()
            } else {
                LocaleList.forLanguageTags(normalizeTag(savedTag))
            }
            val current = localeManager.applicationLocales
            if (current.toLanguageTags() != targetList.toLanguageTags()) {
                localeManager.applicationLocales = targetList
            }
        }
    }

    /**
     * Reads the current Android 13+ system per-app language override, if set.
     * Returns null when the OS has no per-app override or API < 33.
     */
    fun readSystemPerAppLocale(context: Context): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
        return runCatching {
            val localeManager = context.getSystemService(LocaleManager::class.java) ?: return null
            val locales = localeManager.applicationLocales
            if (locales.isEmpty) "" else normalizeTag(locales.get(0)?.toLanguageTag().orEmpty())
        }.getOrNull()
    }
}
