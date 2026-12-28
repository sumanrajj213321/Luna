package com.example.tagsspace.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.tagsspace.model.BondType

object BondThemes {

    val BroPrimary = Color(0xFF3157C8)
    val BroSecondary = Color(0xFF9AB9FF)
    val BroCardGradient = Brush.verticalGradient(
        colors = listOf(Color(0xFFB9CFFF), Color(0xFF7197ED))
    )
    val BroLightBg = Color(0xFFEEF2FF)

    val BestiePrimary = Color(0xFF8966C7)
    val BestieSecondary = Color(0xFFC9B6F0)
    val BestieCardGradient = Brush.verticalGradient(
        colors = listOf(Color(0xFFE5D9FA), Color(0xFFBDA5E8))
    )
    val BestieLightBg = Color(0xFFF4EFFF)

    val ConfidentPrimary = Color(0xFF438F70)
    val ConfidentSecondary = Color(0xFFA9DEC4)
    val ConfidentCardGradient = Brush.verticalGradient(
        colors = listOf(Color(0xFFC9EBD9), Color(0xFF70B99A))
    )
    val ConfidentLightBg = Color(0xFFEFF8F2)

    val LuckyPrimary = Color(0xFF54B88A)
    val LuckySecondary = Color(0xFFA8E8C8)
    val LuckyCardGradient = Brush.verticalGradient(
        colors = listOf(Color(0xFFC9F2DD), Color(0xFF8DD9B2))
    )
    val LuckyLightBg = Color(0xFFF0FDF4)

    val CpPrimary = Color(0xFFDA7B93)
    val CpSecondary = Color(0xFFE9A8B8)
    val CpCardGradient = Brush.linearGradient(
        colors = listOf(Color(0xFFF2B6C5), Color(0xFFDA7B93), Color(0xFFC96A85))
    )
    val CpRibbonGradient = Brush.horizontalGradient(
        colors = listOf(Color(0xFF8F5C9F), Color(0xFFB66E9A), Color(0xFFDA7B93))
    )
    val CpCardBg = Brush.linearGradient(
        colors = listOf(Color(0xFFF8E2E8), Color(0xFFFFF1F4), Color(0xFFFFF8E7))
    )

    // Mythic / Diamond celestial tier gradient for LV16 - LV20
    val MythicTierGradient = Brush.horizontalGradient(
        colors = listOf(Color(0xFF9333EA), Color(0xFFEC4899), Color(0xFFF59E0B))
    )

    fun getCardGradient(type: BondType, level: Int = 1): Brush {
        // Couple keeps its signature rose-pink palette at every level.
        if (type == BondType.CP) return CpCardGradient
        if (level >= 16) {
            return MythicTierGradient
        }
        return when (type) {
            BondType.BRO -> BroCardGradient
            BondType.BESTIE -> BestieCardGradient
            BondType.CONFIDENT -> ConfidentCardGradient
            BondType.LUCKY -> LuckyCardGradient
            BondType.CP -> CpCardGradient
        }
    }

    fun getPrimaryColor(type: BondType, level: Int = 1): Color {
        // Do not replace Couple's rose border with the generic mythic tier color.
        if (type == BondType.CP) return CpPrimary
        if (level >= 16) {
            return Color(0xFFEC4899)
        }
        return when (type) {
            BondType.BRO -> BroPrimary
            BondType.BESTIE -> BestiePrimary
            BondType.CONFIDENT -> ConfidentPrimary
            BondType.LUCKY -> LuckyPrimary
            BondType.CP -> CpPrimary
        }
    }

    fun getLightBgColor(type: BondType): Color {
        return when (type) {
            BondType.BRO -> BroLightBg
            BondType.BESTIE -> BestieLightBg
            BondType.CONFIDENT -> ConfidentLightBg
            BondType.LUCKY -> LuckyLightBg
            BondType.CP -> Color(0xFFFFF0F5)
        }
    }

    /**
     * Tier classification for LV 1 through LV 20
     */
    enum class TierCategory(val label: String, val badgeColor: Color) {
        BRONZE("Bronze", Color(0xFF94A3B8)),     // LV 1-5
        SILVER("Silver", Color(0xFF38BDF8)),     // LV 6-10
        GOLD("Gold", Color(0xFFF59E0B)),         // LV 11-15
        MYTHIC("Mythic", Color(0xFFEC4899))      // LV 16-20
    }

    fun getTierCategory(level: Int): TierCategory {
        return when (level) {
            in 1..5 -> TierCategory.BRONZE
            in 6..10 -> TierCategory.SILVER
            in 11..15 -> TierCategory.GOLD
            else -> TierCategory.MYTHIC
        }
    }

