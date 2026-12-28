package com.example.tagsspace.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.tagsspace.model.ExclusiveBond
import com.example.tagsspace.theme.BondThemes
import com.example.ui.components.VibeAvatar

@Composable
fun CpBannerCard(
    bond: ExclusiveBond,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 6.dp,
                shape = RoundedCornerShape(20.dp),
                spotColor = Color(0xFFF472B6)
            )
            .clip(RoundedCornerShape(20.dp))
            .background(BondThemes.CpCardBg)
            .border(
                width = 2.dp,
                color = Color(0xFFF6D285),
                shape = RoundedCornerShape(20.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Level Ribbon Pill: `<- CP LV10 ->`
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(BondThemes.CpRibbonGradient)
                    .border(1.dp, Color(0xFFFDE68A), RoundedCornerShape(50))
                    .padding(horizontal = 16.dp, vertical = 2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "←——",
                        color = Color(0xFFFDE68A),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    val currentCpLevel = BondThemes.calculateLevelFromPoints(bond.intimacyPoints).coerceAtLeast(bond.level)
                    Text(
                        text = "CP LV$currentCpLevel",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "——→",
                        color = Color(0xFFFDE68A),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Dual Avatars + Center Intertwining Graphic
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Partner A (Vivan)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .shadow(4.dp, CircleShape)
                            .border(2.5.dp, Color(0xFFF59E0B), CircleShape)
                            .clip(CircleShape)
                            .background(Color(0xFFE2E8F0))
                    ) {
                        VibeAvatar(
                            avatarUrl = bond.partnerA.avatarUrl,
                            username = bond.partnerA.name,
                            size = 52.dp,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = bond.partnerA.name,
                        color = Color(0xFFE11D48),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontStyle = FontStyle.Italic,
                        fontFamily = FontFamily.Serif,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Center Heartbeat + Ring + Blue Hearts
                Box(
                    modifier = Modifier
                        .weight(1.2f)
                        .height(76.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Premium animated golden wings extend from both profile photos
                    // and meet behind the app's original Butterfly Love ring artwork.
                    AnimatedCoupleWings(modifier = Modifier.fillMaxSize())
                    Image(
                        painter = painterResource(id = com.example.R.drawable.butterfly_love_ring),
                        contentDescription = "Butterfly Love ring",
                        modifier = Modifier.size(58.dp),
                        contentScale = ContentScale.Fit
                    )
                }

                // Partner B (zaalim✈)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .shadow(4.dp, CircleShape)
                            .border(2.5.dp, Color(0xFFF59E0B), CircleShape)
                            .clip(CircleShape)
                            .background(Color(0xFFE2E8F0))
                    ) {
                        VibeAvatar(
                            avatarUrl = bond.partnerB.avatarUrl,
                            username = bond.partnerB.name,
                            size = 52.dp,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = bond.partnerB.name,
                        color = Color(0xFFE11D48),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontStyle = FontStyle.Italic,
                        fontFamily = FontFamily.Serif,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Bottom text: "Be together 20 days"
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Be together ",
                    color = Color(0xFFD97706),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${bond.daysTogether} ",
                    color = Color(0xFFB45309),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "days ✨",
                    color = Color(0xFFD97706),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}


@Composable
private fun AnimatedCoupleWings(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "couple_wings")
    val shimmer = transition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wing_shimmer"
    )
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cy = h * 0.5f
        val spread = shimmer.value
        val gold = Brush.linearGradient(
            colors = listOf(
                Color(0xFF8A4B08).copy(alpha = 0.92f),
                Color(0xFFFFD76A).copy(alpha = spread),
                Color(0xFFFFF1B8).copy(alpha = 0.96f),
                Color(0xFFC18422).copy(alpha = spread)
            ),
            start = androidx.compose.ui.geometry.Offset(0f, 0f),
            end = androidx.compose.ui.geometry.Offset(w, h)
        )
        val wingWidth = w * 0.43f
        val wingHeight = h * 0.42f
        val left = Path().apply {
            moveTo(w * 0.50f, cy)
            cubicTo(w * 0.39f, cy - wingHeight * 0.95f, w * 0.16f, cy - wingHeight * 1.18f, w * 0.035f, cy - wingHeight * 0.42f)
            cubicTo(w * 0.12f, cy - wingHeight * 0.08f, w * 0.28f, cy + wingHeight * 0.08f, w * 0.50f, cy)
            close()
        }
        val right = Path().apply {
            moveTo(w * 0.50f, cy)
            cubicTo(w * 0.61f, cy - wingHeight * 0.95f, w * 0.84f, cy - wingHeight * 1.18f, w * 0.965f, cy - wingHeight * 0.42f)
            cubicTo(w * 0.88f, cy - wingHeight * 0.08f, w * 0.72f, cy + wingHeight * 0.08f, w * 0.50f, cy)
            close()
        }
        drawPath(left, gold)
        drawPath(right, gold)
        drawPath(left, Color(0xFFFFF0B0).copy(alpha = 0.8f), style = Stroke(width = 1.1.dp.toPx()))
        drawPath(right, Color(0xFFFFF0B0).copy(alpha = 0.8f), style = Stroke(width = 1.1.dp.toPx()))

        // Delicate feather ribs with a soft animated metallic highlight.
        for (i in 0..4) {
            val t = i / 5f
            val y = cy - wingHeight * (0.78f - t * 0.88f)
            val endX = w * (0.10f + t * 0.24f)
            drawLine(
                color = Color(0xFFFFF7D6).copy(alpha = 0.48f * spread),
                start = androidx.compose.ui.geometry.Offset(w * 0.48f, cy),
                end = androidx.compose.ui.geometry.Offset(endX, y),
                strokeWidth = 0.8.dp.toPx()
            )
            drawLine(
                color = Color(0xFFFFF7D6).copy(alpha = 0.48f * spread),
                start = androidx.compose.ui.geometry.Offset(w * 0.52f, cy),
                end = androidx.compose.ui.geometry.Offset(w - endX, y),
                strokeWidth = 0.8.dp.toPx()
            )
        }
    }
}
