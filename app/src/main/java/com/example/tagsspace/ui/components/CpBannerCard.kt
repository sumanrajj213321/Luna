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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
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
                modifier = Modifier.fillMaxWidth().animatedBondWires(Color(0xFFFFC857)),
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
                            avatarUrl = bond.partnerA.avatarUrl.ifBlank { "firestore-avatar://${bond.partnerA.id}" },
                            username = bond.partnerA.name,
                            size = 52.dp,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = bond.partnerA.name,
                        color = Color(0xFF26324A),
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

                Box(
                    modifier = Modifier
                        .weight(0.8f)
                        .height(76.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = com.example.R.drawable.butterfly_love_ring),
                        contentDescription = "Butterfly Love ring",
                        modifier = Modifier.size(62.dp).then(Modifier),
                        contentScale = ContentScale.Fit
                    )
                    CoupleRingSparkles(modifier = Modifier.size(62.dp))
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
                            avatarUrl = bond.partnerB.avatarUrl.ifBlank { "firestore-avatar://${bond.partnerB.id}" },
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
