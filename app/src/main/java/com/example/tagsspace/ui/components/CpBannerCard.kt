package com.example.tagsspace.ui.components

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.ImageLoader
import coil.decode.GifDecoder
import androidx.compose.ui.platform.LocalContext
import com.example.tagsspace.model.ExclusiveBond
import com.example.tagsspace.ui.components.animatedBondWires
import com.example.tagsspace.theme.BondThemes
import com.example.ui.components.VibeAvatar

@Composable
fun CpBannerCard(
    bond: ExclusiveBond,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val ringImageLoader = remember { ImageLoader.Builder(context).components { add(GifDecoder.Factory()) }.build() }
    // Preserve known Butterfly IDs; treat any other persisted non-empty ring ID
    // as the newer Couple ring so API/catalogue ID aliases do not silently fall back.
    val normalizedRingId = bond.ringId?.trim()?.lowercase().orEmpty()
    val isNewCoupleRing = normalizedRingId !in setOf(
        "butterfly_love",
        "butterfly_love_ring"
    )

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
                    val currentCpLevel = BondThemes.calculateCpLevelFromExp(bond.cpExp)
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

            // Keep the original avatar-name-column layout. Give both partner
            // columns enough width so long names wrap instead of disappearing.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawBehind {
                        // Layered ornamental gold-and-rose couple wires, matching
                        // the curved floral wire reference on both sides of the ring.
                        val gold = Color(0xFFFFC857)
                        val paleGold = Color(0xFFFFE7A3)
                        val rose = Color(0xFFE98AB8)
                        val midY = size.height * 0.53f
                        val left = Path().apply {
                            moveTo(size.width * 0.19f, midY)
                            cubicTo(size.width * 0.29f, midY - size.height * 0.06f,
                                size.width * 0.34f, midY - size.height * 0.48f,
                                size.width * 0.47f, midY - size.height * 0.10f)
                        }
                        val right = Path().apply {
                            moveTo(size.width * 0.81f, midY)
                            cubicTo(size.width * 0.71f, midY - size.height * 0.06f,
                                size.width * 0.66f, midY - size.height * 0.48f,
                                size.width * 0.53f, midY - size.height * 0.10f)
                        }
                        listOf(left, right).forEach { wire ->
                            drawPath(wire, gold.copy(alpha = 0.38f), style = Stroke(width = 7.dp.toPx()))
                            drawPath(wire, paleGold, style = Stroke(width = 3.4.dp.toPx()))
                            drawPath(wire, rose.copy(alpha = 0.88f), style = Stroke(width = 1.25.dp.toPx()))
                            drawPath(wire, Color.White.copy(alpha = 0.75f), style = Stroke(width = 0.65.dp.toPx()))
                        }
                        // Fine gold connector curls and tiny floral accents.
                        val leftCurl = Path().apply {
                            moveTo(size.width * 0.31f, midY - size.height * 0.20f)
                            cubicTo(size.width * 0.34f, midY - size.height * 0.34f,
                                size.width * 0.38f, midY - size.height * 0.28f,
                                size.width * 0.39f, midY - size.height * 0.18f)
                        }
                        val rightCurl = Path().apply {
                            moveTo(size.width * 0.69f, midY - size.height * 0.20f)
                            cubicTo(size.width * 0.66f, midY - size.height * 0.34f,
                                size.width * 0.62f, midY - size.height * 0.28f,
                                size.width * 0.61f, midY - size.height * 0.18f)
                        }
                        listOf(leftCurl, rightCurl).forEach {
                            drawPath(it, paleGold, style = Stroke(width = 1.5.dp.toPx()))
                        }
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1.25f),
                    horizontalAlignment = Alignment.CenterHorizontally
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
                            avatarUrl = bond.partnerA.avatarUrl.takeIf { it.startsWith("https://", ignoreCase = true) } ?: "firestore-avatar://${bond.partnerA.id}",
                            username = bond.partnerA.name,
                            size = 52.dp,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = bond.partnerA.name.trim().ifBlank { "Yuna user" },
                        color = Color(0xFF26324A),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontStyle = FontStyle.Italic,
                        fontFamily = FontFamily.Serif,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 34.dp),
                        maxLines = 2,
                        softWrap = true,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        lineHeight = 14.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(0.8f)
                        .height(76.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = if (isNewCoupleRing) {
                            com.example.R.drawable.new_cp_ring
                        } else {
                            com.example.R.drawable.butterfly_love_ring
                        },
                        imageLoader = ringImageLoader,
                        contentDescription = if (isNewCoupleRing) {
                            "Celestial Wings ring"
                        } else {
                            "Butterfly Love ring"
                        },
                        modifier = Modifier.size(62.dp),
                        contentScale = ContentScale.Fit
                    )
                }

                Column(
                    modifier = Modifier.weight(1.25f),
                    horizontalAlignment = Alignment.CenterHorizontally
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
                            avatarUrl = bond.partnerB.avatarUrl.takeIf { it.startsWith("https://", ignoreCase = true) } ?: "firestore-avatar://${bond.partnerB.id}",
                            username = bond.partnerB.name,
                            size = 52.dp,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = bond.partnerB.name,
                        color = Color(0xFFE11D48),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 34.dp),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontStyle = FontStyle.Italic,
                        fontFamily = FontFamily.Serif,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        lineHeight = 14.sp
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
private fun CoupleRingSparkles(modifier: Modifier = Modifier) {
    // Static glints only: no transition, scale, pulse, or movement.
    Canvas(modifier = modifier) {
        val radius = 1.2.dp.toPx()
        val gold = Color(0xFFFFF1A8)
        val points = listOf(
            androidx.compose.ui.geometry.Offset(size.width * .34f, size.height * .42f),
            androidx.compose.ui.geometry.Offset(size.width * .68f, size.height * .34f),
            androidx.compose.ui.geometry.Offset(size.width * .55f, size.height * .70f)
        )
        points.forEach { center ->
            drawCircle(gold.copy(alpha = .9f), radius, center)
            drawLine(gold, androidx.compose.ui.geometry.Offset(center.x - radius * 2.2f, center.y), androidx.compose.ui.geometry.Offset(center.x + radius * 2.2f, center.y), radius * .45f)
            drawLine(gold, androidx.compose.ui.geometry.Offset(center.x, center.y - radius * 2.2f), androidx.compose.ui.geometry.Offset(center.x, center.y + radius * 2.2f), radius * .45f)
        }
    }
}
