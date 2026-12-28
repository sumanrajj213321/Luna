package com.example.tagsspace.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.VibeCatalogDefaults
import com.example.tagsspace.model.CoinGift
import com.example.tagsspace.theme.BondThemes

@Composable
fun SendCoinGiftDialog(
    partnerName: String,
    userCoinBalance: Long,
    onTopUpCoins: () -> Unit,
    onSendGift: (CoinGift) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedGift by remember { mutableStateOf<CoinGift?>(VibeCatalogDefaults.defaultGifts.map { gift -> CoinGift(id = gift.id, name = gift.name, emoji = gift.emoji, coinCost = gift.coinCost, intimacyGain = gift.coinCost, imageUrl = "") }.firstOrNull()) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Send Gift",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF0F172A)
                    )
                    Text(
                        text = "to $partnerName",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF7C3AED)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // User Coin Balance Header + Top-up Button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFFEF3C7))
                        .border(1.dp, Color(0xFFFDE68A), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(imageVector = Icons.Default.MonetizationOn, contentDescription = null, tint = Color(0xFFB45309), modifier = Modifier.size(18.dp))
                        Column {
                            Text(
                                text = "COIN BALANCE",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFB45309),
                                letterSpacing = 0.5.sp
                            )
                            Text(
                                text = BondThemes.formatIntimacyNumber(userCoinBalance),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF92400E)
                            )
                        }
                    }

                    // Top-up button
                    Text(
                        text = "Top up coins",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        modifier = Modifier
                            .clip(RoundedCornerShape(20))
                            .background(Color(0xFFF59E0B))
                            .clickable(onClick = onTopUpCoins)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 340.dp)
            ) {
                if (errorMessage != null) {
                    Text(
                        text = errorMessage ?: "",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFDC2626),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp)
                    )
                }

                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(MockTagsData.coinGiftsCatalog) { gift ->
                        val isSelected = selectedGift?.id == gift.id
                        val canAfford = userCoinBalance >= gift.coinCost

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(if (isSelected) 3.dp else 0.dp, RoundedCornerShape(14.dp))
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isSelected) Color(0xFFFDF2F8) else Color(0xFFF8FAFC)
                                )
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) Color(0xFFEC4899) else Color(0xFFE2E8F0),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    selectedGift = gift
                                    errorMessage = if (!canAfford) {
                                        "Insufficient coins for this gift! Tap '+ 100K Free' above."
                                    } else null
                                }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Gift Emoji/Icon
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Color.White),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(imageVector = Icons.Default.CardGiftcard, contentDescription = gift.name, tint = Color(0xFFEC4899), modifier = Modifier.size(24.dp))
                                }

                                Column {
                                    Text(
                                        text = gift.name,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0F172A)
                                    )
                                    Text(
                                        text = "+${BondThemes.formatIntimacyNumber(gift.intimacyGain)} intimacy",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF16A34A)
                                    )
                                }
                            }

                            // Price Pill
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (canAfford) Color(0xFFFEF3C7) else Color(0xFFFEE2E2))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "${BondThemes.formatIntimacyNumber(gift.coinCost)} coins",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (canAfford) Color(0xFFB45309) else Color(0xFFDC2626)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val gift = selectedGift
                    if (gift != null) {
                        if (userCoinBalance < gift.coinCost) {
                            errorMessage = "Insufficient coins! Tap '+ 100K Free' to refill."
                        } else {
                            onSendGift(gift)
                            onDismiss()
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEC4899)),
                shape = RoundedCornerShape(20.dp)
            ) {
                Text(
                    text = "Send Gift 🎁",
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Cancel", fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
            }
        }
    )
}
