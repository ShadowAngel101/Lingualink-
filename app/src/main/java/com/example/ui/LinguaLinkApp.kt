package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.HistoryEdu
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.LinguaLinkBillingManager
import com.example.data.LocalNotificationHelper
import com.example.data.ThemePrefs
import com.example.data.UiState
import com.example.ui.auth.signOutLinguaLink
import com.example.ui.components.ActiveBanBanner
import com.example.ui.components.AiAssistantScreen
import com.example.ui.components.AncientScholarScreen
import com.example.ui.components.OfflineStatusBanner
import com.example.ui.screens.ArchitectGameScreen
import com.example.ui.screens.ChatDetailScreen
import com.example.ui.screens.ChatsScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.FeedScreen
import com.example.ui.screens.LearnScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ShareRoomDialog
import com.example.ui.theme.ThemePreset
import com.example.util.ContentModeration
import com.example.util.LocalAppStrings
import com.example.util.PendingRecoveryRequest
import com.example.util.observeNetworkConnectivity
import kotlinx.coroutines.launch

enum class LinguaTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    FEED("Feed", Icons.Rounded.Public, Icons.Outlined.Public),
    CHATS("Chats", Icons.Rounded.Forum, Icons.Outlined.Forum),
    DISCOVER("Discover", Icons.Rounded.Explore, Icons.Outlined.Explore),
    LEARN("Learn", Icons.Rounded.School, Icons.Outlined.School),
    PROFILE("Profile", Icons.Rounded.Person, Icons.Outlined.Person)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LinguaLinkApp(
    viewModel: LinguaLinkViewModel,
    themePrefs: ThemePrefs,
    onSelectThemePreset: (ThemePreset) -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onToggleAutoTranslate: (Boolean) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onAcceptPolicy: (String) -> Unit = {},
    onToggleBlockScreenshots: (Boolean) -> Unit = {},
    onToggleAutoSignIn: (Boolean) -> Unit = {},
    onSelectAppLanguage: (String) -> Unit = {},
    pendingRecoveryRequest: PendingRecoveryRequest? = null,
    onConsumePendingRecovery: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalAppStrings.current
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val isOnline by context.observeNetworkConnectivity().collectAsStateWithLifecycle(initialValue = true)
    val userSettings by viewModel.userSettings.collectAsStateWithLifecycle()
    val publicRoomsState by viewModel.publicRoomsState.collectAsStateWithLifecycle()
    val directRoomsState by viewModel.directRoomsState.collectAsStateWithLifecycle()
    val sharedRoomsState by viewModel.sharedRoomsState.collectAsStateWithLifecycle()
    val shareRoomTarget by viewModel.shareRoomTarget.collectAsStateWithLifecycle()
    val shareInviteCode by viewModel.shareInviteCode.collectAsStateWithLifecycle()
    val isPreparingShare by viewModel.isPreparingShare.collectAsStateWithLifecycle()
    val isJoiningRoom by viewModel.isJoiningRoom.collectAsStateWithLifecycle()
    val visibleFeedPostsState by viewModel.visibleFeedPosts.collectAsStateWithLifecycle()
    val userModeration by viewModel.userModeration.collectAsStateWithLifecycle()
    val isPostingToFeed by viewModel.isPostingToFeed.collectAsStateWithLifecycle()
    val activityState by viewModel.recentActivityState.collectAsStateWithLifecycle()
    val savedPhrasesState by viewModel.savedPhrasesState.collectAsStateWithLifecycle()
    val savedProfilesState by viewModel.savedProfilesState.collectAsStateWithLifecycle()
    val savedPostsState by viewModel.savedPostsState.collectAsStateWithLifecycle()
    val friendsState by viewModel.friendsState.collectAsStateWithLifecycle()
    val savedProfiles = (savedProfilesState as? UiState.Success)?.data.orEmpty()
    val savedProfileIds = remember(savedProfiles) { savedProfiles.map { it.peerId }.toSet() }
    val savedPostsRaw = (savedPostsState as? UiState.Success)?.data.orEmpty()
    val savedPostIds = remember(savedPostsRaw) { savedPostsRaw.map { it.postId.ifBlank { it.id } }.toSet() }
    val savedPosts = remember(savedPostsRaw) { savedPostsRaw.map { it.toCommunityPost() } }
    val friends = (friendsState as? UiState.Success)?.data.orEmpty()
    val friendIds = remember(friends) { friends.map { it.peerId }.toSet() }

    val activeRoom by viewModel.activeRoom.collectAsStateWithLifecycle()
    val activeMessagesState by viewModel.activeMessagesState.collectAsStateWithLifecycle()
    val chatTargetLanguage by viewModel.chatTargetLanguage.collectAsStateWithLifecycle()
    val isSending by viewModel.isSendingMessage.collectAsStateWithLifecycle()
    val translatingMessageId by viewModel.isTranslatingId.collectAsStateWithLifecycle()
    val quickTranslationState by viewModel.quickTranslationState.collectAsStateWithLifecycle()
    val myKeyFingerprint by viewModel.myKeyFingerprint.collectAsStateWithLifecycle()
    val peerKeyFingerprint by viewModel.peerKeyFingerprint.collectAsStateWithLifecycle()
    val safetyNumber by viewModel.safetyNumber.collectAsStateWithLifecycle()
    val strictPrivateMode by viewModel.strictPrivateMode.collectAsStateWithLifecycle()

    val peers by viewModel.matchedPeers.collectAsStateWithLifecycle()
    val selectedInterests by viewModel.selectedInterestFilters.collectAsStateWithLifecycle()
    val matchLanguageFilter by viewModel.matchLanguageFilter.collectAsStateWithLifecycle()
    val matchSearchQuery by viewModel.matchSearchQuery.collectAsStateWithLifecycle()

    val quizState by viewModel.quizState.collectAsStateWithLifecycle()
    val pronunciationState by viewModel.pronunciationState.collectAsStateWithLifecycle()
    val activeVideoRoom by viewModel.activeVideoRoom.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val isRecoveryBusy by viewModel.isRecoveryBusy.collectAsStateWithLifecycle()
    val recoveryStatusMessage by viewModel.recoveryStatusMessage.collectAsStateWithLifecycle()
    val assistantMessages by viewModel.assistantMessages.collectAsStateWithLifecycle()
    val assistantBusy by viewModel.assistantBusy.collectAsStateWithLifecycle()
    val assistantError by viewModel.assistantError.collectAsStateWithLifecycle()
    val assistantTargetLanguage by viewModel.assistantTargetLanguage.collectAsStateWithLifecycle()
    val effectiveAssistantLanguage = assistantTargetLanguage
        .ifBlank { userSettings?.targetLanguage.orEmpty() }
        .ifBlank { "Spanish" }
    val ancientMessages by viewModel.ancientMessages.collectAsStateWithLifecycle()
    val ancientBusy by viewModel.ancientBusy.collectAsStateWithLifecycle()
    val ancientError by viewModel.ancientError.collectAsStateWithLifecycle()
    val ancientTargetLanguage by viewModel.ancientTargetLanguage.collectAsStateWithLifecycle()
    val architectLanguage by viewModel.architectLanguage.collectAsStateWithLifecycle()
    val effectiveArchitectLanguage = architectLanguage
        .ifBlank { userSettings?.targetLanguage.orEmpty() }
        .ifBlank { "Spanish" }
    val architectFlashcardsState by viewModel.architectFlashcardsState.collectAsStateWithLifecycle()
    val architectMessages by viewModel.architectMessages.collectAsStateWithLifecycle()
    val architectMistakes by viewModel.architectMistakes.collectAsStateWithLifecycle()
    val architectBrushUpFeedback by viewModel.architectBrushUpFeedback.collectAsStateWithLifecycle()
    val architectBusy by viewModel.architectBusy.collectAsStateWithLifecycle()
    val architectError by viewModel.architectError.collectAsStateWithLifecycle()

    val billingManager = remember(context) {
        LinguaLinkBillingManager(context) { receipt ->
            viewModel.recordSubscriptionReceipt(receipt)
        }
    }
    val billingState by billingManager.state.collectAsStateWithLifecycle()

    DisposableEffect(billingManager) {
        billingManager.startConnection()
        onDispose { billingManager.endConnection() }
    }

    LaunchedEffect(billingState.isSubscribed) {
        viewModel.onPlaySubscriptionChanged(billingState.isSubscribed)
    }

    val findActivity: () -> Activity? = remember(context) {
        {
            var curr: Context? = context
            while (curr is ContextWrapper) {
                if (curr is Activity) break
                curr = curr.baseContext
            }
            curr as? Activity
        }
    }

    LaunchedEffect(pendingRecoveryRequest) {
        val req = pendingRecoveryRequest ?: return@LaunchedEffect
        onConsumePendingRecovery()
        viewModel.retrieveAccountFromVault(req)
    }

    val bannedUntilMillis = userModeration?.bannedUntil?.toDate()?.time
    val isBanned = ContentModeration.isBanActive(bannedUntilMillis)
    val banRemaining = if (isBanned && bannedUntilMillis != null) {
        ContentModeration.formatRemainingBan(bannedUntilMillis)
    } else ""
    val banReason = userModeration?.reason.orEmpty()

    var currentTab by remember { mutableStateOf(LinguaTab.FEED) }
    var showAiAssistant by remember { mutableStateOf(false) }
    var showAncientScholar by remember { mutableStateOf(false) }
    var showArchitectGame by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val unreadCount = ((activityState as? UiState.Success)?.data.orEmpty()).count { !it.read }
    val videoRooms = ((publicRoomsState as? UiState.Success)?.data.orEmpty())
        .filter { it.roomType == "STUDY_VIDEO" || it.roomType == "NATIVE" }

    // If inside an active real-time chat room, display full immersive ChatDetailScreen
    val openRoom = activeRoom
    if (openRoom != null) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                AnimatedVisibility(visible = !isOnline) {
                    OfflineStatusBanner()
                }
                AnimatedVisibility(visible = isBanned) {
                    ActiveBanBanner(remaining = banRemaining, reason = banReason)
                }
                ChatDetailScreen(
                    room = openRoom,
                    currentUserId = viewModel.currentUserId,
                    messagesState = activeMessagesState,
                    targetLanguage = chatTargetLanguage,
                    autoTranslate = themePrefs.autoTranslate,
                    isSending = isSending,
                    isBanned = isBanned,
                    isDirectE2ee = openRoom.roomType == "DIRECT",
                    myKeyFingerprint = myKeyFingerprint,
                    peerKeyFingerprint = peerKeyFingerprint,
                    safetyNumber = safetyNumber,
                    strictPrivateMode = strictPrivateMode,
                    onToggleStrictPrivate = { viewModel.setStrictPrivateMode(it) },
                    translatingMessageId = translatingMessageId,
                    quickTranslationState = quickTranslationState,
                    pronunciationState = pronunciationState,
                    onBack = { viewModel.closeActiveRoom() },
                    onChangeTargetLanguage = { viewModel.setChatTargetLanguage(it) },
                    onToggleAutoTranslate = onToggleAutoTranslate,
                    onSendMessage = { text ->
                        viewModel.sendChatMessage(
                            englishText = text,
                            autoTranslate = themePrefs.autoTranslate,
                            onNewPartnerReply = { sender, replyPreview ->
                                if (themePrefs.notificationsEnabled) {
                                    LocalNotificationHelper.showNotification(
                                        context = context,
                                        title = sender,
                                        body = replyPreview,
                                        isLike = false
                                    )
                                }
                            }
                        )
                    },
                    onTranslateMessage = { msg, lang -> viewModel.translateExistingMessage(msg, lang) },
                    onPreviewTranslation = { txt, lang -> viewModel.previewTranslation(txt, lang) },
                    onClearQuickTranslation = { viewModel.clearQuickTranslation() },
                    onSavePhrase = { en, tr, lang, ph -> viewModel.savePhrase(en, tr, lang, ph) },
                    onEvaluatePronunciation = { lang, target, heard ->
                        viewModel.evaluatePronunciation(lang, target, heard)
                    },
                    onClearPronunciation = { viewModel.clearPronunciationFeedback() },
                    onStartVideoCall = { room ->
                        viewModel.joinVideoRoom(room)
                        viewModel.closeActiveRoom()
                        currentTab = LinguaTab.LEARN
                    },
                    onShareRoom = { room -> viewModel.requestShareRoom(room) },
                    onReportMessage = { msg, reason -> viewModel.reportMessage(msg, reason) },
                    onStatusMessage = { viewModel.setBannerMessage(it) }
                )
            }
        }
        shareRoomTarget?.let { targetRoom ->
            ShareRoomDialog(
                room = targetRoom,
                inviteCode = shareInviteCode,
                isCreator = targetRoom.createdBy == viewModel.currentUserId,
                isLoading = isPreparingShare,
                onRegenerateCode = { viewModel.regenerateInviteCode(targetRoom) },
                onCopied = { viewModel.setBannerMessage("Invite code copied to clipboard!") },
                onDismiss = { viewModel.dismissShareRoom() }
            )
        }
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = when (currentTab) {
                                    LinguaTab.FEED -> strings.titleFeed
                                    LinguaTab.CHATS -> strings.titleChats
                                    LinguaTab.DISCOVER -> strings.titleDiscover
                                    LinguaTab.LEARN -> strings.titleLearn
                                    LinguaTab.PROFILE -> strings.titleProfile
                                },
                                style = MaterialTheme.typography.headlineSmall
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { showAncientScholar = true },
                            modifier = Modifier.testTag("open_ancient_scholar_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.HistoryEdu,
                                contentDescription = strings.openAncientScholarCd,
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                        }
                        IconButton(
                            onClick = { showAiAssistant = true },
                            modifier = Modifier.testTag("open_ai_assistant_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = strings.openLinguaGuideCd,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = { currentTab = LinguaTab.PROFILE },
                            modifier = Modifier.testTag("activity_bell_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (unreadCount > 0) {
                                        Badge { Text(unreadCount.coerceAtMost(9).toString()) }
                                    }
                                }
                            ) {
                                Icon(Icons.Outlined.Notifications, contentDescription = strings.notificationsCd)
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        LinguaTab.entries.forEach { tab ->
                            val selected = tab == currentTab
                            val tabLabel = when (tab) {
                                LinguaTab.FEED -> strings.tabFeed
                                LinguaTab.CHATS -> strings.tabChats
                                LinguaTab.DISCOVER -> strings.tabDiscover
                                LinguaTab.LEARN -> strings.tabLearn
                                LinguaTab.PROFILE -> strings.tabProfile
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tabLabel
                                    )
                                },
                                label = { Text(tabLabel) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail {
                        LinguaTab.entries.forEach { tab ->
                            val selected = tab == currentTab
                            val tabLabel = when (tab) {
                                LinguaTab.FEED -> strings.tabFeed
                                LinguaTab.CHATS -> strings.tabChats
                                LinguaTab.DISCOVER -> strings.tabDiscover
                                LinguaTab.LEARN -> strings.tabLearn
                                LinguaTab.PROFILE -> strings.tabProfile
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tabLabel
                                    )
                                },
                                label = { Text(tabLabel) }
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    AnimatedVisibility(visible = !isOnline) {
                        OfflineStatusBanner()
                    }
                    AnimatedVisibility(visible = isBanned) {
                        ActiveBanBanner(remaining = banRemaining, reason = banReason)
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        when (currentTab) {
                            LinguaTab.FEED -> FeedScreen(
                                postsState = visibleFeedPostsState,
                                settings = userSettings,
                                currentUserId = viewModel.currentUserId,
                                isPosting = isPostingToFeed,
                                isBanned = isBanned,
                                onToggleLike = { post ->
                                    viewModel.toggleLike(post) { title, body ->
                                        if (themePrefs.notificationsEnabled) {
                                            LocalNotificationHelper.showNotification(
                                                context = context,
                                                title = title,
                                                body = body,
                                                isLike = true
                                            )
                                        }
                                    }
                                },
                                onCreatePost = { cap, type, uri, localOnly ->
                                    viewModel.createFeedPost(cap, type, uri, localOnly)
                                },
                                onDeletePost = { viewModel.deletePost(it) },
                                onReportPost = { post, reason -> viewModel.reportPost(post, reason) },
                                onSetPlusTier = { enabled -> viewModel.setPlusMembership(enabled) },
                                onOpenProfileSettings = { currentTab = LinguaTab.PROFILE },
                                billingPrice = billingState.formattedPrice,
                                isPlaySubscribed = billingState.isSubscribed,
                                isBillingBusy = billingState.isBusy,
                                billingStatusMessage = billingState.statusMessage,
                                onSubscribePlus = {
                                    findActivity()?.let { billingManager.launchSubscriptionFlow(it) }
                                },
                                onRestorePurchases = { billingManager.restorePurchases() },
                                savedPosts = savedPosts,
                                savedPostIds = savedPostIds,
                                onToggleSavePost = { post, currentlySaved ->
                                    viewModel.toggleSavePost(post, currentlySaved)
                                },
                                onRepostPost = { post ->
                                    viewModel.repostPost(post)
                                }
                            )
                            LinguaTab.CHATS -> ChatsScreen(
                                directRoomsState = directRoomsState,
                                sharedRoomsState = sharedRoomsState,
                                publicRoomsState = publicRoomsState,
                                isJoiningRoom = isJoiningRoom,
                                onOpenRoom = { viewModel.openRoom(it) },
                                onShareRoom = { viewModel.requestShareRoom(it) },
                                onJoinRoomByCode = { code, done ->
                                    viewModel.joinRoomByCode(code, onJoined = done)
                                },
                                onCreateRoom = { title, lang, topic, isVideo, isPrivate ->
                                    viewModel.createPublicRoom(title, lang, topic, isVideo, isPrivate)
                                },
                                onNavigateToDiscover = { currentTab = LinguaTab.DISCOVER },
                                onOpenAiAssistant = { showAiAssistant = true }
                            )
                            LinguaTab.DISCOVER -> DiscoverScreen(
                                peers = peers,
                                selectedInterests = selectedInterests,
                                selectedLanguage = matchLanguageFilter,
                                searchQuery = matchSearchQuery,
                                onToggleInterest = { viewModel.toggleInterestFilter(it) },
                                onSelectLanguage = { viewModel.setMatchLanguageFilter(it) },
                                onSearchChange = { viewModel.setMatchSearchQuery(it) },
                                onClearFilters = { viewModel.clearMatchFilters() },
                                onConnectPeer = { peer ->
                                    viewModel.connectWithPeer(peer) {}
                                },
                                savedProfiles = savedProfiles,
                                savedProfileIds = savedProfileIds,
                                onToggleSaveProfile = { peer, currentlySaved ->
                                    viewModel.toggleSaveProfile(peer, currentlySaved)
                                },
                                friends = friends,
                                friendIds = friendIds,
                                onToggleFriend = { peer, currentlyFriend ->
                                    viewModel.toggleFriend(peer, currentlyFriend)
                                }
                            )
                            LinguaTab.LEARN -> LearnScreen(
                                videoRooms = videoRooms,
                                savedPhrasesState = savedPhrasesState,
                                quizState = quizState,
                                pronunciationState = pronunciationState,
                                activeVideoRoom = activeVideoRoom,
                                defaultLanguage = userSettings?.targetLanguage ?: "Spanish",
                                onLoadQuiz = { lang, diff -> viewModel.loadQuiz(lang, diff) },
                                onQuizCompleted = { lang, s, t -> viewModel.recordQuizCompleted(lang, s, t) },
                                onEvaluatePronunciation = { lang, target, heard ->
                                    viewModel.evaluatePronunciation(lang, target, heard)
                                },
                                onDeletePhrase = { viewModel.deletePhrase(it) },
                                onJoinVideoRoom = { viewModel.joinVideoRoom(it) },
                                onLeaveVideoRoom = { viewModel.leaveVideoRoom() },
                                onOpenRoomChat = { viewModel.openRoom(it) },
                                onStatusMessage = { viewModel.setBannerMessage(it) },
                                onOpenAiAssistant = { showAiAssistant = true },
                                onOpenAncientScholar = { showAncientScholar = true },
                                onOpenArchitectGame = { showArchitectGame = true }
                            )
                            LinguaTab.PROFILE -> ProfileScreen(
                                settings = userSettings,
                                activityState = activityState,
                                selectedPreset = themePrefs.preset,
                                darkMode = themePrefs.darkMode,
                                notificationsEnabled = themePrefs.notificationsEnabled,
                                onSaveProfile = { name, country, bio, native, target, interests, discoverable, locationOnly ->
                                    viewModel.saveProfile(
                                        displayName = name,
                                        country = country,
                                        bio = bio,
                                        nativeLanguage = native,
                                        targetLanguage = target,
                                        interests = interests,
                                        discoverable = discoverable,
                                        locationOnlyPosts = locationOnly
                                    )
                                },
                                onToggleLocationOnly = { enabled -> viewModel.setLocationOnlyPosts(enabled) },
                                onSelectThemePreset = { preset ->
                                    onSelectThemePreset(preset)
                                    viewModel.syncThemePreference(preset.name, themePrefs.darkMode)
                                },
                                onToggleDarkMode = { enabled ->
                                    onToggleDarkMode(enabled)
                                    viewModel.syncThemePreference(themePrefs.preset.name, enabled)
                                },
                                onToggleNotifications = { enabled ->
                                    onToggleNotifications(enabled)
                                    viewModel.syncNotificationsPreference(enabled)
                                },
                                onSetPlusTier = { enabled -> viewModel.setPlusMembership(enabled) },
                                onMarkActivityRead = { viewModel.markActivityRead(it) },
                                acceptedPolicyVersion = themePrefs.acceptedPolicyVersion,
                                onAcceptPolicy = onAcceptPolicy,
                                blockScreenshots = themePrefs.blockScreenshots,
                                onToggleBlockScreenshots = onToggleBlockScreenshots,
                                autoSignInEnabled = themePrefs.autoSignInEnabled,
                                onToggleAutoSignIn = onToggleAutoSignIn,
                                appLanguageTag = themePrefs.appLanguageTag,
                                onSelectAppLanguage = onSelectAppLanguage,
                                savedProfilesCount = savedProfiles.size,
                                savedPostsCount = savedPostsRaw.size,
                                savedPosts = savedPosts,
                                savedProfiles = savedProfiles,
                                friends = friends,
                                onRemoveSavedPost = { post -> viewModel.toggleSavePost(post, true) },
                                onRemoveSavedProfile = { peer -> viewModel.toggleSaveProfile(peer, true) },
                                onRemoveFriend = { peer -> viewModel.toggleFriend(peer, true) },
                                onMessagePeer = { peer -> viewModel.connectWithPeer(peer) {} },
                                onUpdateSocialLinks = { links, showPublic ->
                                    viewModel.updateSocialLinks(links, showPublic)
                                },
                                onStatusMessage = { viewModel.setBannerMessage(it) },
                                isRecoveryBusy = isRecoveryBusy,
                                recoveryStatusMessage = recoveryStatusMessage,
                                onClearRecoveryStatus = { viewModel.clearRecoveryStatus() },
                                onSetupRecovery = { type, vid, secret, hint, onSaved ->
                                    viewModel.setupAccountRecovery(type, vid, secret, hint, onSaved)
                                },
                                onRetrieveAccount = { req, onDone ->
                                    viewModel.retrieveAccountFromVault(req, onDone)
                                },
                                onRemoveRecovery = { viewModel.removeAccountRecovery() },
                                billingPrice = billingState.formattedPrice,
                                isPlaySubscribed = billingState.isSubscribed,
                                isBillingBusy = billingState.isBusy,
                                billingStatusMessage = billingState.statusMessage,
                                onSubscribePlus = {
                                    findActivity()?.let { billingManager.launchSubscriptionFlow(it) }
                                },
                                onRestorePurchases = { billingManager.restorePurchases() },
                                onDeleteAccountData = {
                                    viewModel.deleteAccountData {
                                        signOutLinguaLink(credentialManager, scope)
                                    }
                                },
                                onSignOut = {
                                    scope.launch {
                                        signOutLinguaLink(credentialManager, scope)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAiAssistant) {
        AiAssistantScreen(
            messages = assistantMessages,
            activeLanguage = effectiveAssistantLanguage,
            isBusy = assistantBusy,
            errorMessage = assistantError,
            onChangeLanguage = { viewModel.setAssistantTargetLanguage(it) },
            onSendMessage = { viewModel.sendAssistantMessage(it) },
            onClearChat = { viewModel.clearAssistantChat() },
            onDismissError = { viewModel.clearAssistantError() },
            onOpenRoom = { room -> viewModel.openRoom(room) },
            onSwitchToAncientAi = {
                showAiAssistant = false
                showAncientScholar = true
            },
            onStatusMessage = { viewModel.setBannerMessage(it) },
            onClose = { showAiAssistant = false }
        )
    }

    if (showAncientScholar) {
        AncientScholarScreen(
            messages = ancientMessages,
            activeLanguage = ancientTargetLanguage,
            isBusy = ancientBusy,
            errorMessage = ancientError,
            onChangeLanguage = { viewModel.setAncientTargetLanguage(it) },
            onSendMessage = { viewModel.sendAncientMessage(it) },
            onClearChat = { viewModel.clearAncientChat() },
            onDismissError = { viewModel.clearAncientError() },
            onSwitchToModernAi = {
                showAncientScholar = false
                showAiAssistant = true
            },
            onStatusMessage = { viewModel.setBannerMessage(it) },
            onClose = { showAncientScholar = false }
        )
    }

    if (showArchitectGame) {
        ArchitectGameScreen(
            activeLanguage = effectiveArchitectLanguage,
            flashcardsState = architectFlashcardsState,
            messages = architectMessages,
            mistakes = architectMistakes,
            brushUpFeedback = architectBrushUpFeedback,
            isBusy = architectBusy,
            errorMessage = architectError,
            onChangeLanguage = { viewModel.setArchitectLanguage(it) },
            onLoadFlashcards = { lang, topic -> viewModel.loadArchitectFlashcards(lang, topic) },
            onDeckMastered = { lang, topic, count -> viewModel.recordArchitectDeckMastered(lang, topic, count) },
            onSendMessage = { viewModel.sendArchitectMessage(it, effectiveArchitectLanguage) },
            onSubmitVoiceClip = { analysis, focusPhrase, onReplyReady ->
                viewModel.submitArchitectVoiceClip(
                    context = context,
                    analysis = analysis,
                    targetLanguage = effectiveArchitectLanguage,
                    focusPhrase = focusPhrase,
                    onReplyReady = onReplyReady
                )
            },
            onMarkMistakePracticed = { id -> viewModel.removePracticeMistake(context, id) },
            onClearAllMistakes = { viewModel.clearAllPracticeMistakes(context) },
            onClearBrushUpFeedback = { viewModel.clearBrushUpFeedback() },
            onLoadSavedMistakes = { viewModel.loadSavedPracticeMistakes(context) },
            onResetSession = { viewModel.resetArchitectSession() },
            onDismissError = { viewModel.clearArchitectError() },
            onSynthesizeSpeech = { text, lang, calm, onReady, onFallback ->
                viewModel.synthesizeNaturalSpeech(
                    text = text,
                    languageName = lang,
                    calmArchivistTone = calm,
                    onReady = onReady,
                    onFallbackToDevice = onFallback
                )
            },
            onStatusMessage = { viewModel.setBannerMessage(it) },
            onClose = { showArchitectGame = false }
        )
    }

    shareRoomTarget?.let { targetRoom ->
        ShareRoomDialog(
            room = targetRoom,
            inviteCode = shareInviteCode,
            isCreator = targetRoom.createdBy == viewModel.currentUserId,
            isLoading = isPreparingShare,
            onRegenerateCode = { viewModel.regenerateInviteCode(targetRoom) },
            onCopied = { viewModel.setBannerMessage("Invite code copied to clipboard!") },
            onDismiss = { viewModel.dismissShareRoom() }
        )
    }
}
