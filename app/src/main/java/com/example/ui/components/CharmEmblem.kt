package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CharmProgression
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Distinct 21-step royal charm insignias.
 * Levels 1-7: jeweled stars; 8-14: diamond shields; 15-19: royal crowns;
 * 20-21: divine winged crowns. Every level receives its own palette and trim.
 */
@Composable
fun CharmEmblem(
    level: Int = 1,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    showLevel: Boolean = false,
    showRankLabel: Boolean = false
) {
    val safeLevel = level.coerceIn(1, 21)
    val palettes = listOf(
        listOf(Color(0xFFF5F7FF), Color(0xFF7886B8), Color(0xFF282E50)),
        listOf(Color(0xFFB9F2FF), Color(0xFF348DFF), Color(0xFF102D75)),
        listOf(Color(0xFFFFE4A0), Color(0xFFFF9A25), Color(0xFF71310E)),
        listOf(Color(0xFFE7C2FF), Color(0xFF9A42FF), Color(0xFF39105F)),
        listOf(Color(0xFFFFC4E8), Color(0xFFFF3D9B), Color(0xFF741044)),
        listOf(Color(0xFFFFE9A6), Color(0xFFFFB21D), Color(0xFF77400A)),
        listOf(Color(0xFFE8B8FF), Color(0xFF9A42F5), Color(0xFF35105E)),
        listOf(Color(0xFFB7F4FF), Color(0xFF249CFF), Color(0xFF102D72)),
        listOf(Color(0xFFE4F5FF), Color(0xFF5C9FEF), Color(0xFF1D3B73)),
        listOf(Color(0xFFE5C2FF), Color(0xFF9A53FF), Color(0xFF42116C)),
        listOf(Color(0xFFFFE3A5), Color(0xFFFFA22A), Color(0xFF73310E)),
        listOf(Color(0xFFFFC3EF), Color(0xFFE63AAE), Color(0xFF68134F)),
        listOf(Color(0xFFB5F3FF), Color(0xFF20A7E8), Color(0xFF123E75)),
        listOf(Color(0xFFFFD0FF), Color(0xFFAA4EFF), Color(0xFF43106E)),
        listOf(Color(0xFFFFE7A2), Color(0xFFFFB62E), Color(0xFF70400D)),
        listOf(Color(0xFFFFC2D3), Color(0xFFE83B64), Color(0xFF6F1634)),
        listOf(Color(0xFFE9C2FF), Color(0xFF9A43E8), Color(0xFF45105E)),
        listOf(Color(0xFFFFD59C), Color(0xFFE45A35), Color(0xFF6B1C22)),
        listOf(Color(0xFFC9E5FF), Color(0xFF588DEB), Color(0xFF1C2F68)),
        listOf(Color(0xFFFFD5A0), Color(0xFFFF8D28), Color(0xFF54204E)),
        listOf(Color(0xFFF5C7FF), Color(0xFF9C43FF), Color(0xFF311052))
    )[safeLevel - 1]

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Canvas(Modifier.size(size * 1.28f)) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f
            val glow = palettes[1].copy(alpha = .24f)
            drawCircle(Brush.radialGradient(listOf(glow, Color.Transparent), center = Offset(cx, cy), radius = w * .62f), w * .62f, Offset(cx, cy))

            // Metallic outer halo and fine inner ring.
            drawCircle(Brush.sweepGradient(listOf(palettes[0], Color.White, palettes[1], palettes[2], palettes[0])), w * .43f, Offset(cx, cy), style = Stroke(w * .035f))
            drawCircle(Color.White.copy(alpha = .78f), w * .37f, Offset(cx, cy), style = Stroke(w * .012f))

            val tier = when (safeLevel) {
                in 1..7 -> 0
                in 8..14 -> 1
                in 15..19 -> 2
                else -> 3
            }

            // Feathered side wings become wider at the upper ranks.
            if (safeLevel in 4..7 || safeLevel in 9..14 || safeLevel >= 16) {
                val wingSpan = if (safeLevel >= 20) .43f else .34f
                for (side in listOf(-1f, 1f)) {
                    val wing = Path().apply {
                        moveTo(cx + side * w * .17f, cy + w * .04f)
                        cubicTo(cx + side * w * .30f, cy - w * .24f, cx + side * w * wingSpan, cy - w * .28f, cx + side * w * .43f, cy - w * .08f)
                        cubicTo(cx + side * w * .31f, cy - w * .10f, cx + side * w * .27f, cy + w * .02f, cx + side * w * .17f, cy + w * .12f)
                        close()
                    }
                    drawPath(wing, Brush.linearGradient(listOf(Color.White, palettes[0], palettes[1], palettes[2])))
                    for (i in 0..2) {
                        val yy = cy - w * (.12f - i * .065f)
                        drawLine(Color.White.copy(alpha = .8f), Offset(cx + side * w * (.22f + i * .025f), yy), Offset(cx + side * w * (.38f - i * .025f), yy + w * .055f), w * .012f)
                    }
                }
            }

            when (tier) {
                0 -> {
                    // Seven individually rotated star crests with level-specific rays.
                    val points = 5 + (safeLevel % 3)
                    val star = Path()
                    for (i in 0 until points * 2) {
                        val radius = if (i % 2 == 0) w * (.34f - (safeLevel % 3) * .012f) else w * .16f
                        val a = -PI / 2.0 + i * PI / points
                        val p = Offset(cx + cos(a).toFloat() * radius, cy + sin(a).toFloat() * radius)
                        if (i == 0) star.moveTo(p.x, p.y) else star.lineTo(p.x, p.y)
                    }
                    star.close()
                    drawPath(star, Brush.linearGradient(listOf(Color.White, palettes[0], palettes[1], palettes[2])))
                    drawPath(star, Color.White.copy(alpha = .9f), style = Stroke(w * .018f))
                    drawLine(Color.White.copy(alpha = .8f), Offset(cx, cy - w * .27f), Offset(cx, cy + w * .27f), w * .012f)
                    drawLine(Color.White.copy(alpha = .65f), Offset(cx - w * .25f, cy), Offset(cx + w * .25f, cy), w * .012f)
                }
                1 -> {
                    // Faceted diamond inside a shield; cut facets vary per level.
                    val shield = Path().apply {
                        moveTo(cx, cy - w * .39f); lineTo(cx + w * .32f, cy - w * .20f)
                        lineTo(cx + w * .28f, cy + w * .20f); lineTo(cx, cy + w * .39f)
                        lineTo(cx - w * .28f, cy + w * .20f); lineTo(cx - w * .32f, cy - w * .20f); close()
                    }
                    drawPath(shield, Brush.linearGradient(listOf(Color.White, palettes[0], palettes[1], palettes[2])))
                    drawPath(shield, Color.White.copy(alpha = .9f), style = Stroke(w * .025f))
                    val gem = Path().apply {
                        moveTo(cx - w * .22f, cy - w * .10f); lineTo(cx - w * .10f, cy - w * .22f)
                        lineTo(cx + w * .12f, cy - w * .22f); lineTo(cx + w * .23f, cy - w * .08f)
                        lineTo(cx, cy + w * .25f); close()
                    }
                    drawPath(gem, Brush.linearGradient(listOf(Color.White, palettes[0], palettes[1])))
                    drawLine(Color.White, Offset(cx, cy - w * .2f), Offset(cx, cy + w * .23f), w * .014f)
                }
                else -> {
                    // Crown silhouette with different number of jewels and a raised divine crest.
                    val crown = Path().apply {
                        moveTo(cx - w * .34f, cy - w * .15f)
                        lineTo(cx - w * .27f, cy + w * .17f)
                        lineTo(cx + w * .27f, cy + w * .17f)
                        lineTo(cx + w * .34f, cy - w * .15f)
                        lineTo(cx + w * .14f, cy - w * .02f)
                        lineTo(cx, cy - w * .34f)
                        lineTo(cx - w * .14f, cy - w * .02f)
                        close()
                    }
                    drawPath(crown, Brush.linearGradient(listOf(Color.White, palettes[0], palettes[1], palettes[2])))
                    drawPath(crown, Color.White.copy(alpha = .9f), style = Stroke(w * .018f))
                    drawRoundRect(palettes[2], Offset(cx - w * .29f, cy + w * .15f), androidx.compose.ui.geometry.Size(w * .58f, w * .10f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * .025f))
                    val jewels = if (safeLevel >= 20) 5 else if (safeLevel >= 17) 4 else 3
                    for (i in 0 until jewels) {
                        val x = cx - w * .22f + i * (w * .44f / (jewels - 1).coerceAtLeast(1))
                        drawCircle(Color.White, w * .025f, Offset(x, cy + w * .19f))
                    }
                    if (safeLevel >= 20) {
                        drawCircle(Color.White.copy(alpha = .95f), w * .055f, Offset(cx, cy - w * .39f))
                        drawLine(palettes[0], Offset(cx, cy - w * .34f), Offset(cx, cy - w * .47f), w * .035f)
                    }
                }
            }

            // Gem studs and bright glints make each numbered rank read as a separate crest.
            val studCount = 2 + (safeLevel % 5)
            for (i in 0 until studCount) {
                val angle = -PI / 2.0 + (2.0 * PI * i / studCount)
                val radius = w * if (safeLevel >= 20) .47f else .40f
                val p = Offset(cx + cos(angle).toFloat() * radius, cy + sin(angle).toFloat() * radius)
                drawCircle(palettes[0], w * .025f, p)
                drawCircle(Color.White, w * .010f, p)
            }
            drawLine(Color.White, Offset(w * .82f, h * .17f), Offset(w * .92f, h * .17f), w * .012f)
            drawLine(Color.White, Offset(w * .87f, h * .12f), Offset(w * .87f, h * .22f), w * .012f)
        }

        if (showLevel) {
            Text("Lv.$safeLevel", color = Color(0xFFFFE6B0), fontSize = (size.value * .28f).sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        }
        if (showRankLabel) {
            Text("Lv.$safeLevel", color = Color(0xFF51405F), fontSize = (size.value * .25f).sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            Text(CharmProgression.nameForLevel(safeLevel.toLong()), color = Color(0xFF8B5A9E), fontSize = (size.value * .23f).sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}
