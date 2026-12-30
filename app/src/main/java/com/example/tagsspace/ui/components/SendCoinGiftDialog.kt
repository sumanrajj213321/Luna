package com.example.tagsspace.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.GiftCatalogItem
import com.example.data.model.VibeCatalogDefaults
import com.example.tagsspace.model.CoinGift
import com.example.util.safeUserErrorMessage
import com.example.tagsspace.theme.BondThemes
import com.example.ui.components.GiftCatalogArtwork
import com.example.ui.components.VibeCoinIcon
import com.example.ui.util.formatCoinBalance
import kotlinx.coroutines.launch

data class BagGiftItem(val id: String, val giftId: String, val name: String, val coinValue: Long, val expiresLabel: String)

@Composable
fun SendCoinGiftDialog(
    partnerName: String,
    userCoinBalance: Long,
    onTopUpCoins: () -> Unit,
    onSendGift: suspend (CoinGift) -> Unit,
    onDismiss: () -> Unit,
    bagGifts: List<BagGiftItem> = emptyList(),
    onSendBagGift: (suspend (BagGiftItem) -> Unit)? = null
) {
    val catalog = remember {
        VibeCatalogDefaults.defaultGifts.map { item ->
            GiftCatalogItem(
                id = item.id,
                name = item.name,
                category = item.category,
                coinCost = item.coinCost,
                emoji = item.emoji,
                accentColorHex = item.accentColorHex,
                active = true
            )
        }
    }
    val categories = remember(catalog, bagGifts) { listOf("All") + catalog.map { it.category }.distinct() + if (bagGifts.isNotEmpty()) listOf("Bag") else emptyList() }
    var selectedCategory by remember { mutableStateOf("All") }
    val visibleGifts = remember(catalog, selectedCategory) {
        if (selectedCategory == "All") catalog else if (selectedCategory == "Bag") emptyList() else catalog.filter { it.category == selectedCategory }
    }
    val visibleBagGifts = if (selectedCategory == "Bag") bagGifts else emptyList()
    var selectedGift by remember { mutableStateOf(catalog.firstOrNull()) }
    var selectedBagGift by remember { mutableStateOf<BagGiftItem?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSending by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = { if (!isSending) onDismiss() },
        containerColor = Color(0xFFF7F0FF),
        shape = RoundedCornerShape(26.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Send Gift", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Color(0xFF171329))
                    Text("to $partnerName", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF7C3AED))
                }
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFFFF3C4)).border(1.dp, Color(0xFFFFD95A), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    VibeCoinIcon(modifier = Modifier.size(30.dp))
                    Column {
                        Text("COIN BALANCE", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFFB45309))
                        Text(formatCoinBalance(userCoinBalance), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF92400E))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    categories.forEach { category ->
                        val active = selectedCategory == category
                        Surface(
                            color = if (active) Color(0xFF7C3AED) else Color.White,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.clickable { selectedCategory = category }
                        ) {
                            Text(
                                category,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                color = if (active) Color.White else Color(0xFF6B6478),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
                if (errorMessage != null) {
                    Text(errorMessage.orEmpty(), color = Color(0xFFDC2626), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                }
                if (selectedCategory == "Bag") {
                    if (visibleBagGifts.isEmpty()) {
                        Text("No daily gifts available", color = Color(0xFF6B6478), modifier = Modifier.padding(16.dp))
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 190.dp, max = 340.dp),
                            verticalArrangement = Arrangement.spacedBy(9.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(visibleBagGifts, key = { it.id }) { gift ->
                                Column(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                        .background(Color.White).border(1.dp, Color(0xFFE5DCEC), RoundedCornerShape(14.dp))
                                        .clickable { selectedBagGift = gift; selectedGift = null; errorMessage = null }
                                        .padding(6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(gift.name, color = Color(0xFF29243A), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    Text("${BondThemes.formatIntimacyNumber(gift.coinValue)} coins", color = Color(0xFFB45309), fontSize = 9.sp)
                                    Text("Expires ${gift.expiresLabel}", color = Color(0xFFDC2626), fontSize = 8.sp)
                                }
                            }
                        }
                    }
                } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 190.dp, max = 340.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    items(visibleGifts, key = { it.id }) { gift ->
                        val selected = selectedGift?.id == gift.id
                        val canAfford = userCoinBalance >= gift.coinCost
                        Column(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                .background(if (selected) Color(0xFFFFE8F4) else Color.White)
                                .border(if (selected) 2.dp else 1.dp,
                                    if (selected) Color(0xFFEC4899) else Color(0xFFE5DCEC),
                                    RoundedCornerShape(14.dp))
                                .clickable {
                                    selectedGift = gift
                                    errorMessage = if (canAfford) null else "Insufficient coins for this gift."
                                }
                                .padding(horizontal = 5.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            GiftCatalogArtwork(gift = gift, modifier = Modifier.size(54.dp))
                            Text(gift.name, color = Color(0xFF29243A), fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold, maxLines = 1, textAlign = TextAlign.Center)
                            Text(BondThemes.formatIntimacyNumber(gift.coinCost) + " coins",
                                color = if (canAfford) Color(0xFFB45309) else Color(0xFFDC2626),
                                fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = (selectedGift != null || (selectedBagGift != null && onSendBagGift != null)) && !isSending && (selectedBagGift != null || userCoinBalance >= (selectedGift?.coinCost ?: Long.MAX_VALUE)),
                onClick = {
                    val item = selectedGift
                    val bagItem = selectedBagGift
                    if (item == null && bagItem == null) return@Button
                    scope.launch {
                        isSending = true
                        errorMessage = null
                        try {
                            if (bagItem != null) (onSendBagGift ?: return@launch)(bagItem) else {
                                val gift = item ?: return@launch
                                onSendGift(CoinGift(
                                    id = gift.id, name = gift.name, emoji = gift.emoji,
                                    coinCost = gift.coinCost, intimacyGain = gift.coinCost, imageUrl = ""
                                ))
                            }
                            onDismiss()
                        } catch (e: Exception) {
                            errorMessage = safeUserErrorMessage(e.localizedMessage, "Gift could not be sent. Please try again.")
                        } finally {
                            isSending = false
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEC4899)),
                shape = RoundedCornerShape(22.dp)
            ) {
                if (isSending) CircularProgressIndicator(modifier = Modifier.size(17.dp), color = Color.White, strokeWidth = 2.dp)
                else Text("Send Gift", fontWeight = FontWeight.Bold, color = Color.White)
            }
        },
        dismissButton = {
            TextButton(enabled = !isSending, onClick = onDismiss) {
                Text("Cancel", fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
            }
        }
    )
}
