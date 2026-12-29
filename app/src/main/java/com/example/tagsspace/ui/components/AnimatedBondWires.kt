package com.example.tagsspace.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/**
 * Animated twin energy lines joining the two partner avatars to the centre emblem.
 * Drawn behind the card content so the endpoints visually tuck under the avatars
 * and the centre emblem remains on top.
 */
@Composable
fun Modifier.animatedBondWires(accent: Color): Modifier {
    val transition = rememberInfiniteTransition(label = "bond_wire_flow")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = -44f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250),
            repeatMode = RepeatMode.Restart
        ),
        label = "bond_wire_dash"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bond_wire_pulse"
    )

    return this.drawBehind {
        val midY = 38.dp.toPx()
        val leftStart = 53.dp.toPx()
        val rightStart = size.width - leftStart
        val centre = size.width / 2f
        val ringHalfWidth = 34.dp.toPx()

        val left = Path().apply {
            moveTo(leftStart, midY)
            cubicTo(
                leftStart + 38.dp.toPx(), midY - 17.dp.toPx(),
                centre - 67.dp.toPx(), midY + 17.dp.toPx(),
                centre - ringHalfWidth, midY
            )
        }
        val right = Path().apply {
            moveTo(rightStart, midY)
            cubicTo(
                rightStart - 38.dp.toPx(), midY - 17.dp.toPx(),
                centre + 67.dp.toPx(), midY + 17.dp.toPx(),
                centre + ringHalfWidth, midY
            )
        }

        val glow = accent.copy(alpha = 0.22f)
        val line = accent.copy(alpha = 0.78f)
        val moving = Color.White.copy(alpha = pulse)
        val dash = PathEffect.dashPathEffect(
            floatArrayOf(8.dp.toPx(), 13.dp.toPx()),
            phase
        )

        listOf(left, right).forEach { path ->
            drawPath(path, glow, style = Stroke(width = 7.dp.toPx()))
            drawPath(path, line, style = Stroke(width = 2.dp.toPx()))
            drawPath(path, moving, style = Stroke(width = 2.dp.toPx(), pathEffect = dash))
        }

        drawCircle(line, radius = 3.dp.toPx(), center = Offset(leftStart, midY))
        drawCircle(line, radius = 3.dp.toPx(), center = Offset(rightStart, midY))
        drawCircle(moving, radius = 2.dp.toPx(), center = Offset(leftStart, midY))
        drawCircle(moving, radius = 2.dp.toPx(), center = Offset(rightStart, midY))
    }
}
