package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.HistoryEdu
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ANCIENT_LANGUAGES
import com.example.data.AncientChatMessage
import com.example.data.findLanguageOption

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AncientScholarScreen(
    messages: List<AncientChatMessage>,
    activeLanguage: String,
    isBusy: Boolean,
    errorMessage: String?,
    onChangeLanguage: (String) -> Unit,
    onSendMessage: (String) -> Unit,
    onClearChat: () -> Unit,
    onDismissError: () -> Unit,
    onSwitchToModernAi: () -> Unit,
    onStatusMessage: (String) -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    val context = LocalContext.current
    var draft by remember { mutableStateOf("") }
    var showLanguagePicker by remember { mutableStateOf(false) }
    var showWritingPad by remember { mutableStateOf(false) }
    var showDualKeypad by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val langInfo = remember(activeLanguage) { findLanguageOption(activeLanguage) }

    val lastTextLen = messages.lastOrNull()?.text?.length ?: 0
    LaunchedEffect(messages.size, lastTextLen) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val starterPrompts = remember(activeLanguage) {
        listOf(
            "Teach me how to write my first 3 signs/letters in $activeLanguage",
            "Give me an overview of $activeLanguage: era, script & what scholars know",
            "Teach me 5 attested phrases in $activeLanguage with transliteration",
            "How do cuneiform wedges, hieroglyphs, or runes get formed stroke by stroke?",
            "What do scholars still NOT know about Elamite or undeciphered scripts like Linear A?"
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("close_ancient_scholar_button")
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close Archive Scholar AI")
                    }
                },
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.HistoryEdu,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Archive Scholar AI",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Ancient, Dead & Lost Languages Only",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showWritingPad = !showWritingPad },
                        modifier = Modifier.testTag("toggle_ancient_writing_pad_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Draw,
                            contentDescription = "Toggle Writing Practice Pad",
                            tint = if (showWritingPad) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (messages.isNotEmpty()) {
                        IconButton(
                            onClick = onClearChat,
                            modifier = Modifier.testTag("clear_ancient_scholar_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteSweep,
                                contentDescription = "Clear Archive Scholar chat"
                            )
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
            // Selected Ancient Language Bar + Writing Pad toggle
            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Outlined.AutoStories,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = activeLanguage,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = langInfo.scriptName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilterChip(
                            selected = showWritingPad,
                            onClick = { showWritingPad = !showWritingPad },
                            leadingIcon = { Icon(Icons.Outlined.Draw, null, Modifier.size(16.dp)) },
                            label = { Text("Write") },
                            modifier = Modifier.testTag("ancient_write_chip")
                        )
                        TextButton(
                            onClick = { showLanguagePicker = true },
                            modifier = Modifier.testTag("ancient_change_language_button")
                        ) {
                            Text("${ANCIENT_LANGUAGES.size}+")
                        }
                    }
                }
            }

            // Expandable built-in Writing Practice Canvas
            AnimatedVisibility(visible = showWritingPad) {
                WritingPracticeCanvas(
                    scriptLabel = "${langInfo.name} • ${langInfo.scriptName}",
                    initialTraceText = langInfo.greeting.take(12),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }

            // Messages or Welcome State
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.tertiary)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.HistoryEdu,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onTertiary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Text(
                                    text = "Study Ancient & Lost Languages",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Exclusively teaches historical, classical, and extinct languages—Sanskrit, Ancient Egyptian, Coptic, Old Norse, Gothic, Sumerian Cuneiform, Akkadian, Elamite, Hittite, Classical Chinese, Ancient Greek, Classic Maya, and more—with script & writing practice.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.Top,
                                        modifier = Modifier.padding(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Science,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "Scholarship note: If a script is undeciphered or has no surviving record of how it sounded (like Linear A or Proto-Elamite), the Scholar clearly says what isn't known instead of creating fake meanings or fake spoken pronunciations, and gives academic archives to research further.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                TextButton(
                                    onClick = onSwitchToModernAi,
                                    modifier = Modifier.testTag("switch_to_modern_ai_button")
                                ) {
                                    Text("Want a modern language? Open Lingua Guide AI")
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = "Start studying $activeLanguage:",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            starterPrompts.forEachIndexed { idx, prompt ->
                                AssistChip(
                                    onClick = { onSendMessage(prompt) },
                                    label = { Text(prompt) },
                                    modifier = Modifier.testTag("ancient_starter_$idx")
                                )
                            }
                        }
                    }
                } else {
                    items(messages, key = { it.id }) { msg ->
                        AncientMessageBubble(
                            message = msg,
                            onCopy = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("Archive Scholar", msg.text))
                                onStatusMessage("Copied lesson to clipboard!")
                            },
                            onOpenWritingPad = { showWritingPad = true }
                        )
                    }
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
                    ) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismissError) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Dismiss error",
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Surface(
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                    ) {
                        IconButton(
                            onClick = { showDualKeypad = !showDualKeypad },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("ancient_keypad_toggle_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Keyboard,
                                contentDescription = "Toggle $activeLanguage dual keypad",
                                tint = if (showDualKeypad) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { if (it.length <= 600) draft = it },
                            placeholder = { Text("Ask about $activeLanguage, scripts, or lost tongues…") },
                            maxLines = 4,
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ancient_message_input")
                        )
                        FilledIconButton(
                            onClick = {
                                val toSend = draft.trim()
                                if (toSend.isNotEmpty()) {
                                    draft = ""
                                    onSendMessage(toSend)
                                }
                            },
                            enabled = draft.isNotBlank() && !isBusy,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("ancient_send_button")
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = "Ask Archive Scholar"
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = showDualKeypad) {
                        DualScriptKeypad(
                            languageName = activeLanguage,
                            onInsertText = { ch -> if (draft.length + ch.length <= 600) draft += ch },
                            onBackspace = { draft = dropLastUnicodeChar(draft) },
                            onDismiss = { showDualKeypad = false }
                        )
                    }
                }
            }
        }
    }

    if (showLanguagePicker) {
        LanguagePickerDialog(
            selectedLanguage = activeLanguage,
            includeEnglish = false,
            onlyAncient = true,
            onSelect = onChangeLanguage,
            onDismiss = { showLanguagePicker = false }
        )
    }
}

@Composable
private fun AncientMessageBubble(
    message: AncientChatMessage,
    onCopy: () -> Unit,
    onOpenWritingPad: () -> Unit
) {
    val isUser = message.isUser
    Column(
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
        modifier = Modifier.fillMaxWidth()
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            color = if (isUser) {
                MaterialTheme.colorScheme.tertiary
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            },
            modifier = Modifier.widthIn(max = 330.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                if (message.text.isEmpty() && message.isStreaming) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Consulting scholarly archive…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isUser) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onSurface
                    )
                    if (!isUser && !message.isStreaming) {
                        Row(
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            TextButton(
                                onClick = onOpenWritingPad,
                                modifier = Modifier.testTag("ancient_practice_btn_${message.id}")
                            ) {
                                Icon(Icons.Outlined.Draw, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Practice Writing")
                            }
                            IconButton(
                                onClick = onCopy,
                                modifier = Modifier.testTag("ancient_copy_${message.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ContentCopy,
                                    contentDescription = "Copy lesson",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
