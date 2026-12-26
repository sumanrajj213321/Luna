package com.example.tagsspace.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.tagsspace.model.BondTag
import com.example.tagsspace.theme.BondThemes

@Composable
fun TagsGrid(
    tags: List<BondTag>,
    modifier: Modifier = Modifier,
    onTagClick: (BondTag) -> Unit
) {
    // 3 columns layout using Column and Rows
    val chunkedTags = tags.chunked(3)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        chunkedTags.forEach { rowTags ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowTags.forEach { tag ->
                    Box(modifier = Modifier.weight(1f)) {
                        TagCard(tag = tag, onClick = { onTagClick(tag) })
                    }
                }
                // Fill empty slots if row has fewer than 3 items
                val remaining = 3 - rowTags.size
                if (remaining > 0) {
                    repeat(remaining) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
fun TagCard(
    tag: BondTag,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val currentLevel = BondThemes.calculateLevelFromPoints(tag.intimacyPoints).coerceAtLeast(tag.level)
    val gradient = BondThemes.getCardGradient(tag.bondType, currentLevel)
    val showerTransition = rememberInfiniteTransition(label = "crystal_shower")
    val showerProgress by showerTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000),
            repeatMode = RepeatMode.Restart
        ),
        label = "slow_falling_gems"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(148.dp)
            .shadow(4.dp, RoundedCornerShape(16.dp), spotColor = BondThemes.getPrimaryColor(tag.bondType, currentLevel))
            .clip(RoundedCornerShape(16.dp))
            .background(gradient)
            .border(1.5.dp, BondThemes.getPrimaryColor(tag.bondType, currentLevel).copy(alpha = 0.82f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(5.dp),
        contentAlignment = Alignment.Center
    ) {
        // Soft translucent crystal facets, matching the pale gemstone cards in the reference.
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val facets = listOf(
                listOf(0f to 0f, 0.52f to 0f, 0.22f to 0.42f),
                listOf(0.52f to 0f, 1f to 0f, 0.78f to 0.38f),
                listOf(0f to 0f, 0.22f to 0.42f, 0f to 0.72f),
                listOf(1f to 0f, 0.78f to 0.38f, 1f to 0.72f),
                listOf(0.22f to 0.42f, 0.78f to 0.38f, 0.5f to 0.78f),
                listOf(0f to 0.72f, 0.5f to 0.78f, 0f to 1f),
                listOf(0.5f to 0.78f, 1f to 0.72f, 1f to 1f),
                listOf(0f to 1f, 0.5f to 0.78f, 1f to 1f)
            )
            facets.forEachIndexed { index, points ->
                val facet = Path().apply {
                    moveTo(points[0].first * w, points[0].second * h)
                    lineTo(points[1].first * w, points[1].second * h)
                    lineTo(points[2].first * w, points[2].second * h)
                    close()
                }
                drawPath(facet, Color.White.copy(alpha = if (index % 2 == 0) 0.19f else 0.09f))
            }
            drawLine(Color.White.copy(alpha = 0.30f), androidx.compose.ui.geometry.Offset(w * 0.22f, h * 0.42f), androidx.compose.ui.geometry.Offset(w * 0.78f, h * 0.38f), strokeWidth = 1.dp.toPx())
            drawLine(Color.White.copy(alpha = 0.26f), androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.78f), androidx.compose.ui.geometry.Offset(w * 0.52f, 0f), strokeWidth = 1.dp.toPx())
        }

        // Slow, delicate celestial shower: flowers, gems, planets, moons and tiny stars.
        // Kept low-contrast so the card artwork and names remain easy to read.
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val particles = listOf(
                Triple(0.10f, 0.04f, 0), Triple(0.30f, 0.30f, 1),
                Triple(0.53f, 0.12f, 2), Triple(0.76f, 0.48f, 3),
                Triple(0.91f, 0.18f, 4), Triple(0.18f, 0.66f, 2),
                Triple(0.63f, 0.78f, 1), Triple(0.43f, 0.56f, 0),
                Triple(0.84f, 0.88f, 3), Triple(0.06f, 0.90f, 4)
            )
            particles.forEachIndexed { index, particle ->
                val x = particle.first * w
                val travel = (showerProgress + particle.second) % 1f
                val y = travel * h
                val alpha = (0.24f + 0.12f * kotlin.math.sin((showerProgress * 6.283f + index).toDouble()).toFloat()).coerceIn(0.10f, 0.38f)
                val tint = when (index % 3) {
                    0 -> Color(0xFFFFF4C7)
                    1 -> Color(0xFFFFFFFF)
                    else -> Color(0xFFE8DFFF)
                }
                val radius = 2.0.dp.toPx()
                when (particle.third) {
                    0 -> {
                        // Tiny four-petal flower.
                        for (petal in 0..3) {
                            val angle = petal * 1.5708f
                            drawCircle(tint.copy(alpha = alpha), radius,
                                androidx.compose.ui.geometry.Offset(x + kotlin.math.cos(angle) * radius, y + kotlin.math.sin(angle) * radius))
                        }
                        drawCircle(Color(0xFFFFD98A).copy(alpha = alpha), radius * 0.42f, androidx.compose.ui.geometry.Offset(x, y))
                    }
                    1, 3 -> {
                        // Faceted floating gem / crystal.
                        val gem = Path().apply {
                            moveTo(x, y - radius * 1.8f)
                            lineTo(x + radius * 1.25f, y)
                            lineTo(x, y + radius * 1.8f)
                            lineTo(x - radius * 1.25f, y)
                            close()
                        }
                        drawPath(gem, tint.copy(alpha = alpha))
                        drawLine(Color.White.copy(alpha = alpha * 0.8f), androidx.compose.ui.geometry.Offset(x, y - radius), androidx.compose.ui.geometry.Offset(x, y + radius), strokeWidth = 0.6.dp.toPx())
                    }
                    2 -> {
                        // Small star glint.
                        drawLine(tint.copy(alpha = alpha), androidx.compose.ui.geometry.Offset(x - radius * 1.5f, y), androidx.compose.ui.geometry.Offset(x + radius * 1.5f, y), strokeWidth = 0.8.dp.toPx())
                        drawLine(tint.copy(alpha = alpha), androidx.compose.ui.geometry.Offset(x, y - radius * 1.5f), androidx.compose.ui.geometry.Offset(x, y + radius * 1.5f), strokeWidth = 0.8.dp.toPx())
                        drawCircle(tint.copy(alpha = alpha), radius * 0.45f, androidx.compose.ui.geometry.Offset(x, y))
                    }
                    else -> {
                        // Tiny moon / orbiting planet motif.
                        drawCircle(tint.copy(alpha = alpha), radius * 1.15f, androidx.compose.ui.geometry.Offset(x, y))
                        drawCircle(Color(0xFFB9A8E8).copy(alpha = alpha), radius * 0.95f, androidx.compose.ui.geometry.Offset(x + radius * 0.7f, y - radius * 0.35f))
                        drawOval(Color.White.copy(alpha = alpha * 0.75f),
                            topLeft = androidx.compose.ui.geometry.Offset(x - radius * 1.8f, y - radius * 0.45f),
                            size = androidx.compose.ui.geometry.Size(radius * 3.6f, radius * 0.9f),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 0.65.dp.toPx()))
                    }
                }
            }
        }

        // Bright inset glass panel and delicate crystal highlights.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(13.dp))
                .background(Color.White.copy(alpha = 0.12f))
                .border(1.dp, Color.White.copy(alpha = 0.58f), RoundedCornerShape(13.dp))
                .padding(horizontal = 5.dp, vertical = 4.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Centered level badge with bold italic sans-serif typography.
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp))
                        .background(BondThemes.getPrimaryColor(tag.bondType, currentLevel).copy(alpha = 0.70f))
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        BondEmblemIcon(type = tag.bondType, size = 13.dp)
                        Text(
                            text = "LV$currentLevel",
                            color = Color(0xFF334155),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontStyle = FontStyle.Italic,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                BondEmblemIcon(type = tag.bondType, size = 48.dp)

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .shadow(2.dp, CircleShape)
                            .border(2.dp, Color.White, CircleShape)
                            .clip(CircleShape)
                            .background(Color.White)
                    ) {
                        AsyncImage(
                            model = tag.avatarUrl,
                            contentDescription = tag.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = tag.name,
                        color = Color(0xFF334155),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp)
                    )
                }
            }
        }
    }
}
