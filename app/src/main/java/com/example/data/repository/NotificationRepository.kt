package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.AppNotification
import com.example.data.model.UserProfile
import com.example.data.model.VoiceRoom
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class NotificationRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeNotifications(userId: String): Flow<List<AppNotification>> =
        db.collection("notifications")
            .whereEqualTo("recipientId", userId)
            .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .limit(50)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    suspend fun loadOlderNotifications(userId: String, oldestLoaded: AppNotification, pageSize: Long = 10): List<AppNotification> {
        val cursor = oldestLoaded.createdAt ?: return emptyList()
        try {
            val response = appDataClient.getNotifications(pageSize.toInt().coerceIn(1, 50), oldestLoaded.id)
            if (response.isSuccessful) {
                val payload = response.body()?.string()?.let(::JSONObject)
                    ?: throw IllegalStateException("D1 returned an empty notification page")
                val rows = payload.optJSONArray("notifications") ?: org.json.JSONArray()
                val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                    isLenient = false
                }
                val parsed = buildList {
                    for (i in 0 until rows.length()) {
                        val row = rows.optJSONObject(i) ?: continue
                        val data = row.optJSONObject("data") ?: continue
                        val rawTime = data.optString("createdAt").takeIf { it.isNotBlank() && it != "null" }
                        val timestamp = rawTime?.let { raw ->
                            try { com.google.firebase.Timestamp(parser.parse(raw) ?: return@let null) }
                            catch (_: Exception) {
                                try {
                                    val fallback = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
                                    com.google.firebase.Timestamp(fallback.parse(raw) ?: return@let null)
                                } catch (_: Exception) { null }
                            }
                        }
                        add(AppNotification(
                            id = row.optString("id"),
                            recipientId = data.optString("recipientId"),
                            senderId = data.optString("senderId"),
                            senderName = data.optString("senderName"),
                            senderAvatarUrl = data.optString("senderAvatarUrl"),
                            type = data.optString("type", "SYSTEM"),
                            title = data.optString("title"),
                            body = data.optString("body"),
                            targetId = data.optString("targetId"),
                            read = data.optBoolean("read"),
                            createdAt = timestamp
                        ))
                    }
                }
                return parsed.sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Fall back to Firestore until D1 coverage is complete.
        }
        return db.collection("notifications")
            .whereEqualTo("recipientId", userId)
            .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .orderBy(com.google.firebase.firestore.FieldPath.documentId(), com.google.firebase.firestore.Query.Direction.DESCENDING)
            .startAfter(cursor, oldestLoaded.id)
            .limit(pageSize)
            .get()
            .await()
            .toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
    }

    suspend fun markAsRead(notificationId: String): Result<Unit> {
        val path = "notifications/$notificationId"
        return try {
            requireUserId()
            db.collection("notifications").document(notificationId)
                .update("read", true)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markAllAsRead(notificationIds: List<String>): Result<Unit> {
        if (notificationIds.isEmpty()) return Result.success(Unit)
        val path = "notifications"
        return try {
            requireUserId()
            notificationIds.chunked(450).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { id ->
                    batch.update(db.collection("notifications").document(id), "read", true)
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun inviteFriendToRoom(
        sender: UserProfile,
        recipientId: String,
        room: VoiceRoom
    ): Result<Unit> {
        val path = "notifications"
        return try {
            val uid = requireUserId()
            check(uid == sender.userId)
            db.collection("notifications").document().set(
                mapOf(
                    "recipientId" to recipientId,
                    "senderId" to uid,
                    "senderName" to sender.username,
                    "type" to "ROOM_INVITE",
                    "title" to "Voice Room Invite",
                    "body" to "${sender.username} invited you to join \"${room.title}\".",
                    "targetId" to room.id,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitReport(
        reporter: UserProfile,
        targetType: String,
        targetId: String,
        targetName: String,
        reason: String,
        details: String
    ): Result<Unit> {
        val path = "reports"
        return try {
            val uid = requireUserId()
            check(uid == reporter.userId)
            db.collection("reports").document().set(
                mapOf(
                    "reporterId" to uid,
                    "reporterName" to reporter.username,
                    "targetType" to targetType,
                    "targetId" to targetId,
                    "targetName" to targetName.take(100),
                    "reason" to reason.trim().take(100),
                    "details" to details.trim().take(500),
                    "status" to "OPEN",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }
}
