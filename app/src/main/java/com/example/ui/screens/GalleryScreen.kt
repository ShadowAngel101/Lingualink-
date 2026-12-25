package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.CommunityPost
import com.example.data.UiState
import com.example.ui.components.LanguageTagPill
import com.example.ui.components.LinguaAvatar
import com.example.ui.components.PlusBadgePill

@Composable
fun GalleryScreen(
    postsState: UiState<List<CommunityPost>>,
    currentUserId: String,
    isPlusMember: Boolean,
    onToggleLike: (CommunityPost) -> Unit,
    onCreatePost: (caption: String, mediaType: String, mediaUri: String) -> Unit,
    onSetPlusTier: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val posts = (postsState as? UiState.Success)?.data.orEmpty()
    var showCreateDialog by remember { mutableStateOf(false) }
    var showUpgradeDialog by remember { mutableStateOf(false) }
    var filterType by remember { mutableStateOf("ALL") }

    val filteredPosts = remember(posts, filterType) {
        if (filterType == "ALL") posts else posts.filter { it.mediaType == filterType }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = if (isPlusMember) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = if (isPlusMember) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isPlusMember) "Video Posting Plus Active" else "Free Photos & Art • $4.99/mo Video",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isPlusMember) {
                                    "Share artwork, photos, and videos with learners worldwide."
                                } else {
                                    "Pictures & art are free for everyone. Optional Plus ($4.99/mo) unlocks video posting."
                                },
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        if (!isPlusMember) {
                            TextButton(
                                onClick = { showUpgradeDialog = true },
                                modifier = Modifier.testTag("gallery_upgrade_button")
                            ) {
                                Text("Video Plus")
                            }
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ALL" to "All", "ART" to "Art", "PHOTO" to "Photos", "VIDEO" to "Videos").forEach { (key, label) ->
                        FilterChip(
                            selected = filterType == key,
                            onClick = { filterType = key },
                            label = { Text(label) }
                        )
                    }
                }
            }

            items(filteredPosts, key = { it.id }) { post ->
                CommunityPostCard(
                    post = post,
                    liked = currentUserId in post.likedByUids,
                    onToggleLike = { onToggleLike(post) }
                )
            }

            item { Spacer(Modifier.height(80.dp)) }
        }

        FloatingActionButton(
            onClick = { showCreateDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("gallery_post_fab")
        ) {
            Icon(
                imageVector = Icons.Outlined.AddPhotoAlternate,
                contentDescription = "Share picture, art, or video"
            )
        }
    }

    if (showCreateDialog) {
        CreateGalleryPostDialog(
            isPlusMember = isPlusMember,
            onRequestVideoUpgrade = {
                showCreateDialog = false
                showUpgradeDialog = true
            },
            onDismiss = { showCreateDialog = false },
            onPost = { caption, type, uri ->
                onCreatePost(caption, type, uri)
                showCreateDialog = false
            }
        )
    }

    if (showUpgradeDialog) {
        PlusUpgradeDialog(
            onDismiss = { showUpgradeDialog = false },
            onSubscribeClick = {
                onSetPlusTier(true)
                showUpgradeDialog = false
            }
        )
    }
}

