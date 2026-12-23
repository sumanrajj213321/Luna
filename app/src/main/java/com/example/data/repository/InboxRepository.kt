package com.example.data.repository



import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.Conversation
import com.example.data.model.DirectMessage
import com.example.data.model.GiftCatalogItem
import com.example.data.model.LevelProgression
import com.example.data.model.UserProfile
import com.example.data.remote.AppDataClient
import com.google.firebase.Timestamp
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.tasks.await

private fun familyGiftExpFieldsInbox(family: com.google.firebase.firestore.DocumentSnapshot, coinCost: Long, giftId: String): Map<String, Any> {
    val requirements = listOf(80000L,160000L,300000L,600000L,1000000L,1400000L,1800000L,2400000L,3100000L,4000000L,5100000L,6500000L,8200000L,10400000L,13100000L,16500000L,20700000L,26000000L,32600000L,40800000L,51100000L,64000000L,80100000L,100200000L,125400000L,156800000L,196100000L,245200000L,306600000L)
    val oldTotal = family.getLong("familyExpTotal") ?: 0L
    val oldRemainder = family.getLong("familyExpRemainderCoins") ?: 0L
    val accumulated = oldRemainder + coinCost
    val total = oldTotal + accumulated / 10L
    var remaining = total
    var level = 1
    requirements.forEach { required -> if (remaining >= required && level < 30) { remaining -= required; level++ } }
    val required = if (level >= 30) 0L else requirements[level - 1]
    return mapOf("familyExpTotal" to total, "familyExpRemainderCoins" to accumulated % 10L,
        "familyLevel" to level, "familyLevelExp" to remaining, "familyLevelRequiredExp" to required,
        "lastFamilyGiftTransactionId" to giftId, "updatedAt" to FieldValue.serverTimestamp())
}


class InboxRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val appContext: Context? = null,
    private val appDataClient: AppDataClient = AppDataClient()
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        Firebase.auth,
        context.applicationContext
    )

    private fun encodeChatImage(uriString: String): String {
        val context = appContext ?: error("Image sending needs an application context. Please reopen the app and try again.")
        val uri = Uri.parse(uriString)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            ?: error("Could not read the selected image.")
        require(bounds.outWidth > 0 && bounds.outHeight > 0) { "Selected file is not a valid image." }
        var sample = 1
        while (bounds.outWidth / sample > 1280 || bounds.outHeight / sample > 1280) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        var bitmap = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            ?: error("Could not decode the selected image.")
        try {
            repeat(8) {
                val output = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, 78, output)
                val bytes = output.toByteArray()
                if (bytes.size <= 600 * 1024) return Base64.encodeToString(bytes, Base64.NO_WRAP)
                val next = Bitmap.createScaledBitmap(bitmap, (bitmap.width * 0.8f).toInt().coerceAtLeast(1), (bitmap.height * 0.8f).toInt().coerceAtLeast(1), true)
                if (next !== bitmap) bitmap.recycle()
                bitmap = next
            }
            error("This image is too large to save safely. Please choose a smaller image.")
        } finally {
            if (!bitmap.isRecycled) bitmap.recycle()
        }
    }

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun conversationIdFor(uidA: String, uidB: String): String {
        val sorted = listOf(uidA, uidB).sorted()
        return "${sorted[0]}_${sorted[1]}"
    }

    fun observeConversations(userId: String): Flow<List<Conversation>> =
        db.collection("conversations")
            .whereArrayContains("participantIds", userId)
            .orderBy("updatedAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .limit(50)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }

    private data class MessagePageSession(
        val messages: MutableStateFlow<List<DirectMessage>> = MutableStateFlow(emptyList()),
        val pageMutex: Mutex = Mutex(),
        @Volatile var oldestLoadedDocument: DocumentSnapshot? = null,
        @Volatile var d1Before: String? = null,
        @Volatile var d1PagingStarted: Boolean = false,
        @Volatile var initialPageLoaded: Boolean = false,
        @Volatile var reachedBeginning: Boolean = false
    )

    // Keep loaded pages in memory while this repository is alive. Firestore's
    // Android local persistence supplies the disk cache across app restarts.
    private val messageSessions = ConcurrentHashMap<String, MessagePageSession>()

    private fun messageSession(conversationId: String): MessagePageSession =
        messageSessions.getOrPut(conversationId) { MessagePageSession() }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeMessages(conversationId: String): Flow<List<DirectMessage>> = callbackFlow {
        val session = messageSession(conversationId)
        val stateJob = launch {
            session.messages.collect { trySend(it).isSuccess }
        }
        val registration = db.collection("conversations").document(conversationId)
            .collection("messages")
            .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .limit(10)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) return@addSnapshotListener
                val newest = snapshot.documents
                if (!session.initialPageLoaded) {
                    session.oldestLoadedDocument = newest.lastOrNull()
                    session.initialPageLoaded = true
                    session.reachedBeginning = newest.size < 10
                }
                val incoming = snapshot.toObjects(
                    DirectMessage::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                session.messages.value = (session.messages.value + incoming)
                    .associateBy { it.id }
                    .values
                    .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
            }
        awaitClose {
            stateJob.cancel()
            registration.remove()
        }
    }

    private fun parseD1Message(item: JSONObject): DirectMessage {
        val data = item.optJSONObject("data") ?: JSONObject()
        val participants = data.optJSONArray("participantIds").toStringList()
        val deletedFor = data.optJSONArray("deletedFor").toStringList()
        val createdAtText = data.optString("createdAt").takeIf { it.isNotBlank() && it != "null" }
        val createdAt = createdAtText?.let { value ->
            try {
                val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                    isLenient = false
                }
                Timestamp(parser.parse(value) ?: return@let null)
            } catch (_: Exception) {
                try {
                    val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                        timeZone = TimeZone.getTimeZone("UTC")
                        isLenient = false
                    }
                    Timestamp(parser.parse(value) ?: return@let null)
                } catch (_: Exception) { null }
            }
        }
        return DirectMessage(
            id = item.optString("id"),
            participantIds = participants,
            senderId = data.optString("senderId"),
            senderName = data.optString("senderName"),
            senderAvatarUrl = data.optString("senderAvatarUrl"),
            senderGender = data.optString("senderGender", "UNSPECIFIED"),
            type = data.optString("type", "TEXT"),
            text = data.optString("text"),
            imageUri = data.optString("imageUri"),
            imageData = data.optString("imageData"),
            giftId = data.optString("giftId"),
            giftName = data.optString("giftName"),
            giftEmoji = data.optString("giftEmoji"),
            giftCoins = data.optLong("giftCoins"),
            giftQuantity = data.optLong("giftQuantity", 1L),
            recipientId = data.optString("recipientId"),
            recipientName = data.optString("recipientName"),
            read = data.optBoolean("read"),
            deletedFor = deletedFor,
            recalled = data.optBoolean("recalled"),
            replyToId = data.optString("replyToId"),
            replyToSenderId = data.optString("replyToSenderId"),
            replyToSenderName = data.optString("replyToSenderName"),
            replyToText = data.optString("replyToText"),
            voiceData = data.optString("voiceData"),
            voiceDurationMs = data.optLong("voiceDurationMs"),
            createdAt = createdAt
        )
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return buildList {
            for (index in 0 until length()) {
                val value = optString(index)
                if (value.isNotBlank() && value != "null") add(value)
            }
        }
    }

    /** Fetch the next 10 older messages from D1, falling back to Firestore if needed. */
    suspend fun loadOlderMessages(conversationId: String): Boolean {
        val session = messageSession(conversationId)
        return session.pageMutex.withLock {
            if (session.reachedBeginning) return@withLock false
            var waitCount = 0
            while (!session.initialPageLoaded && waitCount < 40) {
                kotlinx.coroutines.delay(50L)
                waitCount++
            }
            val firestoreCursor = session.oldestLoadedDocument ?: return@withLock false
            val before = if (session.d1PagingStarted) session.d1Before else firestoreCursor.id

            try {
                val response = appDataClient.getMessages(conversationId, limit = 10, before = before)
                if (response.isSuccessful) {
                    val payload = response.body()?.string()?.let(::JSONObject)
                        ?: throw IllegalStateException("D1 returned an empty inbox page")
                    val rows = payload.optJSONArray("messages") ?: JSONArray()
                    val older = buildList {
                        for (index in 0 until rows.length()) {
                            add(parseD1Message(rows.getJSONObject(index)))
                        }
                    }
                    if (older.isNotEmpty()) {
                        session.messages.value = (session.messages.value + older)
                            .associateBy { it.id }.values
                            .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                    }
                    session.d1PagingStarted = true
                    session.d1Before = payload.optString("nextBefore").takeIf { it.isNotBlank() && it != "null" }
                    session.reachedBeginning = !payload.optBoolean("hasMore") || older.isEmpty()
                    return@withLock older.isNotEmpty()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Keep the established Firestore path as a safe fallback during migration.
            }

            val page = db.collection("conversations").document(conversationId)
                .collection("messages")
                .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .startAfter(firestoreCursor)
                .limit(10)
                .get()
                .await()
            if (page.documents.isEmpty()) {
                session.reachedBeginning = true
                return@withLock false
            }
            val older = page.toObjects(
                DirectMessage::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            session.oldestLoadedDocument = page.documents.lastOrNull()
            session.reachedBeginning = page.documents.size < 10
            session.messages.value = (session.messages.value + older)
                .associateBy { it.id }.values
                .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
            true
        }
    }

    suspend fun getOrCreateConversation(
        currentUser: UserProfile,
        peer: UserProfile
    ): Result<String> {
        val convId = conversationIdFor(currentUser.userId, peer.userId)
        val path = "conversations/$convId"
        return try {
            val uid = requireUserId()
            check(uid == currentUser.userId && uid != peer.userId)
            val convRef = db.collection("conversations").document(convId)
            val snap = convRef.get().await()
            if (!snap.exists()) {
                convRef.set(
                    mapOf(
                        "conversationType" to "DIRECT",
                        "groupName" to "",
                        "groupAvatarUrl" to "",
                        "ownerId" to "",
                        "adminIds" to emptyList<String>(),
                        "participantIds" to listOf(uid, peer.userId).sorted(),
                        "participantNames" to mapOf(uid to currentUser.username, peer.userId to peer.username),
                        "participantAvatars" to mapOf(uid to currentUser.avatarUrl, peer.userId to peer.avatarUrl),
                        "lastMessage" to "Conversation started",
                        "lastSenderId" to uid,
                        "unreadBy" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(convId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun createGroupConversation(
        creator: UserProfile,
        groupName: String,
        groupAvatarUrl: String,
        members: List<UserProfile>
    ): Result<String> {
        val convRef = db.collection("conversations").document()
        val path = convRef.path
        return try {
            val uid = requireUserId()
            check(uid == creator.userId)
            val cleanName = groupName.trim().take(60)
            require(cleanName.length >= 2) { "Group name must be at least 2 characters." }
            val allParticipants = (listOf(creator) + members).distinctBy { it.userId }.take(50)
            require(allParticipants.size >= 2) { "Select at least 1 following user to create a group." }

            val participantIds = allParticipants.map { it.userId }
            val participantNames = allParticipants.associate { it.userId to it.username }
            val participantAvatars = allParticipants.associate { it.userId to it.avatarUrl }
            val recipientIds = participantIds.filter { it != uid }
            val createdMsg = "${creator.username} created group \"$cleanName\""

            val batch = db.batch()
            batch.set(
                convRef,
                mapOf(
                    "conversationType" to "GROUP",
                    "groupName" to cleanName,
                    "groupAvatarUrl" to groupAvatarUrl.take(500),
                    "ownerId" to uid,
                    "adminIds" to listOf(uid),
                    "participantIds" to participantIds,
                    "participantNames" to participantNames,
                    "participantAvatars" to participantAvatars,
                    "lastMessage" to createdMsg,
                    "lastSenderId" to uid,
                    "unreadBy" to recipientIds,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                convRef.collection("messages").document(),
                mapOf(
                    "participantIds" to participantIds,
                    "senderId" to uid,
                    "senderName" to creator.username,
                    "senderAvatarUrl" to creator.avatarUrl,
                    "senderGender" to creator.gender,
                    "type" to "SYSTEM",
                    "text" to createdMsg,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            // Commit the group and its welcome message first. Notifications are
            // best-effort so a notification-rule failure cannot cancel group creation.
            batch.commit().await()
            recipientIds.take(45).forEach { targetId ->
                try {
                    db.collection("notifications").document().set(
                        mapOf(
                            "recipientId" to targetId,
                            "senderId" to uid,
                            "senderName" to creator.username.take(60),
                            "type" to "MESSAGE",
                            "title" to cleanName,
                            "body" to "${creator.username.take(60)} added you to group ${cleanName}".take(240),
                            "targetId" to convRef.id,
                            "read" to false,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } catch (_: Exception) {
                    // Group membership is already saved; inbox notification can be retried later.
                }
            }
            Result.success(convRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        conversation: Conversation,
        sender: UserProfile,
        text: String,
        imageUri: String? = null,
        replyTo: DirectMessage? = null
    ): Result<Unit> {
        val path = "conversations/${conversation.id}/messages"
        return try {
            val uid = requireUserId()
            check(uid == sender.userId)
            val cleanText = text.trim().take(1000)
            val isImage = !imageUri.isNullOrBlank()
            require(cleanText.isNotEmpty() || isImage) { "Enter a message or pick an image." }

            val convRef = db.collection("conversations").document(conversation.id)
            require(uid in conversation.participantIds) { "You are not a member of this conversation." }
            val msgRef = convRef.collection("messages").document()
            val preview = if (isImage && cleanText.isEmpty()) "[Photo]" else cleanText.take(120)
            val recipients = conversation.participantIds.filter { it != uid }.take(49)

            // Store a compressed JPEG payload in the message document itself.
            // This uses Firestore only, so no Firebase Storage upgrade is required.
            val storedImageData = imageUri?.takeIf { it.isNotBlank() && !it.startsWith("https://") && !it.startsWith("http://") }
                ?.let(::encodeChatImage)
            val storedImageUrl = imageUri?.takeIf { it.startsWith("https://") || it.startsWith("http://") }

            val updatedNames = conversation.participantNames.toMutableMap().apply {
                put(uid, sender.username)
            }
            val updatedAvatars = conversation.participantAvatars.toMutableMap().apply {
                put(uid, sender.avatarUrl)
            }

            val batch = db.batch()
            val msgPayload = mutableMapOf<String, Any>(
                "participantIds" to conversation.participantIds,
                "senderId" to uid,
                "senderName" to sender.username,
                "senderAvatarUrl" to sender.avatarUrl,
                "senderGender" to sender.gender,
                "type" to if (isImage) "IMAGE" else "TEXT",
                "text" to cleanText,
                "read" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (replyTo != null) {
                require(replyTo.id.isNotBlank() && replyTo.senderId in conversation.participantIds) {
                    "The message you are replying to is no longer available."
                }
                msgPayload["replyToId"] = replyTo.id
                msgPayload["replyToSenderId"] = replyTo.senderId
                msgPayload["replyToSenderName"] = replyTo.senderName.take(80)
                msgPayload["replyToText"] = when {
                    replyTo.recalled -> "Message recalled"
                    replyTo.type == "IMAGE" -> "Photo"
                    replyTo.type == "VOICE" -> "Voice note"
                    else -> replyTo.text.take(180)
                }
            }
            if (!storedImageUrl.isNullOrBlank()) msgPayload["imageUri"] = storedImageUrl.take(600)
            if (!storedImageData.isNullOrBlank()) msgPayload["imageData"] = storedImageData
            batch.set(msgRef, msgPayload)
            batch.update(
                convRef,
                mapOf(
                    "participantNames" to updatedNames,
                    "participantAvatars" to updatedAvatars,
                    "lastMessage" to if (conversation.isGroupChat) "${sender.username}: $preview".take(400) else preview,
                    "lastSenderId" to uid,
                    "unreadBy" to recipients,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            recipients.take(25).forEach { targetId ->
                batch.set(
                    db.collection("notifications").document(),
                    mapOf(
                        "recipientId" to targetId,
                        "senderId" to uid,
                        "senderName" to sender.username,
                        "type" to "MESSAGE",
                        "title" to if (conversation.isGroupChat) {
                            "${conversation.groupName.ifBlank { "Group" }} · ${sender.username}".take(100)
                        } else {
                            sender.username.take(100)
                        },
                        "body" to preview.take(240),
                        "targetId" to conversation.id,
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMessageForMe(conversationId: String, messageId: String): Result<Unit> = runCatching {
        val uid = requireUserId()
        val ref = db.collection("conversations").document(conversationId).collection("messages").document(messageId)
        db.runTransaction { tx ->
            val snap = tx.get(ref)
            check(snap.exists()) { "Message no longer exists." }
            check((snap.get("participantIds") as? List<*>)?.contains(uid) == true) { "You cannot access this message." }
            tx.update(ref, "deletedFor", FieldValue.arrayUnion(uid))
        }.await()
    }

    suspend fun recallMessage(conversationId: String, messageId: String): Result<Unit> = runCatching {
        val uid = requireUserId()
        val ref = db.collection("conversations").document(conversationId).collection("messages").document(messageId)
        db.runTransaction { tx ->
            val snap = tx.get(ref)
            check(snap.exists()) { "Message no longer exists." }
            check(snap.getString("senderId") == uid) { "You can recall only your own messages." }
            check(snap.getBoolean("recalled") != true) { "Message is already recalled." }
            val created = snap.getTimestamp("createdAt") ?: error("Message timestamp is unavailable.")
            check(System.currentTimeMillis() - created.toDate().time <= 180_000L) { "Messages can be recalled only within 3 minutes." }
            tx.update(ref, mapOf("recalled" to true, "text" to "Message recalled", "imageData" to "", "imageUri" to "", "voiceData" to ""))
        }.await()
    }

    suspend fun sendInboxGift(
        conversation: Conversation,
        sender: UserProfile,
        gift: GiftCatalogItem,
        quantity: Long = 1L
    ): Result<Unit> {
        val path = "conversations/${conversation.id}/messages"
        return try {
            val uid = requireUserId()
            check(uid == sender.userId)
            require(!conversation.isGroupChat) { "Gifts are currently available in direct chats only." }
            val recipientId = conversation.participantIds.firstOrNull { it != uid }
                ?: throw IllegalArgumentException("Recipient not found.")
            val recipientName = conversation.participantNames[recipientId].orEmpty().ifBlank { "VibeUser" }
            val safeQty = quantity.coerceIn(1L, 999L)
            require(gift.coinCost > 0L && gift.coinCost <= Long.MAX_VALUE / safeQty) { "Invalid gift price." }
            val totalCost = gift.coinCost * safeQty
            val senderRef = db.collection("users").document(uid)
            val recipientRef = db.collection("users").document(recipientId)
            val conversationRef = db.collection("conversations").document(conversation.id)
            val messageRef = conversationRef.collection("messages").document()
            val giftRef = db.collection("gift_transactions").document()
            val notificationRef = db.collection("notifications").document()

            db.runTransaction { tx ->
                val senderSnap = tx.get(senderRef)
                val recipientSnap = tx.get(recipientRef)
                val conversationSnap = tx.get(conversationRef)
                val senderFamilyRef = db.collection("users").document(uid).collection("family").document("current")
                val senderFamily = tx.get(senderFamilyRef)
                val familyId = senderFamily.getString("familyId").orEmpty()

                // Recipient family/current is private to the recipient. Use the
                // signed-in-readable family memberIds projection instead of
                // attempting a cross-user read that aborts the gift transaction.
                val candidateFamilyRef = familyId.takeIf { it.isNotBlank() }
                    ?.let { db.collection("families").document(it) }
                val candidateFamilySnap = candidateFamilyRef?.let { tx.get(it) }
                val familyMemberIds = candidateFamilySnap?.get("memberIds") as? List<*> ?: emptyList<Any>()
                val familyRef = if (candidateFamilySnap?.exists() == true && recipientId in familyMemberIds) {
                    candidateFamilyRef
                } else {
                    null
                }
                val familySnap = if (familyRef != null) candidateFamilySnap else null
                check(senderSnap.exists() && recipientSnap.exists() && conversationSnap.exists()) {
                    "Chat or recipient profile is unavailable."
                }
                val participants = conversationSnap.get("participantIds") as? List<*>
                check(participants != null && participants.contains(uid) && participants.contains(recipientId)) {
                    "You are no longer a member of this chat."
                }
                val liveCoins = senderSnap.getLong("coinBalance") ?: sender.coinBalance
                require(liveCoins >= totalCost) { "Not enough coins. Need $totalCost coins." }
                val senderXp = senderSnap.getLong("xp") ?: sender.xp
                val recipientXp = recipientSnap.getLong("xp") ?: 0L
                val senderNewXp = senderXp + totalCost / 5L
                val recipientNewXp = recipientXp + totalCost / 5L
                tx.update(senderRef, mapOf(
                    "coinBalance" to (liveCoins - totalCost),
                    "totalGiftsSent" to ((senderSnap.getLong("totalGiftsSent") ?: 0L) + safeQty),
                    "totalGiftCoinsSent" to ((senderSnap.getLong("totalGiftCoinsSent") ?: 0L) + totalCost),
                    "xp" to senderNewXp,
                    "level" to LevelProgression.levelForXp(senderNewXp),
                    "lastGiftTransactionId" to giftRef.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                ))
                tx.update(recipientRef, mapOf(
                    "totalGiftsReceived" to ((recipientSnap.getLong("totalGiftsReceived") ?: 0L) + safeQty),
                    "totalGiftCoinsReceived" to ((recipientSnap.getLong("totalGiftCoinsReceived") ?: 0L) + totalCost),
                    "xp" to recipientNewXp,
                    "level" to LevelProgression.levelForXp(recipientNewXp),
                    "lastGiftTransactionId" to giftRef.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                ))
                val giftLabel = if (safeQty > 1L) "${safeQty}x " else ""
                val messageText = "Sent $giftLabel${gift.name} to $recipientName!"
                if (familyRef != null && familySnap != null && familySnap.exists()) tx.update(familyRef, familyGiftExpFieldsInbox(familySnap, totalCost, giftRef.id))
                tx.set(giftRef, mapOf(
                    "senderId" to uid,
                    "senderName" to sender.username,
                    "recipientId" to recipientId,
                    "recipientName" to recipientName,
                    "roomId" to "",
                    "giftId" to gift.id,
                    "giftName" to "${giftLabel}${gift.name}",
                    "coinCost" to totalCost,
                    "quantity" to safeQty,
                    "participantIds" to listOf(uid, recipientId),
                    "createdAt" to FieldValue.serverTimestamp()
                ).toMutableMap().apply { if (familyRef != null) { put("familyId", familyId); put("source", "INBOX") } })
                // Sakura Kiss activates the recipient's 24-hour profile effect for Inbox gifts too.
                if (gift.id == "gift_blue_sakura_kiss") {
                    tx.set(
                        recipientRef.collection("profile_effects").document("sakura_kiss"),
                        mapOf(
                            "effectId" to "sakura_kiss",
                            "giftId" to "gift_blue_sakura_kiss",
                            "giftTransactionId" to giftRef.id,
                            "activatedAt" to FieldValue.serverTimestamp(),
                            "senderId" to uid
                        )
                    )
                }
                tx.set(messageRef, mapOf(
                    "participantIds" to conversation.participantIds,
                    "senderId" to uid,
                    "senderName" to sender.username,
                    "senderAvatarUrl" to sender.avatarUrl,
                    "senderGender" to sender.gender,
                    "type" to "GIFT",
                    "text" to messageText,
                    "giftId" to gift.id,
                    "giftName" to gift.name,
                    "giftEmoji" to gift.emoji,
                    "giftCoins" to totalCost,
                    "giftQuantity" to safeQty,
                    "recipientId" to recipientId,
                    "recipientName" to recipientName,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                ))
                tx.update(conversationRef, mapOf(
                    "lastMessage" to messageText.take(120),
                    "lastSenderId" to uid,
                    "unreadBy" to listOf(recipientId),
                    "updatedAt" to FieldValue.serverTimestamp()
                ))
                tx.set(notificationRef, mapOf(
                    "recipientId" to recipientId,
                    "senderId" to uid,
                    "senderName" to sender.username.take(60),
                    "type" to "MESSAGE",
                    "title" to "You received a gift",
                    "body" to messageText.take(240),
                    "targetId" to conversation.id,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                ))
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addGroupMembers(
        conversation: Conversation,
        actor: UserProfile,
        newMembers: List<UserProfile>
    ): Result<Unit> {
        val path = "conversations/${conversation.id}"
        return try {
            val uid = requireUserId()
            check(conversation.isGroupChat)
            check(conversation.ownerId == uid || uid in conversation.adminIds) {
                "Only group admins can add members."
            }
            val fresh = newMembers.filter { it.userId !in conversation.participantIds }
            if (fresh.isEmpty()) return Result.success(Unit)

            val convRef = db.collection("conversations").document(conversation.id)
            val nextIds = (conversation.participantIds + fresh.map { it.userId }).distinct().take(50)
            val nextNames = conversation.participantNames.toMutableMap().apply {
                fresh.forEach { put(it.userId, it.username) }
            }
            val nextAvatars = conversation.participantAvatars.toMutableMap().apply {
                fresh.forEach { put(it.userId, it.avatarUrl) }
            }
            val notice = "${actor.username} added ${fresh.joinToString { it.username }}".take(400)
            val batch = db.batch()
            batch.update(
                convRef,
                mapOf(
                    "participantIds" to nextIds,
                    "participantNames" to nextNames,
                    "participantAvatars" to nextAvatars,
                    "lastMessage" to notice,
                    "lastSenderId" to uid,
                    "unreadBy" to nextIds.filter { it != uid },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                convRef.collection("messages").document(),
                mapOf(
                    "participantIds" to nextIds,
                    "senderId" to uid,
                    "senderName" to actor.username,
                    "senderAvatarUrl" to actor.avatarUrl,
                    "senderGender" to actor.gender,
                    "type" to "SYSTEM",
                    "text" to notice,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeGroupMember(
        conversation: Conversation,
        actor: UserProfile,
        targetUserId: String
    ): Result<Unit> {
        val path = "conversations/${conversation.id}"
        return try {
            val uid = requireUserId()
            check(conversation.isGroupChat)
            check(conversation.ownerId == uid || uid in conversation.adminIds) {
                "Only group admins can remove members."
            }
            require(targetUserId != conversation.ownerId && targetUserId != uid) {
                "Use Leave Group to exit yourself, and the group owner cannot be removed."
            }
            val targetName = conversation.participantNames[targetUserId] ?: "Member"
            val nextIds = conversation.participantIds.filter { it != targetUserId }
            val nextAdmins = conversation.adminIds.filter { it != targetUserId }
            val nextNames = conversation.participantNames.toMutableMap().apply { remove(targetUserId) }
            val nextAvatars = conversation.participantAvatars.toMutableMap().apply { remove(targetUserId) }
            val notice = "${actor.username} removed $targetName".take(400)

            val convRef = db.collection("conversations").document(conversation.id)
            val batch = db.batch()
            batch.update(
                convRef,
                mapOf(
                    "participantIds" to nextIds,
                    "participantNames" to nextNames,
                    "participantAvatars" to nextAvatars,
                    "adminIds" to nextAdmins,
                    "lastMessage" to notice,
                    "lastSenderId" to uid,
                    "unreadBy" to nextIds.filter { it != uid },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                convRef.collection("messages").document(),
                mapOf(
                    "participantIds" to nextIds,
                    "senderId" to uid,
                    "senderName" to actor.username,
                    "senderAvatarUrl" to actor.avatarUrl,
                    "senderGender" to actor.gender,
                    "type" to "SYSTEM",
                    "text" to notice,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateGroupDetails(
        conversation: Conversation,
        groupName: String,
        groupAvatarUrl: String
    ): Result<Unit> {
        val path = "conversations/${conversation.id}"
        return try {
            val uid = requireUserId()
            check(conversation.isGroupChat)
            check(conversation.ownerId == uid || uid in conversation.adminIds) {
                "Only group admins can edit group details."
            }
            val cleanName = groupName.trim().take(60)
            require(cleanName.length >= 2) { "Group name must be at least 2 characters." }
            db.collection("conversations").document(conversation.id).update(
                mapOf(
                    "groupName" to cleanName,
                    "groupAvatarUrl" to groupAvatarUrl.take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun leaveGroup(conversation: Conversation, user: UserProfile): Result<Unit> {
        val path = "conversations/${conversation.id}"
        return try {
            val uid = requireUserId()
            check(uid == user.userId && conversation.isGroupChat)
            val convRef = db.collection("conversations").document(conversation.id)
            db.runTransaction { tx ->
                val snap = tx.get(convRef)
                if (!snap.exists()) return@runTransaction
                val latest = snap.toObject(Conversation::class.java) ?: conversation
                val remaining = latest.participantIds.filter { it != uid }
                if (remaining.isEmpty()) {
                    tx.delete(convRef)
                } else {
                    val nextAdmins = latest.adminIds.filter { it != uid }.toMutableList()
                    val nextOwner = if (latest.ownerId == uid) {
                        val promoted = nextAdmins.firstOrNull { it in remaining } ?: remaining.first()
                        if (promoted !in nextAdmins) nextAdmins.add(promoted)
                        promoted
                    } else {
                        latest.ownerId
                    }
                    val nextNames = latest.participantNames.toMutableMap().apply { remove(uid) }
                    val nextAvatars = latest.participantAvatars.toMutableMap().apply { remove(uid) }
                    tx.update(
                        convRef,
                        mapOf(
                            "participantIds" to remaining,
                            "participantNames" to nextNames,
                            "participantAvatars" to nextAvatars,
                            "adminIds" to nextAdmins,
                            "ownerId" to nextOwner,
                            "unreadBy" to latest.unreadBy.filter { it != uid },
                            "lastMessage" to "${user.username} left the group",
                            "lastSenderId" to uid,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun togglePinConversation(userId: String, conversationId: String, pin: Boolean): Result<Unit> {
        val path = "users/$userId/private/account"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val accountRef = db.collection("users").document(uid).collection("private").document("account")
            db.runTransaction { tx ->
                val snap = tx.get(accountRef)
                @Suppress("UNCHECKED_CAST")
                val existingPins = (snap.get("pinnedConversationIds") as? List<String>) ?: emptyList()
                @Suppress("UNCHECKED_CAST")
                val existingBlocked = (snap.get("blockedUserIds") as? List<String>) ?: emptyList()
                val existingEmail = snap.getString("email") ?: (auth.currentUser?.email ?: "")
                val nextPins = if (pin) {
                    (listOf(conversationId) + existingPins.filter { it != conversationId }).take(100)
                } else {
                    existingPins.filter { it != conversationId }
                }
                tx.set(
                    accountRef,
                    mapOf(
                        "userId" to uid,
                        "email" to existingEmail,
                        "blockedUserIds" to existingBlocked,
                        "pinnedConversationIds" to nextPins,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markConversationRead(conversation: Conversation, userId: String): Result<Unit> {
        if (!conversation.unreadBy.contains(userId)) return Result.success(Unit)
        val path = "conversations/${conversation.id}"
        return try {
            requireUserId()
            db.collection("conversations").document(conversation.id).update(
                mapOf(
                    "unreadBy" to conversation.unreadBy.filter { it != userId },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
