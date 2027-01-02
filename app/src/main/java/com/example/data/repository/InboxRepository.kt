package com.example.data.repository



import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.Log
import java.io.ByteArrayOutputStream
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.Conversation
import com.example.data.model.DirectMessage
import com.example.data.model.GiftCatalogItem
import com.example.data.model.LevelProgression
import com.example.data.model.UserProfile
import com.example.service.ChatPushNotifier
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private fun familyGiftExpFieldsInbox(family: com.google.firebase.firestore.DocumentSnapshot, coinCost: Long, giftId: String): Map<String, Any> {
    val requirements = listOf(40000L,80000L,160000L,300000L,600000L,1000000L,1400000L,1800000L,2400000L,3100000L,4000000L,5100000L,6500000L,8200000L,10400000L,13100000L,16500000L,20700000L,26000000L,32600000L,40800000L,51100000L,64000000L,80100000L,100200000L,125400000L,156800000L,196100000L,245200000L,306600000L)
    val oldTotal = family.getLong("familyExpTotal") ?: 0L
    val oldRemainder = family.getLong("familyExpRemainderCoins") ?: 0L
    val accumulated = oldRemainder + coinCost
    val total = oldTotal + accumulated / 10L
    var remaining = total
    var level = 1
    requirements.forEach { required -> if (remaining >= required && level < 30) { remaining -= required; level++ } }
    val required = if (level >= 30) 0L else requirements[level - 1]
    val weekCalendar = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Asia/Kolkata")).apply {
        firstDayOfWeek = java.util.Calendar.MONDAY
        set(java.util.Calendar.DAY_OF_WEEK, java.util.Calendar.MONDAY)
    }
    val weekKey = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).apply {
        timeZone = java.util.TimeZone.getTimeZone("Asia/Kolkata")
    }.format(weekCalendar.time)
    val weeklyExp = if (family.getString("weeklyExpWeekKey") == weekKey) (family.getLong("weeklyExp") ?: 0L) else 0L
    return mapOf("familyExpTotal" to total, "familyExpRemainderCoins" to accumulated % 10L,
        "weeklyExp" to weeklyExp + accumulated / 10L, "weeklyExpWeekKey" to weekKey,
        "familyLevel" to level, "familyLevelExp" to remaining, "familyLevelRequiredExp" to required,
        "lastFamilyGiftTransactionId" to giftId, "updatedAt" to FieldValue.serverTimestamp())

}


class InboxRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val appContext: Context? = null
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
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }

    fun observeMessages(conversationId: String): Flow<List<DirectMessage>> =
        db.collection("conversations").document(conversationId).collection("messages")
            .orderBy("createdAt")
            .limitToLast(10)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(DirectMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
            }

    suspend fun loadOlderMessages(conversationId: String, oldestMessage: DirectMessage): List<DirectMessage> {
        val timestamp = oldestMessage.createdAt ?: return emptyList()
        val snapshot = db.collection("conversations").document(conversationId).collection("messages")
            .orderBy("createdAt")
            .orderBy(com.google.firebase.firestore.FieldPath.documentId())
            .endBefore(timestamp, oldestMessage.id)
            .limitToLast(10)
            .get()
            .await()
        return snapshot.toObjects(
            DirectMessage::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
        ).sortedWith(compareBy<DirectMessage> { it.createdAt?.seconds ?: Long.MAX_VALUE }
            .thenBy { it.createdAt?.nanoseconds ?: Int.MAX_VALUE })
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
        var uploadedImageRef: com.google.firebase.storage.StorageReference? = null
        return try {
            val uid = requireUserId()
            check(uid == sender.userId)
            val cleanText = text.trim().take(1000)
            val isImage = !imageUri.isNullOrBlank()
            require(cleanText.isNotEmpty() || isImage) { "Enter a message or pick an image." }

            val convRef = db.collection("conversations").document(conversation.id)
            // Always use current membership from Firestore, not a potentially stale
            // Conversation object retained by the Inbox screen.
            val latest = convRef.get().await()
            check(latest.exists()) { "This conversation no longer exists." }
            @Suppress("UNCHECKED_CAST")
            val currentParticipantIds = (latest.get("participantIds") as? List<String>)
                ?.distinct()?.take(50) ?: emptyList()
            check(uid in currentParticipantIds) { "You are no longer a member of this conversation." }

            val msgRef = convRef.collection("messages").document()
            val preview = if (isImage && cleanText.isEmpty()) "[Photo]" else cleanText.take(120)
            val recipients = currentParticipantIds.filter { it != uid }.take(49)

            // Store image bytes in Firebase Storage; Firestore stores only the URL.
            val storedImageUrl = imageUri?.takeIf { it.isNotBlank() }?.let { selected ->
                if (selected.startsWith("https://") || selected.startsWith("http://")) {
                    selected
                } else {
                    val imageRef = FirebaseStorage.getInstance().reference
                        .child("chat-images/${conversation.id}/${uid}/${msgRef.id}.jpg")
                    uploadedImageRef = imageRef
                    imageRef.putFile(Uri.parse(selected)).await()
                    imageRef.downloadUrl.await().toString()
                }
            }
            require(storedImageUrl.isNullOrBlank() || storedImageUrl.length <= 600) {
                "Image link is too long to send. Please choose another photo."
            }

            val msgPayload = mutableMapOf<String, Any>(
                "participantIds" to currentParticipantIds,
                "senderId" to uid,
                "senderName" to sender.username.take(60),
                "senderAvatarUrl" to sender.avatarUrl.take(500),
                "type" to if (isImage) "IMAGE" else "TEXT",
                "text" to cleanText,
                "chatBubbleId" to if (!isImage) sender.activeChatBubbleId.takeIf { it.isNotBlank() }.orEmpty() else "",
                "read" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (sender.gender in listOf("UNSPECIFIED", "FEMALE", "MALE", "NON_BINARY")) {
                msgPayload["senderGender"] = sender.gender
            }
            if (replyTo != null) {
                require(replyTo.id.isNotBlank() && replyTo.senderId in currentParticipantIds) {
                    "The message you are replying to is no longer available."
                }
                msgPayload["replyToId"] = replyTo.id.take(128)
                msgPayload["replyToSenderId"] = replyTo.senderId.take(128)
                msgPayload["replyToSenderName"] = replyTo.senderName.take(60)
                msgPayload["replyToText"] = when {
                    replyTo.recalled -> "Message recalled"
                    replyTo.type == "IMAGE" -> "Photo"
                    replyTo.type == "VOICE" -> "Voice note"
                    else -> replyTo.text.take(180)
                }
            }
            if (!storedImageUrl.isNullOrBlank()) msgPayload["imageUri"] = storedImageUrl

            // Commit the actual message independently. Summary or notification rule
            // failures must never roll back a successfully uploaded photo/message.
            msgRef.set(msgPayload).await()
            uploadedImageRef = null

            val names = (latest.get("participantNames") as? Map<*, *>)?.entries
                ?.mapNotNull { (k, v) -> if (k is String && v is String) k to v else null }
                ?.toMap()?.toMutableMap() ?: mutableMapOf()
            val avatars = (latest.get("participantAvatars") as? Map<*, *>)?.entries
                ?.mapNotNull { (k, v) -> if (k is String && v is String) k to v else null }
                ?.toMap()?.toMutableMap() ?: mutableMapOf()
            names[uid] = sender.username.take(60)
            avatars[uid] = sender.avatarUrl.take(500)
            try {
                convRef.update(
                    mapOf(
                        "participantNames" to names,
                        "participantAvatars" to avatars,
                        "lastMessage" to (if (conversation.isGroupChat) "${sender.username}: $preview" else preview).take(400),
                        "lastSenderId" to uid,
                        "unreadBy" to recipients,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } catch (_: Exception) {
                // Message delivery has already succeeded; summary can refresh later.
            }

            recipients.take(25).forEach { targetId ->
                try {
                    db.collection("notifications").document().set(
                        mapOf(
                            "recipientId" to targetId,
                            "senderId" to uid,
                            "senderName" to sender.username.take(60),
                            "type" to "MESSAGE",
                            "title" to if (conversation.isGroupChat) {
                                "${conversation.groupName.ifBlank { "Group" }} · ${sender.username}".take(100)
                            } else sender.username.take(100),
                            "body" to preview.take(240),
                            "targetId" to conversation.id.take(128),
                            "read" to false,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } catch (_: Exception) {
                    // Notification failure must not block the chat message.
                }
            }
            ChatPushNotifier.notify("conversation", conversation.id, msgRef.id)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            try { uploadedImageRef?.delete()?.await() } catch (_: Exception) { }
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
        quantity: Long = 1L,
        recipientIdOverride: String? = null
    ): Result<Unit> {
        val path = "conversations/${conversation.id}/messages"
        return try {
            val uid = requireUserId()
            check(uid == sender.userId)
            val recipientId = recipientIdOverride?.takeIf { it in conversation.participantIds }
                ?: conversation.participantIds.firstOrNull { it != uid }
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

            // Firestore client transactions accept document reads only; resolve
            // the recipient Family query first, then re-read that document inside
            // the transaction so EXP arithmetic uses the latest values.
            val recipientFamilyMatch = db.collection("families")
                .whereArrayContains("memberIds", recipientId)
                .limit(1).get().await().documents.firstOrNull()
            val familyRef = recipientFamilyMatch?.reference
            val familyId = recipientFamilyMatch?.id.orEmpty()

            db.runTransaction { tx ->
                val senderSnap = tx.get(senderRef)
                val recipientSnap = tx.get(recipientRef)
                val conversationSnap = tx.get(conversationRef)
                val familySnap = familyRef?.let { tx.get(it) }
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
                val senderNewXp = senderXp + totalCost / 5L
                val senderUpdates = mutableMapOf<String, Any>(
                    "coinBalance" to (liveCoins - totalCost),
                    "totalGiftsSent" to ((senderSnap.getLong("totalGiftsSent") ?: 0L) + safeQty),
                    "totalGiftCoinsSent" to ((senderSnap.getLong("totalGiftCoinsSent") ?: 0L) + totalCost),
                    "xp" to senderNewXp,
                    "level" to LevelProgression.levelForXp(senderNewXp),
                    "lastGiftTransactionId" to giftRef.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (recipientId == uid) {
                    senderUpdates["totalGiftsReceived"] = (senderSnap.getLong("totalGiftsReceived") ?: 0L) + safeQty
                    senderUpdates["totalGiftCoinsReceived"] = (senderSnap.getLong("totalGiftCoinsReceived") ?: 0L) + totalCost
                    tx.update(senderRef, senderUpdates)
                } else {
                    tx.update(senderRef, senderUpdates)
                    val recipientXp = recipientSnap.getLong("xp") ?: 0L
                    val recipientNewXp = recipientXp + totalCost / 5L
                    tx.update(recipientRef, mapOf(
                        "totalGiftsReceived" to ((recipientSnap.getLong("totalGiftsReceived") ?: 0L) + safeQty),
                        "totalGiftCoinsReceived" to ((recipientSnap.getLong("totalGiftCoinsReceived") ?: 0L) + totalCost),
                        "xp" to recipientNewXp,
                        "level" to LevelProgression.levelForXp(recipientNewXp),
                        "lastGiftTransactionId" to giftRef.id,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ))
                }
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

    suspend fun sendGifMessage(conversation: Conversation, sender: UserProfile, gifUrl: String, gifId: String, replyTo: DirectMessage? = null): Result<Unit> = runCatching {
        val uid = requireUserId()
        val authUid = auth.currentUser?.uid
        Log.i("YunaGifDiag", "GIF_START conversationId=${conversation.id} authUid=$authUid senderUid=${sender.userId} modelHasUid=${uid in conversation.participantIds}")
        require(uid == sender.userId && uid in conversation.participantIds) { "You are not a member of this conversation." }
        val safeUrl = gifUrl.trim()
        require(safeUrl.startsWith("https://") && safeUrl.length <= 600 && safeUrl.contains("giphy.com/")) { "Invalid GIF URL." }
        if (replyTo != null) {
            require(replyTo.id.isNotBlank() && replyTo.senderId in conversation.participantIds) { "The message you are replying to is no longer available." }
        }
        val convRef = db.collection("conversations").document(conversation.id)
        // The inbox model may be stale (for example after a group membership
        // change). Firestore requires message.participantIds to exactly equal
        // the current parent conversation list, including its stored ordering.
        // Read the authoritative list immediately before creating the message.
        val latestConversation = try {
            convRef.get().await()
        } catch (e: Exception) {
            throw IllegalStateException("GIF conversation read denied: ${e.localizedMessage}", e)
        }
        check(latestConversation.exists()) { "This conversation no longer exists." }
        @Suppress("UNCHECKED_CAST")
        val currentParticipantIds = (latestConversation.get("participantIds") as? List<String>)
            ?: emptyList()
        val parentHasUid = uid in currentParticipantIds
        Log.i("YunaGifDiag", "GIF_PARENT conversationId=${conversation.id} exists=${latestConversation.exists()} authUid=$authUid parentHasUid=$parentHasUid participantCount=${currentParticipantIds.size} parentUidMatch=${currentParticipantIds == conversation.participantIds}")
        check(currentParticipantIds.isNotEmpty() && currentParticipantIds.size <= 50 &&
              currentParticipantIds.all { it.isNotBlank() } && parentHasUid) {
            "You are no longer a member of this conversation."
        }
        val msgRef = convRef.collection("messages").document()
        val recipients = currentParticipantIds.filter { it != uid }.take(49)
        val data = mutableMapOf<String, Any>(
            "participantIds" to currentParticipantIds,
            "senderId" to uid,
            "senderName" to sender.username.take(60),
            "senderAvatarUrl" to sender.avatarUrl.take(500),
            "type" to "GIF",
            "text" to "",
            "gifUrl" to safeUrl,
            "gifId" to gifId.take(80),
            "read" to false,
            // Use a concrete Firestore timestamp for GIF creates. This avoids
            // server-timestamp transform evaluation differences on message-create
            // rules while keeping the field sortable by the existing inbox listener.
            "createdAt" to com.google.firebase.Timestamp.now()
        )
        if (sender.gender in listOf("UNSPECIFIED", "FEMALE", "MALE", "NON_BINARY")) data["senderGender"] = sender.gender
        if (replyTo != null) {
            data["replyToId"] = replyTo.id.take(128)
            data["replyToSenderId"] = replyTo.senderId.take(128)
            data["replyToSenderName"] = replyTo.senderName.take(60)
            data["replyToText"] = if (replyTo.recalled) "Message recalled" else replyTo.text.take(180)
        }
        val updatedNames = conversation.participantNames.toMutableMap().apply { put(uid, sender.username.take(60)) }
        val updatedAvatars = conversation.participantAvatars.toMutableMap().apply { put(uid, sender.avatarUrl.take(500)) }
        // Write the GIF message independently so a denied conversation-summary update
        // cannot roll back the message in the same atomic batch.
        try {
            msgRef.set(data).await()
            Log.i("YunaGifDiag", "GIF_WRITE_OK conversationId=${conversation.id} messageId=${msgRef.id}")
        } catch (e: Exception) {
            val firestoreCode = (e as? com.google.firebase.firestore.FirebaseFirestoreException)?.code?.name ?: "NOT_FIRESTORE_EXCEPTION"
            Log.e("YunaGifDiag", "GIF_WRITE_DENIED conversationId=${conversation.id} messageId=${msgRef.id} authUid=$authUid senderUid=$uid parentHasUid=$parentHasUid participantCount=${currentParticipantIds.size} firestoreCode=$firestoreCode exception=${e.javaClass.simpleName} message=${e.localizedMessage}", e)
            val authMatchesSender = authUid == uid
            val modelMembership = uid in conversation.participantIds
            val parentMembership = uid in currentParticipantIds
            throw IllegalStateException(
                "GIF_DIAG code=$firestoreCode authMatchesSender=$authMatchesSender modelMembership=$modelMembership parentMembership=$parentMembership participantCount=${currentParticipantIds.size}. Message write denied: ${e.localizedMessage}", e
            )
        }
        try {
            convRef.update(mapOf(
                "participantNames" to updatedNames,
                "participantAvatars" to updatedAvatars,
                "lastMessage" to (if (conversation.isGroupChat) "${sender.username}: [GIF]" else "[GIF]").take(400),
                "lastSenderId" to uid,
                "unreadBy" to recipients,
                "updatedAt" to FieldValue.serverTimestamp()
            )).await()
        } catch (_: Exception) {
            // The GIF itself is already delivered; summary/unread state can be refreshed later.
        }
        recipients.take(25).forEach { target ->
            try {
                db.collection("notifications").document().set(mapOf(
                    "recipientId" to target, "senderId" to uid, "senderName" to sender.username.take(60),
                    "type" to "MESSAGE", "title" to sender.username.take(60), "body" to "[GIF]",
                    "targetId" to conversation.id.take(128), "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )).await()
            } catch (_: Exception) { /* Message delivery remains successful if notification creation is denied. */ }
        }
        // Message and in-app notification documents are persisted above.
        // Keep optional push-worker delivery outside the GIF send result.
    }
}