package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.GiftTransaction
import com.example.data.model.UserProfile
import com.example.ui.components.VibeCoinIcon
import java.util.Locale

private val GifterGold = Color(0xFFFFD76A)
private val GifterPurple = Color(0xFF54218F)
private val GifterDeep = Color(0xFF21103F)

private data class GifterScore(val user: UserProfile, val coins: Long, val giftCount: Long)

@Composable
fun TopGiftersScreen(
    recipient: UserProfile,
    transactions: List<GiftTransaction>,
    users: List<UserProfile>,
    onBack: () -> Unit,
    onOpenUserProfile: (UserProfile) -> Unit
) {
    val ranking = remember(recipient.userId, transactions, users) {
        val byId = users.associateBy { it.userId }
        transactions.asSequence()
            .filter { it.recipientId == recipient.userId && it.senderId.isNotBlank() && it.senderId != recipient.userId }
            .groupBy { it.senderId }
            .mapNotNull { (senderId, gifts) ->
                val sender = byId[senderId] ?: return@mapNotNull null
                GifterScore(
                    sender,
                    gifts.sumOf { (it.coinCost.coerceAtLeast(0L) * it.quantity.coerceAtLeast(1L)) },
                    gifts.sumOf { it.quantity.coerceAtLeast(1L) }
                )
            }
            .filter { it.coins > 0L }
            .sortedByDescending { it.coins }
            .take(100)
    }
    Column(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(GifterDeep, Color(0xFF54258A), Color(0xFF24113E))))
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Color.White) }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("TOP FANS", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp)
                Text("Gifts sent to ${recipient.username}", color = Color(0xFFE6D5FF), fontSize = 12.sp)
            }
            Spacer(Modifier.size(48.dp))
        }
        if (ranking.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No gifts received yet", color = Color.White.copy(alpha = .8f))
            }
        } else {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                ranking.getOrNull(1)?.let { GifterPodium(it, 2, Modifier.weight(1f), onOpenUserProfile) }
                ranking.getOrNull(0)?.let { GifterPodium(it, 1, Modifier.weight(1.12f), onOpenUserProfile) }
                ranking.getOrNull(2)?.let { GifterPodium(it, 3, Modifier.weight(1f), onOpenUserProfile) }
            }
            Text("ALL TOP FANS", color = GifterGold, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(start = 18.dp, top = 6.dp, bottom = 8.dp))
            LazyColumn(contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(ranking) { index, entry ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = .10f))
                            .clickable { onOpenUserProfile(entry.user) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("#${index + 1}", color = if (index < 3) GifterGold else Color.White, fontWeight = FontWeight.Black, modifier = Modifier.width(42.dp))
                        AsyncImage(entry.user.avatarUrl, null, Modifier.size(46.dp).clip(CircleShape))
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(entry.user.username, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1)
                            Text("${entry.giftCount} gifts sent", color = Color(0xFFD8C8EF), fontSize = 12.sp)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            VibeCoinIcon(modifier = Modifier.size(18.dp))
                            Text(String.format(Locale.US, "%,d", entry.coins), color = GifterGold, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GifterPodium(entry: GifterScore, rank: Int, modifier: Modifier, onClick: (UserProfile) -> Unit) {
    val ring = when (rank) { 1 -> GifterGold; 2 -> Color(0xFFD8E2F5); else -> Color(0xFFDA986C) }
    Column(
        modifier.clip(RoundedCornerShape(18.dp))
            .background(Brush.verticalGradient(listOf(ring.copy(alpha = .28f), Color.White.copy(alpha = .08f))))
            .clickable { onClick(entry.user) }.padding(vertical = if (rank == 1) 18.dp else 12.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(if (rank == 1) "TOP 1" else "#$rank", color = ring, fontWeight = FontWeight.Black, fontSize = 12.sp)
        AsyncImage(entry.user.avatarUrl, null, Modifier.size(if (rank == 1) 76.dp else 62.dp).clip(CircleShape).background(Color.White.copy(alpha = .15f)))
        Text(entry.user.username, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            VibeCoinIcon(modifier = Modifier.size(18.dp))
            Text(String.format(Locale.US, "%,d", entry.coins), color = GifterGold, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, maxLines = 1)
        }
    }
}
