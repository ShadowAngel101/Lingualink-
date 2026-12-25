package com.example

import android.app.Activity
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.GeminiLanguageService
import com.example.data.LinguaLinkPreferences
import com.example.data.LinguaLinkRepository
import com.example.data.LocalNotificationHelper
import com.example.data.ThemePrefs
import com.example.data.configureAppCheck
import com.example.ui.LinguaLinkApp
import com.example.ui.LinguaLinkViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.theme.LinguaLinkTheme
import com.example.util.AppLanguageManager
import com.example.util.LocalAppLanguageTag
import com.example.util.LocalAppStrings
import com.example.util.PendingRecoveryRequest
import com.example.util.appStringsFor
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before UI, ViewModels, or Firebase ops
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            LinguaLinkRoot()
        }

        // Defer notification channel registration off the critical first-frame draw path
        window.decorView.post {
            Thread {
                LocalNotificationHelper.ensureChannels(applicationContext)
            }.start()
        }
    }
}

@Composable
private fun LinguaLinkRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val preferences = remember(context) { LinguaLinkPreferences(context.applicationContext) }
    val themePrefs by preferences.themePrefs.collectAsStateWithLifecycle(initialValue = ThemePrefs())
    val isDark = if (themePrefs.useSystemTheme) isSystemInDarkTheme() else themePrefs.darkMode
    val appStrings = remember(themePrefs.appLanguageTag) { appStringsFor(themePrefs.appLanguageTag) }
    val layoutDirection = remember(themePrefs.appLanguageTag) {
        if (AppLanguageManager.isRtl(themePrefs.appLanguageTag)) LayoutDirection.Rtl else LayoutDirection.Ltr
    }

    val selectAppLanguage: (String) -> Unit = remember(context, preferences, scope) {
        { tag ->
            scope.launch {
                val normalized = if (tag.isBlank()) "" else AppLanguageManager.normalizeTag(tag)
                preferences.setAppLanguageTag(normalized)
                AppLanguageManager.applySystemPerAppLocale(context, normalized)
            }
        }
    }

    // Reflect changes made from Android 13+ System Settings -> Apps -> LinguaLink -> Language
    LaunchedEffect(Unit) {
        val osLocale = AppLanguageManager.readSystemPerAppLocale(context)
        if (osLocale != null && osLocale != themePrefs.appLanguageTag && osLocale.isNotBlank()) {
            preferences.setAppLanguageTag(osLocale)
        }
    }

    LaunchedEffect(themePrefs.blockScreenshots) {
        val window = (context as? Activity)?.window ?: return@LaunchedEffect
        if (themePrefs.blockScreenshots) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    // Kept strictly in memory during the sign-in handshake — never persisted to disk
    var pendingRecovery by remember { mutableStateOf<PendingRecoveryRequest?>(null) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    CompositionLocalProvider(
        LocalAppStrings provides appStrings,
        LocalAppLanguageTag provides themePrefs.appLanguageTag,
        LocalLayoutDirection provides layoutDirection
    ) {
        LinguaLinkTheme(
            themePreset = themePrefs.preset,
            darkTheme = isDark
        ) {
            val user = currentUser
            if (user == null) {
                AuthScreen(
                    onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                    autoSignInEnabled = themePrefs.autoSignInEnabled,
                    onToggleAutoSignIn = { enabled ->
                        scope.launch { preferences.setAutoSignInEnabled(enabled) }
                    },
                    appLanguageTag = themePrefs.appLanguageTag,
                    onSelectAppLanguage = selectAppLanguage,
                    onStartRecoverySignIn = { req -> pendingRecovery = req },
                    onCancelRecoverySignIn = { pendingRecovery = null }
                )
        } else {
            val uid = user.uid
            key(uid) {
                val vm: LinguaLinkViewModel = viewModel(
                    key = uid,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY]) {
                                "APPLICATION_KEY missing from CreationExtras"
                            }
                            LinguaLinkViewModel(
                                repository = LinguaLinkRepository(app),
                                gemini = GeminiLanguageService(),
                                currentUserId = uid,
                                initialDisplayName = user.displayName ?: "LinguaLink Learner"
                            )
                        }
                    }
                )
                LinguaLinkApp(
                    viewModel = vm,
                    themePrefs = themePrefs,
                    onSelectThemePreset = { preset ->
                        scope.launch { preferences.setThemePreset(preset) }
                    },
                    onToggleDarkMode = { enabled ->
                        scope.launch { preferences.setDarkMode(enabled) }
                    },
                    onToggleAutoTranslate = { enabled ->
                        scope.launch { preferences.setAutoTranslate(enabled) }
                    },
                    onToggleNotifications = { enabled ->
                        scope.launch { preferences.setNotificationsEnabled(enabled) }
                    },
                    onAcceptPolicy = { version ->
                        scope.launch { preferences.acceptPolicy(version) }
                    },
                    onToggleBlockScreenshots = { enabled ->
                        scope.launch { preferences.setBlockScreenshots(enabled) }
                    },
                    onToggleAutoSignIn = { enabled ->
                        scope.launch { preferences.setAutoSignInEnabled(enabled) }
                    },
                    onSelectAppLanguage = selectAppLanguage,
                    pendingRecoveryRequest = pendingRecovery,
                    onConsumePendingRecovery = { pendingRecovery = null }
                )
            }
        }
        }
    }
}