    /**
     * 20-Level Thresholds table
     */
    data class LevelThresholdConfig(
        val level: Int,
        val minPoints: Long,
        val maxPoints: Long,
        val isTopLevel: Boolean = false
    )

    val LEVEL_THRESHOLDS = listOf(
        LevelThresholdConfig(1, 0L, 15000L),
        LevelThresholdConfig(2, 15000L, 45000L),
        LevelThresholdConfig(3, 45000L, 90000L),
        LevelThresholdConfig(4, 90000L, 180000L),
        LevelThresholdConfig(5, 180000L, 300000L),
        LevelThresholdConfig(6, 300000L, 600000L),
        LevelThresholdConfig(7, 600000L, 1200000L),
        LevelThresholdConfig(8, 1200000L, 2000000L),
        LevelThresholdConfig(9, 2000000L, 3000000L),
        LevelThresholdConfig(10, 3000000L, 4500000L),
        LevelThresholdConfig(11, 4500000L, 6500000L),
        LevelThresholdConfig(12, 6500000L, 9000000L),
        LevelThresholdConfig(13, 9000000L, 12000000L),
        LevelThresholdConfig(14, 12000000L, 16000000L),
        LevelThresholdConfig(15, 16000000L, 21000000L),
        LevelThresholdConfig(16, 21000000L, 27000000L),
        LevelThresholdConfig(17, 27000000L, 35000000L),
        LevelThresholdConfig(18, 35000000L, 45000000L),
        LevelThresholdConfig(19, 45000000L, 60000000L),
        LevelThresholdConfig(20, 60000000L, Long.MAX_VALUE, isTopLevel = true)
    )

    /**
     * Calculates level (1..20) from total intimacy points
     */
    fun calculateLevelFromPoints(points: Long): Int {
        for (i in LEVEL_THRESHOLDS.indices.reversed()) {
            if (points >= LEVEL_THRESHOLDS[i].minPoints) {
                return LEVEL_THRESHOLDS[i].level
            }
        }
        return 1
    }

    /** CP progression: each new level requires progressively more EXP. */
    fun calculateCpLevelFromExp(exp: Long): Int {
        val safeExp = exp.coerceAtLeast(0L)
        var level = 1
        var totalRequired = 0L
        while (level < 100) {
            val nextRequirement = (800.0 + 350.0 * Math.pow(level.toDouble(), 1.55)).toLong()
            if (safeExp < totalRequired + nextRequirement) break
            totalRequired += nextRequirement
            level++
        }
        return level
    }

    /**
     * Formats numbers into South Asian comma separated format (e.g., 45,24,284, 2,76,396)
     */
    fun formatIntimacyNumber(number: Long): String {
        val str = kotlin.math.abs(number).toString()
        if (str.length <= 3) return str
        val lastThree = str.substring(str.length - 3)
        val otherNumbers = str.substring(0, str.length - 3)
        val regex = Regex("\\B(?=(\\d{2})+(?!\\d))")
        val formattedRemaining = regex.replace(otherNumbers, ",")
        return "$formattedRemaining,$lastThree"
    }

    data class ProgressInfo(
        val fraction: Float,
        val pointsToNext: Long,
        val targetPoints: Long,
        val isTopLevel: Boolean,
        val statusText: String
    )

    fun calculateProgress(intimacyPoints: Long, level: Int): ProgressInfo {
        val currentLevel = level.coerceIn(1, 20)
        val isTopLevel = currentLevel >= 20

        if (isTopLevel) {
            return ProgressInfo(
                fraction = 1f,
                pointsToNext = 0L,
                targetPoints = intimacyPoints,
                isTopLevel = true,
                statusText = "Top level reached"
            )
        }

        val config = LEVEL_THRESHOLDS.getOrNull(currentLevel - 1) ?: LEVEL_THRESHOLDS[0]
        val targetPoints = config.maxPoints
        val minPoints = config.minPoints

        val pointsToNext = (targetPoints - intimacyPoints).coerceAtLeast(0L)
        val span = (targetPoints - minPoints).coerceAtLeast(1L)
        val currentProgress = (intimacyPoints - minPoints).coerceAtLeast(0L)
        val fraction = (currentProgress.toFloat() / span.toFloat()).coerceIn(0f, 1f)

        return ProgressInfo(
            fraction = fraction,
            pointsToNext = pointsToNext,
            targetPoints = targetPoints,
            isTopLevel = false,
            statusText = "${formatIntimacyNumber(pointsToNext)} intimacy to LV ${currentLevel + 1}"
        )
    }
}
