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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val badgePalette = listOf(
    Color(0xFF35D6A0), Color(0xFFFFC857), Color(0xFFFF6FAE),
    Color(0xFF45B7F0), Color(0xFF9B7BFF), Color(0xFF36C9E8),
    Color(0xFFFF984F), Color(0xFFFF5D73), Color(0xFFC084FC),
    Color(0xFFD4AF37), Color(0xFFFFB347), Color(0xFF8B7CFF)
)

private val badgeIndices = mapOf(
    "lucky_star" to 0, "top_fan" to 1, "social_star" to 2,
    "explorer" to 3, "dreamer" to 4, "super_star" to 5,
    "friendship" to 6, "party_king" to 7, "fashion_icon" to 8,
    "royal" to 9, "legend_badge" to 10, "vibeplay_star" to 11
)

@Composable
fun BadgeArtwork(badgeId: String, badgeSize: Dp, animated: Boolean = true) {
    val index = badgeIndices[badgeId] ?: 11
    val accent = badgePalette[index]
    val pulse by rememberInfiniteTransition(label = "badge_glow").animateFloat(
        initialValue = 0.985f,
        targetValue = 1.015f,
        animationSpec = infiniteRepeatable(tween(1400), repeatMode = RepeatMode.Reverse),
        label = "badge_pulse"
    )
    Canvas(
        modifier = Modifier.size(badgeSize).graphicsLayer {
            val scale = if (animated) pulse else 1f
            scaleX = scale
            scaleY = scale
        }
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val radius = size.minDimension * 0.43f

        // Layered metallic medallion with a soft cast shadow and polished rim.
        drawCircle(Color.Black.copy(alpha = 0.28f), radius * 0.98f, Offset(cx, cy + radius * 0.075f))
        drawCircle(
            Brush.linearGradient(listOf(Color.White, accent, accent.copy(alpha = 0.72f), Color(0xFF25213D))),
            radius,
            Offset(cx, cy)
        )
        drawCircle(Color(0xFF171426), radius * 0.83f, Offset(cx, cy))
        drawCircle(
            Brush.linearGradient(listOf(Color.White.copy(alpha = 0.9f), accent, Color(0xFF6A4B24))),
            radius * 0.77f,
            Offset(cx, cy),
            style = Stroke(width = radius * 0.075f)
        )
        drawCircle(
            Brush.linearGradient(listOf(accent.copy(alpha = 0.42f), Color(0xFF242039))),
            radius * 0.69f,
            Offset(cx, cy)
        )

        val emblem = Path()
        when (index % 4) {
            0, 1 -> {
                val points = 10
                for (point in 0 until points) {
                    val angle = -PI / 2.0 + point * PI / 5.0
                    val r = if (point % 2 == 0) radius * 0.55f else radius * 0.25f
                    val x = cx + cos(angle).toFloat() * r
                    val y = cy + sin(angle).toFloat() * r
                    if (point == 0) emblem.moveTo(x, y) else emblem.lineTo(x, y)
                }
                emblem.close()
            }
            2, 3 -> {
                emblem.moveTo(cx, cy - radius * 0.53f)
                emblem.lineTo(cx + radius * 0.46f, cy - radius * 0.12f)
                emblem.lineTo(cx + radius * 0.34f, cy + radius * 0.42f)
                emblem.lineTo(cx, cy + radius * 0.57f)
                emblem.lineTo(cx - radius * 0.34f, cy + radius * 0.42f)
                emblem.lineTo(cx - radius * 0.46f, cy - radius * 0.12f)
                emblem.close()
            }
        }
        drawPath(
            path = emblem,
            brush = Brush.linearGradient(
                listOf(Color.White, accent.copy(alpha = 0.98f), accent.copy(alpha = 0.55f)),
                start = Offset(cx - radius * 0.5f, cy - radius * 0.55f),
                end = Offset(cx + radius * 0.45f, cy + radius * 0.55f)
            )
        )
        drawPath(path = emblem, color = Color.White.copy(alpha = 0.7f), style = Stroke(width = radius * 0.035f))
        drawCircle(Color.White.copy(alpha = 0.72f), radius * 0.10f, Offset(cx - radius * 0.36f, cy - radius * 0.48f))
        drawCircle(Color.White.copy(alpha = 0.5f), radius * 0.045f, Offset(cx + radius * 0.43f, cy - radius * 0.24f))
        drawCircle(accent.copy(alpha = 0.8f), radius * 0.055f, Offset(cx, cy + radius * 0.72f))
    }
}
