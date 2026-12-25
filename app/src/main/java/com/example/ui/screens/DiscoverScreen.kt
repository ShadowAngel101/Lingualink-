package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ClearAll
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.FriendEntry
import com.example.data.PeerCandidate
import com.example.data.SHARED_INTERESTS
import com.example.data.SUPPORTED_LANGUAGES
import com.example.data.SavedProfile
import com.example.ui.components.LanguageTagPill
import com.example.ui.components.LinguaAvatar
import com.example.ui.components.PlusBadgePill
import com.example.util.SocialPlatform
import com.example.util.openSafeExternalSocialUrl

private enum class DiscoverViewFilter { ALL, FRIENDS, SAVED }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiscoverScreen(
    peers: List<PeerCandidate>,
    selectedInterests: Set<String>,
    selectedLanguage: String,
    searchQuery: String,
    onToggleInterest: (String) -> Unit,
    onSelectLanguage: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onClearFilters: () -> Unit,
    onConnectPeer: (PeerCandidate) -> Unit,
    savedProfiles: List<SavedProfile> = emptyList(),
    savedProfileIds: Set<String> = emptySet(),
    onToggleSaveProfile: (PeerCandidate, Boolean) -> Unit = { _, _ -> },
    friends: List<FriendEntry> = emptyList(),
    friendIds: Set<String> = emptySet(),
    onToggleFriend: (PeerCandidate, Boolean) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    var showAllInterests by remember { mutableStateOf(false) }
    var viewFilter by remember { mutableStateOf(DiscoverViewFilter.ALL) }
    val visibleInterests = if (showAllInterests) SHARED_INTERESTS else SHARED_INTERESTS.take(8)
    val languages = remember { listOf("All") + SUPPORTED_LANGUAGES.map { it.name } }

    val displayedPeers = remember(peers, savedProfiles, friends, viewFilter) {
        val liveById = peers.associateBy { it.id }
        when (viewFilter) {
            DiscoverViewFilter.ALL -> peers
            DiscoverViewFilter.SAVED -> savedProfiles.map { saved ->
                liveById[saved.peerId] ?: saved.toPeerCandidate()
            }
            DiscoverViewFilter.FRIENDS -> friends.map { friend ->
                liveById[friend.peerId] ?: friend.toPeerCandidate()
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Public,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Global Matchmaking",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Pick your target language and shared interests to connect with compatible language partners worldwide.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search name, country, or interest") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("discover_search_input")
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Target Language", style = MaterialTheme.typography.titleSmall)
                if (selectedInterests.isNotEmpty() || selectedLanguage != "All" || searchQuery.isNotBlank()) {
                    TextButton(
                        onClick = onClearFilters,
                        modifier = Modifier.testTag("discover_clear_filters")
                    ) {
                        Icon(Icons.Outlined.ClearAll, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reset")
                    }
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(languages) { lang ->
                    FilterChip(
                        selected = selectedLanguage == lang,
                        onClick = { onSelectLanguage(lang) },
                        label = { Text(lang) },
                        modifier = Modifier.testTag("discover_lang_${lang.lowercase()}")
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Shared Interests" + if (selectedInterests.isNotEmpty()) " (${selectedInterests.size})" else "",
                    style = MaterialTheme.typography.titleSmall
                )
                TextButton(onClick = { showAllInterests = !showAllInterests }) {
                    Text(if (showAllInterests) "Show less" else "Show all")
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                visibleInterests.forEach { interest ->
                    FilterChip(
                        selected = interest in selectedInterests,
                        onClick = { onToggleInterest(interest) },
                        label = { Text(interest) },
                        modifier = Modifier.testTag("interest_chip_${interest.lowercase().replace(" ", "_")}")
                    )
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = when (viewFilter) {
                        DiscoverViewFilter.ALL -> "${displayedPeers.size} compatible ${if (displayedPeers.size == 1) "match" else "matches"}"
                        DiscoverViewFilter.FRIENDS -> "${displayedPeers.size} ${if (displayedPeers.size == 1) "friend" else "friends"}"
                        DiscoverViewFilter.SAVED -> "${displayedPeers.size} saved ${if (displayedPeers.size == 1) "profile" else "profiles"}"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = viewFilter == DiscoverViewFilter.ALL,
                            onClick = { viewFilter = DiscoverViewFilter.ALL },
                            label = { Text("All (${peers.size})") },
                            modifier = Modifier.testTag("discover_all_chip")
                        )
                    }
                    item {
                        FilterChip(
                            selected = viewFilter == DiscoverViewFilter.FRIENDS,
                            onClick = { viewFilter = DiscoverViewFilter.FRIENDS },
                            label = { Text("Friends (${friendIds.size})") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Group,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier.testTag("discover_friends_only_chip")
                        )
                    }
                    item {
                        FilterChip(
                            selected = viewFilter == DiscoverViewFilter.SAVED,
                            onClick = { viewFilter = DiscoverViewFilter.SAVED },
                            label = { Text("Saved (${savedProfileIds.size})") },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (viewFilter == DiscoverViewFilter.SAVED) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier.testTag("discover_saved_only_chip")
                        )
                    }
                }
            }
        }

        if (displayedPeers.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp)
                    ) {
                        Icon(
                            when (viewFilter) {
                                DiscoverViewFilter.SAVED -> Icons.Outlined.BookmarkBorder
                                DiscoverViewFilter.FRIENDS -> Icons.Outlined.Group
                                DiscoverViewFilter.ALL -> Icons.Outlined.FavoriteBorder
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            when (viewFilter) {
                                DiscoverViewFilter.SAVED -> "No saved profiles yet"
                                DiscoverViewFilter.FRIENDS -> "No friends added yet"
                                DiscoverViewFilter.ALL -> "No matches for those exact filters"
                            },
                            style = MaterialTheme.typography.titleSmall
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            when (viewFilter) {
                                DiscoverViewFilter.SAVED -> "Tap the bookmark icon on any learner card to save their profile here."
                                DiscoverViewFilter.FRIENDS -> "Tap Add Friend on any learner card to build your language circle."
                                DiscoverViewFilter.ALL -> "Try clearing one interest or switching language to All."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        if (viewFilter != DiscoverViewFilter.ALL) {
                            Button(onClick = { viewFilter = DiscoverViewFilter.ALL }) { Text("Browse All Peers") }
                        } else {
                            Button(onClick = onClearFilters) { Text("Clear Filters") }
                        }
                    }
                }
            }
        } else {
            items(displayedPeers, key = { it.id }) { peer ->
                val isSaved = peer.id in savedProfileIds
                val isFriend = peer.id in friendIds
                PeerMatchCard(
                    peer = peer,
                    isSaved = isSaved,
                    isFriend = isFriend,
                    onToggleSave = { onToggleSaveProfile(peer, isSaved) },
                    onToggleFriend = { onToggleFriend(peer, isFriend) },
                    onConnect = { onConnectPeer(peer) }
                )
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PeerMatchCard(
    peer: PeerCandidate,
    isSaved: Boolean,
    isFriend: Boolean,
    onToggleSave: () -> Unit,
    onToggleFriend: () -> Unit,
    onConnect: () -> Unit
) {
    val context = LocalContext.current
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("peer_card_${peer.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LinguaAvatar(
                    name = peer.displayName,
                    colorIndex = peer.avatarColorIndex,
                    size = 52.dp,
                    online = peer.online,
                    plusMember = peer.plusMember
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = peer.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (peer.plusMember) PlusBadgePill()
                    }
                    Text(
                        text = peer.country,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "${peer.matchScore}%",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
                IconButton(
                    onClick = onToggleSave,
                    modifier = Modifier.testTag("save_peer_${peer.id}")
                ) {
                    Icon(
                        imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = if (isSaved) "Remove saved profile" else "Save profile",
                        tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                LanguageTagPill(language = "Native: ${peer.nativeLanguage}")
                LanguageTagPill(language = "Learning: ${peer.targetLanguage}", isAccent = true)
            }

            if (peer.bio.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = peer.bio,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                peer.interests.forEach { tag ->
                    val isShared = tag in peer.sharedInterests
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isShared) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                    ) {
                        Text(
                            text = if (isShared) "★ $tag" else tag,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isShared) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isShared) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (peer.socialLinks.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    peer.socialLinks.forEach { (key, url) ->
                        val platform = SocialPlatform.fromKey(key) ?: return@forEach
                        FilterChip(
                            selected = false,
                            onClick = { openSafeExternalSocialUrl(context, url) },
                            label = { Text(platform.label, style = MaterialTheme.typography.labelSmall) },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.OpenInNew,
                                    contentDescription = "Open ${platform.label}",
                                    modifier = Modifier.size(14.dp)
                                )
                            },
                            modifier = Modifier.testTag("peer_social_${peer.id}_$key")
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onToggleFriend,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("friend_peer_${peer.id}")
                ) {
                    Icon(
                        imageVector = if (isFriend) Icons.Rounded.Check else Icons.Outlined.PersonAdd,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (isFriend) "Friends" else "Add Friend")
                }
                Button(
                    onClick = onConnect,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("connect_peer_${peer.id}")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Chat,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Message")
                }
            }
        }
    }
}
