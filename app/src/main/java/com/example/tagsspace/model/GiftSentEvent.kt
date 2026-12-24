package com.example.tagsspace.model

/**
 * Host-app gift sent event payload.
 * Emitted when a gift transaction completes in the host application.
 * Processed idempotently via `giftTransactionId`.
 */
data class GiftSentEvent(
    val giftTransactionId: String,
    val senderId: String,
    val receiverId: String,
    val bondId: String,
    val giftId: String,
    val giftName: String,
    val giftImageUrl: String,
    val coinCost: Long,
    val sentAt: String
)

/**
 * Level progression event result after processing a gift.
 */
data class LevelProgressionResult(
    val previousLevel: Int,
    val newLevel: Int,
    val isLevelUp: Boolean,
    val previousIntimacy: Long,
    val newIntimacy: Long,
    val blessingDelta: Long
)
