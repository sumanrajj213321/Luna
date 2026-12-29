package com.example.tagsspace.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import com.example.tagsspace.model.BondUser
import com.example.tagsspace.model.ExclusiveBond
import com.example.tagsspace.theme.BondThemes
import com.example.ui.components.VibeAvatar

@Composable
fun TagsGrid(
    tags: List<BondTag>,
    modifier: Modifier = Modifier,
    onTagClick: (BondTag) -> Unit,
    owner: BondUser? = null,
    animateCoupleRing: Boolean = false
) {
    if (owner != null) {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            tags.forEach { tag ->
                ExclusiveRelationshipCard(
                    bond = ExclusiveBond(
                        id = tag.id,
                        partnerA = owner,
                        partnerB = BondUser(tag.userId, tag.name, tag.avatarUrl),
                        bannerImageUrl = "",
                        daysTogether = tag.daysTogether,
                        level = tag.level,
                        bondType = tag.bondType,
                        intimacyPoints = tag.intimacyPoints,
                        title = tag.bondType.label,
                        ringId = tag.ringId
                    ),
                    onClick = { onTagClick(tag) }
                )
            }
        }
        return
    }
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
                        TagCard(tag = tag, onClick = { onTagClick(tag) }, animateCoupleRing = animateCoupleRing)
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
    onClick: () -> Unit,
    animateCoupleRing: Boolean = false
) {
    val currentLevel = tag.level.coerceAtLeast(1)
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
    val ringSparklePhase by showerTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1700),
            repeatMode = RepeatMode.Restart
        ),
        label = "couple_ring_sparkle_phase"
    )
    val ringSparklePulse by showerTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650),
            repeatMode = RepeatMode.Reverse
        ),
        label = "couple_ring_sparkle_pulse"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(164.dp)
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

        // One gentle shower of tiny illustrated flowers, drawn as petals (not emoji).
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val flowers = listOf(
                0.12f to 0.04f,
                0.38f to 0.27f,
                0.72f to 0.12f,
                0.88f to 0.53f,
                0.24f to 0.76f
            )
            flowers.forEachIndexed { index, point ->
                val drift = kotlin.math.sin((showerProgress * 6.283f + index * 1.2f).toDouble()).toFloat() * 3.dp.toPx()
                val cx = point.first * w + drift
                val cy = ((showerProgress + point.second) % 1f) * h
                val radius = 2.5.dp.toPx()
                val alpha = (0.22f + 0.12f * kotlin.math.sin((showerProgress * 6.283f + index).toDouble()).toFloat()).coerceIn(0.10f, 0.34f)
                val petalColor = when (index % 3) {
                    0 -> Color(0xFFFFD8E8)
                    1 -> Color(0xFFFFE9B8)
                    else -> Color(0xFFE4D9FF)
                }.copy(alpha = alpha)
                // Five softly rounded petals and a luminous center make a small flower illustration.
                for (petal in 0 until 5) {
                    val angle = (petal * 1.256637f) - 1.5708f
                    val px = cx + kotlin.math.cos(angle) * radius * 1.15f
                    val py = cy + kotlin.math.sin(angle) * radius * 1.15f
                    drawCircle(
                        color = petalColor,
                        radius = radius * 0.72f,
                        center = androidx.compose.ui.geometry.Offset(px, py)
                    )
                }
                drawCircle(
                    color = Color(0xFFFFF5CF).copy(alpha = alpha * 1.15f),
                    radius = radius * 0.42f,
                    center = androidx.compose.ui.geometry.Offset(cx, cy)
                )
                // A restrained glint occasionally catches the flower center.
                if ((showerProgress + point.second) % 0.48f < 0.035f) {
                    drawLine(
                        Color.White.copy(alpha = alpha),
                        androidx.compose.ui.geometry.Offset(cx - radius * 1.7f, cy),
                        androidx.compose.ui.geometry.Offset(cx + radius * 1.7f, cy),
                        strokeWidth = 0.65.dp.toPx()
                    )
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

                if (tag.bondType == com.example.tagsspace.model.BondType.CP) {
                    // Keep the ring artwork completely still. Three small starbursts
                    // gently appear just outside it, then fade away like the earlier version.
                    Box(
                        modifier = Modifier.size(76.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val normalizedRingId = tag.ringId?.trim()?.lowercase().orEmpty()
                        val isNewCoupleRing = normalizedRingId.isNotBlank() && normalizedRingId !in setOf(
                            "butterfly_love",
                            "butterfly_love_ring"
                        )
                        AsyncImage(
                            model = if (isNewCoupleRing) com.example.R.drawable.new_cp_ring
                                else com.example.R.drawable.butterfly_love_ring,
                            contentDescription = "Equipped Couple ring",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(54.dp)
                        )
                        if (animateCoupleRing) Canvas(modifier = Modifier.fillMaxSize()) {
                            val sparkleAngles = listOf(-145.0, -35.0, 90.0)
                            sparkleAngles.forEachIndexed { index, degrees ->
                                val progress = (ringSparklePhase + index / 3f) % 1f
                                val fade = (kotlin.math.sin(progress * Math.PI).toFloat() * ringSparklePulse)
                                    .coerceIn(0f, 1f)
                                val angle = Math.toRadians(degrees)
                                val distance = 22.dp.toPx() + 8.dp.toPx() * progress
                                val center = androidx.compose.ui.geometry.Offset(
                                    size.width / 2f + kotlin.math.cos(angle).toFloat() * distance,
                                    size.height / 2f + kotlin.math.sin(angle).toFloat() * distance
                                )
                                val radius = (1.5f + fade * 1.1f).dp.toPx()
                                val sparkleColor = Color(0xFFFFE58A).copy(alpha = fade * 0.9f)
                                drawCircle(sparkleColor, radius * 0.32f, center)
                                drawLine(
                                    sparkleColor,
                                    androidx.compose.ui.geometry.Offset(center.x - radius * 1.7f, center.y),
                                    androidx.compose.ui.geometry.Offset(center.x + radius * 1.7f, center.y),
                                    strokeWidth = 0.8.dp.toPx()
                                )
                                drawLine(
                                    sparkleColor,
                                    androidx.compose.ui.geometry.Offset(center.x, center.y - radius * 1.7f),
                                    androidx.compose.ui.geometry.Offset(center.x, center.y + radius * 1.7f),
                                    strokeWidth = 0.8.dp.toPx()
                                )
                            }
                        }
                    }
                } else {
                    BondEmblemIcon(type = tag.bondType, size = 48.dp)
                }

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
                        VibeAvatar(
                            avatarUrl = tag.avatarUrl.ifBlank { "firestore-avatar://${tag.userId}" },
                            username = tag.name,
                            size = 32.dp,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = tag.name.trim().ifBlank { "Yuna user" },
                        color = Color(0xFF18233B),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        softWrap = true,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 16.dp, max = 30.dp)
                            .padding(horizontal = 2.dp)
                    )
                }
            }
        }
    }
}
