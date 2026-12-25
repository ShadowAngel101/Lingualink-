package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AI_PRACTICE_PARTNERS
import com.example.data.ChatMessage
import com.example.data.ChatRoom
import com.example.data.CommunityPost
import com.example.data.FriendEntry
import com.example.data.GeminiLanguageService
import com.example.data.LinguaLinkRepository
import com.example.data.PeerCandidate
import com.example.data.PronunciationFeedback
import com.example.data.PublicProfile
import com.example.data.QuizQuestion
import com.example.data.RecentActivity
import com.example.data.SavedPhrase
import com.example.data.SavedPost
import com.example.data.SavedProfile
import com.example.data.SubscriptionReceiptRecord
import com.example.data.TranslationResult
import com.example.data.UiState
import com.example.data.UserModeration
import com.example.data.UserSettings
import com.example.data.normalizeLocationKey
import com.example.util.AccountRecoveryManager
import com.example.util.AccountRecoverySnapshot
import com.example.util.ContentModeration
import com.example.util.DecryptedMessagePayload
import com.example.util.E2eeCryptoManager
import com.example.util.PendingRecoveryRequest
import com.example.util.RecoveredPhrase
import com.example.util.SealedRecoveryVault
import com.example.util.UserIdentityKeyInfo
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "LinguaLinkVM"
private const val STOP_TIMEOUT_MS = 5000L

