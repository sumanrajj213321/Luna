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
import androidx.compose.material.icons.filled.CheckCircle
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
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

private data class ActiveRelationshipInfo(
    val partnerId: String,
    val partnerName: String,
    val partnerAvatarUrl: String,
    val tagType: String,
    val ringName: String,
    val familiarityPoints: Long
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
    if (tagType !in setOf("BRO", "BESTIE", "CONFIDANT")) {
        onFailure("Couple invitations are temporarily unavailable. Choose Bro, Bestie or Confidant.")
        return
    }

    // Spark/free-tier path: write the invite, notification and 24-hour proposal
    // limit atomically through Firestore rules. No Cloud Function deployment/billing.
    val pairId = MessageDigest.getInstance("SHA-256")
        .digest(listOf(senderId, recipientId).sorted().joinToString(":").toByteArray())
        .joinToString("") { "%02x".format(it) }
    // Each tag has its own invitation document, so a pending Bestie invite
    // does not block a separate Confidant or Bro invite for the same friend.
    val inviteId = MessageDigest.getInstance("SHA-256")
        .digest((pairId + ":" + tagType).toByteArray())
        .joinToString("") { "%02x".format(it) }
    val senderRef = firestore.collection("users").document(senderId)
    val recipientRef = firestore.collection("users").document(recipientId)
    val pairRef = firestore.collection("relationship_pairs").document(pairId)
    val inviteRef = firestore.collection("relationship_invites").document(inviteId)
    val proposalLimitRef = firestore.collection("relationship_proposal_limits").document(senderId)
    // Unique per attempt while satisfying the 64-character lowercase-hex notification rule.
    val notificationId = MessageDigest.getInstance("SHA-256")
        .digest((inviteId + ":" + System.currentTimeMillis().toString()).toByteArray())
        .joinToString("") { "%02x".format(it) }
    val notificationRef = firestore.collection("notifications").document(notificationId)
    val sentNotificationId = MessageDigest.getInstance("SHA-256")
        .digest((notificationId + ":sender-sent").toByteArray())
        .joinToString("") { "%02x".format(it) }
    val sentNotificationRef = firestore.collection("notifications").document(sentNotificationId)

    firestore.runTransaction { transaction ->
        val sender = transaction.get(senderRef)
        val recipient = transaction.get(recipientRef)
        val pair = transaction.get(pairRef)
        val following = transaction.get(senderRef.collection("following").document(recipientId))
        // The deterministic invite document already prevents duplicate active tags.
        // Avoid an extra relationship_tag_pairs read here: legacy tag records can
        // have older participant metadata and must not block a new invite attempt.
        val existingInvite = transaction.get(inviteRef)
        val proposalLimit = transaction.get(proposalLimitRef)

        require(sender.exists() && recipient.exists()) { "The selected user is unavailable." }
        require(following.exists()) {
            "Follow this user before sending a relationship invitation."
        }
        val senderStatus = sender.getString("accountStatus")
        val recipientStatus = recipient.getString("accountStatus")
        require(senderStatus.isNullOrBlank() || senderStatus == "ACTIVE") { "Your account is unavailable." }
        require(recipientStatus.isNullOrBlank() || recipientStatus == "ACTIVE") { "The selected user is unavailable." }
        val familiarity = pair.getLong("familiarityPoints") ?: 0L
        val required = if (tagType == "COUPLE") 10_000L else 5_000L
        require(familiarity >= required) {
            "You need ${String.format("%,d", required)} familiarity for this relationship tag."
        }
        if (existingInvite.exists()) {
            val previousStatus = existingInvite.getString("status").orEmpty()
            val previousExpiry = existingInvite.getTimestamp("expiresAt")
            require(previousStatus == "REJECTED" ||
                (previousStatus == "PENDING" && previousExpiry != null &&
                    previousExpiry.toDate().time <= System.currentTimeMillis())) {
                "You already have an invitation for this tag with this friend."
            }
        }
        val previousSentAt = proposalLimit.getTimestamp("sentAt")
        require(previousSentAt == null ||
            previousSentAt.toDate().time <= System.currentTimeMillis() - 24L * 60L * 60L * 1000L) {
            "You can send one relationship invitation every 24 hours."
        }
        val senderName = sender.getString("username").orEmpty().ifBlank { "VibeUser" }.take(60)
        val recipientName = recipient.getString("username").orEmpty().ifBlank { "VibeUser" }.take(60)
        val senderAvatar = sender.getString("avatarUrl").orEmpty().take(2048)
        val recipientAvatar = recipient.getString("avatarUrl").orEmpty().take(2048)
        val ownedRings = (sender.get("ownedRelationshipRingIds") as? List<*>)
            ?.filterIsInstance<String>().orEmpty()
        if (tagType == "COUPLE") {
            require(ringId in ownedRings) { "Buy the selected Couple ring before proposing." }
        }
        val now = Timestamp.now()
        val invite = hashMapOf<String, Any>(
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
            "expiresAt" to Timestamp(Date(now.toDate().time + 48L * 60L * 60L * 1000L))
        )
        invite["proposalMessage"] = proposalMessage.trim().take(300).ifBlank {
            when (tagType) {
                "CONFIDANT" -> "Would you like to be my Confidant?"
                "BESTIE" -> "Would you like to be my Bestie?"
                "BRO" -> "Would you like to be my Bro?"
                else -> "A little ring, a special promise. Will you be my partner? 💍"
            }
        }
        if (tagType == "COUPLE") {
            invite["ringId"] = ringId
            invite["ringName"] = if (ringId == "butterfly_love") "Butterfly Love" else "Couple Ring"
        }

        transaction.set(inviteRef, invite)
        transaction.set(notificationRef, mapOf(
            "recipientId" to recipientId,
            "senderId" to senderId,
            "senderName" to senderName,
            "type" to "RELATIONSHIP_INVITE",
            "title" to "Relationship invitation",
            "body" to if (tagType == "COUPLE")
                "$senderName sent you a Couple proposal with Butterfly Love."
            else "$senderName invited you to create a $tagType relationship tag.",
            "targetId" to inviteId,
            "read" to false,
            "createdAt" to FieldValue.serverTimestamp()
        ))
        transaction.set(proposalLimitRef, mapOf(
            "senderId" to senderId,
            "recipientId" to recipientId,
            "tagType" to tagType,
            "inviteId" to inviteId,
            "sentAt" to FieldValue.serverTimestamp()
        ))
        // Sender receives a read-only "sent" inbox item; only the recipient
        // receives the actionable RELATIONSHIP_INVITE notification above.
        transaction.set(sentNotificationRef, mapOf(
            "recipientId" to senderId,
            "senderId" to senderId,
            "senderName" to senderName,
            "type" to "RELATIONSHIP_INVITE_SENT",
            "title" to "${tagType.lowercase().replaceFirstChar { it.uppercase() }} invitation sent",
            "body" to "You sent $recipientName a ${tagType.lowercase().replaceFirstChar { it.uppercase() }} invitation.",
            "targetId" to inviteId,
            "read" to false,
            "createdAt" to FieldValue.serverTimestamp()
        ))
        true
    }.addOnSuccessListener {
        onSuccess()
    }.addOnFailureListener { error ->
        val firestoreError = error as? com.google.firebase.firestore.FirebaseFirestoreException
        val code = firestoreError?.code?.name ?: error.javaClass.simpleName
        val detail = error.localizedMessage?.takeIf { it.isNotBlank() } ?: "No additional details."
        onFailure("Invitation failed [$code]: $detail")
    }
}