@Composable
private fun CommunityPostCard(
    post: CommunityPost,
    liked: Boolean,
    onToggleLike: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("gallery_post_${post.id}")
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(14.dp)
            ) {
                LinguaAvatar(name = post.authorName, colorIndex = post.authorId.hashCode(), size = 40.dp, plusMember = post.mediaType == "VIDEO")
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(post.authorName, style = MaterialTheme.typography.titleSmall)
                        if (post.mediaType == "VIDEO") PlusBadgePill()
                    }
                    Text(post.mediaType, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (post.authorLang.isNotBlank()) {
                    LanguageTagPill(language = post.authorLang)
                }
            }

            // Media display
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .padding(horizontal = 12.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                when {
                    post.drawableKey == "art_showcase_1" -> AsyncImage(
                        model = R.drawable.img_art_showcase_1,
                        contentDescription = post.caption,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    post.drawableKey == "video_room_art" -> AsyncImage(
                        model = R.drawable.img_video_room_art,
                        contentDescription = post.caption,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    post.mediaUri.isNotBlank() -> AsyncImage(
                        model = Uri.parse(post.mediaUri),
                        contentDescription = post.caption,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    else -> Icon(
                        imageVector = Icons.Outlined.AddPhotoAlternate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp)
                    )
                }
                if (post.mediaType == "VIDEO") {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .background(Color.Black.copy(alpha = 0.55f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PlayCircle,
                            contentDescription = "Video post",
                            tint = Color.White,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(14.dp)) {
                Text(post.caption, style = MaterialTheme.typography.bodyMedium)
                if (post.translatedCaption.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        post.translatedCaption,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleLike,
                        modifier = Modifier.testTag("like_post_${post.id}")
                    ) {
                        Icon(
                            imageVector = if (liked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Like post",
                            tint = if (liked) Color(0xFFE11D48) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "${post.likesCount} ${if (post.likesCount == 1L) "like" else "likes"}",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun CreateGalleryPostDialog(
    isPlusMember: Boolean,
    onRequestVideoUpgrade: () -> Unit,
    onDismiss: () -> Unit,
    onPost: (caption: String, mediaType: String, mediaUri: String) -> Unit
) {
    var caption by remember { mutableStateOf("") }
    var mediaType by remember { mutableStateOf("PHOTO") }
    var pickedUri by remember { mutableStateOf<Uri?>(null) }

    // Zero-permission Android Photo Picker (compliant with Google Play policy)
    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedUri = uri
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Share to Global Gallery") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("PHOTO", "ART", "VIDEO").forEach { type ->
                        val lockedVideo = type == "VIDEO" && !isPlusMember
                        FilterChip(
                            selected = mediaType == type,
                            onClick = {
                                if (lockedVideo) {
                                    onRequestVideoUpgrade()
                                } else {
                                    mediaType = type
                                }
                            },
                            label = {
                                Text(
                                    if (lockedVideo) "Video ($4.99/mo)"
                                    else type.lowercase().replaceFirstChar { it.uppercase() }
                                )
                            }
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        val visualType = if (mediaType == "VIDEO") {
                            ActivityResultContracts.PickVisualMedia.VideoOnly
                        } else {
                            ActivityResultContracts.PickVisualMedia.ImageOnly
                        }
                        photoPicker.launch(PickVisualMediaRequest(visualType))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.AddPhotoAlternate, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (pickedUri != null) "Media Selected" else "Choose from Photo Picker")
                }
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    label = { Text("English Caption (auto-translated)") },
                    placeholder = { Text("Share the story behind your creation...") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (caption.isNotBlank()) {
                        onPost(caption, mediaType, pickedUri?.toString().orEmpty())
                    }
                },
                enabled = caption.isNotBlank()
            ) {
                Text("Publish")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun PlusUpgradeDialog(
    formattedPrice: String = "$4.99",
    isBusy: Boolean = false,
    statusMessage: String? = null,
    onDismiss: () -> Unit,
    onSubscribeClick: () -> Unit,
    onRestoreClick: (() -> Unit)? = null
) {
    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        icon = {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        },
        title = { Text("LinguaLink Plus — $formattedPrice/mo") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "The entire LinguaLink app — including writings, pictures, artwork, chats, unlimited translations, matchmaking, quizzes, voice coaching & live study video rooms — is 100% free and ad-free. Optional LinguaLink Plus unlocks:",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text("• Post videos & short pronunciation clips to the feed", style = MaterialTheme.typography.bodySmall)
                Text("• Stand out with a Plus creator badge on video posts & Discover", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Billed monthly via Google Play Billing. Subscription auto-renews until canceled anytime in Google Play Subscriptions.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!statusMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = statusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onSubscribeClick,
                enabled = !isBusy,
                modifier = Modifier.testTag("confirm_plus_subscribe_button")
            ) {
                Text(if (isBusy) "Opening Play…" else "Subscribe $formattedPrice/mo")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (onRestoreClick != null) {
                    TextButton(
                        onClick = onRestoreClick,
                        enabled = !isBusy,
                        modifier = Modifier.testTag("restore_purchases_dialog_button")
                    ) {
                        Text("Restore")
                    }
                }
                TextButton(
                    onClick = onDismiss,
                    enabled = !isBusy
                ) {
                    Text("Close")
                }
            }
        }
    )
}
