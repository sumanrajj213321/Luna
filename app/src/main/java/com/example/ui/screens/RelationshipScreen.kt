package com.example.ui.screens

import com.example.tagsspace.data.BffSpaceRepository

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
import coil.compose.AsyncImage
import com.example.data.model.FollowEdge
import com.example.ui.components.VibeAvatar
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.MediaType.Companion.toMediaType
import java.security.MessageDigest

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
    userId: String,
    ringId: String,
    onSuccess: () -> Unit,
    onFailure: (String) -> Unit
) {
    val user = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
    if (user == null || user.uid != userId) { onFailure("Please sign in again."); return }
    user.getIdToken(false).addOnSuccessListener { tokenResult ->
        val token = tokenResult.token
        if (token.isNullOrBlank()) { onFailure("Could not verify your session."); return@addOnSuccessListener }
        val request = okhttp3.Request.Builder()
            .url(com.example.BuildConfig.YUNA_API_BASE_URL.trimEnd('/') + "/v1/bff/rings/purchase")
            .header("Authorization", "Bearer $token")
            .post(org.json.JSONObject().put("ringId", ringId).toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()
        inviteClient.newCall(request).enqueue(object : okhttp3.Callback {
            override fun onFailure(call: okhttp3.Call, e: java.io.IOException) {
                android.os.Handler(android.os.Looper.getMainLooper()).post { onFailure(e.localizedMessage ?: "Ring purchase failed.") }
            }
            override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                val body = response.body?.string().orEmpty()
                val error = if (response.isSuccessful) null else runCatching { org.json.JSONObject(body).optString("error") }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Ring purchase failed (HTTP ${response.code})."
                response.close()
                android.os.Handler(android.os.Looper.getMainLooper()).post { if (error == null) onSuccess() else onFailure(error) }
            }
        })
    }.addOnFailureListener { onFailure(it.localizedMessage ?: "Could not verify your session.") }
}

private data class IncomingRelationshipInvite(
    val inviteId: String,
    val inviterId: String,
    val tagType: String,
    val inviterName: String,
    val inviterAvatarUrl: String,
    val proposalMessage: String,
    val familiarityPoints: Long,
    val expiresAt: Long
)

private fun relationshipHash(value: String): String =
    MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }

private fun sendRelationshipInviteFree(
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
        onFailure("Unsupported relationship type.")
        return
    }
    if (tagType == "COUPLE" && ringId !in setOf("butterfly_love", "new_cp_ring")) {
        onFailure("Choose an owned Couple ring before sending the invitation.")
        return
    }
    val user = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
    if (user == null || user.uid != senderId) {
        onFailure("Your session expired. Please sign in again.")
        return
    }
    user.getIdToken(false).addOnSuccessListener { tokenResult ->
        val token = tokenResult.token
        if (token.isNullOrBlank()) {
            onFailure("Could not verify your session. Please sign in again.")
            return@addOnSuccessListener
        }
        val baseUrl = com.example.BuildConfig.YUNA_API_BASE_URL.trimEnd('/')
        val body = org.json.JSONObject()
            .put("recipientId", recipientId)
            .put("tagType", tagType)
            .put("ringId", ringId)
            .put("proposalMessage", proposalMessage.trim().take(300))
            .toString()
        val request = okhttp3.Request.Builder()
            .url("$baseUrl/v1/bff/invites")
            .header("Authorization", "Bearer $token")
            .header("Content-Type", "application/json")
            .post(body.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()
        inviteClient.newCall(request).enqueue(object : okhttp3.Callback {
            override fun onFailure(call: okhttp3.Call, e: java.io.IOException) {
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    onFailure(e.localizedMessage ?: "Invitation service is unavailable.")
                }
            }
            override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                val responseBody = response.body?.string().orEmpty()
                val error = if (response.isSuccessful) null else runCatching {
                    org.json.JSONObject(responseBody).optString("error")
                }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Invitation failed (HTTP ${response.code})."
                response.close()
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    if (error == null) {
                        BffSpaceRepository.invalidateSpaceCache(senderId)
                        BffSpaceRepository.invalidateSpaceCache(recipientId)
                        onSuccess()
                    } else {
                        onFailure(error)
                    }
                }
            }
        })
    }.addOnFailureListener { error ->
        onFailure(error.localizedMessage ?: "Could not verify your session.")
    }
}


