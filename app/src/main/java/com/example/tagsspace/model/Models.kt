package com.example.tagsspace.model

enum class BondType(val label: String, val iconLabel: String, val emoji: String) {
    BRO("Bro", "Boxing Glove", "🥊"),
    BESTIE("Bestie", "Red Bow", "🎀"),
    CONFIDENT("Confidant", "Puzzle Piece", "🧩"),
    LUCKY("Siblings", "Four-Leaf Clover", "🍀"),
    CP("CP", "Heart & Ring", "💖")
}

data class BondUser(
    val id: String,
    val name: String,
    val avatarUrl: String,
    val initials: String = name.take(1).uppercase(),
    val badgeTitle: String? = null,
    val gender: String = ""
)

data class BondTag(
    val id: String,
    val userId: String,
    val name: String,
    val avatarUrl: String,
    val bondType: BondType,
    val level: Int,
    val intimacyPoints: Long,
    val nextLevelPoints: Long,
    val startedAt: String,
    val daysTogether: Int,
    val isTopLevel: Boolean = false,
    val note: String? = null,
    val ringId: String? = null,
    val partnerGender: String = ""
)

data class ExclusiveBond(
    val id: String,
    val partnerA: BondUser,
    val partnerB: BondUser,
    val bannerImageUrl: String,
    val daysTogether: Int,
    val level: Int,
    val bondType: BondType,
    val intimacyPoints: Long = 0L,
    val title: String = "Exclusive relationship",
    val cpExp: Long = 0L,
    val anniversaryText: String? = null,
    val customQuote: String? = null,
    val ringId: String? = null
)

enum class RingTier {
    COMMON, RARE, EPIC, LEGENDARY, MYTHIC
}

data class RingItem(
    val id: String,
    val name: String,
    val imageUrl: String,
    val tier: RingTier,
    val unlocked: Boolean = true,
    val equipped: Boolean = false,
    val description: String? = null,
    val bonusPercentage: Int = 10
)

data class GiftItem(
    val id: String,
    val senderName: String,
    val senderAvatar: String,
    val giftName: String,
    val giftImageUrl: String,
    val sentAt: String,
    val giftValue: Long = 50000L,
    val senderId: String = ""
)

data class CoinGift(
    val id: String,
    val name: String,
    val emoji: String,
    val coinCost: Long,
    val intimacyGain: Long = coinCost,
    val imageUrl: String,
    val description: String = ""
)

data class BffSpaceData(
    val user: BondUser,
    val totalBondsCount: Int,
    val totalCpCount: Int,
    val cpBond: ExclusiveBond?,
    val exclusiveBond: ExclusiveBond?,
    val tags: List<BondTag>
)

data class CoupleHomeData(
    val coupleId: String,
    val partnerA: BondUser,
    val partnerB: BondUser,
    val anniversaryDate: String,
    val daysTogether: Int,
    val loveLevel: Int,
    val lovePoints: Long,
    val blessingPoints: Long,
    val rings: List<RingItem>,
    val recentGifts: List<GiftItem>,
    val equippedRing: RingItem?,
    val coverImageUrl: String = ""
)
