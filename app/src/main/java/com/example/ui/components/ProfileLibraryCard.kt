package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.PersonRemove
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CommunityPost
import com.example.data.FriendEntry
import com.example.data.PeerCandidate
import com.example.data.SavedProfile
import com.example.util.sharePostViaSystemSheet

private enum class LibraryTab(val label: String) {
    POSTS("Saved Posts"),
    PROFILES("Saved Profiles"),
    FRIENDS("Friends")
}

@Composable
fun ProfileLibraryCard(
    savedPosts: List<CommunityPost>,
    savedProfiles: List<SavedProfile>,
    friends: List<FriendEntry>,
    onRemoveSavedPost: (CommunityPost) -> Unit,
    onRemoveSavedProfile: (PeerCandidate) -> Unit,
    onRemoveFriend: (PeerCandidate) -> Unit,
    onMessagePeer: (PeerCandidate) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(LibraryTab.POSTS) }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = modifier
            .fillMaxWidth()
            .testTag("profile_library_card")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Bookmarks, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Column {
                    Text("My Library & Friends", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Your bookmarked posts, saved profiles, and added friends",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(LibraryTab.entries) { tab ->
                    val count = when (tab) {
                        LibraryTab.POSTS -> savedPosts.size
                        LibraryTab.PROFILES -> savedProfiles.size
                        LibraryTab.FRIENDS -> friends.size
                    }
                    FilterChip(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        label = { Text("${tab.label} ($count)") },
                        modifier = Modifier.testTag("library_tab_${tab.name.lowercase()}")
                    )
                }
            }

            when (activeTab) {
                LibraryTab.POSTS -> {
                    if (savedPosts.isEmpty()) {
                        LibraryEmptyState(
                            icon = Icons.Outlined.BookmarkBorder,
                            title = "No bookmarked posts yet",
                            subtitle = "Tap the bookmark icon on any post in Feed to keep it in your library."
                        )
                    } else {
                        savedPosts.forEachIndexed { idx, post ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = post.authorName.ifBlank { "Creator" },
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = post.caption,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (post.translatedCaption.isNotBlank()) {
                                            Spacer(Modifier.height(3.dp))
                                            Text(
                                                text = post.translatedCaption,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { sharePostViaSystemSheet(context, post) },
                                        modifier = Modifier.testTag("library_share_post_${post.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Share,
                                            contentDescription = "Share saved post",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onRemoveSavedPost(post) },
                                        modifier = Modifier.testTag("library_unsave_post_${post.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Bookmark,
                                            contentDescription = "Remove bookmark",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                            if (idx < savedPosts.lastIndex) {
                                Spacer(Modifier.height(4.dp))
                            }
                        }
                    }
                }

                LibraryTab.PROFILES -> {
                    if (savedProfiles.isEmpty()) {
                        LibraryEmptyState(
                            icon = Icons.Outlined.BookmarkBorder,
                            title = "No saved profiles yet",
                            subtitle = "Bookmark learners in Discover to find them quickly here."
                        )
                    } else {
                        savedProfiles.forEachIndexed { idx, saved ->
                            val peer = saved.toPeerCandidate()
                            LibraryPeerRow(
                                peer = peer,
                                removeIcon = Icons.Outlined.DeleteOutline,
                                removeDescription = "Remove saved profile",
                                onMessage = { onMessagePeer(peer) },
                                onRemove = { onRemoveSavedProfile(peer) },
                                tagPrefix = "library_saved_profile"
                            )
                            if (idx < savedProfiles.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            }
                        }
                    }
                }

                LibraryTab.FRIENDS -> {
                    if (friends.isEmpty()) {
                        LibraryEmptyState(
                            icon = Icons.Outlined.Group,
                            title = "No friends added yet",
                            subtitle = "Tap Add Friend on any learner card in Discover to build your circle."
                        )
                    } else {
                        friends.forEachIndexed { idx, friend ->
                            val peer = friend.toPeerCandidate()
                            LibraryPeerRow(
                                peer = peer,
                                removeIcon = Icons.Outlined.PersonRemove,
                                removeDescription = "Remove friend",
                                onMessage = { onMessagePeer(peer) },
                                onRemove = { onRemoveFriend(peer) },
                                tagPrefix = "library_friend"
                            )
                            if (idx < friends.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryPeerRow(
    peer: PeerCandidate,
    removeIcon: androidx.compose.ui.graphics.vector.ImageVector,
    removeDescription: String,
    onMessage: () -> Unit,
    onRemove: () -> Unit,
    tagPrefix: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        LinguaAvatar(
            name = peer.displayName,
            colorIndex = peer.avatarColorIndex,
            size = 40.dp
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = peer.displayName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${peer.nativeLanguage} → ${peer.targetLanguage} • ${peer.country}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(
            onClick = onMessage,
            modifier = Modifier.testTag("${tagPrefix}_msg_${peer.id}")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Chat,
                contentDescription = "Message ${peer.displayName}",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        IconButton(
            onClick = onRemove,
            modifier = Modifier.testTag("${tagPrefix}_rm_${peer.id}")
        ) {
            Icon(
                imageVector = removeIcon,
                contentDescription = removeDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun LibraryEmptyState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp, horizontal = 8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
            modifier = Modifier.size(28.dp)
        )
        Spacer(Modifier.height(6.dp))
        Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
