package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Copyright
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CommunityPost
import com.example.data.FriendEntry
import com.example.data.PRODUCT_ID_PLUS_MONTHLY
import com.example.data.PeerCandidate
import com.example.data.RecentActivity
import com.example.data.SHARED_INTERESTS
import com.example.data.SUPPORTED_LANGUAGES
import com.example.data.SavedProfile
import com.example.data.UiState
import com.example.data.UserSettings
import com.example.ui.components.AppLanguagePickerDialog
import com.example.ui.components.LanguagePickerDialog
import com.example.ui.components.LinguaAvatar
import com.example.ui.components.PlusBadgePill
import com.example.ui.components.ProfileLibraryCard
import com.example.ui.components.QuickGuideDialog
import com.example.ui.components.RetrieveAccountDialog
import com.example.ui.components.SetupRecoveryDialog
import com.example.ui.components.SocialAccountsCard
import com.example.ui.components.copyRecoveryTextToClipboard
import com.example.ui.theme.ThemePreset
import com.example.util.AccountRecoveryManager
import com.example.util.AppLanguageManager
import com.example.util.LocalAppStrings
import com.example.util.PendingRecoveryRequest
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    settings: UserSettings?,
    activityState: UiState<List<RecentActivity>>,
    selectedPreset: ThemePreset,
    darkMode: Boolean,
    notificationsEnabled: Boolean,
    onSaveProfile: (
        name: String,
        country: String,
        bio: String,
        nativeLang: String,
        targetLang: String,
        interests: List<String>,
        discoverable: Boolean,
        locationOnlyPosts: Boolean
    ) -> Unit,
    onToggleLocationOnly: (Boolean) -> Unit,
    onSelectThemePreset: (ThemePreset) -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onSetPlusTier: (Boolean) -> Unit,
    onMarkActivityRead: (List<RecentActivity>) -> Unit,
    acceptedPolicyVersion: String = "",
    onAcceptPolicy: (String) -> Unit = {},
    blockScreenshots: Boolean = false,
    onToggleBlockScreenshots: (Boolean) -> Unit = {},
    autoSignInEnabled: Boolean = true,
    onToggleAutoSignIn: (Boolean) -> Unit = {},
    appLanguageTag: String = "en",
    onSelectAppLanguage: (String) -> Unit = {},
    savedProfilesCount: Int = 0,
    savedPostsCount: Int = 0,
    savedPosts: List<CommunityPost> = emptyList(),
    savedProfiles: List<SavedProfile> = emptyList(),
    friends: List<FriendEntry> = emptyList(),
    onRemoveSavedPost: (CommunityPost) -> Unit = {},
    onRemoveSavedProfile: (PeerCandidate) -> Unit = {},
    onRemoveFriend: (PeerCandidate) -> Unit = {},
    onMessagePeer: (PeerCandidate) -> Unit = {},
    onUpdateSocialLinks: (Map<String, String>, Boolean) -> Unit = { _, _ -> },
    onStatusMessage: (String) -> Unit = {},
    isRecoveryBusy: Boolean = false,
    recoveryStatusMessage: String? = null,
    onClearRecoveryStatus: () -> Unit = {},
    onSetupRecovery: (
        type: String,
        vaultId: String,
        secret: String,
        hint: String,
        onSaved: (String) -> Unit
    ) -> Unit = { _, _, _, _, _ -> },
    onRetrieveAccount: (PendingRecoveryRequest, (Boolean) -> Unit) -> Unit = { _, _ -> },
    onRemoveRecovery: () -> Unit = {},
    billingPrice: String = "$4.99",
    isPlaySubscribed: Boolean = false,
    isBillingBusy: Boolean = false,
    billingStatusMessage: String? = null,
    onSubscribePlus: () -> Unit = {},
    onRestorePurchases: () -> Unit = {},
    onDeleteAccountData: () -> Unit = {},
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val activeAppLanguage = remember(appLanguageTag) { AppLanguageManager.findOption(appLanguageTag) }
    var displayName by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    var nativeLang by remember { mutableStateOf("English") }
    var targetLang by remember { mutableStateOf("Spanish") }
    var interests by remember { mutableStateOf<List<String>>(emptyList()) }
    var discoverable by remember { mutableStateOf(true) }
    var locationOnlyPosts by remember { mutableStateOf(false) }
    var showUpgradeDialog by remember { mutableStateOf(false) }
    var showQuickGuide by remember { mutableStateOf(false) }
    var showTargetLanguagePicker by remember { mutableStateOf(false) }
    var showAppLanguagePicker by remember { mutableStateOf(false) }
    var activeLegalSection by remember { mutableStateOf<LegalSection?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showSetupRecoveryDialog by remember { mutableStateOf(false) }
    var showRetrieveRecoveryDialog by remember { mutableStateOf(false) }
    var showRemoveRecoveryConfirm by remember { mutableStateOf(false) }
    var recoveryIdCopied by remember { mutableStateOf(false) }

    LaunchedEffect(settings) {
        if (settings != null) {
            displayName = settings.displayName
            country = settings.country
            bio = settings.bio
            nativeLang = settings.nativeLanguage
            targetLang = settings.targetLanguage
            interests = settings.interests
            discoverable = true
            locationOnlyPosts = settings.locationOnlyPosts
        }
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        onToggleNotifications(granted)
    }

    val activities = (activityState as? UiState.Success)?.data.orEmpty()
    val isPlus = settings?.plusMember == true || isPlaySubscribed
    val isVerifiedController = remember {
        val u = Firebase.auth.currentUser
        u != null && u.isEmailVerified && u.email.equals(LegalConstants.OWNER_EMAIL, ignoreCase = true)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Profile Header
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(18.dp)
                ) {
                    LinguaAvatar(
                        name = displayName.ifBlank { "Learner" },
                        colorIndex = (settings?.userId ?: "").hashCode(),
                        size = 64.dp,
                        online = true,
                        plusMember = isPlus
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = displayName.ifBlank { "LinguaLink Learner" },
                                style = MaterialTheme.typography.titleLarge
                            )
                            if (isPlus) PlusBadgePill()
                        }
                        if (isVerifiedController) {
                            Spacer(Modifier.height(4.dp))
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.testTag("owner_controller_badge")
                            ) {
                                Text(
                                    text = "Registered Owner & Controller",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "$nativeLang → $targetLang • ${country.ifBlank { "Global" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val totalFriends = friends.size
                        val totalSavedProfiles = if (savedProfiles.isNotEmpty()) savedProfiles.size else savedProfilesCount
                        val totalSavedPosts = if (savedPosts.isNotEmpty()) savedPosts.size else savedPostsCount
                        if (totalFriends > 0 || totalSavedProfiles > 0 || totalSavedPosts > 0) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "$totalFriends ${if (totalFriends == 1) "friend" else "friends"} • $totalSavedProfiles saved ${if (totalSavedProfiles == 1) "profile" else "profiles"} • $totalSavedPosts saved ${if (totalSavedPosts == 1) "post" else "posts"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // My Library & Friends (Bookmarked Posts, Saved Profiles, Added Friends)
        item {
            ProfileLibraryCard(
                savedPosts = savedPosts,
                savedProfiles = savedProfiles,
                friends = friends,
                onRemoveSavedPost = onRemoveSavedPost,
                onRemoveSavedProfile = onRemoveSavedProfile,
                onRemoveFriend = onRemoveFriend,
                onMessagePeer = onMessagePeer
            )
        }

        // Connected Social Media Accounts
        item {
            SocialAccountsCard(
                socialLinks = settings?.socialLinks.orEmpty(),
                showSocialLinksPublic = settings?.showSocialLinksPublic ?: true,
                onUpdateSocialLinks = onUpdateSocialLinks,
                onStatusMessage = onStatusMessage
            )
        }

        // LinguaLink Plus Tier Card (Creator Program compliant — ad-free!)
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isPlus) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isPlus) "LinguaLink Plus Active" else "LinguaLink Plus • $billingPrice / mo",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "The entire LinguaLink app is 100% free and ad-free — open global feed writings, pictures, art, chats, shared rooms, unlimited real-time translations, quizzes, voice coaching, and free study video rooms. Optional LinguaLink Plus ($billingPrice/mo via Google Play) only unlocks video posting.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (!billingStatusMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.85f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = billingStatusMessage,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    if (isPlus) {
                        OutlinedButton(
                            onClick = {
                                val pkg = context.packageName
                                val playUri = Uri.parse(
                                    "https://play.google.com/store/account/subscriptions?sku=$PRODUCT_ID_PLUS_MONTHLY&package=$pkg"
                                )
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, playUri))
                                }
                            },
                            modifier = Modifier.testTag("manage_plus_subscription_button")
                        ) {
                            Text("Manage in Google Play")
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { showUpgradeDialog = true },
                                enabled = !isBillingBusy,
                                modifier = Modifier.testTag("profile_upgrade_plus_button")
                            ) {
                                Text("Subscribe ($billingPrice/mo)")
                            }
                            OutlinedButton(
                                onClick = onRestorePurchases,
                                enabled = !isBillingBusy,
                                modifier = Modifier.testTag("profile_restore_purchases_button")
                            ) {
                                Text("Restore")
                            }
                        }
                    }
                }
            }
        }

        // App Language Preference Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .clickable { showAppLanguagePicker = true }
                    .testTag("profile_app_language_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Language,
                                contentDescription = strings.appLanguage,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.appLanguage,
                            style = MaterialTheme.typography.titleMedium
                        )
                        val subtitle = if (activeAppLanguage.tag.isBlank()) {
                            "${strings.systemDefault} • ${strings.followsDeviceLanguage}"
                        } else {
                            "${activeAppLanguage.nativeName} • ${activeAppLanguage.englishName}"
                        }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = { showAppLanguagePicker = true },
                        modifier = Modifier.testTag("profile_change_app_language_button")
                    ) {
                        Text(strings.change)
                    }
                }
            }
        }

        // Theme & Appearance
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Palette, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.themesAndDarkMode, style = MaterialTheme.typography.titleMedium)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.DarkMode, null, Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.darkMode, style = MaterialTheme.typography.bodyMedium)
                        }
                        Switch(
                            checked = darkMode,
                            onCheckedChange = onToggleDarkMode,
                            modifier = Modifier.testTag("dark_mode_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ThemePreset.entries.forEach { preset ->
                            val selected = preset == selectedPreset
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onSelectThemePreset(preset) }
                                    .padding(vertical = 6.dp)
                                    .testTag("theme_preset_${preset.name.lowercase()}")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(preset.swatch)
                                        .then(
                                            if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                            else Modifier
                                        )
                                ) {
                                    if (selected) {
                                        Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(20.dp))
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = preset.displayName.substringBefore(" "),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.Notifications, null, Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(strings.pushNotifications, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    strings.pushNotificationsDesc,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = notificationsEnabled,
                            onCheckedChange = { enable ->
                                if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onToggleNotifications(enable)
                                }
                            },
                            modifier = Modifier.testTag("notifications_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Login, null, Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(strings.autoSignIn, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    strings.autoSignInDesc,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = autoSignInEnabled,
                            onCheckedChange = onToggleAutoSignIn,
                            modifier = Modifier.testTag("auto_sign_in_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.LocationOn, null, Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(strings.onlyMyLocation, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = if (locationOnlyPosts) {
                                        "New posts visible only in ${country.ifBlank { "your location (set below)" }}"
                                    } else {
                                        "Off — everyone worldwide sees your posts on the open Feed"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = locationOnlyPosts,
                            onCheckedChange = { enable ->
                                locationOnlyPosts = enable
                                onToggleLocationOnly(enable)
                            },
                            modifier = Modifier.testTag("location_only_switch")
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Safety rule: Explicit content is automatically blocked everywhere on LinguaLink. Discovered or reported violations result in a 1-week ban.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Editable Profile & Matchmaking Interests
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.editProfileTitle, style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text(strings.displayName) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = country,
                        onValueChange = { country = it },
                        label = { Text(strings.countryOrCity) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it },
                        label = { Text(strings.shortBio) },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Target Language: $targetLang", style = MaterialTheme.typography.labelMedium)
                        TextButton(
                            onClick = { showTargetLanguagePicker = true },
                            modifier = Modifier.testTag("profile_any_language_button")
                        ) {
                            Text("All ${SUPPORTED_LANGUAGES.size}+ / Custom")
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(SUPPORTED_LANGUAGES.filter { it.name != "English" }) { lang ->
                            FilterChip(
                                selected = targetLang == lang.name,
                                onClick = { targetLang = lang.name },
                                label = { Text(lang.name) }
                            )
                        }
                    }
                    Text("Your Interests (${interests.size}/10)", style = MaterialTheme.typography.labelMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        SHARED_INTERESTS.forEach { tag ->
                            val selected = tag in interests
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    interests = when {
                                        selected -> interests - tag
                                        interests.size < 10 -> interests + tag
                                        else -> interests
                                    }
                                },
                                label = { Text(tag) }
                            )
                        }
                    }
                    Button(
                        onClick = {
                            onSaveProfile(
                                displayName,
                                country,
                                bio,
                                nativeLang,
                                targetLang,
                                interests,
                                discoverable,
                                locationOnlyPosts
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_profile_button")
                    ) {
                        Text(strings.saveProfile)
                    }
                }
            }
        }

        // Offline Recent Activity Feed
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.History, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.recentActivity, style = MaterialTheme.typography.titleMedium)
                }
                if (activities.any { !it.read }) {
                    TextButton(onClick = { onMarkActivityRead(activities) }) {
                        Text(strings.markRead)
                    }
                }
            }
        }

        if (activities.isEmpty()) {
            item {
                Text(
                    "Your recent matches, quizzes, pronunciation scores, and likes appear here even offline.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        } else {
            items(activities.take(10), key = { it.id }) { act ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (act.read) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(act.title, style = MaterialTheme.typography.titleSmall)
                        Text(act.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // Account Recovery & Encrypted Backup
        item {
            val activeVaultId = settings?.recoveryVaultId.orEmpty()
            val hasRecovery = activeVaultId.isNotBlank()
            val recoveryLabel = if (settings?.recoveryType == "PASSWORD") "Recovery Password" else "Recovery Code"
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Key, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.accountRecoveryTitle, style = MaterialTheme.typography.titleMedium)
                    }

                    Text(
                        text = if (hasRecovery) {
                            "Protected • $recoveryLabel active"
                        } else {
                            "Not set up yet — create a Recovery Code or Password to back up and retrieve your profile and saved phrases."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (hasRecovery) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (hasRecovery) FontWeight.SemiBold else FontWeight.Normal
                    )

                    if (hasRecovery) {
                        val formattedId = AccountRecoveryManager.formatVaultId(activeVaultId)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Recovery ID",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = formattedId,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        modifier = Modifier.testTag("profile_recovery_id_text")
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        copyRecoveryTextToClipboard(
                                            context = context,
                                            label = "LinguaLink Recovery ID",
                                            text = formattedId,
                                            sensitive = false
                                        )
                                        recoveryIdCopied = true
                                    },
                                    modifier = Modifier.testTag("copy_profile_recovery_id_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ContentCopy,
                                        contentDescription = "Copy Recovery ID"
                                    )
                                }
                            }
                        }
                        if (recoveryIdCopied) {
                            Text(
                                text = "Recovery ID copied.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    if (!recoveryStatusMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
                            ) {
                                Text(
                                    text = recoveryStatusMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = onClearRecoveryStatus) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Dismiss status message",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = {
                                recoveryIdCopied = false
                                onClearRecoveryStatus()
                                showSetupRecoveryDialog = true
                            },
                            enabled = !isRecoveryBusy,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("open_recovery_setup_button")
                        ) {
                            Text(if (hasRecovery) strings.update else strings.setUp)
                        }
                        OutlinedButton(
                            onClick = {
                                onClearRecoveryStatus()
                                showRetrieveRecoveryDialog = true
                            },
                            enabled = !isRecoveryBusy,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("open_recovery_retrieve_button")
                        ) {
                            Text(strings.retrieveBackup)
                        }
                    }

                    if (hasRecovery) {
                        TextButton(
                            onClick = { showRemoveRecoveryConfirm = true },
                            enabled = !isRecoveryBusy,
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            modifier = Modifier.testTag("remove_recovery_button")
                        ) {
                            Text(strings.removeRecoveryVault)
                        }
                    }

                    Text(
                        text = "Protected with PBKDF2 hashing and AES-256-GCM encryption. No plaintext code or password is stored. Hardware-bound E2EE message keys remain device-bound.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Legal, License & Privacy Center
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Gavel, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Legal, License & Privacy", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = if (acceptedPolicyVersion == LegalConstants.POLICY_VERSION) {
                            "Acknowledged • Policy v${LegalConstants.POLICY_VERSION}"
                        } else {
                            "Review copyright license, privacy policy & creator protections."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )

                    LegalMenuRow(
                        icon = Icons.Outlined.HelpOutline,
                        title = "How to Use & Disclaimer",
                        subtitle = "Quick simple steps, tips & important community notes",
                        onClick = { showQuickGuide = true },
                        testTag = "profile_quick_guide_row"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    LegalMenuRow(
                        icon = Icons.Outlined.Copyright,
                        title = "License & Copyright ©",
                        subtitle = "All rights reserved • Creator ownership",
                        onClick = { activeLegalSection = LegalSection.LICENSE },
                        testTag = "open_license_row"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    LegalMenuRow(
                        icon = Icons.Outlined.PrivacyTip,
                        title = "Privacy Policy",
                        subtitle = "Ad-free, third-party & app-sale transfer disclosures",
                        onClick = { activeLegalSection = LegalSection.PRIVACY },
                        testTag = "open_privacy_row"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    LegalMenuRow(
                        icon = Icons.Outlined.Gavel,
                        title = "Terms, Liability & DMCA",
                        subtitle = "1-week ban rule, disclaimers & indemnification",
                        onClick = { activeLegalSection = LegalSection.TERMS },
                        testTag = "open_terms_row"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    LegalMenuRow(
                        icon = Icons.Outlined.Shield,
                        title = "Creator & Security Protocols",
                        subtitle = "E2EE DMs, Keystore RSA/AES-256, App Check & HTTPS",
                        onClick = { activeLegalSection = LegalSection.SECURITY },
                        testTag = "open_security_row"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Block Screenshots & Recording",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "Protects chats and screens with system FLAG_SECURE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = blockScreenshots,
                            onCheckedChange = onToggleBlockScreenshots,
                            modifier = Modifier.testTag("block_screenshots_switch")
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("delete_account_data_button")
                    ) {
                        Icon(Icons.Outlined.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Delete My Data & Sign Out")
                    }
                }
            }
        }

        // Sign Out + Copyright Footer
        item {
            Spacer(Modifier.height(6.dp))
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(strings.signOut)
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "${LegalConstants.COPYRIGHT_NOTICE} • Policy v${LegalConstants.POLICY_VERSION}\n${LegalConstants.OWNER_CONTROLLER_LABEL}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }

    activeLegalSection?.let { section ->
        LegalDocumentDialog(
            initialSection = section,
            showAcceptButton = true,
            acceptedVersion = acceptedPolicyVersion,
            onAccept = { onAcceptPolicy(LegalConstants.POLICY_VERSION) },
            onDismiss = { activeLegalSection = null }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            icon = {
                Icon(Icons.Outlined.DeleteForever, contentDescription = null, tint = MaterialTheme.colorScheme.error)
            },
            title = { Text("Delete Your Account Data?") },
            text = {
                Text(
                    "This removes your profile, saved phrases, recent activity, and authored posts from LinguaLink, then signs you out. Moderation records (such as active bans) are retained to protect the community.",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccountData()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_data_button")
                ) {
                    Text("Delete & Sign Out")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showAppLanguagePicker) {
        AppLanguagePickerDialog(
            selectedTag = appLanguageTag,
            onSelect = onSelectAppLanguage,
            onDismiss = { showAppLanguagePicker = false }
        )
    }

    if (showSetupRecoveryDialog) {
        SetupRecoveryDialog(
            initialVaultId = settings?.recoveryVaultId.orEmpty(),
            isBusy = isRecoveryBusy,
            externalError = recoveryStatusMessage,
            onClearExternalError = onClearRecoveryStatus,
            onDismiss = {
                onClearRecoveryStatus()
                showSetupRecoveryDialog = false
            },
            onSave = { type, vid, secret, hint, onSaved ->
                onSetupRecovery(type, vid, secret, hint, onSaved)
            }
        )
    }

    if (showRetrieveRecoveryDialog) {
        RetrieveAccountDialog(
            title = "Retrieve Account Backup",
            subtitle = "Enter your Recovery Code or Recovery Password to decrypt and restore your profile, language settings, and saved phrases into this account. Hardware-bound E2EE message keys remain device-bound.",
            confirmLabel = "Retrieve Backup",
            isBusy = isRecoveryBusy,
            externalError = recoveryStatusMessage,
            onClearExternalError = onClearRecoveryStatus,
            onDismiss = {
                onClearRecoveryStatus()
                showRetrieveRecoveryDialog = false
            },
            onSubmit = { req ->
                onRetrieveAccount(req) { ok ->
                    if (ok) {
                        onClearRecoveryStatus()
                        showRetrieveRecoveryDialog = false
                    }
                }
            }
        )
    }

    if (showRemoveRecoveryConfirm) {
        AlertDialog(
            onDismissRequest = { showRemoveRecoveryConfirm = false },
            icon = {
                Icon(Icons.Outlined.Key, contentDescription = null, tint = MaterialTheme.colorScheme.error)
            },
            title = { Text("Remove Recovery Vault?") },
            text = {
                Text(
                    "Your encrypted recovery backup will be deleted. You will still be able to sign in with Google, and you can create a new recovery code or password anytime.",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRemoveRecoveryConfirm = false
                        onRemoveRecovery()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_remove_recovery_button")
                ) {
                    Text("Remove Vault")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveRecoveryConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showQuickGuide) {
        QuickGuideDialog(onDismiss = { showQuickGuide = false })
    }

    if (showTargetLanguagePicker) {
        LanguagePickerDialog(
            selectedLanguage = targetLang,
            includeEnglish = true,
            onSelect = { targetLang = it },
            onDismiss = { showTargetLanguagePicker = false }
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
}

@Composable
private fun LegalMenuRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}
