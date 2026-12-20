package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.sp
import com.example.data.model.CharmProgression
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Ornate metallic charm insignias shared by the Charm gallery and profile.
 * Each of the 21 ranks has its own jewel hue, cut, ring trim and ornament count.
 */
@Composable
fun CharmEmblem(
    level: Int = 1,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    showLevel: Boolean = false,
    showRankLabel: Boolean = false
) {
    val rank = level.coerceIn(1, 21)
    val palettes = listOf(
        listOf(Color(0xFFF7F4FF), Color(0xFF8793B7), Color(0xFF27314E)),
        listOf(Color(0xFFD9F8FF), Color(0xFF47B8FF), Color(0xFF164A9B)),
        listOf(Color(0xFFFFF0C4), Color(0xFFFFA52D), Color(0xFF8C3B13)),
        listOf(Color(0xFFF2D5FF), Color(0xFFB15BFF), Color(0xFF4D1C83)),
        listOf(Color(0xFFFFD3ED), Color(0xFFFF4DAB), Color(0xFF85164F)),
        listOf(Color(0xFFFFE9A8), Color(0xFFFFC13B), Color(0xFF8A4A12)),
        listOf(Color(0xFFEFD4FF), Color(0xFFA34DFF), Color(0xFF4A1678)),
        listOf(Color(0xFFC6F4FF), Color(0xFF26A9F4), Color(0xFF124B91)),
        listOf(Color(0xFFF0F7FF), Color(0xFF82B8FF), Color(0xFF244D91)),
        listOf(Color(0xFFEBD4FF), Color(0xFF9C55F3), Color(0xFF49177A)),
        listOf(Color(0xFFFFE7B2), Color(0xFFFFA52B), Color(0xFF8B4211)),
        listOf(Color(0xFFFFD0EF), Color(0xFFEB4FB5), Color(0xFF7A1D58)),
        listOf(Color(0xFFC9F5FF), Color(0xFF36B8E9), Color(0xFF14517E)),
        listOf(Color(0xFFF2D5FF), Color(0xFFB14DFF), Color(0xFF53147B)),
        listOf(Color(0xFFFFE9B5), Color(0xFFFFB52E), Color(0xFF87500F)),
        listOf(Color(0xFFFFC9D8), Color(0xFFF04470), Color(0xFF801D3C)),
        listOf(Color(0xFFEED0FF), Color(0xFFA64DEB), Color(0xFF4D1B75)),
        listOf(Color(0xFFFFD8B2), Color(0xFFE86A3D), Color(0xFF762B26)),
        listOf(Color(0xFFD5E9FF), Color(0xFF6598E8), Color(0xFF263F7B)),
        listOf(Color(0xFFFFDDAA), Color(0xFFFF982E), Color(0xFF7D3A20)),
        listOf(Color(0xFFF4D1FF), Color(0xFFB44EFF), Color(0xFF4A176D))
    )[rank - 1]

    val tier = when (rank) {
        in 1..7 -> 0
        in 8..14 -> 1
        in 15..19 -> 2
        else -> 3
    }
    val points = when (rank) {
        1, 8, 15 -> 5
        2, 9, 16 -> 6
        3, 10, 17 -> 7
        4, 11, 18 -> 8
        5, 12, 19 -> 9
        6, 13, 20 -> 10
        else -> 12
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Canvas(Modifier.size(size * 1.38f)) {
            val w = this.size.width
            val h = this.size.height
            val c = Offset(w / 2f, h / 2f)
            val unit = w
            val dark = palettes[2]
            val mid = palettes[1]
            val light = palettes[0]
            val glow = mid.copy(alpha = .32f)

            drawCircle(Brush.radialGradient(listOf(glow, Color.Transparent), c, unit * .53f), unit * .53f, c)

            // Layered gold/silver setting with a dark enamel inner bezel.
            drawCircle(Brush.sweepGradient(listOf(light, dark, mid, Color.White, light)), unit * .455f, c, style = Stroke(unit * .045f))
            drawCircle(dark.copy(alpha = .96f), unit * .405f, c)
            drawCircle(Brush.sweepGradient(listOf(Color.White, mid, dark, light, Color.White)), unit * .382f, c, style = Stroke(unit * .025f))
            drawCircle(light.copy(alpha = .8f), unit * .345f, c, style = Stroke(unit * .009f))

            // Rank-specific filigree: alternating engraved rays and tiny jewel studs.
            for (i in 0 until points) {
                val a = -PI / 2.0 + 2.0 * PI * i / points
                val inner = unit * .36f
                val outer = unit * if (rank >= 20) .49f else .455f
                val p1 = Offset(c.x + cos(a).toFloat() * inner, c.y + sin(a).toFloat() * inner)
                val p2 = Offset(c.x + cos(a).toFloat() * outer, c.y + sin(a).toFloat() * outer)
                drawLine(Brush.linearGradient(listOf(light, mid, dark)), p1, p2, unit * .014f)
                drawCircle(light, unit * .024f, p2)
                drawCircle(Color.White.copy(alpha = .9f), unit * .009f, p2)
            }

            // Feathered wings and layered quills for higher star, diamond and royal ranks.
            if (rank in 4..7 || rank in 9..14 || rank >= 16) {
                val span = if (rank >= 20) .49f else .43f
                for (side in listOf(-1f, 1f)) {
                    val wing = Path().apply {
                        moveTo(c.x + side * unit * .12f, c.y + unit * .06f)
                        cubicTo(c.x + side * unit * .22f, c.y - unit * .22f, c.x + side * unit * .34f, c.y - unit * .39f, c.x + side * unit * span, c.y - unit * .25f)
                        cubicTo(c.x + side * unit * .38f, c.y - unit * .19f, c.x + side * unit * .28f, c.y + unit * .02f, c.x + side * unit * .12f, c.y + unit * .15f)
                        close()
                    }
                    drawPath(wing, Brush.linearGradient(listOf(Color.White, light, mid, dark)))
                    drawPath(wing, Color.White.copy(alpha = .78f), style = Stroke(unit * .012f))
                    for (feather in 0..3) {
                        val y = c.y - unit * (.20f - feather * .055f)
                        drawLine(Color.White.copy(alpha = .86f), Offset(c.x + side * unit * (.18f + feather * .035f), y), Offset(c.x + side * unit * (.40f - feather * .025f), y + unit * .065f), unit * .012f)
                    }
                }
            }

            when (tier) {
                0 -> {
                    // Seven individually cut star jewels, with a bright central facet.
                    val star = Path()
                    val arms = 5 + (rank % 3)
                    for (i in 0 until arms * 2) {
                        val a = -PI / 2.0 + i * PI / arms
                        val r = unit * if (i % 2 == 0) (.315f + (rank % 3) * .012f) else .145f
                        val p = Offset(c.x + cos(a).toFloat() * r, c.y + sin(a).toFloat() * r)
                        if (i == 0) star.moveTo(p.x, p.y) else star.lineTo(p.x, p.y)
                    }
                    star.close()
                    drawPath(star, Brush.linearGradient(listOf(Color.White, light, mid, dark)))
                    drawPath(star, Color.White.copy(alpha = .95f), style = Stroke(unit * .018f))
                    val facet = Path().apply {
                        moveTo(c.x, c.y - unit * .30f)
                        lineTo(c.x + unit * .13f, c.y)
                        lineTo(c.x, c.y + unit * .29f)
                        lineTo(c.x - unit * .13f, c.y)
                        close()
                    }
                    drawPath(facet, Brush.linearGradient(listOf(Color.White.copy(alpha = .9f), mid.copy(alpha = .7f), dark.copy(alpha = .8f))))
                    drawLine(Color.White, Offset(c.x - unit * .25f, c.y), Offset(c.x + unit * .25f, c.y), unit * .012f)
                }
                1 -> {
                    // Faceted diamond shield with bevel, crown-like shoulders and cut gemstone.
                    val shield = Path().apply {
                        moveTo(c.x, c.y - unit * .36f)
                        lineTo(c.x + unit * .29f, c.y - unit * .19f)
                        lineTo(c.x + unit * .25f, c.y + unit * .16f)
                        lineTo(c.x, c.y + unit * .36f)
                        lineTo(c.x - unit * .25f, c.y + unit * .16f)
                        lineTo(c.x - unit * .29f, c.y - unit * .19f)
                        close()
                    }
                    drawPath(shield, Brush.linearGradient(listOf(Color.White, light, mid, dark)))
                    drawPath(shield, Color.White.copy(alpha = .94f), style = Stroke(unit * .026f))
                    val gem = Path().apply {
                        moveTo(c.x - unit * .22f, c.y - unit * .10f)
                        lineTo(c.x - unit * .11f, c.y - unit * .22f)
                        lineTo(c.x + unit * .11f, c.y - unit * .22f)
                        lineTo(c.x + unit * .22f, c.y - unit * .10f)
                        lineTo(c.x, c.y + unit * .25f)
                        close()
                    }
                    drawPath(gem, Brush.linearGradient(listOf(Color.White, light, mid)))
                    drawPath(gem, Color.White.copy(alpha = .85f), style = Stroke(unit * .012f))
                    drawLine(Color.White, Offset(c.x, c.y - unit * .20f), Offset(c.x, c.y + unit * .23f), unit * .014f)
                }
                else -> {
                    // Crown with individual points, jewel tips, double band and engraved arches.
                    val crown = Path().apply {
                        moveTo(c.x - unit * .34f, c.y - unit * .16f)
                        lineTo(c.x - unit * .27f, c.y + unit * .16f)
                        lineTo(c.x + unit * .27f, c.y + unit * .16f)
                        lineTo(c.x + unit * .34f, c.y - unit * .16f)
                        lineTo(c.x + unit * .14f, c.y - unit * .015f)
                        lineTo(c.x, c.y - unit * .34f)
                        lineTo(c.x - unit * .14f, c.y - unit * .015f)
                        close()
                    }
                    drawPath(crown, Brush.linearGradient(listOf(Color.White, light, mid, dark)))
                    drawPath(crown, Color.White.copy(alpha = .95f), style = Stroke(unit * .022f))
                    drawLine(Color.White.copy(alpha = .85f), Offset(c.x - unit * .23f, c.y + unit * .04f), Offset(c.x + unit * .23f, c.y + unit * .04f), unit * .012f)
                    drawRoundRect(Brush.horizontalGradient(listOf(light, mid, dark)), Offset(c.x - unit * .30f, c.y + unit * .13f), Size(unit * .60f, unit * .11f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(unit * .035f))
                    drawRoundRect(Color.White.copy(alpha = .9f), Offset(c.x - unit * .30f, c.y + unit * .13f), Size(unit * .60f, unit * .11f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(unit * .035f), style = Stroke(unit * .012f))
                    val jewelCount = if (rank >= 20) 5 else if (rank >= 17) 4 else 3
                    for (i in 0 until jewelCount) {
                        val x = c.x - unit * .22f + i * (unit * .44f / (jewelCount - 1).coerceAtLeast(1))
                        drawCircle(Color.White, unit * .025f, Offset(x, c.y + unit * .185f))
                        drawCircle(mid, unit * .014f, Offset(x, c.y + unit * .185f))
                    }
                    if (rank >= 20) {
                        drawCircle(Brush.radialGradient(listOf(Color.White, light, mid)), unit * .07f, Offset(c.x, c.y - unit * .39f))
                        drawLine(light, Offset(c.x, c.y - unit * .34f), Offset(c.x, c.y - unit * .48f), unit * .035f)
                    }
                }
            }

            // Raised center jewel, fine engraving, and star glints.
            drawCircle(Brush.radialGradient(listOf(Color.White, light, mid, dark)), unit * .045f, Offset(c.x, c.y + unit * .01f))
            drawCircle(Color.White.copy(alpha = .9f), unit * .018f, Offset(c.x, c.y + unit * .01f))
            for ((x, y, r) in listOf(Triple(.82f, .18f, .035f), Triple(.18f, .25f, .022f), Triple(.78f, .78f, .020f))) {
                val p = Offset(w * x, h * y)
                drawLine(Color.White.copy(alpha = .95f), Offset(p.x - unit * r, p.y), Offset(p.x + unit * r, p.y), unit * .009f)
                drawLine(Color.White.copy(alpha = .95f), Offset(p.x, p.y - unit * r), Offset(p.x, p.y + unit * r), unit * .009f)
            }
        }


        // Uploaded artwork replaces the generated badge for Charm Levels 1–12.
        if (rank <= 12) {
            val context = LocalContext.current
            val artworkId = remember(rank) {
                val primaryName = if (rank == 12) "chrm12" else "charm$rank"
                val primaryId = context.resources.getIdentifier(primaryName, "drawable", context.packageName)
                if (primaryId != 0 || rank != 12) primaryId
                else context.resources.getIdentifier("charm_level_12", "drawable", context.packageName)
            }
            if (artworkId != 0) {
                Image(
                    painter = painterResource(artworkId),
                    contentDescription = "Charm Level $rank badge",
                    modifier = Modifier.size(size * 1.38f),
                    contentScale = ContentScale.Fit
                )
            }
        }

        if (showLevel) {
            Text("Lv.$rank", color = Color(0xFFFFE6B0), fontSize = (size.value * .28f).sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        }
        if (showRankLabel) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xFF21152F),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFB98B66))
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    Text("Lv.$rank", color = Color(0xFFFFF4E4), fontSize = (size.value * .25f).sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                    Text(CharmProgression.nameForLevel(rank.toLong()), color = Color(0xFFFFDDA8), fontSize = (size.value * .23f).sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
        }
    }
}
