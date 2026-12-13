package com.example.data.repository



import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.util.Log
import java.io.ByteArrayOutputStream
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.music.MusicLibraryClient
import com.example.data.model.GiftCatalogItem
import com.example.data.model.GiftTransaction
import com.example.data.model.LevelProgression
import com.example.data.model.RoomCreationLock
import com.example.data.model.RoomListener
import com.example.data.model.RoomMessage
import com.example.data.model.PartnerSeatState
import com.example.data.model.RoomMusicState
import com.example.data.model.SpeakerRequest
import com.example.data.model.UserProfile
import com.example.data.model.VibeCatalogDefaults
import com.example.data.model.VibeShopCatalog
import com.example.data.model.VoiceRoom
import com.example.data.model.VoiceSeat
import com.example.data.model.VoiceStage
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private fun familyGiftExpFieldsRoom(family: com.google.firebase.firestore.DocumentSnapshot, coinCost: Long, giftId: String): Map<String, Any> {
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


class RoomRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val createRoomMutex = Mutex()
    private val roomIdRandom = SecureRandom()
    private class RoomIdCollisionException : IllegalStateException("Room ID collision. Retrying with a new 6-digit ID.")
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun hashPasscode(raw: String): String {
        if (raw.isBlank()) return ""
        val bytes = MessageDigest.getInstance("SHA-256").digest(raw.trim().toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun observeActiveRoomSessionIds(roomId: String): Flow<Set<String>> {
        val sessions = db.collection("rooms").document(roomId)
            .collection("room_sessions").snapshots()
        val clock = flow {
            while (true) {
                emit(Unit)
                delay(15_000L)
            }
        }
        return combine(sessions, clock) { snapshot, _ ->
            snapshot.documents.filter { doc ->
                val seenAt = doc.getTimestamp("lastSeenAt")?.toDate()?.time ?: 0L
                val age = System.currentTimeMillis() - seenAt
                seenAt > 0L && age <= ROOM_SESSION_STALE_AFTER_MS && age >= -30_000L
            }.map { it.id }.toSet()
        }
    }

    fun observeLiveRooms(): Flow<List<VoiceRoom>> =
        db.collection("rooms").whereEqualTo("status", "LIVE").snapshots()
            .map { it.toObjects(VoiceRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .flatMapLatest { rooms ->
                if (rooms.isEmpty()) flowOf(emptyList())
                else {
                    val roomCountFlows = rooms.map { room ->
                        val roomRef = db.collection("rooms").document(room.id)
                        val sessionsFlow = observeActiveRoomSessionIds(room.id)
                            .onStart { emit(emptySet()) }
                        val seatsFlow = roomRef.collection("seats").snapshots()
                            .map { snap -> snap.documents.mapNotNull { it.getString("occupantId") }.filter { it.isNotBlank() }.toSet() }
                            .onStart { emit(emptySet()) }
                        val partnerFlow = roomRef.collection("partner_seat").document("current").snapshots()
                            .map { snap -> snap.getString("occupantId")?.takeIf { it.isNotBlank() }?.let(::setOf) ?: emptySet() }
                            .onStart { emit(emptySet()) }
                        // Count the dedicated Partner Seat as an active speaker without
                        // changing the strict host + eight regular seat invariant.
                        combine(sessionsFlow, seatsFlow, partnerFlow) { sessionIds, seatedIds, partnerIds ->
                            val activeSeats = (seatedIds + partnerIds).intersect(sessionIds)
                            room.copy(
                                listenerCount = (sessionIds - activeSeats).size.toLong(),
                                activeSpeakersCount = activeSeats.size.toLong(),
                                activeMemberIds = sessionIds.toList()
                            )
                        }
                    }
                    combine(roomCountFlows) { updated ->
                        updated.toList().sortedByDescending { (if (it.featured) 100000L else 0L) + it.listenerCount + it.activeSpeakersCount }
                    }.onStart {
                        emit(rooms.sortedByDescending { (if (it.featured) 100000L else 0L) + it.listenerCount + it.activeSpeakersCount })
                    }
                }
            }


    suspend fun heartbeatRoomSession(roomId: String, userId: String): Result<Unit> = runCatching {
        require(userId.isNotBlank() && FirebaseAuth.getInstance().currentUser?.uid == userId) {
            "Room presence belongs to the signed-in user."
        }
        db.collection("rooms").document(roomId)
            .collection("room_sessions").document(userId)
            .update("lastSeenAt", FieldValue.serverTimestamp())
            .await()
    }

    fun observeRoomSession(roomId: String, userId: String): Flow<Boolean?> =
        db.collection("rooms").document(roomId)
            .collection("room_sessions").document(userId)
            .snapshots()
            .map { snapshot -> snapshot.exists() as Boolean? }
            .onStart { emit(null) }

    fun observeRoomMusic(roomId: String): Flow<com.example.data.model.RoomMusicState?> =
        db.collection("rooms").document(roomId).collection("music").document("state")
            .snapshots()
            .map {
                it.toObject(
                    com.example.data.model.RoomMusicState::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }

    suspend fun updateRoomMusic(
        roomId: String,
        trackId: String,
        status: String,
        positionMs: Long,
        queueTrackIds: List<String> = emptyList()
    ): Result<Unit> = runCatching {
        require(status in setOf("PLAYING", "PAUSED", "STOPPED")) { "Invalid music status." }
        require(trackId.length <= 512) { "Invalid track ID." }
        require(positionMs in 0L..86_400_000L) { "Invalid playback position." }
        require(queueTrackIds.size <= 100 && queueTrackIds.all { it.isNotBlank() && it.length <= 512 }) { "Invalid music queue." }
        val uid = requireUserId()
        val stateRef = db.collection("rooms").document(roomId).collection("music").document("state")
        db.runTransaction { tx ->
            val current = tx.get(stateRef)
            val owners = (current.get("queueTrackAddedByUserIds") as? Map<*, *>)
                .orEmpty().mapNotNull { (key, value) ->
                    (key as? String)?.let { it to (value as? String).orEmpty() }
                }.toMap(mutableMapOf<String, String>())
            val nextQueue = queueTrackIds.distinct()
            val previousTrack = current.getString("trackId").orEmpty()
            val previousOwner = current.getString("trackAddedByUserId").orEmpty()
            val activeOwner = when {
                trackId.isBlank() -> ""
                trackId == previousTrack -> previousOwner.ifBlank { uid }
                else -> owners[trackId].orEmpty().ifBlank { uid }
            }
            owners.keys.retainAll(nextQueue.toSet())
            nextQueue.forEach { owners.putIfAbsent(it, uid) }
            tx.set(stateRef, mapOf(
                "trackId" to trackId, "status" to status, "positionMs" to positionMs,
                "updatedBy" to uid, "updatedAt" to FieldValue.serverTimestamp(),
                "queueTrackIds" to nextQueue, "trackAddedByUserId" to activeOwner,
                "queueTrackAddedByUserIds" to owners
            ), com.google.firebase.firestore.SetOptions.merge())
        }.await()
    }

    suspend fun updateRoomMusicLoop(
        roomId: String,
        loopOne: Boolean,
        trackId: String = "",
        status: String = "STOPPED",
        positionMs: Long = 0L,
        queueTrackIds: List<String> = emptyList()
    ): Result<Unit> = runCatching {
        require(status in setOf("PLAYING", "PAUSED", "STOPPED")) { "Invalid music status." }
        require(trackId.length <= 512) { "Invalid track ID." }
        require(positionMs in 0L..86_400_000L) { "Invalid playback position." }
        require(queueTrackIds.size <= 100 && queueTrackIds.all { it.isNotBlank() && it.length <= 512 }) {
            "Invalid music queue."
        }
        val uid = requireUserId()
        val stateRef = db.collection("rooms").document(roomId).collection("music").document("state")
        db.runTransaction { tx ->
            val current = tx.get(stateRef)
            val nextQueue = queueTrackIds.distinct()
            val owners = (current.get("queueTrackAddedByUserIds") as? Map<*, *>)
                .orEmpty().mapNotNull { entry ->
                    val id = entry.key as? String
                    val owner = entry.value as? String
                    if (id != null && owner != null) id to owner else null
                }.toMap(mutableMapOf<String, String>())
            owners.keys.retainAll(nextQueue.toSet())
            nextQueue.forEach { owners.putIfAbsent(it, uid) }
            tx.set(stateRef, mapOf(
                "trackId" to trackId,
                "trackAddedByUserId" to if (trackId == current.getString("trackId")) current.getString("trackAddedByUserId").orEmpty() else owners[trackId].orEmpty(),
                "status" to status,
                "positionMs" to positionMs,
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp(),
                "queueTrackIds" to nextQueue,
                "queueTrackAddedByUserIds" to owners,
                "loopOne" to loopOne
            ), com.google.firebase.firestore.SetOptions.merge())
        }.await()
    }

    // Adding a track from Share Songs always appends it to the queue.
    // It must never replace or restart the currently playing track.
    suspend fun addTrackToRoomMusicQueue(
        roomId: String,
        trackId: String,
        title: String = "",
        artist: String = "",
        contentType: String = "audio/mpeg"
    ): Result<Unit> = enqueueTrackToRoomMusicQueue(roomId, trackId, title, artist, contentType)

    suspend fun enqueueTrackToRoomMusicQueue(roomId: String, trackId: String, title: String, artist: String, contentType: String): Result<Unit> = runCatching {
        require(trackId.isNotBlank() && trackId.length <= 512) { "Invalid track ID." }
        val uid = requireUserId()
        val stateRef = db.collection("rooms").document(roomId).collection("music").document("state")
        db.runTransaction { tx ->
            val snapshot = tx.get(stateRef)
            val currentTrackId = snapshot.getString("trackId").orEmpty()
            val queue = (snapshot.get("queueTrackIds") as? List<*>)
                .orEmpty().filterIsInstance<String>()
            val owners = (snapshot.get("queueTrackAddedByUserIds") as? Map<*, *>)
                .orEmpty().mapNotNull { entry ->
                val ownerKey = entry.key as? String
                val ownerValue = entry.value as? String
                if (ownerKey != null && ownerValue != null) ownerKey to ownerValue else null
            }.toMap(mutableMapOf<String, String>())
            require(queue.size < 100 || trackId in queue || trackId == currentTrackId) {
                "Room queue is full."
            }
            val nextQueue = if (trackId == currentTrackId || trackId in queue) queue
                else (queue + trackId).distinct().take(100)
            val state = if (snapshot.exists()) {
                snapshot.data.orEmpty().toMutableMap().apply {
                    put("queueTrackIds", nextQueue)
                    put("queueTrackAddedByUserIds", owners.apply { if (trackId !in queue && trackId != currentTrackId) put(trackId, uid) })
                    val metadata = (get("queueTrackMetadata") as? Map<*, *>)?.entries?.mapNotNull { entry ->
                        val key = entry.key as? String ?: return@mapNotNull null
                        val value = (entry.value as? Map<*, *>)?.entries?.mapNotNull { item ->
                            val metaKey = item.key as? String ?: return@mapNotNull null
                            metaKey to (item.value as? String).orEmpty()
                        }?.toMap().orEmpty()
                        key to value
                    }?.toMap()?.toMutableMap() ?: mutableMapOf()
                    if (trackId !in queue && trackId != currentTrackId) metadata[trackId] = mapOf("title" to title.take(120), "artist" to artist.take(80), "contentType" to contentType.take(80))
                    put("queueTrackMetadata", metadata.filterKeys { it in nextQueue })
                    put("updatedBy", uid)
                }
            } else {
                mapOf(
                    "trackId" to "",
                    "status" to "STOPPED",
                    "positionMs" to 0L,
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "queueTrackIds" to nextQueue,
                    "queueTrackAddedByUserIds" to mapOf(trackId to uid),
                    "queueTrackMetadata" to mapOf(trackId to mapOf("title" to title.take(120), "artist" to artist.take(80), "contentType" to contentType.take(80)))
                )
            }
            tx.set(stateRef, state)
        }.await()
    }

    suspend fun advanceRoomMusicQueue(roomId: String, expectedTrackId: String): Result<Unit> = runCatching {
        require(expectedTrackId.isNotBlank() && expectedTrackId.length <= 512) { "Invalid current track." }
        val uid = requireUserId()
        val roomRef = db.collection("rooms").document(roomId)
        val stateRef = roomRef.collection("music").document("state")
        db.runTransaction { tx ->
            val state = tx.get(stateRef)
            if (!state.exists() ||
                state.getString("trackId") != expectedTrackId ||
                state.getString("status") !in setOf("PLAYING", "PAUSED")
            ) return@runTransaction
            val queue = (state.get("queueTrackIds") as? List<*>).orEmpty()
                .filterIsInstance<String>()
            val owners = (state.get("queueTrackAddedByUserIds") as? Map<*, *>)
                .orEmpty().mapNotNull { entry ->
                    val id = entry.key as? String
                    val owner = entry.value as? String
                    if (id != null && owner != null) id to owner else null
                }.toMap(mutableMapOf<String, String>())
            val nextId = queue.firstOrNull()
            val nextOwner = nextId?.let { owners.remove(it) }.orEmpty()
            val remainingQueue = if (nextId != null) queue.drop(1) else emptyList()
            owners.keys.retainAll(remainingQueue.toSet())
            tx.set(
                stateRef,
                mapOf(
                    "trackId" to nextId.orEmpty(),
                    "trackAddedByUserId" to nextOwner,
                    "status" to if (nextId != null) "PLAYING" else "STOPPED",
                    "positionMs" to 0L,
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "queueTrackIds" to remainingQueue,
                    "queueTrackAddedByUserIds" to owners,
                    "loopOne" to (state.getBoolean("loopOne") ?: false)
                )
            )
        }.await()
    }

    fun observeRoom(roomId: String): Flow<VoiceRoom?> {
        val roomFlow = db.collection("rooms").document(roomId)
            .snapshots()
            .map { it.toObject(VoiceRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        // The room session is authoritative for whether the owner is actually present
        // in this room. A stale global ownerOnline flag must not show a logged-out host
        // as online on the permanent Host Seat.
        return combine(roomFlow, observeActiveRoomSessionIds(roomId)) { room, activeSessionIds ->
            room?.copy(
                ownerOnline = room.effectiveOwnerId.isNotBlank() &&
                    room.effectiveOwnerId in activeSessionIds
            )
        }
    }

    fun observePartnerSeat(roomId: String): Flow<PartnerSeatState?> =
        db.collection("rooms").document(roomId)
            .collection("partner_seat").document("current")
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(
                        PartnerSeatState::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                } else null
            }

    fun observeNineSeats(roomId: String): Flow<List<VoiceSeat>> {
        val roomRef = db.collection("rooms").document(roomId)
        val seatsFlow = roomRef.collection("seats")
            .whereGreaterThanOrEqualTo("seatIndex", 0L)
            .whereLessThanOrEqualTo("seatIndex", 8L)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(VoiceSeat::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
        val sessionsFlow = observeActiveRoomSessionIds(roomId)
        // Seat presence comes from room_sessions; load frame cosmetics for all active
        // profiles so a delayed global online heartbeat cannot hide an equipped frame.
        val onlineUsersFlow = db.collection("users")
            .whereEqualTo("accountStatus", "ACTIVE")
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { document ->
                    // A malformed legacy profile must not terminate the entire live seat stream.
                    val profile = runCatching {
                        document.toObject(UserProfile::class.java)
                    }.getOrNull() ?: return@mapNotNull null
                    val activeFrame = VibeShopCatalog.frames.firstOrNull {
                        it.id == profile.activeFrameId && profile.isFrameActive(it.id)
                    }
                    document.id to (activeFrame?.colorArgb)
                }.toMap()
            }
            // Frame metadata is supplementary; seat occupancy and lock state must remain observable
            // even if the online-users query temporarily fails.
            .catch { emit(emptyMap()) }
        return combine(seatsFlow, sessionsFlow, onlineUsersFlow, observeRoom(roomId)) { seats, sessionIds, onlineFrameColors, room ->
            // Room sessions are authoritative for active speakers. The global users/{uid}.online
            // flag can lag behind room presence and must not erase a valid seat or mic controls.
            val activeSessionIds = sessionIds
            seats.map { seat ->
                // Only the dedicated host seat (index 0) is permanent.
                // Every regular speaker seat must be backed by a live room session,
                // including when the previous occupant happens to be the room owner.
                val hasStaleOccupant = !seat.isHostSeat &&
                    seat.occupantId.isNotBlank() &&
                    seat.occupantId !in activeSessionIds

                if (hasStaleOccupant) {
                    // Clear stale occupant details without dropping the seat document.
                    // The same document also stores seatLocked, which must remain visible
                    // even when its previous occupant is no longer active.
                    seat.copy(
                        occupantId = "",
                        occupantName = "",
                        occupantAvatarUrl = "",
                        occupantFrameColorArgb = null,
                        occupantVipLevel = 0L,
                        occupantGender = "UNSPECIFIED",
                        muted = true,
                        speaking = false
                    )
                } else {
                    seat.copy(
                        occupantFrameColorArgb = onlineFrameColors[seat.occupantId]
                            ?: seat.occupantFrameColorArgb
                    )
                }
            }
        }
    }

    fun observeSeatInvitation(roomId: String, userId: String): Flow<SpeakerRequest?> =
        db.collection("rooms").document(roomId).collection("speaker_requests")
            .document(userId)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(
                    SpeakerRequest::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )?.takeIf { it.status == "INVITED" }
            }

    suspend fun getRoomSessionJoinedAt(roomId: String, userId: String): com.google.firebase.Timestamp? =
        db.collection("rooms").document(roomId).collection("room_sessions")
            .document(userId).get().await().getTimestamp("joinedAt")

    fun observeRoomMessages(
        roomId: String,
        joinedAt: com.google.firebase.Timestamp? = null
    ): Flow<List<RoomMessage>> {
        var query: com.google.firebase.firestore.Query =
            db.collection("rooms").document(roomId).collection("messages")
                .orderBy("createdAt")
        if (joinedAt != null) query = query.whereGreaterThanOrEqualTo("createdAt", joinedAt)
        return query.limitToLast(50).snapshots().map { snapshot ->
            snapshot.toObjects(
                RoomMessage::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).filter { message ->
                message.type in listOf("TEXT", "GIFT", "SYSTEM", "EMOJI") && message.createdAt != null
            }.sortedWith(
                compareBy<RoomMessage> { it.createdAt?.seconds ?: Long.MAX_VALUE }
                    .thenBy { it.createdAt?.nanoseconds ?: 0 }
            )
        }
    }

    fun observeListeners(roomId: String): Flow<List<RoomListener>> {
        val roomRef = db.collection("rooms").document(roomId)
        val listenersFlow = roomRef.collection("listeners")
            .whereEqualTo("role", "LISTENER")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(RoomListener::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
        // The room session is the authoritative signal that a listener is currently in this room.
        // Do not hide valid room members merely because their global users/{uid}.online flag is stale.
        val sessionsFlow = observeActiveRoomSessionIds(roomId)
        // Listener membership is validated against room_sessions below. Do not gate
        // equipped frame cosmetics on the separate global online heartbeat.
        val onlineFrameColorsFlow = db.collection("users")
            .whereEqualTo("accountStatus", "ACTIVE")
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { document ->
                    val profile = runCatching {
                        document.toObject(UserProfile::class.java)
                    }.getOrNull() ?: return@mapNotNull null
                    val activeFrame = VibeShopCatalog.frames.firstOrNull {
                        it.id == profile.activeFrameId && profile.isFrameActive(it.id)
                    }
                    document.id to activeFrame?.colorArgb
                }.toMap()
            }
            .catch { emit(emptyMap()) }

        return combine(listenersFlow, sessionsFlow, onlineFrameColorsFlow) { listeners, activeSessionIds, onlineFrameColors ->
            listeners
                .filter { it.userId.isNotBlank() && it.userId in activeSessionIds }
                .map { listener -> listener.copy(frameColorArgb = onlineFrameColors[listener.userId]) }
        }
    }

    fun observeActiveGifts(): Flow<List<GiftCatalogItem>> =
        db.collection("gifts_catalog")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snapshot ->
                val active = snapshot.toObjects(GiftCatalogItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { gift -> VibeCatalogDefaults.defaultGifts.any { it.id == gift.id } }
                    .map { gift ->
                        when (gift.id) {
                            "gift_royal_romance" -> gift.copy(coinCost = 200_000L)
                            "gift_neon_car" -> gift.copy(coinCost = 29_999L)
                            "gift_ocean_mermaid" -> gift.copy(coinCost = 70_000L)
                            "gift_royal_cruise" -> gift.copy(coinCost = 69_999L)
                            else -> gift
                        }
                    }
                val canonicalById = VibeCatalogDefaults.defaultGifts.associateBy { it.id }
                val normalizedActive = active.mapNotNull { remote ->
                    canonicalById[remote.id]?.let { canonical ->
                        remote.copy(
                            name = canonical.name,
                            category = canonical.category,
                            coinCost = canonical.coinCost,
                            emoji = canonical.emoji,
                            accentColorHex = canonical.accentColorHex,
                            active = true
                        )
                    }
                }
                val allDefaults = VibeCatalogDefaults.defaultGifts.filterNot { item ->
                    normalizedActive.any { it.id == item.id }
                }
                (normalizedActive + allDefaults).sortedBy { it.coinCost }
            }
            // A denied or unavailable catalogue read must not blank the gift picker.
            // Use the curated local catalogue so gifts remain visible offline as well.
            .catch {
                emit(VibeCatalogDefaults.defaultGifts.sortedBy { it.coinCost })
            }

    fun observeRoomGiftTransactions(roomId: String): Flow<List<GiftTransaction>> =
        db.collection("gift_transactions").whereEqualTo("roomId", roomId).snapshots()
            .map { snapshot ->
                snapshot.toObjects(GiftTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    /**
     * Lifetime room gift value from both durable gift transactions and the room's
     * historical GIFT chat events. Older rooms may predate roomId being written on
     * every gift_transactions document, while room chat events still carry giftCoins.
     * Both sources represent the same gift spend, so use the larger complete total
     * rather than adding them and double-counting overlapping gifts.
     */
    fun observeRoomGiftCoins(roomId: String): Flow<Long> {
        fun safeTotal(values: Iterable<Long>): Long = values.fold(0L) { total, value ->
            val amount = value.coerceAtLeast(0L)
            if (Long.MAX_VALUE - total < amount) Long.MAX_VALUE else total + amount
        }

        val transactionTotal = db.collection("gift_transactions")
            .whereEqualTo("roomId", roomId)
            .snapshots()
            .map { snapshot ->
                safeTotal(snapshot.documents.map { it.getLong("coinCost") ?: 0L })
            }
            // Room-session creation can race the first listener registration.
            // Do not emit zero and permanently complete on that transient denial:
            // retry until the room session exists and the lifetime history is readable.
            .retryWhen { cause, attempt ->
                Log.w("RoomRepository", "Room gift transaction total listener retry for room $roomId", cause)
                kotlinx.coroutines.delay((1_000L * (attempt + 1L)).coerceAtMost(30_000L))
                true
            }

        val roomMessageTotal = db.collection("rooms").document(roomId)
            .collection("messages")
            .whereEqualTo("type", "GIFT")
            .snapshots()
            .map { snapshot ->
                safeTotal(snapshot.documents.map { it.getLong("giftCoins") ?: 0L })
            }
            .retryWhen { cause, attempt ->
                Log.w("RoomRepository", "Room gift message total listener retry for room $roomId", cause)
                kotlinx.coroutines.delay((1_000L * (attempt + 1L)).coerceAtMost(30_000L))
                true
            }

        return combine(transactionTotal, roomMessageTotal) { transactions, messages ->
            maxOf(transactions, messages)
        }
    }

    fun observeLatestGlobalGiftAnnouncement(): Flow<com.example.data.model.GlobalGiftAnnouncement?> =
        db.collection("global_gift_announcements")
            .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .limit(1)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.firstOrNull()?.toObject(
                    com.example.data.model.GlobalGiftAnnouncement::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }

    fun observeGiftHistory(userId: String): Flow<List<GiftTransaction>> =
        db.collection("gift_transactions")
            .whereArrayContains("participantIds", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(GiftTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    suspend fun syncExistingRoomCreationLock(userId: String): Result<RoomCreationLock?> {
        val lockRef = db.collection("room_creation_locks").document(userId)
        val userRef = db.collection("users").document(userId)
        return try {
            requireUserId()
            val existingLockSnap = lockRef.get().await()
            if (existingLockSnap.exists()) {
                val lock = existingLockSnap.toObject(
                    RoomCreationLock::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                val userSnap = userRef.get().await()
                if (userSnap.exists() && userSnap.getBoolean("hasCreatedRoom") != true && lock != null && lock.roomId.isNotBlank()) {
                    userRef.update(
                        mapOf(
                            "hasCreatedRoom" to true,
                            "createdRoomId" to lock.roomId,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                return Result.success(lock)
            }

            // Handle pre-existing users who created rooms prior to room_creation_locks tracking
            val byHost = db.collection("rooms")
                .whereEqualTo("status", "LIVE")
                .whereEqualTo("hostId", userId)
                .limit(1)
                .get()
                .await()
                .documents
                .firstOrNull()
            val preExistingRoomDoc = byHost ?: db.collection("rooms")
                .whereEqualTo("status", "LIVE")
                .whereEqualTo("ownerId", userId)
                .limit(1)
                .get()
                .await()
                .documents
                .firstOrNull()

            if (preExistingRoomDoc != null) {
                val existingRoomId = preExistingRoomDoc.id
                db.runTransaction { tx ->
                    val freshLock = tx.get(lockRef)
                    val freshUser = tx.get(userRef)
                    if (!freshLock.exists()) {
                        tx.set(
                            lockRef,
                            mapOf(
                                "userId" to userId,
                                "roomId" to existingRoomId,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    if (freshUser.exists() && freshUser.getBoolean("hasCreatedRoom") != true) {
                        tx.update(
                            userRef,
                            mapOf(
                                "hasCreatedRoom" to true,
                                "createdRoomId" to existingRoomId,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }.await()
                val synced = lockRef.get().await().toObject(
                    RoomCreationLock::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                return Result.success(synced)
            }

            Result.success(null)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, lockRef.path)
            Result.failure(e)
        }
    }

    suspend fun createVoiceRoom(
        host: UserProfile,
        title: String,
        announcement: String,
        category: String,
        coverKey: String,
        locked: Boolean,
        rawPassword: String
    ): Result<String> = createRoomMutex.withLock<Result<String>> {
        val path = "rooms"
        try {
            val uid = requireUserId()
            check(uid == host.userId)
            val cleanTitle = title.trim().take(60)
            require(cleanTitle.length >= 2) { "Room title must be at least 2 characters." }
            val hasPassword = rawPassword.isNotBlank()
            val passcodeHash = hashPasscode(rawPassword)

            val existingLock = syncExistingRoomCreationLock(uid).getOrNull()
            if (existingLock != null || host.hasCreatedRoom) {
                return@withLock Result.failure(IllegalStateException(ONE_ROOM_PER_USER_MESSAGE))
            }

            val userRef = db.collection("users").document(uid)
            val lockRef = db.collection("room_creation_locks").document(uid)

            var roomIdCollisionAttempts = 0
            while (roomIdCollisionAttempts < 12) {
                val roomId = (100000 + roomIdRandom.nextInt(900000)).toString()
                val roomRef = db.collection("rooms").document(roomId)
                val publicIdRef = db.collection("room_public_ids").document(roomId)
                try {
                    db.runTransaction { tx ->
                val roomSnap = tx.get(roomRef)
                val publicIdSnap = tx.get(publicIdRef)
                val lockSnap = tx.get(lockRef)
                val userSnap = tx.get(userRef)
                if (roomSnap.exists() || publicIdSnap.exists()) throw RoomIdCollisionException()
                if (lockSnap.exists() || userSnap.getBoolean("hasCreatedRoom") == true) {
                    throw IllegalStateException(ONE_ROOM_PER_USER_MESSAGE)
                }

                tx.set(
                    publicIdRef,
                    mapOf(
                        "roomId" to roomRef.id,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                // 1. Permanently claim one-time room creation lock keyed by authenticated UID
                tx.set(
                    lockRef,
                    mapOf(
                        "userId" to uid,
                        "roomId" to roomRef.id,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                // 2. Persist lifetime flag on user document in the same atomic transaction
                if (userSnap.exists()) {
                    tx.update(
                        userRef,
                        mapOf(
                            "hasCreatedRoom" to true,
                            "createdRoomId" to roomRef.id,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                // 3. Create the single VoiceRoom document
                tx.set(
                    roomRef,
                    mapOf(
                        "publicRoomId" to roomId,
                        "creatorId" to uid,
                        "hostId" to uid,
                        "hostName" to host.username,
                        "hostAvatarUrl" to host.avatarUrl,
                        "ownerId" to uid,
                        "ownerName" to host.username,
                        "ownerOnline" to true,
                        "adminIds" to emptyList<String>(),
                        "activeAdminIds" to emptyList<String>(),
                        "title" to cleanTitle,
                        "announcement" to announcement.trim().take(200),
                        "category" to category,
                        "coverKey" to coverKey,
                        "tags" to listOf(category, "Live"),
                        "listenerCount" to 0L,
                        "activeSpeakersCount" to 1L,
                        "locked" to locked,
                        "hasPassword" to hasPassword,
                        "passcodeHash" to passcodeHash,
                        "status" to "LIVE",
                        "featured" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                // 4. Seat 0: Dedicated Host/Owner Seat
                tx.set(
                    roomRef.collection("seats").document("0"),
                    mapOf(
                        "seatIndex" to 0L,
                        "role" to "HOST",
                        "occupantId" to uid,
                        "occupantName" to host.username,
                        "occupantAvatarUrl" to host.avatarUrl,
                        "occupantVipLevel" to host.vipLevel,
                        "occupantGender" to host.gender,
                        "muted" to false,
                        "seatLocked" to false,
                        "speaking" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                // 5. Seats 1..8: Strictly 8 regular speaker seats
                for (index in 1..VoiceStage.SPEAKER_SEAT_COUNT) {
                    tx.set(
                        roomRef.collection("seats").document(index.toString()),
                        mapOf(
                            "seatIndex" to index.toLong(),
                            "role" to "SPEAKER",
                            "occupantId" to "",
                            "occupantName" to "",
                            "occupantAvatarUrl" to "",
                            "occupantVipLevel" to 0L,
                            "occupantGender" to "UNSPECIFIED",
                            "muted" to true,
                            "seatLocked" to false,
                            "speaking" to false,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                // 6. Create the host's room session in this transaction.
                // The message rule validates this with existsAfter().
                tx.set(
                    roomRef.collection("room_sessions").document(uid),
                    mapOf(
                        "userId" to uid,
                        "joinedAt" to FieldValue.serverTimestamp(),
                        "lastSeenAt" to FieldValue.serverTimestamp()
                    )
                )

                // 7. System welcome chat message
                tx.set(
                    roomRef.collection("messages").document(),
                    mapOf(
                        "senderId" to uid,
                        "senderName" to host.username,
                        "senderVipLevel" to host.vipLevel,
                        "senderGender" to host.gender,
                        "text" to "Room created! Welcome to $cleanTitle.",
                        "type" to "SYSTEM",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                        Unit
                    }.await()
                    return@withLock Result.success(roomRef.id)
                } catch (collision: RoomIdCollisionException) {
                    roomIdCollisionAttempts += 1
                }
            }
            throw RoomIdCollisionException()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            val uid = auth.currentUser?.uid
            val alreadyLocked = if (!uid.isNullOrBlank()) {
                runCatching { db.collection("room_creation_locks").document(uid).get().await().exists() }.getOrDefault(false)
            } else {
                false
            }
            if (alreadyLocked) {
                Result.failure(IllegalStateException(ONE_ROOM_PER_USER_MESSAGE))
            } else {
                Result.failure(e)
            }
        }
    }

    suspend fun joinAsListener(room: VoiceRoom, user: UserProfile): Result<Unit> {
        val listenerPath = "rooms/${room.id}/listeners/${user.userId}"
        return try {
            val uid = requireUserId()
            check(uid == user.userId)
            val roomRef = db.collection("rooms").document(room.id)
            val listenerRef = roomRef.collection("listeners").document(uid)
            val sessionRef = roomRef.collection("room_sessions").document(uid)
            val seat0Ref = roomRef.collection("seats").document("0")
            val safeUsername = user.username.trim().take(60).ifBlank { uid.take(60) }
            val safeAvatarUrl = user.avatarUrl.take(500)
            val safeVipLevel = user.vipLevel.coerceIn(0L, 30L)

            db.runTransaction { tx ->
                val roomSnap = tx.get(roomRef)
                check(roomSnap.exists()) { "Room no longer exists." }
                val loadedRoom = roomSnap.toObject(VoiceRoom::class.java)
                    ?: throw IllegalStateException("Room data could not be loaded.")
                check(loadedRoom.status == "LIVE") { "This room is no longer live." }
                check(uid !in loadedRoom.bannedUserIds) { "You are banned from this room. Ask the Room Owner to unblock you." }
                val listenerSnap = tx.get(listenerRef)
                val musicStateRef = roomRef.collection("music").document("state")
                val seatSnaps = (1..VoiceStage.SPEAKER_SEAT_COUNT).map { idx ->
                    tx.get(roomRef.collection("seats").document(idx.toString()))
                }
                // Joining a room must never reset its shared music state.
                // Playback is room-scoped and is stopped only by an explicit controller action
                // or when the final active room session leaves.
                tx.set(
                    sessionRef,
                    mapOf(
                        "userId" to uid,
                        "joinedAt" to FieldValue.serverTimestamp(),
                        "lastSeenAt" to FieldValue.serverTimestamp()
                    )
                )

                if (loadedRoom.isOwner(uid)) {
                    if (listenerSnap.exists()) {
                        tx.delete(listenerRef)
                    }
                    val occupiedSpeakers = seatSnaps.count { !(it.getString("occupantId").orEmpty()).isBlank() }
                    val updatedListeners = if (listenerSnap.exists()) {
                        (loadedRoom.listenerCount - 1L).coerceAtLeast(0L)
                    } else {
                        loadedRoom.listenerCount
                    }
                    tx.update(
                        seat0Ref,
                        mapOf(
                            "occupantId" to uid,
                            "occupantName" to safeUsername,
                            "occupantAvatarUrl" to safeAvatarUrl,
                            "occupantVipLevel" to safeVipLevel,
                            "occupantGender" to user.gender,
                            "muted" to false,
                            "speaking" to false,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.update(
                        roomRef,
                        mapOf(
                            "ownerOnline" to true,
                            "ownerName" to safeUsername,
                            "hostName" to safeUsername,
                            "hostAvatarUrl" to safeAvatarUrl,
                            "listenerCount" to updatedListeners,
                            "activeSpeakersCount" to (1L + occupiedSpeakers).coerceIn(1L, 9L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    val alreadySeated = seatSnaps.any { it.getString("occupantId") == uid }
                    var updatedListenerCount = loadedRoom.listenerCount
                    if (!alreadySeated) {
                        tx.set(
                            listenerRef,
                            mapOf(
                                "userId" to uid,
                                "username" to safeUsername,
                                "avatarUrl" to safeAvatarUrl,
                                "vipLevel" to safeVipLevel,
                                "gender" to user.gender,
                                "role" to "LISTENER",
                                "joinedAt" to FieldValue.serverTimestamp(),
                        "lastSeenAt" to FieldValue.serverTimestamp()
                            )
                        )
                        if (!listenerSnap.exists()) {
                            updatedListenerCount += 1L
                        }
                    } else if (listenerSnap.exists()) {
                        tx.delete(listenerRef)
                        updatedListenerCount = (updatedListenerCount - 1L).coerceAtLeast(0L)
                    }

                    // Ordinary listeners cannot update the parent room document under
                    // Firestore rules. Their presence/count is derived from room_sessions.
                    // Only a room admin may maintain the active-admin bookkeeping here.
                    if (loadedRoom.isRoomAdmin(uid)) {
                        val nextActiveAdmins = (loadedRoom.activeAdminIds + uid).distinct()
                        if (nextActiveAdmins != loadedRoom.activeAdminIds) {
                            tx.update(
                                roomRef,
                                mapOf(
                                    "activeAdminIds" to nextActiveAdmins,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                    }
                }
            }.await()

            // Presence commits independently from the optional entry-chat event.
            // A rejected SYSTEM message must never roll back the room session/host online state.
            runCatching {
                roomRef.collection("messages").document().set(
                    mapOf(
                        "senderId" to uid,
                        "senderName" to safeUsername,
                        "senderAvatarUrl" to safeAvatarUrl,
                        "senderVipLevel" to safeVipLevel,
                        "text" to "${safeUsername} entered the room.",
                        "type" to "SYSTEM",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, listenerPath)
            Result.failure(e)
        }
    }

    suspend fun cleanupCurrentUserPresenceInLiveRooms(): Result<Unit> {
        return try {
            val uid = requireUserId()
            val liveRooms = db.collection("rooms")
                .whereEqualTo("status", "LIVE")
                .get()
                .await()

            for (roomDoc in liveRooms.documents) {
                val room = roomDoc.toObject(VoiceRoom::class.java) ?: continue
                val roomRef = roomDoc.reference
                val listenerExists = roomRef.collection("listeners").document(uid).get().await().exists()
                val sessionExists = roomRef.collection("room_sessions").document(uid).get().await().exists()
                val seats = roomRef.collection("seats").get().await()
                val occupiesSeat = seats.documents.any { it.getString("occupantId") == uid }
                val partnerSeat = roomRef.collection("partner_seat").document("current").get().await()
                val occupiesPartnerSeat = partnerSeat.getString("occupantId") == uid
                val isOnlineOwner = room.isOwner(uid) && room.effectiveOwnerOnline

                if (listenerExists || sessionExists || occupiesSeat || occupiesPartnerSeat || isOnlineOwner) {
                    leaveRoom(room, uid, emptyList()).getOrThrow()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun leaveRoom(room: VoiceRoom, userId: String, currentSeats: List<VoiceSeat>): Result<Unit> {
        val path = "rooms/${room.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val roomRef = db.collection("rooms").document(room.id)
            val listenerRef = roomRef.collection("listeners").document(uid)
            val sessionRef = roomRef.collection("room_sessions").document(uid)
            val seat0Ref = roomRef.collection("seats").document("0")
            val partnerSeatRef = roomRef.collection("partner_seat").document("current")
            val musicStateRef = roomRef.collection("music").document("state")

            db.runTransaction { tx ->
                val roomSnap = tx.get(roomRef)
                if (!roomSnap.exists()) return@runTransaction
                val loadedRoom = roomSnap.toObject(VoiceRoom::class.java) ?: room
                val listenerSnap = tx.get(listenerRef)
                val seat0Snap = tx.get(seat0Ref)
                val partnerSeatSnap = tx.get(partnerSeatRef)
                val musicStateSnap = tx.get(musicStateRef)
                val seatSnaps = (1..VoiceStage.SPEAKER_SEAT_COUNT).map { idx ->
                    tx.get(roomRef.collection("seats").document(idx.toString()))
                }
                val listenerCountAfterLeave =
                    (loadedRoom.listenerCount - if (listenerSnap.exists()) 1L else 0L).coerceAtLeast(0L)
                val otherSeatMembersRemain =
                    (listOf(seat0Snap) + seatSnaps).any { seat ->
                        seat.getString("occupantId").orEmpty().isNotBlank() &&
                            seat.getString("occupantId") != uid
                    } || (
                        partnerSeatSnap.getString("occupantId").orEmpty().isNotBlank() &&
                        partnerSeatSnap.getString("occupantId") != uid
                    )
                val otherActiveSessionsRemain = listenerCountAfterLeave > 0L || otherSeatMembersRemain

                if (loadedRoom.status != "LIVE") return@runTransaction

                tx.delete(sessionRef)
                if (partnerSeatSnap.getString("occupantId") == uid) {
                    tx.update(partnerSeatRef, mapOf(
                        "occupantId" to "",
                        "occupantName" to "",
                        "occupantAvatarUrl" to "",
                        "occupantVipLevel" to 0L,
                        "muted" to true,
                        "seatLocked" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ))
                }

                if (musicStateSnap.exists()) {
                    val activeId = musicStateSnap.getString("trackId").orEmpty()
                    val activeOwner = musicStateSnap.getString("trackAddedByUserId").orEmpty()
                    val queue = (musicStateSnap.get("queueTrackIds") as? List<*>).orEmpty().filterIsInstance<String>()
                    val owners = (musicStateSnap.get("queueTrackAddedByUserIds") as? Map<*, *>)
                        .orEmpty().mapNotNull { entry ->
                val ownerKey = entry.key as? String
                val ownerValue = entry.value as? String
                if (ownerKey != null && ownerValue != null) ownerKey to ownerValue else null
            }.toMap(mutableMapOf<String, String>())
                    val keptQueue = queue.filter { owners[it] != uid }
                    owners.keys.retainAll(keptQueue.toSet())
                    val removeActive = activeId.isNotBlank() && activeOwner == uid
                    if (removeActive || keptQueue != queue) {
                        val nextId = if (removeActive) keptQueue.firstOrNull().orEmpty() else activeId
                        val nextQueue = if (removeActive && nextId.isNotBlank()) keptQueue.drop(1) else keptQueue
                        tx.set(musicStateRef, mapOf(
                            "trackId" to nextId,
                            "trackAddedByUserId" to if (removeActive) owners[nextId].orEmpty() else activeOwner,
                            "status" to if (nextId.isBlank()) "STOPPED" else musicStateSnap.getString("status") ?: "PLAYING",
                            "positionMs" to 0L,
                            "queueTrackIds" to nextQueue,
                            "queueTrackAddedByUserIds" to owners,
                            "updatedBy" to uid,
                            "updatedAt" to FieldValue.serverTimestamp()
                        ), com.google.firebase.firestore.SetOptions.merge())
                    }
                }

                var updatedListenerCount = loadedRoom.listenerCount
                var occupiedSpeakers = seatSnaps.count { !(it.getString("occupantId").orEmpty()).isBlank() }
                val remainingActiveAdmins = loadedRoom.activeAdminIds
                    .filter { it != uid && it in loadedRoom.adminIds }

                if (listenerSnap.exists()) {
                    tx.delete(listenerRef)
                    updatedListenerCount = (updatedListenerCount - 1L).coerceAtLeast(0L)
                }


                if (loadedRoom.isOwner(uid)) {
                    val hasActiveAdmin = remainingActiveAdmins.isNotEmpty()
                    val ownerName = loadedRoom.effectiveOwnerName
                    if (seat0Snap.exists()) {
                        tx.update(
                            seat0Ref,
                            mapOf(
                                "occupantId" to loadedRoom.effectiveOwnerId,
                                "occupantName" to ownerName,
                                // Keep the last known host photo in the permanent host seat.
                                // The UI fades it and overlays OFFLINE while ownerOnline=false.
                                "occupantAvatarUrl" to loadedRoom.hostAvatarUrl,
                                "occupantVipLevel" to (seat0Snap.getLong("occupantVipLevel") ?: 0L),
                                "occupantGender" to (seat0Snap.getString("occupantGender") ?: "UNSPECIFIED"),
                                "muted" to true,
                                "speaking" to false,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    // Do not evict speakers when the owner leaves. Their seats and
                    // Agora connections remain active while the room stays LIVE.
                    tx.update(
                        roomRef,
                        mapOf(
                            "ownerOnline" to false,
                            "status" to "LIVE",
                            "listenerCount" to updatedListenerCount,
                            "activeSpeakersCount" to occupiedSpeakers.toLong().coerceIn(0L, 9L),
                            "activeAdminIds" to remainingActiveAdmins,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    val myOccupiedSnap = seatSnaps.firstOrNull { it.getString("occupantId") == uid }
                    if (myOccupiedSnap != null) {
                        tx.update(
                            myOccupiedSnap.reference,
                            mapOf(
                                "occupantId" to "",
                                "occupantName" to "",
                                "occupantAvatarUrl" to "",
                                "occupantVipLevel" to 0L,
                                "occupantGender" to "UNSPECIFIED",
                                "muted" to true,
                                "speaking" to false,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        occupiedSpeakers = (occupiedSpeakers - 1).coerceAtLeast(0)
                    }

                    val noActiveManager = !loadedRoom.effectiveOwnerOnline && remainingActiveAdmins.isEmpty()
                    if (noActiveManager && loadedRoom.isRoomAdmin(uid)) {
                        seatSnaps.forEach { snap ->
                            if (snap.id != myOccupiedSnap?.id && !snap.getString("occupantId").isNullOrBlank()) {
                                tx.update(
                                    snap.reference,
                                    mapOf(
                                        "occupantId" to "",
                                        "occupantName" to "",
                                        "occupantAvatarUrl" to "",
                                        "occupantVipLevel" to 0L,
                                        "occupantGender" to "UNSPECIFIED",
                                        "muted" to true,
                                        "speaking" to false,
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                )
                            }
                        }
                    }

                    // Non-admin users may leave by deleting their own room session and
                    // clearing their own speaker seat. They are not allowed to update the
                    // parent room document; live counts are derived from room sessions/seats.
                    if (loadedRoom.isRoomAdmin(uid)) {
                        val hostSeatedCount = if (loadedRoom.effectiveOwnerOnline) 1L else 0L
                        tx.update(
                            roomRef,
                            mapOf(
                                "listenerCount" to updatedListenerCount,
                                "activeSpeakersCount" to (hostSeatedCount + if (noActiveManager) 0L else occupiedSpeakers.toLong()).coerceIn(0L, 9L),
                                "activeAdminIds" to remainingActiveAdmins,
                                "status" to "LIVE",
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun promoteOrDemoteRoomAdmin(
        roomId: String,
        targetUserId: String,
        targetUsername: String,
        promote: Boolean
    ): Result<Unit> {
        val path = "rooms/$roomId"
        return try {
            val uid = requireUserId()
            require(targetUserId.isNotBlank() && targetUserId != uid) { "Select another user in the room." }
            val roomRef = db.collection("rooms").document(roomId)
            val listenerRef = roomRef.collection("listeners").document(targetUserId)

            db.runTransaction { tx ->
                val roomSnap = tx.get(roomRef)
                val loadedRoom = roomSnap.toObject(VoiceRoom::class.java)
                    ?: throw IllegalStateException("Room not found.")
                check(loadedRoom.isOwner(uid)) { "Only the Room Owner can manage Room Admins." }
                val listenerSnap = tx.get(listenerRef)
                val seatSnaps = (1..VoiceStage.SPEAKER_SEAT_COUNT).map { idx ->
                    tx.get(roomRef.collection("seats").document(idx.toString()))
                }
                val targetInRoom = listenerSnap.exists() ||
                    seatSnaps.any { it.getString("occupantId") == targetUserId }

                val nextAdminIds = if (promote) {
                    (loadedRoom.adminIds + targetUserId).distinct().take(10)
                } else {
                    loadedRoom.adminIds.filter { it != targetUserId }
                }
                val nextActiveAdminIds = if (promote && targetInRoom) {
                    (loadedRoom.activeAdminIds + targetUserId).filter { it in nextAdminIds }.distinct()
                } else {
                    loadedRoom.activeAdminIds.filter { it in nextAdminIds }
                }

                tx.update(
                    roomRef,
                    mapOf(
                        "adminIds" to nextAdminIds,
                        "activeAdminIds" to nextActiveAdminIds,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    roomRef.collection("messages").document(),
                    mapOf(
                        "senderId" to uid,
                        "senderName" to loadedRoom.effectiveOwnerName,
                        "senderVipLevel" to 0L,
                        "senderGender" to "UNSPECIFIED",
                        "text" to if (promote) {
                            "$targetUsername is now a Room Admin."
                        } else {
                            "$targetUsername is no longer a Room Admin."
                        },
                        "type" to "SYSTEM",
                        "createdAt" to FieldValue.serverTimestamp()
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

    suspend fun joinSpeakerSeat(
        room: VoiceRoom,
        seatIndex: Int,
        user: UserProfile
    ): Result<Unit> {
        val path = "rooms/${room.id}/seats/$seatIndex"
        return try {
            val uid = requireUserId()
            check(uid == user.userId)
            require(seatIndex in 1..VoiceStage.SPEAKER_SEAT_COUNT) {
                "Speakers can only join speaker seats 1..8."
            }
            require(!room.isOwner(uid)) { "Host already occupies dedicated Host Seat 0." }

            val roomRef = db.collection("rooms").document(room.id)
            val listenerRef = roomRef.collection("listeners").document(uid)
            // Ignore orphaned seat occupants whose room heartbeat has expired. This
            // prevents stale seats from blocking a new member on another device.
            val cutoffMs = System.currentTimeMillis() - ROOM_SESSION_STALE_AFTER_MS
            val activeSessionIds = roomRef.collection("room_sessions").get().await()
                .documents.filter { doc ->
                    val seenAt = doc.getTimestamp("lastSeenAt")?.toDate()?.time ?: 0L
                    seenAt > 0L && seenAt >= cutoffMs
                }.map { it.id }.toSet()

            db.runTransaction { tx ->
                val roomSnap = tx.get(roomRef)
                val seatSnaps = (0..VoiceStage.SPEAKER_SEAT_COUNT).map { idx ->
                    tx.get(roomRef.collection("seats").document(idx.toString()))
                }
                val partnerSeatSnap = tx.get(roomRef.collection("partner_seat").document("current"))
                val listenerSnap = tx.get(listenerRef)

                check(roomSnap.exists()) { "Room no longer exists." }
                val loadedRoom = roomSnap.toObject(VoiceRoom::class.java) ?: room
                check(loadedRoom.status == "LIVE") { "This room is no longer live." }
                val currentSeat = seatSnaps.firstOrNull { it.getString("occupantId") == uid }
                val isMovingFromPartner = partnerSeatSnap.getString("occupantId") == uid
                val isAlreadySeated = currentSeat != null || isMovingFromPartner
                check(!isAlreadySeated || (loadedRoom.isRoomAdmin(uid) && !loadedRoom.isOwner(uid))) {
                    "Leave your current seat before joining another speaker seat."
                }
                val seats = seatSnaps.mapNotNull { snap ->
                    snap.toObject(VoiceSeat::class.java)?.let { seat ->
                        if (!seat.isHostSeat && seat.occupantId.isNotBlank() &&
                            (seat.occupantId !in activeSessionIds || seat.occupantId == uid)
                        ) seat.copy(
                            occupantId = "",
                            occupantName = "",
                            occupantAvatarUrl = "",
                            occupantVipLevel = 0L,
                            occupantGender = "UNSPECIFIED",
                            muted = true,
                            speaking = false
                        ) else seat
                    }
                }
                val stage = VoiceStage.buildStrictNineSeatStage(loadedRoom, seats)

                VoiceStage.canAssignUserToSeat(
                    room = loadedRoom,
                    stage = stage,
                    targetSeatIndex = seatIndex,
                    candidateUserId = uid
                ).getOrThrow()

                if (currentSeat != null) {
                    tx.update(
                        roomRef.collection("seats").document(currentSeat.id),
                        mapOf(
                            "occupantId" to "",
                            "occupantName" to "",
                            "occupantAvatarUrl" to "",
                            "occupantVipLevel" to 0L,
                            "occupantGender" to "UNSPECIFIED",
                            "muted" to true,
                            "speaking" to false,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                if (isMovingFromPartner) {
                    tx.update(
                        roomRef.collection("partner_seat").document("current"),
                        mapOf(
                            "occupantId" to "",
                            "occupantName" to "",
                            "occupantAvatarUrl" to "",
                            "occupantVipLevel" to 0L,
                            "muted" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                tx.update(
                    roomRef.collection("seats").document(seatIndex.toString()),
                    mapOf(
                        "occupantId" to uid,
                        "occupantName" to user.username,
                        "occupantAvatarUrl" to user.avatarUrl,
                        "occupantVipLevel" to user.vipLevel,
                        "occupantGender" to user.gender,
                        "muted" to false,
                        "speaking" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                var nextListenerCount = loadedRoom.listenerCount
                if (listenerSnap.exists()) {
                    tx.delete(listenerRef)
                    nextListenerCount = (nextListenerCount - 1L).coerceAtLeast(0L)
                }

                // Ordinary speakers are not allowed to write the parent room document by
                // Firestore rules. Seat occupancy and listener removal are the authoritative
                // writes; live speaker/listener counts are derived from room_sessions + seats.
                // Avoid failing an otherwise valid seat join with PERMISSION_DENIED.
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendSeatInvitation(
        room: VoiceRoom,
        seatIndex: Int,
        userId: String,
        username: String,
        avatarUrl: String,
        vipLevel: Long,
        gender: String = "UNSPECIFIED"
    ): Result<Unit> {
        val path = "rooms/${room.id}/speaker_requests/$userId"
        return try {
            val uid = requireUserId()
            check(room.isManager(uid)) { "Only the Room Owner or a Room Admin can invite users to seats." }
            require(seatIndex in 1..VoiceStage.SPEAKER_SEAT_COUNT || seatIndex == 9) { "Invalid speaker or Partner Seat." }
            require(userId.isNotBlank() && userId != uid) { "Choose another room member." }

            val roomRef = db.collection("rooms").document(room.id)
            val requestRef = roomRef.collection("speaker_requests").document(userId)
            val userRef = db.collection("users").document(userId)
            db.runTransaction { tx ->
                val roomSnap = tx.get(roomRef)
                val requestSnap = tx.get(requestRef)
                val seatSnaps = (1..VoiceStage.SPEAKER_SEAT_COUNT).map { tx.get(roomRef.collection("seats").document(it.toString())) }
                val partnerRef = roomRef.collection("partner_seat").document("current")
                val partnerSnap = tx.get(partnerRef)
                val userSnap = if (gender == "UNSPECIFIED") tx.get(userRef) else null
                val loadedRoom = roomSnap.toObject(VoiceRoom::class.java) ?: room
                check(loadedRoom.isManager(uid)) { "Only the Room Owner or a Room Admin can invite users to seats." }
                check(loadedRoom.status == "LIVE" && !loadedRoom.locked) { "This room is not accepting seat invitations." }
                if (seatIndex == 9) {
                    check(loadedRoom.partnerSeatEnabled && !loadedRoom.partnerSeatLocked) { "Partner Seat is disabled or locked." }
                    check(partnerSnap.getString("occupantId").isNullOrBlank()) { "Partner Seat is occupied." }
                } else {
                    check(seatSnaps.firstOrNull { it.id == seatIndex.toString() }?.let {
                        it.getString("occupantId").isNullOrBlank() && it.getBoolean("seatLocked") != true
                    } == true) { "Seat $seatIndex is occupied or locked." }
                }
                check(seatSnaps.none { it.getString("occupantId") == userId } && partnerSnap.getString("occupantId") != userId) { "This user is already seated." }
                val resolvedGender = if (gender != "UNSPECIFIED") gender else userSnap?.getString("gender") ?: "UNSPECIFIED"
                val payload = mapOf(
                    "userId" to userId,
                    "hostId" to loadedRoom.hostId,
                    "username" to username,
                    "avatarUrl" to avatarUrl,
                    "vipLevel" to vipLevel,
                    "preferredSeatIndex" to seatIndex.toLong(),
                    "status" to "INVITED",
                    "createdAt" to (if (requestSnap.exists()) requestSnap.get("createdAt") ?: FieldValue.serverTimestamp() else FieldValue.serverTimestamp()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (requestSnap.exists()) tx.update(requestRef, payload) else tx.set(requestRef, payload)
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun respondToSeatInvitation(roomId: String, request: SpeakerRequest, accept: Boolean): Result<Unit> {
        val path = "rooms/$roomId/speaker_requests/${request.userId}"
        return try {
            val uid = requireUserId()
            check(uid == request.userId) { "This invitation belongs to another user." }
            val roomRef = db.collection("rooms").document(roomId)
            val requestRef = roomRef.collection("speaker_requests").document(uid)
            val listenerRef = roomRef.collection("listeners").document(uid)
            val userRef = db.collection("users").document(uid)
            db.runTransaction { tx ->
                val roomSnap = tx.get(roomRef)
                val requestSnap = tx.get(requestRef)
                check(requestSnap.exists() && requestSnap.getString("status") == "INVITED") {
                    "This seat invitation is no longer active."
                }
                if (!accept) {
                    tx.update(requestRef, mapOf("status" to "REJECTED", "updatedAt" to FieldValue.serverTimestamp()))
                } else {
                    val loadedRoom = roomSnap.toObject(VoiceRoom::class.java) ?: throw IllegalStateException("Room not found.")
                    check(loadedRoom.status == "LIVE" && !loadedRoom.locked) { "This room is not accepting seat invitations." }
                    val seatIndex = requestSnap.getLong("preferredSeatIndex")?.toInt() ?: 0
                    require(seatIndex in 1..VoiceStage.SPEAKER_SEAT_COUNT || seatIndex == 9) { "Invalid invited seat." }
                    val seatRefs = (1..VoiceStage.SPEAKER_SEAT_COUNT).map { roomRef.collection("seats").document(it.toString()) }
                    val seatSnaps = seatRefs.map { tx.get(it) }
                    val partnerRef = roomRef.collection("partner_seat").document("current")
                    val partnerSnap = tx.get(partnerRef)
                    val listenerSnap = tx.get(listenerRef)
                    val userSnap = tx.get(userRef)
                    check(seatSnaps.none { it.getString("occupantId") == uid } && partnerSnap.getString("occupantId") != uid) { "You are already seated." }
                    val resolvedGender = userSnap.getString("gender") ?: "UNSPECIFIED"
                    val occupantPayload = mapOf(
                        "occupantId" to uid,
                        "occupantName" to requestSnap.getString("username").orEmpty(),
                        "occupantAvatarUrl" to requestSnap.getString("avatarUrl").orEmpty(),
                        "occupantVipLevel" to (requestSnap.getLong("vipLevel") ?: 0L),
                        "muted" to false,
                        "seatLocked" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (seatIndex == 9) {
                        check(loadedRoom.partnerSeatEnabled && !loadedRoom.partnerSeatLocked) { "Partner Seat is disabled or locked." }
                        check(partnerSnap.getString("occupantId").isNullOrBlank()) { "Partner Seat is no longer available." }
                        tx.set(partnerRef, occupantPayload)
                    } else {
                        val targetSeat = seatSnaps.firstOrNull { it.id == seatIndex.toString() }
                            ?: throw IllegalStateException("Invited seat no longer exists.")
                        check(targetSeat.getString("occupantId").isNullOrBlank() && targetSeat.getBoolean("seatLocked") != true) {
                            "Seat $seatIndex is no longer available."
                        }
                        tx.update(roomRef.collection("seats").document(seatIndex.toString()), occupantPayload + mapOf(
                            "occupantGender" to resolvedGender,
                            "speaking" to false
                        ))
                    }
                    if (listenerSnap.exists()) tx.delete(listenerRef)
                    val currentListeners = loadedRoom.listenerCount
                    val currentSpeakers = loadedRoom.activeSpeakersCount
                    tx.update(roomRef, mapOf(
                        "listenerCount" to (currentListeners - if (listenerSnap.exists()) 1L else 0L).coerceAtLeast(0L),
                        "activeSpeakersCount" to (currentSpeakers + 1L).coerceAtMost(if (seatIndex == 9) 10L else 9L),
                        "lastSpeakerSeatJoinUserId" to uid,
                        "lastSpeakerSeatJoinSeatIndex" to seatIndex.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ))
                    tx.update(requestRef, mapOf("status" to "ACCEPTED", "updatedAt" to FieldValue.serverTimestamp()))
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

    suspend fun assignUserToSeatByHost(
        room: VoiceRoom,
        seatIndex: Int,
        userId: String,
        username: String,
        avatarUrl: String,
        vipLevel: Long,
        gender: String = "UNSPECIFIED"
    ): Result<Unit> = sendSeatInvitation(
        room = room,
        seatIndex = seatIndex,
        userId = userId,
        username = username,
        avatarUrl = avatarUrl,
        vipLevel = vipLevel,
        gender = gender
    )

    suspend fun joinPartnerSeat(room: VoiceRoom, user: UserProfile): Result<Unit> {
        val path = "rooms/${room.id}/partner_seat/current"
        return try {
            val uid = requireUserId()
            check(uid == user.userId) { "Signed-in user mismatch." }
            check(!room.isOwner(uid)) { "The room host cannot occupy the Partner Seat." }
            val roomRef = db.collection("rooms").document(room.id)
            val partnerRef = roomRef.collection("partner_seat").document("current")
            val listenerRef = roomRef.collection("listeners").document(uid)
            val seatRefs = (1..VoiceStage.SPEAKER_SEAT_COUNT).map {
                roomRef.collection("seats").document(it.toString())
            }
            db.runTransaction { tx ->
                val roomSnap = tx.get(roomRef)
                val partnerSnap = tx.get(partnerRef)
                val listenerSnap = tx.get(listenerRef)
                val regularSeatSnaps = seatRefs.map { tx.get(it) }
                check(roomSnap.exists()) { "Room no longer exists." }
                val loadedRoom = roomSnap.toObject(VoiceRoom::class.java) ?: room
                check(loadedRoom.status == "LIVE") { "This room is no longer live." }
                check(loadedRoom.partnerSeatEnabled) { "Partner Seat is disabled." }
                check(!loadedRoom.partnerSeatLocked) { "Partner Seat is locked." }
                check(!loadedRoom.isOwner(uid)) { "The room host cannot occupy the Partner Seat." }
                check(regularSeatSnaps.none { it.getString("occupantId") == uid }) {
                    "Leave your regular speaker seat before joining Partner Seat."
                }
                val currentPartnerOccupantId = partnerSnap.getString("occupantId").orEmpty()
                // Make join idempotent: a repeated tap from the same user while the
                // realtime seat listener is catching up must not report "already occupied".
                check(currentPartnerOccupantId.isBlank() || currentPartnerOccupantId == uid) {
                    "Partner Seat is already occupied."
                }
                tx.set(partnerRef, mapOf(
                    "occupantId" to uid,
                    "occupantName" to user.username,
                    "occupantAvatarUrl" to user.avatarUrl,
                    "occupantVipLevel" to user.vipLevel,
                    "muted" to false,
                    "seatLocked" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                ))
                if (listenerSnap.exists()) tx.delete(listenerRef)
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun moderatePartnerSeat(roomId: String, muted: Boolean? = null, remove: Boolean = false): Result<Unit> {
        val path = "rooms/$roomId/partner_seat/current"
        return try {
            val uid = requireUserId()
            val roomRef = db.collection("rooms").document(roomId)
            val partnerRef = roomRef.collection("partner_seat").document("current")
            db.runTransaction { tx ->
                val roomSnap = tx.get(roomRef)
                val partnerSnap = tx.get(partnerRef)
                val occupantId = partnerSnap.getString("occupantId").orEmpty()
                val listenerRef = if (occupantId.isNotBlank()) roomRef.collection("listeners").document(occupantId) else null
                val listenerSnap = listenerRef?.let { tx.get(it) }
                val loadedRoom = roomSnap.toObject(VoiceRoom::class.java)
                    ?: throw IllegalStateException("Room not found.")
                check(loadedRoom.isManager(uid)) { "Only the Room Owner or Room Admin can moderate Partner Seat." }
                check(partnerSnap.exists()) { "Partner Seat is not initialized." }
                if (remove) {
                    check(occupantId.isNotBlank()) { "Partner Seat is empty." }
                }
                val changes = if (remove) {
                    mapOf(
                        "occupantId" to "",
                        "occupantName" to "",
                        "occupantAvatarUrl" to "",
                        "occupantVipLevel" to 0L,
                        "muted" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                } else {
                    mapOf("muted" to (muted ?: true), "updatedAt" to FieldValue.serverTimestamp())
                }
                tx.update(partnerRef, changes)
                if (remove && listenerRef != null && listenerSnap?.exists() != true) {
                    tx.set(listenerRef, mapOf(
                        "userId" to occupantId,
                        "username" to partnerSnap.getString("occupantName").orEmpty(),
                        "avatarUrl" to partnerSnap.getString("occupantAvatarUrl").orEmpty(),
                        "vipLevel" to (partnerSnap.getLong("occupantVipLevel") ?: 0L),
                        "gender" to "UNSPECIFIED",
                        "role" to "LISTENER",
                        "joinedAt" to FieldValue.serverTimestamp(),
                        "lastSeenAt" to FieldValue.serverTimestamp()
                    ))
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

    suspend fun leavePartnerSeat(roomId: String, user: UserProfile): Result<Unit> {
        val path = "rooms/$roomId/partner_seat/current"
        return try {
            val uid = requireUserId()
            check(uid == user.userId) { "Signed-in user mismatch." }
            val roomRef = db.collection("rooms").document(roomId)
            val partnerRef = roomRef.collection("partner_seat").document("current")
            val listenerRef = roomRef.collection("listeners").document(uid)
            val musicStateRef = roomRef.collection("music").document("state")
            if (MusicLibraryClient(auth).isConfigured) MusicLibraryClient(auth).deleteMyRoomTracks(roomId)
            db.runTransaction { tx ->
                val roomSnap = tx.get(roomRef)
                val partnerSnap = tx.get(partnerRef)
                val listenerSnap = tx.get(listenerRef)
                val musicStateSnap = tx.get(musicStateRef)
                check(roomSnap.exists()) { "Room no longer exists." }
                check(partnerSnap.exists() && partnerSnap.getString("occupantId") == uid) {
                    "You are no longer in Partner Seat."
                }
                tx.set(partnerRef, mapOf(
                    "occupantId" to "",
                    "occupantName" to "",
                    "occupantAvatarUrl" to "",
                    "occupantVipLevel" to 0L,
                    "muted" to true,
                    "seatLocked" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                ))
                if (!listenerSnap.exists()) tx.set(listenerRef, mapOf(
                    "userId" to uid,
                    "username" to user.username,
                    "avatarUrl" to user.avatarUrl,
                    "vipLevel" to user.vipLevel,
                    "gender" to user.gender,
                    "role" to "LISTENER",
                    "joinedAt" to FieldValue.serverTimestamp(),
                    "lastSeenAt" to FieldValue.serverTimestamp()
                ))
                // Leaving Partner Seat removes only this user's tracks. Other
                // speakers' active/queued songs remain in their original order.
                if (musicStateSnap.exists()) {
                    val activeId = musicStateSnap.getString("trackId").orEmpty()
                    val activeOwner = musicStateSnap.getString("trackAddedByUserId").orEmpty()
                    val queue = (musicStateSnap.get("queueTrackIds") as? List<*>)
                        .orEmpty().filterIsInstance<String>()
                    val owners = (musicStateSnap.get("queueTrackAddedByUserIds") as? Map<*, *>)
                        .orEmpty().mapNotNull { entry ->
                            val trackId = entry.key as? String
                            val ownerId = entry.value as? String
                            if (trackId != null && ownerId != null) trackId to ownerId else null
                        }.toMap(mutableMapOf<String, String>())
                    val keptQueue = queue.filter { owners[it] != uid }
                    owners.keys.retainAll(keptQueue.toSet())
                    val removeActive = activeId.isNotBlank() && activeOwner == uid
                    if (removeActive || keptQueue != queue) {
                        val nextId = if (removeActive) keptQueue.firstOrNull().orEmpty() else activeId
                        val nextQueue = if (removeActive && nextId.isNotBlank()) keptQueue.drop(1) else keptQueue
                        tx.set(musicStateRef, mapOf(
                            "trackId" to nextId,
                            "trackAddedByUserId" to if (removeActive) owners[nextId].orEmpty() else activeOwner,
                            "status" to if (nextId.isBlank()) "STOPPED" else musicStateSnap.getString("status") ?: "PLAYING",
                            "positionMs" to 0L,
                            "queueTrackIds" to nextQueue,
                            "queueTrackAddedByUserIds" to owners,
                            "updatedBy" to uid,
                            "updatedAt" to FieldValue.serverTimestamp()
                        ), com.google.firebase.firestore.SetOptions.merge())
                    }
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

    suspend fun vacateSpeakerSeat(roomId: String, seatIndex: Int, user: UserProfile): Result<Unit> {
        val path = "rooms/$roomId/seats/$seatIndex"
        return try {
            val uid = requireUserId()
            require(seatIndex in 1..VoiceStage.SPEAKER_SEAT_COUNT) { "Host cannot vacate Seat 0 without transferring ownership." }
            val roomRef = db.collection("rooms").document(roomId)
            val targetSeatRef = roomRef.collection("seats").document(seatIndex.toString())
            val listenerRef = roomRef.collection("listeners").document(uid)
            val musicStateRef = roomRef.collection("music").document("state")
            if (MusicLibraryClient(auth).isConfigured) MusicLibraryClient(auth).deleteMyRoomTracks(roomId)

            db.runTransaction { tx ->
                val roomSnap = tx.get(roomRef)
                val seatSnaps = (1..VoiceStage.SPEAKER_SEAT_COUNT).map { idx ->
                    tx.get(roomRef.collection("seats").document(idx.toString()))
                }
                val listenerSnap = tx.get(listenerRef)
                val musicStateSnap = tx.get(musicStateRef)

                val targetSnap = seatSnaps.firstOrNull { it.id == seatIndex.toString() }
                check(targetSnap != null && targetSnap.getString("occupantId") == uid) {
                    "You are no longer seated in Seat $seatIndex."
                }

                tx.update(
                    targetSeatRef,
                    mapOf(
                        "occupantId" to "",
                        "occupantName" to "",
                        "occupantAvatarUrl" to "",
                        "occupantVipLevel" to 0L,
                        "occupantGender" to "UNSPECIFIED",
                        "muted" to true,
                        "speaking" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    listenerRef,
                    mapOf(
                        "userId" to uid,
                        "username" to user.username,
                        "avatarUrl" to user.avatarUrl,
                        "vipLevel" to user.vipLevel,
                        "gender" to user.gender,
                        "role" to "LISTENER",
                        "joinedAt" to FieldValue.serverTimestamp(),
                        "lastSeenAt" to FieldValue.serverTimestamp()
                    )
                )

                if (musicStateSnap.exists()) {
                    val activeId = musicStateSnap.getString("trackId").orEmpty()
                    val activeOwner = musicStateSnap.getString("trackAddedByUserId").orEmpty()
                    val queue = (musicStateSnap.get("queueTrackIds") as? List<*>).orEmpty().filterIsInstance<String>()
                    val owners = (musicStateSnap.get("queueTrackAddedByUserIds") as? Map<*, *>)
                        .orEmpty().mapNotNull { entry ->
                val ownerKey = entry.key as? String
                val ownerValue = entry.value as? String
                if (ownerKey != null && ownerValue != null) ownerKey to ownerValue else null
            }.toMap(mutableMapOf<String, String>())
                    val keptQueue = queue.filter { owners[it] != uid }
                    owners.keys.retainAll(keptQueue.toSet())
                    val removeActive = activeId.isNotBlank() && activeOwner == uid
                    if (removeActive || keptQueue != queue) {
                        val nextId = if (removeActive) keptQueue.firstOrNull().orEmpty() else activeId
                        val nextQueue = if (removeActive && nextId.isNotBlank()) keptQueue.drop(1) else keptQueue
                        tx.set(musicStateRef, mapOf(
                            "trackId" to nextId,
                            "trackAddedByUserId" to if (removeActive) owners[nextId].orEmpty() else activeOwner,
                            "status" to if (nextId.isBlank()) "STOPPED" else musicStateSnap.getString("status") ?: "PLAYING",
                            "positionMs" to 0L,
                            "queueTrackIds" to nextQueue,
                            "queueTrackAddedByUserIds" to owners,
                            "updatedBy" to uid,
                            "updatedAt" to FieldValue.serverTimestamp()
                        ), com.google.firebase.firestore.SetOptions.merge())
                    }
                }

                val loadedRoom = roomSnap.toObject(VoiceRoom::class.java)
                val currentListeners = roomSnap.getLong("listenerCount") ?: 0L
                val nextListeners = if (listenerSnap.exists()) currentListeners else currentListeners + 1L
                val remainingSpeakers = seatSnaps.count {
                    it.id != seatIndex.toString() && !it.getString("occupantId").isNullOrBlank()
                }
                val hostCount = if (loadedRoom?.effectiveOwnerOnline != false) 1L else 0L
                tx.update(
                    roomRef,
                    mapOf(
                        "listenerCount" to nextListeners,
                        "activeSpeakersCount" to (hostCount + remainingSpeakers).coerceIn(0L, 9L),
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

    suspend fun toggleSeatMute(roomId: String, seat: VoiceSeat, muted: Boolean): Result<Unit> {
        val path = "rooms/$roomId/seats/${seat.seatIndex}"
        return try {
            requireUserId()
            val seatRef = db.collection("rooms").document(roomId)
                .collection("seats").document(seat.seatIndex.toString())
            seatRef.update(
                mapOf(
                    "muted" to muted,
                    "speaking" to !muted,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            // The awaited update is the server acknowledgement. A second forced
            // SERVER read can fail on a transient connection even after the write
            // succeeded, preventing the ViewModel from enabling/disabling the mic.
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleSeatLock(roomId: String, seatIndex: Int, locked: Boolean): Result<Unit> {
        val path = "rooms/$roomId/seats/$seatIndex"
        return try {
            val uid = requireUserId()
            require(seatIndex in 1..VoiceStage.SPEAKER_SEAT_COUNT) {
                "Only regular speaker seats 1..8 can be locked."
            }
            val roomRef = db.collection("rooms").document(roomId)
            val seatRef = roomRef.collection("seats").document(seatIndex.toString())

            // Check the current server-side room role in the same transaction as the seat update.
            db.runTransaction { tx ->
                val roomSnap = tx.get(roomRef)
                val seatSnap = tx.get(seatRef)
                val loadedRoom = roomSnap.toObject(VoiceRoom::class.java)
                    ?: throw IllegalStateException("Room not found.")
                check(loadedRoom.isManager(uid)) {
                    "Only the Room Owner or a Room Admin can lock or unlock seats."
                }
                check(seatSnap.exists()) { "Seat $seatIndex was not found in this room." }
                tx.update(
                    seatRef,
                    mapOf(
                        "seatLocked" to locked,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            // Verify the committed server value before reporting success to the room UI.
            val verifiedSeat = seatRef.get(Source.SERVER).await()
            val actualLocked = verifiedSeat.getBoolean("seatLocked")
                ?: throw IllegalStateException("Seat lock value is missing on the server.")
            check(actualLocked == locked) {
                "Seat lock update was not saved. Server still reports seat $seatIndex as " +
                    (if (actualLocked) "locked." else "open.")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun muteAllSpeakers(roomId: String): Result<Unit> {
        val path = "rooms/$roomId/seats"
        return try {
            val uid = requireUserId()
            val roomRef = db.collection("rooms").document(roomId)
            val roomSnap = roomRef.get().await()
            val loadedRoom = roomSnap.toObject(VoiceRoom::class.java)
            check(loadedRoom?.isManager(uid) == true) { "Only the Room Owner or a Room Admin can mute all speakers." }
            val batch = db.batch()
            for (idx in 1..VoiceStage.SPEAKER_SEAT_COUNT) {
                batch.update(
                    roomRef.collection("seats").document(idx.toString()),
                    mapOf(
                        "muted" to true,
                        "speaking" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun kickRoomMember(roomId: String, targetUserId: String): Result<Unit> {
        val path = "rooms/$roomId"
        return try {
            val uid = requireUserId()
            require(targetUserId.isNotBlank() && targetUserId != uid) { "Select another room member." }
            val roomRef = db.collection("rooms").document(roomId)
            val listenerRef = roomRef.collection("listeners").document(targetUserId)
            val sessionRef = roomRef.collection("room_sessions").document(targetUserId)
            db.runTransaction { tx ->
                val roomSnap = tx.get(roomRef)
                val loadedRoom = roomSnap.toObject(VoiceRoom::class.java)
                    ?: throw IllegalStateException("Room not found.")
                check(loadedRoom.isManager(uid)) { "Only the Room Owner or a Room Admin can kick members." }
                check(!loadedRoom.isOwner(targetUserId)) { "The Room Owner cannot be kicked." }
                check(loadedRoom.isOwner(uid) || !loadedRoom.isRoomAdmin(targetUserId)) {
                    "Only the Owner can kick another Room Admin."
                }
                val listenerSnap = tx.get(listenerRef)
                val sessionSnap = tx.get(sessionRef)
                val seatRefs = (1..VoiceStage.SPEAKER_SEAT_COUNT).map {
                    roomRef.collection("seats").document(it.toString())
                }
                val seatSnaps = seatRefs.map { tx.get(it) }
                val partnerRef = roomRef.collection("partner_seat").document("current")
                val partnerSnap = tx.get(partnerRef)
                val targetSeat = seatSnaps.indexOfFirst { it.getString("occupantId") == targetUserId }
                val isPartnerOccupant = partnerSnap.getString("occupantId") == targetUserId
                check(listenerSnap.exists() || sessionSnap.exists() || targetSeat >= 0 || isPartnerOccupant) {
                    "This user is no longer in the room."
                }
                if (listenerSnap.exists()) tx.delete(listenerRef)
                if (sessionSnap.exists()) tx.delete(sessionRef)
                if (targetSeat >= 0) {
                    tx.update(seatRefs[targetSeat], mapOf(
                        "occupantId" to "",
                        "occupantName" to "",
                        "occupantAvatarUrl" to "",
                        "occupantVipLevel" to 0L,
                        "occupantGender" to "UNSPECIFIED",
                        "muted" to true,
                        "speaking" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ))
                }
                if (isPartnerOccupant) {
                    tx.update(partnerRef, mapOf(
                        "occupantId" to "",
                        "occupantName" to "",
                        "occupantAvatarUrl" to "",
                        "occupantVipLevel" to 0L,
                        "muted" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ))
                }
                val remainingSpeakers = seatSnaps.count {
                    it.getString("occupantId").orEmpty().isNotBlank() && it.getString("occupantId") != targetUserId
                }
                val remainingPartnerSpeaker = if (
                    !isPartnerOccupant && partnerSnap.getString("occupantId").orEmpty().isNotBlank()
                ) 1 else 0
                val blockedProfile = when {
                    targetSeat >= 0 -> mapOf(
                        "username" to seatSnaps[targetSeat].getString("occupantName").orEmpty(),
                        "avatarUrl" to seatSnaps[targetSeat].getString("occupantAvatarUrl").orEmpty()
                    )
                    isPartnerOccupant -> mapOf(
                        "username" to partnerSnap.getString("occupantName").orEmpty(),
                        "avatarUrl" to partnerSnap.getString("occupantAvatarUrl").orEmpty()
                    )
                    listenerSnap.exists() -> mapOf(
                        "username" to listenerSnap.getString("username").orEmpty(),
                        "avatarUrl" to listenerSnap.getString("avatarUrl").orEmpty()
                    )
                    else -> mapOf("username" to targetUserId, "avatarUrl" to "")
                }
                tx.update(roomRef, mapOf(
                    "bannedUserProfiles.$targetUserId" to blockedProfile,
                    "bannedUserIds" to FieldValue.arrayUnion(targetUserId),
                    "adminIds" to FieldValue.arrayRemove(targetUserId),
                    "activeAdminIds" to FieldValue.arrayRemove(targetUserId),
                    "listenerCount" to (loadedRoom.listenerCount - if (listenerSnap.exists()) 1L else 0L).coerceAtLeast(0L),
                    "activeSpeakersCount" to ((if (loadedRoom.effectiveOwnerOnline) 1 else 0) + remainingSpeakers + remainingPartnerSpeaker).coerceIn(0, 10).toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ))
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun unblockRoomMember(roomId: String, targetUserId: String): Result<Unit> {
        val path = "rooms/$roomId"
        return try {
            val uid = requireUserId()
            require(targetUserId.isNotBlank() && targetUserId != uid)
            val roomRef = db.collection("rooms").document(roomId)
            db.runTransaction { tx ->
                val roomSnap = tx.get(roomRef)
                val loadedRoom = roomSnap.toObject(VoiceRoom::class.java)
                    ?: throw IllegalStateException("Room not found.")
                check(loadedRoom.isOwner(uid)) { "Only the Room Owner can unblock members." }
                tx.update(
                    roomRef,
                    mapOf(
                        "bannedUserIds" to FieldValue.arrayRemove(targetUserId),
                        "bannedUserProfiles.$targetUserId" to FieldValue.delete(),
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

    suspend fun hostRemoveSpeaker(roomId: String, seatIndex: Int): Result<Unit> {
        val path = "rooms/$roomId/seats/$seatIndex"
        return try {
            val uid = requireUserId()
            require(seatIndex in 1..VoiceStage.SPEAKER_SEAT_COUNT)
            val roomRef = db.collection("rooms").document(roomId)
            val targetSeatRef = roomRef.collection("seats").document(seatIndex.toString())

            db.runTransaction { tx ->
                val roomSnap = tx.get(roomRef)
                val loadedRoom = roomSnap.toObject(VoiceRoom::class.java)
                check(loadedRoom?.isManager(uid) == true) { "Only the Room Owner or a Room Admin can remove speakers." }
                val seatSnaps = (1..VoiceStage.SPEAKER_SEAT_COUNT).map { idx ->
                    tx.get(roomRef.collection("seats").document(idx.toString()))
                }
                val targetSnap = seatSnaps.firstOrNull { it.id == seatIndex.toString() }
                val targetId = targetSnap?.getString("occupantId").orEmpty()
                if (targetSnap != null && targetId.isNotBlank()) {
                    val listenerRef = roomRef.collection("listeners").document(targetId)
                    val listenerSnap = tx.get(listenerRef)
                    tx.update(targetSeatRef, mapOf(
                        "occupantId" to "",
                        "occupantName" to "",
                        "occupantAvatarUrl" to "",
                        "occupantVipLevel" to 0L,
                        "occupantGender" to "UNSPECIFIED",
                        "muted" to true,
                        "speaking" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ))
                    if (!listenerSnap.exists()) {
                        tx.set(listenerRef, mapOf(
                            "userId" to targetId,
                            "username" to targetSnap.getString("occupantName").orEmpty(),
                            "avatarUrl" to targetSnap.getString("occupantAvatarUrl").orEmpty(),
                            "vipLevel" to (targetSnap.getLong("occupantVipLevel") ?: 0L),
                            "gender" to targetSnap.getString("occupantGender").orEmpty().ifBlank { "UNSPECIFIED" },
                            "role" to "LISTENER",
                            "joinedAt" to FieldValue.serverTimestamp(),
                            "lastSeenAt" to FieldValue.serverTimestamp()
                        ))
                    }
                    val remainingSpeakers = seatSnaps.count {
                        it.id != seatIndex.toString() && !it.getString("occupantId").isNullOrBlank()
                    }
                    val hostCount = if (loadedRoom.effectiveOwnerOnline) 1L else 0L
                    tx.update(roomRef, mapOf(
                        "listenerCount" to (loadedRoom.listenerCount + if (listenerSnap.exists()) 0L else 1L),
                        "activeSpeakersCount" to (hostCount + remainingSpeakers).coerceIn(0L, 9L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ))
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

    suspend fun updateRoomSettings(
        roomId: String,
        title: String,
        announcement: String,
        category: String? = null,
        coverKey: String,
        keepCustomCover: Boolean,
        backgroundKey: String = "scarlet_moon",
        locked: Boolean,
        newRawPassword: String?
    ): Result<Unit> {
        val path = "rooms/$roomId"
        return try {
            requireUserId()
            val cleanTitle = title.trim().take(60)
            require(cleanTitle.length >= 2) { "Room title must be at least 2 characters." }
            val updates = mutableMapOf<String, Any>(
                "title" to cleanTitle,
                "announcement" to announcement.trim().take(200),
                "locked" to locked,
                "coverKey" to coverKey,
                "roomBackgroundKey" to backgroundKey.take(40),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!category.isNullOrBlank()) {
                updates["category"] = category
            }
            if (!keepCustomCover) {
                updates["coverUrl"] = ""
            }
            if (newRawPassword != null) {
                updates["hasPassword"] = newRawPassword.isNotBlank()
                updates["passcodeHash"] = hashPasscode(newRawPassword)
            }
            db.collection("rooms").document(roomId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveRoomCover(roomId: String, uri: android.net.Uri): Result<Unit> {
        val path = "rooms/$roomId"
        return try {
            val uid = requireUserId()
            val roomRef = db.collection("rooms").document(roomId)
            val roomSnapshot = roomRef.get().await()
            check(roomSnapshot.exists()) { "Room not found." }
            val ownerId = roomSnapshot.getString("ownerId").orEmpty().ifBlank {
                roomSnapshot.getString("hostId").orEmpty()
            }
            val hostId = roomSnapshot.getString("hostId").orEmpty()
            val admins = roomSnapshot.get("adminIds") as? List<*> ?: emptyList<Any>()
            check(uid == ownerId || uid == hostId || uid in admins) {
                "Only the room owner or an authorized room admin can change the cover."
            }
            val resolver = FirebaseApp.getInstance().applicationContext.contentResolver
            val input = resolver.openInputStream(uri)
                ?: throw IllegalArgumentException("Could not read the selected room cover.")
            val original = input.use { BitmapFactory.decodeStream(it) }
                ?: throw IllegalArgumentException("Selected room cover is not a supported image.")
            val maxSide = 1280
            val scale = minOf(1f, maxSide.toFloat() / maxOf(original.width, original.height))
            val resized = if (scale < 1f) Bitmap.createScaledBitmap(
                original, (original.width * scale).toInt().coerceAtLeast(1),
                (original.height * scale).toInt().coerceAtLeast(1), true
            ) else original
            try {
                var quality = 82
                var bytes: ByteArray
                do {
                    val output = ByteArrayOutputStream()
                    resized.compress(Bitmap.CompressFormat.JPEG, quality, output)
                    bytes = output.toByteArray()
                    quality -= 7
                } while (bytes.size > 650 * 1024 && quality >= 40)
                require(bytes.size <= 650 * 1024) {
                    "Room cover is too large. Please choose a smaller image."
                }
                val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
                roomRef.collection("cover").document("image").set(
                    mapOf("data" to encoded, "contentType" to "image/jpeg",
                          "updatedAt" to FieldValue.serverTimestamp())
                ).await()
                roomRef.update(
                    mapOf(
                        "coverUrl" to "firestore-room-cover://$roomId?updated=${System.currentTimeMillis()}",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } finally {
                if (resized !== original) resized.recycle()
                original.recycle()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveRoomAvatar(roomId: String, uri: android.net.Uri): Result<Unit> {
        val path = "rooms/$roomId"
        return try {
            val uid = requireUserId()
            val roomRef = db.collection("rooms").document(roomId)
            val roomSnapshot = roomRef.get().await()
            check(roomSnapshot.exists()) { "Room not found." }
            val ownerId = roomSnapshot.getString("ownerId").orEmpty().ifBlank {
                roomSnapshot.getString("hostId").orEmpty()
            }
            val hostId = roomSnapshot.getString("hostId").orEmpty()
            val admins = roomSnapshot.get("adminIds") as? List<*> ?: emptyList<Any>()
            check(uid == ownerId || uid == hostId || uid in admins) {
                "Only the room owner or an authorized room admin can change the room DP."
            }
            val resolver = FirebaseApp.getInstance().applicationContext.contentResolver
            val input = resolver.openInputStream(uri)
                ?: throw IllegalArgumentException("Could not read the selected room cover.")
            val original = input.use { BitmapFactory.decodeStream(it) }
                ?: throw IllegalArgumentException("Selected room cover is not a supported image.")
            val maxSide = 1280
            val scale = minOf(1f, maxSide.toFloat() / maxOf(original.width, original.height))
            val resized = if (scale < 1f) Bitmap.createScaledBitmap(
                original, (original.width * scale).toInt().coerceAtLeast(1),
                (original.height * scale).toInt().coerceAtLeast(1), true
            ) else original
            try {
                var quality = 82
                var bytes: ByteArray
                do {
                    val output = ByteArrayOutputStream()
                    resized.compress(Bitmap.CompressFormat.JPEG, quality, output)
                    bytes = output.toByteArray()
                    quality -= 7
                } while (bytes.size > 650 * 1024 && quality >= 40)
                require(bytes.size <= 650 * 1024) {
                    "Room DP is too large. Please choose a smaller image."
                }
                val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
                roomRef.collection("room_avatar").document("image").set(
                    mapOf("data" to encoded, "contentType" to "image/jpeg",
                          "updatedAt" to FieldValue.serverTimestamp())
                ).await()
                roomRef.update(
                    mapOf(
                        "roomAvatarUrl" to "firestore-room-avatar://$roomId?updated=${System.currentTimeMillis()}",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } finally {
                if (resized !== original) resized.recycle()
                original.recycle()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun transferOwnershipSafely(
        room: VoiceRoom,
        targetSeat: VoiceSeat
    ): Result<Unit> {
        val path = "rooms/${room.id}"
        return try {
            val uid = requireUserId()
            check(room.isOwner(uid)) { "Only the current host can transfer ownership." }
            require(!targetSeat.isHostSeat && targetSeat.isOccupied && targetSeat.occupantId != uid) {
                "Select an occupied regular speaker seat to transfer host ownership."
            }

            val roomRef = db.collection("rooms").document(room.id)
            val batch = db.batch()
            // 1. Update room hostId & ownerId
            batch.update(
                roomRef,
                mapOf(
                    "hostId" to targetSeat.occupantId,
                    "hostName" to targetSeat.occupantName,
                    "hostAvatarUrl" to targetSeat.occupantAvatarUrl,
                    "ownerId" to targetSeat.occupantId,
                    "ownerName" to targetSeat.occupantName,
                    "ownerOnline" to true,
                    "adminIds" to room.adminIds.filter { it != targetSeat.occupantId },
                    "activeAdminIds" to room.activeAdminIds.filter { it != targetSeat.occupantId },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            // 2. Move new host into Seat 0
            batch.update(
                roomRef.collection("seats").document("0"),
                mapOf(
                    "occupantId" to targetSeat.occupantId,
                    "occupantName" to targetSeat.occupantName,
                    "occupantAvatarUrl" to targetSeat.occupantAvatarUrl,
                    "occupantVipLevel" to targetSeat.occupantVipLevel,
                    "occupantGender" to targetSeat.occupantGender,
                    "muted" to false,
                    "speaking" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            // 3. Vacate the speaker's previous seat so user isn't duplicated
            batch.update(
                roomRef.collection("seats").document(targetSeat.seatIndex.toString()),
                mapOf(
                    "occupantId" to "",
                    "occupantName" to "",
                    "occupantAvatarUrl" to "",
                    "occupantVipLevel" to 0L,
                    "occupantGender" to "UNSPECIFIED",
                    "muted" to true,
                    "speaking" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            // 4. Post system notice
            batch.set(
                roomRef.collection("messages").document(),
                mapOf(
                    "senderId" to uid,
                    "senderName" to room.effectiveOwnerName,
                    "senderVipLevel" to 0L,
                    "senderGender" to "UNSPECIFIED",
                    "text" to "Host ownership transferred to ${targetSeat.occupantName}.",
                    "type" to "SYSTEM",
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

    suspend fun endRoom(roomId: String): Result<Unit> {
        val path = "rooms/$roomId"
        return try {
            val uid = requireUserId()
            val roomRef = db.collection("rooms").document(roomId)
            db.runTransaction { tx ->
                val roomSnap = tx.get(roomRef)
                val loadedRoom = roomSnap.toObject(VoiceRoom::class.java)
                    ?: throw IllegalStateException("Room not found.")
                check(loadedRoom.isOwner(uid) || (loadedRoom.isRoomAdmin(uid) && !loadedRoom.effectiveOwnerOnline)) {
                    "Only the Room Owner (or a Room Admin when the Owner is away) can close this room."
                }
                val seatSnaps = (0..VoiceStage.SPEAKER_SEAT_COUNT).map { idx ->
                    tx.get(roomRef.collection("seats").document(idx.toString()))
                }
                seatSnaps.forEach { snap ->
                    if (snap.id == "0") {
                        tx.update(
                            snap.reference,
                            mapOf(
                                "occupantAvatarUrl" to "",
                                "muted" to true,
                                "speaking" to false,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    } else if (!snap.getString("occupantId").isNullOrBlank()) {
                        tx.update(
                            snap.reference,
                            mapOf(
                                "occupantId" to "",
                                "occupantName" to "",
                                "occupantAvatarUrl" to "",
                                "occupantVipLevel" to 0L,
                                "occupantGender" to "UNSPECIFIED",
                                "muted" to true,
                                "speaking" to false,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
                val updates = mutableMapOf<String, Any>(
                    // Ending a live session must not end the permanent room itself.
                    "status" to "LIVE",
                    "listenerCount" to 0L,
                    "activeSpeakersCount" to 0L,
                    "activeAdminIds" to emptyList<String>(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (loadedRoom.isOwner(uid)) {
                    updates["ownerOnline"] = false
                }
                tx.update(roomRef, updates)
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendRoomEmoji(roomId: String, sender: UserProfile, targetSeatUserId: String, emojiId: String): Result<Unit> {
        val path = "rooms/$roomId/messages"
        return try {
            val uid = requireUserId()
            require(uid == sender.userId) { "Emoji sender does not match the signed-in user." }
            require(targetSeatUserId.isNotBlank() && targetSeatUserId.length <= 128) { "Select an occupied seat." }
            val allowedEmojis = setOf("laugh", "cry", "sing", "sleep", "eat", "angry", "love", "hug", "party", "dizzy", "hype", "celebrate")
            require(emojiId in allowedEmojis) { "Invalid room emoji." }
            db.collection("rooms").document(roomId).collection("messages").document().set(
                mapOf(
                    "senderId" to uid,
                    "senderName" to sender.username.trim().take(60).ifBlank { uid.take(60) },
                    "senderAvatarUrl" to sender.avatarUrl.take(500),
                    "senderVipLevel" to sender.vipLevel.coerceIn(0L, 30L),
                    "text" to emojiId,
                    "type" to "EMOJI",
                    "targetSeatUserId" to targetSeatUserId,
                    "emojiId" to emojiId,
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

    suspend fun sendRoomMessage(roomId: String, sender: UserProfile, text: String): Result<Unit> {
        val path = "rooms/$roomId/messages"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(400)
            require(cleanText.isNotEmpty()) { "Message cannot be empty." }
            val safeSenderName = sender.username.trim().take(60).ifBlank { uid.take(60) }
            db.collection("rooms").document(roomId).collection("messages").document().set(
                mapOf(
                    "senderId" to uid,
                    "senderName" to safeSenderName,
                    "senderVibeId" to sender.vibeId.trim().take(32),
                    "senderLevel" to sender.level.coerceAtLeast(1L),
                    "senderAvatarUrl" to sender.avatarUrl.take(500),
                    "senderVipLevel" to sender.vipLevel.coerceIn(0L, 30L),
                    "senderFrameColorArgb" to VibeShopCatalog.frames.firstOrNull { it.id == sender.activeFrameId && sender.isFrameActive(it.id) }?.colorArgb,
                    "senderSuperAdminFrame" to (sender.vibeId.trim().uppercase().removePrefix("VP-") == "102033" && sender.officialFrameEquipped),
                    "text" to cleanText,
                    "type" to "TEXT",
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

    suspend fun sendVirtualGift(
        roomId: String,
        sender: UserProfile,
        recipientId: String,
        recipientName: String,
        gift: GiftCatalogItem,
        quantity: Long = 1L
    ): Result<Unit> {
        val path = "gift_transactions"
        return try {
            val uid = requireUserId()
            check(uid == sender.userId)
            require(recipientId.isNotBlank()) { "Please select a recipient on stage." }
            val safeQty = quantity.coerceIn(1L, 999L)
            val totalCost = gift.coinCost * safeQty
            val qtyLabel = if (safeQty > 1L) "${safeQty}x " else ""

            val senderRef = db.collection("users").document(uid)
            val recipientRef = db.collection("users").document(recipientId)
            val giftTransactionRef = db.collection("gift_transactions").document()
            val rankingDateKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val weekCalendar = Calendar.getInstance().apply {
                firstDayOfWeek = Calendar.MONDAY
                set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            }
            val rankingWeekKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(weekCalendar.time)

            db.runTransaction { tx ->
                val senderSnap = tx.get(senderRef)
                require(senderSnap.exists()) { "Your account profile could not be found. Please sign in again." }
                val recipientSnap = if (recipientId != uid) tx.get(recipientRef) else senderSnap
                require(recipientSnap.exists()) { "The selected recipient profile could not be found. Please rejoin the room and try again." }

                // Firestore rules calculate gift counter/XP deltas from the stored document.
                // Use the same stored values here (rather than stale UI profile fallbacks),
                // otherwise a missing legacy field can make the transaction fail validation.
                val liveCoins = senderSnap.getLong("coinBalance") ?: 0L
                val liveSent = senderSnap.getLong("totalGiftsSent") ?: 0L
                val liveSenderXp = senderSnap.getLong("xp") ?: 0L
                require(liveCoins >= totalCost) { "Not enough coins for ${safeQty}x ${gift.name} ($totalCost needed)." }

                val newSenderXp = liveSenderXp + (totalCost / 5L)
                if (recipientId == uid) {
                    // Self-gifts count as both sent and received; update the user
                    // document once to keep both counters and coin totals consistent.
                    tx.update(
                        senderRef,
                        mapOf(
                            "coinBalance" to (liveCoins - totalCost),
                            "totalGiftsSent" to (liveSent + safeQty),
                            "totalGiftCoinsSent" to ((senderSnap.getLong("totalGiftCoinsSent") ?: 0L) + totalCost),
                            "dailyGiftCoinsSent" to (if (senderSnap.getString("dailyGiftCoinsDate") == rankingDateKey) (senderSnap.getLong("dailyGiftCoinsSent") ?: 0L) + totalCost else totalCost),
                            "dailyGiftCoinsReceived" to (if (senderSnap.getString("dailyGiftCoinsDate") == rankingDateKey) (senderSnap.getLong("dailyGiftCoinsReceived") ?: 0L) + totalCost else totalCost),
                            "dailyGiftCoinsDate" to rankingDateKey,
                            "weeklyGiftCoinsSent" to (if (senderSnap.getString("weeklyGiftCoinsWeek") == rankingWeekKey) (senderSnap.getLong("weeklyGiftCoinsSent") ?: 0L) + totalCost else totalCost),
                            "weeklyGiftCoinsReceived" to (if (senderSnap.getString("weeklyGiftCoinsWeek") == rankingWeekKey) (senderSnap.getLong("weeklyGiftCoinsReceived") ?: 0L) + totalCost else totalCost),
                            "weeklyGiftCoinsWeek" to rankingWeekKey,
                            "lastGiftTransactionId" to giftTransactionRef.id,
                            "totalGiftsReceived" to ((senderSnap.getLong("totalGiftsReceived") ?: 0L) + safeQty),
                            "totalGiftCoinsReceived" to ((senderSnap.getLong("totalGiftCoinsReceived") ?: 0L) + totalCost),
                            "xp" to newSenderXp,
                            "level" to LevelProgression.levelForXp(newSenderXp),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.update(
                        senderRef,
                        mapOf(
                            "coinBalance" to (liveCoins - totalCost),
                            "totalGiftsSent" to (liveSent + safeQty),
                            "totalGiftCoinsSent" to ((senderSnap.getLong("totalGiftCoinsSent") ?: 0L) + totalCost),
                            "dailyGiftCoinsSent" to (if (senderSnap.getString("dailyGiftCoinsDate") == rankingDateKey) (senderSnap.getLong("dailyGiftCoinsSent") ?: 0L) + totalCost else totalCost),
                            "dailyGiftCoinsDate" to rankingDateKey,
                            "weeklyGiftCoinsSent" to (if (senderSnap.getString("weeklyGiftCoinsWeek") == rankingWeekKey) (senderSnap.getLong("weeklyGiftCoinsSent") ?: 0L) + totalCost else totalCost),
                            "weeklyGiftCoinsWeek" to rankingWeekKey,
                            "lastGiftTransactionId" to giftTransactionRef.id,
                            "xp" to newSenderXp,
                            "level" to LevelProgression.levelForXp(newSenderXp),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                if (recipientSnap != null && recipientSnap.exists() && recipientId != uid) {
                    val recReceived = recipientSnap.getLong("totalGiftsReceived") ?: 0L
                    val recXp = recipientSnap.getLong("xp") ?: 0L
                    val updatedRecXp = recXp + (totalCost / 5L)
                    tx.update(
                        recipientRef,
                        mapOf(
                            "totalGiftsReceived" to (recReceived + safeQty),
                            "totalGiftCoinsReceived" to ((recipientSnap.getLong("totalGiftCoinsReceived") ?: 0L) + totalCost),
                            "dailyGiftCoinsReceived" to (if (recipientSnap.getString("dailyGiftCoinsDate") == rankingDateKey) (recipientSnap.getLong("dailyGiftCoinsReceived") ?: 0L) + totalCost else totalCost),
                            "dailyGiftCoinsDate" to rankingDateKey,
                            "weeklyGiftCoinsReceived" to (if (recipientSnap.getString("weeklyGiftCoinsWeek") == rankingWeekKey) (recipientSnap.getLong("weeklyGiftCoinsReceived") ?: 0L) + totalCost else totalCost),
                            "weeklyGiftCoinsWeek" to rankingWeekKey,
                            "lastGiftTransactionId" to giftTransactionRef.id,
                            "xp" to updatedRecXp,
                            "level" to LevelProgression.levelForXp(updatedRecXp),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                // Sakura Kiss alone activates the receiver's persistent profile effect.
                // activatedAt is server-authored; the profile derives expiry as activatedAt + 24h.
                if (gift.id == "gift_blue_sakura_kiss") {
                    tx.set(
                        db.collection("users").document(recipientId)
                            .collection("profile_effects").document("sakura_kiss"),
                        mapOf(
                            "effectId" to "sakura_kiss",
                            "giftId" to "gift_blue_sakura_kiss",
                            "giftTransactionId" to giftTransactionRef.id,
                            "activatedAt" to FieldValue.serverTimestamp(),
                            "senderId" to uid
                        )
                    )
                }

                tx.set(
                    giftTransactionRef,
                    mapOf(
                        "senderId" to uid,
                        "senderName" to sender.username,
                        "recipientId" to recipientId,
                        "recipientName" to recipientName,
                        "roomId" to roomId,
                        "giftId" to gift.id,
                        "giftName" to gift.name,
                        "coinCost" to totalCost,
                        "quantity" to safeQty,
                        "participantIds" to listOf(uid, recipientId).distinct().let {
                            if (it.size == 1) listOf(uid, uid) else it
                        },
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

            }.await()

            // Feed projections and notifications are secondary writes. They must never
            // reject a valid wallet transaction or make a gift appear unsent.
            try {
                db.collection("public_gift_wall").document(giftTransactionRef.id).set(
                    mapOf(
                        "giftTransactionId" to giftTransactionRef.id,
                        "wallVersion" to 2L,
                        "senderId" to uid,
                        "recipientId" to recipientId,
                        "giftId" to gift.id,
                        "giftName" to gift.name,
                        "coinCost" to totalCost,
                        "quantity" to safeQty,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Gift delivery and wallet state have already committed.
            }

            if (totalCost >= 10_000L) {
                try {
                    db.collection("global_gift_announcements").document(giftTransactionRef.id).set(
                        mapOf(
                            "giftTransactionId" to giftTransactionRef.id,
                            "senderId" to uid,
                            "senderName" to sender.username.take(60),
                            "recipientId" to recipientId,
                            "recipientName" to recipientName.take(60),
                            "roomId" to roomId,
                            "giftName" to gift.name.take(60),
                            "totalCoins" to totalCost,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    // Global announcement is best-effort.
                }
            }

            if (recipientId != uid) {
                try {
                    db.collection("notifications").document().set(
                        mapOf(
                            "recipientId" to recipientId,
                            "senderId" to uid,
                            "senderName" to sender.username,
                            "type" to "GIFT",
                            "title" to "Gift Received",
                            "body" to "${sender.username} sent you $qtyLabel${gift.name} ($totalCost coins).",
                            "targetId" to roomId,
                            "read" to false,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    // Notification failure must not undo an already-sent gift.
                }
            }

            // Room chat is a secondary display event, not part of the wallet transaction.
            // A stale/missing room session must never roll back a successfully validated gift.
            try {
                db.collection("rooms").document(roomId).collection("messages").document().set(
                    mapOf(
                        "senderId" to uid,
                        "senderName" to sender.username,
                        "senderAvatarUrl" to sender.avatarUrl,
                        "senderVipLevel" to sender.vipLevel,
                        "senderGender" to sender.gender,
                        "text" to "sent $qtyLabel${gift.name} to $recipientName!",
                        "type" to "GIFT",
                        "giftId" to gift.id,
                        "giftName" to gift.name,
                        "giftCoins" to totalCost,
                        "giftQuantity" to safeQty,
                        "recipientName" to recipientName,
                        // Route incoming room gift animation to the actual receiver seat.
                        "targetSeatUserId" to recipientId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (messageError: Exception) {
                // Gift debit/credit and its transaction record already committed.
                // Keep chat-event failure from reporting the gift itself as failed.
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    companion object {
        const val ROOM_SESSION_STALE_AFTER_MS = 90_000L
        const val ONE_ROOM_PER_USER_MESSAGE =
            "You have already used your one-time room creation privilege. Each account can create only one room permanently."
    }}
