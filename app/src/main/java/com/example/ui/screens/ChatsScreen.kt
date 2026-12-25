package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ChatRoom
import com.example.data.SUPPORTED_LANGUAGES
import com.example.data.UiState
import com.example.data.formatInviteCode
import com.example.data.normalizeInviteCode
import com.example.ui.components.LanguageTagPill
import com.example.ui.components.LinguaAvatar

@Composable
fun ChatsScreen(
    directRoomsState: UiState<List<ChatRoom>>,
    sharedRoomsState: UiState<List<ChatRoom>> = UiState.Success(emptyList()),
    publicRoomsState: UiState<List<ChatRoom>>,
    isJoiningRoom: Boolean = false,
    onOpenRoom: (ChatRoom) -> Unit,
    onShareRoom: (ChatRoom) -> Unit = {},
    onJoinRoomByCode: (code: String, onSuccess: () -> Unit) -> Unit = { _, _ -> },
    onCreateRoom: (title: String, language: String, topic: String, isVideo: Boolean, isPrivate: Boolean) -> Unit,
    onNavigateToDiscover: () -> Unit,
    onOpenAiAssistant: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedTab by remember { mutableStateOf(0) } // 0 = All, 1 = Direct, 2 = Rooms
    var showCreateDialog by remember { mutableStateOf(false) }
    var showJoinDialog by remember { mutableStateOf(false) }

    val directRooms = (directRoomsState as? UiState.Success)?.data.orEmpty()
    val sharedRooms = (sharedRoomsState as? UiState.Success)?.data.orEmpty()
    val publicRooms = (publicRoomsState as? UiState.Success)?.data.orEmpty()
    val isLoading = directRoomsState is UiState.Loading && publicRoomsState is UiState.Loading

    val filteredDirect = remember(directRooms, searchQuery) {
        if (searchQuery.isBlank()) directRooms
        else directRooms.filter {
            it.title.contains(searchQuery, true) || it.language.contains(searchQuery, true)
        }
    }
    val filteredShared = remember(sharedRooms, searchQuery) {
        if (searchQuery.isBlank()) sharedRooms
        else sharedRooms.filter {
            it.title.contains(searchQuery, true) ||
                it.language.contains(searchQuery, true) ||
                it.topic.contains(searchQuery, true)
        }
    }
    val filteredPublic = remember(publicRooms, searchQuery) {
        if (searchQuery.isBlank()) publicRooms
        else publicRooms.filter {
            it.title.contains(searchQuery, true) ||
                it.language.contains(searchQuery, true) ||
                it.topic.contains(searchQuery, true)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search chats, languages, or topics") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chats_search_input")
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            label = { Text("All") },
                            modifier = Modifier.testTag("chats_filter_all")
                        )
                        FilterChip(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            label = { Text("Direct (${directRooms.size})") },
                            modifier = Modifier.testTag("chats_filter_direct")
                        )
                        FilterChip(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            label = { Text("Rooms") },
                            modifier = Modifier.testTag("chats_filter_native")
                        )
                    }
                    TextButton(
                        onClick = { showJoinDialog = true },
                        modifier = Modifier.testTag("join_room_code_button")
                    ) {
                        Icon(Icons.Outlined.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Join")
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
                        .testTag("chats_ai_finder_card")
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
                                text = "Need help finding a group?",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Ask Lingua Guide AI to match rooms or teach any language.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Open AI Assistant",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (isLoading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            if (selectedTab == 0 || selectedTab == 1) {
                item {
                    SectionLabel(
                        title = "Direct Chats",
                        subtitle = "End-to-end encrypted (AES-256-GCM + Keystore RSA)"
                    )
                }
                if (filteredDirect.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onNavigateToDiscover() }
                                .testTag("empty_direct_chats_card")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Forum,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Meet your first language partner",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "Filter by shared interests in Discover to start translating live.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(Icons.Rounded.ChevronRight, contentDescription = null)
                            }
                        }
                    }
                } else {
                    items(filteredDirect, key = { it.id }) { room ->
                        ChatRoomRow(room = room, onClick = { onOpenRoom(room) })
                    }
                }
            }

            if ((selectedTab == 0 || selectedTab == 2) && filteredShared.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(4.dp))
                    SectionLabel(
                        title = "Shared Private Rooms",
                        subtitle = "Invite-only group rooms you created or joined"
                    )
                }
                items(filteredShared, key = { it.id }) { room ->
                    ChatRoomRow(
                        room = room,
                        onClick = { onOpenRoom(room) },
                        onShare = { onShareRoom(room) }
                    )
                }
            }

            if (selectedTab == 0 || selectedTab == 2) {
                item {
                    Spacer(Modifier.height(4.dp))
                    SectionLabel(
                        title = "Native Speaker Chat Rooms",
                        subtitle = "Drop in anytime, share invite codes, and translate live"
                    )
                }
                val nativeOnly = filteredPublic.filter { it.roomType == "NATIVE" || it.roomType == "STUDY_VIDEO" }
                items(nativeOnly, key = { it.id }) { room ->
                    ChatRoomRow(
                        room = room,
                        onClick = { onOpenRoom(room) },
                        onShare = { onShareRoom(room) }
                    )
                }
            }

            item { Spacer(Modifier.height(80.dp)) }
        }

        FloatingActionButton(
            onClick = { showCreateDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("create_room_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Create chat room")
        }
    }

    if (showCreateDialog) {
        CreateRoomDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { title, lang, topic, isVideo, isPrivate ->
                onCreateRoom(title, lang, topic, isVideo, isPrivate)
                showCreateDialog = false
            }
        )
    }

    if (showJoinDialog) {
        JoinRoomByCodeDialog(
            isJoining = isJoiningRoom,
            onDismiss = { showJoinDialog = false },
            onJoin = { code ->
                onJoinRoomByCode(code) { showJoinDialog = false }
            }
        )
    }
}

