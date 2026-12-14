package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.text.style.TextOverflow
import com.google.firebase.firestore.Query
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import java.util.concurrent.TimeUnit

private data class CoupleBlessingGift(val id: String, val giftName: String, val senderName: String, val recipientName: String, val coinCost: Long, val quantity: Long)

@Composable
fun CoupleHomeScreen(currentUserId: String, onBack: () -> Unit) {
    var myAvatar by remember { mutableStateOf("") }
    var partnerName by remember { mutableStateOf("Partner") }
    var partnerAvatar by remember { mutableStateOf("") }
    var intimacy by remember { mutableLongStateOf(0L) }
    var ringName by remember { mutableStateOf("Your Couple Ring") }
    var togetherSince by remember { mutableStateOf<Long?>(null) }
    var coupleGifts by remember { mutableStateOf<List<CoupleBlessingGift>>(emptyList()) }
    val db = remember { FirebaseFirestore.getInstance() }

    DisposableEffect(currentUserId) {
        var partnerListener: ListenerRegistration? = null
        var giftListener: ListenerRegistration? = null
        val myProfileListener = db.collection("users").document(currentUserId)
            .addSnapshotListener { user, _ ->
                myAvatar = user?.getString("avatarUrl").orEmpty()
            }
        val pairListener = db.collection("relationship_pairs").whereArrayContains("userIds", currentUserId)
            .addSnapshotListener { snapshot, _ ->
                val pair = snapshot?.documents.orEmpty().firstOrNull {
                    it.getString("tagType") == "COUPLE" && it.getString("tagStatus") == "ACTIVE"
                }
                if (pair == null) {
                    partnerListener?.remove()
                    partnerListener = null
                    giftListener?.remove()
                    giftListener = null
                    coupleGifts = emptyList()
                    partnerName = "Partner"; partnerAvatar = ""; intimacy = 0L; togetherSince = null
                } else {
                    val ids = (pair.get("userIds") as? List<*>)?.filterIsInstance<String>().orEmpty()
                    val partnerId = ids.firstOrNull { it != currentUserId }.orEmpty()
                    intimacy = (pair.getLong("intimacyPoints") ?: 0L).coerceAtLeast(0L)
                    ringName = pair.getString("ringName")?.ifBlank { "Your Couple Ring" } ?: "Your Couple Ring"
                    togetherSince = (pair.getTimestamp("tagStartedAt") ?: pair.getTimestamp("tagCreatedAt") ?: pair.getTimestamp("createdAt"))?.toDate()?.time
                    giftListener?.remove()
                    giftListener = db.collection("relationship_pairs").document(pair.id)
                        .collection("couple_gifts")
                        .orderBy("createdAt", Query.Direction.DESCENDING)
                        .limit(8)
                        .addSnapshotListener { gifts, _ ->
                            coupleGifts = gifts?.documents.orEmpty().map { doc ->
                                CoupleBlessingGift(
                                    id = doc.id,
                                    giftName = doc.getString("giftName") ?: "Gift",
                                    senderName = doc.getString("senderName") ?: "User",
                                    recipientName = doc.getString("recipientName") ?: "User",
                                    coinCost = doc.getLong("coinCost") ?: 0L,
                                    quantity = doc.getLong("quantity") ?: 1L
                                )
                            }
                        }
                    partnerListener?.remove()
                    if (partnerId.isNotBlank()) partnerListener = db.collection("users").document(partnerId)
                        .addSnapshotListener { user, _ ->
                            partnerName = user?.getString("username") ?: user?.getString("displayName") ?: "Partner"
                            partnerAvatar = user?.getString("avatarUrl").orEmpty()
                        }
                }
            }
        onDispose { pairListener.remove(); partnerListener?.remove(); giftListener?.remove(); myProfileListener.remove() }
    }

    val days = togetherSince?.let { TimeUnit.MILLISECONDS.toDays((System.currentTimeMillis() - it).coerceAtLeast(0)) }
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFFFFE7F3), Color(0xFFFFD5E9), Color(0xFFFFF5FA))))) {
        Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color(0xFF782653)) }
            Spacer(Modifier.weight(1f))
            Text("💗 Yuna", color = Color(0xFF8E2867), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.weight(1f)); Spacer(Modifier.width(48.dp))
        }
        Column(Modifier.fillMaxSize().padding(horizontal = 14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(Modifier.fillMaxWidth().height(150.dp), shape = RoundedCornerShape(22.dp), color = Color(0xFF9A3978), border = androidx.compose.foundation.BorderStroke(2.dp, Color(0xFFFFD58A))) {
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text("✦  Couple Home  ✦", color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
                    Text("A beautiful bond, made together", color = Color(0xFFFFE6F2))
                }
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                CoupleHomeAvatar("You", myAvatar)
                Text("♡", color = Color(0xFFE64D9A), style = MaterialTheme.typography.displayMedium)
                CoupleHomeAvatar(partnerName, partnerAvatar)
            }
            Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = Color(0xFFFFFAFD), border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE9B8D2)), shadowElevation = 3.dp) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Intimacy", color = Color(0xFF70234F), fontWeight = FontWeight.Bold)
                        Text(String.format("%,d", intimacy), color = Color(0xFFB52D83), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Together For", color = Color(0xFF70234F), fontWeight = FontWeight.Bold)
                        Text(days?.let { "$it Days" } ?: "—", color = Color(0xFF8B3C9B), fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
            Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = Color(0xFFFFFAFD), border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE9B8D2))) {
                Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("💞", style = MaterialTheme.typography.displaySmall)
                    Text("Couple Badge", color = Color(0xFF9D286D), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    Text(ringName, color = Color(0xFF806477), style = MaterialTheme.typography.bodySmall)
                }
            }
            Surface(Modifier.fillMaxWidth().weight(1f, fill = false), shape = RoundedCornerShape(20.dp), color = Color(0xFFFFFAFD), border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE9B8D2))) {
                Column(Modifier.padding(14.dp)) {
                    Text("🎁  Couple Gifts", color = Color(0xFF70234F), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    if (coupleGifts.isEmpty()) {
                        Text("No Blessings gifts yet.", color = Color(0xFF8B7487), style = MaterialTheme.typography.bodySmall)
                    } else {
                        LazyColumn(Modifier.heightIn(max = 190.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            items(coupleGifts, key = { it.id }) { gift ->
                                Row(Modifier.fillMaxWidth().background(Color(0xFFFFEEF6), RoundedCornerShape(12.dp)).padding(9.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("🎁", style = MaterialTheme.typography.titleLarge)
                                    Spacer(Modifier.width(8.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(gift.giftName, color = Color(0xFF70234F), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${gift.senderName} → ${gift.recipientName} · x${gift.quantity}", color = Color(0xFF8B7487), style = MaterialTheme.typography.bodySmall)
                                    }
                                    Text(String.format("%,d", gift.coinCost), color = Color(0xFFB52D83), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("🎁\nSend Gifts", "💗\nCouple Style", "⚙\nSettings").forEach { label ->
                    Surface(Modifier.weight(1f).height(74.dp), shape = RoundedCornerShape(16.dp), color = Color(0xFFFFF8FC), border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFEAB9D4))) {
                        Box(contentAlignment = Alignment.Center) { Text(label, color = Color(0xFF6D2854), fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }
}

@Composable
private fun CoupleHomeAvatar(name: String, url: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(86.dp).clip(CircleShape).background(Color(0xFFFFD9EA)).border(3.dp, Color(0xFFFFC96F), CircleShape), contentAlignment = Alignment.Center) {
            if (url.isNotBlank()) AsyncImage(model = url, contentDescription = "$name avatar", modifier = Modifier.fillMaxSize().clip(CircleShape))
            else Icon(Icons.Filled.Favorite, contentDescription = null, tint = Color(0xFFD94391), modifier = Modifier.size(32.dp))
        }
        Text(name, color = Color(0xFF6D2854), fontWeight = FontWeight.Bold, maxLines = 1)
    }
}
