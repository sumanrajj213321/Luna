package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

/**
 * Charms are earned from received room gifts:
 * 10 gold coins of gift value = 1 charm.
 */
object CharmProgression {
    const val COINS_PER_CHARM = 10L
    // Total charm thresholds for each named rank, from Star 1 through Divine 3.
    val milestones = listOf(
        100_000L, 500_000L, 10_000_000L,
        50_000_000L, 100_000_000L, 150_000_000L,
        200_000_000L, 250_000_000L, 300_000_000L,
        400_000_000L, 500_000_000L, 600_000_000L,
        800_000_000L, 1_000_000_000L, 1_200_000_000L,
        1_600_000_000L, 2_000_000_000L, 2_500_000_000L,
        3_000_000_000L, 4_000_000_000L, 5_000_000_000L
    )
    val levelNames = listOf(
        "Star 1", "Star 2", "Star 3", "Star 4", "Star 5", "Star 6", "Star 7",
        "Diamond 1", "Diamond 2", "Diamond 3", "Diamond 4", "Diamond 5", "Diamond 6", "Diamond 7",
        "Crown 1", "Crown 2", "Crown 3", "Crown 4", "Crown 5",
        "Divine 1", "Divine 2", "Divine 3"
    )

    fun nameForLevel(level: Long): String =
        if (level in 1L..levelNames.size.toLong()) levelNames[level.toInt() - 1] else "Unranked"

    fun fromReceivedGiftCoins(coins: Long): Long = coins.coerceAtLeast(0L) / COINS_PER_CHARM
    fun levelFor(charms: Long): Long = milestones.indexOfLast { charms >= it }.let { if (it < 0) 0L else it + 1L }
    fun nextMilestone(charms: Long): Long? = milestones.firstOrNull { charms < it }
    fun previousMilestone(charms: Long): Long = milestones.lastOrNull { charms >= it } ?: 0L
}

/**
 * Room progression is independent from UserProfile.xp / UserProfile.level.
 * Room gift value converts at 10 coins = 1 room EXP; each level requires
 * another 100,000 EXP, with progression capped at level 20.
 */
object RoomLevelProgression {
    const val COINS_PER_EXP = 10L
    const val EXP_PER_LEVEL = 100_000L
    const val MAX_LEVEL = 20L

    fun expFromGiftCoins(coins: Long): Long = coins.coerceAtLeast(0L) / COINS_PER_EXP
    fun levelForExp(exp: Long): Long =
        (exp.coerceAtLeast(0L) / EXP_PER_LEVEL + 1L).coerceAtMost(MAX_LEVEL)

    fun expIntoLevel(exp: Long): Long =
        if (levelForExp(exp) == MAX_LEVEL) exp.coerceAtLeast(0L) - (MAX_LEVEL - 1L) * EXP_PER_LEVEL
        else exp.coerceAtLeast(0L) % EXP_PER_LEVEL

    fun expForNextLevel(exp: Long): Long? =
        if (levelForExp(exp) >= MAX_LEVEL) null else EXP_PER_LEVEL - expIntoLevel(exp)

    fun totalExpForNextLevel(exp: Long): Long? =
        if (levelForExp(exp) >= MAX_LEVEL) null else levelForExp(exp) * EXP_PER_LEVEL
}

enum class RoomCategory(val label: String) {
    ALL("All"),
    CHILL("Chill"),
    MUSIC("Music"),
    GAMING("Gaming"),
    DATING("Dating"),
    KARAOKE("Karaoke"),
    CHAT("Chat");

    companion object {
        val creatableCategories = entries.filter { it != ALL }
        fun fromString(raw: String): RoomCategory =
            entries.firstOrNull { it.label.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) }
                ?: CHILL
    }
}

enum class RoomCoverPreset(val key: String, val label: String) {
    PARTY_STAGE("party_stage", "Neon Aurora Stage"),
    CHILL_LOUNGE("chill_lounge", "Lo-Fi Sunset Lounge"),
    MUSIC_ARENA("music_arena", "Concert Equalizer"),
    VIP_CROWN("vip_crown", "Royal VIP Lounge");