@Composable
private fun SectionLabel(title: String, subtitle: String) {
    Column(modifier = Modifier.padding(top = 4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ChatRoomRow(
    room: ChatRoom,
    onClick: () -> Unit,
    onShare: (() -> Unit)? = null
) {
    val isVideo = room.roomType == "STUDY_VIDEO"
    val isNative = room.roomType == "NATIVE"
    val isDirect = room.roomType == "DIRECT"
    val isPrivateGroup = !isDirect && !room.discoverable
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("chat_room_${room.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(14.dp)
        ) {
            LinguaAvatar(
                name = room.title,
                colorIndex = room.id.hashCode(),
                size = 48.dp,
                online = isVideo || room.roomType == "DIRECT"
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = room.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isPrivateGroup) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = "Private invite-only room",
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(15.dp)
                        )
                    } else if (isVideo) {
                        Icon(
                            imageVector = Icons.Outlined.Videocam,
                            contentDescription = "Video study room",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                    } else if (isNative) {
                        Icon(
                            imageVector = Icons.Outlined.Groups,
                            contentDescription = "Native chat room",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    } else if (isDirect) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = "End-to-end encrypted direct chat",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = room.lastMessage.ifBlank { room.topic.ifBlank { "Tap to start translating live!" } },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    LanguageTagPill(language = room.language, isAccent = isVideo)
                    if (isPrivateGroup) {
                        Text(
                            text = "Invite-only",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    } else if (isVideo && room.videoActiveCount > 0) {
                        Text(
                            text = "${room.videoActiveCount} live",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
            if (onShare != null && !isDirect) {
                IconButton(
                    onClick = onShare,
                    modifier = Modifier.testTag("share_room_${room.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = "Share room invite code",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Open chat",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CreateRoomDialog(
    onDismiss: () -> Unit,
    onCreate: (title: String, language: String, topic: String, isVideo: Boolean, isPrivate: Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var topic by remember { mutableStateOf("") }
    var selectedLang by remember { mutableStateOf("Spanish") }
    var isVideoRoom by remember { mutableStateOf(false) }
    var isPrivateInviteOnly by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Practice Room") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Room Name") },
                    placeholder = { Text("e.g., Tokyo Food & Kanji") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_room_title_input")
                )
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text("Conversation Topic") },
                    placeholder = { Text("Travel tips, daily greetings...") },
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_room_topic_input")
                )
                Text("Practice Language", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(SUPPORTED_LANGUAGES.filter { it.name != "English" }) { lang ->
                        FilterChip(
                            selected = selectedLang == lang.name,
                            onClick = { selectedLang = lang.name },
                            label = { Text(lang.name) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Free Video Study Room", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Allow learners to join on video",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isVideoRoom,
                        onCheckedChange = { isVideoRoom = it },
                        modifier = Modifier.testTag("create_room_video_switch")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Private (Invite Code Only)", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Hidden from public lists — only people with your code can join",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isPrivateInviteOnly,
                        onCheckedChange = { isPrivateInviteOnly = it },
                        modifier = Modifier.testTag("create_room_private_switch")
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onCreate(title, selectedLang, topic, isVideoRoom, isPrivateInviteOnly) },
                modifier = Modifier.testTag("confirm_create_room_button")
            ) {
                Text("Create & Share")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun JoinRoomByCodeDialog(
    isJoining: Boolean,
    onDismiss: () -> Unit,
    onJoin: (String) -> Unit
) {
    var codeInput by remember { mutableStateOf("") }
    val normalized = normalizeInviteCode(codeInput)

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(Icons.Outlined.GroupAdd, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        },
        title = { Text("Join Shared Chat Room") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Enter the 8-character invite code a friend shared with you.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = codeInput,
                    onValueChange = { codeInput = it.uppercase().take(12) },
                    label = { Text("Invite Code") },
                    placeholder = { Text("ABCD-EFGH") },
                    singleLine = true,
                    enabled = !isJoining,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("join_room_code_input")
                )
                if (isJoining) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text("Joining room...", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onJoin(codeInput) },
                enabled = normalized.length >= 6 && !isJoining,
                modifier = Modifier.testTag("confirm_join_room_button")
            ) {
                Text("Join Room")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isJoining) { Text("Cancel") }
        }
    )
}

@Composable
fun ShareRoomDialog(
    room: ChatRoom,
    inviteCode: String,
    isCreator: Boolean,
    isLoading: Boolean,
    onRegenerateCode: () -> Unit,
    onCopied: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val formattedCode = formatInviteCode(inviteCode)
    val visibilityLabel = if (room.discoverable) "Public Room" else "Private Invite-Only Room"
    val shareMessage = buildString {
        append("Join my LinguaLink chat room \"${room.title}\" (${room.language} • $visibilityLabel)!\n")
        if (room.topic.isNotBlank()) append("Topic: ${room.topic}\n")
        append("Invite Code: $formattedCode\n")
        append("Open LinguaLink → Chats → Join and enter this code.")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(Icons.Outlined.Share, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        },
        title = { Text("Share \"${room.title}\"") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "$visibilityLabel • ${room.language}. Anyone with this invite code can join the room.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Text(
                            text = "INVITE CODE",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                        Spacer(Modifier.height(4.dp))
                        if (isLoading && formattedCode.isBlank()) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                        } else {
                            Text(
                                text = formattedCode.ifBlank { "Generating..." },
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.testTag("room_invite_code_text")
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("LinguaLink Room Code", formattedCode))
                            onCopied()
                        },
                        enabled = formattedCode.isNotBlank() && !isLoading,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("copy_invite_code_button")
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copy")
                    }
                    Button(
                        onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Join ${room.title} on LinguaLink")
                                putExtra(Intent.EXTRA_TEXT, shareMessage)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share chat room invite"))
                        },
                        enabled = formattedCode.isNotBlank() && !isLoading,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("system_share_room_button")
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share")
                    }
                }
                if (isCreator) {
                    TextButton(
                        onClick = onRegenerateCode,
                        enabled = !isLoading,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .testTag("regenerate_invite_code_button")
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Generate new code (revoke old)")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("close_share_room_dialog_button")
            ) {
                Text("Done")
            }
        }
    )
}
