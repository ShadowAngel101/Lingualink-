package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import coil.compose.AsyncImage
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CallEnd
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.HistoryEdu
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.VideocamOff
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.ChatRoom
import com.example.data.LanguageCategory
import com.example.data.PronunciationFeedback
import com.example.data.QuizQuestion
import com.example.data.STARTER_PRONUNCIATION_PHRASES
import com.example.data.SUPPORTED_LANGUAGES
import com.example.data.SavedPhrase
import com.example.data.UiState
import com.example.data.findLanguageOption
import com.example.ui.components.LanguagePickerDialog
import com.example.ui.components.LanguageTagPill
import com.example.ui.components.LinguaAvatar
import com.example.util.NaturalVoiceSpeaker

@Composable
fun LearnScreen(
    videoRooms: List<ChatRoom>,
    savedPhrasesState: UiState<List<SavedPhrase>>,
    quizState: UiState<List<QuizQuestion>>,
    pronunciationState: UiState<PronunciationFeedback>,
    activeVideoRoom: ChatRoom?,
    defaultLanguage: String,
    onLoadQuiz: (language: String, difficulty: String) -> Unit,
    onQuizCompleted: (language: String, score: Int, total: Int) -> Unit,
    onEvaluatePronunciation: (language: String, target: String, heard: String) -> Unit,
    onDeletePhrase: (String) -> Unit,
    onJoinVideoRoom: (ChatRoom) -> Unit,
    onLeaveVideoRoom: () -> Unit,
    onOpenRoomChat: (ChatRoom) -> Unit,
    onStatusMessage: (String) -> Unit,
    onOpenAiAssistant: () -> Unit = {},
    onOpenAncientScholar: () -> Unit = {},
    onOpenArchitectGame: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedSection by remember { mutableIntStateOf(0) } // 0=Video Rooms, 1=Quizzes, 2=Voice Lab, 3=Phrasebook
    val context = LocalContext.current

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

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                onClick = onOpenArchitectGame,
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.78f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("learn_architect_game_card")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(14.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_architect_bookkeeper_1797971415904),
                        contentDescription = "The Architect, bookkeeper in a white cloak with black lining holding a book and quill",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(62.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(
                                imageVector = Icons.Outlined.SportsEsports,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "THE ARCHITECT • GAME",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Bookkeeper's Language Archive",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Flashcards & back-and-forth speaking practice for any language.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "Play Architect Game",
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
        item {
            Card(
                onClick = onOpenAiAssistant,
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("learn_ai_tutor_card")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Lingua Guide AI Tutor",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Learn any language on Earth (${SUPPORTED_LANGUAGES.size}+ listed or custom) & find study groups.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "Open AI Tutor",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
        item {
            Card(
                onClick = onOpenAncientScholar,
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("learn_ancient_scholar_card")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.HistoryEdu,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Archive Scholar AI • Ancient & Lost",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Study & write Sanskrit, Egyptian, Cuneiform, Old Norse, Maya, Gothic & more.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "Open Archive Scholar AI",
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                }
            }
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = false,
                        onClick = onOpenArchitectGame,
                        leadingIcon = { Icon(Icons.Outlined.SportsEsports, null, Modifier.size(16.dp)) },
                        label = { Text("Game") },
                        modifier = Modifier.testTag("learn_tab_game")
                    )
                }
                item {
                    FilterChip(
                        selected = selectedSection == 0,
                        onClick = { selectedSection = 0 },
                        leadingIcon = { Icon(Icons.Outlined.Videocam, null, Modifier.size(16.dp)) },
                        label = { Text("Video Rooms") },
                        modifier = Modifier.testTag("learn_tab_video")
                    )
                }
                item {
                    FilterChip(
                        selected = selectedSection == 1,
                        onClick = { selectedSection = 1 },
                        leadingIcon = { Icon(Icons.Outlined.Quiz, null, Modifier.size(16.dp)) },
                        label = { Text("Quizzes") },
                        modifier = Modifier.testTag("learn_tab_quizzes")
                    )
                }
                item {
                    FilterChip(
                        selected = selectedSection == 2,
                        onClick = { selectedSection = 2 },
                        leadingIcon = { Icon(Icons.Outlined.RecordVoiceOver, null, Modifier.size(16.dp)) },
                        label = { Text("Voice Lab") },
                        modifier = Modifier.testTag("learn_tab_voice")
                    )
                }
                item {
                    FilterChip(
                        selected = selectedSection == 3,
                        onClick = { selectedSection = 3 },
                        leadingIcon = { Icon(Icons.Outlined.BookmarkBorder, null, Modifier.size(16.dp)) },
                        label = { Text("Phrasebook") },
                        modifier = Modifier.testTag("learn_tab_phrases")
                    )
                }
            }
        }

        when (selectedSection) {
            0 -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(24.dp))
                    ) {
                        AsyncImage(
                            model = R.drawable.img_video_room_art,
                            contentDescription = "Free language exchange video study table",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(16.dp)
                        ) {
                            Text(
                                text = "Free Study Video Rooms",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Text(
                                text = "Join 1-on-1 or group tables with live translated captions",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }
                }

                items(videoRooms, key = { it.id }) { room ->
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LanguageTagPill(language = room.language, isAccent = true)
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFF22C55E).copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = "${room.videoActiveCount.coerceAtLeast(1)} active • FREE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF15803D),
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(room.title, style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                room.topic.ifBlank { "Practice speaking together with zero time limits." },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onJoinVideoRoom(room) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("join_video_${room.id}")
                                ) {
                                    Icon(Icons.Outlined.Videocam, null, Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Join Video")
                                }
                                OutlinedButton(
                                    onClick = { onOpenRoomChat(room) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Room Chat")
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                item {
                    QuizSection(
                        defaultLanguage = defaultLanguage,
                        quizState = quizState,
                        onGenerate = onLoadQuiz,
                        onCompleted = onQuizCompleted
                    )
                }
            }

            2 -> {
                item {
                    VoiceLabSection(
                        pronunciationState = pronunciationState,
                        onSpeak = { text, lang -> speak(text, lang) },
                        onEvaluate = onEvaluatePronunciation,
                        onStatusMessage = onStatusMessage
                    )
                }
            }

            3 -> {
                val phrases = (savedPhrasesState as? UiState.Success)?.data.orEmpty()
                if (phrases.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Outlined.BookmarkBorder, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
                                Spacer(Modifier.height(8.dp))
                                Text("Your offline phrasebook is empty", style = MaterialTheme.typography.titleSmall)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Tap the bookmark icon on any chat message to review translations offline.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(phrases, key = { it.id }) { phrase ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    LanguageTagPill(language = phrase.targetLanguage)
                                    Spacer(Modifier.height(6.dp))
                                    Text(phrase.englishText, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        phrase.translatedText,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (phrase.phoneticHint.isNotBlank()) {
                                        Text(
                                            phrase.phoneticHint,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontStyle = FontStyle.Italic,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(onClick = { speak(phrase.translatedText, phrase.targetLanguage) }) {
                                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Speak phrase")
                                }
                                IconButton(onClick = { onDeletePhrase(phrase.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete phrase")
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }

    activeVideoRoom?.let { room ->
        VideoStudyRoomSheet(
            room = room,
            onLeave = onLeaveVideoRoom,
            onOpenChat = {
                onLeaveVideoRoom()
                onOpenRoomChat(room)
            },
            onStatusMessage = onStatusMessage
        )
    }
}

@Composable
private fun QuizSection(
    defaultLanguage: String,
    quizState: UiState<List<QuizQuestion>>,
    onGenerate: (String, String) -> Unit,
    onCompleted: (String, Int, Int) -> Unit
) {
    var quizLang by remember { mutableStateOf(if (defaultLanguage == "English") "Spanish" else defaultLanguage) }
    var difficulty by remember { mutableStateOf("Beginner") }
    var currentIndex by remember { mutableIntStateOf(0) }
    var selectedAnswer by remember { mutableStateOf<Int?>(null) }
    var score by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }
    var showLanguagePicker by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf<LanguageCategory?>(null) }
    val quizLanguages = remember(selectedCategory) {
        SUPPORTED_LANGUAGES.filter {
            it.name != "English" && (selectedCategory == null || it.category == selectedCategory)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Interactive Language Quiz", style = MaterialTheme.typography.titleMedium)
                    TextButton(
                        onClick = { showLanguagePicker = true },
                        modifier = Modifier.testTag("quiz_any_language_button")
                    ) {
                        Text("All ${SUPPORTED_LANGUAGES.size}+ / Custom")
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text("All") }
                        )
                    }
                    items(LanguageCategory.entries) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(quizLanguages) { lang ->
                        FilterChip(
                            selected = quizLang == lang.name,
                            onClick = { quizLang = lang.name },
                            label = { Text(lang.name) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Beginner", "Intermediate", "Travel").forEach { level ->
                        FilterChip(
                            selected = difficulty == level,
                            onClick = { difficulty = level },
                            label = { Text(level) }
                        )
                    }
                }
                Button(
                    onClick = {
                        currentIndex = 0
                        selectedAnswer = null
                        score = 0
                        finished = false
                        onGenerate(quizLang, difficulty)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("generate_quiz_button")
                ) {
                    Icon(Icons.Outlined.Quiz, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Start $quizLang Quiz")
                }
            }
        }
        if (showLanguagePicker) {
            LanguagePickerDialog(
                selectedLanguage = quizLang,
                includeEnglish = true,
                onSelect = { quizLang = it },
                onDismiss = { showLanguagePicker = false }
            )
        }

        when (quizState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(Modifier.height(8.dp))
                        Text("Crafting your $quizLang quiz...", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            is UiState.Error -> {
                Text(quizState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }
            is UiState.Success -> {
                val questions = quizState.data
                if (questions.isNotEmpty() && !finished) {
                    val q = questions[currentIndex.coerceIn(questions.indices)]
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Question ${currentIndex + 1} of ${questions.size}", style = MaterialTheme.typography.labelMedium)
                                Text("Score: $score", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                            LinearProgressIndicator(
                                progress = { (currentIndex + 1).toFloat() / questions.size },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(q.question, style = MaterialTheme.typography.titleMedium)

                            q.options.forEachIndexed { idx, option ->
                                val isSelected = selectedAnswer == idx
                                val isCorrect = idx == q.correctIndex
                                val bg = when {
                                    selectedAnswer == null -> MaterialTheme.colorScheme.surfaceContainerHigh
                                    isCorrect -> Color(0xFF22C55E).copy(alpha = 0.2f)
                                    isSelected -> MaterialTheme.colorScheme.errorContainer
                                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = bg,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = selectedAnswer == null) {
                                            selectedAnswer = idx
                                            if (idx == q.correctIndex) score++
                                        }
                                ) {
                                    Text(
                                        text = option,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                            }

                            if (selectedAnswer != null) {
                                Text(
                                    text = q.explanation,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = {
                                        if (currentIndex + 1 >= questions.size) {
                                            finished = true
                                            onCompleted(quizLang, score, questions.size)
                                        } else {
                                            currentIndex++
                                            selectedAnswer = null
                                        }
                                    },
                                    modifier = Modifier.align(Alignment.End)
                                ) {
                                    Text(if (currentIndex + 1 >= questions.size) "Finish" else "Next")
                                }
                            }
                        }
                    }
                } else if (finished) {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(44.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("Awesome work!", style = MaterialTheme.typography.headlineSmall)
                            Text("You scored $score / ${questions.size} in $quizLang", style = MaterialTheme.typography.bodyLarge)
                            Spacer(Modifier.height(10.dp))
                            Button(onClick = {
                                currentIndex = 0
                                selectedAnswer = null
                                score = 0
                                finished = false
                                onGenerate(quizLang, difficulty)
                            }) {
                                Text("Try Another Quiz")
                            }
                        }
                    }
                }
            }
            UiState.Idle -> {}
        }
    }
}

@Composable
private fun VoiceLabSection(
    pronunciationState: UiState<PronunciationFeedback>,
    onSpeak: (String, String) -> Unit,
    onEvaluate: (language: String, target: String, heard: String) -> Unit,
    onStatusMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedPhrase by remember { mutableStateOf(STARTER_PRONUNCIATION_PHRASES.first()) }
    var transcript by remember { mutableStateOf("") }

    val speechLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { res ->
        val heard = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!heard.isNullOrBlank()) {
            transcript = heard
            onEvaluate(selectedPhrase.language, selectedPhrase.target, heard)
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            try {
                val localeTag = findLanguageOption(selectedPhrase.language).localeTag
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak: ${selectedPhrase.target}")
                }
                speechLauncher.launch(intent)
            } catch (_: Exception) {
                onStatusMessage("Speech recognition unavailable on this device.")
            }
        } else {
            onStatusMessage("Microphone permission needed for pronunciation practice.")
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Pick a phrase to practice aloud", style = MaterialTheme.typography.titleMedium)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(STARTER_PRONUNCIATION_PHRASES) { phrase ->
                FilterChip(
                    selected = selectedPhrase == phrase,
                    onClick = { selectedPhrase = phrase },
                    label = { Text(phrase.language) }
                )
            }
        }

        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LanguageTagPill(language = selectedPhrase.language)
                Text(selectedPhrase.target, style = MaterialTheme.typography.headlineSmall)
                Text(selectedPhrase.english, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(selectedPhrase.phonetic, style = MaterialTheme.typography.labelMedium, fontStyle = FontStyle.Italic, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { onSpeak(selectedPhrase.target, selectedPhrase.language) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Listen")
                    }
                    Button(
                        onClick = {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                try {
                                    val localeTag = findLanguageOption(selectedPhrase.language).localeTag
                                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
                                        putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak: ${selectedPhrase.target}")
                                    }
                                    speechLauncher.launch(intent)
                                } catch (_: Exception) {
                                    onStatusMessage("Speech recognition unavailable on this device.")
                                }
                            } else {
                                permLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("voice_lab_record_button")
                    ) {
                        Icon(Icons.Outlined.Mic, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Practice")
                    }
                }
                OutlinedTextField(
                    value = transcript,
                    onValueChange = { transcript = it },
                    label = { Text("Spoken transcript (or type manually)") },
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(
                    onClick = { onEvaluate(selectedPhrase.language, selectedPhrase.target, transcript) },
                    enabled = transcript.isNotBlank(),
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Score Pronunciation")
                }
            }
        }

        when (pronunciationState) {
            is UiState.Loading -> LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            is UiState.Success -> {
                val fb = pronunciationState.data
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("${fb.score}% • ${fb.verdict}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text(fb.tip, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            is UiState.Error -> Text(pronunciationState.message, color = MaterialTheme.colorScheme.error)
            UiState.Idle -> {}
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VideoStudyRoomSheet(
    room: ChatRoom,
    onLeave: () -> Unit,
    onOpenChat: () -> Unit,
    onStatusMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var micEnabled by remember { mutableStateOf(true) }
    var camEnabled by remember { mutableStateOf(true) }
    var liveCaptions by remember { mutableStateOf(true) }
    var camPermissionGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val camLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        camPermissionGranted = perms[Manifest.permission.CAMERA] == true
        if (!camPermissionGranted) {
            onStatusMessage("Camera permission declined — staying in audio/captions mode.")
        }
    }

    ModalBottomSheet(onDismissRequest = onLeave) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(room.title, style = MaterialTheme.typography.titleLarge)
                    Text("Free ${room.language} Video Study Room", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
                TextButton(onClick = onOpenChat) { Text("Chat") }
            }

            // Sleek study video table grid
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFF0F2422))
            ) {
                AsyncImage(
                    model = R.drawable.img_video_room_art,
                    contentDescription = "Study video room backdrop",
                    contentScale = ContentScale.Crop,
                    alpha = 0.42f,
                    modifier = Modifier.fillMaxSize()
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        LinguaAvatar(name = "You", colorIndex = 0, size = 66.dp, online = true)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (camEnabled && camPermissionGranted) "You • Camera on" else "You • Audio",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        LinguaAvatar(name = room.language, colorIndex = 1, size = 66.dp, online = true)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "${room.language} Peer",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
                if (liveCaptions) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "Live captions: \"Let's take turns introducing ourselves in English & ${room.language}!\"",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            if (!camPermissionGranted) {
                OutlinedButton(
                    onClick = {
                        camLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Enable Camera & Mic Permissions")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { micEnabled = !micEnabled },
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(if (micEnabled) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.errorContainer)
                ) {
                    Icon(
                        if (micEnabled) Icons.Outlined.Mic else Icons.Outlined.MicOff,
                        contentDescription = "Toggle mic"
                    )
                }
                IconButton(
                    onClick = { camEnabled = !camEnabled },
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(if (camEnabled) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.errorContainer)
                ) {
                    Icon(
                        if (camEnabled) Icons.Outlined.Videocam else Icons.Outlined.VideocamOff,
                        contentDescription = "Toggle camera"
                    )
                }
                TextButton(onClick = { liveCaptions = !liveCaptions }) {
                    Text(if (liveCaptions) "CC On" else "CC Off")
                }
                Button(
                    onClick = onLeave,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    shape = CircleShape,
                    modifier = Modifier.size(54.dp),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Icon(Icons.Outlined.CallEnd, contentDescription = "Leave room")
                }
            }
        }
    }
}