private fun respondToRelationshipInvite(
    userId: String,
    inviteId: String,
    decision: String,
    inviterId: String = "",
    onSuccess: (String) -> Unit,
    onFailure: (String) -> Unit
) {
    val user = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
    if (user == null || user.uid != userId) {
        onFailure("Your session expired. Please sign in again.")
        return
    }
    user.getIdToken(false).addOnSuccessListener { tokenResult ->
        val token = tokenResult.token
        if (token.isNullOrBlank()) {
            onFailure("Could not verify your session.")
            return@addOnSuccessListener
        }
        val body = org.json.JSONObject().put("inviteId", inviteId).put("decision", decision).toString()
        val request = okhttp3.Request.Builder()
            .url(com.example.BuildConfig.YUNA_API_BASE_URL.trimEnd('/') + "/v1/bff/invites/respond")
            .header("Authorization", "Bearer $token")
            .post(body.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()
        inviteClient.newCall(request).enqueue(object : okhttp3.Callback {
            override fun onFailure(call: okhttp3.Call, e: java.io.IOException) {
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    onFailure(e.localizedMessage ?: "Invitation response failed.")
                }
            }
            override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                val responseBody = response.body?.string().orEmpty()
                val parsed = if (response.isSuccessful) runCatching {
                    org.json.JSONObject(responseBody).optString("status")
                }.getOrNull() else null
                val error = if (response.isSuccessful) null else runCatching {
                    org.json.JSONObject(responseBody).optString("error")
                }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Invitation response failed (HTTP ${response.code})."
                response.close()
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    if (error == null) {
                        BffSpaceRepository.invalidateSpaceCache(userId)
                        BffSpaceRepository.invalidateSpaceCache(inviterId)
                        onSuccess(parsed.orEmpty())
                    } else {
                        onFailure(error)
                    }
                }
            }
        })
    }.addOnFailureListener { onFailure(it.localizedMessage ?: "Could not verify your session.") }
}

