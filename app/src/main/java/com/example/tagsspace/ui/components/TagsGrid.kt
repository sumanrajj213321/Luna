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

        // One cohesive slow crystal-gem shower with occasional soft glints.
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val phase = showerProgress
            val gems = listOf(
                0.12f to 0.03f,
                0.38f to 0.28f,
                0.68f to 0.12f,
                0.88f to 0.55f,
                0.24f to 0.72f
            )
            gems.forEachIndexed { index, point ->
                val x = point.first * w + kotlin.math.sin((phase * 6.283f + index).toDouble()).toFloat() * 3.dp.toPx()
                val y = ((phase + point.second) % 1f) * h
                val r = 2.8.dp.toPx()
                val alpha = (0.16f + 0.12f * kotlin.math.sin((phase * 6.283f + index * 1.4f).toDouble()).toFloat()).coerceIn(0.07f, 0.30f)
                val gem = Path().apply {
                    moveTo(x, y - r * 1.8f)
                    lineTo(x + r * 1.15f, y - r * 0.25f)
                    lineTo(x + r * 0.65f, y + r * 1.25f)
                    lineTo(x - r * 0.65f, y + r * 1.25f)
                    lineTo(x - r * 1.15f, y - r * 0.25f)
                    close()
                }
                drawPath(gem, Color.White.copy(alpha = alpha))
                drawLine(
                    Color(0xFFEAFBFF).copy(alpha = alpha * 0.9f),
                    androidx.compose.ui.geometry.Offset(x, y - r),
                    androidx.compose.ui.geometry.Offset(x, y + r),
                    strokeWidth = 0.7.dp.toPx()
                )
                // A tiny glint appears briefly as the gem drifts down.
                if ((phase + point.second) % 0.42f < 0.045f) {
                    drawLine(Color.White.copy(alpha = alpha), androidx.compose.ui.geometry.Offset(x - r * 1.8f, y), androidx.compose.ui.geometry.Offset(x + r * 1.8f, y), strokeWidth = 0.7.dp.toPx())
                    drawLine(Color.White.copy(alpha = alpha), androidx.compose.ui.geometry.Offset(x, y - r * 1.8f), androidx.compose.ui.geometry.Offset(x, y + r * 1.8f), strokeWidth = 0.7.dp.toPx())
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
