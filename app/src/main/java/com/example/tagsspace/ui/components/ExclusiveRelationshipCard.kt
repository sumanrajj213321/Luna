package com.example.tagsspace.ui.components

import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tagsspace.model.BondType
import com.example.tagsspace.model.ExclusiveBond
import com.example.tagsspace.theme.BondThemes
import com.example.ui.components.VibeAvatar

@Composable
fun ExclusiveRelationshipCard(
    bond: ExclusiveBond,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val accent = BondThemes.getPrimaryColor(bond.bondType, bond.level)
    val secondary = when (bond.bondType) {
        BondType.BRO -> Color(0xFFB9DCFF)
        BondType.BESTIE -> Color(0xFFE5D9FA)
        BondType.CONFIDENT -> Color(0xFFB8F0F5)
        BondType.LUCKY -> Color(0xFFC9F2DD)
        BondType.CP -> Color(0xFFFFE4EC)
    }
    val cardBackground = Brush.linearGradient(
        colors = listOf(secondary.copy(alpha = 0.82f), Color.White, secondary.copy(alpha = 0.52f))
    )
    val title = when (bond.bondType) {
        BondType.BRO -> "BRO"
        BondType.BESTIE -> "BESTIE"
        BondType.CONFIDENT -> "CONFIDANT"
        BondType.LUCKY -> "SIBLINGS"
        BondType.CP -> "COUPLE"
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(6.dp, RoundedCornerShape(20.dp), spotColor = accent.copy(alpha = 0.35f))
            .clip(RoundedCornerShape(20.dp))
            .background(cardBackground)
            .border(2.dp, accent.copy(alpha = 0.58f), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.horizontalGradient(
                            listOf(accent, accent.copy(alpha = 0.72f), secondary)
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.9f), RoundedCornerShape(50))
                    .padding(horizontal = 17.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "←—— $title LV${bond.level.coerceAtLeast(1)} ——→",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.6.sp
                )
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .shadow(4.dp, CircleShape)
                            .border(2.5.dp, accent, CircleShape)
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
                    modifier = Modifier.weight(1.2f).height(76.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (bond.bondType == BondType.CP) {
                        Image(
                            painter = painterResource(
                                id = if (bond.ringId == "new_cp_ring") com.example.R.drawable.new_cp_ring
                                else com.example.R.drawable.butterfly_love_ring
                            ),
                            contentDescription = "Equipped Couple ring",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(62.dp)
                        )
                    } else {
                        BondEmblemIcon(type = bond.bondType, size = 62.dp)
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .shadow(4.dp, CircleShape)
                            .border(2.5.dp, accent, CircleShape)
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
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = bond.partnerB.name,
                        color = Color(0xFF26324A),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontStyle = FontStyle.Italic,
                        fontFamily = FontFamily.Serif,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 34.dp),
                        maxLines = 2,
                        softWrap = true,
                        overflow = TextOverflow.Clip,
                        textAlign = TextAlign.Center,
                        lineHeight = 14.sp
                    )
                }
            }

            Spacer(Modifier.height(4.dp))
            Text(
                text = "Together ${bond.daysTogether} days ✨",
                color = accent,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