private val inviteClient = okhttp3.OkHttpClient.Builder()
    .callTimeout(20, java.util.concurrent.TimeUnit.SECONDS)
    .build()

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
    var ownedRingIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var ringOwnershipLoaded by remember { mutableStateOf(false) }
    var purchaseRingId by remember { mutableStateOf("butterfly_love") }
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
    var incomingInvites by remember(currentUserId) { mutableStateOf<List<IncomingRelationshipInvite>>(emptyList()) }
    var inviteActionId by remember { mutableStateOf<String?>(null) }
    val candidateFriends = remember(followingList, currentUserId) {
        followingList.map { edge ->
            edge.copy(peerId = edge.id.ifBlank { edge.peerId })
        }.filter { it.peerId.isNotBlank() && it.peerId != currentUserId }
    }

    DisposableEffect(currentUserId) {
        val authUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
        var cancelled = false
        if (authUser != null && authUser.uid == currentUserId) {
            authUser.getIdToken(false).addOnSuccessListener { tokenResult ->
                val token = tokenResult.token ?: return@addOnSuccessListener
                val request = okhttp3.Request.Builder()
                    .url(com.example.BuildConfig.YUNA_API_BASE_URL.trimEnd('/') + "/v1/bff/wallet")
                    .header("Authorization", "Bearer $token").get().build()
                inviteClient.newCall(request).enqueue(object : okhttp3.Callback {
                    override fun onFailure(call: okhttp3.Call, e: java.io.IOException) { }
                    override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                        val body = response.body?.string().orEmpty()
                        val ringIds = if (response.isSuccessful) runCatching {
                            val rings = org.json.JSONObject(body).optJSONArray("rings")
                            buildSet { if (rings != null) for (i in 0 until rings.length()) rings.optString(i).takeIf { it.isNotBlank() }?.let(::add) }
                        }.getOrNull() else null
                        response.close()
                        android.os.Handler(android.os.Looper.getMainLooper()).post { if (!cancelled) {
                            if (ringIds != null) {
                                ownedRingIds = ringIds
                                ringOwnershipLoaded = true
                                if (selectedRingId !in ringIds) selectedRingId = ringIds.firstOrNull() ?: "butterfly_love"
                            } else {
                                ringOwnershipLoaded = false
                                statusMessage = "Could not load Ring Box. Please retry; no purchase was made."
                            }
                        } }
                    }
                })
            }
        }
        onDispose { cancelled = true }
    }

    DisposableEffect(currentUserId) {
        val authUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
        var cancelled = false
        if (authUser != null && authUser.uid == currentUserId) {
            authUser.getIdToken(false).addOnSuccessListener { tokenResult ->
                val token = tokenResult.token ?: return@addOnSuccessListener
                val request = okhttp3.Request.Builder()
                    .url(com.example.BuildConfig.YUNA_API_BASE_URL.trimEnd('/') + "/v1/bff/invites")
                    .header("Authorization", "Bearer $token")
                    .get().build()
                inviteClient.newCall(request).enqueue(object : okhttp3.Callback {
                    override fun onFailure(call: okhttp3.Call, e: java.io.IOException) {
                        android.os.Handler(android.os.Looper.getMainLooper()).post {
                            if (!cancelled) statusMessage = "Could not load incoming invitations: ${e.localizedMessage ?: "network error"}"
                        }
                    }
                    override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                        val body = response.body?.string().orEmpty()
                        val parsed = if (response.isSuccessful) runCatching {
                            val rows = org.json.JSONObject(body).optJSONArray("invites")
                            buildList {
                                if (rows != null) for (i in 0 until rows.length()) {
                                    val row = rows.optJSONObject(i) ?: continue
                                    val inviteId = row.optString("invite_id")
                                    if (inviteId.isBlank()) continue
                                    add(IncomingRelationshipInvite(
                                        inviteId = inviteId,
                                        inviterId = row.optString("inviter_id"),
                                        tagType = row.optString("tag_type").uppercase(),
                                        inviterName = row.optString("inviter_name").ifBlank { "Yuna user" },
                                        inviterAvatarUrl = row.optString("inviter_avatar_url"),
                                        proposalMessage = row.optString("proposal_message"),
                                        familiarityPoints = row.optLong("familiarity_points", 0L),
                                        expiresAt = row.optLong("expires_at", 0L)
                                    ))
                                }
                            }
                        }.getOrNull() else null
                        val error = if (response.isSuccessful) null else runCatching {
                            org.json.JSONObject(body).optString("error")
                        }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Could not load invitations (HTTP ${response.code})."
                        response.close()
                        android.os.Handler(android.os.Looper.getMainLooper()).post {
                            if (!cancelled) {
                                if (parsed != null) incomingInvites = parsed
                                else statusMessage = error ?: "Could not read incoming invitations."
                            }
                        }
                    }
                })
            }.addOnFailureListener { error ->
                if (!cancelled) statusMessage = error.localizedMessage ?: "Could not verify your session."
            }
        } else {
            incomingInvites = emptyList()
        }
        onDispose { cancelled = true }
    }

    DisposableEffect(currentUserId) {
        val authUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
        var cancelled = false
        if (authUser == null || authUser.uid != currentUserId) {
            activeRelationships = emptyList()
            statusMessage = "Please sign in again to load relationship tags."
        } else {
            authUser.getIdToken(false).addOnSuccessListener { tokenResult ->
                val token = tokenResult.token
                if (token.isNullOrBlank() || cancelled) return@addOnSuccessListener
                val request = okhttp3.Request.Builder()
                    .url(com.example.BuildConfig.YUNA_API_BASE_URL.trimEnd('/') + "/v1/bff-space")
                    .header("Authorization", "Bearer $token")
                    .header("Accept", "application/json")
                    .get()
                    .build()
                inviteClient.newCall(request).enqueue(object : okhttp3.Callback {
                    override fun onFailure(call: okhttp3.Call, e: java.io.IOException) {
                        android.os.Handler(android.os.Looper.getMainLooper()).post {
                            if (!cancelled) statusMessage = "Could not load relationship tags from D1: ${e.localizedMessage ?: "network error"}"
                        }
                    }
                    override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                        val body = response.body?.string().orEmpty()
                        val parsed = if (response.isSuccessful) runCatching {
                            val rows = org.json.JSONObject(body).optJSONArray("tags")
                            buildList {
                                if (rows != null) for (index in 0 until rows.length()) {
                                    val row = rows.optJSONObject(index) ?: continue
                                    val partnerId = row.optString("partner_id")
                                    if (partnerId.isBlank()) continue
                                    add(ActiveRelationshipInfo(
                                        partnerId = partnerId,
                                        partnerName = row.optString("partner_name").ifBlank { "Yuna user" },
                                        partnerAvatarUrl = row.optString("partner_avatar_url"),
                                        tagType = row.optString("tag_type").uppercase(),
                                        ringName = row.optString("ring_name").ifBlank { "Butterfly Love" },
                                        familiarityPoints = row.optLong("intimacy_points", 0L)
                                    ))
                                }
                            }.sortedBy { if (it.tagType == "COUPLE") 0 else 1 }
                        }.getOrNull() else null
                        val errorMessage = if (response.isSuccessful) null else runCatching {
                            org.json.JSONObject(body).optString("error")
                        }.getOrNull()?.takeIf { it.isNotBlank() } ?: "D1 relationship request failed (HTTP ${response.code})."
                        response.close()
                        android.os.Handler(android.os.Looper.getMainLooper()).post {
                            if (!cancelled) {
                                if (parsed != null) { activeRelationships = parsed; statusMessage = "" }
                                else statusMessage = errorMessage ?: "Could not parse D1 relationship tags."
                            }
                        }
                    }
                })
            }.addOnFailureListener { error ->
                if (!cancelled) statusMessage = error.localizedMessage ?: "Could not verify your session."
            }
        }
        onDispose { cancelled = true }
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
                Text("Choose one of four tags. Send a Couple invitation with the Butterfly Love ring, or invite a friend as Bro, Bestie or Confidant.",
                    color = Color(0xFF6E657A), style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    relationshipStyles.forEach { style ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selectedTagType == style.backendType) style.accent.copy(alpha = 0.24f) else style.accent.copy(alpha = 0.08f),
                            border = BorderStroke(if (selectedTagType == style.backendType) 2.dp else 1.dp, style.accent.copy(alpha = 0.75f)),
                            modifier = Modifier.weight(1f).clickable {
                                selectedTagType = style.backendType
                                statusMessage = ""
                            }
                        ) {
                            Column(Modifier.padding(vertical = 9.dp, horizontal = 3.dp),
                                horizontalAlignment = Alignment.CenterHorizontally) {
                                Image(
                                    painter = painterResource(
                                        id = when (style.backendType) {
                                            "CONFIDANT" -> R.drawable.confidant
                                            "BESTIE" -> R.drawable.bestie
                                            "BRO" -> R.drawable.bro
                                            else -> R.drawable.couple
                                        }
                                    ),
                                    contentDescription = "${style.title} tag icon",
                                    modifier = Modifier.size(30.dp),
                                    contentScale = ContentScale.Fit
                                )
                                Text(style.title, color = Color(0xFF49364E),
                                    style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
        if (incomingInvites.isNotEmpty()) {
            Spacer(Modifier.height(18.dp))
            Text("Incoming Invitations", style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold, color = Color(0xFF2D2438))
            Spacer(Modifier.height(10.dp))
            incomingInvites.forEach { invite ->
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 9.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFFFFF5FA),
                    border = BorderStroke(1.dp, Color(0xFFE9B9D8))
                ) {
                    Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            VibeAvatar(
                                avatarUrl = invite.inviterAvatarUrl.ifBlank { invite.inviterId.takeIf { it.isNotBlank() }?.let { "firestore-avatar://$it" }.orEmpty() },
                                username = invite.inviterName,
                                size = 48.dp
                            )
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(invite.inviterName, fontWeight = FontWeight.Bold,
                                    color = Color(0xFF2D2438))
                                Text("${invite.tagType.lowercase().replaceFirstChar { it.uppercase() }} invitation",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFFC95B8A), fontWeight = FontWeight.Bold)
                            }
                            Text("${invite.familiarityPoints} pts",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF6E657A))
                        }
                        if (invite.proposalMessage.isNotBlank()) {
                            Text(invite.proposalMessage, style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF49364E))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                modifier = Modifier.weight(1f),
                                enabled = inviteActionId == null,
                                onClick = {
                                    inviteActionId = invite.inviteId
                                    respondToRelationshipInvite(currentUserId, invite.inviteId, "REJECT", invite.inviterId,
                                        onSuccess = {
                                            incomingInvites = incomingInvites.filterNot { it.inviteId == invite.inviteId }
                                            inviteActionId = null
                                            statusMessage = "Invitation declined."
                                        },
                                        onFailure = { message ->
                                            inviteActionId = null
                                            statusMessage = message
                                        })
                                }
                            ) { Text(if (inviteActionId == invite.inviteId) "Please wait…" else "Reject") }
                            Button(
                                modifier = Modifier.weight(1f),
                                enabled = inviteActionId == null,
                                onClick = {
                                    inviteActionId = invite.inviteId
                                    respondToRelationshipInvite(currentUserId, invite.inviteId, "ACCEPT", invite.inviterId,
                                        onSuccess = { result ->
                                            incomingInvites = incomingInvites.filterNot { it.inviteId == invite.inviteId }
                                            inviteActionId = null
                                            statusMessage = if (result == "ACTIVE") "Invitation accepted. Your tag is active."
                                                else "Invitation accepted. Keep building familiarity to activate the tag."
                                        },
                                        onFailure = { message ->
                                            inviteActionId = null
                                            statusMessage = message
                                        })
                                }
                            ) { Text(if (inviteActionId == invite.inviteId) "Please wait…" else "Accept") }
                        }
                    }
                }
            }
        }
        Surface(
            modifier = Modifier.fillMaxWidth().padding(top = 18.dp),
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFFFFF5FA),
            border = BorderStroke(1.dp, Color(0xFFE9B9D8))
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Familiarity Rules", fontWeight = FontWeight.ExtraBold, color = Color(0xFF2D2438))
                Text("10 coins = 1 familiarity", color = Color(0xFF6E657A), style = MaterialTheme.typography.bodySmall)
                Text("Couple: 10,000 familiarity", color = Color(0xFFC95B8A), fontWeight = FontWeight.Bold)
                Text("Bestie • Bro • Confidant: 5,000 familiarity", color = Color(0xFF6E657A), fontWeight = FontWeight.SemiBold)
            }
        }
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
                        painter = painterResource(if (purchaseRingId == "new_cp_ring") R.drawable.new_cp_ring_thumbnail else R.drawable.butterfly_love_ring),
                        contentDescription = if (purchaseRingId == "new_cp_ring") "Celestial Wings" else "Butterfly Love ring",
                        modifier = Modifier.size(width = 82.dp, height = 74.dp),
                        contentScale = ContentScale.Fit
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(if (purchaseRingId == "new_cp_ring") "Celestial Wings" else "Butterfly Love", style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold, color = Color(0xFF6E2C83))
                        Text(if (purchaseRingId == "new_cp_ring") "20,000 Coins" else "10,000 Coins", style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF8B5B19))
                        Text(if (!ringOwnershipLoaded) "Checking Ring Box…" else if (ownedRingIds.isNotEmpty()) "Owned: " + ownedRingIds.joinToString { if (it == "new_cp_ring") "Celestial Wings" else "Butterfly Love" } else "Not owned",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Button(
                    onClick = {
                        statusMessage = ""
                        if (selectedTagType != "COUPLE" || ownedRingIds.isNotEmpty()) {
                            loadedFriends = emptySet()
                            eligibleFriends = emptySet()
                            showInviteFriends = true
                        } else {
                            purchaseRingId = "butterfly_love"
                            showRingPurchase = true
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !purchasingRing && ringOwnershipLoaded && (selectedTagType != "COUPLE" || activeRelationships.none { it.tagType == "COUPLE" })
                ) {
                    Text(if (selectedTagType == "COUPLE" && activeRelationships.any { it.tagType == "COUPLE" }) "Couple Active" else "Invite " + selectedTagLabel)
                }
                OutlinedButton(
                    onClick = {
                        purchaseRingId = if ("butterfly_love" in ownedRingIds && "new_cp_ring" !in ownedRingIds) "new_cp_ring" else "butterfly_love"
                        statusMessage = ""
                        showRingPurchase = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !purchasingRing && ringOwnershipLoaded
                ) { Text(if (ownedRingIds.isEmpty()) "Open Ring Shop" else "Buy Another Ring") }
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
            title = { Text("Couple Ring Shop", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Choose your ring", style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf("butterfly_love", "new_cp_ring").forEach { ringId ->
                            val selected = purchaseRingId == ringId
                            val owned = ringId in ownedRingIds
                            val ringTitle = if (ringId == "new_cp_ring") "Celestial Wings" else "Butterfly Love"
                            val ringPrice = if (ringId == "new_cp_ring") "20,000" else "10,000"
                            Surface(
                                modifier = Modifier.weight(1f).clickable(enabled = !purchasingRing && !owned) {
                                    purchaseRingId = ringId
                                    statusMessage = ""
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(if (selected) 2.dp else 1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Image(
                                        painter = painterResource(if (ringId == "new_cp_ring") R.drawable.new_cp_ring_thumbnail else R.drawable.butterfly_love_ring),
                                        contentDescription = ringTitle,
                                        modifier = Modifier.size(104.dp),
                                        contentScale = ContentScale.Fit
                                    )
                                    Text(ringTitle, style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold, maxLines = 2)
                                    Text("$ringPrice Coins", style = MaterialTheme.typography.labelMedium,
                                        color = Color(0xFF8B5B19), fontWeight = FontWeight.Bold)
                                    Text(
                                        when {
                                            owned -> "OWNED"
                                            selected -> "SELECTED"
                                            else -> "SELECT"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (owned) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                    if (purchaseRingId in ownedRingIds) {
                        Text("Already in your Ring Box. Choose the other ring or send an invitation.",
                            color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
                    }
                    if (statusMessage.isNotBlank()) {
                        Text(statusMessage, color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !purchasingRing && ringOwnershipLoaded && purchaseRingId !in ownedRingIds,
                    onClick = {
                        purchasingRing = true
                        purchaseCoupleRing(
                            userId = currentUserId,
                            ringId = purchaseRingId,
                            onSuccess = {
                                purchasingRing = false
                                ownedRingIds = ownedRingIds + purchaseRingId
                                showRingPurchase = false
                                statusMessage = "Ring purchased. Tap Invite to choose a friend."
                            },
                            onFailure = { message ->
                                purchasingRing = false
                                statusMessage = message
                            }
                        )
                    }
                ) { Text(if (purchasingRing) "Purchasing…" else if (!ringOwnershipLoaded) "Checking…" else if (purchaseRingId in ownedRingIds) "Owned" else "Buy Ring") }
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
                                        selectedRingId = ownedRingIds.firstOrNull() ?: "butterfly_love"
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
                            AsyncImage(
                                model = if (selectedRingId == "new_cp_ring") com.example.R.drawable.new_cp_ring_thumbnail else com.example.R.drawable.butterfly_love_ring,
                                contentDescription = if (selectedRingId == "new_cp_ring") "Celestial Wings" else "Butterfly Love ring",
                                modifier = Modifier.size(86.dp),
                                contentScale = ContentScale.Fit
                            )
                            Column(Modifier.weight(1f)) {
                                Text(if (selectedRingId == "new_cp_ring") "Celestial Wings" else "Butterfly Love", fontWeight = FontWeight.Bold, color = Color(0xFF713A79))
                                Text("Selected for this proposal", color = Color(0xFF8B5B19),
                                    style = MaterialTheme.typography.labelSmall)
                            }
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Included ring",
                                tint = Color(0xFFC95B8A)
                            )
                        }
                    }
                    if (selectedTagType == "COUPLE" && ownedRingIds.size > 1) {
                        Text("Choose ring", fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ownedRingIds.forEach { ring ->
                                OutlinedButton(onClick = { selectedRingId = ring }) {
                                    Text(if (ring == "new_cp_ring") "Celestial Wings" else "Butterfly Love")
                                }
                            }
                        }
                    }
                    Text("Choose a message", fontWeight = FontWeight.Bold)
                    OutlinedButton(
                        onClick = {
                            proposalMessage = when (selectedTagType) {
                                "CONFIDANT" -> "Would you like to be my Confidant?"
                                "BESTIE" -> "Would you like to be my Bestie?"
                                "BRO" -> "Would you like to be my Bro?"
                                else -> "I bought a new ring for you. Shall we make a new promise together? 💍❤️"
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
                    enabled = sendingTo == null && (selectedTagType != "COUPLE" || selectedRingId in ownedRingIds),
                    onClick = {
                        val friendId = selectedFriend?.peerId ?: return@Button
                        sendingTo = friendId
                        sendRelationshipInviteFree(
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
    var familiarity by remember(person.peerId) { mutableStateOf(0L) }
    var loaded by remember(person.peerId) { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current

    DisposableEffect(person.peerId, currentUserId, requiredPoints) {
        var cancelled = false
        val authUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
        if (authUser == null || authUser.uid != currentUserId) {
            loaded = true
            onEligibilityChanged(true, false)
        } else {
            authUser.getIdToken(false).addOnSuccessListener { tokenResult ->
                val token = tokenResult.token
                if (token.isNullOrBlank() || cancelled) return@addOnSuccessListener
                val url = com.example.BuildConfig.YUNA_API_BASE_URL.trimEnd('/') +
                    "/v1/bff/friend?peerId=" + java.net.URLEncoder.encode(person.peerId, "UTF-8")
                val request = okhttp3.Request.Builder()
                    .url(url)
                    .header("Authorization", "Bearer $token")
                    .get()
                    .build()
                inviteClient.newCall(request).enqueue(object : okhttp3.Callback {
                    override fun onFailure(call: okhttp3.Call, e: java.io.IOException) {
                        android.os.Handler(android.os.Looper.getMainLooper()).post {
                            if (!cancelled) {
                                loaded = true
                                onEligibilityChanged(true, false)
                            }
                        }
                    }
                    override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                        val body = response.body?.string().orEmpty()
                        val parsed = if (response.isSuccessful) runCatching {
                            val friend = org.json.JSONObject(body).getJSONObject("friend")
                            Triple(
                                friend.optString("name").ifBlank { person.peerName },
                                friend.optString("avatarUrl").ifBlank { person.peerAvatarUrl },
                                friend.optLong("familiarityPoints", 0L)
                            )
                        }.getOrNull() else null
                        response.close()
                        android.os.Handler(android.os.Looper.getMainLooper()).post {
                            if (!cancelled) {
                                loaded = true
                                if (parsed != null) {
                                    peerName = parsed.first
                                    peerAvatar = parsed.second
                                    familiarity = parsed.third
                                    onEligibilityChanged(true, familiarity >= requiredPoints)
                                } else {
                                    onEligibilityChanged(true, false)
                                }
                            }
                        }
                    }
                })
            }.addOnFailureListener {
                if (!cancelled) {
                    loaded = true
                    onEligibilityChanged(true, false)
                }
            }
        }
        onDispose { cancelled = true }
    }

    val eligible = loaded && familiarity >= requiredPoints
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
                    if (!loaded) "Checking D1 familiarity…"
                    else "Familiarity: $familiarity / $requiredPoints",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(onClick = onSend, enabled = eligible && !sending) {
                Text(if (sending) "Sending…" else if (eligible) "Choose" else "Locked")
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
