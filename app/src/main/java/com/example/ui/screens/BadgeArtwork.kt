package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Dp
import com.example.R

private val badgeSpriteIndex = mapOf(
    "lucky_star" to 11,
    "top_fan" to 1,
    "social_star" to 2,
    "explorer" to 3,
    "dreamer" to 4,
    "super_star" to 5,
    "friendship" to 6,
    "party_king" to 7,
    "fashion_icon" to 8,
    "royal" to 9,
    "legend_badge" to 10,
    "vibeplay_star" to 11
)

@Composable
fun BadgeArtwork(badgeId: String, badgeSize: Dp, animated: Boolean = true) {
    val sprite = ImageBitmap.imageResource(id = R.drawable.vibeplay_badges_sheet)
    val index = badgeSpriteIndex[badgeId] ?: 11
    val pulse by rememberInfiniteTransition(label = "badge_glow").animateFloat(
        initialValue = 0.97f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(tween(1050), repeatMode = RepeatMode.Reverse),
        label = "badge_pulse"
    )
    Canvas(
        modifier = Modifier.size(badgeSize).graphicsLayer {
            val scale = if (animated) pulse else 1f
            scaleX = scale
            scaleY = scale
        }
    ) {
        val columns = 5
        val rows = 3
        if (sprite.width < columns || sprite.height < rows) return@Canvas
        val cellWidth = sprite.width / columns
        val cellHeight = sprite.height / rows
        val column = index % columns
        val row = index / columns
        drawImage(
            image = sprite,
            srcOffset = IntOffset(column * cellWidth, row * cellHeight),
            srcSize = IntSize(cellWidth, cellHeight),
            dstOffset = IntOffset.Zero,
            dstSize = IntSize(this.size.width.toInt(), this.size.height.toInt())
        )
    }
}
