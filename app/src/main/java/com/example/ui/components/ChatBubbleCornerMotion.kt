package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Subtle decorative artwork motion; all ornaments are vector-drawn, never system emoji. */
@Composable
fun ChatBubbleCornerMotion(bubbleId: String, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "bubble-corner-motion")
    val phase by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(5200, easing = LinearEasing), RepeatMode.Restart),
        label = "slow-sparkle"
    )
    val accent = when (bubbleId) {
        "star_witch" -> Color(0xFFFFD5F0)
        "fire_dragon" -> Color(0xFFFFB16B)
        "neon_diamonds" -> Color(0xFFB9E8FF)
        "cute_chick_kitty" -> Color(0xFFFFB6D8)
        "cyber_mecha" -> Color(0xFF9DEBFF)
        else -> Color(0xFFFFD68A)
    }
    Canvas(modifier = modifier.size(34.dp)) {
        val pulse = 0.65f + 0.35f * ((sin(phase * 2f * PI).toFloat() + 1f) / 2f)
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        // Tiny four-point glints drift gently around the corner.
        for (n in 0..2) {
            val angle = phase * 2f * PI + n * (2f * PI / 3f)
            val radius = size.minDimension * (0.22f + n * 0.08f)
            val x = cx + cos(angle).toFloat() * radius
            val y = cy + sin(angle).toFloat() * radius
            val r = size.minDimension * 0.075f * pulse
            drawLine(accent.copy(alpha = 0.75f * pulse), Offset(x-r, y), Offset(x+r, y), strokeWidth = 1.5f)
            drawLine(accent.copy(alpha = 0.75f * pulse), Offset(x, y-r), Offset(x, y+r), strokeWidth = 1.5f)
            drawCircle(accent.copy(alpha = 0.8f * pulse), radius = r * 0.42f, center = Offset(x,y))
        }
        // Four-petal mini flower, kept close to the edge so text stays clear.
        val fx = size.width * 0.76f
        val fy = size.height * 0.72f
        val petal = size.minDimension * 0.075f
        for (n in 0..3) {
            val a = n * (PI / 2.0)
            drawCircle(accent.copy(alpha = 0.55f * pulse), petal,
                Offset(fx + cos(a).toFloat() * petal, fy + sin(a).toFloat() * petal))
        }
        drawCircle(Color(0xFFFFE8A3).copy(alpha = 0.9f * pulse), petal * 0.42f, Offset(fx,fy))
        drawCircle(accent.copy(alpha = 0.65f), size.minDimension * 0.24f, Offset(cx,cy), style = Stroke(width = 1.dp.toPx()))
    }
}