private val relationshipStyles = listOf(
    RelationshipStyle("Confidant", "A trusted bond built on confidence.", Color(0xFF38D5AE), 2, "CONFIDANT"),
    RelationshipStyle("Bestie", "A radiant bond with an exclusive star crest.", Color(0xFFFF78B7), 3, "BESTIE"),
    RelationshipStyle("Bro", "A bold, steadfast bond with a shield crest.", Color(0xFF9B83FF), 1, "BRO"),
    RelationshipStyle("Couple", "A special bond shared by two partners.", Color(0xFF35C8F2), 0, "COUPLE")
)

@Composable
fun RelationshipScreen(
    currentUserId: String,
    followingList: List<FollowEdge>,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var statusMessage by remember { mutableStateOf("") }
    var selectedTagType by remember { mutableStateOf("CONFIDANT") }
    val selectedTagLabel = relationshipStyles.first { it.backendType == selectedTagType }.title
    var ownedRing by remember { mutableStateOf(false) }
    var showRingPurchase by remember { mutableStateOf(false) }
    var showInviteFriends by remember { mutableStateOf(false) }
    var showProposalComposer by remember { mutableStateOf(false) }
    var selectedFriend by remember { mutableStateOf<FollowEdge?>(null) }
    var selectedRingId by remember { mutableStateOf("butterfly_love") }
    var proposalMessage by remember { mutableStateOf("") }
    var purchasingRing by remember { mutableStateOf(false) }
    var sendingTo by remember { mutableStateOf<String?>(null) }
    var loadedFriends by remember { mutableStateOf<Set<String>>(emptySet()) }
    var eligibleFriends by remember { mutableStateOf<Set<String>>(emptySet()) }
    var activeRelationships by remember(currentUserId) { mutableStateOf<List<ActiveRelationshipInfo>>(emptyList()) }
    val firestore = remember(context) {
        FirebaseFirestore.getInstance(context.applicationContext.getString(R.string.firestore_database_id))
    }
    val candidateFriends = remember(followingList, currentUserId) {
        followingList.map { edge ->
            edge.copy(peerId = edge.id.ifBlank { edge.peerId })
        }.filter { it.peerId.isNotBlank() && it.peerId != currentUserId }
    }

    DisposableEffect(currentUserId) {
        val registration = firestore.collection("users").document(currentUserId)
            .addSnapshotListener { snapshot, _ ->
                ownedRing = (snapshot?.get("ownedRelationshipRingIds") as? List<*>)
                    ?.filterIsInstance<String>()?.contains("butterfly_love") == true
            }
        onDispose { registration.remove() }
    }

    DisposableEffect(currentUserId) {
        val tagsRegistration = firestore.collection("relationship_public_tags")
            .addSnapshotListener { tagsSnapshot, tagsError ->
                if (tagsError != null) {
                    activeRelationships = emptyList()
                } else {
                    val tags = tagsSnapshot?.documents.orEmpty().filter { tag ->
                        val ids = (tag.get("userIds") as? List<*>)?.filterIsInstance<String>().orEmpty()
                        ids.size == 2 && currentUserId in ids &&
                            (tag.getString("status") == null || tag.getString("status") == "ACTIVE") &&
                            tag.getString("tagType") in setOf("COUPLE", "BRO", "BESTIE", "CONFIDANT")
                    }
                    // Avoid a second relationship_pairs collection query during page load.
                    // The active tag document stores the activation familiarity itself.
                    activeRelationships = emptyList()
                    tags.forEach { tag ->
                        val ids = (tag.get("userIds") as? List<*>)?.filterIsInstance<String>().orEmpty()
                        val partnerId = ids.firstOrNull { it != currentUserId } ?: return@forEach
                        firestore.collection("users").document(partnerId).get()
                            .addOnSuccessListener { partner ->
                                if (partner.exists()) {
                                    val info = ActiveRelationshipInfo(
                                        partnerId,
                                        partner.getString("username").orEmpty().ifBlank { "VibePlay user" },
                                        partner.getString("avatarUrl").orEmpty(),
                                        tag.getString("tagType").orEmpty(),
                                        tag.getString("ringName").orEmpty(),
                                        tag.getLong("activatedAtFamiliarity") ?: 0L
                                    )
                                    activeRelationships = (activeRelationships.filterNot {
                                        it.partnerId == partnerId && it.tagType == info.tagType
                                    } + info).sortedBy { if (it.tagType == "COUPLE") 0 else 1 }
                                }
                            }
                            .addOnFailureListener {
                                // Stale or unavailable partner profiles must not block this screen.
                            }
                    }
                }
            }
        onDispose { tagsRegistration.remove() }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text("BFF Space", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFFFFF0F7),
            border = BorderStroke(1.dp, Color(0xFFE8B7D2))
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("✦  BFF TAGS", color = Color(0xFF7C3AED),
                    style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold)
                Text("Your people, your bonds", color = Color(0xFF2D2438),
                    style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                Text("Choose one of four tags. Bro, Bestie and Confidant invitations are available now; Couple is coming later.",
                    color = Color(0xFF6E657A), style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    relationshipStyles.forEach { style ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selectedTagType == style.backendType) style.accent.copy(alpha = 0.24f) else style.accent.copy(alpha = 0.08f),
                            border = BorderStroke(if (selectedTagType == style.backendType) 2.dp else 1.dp, style.accent.copy(alpha = 0.75f)),
                            modifier = Modifier.weight(1f).clickable {
                                if (style.backendType == "COUPLE") {
                                    statusMessage = "Couple tag is temporarily unavailable. Bro, Bestie and Confidant invitations are enabled."
                                } else {
                                    selectedTagType = style.backendType
                                    statusMessage = ""
                                }
                            }
                        ) {
                            Column(Modifier.padding(vertical = 9.dp, horizontal = 3.dp),
                                horizontalAlignment = Alignment.CenterHorizontally) {
                                RelationshipCustomMark(style.symbol, style.accent, Modifier.size(30.dp))
                                Text(style.title, color = Color(0xFF49364E),
                                    style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
        if (activeRelationships.isNotEmpty()) {
            Spacer(Modifier.height(18.dp))
            Text("Your Relationships", style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold, color = Color(0xFF2D2438))
            Spacer(Modifier.height(10.dp))
            activeRelationships.forEach { relationship ->
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFFFFF5FA),
                    border = BorderStroke(1.dp, Color(0xFFE9B9D8))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        VibeAvatar(
                            avatarUrl = relationship.partnerAvatarUrl.ifBlank { "firestore-avatar://${relationship.partnerId}" },
                            username = relationship.partnerName.ifBlank { "Partner" },
                            size = 58.dp
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(relationship.partnerName.ifBlank { "Partner" },
                                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                                color = Color(0xFF2D2438))
                            Text(
                                if (relationship.tagType == "COUPLE")
                                    "Couple • ${relationship.ringName.ifBlank { "Butterfly Love" }}"
                                else relationship.tagType.lowercase().replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFC95B8A), fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Familiarity: ${relationship.familiarityPoints}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF6E657A)
                            )
                        }
                        if (relationship.tagType == "COUPLE") {
                            Image(
                                painter = painterResource(id = com.example.R.drawable.butterfly_love_ring),
                                contentDescription = "Equipped Couple ring",
                                modifier = Modifier.size(54.dp),
                                contentScale = ContentScale.Fit
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        if (selectedTagType == "COUPLE") Text("Couple Ring", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
        if (selectedTagType == "COUPLE") Spacer(Modifier.height(12.dp))
        if (selectedTagType != "COUPLE") Button(onClick = { statusMessage = ""; loadedFriends = emptySet(); eligibleFriends = emptySet(); showInviteFriends = true }, modifier = Modifier.fillMaxWidth()) { Text("Invite " + selectedTagLabel) }
        if (selectedTagType == "COUPLE") Surface(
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
                        if (selectedTagType != "COUPLE" || ownedRing) {
                            loadedFriends = emptySet()
                            eligibleFriends = emptySet()
                            showInviteFriends = true
                        } else {
                            showRingPurchase = true
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !purchasingRing && (selectedTagType != "COUPLE" || activeRelationships.none { it.tagType == "COUPLE" })
                ) {
                    Text(if (selectedTagType == "COUPLE" && activeRelationships.any { it.tagType == "COUPLE" }) "Couple Active" else "Invite " + selectedTagLabel)
                }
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
                    if (candidateFriends.isEmpty()) {
                        Text("You are not following anyone yet.")
                    } else {
                        candidateFriends.forEach { person ->
                                RelationshipEligibleFriendRow(
                                    person = person,
                                    currentUserId = currentUserId,
                                    requiredPoints = if (selectedTagType == "COUPLE") 10_000L else 5_000L,
                                    onEligibilityChanged = { isLoaded, isEligible ->
                                        loadedFriends = if (isLoaded) loadedFriends + person.peerId else loadedFriends
                                        eligibleFriends = if (isEligible) eligibleFriends + person.peerId
                                            else eligibleFriends - person.peerId
                                    },
                                    sending = sendingTo == person.peerId,
                                    onSend = {
                                        selectedFriend = person
                                        selectedRingId = "butterfly_love"
                                        proposalMessage = ""
                                        showInviteFriends = false
                                        showProposalComposer = true
                                    }
                                )
                        }
                        if (loadedFriends.size < candidateFriends.size) {
                            Text("Checking familiarity…", style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else if (eligibleFriends.isEmpty()) {
                            Text("You need 5,000 familiarity (10,000 for Couple) with a friend to send this tag.",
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
    if (showProposalComposer && selectedFriend != null) {
        AlertDialog(
            onDismissRequest = { if (sendingTo == null) showProposalComposer = false },
            title = { Text("Send " + selectedTagLabel + " Tag", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("To: ${selectedFriend?.peerName?.ifBlank { "Friend" } ?: "Friend"}")
                    if (selectedTagType == "COUPLE") Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFFFFF3F8),
                        border = BorderStroke(1.dp, Color(0xFFE9B9D8)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(id = com.example.R.drawable.butterfly_love_ring),
                                contentDescription = "Butterfly Love ring",
                                modifier = Modifier.size(86.dp),
                                contentScale = ContentScale.Fit
                            )
                            Column(Modifier.weight(1f)) {
                                Text("Butterfly Love", fontWeight = FontWeight.Bold, color = Color(0xFF713A79))
                                Text("Included with this proposal", color = Color(0xFF8B5B19),
                                    style = MaterialTheme.typography.labelSmall)
                            }
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Included ring",
                                tint = Color(0xFFC95B8A)
                            )
                        }
                    }
                    Text("Choose a message", fontWeight = FontWeight.Bold)
                    OutlinedButton(
                        onClick = {
                            proposalMessage = when (selectedTagType) {
                                "CONFIDANT" -> "Would you like to be my Confidant?"
                                "BESTIE" -> "Would you like to be my Bestie?"
                                "BRO" -> "Would you like to be my Bro?"
                                else -> "A little ring, a special promise. Will you be my partner? 💍"
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Use suggested message") }
                    OutlinedTextField(
                        value = proposalMessage,
                        onValueChange = { proposalMessage = it.take(300) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Custom message (optional)") },
                        placeholder = { Text("Write something from your heart…") },
                        supportingText = { Text("${proposalMessage.length}/300") },
                        minLines = 2,
                        maxLines = 4
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = sendingTo == null && (selectedTagType != "COUPLE" || (ownedRing && selectedRingId == "butterfly_love")),
                    onClick = {
                        val friendId = selectedFriend?.peerId ?: return@Button
                        sendingTo = friendId
                        sendRelationshipInviteFree(
                            firestore = firestore,
                            senderId = currentUserId,
                            recipientId = friendId,
                            tagType = selectedTagType,
                            ringId = if (selectedTagType == "COUPLE") selectedRingId else "",
                            proposalMessage = proposalMessage,
                            onSuccess = {
                                sendingTo = null
                                showProposalComposer = false
                                selectedFriend = null
                                statusMessage = selectedTagLabel + " tag invitation sent."
                            },
                            onFailure = { message ->
                                sendingTo = null
                                statusMessage = message
                            }
                        )
                    }
                ) { Text(if (sendingTo != null) "Sending…" else "Send " + selectedTagLabel + " Tag") }
            },
            dismissButton = {
                TextButton(onClick = { showProposalComposer = false }, enabled = sendingTo == null) {
                    Text("Back")
                }
            }
        )
    }

}

@Composable
private fun RelationshipEligibleFriendRow(
    person: FollowEdge,
    currentUserId: String,
    requiredPoints: Long,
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
    val context = androidx.compose.ui.platform.LocalContext.current
    val db = remember(context) {
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(com.example.R.string.firestore_database_id)
        )
    }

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
        onDispose {
            profileReg.remove()
            pairReg.remove()
        }
    }

    val isEligible = familiarity >= requiredPoints
    val isLoaded = profileLoaded && pairLoaded
    androidx.compose.runtime.LaunchedEffect(isLoaded, isEligible) {
        onEligibilityChanged(isLoaded, isEligible)
    }

    if (isEligible) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Row(
                Modifier.padding(9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                VibeAvatar(
                    avatarUrl = peerAvatar.ifBlank { "firestore-avatar://${person.peerId}" },
                    username = peerName.ifBlank { "Friend" },
                    size = 48.dp
                )
                Column(Modifier.weight(1f)) {
                    Text(peerName.ifBlank { "Friend" }, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text(
                        if (vibeId.isNotBlank()) "ID: $vibeId" else "ID unavailable",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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
