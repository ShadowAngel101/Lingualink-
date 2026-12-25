package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ARCHITECT_GREETING
import com.example.data.ArchitectChatMessage
import com.example.data.ArchitectFlashcard
import com.example.data.ArchitectVoiceTurnResult
import com.example.data.LanguageCategory
import com.example.data.PracticeMistake
import com.example.data.UiState
import com.example.data.findLanguageOption
import com.example.ui.components.ArchitectBrushUpMode
import com.example.ui.components.ArchitectFlashcardsMode
import com.example.ui.components.ArchitectSpeakingMode
import com.example.ui.components.LanguagePickerDialog
import com.example.util.NaturalVoiceSpeaker
import com.example.util.VoiceRecordingAnalysis

enum class ArchitectGameMode {
    WELCOME,
    FLASHCARDS,
    SPEAKING,
    BRUSH_UP
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArchitectGameScreen(
    activeLanguage: String,
    flashcardsState: UiState<List<ArchitectFlashcard>>,
    messages: List<ArchitectChatMessage>,
    mistakes: List<PracticeMistake>,
    brushUpFeedback: ArchitectVoiceTurnResult?,
    isBusy: Boolean,
    errorMessage: String?,
    onChangeLanguage: (String) -> Unit,
    onLoadFlashcards: (language: String, topic: String) -> Unit,
    onDeckMastered: (language: String, topic: String, count: Int) -> Unit,
    onSendMessage: (String) -> Unit,
    onSubmitVoiceClip: (VoiceRecordingAnalysis, focusPhrase: String, onReplyReady: (String) -> Unit) -> Unit,
    onMarkMistakePracticed: (String) -> Unit,
    onClearAllMistakes: () -> Unit,
    onClearBrushUpFeedback: () -> Unit,
    onLoadSavedMistakes: () -> Unit,
    onResetSession: () -> Unit,
    onDismissError: () -> Unit,
    onSynthesizeSpeech: (text: String, languageName: String, calmArchivistTone: Boolean, onReady: (ByteArray) -> Unit, onFallback: () -> Unit) -> Unit,
    onStatusMessage: (String) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var mode by remember { mutableStateOf(ArchitectGameMode.WELCOME) }
    var showLanguagePicker by remember { mutableStateOf(false) }
    var showWrapUpDialog by remember { mutableStateOf(false) }
    var voiceEnabled by remember { mutableStateOf(true) }
    var greetedOnOpen by remember { mutableStateOf(false) }

    fun handleBackAction() {
        if (mode == ArchitectGameMode.SPEAKING && mistakes.isNotEmpty() && messages.size > 1) {
            showWrapUpDialog = true
        } else if (mode != ArchitectGameMode.WELCOME) {
            mode = ArchitectGameMode.WELCOME
        } else {
            onClose()
        }
    }

    BackHandler { handleBackAction() }

    val speaker = remember(context) { NaturalVoiceSpeaker(context) }

    DisposableEffect(speaker) {
        onDispose { speaker.shutdown() }
    }

    fun speakEnglishLine(text: String) {
        if (!voiceEnabled) return
        onSynthesizeSpeech(
            text,
            "English",
            true,
            { bytes -> if (voiceEnabled) speaker.playNeuralPcm(scope, bytes) },
            { if (voiceEnabled) speaker.speakEnglishNatural(text, preferCalmNeutral = true) }
        )
    }

    fun speakTargetLanguage(text: String, languageName: String) {
        if (!speaker.isSpokenAllowed(languageName)) {
            onStatusMessage("No verified spoken audio is available for $languageName — we won't invent a spoken voice.")
            return
        }
        onSynthesizeSpeech(
            text,
            languageName,
            false,
            { bytes -> speaker.playNeuralPcm(scope, bytes) },
            {
                speaker.speakDeviceNatural(
                    text = text,
                    languageName = languageName,
                    preferCalmNeutral = false,
                    rate = 0.90f,
                    onUnavailable = onStatusMessage
                )
            }
        )
    }

    // Ensure every time the player opens the Game section, The Architect greets them cleanly
    LaunchedEffect(Unit) {
        onResetSession()
        onLoadSavedMistakes()
        if (voiceEnabled && !greetedOnOpen) {
            greetedOnOpen = true
            speakEnglishLine(ARCHITECT_GREETING)
        }
    }

    val langInfo = remember(activeLanguage) { findLanguageOption(activeLanguage) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                navigationIcon = {
                    IconButton(
                        onClick = { handleBackAction() },
                        modifier = Modifier.testTag("architect_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = if (mode != ArchitectGameMode.WELCOME) "Back to Archive entrance" else "Close Archive Game"
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "The Architect",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Keeper of Languages • $activeLanguage",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            voiceEnabled = !voiceEnabled
                            if (!voiceEnabled) speaker.stop()
                        },
                        modifier = Modifier.testTag("architect_voice_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (voiceEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                            contentDescription = if (voiceEnabled) "Mute Architect voice" else "Enable Architect voice",
                            tint = if (voiceEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (mode == ArchitectGameMode.SPEAKING) {
                        IconButton(
                            onClick = {
                                onResetSession()
                                speakEnglishLine(ARCHITECT_GREETING)
                            },
                            modifier = Modifier.testTag("architect_reset_session_button")
                        ) {
                            Icon(Icons.Outlined.Refresh, contentDescription = "Restart conversation")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
        ) {
            // Compact Language + Mode switcher strip
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    FilterChip(
                        selected = mode == ArchitectGameMode.FLASHCARDS,
                        onClick = { mode = ArchitectGameMode.FLASHCARDS },
                        leadingIcon = { Icon(Icons.Outlined.Style, null, Modifier.size(16.dp)) },
                        label = { Text("Flashcards") },
                        modifier = Modifier.testTag("architect_mode_flashcards")
                    )
                    FilterChip(
                        selected = mode == ArchitectGameMode.SPEAKING,
                        onClick = { mode = ArchitectGameMode.SPEAKING },
                        leadingIcon = { Icon(Icons.Outlined.RecordVoiceOver, null, Modifier.size(16.dp)) },
                        label = { Text("Speak") },
                        modifier = Modifier.testTag("architect_mode_speaking")
                    )
                    if (mistakes.isNotEmpty() || mode == ArchitectGameMode.BRUSH_UP) {
                        FilterChip(
                            selected = mode == ArchitectGameMode.BRUSH_UP,
                            onClick = { mode = ArchitectGameMode.BRUSH_UP },
                            leadingIcon = { Icon(Icons.Outlined.GraphicEq, null, Modifier.size(16.dp)) },
                            label = { Text("Brush Up (${mistakes.size})") },
                            modifier = Modifier.testTag("architect_mode_brush_up")
                        )
                    }
                    TextButton(
                        onClick = { showLanguagePicker = true },
                        modifier = Modifier.testTag("architect_change_language_button")
                    ) {
                        Icon(Icons.Outlined.Language, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(activeLanguage, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            when (mode) {
                ArchitectGameMode.WELCOME -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Portrait hero frame of The Architect (white cloak, black lining, book & quill)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(360.dp)
                                .clip(RoundedCornerShape(28.dp))
                                .border(
                                    width = 1.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(28.dp)
                                )
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_architect_bookkeeper_1797971415904),
                                contentDescription = "The Architect, an ageless bookkeeper wearing a white cloak with black lining, holding an open book and feather quill",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colorStops = arrayOf(
                                                0.0f to Color.Transparent,
                                                0.52f to Color.Transparent,
                                                1.0f to Color(0xE60B171A)
                                            )
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    color = Color.White.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = "THE ARCHITECT • BOOKKEEPER",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFF6E7C1),
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Text(
                                    text = "\"$ARCHITECT_GREETING\"",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontStyle = FontStyle.Italic,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                                TextButton(
                                    onClick = { speakEnglishLine(ARCHITECT_GREETING) },
                                    modifier = Modifier.testTag("architect_replay_greeting_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = null,
                                        tint = Color(0xFFF6E7C1),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Hear greeting", color = Color(0xFFF6E7C1))
                                }
                            }
                        }

                        // Selected Language card
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Selected Language",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${langInfo.name} (${langInfo.scriptName})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                TextButton(
                                    onClick = { showLanguagePicker = true },
                                    modifier = Modifier.testTag("architect_welcome_pick_language")
                                ) {
                                    Text("Change")
                                }
                            }
                        }

                        Text(
                            text = "Choose how to begin:",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )

                        // Mode 1: Flashcards
                        Card(
                            onClick = { mode = ArchitectGameMode.FLASHCARDS },
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("architect_start_flashcards_card")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(18.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Style,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Flashcards",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Flip cards in $activeLanguage with real Kanji/Hanzi/Hanja, writing tips, and honest spoken-sound notes.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // Mode 2: Speak Back & Forth with The Architect
                        Card(
                            onClick = { mode = ArchitectGameMode.SPEAKING },
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("architect_start_speaking_card")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(18.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.secondary)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.RecordVoiceOver,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondary
                                    )
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Speak with The Architect",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Talk back and forth aloud or by typing—with the Dual Learning Keypad and Writing Pad built right in.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (mistakes.isNotEmpty()) {
                            Card(
                                onClick = { mode = ArchitectGameMode.BRUSH_UP },
                                shape = RoundedCornerShape(22.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.78f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("architect_welcome_brush_up_card")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(18.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.tertiary)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.GraphicEq,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onTertiary
                                        )
                                    }
                                    Spacer(Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Brush Up on Mistakes (${mistakes.size})",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Revisit saved gentle pitch & syllable cues from your past sessions at your own pace.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = "Accuracy promise: The Architect never invents words, characters, or spoken sounds. If no spoken record survives for a language, you'll be told honestly.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                    }
                }

                ArchitectGameMode.FLASHCARDS -> {
                    ArchitectFlashcardsMode(
                        languageName = activeLanguage,
                        flashcardsState = flashcardsState,
                        onGenerateDeck = { topic -> onLoadFlashcards(activeLanguage, topic) },
                        onDeckMastered = { topic, count -> onDeckMastered(activeLanguage, topic, count) },
                        onSpeak = { text, spokenKnown ->
                            if (!spokenKnown) {
                                onStatusMessage("No attested spoken record exists for this $activeLanguage entry — we won't invent a sound.")
                            } else {
                                speakTargetLanguage(text, activeLanguage)
                            }
                        }
                    )
                }

                ArchitectGameMode.SPEAKING -> {
                    ArchitectSpeakingMode(
                        languageName = activeLanguage,
                        messages = messages,
                        isBusy = isBusy,
                        errorMessage = errorMessage,
                        voiceEnabled = voiceEnabled,
                        savedMistakeCount = mistakes.size,
                        onSendMessage = onSendMessage,
                        onSubmitVoiceClip = { analysis ->
                            onSubmitVoiceClip(analysis, "") { reply ->
                                if (voiceEnabled) {
                                    val lang = findLanguageOption(activeLanguage)
                                    if (lang.category != LanguageCategory.ANCIENT_DEAD && lang.code != "und" && lang.code != "ase") {
                                        speakEnglishLine(reply)
                                    }
                                }
                            }
                        },
                        onOpenBrushUp = { mode = ArchitectGameMode.BRUSH_UP },
                        onDismissError = onDismissError,
                        onSpeakArchitectReply = { replyText ->
                            if (voiceEnabled) {
                                val lang = findLanguageOption(activeLanguage)
                                if (lang.category == LanguageCategory.ANCIENT_DEAD || lang.code == "und" || lang.code == "ase") {
                                    onStatusMessage("The Architect won't synthesize a fake spoken voice for $activeLanguage.")
                                } else {
                                    speakEnglishLine(replyText)
                                }
                            }
                        },
                        onStatusMessage = onStatusMessage
                    )
                }

                ArchitectGameMode.BRUSH_UP -> {
                    ArchitectBrushUpMode(
                        mistakes = mistakes,
                        isBusy = isBusy,
                        retryFeedback = brushUpFeedback,
                        onSpeakTarget = { text, lang, spokenKnown ->
                            if (!spokenKnown) {
                                onStatusMessage("No attested spoken record exists for this $lang entry — we won't invent a sound.")
                            } else {
                                speakTargetLanguage(text, lang)
                            }
                        },
                        onRetryRecording = { mistake, analysis ->
                            onSubmitVoiceClip(analysis, mistake.targetPhrase) { reply ->
                                if (voiceEnabled && mistake.spokenKnown) {
                                    speakEnglishLine(reply)
                                }
                            }
                        },
                        onMarkPracticed = onMarkMistakePracticed,
                        onClearAll = onClearAllMistakes,
                        onClearFeedback = onClearBrushUpFeedback,
                        onReturnToSpeaking = { mode = ArchitectGameMode.SPEAKING },
                        onStatusMessage = onStatusMessage
                    )
                }
            }
        }
    }

    if (showWrapUpDialog) {
        AlertDialog(
            onDismissRequest = { showWrapUpDialog = false },
            title = { Text("Nice practice session!") },
            text = {
                Text("The Architect quietly noted ${mistakes.size} gentle pitch & pronunciation cue(s) so you could keep your flow. Would you like to brush up on them now or save them for later?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showWrapUpDialog = false
                        mode = ArchitectGameMode.BRUSH_UP
                    },
                    modifier = Modifier.testTag("wrap_up_brush_up_now")
                ) {
                    Text("Brush Up Now")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showWrapUpDialog = false
                        mode = ArchitectGameMode.WELCOME
                    },
                    modifier = Modifier.testTag("wrap_up_save_later")
                ) {
                    Text("Save for Later")
                }
            }
        )
    }

    if (showLanguagePicker) {
        LanguagePickerDialog(
            selectedLanguage = activeLanguage,
            includeEnglish = true,
            onSelect = onChangeLanguage,
            onDismiss = { showLanguagePicker = false }
        )
    }
}
