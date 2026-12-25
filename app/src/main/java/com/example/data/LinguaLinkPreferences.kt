package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemePreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.linguaLinkDataStore by preferencesDataStore(name = "lingualink_prefs")

data class ThemePrefs(
    val preset: ThemePreset = ThemePreset.TEAL,
    val darkMode: Boolean = false,
    val useSystemTheme: Boolean = false,
    val autoTranslate: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val acceptedPolicyVersion: String = "",
    val acceptedPolicyAtMillis: Long = 0L,
    val blockScreenshots: Boolean = false,
    val autoSignInEnabled: Boolean = true,
    val appLanguageTag: String = "en"
)

class LinguaLinkPreferences(private val context: Context) {
    private object Keys {
        val THEME_PRESET = stringPreferencesKey("theme_preset")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val USE_SYSTEM_THEME = booleanPreferencesKey("use_system_theme")
        val AUTO_TRANSLATE = booleanPreferencesKey("auto_translate")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val ACCEPTED_POLICY_VERSION = stringPreferencesKey("accepted_policy_version")
        val ACCEPTED_POLICY_AT = longPreferencesKey("accepted_policy_at")
        val BLOCK_SCREENSHOTS = booleanPreferencesKey("block_screenshots")
        val AUTO_SIGN_IN = booleanPreferencesKey("auto_sign_in_enabled")
        val APP_LANGUAGE_TAG = stringPreferencesKey("app_language_tag")
    }

    val themePrefs: Flow<ThemePrefs> = context.linguaLinkDataStore.data.map { prefs ->
        val rawPreset = prefs[Keys.THEME_PRESET]
        val preset = ThemePreset.entries.firstOrNull { it.name == rawPreset } ?: ThemePreset.TEAL
        ThemePrefs(
            preset = preset,
            darkMode = prefs[Keys.DARK_MODE] ?: false,
            useSystemTheme = prefs[Keys.USE_SYSTEM_THEME] ?: false,
            autoTranslate = prefs[Keys.AUTO_TRANSLATE] ?: true,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            acceptedPolicyVersion = prefs[Keys.ACCEPTED_POLICY_VERSION].orEmpty(),
            acceptedPolicyAtMillis = prefs[Keys.ACCEPTED_POLICY_AT] ?: 0L,
            blockScreenshots = prefs[Keys.BLOCK_SCREENSHOTS] ?: false,
            autoSignInEnabled = prefs[Keys.AUTO_SIGN_IN] ?: true,
            appLanguageTag = prefs[Keys.APP_LANGUAGE_TAG] ?: "en"
        )
    }

    suspend fun setThemePreset(preset: ThemePreset) {
        context.linguaLinkDataStore.edit { it[Keys.THEME_PRESET] = preset.name }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.linguaLinkDataStore.edit {
            it[Keys.DARK_MODE] = enabled
            it[Keys.USE_SYSTEM_THEME] = false
        }
    }

    suspend fun setAutoTranslate(enabled: Boolean) {
        context.linguaLinkDataStore.edit { it[Keys.AUTO_TRANSLATE] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.linguaLinkDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun acceptPolicy(version: String) {
        context.linguaLinkDataStore.edit {
            it[Keys.ACCEPTED_POLICY_VERSION] = version
            it[Keys.ACCEPTED_POLICY_AT] = System.currentTimeMillis()
        }
    }

    suspend fun setBlockScreenshots(enabled: Boolean) {
        context.linguaLinkDataStore.edit { it[Keys.BLOCK_SCREENSHOTS] = enabled }
    }

    suspend fun setAutoSignInEnabled(enabled: Boolean) {
        context.linguaLinkDataStore.edit { it[Keys.AUTO_SIGN_IN] = enabled }
    }

    suspend fun setAppLanguageTag(tag: String) {
        context.linguaLinkDataStore.edit { it[Keys.APP_LANGUAGE_TAG] = tag.trim() }
    }
}