    companion object {
        fun fromKey(key: String): RoomCoverPreset =
            entries.firstOrNull { it.key == key } ?: PARTY_STAGE
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val vibeId: String = "",
    val username: String = "",
    val bio: String = "",
    val profileTags: List<String> = emptyList(),
    val avatarUrl: String = "",
    val coverUrl: String = "",
    val gender: String = "UNSPECIFIED",
    val genderChangeCount: Long = 0L,
    val age: Long = 0L,
    val dateOfBirth: String = "",
    val location: String = "",
    val countryLastChangedAt: Timestamp? = null,
    val profileSetupComplete: Boolean = false,
    val showAge: Boolean = false,
    val showGender: Boolean = true,
    val showOnlineStatus: Boolean = true,
    val online: Boolean = true,
    val lastSeenAt: Timestamp? = null,
    val level: Long = 1L,
    val xp: Long = 0L,
    val vipLevel: Long = 0L,
    val vipExpiresAt: Timestamp? = null,
    val ownedTitleIds: List<String> = emptyList(),
    val activeTitleId: String = "",
    val activeTitleIds: List<String> = emptyList(),
    val titleExpiresAt: Map<String, Timestamp> = emptyMap(),
    val ownedFrameIds: List<String> = emptyList(),
    val activeFrameId: String = "",
    val ownedChatBubbleIds: List<String> = emptyList(),
    val activeChatBubbleId: String = "",
    val officialFrameEquipped: Boolean = false,
    val frameExpiresAt: Map<String, Timestamp> = emptyMap(),
    val newcomerFrameGrantedAt: Timestamp? = null,
    val newcomerFrameExpiresAt: Timestamp? = null,
    val newcomerFrameWelcomeSeen: Boolean = false,
    val ownedBadgeIds: List<String> = emptyList(),
    val activeBadgeIds: List<String> = emptyList(),
    val coinBalance: Long = 500L,
    val totalGiftsReceived: Long = 0L,
    val totalGiftsSent: Long = 0L,
    val totalGiftCoinsReceived: Long = 0L,
    val totalGiftCoinsSent: Long = 0L,
    val dailyGiftCoinsReceived: Long = 0L,
    val dailyGiftCoinsSent: Long = 0L,
    val dailyGiftCoinsDate: String = "",
    val weeklyGiftCoinsReceived: Long = 0L,
    val weeklyGiftCoinsSent: Long = 0L,
    val weeklyGiftCoinsWeek: String = "",
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val accountStatus: String = "ACTIVE",
    val role: String = "USER",
    val lastDailyClaimDay: String = "",
    val lastDailyClaimAt: Timestamp? = null,
    val loginRewardStreakDay: Long = 0L,
    val loginRewardLastDay: String = "",
    val hasCreatedRoom: Boolean = false,
    val createdRoomId: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val isVipActive: Boolean
        get() = vipLevel > 0L && (vipExpiresAt?.toDate()?.after(java.util.Date()) == true)

    fun isTitleActive(itemId: String): Boolean =
        itemId.isNotBlank() && itemId in ownedTitleIds &&
            titleExpiresAt[itemId]?.toDate()?.after(java.util.Date()) == true

    val equippedTitleIds: List<String>
        get() = (activeTitleIds.ifEmpty { listOf(activeTitleId).filter { it.isNotBlank() } })
            .distinct().filter { isTitleActive(it) }.take(6)

    fun isFrameActive(itemId: String): Boolean =
        if (itemId == "vip_elite_frame_14") {
            isVipActive && vipLevel == 14L
        } else if (itemId == "newcomer_frame") {
            newcomerFrameExpiresAt?.toDate()?.after(java.util.Date()) == true
        } else {
            itemId.isNotBlank() && itemId in ownedFrameIds &&
                frameExpiresAt[itemId]?.toDate()?.after(java.util.Date()) == true
        }

    val formattedAge: String?
        get() = if (age > 0L) "$age years" else null
}

@Keep
@IgnoreExtraProperties
data class RoomCreationLock(
    @DocumentId val id: String = "",
    val userId: String = "",
    val roomId: String = "",
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PrivateAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val blockedUserIds: List<String> = emptyList(),
    val pinnedConversationIds: List<String> = emptyList(),
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FollowEdge(
    @DocumentId val id: String = "",
    val peerId: String = "",
    val peerName: String = "",
    val peerAvatarUrl: String = "",
    val peerGender: String = "UNSPECIFIED",
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VoiceRoom(
    @DocumentId val id: String = "",
    val publicRoomId: String = "",
    val creatorId: String = "",
    val hostId: String = "",
    val hostName: String = "",
    val hostAvatarUrl: String = "",
    val roomAvatarUrl: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val ownerOnline: Boolean = true,
    val adminIds: List<String> = emptyList(),
    val activeAdminIds: List<String> = emptyList(),
    val bannedUserIds: List<String> = emptyList(),
    val bannedUserProfiles: Map<String, Map<String, String>> = emptyMap(),
    val title: String = "",
    val announcement: String = "",
    val category: String = "Chill",
    val coverKey: String = "party_stage",
    val coverUrl: String = "",
    val roomBackgroundKey: String = "scarlet_moon",
    val tags: List<String> = emptyList(),
    val listenerCount: Long = 0L,
    val activeSpeakersCount: Long = 1L,
    // Runtime-only active room members, populated from fresh room_sessions.
    // Used to show a followed user’s room even when they joined as a listener.
    val activeMemberIds: List<String> = emptyList(),
    val locked: Boolean = false,
    val hasPassword: Boolean = false,
    val partnerSeatEnabled: Boolean = false,
    val partnerSeatLocked: Boolean = false,
    val pkEnabled: Boolean = false,
    val pkDurationMinutes: Long = 5L,
    val pkStartedAt: Timestamp? = null,
    val passcodeHash: String = "",
    val status: String = "LIVE",
    val featured: Boolean = false,
    // Server-maintained voice-room gift progression; never client-authored.
    val roomGiftCoinsTotal: Long = 0L,
    val roomExpTotal: Long = 0L,
    val roomLevel: Long = 1L,
    val roomGiftProgressUpdatedAt: Timestamp? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val effectiveOwnerId: String get() = ownerId.ifBlank { hostId }
    val effectiveOwnerName: String get() = ownerName.ifBlank { hostName }
    val effectiveOwnerOnline: Boolean get() = ownerOnline
    fun isOwner(uid: String): Boolean = uid.isNotBlank() && (effectiveOwnerId == uid || hostId == uid)
    fun isRoomAdmin(uid: String): Boolean = uid.isNotBlank() && uid in adminIds
    fun isManager(uid: String): Boolean = isOwner(uid) || isRoomAdmin(uid)
}

/**
 * Dedicated owner/partner voice seat stored separately from regular speaker seats.
 * Its Firestore document is rooms/{roomId}/partner_seat/current.
 */
@Keep
@IgnoreExtraProperties
data class PartnerSeatState(
    val occupantId: String = "",
    val occupantName: String = "",
    val occupantAvatarUrl: String = "",
    val occupantVipLevel: Long = 0L,
    val muted: Boolean = true,
    val seatLocked: Boolean = false,
    val updatedAt: Timestamp? = null
) {
    val isOccupied: Boolean get() = occupantId.isNotBlank()
}

@Keep
@IgnoreExtraProperties
data class VoiceSeat(
    @DocumentId val id: String = "",
    val seatIndex: Long = 0L,
    val role: String = "SPEAKER",
    val occupantId: String = "",
    val occupantName: String = "",
    val occupantAvatarUrl: String = "",
    val occupantFrameColorArgb: Long? = null,
    val occupantVipLevel: Long = 0L,
    val occupantGender: String = "UNSPECIFIED",
    val muted: Boolean = true,
    val seatLocked: Boolean = false,
    val speaking: Boolean = false,
    val updatedAt: Timestamp? = null
) {
    val isHostSeat: Boolean get() = seatIndex == 0L || role == "HOST"
    val isOccupied: Boolean get() = occupantId.isNotBlank()
}

/**
 * Enforces the core VibePlay invariant:
 * Every voice room stage ALWAYS contains EXACTLY 9 seats:
 * - 1 dedicated Host/Owner seat (index 0)
 * - 8 regular speaker seats (indices 1..8)
 * Listeners never occupy speaker seats.
 */
data class VoiceStage(
    val hostSeat: VoiceSeat,
    val speakerSeats: List<VoiceSeat>
) {
    init {
        require(hostSeat.seatIndex == 0L && hostSeat.role == "HOST") {
            "Host seat must have index 0 and role HOST."
        }
        require(speakerSeats.size == SPEAKER_SEAT_COUNT) {
            "Voice room must always have exactly $SPEAKER_SEAT_COUNT regular speaker seats."
        }
    }

    val totalSeats: Int get() = 1 + speakerSeats.size

    companion object {
        const val HOST_SEAT_INDEX = 0
        const val SPEAKER_SEAT_COUNT = 8
        const val TOTAL_SEAT_COUNT = 9

        fun buildStrictNineSeatStage(
            room: VoiceRoom,
            rawSeats: List<VoiceSeat>
        ): VoiceStage {
            val byIndex = rawSeats.associateBy { it.seatIndex.toInt() }
            val rawHost = byIndex[0]
            val ownerId = room.effectiveOwnerId
            val ownerName = room.effectiveOwnerName
            val ownerOnline = room.effectiveOwnerOnline
            val hostSeat = VoiceSeat(
                id = "0",
                seatIndex = 0L,
                role = "HOST",
                occupantId = ownerId,
                occupantName = ownerName,
                // Keep the owner's avatar available for the faded OFFLINE host tile.
                occupantAvatarUrl = rawHost?.occupantAvatarUrl?.ifBlank { room.hostAvatarUrl } ?: room.hostAvatarUrl,
                occupantVipLevel = rawHost?.occupantVipLevel ?: 0L,
                occupantFrameColorArgb = rawHost?.occupantFrameColorArgb,
                occupantGender = rawHost?.occupantGender ?: "UNSPECIFIED",
                muted = if (!ownerOnline) true else (rawHost?.muted ?: false),
                seatLocked = false,
                speaking = if (!ownerOnline) false else (rawHost?.speaking ?: false),
                updatedAt = rawHost?.updatedAt
            )
            val speakers = (1..SPEAKER_SEAT_COUNT).map { idx ->
                val found = byIndex[idx]
                val validOccupant = found != null &&
                    found.occupantId.isNotBlank() &&
                    found.occupantId != ownerId &&
                    found.occupantId != room.hostId
                VoiceSeat(
                    id = idx.toString(),
                    seatIndex = idx.toLong(),
                    role = "SPEAKER",
                    occupantId = if (validOccupant) found!!.occupantId else "",
                    occupantName = if (validOccupant) found!!.occupantName else "",
                    occupantAvatarUrl = if (validOccupant) found!!.occupantAvatarUrl else "",
                    occupantVipLevel = if (validOccupant) found!!.occupantVipLevel else 0L,
                    occupantFrameColorArgb = if (validOccupant) found!!.occupantFrameColorArgb else null,
                    occupantGender = if (validOccupant) found!!.occupantGender else "UNSPECIFIED",
                    muted = found?.muted ?: true,
                    seatLocked = found?.seatLocked ?: false,
                    speaking = found?.speaking ?: false,
                    updatedAt = found?.updatedAt
                )
            }
            return VoiceStage(hostSeat = hostSeat, speakerSeats = speakers)
        }

        fun buildOnlineMembersList(
            room: VoiceRoom,
            stage: VoiceStage,
            listeners: List<RoomListener>
        ): List<RoomOnlineMember> {
            val result = mutableListOf<RoomOnlineMember>()
            val seenIds = mutableSetOf<String>()

            if (room.effectiveOwnerOnline && stage.hostSeat.occupantId.isNotBlank()) {
                seenIds.add(stage.hostSeat.occupantId)
                result.add(
                    RoomOnlineMember(
                        userId = stage.hostSeat.occupantId,
                        username = stage.hostSeat.occupantName,
                        avatarUrl = stage.hostSeat.occupantAvatarUrl,
                        vipLevel = stage.hostSeat.occupantVipLevel,
                        gender = stage.hostSeat.occupantGender,
                        stageRole = "HOST",
                        seatIndex = 0,
                        isRoomAdmin = true,
                        frameColorArgb = stage.hostSeat.occupantFrameColorArgb
                    )
                )
            }

            stage.speakerSeats.forEach { seat ->
                if (seat.isOccupied && seenIds.add(seat.occupantId)) {
                    result.add(
                        RoomOnlineMember(
                            userId = seat.occupantId,
                            username = seat.occupantName,
                            avatarUrl = seat.occupantAvatarUrl,
                            vipLevel = seat.occupantVipLevel,
                            gender = seat.occupantGender,
                            stageRole = "SPEAKER",
                            seatIndex = seat.seatIndex.toInt(),
                            isRoomAdmin = room.isRoomAdmin(seat.occupantId),
                            frameColorArgb = seat.occupantFrameColorArgb
                        )
                    )
                }
            }

            val ownerId = room.effectiveOwnerId
            listeners.forEach { listener ->
                if (listener.userId.isNotBlank() &&
                    (room.effectiveOwnerOnline || listener.userId != ownerId) &&
                    seenIds.add(listener.userId)
                ) {
                    result.add(
                        RoomOnlineMember(
                            userId = listener.userId,
                            username = listener.username,
                            avatarUrl = listener.avatarUrl,
                            vipLevel = listener.vipLevel,
                            gender = listener.gender,
                            stageRole = "LISTENER",
                            seatIndex = null,
                            isRoomAdmin = room.isRoomAdmin(listener.userId),
                            frameColorArgb = listener.frameColorArgb
                        )
                    )
                }
            }

            return result
        }

        fun canAssignUserToSeat(
            room: VoiceRoom,
            stage: VoiceStage,
            targetSeatIndex: Int,
            candidateUserId: String
        ): Result<VoiceSeat> {
            if (targetSeatIndex !in 1..SPEAKER_SEAT_COUNT) {
                return Result.failure(
                    IllegalArgumentException("Speakers can only be assigned to seats 1..$SPEAKER_SEAT_COUNT.")
                )
            }
            if (candidateUserId.isBlank()) {
                return Result.failure(IllegalArgumentException("Invalid user ID."))
            }
            if (candidateUserId == room.effectiveOwnerId || candidateUserId == room.hostId) {
                return Result.failure(IllegalStateException("Host already occupies dedicated Host Seat 0."))
            }
            val alreadySeated = (listOf(stage.hostSeat) + stage.speakerSeats)
                .firstOrNull { it.occupantId == candidateUserId }
            if (alreadySeated != null) {
                return Result.failure(
                    IllegalStateException("User already occupies Seat ${alreadySeated.seatIndex}.")
                )
            }
            val seat = stage.speakerSeats.firstOrNull { it.seatIndex.toInt() == targetSeatIndex }
                ?: return Result.failure(IllegalArgumentException("Invalid seat index $targetSeatIndex."))
            if (seat.isOccupied) {
                return Result.failure(
                    IllegalStateException("Seat $targetSeatIndex is already occupied by ${seat.occupantName}.")
                )
            }
            if (seat.seatLocked) {
                return Result.failure(IllegalStateException("Seat $targetSeatIndex is locked."))
            }
            return Result.success(seat)
        }

        fun findAvailableSpeakerSeat(
            stage: VoiceStage,
            preferredSeatIndex: Int = 0
        ): VoiceSeat? {
            if (preferredSeatIndex in 1..SPEAKER_SEAT_COUNT) {
                val preferred = stage.speakerSeats.firstOrNull {
                    it.seatIndex.toInt() == preferredSeatIndex && !it.isOccupied && !it.seatLocked
                }
                if (preferred != null) return preferred
            }
            return stage.speakerSeats.firstOrNull { !it.isOccupied && !it.seatLocked }
        }
    }
}

@Keep
@IgnoreExtraProperties
data class SpeakerRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val hostId: String = "",
    val username: String = "",
    val avatarUrl: String = "",
    val vipLevel: Long = 0L,
    val preferredSeatIndex: Long = 0L,
    val status: String = "PENDING",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoomMessage(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderVibeId: String = "",
    val senderLevel: Long = 1L,
    val senderAvatarUrl: String = "",
    val senderVipLevel: Long = 0L,
    val senderFrameColorArgb: Long? = null,
    val senderGender: String = "UNSPECIFIED",
    val text: String = "",
    val type: String = "TEXT",
    val giftId: String = "",
    val giftName: String = "",
    val giftCoins: Long = 0L,
    val recipientName: String = "",
    val createdAt: Timestamp? = null,
    val giftQuantity: Long = 1L,
    val targetSeatUserId: String = "",
    val emojiId: String = "",
    val chatBubbleId: String = ""
)

@Keep
@IgnoreExtraProperties
data class RoomListener(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val avatarUrl: String = "",
    val vipLevel: Long = 0L,
    val gender: String = "UNSPECIFIED",
    val role: String = "LISTENER",
    val joinedAt: Timestamp? = null,
    val frameColorArgb: Long? = null
)

data class RoomOnlineMember(
    val userId: String,
    val username: String,
    val avatarUrl: String,
    val vipLevel: Long = 0L,
    val gender: String = "UNSPECIFIED",
    val stageRole: String = "LISTENER",
    val seatIndex: Int? = null,
    val isRoomAdmin: Boolean = false,
    val frameColorArgb: Long? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val conversationType: String = "DIRECT",
    val groupName: String = "",
    val groupAvatarUrl: String = "",
    val ownerId: String = "",
    val adminIds: List<String> = emptyList(),
    val participantIds: List<String> = emptyList(),
    val participantNames: Map<String, String> = emptyMap(),
    val participantAvatars: Map<String, String> = emptyMap(),
    val lastMessage: String = "",
    val lastSenderId: String = "",
    val unreadBy: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val isGroupChat: Boolean get() = conversationType == "GROUP"
}

@Keep
@IgnoreExtraProperties
data class DirectMessage(
    @DocumentId val id: String = "",
    val participantIds: List<String> = emptyList(),
    val senderId: String = "",
    val senderName: String = "",
    val senderAvatarUrl: String = "",
    val senderGender: String = "UNSPECIFIED",
    val type: String = "TEXT",
    val text: String = "",
    val imageUri: String = "",
    val imageData: String = "",
    val giftId: String = "",
    val giftName: String = "",
    val giftEmoji: String = "",
    val giftCoins: Long = 0L,
    val giftQuantity: Long = 1L,
    val recipientId: String = "",
    val recipientName: String = "",
    val read: Boolean = false,
    val deletedFor: List<String> = emptyList(),
    val recalled: Boolean = false,
    val replyToId: String = "",
    val replyToSenderId: String = "",
    val replyToSenderName: String = "",
    val replyToText: String = "",
    val voiceData: String = "",
    val voiceDurationMs: Long = 0L,
    val chatBubbleId: String = "",
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GiftTransaction(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val recipientId: String = "",
    val recipientName: String = "",
    val roomId: String = "",
    val giftId: String = "",
    val giftName: String = "",
    val coinCost: Long = 0L,
    val quantity: Long = 1L,
    val participantIds: List<String> = emptyList(),
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val recipientId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderAvatarUrl: String = "",
    val type: String = "SYSTEM",
    val title: String = "",
    val body: String = "",
    val targetId: String = "",
    val read: Boolean = false,
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ModerationReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val reporterName: String = "",
    val targetType: String = "USER",
    val targetId: String = "",
    val targetName: String = "",
    val reason: String = "",
    val details: String = "",
    val status: String = "OPEN",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GlobalGiftAnnouncement(
    @DocumentId val id: String = "",
    val giftTransactionId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val recipientId: String = "",
    val recipientName: String = "",
    val roomId: String = "",
    val giftName: String = "",
    val totalCoins: Long = 0L,
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GiftCatalogItem(
    @DocumentId val id: String = "",
    val name: String = "",
    val category: String = "Popular",
    val coinCost: Long = 10L,
    val emoji: String = "",
    val accentColorHex: String = "#EC4899",
    val active: Boolean = true,
    val updatedAt: Timestamp? = null
)

data class GiftBurstTarget(
    val recipientId: String,
    val recipientName: String,
    val giftId: String,
    val quantity: Long = 1L,
    val eventId: String = ""
)

data class GiftBurstEvent(
    val id: String,
    val senderName: String,
    val recipientName: String,
    val giftName: String,
    val coinCost: Long,
    val giftId: String = "",
    val quantity: Long = 1L,
    val senderAvatarUrl: String = "",
    val recipientId: String = "",
    val senderId: String = "",
    val batchTargets: List<GiftBurstTarget> = emptyList()
)


/**
 * PK score follows the app's existing charm economy:
 * 10 gift coins = 1 charm, and 1 charm = 1 PK point.
 * Only gifts received by members of a team count for that team.
 */
object PkScoring {
    const val COINS_PER_CHARM = 10L
    const val POINTS_PER_CHARM = 1L

    fun scoreForRecipients(
        transactions: List<GiftTransaction>,
        teamMemberIds: Set<String>
    ): Long {
        if (teamMemberIds.isEmpty()) return 0L
        val totalCoins = transactions.asSequence()
            .filter { it.recipientId in teamMemberIds }
            .fold(0L) { total, gift ->
                val cost = gift.coinCost.coerceAtLeast(0L)
                val quantity = gift.quantity.coerceAtLeast(0L)
                val giftCoins = if (quantity != 0L && cost > Long.MAX_VALUE / quantity) {
                    Long.MAX_VALUE
                } else {
                    cost * quantity
                }
                if (Long.MAX_VALUE - total < giftCoins) Long.MAX_VALUE else total + giftCoins
            }
        return (totalCoins / COINS_PER_CHARM) * POINTS_PER_CHARM
    }
}

object LevelProgression {
    // XP needed for each next level: 500, 1200, 1900, 2600, ...
    fun xpForNextLevel(level: Long): Long = 500L + ((level - 1L).coerceAtLeast(0L) * 700L)

    fun totalXpAtLevel(level: Long): Long {
        val completedLevels = (level - 1L).coerceAtLeast(0L)
        return completedLevels * 500L + 350L * completedLevels * (completedLevels - 1L)
    }

    fun levelForXp(xp: Long): Long {
        var level = 1L
        var remaining = xp.coerceAtLeast(0L)
        while (remaining >= xpForNextLevel(level)) {
            remaining -= xpForNextLevel(level)
            level++
        }
        return level
    }

    fun progressInLevel(xp: Long): Pair<Long, Long> {
        val level = levelForXp(xp)
        val start = totalXpAtLevel(level)
        return (xp - start).coerceAtLeast(0L) to xpForNextLevel(level)
    }
}

data class VipTier(
    val level: Int,
    val title: String,
    val coinPrice: Long,
    val badgeColorHex: Long,
    val entranceEffect: String,
    val perks: List<String>
)


data class ShopCosmeticItem(
    val id: String,
    val title: String,
    val coinPrice: Long,
    val colorArgb: Long,
    val subtitle: String
)

object VibeShopCatalog {
    val titles = listOf(
        ShopCosmeticItem("pure_love", "Pure Love", 1_000L, 0xFFFF9EC8, "3 days · Profile title"),
        ShopCosmeticItem("verified_host", "Verified Host", 1_000L, 0xFF7DD3FC, "3 days · Profile title"),
        ShopCosmeticItem("verified_singer", "Verified Singer", 1_000L, 0xFFC4B5FD, "3 days · Profile title"),
        ShopCosmeticItem("vibe_king", "Vibe King", 1_000L, 0xFFFBBF24, "3 days · Profile title"),
        ShopCosmeticItem("vibe_master", "Vibe Master", 1_000L, 0xFF34D399, "3 days · Profile title"),
        ShopCosmeticItem("vip_member", "VIP Member", 1_000L, 0xFFF0ABFC, "3 days · Profile title"),
        ShopCosmeticItem("voice_host", "Voice Host", 1_000L, 0xFF67E8F9, "3 days · Profile title")
    )
    val frames = listOf(
        ShopCosmeticItem("uploaded_frame_01", "Profile Frame", 1100L, 0xFFFF6B8A, "Uploaded profile frame · 3 days"),
        ShopCosmeticItem("uploaded_frame_02", "Profile Frame", 1200L, 0xFF8B5CF6, "Uploaded profile frame · 3 days"),
        ShopCosmeticItem("uploaded_frame_03", "Profile Frame", 1300L, 0xFF06B6D4, "Uploaded profile frame · 3 days"),
        ShopCosmeticItem("uploaded_frame_04", "Profile Frame", 1400L, 0xFFF59E0B, "Uploaded profile frame · 3 days"),
        ShopCosmeticItem("uploaded_frame_05", "Profile Frame", 1500L, 0xFF10B981, "Uploaded profile frame · 3 days"),
        ShopCosmeticItem("uploaded_frame_06", "Profile Frame", 1600L, 0xFFEC4899, "Uploaded profile frame · 3 days"),
        ShopCosmeticItem("uploaded_frame_07", "Profile Frame", 1700L, 0xFF6366F1, "Uploaded profile frame · 3 days"),
        ShopCosmeticItem("uploaded_frame_08", "Profile Frame", 1800L, 0xFF14B8A6, "Uploaded profile frame · 3 days"),
        ShopCosmeticItem("uploaded_frame_09", "Profile Frame", 1900L, 0xFFFF6B8A, "Uploaded profile frame · 3 days"),
        ShopCosmeticItem("uploaded_frame_10", "Profile Frame", 2000L, 0xFF8B5CF6, "Uploaded profile frame · 3 days"),
        ShopCosmeticItem("uploaded_frame_11", "Profile Frame", 2100L, 0xFF06B6D4, "Uploaded profile frame · 3 days"),
        ShopCosmeticItem("uploaded_frame_12", "Profile Frame", 2200L, 0xFFF59E0B, "Uploaded profile frame · 3 days"),
        ShopCosmeticItem("uploaded_frame_13", "Profile Frame", 2300L, 0xFF10B981, "Uploaded profile frame · 3 days"),
        ShopCosmeticItem("uploaded_frame_14", "Profile Frame", 2400L, 0xFFEC4899, "Uploaded profile frame · 3 days"),
        ShopCosmeticItem("uploaded_frame_15", "Profile Frame", 2500L, 0xFF6366F1, "Uploaded profile frame · 3 days"),
        ShopCosmeticItem("uploaded_frame_16", "Profile Frame", 2600L, 0xFF14B8A6, "Uploaded profile frame · 3 days"),
        ShopCosmeticItem("uploaded_frame_17", "Profile Frame", 2700L, 0xFFFF6B8A, "Uploaded profile frame · 3 days"),
        ShopCosmeticItem("uploaded_frame_18", "Profile Frame", 2800L, 0xFF8B5CF6, "Uploaded profile frame · 3 days"),
        ShopCosmeticItem("uploaded_frame_19", "Profile Frame", 2900L, 0xFF06B6D4, "Uploaded profile frame · 3 days"),
        ShopCosmeticItem("uploaded_frame_20", "Profile Frame", 3000L, 0xFFF59E0B, "Uploaded profile frame · 3 days"),
        ShopCosmeticItem("uploaded_frame_21", "Profile Frame", 3100L, 0xFF10B981, "Uploaded profile frame · 3 days"),
        ShopCosmeticItem("uploaded_frame_22", "Profile Frame", 3200L, 0xFFEC4899, "Uploaded profile frame · 3 days"),
        ShopCosmeticItem("uploaded_frame_23", "Profile Frame", 3300L, 0xFF6366F1, "Uploaded profile frame · 3 days"),
        ShopCosmeticItem("uploaded_frame_24", "Profile Frame", 3400L, 0xFF14B8A6, "Uploaded profile frame · 3 days"),
        ShopCosmeticItem("uploaded_frame_25", "Profile Frame", 3500L, 0xFFFF6B8A, "Uploaded profile frame · 3 days"),
        ShopCosmeticItem("uploaded_frame_26", "Profile Frame", 3600L, 0xFF8B5CF6, "Uploaded profile frame · 3 days"),
        ShopCosmeticItem("uploaded_frame_27", "Profile Frame", 3700L, 0xFF06B6D4, "Uploaded profile frame · 3 days"),
        ShopCosmeticItem("uploaded_frame_28", "Profile Frame", 3800L, 0xFFF59E0B, "Uploaded profile frame · 3 days"),
        ShopCosmeticItem("uploaded_frame_29", "Profile Frame", 3900L, 0xFF10B981, "Uploaded profile frame · 3 days"),
        ShopCosmeticItem("uploaded_frame_30", "Profile Frame", 4000L, 0xFFEC4899, "Uploaded profile frame · 3 days"),
        ShopCosmeticItem("uploaded_frame_31", "Profile Frame", 4100L, 0xFF6366F1, "Uploaded profile frame · 3 days"),
        ShopCosmeticItem("uploaded_frame_32", "Profile Frame", 4200L, 0xFF14B8A6, "Uploaded profile frame · 3 days"),
        ShopCosmeticItem("uploaded_frame_33", "Profile Frame", 4300L, 0xFFFF6B8A, "Uploaded profile frame · 3 days"),
        ShopCosmeticItem("uploaded_frame_34", "Profile Frame", 4400L, 0xFF8B5CF6, "Uploaded profile frame · 3 days"),
        ShopCosmeticItem("uploaded_frame_35", "Profile Frame", 4500L, 0xFF06B6D4, "Uploaded profile frame · 3 days"),
        ShopCosmeticItem("uploaded_frame_36", "Profile Frame", 4600L, 0xFFF59E0B, "Uploaded profile frame · 3 days"),
        ShopCosmeticItem("uploaded_frame_37", "Profile Frame", 4700L, 0xFF10B981, "Uploaded profile frame · 3 days"),
        ShopCosmeticItem("uploaded_frame_38", "Profile Frame", 4800L, 0xFFEC4899, "Uploaded profile frame · 3 days")
    )
    val chatBubbles = listOf(
        ShopCosmeticItem("star_witch", "Star Witch", 1_500L, 0xFFB98BFF, "3 days · Chat bubble"),
        ShopCosmeticItem("fire_dragon", "Fire Dragon", 2_000L, 0xFFFF7043, "3 days · Chat bubble"),
        ShopCosmeticItem("neon_diamonds", "Neon Diamonds", 2_500L, 0xFF39D5FF, "3 days · Chat bubble"),
        ShopCosmeticItem("cute_chick_kitty", "Cute Chick / Kitty", 1_500L, 0xFFFFA6CE, "3 days · Chat bubble"),
        ShopCosmeticItem("cyber_mecha", "Cyber Mecha", 2_500L, 0xFF7D9EFF, "3 days · Chat bubble"),
        ShopCosmeticItem("steampunk_brass", "Steampunk Brass", 2_000L, 0xFFD6A15D, "3 days · Chat bubble")
    )
    val badges = listOf(
        ShopCosmeticItem("lucky_star", "Lucky Star", 0L, 0xFF34D399, "A free bright start"),
        ShopCosmeticItem("top_fan", "Top Fan", 5_000L, 0xFFFFC857, "Show your support"),
        ShopCosmeticItem("social_star", "Social Star", 8_000L, 0xFFFF6FAE, "A badge for social vibes"),
        ShopCosmeticItem("explorer", "Explorer", 12_000L, 0xFF45B7F0, "Always discovering"),
        ShopCosmeticItem("dreamer", "Dreamer", 15_000L, 0xFF9B7BFF, "Made of big dreams"),
        ShopCosmeticItem("super_star", "Super Star", 18_000L, 0xFF36C9E8, "Shine on every profile"),
        ShopCosmeticItem("friendship", "Friendship", 20_000L, 0xFFFF984F, "Celebrate good connections"),
        ShopCosmeticItem("party_king", "Party King", 22_000L, 0xFFFF5D73, "Bring the room to life"),
        ShopCosmeticItem("fashion_icon", "Fashion Icon", 25_000L, 0xFFC084FC, "Stand out in style"),
        ShopCosmeticItem("royal", "Royal", 28_000L, 0xFFD4AF37, "A royal signature"),
        ShopCosmeticItem("legend_badge", "Legend", 30_000L, 0xFFFFB347, "A lasting VibePlay mark"),
        ShopCosmeticItem("vibeplay_star", "VibePlay Star", 35_000L, 0xFF8B7CFF, "The signature badge")
    )
}

object VibeCatalogDefaults {
    // Curated gift ladder: affordable reactions through rare premium room gifts.
    // The same catalog powers both Voice Room and Inbox gifting.
    val defaultGifts = listOf(
        GiftCatalogItem(id = "gift_sunset_love", name = "Sunset Love", category = "Love", coinCost = 19_999L, emoji = "🌅", accentColorHex = "#F9A8D4"),
        GiftCatalogItem(id = "gift_royal_vows", name = "Royal Vows", category = "Love", coinCost = 99_999L, emoji = "💖", accentColorHex = "#D4AF37"),
        GiftCatalogItem(id = "gift_prism_muse", name = "Prism Muse", category = "Premium", coinCost = 49_999L, emoji = "🦋", accentColorHex = "#B78BFF"),
        GiftCatalogItem(id = "gift_sunlit_dream", name = "Sunlit Dream", category = "Daily", coinCost = 29_999L, emoji = "✨", accentColorHex = "#F6C779"),
        GiftCatalogItem(id = "gift_kiss_you", name = "Kiss You", category = "Love", coinCost = 100L, emoji = "💋", accentColorHex = "#FF4E91"),
        GiftCatalogItem(id = "gift_royal_garden", name = "Royal Garden", category = "Premium", coinCost = 9_999L, emoji = "🌹", accentColorHex = "#D4AF37"),
        GiftCatalogItem(id = "gift_sakura_moon", name = "Sakura Moon", category = "Premium", coinCost = 52_000L, emoji = "🌸", accentColorHex = "#C9A7FF"),
        GiftCatalogItem(id = "gift_blue_sakura_kiss", name = "Sakura Kiss", category = "Love", coinCost = 49_000L, emoji = "💙", accentColorHex = "#45C7E8"),
        GiftCatalogItem(id = "gift_royal_romance", name = "Royal Romance", category = "Love", coinCost = 55_000L, emoji = "💚", accentColorHex = "#67D6A5"),
        GiftCatalogItem(id = "gift_neon_car", name = "Neon Car", category = "Premium", coinCost = 29_999L, emoji = "🏎️", accentColorHex = "#35D9FF"),
        GiftCatalogItem(id = "gift_ocean_mermaid", name = "Ocean Mermaid", category = "Premium", coinCost = 70_000L, emoji = "🧜‍♀️", accentColorHex = "#55DDF5"),
        GiftCatalogItem(id = "gift_eternal_trinity", name = "Eternal Trinity", category = "Premium", coinCost = 180_000L, emoji = "🔱", accentColorHex = "#D9B76E"),
        GiftCatalogItem(id = "gift_royal_cruise", name = "Royal Cruise", category = "Premium", coinCost = 69_999L, emoji = "🚢", accentColorHex = "#D4AF37"),
        GiftCatalogItem(id = "gift_fish", name = "Fish", category = "Premium", coinCost = 9_999L, emoji = "🐠", accentColorHex = "#38BDF8"),
        GiftCatalogItem(id = "gift_royal_cat", name = "Royal Cat", category = "Premium", coinCost = 9_500L, emoji = "🐱", accentColorHex = "#D4AF37"),
        GiftCatalogItem(id = "gift_coca_cola", name = "Coca Cola", category = "Daily", coinCost = 1_999L, emoji = "🥤", accentColorHex = "#EF4444"),
        GiftCatalogItem(id = "gift_sakura", name = "Sakura", category = "Love", coinCost = 7_999L, emoji = "🌸", accentColorHex = "#F472B6"),
        GiftCatalogItem(id = "gift_rose", name = "Rose", category = "Love", coinCost = 2_999L, emoji = "🌹", accentColorHex = "#F43F5E"),
        GiftCatalogItem(id = "gift_teddy", name = "Teddy", category = "Daily", coinCost = 4_999L, emoji = "🧸", accentColorHex = "#C08457"),
        GiftCatalogItem(id = "gift_love_wheel", name = "Love Wheel", category = "Love", coinCost = 8_999L, emoji = "🎡", accentColorHex = "#EC4899"),
        GiftCatalogItem(id = "gift_bunny", name = "Bunny", category = "Daily", coinCost = 5_999L, emoji = "🐰", accentColorHex = "#F9A8D4"),
        GiftCatalogItem(id = "gift_rose_bouquet", name = "Rose Bouquet", category = "Love", coinCost = 6_999L, emoji = "💐", accentColorHex = "#FB7185"),
        GiftCatalogItem(id = "gift_kiss", name = "Kiss", category = "Love", coinCost = 3_999L, emoji = "💋", accentColorHex = "#F43F5E"),
        GiftCatalogItem(id = "gift_love_hug", name = "Love Hug", category = "Love", coinCost = 4_999L, emoji = "🤗", accentColorHex = "#FB7185"),
        GiftCatalogItem(id = "gift_golden_mic", name = "Golden Mic", category = "Premium", coinCost = 9_999L, emoji = "🎙️", accentColorHex = "#D4AF37"),
        GiftCatalogItem(id = "gift_chocolate", name = "Chocolate", category = "Daily", coinCost = 2_999L, emoji = "🍫", accentColorHex = "#8B5E3C"),
        GiftCatalogItem(id = "gift_icecream", name = "Ice Cream", category = "Daily", coinCost = 1_999L, emoji = "🍦", accentColorHex = "#F9A8D4"),
        GiftCatalogItem(id = "gift_diamond_heels", name = "Diamond Heels", category = "Premium", coinCost = 19_999L, emoji = "👠", accentColorHex = "#CBD5E1"),
        GiftCatalogItem(id = "gift_diamond_ring", name = "Diamond Ring", category = "Love", coinCost = 14_999L, emoji = "💍", accentColorHex = "#E5E7EB"),
        GiftCatalogItem(id = "gift_lipstick", name = "Lipstick", category = "Daily", coinCost = 3_999L, emoji = "💄", accentColorHex = "#FB7185"),
        GiftCatalogItem(id = "gift_perfume", name = "Perfume", category = "Premium", coinCost = 12_999L, emoji = "🧴", accentColorHex = "#A78BFA"),
        GiftCatalogItem(id = "gift_love_letter", name = "Love Letter", category = "Love", coinCost = 5_999L, emoji = "💌", accentColorHex = "#FB7185"),
        GiftCatalogItem(id = "gift_new_year", name = "New Year", category = "Premium", coinCost = 15_999L, emoji = "🎆", accentColorHex = "#FBBF24"),
        GiftCatalogItem(id = "gift_hearts", name = "Hearts", category = "Love", coinCost = 3_999L, emoji = "💕", accentColorHex = "#F472B6"),
        GiftCatalogItem(id = "gift_enchanted_heart", name = "Enchanted Heart", category = "Premium", coinCost = 50_000L, emoji = "💖", accentColorHex = "#E879F9")
    )

    val vipTiers = listOf(
        VipTier(1, "VIP 1 · Starlight", 15_000L, 0xFFE53935, "Cyan Ripple Entrance", listOf("VIP 1 Exclusive Badge", "30-day VIP membership")),
        VipTier(2, "VIP 2 · Neon Pulse", 30_000L, 0xFFFB8C00, "Aurora Wave Banner", listOf("VIP 2 Exclusive Badge", "30-day VIP membership")),
        VipTier(3, "VIP 3 · Coral Crown", 60_000L, 0xFFFDD835, "Pink Spotlight Arrival", listOf("VIP 3 Exclusive Badge", "30-day VIP membership")),
        VipTier(4, "VIP 4 · Royal Gold", 100_000L, 0xFF43A047, "Golden Crown Shower", listOf("VIP 4 Exclusive Badge", "30-day VIP membership")),
        VipTier(5, "VIP 5 · Apex Legend", 175_000L, 0xFF00897B, "Full-Screen Galaxy Entrance", listOf("VIP 5 Exclusive Badge", "Premium VIP frame", "30-day VIP membership")),
        VipTier(6, "VIP 6 · Aurora", 275_000L, 0xFF1E88E5, "Aurora Portal", listOf("VIP 6 Exclusive Badge", "Premium VIP frame", "30-day VIP membership")),
        VipTier(7, "VIP 7 · Eclipse", 400_000L, 0xFF8E24AA, "Eclipse Spotlight", listOf("VIP 7 Exclusive Badge", "Premium VIP frame", "30-day VIP membership")),
        VipTier(8, "VIP 8 · Stellar", 600_000L, 0xFFD81B60, "Stellar Burst", listOf("VIP 8 Exclusive Badge", "Premium VIP frame", "30-day VIP membership")),
        VipTier(9, "VIP 9 · Celestial", 900_000L, 0xFF5E35B1, "Celestial Arrival", listOf("VIP 9 Exclusive Badge", "Premium VIP frame", "30-day VIP membership")),
        VipTier(10, "VIP 10 · Imperial", 1_300_000L, 0xFF3949AB, "Imperial Lightfall", listOf("VIP 10 Exclusive Badge", "Premium VIP frame", "30-day VIP membership")),
        VipTier(11, "VIP 11 · Sovereign", 1_800_000L, 0xFF00838F, "Sovereign Portal", listOf("VIP 11 Exclusive Badge", "Premium VIP frame", "30-day VIP membership")),
        VipTier(12, "VIP 12 · Divine", 2_500_000L, 0xFFAD1457, "Divine Galaxy", listOf("VIP 12 Exclusive Badge", "Premium VIP frame", "30-day VIP membership")),
    )
}


@Keep
@IgnoreExtraProperties
data class RoomMusicState(
    val trackId: String = "",
    val status: String = "STOPPED",
    val positionMs: Long = 0L,
    val updatedBy: String = "",
    val updatedAt: Timestamp? = null,
    val queueTrackIds: List<String> = emptyList(),
    val loopOne: Boolean = false,
    val trackAddedByUserId: String = "",
    val queueTrackAddedByUserIds: Map<String, String> = emptyMap(),
    val queueTrackMetadata: Map<String, Map<String, String>> = emptyMap()
)
