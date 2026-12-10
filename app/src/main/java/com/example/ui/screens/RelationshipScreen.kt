package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.FollowEdge
import com.example.ui.components.VibeAvatar
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.Timestamp
import com.google.firebase.firestore.ListenerRegistration
import java.security.MessageDigest
import java.util.Date

private data class RelationshipStyle(
    val title: String,
    val detail: String,
    val accent: Color,
    val symbol: Int,
    val backendType: String
)

private fun purchaseCoupleRing(
    firestore: FirebaseFirestore,
    userId: String,
    onSuccess: () -> Unit,
    onFailure: (String) -> Unit
) {
    val userRef = firestore.collection("users").document(userId)
    firestore.runTransaction { transaction ->
        val snapshot = transaction.get(userRef)
        val balance = snapshot.getLong("coinBalance") ?: 0L
        val owned = (snapshot.get("ownedRelationshipRingIds") as? List<*>)
            ?.filterIsInstance<String>().orEmpty()
        require(balance >= 10_000L) { "Not enough coins to buy this ring." }
        require("butterfly_love" !in owned) { "You already own this ring." }
        transaction.update(
            userRef,
            mapOf(
                "coinBalance" to balance - 10_000L,
                "ownedRelationshipRingIds" to (owned + "butterfly_love"),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        true
    }.addOnSuccessListener {
        onSuccess()
    }.addOnFailureListener { error ->
        onFailure(error.localizedMessage ?: "Ring purchase failed.")
    }
}

private fun sendRelationshipInviteFree(
    firestore: FirebaseFirestore,
    senderId: String,
    recipientId: String,
    tagType: String,
    ringId: String = "",
    proposalMessage: String = "",
    onSuccess: () -> Unit,
    onFailure: (String) -> Unit
) {
    if (senderId.isBlank() || recipientId.isBlank() || senderId == recipientId) {
        onFailure("This user cannot receive an invitation.")
        return
    }
    if (tagType !in setOf("COUPLE", "BRO", "BESTIE", "CONFIDANT")) {
        onFailure("Choose a valid relationship type.")
        return
    }
    if (tagType == "COUPLE" && ringId != "butterfly_love") {
        onFailure("Choose your owned Couple ring.")
        return
    }

    val pairId = MessageDigest.getInstance("SHA-256")
        .digest(listOf(senderId, recipientId).sorted().joinToString(":").toByteArray())
        .joinToString("") { "%02x".format(it) }
    val senderRef = firestore.collection("users").document(senderId)
    val recipientRef = firestore.collection("users").document(recipientId)
    val followingRef = senderRef.collection("following").document(recipientId)
    val pairRef = firestore.collection("relationship_pairs").document(pairId)
    val inviteRef = firestore.collection("relationship_invites").document(pairId)
    val proposalLimitRef = firestore.collection("relationship_proposal_limits").document(senderId)
    val senderLinkRef = firestore.collection("relationship_links").document(senderId)
    val recipientLinkRef = firestore.collection("relationship_links").document(recipientId)
    val notificationRef = firestore.collection("notifications").document()

    firestore.runTransaction { transaction ->
        val sender = transaction.get(senderRef)
        val recipient = transaction.get(recipientRef)
        val following = transaction.get(followingRef)
        val pair = transaction.get(pairRef)
        val proposalLimit = transaction.get(proposalLimitRef)
        val senderLink = transaction.get(senderLinkRef)
        val recipientLink = transaction.get(recipientLinkRef)

        require(sender.exists() && recipient.exists() &&
            sender.getString("accountStatus") == "ACTIVE" &&
            recipient.getString("accountStatus") == "ACTIVE") {
            "The selected user is unavailable."
        }
        require(following.exists()) { "You can invite only users you follow." }

        val lastProposalAt = proposalLimit.getTimestamp("sentAt")
        require(lastProposalAt == null ||
            lastProposalAt.toDate().time <= System.currentTimeMillis() - 24L * 60L * 60L * 1000L) {
            "You can send only one relationship proposal every 24 hours."
        }

        val pairStatus = pair.getString("tagStatus").orEmpty()
        require(pairStatus !in setOf("ACTIVE", "WAITING_FAMILIARITY", "PENDING")) {
            "A relationship invitation or active tag already exists with this user."
        }
        val cooldown = pair.getTimestamp("tagCooldownUntil")
        require(cooldown == null || cooldown.toDate().time <= System.currentTimeMillis()) {
            "You can invite this user again after the seven-day cooldown."
        }

        val required = if (tagType == "COUPLE") 10_000L else 5_000L
        val familiarity = pair.getLong("familiarityPoints") ?: 0L
        require(familiarity >= required) {
            "You need ${String.format("%,d", required)} familiarity for this relationship tag."
        }

        if (tagType == "COUPLE") {
            val owned = (sender.get("ownedRelationshipRingIds") as? List<*>)
                ?.filterIsInstance<String>().orEmpty()
            require(ringId in owned) { "Buy the selected Couple ring before proposing." }
            require(senderLink.getString("tagType") != "COUPLE" &&
                recipientLink.getString("tagType") != "COUPLE") {
                "Each user can have only one active Couple relationship tag."
            }
        }

        val senderName = (sender.getString("username") ?: "VibeUser").take(60)
        val recipientName = (recipient.getString("username") ?: "VibeUser").take(60)
        val senderAvatar = sender.getString("avatarUrl").orEmpty().take(2048)
        val recipientAvatar = recipient.getString("avatarUrl").orEmpty().take(2048)
        val inviteData = mutableMapOf<String, Any>(
            "pairId" to pairId,
            "inviterId" to senderId,
            "invitedTo" to recipientId,
            "inviterName" to senderName,
            "invitedName" to recipientName,
            "inviterAvatarUrl" to senderAvatar,
            "invitedAvatarUrl" to recipientAvatar,
            "tagType" to tagType,
            "status" to "PENDING",
            "notificationId" to notificationRef.id,
            "createdAt" to FieldValue.serverTimestamp(),
            "expiresAt" to Timestamp(Date(System.currentTimeMillis() + 48L * 60L * 60L * 1000L))
        )
        if (tagType == "COUPLE") {
            inviteData["ringId"] = ringId
            inviteData["ringName"] = "Butterfly Love"
            inviteData["proposalMessage"] = proposalMessage.trim().take(300)
                .ifBlank { "A little ring, a special promise. Will you be my partner? 💍" }
        }
        val body = if (tagType == "COUPLE") {
            "$senderName sent you a Couple proposal with Butterfly Love."
        } else {
            "$senderName invited you to become ${tagType.lowercase()}."
        }
        transaction.set(proposalLimitRef, mapOf(
            "senderId" to senderId,
            "recipientId" to recipientId,
            "tagType" to tagType,
            "inviteId" to pairId,
            "sentAt" to FieldValue.serverTimestamp()
        ))
        transaction.set(inviteRef, inviteData)
        transaction.set(notificationRef, mapOf(
            "recipientId" to recipientId,
            "senderId" to senderId,
            "senderName" to senderName,
            "type" to "RELATIONSHIP_INVITE",
            "title" to "Relationship invitation",
            "body" to body,
            "targetId" to pairId,
            "read" to false,
            "createdAt" to FieldValue.serverTimestamp()
        ))
        true
    }.addOnSuccessListener {
        onSuccess()
    }.addOnFailureListener { error ->
        onFailure(error.localizedMessage ?: "Could not send invitation.")
    }
}

private val relationshipStyles = listOf(
    RelationshipStyle("Couple", "A special bond shared by two partners.", Color(0xFF35C8F2), 0, "COUPLE"),
    RelationshipStyle("Bro", "A bold, steadfast bond with a shield crest.", Color(0xFF9B83FF), 1, "BRO"),
    RelationshipStyle("Bestie", "A radiant bond with an exclusive star crest.", Color(0xFFFF78B7), 3, "BESTIE"),
    RelationshipStyle("Confidant", "A trusted bond built on confidence.", Color(0xFF38D5AE), 2, "CONFIDANT")
)

@Composable
fun RelationshipScreen(
    currentUserId: String,
    followingList: List<FollowEdge>,
    onBack: () -> Unit
) {
    var statusMessage by remember { mutableStateOf("") }
    var ownedRing by remember { mutableStateOf(false) }
    var showRingPurchase by remember { mutableStateOf(false) }
    var showInviteFriends by remember { mutableStateOf(false) }
    var purchasingRing by remember { mutableStateOf(false) }
    var sendingTo by remember { mutableStateOf<String?>(null) }
    var loadedFriends by remember { mutableStateOf<Set<String>>(emptySet()) }
    var eligibleFriends by remember { mutableStateOf<Set<String>>(emptySet()) }
    val firestore = remember { FirebaseFirestore.getInstance() }

    DisposableEffect(currentUserId) {
        val registration = firestore.collection("users").document(currentUserId)
            .addSnapshotListener { snapshot, _ ->
                ownedRing = (snapshot?.get("ownedRelationshipRingIds") as? List<*>)
                    ?.filterIsInstance<String>()?.contains("butterfly_love") == true
            }
        onDispose { registration.remove() }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text("Relationship", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }

        Text("Rings", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(12.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFFFFF7FC),
            border = BorderStroke(1.dp, Color(0xFFE9B9D8))
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Image(
                        painter = painterResource(id = com.example.R.drawable.butterfly_love_ring),
                        contentDescription = "Relationship ring",
                        modifier = Modifier.size(width = 142.dp, height = 128.dp),
                        contentScale = ContentScale.Fit
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Ring", style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold, color = Color(0xFF6E2C83))
                        Text("10,000 Coins", style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFF8B5B19))
                        Text(if (ownedRing) "Owned" else "Not owned",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Button(
                    onClick = {
                        statusMessage = ""
                        if (ownedRing) {
                            loadedFriends = emptySet()
                            eligibleFriends = emptySet()
                            showInviteFriends = true
                        } else {
                            showRingPurchase = true
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !purchasingRing
                ) { Text("Invite") }
            }
        }
        if (statusMessage.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Text(statusMessage, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary)
        }
    }

    if (showRingPurchase) {
        AlertDialog(
            onDismissRequest = { if (!purchasingRing) showRingPurchase = false },
            title = { Text("Ring Required", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("You need to purchase a ring before sending an invitation.")
                    Image(
                        painter = painterResource(id = com.example.R.drawable.butterfly_love_ring),
                        contentDescription = "Relationship ring",
                        modifier = Modifier.size(120.dp).align(Alignment.CenterHorizontally),
                        contentScale = ContentScale.Fit
                    )
                    Text("10,000 Coins", fontWeight = FontWeight.Bold, color = Color(0xFF8B5B19))
                }
            },
            confirmButton = {
                Button(
                    enabled = !purchasingRing,
                    onClick = {
                        purchasingRing = true
                        purchaseCoupleRing(
                            firestore = firestore,
                            userId = currentUserId,
                            onSuccess = {
                                purchasingRing = false
                                ownedRing = true
                                showRingPurchase = false
                                statusMessage = "Ring purchased. Tap Invite to choose a friend."
                            },
                            onFailure = { message ->
                                purchasingRing = false
                                statusMessage = message
                            }
                        )
                    }
                ) { Text(if (purchasingRing) "Purchasing…" else "Buy Ring") }
            },
            dismissButton = {
                TextButton(onClick = { showRingPurchase = false }, enabled = !purchasingRing) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showInviteFriends) {
        AlertDialog(
            onDismissRequest = { if (sendingTo == null) showInviteFriends = false },
            title = { Text("Choose a Friend", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (followingList.isEmpty()) {
                        Text("You are not following anyone yet.")
                    } else {
                        followingList.forEach { storedPerson ->
                            val person = storedPerson.copy(
                                peerId = storedPerson.id.ifBlank { storedPerson.peerId }
                            )
                            if (person.peerId.isNotBlank() && person.peerId != currentUserId) {
                                RelationshipEligibleFriendRow(
                                    person = person,
                                    currentUserId = currentUserId,
                                    onEligibilityChanged = { isLoaded, isEligible ->
                                        loadedFriends = if (isLoaded) loadedFriends + person.peerId else loadedFriends
                                        eligibleFriends = if (isEligible) eligibleFriends + person.peerId
                                            else eligibleFriends - person.peerId
                                    },
                                    sending = sendingTo == person.peerId,
                                    onSend = {
                                        sendingTo = person.peerId
                                        sendRelationshipInviteFree(
                                            firestore = firestore,
                                            senderId = currentUserId,
                                            recipientId = person.peerId,
                                            tagType = "COUPLE",
                                            ringId = "butterfly_love",
                                            onSuccess = {
                                                sendingTo = null
                                                statusMessage = "Invitation sent."
                                                showInviteFriends = false
                                            },
                                            onFailure = { message ->
                                                sendingTo = null
                                                statusMessage = message
                                            }
                                        )
                                    }
                                )
                            }
                        }
                        if (loadedFriends.size < followingList.size.coerceAtLeast(1)) {
                            Text("Checking familiarity…", style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else if (eligibleFriends.isEmpty()) {
                            Text("You haven’t reached 10,000 familiarity with anyone yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showInviteFriends = false }, enabled = sendingTo == null) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun RelationshipEligibleFriendRow(
    person: FollowEdge,
    currentUserId: String,
    onEligibilityChanged: (Boolean, Boolean) -> Unit,
    sending: Boolean,
    onSend: () -> Unit
) {
    var peerName by remember(person.peerId) { mutableStateOf(person.peerName) }
    var peerAvatar by remember(person.peerId) { mutableStateOf(person.peerAvatarUrl) }
    var vibeId by remember(person.peerId) { mutableStateOf("") }
    var familiarity by remember(person.peerId, currentUserId) { mutableStateOf(0L) }
    var profileLoaded by remember(person.peerId) { mutableStateOf(false) }
    var pairLoaded by remember(person.peerId, currentUserId) { mutableStateOf(false) }
    var giftLoaded by remember(person.peerId, currentUserId) { mutableStateOf(false) }
    var giftFamiliarity by remember(person.peerId, currentUserId) { mutableStateOf(0L) }
    val db = remember { FirebaseFirestore.getInstance() }

    DisposableEffect(person.peerId, currentUserId) {
        val profileReg = db.collection("users").document(person.peerId)
            .addSnapshotListener { snap, _ ->
                peerName = snap?.getString("username").orEmpty().ifBlank { person.peerName }
                peerAvatar = snap?.getString("avatarUrl").orEmpty().ifBlank { person.peerAvatarUrl }
                vibeId = snap?.getString("vibeId").orEmpty()
                profileLoaded = true
            }
        val pairId = MessageDigest.getInstance("SHA-256")
            .digest(listOf(currentUserId, person.peerId).sorted().joinToString(":").toByteArray())
            .joinToString("") { "%02x".format(it) }
        val pairReg = db.collection("relationship_pairs").document(pairId)
            .addSnapshotListener { snap, _ ->
                familiarity = (snap?.getLong("familiarityPoints") ?: 0L).coerceAtLeast(0L)
                pairLoaded = true
            }
        val giftReg = db.collection("gift_transactions")
            .whereArrayContains("participantIds", currentUserId)
            .addSnapshotListener { snap, _ ->
                val coins = snap?.documents.orEmpty().filter { doc ->
                    (doc.getString("senderId") == currentUserId && doc.getString("recipientId") == person.peerId) ||
                        (doc.getString("senderId") == person.peerId && doc.getString("recipientId") == currentUserId)
                }.sumOf { (it.getLong("coinCost") ?: 0L).coerceAtLeast(0L) }
                giftFamiliarity = coins / 10L
                giftLoaded = true
            }
        onDispose {
            profileReg.remove()
            pairReg.remove()
            giftReg.remove()
        }
    }

    val totalFamiliarity = maxOf(familiarity, giftFamiliarity)
    val isEligible = totalFamiliarity >= 10_000L
    val isLoaded = profileLoaded && pairLoaded && giftLoaded
    androidx.compose.runtime.LaunchedEffect(isLoaded, isEligible) {
        onEligibilityChanged(isLoaded, isEligible)
    }

    if (isEligible) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Row(Modifier.padding(9.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                VibeAvatar(
                    avatarUrl = peerAvatar.ifBlank { "firestore-avatar://${person.peerId}" },
                    username = peerName.ifBlank { "Friend" },
                    size = 48.dp
                )
                Column(Modifier.weight(1f)) {
                    Text(peerName.ifBlank { "Friend" }, fontWeight = FontWeight.Bold,
                        maxLines = 1)
                    Text(if (vibeId.isNotBlank()) "ID: $vibeId" else "ID unavailable",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(onClick = onSend, enabled = !sending) {
                    Text(if (sending) "Sending…" else "Send Invitation")
                }
            }
        }
    }
}

@Composable
private fun RelationshipCustomMark(kind: Int, accent: Color, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "relationship-emblem")
    val rotation by transition.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "emblem-rotation"
    )
    val glow by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1700),
            repeatMode = RepeatMode.Reverse
        ),
        label = "emblem-glow"
    )
    Canvas(modifier.graphicsLayer {
        rotationZ = rotation
        scaleX = glow
        scaleY = glow
    }) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.065f, cap = StrokeCap.Round)
        drawCircle(accent.copy(alpha = 0.14f), radius = w * 0.47f, center = Offset(w / 2f, h / 2f))
        when (kind) {
            0 -> {
                drawCircle(accent, w * 0.22f, Offset(w * 0.38f, h * 0.48f), style = stroke)
                drawCircle(accent, w * 0.22f, Offset(w * 0.62f, h * 0.48f), style = stroke)
                drawLine(accent, Offset(w * 0.43f, h * 0.49f), Offset(w * 0.57f, h * 0.49f), w * 0.07f)
            }
            1 -> {
                val p = Path().apply {
                    moveTo(w * 0.5f, h * 0.17f)
                    lineTo(w * 0.79f, h * 0.29f)
                    lineTo(w * 0.73f, h * 0.65f)
                    lineTo(w * 0.5f, h * 0.84f)
                    lineTo(w * 0.27f, h * 0.65f)
                    lineTo(w * 0.21f, h * 0.29f)
                    close()
                }
                drawPath(p, accent, style = stroke)
                drawLine(accent, Offset(w * 0.37f, h * 0.49f), Offset(w * 0.63f, h * 0.49f), w * 0.07f)
            }
            2 -> {
                val p = Path().apply {
                    moveTo(w * 0.5f, h * 0.14f)
                    lineTo(w * 0.82f, h * 0.5f)
                    lineTo(w * 0.5f, h * 0.86f)
                    lineTo(w * 0.18f, h * 0.5f)
                    close()
                }
                drawPath(p, accent, style = stroke)
                drawLine(accent, Offset(w * 0.5f, h * 0.28f), Offset(w * 0.5f, h * 0.72f), w * 0.045f)
                drawLine(accent, Offset(w * 0.32f, h * 0.5f), Offset(w * 0.68f, h * 0.5f), w * 0.045f)
            }
            else -> {
                val p = Path()
                for (i in 0 until 10) {
                    val angle = Math.PI * i / 5.0 - Math.PI / 2.0
                    val radius = if (i % 2 == 0) w * 0.32f else w * 0.14f
                    val x = w / 2f + kotlin.math.cos(angle).toFloat() * radius
                    val y = h / 2f + kotlin.math.sin(angle).toFloat() * radius
                    if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                }
                p.close()
                drawPath(p, accent, style = stroke)
                drawCircle(accent, w * 0.045f, Offset(w / 2f, h / 2f))
            }
        }
    }
}
