package com.example.ui.state

import android.util.Log
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.util.safeUserErrorMessage
import com.example.data.firebase.unwrapFirestoreError
import com.example.data.agora.AgoraVoiceEngine
import com.example.data.agora.VoiceConnectionState
import com.example.data.model.GiftBurstEvent
import com.example.data.model.GiftBurstTarget
import com.example.data.model.GiftCatalogItem
import com.example.data.model.GiftTransaction
import com.example.data.model.RoomMusicState
import com.example.data.model.PartnerSeatState
import com.example.data.model.RoomListener
import com.example.data.model.RoomMessage
import com.example.data.model.RoomOnlineMember
import com.example.data.model.SpeakerRequest
import com.example.data.model.UserProfile
import com.example.data.model.VibeCatalogDefaults
import com.example.data.model.VoiceRoom
import com.example.data.model.VoiceSeat
import com.example.data.model.VoiceStage
import com.example.data.repository.RoomRepository
import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.tasks.await

class RoomViewModel(
    private val roomId: String,
    private val currentUserId: String,
    private val roomRepository: RoomRepository,
    private val voiceEngine: AgoraVoiceEngine = AgoraVoiceEngine()
) : ViewModel() {


    private val _roomSessionRemoved = MutableStateFlow(false)
    val roomSessionRemoved: StateFlow<Boolean> = _roomSessionRemoved.asStateFlow()

    val roomMusic: StateFlow<RoomMusicState?> = roomRepository.observeRoomMusic(roomId)
        .catch { error ->
            Log.w(TAG, "Room music sync failed", unwrapFirestoreError(error))
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    fun updateRoomMusic(trackId: String, status: String, positionMs: Long = 0L, queueTrackIds: List<String> = emptyList()) {
        viewModelScope.launch {
            roomRepository.updateRoomMusic(roomId, trackId, status, positionMs, queueTrackIds)
                .onFailure { error -> _roomError.value = safeUserErrorMessage(error.localizedMessage, "Music control failed.") }
        }
    }

    fun updateRoomMusicLoop(loopOne: Boolean, positionMs: Long) {
        viewModelScope.launch {
            val current = roomMusic.value
            roomRepository.updateRoomMusicLoop(
                roomId = roomId,
                loopOne = loopOne,
                trackId = current?.trackId.orEmpty(),
                status = current?.status ?: "STOPPED",
                positionMs = positionMs.coerceAtLeast(0L),
                queueTrackIds = current?.queueTrackIds.orEmpty()
            ).onFailure { error ->
                _roomError.value = safeUserErrorMessage(error.localizedMessage, "Loop setting failed.")
            }
        }
    }

    suspend fun addTrackToRoomMusicQueue(trackId: String, title: String, artist: String, contentType: String): Result<Unit> =
        roomRepository.addTrackToRoomMusicQueue(roomId, trackId, title, artist, contentType)

    suspend fun enqueueTrackToRoomMusicQueue(trackId: String, title: String, artist: String, contentType: String): Result<Unit> =
        roomRepository.enqueueTrackToRoomMusicQueue(roomId, trackId, title, artist, contentType)

    fun advanceRoomMusicQueue(expectedTrackId: String) {
        viewModelScope.launch {
            roomRepository.advanceRoomMusicQueue(roomId, expectedTrackId)
                .onFailure { error -> _roomError.value = safeUserErrorMessage(error.localizedMessage, "Could not advance room music queue.") }
        }
    }

    private val _roomError = MutableStateFlow<String?>(null)
    val roomError: StateFlow<String?> = _roomError.asStateFlow()

    private val _giftBurst = MutableStateFlow<GiftBurstEvent?>(null)
    val giftBurst: StateFlow<GiftBurstEvent?> = _giftBurst.asStateFlow()
    // Keep rapid gift events in order instead of overwriting the currently playing overlay.
    private val pendingGiftBursts = mutableListOf<GiftBurstEvent>()
    private val seenGiftMessageIds = mutableSetOf<String>()

    private val _vipEntrance = MutableStateFlow<UserProfile?>(null)
    val vipEntrance: StateFlow<UserProfile?> = _vipEntrance.asStateFlow()

    private val _knownGifts = MutableStateFlow(VibeCatalogDefaults.defaultGifts)
    private val announcedVipIds = mutableSetOf<String>()

    val voiceConnectionState: StateFlow<VoiceConnectionState> = voiceEngine.connectionState
    val activeSpeakerUids: StateFlow<Set<Int>> = voiceEngine.activeSpeakerUids

    val room: StateFlow<VoiceRoom?> = roomRepository.observeRoom(roomId)
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Error observing room", root)
            _roomError.value = root.message
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val rawSeats: StateFlow<List<VoiceSeat>> = roomRepository.observeNineSeats(roomId)
        .catch { error ->
            unwrapFirestoreError(error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val partnerSeat: StateFlow<PartnerSeatState?> =
        roomRepository.observePartnerSeat(roomId)
            .catch { error ->
                unwrapFirestoreError(error)
                emit(null)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val voiceStage: StateFlow<VoiceStage?> = combine(room, rawSeats) { currentRoom, seats ->
        currentRoom?.let { VoiceStage.buildStrictNineSeatStage(it, seats) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    private val _roomGiftTransactions = MutableStateFlow<List<GiftTransaction>>(emptyList())
    val roomGiftTransactions: StateFlow<List<GiftTransaction>> = _roomGiftTransactions.asStateFlow()

    private val _messages = MutableStateFlow<List<RoomMessage>>(emptyList())
    val messages: StateFlow<List<RoomMessage>> = _messages.asStateFlow()

    val listeners: StateFlow<List<RoomListener>> = roomRepository.observeListeners(roomId)
        .catch { error ->
            unwrapFirestoreError(error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val onlineUsers: StateFlow<List<RoomOnlineMember>> =
        combine(room, voiceStage, listeners, partnerSeat) { currentRoom, stage, currentListeners, partner ->
            if (currentRoom == null || stage == null) {
                emptyList()
            } else {
                val members = VoiceStage.buildOnlineMembersList(currentRoom, stage, currentListeners).toMutableList()
                if (partner?.isOccupied == true && members.none { it.userId == partner.occupantId }) {
                    members.add(
                        RoomOnlineMember(
                            userId = partner.occupantId,
                            username = partner.occupantName,
                            avatarUrl = partner.occupantAvatarUrl,
                            vipLevel = partner.occupantVipLevel,
                            stageRole = "PARTNER"
                        )
                    )
                }
                members
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val mySeatInvitation: StateFlow<SpeakerRequest?> =
        roomRepository.observeSeatInvitation(roomId, currentUserId)
            .catch { error ->
                unwrapFirestoreError(error)
                emit(null)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    private var roomGiftTransactionsJob: Job? = null
    private var roomMessagesJob: Job? = null
    private var roomJoinJob: Job? = null
    private var roomSessionJob: Job? = null
    private var roomHeartbeatJob: Job? = null
    private var joinedListenerDone = false
    private var roomJoinInProgress = false
    private var lastShownGiftMsgId: String? = null

    init {
        viewModelScope.launch {
            combine(rawSeats, partnerSeat) { seats, partner ->
                val regularSeat = seats.firstOrNull { it.occupantId == currentUserId }
                when {
                    regularSeat != null -> !regularSeat.muted && !regularSeat.seatLocked
                    partner?.occupantId == currentUserId -> !partner.muted && !partner.seatLocked
                    else -> false
                }
            }.collect { maySpeak ->
                voiceEngine.setMicPublished(maySpeak)
            }
        }
        viewModelScope.launch {
            combine(voiceStage, listeners) { currentStage, currentListeners ->
                val vipSeated = currentStage?.let { s ->
                    (listOf(s.hostSeat) + s.speakerSeats)
                        .firstOrNull { it.isOccupied && it.occupantVipLevel > 0L && it.occupantId !in announcedVipIds }
                }
                if (vipSeated != null) {
                    UserProfile(
                        userId = vipSeated.occupantId,
                        username = vipSeated.occupantName,
                        avatarUrl = vipSeated.occupantAvatarUrl,
                        vipLevel = vipSeated.occupantVipLevel
                    )
                } else {
                    val vipListener = currentListeners.firstOrNull {
                        it.vipLevel > 0L && it.userId !in announcedVipIds
                    }
                    vipListener?.let {
                        UserProfile(
                            userId = it.userId,
                            username = it.username,
                            avatarUrl = it.avatarUrl,
                            vipLevel = it.vipLevel
                        )
                    }
                }
            }.collect { newcomer ->
                if (newcomer != null && announcedVipIds.add(newcomer.userId)) {
                    _vipEntrance.value = newcomer
                }
            }
        }
    }

    fun updateGiftsCatalog(catalog: List<GiftCatalogItem>) {
        if (catalog.isNotEmpty()) {
            _knownGifts.value = catalog
        }
    }

    fun onRoomLoaded(loadedRoom: VoiceRoom, currentUser: UserProfile) {
        if (joinedListenerDone || roomJoinInProgress) return

        // Clear any previous visit's chat before starting a new room session.
        // The repository then reads this visit's fresh room_sessions/{uid}.joinedAt
        // and only subscribes to messages from that boundary onward.
        roomJoinInProgress = true
        _messages.value = emptyList()
        _giftBurst.value = null
        pendingGiftBursts.clear()
        seenGiftMessageIds.clear()
        roomMessagesJob?.cancel()
        roomMessagesJob = null

        roomJoinJob = viewModelScope.launch {
            roomRepository.joinAsListener(loadedRoom, currentUser)
                .onSuccess {
                    joinedListenerDone = true
                    roomHeartbeatJob?.cancel()
                    roomHeartbeatJob = launch {
                        while (joinedListenerDone) {
                            roomRepository.heartbeatRoomSession(roomId, currentUserId)
                                .onFailure { error ->
                                    Log.w(TAG, "Room presence heartbeat failed", unwrapFirestoreError(error))
                                }
                            val isSeated = rawSeats.value.any { it.isOccupied && it.occupantId == currentUserId } ||
                                partnerSeat.value?.occupantId == currentUserId
                            if (isSeated) {
                                runCatching {
                                    FirebaseFunctions.getInstance("asia-south1")
                                        .getHttpsCallable("recordFamilyRoomSeatMinute")
                                        .call(mapOf("roomId" to roomId)).await()
                                }.onFailure { error ->
                                    Log.d(TAG, "Family seated-minute tracking skipped", unwrapFirestoreError(error))
                                }
                            }
                            delay(60_000L)
                        }
                    }
                    roomSessionJob?.cancel()
                    roomSessionJob = launch {
                        roomRepository.observeRoomSession(roomId, currentUserId).collect { exists ->
                            if (exists == false && joinedListenerDone) {
                                _roomSessionRemoved.value = true
                                roomHeartbeatJob?.cancel()
                                voiceEngine.disconnect()
                                roomMessagesJob?.cancel()
                                roomGiftTransactionsJob?.cancel()
                                _messages.value = emptyList()
                                _giftBurst.value = null
                                pendingGiftBursts.clear()
                                _roomGiftTransactions.value = emptyList()
                            }
                        }
                    }
                    roomGiftTransactionsJob?.cancel()
                    roomGiftTransactionsJob = launch {
                        roomRepository.observeRoomGiftTransactions(roomId)
                            .retryWhen { cause, attempt ->
                                if (cause is CancellationException) {
                                    false
                                } else {
                                    // Firestore quota/network errors can be temporary. Keep the last
                                    // good snapshot and reconnect with capped exponential backoff.
                                    Log.w(TAG, "Room gift rankings stream failed; retrying", unwrapFirestoreError(cause))
                                    val backoffMs = (1_000L shl attempt.toInt().coerceIn(0, 5)).coerceAtMost(30_000L)
                                    delay(backoffMs)
                                    true
                                }
                            }
                            .collect { _roomGiftTransactions.value = it }
                    }
                    roomMessagesJob?.cancel()
                    roomMessagesJob = launch {
                        val joinedAt = runCatching {
                            roomRepository.getRoomSessionJoinedAt(roomId, currentUserId)
                        }.getOrNull() ?: run {
                            // Fail closed: if the room-session timestamp cannot be read,
                            // never fall back to the full room history on re-entry.
                            Log.w(TAG, "Room session joinedAt unavailable; limiting chat to messages from now.")
                            com.google.firebase.Timestamp.now()
                        }
                        var firstSnapshot = true
                        roomRepository.observeRoomMessages(roomId, joinedAt)
                            .retryWhen { cause, attempt ->
                                if (cause is CancellationException) {
                                    false
                                } else {
                                    val root = unwrapFirestoreError(cause)
                                    Log.w(TAG, "Room chat stream failed; retaining last messages and retrying", root)
                                    _roomError.value = root.localizedMessage
                                        ?: "Room messages temporarily unavailable. Reconnecting..."
                                    val backoffMs = (1_000L shl attempt.toInt().coerceIn(0, 5)).coerceAtMost(30_000L)
                                    delay(backoffMs)
                                    true
                                }
                            }
                            .catch { error ->
                                if (error is CancellationException) throw error
                                val root = unwrapFirestoreError(error)
                                Log.w(TAG, "Room chat stream stopped", root)
                                _roomError.value = root.localizedMessage
                                    ?: "Room messages could not be loaded."
                                // Preserve the last successful message snapshot. A transient
                                // Firestore quota/network failure must not blank the room chat.
                            }
                            .collect { incoming ->
                                if (firstSnapshot) {
                                    // Seed the seen set from the initial server/cache snapshot.
                                    // Historical gifts must never replay their animations on re-entry.
                                    incoming.filter { it.type == "GIFT" && it.id.isNotBlank() }
                                        .forEach { seenGiftMessageIds.add(it.id) }
                                    firstSnapshot = false
                                } else {
                                    incoming.filter {
                                        it.type == "GIFT" && it.id.isNotBlank() &&
                                            seenGiftMessageIds.add(it.id) && it.senderId != currentUserId
                                    }.forEach { giftMessage ->
                                        enqueueGiftBurst(GiftBurstEvent(
                                            id = giftMessage.id,
                                            senderName = giftMessage.senderName,
                                            recipientName = giftMessage.recipientName,
                                            giftName = giftMessage.giftName,
                                            coinCost = giftMessage.giftCoins,
                                            giftId = giftMessage.giftId,
                                            quantity = giftMessage.giftQuantity.coerceIn(1L, 999L),
                                            senderAvatarUrl = giftMessage.senderAvatarUrl,
                                            recipientId = giftMessage.targetSeatUserId,
                                            senderId = giftMessage.senderId
                                        ))
                                    }
                                }
                                _messages.value = incoming
                            }
                    }
                    voiceEngine.connectToRoom(
                        roomId = loadedRoom.id,
                        userId = currentUser.userId,
                        username = currentUser.username,
                        canPublish = loadedRoom.isOwner(currentUser.userId)
                    )
                }
                .onFailure { _roomError.value = safeUserErrorMessage(it.localizedMessage, "Unable to join room") }
            roomJoinInProgress = false
        }
    }

    fun clearError() {
        _roomError.value = null
    }

    private fun enqueueGiftBurst(event: GiftBurstEvent) {
        val target = GiftBurstTarget(
            recipientId = event.recipientId,
            recipientName = event.recipientName,
            giftId = event.giftId,
            quantity = event.quantity,
            eventId = event.id
        )
        val normalized = event.copy(batchTargets = listOf(target))
        val active = _giftBurst.value
        if (active == null) {
            _giftBurst.value = normalized
            return
        }
        // Once a batch is active its recipient list is frozen: the flight has
        // already captured seat centres and its fan-out clock may be running.
        // Adding recipients here can make late arrivals appear at the end of
        // the animation with no visible journey. Queue them for a fresh full
        // centre-to-seat flight instead of mutating the in-flight batch.
        // Pending events still coalesce by sender and gift type, so recipients
        // sent together travel as one simultaneous group in the next batch.
        val last = pendingGiftBursts.lastOrNull()
        if (last != null && last.senderId == event.senderId && last.giftId == event.giftId) {
            val targets = last.batchTargets + target
            pendingGiftBursts[pendingGiftBursts.lastIndex] = last.copy(
                batchTargets = targets,
                quantity = targets.sumOf { it.quantity }
            )
        } else {
            pendingGiftBursts.add(normalized)
        }
    }

    private fun removeGiftBurst(eventId: String) {
        fun withoutFailedTarget(batch: GiftBurstEvent): GiftBurstEvent? {
            val remaining = batch.batchTargets.filterNot { it.eventId == eventId }
            if (remaining.size == batch.batchTargets.size) {
                return if (batch.id == eventId) null else batch
            }
            if (remaining.isEmpty()) return null
            val first = remaining.first()
            return batch.copy(
                senderName = batch.senderName,
                recipientName = first.recipientName,
                giftName = _knownGifts.value.firstOrNull { it.id == first.giftId }?.name ?: batch.giftName,
                giftId = first.giftId,
                recipientId = first.recipientId,
                quantity = remaining.sumOf { it.quantity },
                coinCost = remaining.sumOf { target ->
                    (_knownGifts.value.firstOrNull { it.id == target.giftId }?.coinCost ?: 0L) * target.quantity
                },
                batchTargets = remaining
            )
        }

        val active = _giftBurst.value
        if (active != null) {
            val updated = withoutFailedTarget(active)
            if (updated == null) {
                _giftBurst.value = pendingGiftBursts.firstOrNull()
                if (pendingGiftBursts.isNotEmpty()) pendingGiftBursts.removeAt(0)
            } else if (updated != active) {
                _giftBurst.value = updated
            }
        }
        for (index in pendingGiftBursts.indices.reversed()) {
            val updated = withoutFailedTarget(pendingGiftBursts[index])
            if (updated == null) pendingGiftBursts.removeAt(index)
            else pendingGiftBursts[index] = updated
        }
    }

    fun clearGiftBurst() {
        _giftBurst.value = pendingGiftBursts.firstOrNull()
        if (pendingGiftBursts.isNotEmpty()) pendingGiftBursts.removeAt(0)
    }

    fun clearVipEntrance() {
        _vipEntrance.value = null
    }

    fun joinSpeakerSeat(room: VoiceRoom, seatIndex: Int, user: UserProfile) {
        viewModelScope.launch {
            roomRepository.joinSpeakerSeat(room, seatIndex, user)
                .onSuccess { voiceEngine.setMicPublished(true) }
                .onFailure { _roomError.value = safeUserErrorMessage(it.localizedMessage, "Unable to take seat") }
        }
    }

    fun joinPartnerSeat(room: VoiceRoom, user: UserProfile) {
        viewModelScope.launch {
            roomRepository.joinPartnerSeat(room, user)
                .onSuccess { voiceEngine.setMicPublished(true) }
                .onFailure { _roomError.value = safeUserErrorMessage(it.localizedMessage, "Unable to join Partner Seat") }
        }
    }

    fun moderatePartnerSeat(muted: Boolean? = null, remove: Boolean = false) {
        viewModelScope.launch {
            roomRepository.moderatePartnerSeat(roomId, muted, remove)
                .onSuccess {
                    // The room's Partner Seat listener drives local mic publication.
                    // A manager moderating another member must not mute their own mic.
                    _roomError.value = when {
                        remove -> "Partner removed from seat"
                        muted == true -> "Partner microphone muted"
                        muted == false -> "Partner microphone unmuted"
                        else -> "Partner Seat updated"
                    }
                }
                .onFailure { _roomError.value = safeUserErrorMessage(it.localizedMessage, "Unable to moderate Partner Seat") }
        }
    }

    fun leavePartnerSeat(user: UserProfile) {
        viewModelScope.launch {
            roomRepository.leavePartnerSeat(roomId, user)
                .onSuccess { voiceEngine.setMicPublished(false) }
                .onFailure { _roomError.value = safeUserErrorMessage(it.localizedMessage, "Unable to leave Partner Seat") }
        }
    }

    fun enableMicrophone() {
        viewModelScope.launch {
            voiceEngine.setMicPublished(true)
        }
    }

    fun vacateSpeakerSeat(seatIndex: Int, user: UserProfile) {
        viewModelScope.launch {
            roomRepository.vacateSpeakerSeat(roomId, seatIndex, user)
                .onSuccess { voiceEngine.setMicPublished(false) }
                .onFailure { _roomError.value = it.localizedMessage }
        }
    }

    fun toggleSeatMute(seat: VoiceSeat) {
        viewModelScope.launch {
            val nextMuted = !seat.muted
            roomRepository.toggleSeatMute(roomId, seat, nextMuted)
                .onSuccess {
                    if (seat.occupantId == currentUserId) {
                        voiceEngine.setMicPublished(!nextMuted)
                    }
                }
                .onFailure { _roomError.value = it.localizedMessage }
        }
    }

    fun toggleSeatLock(seat: VoiceSeat, locked: Boolean) {
        viewModelScope.launch {
            roomRepository.toggleSeatLock(roomId, seat.seatIndex.toInt(), locked)
                .onSuccess {
                    _roomError.value = if (locked) "Seat ${seat.seatIndex} locked" else "Seat ${seat.seatIndex} unlocked"
                }
                .onFailure { _roomError.value = safeUserErrorMessage(it.localizedMessage, "Unable to update seat lock") }
        }
    }

    fun muteAllSpeakers() {
        viewModelScope.launch {
            roomRepository.muteAllSpeakers(roomId)
                .onSuccess { _roomError.value = "All speaker mics muted" }
                .onFailure { _roomError.value = safeUserErrorMessage(it.localizedMessage, "Unable to mute all speakers") }
        }
    }

    fun hostRemoveSpeaker(seatIndex: Int) {
        viewModelScope.launch {
            roomRepository.hostRemoveSpeaker(roomId, seatIndex)
                .onSuccess { _roomError.value = "Speaker moved to listeners." }
                .onFailure { _roomError.value = safeUserErrorMessage(it.localizedMessage, "Could not lift this speaker from the seat.") }
        }
    }

    fun hostAssignUserToSeat(
        room: VoiceRoom,
        seatIndex: Int,
        userId: String,
        username: String,
        avatarUrl: String,
        vipLevel: Long,
        gender: String = "UNSPECIFIED"
    ) {
        viewModelScope.launch {
            roomRepository.sendSeatInvitation(room, seatIndex, userId, username, avatarUrl, vipLevel, gender)
                .onSuccess { _roomError.value = "Seat $seatIndex invitation sent to $username. They must accept it first." }
                .onFailure { _roomError.value = safeUserErrorMessage(it.localizedMessage, "Unable to send seat invitation") }
        }
    }

    fun respondToSeatInvitation(request: SpeakerRequest, accept: Boolean) {
        viewModelScope.launch {
            roomRepository.respondToSeatInvitation(roomId, request, accept)
                .onSuccess {
                    if (accept) voiceEngine.setMicPublished(true)
                    _roomError.value = if (accept) "Seat invitation accepted." else "Seat invitation declined."
                }
                .onFailure { _roomError.value = safeUserErrorMessage(it.localizedMessage, "Unable to respond to seat invitation") }
        }
    }

    fun promoteOrDemoteAdmin(targetUserId: String, targetUsername: String, promote: Boolean) {
        viewModelScope.launch {
            roomRepository.promoteOrDemoteRoomAdmin(roomId, targetUserId, targetUsername, promote)
                .onSuccess {
                    _roomError.value = if (promote) {
                        "$targetUsername promoted to Room Admin"
                    } else {
                        "Removed $targetUsername from Room Admins"
                    }
                }
                .onFailure { _roomError.value = safeUserErrorMessage(it.localizedMessage, "Unable to update Room Admin") }
        }
    }

    fun updateRoomSettings(
        title: String,
        announcement: String,
        category: String? = null,
        coverKey: String,
        keepCustomCover: Boolean,
        backgroundKey: String = "scarlet_moon",
        locked: Boolean,
        newPassword: String?
    ) {
        viewModelScope.launch {
            roomRepository.updateRoomSettings(
                roomId = roomId,
                title = title,
                announcement = announcement,
                category = category,
                coverKey = coverKey,
                keepCustomCover = keepCustomCover,
                backgroundKey = backgroundKey,
                locked = locked,
                newRawPassword = newPassword
            )
                .onSuccess { _roomError.value = "Room settings updated" }
                .onFailure { _roomError.value = it.localizedMessage }
        }
    }

    fun uploadRoomCover(uri: Uri) {
        viewModelScope.launch {
            roomRepository.saveRoomCover(roomId, uri)
                .onSuccess { _roomError.value = "Room cover saved. It is now visible to everyone." }
                .onFailure { _roomError.value = safeUserErrorMessage(it.localizedMessage, "Room cover upload failed.") }
        }
    }

    fun uploadRoomAvatar(uri: Uri) {
        viewModelScope.launch {
            roomRepository.saveRoomAvatar(roomId, uri)
                .onSuccess { _roomError.value = "Room DP saved. It is now visible on your public profile." }
                .onFailure { _roomError.value = safeUserErrorMessage(it.localizedMessage, "Room DP upload failed.") }
        }
    }

    fun transferOwnership(room: VoiceRoom, targetSeat: VoiceSeat) {
        viewModelScope.launch {
            roomRepository.transferOwnershipSafely(room, targetSeat)
                .onSuccess { _roomError.value = "Host ownership transferred to ${targetSeat.occupantName}" }
                .onFailure { _roomError.value = it.localizedMessage }
        }
    }

    fun sendRoomEmoji(sender: UserProfile, targetSeatUserId: String, emojiId: String) {
        viewModelScope.launch {
            roomRepository.sendRoomEmoji(roomId, sender, targetSeatUserId, emojiId)
                .onFailure { _roomError.value = safeUserErrorMessage(it.localizedMessage, "Could not send emoji.") }
        }
    }

    fun sendRoomMessage(sender: UserProfile, text: String) {
        viewModelScope.launch {
            roomRepository.sendRoomMessage(roomId, sender, text)
                .onFailure { _roomError.value = it.localizedMessage }
        }
    }

    fun sendGift(
        sender: UserProfile,
        recipientId: String,
        recipientName: String,
        gift: GiftCatalogItem,
        quantity: Long = 1L
    ) {
        // Start the sender's animation immediately; do not wait for the Firestore
        // transaction and room-message listener round trip.
        val safeQuantity = quantity.coerceIn(1L, 999L)
        val localGiftEvent = GiftBurstEvent(
            id = "local-${System.nanoTime()}",
            senderName = sender.username,
            recipientName = recipientName,
            giftName = gift.name,
            coinCost = gift.coinCost * safeQuantity,
            giftId = gift.id,
            quantity = safeQuantity,
            senderAvatarUrl = sender.avatarUrl,
            recipientId = recipientId,
            senderId = sender.userId
        )
        enqueueGiftBurst(localGiftEvent)
        viewModelScope.launch {
            roomRepository.sendVirtualGift(roomId, sender, recipientId, recipientName, gift, safeQuantity)
                .onFailure {
                    removeGiftBurst(localGiftEvent.id)
                    _roomError.value = safeUserErrorMessage(it.localizedMessage, "Gift send failed")
                }
        }
    }

    fun endRoom(onEnded: () -> Unit) {
        viewModelScope.launch {
            voiceEngine.disconnect()
            roomRepository.endRoom(roomId)
                .onSuccess { onEnded() }
                .onFailure { _roomError.value = it.localizedMessage }
        }
    }

    fun kickRoomMember(targetUserId: String) {
        viewModelScope.launch {
            roomRepository.kickRoomMember(roomId, targetUserId)
                .onSuccess { _roomError.value = "Member kicked from the room." }
                .onFailure { _roomError.value = safeUserErrorMessage(it.localizedMessage, "Could not remove this member.") }
        }
    }

    fun unblockRoomMember(targetUserId: String) {
        viewModelScope.launch {
            roomRepository.unblockRoomMember(roomId, targetUserId)
                .onFailure { _roomError.value = safeUserErrorMessage(it.localizedMessage, "Could not unblock this member.") }
        }
    }

    private var leaveInProgress = false

    fun leaveRoom(onLeft: () -> Unit) {
        if (leaveInProgress) return
        leaveInProgress = true
        val currentRoom = room.value
        val seats = rawSeats.value

        // Stop room listeners immediately and return to the previous screen without
        // waiting for a multi-document Firestore transaction to finish.
        joinedListenerDone = false
        roomJoinInProgress = false
        roomJoinJob?.cancel()
        roomJoinJob = null
        roomSessionJob?.cancel()
        roomSessionJob = null
        roomHeartbeatJob?.cancel()
        roomHeartbeatJob = null
        roomMessagesJob?.cancel()
        roomMessagesJob = null
        roomGiftTransactionsJob?.cancel()
        roomGiftTransactionsJob = null
        _roomGiftTransactions.value = emptyList()
        _messages.value = emptyList()
        _giftBurst.value = null
        pendingGiftBursts.clear()

        // Disconnect audio and clean presence off the UI thread. The screen exits
        // immediately; cleanup remains best-effort even if the screen is disposed.
        viewModelScope.launch(NonCancellable + Dispatchers.IO) {
            voiceEngine.disconnect()
            if (currentRoom != null) {
                val result = roomRepository.leaveRoom(currentRoom, currentUserId, seats)
                if (result.isFailure) {
                    val message = result.exceptionOrNull()?.localizedMessage
                        ?: "Could not update your room presence. Please try leaving again."
                    withContext(Dispatchers.Main.immediate) {
                        _roomError.value = message
                    }
                }
            }
        }
        onLeft()
    }

    override fun onCleared() {
        super.onCleared()
        roomHeartbeatJob?.cancel()
        voiceEngine.disconnect()
    }

    private companion object {
        const val TAG = "RoomVM"
    }
}
