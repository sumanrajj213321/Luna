package com.example.ui.screens

import android.graphics.BitmapFactory

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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

/**
 * Displays the bundled badge sprite in its original artwork shape.
 * Badges are static: no pulse, tilt, shadow animation, or shine sweep.
 */
@Composable
fun BadgeArtwork(badgeId: String, badgeSize: Dp, animated: Boolean = false) {
    val context = LocalContext.current
    val sprite = remember(context) {
        runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.vibeplay_badges_sheet)?.asImageBitmap()
        }.getOrNull()
    }
    val featuredSprite = remember(context) {
        runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.featured_badges_sheet)?.asImageBitmap()
        }.getOrNull()
    }
    val featuredIndex = when (badgeId) {
        "top_fan" -> 0
        "social_star" -> 1
        "explorer" -> 2
        "dreamer" -> 3
        else -> -1
    }
    val index = (badgeSpriteIndex[badgeId] ?: 11).coerceIn(0, 11)

    Canvas(modifier = Modifier.size(badgeSize)) {
        if (featuredIndex >= 0 && featuredSprite != null) {
            val cellWidth = featuredSprite.width / 2
            val cellHeight = featuredSprite.height / 2
            val column = featuredIndex % 2
            val row = featuredIndex / 2
            drawImage(
                image = featuredSprite,
                srcOffset = IntOffset(column * cellWidth, row * cellHeight),
                srcSize = IntSize(cellWidth, cellHeight),
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(size.width.toInt(), size.height.toInt())
            )
        } else {
            val artwork = sprite ?: return@Canvas
            val columns = 5
            val rows = 3
            val cellWidth = artwork.width / columns
            val cellHeight = artwork.height / rows
            if (cellWidth <= 0 || cellHeight <= 0) return@Canvas

            val column = index % columns
            val row = index / columns
            drawImage(
                image = artwork,
                srcOffset = IntOffset(column * cellWidth, row * cellHeight),
                srcSize = IntSize(cellWidth, cellHeight),
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(size.width.toInt(), size.height.toInt())
            )
        }
    }
}
