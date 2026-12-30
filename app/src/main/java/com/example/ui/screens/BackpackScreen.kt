package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.UserProfile
import com.example.data.model.VibeShopCatalog
import com.example.data.model.VibeCatalogDefaults
import com.example.ui.components.GiftCatalogArtwork
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration


@Composable
fun BackpackScreen(
    profile: UserProfile,
    onBack: () -> Unit,
    onEquip: (String, String?) -> Unit
) {
    val frames = VibeShopCatalog.frames.filter { profile.isFrameActive(it.id) }
    val titles = VibeShopCatalog.titles.filter { profile.isTitleActive(it.id) }
    val bubbles = VibeShopCatalog.chatBubbles.filter { it.id in profile.ownedChatBubbleIds }
    var familyGifts by remember { mutableStateOf<List<Map<String, Any>>>(emptyList()) }
    var dailyGifts by remember { mutableStateOf<List<Map<String, Any>>>(emptyList()) }
    var bagRecipients by remember { mutableStateOf<List<Map<String, Any>>>(emptyList()) }
    var selectedBagGift by remember { mutableStateOf<Map<String, Any>?>(null) }
    var bagError by remember { mutableStateOf<String?>(null) }
    var sendingBagGift by remember { mutableStateOf(false) }
    val db = remember { FirebaseFirestore.getInstance() }
    val uid = profile.userId.ifBlank { FirebaseAuth.getInstance().currentUser?.uid.orEmpty() }
    DisposableEffect(profile.userId) {
        var familyRegistration: ListenerRegistration? = null
        var dailyRegistration: ListenerRegistration? = null
        if (uid.isNotBlank()) {
            val userRef = db.collection("users").document(uid)
            familyRegistration = userRef.collection("familyGiftBag").addSnapshotListener { snapshot, _ ->
                familyGifts = snapshot?.documents?.map { doc -> (doc.data ?: emptyMap<String, Any>()) + ("_bagItemId" to doc.id) }?.filter { ((it["quantity"] as? Number)?.toLong() ?: 0L) > 0L } ?: emptyList()
            }
            dailyRegistration = userRef.collection("dailyGiftBag").addSnapshotListener { snapshot, _ ->
                val now = com.google.firebase.Timestamp.now()
                dailyGifts = snapshot?.documents?.map { doc -> (doc.data ?: emptyMap<String, Any>()) + ("_bagItemId" to doc.id) }
                    ?.filter { (it["expiresAt"] as? com.google.firebase.Timestamp)?.let { expiry -> expiry > now } == true }
                    ?: emptyList()
            }
        }
        onDispose { familyRegistration?.remove(); dailyRegistration?.remove() }
    }

    fun loadBagRecipients(gift: Map<String, Any>) {
        val familyId = gift["familyId"]?.toString().orEmpty()
        if (familyId.isBlank() || uid.isBlank()) { bagError = "Family information is missing."; return }
        db.collection("families").document(familyId).collection("members").get()
            .addOnSuccessListener { snap ->
                bagRecipients = snap.documents.mapNotNull { doc -> if (doc.id == uid) null else (doc.data ?: emptyMap()) + ("userId" to doc.id) }
                selectedBagGift = gift
                bagError = if (bagRecipients.isEmpty()) "No other family members found." else null
            }.addOnFailureListener { bagError = it.localizedMessage ?: "Could not load Family members." }
    }

    fun sendBagGift(gift: Map<String, Any>, recipient: Map<String, Any>) {
        if (sendingBagGift) return
        val recipientId = recipient["userId"]?.toString().orEmpty()
        val familyId = gift["familyId"]?.toString().orEmpty()
        val giftId = gift["giftId"]?.toString().orEmpty()
        val giftName = gift["giftName"]?.toString() ?: "Family Gift"
        val unitValue = (gift["coinValue"] as? Number)?.toLong() ?: 0L
        val bagItemId = gift["_bagItemId"]?.toString().orEmpty()
        if (recipientId.isBlank() || familyId.isBlank() || giftId.isBlank() || bagItemId.isBlank() || unitValue <= 0L) { bagError = "This bag item is invalid."; return }
        sendingBagGift = true
        val familyRef = db.collection("families").document(familyId)
        val senderRef = db.collection("users").document(uid)
        val recipientRef = db.collection("users").document(recipientId)
        val bagRef = senderRef.collection("familyGiftBag").document(bagItemId)
        val senderMemberRef = familyRef.collection("members").document(uid)
        val recipientMemberRef = familyRef.collection("members").document(recipientId)
        val membershipRef = senderRef.collection("family").document("current")
        val txRef = db.collection("gift_transactions").document()
        val messageRef = familyRef.collection("messages").document()
        db.runTransaction { tx ->
            val family = tx.get(familyRef); val sender = tx.get(senderRef); val target = tx.get(recipientRef)
            val bag = tx.get(bagRef); val senderMember = tx.get(senderMemberRef); val recipientMember = tx.get(recipientMemberRef); val membership = tx.get(membershipRef)
            check(family.exists() && sender.exists() && target.exists() && bag.exists()) { "Family, profile or bag item is unavailable." }
            check(senderMember.exists() && recipientMember.exists() && membership.getString("familyId") == familyId) { "Both users must belong to this Family." }
            val ids = family.get("memberIds") as? List<*> ?: emptyList<Any>()
            check(uid in ids && recipientId in ids) { "Recipient is not in this Family." }
            check(bag.getString("familyId") == familyId && bag.getString("giftId") == giftId) { "Bag item does not match this Family gift." }
            val quantity = bag.getLong("quantity") ?: 0L
            check(quantity >= 1L && (bag.getLong("coinValue") ?: 0L) == unitValue) { "This gift is no longer available." }
            val senderXp = sender.getLong("xp") ?: 0L; val targetXp = target.getLong("xp") ?: 0L
            val accumulated = (family.getLong("familyExpRemainderCoins") ?: 0L) + unitValue
            val total = (family.getLong("familyExpTotal") ?: 0L) + accumulated / 10L
            val thresholds = listOf(40000L,80000L,160000L,300000L,600000L,1000000L,1400000L,1800000L,2400000L,3100000L,4000000L,5100000L,6500000L,8200000L,10400000L,13100000L,16500000L,20700000L,26000000L,32600000L)
            var remaining = total; var level = 1
            thresholds.forEach { threshold -> if (remaining >= threshold && level < 30) { remaining -= threshold; level++ } }
            tx.update(bagRef, "quantity", quantity - 1L)
            tx.update(senderRef, mapOf("totalGiftsSent" to ((sender.getLong("totalGiftsSent") ?: 0L) + 1L), "totalGiftCoinsSent" to ((sender.getLong("totalGiftCoinsSent") ?: 0L) + unitValue), "xp" to (senderXp + unitValue / 5L), "level" to com.example.data.model.LevelProgression.levelForXp(senderXp + unitValue / 5L), "lastGiftTransactionId" to txRef.id, "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()))
            tx.update(recipientRef, mapOf("totalGiftsReceived" to ((target.getLong("totalGiftsReceived") ?: 0L) + 1L), "totalGiftCoinsReceived" to ((target.getLong("totalGiftCoinsReceived") ?: 0L) + unitValue), "xp" to (targetXp + unitValue / 5L), "level" to com.example.data.model.LevelProgression.levelForXp(targetXp + unitValue / 5L), "lastGiftTransactionId" to txRef.id, "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()))
            tx.update(familyRef, mapOf("familyExpTotal" to total, "familyExpRemainderCoins" to (accumulated % 10L), "familyLevel" to level, "familyLevelExp" to remaining, "familyLevelRequiredExp" to if (level >= 30) 0L else thresholds[level - 1], "lastFamilyGiftTransactionId" to txRef.id, "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()))
            tx.set(txRef, mapOf("senderId" to uid, "senderName" to profile.username, "recipientId" to recipientId, "recipientName" to (recipient["username"]?.toString() ?: "Family member"), "roomId" to "", "giftId" to giftId, "giftName" to giftName, "coinCost" to unitValue, "quantity" to 1L, "participantIds" to listOf(uid, recipientId), "familyId" to familyId, "source" to "FAMILY_BAG", "bagItemId" to bagItemId, "createdAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()))
            tx.set(messageRef, mapOf("senderId" to uid, "senderName" to profile.username, "senderAvatarUrl" to profile.avatarUrl, "recipientId" to recipientId, "recipientName" to (recipient["username"]?.toString() ?: "Family member"), "text" to "Sent " + giftName + " from Family Gift Bag.", "type" to "GIFT", "giftId" to giftId, "giftName" to giftName, "giftCoins" to unitValue, "giftQuantity" to 1L, "giftTransactionId" to txRef.id, "createdAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()))
        }.addOnSuccessListener { sendingBagGift = false; selectedBagGift = null; bagError = null }
         .addOnFailureListener { sendingBagGift = false; bagError = it.localizedMessage ?: "Gift could not be sent." }
    }
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text("My Backpack", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
        Text(
            "Your purchased frames, titles and chat bubbles. Wear or remove them here.",
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall
        )
        if (dailyGifts.isNotEmpty()) {
            Text("Daily Login Gift Bag", modifier = Modifier.padding(start = 16.dp, top = 8.dp), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.fillMaxWidth().heightIn(max = 240.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(dailyGifts, key = { "daily_" + (it["_bagItemId"]?.toString() ?: "") }) { gift ->
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                        Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            val giftId = gift["giftId"]?.toString().orEmpty()
                            val catalogGift = remember(giftId) { VibeCatalogDefaults.defaultGifts.firstOrNull { it.id == giftId } }
                            if (catalogGift != null) GiftCatalogArtwork(catalogGift, Modifier.size(58.dp))
                            else Icon(Icons.Filled.CardGiftcard, contentDescription = null, modifier = Modifier.size(42.dp))
                            Text(gift["giftName"]?.toString() ?: "Mystery Gift", style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
                            Text("Value: ${gift["coinValue"] ?: 0}", style = MaterialTheme.typography.bodySmall)
                            Text("Qty: ${gift["quantity"] ?: 1}", style = MaterialTheme.typography.bodySmall)
                            (gift["expiresAt"] as? com.google.firebase.Timestamp)?.let { expiry ->
                                val remainingDays = (((expiry.toDate().time - System.currentTimeMillis()).coerceAtLeast(0L)) / 86_400_000L) + 1L
                                Text("Expires in ${remainingDays} day(s)", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
        if (familyGifts.isNotEmpty()) {
            Text("Family Gift Bag", modifier = Modifier.padding(start = 16.dp, top = 8.dp), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.fillMaxWidth().heightIn(max = 240.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(familyGifts, key = { (it["familyId"]?.toString() ?: "") + "_" + (it["giftId"]?.toString() ?: "") }) { gift ->
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                        Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            val giftId = gift["giftId"]?.toString().orEmpty()
                            val catalogGift = remember(giftId) {
                                VibeCatalogDefaults.defaultGifts.firstOrNull { it.id == giftId }
                                    ?: VibeCatalogDefaults.defaultGifts.firstOrNull {
                                        it.name.equals(gift["giftName"]?.toString().orEmpty(), ignoreCase = true)
                                    }
                            }
                            if (catalogGift != null) {
                                GiftCatalogArtwork(catalogGift, Modifier.size(58.dp))
                            } else {
                                Icon(Icons.Filled.CardGiftcard, contentDescription = null, modifier = Modifier.size(42.dp))
                            }
                            Text(gift["giftName"]?.toString() ?: "Family Gift", style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
                            Text("Coins: ${gift["coinValue"] ?: 0}", style = MaterialTheme.typography.bodySmall)
                            Text("Qty: ${gift["quantity"] ?: 1}", style = MaterialTheme.typography.bodySmall)
                            Button(onClick = { loadBagRecipients(gift) }, modifier = Modifier.fillMaxWidth(), enabled = !sendingBagGift) { Text("Send") }
                        }
                    }
                }
            }
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (frames.isEmpty() && titles.isEmpty() && bubbles.isEmpty()) {
                item {
                    Text(
                        "Your Backpack is empty. Items you purchase will appear here.",
                        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
            items(frames, key = { "backpack_frame_${it.id}" }) { frame ->
                val equipped = profile.activeFrameId == frame.id
                val context = LocalContext.current
                val drawableName = frame.id.replace("uploaded_frame_", "yuna_frame_")
                val drawableId = if (drawableName.isNotEmpty()) context.resources.getIdentifier(drawableName, "drawable", context.packageName) else 0
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = Color(frame.colorArgb).copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, Color(frame.colorArgb).copy(alpha = 0.55f))
                ) {
                    Column(Modifier.fillMaxWidth().padding(7.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.fillMaxWidth().height(76.dp), contentAlignment = Alignment.Center) {
                            if (drawableId != 0) AsyncImage(model = drawableId, contentDescription = "Profile frame preview", modifier = Modifier.size(70.dp), contentScale = ContentScale.Fit)
                        }
                        Text("Profile Frame", style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center, maxLines = 2, minLines = 2)
                        Text("3-day cosmetic", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                        Button(onClick = { onEquip("FRAME", if (equipped) null else frame.id) }, modifier = Modifier.fillMaxWidth()) { Text(if (equipped) "Remove" else "Wear", maxLines = 1) }
                    }
                }
            }
            items(titles, key = { "backpack_title_${it.id}" }) { title ->
                val equipped = title.id in profile.equippedTitleIds
                val artwork = when (title.id) {
                    "boss" -> R.drawable.boss
                    "diamond_duchess" -> R.drawable.diamond_duchess
                    "elite_ruler" -> R.drawable.elite_ruler
                    "pk_king" -> R.drawable.pk_king
                    "pk_queen" -> R.drawable.pk_queen
                    "pure_love" -> R.drawable.pure_love
                    "royal_phantom" -> R.drawable.royal_phantom
                    "singer" -> R.drawable.singer
                    "super_rich" -> R.drawable.super_rich
                    "vibe_master" -> R.drawable.vibe_master
                    "vip_member" -> R.drawable.vip_member
                    else -> 0
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = Color(title.colorArgb).copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, Color(title.colorArgb).copy(alpha = 0.55f))
                ) {
                    Column(Modifier.fillMaxWidth().padding(7.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (artwork != 0) {
                            Image(painterResource(artwork), contentDescription = title.title, modifier = Modifier.fillMaxWidth().height(76.dp), contentScale = ContentScale.Fit)
                        } else {
                            Spacer(Modifier.fillMaxWidth().height(76.dp))
                        }
                        Text(title.title, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center, maxLines = 2, minLines = 2)
                        Text("3 days", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Button(onClick = { onEquip("TITLE", title.id) }, modifier = Modifier.fillMaxWidth()) { Text(if (equipped) "Remove" else "Wear", maxLines = 1) }
                    }
                }
            }
            items(bubbles, key = { "backpack_bubble_${it.id}" }) { bubble ->
                val equipped = profile.activeChatBubbleId == bubble.id
                val context = LocalContext.current
                val drawableName = when (bubble.id) {
                    "star_witch" -> "star_witch"
                    "fire_dragon" -> "fire_dragon"
                    "neon_diamonds" -> "neon_diamonds"
                    "cute_chick_kitty" -> "cute_chick"
                    "cyber_mecha" -> "cyber_mecha"
                    "steampunk_brass" -> "steampunck_brass"
                    else -> ""
                }
                val drawableId = context.resources.getIdentifier(drawableName, "drawable", context.packageName)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = Color(bubble.colorArgb).copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, Color(bubble.colorArgb).copy(alpha = 0.55f))
                ) {
                    Column(Modifier.fillMaxWidth().padding(7.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.fillMaxWidth().height(76.dp), contentAlignment = Alignment.Center) {
                            if (drawableId != 0) Image(painterResource(drawableId), contentDescription = bubble.title, modifier = Modifier.size(70.dp), contentScale = ContentScale.Fit)
                        }
                        Text(bubble.title, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center, maxLines = 2, minLines = 2)
                        Text("Chat Bubble", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                        Button(onClick = { onEquip("CHAT_BUBBLE", if (equipped) null else bubble.id) }, modifier = Modifier.fillMaxWidth()) { Text(if (equipped) "Remove" else "Wear", maxLines = 1) }
                    }
                }
            }
        }
    }
    bagError?.let { message -> AlertDialog(onDismissRequest = { bagError = null }, title = { Text("Family Gift Bag") }, text = { Text(message) }, confirmButton = { TextButton(onClick = { bagError = null }) { Text("OK") } }) }
    selectedBagGift?.let { gift -> AlertDialog(onDismissRequest = { if (!sendingBagGift) selectedBagGift = null }, title = { Text("Choose Family member") }, text = { Column { Text("Send ${gift["giftName"] ?: "gift"} without spending coins."); bagRecipients.forEach { member -> TextButton(onClick = { sendBagGift(gift, member) }, enabled = !sendingBagGift) { Text(member["username"]?.toString() ?: "Family member") } }; if (sendingBagGift) Text("Sending…") } }, confirmButton = { TextButton(onClick = { if (!sendingBagGift) selectedBagGift = null }) { Text("Close") } }) }
}