@OptIn(ExperimentalCoroutinesApi::class)
class LinguaLinkViewModel(
    private val repository: LinguaLinkRepository,
    private val gemini: GeminiLanguageService,
    val currentUserId: String,
    private val initialDisplayName: String
) : ViewModel() {

    private fun <T> Flow<T>.toUiStateFlow(initial: UiState<T> = UiState.Loading): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Stream error", rootError)
                emit(UiState.Error(rootError.message ?: "Unable to sync right now."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = initial
            )

    val userSettings: StateFlow<UserSettings?> = repository.observeUserSettings(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "User settings error", firestoreError ?: error)
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val publicRoomsState: StateFlow<UiState<List<ChatRoom>>> =
        repository.observePublicRooms(currentUserId)
            .map { rooms ->
                rooms.filter {
                    ContentModeration.checkLocal(it.title).allowed &&
                        ContentModeration.checkLocal(it.topic).allowed
                }
            }
            .toUiStateFlow()

    val directRoomsState: StateFlow<UiState<List<ChatRoom>>> =
        repository.observeDirectRooms(currentUserId).toUiStateFlow()

    val sharedRoomsState: StateFlow<UiState<List<ChatRoom>>> =
        repository.observeJoinedPrivateRooms(currentUserId)
            .map { rooms ->
                rooms.filter {
                    ContentModeration.checkLocal(it.title).allowed &&
                        ContentModeration.checkLocal(it.topic).allowed
                }
            }
            .toUiStateFlow()

    private val _shareRoomTarget = MutableStateFlow<ChatRoom?>(null)
    val shareRoomTarget: StateFlow<ChatRoom?> = _shareRoomTarget.asStateFlow()

    private val _shareInviteCode = MutableStateFlow("")
    val shareInviteCode: StateFlow<String> = _shareInviteCode.asStateFlow()

    private val _isPreparingShare = MutableStateFlow(false)
    val isPreparingShare: StateFlow<Boolean> = _isPreparingShare.asStateFlow()

    private val _isJoiningRoom = MutableStateFlow(false)
    val isJoiningRoom: StateFlow<Boolean> = _isJoiningRoom.asStateFlow()

    val communityPostsState: StateFlow<UiState<List<CommunityPost>>> =
        repository.observeCommunityPosts(currentUserId).toUiStateFlow()

    val userModeration: StateFlow<UserModeration?> = repository.observeUserModeration(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Moderation state warning", firestoreError ?: error)
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    // Filter out reported/explicit posts and enforce author "Only my location" privacy
    val visibleFeedPosts: StateFlow<UiState<List<CommunityPost>>> = combine(
        communityPostsState,
        userSettings
    ) { state, settings ->
        when (state) {
            is UiState.Success -> {
                val viewerLocKey = normalizeLocationKey(settings?.country.orEmpty())
                val filtered = state.data.filter { post ->
                    val safe = post.publicVisible &&
                        !post.reported &&
                        ContentModeration.checkLocal(post.caption).allowed &&
                        ContentModeration.checkLocal(post.translatedCaption).allowed
                    val locationAllowed = when {
                        post.authorId == currentUserId -> true
                        post.locationScope == "LOCAL_ONLY" -> {
                            viewerLocKey != "global" && viewerLocKey == normalizeLocationKey(post.locationKey.ifBlank { post.authorLocation })
                        }
                        else -> true
                    }
                    safe && locationAllowed
                }
                UiState.Success(filtered)
            }
            else -> state
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val recentActivityState: StateFlow<UiState<List<RecentActivity>>> =
        repository.observeRecentActivity(currentUserId).toUiStateFlow()

    val savedPhrasesState: StateFlow<UiState<List<SavedPhrase>>> =
        repository.observeSavedPhrases(currentUserId).toUiStateFlow()

    val savedProfilesState: StateFlow<UiState<List<SavedProfile>>> =
        repository.observeSavedProfiles(currentUserId).toUiStateFlow()

    val savedPostsState: StateFlow<UiState<List<SavedPost>>> =
        repository.observeSavedPosts(currentUserId).toUiStateFlow()

    val friendsState: StateFlow<UiState<List<FriendEntry>>> =
        repository.observeFriends(currentUserId).toUiStateFlow()

    private val discoverableProfiles: StateFlow<List<PublicProfile>> =
        repository.observeDiscoverableProfiles(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Discover profiles error", firestoreError ?: error)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    // Active Chat Room & Messages
    private val _activeRoom = MutableStateFlow<ChatRoom?>(null)
    val activeRoom: StateFlow<ChatRoom?> = _activeRoom.asStateFlow()

    // Hardware-backed E2EE state for Direct Messages
    private val _myIdentityKey = MutableStateFlow<UserIdentityKeyInfo?>(null)
    val myKeyFingerprint: StateFlow<String> = _myIdentityKey
        .map { it?.fingerprint ?: "Initializing secure key..." }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), "Initializing secure key...")

    private val _peerKeyFingerprint = MutableStateFlow<String?>(null)
    val peerKeyFingerprint: StateFlow<String?> = _peerKeyFingerprint.asStateFlow()

    private val _strictPrivateMode = MutableStateFlow(false)
    val strictPrivateMode: StateFlow<Boolean> = _strictPrivateMode.asStateFlow()

    val safetyNumber: StateFlow<String> = combine(
        myKeyFingerprint,
        _peerKeyFingerprint
    ) { mine, peer ->
        E2eeCryptoManager.computeSafetyNumber(mine, peer)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), "")

    val activeMessagesState: StateFlow<UiState<List<ChatMessage>>> = _activeRoom
        .flatMapLatest { room ->
            if (room == null) flowOf(emptyList())
            else repository.observeMessages(room, currentUserId).map { msgs ->
                msgs.map { msg -> decryptIfNeeded(msg) }
                    .filter {
                        it.decryptionFailed || (
                            ContentModeration.checkLocal(it.englishText).allowed &&
                                ContentModeration.checkLocal(it.translatedText).allowed
                            )
                    }
            }
        }
        .toUiStateFlow(initial = UiState.Success(emptyList()))

    // Translation language for active chat
    private val _chatTargetLanguage = MutableStateFlow("Spanish")
    val chatTargetLanguage: StateFlow<String> = _chatTargetLanguage.asStateFlow()

    private val _isSendingMessage = MutableStateFlow(false)
    val isSendingMessage: StateFlow<Boolean> = _isSendingMessage.asStateFlow()

    private val _isPostingToFeed = MutableStateFlow(false)
    val isPostingToFeed: StateFlow<Boolean> = _isPostingToFeed.asStateFlow()

    private val _isTranslatingId = MutableStateFlow<String?>(null)
    val isTranslatingId: StateFlow<String?> = _isTranslatingId.asStateFlow()

    private val _quickTranslationState = MutableStateFlow<UiState<TranslationResult>>(UiState.Idle)
    val quickTranslationState: StateFlow<UiState<TranslationResult>> = _quickTranslationState.asStateFlow()

    // Matchmaking Filters
    private val _selectedInterestFilters = MutableStateFlow<Set<String>>(emptySet())
    val selectedInterestFilters: StateFlow<Set<String>> = _selectedInterestFilters.asStateFlow()

    private val _matchLanguageFilter = MutableStateFlow("All")
    val matchLanguageFilter: StateFlow<String> = _matchLanguageFilter.asStateFlow()

    private val _matchSearchQuery = MutableStateFlow("")
    val matchSearchQuery: StateFlow<String> = _matchSearchQuery.asStateFlow()

    val matchedPeers: StateFlow<List<PeerCandidate>> = combine(
        discoverableProfiles,
        userSettings,
        _selectedInterestFilters,
        _matchLanguageFilter,
        _matchSearchQuery
    ) { profiles, settings, interestFilters, langFilter, search ->
        val myInterests = settings?.interests?.toSet().orEmpty()
        val myTarget = settings?.targetLanguage.orEmpty()
        val query = search.trim().lowercase()

        val realPeers = profiles
            .filter { it.userId != currentUserId }
            .map { p ->
                PeerCandidate(
                    id = p.userId,
                    displayName = p.displayName.ifBlank { "Global Learner" },
                    country = p.country.ifBlank { "Worldwide" },
                    bio = p.bio,
                    nativeLanguage = p.nativeLanguage,
                    targetLanguage = p.targetLanguage,
                    interests = p.interests,
                    avatarColorIndex = (p.avatarColorIndex.toInt().coerceAtLeast(0)) % 8,
                    plusMember = p.plusMember,
                    online = p.online,
                    matchScore = 0,
                    sharedInterests = emptyList(),
                    isAiPracticePartner = false,
                    socialLinks = p.socialLinks
                )
            }

        val allCandidates = realPeers + AI_PRACTICE_PARTNERS
        allCandidates
            .map { candidate ->
                val filterPool = if (interestFilters.isNotEmpty()) interestFilters else myInterests
                val shared = candidate.interests.filter { it in filterPool }
                val langBoost = when {
                    langFilter != "All" && (
                        candidate.nativeLanguage.equals(langFilter, true) ||
                            candidate.targetLanguage.equals(langFilter, true)
                        ) -> 35
                    myTarget.isNotBlank() && candidate.nativeLanguage.equals(myTarget, true) -> 30
                    else -> 12
                }
                val interestScore = if (filterPool.isEmpty()) 28 else ((shared.size.toFloat() / filterPool.size.coerceAtLeast(1)) * 55).toInt()
                val onlineBonus = if (candidate.online) 10 else 0
                val total = (langBoost + interestScore + onlineBonus).coerceIn(40, 99)
                candidate.copy(matchScore = total, sharedInterests = shared)
            }
            .filter { c ->
                val matchesLang = langFilter == "All" ||
                    c.nativeLanguage.equals(langFilter, ignoreCase = true) ||
                    c.targetLanguage.equals(langFilter, ignoreCase = true)
                val matchesInterests = interestFilters.isEmpty() ||
                    c.interests.any { it in interestFilters }
                val matchesSearch = query.isBlank() ||
                    c.displayName.lowercase().contains(query) ||
                    c.country.lowercase().contains(query) ||
                    c.nativeLanguage.lowercase().contains(query) ||
                    c.interests.any { it.lowercase().contains(query) }
                matchesLang && matchesInterests && matchesSearch
            }
            .sortedWith(compareByDescending<PeerCandidate> { !it.isAiPracticePartner }.thenByDescending { it.matchScore })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), AI_PRACTICE_PARTNERS)

    // Quiz State
    private val _quizState = MutableStateFlow<UiState<List<QuizQuestion>>>(UiState.Idle)
    val quizState: StateFlow<UiState<List<QuizQuestion>>> = _quizState.asStateFlow()

    // Pronunciation Feedback State
    private val _pronunciationState = MutableStateFlow<UiState<PronunciationFeedback>>(UiState.Idle)
    val pronunciationState: StateFlow<UiState<PronunciationFeedback>> = _pronunciationState.asStateFlow()

    // Video Study Room Call State
    private val _activeVideoRoom = MutableStateFlow<ChatRoom?>(null)
    val activeVideoRoom: StateFlow<ChatRoom?> = _activeVideoRoom.asStateFlow()

    // Transient UI Banner / Snackbar message
    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(
                uid = currentUserId,
                displayName = initialDisplayName
            ).onFailure { err ->
                Log.w(TAG, "Profile init warning: ${err.message}")
            }
        }
        viewModelScope.launch {
            val keyInfo = E2eeCryptoManager.getPublicKeyInfo(currentUserId)
            if (keyInfo != null) {
                _myIdentityKey.value = keyInfo
                repository.publishPublicKey(
                    uid = currentUserId,
                    publicKeyBase64 = keyInfo.publicKeyBase64,
                    keyFingerprint = keyInfo.fingerprint
                ).onFailure { err ->
                    Log.w(TAG, "Public key sync warning: ${err.message}")
                }
            }
        }
        viewModelScope.launch {
            userSettings.collect { settings ->
                if (settings != null && _activeRoom.value == null) {
                    _chatTargetLanguage.value = settings.targetLanguage.ifBlank { "Spanish" }
                }
            }
        }
    }

    private fun decryptIfNeeded(msg: ChatMessage): ChatMessage {
        if (!msg.encrypted || msg.ciphertextBase64.isBlank() || msg.ivBase64.isBlank()) {
            return msg
        }
        val wrappedForMe = msg.wrappedKeys[currentUserId]
            ?: return msg.copy(
                englishText = "Encrypted on another device key — cannot decrypt here.",
                translatedText = "",
                pronunciationNote = "",
                decryptionFailed = true
            )
        val decrypted = E2eeCryptoManager.decryptMessage(
            ciphertextBase64 = msg.ciphertextBase64,
            ivBase64 = msg.ivBase64,
            wrappedKeyBase64 = wrappedForMe,
            roomId = msg.roomId,
            senderId = msg.senderId,
            targetLanguage = msg.targetLanguage,
            recipientUid = currentUserId
        ).getOrNull()
        return if (decrypted != null) {
            msg.copy(
                englishText = decrypted.englishText,
                translatedText = decrypted.translatedText,
                pronunciationNote = decrypted.pronunciationNote,
                decryptionFailed = false
            )
        } else {
            msg.copy(
                englishText = "Unable to verify or decrypt message on this device.",
                translatedText = "",
                pronunciationNote = "",
                decryptionFailed = true
            )
        }
    }

    fun setStrictPrivateMode(enabled: Boolean) {
        _strictPrivateMode.value = enabled
        _snackbarMessage.value = if (enabled) {
            "Strict Private E2EE enabled — text never leaves your device unencrypted."
        } else {
            "Instant AI translation re-enabled for outgoing messages."
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun setBannerMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    private suspend fun screenAndEnforceSafety(text: String, contentContext: String): Boolean {
        val activeBanUntil = userModeration.value?.bannedUntil?.toDate()?.time
        if (ContentModeration.isBanActive(activeBanUntil)) {
            val remaining = ContentModeration.formatRemainingBan(activeBanUntil!!)
            _snackbarMessage.value = "Account paused for $remaining due to an explicit content violation."
            return false
        }

        val localCheck = ContentModeration.checkLocal(text)
        if (!localCheck.allowed) {
            triggerSelfOneWeekBan(localCheck.reason)
            return false
        }

        val aiCheck = gemini.moderateContent(text, contentContext).getOrNull()
        if (aiCheck != null && !aiCheck.allowed) {
            val reason = aiCheck.reason.ifBlank { "Explicit or prohibited content detected." }
            triggerSelfOneWeekBan(reason)
            return false
        }
        return true
    }

    private suspend fun triggerSelfOneWeekBan(reason: String) {
        repository.applyOneWeekBan(currentUserId, reason)
        repository.logActivity(
            uid = currentUserId,
            type = "MODERATION",
            title = "1-Week Posting Ban Applied",
            summary = "$reason Nothing explicit may be posted on LinguaLink."
        )
        _snackbarMessage.value = "Blocked: Explicit content is prohibited. 1-week ban applied."
    }

    // --- Matchmaking Filters ---
    fun toggleInterestFilter(interest: String) {
        val current = _selectedInterestFilters.value
        _selectedInterestFilters.value = if (interest in current) current - interest else current + interest
    }

    fun setMatchLanguageFilter(language: String) {
        _matchLanguageFilter.value = language
    }

    fun setMatchSearchQuery(query: String) {
        _matchSearchQuery.value = query
    }

    fun clearMatchFilters() {
        _selectedInterestFilters.value = emptySet()
        _matchLanguageFilter.value = "All"
        _matchSearchQuery.value = ""
    }

    // --- Rooms & Navigation ---
    fun openRoom(room: ChatRoom) {
        _activeRoom.value = room
        _chatTargetLanguage.value = room.language.ifBlank {
            userSettings.value?.targetLanguage ?: "Spanish"
        }
        _quickTranslationState.value = UiState.Idle
        _peerKeyFingerprint.value = null
        if (room.roomType == "DIRECT" && !room.id.contains("ai_partner_")) {
            val peerUid = room.memberUids.firstOrNull { it != currentUserId && !it.startsWith("ai_partner_") }
            if (peerUid != null) {
                viewModelScope.launch {
                    val peerKey = repository.getPublicKey(peerUid).getOrNull()
                    _peerKeyFingerprint.value = peerKey?.keyFingerprint
                }
            }
        }
    }

    fun closeActiveRoom() {
        _activeRoom.value = null
        _peerKeyFingerprint.value = null
    }

    fun setChatTargetLanguage(language: String) {
        _chatTargetLanguage.value = language
    }

    fun connectWithPeer(peer: PeerCandidate, onOpened: () -> Unit) {
        viewModelScope.launch {
            val lang = if (peer.nativeLanguage.equals("English", true)) {
                userSettings.value?.targetLanguage ?: "Spanish"
            } else {
                peer.nativeLanguage
            }
            val result = repository.createOrOpenDirectRoom(
                uid = currentUserId,
                peerId = peer.id,
                peerName = peer.displayName,
                language = lang,
                topic = if (peer.sharedInterests.isNotEmpty()) {
                    "Shared interests: ${peer.sharedInterests.joinToString(", ")}"
                } else {
                    "Language exchange • $lang"
                }
            )
            result.onSuccess { roomId ->
                val members = if (peer.id.startsWith("ai_partner_")) listOf(currentUserId) else listOf(currentUserId, peer.id)
                openRoom(
                    ChatRoom(
                        id = roomId,
                        title = peer.displayName,
                        roomType = "DIRECT",
                        language = lang,
                        topic = peer.bio.take(120),
                        createdBy = currentUserId,
                        memberUids = members,
                        discoverable = false
                    )
                )
                onOpened()
            }.onFailure { err ->
                _snackbarMessage.value = "Could not open chat: ${err.message}"
            }
        }
    }

    fun createPublicRoom(
        title: String,
        language: String,
        topic: String,
        isVideoRoom: Boolean,
        isPrivateInviteOnly: Boolean = false
    ) {
        viewModelScope.launch {
            if (!screenAndEnforceSafety("$title $topic", "chat room")) return@launch
            val name = userSettings.value?.displayName ?: initialDisplayName
            repository.createPublicRoom(
                uid = currentUserId,
                creatorName = name,
                title = title,
                language = language,
                topic = topic,
                isVideoStudyRoom = isVideoRoom,
                isPrivateInviteOnly = isPrivateInviteOnly
            ).onSuccess { createdRoom ->
                _snackbarMessage.value = when {
                    isPrivateInviteOnly -> "Private room created! Share the code to invite friends."
                    isVideoRoom -> "Video study room created! Ready to share."
                    else -> "Chat room created! Ready to share."
                }
                _shareRoomTarget.value = createdRoom
                _shareInviteCode.value = createdRoom.inviteCode
            }.onFailure {
                _snackbarMessage.value = "Could not create room: ${it.message}"
            }
        }
    }

    fun requestShareRoom(room: ChatRoom) {
        if (room.roomType == "DIRECT") {
            _snackbarMessage.value = "Direct chats are private 1-on-1 E2EE rooms and cannot be shared."
            return
        }
        _shareRoomTarget.value = room
        _shareInviteCode.value = room.inviteCode
        _isPreparingShare.value = true
        viewModelScope.launch {
            repository.ensureRoomInviteCode(currentUserId, room)
                .onSuccess { code ->
                    _shareInviteCode.value = code
                    _shareRoomTarget.value = room.copy(inviteCode = code)
                    if (_activeRoom.value?.id == room.id) {
                        _activeRoom.value = _activeRoom.value?.copy(inviteCode = code)
                    }
                }
                .onFailure { err ->
                    _snackbarMessage.value = "Could not prepare invite code: ${err.message}"
                }
            _isPreparingShare.value = false
        }
    }

    fun regenerateInviteCode(room: ChatRoom) {
        _isPreparingShare.value = true
        viewModelScope.launch {
            repository.regenerateRoomInviteCode(currentUserId, room)
                .onSuccess { newCode ->
                    _shareInviteCode.value = newCode
                    _shareRoomTarget.value = room.copy(inviteCode = newCode)
                    if (_activeRoom.value?.id == room.id) {
                        _activeRoom.value = _activeRoom.value?.copy(inviteCode = newCode)
                    }
                    _snackbarMessage.value = "New invite code created. Previous code revoked."
                }
                .onFailure { err ->
                    _snackbarMessage.value = "Could not rotate code: ${err.message}"
                }
            _isPreparingShare.value = false
        }
    }

    fun dismissShareRoom() {
        _shareRoomTarget.value = null
        _shareInviteCode.value = ""
        _isPreparingShare.value = false
    }

    fun joinRoomByCode(rawCode: String, onJoined: () -> Unit = {}) {
        viewModelScope.launch {
            _isJoiningRoom.value = true
            repository.joinRoomByInviteCode(currentUserId, rawCode)
                .onSuccess { room ->
                    _snackbarMessage.value = "Joined \"${room.title}\"!"
                    openRoom(room)
                    onJoined()
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.message ?: "Could not join room with that code."
                }
            _isJoiningRoom.value = false
        }
    }

    // --- Real-Time Chat + Instant Translation ---
    fun sendChatMessage(
        englishText: String,
        autoTranslate: Boolean,
        onNewPartnerReply: ((String, String) -> Unit)? = null
    ) {
        val room = _activeRoom.value ?: return
        val trimmed = englishText.trim()
        if (trimmed.isEmpty()) return

        val targetLang = _chatTargetLanguage.value
        val myName = userSettings.value?.displayName ?: initialDisplayName
        val myNative = userSettings.value?.nativeLanguage ?: "English"

        val isDirectRoom = room.roomType == "DIRECT"
        val isAiPartnerRoom = room.id.contains("ai_partner_")
        val strictNoCloudAi = isDirectRoom && _strictPrivateMode.value

        viewModelScope.launch {
            _isSendingMessage.value = true
            try {
                if (strictNoCloudAi) {
                    val activeBanUntil = userModeration.value?.bannedUntil?.toDate()?.time
                    if (ContentModeration.isBanActive(activeBanUntil)) {
                        val remaining = ContentModeration.formatRemainingBan(activeBanUntil!!)
                        _snackbarMessage.value = "Account paused for $remaining due to an explicit content violation."
                        return@launch
                    }
                    val localCheck = ContentModeration.checkLocal(trimmed)
                    if (!localCheck.allowed) {
                        triggerSelfOneWeekBan(localCheck.reason)
                        return@launch
                    }
                } else {
                    if (!screenAndEnforceSafety(trimmed, "chat message")) return@launch
                }

                var translated = ""
                var phonetic = ""
                var baseEnglish = trimmed
                if (!strictNoCloudAi && autoTranslate && !targetLang.equals("English", ignoreCase = true)) {
                    gemini.translateMessage(trimmed, targetLang).onSuccess { res ->
                        baseEnglish = res.englishBase
                        translated = res.translatedText
                        phonetic = res.phoneticGuide
                    }.onFailure { err ->
                        _snackbarMessage.value = "Translation failed: ${err.message}"
                    }
                }

                // Encrypt every Direct Message with AES-256-GCM + hardware-backed RSA-2048-OAEP
                val envelope = if (isDirectRoom) {
                    val myKey = _myIdentityKey.value ?: E2eeCryptoManager.getPublicKeyInfo(currentUserId)?.also {
                        _myIdentityKey.value = it
                    }
                    val recipientKeys = mutableMapOf<String, String>()
                    if (myKey != null) {
                        recipientKeys[currentUserId] = myKey.publicKeyBase64
                    }
                    val otherMembers = room.memberUids.filter { it != currentUserId && !it.startsWith("ai_partner_") }
                    if (otherMembers.isNotEmpty()) {
                        repository.getMemberPublicKeys(otherMembers).forEach { (uid, key) ->
                            recipientKeys[uid] = key.publicKeyBase64
                            if (_peerKeyFingerprint.value == null) {
                                _peerKeyFingerprint.value = key.keyFingerprint
                            }
                        }
                    }
                    if (myKey != null && recipientKeys.isNotEmpty()) {
                        E2eeCryptoManager.encryptMessage(
                            payload = DecryptedMessagePayload(
                                englishText = baseEnglish,
                                translatedText = translated,
                                pronunciationNote = phonetic
                            ),
                            roomId = room.id,
                            senderId = currentUserId,
                            targetLanguage = targetLang,
                            recipientPublicKeysBase64 = recipientKeys,
                            senderFingerprint = myKey.fingerprint
                        ).getOrNull()
                    } else null
                } else null

                repository.sendMessage(
                    room = room,
                    senderId = currentUserId,
                    senderName = myName,
                    senderNativeLang = myNative,
                    englishText = baseEnglish,
                    translatedText = translated,
                    targetLanguage = targetLang,
                    pronunciationNote = phonetic,
                    encryptedEnvelope = envelope
                ).onFailure {
                    _snackbarMessage.value = "Failed to send message: ${it.message}"
                }

                // If chatting with an AI Practice Partner room (and Strict Private mode is OFF), generate a friendly reply
                if (isAiPartnerRoom && !strictNoCloudAi) {
                    val partnerName = room.title.replace(" (AI Partner)", "")
                    gemini.generatePartnerReply(
                        partnerName = partnerName,
                        partnerLanguage = targetLang,
                        roomTopic = room.topic.ifBlank { "$targetLang conversation" },
                        userMessageEnglish = baseEnglish
                    ).onSuccess { reply ->
                        repository.sendMessage(
                            room = room,
                            senderId = "ai_partner_${partnerName.lowercase()}",
                            senderName = room.title,
                            senderNativeLang = targetLang,
                            englishText = reply.englishBase,
                            translatedText = reply.translatedText,
                            targetLanguage = targetLang,
                            pronunciationNote = reply.phoneticGuide
                        )
                        repository.logActivity(
                            uid = currentUserId,
                            type = "MESSAGE",
                            title = "Reply from ${room.title}",
                            summary = reply.englishBase.take(140)
                        )
                        onNewPartnerReply?.invoke(room.title, reply.englishBase)
                    }
                }
            } finally {
                _isSendingMessage.value = false
            }
        }
    }

    fun translateExistingMessage(message: ChatMessage, targetLanguage: String) {
        val room = _activeRoom.value ?: return
        viewModelScope.launch {
            _isTranslatingId.value = message.id
            try {
                gemini.translateMessage(message.englishText, targetLanguage)
                    .onSuccess { res ->
                        repository.updateMessageTranslation(
                            roomId = room.id,
                            messageId = message.id,
                            translatedText = res.translatedText,
                            targetLanguage = targetLanguage,
                            pronunciationNote = res.phoneticGuide
                        )
                    }
                    .onFailure { err ->
                        _snackbarMessage.value = "Could not translate: ${err.message}"
                    }
            } finally {
                _isTranslatingId.value = null
            }
        }
    }

    fun previewTranslation(text: String, targetLanguage: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            _quickTranslationState.value = UiState.Loading
            gemini.translateMessage(text, targetLanguage)
                .onSuccess { _quickTranslationState.value = UiState.Success(it) }
                .onFailure { _quickTranslationState.value = UiState.Error(it.message ?: "Translation failed.") }
        }
    }

    fun clearQuickTranslation() {
        _quickTranslationState.value = UiState.Idle
    }

    // --- Saved Phrases ---
    fun savePhrase(english: String, translated: String, language: String, phonetic: String) {
        viewModelScope.launch {
            repository.savePhrase(currentUserId, english, translated, language, phonetic)
                .onSuccess { _snackbarMessage.value = "Saved to your offline phrasebook!" }
                .onFailure { _snackbarMessage.value = "Could not save phrase: ${it.message}" }
        }
    }

    fun deletePhrase(phraseId: String) {
        viewModelScope.launch {
            repository.deletePhrase(currentUserId, phraseId)
        }
    }

    // --- Saved Profiles & Saved Posts ---
    fun toggleSaveProfile(peer: PeerCandidate, currentlySaved: Boolean) {
        viewModelScope.launch {
            repository.toggleSaveProfile(currentUserId, peer, currentlySaved)
                .onSuccess {
                    _snackbarMessage.value = if (currentlySaved) {
                        "Removed saved profile."
                    } else {
                        "Saved ${peer.displayName}'s profile."
                    }
                }
                .onFailure {
                    _snackbarMessage.value = "Could not update saved profile: ${it.message}"
                }
        }
    }

    fun toggleSavePost(post: CommunityPost, currentlySaved: Boolean) {
        viewModelScope.launch {
            repository.toggleSavePost(currentUserId, post, currentlySaved)
                .onSuccess {
                    _snackbarMessage.value = if (currentlySaved) {
                        "Removed from saved posts."
                    } else {
                        "Post saved to your Profile Library!"
                    }
                }
                .onFailure {
                    _snackbarMessage.value = "Could not update saved post: ${it.message}"
                }
        }
    }

    fun toggleFriend(peer: PeerCandidate, currentlyFriend: Boolean) {
        viewModelScope.launch {
            repository.toggleFriend(currentUserId, peer, currentlyFriend)
                .onSuccess {
                    _snackbarMessage.value = if (currentlyFriend) {
                        "Removed ${peer.displayName} from friends."
                    } else {
                        "Added ${peer.displayName} as a friend!"
                    }
                }
                .onFailure {
                    _snackbarMessage.value = "Could not update friends list: ${it.message}"
                }
        }
    }

    fun repostPost(post: CommunityPost) {
        val settings = userSettings.value
        val activeBanUntil = userModeration.value?.bannedUntil?.toDate()?.time
        if (ContentModeration.isBanActive(activeBanUntil)) {
            val remaining = ContentModeration.formatRemainingBan(activeBanUntil!!)
            _snackbarMessage.value = "Account paused for $remaining due to an explicit content violation."
            return
        }
        viewModelScope.launch {
            repository.repostCommunityPost(
                original = post,
                reposterUid = currentUserId,
                reposterName = settings?.displayName ?: initialDisplayName,
                reposterLang = settings?.nativeLanguage ?: "English",
                reposterLocation = settings?.country?.ifBlank { "Global" } ?: "Global",
                locationOnly = settings?.locationOnlyPosts == true
            ).onSuccess {
                _snackbarMessage.value = "Reposted to the feed!"
            }.onFailure {
                _snackbarMessage.value = "Could not repost: ${it.message}"
            }
        }
    }

    fun updateSocialLinks(links: Map<String, String>, showPublic: Boolean, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            repository.updateSocialLinks(currentUserId, links, showPublic)
                .onSuccess {
                    _snackbarMessage.value = "Social accounts updated!"
                    onDone(true)
                }
                .onFailure {
                    _snackbarMessage.value = "Could not update social accounts: ${it.message}"
                    onDone(false)
                }
        }
    }

    // --- Quizzes ---
    fun loadQuiz(language: String, difficulty: String) {
        viewModelScope.launch {
            _quizState.value = UiState.Loading
            gemini.generateQuiz(language, difficulty)
                .onSuccess { _quizState.value = UiState.Success(it) }
                .onFailure { _quizState.value = UiState.Error(it.message ?: "Could not generate quiz.") }
        }
    }

    fun recordQuizCompleted(language: String, score: Int, total: Int) {
        viewModelScope.launch {
            repository.logActivity(
                uid = currentUserId,
                type = "QUIZ",
                title = "$language Quiz Completed",
                summary = "Scored $score/$total on interactive practice."
            )
        }
    }

    // --- Voice Pronunciation ---
    fun evaluatePronunciation(language: String, targetPhrase: String, spokenTranscript: String) {
        if (spokenTranscript.isBlank()) return
        viewModelScope.launch {
            _pronunciationState.value = UiState.Loading
            gemini.evaluatePronunciation(language, targetPhrase, spokenTranscript)
                .onSuccess { fb ->
                    _pronunciationState.value = UiState.Success(fb)
                    repository.logActivity(
                        uid = currentUserId,
                        type = "PRONUNCIATION",
                        title = "Pronunciation: ${fb.score}% ($language)",
                        summary = fb.tip
                    )
                }
                .onFailure {
                    _pronunciationState.value = UiState.Error(it.message ?: "Could not score pronunciation.")
                }
        }
    }

    fun clearPronunciationFeedback() {
        _pronunciationState.value = UiState.Idle
    }

    // --- Video Study Rooms ---
    fun joinVideoRoom(room: ChatRoom) {
        _activeVideoRoom.value = room
        viewModelScope.launch {
            repository.updateVideoRoomPresence(room.id, +1)
        }
    }

    fun leaveVideoRoom() {
        val room = _activeVideoRoom.value ?: return
        _activeVideoRoom.value = null
        viewModelScope.launch {
            repository.updateVideoRoomPresence(room.id, -1)
        }
    }

    // --- Open Global Feed & Community Gallery ---
    fun toggleLike(post: CommunityPost, onLikedNotification: ((String, String) -> Unit)? = null) {
        viewModelScope.launch {
            repository.togglePostLike(post, currentUserId)
                .onSuccess { likedNow ->
                    if (likedNow) {
                        onLikedNotification?.invoke(
                            "Liked ${post.authorName}'s post",
                            post.caption.take(100)
                        )
                    }
                }
                .onFailure { _snackbarMessage.value = "Could not update like: ${it.message}" }
        }
    }

    private val _isPlayPlusActive = MutableStateFlow(false)
    val isPlayPlusActive: StateFlow<Boolean> = _isPlayPlusActive.asStateFlow()

    fun onPlaySubscriptionChanged(active: Boolean) {
        _isPlayPlusActive.value = active
    }

    fun recordSubscriptionReceipt(record: SubscriptionReceiptRecord) {
        viewModelScope.launch {
            repository.recordSubscriptionReceipt(currentUserId, record)
        }
    }

    fun createFeedPost(
        caption: String,
        mediaType: String = "TEXT",
        mediaUri: String = "",
        locationOnlyOverride: Boolean? = null
    ) {
        val trimmed = caption.trim()
        if (trimmed.isEmpty()) return
        val settings = userSettings.value
        val hasVideoPlus = settings?.plusMember == true || _isPlayPlusActive.value
        if (mediaType == "VIDEO" && !hasVideoPlus) {
            _snackbarMessage.value = "Video posting requires LinguaLink Plus ($4.99/mo)."
            return
        }
        val lang = settings?.targetLanguage ?: "Spanish"
        val name = settings?.displayName ?: initialDisplayName
        val loc = settings?.country?.ifBlank { "Global" } ?: "Global"
        val useLocalOnly = locationOnlyOverride ?: (settings?.locationOnlyPosts == true)

        viewModelScope.launch {
            _isPostingToFeed.value = true
            try {
                if (!screenAndEnforceSafety(trimmed, "open feed post")) return@launch
                var translated = ""
                if (!lang.equals("English", ignoreCase = true)) {
                    gemini.translateMessage(trimmed, lang).onSuccess {
                        translated = it.translatedText
                    }
                }
                repository.createCommunityPost(
                    uid = currentUserId,
                    authorName = name,
                    authorLang = settings?.nativeLanguage ?: "English",
                    caption = trimmed,
                    translatedCaption = translated,
                    mediaType = mediaType,
                    mediaUri = mediaUri,
                    authorLocation = loc,
                    locationOnly = useLocalOnly
                ).onSuccess {
                    val scopeLabel = if (useLocalOnly && normalizeLocationKey(loc) != "global") {
                        "your location ($loc)"
                    } else {
                        "the global feed"
                    }
                    _snackbarMessage.value = "Posted to $scopeLabel!"
                }.onFailure {
                    _snackbarMessage.value = "Could not publish post: ${it.message}"
                }
            } finally {
                _isPostingToFeed.value = false
            }
        }
    }

    fun createGalleryPost(caption: String, mediaType: String, mediaUri: String) {
        createFeedPost(caption = caption, mediaType = mediaType, mediaUri = mediaUri)
    }

    fun deletePost(postId: String) {
        viewModelScope.launch {
            repository.deleteCommunityPost(postId)
                .onSuccess { _snackbarMessage.value = "Post deleted." }
                .onFailure { _snackbarMessage.value = "Could not delete post: ${it.message}" }
        }
    }

    fun reportPost(post: CommunityPost, reason: String) {
        viewModelScope.launch {
            repository.reportPost(post, currentUserId, reason)
                .onSuccess {
                    _snackbarMessage.value = "Post hidden & reported. A 1-week ban was applied."
                }
                .onFailure {
                    _snackbarMessage.value = "Could not submit report: ${it.message}"
                }
        }
    }

    fun reportMessage(message: ChatMessage, reason: String) {
        viewModelScope.launch {
            repository.reportMessage(message, currentUserId, reason)
                .onSuccess {
                    _snackbarMessage.value = "Message reported. A 1-week ban was applied."
                }
                .onFailure {
                    _snackbarMessage.value = "Could not submit report: ${it.message}"
                }
        }
    }

    // --- Profile, Plus Tier, Location Privacy & Activity ---
    fun saveProfile(
        displayName: String,
        country: String,
        bio: String,
        nativeLanguage: String,
        targetLanguage: String,
        interests: List<String>,
        discoverable: Boolean,
        locationOnlyPosts: Boolean = userSettings.value?.locationOnlyPosts == true
    ) {
        viewModelScope.launch {
            if (!screenAndEnforceSafety("$displayName $bio", "profile")) return@launch
            repository.updateProfile(
                uid = currentUserId,
                displayName = displayName,
                country = country,
                bio = bio,
                nativeLanguage = nativeLanguage,
                targetLanguage = targetLanguage,
                interests = interests,
                discoverable = discoverable,
                locationOnlyPosts = locationOnlyPosts
            ).onSuccess {
                _snackbarMessage.value = "Profile saved & synced!"
            }.onFailure {
                _snackbarMessage.value = "Could not save profile: ${it.message}"
            }
        }
    }

    fun setLocationOnlyPosts(enabled: Boolean) {
        viewModelScope.launch {
            repository.setLocationOnlyPosts(currentUserId, enabled)
                .onSuccess {
                    val loc = userSettings.value?.country?.ifBlank { "Global" } ?: "Global"
                    _snackbarMessage.value = if (enabled) {
                        if (normalizeLocationKey(loc) == "global") {
                            "Only My Location enabled — set your city or country in Profile so local matching works!"
                        } else {
                            "Your new posts are now visible only in $loc."
                        }
                    } else {
                        "Your new posts are now open to everyone worldwide."
                    }
                }
                .onFailure {
                    _snackbarMessage.value = "Could not update privacy setting: ${it.message}"
                }
        }
    }

    fun setPlusMembership(enabled: Boolean) {
        viewModelScope.launch {
            repository.setPlusMembership(currentUserId, enabled)
                .onSuccess {
                    _snackbarMessage.value = if (enabled) {
                        "LinguaLink Plus preview unlocked! Video posting is now enabled."
                    } else {
                        "Switched back to Free tier (writings, photos, art, chats, translations & study rooms remain free!)."
                    }
                }
                .onFailure {
                    _snackbarMessage.value = "Could not update tier: ${it.message}"
                }
        }
    }

    fun syncThemePreference(presetName: String, darkMode: Boolean) {
        viewModelScope.launch {
            repository.setThemePreferences(currentUserId, presetName, darkMode)
        }
    }

    fun syncNotificationsPreference(enabled: Boolean) {
        viewModelScope.launch {
            repository.setNotificationsEnabled(currentUserId, enabled)
        }
    }

    fun markActivityRead(items: List<RecentActivity>) {
        viewModelScope.launch {
            repository.markAllActivityRead(currentUserId, items)
        }
    }

    private val _isRecoveryBusy = MutableStateFlow(false)
    val isRecoveryBusy: StateFlow<Boolean> = _isRecoveryBusy.asStateFlow()

    private val _recoveryStatusMessage = MutableStateFlow<String?>(null)
    val recoveryStatusMessage: StateFlow<String?> = _recoveryStatusMessage.asStateFlow()

    fun clearRecoveryStatus() {
        _recoveryStatusMessage.value = null
    }

    fun setupAccountRecovery(
        recoveryType: String,
        vaultId: String,
        secret: String,
        hint: String,
        onSaved: (vaultId: String) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isRecoveryBusy.value = true
            _recoveryStatusMessage.value = null
            try {
                val s = userSettings.value
                if (s == null) {
                    repository.ensureUserProfile(
                        uid = currentUserId,
                        displayName = initialDisplayName
                    ).getOrThrow()
                }
                val phrases = (savedPhrasesState.value as? UiState.Success)?.data.orEmpty().map {
                    RecoveredPhrase(
                        englishText = it.englishText,
                        translatedText = it.translatedText,
                        targetLanguage = it.targetLanguage,
                        phoneticHint = it.phoneticHint
                    )
                }
                val snapshot = AccountRecoverySnapshot(
                    displayName = s?.displayName?.ifBlank { initialDisplayName } ?: initialDisplayName,
                    country = s?.country ?: "Global",
                    bio = s?.bio.orEmpty(),
                    nativeLanguage = s?.nativeLanguage ?: "English",
                    targetLanguage = s?.targetLanguage ?: "Spanish",
                    interests = s?.interests.orEmpty(),
                    locationOnlyPosts = s?.locationOnlyPosts ?: false,
                    themePreset = s?.themePreset ?: "TEAL",
                    darkMode = s?.darkMode ?: false,
                    notificationsEnabled = s?.notificationsEnabled ?: true,
                    savedPhrases = phrases
                )
                val sealed = withContext(Dispatchers.Default) {
                    AccountRecoveryManager.sealSnapshot(
                        vaultId = vaultId,
                        recoveryType = recoveryType,
                        secret = secret,
                        recoveryHint = hint,
                        snapshot = snapshot
                    )
                }
                repository.saveRecoveryVault(
                    uid = currentUserId,
                    sealed = sealed,
                    previousVaultId = s?.recoveryVaultId.orEmpty()
                ).onSuccess {
                    _snackbarMessage.value = if (recoveryType == "CODE") {
                        "Recovery code saved! Keep it somewhere safe."
                    } else {
                        "Recovery password saved! Also note your Recovery ID."
                    }
                    onSaved(sealed.vaultId)
                }.onFailure { err ->
                    _recoveryStatusMessage.value = err.message ?: "Could not save recovery vault."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _recoveryStatusMessage.value = e.message ?: "Could not configure recovery."
            } finally {
                _isRecoveryBusy.value = false
            }
        }
    }

    fun removeAccountRecovery() {
        val vaultId = userSettings.value?.recoveryVaultId.orEmpty()
        viewModelScope.launch {
            _isRecoveryBusy.value = true
            repository.deleteRecoveryVault(currentUserId, vaultId)
                .onSuccess {
                    _snackbarMessage.value = "Account recovery vault removed."
                }
                .onFailure { err ->
                    _snackbarMessage.value = "Could not remove recovery: ${err.message}"
                }
            _isRecoveryBusy.value = false
        }
    }

    fun retrieveAccountFromVault(
        request: PendingRecoveryRequest,
        onComplete: (success: Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isRecoveryBusy.value = true
            _recoveryStatusMessage.value = null
            try {
                val doc = repository.getRecoveryVault(request.vaultId).getOrNull()
                if (doc == null) {
                    delay(600L)
                    val msg = "No recovery backup found for that Recovery ID or code."
                    _recoveryStatusMessage.value = msg
                    _snackbarMessage.value = msg
                    onComplete(false)
                    return@launch
                }
                val sealed = SealedRecoveryVault(
                    vaultId = doc.vaultId,
                    recoveryType = doc.recoveryType,
                    kdfAlgo = doc.kdfAlgo,
                    kdfIterations = doc.kdfIterations.toInt(),
                    verifierSaltBase64 = doc.verifierSaltBase64,
                    verifierHashBase64 = doc.verifierHashBase64,
                    backupSaltBase64 = doc.backupSaltBase64,
                    backupIvBase64 = doc.backupIvBase64,
                    encryptedBackupBase64 = doc.encryptedBackupBase64,
                    recoveryHint = doc.recoveryHint
                )
                val opened = withContext(Dispatchers.Default) {
                    AccountRecoveryManager.openSnapshot(sealed, request.secret)
                }
                opened.onSuccess { snapshot ->
                    val count = repository.restoreRecoveredAccount(currentUserId, snapshot).getOrDefault(0)
                    _snackbarMessage.value = "Account retrieved! Profile & $count saved phrase(s) restored."
                    onComplete(true)
                }.onFailure { err ->
                    delay(800L) // Mild slowdown on invalid attempts
                    val msg = err.message ?: "Recovery code or password did not match."
                    _recoveryStatusMessage.value = msg
                    _snackbarMessage.value = msg
                    onComplete(false)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = e.message ?: "Could not retrieve account backup."
                _recoveryStatusMessage.value = msg
                _snackbarMessage.value = msg
                onComplete(false)
            } finally {
                _isRecoveryBusy.value = false
            }
        }
    }

    // Lingua Guide AI Chat Assistant (Group Finder + Any-Language Tutor)
    private val _assistantMessages = MutableStateFlow<List<com.example.data.AssistantChatMessage>>(emptyList())
    val assistantMessages: StateFlow<List<com.example.data.AssistantChatMessage>> = _assistantMessages.asStateFlow()

    private val _assistantBusy = MutableStateFlow(false)
    val assistantBusy: StateFlow<Boolean> = _assistantBusy.asStateFlow()

    private val _assistantError = MutableStateFlow<String?>(null)
    val assistantError: StateFlow<String?> = _assistantError.asStateFlow()

    private val _assistantTargetLanguage = MutableStateFlow("")
    val assistantTargetLanguage: StateFlow<String> = _assistantTargetLanguage.asStateFlow()

    fun setAssistantTargetLanguage(language: String) {
        _assistantTargetLanguage.value = language.trim().take(40)
    }

    fun clearAssistantError() {
        _assistantError.value = null
    }

    fun clearAssistantChat() {
        _assistantMessages.value = emptyList()
        _assistantError.value = null
    }

    fun sendAssistantMessage(rawText: String) {
        val text = rawText.trim()
        if (text.isEmpty() || _assistantBusy.value) return
        val localMod = ContentModeration.checkLocal(text)
        if (!localMod.allowed) {
            _assistantError.value = "Please keep questions friendly and safe."
            return
        }

        val activeLang = _assistantTargetLanguage.value
            .ifBlank { userSettings.value?.targetLanguage.orEmpty() }
            .ifBlank { "Spanish" }
        val userInterests = userSettings.value?.interests.orEmpty()
        val liveRooms = (publicRoomsState.value as? UiState.Success)?.data.orEmpty()
        val historySnapshot = _assistantMessages.value

        val userMsg = com.example.data.AssistantChatMessage(
            id = "u_${System.currentTimeMillis()}",
            isUser = true,
            text = text
        )
        val placeholderId = "a_${System.currentTimeMillis() + 1}"
        val placeholderMsg = com.example.data.AssistantChatMessage(
            id = placeholderId,
            isUser = false,
            text = "",
            isStreaming = true
        )

        _assistantError.value = null
        _assistantBusy.value = true
        _assistantMessages.value = historySnapshot + userMsg + placeholderMsg

        viewModelScope.launch {
            try {
                val result = gemini.streamAssistantReply(
                    history = historySnapshot,
                    userMessage = text,
                    targetLanguage = activeLang,
                    userInterests = userInterests,
                    availableRooms = liveRooms,
                    onStreamingText = { partial ->
                        _assistantMessages.value = _assistantMessages.value.map { msg ->
                            if (msg.id == placeholderId) msg.copy(text = partial, isStreaming = true) else msg
                        }
                    }
                )
                result.onSuccess { (replyText, matchedIds) ->
                    val roomMap = liveRooms.associateBy { it.id }
                    val suggested = matchedIds.mapNotNull { roomMap[it] }
                    _assistantMessages.value = _assistantMessages.value.map { msg ->
                        if (msg.id == placeholderId) {
                            msg.copy(
                                text = replyText,
                                suggestedRooms = suggested,
                                isStreaming = false
                            )
                        } else msg
                    }
                }.onFailure { err ->
                    _assistantMessages.value = _assistantMessages.value.filterNot { it.id == placeholderId }
                    _assistantError.value = err.localizedMessage
                        ?: "Could not reach Lingua Guide right now. Please try again."
                }
            } catch (e: CancellationException) {
                _assistantMessages.value = _assistantMessages.value.filterNot { it.id == placeholderId }
                throw e
            } finally {
                _assistantBusy.value = false
            }
        }
    }

    // Archive Scholar AI (Ancient, Dead & Lost Languages ONLY + Writing Coach)
    private val _ancientMessages = MutableStateFlow<List<com.example.data.AncientChatMessage>>(emptyList())
    val ancientMessages: StateFlow<List<com.example.data.AncientChatMessage>> = _ancientMessages.asStateFlow()

    private val _ancientBusy = MutableStateFlow(false)
    val ancientBusy: StateFlow<Boolean> = _ancientBusy.asStateFlow()

    private val _ancientError = MutableStateFlow<String?>(null)
    val ancientError: StateFlow<String?> = _ancientError.asStateFlow()

    private val _ancientTargetLanguage = MutableStateFlow("Ancient Egyptian")
    val ancientTargetLanguage: StateFlow<String> = _ancientTargetLanguage.asStateFlow()

    fun setAncientTargetLanguage(language: String) {
        val cleaned = language.trim().take(40)
        if (cleaned.isNotEmpty()) {
            _ancientTargetLanguage.value = cleaned
        }
    }

    fun clearAncientError() {
        _ancientError.value = null
    }

    fun clearAncientChat() {
        _ancientMessages.value = emptyList()
        _ancientError.value = null
    }

    fun sendAncientMessage(rawText: String) {
        val text = rawText.trim()
        if (text.isEmpty() || _ancientBusy.value) return
        val localMod = ContentModeration.checkLocal(text)
        if (!localMod.allowed) {
            _ancientError.value = "Please keep questions friendly and safe."
            return
        }

        val activeAncient = _ancientTargetLanguage.value.ifBlank { "Ancient Egyptian" }
        val historySnapshot = _ancientMessages.value

        val userMsg = com.example.data.AncientChatMessage(
            id = "au_${System.currentTimeMillis()}",
            isUser = true,
            text = text
        )
        val placeholderId = "aa_${System.currentTimeMillis() + 1}"
        val placeholderMsg = com.example.data.AncientChatMessage(
            id = placeholderId,
            isUser = false,
            text = "",
            isStreaming = true
        )

        _ancientError.value = null
        _ancientBusy.value = true
        _ancientMessages.value = historySnapshot + userMsg + placeholderMsg

        viewModelScope.launch {
            try {
                val result = gemini.streamAncientScholarReply(
                    history = historySnapshot,
                    userMessage = text,
                    targetAncientLanguage = activeAncient,
                    onStreamingText = { partial ->
                        _ancientMessages.value = _ancientMessages.value.map { msg ->
                            if (msg.id == placeholderId) msg.copy(text = partial, isStreaming = true) else msg
                        }
                    }
                )
                result.onSuccess { replyText ->
                    _ancientMessages.value = _ancientMessages.value.map { msg ->
                        if (msg.id == placeholderId) {
                            msg.copy(text = replyText, isStreaming = false)
                        } else msg
                    }
                }.onFailure { err ->
                    _ancientMessages.value = _ancientMessages.value.filterNot { it.id == placeholderId }
                    _ancientError.value = err.localizedMessage
                        ?: "Could not reach Archive Scholar right now. Please try again."
                }
            } catch (e: CancellationException) {
                _ancientMessages.value = _ancientMessages.value.filterNot { it.id == placeholderId }
                throw e
            } finally {
                _ancientBusy.value = false
            }
        }
    }

    // The Architect's Archive Game (Bookkeeper: Flashcards + Back-and-Forth Speaking)
    private val _architectLanguage = MutableStateFlow("")
    val architectLanguage: StateFlow<String> = _architectLanguage.asStateFlow()

    private val _architectFlashcardsState = MutableStateFlow<UiState<List<com.example.data.ArchitectFlashcard>>>(UiState.Idle)
    val architectFlashcardsState: StateFlow<UiState<List<com.example.data.ArchitectFlashcard>>> = _architectFlashcardsState.asStateFlow()

    private val _architectMessages = MutableStateFlow<List<com.example.data.ArchitectChatMessage>>(
        listOf(
            com.example.data.ArchitectChatMessage(
                id = "arch_greeting",
                isUser = false,
                text = com.example.data.ARCHITECT_GREETING
            )
        )
    )
    val architectMessages: StateFlow<List<com.example.data.ArchitectChatMessage>> = _architectMessages.asStateFlow()

    private val _architectBusy = MutableStateFlow(false)
    val architectBusy: StateFlow<Boolean> = _architectBusy.asStateFlow()

    private val _architectError = MutableStateFlow<String?>(null)
    val architectError: StateFlow<String?> = _architectError.asStateFlow()

    fun setArchitectLanguage(language: String) {
        val cleaned = language.trim().take(40)
        if (cleaned.isNotEmpty()) {
            _architectLanguage.value = cleaned
        }
    }

    fun clearArchitectError() {
        _architectError.value = null
    }

    fun resetArchitectSession() {
        _architectMessages.value = listOf(
            com.example.data.ArchitectChatMessage(
                id = "arch_greeting_${System.currentTimeMillis()}",
                isUser = false,
                text = com.example.data.ARCHITECT_GREETING
            )
        )
        _architectError.value = null
    }

    fun loadArchitectFlashcards(language: String, topic: String) {
        viewModelScope.launch {
            _architectFlashcardsState.value = UiState.Loading
            gemini.generateArchitectFlashcards(language, topic, count = 6)
                .onSuccess { cards -> _architectFlashcardsState.value = UiState.Success(cards) }
                .onFailure { err ->
                    _architectFlashcardsState.value = UiState.Error(
                        err.localizedMessage ?: "The Architect could not prepare flashcards right now."
                    )
                }
        }
    }

    fun recordArchitectDeckMastered(language: String, topic: String, count: Int) {
        viewModelScope.launch {
            repository.logActivity(
                uid = currentUserId,
                type = "GAME",
                title = "Archive Flashcards: $language",
                summary = "Mastered $count cards in $topic with The Architect."
            )
        }
    }

    fun sendArchitectMessage(rawText: String, targetLanguage: String) {
        val text = rawText.trim()
        if (text.isEmpty() || _architectBusy.value) return
        val localMod = ContentModeration.checkLocal(text)
        if (!localMod.allowed) {
            _architectError.value = "Please keep your conversation friendly and safe."
            return
        }

        val activeLang = targetLanguage.ifBlank { userSettings.value?.targetLanguage.orEmpty() }.ifBlank { "Spanish" }
        val historySnapshot = _architectMessages.value

        val userMsg = com.example.data.ArchitectChatMessage(
            id = "archu_${System.currentTimeMillis()}",
            isUser = true,
            text = text
        )
        val placeholderId = "archa_${System.currentTimeMillis() + 1}"
        val placeholderMsg = com.example.data.ArchitectChatMessage(
            id = placeholderId,
            isUser = false,
            text = "",
            isStreaming = true
        )

        _architectError.value = null
        _architectBusy.value = true
        _architectMessages.value = historySnapshot + userMsg + placeholderMsg

        viewModelScope.launch {
            try {
                val result = gemini.streamArchitectReply(
                    history = historySnapshot,
                    userMessage = text,
                    targetLanguage = activeLang,
                    onStreamingText = { partial ->
                        _architectMessages.value = _architectMessages.value.map { msg ->
                            if (msg.id == placeholderId) msg.copy(text = partial, isStreaming = true) else msg
                        }
                    }
                )
                result.onSuccess { replyText ->
                    _architectMessages.value = _architectMessages.value.map { msg ->
                        if (msg.id == placeholderId) {
                            msg.copy(text = replyText, isStreaming = false)
                        } else msg
                    }
                }.onFailure { err ->
                    _architectMessages.value = _architectMessages.value.filterNot { it.id == placeholderId }
                    _architectError.value = err.localizedMessage
                        ?: "Could not reach The Architect right now. Please try again."
                }
            } catch (e: CancellationException) {
                _architectMessages.value = _architectMessages.value.filterNot { it.id == placeholderId }
                throw e
            } finally {
                _architectBusy.value = false
            }
        }
    }

    private val _architectMistakes = MutableStateFlow<List<com.example.data.PracticeMistake>>(emptyList())
    val architectMistakes: StateFlow<List<com.example.data.PracticeMistake>> = _architectMistakes.asStateFlow()

    private val _architectBrushUpFeedback = MutableStateFlow<com.example.data.ArchitectVoiceTurnResult?>(null)
    val architectBrushUpFeedback: StateFlow<com.example.data.ArchitectVoiceTurnResult?> = _architectBrushUpFeedback.asStateFlow()

    private var architectTurnCounter = 0

    fun loadSavedPracticeMistakes(context: android.content.Context) {
        runCatching {
            val prefs = context.getSharedPreferences("lingualink_brush_up", android.content.Context.MODE_PRIVATE)
            val raw = prefs.getString("mistakes_${currentUserId}", null) ?: return
            val arr = org.json.JSONArray(raw)
            val loaded = (0 until arr.length()).mapNotNull { idx ->
                val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
                val cArr = obj.optJSONArray("pitchContour")
                val contour = if (cArr != null) {
                    (0 until cArr.length()).map { cArr.optDouble(it, 0.5).toFloat() }
                } else emptyList()
                com.example.data.PracticeMistake(
                    id = obj.optString("id"),
                    language = obj.optString("language"),
                    learnerSaid = obj.optString("learnerSaid"),
                    targetPhrase = obj.optString("targetPhrase"),
                    pitchCue = obj.optString("pitchCue"),
                    gentleNote = obj.optString("gentleNote"),
                    pitchContour = contour,
                    spokenKnown = obj.optBoolean("spokenKnown", true),
                    createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                )
            }
            _architectMistakes.value = loaded
        }
    }

    private fun persistPracticeMistakes(context: android.content.Context, list: List<com.example.data.PracticeMistake>) {
        runCatching {
            val arr = org.json.JSONArray()
            list.take(30).forEach { m ->
                val cArr = org.json.JSONArray()
                m.pitchContour.forEach { cArr.put(it.toDouble()) }
                val obj = org.json.JSONObject()
                    .put("id", m.id)
                    .put("language", m.language)
                    .put("learnerSaid", m.learnerSaid)
                    .put("targetPhrase", m.targetPhrase)
                    .put("pitchCue", m.pitchCue)
                    .put("gentleNote", m.gentleNote)
                    .put("pitchContour", cArr)
                    .put("spokenKnown", m.spokenKnown)
                    .put("createdAtMillis", m.createdAtMillis)
                arr.put(obj)
            }
            val prefs = context.getSharedPreferences("lingualink_brush_up", android.content.Context.MODE_PRIVATE)
            prefs.edit().putString("mistakes_${currentUserId}", arr.toString()).apply()
        }
    }

    fun removePracticeMistake(context: android.content.Context, mistakeId: String) {
        val updated = _architectMistakes.value.filterNot { it.id == mistakeId }
        _architectMistakes.value = updated
        _architectBrushUpFeedback.value = null
        persistPracticeMistakes(context, updated)
    }

    fun clearAllPracticeMistakes(context: android.content.Context) {
        _architectMistakes.value = emptyList()
        _architectBrushUpFeedback.value = null
        persistPracticeMistakes(context, emptyList())
    }

    fun clearBrushUpFeedback() {
        _architectBrushUpFeedback.value = null
    }

    fun submitArchitectVoiceClip(
        context: android.content.Context,
        analysis: com.example.util.VoiceRecordingAnalysis,
        targetLanguage: String,
        focusPhrase: String = "",
        onReplyReady: (String) -> Unit = {}
    ) {
        if (_architectBusy.value) return
        val activeLang = targetLanguage.ifBlank { userSettings.value?.targetLanguage.orEmpty() }.ifBlank { "Spanish" }
        val isBrushUp = focusPhrase.isNotBlank()
        val historySnapshot = _architectMessages.value
        val turn = ++architectTurnCounter

        val placeholderUserId = "archvu_${System.currentTimeMillis()}"
        val placeholderArchId = "archva_${System.currentTimeMillis() + 1}"

        if (!isBrushUp) {
            _architectMessages.value = historySnapshot + com.example.data.ArchitectChatMessage(
                id = placeholderUserId,
                isUser = true,
                text = "Listening to your voice…",
                pitchContour = analysis.normalizedContour,
                pitchSummary = if (analysis.avgPitchHz > 0) "Pitch avg ${analysis.avgPitchHz} Hz • end ${analysis.endingTrend}" else ""
            ) + com.example.data.ArchitectChatMessage(
                id = placeholderArchId,
                isUser = false,
                text = "",
                isStreaming = true
            )
        } else {
            _architectBrushUpFeedback.value = null
        }

        _architectError.value = null
        _architectBusy.value = true

        viewModelScope.launch {
            try {
                val res = gemini.analyzeArchitectVoiceTurn(
                    audioWavBytes = analysis.wavBytes,
                    pitchSummary = analysis.summaryForCoach,
                    history = historySnapshot,
                    targetLanguage = activeLang,
                    focusPhrase = focusPhrase,
                    turnNumber = turn
                )
                res.onSuccess { result ->
                    if (isBrushUp) {
                        _architectBrushUpFeedback.value = result
                    } else {
                        _architectMessages.value = _architectMessages.value.map { msg ->
                            when (msg.id) {
                                placeholderUserId -> msg.copy(text = result.learnerTranscript)
                                placeholderArchId -> msg.copy(text = result.architectReply, isStreaming = false)
                                else -> msg
                            }
                        }
                        if (result.shouldSaveMistake && (result.pitchCue.isNotBlank() || result.gentleNote.isNotBlank())) {
                            val newMistake = com.example.data.PracticeMistake(
                                id = "pm_${System.currentTimeMillis()}",
                                language = activeLang,
                                learnerSaid = result.learnerTranscript,
                                targetPhrase = result.targetPhrase.ifBlank { result.learnerTranscript },
                                pitchCue = result.pitchCue,
                                gentleNote = result.gentleNote.ifBlank { "Take it slowly and ease into the natural rhythm." },
                                pitchContour = analysis.normalizedContour,
                                spokenKnown = result.spokenKnown
                            )
                            val updated = (listOf(newMistake) + _architectMistakes.value).take(30)
                            _architectMistakes.value = updated
                            persistPracticeMistakes(context, updated)
                        }
                    }
                    if (result.architectReply.isNotBlank()) {
                        onReplyReady(result.architectReply)
                    }
                }.onFailure { err ->
                    if (!isBrushUp) {
                        _architectMessages.value = _architectMessages.value.filterNot {
                            it.id == placeholderUserId || it.id == placeholderArchId
                        }
                    }
                    _architectError.value = err.localizedMessage
                        ?: "The Architect couldn't review that recording right now. Please try again."
                }
            } catch (e: CancellationException) {
                if (!isBrushUp) {
                    _architectMessages.value = _architectMessages.value.filterNot {
                        it.id == placeholderUserId || it.id == placeholderArchId
                    }
                }
                throw e
            } finally {
                _architectBusy.value = false
            }
        }
    }

    private val neuralSpeechCache = LinkedHashMap<String, ByteArray>()

    fun synthesizeNaturalSpeech(
        text: String,
        languageName: String,
        calmArchivistTone: Boolean = true,
        onReady: (ByteArray) -> Unit,
        onFallbackToDevice: () -> Unit
    ) {
        val cleaned = com.example.util.NaturalVoiceSpeaker.cleanForNaturalSpeech(text)
        if (cleaned.isBlank()) {
            onFallbackToDevice()
            return
        }
        val opt = com.example.data.findLanguageOption(languageName)
        if (!calmArchivistTone && (opt.category == com.example.data.LanguageCategory.ANCIENT_DEAD || opt.code == "und" || opt.code == "ase")) {
            _snackbarMessage.value = "No verified spoken audio is available for $languageName — we won't invent a spoken voice."
            return
        }
        val cacheKey = "${if (calmArchivistTone) "arch" else "lang"}|${cleaned.take(360)}"
        val cached = synchronized(neuralSpeechCache) { neuralSpeechCache[cacheKey] }
        if (cached != null) {
            onReady(cached)
            return
        }
        viewModelScope.launch {
            gemini.synthesizeNaturalSpeech(cleaned.take(500), calmArchivistTone = calmArchivistTone)
                .onSuccess { bytes ->
                    synchronized(neuralSpeechCache) {
                        if (neuralSpeechCache.size >= 24) {
                            val oldestKey = neuralSpeechCache.entries.firstOrNull()?.key
                            if (oldestKey != null) neuralSpeechCache.remove(oldestKey)
                        }
                        neuralSpeechCache[cacheKey] = bytes
                    }
                    onReady(bytes)
                }
                .onFailure {
                    onFallbackToDevice()
                }
        }
    }

    fun deleteAccountData(onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deleteUserAccountData(currentUserId)
                .onSuccess {
                    onDeleted()
                }
                .onFailure { err ->
                    _snackbarMessage.value = "Could not delete all data: ${err.message}"
                }
        }
    }
}
