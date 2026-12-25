package com.example.data

import android.content.Context
import android.net.Uri
import android.util.Log
import android.webkit.MimeTypeMap
import com.example.R
import com.example.util.AccountRecoverySnapshot
import com.example.util.E2EE_KEY_ALGORITHM
import com.example.util.ENCRYPTED_PLACEHOLDER
import com.example.util.EncryptedMessageEnvelope
import com.example.util.SealedRecoveryVault
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.Firebase
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.snapshots
import com.google.firebase.storage.storage
import com.google.firebase.storage.storageMetadata
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private const val TAG = "LinguaLinkRepo"
private const val MAX_IMAGE_BYTES = 10L * 1024L * 1024L
private const val MAX_VIDEO_BYTES = 50L * 1024L * 1024L

class LinguaLinkRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val appContext: Context? = null
) {
    constructor(context: Context) : this(
        db = createConfiguredFirestore(context.applicationContext),
        appContext = context.applicationContext
    )

    companion object {
        private fun createConfiguredFirestore(context: Context): FirebaseFirestore {
            val databaseId = context.getString(R.string.firestore_database_id)
            val instance = FirebaseFirestore.getInstance(databaseId)
            try {
                instance.firestoreSettings = FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(
                        PersistentCacheSettings.newBuilder()
                            .setSizeBytes(FirebaseFirestoreSettings.CACHE_SIZE_UNLIMITED)
                            .build()
                    )
                    .build()
            } catch (e: Exception) {
                Log.w(TAG, "Firestore settings already initialized: ${e.message}")
            }
            return instance
        }
    }

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")

    private fun <T> Flow<T>.logFirestoreErrors(op: OperationType, path: String, uid: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    // --- User Settings ---
    fun observeUserSettings(uid: String): Flow<UserSettings?> =
        db.collection("users").document(uid)
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(UserSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }
            .logFirestoreErrors(OperationType.GET, "users/$uid", uid)

    suspend fun ensureUserProfile(
        uid: String,
        displayName: String,
        nativeLanguage: String = "English",
        targetLanguage: String = "Spanish"
    ): Result<Unit> = try {
        val currentUid = requireUserId()
        check(currentUid == uid) { "Signed-in user mismatch" }
        val userRef = db.collection("users").document(uid)
        val snap = userRef.get().await()
        val safeName = displayName.trim().ifBlank { "LinguaLink Learner" }.take(60)
        if (!snap.exists()) {
            val payload = mapOf(
                "userId" to uid,
                "displayName" to safeName,
                "country" to "Global",
                "bio" to "Excited to practice languages and meet friends worldwide!",
                "nativeLanguage" to nativeLanguage,
                "targetLanguage" to targetLanguage,
                "interests" to listOf("Travel", "Art & Design", "Music"),
                "plusMember" to false,
                "locationOnlyPosts" to false,
                "themePreset" to "TEAL",
                "darkMode" to false,
                "notificationsEnabled" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userRef.set(payload).await()

            val pubRef = db.collection("publicProfiles").document(uid)
            val pubPayload = mapOf(
                "userId" to uid,
                "displayName" to safeName,
                "country" to "Global",
                "bio" to "Excited to practice languages and meet friends worldwide!",
                "nativeLanguage" to nativeLanguage,
                "targetLanguage" to targetLanguage,
                "interests" to listOf("Travel", "Art & Design", "Music"),
                "avatarColorIndex" to (uid.hashCode().and(0x7FFFFFFF) % 8),
                "plusMember" to false,
                "discoverable" to true,
                "online" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            pubRef.set(pubPayload).await()

            logActivity(
                uid = uid,
                type = "MATCH",
                title = "Welcome to LinguaLink!",
                summary = "Unlimited real-time translations and global study rooms are ready."
            )
        }
        seedStarterRoomsAndGalleryIfNeeded(uid, safeName)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/$uid")
        Result.failure(e)
    }

    suspend fun updateProfile(
        uid: String,
        displayName: String,
        country: String,
        bio: String,
        nativeLanguage: String,
        targetLanguage: String,
        interests: List<String>,
        discoverable: Boolean,
        plusMember: Boolean? = null,
        locationOnlyPosts: Boolean? = null,
        themePreset: String? = null,
        darkMode: Boolean? = null,
        notificationsEnabled: Boolean? = null
    ): Result<Unit> = try {
        val currentUid = requireUserId()
        check(currentUid == uid)
        val safeName = displayName.trim().ifBlank { "Learner" }.take(60)
        val safeCountry = country.trim().take(60)
        val safeBio = bio.trim().take(240)
        val safeInterests = interests.distinct().take(10)

        val userUpdate = buildMap<String, Any> {
            put("displayName", safeName)
            put("country", safeCountry)
            put("bio", safeBio)
            put("nativeLanguage", nativeLanguage.take(40))
            put("targetLanguage", targetLanguage.take(40))
            put("interests", safeInterests)
            if (plusMember != null) put("plusMember", plusMember)
            if (locationOnlyPosts != null) put("locationOnlyPosts", locationOnlyPosts)
            if (themePreset != null) put("themePreset", themePreset)
            if (darkMode != null) put("darkMode", darkMode)
            if (notificationsEnabled != null) put("notificationsEnabled", notificationsEnabled)
            put("updatedAt", FieldValue.serverTimestamp())
        }
        db.collection("users").document(uid).update(userUpdate).await()

        val pubUpdate = buildMap<String, Any> {
            put("displayName", safeName)
            put("country", safeCountry)
            put("bio", safeBio)
            put("nativeLanguage", nativeLanguage.take(40))
            put("targetLanguage", targetLanguage.take(40))
            put("interests", safeInterests)
            put("discoverable", discoverable)
            if (plusMember != null) put("plusMember", plusMember)
            put("online", true)
            put("updatedAt", FieldValue.serverTimestamp())
        }
        val pubRef = db.collection("publicProfiles").document(uid)
        val pubSnap = pubRef.get().await()
        if (pubSnap.exists()) {
            pubRef.update(pubUpdate).await()
        } else {
            val fullPub = pubUpdate + mapOf(
                "userId" to uid,
                "avatarColorIndex" to (uid.hashCode().and(0x7FFFFFFF) % 8),
                "createdAt" to FieldValue.serverTimestamp()
            )
            pubRef.set(fullPub).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
        Result.failure(e)
    }

    suspend fun recordSubscriptionReceipt(
        uid: String,
        record: SubscriptionReceiptRecord
    ): Result<Unit> = try {
        requireUserId()
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(record.purchaseToken.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
            .take(32)
        val docRef = db.collection("users").document(uid)
            .collection("subscriptionReceipts").document(digest)
        if (!docRef.get().await().exists()) {
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "productId" to record.productId.take(64),
                    "purchaseToken" to record.purchaseToken.take(2000),
                    "orderId" to record.orderId.take(128),
                    "acknowledged" to record.acknowledged,
                    "autoRenewing" to record.autoRenewing,
                    "purchaseTimeMillis" to record.purchaseTimeMillis.coerceAtLeast(1L),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "Could not log subscription receipt", e)
        Result.failure(e)
    }

    suspend fun setPlusMembership(uid: String, enabled: Boolean): Result<Unit> = try {
        requireUserId()
        db.collection("users").document(uid)
            .update(mapOf("plusMember" to enabled, "updatedAt" to FieldValue.serverTimestamp()))
            .await()
        val pubRef = db.collection("publicProfiles").document(uid)
        if (pubRef.get().await().exists()) {
            pubRef.update(mapOf("plusMember" to enabled, "updatedAt" to FieldValue.serverTimestamp())).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
        Result.failure(e)
    }

    suspend fun setThemePreferences(
        uid: String,
        themePreset: String,
        darkMode: Boolean
    ): Result<Unit> = try {
        requireUserId()
        db.collection("users").document(uid)
            .update(
                mapOf(
                    "themePreset" to themePreset,
                    "darkMode" to darkMode,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
        Result.failure(e)
    }

    suspend fun setNotificationsEnabled(uid: String, enabled: Boolean): Result<Unit> = try {
        requireUserId()
        db.collection("users").document(uid)
            .update(
                mapOf(
                    "notificationsEnabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
        Result.failure(e)
    }

    suspend fun updateSocialLinks(
        uid: String,
        socialLinks: Map<String, String>,
        showPublic: Boolean
    ): Result<Unit> = try {
        val currentUid = requireUserId()
        check(currentUid == uid)
        val allowedKeys = setOf("instagram", "x", "tiktok", "youtube", "linkedin", "facebook")
        val sanitized = socialLinks
            .filter { (k, v) -> k in allowedKeys && v.startsWith("https://") && v.length <= 240 }
        db.collection("users").document(uid)
            .update(
                mapOf(
                    "socialLinks" to sanitized,
                    "showSocialLinksPublic" to showPublic,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        val pubRef = db.collection("publicProfiles").document(uid)
        if (pubRef.get().await().exists()) {
            pubRef.update(
                mapOf(
                    "socialLinks" to if (showPublic) sanitized else emptyMap<String, String>(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
        Result.failure(e)
    }

    suspend fun setLocationOnlyPosts(uid: String, enabled: Boolean): Result<Unit> = try {
        requireUserId()
        db.collection("users").document(uid)
            .update(
                mapOf(
                    "locationOnlyPosts" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
        Result.failure(e)
    }

    // --- Public Profiles (Matchmaking) ---
    fun observeDiscoverableProfiles(uid: String): Flow<List<PublicProfile>> =
        db.collection("publicProfiles")
            .whereEqualTo("discoverable", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .logFirestoreErrors(OperationType.LIST, "publicProfiles", uid)

    // --- Chat Rooms ---
    fun observePublicRooms(uid: String): Flow<List<ChatRoom>> =
        db.collection("chatRooms")
            .whereEqualTo("discoverable", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(ChatRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "chatRooms(public)", uid)

    fun observeDirectRooms(uid: String): Flow<List<ChatRoom>> =
        db.collection("chatRooms")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(ChatRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { it.roomType == "DIRECT" }
                    .sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "chatRooms(direct)", uid)

    fun observeJoinedPrivateRooms(uid: String): Flow<List<ChatRoom>> =
        db.collection("chatRooms")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(ChatRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { it.roomType != "DIRECT" && !it.discoverable }
                    .sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "chatRooms(privateShared)", uid)

    suspend fun createOrOpenDirectRoom(
        uid: String,
        peerId: String,
        peerName: String,
        language: String,
        topic: String
    ): Result<String> = try {
        requireUserId()
        val roomKey = "direct_${listOf(uid, peerId).sorted().joinToString("_")}"
            .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            .take(120)
        val roomRef = db.collection("chatRooms").document(roomKey)
        val snap = roomRef.get().await()
        if (!snap.exists()) {
            val members = if (peerId.startsWith("ai_partner_")) listOf(uid) else listOf(uid, peerId).distinct()
            roomRef.set(
                mapOf(
                    "title" to peerName.take(80),
                    "roomType" to "DIRECT",
                    "language" to language.take(40),
                    "topic" to topic.take(160),
                    "createdBy" to uid,
                    "memberUids" to members,
                    "discoverable" to false,
                    "lastMessage" to "Say hello in English and translate instantly!",
                    "lastSenderName" to "LinguaLink",
                    "videoActiveCount" to 0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logActivity(
                uid = uid,
                type = "MATCH",
                title = "Connected with $peerName",
                summary = "New $language language exchange chat ready."
            )
        }
        Result.success(roomKey)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "chatRooms")
        Result.failure(e)
    }

    suspend fun createPublicRoom(
        uid: String,
        creatorName: String,
        title: String,
        language: String,
        topic: String,
        isVideoStudyRoom: Boolean,
        isPrivateInviteOnly: Boolean = false
    ): Result<ChatRoom> = try {
        requireUserId()
        val docRef = db.collection("chatRooms").document()
        val safeTitle = title.trim().ifBlank { "$language Lounge" }.take(80)
        val safeTopic = topic.trim().ifBlank {
            if (isPrivateInviteOnly) "Private shared group — invite code required"
            else "Open practice & cultural exchange"
        }.take(160)
        val roomType = if (isVideoStudyRoom) "STUDY_VIDEO" else "NATIVE"
        val discoverable = !isPrivateInviteOnly
        val inviteCode = generateRoomInviteCode()
        val welcomeMsg = when {
            isPrivateInviteOnly && isVideoStudyRoom -> "Private video study room created! Share your invite code."
            isPrivateInviteOnly -> "Private room created! Share your invite code to invite others."
            isVideoStudyRoom -> "Video study room open for free practice!"
            else -> "Welcome to $safeTitle!"
        }
        val roomPayload = mapOf(
            "title" to safeTitle,
            "roomType" to roomType,
            "language" to language.take(40),
            "topic" to safeTopic,
            "createdBy" to uid,
            "memberUids" to listOf(uid),
            "discoverable" to discoverable,
            "inviteCode" to inviteCode,
            "lastMessage" to welcomeMsg,
            "lastSenderName" to creatorName.take(60),
            "videoActiveCount" to if (isVideoStudyRoom) 1 else 0,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        docRef.set(roomPayload).await()

        db.collection("roomInvites").document(inviteCode).set(
            mapOf(
                "inviteCode" to inviteCode,
                "roomId" to docRef.id,
                "title" to safeTitle,
                "roomType" to roomType,
                "language" to language.take(40),
                "discoverable" to discoverable,
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        Result.success(
            ChatRoom(
                id = docRef.id,
                title = safeTitle,
                roomType = roomType,
                language = language.take(40),
                topic = safeTopic,
                createdBy = uid,
                memberUids = listOf(uid),
                discoverable = discoverable,
                inviteCode = inviteCode,
                lastMessage = welcomeMsg,
                lastSenderName = creatorName.take(60),
                videoActiveCount = if (isVideoStudyRoom) 1L else 0L
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "chatRooms")
        Result.failure(e)
    }

    suspend fun ensureRoomInviteCode(uid: String, room: ChatRoom): Result<String> = try {
        requireUserId()
        if (room.roomType == "DIRECT") {
            return Result.failure(IllegalArgumentException("Direct chats cannot generate shareable room codes."))
        }
        val existing = normalizeInviteCode(room.inviteCode)
        if (existing.length >= 6) {
            val invSnap = db.collection("roomInvites").document(existing).get().await()
            if (invSnap.exists()) return Result.success(existing)
        }
        val newCode = existing.takeIf { it.length >= 6 && room.createdBy == uid } ?: generateRoomInviteCode()
        db.collection("roomInvites").document(newCode).set(
            mapOf(
                "inviteCode" to newCode,
                "roomId" to room.id,
                "title" to room.title.take(80),
                "roomType" to room.roomType,
                "language" to room.language.take(40),
                "discoverable" to room.discoverable,
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        if (room.createdBy == uid && room.inviteCode != newCode) {
            db.collection("chatRooms").document(room.id).update(
                mapOf(
                    "inviteCode" to newCode,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        Result.success(newCode)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "roomInvites")
        Result.failure(e)
    }

    suspend fun regenerateRoomInviteCode(uid: String, room: ChatRoom): Result<String> = try {
        requireUserId()
        check(room.createdBy == uid) { "Only the room creator can rotate the invite code." }
        check(room.roomType != "DIRECT") { "Direct chats do not support invite codes." }
        val oldCode = normalizeInviteCode(room.inviteCode)
        val newCode = generateRoomInviteCode()
        db.collection("roomInvites").document(newCode).set(
            mapOf(
                "inviteCode" to newCode,
                "roomId" to room.id,
                "title" to room.title.take(80),
                "roomType" to room.roomType,
                "language" to room.language.take(40),
                "discoverable" to room.discoverable,
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        db.collection("chatRooms").document(room.id).update(
            mapOf(
                "inviteCode" to newCode,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        if (oldCode.length >= 6 && oldCode != newCode) {
            try {
                db.collection("roomInvites").document(oldCode).delete().await()
            } catch (_: Exception) {
                // Non-fatal if old invite didn't exist or belonged to another host
            }
        }
        Result.success(newCode)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "roomInvites")
        Result.failure(e)
    }

    suspend fun joinRoomByInviteCode(uid: String, rawCode: String): Result<ChatRoom> = try {
        val currentUid = requireUserId()
        check(currentUid == uid)
        val code = normalizeInviteCode(rawCode)
        require(code.length in 6..16) { "Enter a valid invite code (e.g., ABCD-EFGH)." }

        val inviteSnap = db.collection("roomInvites").document(code).get().await()
        if (!inviteSnap.exists()) {
            return Result.failure(IllegalArgumentException("Invite code not found or has been revoked."))
        }
        val invite = inviteSnap.toObject(RoomInvite::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: return Result.failure(IllegalArgumentException("Invalid invite record."))
        val roomId = invite.roomId
        val roomRef = db.collection("chatRooms").document(roomId)

        // Attempt to add current user to memberUids before reading a private room.
        if (!invite.discoverable) {
            try {
                roomRef.update(
                    mapOf(
                        "memberUids" to FieldValue.arrayUnion(uid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } catch (e: FirebaseFirestoreException) {
                // If already a member or room forbids update, continue to get() to check exact state
                if (e.code != FirebaseFirestoreException.Code.PERMISSION_DENIED) throw e
            }
        } else {
            try {
                roomRef.update(
                    mapOf(
                        "memberUids" to FieldValue.arrayUnion(uid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } catch (_: Exception) {
                // Public rooms remain readable even if membership cap is reached
            }
        }

        val roomSnap = roomRef.get().await()
        if (!roomSnap.exists()) {
            return Result.failure(IllegalArgumentException("This chat room is no longer available."))
        }
        val room = roomSnap.toObject(ChatRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: return Result.failure(IllegalArgumentException("Could not load room details."))
        Result.success(room)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.GET, "roomInvites")
        Result.failure(e)
    }

    suspend fun updateVideoRoomPresence(
        roomId: String,
        delta: Int
    ): Result<Unit> = try {
        requireUserId()
        val ref = db.collection("chatRooms").document(roomId)
        val snap = ref.get().await()
        val current = (snap.getLong("videoActiveCount") ?: 0L).toInt()
        val next = (current + delta).coerceIn(0, 100)
        ref.update(
            mapOf(
                "videoActiveCount" to next,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "chatRooms/$roomId")
        Result.failure(e)
    }

    // --- Messages ---
    fun observeMessages(room: ChatRoom, uid: String): Flow<List<ChatMessage>> = flow {
        val base = db.collection("chatRooms").document(room.id).collection("messages")
        val query = when {
            room.discoverable -> base.whereEqualTo("discoverable", true)
            room.roomType == "DIRECT" -> base.whereArrayContains("memberUids", uid)
            else -> base.whereEqualTo("roomId", room.id)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(Long.MAX_VALUE / 2, 0) }
                }
                .logFirestoreErrors(OperationType.LIST, "chatRooms/${room.id}/messages", uid)
        )
    }

    // --- End-to-End Encryption Public Key Directory ---
    suspend fun publishPublicKey(
        uid: String,
        publicKeyBase64: String,
        keyFingerprint: String
    ): Result<Unit> = try {
        val currentUid = requireUserId()
        check(currentUid == uid)
        val ref = db.collection("userKeys").document(uid)
        val snap = ref.get().await()
        if (snap.exists()) {
            ref.update(
                mapOf(
                    "publicKeyBase64" to publicKeyBase64,
                    "keyFingerprint" to keyFingerprint,
                    "keyAlgorithm" to E2EE_KEY_ALGORITHM,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            ref.set(
                mapOf(
                    "userId" to uid,
                    "publicKeyBase64" to publicKeyBase64,
                    "keyFingerprint" to keyFingerprint,
                    "keyAlgorithm" to E2EE_KEY_ALGORITHM,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "userKeys/$uid")
        Result.failure(e)
    }

    suspend fun getPublicKey(uid: String): Result<UserPublicKey?> = try {
        requireUserId()
        val snap = db.collection("userKeys").document(uid).get().await()
        val key = if (snap.exists()) {
            snap.toObject(UserPublicKey::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        } else null
        Result.success(key)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "Public key fetch warning: ${e.message}")
        Result.failure(e)
    }

    suspend fun getMemberPublicKeys(uids: List<String>): Map<String, UserPublicKey> {
        val result = mutableMapOf<String, UserPublicKey>()
        for (uid in uids.distinct()) {
            if (uid.isBlank() || uid.startsWith("ai_partner_")) continue
            getPublicKey(uid).getOrNull()?.let { key ->
                if (key.publicKeyBase64.isNotBlank()) {
                    result[uid] = key
                }
            }
        }
        return result
    }

    suspend fun sendMessage(
        room: ChatRoom,
        senderId: String,
        senderName: String,
        senderNativeLang: String,
        englishText: String,
        translatedText: String,
        targetLanguage: String,
        pronunciationNote: String,
        encryptedEnvelope: EncryptedMessageEnvelope? = null
    ): Result<Unit> = try {
        requireUserId()
        val safeEnglish = if (encryptedEnvelope != null) {
            ENCRYPTED_PLACEHOLDER
        } else {
            englishText.trim().take(2000)
        }
        require(safeEnglish.isNotEmpty()) { "Message cannot be empty" }
        val msgRef = db.collection("chatRooms").document(room.id).collection("messages").document()
        val members = (room.memberUids + auth.currentUser!!.uid).distinct().take(50)
        val payload = buildMap<String, Any> {
            put("roomId", room.id)
            put("senderId", senderId)
            put("senderName", senderName.trim().ifBlank { "Learner" }.take(60))
            put("senderNativeLang", senderNativeLang.take(40))
            put("englishText", safeEnglish)
            if (encryptedEnvelope == null && translatedText.isNotBlank()) {
                put("translatedText", translatedText.take(2000))
            }
            put("targetLanguage", targetLanguage.take(40))
            if (encryptedEnvelope == null && pronunciationNote.isNotBlank()) {
                put("pronunciationNote", pronunciationNote.take(500))
            }
            put("memberUids", members)
            put("discoverable", room.discoverable)
            if (encryptedEnvelope != null) {
                put("encrypted", true)
                put("encryptionAlgo", encryptedEnvelope.algorithm)
                put("ciphertextBase64", encryptedEnvelope.ciphertextBase64)
                put("ivBase64", encryptedEnvelope.ivBase64)
                put("wrappedKeys", encryptedEnvelope.wrappedKeys)
                put("senderKeyFingerprint", encryptedEnvelope.senderKeyFingerprint)
            }
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
        }
        msgRef.set(payload).await()

        val preview = if (encryptedEnvelope != null) {
            "Encrypted message (E2EE)"
        } else {
            safeEnglish.take(390)
        }
        db.collection("chatRooms").document(room.id).update(
            mapOf(
                "lastMessage" to preview,
                "lastSenderName" to senderName.take(60),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "chatRooms/${room.id}/messages")
        Result.failure(e)
    }

    suspend fun updateMessageTranslation(
        roomId: String,
        messageId: String,
        translatedText: String,
        targetLanguage: String,
        pronunciationNote: String
    ): Result<Unit> = try {
        requireUserId()
        val payload = buildMap<String, Any> {
            put("translatedText", translatedText.take(2000))
            put("targetLanguage", targetLanguage.take(40))
            if (pronunciationNote.isNotBlank()) put("pronunciationNote", pronunciationNote.take(500))
            put("updatedAt", FieldValue.serverTimestamp())
        }
        db.collection("chatRooms").document(roomId)
            .collection("messages").document(messageId)
            .update(payload).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "chatRooms/$roomId/messages/$messageId")
        Result.failure(e)
    }

    // --- Community Posts (Art / Photo / Video Showcase) ---
    fun observeCommunityPosts(uid: String): Flow<List<CommunityPost>> =
        db.collection("communityPosts")
            .whereEqualTo("publicVisible", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(CommunityPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "communityPosts", uid)

    suspend fun uploadCommunityMedia(
        uid: String,
        postId: String,
        localUriString: String,
        mediaType: String
    ): Result<String> = try {
        val ctx = appContext ?: return Result.failure(IllegalStateException("Storage context unavailable."))
        val uri = Uri.parse(localUriString)
        val mime = ctx.contentResolver.getType(uri)
            ?: if (mediaType == "VIDEO") "video/mp4" else "image/jpeg"
        val isVideo = mediaType == "VIDEO"
        if (isVideo && !mime.startsWith("video/")) {
            return Result.failure(IllegalArgumentException("Please select a valid video file."))
        }
        if (!isVideo && !mime.startsWith("image/")) {
            return Result.failure(IllegalArgumentException("Please select a valid image file."))
        }
        val sizeBytes = try {
            ctx.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
        } catch (_: Exception) {
            -1L
        }
        val maxBytes = if (isVideo) MAX_VIDEO_BYTES else MAX_IMAGE_BYTES
        if (sizeBytes > maxBytes) {
            val mb = if (isVideo) 50 else 10
            return Result.failure(IllegalArgumentException("File exceeds the ${mb}MB upload limit."))
        }
        val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime)
            ?.takeIf { it.matches(Regex("[a-zA-Z0-9]+")) }
            ?: if (isVideo) "mp4" else "jpg"
        val ref = Firebase.storage.reference.child("communityMedia/$uid/$postId.$ext")
        val metadata = storageMetadata { contentType = mime }
        ref.putFile(uri, metadata).await()
        val downloadUrl = ref.downloadUrl.await().toString()
        Result.success(downloadUrl)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Cloud media upload failed", e)
        Result.failure(
            IllegalStateException(
                "Could not upload media to cloud storage. Ensure Firebase Storage is enabled and storage.rules are deployed.",
                e
            )
        )
    }

    suspend fun createCommunityPost(
        uid: String,
        authorName: String,
        authorLang: String,
        caption: String,
        translatedCaption: String,
        mediaType: String,
        mediaUri: String = "",
        drawableKey: String = "",
        authorLocation: String = "Global",
        locationOnly: Boolean = false
    ): Result<Unit> = try {
        requireUserId()
        val docRef = db.collection("communityPosts").document()
        val resolvedMediaUri = if (
            mediaUri.startsWith("content://") || mediaUri.startsWith("file://")
        ) {
            uploadCommunityMedia(uid, docRef.id, mediaUri, mediaType).getOrElse { err ->
                return Result.failure(err)
            }
        } else {
            mediaUri
        }
        val cleanLocation = authorLocation.trim().ifBlank { "Global" }.take(60)
        val isLocal = locationOnly && normalizeLocationKey(cleanLocation) != "global"
        val locScope = if (isLocal) "LOCAL_ONLY" else "GLOBAL"
        val locKey = if (isLocal) normalizeLocationKey(cleanLocation) else "global"
        val payload = buildMap<String, Any> {
            put("authorId", uid)
            put("authorName", authorName.trim().ifBlank { "Creator" }.take(60))
            put("authorLang", authorLang.take(40))
            put("caption", caption.trim().take(500))
            if (translatedCaption.isNotBlank()) put("translatedCaption", translatedCaption.take(500))
            put("mediaType", mediaType)
            if (resolvedMediaUri.isNotBlank()) put("mediaUri", resolvedMediaUri.take(1000))
            if (drawableKey.isNotBlank()) put("drawableKey", drawableKey.take(60))
            put("authorLocation", cleanLocation)
            put("locationScope", locScope)
            put("locationKey", locKey)
            put("likesCount", 0)
            put("likedByUids", emptyList<String>())
            put("reportCount", 0)
            put("reported", false)
            put("publicVisible", true)
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
        }
        docRef.set(payload).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "communityPosts")
        Result.failure(e)
    }

    suspend fun deleteCommunityPost(postId: String): Result<Unit> = try {
        requireUserId()
        db.collection("communityPosts").document(postId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "communityPosts/$postId")
        Result.failure(e)
    }

    // --- Moderation & 1-Week Ban Enforcement ---
    fun observeUserModeration(uid: String): Flow<UserModeration?> =
        db.collection("userModeration").document(uid)
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(UserModeration::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }
            .logFirestoreErrors(OperationType.GET, "userModeration/$uid", uid)

    suspend fun applyOneWeekBan(
        targetUserId: String,
        reason: String,
        reportId: String = ""
    ): Result<Timestamp> = try {
        val actorUid = requireUserId()
        val banDate = java.util.Date(System.currentTimeMillis() + 7L * 24L * 60L * 60L * 1000L)
        val bannedUntil = Timestamp(banDate)
        val safeReason = reason.trim().ifBlank { "Explicit content violation" }.take(160)
        val modRef = db.collection("userModeration").document(targetUserId)

        val updatePayload = buildMap<String, Any> {
            put("bannedUntil", bannedUntil)
            put("reason", safeReason)
            put("violationCount", FieldValue.increment(1))
            put("reportedBy", actorUid)
            if (reportId.isNotBlank()) put("lastReportId", reportId.take(128))
            put("updatedAt", FieldValue.serverTimestamp())
        }
        try {
            modRef.update(updatePayload).await()
        } catch (e: FirebaseFirestoreException) {
            if (e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                val createPayload = buildMap<String, Any> {
                    put("userId", targetUserId)
                    put("bannedUntil", bannedUntil)
                    put("reason", safeReason)
                    put("violationCount", 1)
                    put("reportedBy", actorUid)
                    if (reportId.isNotBlank()) put("lastReportId", reportId.take(128))
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                modRef.set(createPayload).await()
            } else {
                throw e
            }
        }
        Result.success(bannedUntil)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "userModeration/$targetUserId")
        Result.failure(e)
    }

    suspend fun reportPost(
        post: CommunityPost,
        reporterId: String,
        reason: String
    ): Result<Unit> = try {
        requireUserId()
        val safeReason = reason.trim().ifBlank { "Explicit or adult content" }.take(120)
        val reportRef = db.collection("contentReports").document()
        reportRef.set(
            mapOf(
                "reporterId" to reporterId,
                "targetType" to "POST",
                "targetId" to post.id,
                "targetAuthorId" to post.authorId,
                "reason" to safeReason,
                "snippet" to post.caption.take(180),
                "status" to "ACTIONED",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        db.collection("communityPosts").document(post.id)
            .update(
                mapOf(
                    "publicVisible" to false,
                    "reported" to true,
                    "reportCount" to (post.reportCount + 1L),
                    "hiddenReason" to safeReason,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

        if (post.authorId.isNotBlank() && post.authorId != reporterId) {
            applyOneWeekBan(
                targetUserId = post.authorId,
                reason = "Reported post: $safeReason",
                reportId = reportRef.id
            )
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "contentReports")
        Result.failure(e)
    }

    suspend fun reportMessage(
        message: ChatMessage,
        reporterId: String,
        reason: String
    ): Result<Unit> = try {
        requireUserId()
        val safeReason = reason.trim().ifBlank { "Explicit or adult content" }.take(120)
        val reportRef = db.collection("contentReports").document()
        reportRef.set(
            mapOf(
                "reporterId" to reporterId,
                "targetType" to "MESSAGE",
                "targetId" to message.id,
                "targetAuthorId" to message.senderId,
                "reason" to safeReason,
                "snippet" to message.englishText.take(180),
                "status" to "ACTIONED",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        if (message.senderId.isNotBlank() && message.senderId != reporterId && !message.senderId.startsWith("ai_partner_")) {
            applyOneWeekBan(
                targetUserId = message.senderId,
                reason = "Reported message: $safeReason",
                reportId = reportRef.id
            )
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "contentReports")
        Result.failure(e)
    }

    suspend fun togglePostLike(post: CommunityPost, uid: String): Result<Boolean> = try {
        requireUserId()
        val currentlyLiked = uid in post.likedByUids
        val updatedUids = if (currentlyLiked) {
            post.likedByUids - uid
        } else {
            (post.likedByUids + uid).distinct().take(50)
        }
        val nextCount = if (currentlyLiked) {
            (post.likesCount - 1L).coerceAtLeast(0L)
        } else {
            post.likesCount + 1L
        }
        db.collection("communityPosts").document(post.id)
            .update(
                mapOf(
                    "likesCount" to nextCount,
                    "likedByUids" to updatedUids,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        val likedNow = !currentlyLiked
        if (likedNow) {
            logActivity(
                uid = uid,
                type = "LIKE",
                title = "Liked ${post.authorName}'s ${post.mediaType.lowercase()}",
                summary = post.caption.take(120)
            )
        }
        Result.success(likedNow)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "communityPosts/${post.id}")
        Result.failure(e)
    }

    suspend fun repostCommunityPost(
        original: CommunityPost,
        reposterUid: String,
        reposterName: String,
        reposterLang: String,
        reposterLocation: String,
        locationOnly: Boolean
    ): Result<Unit> = try {
        requireUserId()
        val safeLoc = reposterLocation.trim().ifBlank { "Global" }.take(60)
        val isLocal = locationOnly && normalizeLocationKey(safeLoc) != "global"
        val origAuthor = original.repostedFromAuthorName.ifBlank { original.authorName }.take(60)
        val origId = original.repostedFromPostId.ifBlank { original.id }.take(128)
        // Video reposts share the caption/attribution as a text card so free users can repost safely
        val repostMediaType = if (original.mediaType == "VIDEO") "TEXT" else original.mediaType
        val newRef = db.collection("communityPosts").document()
        val payload = buildMap<String, Any> {
            put("authorId", reposterUid)
            put("authorName", reposterName.trim().ifBlank { "Learner" }.take(60))
            put("authorLang", reposterLang.take(40))
            put("caption", original.caption.trim().ifBlank { "Reposted post" }.take(500))
            if (original.translatedCaption.isNotBlank()) put("translatedCaption", original.translatedCaption.take(500))
            put("mediaType", repostMediaType)
            if (repostMediaType != "TEXT" && original.mediaUri.isNotBlank()) put("mediaUri", original.mediaUri.take(1000))
            if (repostMediaType != "TEXT" && original.drawableKey.isNotBlank()) put("drawableKey", original.drawableKey.take(60))
            put("authorLocation", safeLoc)
            put("locationScope", if (isLocal) "LOCAL_ONLY" else "GLOBAL")
            put("locationKey", if (isLocal) normalizeLocationKey(safeLoc) else "global")
            put("likesCount", 0)
            put("likedByUids", emptyList<String>())
            put("repostsCount", 0)
            put("repostedFromPostId", origId)
            put("repostedFromAuthorName", origAuthor)
            put("reportCount", 0)
            put("reported", false)
            put("publicVisible", true)
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
        }
        newRef.set(payload).await()

        try {
            db.collection("communityPosts").document(original.id)
                .update(
                    mapOf(
                        "repostsCount" to (original.repostsCount + 1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        } catch (_: Exception) {
            // Non-fatal if original post counter couldn't increment
        }
        logActivity(
            uid = reposterUid,
            type = "MATCH",
            title = "Reposted from $origAuthor",
            summary = original.caption.take(120)
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "communityPosts")
        Result.failure(e)
    }

    // --- Offline Recent Activity ---
    fun observeRecentActivity(uid: String): Flow<List<RecentActivity>> =
        db.collection("users").document(uid).collection("recentActivity")
            .snapshots()
            .map { snap ->
                snap.toObjects(RecentActivity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                    .take(30)
            }
            .logFirestoreErrors(OperationType.LIST, "users/$uid/recentActivity", uid)

    suspend fun logActivity(
        uid: String,
        type: String,
        title: String,
        summary: String
    ): Result<Unit> = try {
        val currentUid = auth.currentUser?.uid ?: return Result.success(Unit)
        if (currentUid != uid) return Result.success(Unit)
        val ref = db.collection("users").document(uid).collection("recentActivity").document()
        ref.set(
            mapOf(
                "userId" to uid,
                "activityType" to type,
                "title" to title.trim().take(100),
                "summary" to summary.trim().take(300),
                "read" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "users/$uid/recentActivity")
        Result.failure(e)
    }

    suspend fun markAllActivityRead(uid: String, items: List<RecentActivity>): Result<Unit> = try {
        requireUserId()
        items.filter { !it.read && it.id.isNotBlank() }.take(15).forEach { item ->
            db.collection("users").document(uid)
                .collection("recentActivity").document(item.id)
                .update(mapOf("read" to true, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/$uid/recentActivity")
        Result.failure(e)
    }

    // --- Saved Phrases ---
    fun observeSavedPhrases(uid: String): Flow<List<SavedPhrase>> =
        db.collection("users").document(uid).collection("savedPhrases")
            .snapshots()
            .map { snap ->
                snap.toObjects(SavedPhrase::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "users/$uid/savedPhrases", uid)

    suspend fun savePhrase(
        uid: String,
        englishText: String,
        translatedText: String,
        targetLanguage: String,
        phoneticHint: String
    ): Result<Unit> = try {
        requireUserId()
        val ref = db.collection("users").document(uid).collection("savedPhrases").document()
        val payload = buildMap<String, Any> {
            put("userId", uid)
            put("englishText", englishText.trim().take(500))
            put("translatedText", translatedText.trim().take(500))
            put("targetLanguage", targetLanguage.take(40))
            if (phoneticHint.isNotBlank()) put("phoneticHint", phoneticHint.take(200))
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
        }
        ref.set(payload).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "users/$uid/savedPhrases")
        Result.failure(e)
    }

    suspend fun deletePhrase(uid: String, phraseId: String): Result<Unit> = try {
        requireUserId()
        db.collection("users").document(uid).collection("savedPhrases").document(phraseId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "users/$uid/savedPhrases/$phraseId")
        Result.failure(e)
    }

    // --- Saved Profiles (Bookmarked language partners) ---
    fun observeSavedProfiles(uid: String): Flow<List<SavedProfile>> =
        db.collection("users").document(uid).collection("savedProfiles")
            .snapshots()
            .map { snap ->
                snap.toObjects(SavedProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "users/$uid/savedProfiles", uid)

    suspend fun toggleSaveProfile(uid: String, peer: PeerCandidate, currentlySaved: Boolean): Result<Boolean> = try {
        requireUserId()
        val ref = db.collection("users").document(uid).collection("savedProfiles").document(peer.id)
        if (currentlySaved) {
            ref.delete().await()
            Result.success(false)
        } else {
            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("peerId", peer.id)
                put("displayName", peer.displayName.trim().ifBlank { "Learner" }.take(60))
                if (peer.country.isNotBlank()) put("country", peer.country.take(60))
                if (peer.bio.isNotBlank()) put("bio", peer.bio.take(240))
                put("nativeLanguage", peer.nativeLanguage.take(40))
                put("targetLanguage", peer.targetLanguage.take(40))
                put("interests", peer.interests.take(10))
                put("avatarColorIndex", peer.avatarColorIndex.coerceIn(0, 10))
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.set(payload).await()
            Result.success(true)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/$uid/savedProfiles/${peer.id}")
        Result.failure(e)
    }

    // --- Saved Posts (Bookmarked open feed posts) ---
    fun observeSavedPosts(uid: String): Flow<List<SavedPost>> =
        db.collection("users").document(uid).collection("savedPosts")
            .snapshots()
            .map { snap ->
                snap.toObjects(SavedPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "users/$uid/savedPosts", uid)

    suspend fun toggleSavePost(uid: String, post: CommunityPost, currentlySaved: Boolean): Result<Boolean> = try {
        requireUserId()
        val ref = db.collection("users").document(uid).collection("savedPosts").document(post.id)
        if (currentlySaved) {
            ref.delete().await()
            Result.success(false)
        } else {
            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("postId", post.id)
                put("authorId", post.authorId.take(128))
                put("authorName", post.authorName.trim().ifBlank { "Creator" }.take(60))
                if (post.authorLang.isNotBlank()) put("authorLang", post.authorLang.take(40))
                put("caption", post.caption.trim().ifBlank { "Saved post" }.take(500))
                if (post.translatedCaption.isNotBlank()) put("translatedCaption", post.translatedCaption.take(500))
                put("mediaType", post.mediaType.take(20))
                if (post.mediaUri.isNotBlank()) put("mediaUri", post.mediaUri.take(1000))
                if (post.drawableKey.isNotBlank()) put("drawableKey", post.drawableKey.take(60))
                if (post.authorLocation.isNotBlank()) put("authorLocation", post.authorLocation.take(60))
                put("locationScope", if (post.locationScope == "LOCAL_ONLY") "LOCAL_ONLY" else "GLOBAL")
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.set(payload).await()
            Result.success(true)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/$uid/savedPosts/${post.id}")
        Result.failure(e)
    }

    // --- Friends (Owner-only friends list) ---
    fun observeFriends(uid: String): Flow<List<FriendEntry>> =
        db.collection("users").document(uid).collection("friends")
            .snapshots()
            .map { snap ->
                snap.toObjects(FriendEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "users/$uid/friends", uid)

    suspend fun toggleFriend(uid: String, peer: PeerCandidate, currentlyFriend: Boolean): Result<Boolean> = try {
        requireUserId()
        val ref = db.collection("users").document(uid).collection("friends").document(peer.id)
        if (currentlyFriend) {
            ref.delete().await()
            Result.success(false)
        } else {
            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("peerId", peer.id)
                put("displayName", peer.displayName.trim().ifBlank { "Friend" }.take(60))
                if (peer.country.isNotBlank()) put("country", peer.country.take(60))
                if (peer.bio.isNotBlank()) put("bio", peer.bio.take(240))
                put("nativeLanguage", peer.nativeLanguage.take(40))
                put("targetLanguage", peer.targetLanguage.take(40))
                put("interests", peer.interests.take(10))
                put("avatarColorIndex", peer.avatarColorIndex.coerceIn(0, 10))
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.set(payload).await()
            logActivity(
                uid = uid,
                type = "MATCH",
                title = "Added ${peer.displayName} as a friend",
                summary = "Message them anytime from your Profile Library or Discover."
            )
            Result.success(true)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/$uid/friends/${peer.id}")
        Result.failure(e)
    }

    // --- Account Recovery Vault (PBKDF2 hashed verifier + AES-256-GCM encrypted backup) ---
    suspend fun saveRecoveryVault(
        uid: String,
        sealed: SealedRecoveryVault,
        previousVaultId: String = ""
    ): Result<Unit> = try {
        val currentUid = requireUserId()
        check(currentUid == uid) { "Signed-in user mismatch" }
        val vaultRef = db.collection("recoveryVaults").document(sealed.vaultId)
        val payload = buildMap<String, Any> {
            put("vaultId", sealed.vaultId)
            put("ownerUid", uid)
            put("recoveryType", sealed.recoveryType)
            put("kdfAlgo", sealed.kdfAlgo)
            put("kdfIterations", sealed.kdfIterations)
            put("verifierSaltBase64", sealed.verifierSaltBase64)
            put("verifierHashBase64", sealed.verifierHashBase64)
            put("backupSaltBase64", sealed.backupSaltBase64)
            put("backupIvBase64", sealed.backupIvBase64)
            put("encryptedBackupBase64", sealed.encryptedBackupBase64)
            if (sealed.recoveryHint.isNotBlank()) put("recoveryHint", sealed.recoveryHint.take(60))
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
        }
        val existing = vaultRef.get().await()
        if (existing.exists()) {
            if (existing.getString("ownerUid") != uid) {
                return Result.failure(
                    IllegalStateException("That Recovery ID is already in use. Please try again with a new ID.")
                )
            }
            vaultRef.update(
                buildMap<String, Any> {
                    put("recoveryType", sealed.recoveryType)
                    put("kdfAlgo", sealed.kdfAlgo)
                    put("kdfIterations", sealed.kdfIterations)
                    put("verifierSaltBase64", sealed.verifierSaltBase64)
                    put("verifierHashBase64", sealed.verifierHashBase64)
                    put("backupSaltBase64", sealed.backupSaltBase64)
                    put("backupIvBase64", sealed.backupIvBase64)
                    put("encryptedBackupBase64", sealed.encryptedBackupBase64)
                    put("recoveryHint", sealed.recoveryHint.take(60))
                    put("updatedAt", FieldValue.serverTimestamp())
                }
            ).await()
        } else {
            vaultRef.set(payload).await()
        }

        db.collection("users").document(uid).update(
            mapOf(
                "recoveryVaultId" to sealed.vaultId,
                "recoveryType" to sealed.recoveryType,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        val oldId = previousVaultId.trim().uppercase()
        if (oldId.length >= 6 && oldId != sealed.vaultId) {
            try {
                db.collection("recoveryVaults").document(oldId).delete().await()
            } catch (_: Exception) {
                // Non-fatal if old vault was already deleted
            }
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "recoveryVaults/${sealed.vaultId}")
        Result.failure(e)
    }

    suspend fun getRecoveryVault(vaultId: String): Result<RecoveryVaultDocument?> = try {
        requireUserId()
        val snap = db.collection("recoveryVaults").document(vaultId).get().await()
        val doc = if (snap.exists()) {
            snap.toObject(RecoveryVaultDocument::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        } else null
        Result.success(doc)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.GET, "recoveryVaults/$vaultId")
        Result.failure(e)
    }

    suspend fun deleteRecoveryVault(uid: String, vaultId: String): Result<Unit> = try {
        val currentUid = requireUserId()
        check(currentUid == uid)
        if (vaultId.length >= 6) {
            try {
                db.collection("recoveryVaults").document(vaultId).delete().await()
            } catch (_: Exception) {
                // Continue clearing local metadata if vault already gone
            }
        }
        db.collection("users").document(uid).update(
            mapOf(
                "recoveryVaultId" to "",
                "recoveryType" to "",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "recoveryVaults/$vaultId")
        Result.failure(e)
    }

    suspend fun restoreRecoveredAccount(
        uid: String,
        snapshot: AccountRecoverySnapshot
    ): Result<Int> = try {
        val currentUid = requireUserId()
        check(currentUid == uid)
        updateProfile(
            uid = uid,
            displayName = snapshot.displayName,
            country = snapshot.country,
            bio = snapshot.bio,
            nativeLanguage = snapshot.nativeLanguage,
            targetLanguage = snapshot.targetLanguage,
            interests = snapshot.interests,
            discoverable = true,
            locationOnlyPosts = snapshot.locationOnlyPosts,
            themePreset = snapshot.themePreset,
            darkMode = snapshot.darkMode,
            notificationsEnabled = snapshot.notificationsEnabled
        ).getOrThrow()

        val existingPhrases = db.collection("users").document(uid)
            .collection("savedPhrases").get().await()
            .toObjects(SavedPhrase::class.java)
            .map { "${it.englishText.lowercase()}|${it.targetLanguage.lowercase()}" }
            .toSet()

        var restoredCount = 0
        for (p in snapshot.savedPhrases.take(30)) {
            val key = "${p.englishText.lowercase()}|${p.targetLanguage.lowercase()}"
            if (key !in existingPhrases) {
                savePhrase(uid, p.englishText, p.translatedText, p.targetLanguage, p.phoneticHint)
                restoredCount++
            }
        }

        logActivity(
            uid = uid,
            type = "MATCH",
            title = "Account Recovered",
            summary = "Profile, preferences & $restoredCount saved phrase(s) restored securely."
        )
        Result.success(restoredCount)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
        Result.failure(e)
    }

    // --- Account / Personal Data Deletion (Play Policy & Privacy Compliance) ---
    // Note: userModeration records are intentionally retained (non-deletable) so active 1-week bans cannot be evaded.
    suspend fun deleteUserAccountData(uid: String): Result<Unit> = try {
        val currentUid = requireUserId()
        check(currentUid == uid) { "Signed-in user mismatch" }

        val userSnap = db.collection("users").document(uid).get().await()
        val vaultId = userSnap.getString("recoveryVaultId").orEmpty()
        if (vaultId.length >= 6) {
            try {
                db.collection("recoveryVaults").document(vaultId).delete().await()
            } catch (_: Exception) {
                // Non-fatal
            }
        }

        val phrases = db.collection("users").document(uid).collection("savedPhrases").get().await()
        for (doc in phrases.documents) {
            doc.reference.delete().await()
        }
        val savedProfiles = db.collection("users").document(uid).collection("savedProfiles").get().await()
        for (doc in savedProfiles.documents) {
            doc.reference.delete().await()
        }
        val savedPosts = db.collection("users").document(uid).collection("savedPosts").get().await()
        for (doc in savedPosts.documents) {
            doc.reference.delete().await()
        }
        val friends = db.collection("users").document(uid).collection("friends").get().await()
        for (doc in friends.documents) {
            doc.reference.delete().await()
        }
        val activity = db.collection("users").document(uid).collection("recentActivity").get().await()
        for (doc in activity.documents) {
            doc.reference.delete().await()
        }
        val ownPosts = db.collection("communityPosts")
            .whereEqualTo("authorId", uid)
            .get()
            .await()
        for (doc in ownPosts.documents) {
            doc.reference.delete().await()
        }
        db.collection("userKeys").document(uid).delete().await()
        db.collection("publicProfiles").document(uid).delete().await()
        db.collection("users").document(uid).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "users/$uid")
        Result.failure(e)
    }

    // --- Idempotent Starter Public Rooms & Curated Art ---
    private suspend fun seedStarterRoomsAndGalleryIfNeeded(uid: String, userName: String) {
        try {
            val existingRooms = db.collection("chatRooms")
                .whereEqualTo("discoverable", true)
                .limit(1)
                .get()
                .await()
            if (existingRooms.isEmpty) {
                val starters = listOf(
                    Triple("native_spanish_cafe", "Spanish Cafe Lounge", "Spanish" to "NATIVE"),
                    Triple("native_japanese_travel", "Japanese Travel & Kyoto", "Japanese" to "NATIVE"),
                    Triple("native_french_cinema", "French Cinema Club", "French" to "NATIVE"),
                    Triple("study_video_global", "Global Study Video Table", "Spanish" to "STUDY_VIDEO"),
                    Triple("study_video_japanese", "1:1 Japanese Speaking Table", "Japanese" to "STUDY_VIDEO")
                )
                for ((id, title, meta) in starters) {
                    val (lang, type) = meta
                    val roomRef = db.collection("chatRooms").document(id)
                    val welcomeMsg = when (id) {
                        "native_spanish_cafe" -> "Welcome! Share your favorite coffee order in English and tap translate."
                        "native_japanese_travel" -> "Let's practice polite travel phrases for Kyoto and Tokyo!"
                        "native_french_cinema" -> "Tell us about a film that made you smile recently."
                        "study_video_global" -> "Free video exchange room — join solo or with peers anytime."
                        else -> "Friendly 1:1 pronunciation & speaking video room."
                    }
                    roomRef.set(
                        mapOf(
                            "title" to title,
                            "roomType" to type,
                            "language" to lang,
                            "topic" to welcomeMsg,
                            "createdBy" to uid,
                            "memberUids" to listOf(uid),
                            "discoverable" to true,
                            "lastMessage" to welcomeMsg,
                            "lastSenderName" to "LinguaLink Host",
                            "videoActiveCount" to if (type == "STUDY_VIDEO") 2 else 0,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            val existingPosts = db.collection("communityPosts")
                .whereEqualTo("publicVisible", true)
                .limit(1)
                .get()
                .await()
            if (existingPosts.isEmpty) {
                db.collection("communityPosts").document("writing_welcome_global").set(
                    mapOf(
                        "authorId" to uid,
                        "authorName" to "LinguaLink Global",
                        "authorLang" to "English",
                        "caption" to "Welcome to the open global feed! Write thoughts, travel notes, or daily practice sentences in English — everyone can read, translate, and connect for free.",
                        "translatedCaption" to "¡Bienvenido al muro global abierto! Escribe ideas y notas de viaje para practicar idiomas juntos.",
                        "mediaType" to "TEXT",
                        "authorLocation" to "Global",
                        "locationScope" to "GLOBAL",
                        "locationKey" to "global",
                        "likesCount" to 0,
                        "likedByUids" to emptyList<String>(),
                        "reportCount" to 0,
                        "reported" to false,
                        "publicVisible" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                db.collection("communityPosts").document("writing_coffee_notes").set(
                    mapOf(
                        "authorId" to uid,
                        "authorName" to userName.ifBlank { "Global Learner" },
                        "authorLang" to "French",
                        "caption" to "Today's mini writing prompt: What is the coziest place in your city to read or practice a new language?",
                        "translatedCaption" to "Quel est l'endroit le plus chaleureux de votre ville pour lire ou pratiquer une nouvelle langue ?",
                        "mediaType" to "TEXT",
                        "authorLocation" to "Global",
                        "locationScope" to "GLOBAL",
                        "locationKey" to "global",
                        "likesCount" to 0,
                        "likedByUids" to emptyList<String>(),
                        "reportCount" to 0,
                        "reported" to false,
                        "publicVisible" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                db.collection("communityPosts").document("showcase_kyoto_art").set(
                    mapOf(
                        "authorId" to uid,
                        "authorName" to userName.ifBlank { "LinguaLink Gallery" },
                        "authorLang" to "Japanese",
                        "caption" to "Spring lanterns glowing along a calm Kyoto canal — share your own art and photos for free!",
                        "translatedCaption" to "京都の穏やかな運河沿いに灯る春の提灯",
                        "mediaType" to "ART",
                        "drawableKey" to "art_showcase_1",
                        "authorLocation" to "Kyoto, Japan",
                        "locationScope" to "GLOBAL",
                        "locationKey" to "global",
                        "likesCount" to 0,
                        "likedByUids" to emptyList<String>(),
                        "reportCount" to 0,
                        "reported" to false,
                        "publicVisible" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                db.collection("communityPosts").document("showcase_cafe_moment").set(
                    mapOf(
                        "authorId" to uid,
                        "authorName" to "LinguaLink Community",
                        "authorLang" to "Spanish",
                        "caption" to "Golden hour study table where learners trade stories across six languages.",
                        "translatedCaption" to "Mesa de estudio al atardecer donde compartimos historias en seis idiomas.",
                        "mediaType" to "PHOTO",
                        "drawableKey" to "video_room_art",
                        "authorLocation" to "Madrid, Spain",
                        "locationScope" to "GLOBAL",
                        "locationKey" to "global",
                        "likesCount" to 0,
                        "likedByUids" to emptyList<String>(),
                        "reportCount" to 0,
                        "reported" to false,
                        "publicVisible" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Starter seed skipped: ${e.message}")
        }
    }
}
