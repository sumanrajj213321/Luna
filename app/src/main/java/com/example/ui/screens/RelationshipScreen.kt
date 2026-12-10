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
    var sendingTo by remember { mutableStateOf<String?>(null) }
    var selectedRelationship by remember { mutableStateOf("COUPLE") }
    var ownedRingIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showRingDialogFor by remember { mutableStateOf<FollowEdge?>(null) }
    var selectedRingId by remember { mutableStateOf("") }
    var proposalMessage by remember { mutableStateOf("") }
    var sendingProposal by remember { mutableStateOf(false) }
    var purchasingRing by remember { mutableStateOf(false) }
    val firestore = remember { FirebaseFirestore.getInstance() }
    DisposableEffect(currentUserId) {
        val registration = firestore.collection("users").document(currentUserId)
            .addSnapshotListener { snapshot, _ ->
                ownedRingIds = (snapshot?.get("ownedRelationshipRingIds") as? List<*>)
                    ?.filterIsInstance<String>()?.toSet().orEmpty()
            }
        onDispose { registration.remove() }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text("Relationship", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
        Text(
            "You can invite only people you already follow. Search by Vibe ID is not available here.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            relationshipStyles.forEach { style ->
                val selected = selectedRelationship == style.backendType
                Surface(
                    modifier = Modifier.weight(1f).clickable { selectedRelationship = style.backendType },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) style.accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, if (selected) style.accent else Color.Transparent)
                ) {
                    Text(
                        style.title,
                        modifier = Modifier.padding(horizontal = 3.dp, vertical = 11.dp),
                        color = if (selected) style.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Text("People you follow", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        if (followingList.isEmpty()) {
            Spacer(Modifier.height(12.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    "You are not following anyone yet. Follow a user first to send a relationship invitation.",
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            followingList.forEach { storedPerson ->
                // Older follow documents may rely on the document ID and omit peerId.
                // The follow document ID is the followed user's UID.
                val person = storedPerson.copy(
                    peerId = storedPerson.id.ifBlank { storedPerson.peerId }
                )
                RelationshipFollowingCard(
                    person = person,
                    currentUserId = currentUserId,
                    sending = sendingTo == person.peerId,
                    selectedTag = selectedRelationship,
                    onInvite = { tagType ->
                        if (tagType == "COUPLE") {
                            selectedRingId = ownedRingIds.firstOrNull().orEmpty()
                            proposalMessage = "A little ring, a special promise. Will you be my partner? 💍"
                            showRingDialogFor = person
                        } else if (person.peerId.isBlank() || person.peerId == currentUserId) {
                            statusMessage = "This user cannot receive an invitation."
                        } else {
                            sendingTo = person.peerId
                            statusMessage = ""
                            sendRelationshipInviteFree(
                                firestore = firestore,
                                senderId = currentUserId,
                                recipientId = person.peerId,
                                tagType = tagType,
                                onSuccess = {
                                    sendingTo = null
                                    statusMessage = "Invitation sent to ${person.peerName.ifBlank { "this user" }}."
                                },
                                onFailure = { message ->
                                    sendingTo = null
                                    statusMessage = message
                                }
                            )
                        }
                    }
                )
            }
        }
        if (statusMessage.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(statusMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(16.dp))
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xFFFFE4F0),
                modifier = Modifier.size(38.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Favorite,
                    contentDescription = "Relationship categories",
                    tint = Color(0xFFE34D91),
                    modifier = Modifier.padding(9.dp)
                )
            }
            Column {
                Text(
                    "Relationship Categories",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF39264F)
                )
                Text(
                    "Choose the bond you want to build",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Diamond,
                contentDescription = null,
                tint = Color(0xFFB77A32),
                modifier = Modifier.size(28.dp)
            )
            Text(
                "Rings",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF39264F)
            )
        }
        Spacer(Modifier.height(10.dp))
        Surface(
            modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp),
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFFFFF7FC),
            border = BorderStroke(1.dp, Color(0xFFE9B9D8))
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(id = com.example.R.drawable.butterfly_love_ring),
                    contentDescription = "Butterfly Love couple ring",
                    modifier = Modifier.size(width = 148.dp, height = 132.dp),
                    contentScale = ContentScale.Fit
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Butterfly Love",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF6E2C83)
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFFFFE9D2)
                    ) {
                        Text(
                            "10,000 Coins",
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF8B5B19)
                        )
                    }
                    Button(
                        onClick = {
                            if (!purchasingRing && !ownedRingIds.contains("butterfly_love")) {
                                purchasingRing = true
                                statusMessage = ""
                                purchaseCoupleRing(
                                    firestore = firestore,
                                    userId = currentUserId,
                                    onSuccess = {
                                        purchasingRing = false
                                        ownedRingIds = ownedRingIds + "butterfly_love"
                                        selectedRingId = "butterfly_love"
                                        statusMessage = "Butterfly Love ring added to your collection."
                                    },
                                    onFailure = { message ->
                                        purchasingRing = false
                                        statusMessage = message
                                    }
                                )
                            }
                        },
                        enabled = !purchasingRing && !ownedRingIds.contains("butterfly_love")
                    ) {
                        Text(when {
                            purchasingRing -> "Purchasing…"
                            ownedRingIds.contains("butterfly_love") -> "Owned"
                            else -> "Buy Ring"
                        })
                    }
                }
            }
        }
    }
    val proposalRecipient = showRingDialogFor
    if (proposalRecipient != null) {
        AlertDialog(
            onDismissRequest = { if (!sendingProposal) showRingDialogFor = null },
            title = { Text("Choose a Couple Ring", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (ownedRingIds.isEmpty()) {
                        Text("You don't own a Couple ring yet. You must purchase one before you can send an invitation.")
                        Image(
                            painter = painterResource(id = com.example.R.drawable.butterfly_love_ring),
                            contentDescription = "Butterfly Love ring",
                            modifier = Modifier.size(112.dp).align(Alignment.CenterHorizontally),
                            contentScale = ContentScale.Fit
                        )
                        Text("Butterfly Love • 10,000 Coins", fontWeight = FontWeight.Bold, color = Color(0xFF8B5B19))
                        Button(
                            onClick = {
                                if (!purchasingRing) {
                                    purchasingRing = true
                                    purchaseCoupleRing(
                                        firestore = firestore,
                                        userId = currentUserId,
                                        onSuccess = {
                                            purchasingRing = false
                                            ownedRingIds = ownedRingIds + "butterfly_love"
                                            selectedRingId = "butterfly_love"
                                            statusMessage = "Ring purchased. Butterfly Love is selected for your proposal."
                                        },
                                        onFailure = { message ->
                                            purchasingRing = false
                                            statusMessage = message
                                        }
                                    )
                                }
                            },
                            enabled = !purchasingRing,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(if (purchasingRing) "Purchasing…" else "Buy Ring – 10,000 Coins") }
                    } else {
                        Text("Select one ring to propose to " + proposalRecipient.peerName.ifBlank { "this user" } + ".")
                        ownedRingIds.forEach { ringId ->
                            Surface(
                                modifier = Modifier.fillMaxWidth().clickable { selectedRingId = ringId },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selectedRingId == ringId) Color(0xFFFFE8F2) else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, if (selectedRingId == ringId) Color(0xFFE66BA5) else Color.Transparent)
                            ) {
                                Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Image(
                                        painter = painterResource(id = com.example.R.drawable.butterfly_love_ring),
                                        contentDescription = "Butterfly Love ring",
                                        modifier = Modifier.size(76.dp),
                                        contentScale = ContentScale.Fit
                                    )
                                    Column(Modifier.weight(1f)) {
                                        Text("Butterfly Love", fontWeight = FontWeight.Bold)
                                        Text("Owned • Ready to propose", style = MaterialTheme.typography.labelSmall)
                                    }
                                    Text(if (selectedRingId == ringId) "✓" else "○", color = Color(0xFFE66BA5))
                                }
                            }
                        }
                        OutlinedTextField(
                            value = proposalMessage,
                            onValueChange = { proposalMessage = it.take(300) },
                            label = { Text("Your proposal message") },
                            placeholder = { Text("Write something special…") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2,
                            maxLines = 4
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !sendingProposal && selectedRingId.isNotBlank() && ownedRingIds.contains(selectedRingId),
                    onClick = {
                        sendingProposal = true
                        sendRelationshipInviteFree(
                            firestore = firestore,
                            senderId = currentUserId,
                            recipientId = proposalRecipient.peerId,
                            tagType = "COUPLE",
                            ringId = selectedRingId,
                            proposalMessage = proposalMessage,
                            onSuccess = {
                                sendingProposal = false
                                statusMessage = "Couple proposal sent with your selected ring."
                                showRingDialogFor = null
                            },
                            onFailure = { message ->
                                sendingProposal = false
                                statusMessage = message
                            }
                        )
                    }
                ) { Text(if (sendingProposal) "Sending…" else "Send Proposal") }
            },
            dismissButton = {
                TextButton(onClick = { showRingDialogFor = null }, enabled = !sendingProposal) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun RelationshipFollowingCard(
    person: FollowEdge,
    currentUserId: String,
    sending: Boolean,
    selectedTag: String,
    onInvite: (String) -> Unit
) {
    var serverFamiliarity by remember(person.peerId, currentUserId) { mutableStateOf(0) }
    var giftHistoryFamiliarity by remember(person.peerId, currentUserId) { mutableStateOf(0) }
    var pairStatus by remember(person.peerId, currentUserId) { mutableStateOf("NONE") }
    var resolvedPeerName by remember(person.peerId) { mutableStateOf(person.peerName) }
    val familiarity = maxOf(serverFamiliarity, giftHistoryFamiliarity)
    val requiredFamiliarity = if (selectedTag == "COUPLE") 10_000 else 5_000
    DisposableEffect(person.peerId) {
        val profileRegistration = FirebaseFirestore.getInstance()
            .collection("users").document(person.peerId)
            .addSnapshotListener { snapshot, _ ->
                val latestName = snapshot?.getString("username").orEmpty()
                if (latestName.isNotBlank()) resolvedPeerName = latestName
            }
        onDispose { profileRegistration.remove() }
    }
    DisposableEffect(person.peerId, currentUserId) {
        val pairId = MessageDigest.getInstance("SHA-256")
            .digest(listOf(currentUserId, person.peerId).sorted().joinToString(":").toByteArray())
            .joinToString("") { "%02x".format(it) }
        val db = FirebaseFirestore.getInstance()
        val pairRegistration: ListenerRegistration = db
            .collection("relationship_pairs").document(pairId)
            .addSnapshotListener { snapshot, _ ->
                serverFamiliarity = (snapshot?.getLong("familiarityPoints") ?: 0L)
                    .coerceAtLeast(0L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                pairStatus = snapshot?.getString("tagStatus") ?: "NONE"
            }
        // Read successful gift transactions for an immediate progress projection.
        // The trusted worker later persists the same total and activates eligible tags.
        val giftsRegistration: ListenerRegistration = db
            .collection("gift_transactions")
            .whereArrayContains("participantIds", currentUserId)
            .addSnapshotListener { snapshot, _ ->
                val totalCoins = snapshot?.documents
                    ?.asSequence()
                    ?.filter { doc ->
                        val senderId = doc.getString("senderId")
                        val recipientId = doc.getString("recipientId")
                        (senderId == currentUserId && recipientId == person.peerId) ||
                            (senderId == person.peerId && recipientId == currentUserId)
                    }
                    ?.sumOf { doc -> (doc.getLong("coinCost") ?: 0L).coerceAtLeast(0L) }
                    ?: 0L
                giftHistoryFamiliarity = (totalCoins / 10L)
                    .coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
            }
        onDispose {
            pairRegistration.remove()
            giftsRegistration.remove()
        }
    }
    val nextLevel = listOf(10000, 30000, 60000, 100000, 150000, 220000, 300000, 400000, 550000, 750000)
        .firstOrNull { familiarity < it } ?: 750000
    val currentLevel = listOf(10000, 30000, 60000, 100000, 150000, 220000, 300000, 400000, 550000, 750000)
        .count { familiarity >= it }
    val selected = relationshipStyles.first { it.backendType == selectedTag }
    Surface(
        modifier = Modifier.fillMaxWidth().padding(top = 9.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, selected.accent.copy(alpha = 0.45f))
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(resolvedPeerName.ifBlank { person.peerName }.ifBlank { "VibePlay user" }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text("Following", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                when (pairStatus) {
                    "ACTIVE" -> "Relationship active • $familiarity familiarity • Level ${currentLevel.coerceAtLeast(1)}"
                    "WAITING_FAMILIARITY" -> "Accepted • ${familiarity.coerceAtMost(requiredFamiliarity)}/$requiredFamiliarity familiarity to unlock"
                    "PENDING" -> "Invitation pending • $familiarity familiarity"
                    "BROKEN" -> "Tag ended • $familiarity total familiarity"
                    else -> "Familiarity: $familiarity • ${requiredFamiliarity} needed for ${selected.title}"
                },
                modifier = Modifier.padding(top = 4.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(Modifier.weight(1f)) {
                    Text(selected.title, color = selected.accent, fontWeight = FontWeight.Bold)
                    Text(
                        if (selectedTag == "COUPLE") "Ring required" else "Token required",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                Button(onClick = { onInvite(selectedTag) }, enabled = !sending && familiarity >= requiredFamiliarity) {
                    Text(if (sending) "Sending…" else "Invite")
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
