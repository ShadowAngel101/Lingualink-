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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.CommunityPost
import com.example.data.UiState
import com.example.data.UserSettings
import com.example.data.normalizeLocationKey
import com.example.ui.components.LanguageTagPill
import com.example.ui.components.LinguaAvatar
import com.example.ui.components.PlusBadgePill
import com.example.ui.components.QuickGuideDialog
import com.example.ui.components.ReportContentDialog
import com.example.util.sharePostViaSystemSheet

private enum class FeedFilter(val label: String) {
    ALL("For You"),
    SAVED("Saved"),
    GLOBAL("Worldwide"),
    LOCAL("My Location"),
    WRITINGS("Writings"),
    MEDIA("Art & Video")
}

@Composable
fun FeedScreen(
    postsState: UiState<List<CommunityPost>>,
    settings: UserSettings?,
    currentUserId: String,
    isPosting: Boolean,
    isBanned: Boolean,
    onToggleLike: (CommunityPost) -> Unit,
    onCreatePost: (caption: String, mediaType: String, mediaUri: String, locationOnlyOverride: Boolean?) -> Unit,
    onDeletePost: (String) -> Unit,
    onReportPost: (CommunityPost, String) -> Unit,
    onSetPlusTier: (Boolean) -> Unit,
    onOpenProfileSettings: () -> Unit,
    billingPrice: String = "$4.99",
    isPlaySubscribed: Boolean = false,
    isBillingBusy: Boolean = false,
    billingStatusMessage: String? = null,
    onSubscribePlus: () -> Unit = {},
    onRestorePurchases: () -> Unit = {},
    savedPosts: List<CommunityPost> = emptyList(),
    savedPostIds: Set<String> = emptySet(),
    onToggleSavePost: (CommunityPost, Boolean) -> Unit = { _, _ -> },
    onRepostPost: (CommunityPost) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isPlusMember = settings?.plusMember == true || isPlaySubscribed
    val userLocation = settings?.country?.trim().orEmpty().ifBlank { "Global" }
    val userLocKey = normalizeLocationKey(userLocation)
    val defaultLocalOnly = settings?.locationOnlyPosts == true

    var draft by remember { mutableStateOf("") }
    var selectedMediaType by remember { mutableStateOf("TEXT") }
    var selectedMediaUri by remember { mutableStateOf<Uri?>(null) }
    var postLocalOnly by remember(defaultLocalOnly) { mutableStateOf(defaultLocalOnly) }
    var activeFilter by remember { mutableStateOf(FeedFilter.ALL) }
    var reportTarget by remember { mutableStateOf<CommunityPost?>(null) }
    var showUpgradeDialog by remember { mutableStateOf(false) }
    var showQuickGuide by remember { mutableStateOf(false) }

    LaunchedEffect(defaultLocalOnly) {
        postLocalOnly = defaultLocalOnly
    }

    // Zero-permission Android Photo Picker (Play policy compliant)
    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedMediaUri = uri
            if (selectedMediaType == "TEXT" || selectedMediaType == "VIDEO") {
                selectedMediaType = "PHOTO"
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedMediaUri = uri
            selectedMediaType = "VIDEO"
        }
    }

    val allPosts = (postsState as? UiState.Success)?.data.orEmpty()
    val filteredPosts = remember(allPosts, savedPosts, activeFilter, userLocKey) {
        when (activeFilter) {
            FeedFilter.ALL -> allPosts
            FeedFilter.SAVED -> savedPosts
            FeedFilter.GLOBAL -> allPosts.filter { it.locationScope != "LOCAL_ONLY" }
            FeedFilter.LOCAL -> allPosts.filter {
                userLocKey != "global" &&
                    normalizeLocationKey(it.locationKey.ifBlank { it.authorLocation }) == userLocKey
            }
            FeedFilter.WRITINGS -> allPosts.filter { it.mediaType == "TEXT" }
            FeedFilter.MEDIA -> allPosts.filter { it.mediaType in listOf("ART", "PHOTO", "VIDEO") }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(bottom = 88.dp)
        ) {
            // Open Twitter-like Composer Header
            item(key = "feed_composer") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        LinguaAvatar(
                            name = settings?.displayName?.ifBlank { "You" } ?: "You",
                            colorIndex = currentUserId.hashCode(),
                            size = 42.dp,
                            online = true,
                            plusMember = isPlusMember
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            OutlinedTextField(
                                value = draft,
                                onValueChange = { if (it.length <= 500) draft = it },
                                placeholder = {
                                    Text(
                                        if (isBanned) {
                                            "Posting is temporarily paused due to a 1-week ban."
                                        } else {
                                            "Share a thought, writing, or story with the world..."
                                        }
                                    )
                                },
                                enabled = !isBanned && !isPosting,
                                minLines = 2,
                                maxLines = 5,
                                shape = RoundedCornerShape(18.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                    focusedBorderColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("feed_composer_input")
                            )

                            if (selectedMediaUri != null) {
                                Spacer(Modifier.height(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        AsyncImage(
                                            model = selectedMediaUri,
                                            contentDescription = "Selected media preview",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = "${selectedMediaType.lowercase().replaceFirstChar { it.uppercase() }} attached",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = {
                                                selectedMediaUri = null
                                                selectedMediaType = "TEXT"
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Close,
                                                contentDescription = "Remove media",
                                                tint = MaterialTheme.colorScheme.onTertiaryContainer
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(8.dp))

                            // Action Row: Free/Plus media buttons + Audience toggle + Post button
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                IconButton(
                                    onClick = {
                                        selectedMediaType = "ART"
                                        imagePicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    enabled = !isBanned,
                                    modifier = Modifier.testTag("feed_attach_art")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Brush,
                                        contentDescription = "Share artwork (free)",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        selectedMediaType = "PHOTO"
                                        imagePicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    enabled = !isBanned,
                                    modifier = Modifier.testTag("feed_attach_photo")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.AddPhotoAlternate,
                                        contentDescription = "Share photo (free)",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (isPlusMember) {
                                            selectedMediaType = "VIDEO"
                                            videoPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                            )
                                        } else {
                                            showUpgradeDialog = true
                                        }
                                    },
                                    enabled = !isBanned,
                                    modifier = Modifier.testTag("feed_attach_video")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Videocam,
                                        contentDescription = "Share video (LinguaLink Plus)",
                                        tint = if (isPlusMember) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                Spacer(Modifier.weight(1f))

                                // Quick audience pill (Global vs Only My Location)
                                FilterChip(
                                    selected = postLocalOnly,
                                    onClick = {
                                        if (!postLocalOnly && userLocKey == "global") {
                                            onOpenProfileSettings()
                                        } else {
                                            postLocalOnly = !postLocalOnly
                                        }
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (postLocalOnly) Icons.Outlined.LocationOn else Icons.Outlined.Public,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = if (postLocalOnly) "Local" else "Global",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    modifier = Modifier.testTag("feed_scope_chip")
                                )

                                Spacer(Modifier.width(8.dp))

                                Button(
                                    onClick = {
                                        val text = draft.trim()
                                        if (text.isNotEmpty()) {
                                            onCreatePost(
                                                text,
                                                selectedMediaType,
                                                selectedMediaUri?.toString().orEmpty(),
                                                postLocalOnly
                                            )
                                            draft = ""
                                            selectedMediaUri = null
                                            selectedMediaType = "TEXT"
                                        }
                                    },
                                    enabled = draft.isNotBlank() && !isPosting && !isBanned,
                                    shape = RoundedCornerShape(20.dp),
                                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                                    modifier = Modifier.testTag("feed_post_button")
                                ) {
                                    if (isPosting) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Text("Post")
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(top = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Shield,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (isPlusMember) {
                                        "Safe global stream • Explicit posts trigger a 1-week ban • Video Plus active"
                                    } else {
                                        "Writings, photos & art are free • Video posts: $4.99/mo • Explicit = 1-week ban"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            }

            // Open Stream Filter Strip
            item(key = "feed_filters") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(FeedFilter.entries) { filter ->
                        val chipLabel = if (filter == FeedFilter.SAVED && savedPostIds.isNotEmpty()) {
                            "Saved (${savedPostIds.size})"
                        } else {
                            filter.label
                        }
                        FilterChip(
                            selected = activeFilter == filter,
                            onClick = { activeFilter = filter },
                            label = { Text(chipLabel) },
                            modifier = Modifier.testTag("feed_filter_${filter.name.lowercase()}")
                        )
                    }
                    item {
                        FilterChip(
                            selected = false,
                            onClick = { showQuickGuide = true },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.HelpOutline,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text("How to Use") },
                            modifier = Modifier.testTag("feed_quick_guide_chip")
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            }

            // Loading / Error / Empty / Posts
            when (postsState) {
                is UiState.Loading, UiState.Idle -> {
                    item(key = "feed_loading") {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 20.dp)
                        )
                    }
                }
                is UiState.Error -> {
                    item(key = "feed_error") {
                        Text(
                            text = postsState.message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
                is UiState.Success -> {
                    if (filteredPosts.isEmpty()) {
                        item(key = "feed_empty") {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 28.dp, vertical = 48.dp)
                            ) {
                                Icon(
                                    imageVector = when (activeFilter) {
                                        FeedFilter.LOCAL -> Icons.Outlined.LocationOn
                                        FeedFilter.SAVED -> Icons.Outlined.BookmarkBorder
                                        else -> Icons.Outlined.Public
                                    },
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(44.dp)
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = when {
                                        activeFilter == FeedFilter.SAVED -> "No saved posts yet"
                                        activeFilter == FeedFilter.LOCAL && userLocKey == "global" ->
                                            "Set your city or country first"
                                        activeFilter == FeedFilter.LOCAL ->
                                            "No local posts in $userLocation yet"
                                        else -> "No posts here yet"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = when {
                                        activeFilter == FeedFilter.SAVED ->
                                            "Tap the bookmark icon on any post to save it here."
                                        activeFilter == FeedFilter.LOCAL && userLocKey == "global" ->
                                            "Add your location in Profile so you can share and browse local-only writings."
                                        else ->
                                            "Be the first to share a friendly thought or writing above — everyone can read and translate for free!"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                if (activeFilter == FeedFilter.LOCAL && userLocKey == "global") {
                                    Spacer(Modifier.height(12.dp))
                                    TextButton(onClick = onOpenProfileSettings) {
                                        Text("Open Profile Settings")
                                    }
                                }
                            }
                        }
                    } else {
                        items(filteredPosts, key = { it.id }) { post ->
                            val isSaved = post.id in savedPostIds
                            OpenFeedPostRow(
                                post = post,
                                isMine = post.authorId == currentUserId,
                                liked = currentUserId in post.likedByUids,
                                isSaved = isSaved,
                                onToggleLike = { onToggleLike(post) },
                                onRepost = { onRepostPost(post) },
                                onShare = { sharePostViaSystemSheet(context, post) },
                                onToggleSave = { onToggleSavePost(post, isSaved) },
                                onDelete = { onDeletePost(post.id) },
                                onReport = { reportTarget = post }
                            )
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )
                        }
                    }
                }
            }

            // Subtle Free vs Plus footer note
            item(key = "feed_footer") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 18.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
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
                                text = "Free Global Community • Optional Plus",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Writings, pictures, art, chats, unlimited translations, quizzes & study video calls are completely free with no ads. Optional LinguaLink Plus ($4.99/mo) unlocks video posting.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!isPlusMember) {
                            TextButton(
                                onClick = { showUpgradeDialog = true },
                                modifier = Modifier.testTag("feed_upgrade_plus_button")
                            ) {
                                Text("Plus")
                            }
                        }
                    }
                }
            }
        }
    }

    reportTarget?.let { target ->
        ReportContentDialog(
            title = "Report Post from ${target.authorName}",
            onDismiss = { reportTarget = null },
            onSubmit = { reason ->
                onReportPost(target, reason)
                reportTarget = null
            }
        )
    }

    if (showUpgradeDialog) {
        PlusUpgradeDialog(
            formattedPrice = billingPrice,
            isBusy = isBillingBusy,
            statusMessage = billingStatusMessage,
            onDismiss = { showUpgradeDialog = false },
            onSubscribeClick = { onSubscribePlus() },
            onRestoreClick = { onRestorePurchases() }
        )
    }

    if (showQuickGuide) {
        QuickGuideDialog(onDismiss = { showQuickGuide = false })
    }
}

@Composable
private fun OpenFeedPostRow(
    post: CommunityPost,
    isMine: Boolean,
    liked: Boolean,
    isSaved: Boolean,
    onToggleLike: () -> Unit,
    onRepost: () -> Unit,
    onShare: () -> Unit,
    onToggleSave: () -> Unit,
    onDelete: () -> Unit,
    onReport: () -> Unit
) {
    val isMedia = post.mediaType in listOf("ART", "PHOTO", "VIDEO")
    val isLocalOnly = post.locationScope == "LOCAL_ONLY"

    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("feed_post_${post.id}")
    ) {
        LinguaAvatar(
            name = post.authorName,
            colorIndex = post.authorId.hashCode(),
            size = 42.dp,
            plusMember = post.mediaType == "VIDEO"
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            if (post.repostedFromAuthorName.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(bottom = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Repeat,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Reposted from ${post.repostedFromAuthorName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            // Author Header Line
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = post.authorName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                if (post.mediaType == "VIDEO") {
                    PlusBadgePill()
                }
                Spacer(Modifier.weight(1f))
                if (post.authorLang.isNotBlank()) {
                    LanguageTagPill(language = post.authorLang)
                }
            }

            // Location & Post Type Metadata Line
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(top = 2.dp)
            ) {
                Icon(
                    imageVector = if (isLocalOnly) Icons.Outlined.LocationOn else Icons.Outlined.Public,
                    contentDescription = null,
                    tint = if (isLocalOnly) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = buildString {
                        append(if (isLocalOnly) "Local only • ${post.authorLocation}" else post.authorLocation.ifBlank { "Global" })
                        if (isMedia) {
                            append(" • ")
                            append(post.mediaType.lowercase().replaceFirstChar { it.uppercase() })
                        }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isLocalOnly) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(8.dp))

            // Open writing body
            Text(
                text = post.caption,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Instant translation line
            if (post.translatedCaption.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = post.translatedCaption,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }

            // Optional Art / Photo / Video media block (Plus posts)
            if (isMedia && (post.drawableKey.isNotBlank() || post.mediaUri.isNotBlank())) {
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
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
                    }
                    if (post.mediaType == "VIDEO") {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(27.dp))
                                .background(Color.Black.copy(alpha = 0.55f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PlayCircle,
                                contentDescription = "Video post",
                                tint = Color.White,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            // Twitter-style action bar (minimum 48dp touch targets on all controls)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onToggleLike,
                    modifier = Modifier.testTag("like_feed_post_${post.id}")
                ) {
                    Icon(
                        imageVector = if (liked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Like post",
                        tint = if (liked) Color(0xFFE11D48) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = post.likesCount.toString(),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                IconButton(
                    onClick = onRepost,
                    modifier = Modifier.testTag("repost_feed_post_${post.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Repeat,
                        contentDescription = "Repost to feed",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                if (post.repostsCount > 0L) {
                    Text(
                        text = post.repostsCount.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onShare,
                    modifier = Modifier.testTag("share_feed_post_${post.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = "Share post",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }

                Spacer(Modifier.weight(1f))

                IconButton(
                    onClick = onToggleSave,
                    modifier = Modifier.testTag("save_feed_post_${post.id}")
                ) {
                    Icon(
                        imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = if (isSaved) "Remove from saved posts" else "Save post",
                        tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }

                if (isMine) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_feed_post_${post.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete post",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                } else {
                    IconButton(
                        onClick = onReport,
                        modifier = Modifier.testTag("report_feed_post_${post.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Flag,
                            contentDescription = "Report explicit content",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}
