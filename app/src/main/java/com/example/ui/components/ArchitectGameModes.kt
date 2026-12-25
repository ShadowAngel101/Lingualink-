package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.ARCHITECT_TOPICS
import com.example.data.ArchitectChatMessage
import com.example.data.ArchitectFlashcard
import com.example.data.LanguageCategory
import com.example.data.UiState
import com.example.data.findLanguageOption
import com.example.util.VoicePitchAnalyzer
import com.example.util.VoiceRecordingAnalysis
import kotlinx.coroutines.launch

@Composable
fun ArchitectFlashcardsMode(
    languageName: String,
    flashcardsState: UiState<List<ArchitectFlashcard>>,
    onGenerateDeck: (topic: String) -> Unit,
    onDeckMastered: (topic: String, count: Int) -> Unit,
    onSpeak: (text: String, spokenKnown: Boolean) -> Unit
) {
    var selectedTopic by remember { mutableStateOf(ARCHITECT_TOPICS.first()) }
    val queue = remember { mutableStateListOf<ArchitectFlashcard>() }
    var masteredCount by remember { mutableIntStateOf(0) }
    var totalCount by remember { mutableIntStateOf(0) }
    var isFlipped by remember { mutableStateOf(false) }
    var showComplete by remember { mutableStateOf(false) }

    val flipRotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = tween(durationMillis = 360),
        label = "flashcard_flip"
    )

    LaunchedEffect(flashcardsState) {
        if (flashcardsState is UiState.Success) {
            queue.clear()
            queue.addAll(flashcardsState.data)
            totalCount = flashcardsState.data.size
            masteredCount = 0
            isFlipped = false
            showComplete = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Pick a topic for $languageName flashcards:",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ARCHITECT_TOPICS) { topic ->
                FilterChip(
                    selected = selectedTopic == topic,
                    onClick = { selectedTopic = topic },
                    label = { Text(topic) },
                    modifier = Modifier.testTag("architect_topic_${topic.lowercase().replace(" ", "_")}")
                )
            }
        }
        Button(
            onClick = { onGenerateDeck(selectedTopic) },
            enabled = flashcardsState !is UiState.Loading,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("architect_generate_deck_button")
        ) {
            Icon(Icons.Outlined.AutoAwesome, null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(if (totalCount > 0) "Draw New $languageName Deck" else "Draw $languageName Flashcards")
        }

        when (flashcardsState) {
            is UiState.Idle -> {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_architect_bookkeeper_1797971415904),
                            contentDescription = "The Architect",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                        )
                        Text(
                            text = "The Architect's Flashcard Table",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Choose any topic above and tap Draw Flashcards. Missed cards circle back until you master them all.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            is UiState.Loading -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator()
                        Text(
                            text = "The Architect is inscribing verified $languageName cards…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            is UiState.Error -> {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = flashcardsState.message,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            is UiState.Success -> {
                if (showComplete || queue.isEmpty()) {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = "Volume Mastered!",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "You mastered all $totalCount $languageName cards in $selectedTopic.",
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = { onGenerateDeck(selectedTopic) },
                                modifier = Modifier.testTag("architect_deck_again_button")
                            ) {
                                Icon(Icons.Outlined.Refresh, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Draw Another Deck")
                            }
                        }
                    }
                } else {
                    val card = queue.first()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Mastered $masteredCount of $totalCount",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${queue.size} remaining",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LinearProgressIndicator(
                        progress = { if (totalCount == 0) 0f else masteredCount.toFloat() / totalCount.toFloat() },
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Flipping flashcard
                    Card(
                        shape = RoundedCornerShape(26.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (flipRotation <= 90f) {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            }
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 250.dp)
                            .graphicsLayer {
                                rotationY = flipRotation
                                cameraDistance = 12f * density
                            }
                            .clickable { isFlipped = !isFlipped }
                            .testTag("architect_flashcard_surface")
                    ) {
                        if (flipRotation <= 90f) {
                            // Front face
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 250.dp)
                                    .padding(22.dp)
                            ) {
                                Text(
                                    text = "$languageName • $selectedTopic",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.height(14.dp))
                                Text(
                                    text = card.frontScript,
                                    fontSize = 30.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 38.sp
                                )
                                Spacer(Modifier.height(12.dp))
                                if (card.readingOrPhonetic.isNotBlank()) {
                                    Text(
                                        text = card.readingOrPhonetic,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontStyle = FontStyle.Italic,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                Spacer(Modifier.height(16.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.TouchApp, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "Tap to reveal meaning & writing guide",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            // Back face (counter-rotated so text is readable)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 250.dp)
                                    .graphicsLayer { rotationY = 180f }
                                    .padding(22.dp)
                            ) {
                                Text(
                                    text = "Meaning",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.75f)
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = card.englishMeaning,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                if (card.scriptDetail.isNotBlank()) {
                                    Spacer(Modifier.height(12.dp))
                                    Text(
                                        text = card.scriptDetail,
                                        style = MaterialTheme.typography.bodySmall,
                                        textAlign = TextAlign.Center,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                                if (card.writingTip.isNotBlank()) {
                                    Spacer(Modifier.height(10.dp))
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
                                    ) {
                                        Text(
                                            text = "Writing: ${card.writingTip}",
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Listen + Study Again / Got It controls
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = { onSpeak(card.frontScript, card.spokenKnown) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("architect_card_listen_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (card.spokenKnown) "Listen" else "No Audio")
                        }
                        OutlinedButton(
                            onClick = {
                                val current = queue.removeAt(0)
                                queue.add(current)
                                isFlipped = false
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("architect_card_retry_button")
                        ) {
                            Icon(Icons.Outlined.Replay, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Again")
                        }
                        Button(
                            onClick = {
                                queue.removeAt(0)
                                masteredCount++
                                isFlipped = false
                                if (queue.isEmpty()) {
                                    showComplete = true
                                    onDeckMastered(selectedTopic, totalCount)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("architect_card_got_it_button")
                        ) {
                            Text("Got It")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ArchitectSpeakingMode(
    languageName: String,
    messages: List<ArchitectChatMessage>,
    isBusy: Boolean,
    errorMessage: String?,
    voiceEnabled: Boolean,
    savedMistakeCount: Int = 0,
    onSendMessage: (String) -> Unit,
    onSubmitVoiceClip: (VoiceRecordingAnalysis) -> Unit,
    onOpenBrushUp: () -> Unit = {},
    onDismissError: () -> Unit,
    onSpeakArchitectReply: (String) -> Unit,
    onStatusMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var draft by remember { mutableStateOf("") }
    var showDualKeypad by remember { mutableStateOf(false) }
    var showWritingPad by remember { mutableStateOf(false) }
    var isRecording by remember { mutableStateOf(false) }
    var stopRequested by remember { mutableStateOf(false) }
    var liveLevel by remember { mutableFloatStateOf(0f) }
    val listState = rememberLazyListState()
    val langInfo = remember(languageName) { findLanguageOption(languageName) }

    // Scroll to newest line as The Architect writes with quill
    val lastLen = messages.lastOrNull()?.text?.length ?: 0
    LaunchedEffect(messages.size, lastLen) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    fun startVoiceCapture() {
        if (isRecording || isBusy) return
        stopRequested = false
        isRecording = true
        scope.launch {
            val res = VoicePitchAnalyzer.recordAndAnalyze(
                shouldStop = { stopRequested },
                onLevelUpdate = { liveLevel = it }
            )
            isRecording = false
            liveLevel = 0f
            res.onSuccess { analysis ->
                onSubmitVoiceClip(analysis)
            }.onFailure { err ->
                onStatusMessage(err.message ?: "Could not record audio.")
            }
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startVoiceCapture()
        } else {
            onStatusMessage("Microphone permission is needed to speak with The Architect.")
        }
    }

    fun toggleSpeakRecording() {
        if (isRecording) {
            stopRequested = true
            return
        }
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            startVoiceCapture()
        } else {
            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val quickPrompts = remember(languageName) {
        listOf(
            "Teach me a greeting in $languageName",
            "Let's practice a simple dialogue",
            "Show me real writing strokes for $languageName"
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Optional Writing Pad drawer
        AnimatedVisibility(visible = showWritingPad) {
            WritingPracticeCanvas(
                scriptLabel = "${langInfo.name} • ${langInfo.scriptName}",
                initialTraceText = langInfo.greeting.take(12),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
            )
        }

        // Back-and-forth dialogue stream
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                val isUser = msg.isUser
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (!isUser) {
                        Image(
                            painter = painterResource(id = R.drawable.img_architect_bookkeeper_1797971415904),
                            contentDescription = "The Architect",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Surface(
                        shape = RoundedCornerShape(
                            topStart = if (isUser) 18.dp else 4.dp,
                            topEnd = if (isUser) 4.dp else 18.dp,
                            bottomStart = 18.dp,
                            bottomEnd = 18.dp
                        ),
                        color = if (isUser) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        modifier = Modifier.widthIn(max = 290.dp)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            if (msg.text.isEmpty() && msg.isStreaming) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "Writing with quill…",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                                if (isUser && msg.pitchContour.size >= 2) {
                                    Spacer(Modifier.height(6.dp))
                                    PitchContourWave(
                                        points = msg.pitchContour,
                                        lineColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(22.dp)
                                    )
                                    if (msg.pitchSummary.isNotBlank()) {
                                        Text(
                                            text = msg.pitchSummary,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                                        )
                                    }
                                }
                                if (!isUser && !msg.isStreaming && voiceEnabled) {
                                    Row(
                                        horizontalArrangement = Arrangement.End,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        IconButton(
                                            onClick = { onSpeakArchitectReply(msg.text) },
                                            modifier = Modifier.testTag("architect_speak_${msg.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                                contentDescription = "Hear The Architect's reply",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (messages.size <= 1) {
                item {
                    Spacer(Modifier.height(4.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickPrompts.forEachIndexed { idx, prompt ->
                            AssistChip(
                                onClick = { onSendMessage(prompt) },
                                label = { Text(prompt) },
                                modifier = Modifier.testTag("architect_prompt_$idx")
                            )
                        }
                    }
                }
            }
        }

        if (!errorMessage.isNullOrBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                ) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismissError) {
                        Icon(Icons.Outlined.Close, contentDescription = "Dismiss error", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Bottom composer with Mic, Dual Keypad, Writing Pad, Text Input, Send
        Surface(
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (isRecording) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = { liveLevel },
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "Listening to your voice & pitch… tap Stop when done.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    FilterChip(
                        selected = showDualKeypad,
                        onClick = { showDualKeypad = !showDualKeypad },
                        leadingIcon = { Icon(Icons.Outlined.Keyboard, null, Modifier.size(16.dp)) },
                        label = { Text("Keypad") },
                        modifier = Modifier.testTag("architect_keypad_toggle_button")
                    )
                    FilterChip(
                        selected = showWritingPad,
                        onClick = { showWritingPad = !showWritingPad },
                        leadingIcon = { Icon(Icons.Outlined.Draw, null, Modifier.size(16.dp)) },
                        label = { Text("Write") },
                        modifier = Modifier.testTag("architect_write_toggle_button")
                    )
                    if (savedMistakeCount > 0) {
                        AssistChip(
                            onClick = onOpenBrushUp,
                            label = { Text("Brush Up ($savedMistakeCount)") },
                            modifier = Modifier.testTag("architect_inline_brush_up")
                        )
                    }
                    AssistChip(
                        onClick = { toggleSpeakRecording() },
                        enabled = !isBusy,
                        leadingIcon = {
                            Icon(
                                imageVector = if (isRecording) Icons.Outlined.Stop else Icons.Outlined.Mic,
                                contentDescription = null,
                                tint = if (isRecording) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(if (isRecording) "Stop" else "Speak") },
                        modifier = Modifier.testTag("architect_mic_button")
                    )
                }

                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(start = 10.dp, end = 10.dp, bottom = 10.dp)
                ) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { if (it.length <= 600) draft = it },
                        placeholder = { Text("Reply or ask The Architect…") },
                        maxLines = 4,
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("architect_message_input")
                    )
                    FilledIconButton(
                        onClick = {
                            val text = draft.trim()
                            if (text.isNotEmpty()) {
                                draft = ""
                                onSendMessage(text)
                            }
                        },
                        enabled = draft.isNotBlank() && !isBusy,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("architect_send_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                        } else {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send to The Architect")
                        }
                    }
                }

                AnimatedVisibility(visible = showDualKeypad) {
                    DualScriptKeypad(
                        languageName = languageName,
                        onInsertText = { ch -> if (draft.length + ch.length <= 600) draft += ch },
                        onBackspace = { draft = dropLastUnicodeChar(draft) },
                        onDismiss = { showDualKeypad = false }
                    )
                }
            }
        }
    }
}
