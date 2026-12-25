package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.ChatMessage
import com.example.data.ChatRoom
import com.example.data.LanguageCategory
import com.example.data.PronunciationFeedback
import com.example.data.SUPPORTED_LANGUAGES
import com.example.data.TranslationResult
import com.example.data.UiState
import com.example.data.findLanguageOption
import com.example.ui.components.DualScriptKeypad
import com.example.ui.components.ReportContentDialog
import com.example.ui.components.dropLastUnicodeChar
import com.example.util.NaturalVoiceSpeaker

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatDetailScreen(
    room: ChatRoom,
    currentUserId: String,
    messagesState: UiState<List<ChatMessage>>,
    targetLanguage: String,
    autoTranslate: Boolean,
    isSending: Boolean,
    isBanned: Boolean = false,
    isDirectE2ee: Boolean = false,
    myKeyFingerprint: String = "",
    peerKeyFingerprint: String? = null,
    safetyNumber: String = "",
    strictPrivateMode: Boolean = false,
    onToggleStrictPrivate: (Boolean) -> Unit = {},
    translatingMessageId: String?,
    quickTranslationState: UiState<TranslationResult>,
    pronunciationState: UiState<PronunciationFeedback>,
    onBack: () -> Unit,
    onChangeTargetLanguage: (String) -> Unit,
    onToggleAutoTranslate: (Boolean) -> Unit,
    onSendMessage: (String) -> Unit,
    onTranslateMessage: (ChatMessage, String) -> Unit,
    onPreviewTranslation: (String, String) -> Unit,
    onClearQuickTranslation: () -> Unit,
    onSavePhrase: (english: String, translated: String, language: String, phonetic: String) -> Unit,
    onEvaluatePronunciation: (language: String, target: String, heard: String) -> Unit,
    onClearPronunciation: () -> Unit,
    onStartVideoCall: (ChatRoom) -> Unit,
    onShareRoom: (ChatRoom) -> Unit = {},
    onReportMessage: (ChatMessage, String) -> Unit = { _, _ -> },
    onStatusMessage: (String) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    var draftText by remember { mutableStateOf("") }
    var showLanguagePicker by remember { mutableStateOf(false) }
    var showSecurityDialog by remember { mutableStateOf(false) }
    var showDualKeypad by remember { mutableStateOf(false) }
    var practiceMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var reportTarget by remember { mutableStateOf<ChatMessage?>(null) }
    val listState = rememberLazyListState()

    // High-clarity natural voice helper (never invents audio for ancient/unknown/sign languages)
    val speaker = remember(context) { NaturalVoiceSpeaker(context) }
    DisposableEffect(speaker) {
        onDispose { speaker.shutdown() }
    }

    fun speak(text: String, languageName: String) {
        speaker.speakDeviceNatural(
            text = text,
            languageName = languageName,
            preferCalmNeutral = false,
            rate = 0.90f,
            onUnavailable = onStatusMessage
        )
    }

    // Voice input for composing English base messages
    val composeSpeechLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) {
            draftText = if (draftText.isBlank()) spoken else "$draftText $spoken"
        }
    }

    val composeMicPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            try {
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak in English to translate to $targetLanguage")
                }
                composeSpeechLauncher.launch(intent)
            } catch (_: Exception) {
                onStatusMessage("Speech recognition is not available on this device.")
            }
        } else {
            onStatusMessage("Microphone permission is needed for voice input.")
        }
    }

    fun launchComposeVoice() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            try {
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak in English to translate to $targetLanguage")
                }
                composeSpeechLauncher.launch(intent)
            } catch (_: Exception) {
                onStatusMessage("Speech recognition is not available on this device.")
            }
        } else {
            composeMicPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        TopAppBar(
            title = {
                Column {
                    Text(
                        text = room.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1
                    )
                    Text(
                        text = when {
                            isDirectE2ee && strictPrivateMode -> "E2EE • Strict Private (No AI)"
                            isDirectE2ee -> "E2EE • English → $targetLanguage"
                            else -> "English → $targetLanguage • Unlimited free"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to chats")
                }
            },
            actions = {
                if (isDirectE2ee) {
                    IconButton(
                        onClick = { showSecurityDialog = true },
                        modifier = Modifier.testTag("chat_security_button")
                    ) {
                        Icon(
                            imageVector = if (strictPrivateMode) Icons.Outlined.VerifiedUser else Icons.Outlined.Lock,
                            contentDescription = "Encryption details and safety number",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                } else {
                    IconButton(
                        onClick = { onShareRoom(room) },
                        modifier = Modifier.testTag("chat_share_room_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = "Share room invite code",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                IconButton(
                    onClick = { onStartVideoCall(room) },
                    modifier = Modifier.testTag("chat_video_button")
                ) {
                    Icon(Icons.Outlined.Videocam, contentDescription = "Start study video room")
                }
                IconButton(
                    onClick = { showLanguagePicker = !showLanguagePicker },
                    modifier = Modifier.testTag("chat_language_button")
                ) {
                    Icon(Icons.Outlined.Translate, contentDescription = "Change translation language")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
        )

        // Instant Translation Options Bar
        AnimatedVisibility(visible = showLanguagePicker) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Translate English base text to:",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Auto", style = MaterialTheme.typography.labelSmall)
                            Spacer(Modifier.width(6.dp))
                            Switch(
                                checked = autoTranslate,
                                onCheckedChange = onToggleAutoTranslate
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(SUPPORTED_LANGUAGES.filter { it.name != "English" }) { lang ->
                            FilterChip(
                                selected = targetLanguage.equals(lang.name, ignoreCase = true),
                                onClick = {
                                    onChangeTargetLanguage(lang.name)
                                    showLanguagePicker = false
                                },
                                label = { Text("${lang.name} (${lang.nativeLabel})") },
                                modifier = Modifier.testTag("chat_lang_chip_${lang.code}")
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = isDirectE2ee) {
            Surface(
                color = if (strictPrivateMode) {
                    MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
                } else {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (strictPrivateMode) Icons.Outlined.VerifiedUser else Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (strictPrivateMode) {
                                "Strict Private ON • Cloud AI paused"
                            } else {
                                "Messages are end-to-end encrypted"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    TextButton(
                        onClick = { showSecurityDialog = true },
                        modifier = Modifier.testTag("chat_verify_keys_button")
                    ) {
                        Text("Verify", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // Messages List
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Ready for real-time translation!",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Type or speak in English below. LinguaLink keeps English as your base text and instantly translates into $targetLanguage with phonetic pronunciation guides.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            } else {
                items(messages, key = { it.id }) { msg ->
                    val isMine = msg.senderId == currentUserId
                    ChatBubble(
                        message = msg,
                        isMine = isMine,
                        currentTargetLang = targetLanguage,
                        isTranslating = translatingMessageId == msg.id,
                        onTranslate = { onTranslateMessage(msg, targetLanguage) },
                        onSpeakEnglish = { speak(msg.englishText, "English") },
                        onSpeakTranslated = {
                            if (msg.translatedText.isNotBlank()) {
                                speak(msg.translatedText, msg.targetLanguage)
                            }
                        },
                        onBookmark = {
                            onSavePhrase(
                                msg.englishText,
                                msg.translatedText.ifBlank { msg.englishText },
                                msg.targetLanguage,
                                msg.pronunciationNote
                            )
                        },
                        onPracticeVoice = {
                            onClearPronunciation()
                            practiceMessage = msg
                        },
                        onReport = { reportTarget = msg }
                    )
                }
            }
        }

        // Instant Translation Preview Card (before sending)
        AnimatedVisibility(visible = quickTranslationState !is UiState.Idle) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        when (quickTranslationState) {
                            is UiState.Loading -> {
                                Text("Translating preview to $targetLanguage...", style = MaterialTheme.typography.labelMedium)
                                Spacer(Modifier.height(4.dp))
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            }
                            is UiState.Success -> {
                                val res = quickTranslationState.data
                                Text(
                                    text = "$targetLanguage preview: ${res.translatedText}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                if (res.phoneticGuide.isNotBlank()) {
                                    Text(
                                        text = res.phoneticGuide,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontStyle = FontStyle.Italic,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                    )
                                }
                            }
                            is UiState.Error -> {
                                Text(
                                    text = quickTranslationState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            UiState.Idle -> {}
                        }
                    }
                    IconButton(onClick = onClearQuickTranslation) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close preview")
                    }
                }
            }
        }

        // Composer Bar
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        IconButton(
                            onClick = { launchComposeVoice() },
                            modifier = Modifier.testTag("chat_voice_input_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Mic,
                                contentDescription = "Speak English message",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        FilterChip(
                            selected = showDualKeypad,
                            enabled = !isBanned,
                            onClick = { showDualKeypad = !showDualKeypad },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Keyboard,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text("$targetLanguage Keypad") },
                            modifier = Modifier.testTag("chat_keypad_toggle_button")
                        )
                        Spacer(Modifier.weight(1f))
                        IconButton(
                            onClick = {
                                if (draftText.isNotBlank()) {
                                    onPreviewTranslation(draftText, targetLanguage)
                                }
                            },
                            enabled = draftText.isNotBlank() && !isBanned,
                            modifier = Modifier.testTag("chat_preview_translate_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Translate,
                                contentDescription = "Preview translation",
                                tint = if (draftText.isNotBlank() && !isBanned) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = draftText,
                            onValueChange = { draftText = it },
                            enabled = !isBanned,
                            placeholder = {
                                Text(
                                    if (isBanned) "Messaging paused (1-week ban)"
                                    else "Type message or use $targetLanguage keypad..."
                                )
                            },
                            maxLines = 3,
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chat_message_input")
                        )
                        IconButton(
                            onClick = {
                                val text = draftText.trim()
                                if (text.isNotEmpty()) {
                                    onSendMessage(text)
                                    draftText = ""
                                    onClearQuickTranslation()
                                }
                            },
                            enabled = draftText.isNotBlank() && !isSending && !isBanned,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(
                                    if (draftText.isNotBlank() && !isSending && !isBanned) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                                .testTag("chat_send_button")
                        ) {
                            if (isSending) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = "Send message",
                                    tint = if (draftText.isNotBlank()) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
                AnimatedVisibility(visible = showDualKeypad && !isBanned) {
                    DualScriptKeypad(
                        languageName = targetLanguage,
                        onInsertText = { draftText += it },
                        onBackspace = { draftText = dropLastUnicodeChar(draftText) },
                        onDismiss = { showDualKeypad = false }
                    )
                }
            }
        }
    }

    // In-Chat Voice Pronunciation Practice Sheet
    practiceMessage?.let { msg ->
        PronunciationPracticeSheet(
            message = msg,
            targetLanguage = msg.targetLanguage.ifBlank { targetLanguage },
            pronunciationState = pronunciationState,
            onSpeakTarget = { speak(msg.translatedText.ifBlank { msg.englishText }, msg.targetLanguage.ifBlank { targetLanguage }) },
            onEvaluate = { heard ->
                onEvaluatePronunciation(
                    msg.targetLanguage.ifBlank { targetLanguage },
                    msg.translatedText.ifBlank { msg.englishText },
                    heard
                )
            },
            onDismiss = {
                practiceMessage = null
                onClearPronunciation()
            },
            onStatusMessage = onStatusMessage
        )
    }

    // Report Explicit Message Dialog
    reportTarget?.let { target ->
        ReportContentDialog(
            title = "Report Message from ${target.senderName}",
            onDismiss = { reportTarget = null },
            onSubmit = { reason ->
                onReportMessage(target, reason)
                reportTarget = null
            }
        )
    }

    // E2EE Security & Safety Number Verification Dialog
    if (showSecurityDialog) {
        AlertDialog(
            onDismissRequest = { showSecurityDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.VerifiedUser,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = { Text("End-to-End Encryption") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Direct messages are encrypted on your device using AES-256-GCM with fresh per-message keys wrapped by hardware-backed Android Keystore RSA-2048-OAEP.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Safety Number",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = safetyNumber.ifBlank { "Waiting for both devices' keys" },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Your key: ${myKeyFingerprint.ifBlank { "Initializing..." }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Partner key: ${peerKeyFingerprint ?: "Not published yet"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "Strict Private (No Cloud AI)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Pauses cloud translation and AI safety scans so plaintext never leaves this device unencrypted.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = strictPrivateMode,
                            onCheckedChange = onToggleStrictPrivate,
                            modifier = Modifier.testTag("strict_private_switch")
                        )
                    }
                    Text(
                        text = "Hardware keys cannot be exported. If you reinstall or switch devices, older encrypted messages cannot be decrypted on the new key.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showSecurityDialog = false },
                    modifier = Modifier.testTag("close_security_dialog_button")
                ) {
                    Text("Done")
                }
            }
        )
    }
}

@Composable
private fun ChatBubble(
    message: ChatMessage,
    isMine: Boolean,
    currentTargetLang: String,
    isTranslating: Boolean,
    onTranslate: () -> Unit,
    onSpeakEnglish: () -> Unit,
    onSpeakTranslated: () -> Unit,
    onBookmark: () -> Unit,
    onPracticeVoice: () -> Unit,
    onReport: () -> Unit
) {
    val containerColor = if (isMine) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val contentColor = if (isMine) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (isMine) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = if (isMine) 20.dp else 6.dp,
                bottomEnd = if (isMine) 6.dp else 20.dp
            ),
            color = containerColor,
            tonalElevation = 1.dp,
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                if (!isMine) {
                    Text(
                        text = message.senderName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(2.dp))
                }

                // English base text
                Text(
                    text = message.englishText,
                    style = MaterialTheme.typography.bodyLarge,
                    fontStyle = if (message.decryptionFailed) FontStyle.Italic else FontStyle.Normal,
                    color = if (message.decryptionFailed) MaterialTheme.colorScheme.error else contentColor
                )

                // Translation block
                if (!message.decryptionFailed && message.translatedText.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text(
                                text = message.targetLanguage.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = message.translatedText,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (message.pronunciationNote.isNotBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = message.pronunciationNote,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontStyle = FontStyle.Italic,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(0.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (message.encrypted) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = "End-to-end encrypted message",
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .size(13.dp),
                            tint = contentColor.copy(alpha = 0.7f)
                        )
                    }
                    if (!message.decryptionFailed) {
                        IconButton(onClick = {
                            if (message.translatedText.isNotBlank()) onSpeakTranslated() else onSpeakEnglish()
                        }) {
                            Icon(
                                Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Listen",
                                modifier = Modifier.size(18.dp),
                                tint = contentColor
                            )
                        }
                        IconButton(onClick = onPracticeVoice) {
                            Icon(
                                Icons.Outlined.Mic,
                                contentDescription = "Practice pronunciation",
                                modifier = Modifier.size(18.dp),
                                tint = contentColor
                            )
                        }
                        IconButton(onClick = onBookmark) {
                            Icon(
                                Icons.Outlined.BookmarkAdd,
                                contentDescription = "Save phrase",
                                modifier = Modifier.size(18.dp),
                                tint = contentColor
                            )
                        }
                    }
                    if (!isMine) {
                        IconButton(
                            onClick = onReport,
                            modifier = Modifier.testTag("report_message_${message.id}")
                        ) {
                            Icon(
                                Icons.Outlined.Flag,
                                contentDescription = "Report explicit message",
                                modifier = Modifier.size(17.dp),
                                tint = contentColor.copy(alpha = 0.78f)
                            )
                        }
                    }
                    if (!message.decryptionFailed) {
                        if (isTranslating) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else if (message.translatedText.isBlank() || !message.targetLanguage.equals(currentTargetLang, true)) {
                            TextButton(onClick = onTranslate) {
                                Icon(Icons.Outlined.Translate, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(currentTargetLang, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PronunciationPracticeSheet(
    message: ChatMessage,
    targetLanguage: String,
    pronunciationState: UiState<PronunciationFeedback>,
    onSpeakTarget: () -> Unit,
    onEvaluate: (String) -> Unit,
    onDismiss: () -> Unit,
    onStatusMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val phraseToPractice = message.translatedText.ifBlank { message.englishText }
    var heardInput by remember { mutableStateOf("") }

    val speechLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) {
            heardInput = spoken
            onEvaluate(spoken)
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            try {
                val localeTag = findLanguageOption(targetLanguage).localeTag
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Say: $phraseToPractice")
                }
                speechLauncher.launch(intent)
            } catch (_: Exception) {
                onStatusMessage("Speech recognition unavailable on this device.")
            }
        } else {
            onStatusMessage("Microphone permission denied.")
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text("Pronunciation Practice ($targetLanguage)", style = MaterialTheme.typography.titleMedium)
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(phraseToPractice, style = MaterialTheme.typography.titleLarge)
                    if (message.pronunciationNote.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            message.pronunciationNote,
                            style = MaterialTheme.typography.bodySmall,
                            fontStyle = FontStyle.Italic
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    TextButton(onClick = onSpeakTarget) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Listen to Native Audio")
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                androidx.compose.material3.Button(
                    onClick = {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            try {
                                val localeTag = findLanguageOption(targetLanguage).localeTag
                                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
                                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Say: $phraseToPractice")
                                }
                                speechLauncher.launch(intent)
                            } catch (_: Exception) {
                                onStatusMessage("Speech recognition unavailable on this device.")
                            }
                        } else {
                            permLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.Mic, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Speak & Score")
                }
            }

            OutlinedTextField(
                value = heardInput,
                onValueChange = { heardInput = it },
                label = { Text("Or type what you pronounced") },
                trailingIcon = {
                    IconButton(
                        onClick = { if (heardInput.isNotBlank()) onEvaluate(heardInput) },
                        enabled = heardInput.isNotBlank()
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Evaluate")
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            when (pronunciationState) {
                is UiState.Loading -> LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                is UiState.Success -> {
                    val fb = pronunciationState.data
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "${fb.score}% • ${fb.verdict}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text("Heard: \"${fb.heardText}\"", style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(4.dp))
                            Text(fb.tip, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                is UiState.Error -> {
                    Text(pronunciationState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                UiState.Idle -> {}
            }
        }
    }
}
