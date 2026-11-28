package com.example.ui.screens

import android.graphics.BitmapFactory

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.graphics.graphicsLayer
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
 * Displays the real, individually illustrated badge sprites from the bundled
 * VibePlay artwork sheet. Animation is a restrained 3D-style tilt/pulse plus
 * a moving metallic light sweep; it does not replace the source artwork.
 */
@Composable
fun BadgeArtwork(badgeId: String, badgeSize: Dp, animated: Boolean = true) {
    val context = LocalContext.current
    // Decode the bundled WebP directly. imageResource() assumes BitmapDrawable
    // and can crash when Android resolves this resource as another drawable type.
    val sprite = remember(context) {
        runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.vibeplay_badges_sheet)?.asImageBitmap()
        }.getOrNull()
    }
    val index = (badgeSpriteIndex[badgeId] ?: 11).coerceIn(0, 11)
    val transition = rememberInfiniteTransition(label = "premium_badge")
    val pulse by transition.animateFloat(
        initialValue = 0.985f,
        targetValue = 1.025f,
        animationSpec = infiniteRepeatable(tween(1350), repeatMode = RepeatMode.Reverse),
        label = "badge_pulse"
    )
    val tilt by transition.animateFloat(
        initialValue = -1.8f,
        targetValue = 1.8f,
        animationSpec = infiniteRepeatable(tween(2200), repeatMode = RepeatMode.Reverse),
        label = "badge_tilt"
    )
    val shine by transition.animateFloat(
        initialValue = -1.2f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(tween(1900), repeatMode = RepeatMode.Restart),
        label = "badge_shine"
    )

    Canvas(
        modifier = Modifier.size(badgeSize).graphicsLayer {
            val scale = if (animated) pulse else 1f
            scaleX = scale
            scaleY = scale
            rotationZ = if (animated) tilt else 0f
            shadowElevation = if (animated) 8.dp.toPx() else 0f
            cameraDistance = 24f * density
        }
    ) {
        val artwork = sprite ?: return@Canvas
        val columns = 5
        val rows = 3
        if (artwork.width < columns || artwork.height < rows) return@Canvas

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

        if (animated) {
            val sweepX = size.width * ((shine + 1.2f) / 2.4f)
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.04f),
                        Color.White.copy(alpha = 0.34f),
                        Color.White.copy(alpha = 0.05f),
                        Color.Transparent
                    ),
                    start = Offset(sweepX - size.width * 0.28f, 0f),
                    end = Offset(sweepX + size.width * 0.28f, size.height)
                )
            )
        }
    }
}
