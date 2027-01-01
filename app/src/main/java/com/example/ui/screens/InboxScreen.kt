@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
package com.example.ui.screens


import com.example.R

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.ToneGenerator
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.MarkChatUnread
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.ceil
import coil.compose.AsyncImage
import com.example.service.YunaMessagingService
import com.example.data.model.AppNotification
import com.example.data.model.CharmProgression
import com.example.data.model.Conversation
import com.example.data.model.DirectMessage
import com.example.data.model.FollowEdge
import com.example.data.model.GiftCatalogItem
import com.example.data.model.GiftBurstEvent
import com.example.data.model.VibeCatalogDefaults
import com.example.data.model.UserProfile
import com.example.tagsspace.data.BffSpaceRepository
import com.example.tagsspace.data.BffIncomingInvite
import com.example.data.model.VibeShopCatalog
import com.example.ui.components.ChatBubbleCornerSparkle
import com.example.ui.components.ChatBubbleCornerMotion
import com.example.ui.components.GiftBurstOverlay
import com.example.ui.components.GiftCatalogArtwork
import com.example.ui.components.ReportUserOrRoomDialog
import com.example.ui.components.VibeAvatar
import com.example.ui.components.VipShiningNameText
import com.example.ui.components.VipMiniBadge
import com.example.ui.theme.VibeCoral
import com.example.ui.theme.VibeCyan
import com.example.ui.theme.VibeEmerald
import com.example.ui.theme.VibeGold
import com.example.ui.theme.VibePink
import com.example.ui.theme.VibeViolet
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.rememberCoroutineScope
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

private const val OFFICIAL_BOT_UID = "VIBEPLAY_OFFICIAL_BOT"

private fun formatInboxTimestamp(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: return ""
    val zone = TimeZone.getTimeZone("Asia/Kolkata")
    val now = java.util.Calendar.getInstance(zone)
    val messageDay = java.util.Calendar.getInstance(zone).apply { time = date }
    val isToday = now.get(java.util.Calendar.YEAR) == messageDay.get(java.util.Calendar.YEAR) &&
        now.get(java.util.Calendar.DAY_OF_YEAR) == messageDay.get(java.util.Calendar.DAY_OF_YEAR)
    val weekStartNow = (now.clone() as java.util.Calendar).apply {
        set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0)
        set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
        add(java.util.Calendar.DAY_OF_YEAR, -(get(java.util.Calendar.DAY_OF_WEEK) - java.util.Calendar.SUNDAY))
    }
    val weekStartMessage = (messageDay.clone() as java.util.Calendar).apply {
        set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0)
        set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
        add(java.util.Calendar.DAY_OF_YEAR, -(get(java.util.Calendar.DAY_OF_WEEK) - java.util.Calendar.SUNDAY))
    }
    val isThisWeek = weekStartNow.timeInMillis == weekStartMessage.timeInMillis
    val pattern = when { isToday -> "h:mm a"; isThisWeek -> "EEEE h:mm a"; else -> "dd/MM/yyyy h:mm a" }
    return SimpleDateFormat(pattern, Locale.getDefault()).apply { timeZone = zone }.format(date)
}

private fun respondRelationshipInviteFree(
    firestore: FirebaseFirestore,
    inviteId: String,
    currentUserId: String,
    accept: Boolean,
    onSuccess: () -> Unit,
    onFailure: (String) -> Unit
) {
    if (inviteId.isBlank() || currentUserId.isBlank()) {
        onFailure("This invitation is unavailable.")
        return
    }
    val inviteRef = firestore.collection("relationship_invites").document(inviteId)
    firestore.runTransaction { tx ->
        val invite = tx.get(inviteRef)
        require(invite.exists()) { "Invitation not found." }
        require(invite.getString("invitedTo") == currentUserId) {
            "Only the invited user can respond."
        }
        require(invite.getString("status") == "PENDING") {
            "This invitation has already been answered."
        }
        val pairId = invite.getString("pairId").orEmpty()
        val inviterId = invite.getString("inviterId").orEmpty()
        val tagType = invite.getString("tagType").orEmpty()
        require(pairId.isNotBlank() && inviterId.isNotBlank() &&
            tagType in setOf("BRO", "BESTIE", "CONFIDANT")) {
            "This free invitation is invalid or expired."
        }
        val pairRef = firestore.collection("relationship_pairs").document(pairId)
        val pair = tx.get(pairRef)
        require(pair.exists() &&
            pair.getString("pendingInviteId") == inviteId &&
            pair.getString("invitedTo") == currentUserId &&
            pair.getString("invitedBy") == inviterId &&
            pair.getString("pendingTagType") == tagType) {
            "This invitation is no longer active."
        }
        val expiresAt = invite.getTimestamp("expiresAt")?.toDate()?.time ?: 0L
        require(expiresAt > System.currentTimeMillis()) { "This invitation has expired." }
        val now = FieldValue.serverTimestamp()
        tx.update(inviteRef, mapOf(
            "status" to if (accept) "ACCEPTED" else "REJECTED",
            "respondedAt" to now
        ))
        if (!accept) {
            tx.update(pairRef, mapOf(
                "tagStatus" to "NONE",
                "pendingInviteId" to FieldValue.delete(),
                "pendingTagType" to FieldValue.delete(),
                "invitedBy" to FieldValue.delete(),
                "invitedTo" to FieldValue.delete(),
                "pendingAt" to FieldValue.delete(),
                "updatedAt" to now
            ))
        } else {
            val userIds = (pair.get("userIds") as? List<*>)?.filterIsInstance<String>().orEmpty()
            require(userIds.size == 2 && inviterId in userIds && currentUserId in userIds) {
                "Relationship participants do not match this invitation."
            }
            val familiarity = pair.getLong("familiarityPoints") ?: 0L
            require(familiarity >= 5_000L) { "You need 5,000 familiarity to activate this tag." }
            val inviterRef = firestore.collection("users").document(inviterId)
            val recipientRef = firestore.collection("users").document(currentUserId)
            val inviter = tx.get(inviterRef)
            val recipient = tx.get(recipientRef)
            require(inviter.exists() && recipient.exists()) { "A participant profile is unavailable." }
            val sortedIds = userIds.sorted()
            val userA = if (sortedIds[0] == inviterId) inviter else recipient
            val userB = if (sortedIds[1] == currentUserId) recipient else inviter
            val publicTagRef = firestore.collection("relationship_public_tags").document(pairId)
            tx.update(pairRef, mapOf(
                "tagStatus" to "ACTIVE",
                "tagType" to tagType,
                "tagStartedAt" to now,
                "activatedAtFamiliarity" to familiarity,
                "activeInviteId" to inviteId,
                "pendingInviteId" to FieldValue.delete(),
                "pendingTagType" to FieldValue.delete(),
                "invitedBy" to FieldValue.delete(),
                "invitedTo" to FieldValue.delete(),
                "pendingAt" to FieldValue.delete(),
                "updatedAt" to now
            ))
            tx.set(publicTagRef, mapOf(
                "userIds" to sortedIds,
                "userAName" to (userA.getString("username") ?: userA.getString("displayName") ?: "VibePlay user"),
                "userAAvatarUrl" to userA.getString("avatarUrl").orEmpty(),
                "userBName" to (userB.getString("username") ?: userB.getString("displayName") ?: "VibePlay user"),
                "userBAvatarUrl" to userB.getString("avatarUrl").orEmpty(),
                "tagType" to tagType,
                "updatedAt" to now
            ))
        }
        true
    }.addOnSuccessListener {
        onSuccess()
    }.addOnFailureListener { error ->
        onFailure(error.localizedMessage?.takeIf { it.isNotBlank() } ?: "Could not respond to invitation.")
    }
}

@Composable
fun InboxScreen(
    currentUser: UserProfile,
    conversations: List<Conversation>,
    activeUsers: List<UserProfile>,
    followingList: List<FollowEdge> = emptyList(),
    notifications: List<AppNotification>,
    blockedUserIds: List<String>,
    pinnedConversationIds: List<String> = emptyList(),
    selectedConversationId: String?,
    onSelectConversation: (String?) -> Unit,
    onOpenConversationWithUser: (UserProfile) -> Unit,
    onOpenFamilyScreen: () -> Unit = {},
    onCreateGroupChat: (groupName: String, groupAvatarUrl: String, members: List<UserProfile>) -> Unit = { _, _, _ -> },
    onAddGroupMembers: (Conversation, List<UserProfile>) -> Unit = { _, _ -> },
    onRemoveGroupMember: (Conversation, String) -> Unit = { _, _ -> },
    onUpdateGroupDetails: (Conversation, String, String) -> Unit = { _, _, _ -> },
    onLeaveGroup: (Conversation) -> Unit = {},
    onTogglePinConversation: (conversationId: String, pin: Boolean) -> Unit = { _, _ -> },
    activeGifts: List<GiftCatalogItem> = VibeCatalogDefaults.defaultGifts,
    onSendGift: (Conversation, GiftCatalogItem, Long, String?) -> Unit = { _, _, _, _ -> },
    observeMessages: (String) -> Flow<List<DirectMessage>>,
    loadOlderMessages: suspend (String, DirectMessage) -> List<DirectMessage> = { _, _ -> emptyList() },
    onSendMessage: (Conversation, String, String?, DirectMessage?, (Boolean) -> Unit) -> Unit,
    onSendGifMessage: (Conversation, String, String, DirectMessage?, (Boolean) -> Unit) -> Unit = { _, _, _, _, done -> done(false) },
    onMarkConversationRead: (Conversation) -> Unit,
    onMarkNotificationRead: (String) -> Unit,
    onMarkAllNotificationsRead: () -> Unit = {},
    onOpenRoomById: (String) -> Unit,
    onOpenUserById: (String) -> Unit = {},
    onBlockUser: (String) -> Unit,
    onSubmitReport: (targetType: String, targetId: String, targetName: String, reason: String, details: String) -> Unit
) {
    var showNewChatSheet by remember { mutableStateOf(false) }
    var showCreateGroupSheet by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showVisitorsScreen by remember { mutableStateOf(false) }
    var unreadVisitorCount by remember { mutableStateOf(0) }
    var familyChatId by remember { mutableStateOf<String?>(null) }
    var familyChatName by remember { mutableStateOf("Family") }
    var familyChatCover by remember { mutableStateOf("") }
    var familyChatLastMessageAt by remember { mutableStateOf<Timestamp?>(null) }
    var familyChatOpen by remember { mutableStateOf(false) }
    var conversationMenuId by remember { mutableStateOf<String?>(null) }
    var hiddenConversationIds by remember(currentUser.userId) { mutableStateOf<Set<String>>(emptySet()) }
    var hiddenConversationAt by remember(currentUser.userId) { mutableStateOf<Map<String, Timestamp>>(emptyMap()) }
    var mutedConversationIds by remember(currentUser.userId) { mutableStateOf<Set<String>>(emptySet()) }
    var isFamilyChatPinned by remember(currentUser.userId) { mutableStateOf(false) }
    val notificationContext = LocalContext.current
    val messageNotificationPrefs = remember(currentUser.userId) {
        notificationContext.getSharedPreferences("yuna_notification_settings_${currentUser.userId}", Context.MODE_PRIVATE)
    }
    var messageNotificationsEnabled by remember(currentUser.userId) {
        mutableStateOf(messageNotificationPrefs.getBoolean("messages_enabled", true))
    }
    DisposableEffect(currentUser.userId, conversations, messageNotificationsEnabled) {
        val db = FirebaseFirestore.getInstance()
        val regs = mutableListOf<com.google.firebase.firestore.ListenerRegistration>()
        conversations.forEach { conversation ->
            val reg = db.collection("conversations").document(conversation.id)
                .collection("messages").orderBy("createdAt", Query.Direction.DESCENDING).limit(1)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) return@addSnapshotListener
                    val doc = snapshot?.documents?.firstOrNull() ?: return@addSnapshotListener
                    val msgId = doc.id
                    val senderId = doc.getString("senderId").orEmpty()
                    val type = doc.getString("type").orEmpty()
                    val firstSnapshotKey = "inbox_seen_${conversation.id}"
                    val seenId = messageNotificationPrefs.getString(firstSnapshotKey, null)
                    if (seenId == null) {
                        messageNotificationPrefs.edit().putString(firstSnapshotKey, msgId).apply()
                    } else if (seenId != msgId) {
                        messageNotificationPrefs.edit().putString(firstSnapshotKey, msgId).apply()
                        if (messageNotificationsEnabled && senderId != currentUser.userId && type == "TEXT") {
                            val sender = doc.getString("senderName").orEmpty().ifBlank { "New message" }
                            val body = doc.getString("text").orEmpty().ifBlank { "You received a message" }
                            showYunaMessageNotification(notificationContext, conversation.id.hashCode(), sender,
                                if (conversation.isGroupChat) "${conversation.groupName}: $body" else body)
                        }
                    }
                }
            regs += reg
        }
        onDispose { regs.forEach { it.remove() } }
    }
    DisposableEffect(familyChatId, currentUser.userId, messageNotificationsEnabled) {
        val id = familyChatId ?: return@DisposableEffect onDispose { }
        val reg = FirebaseFirestore.getInstance().collection("families").document(id)
            .collection("messages").orderBy("createdAt", Query.Direction.DESCENDING).limit(1)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                val doc = snapshot?.documents?.firstOrNull() ?: return@addSnapshotListener
                val msgId = doc.id
                val seenId = messageNotificationPrefs.getString("family_seen_$id", null)
                if (seenId == null) {
                    messageNotificationPrefs.edit().putString("family_seen_$id", msgId).apply()
                } else if (seenId != msgId) {
                    messageNotificationPrefs.edit().putString("family_seen_$id", msgId).apply()
                    val senderId = doc.getString("senderId").orEmpty()
                    val type = doc.getString("type").orEmpty()
                    if (messageNotificationsEnabled && senderId != currentUser.userId && type == "TEXT") {
                        val sender = doc.getString("senderName").orEmpty().ifBlank { "Family member" }
                        val body = doc.getString("text").orEmpty().ifBlank { "You received a message" }
                        showYunaMessageNotification(notificationContext, ("family:$id").hashCode(), sender, "$familyChatName: $body")
                    }
                }
            }
        onDispose { reg.remove() }
    }


    // Per-user inbox preferences: hiding or muting a chat never changes it for other participants.
    DisposableEffect(currentUser.userId) {
        val accountRef = FirebaseFirestore.getInstance().collection("users")
            .document(currentUser.userId).collection("private").document("account")
        val listener = accountRef.addSnapshotListener { snapshot, _ ->
            @Suppress("UNCHECKED_CAST")
            val hiddenIds = (snapshot?.get("hiddenConversationIds") as? List<String>).orEmpty().toSet()
            @Suppress("UNCHECKED_CAST")
            val savedHiddenAt = (snapshot?.get("hiddenConversationAt") as? Map<String, Timestamp>).orEmpty()
            val migratedHiddenAt = savedHiddenAt.toMutableMap()
            hiddenIds.filterNot { it in migratedHiddenAt }.forEach { migratedHiddenAt[it] = Timestamp.now() }
            hiddenConversationIds = hiddenIds
            hiddenConversationAt = migratedHiddenAt
            if (migratedHiddenAt.size != savedHiddenAt.size) {
                accountRef.set(
                    mapOf("hiddenConversationAt" to migratedHiddenAt),
                    com.google.firebase.firestore.SetOptions.merge()
                ).addOnFailureListener { error ->
                    android.util.Log.w("VibePlay", "Unable to migrate hidden chat timestamps", error)
                }
            }
            @Suppress("UNCHECKED_CAST")
            mutedConversationIds = (snapshot?.get("mutedConversationIds") as? List<String>).orEmpty().toSet()
            isFamilyChatPinned = snapshot?.getBoolean("pinnedFamilyChat") == true
        }
        onDispose { listener.remove() }
    }

    DisposableEffect(currentUser.userId) {
        val db = FirebaseFirestore.getInstance()
        var familyListener: com.google.firebase.firestore.ListenerRegistration? = null
        val membershipListener = db.collection("users").document(currentUser.userId)
            .collection("family").document("current")
            .addSnapshotListener { membership, _ ->
                val id = membership?.getString("familyId").orEmpty()
                familyListener?.remove()
                familyListener = null
                if (id.isBlank()) {
                    familyChatId = null
                    familyChatName = "Family"
                    familyChatCover = ""
                } else {
                    familyChatId = id
                    familyListener = db.collection("families").document(id)
                        .addSnapshotListener { family, _ ->
                            if (family?.exists() == true) {
                                familyChatName = family.getString("name") ?: "Family"
                                familyChatCover = family.getString("coverUrl").orEmpty()
                            }
                        }
                }
            }
        onDispose {
            membershipListener.remove()
            familyListener?.remove()
        }
    }

    DisposableEffect(familyChatId) {
        val id = familyChatId ?: return@DisposableEffect onDispose { familyChatLastMessageAt = null }
        val listener = FirebaseFirestore.getInstance().collection("families").document(id)
            .collection("messages").orderBy("createdAt", Query.Direction.DESCENDING).limit(1)
            .addSnapshotListener { snapshot, error ->
                if (error == null) familyChatLastMessageAt = snapshot?.documents?.firstOrNull()?.getTimestamp("createdAt")
            }
        onDispose { listener.remove() }
    }

    DisposableEffect(familyChatId, currentUser.userId, hiddenConversationAt) {
        val id = familyChatId ?: return@DisposableEffect onDispose { }
        val hiddenAt = hiddenConversationAt["family:$id"] ?: return@DisposableEffect onDispose { }
        val accountRef = FirebaseFirestore.getInstance().collection("users")
            .document(currentUser.userId).collection("private").document("account")
        val listener = FirebaseFirestore.getInstance().collection("families").document(id)
            .collection("messages").orderBy("createdAt", Query.Direction.DESCENDING).limit(1)
            .addSnapshotListener { snapshot, error ->
                if (error == null) {
                    val latestAt = snapshot?.documents?.firstOrNull()?.getTimestamp("createdAt")
                    if (latestAt != null && latestAt > hiddenAt) {
                        hiddenConversationIds = hiddenConversationIds - "family:$id"
                        accountRef.update("hiddenConversationIds", FieldValue.arrayRemove("family:$id"))
                            .addOnFailureListener { e -> android.util.Log.w("VibePlay", "Unable to restore Family chat in inbox", e) }
                    }
                }
            }
        onDispose { listener.remove() }
    }

    DisposableEffect(currentUser.userId) {
        val db = FirebaseFirestore.getInstance()
        val ownerRef = db.collection("users").document(currentUser.userId)
        val profileListener = ownerRef.addSnapshotListener { snapshot, _ ->
            val total = snapshot?.getLong("totalVisitors") ?: 0L
            val viewed = snapshot?.getLong("visitorsLastViewedTotal") ?: 0L
            unreadVisitorCount = (total - viewed).coerceAtLeast(0L).toInt()
        }
        onDispose { profileListener.remove() }
    }

    if (showVisitorsScreen) {
        VisitorsCenterScreen(
            currentUser = currentUser,
            onBack = { showVisitorsScreen = false },
            onOpenUserById = onOpenUserById,
            onViewed = {
                unreadVisitorCount = 0
                val ownerRef = FirebaseFirestore.getInstance().collection("users").document(currentUser.userId)
                FirebaseFirestore.getInstance().runTransaction { tx ->
                    val snapshot = tx.get(ownerRef)
                    tx.update(ownerRef, "visitorsLastViewedTotal", snapshot.getLong("totalVisitors") ?: 0L)
                }.addOnFailureListener { error ->
                    android.util.Log.w("VibePlay", "Unable to clear visitor badge", error)
                }
            }
        )
        return
    }

    if (familyChatOpen && familyChatId != null) {
        FamilyInboxChatScreen(
            familyId = familyChatId!!,
            familyName = familyChatName,
            familyCoverUrl = familyChatCover,
            currentUser = currentUser,
            onBack = { familyChatOpen = false },
            onOpenFamilyScreen = onOpenFamilyScreen
        )
        return
    }

    val selectedConversation = conversations.firstOrNull { it.id == selectedConversationId }
    if (selectedConversation != null) {
        ChatDetailScreen(
            currentUser = currentUser,
            conversation = selectedConversation,
            activeUsers = activeUsers,
            followingList = followingList,
            blockedUserIds = blockedUserIds,
            isPinned = selectedConversation.id in pinnedConversationIds,
            observeMessages = observeMessages,
            loadOlderMessages = loadOlderMessages,
            onBack = { onSelectConversation(null) },
            onSendMessage = { text, imageUri, replyTo, onComplete -> onSendMessage(selectedConversation, text, imageUri, replyTo, onComplete) },
            onSendGif = { url, id, replyTo, done -> onSendGifMessage(selectedConversation, url, id, replyTo, done) },
            onMarkRead = { onMarkConversationRead(selectedConversation) },
            onTogglePin = { pin -> onTogglePinConversation(selectedConversation.id, pin) },
            activeGifts = activeGifts,
            onSendGift = { gift, quantity, recipientId -> onSendGift(selectedConversation, gift, quantity, recipientId) },
            onInspectPeer = { peerId -> onOpenUserById(peerId) },
            onAddGroupMembers = { newMembers -> onAddGroupMembers(selectedConversation, newMembers) },
            onRemoveGroupMember = { targetUid -> onRemoveGroupMember(selectedConversation, targetUid) },
            onUpdateGroupDetails = { name, avatar -> onUpdateGroupDetails(selectedConversation, name, avatar) },
            onLeaveGroup = { onLeaveGroup(selectedConversation) },
            onBlockUser = onBlockUser,
            onSubmitReport = onSubmitReport
        )
        return
    }

    val pinnedSet = remember(pinnedConversationIds) { pinnedConversationIds.toSet() }
    val visibleConversations = remember(
        conversations,
        currentUser.userId,
        blockedUserIds,
        searchQuery,
        activeUsers,
        pinnedSet,
        hiddenConversationIds
    ) {
        conversations
            .filter { conv ->
                (conv.id !in hiddenConversationIds ||
                    (conv.updatedAt != null && hiddenConversationAt[conv.id]?.let { conv.updatedAt!! > it } == true)) &&
                if (conv.isGroupChat) {
                    searchQuery.isBlank() ||
                        conv.groupName.contains(searchQuery, ignoreCase = true) ||
                        conv.lastMessage.contains(searchQuery, ignoreCase = true)
                } else {
                    val peerId = conv.participantIds.firstOrNull { it != currentUser.userId } ?: ""
                    val peerName = activeUsers.firstOrNull { it.userId == peerId }?.username
                        ?: conv.participantNames[peerId].orEmpty()
                    peerId !in blockedUserIds &&
                        (searchQuery.isBlank() ||
                            peerName.contains(searchQuery, ignoreCase = true) ||
                            conv.lastMessage.contains(searchQuery, ignoreCase = true))
                }
            }
            .sortedWith(
                compareByDescending<Conversation> { it.id in pinnedSet }
                    .thenByDescending { it.updatedAt?.seconds ?: 0L }
            )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Inbox",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Direct chats, group chats & alerts",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { showVisitorsScreen = true }, modifier = Modifier.testTag("inbox_visitors_button")) {
                    BadgedBox(badge = { if (unreadVisitorCount > 0) Badge { Text(unreadVisitorCount.toString()) } }) {
                        Icon(Icons.Filled.Visibility, contentDescription = null, tint = VibeCyan, modifier = Modifier.size(17.dp))
                    }
                    Spacer(Modifier.width(4.dp))
                    Text("Visitors", color = VibeCyan, fontWeight = FontWeight.SemiBold)
                }
                IconButton(
                    onClick = {
                        messageNotificationsEnabled = !messageNotificationsEnabled
                        messageNotificationPrefs.edit()
                            .putBoolean("messages_enabled", messageNotificationsEnabled)
                            .apply()
                        YunaMessagingService.syncToken(notificationContext, currentUser.userId)
                    },
                    modifier = Modifier.testTag("inbox_notifications_button")
                ) {
                    Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Filled.Notifications,
                            contentDescription = if (messageNotificationsEnabled) "Turn notifications off" else "Turn notifications on"
                        )
                        if (!messageNotificationsEnabled) {
                            Canvas(modifier = Modifier.matchParentSize()) {
                                drawLine(
                                    color = Color.Black,
                                    start = androidx.compose.ui.geometry.Offset(size.width * 0.08f, size.height * 0.90f),
                                    end = androidx.compose.ui.geometry.Offset(size.width * 0.92f, size.height * 0.10f),
                                    strokeWidth = 3.dp.toPx(),
                                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                                )
                            }
                        }
                    }
                }
                IconButton(
                    onClick = { showCreateGroupSheet = true },
                    modifier = Modifier.testTag("new_group_chat_button")
                ) {
                    Icon(Icons.Filled.GroupAdd, contentDescription = "Create group chat", tint = VibeViolet)
                }
                IconButton(
                    onClick = { showNewChatSheet = true },
                    modifier = Modifier.testTag("new_chat_button")
                ) {
                    Icon(Icons.Filled.AddComment, contentDescription = "Start new chat", tint = VibeCyan)
                }
            }
        }

        if (conversations.isNotEmpty()) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search direct or group chats...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("inbox_search_input")
            )
        }

        if (familyChatId != null && "family:$familyChatId" !in hiddenConversationIds) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .combinedClickable(
                        onClick = { familyChatOpen = true },
                        onLongClick = { conversationMenuId = "family:$familyChatId" }
                    )
                    .testTag("inbox_family_chat"),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (familyChatCover.isNotBlank()) {
                        AsyncImage(
                            model = familyChatCover,
                            contentDescription = null,
                            modifier = Modifier.size(52.dp).clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Surface(shape = CircleShape, color = VibeEmerald.copy(alpha = 0.16f)) {
                            Icon(Icons.Filled.Groups, contentDescription = null, tint = VibeEmerald, modifier = Modifier.padding(12.dp).size(28.dp))
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("$familyChatName  [Family]", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Open Family group chat", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        text = formatInboxTimestamp(familyChatLastMessageAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
            DropdownMenu(
                expanded = conversationMenuId == "family:$familyChatId",
                onDismissRequest = { conversationMenuId = null },
                modifier = Modifier.background(Color.White)
            ) {
                DropdownMenuItem(
                    text = { Text(if (isFamilyChatPinned) "Unpin" else "Pin", color = Color.Black) },
                    leadingIcon = { Icon(Icons.Filled.PushPin, contentDescription = null, tint = if (isFamilyChatPinned) VibeGold else VibeViolet) },
                    onClick = {
                        val pinFamily = !isFamilyChatPinned
                        isFamilyChatPinned = pinFamily
                        conversationMenuId = null
                        // Family chat pinning is local to this user's inbox.
                        val accountRef = FirebaseFirestore.getInstance().collection("users")
                            .document(currentUser.userId).collection("private").document("account")
                        accountRef.set(
                            mapOf("pinnedFamilyChat" to pinFamily),
                            com.google.firebase.firestore.SetOptions.merge()
                        ).addOnFailureListener { error ->
                            isFamilyChatPinned = !pinFamily
                            android.util.Log.w("VibePlay", "Unable to update Family chat pin", error)
                        }
                    }
                )
                DropdownMenuItem(
                    text = { Text("Delete", color = Color.Black) },
                    leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null, tint = VibeCoral) },
                    onClick = {
                        val idToHide = "family:$familyChatId"
                        conversationMenuId = null
                        val accountRef = FirebaseFirestore.getInstance().collection("users")
                            .document(currentUser.userId).collection("private").document("account")
                        accountRef.set(
                            mapOf(
                                "hiddenConversationIds" to FieldValue.arrayUnion(idToHide),
                                "hiddenConversationAt" to mapOf(idToHide to FieldValue.serverTimestamp())
                            ),
                            com.google.firebase.firestore.SetOptions.merge()
                        ).addOnFailureListener { error ->
                            android.util.Log.w("VibePlay", "Unable to hide Family chat for this user", error)
                        }
                        // Mark existing Family messages as deleted only for this user; never delete shared messages.
                        FirebaseFirestore.getInstance().collection("families").document(familyChatId!!)
                            .collection("messages").get()
                            .addOnSuccessListener { snapshot ->
                                snapshot.documents.chunked(450).forEach { chunk ->
                                    val batch = FirebaseFirestore.getInstance().batch()
                                    chunk.forEach { message ->
                                        batch.update(message.reference, "deletedFor", FieldValue.arrayUnion(currentUser.userId))
                                    }
                                    batch.commit().addOnFailureListener { error ->
                                        android.util.Log.w("VibePlay", "Unable to clear Family messages for this user", error)
                                    }
                                }
                            }
                            .addOnFailureListener { error ->
                                android.util.Log.w("VibePlay", "Unable to load Family messages for per-user deletion", error)
                            }
                    }
                )
                DropdownMenuItem(
                    text = { Text("Mute Notifications", color = Color.Black) },
                    leadingIcon = { Icon(Icons.Filled.Notifications, contentDescription = null, tint = VibeCyan) },
                    onClick = {
                        val accountRef = FirebaseFirestore.getInstance().collection("users")
                            .document(currentUser.userId).collection("private").document("account")
                        accountRef.set(
                            mapOf("mutedConversationIds" to FieldValue.arrayUnion("family:$familyChatId")),
                            com.google.firebase.firestore.SetOptions.merge()
                        )
                        conversationMenuId = null
                    }
                )
            }
        }

        if (visibleConversations.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.MarkChatUnread,
                        contentDescription = null,
                        tint = VibeCyan,
                        modifier = Modifier.size(48.dp)
                    )
                    Text("No Messages Yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Start a private 1-to-1 chat or create a group with people you follow.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(visibleConversations, key = { it.id }) { conv ->
                    val isPinned = conv.id in pinnedSet
                    val isUnread = conv.unreadBy.contains(currentUser.userId)
                    val peerId = conv.participantIds.firstOrNull { it != currentUser.userId } ?: ""
                    val isOfficialBot = !conv.isGroupChat && peerId == OFFICIAL_BOT_UID
                    val peerProfile = activeUsers.firstOrNull { it.userId == peerId }
                    val displayName = if (conv.isGroupChat) {
                        conv.groupName.ifBlank { "Group Chat" }
                    } else {
                        peerProfile?.username ?: conv.participantNames[peerId] ?: "VibeUser"
                    }
                    val displayAvatar = if (conv.isGroupChat) {
                        conv.groupAvatarUrl
                    } else {
                        peerProfile?.avatarUrl ?: conv.participantAvatars[peerId] ?: ""
                    }
                    val isOnline = if (conv.isGroupChat || isOfficialBot) false else (peerProfile?.let { it.online && it.showOnlineStatus } ?: false)

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = when {
                            isUnread -> VibeViolet.copy(alpha = 0.16f)
                            isPinned -> VibeGold.copy(alpha = 0.08f)
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        },
                        border = BorderStroke(
                            1.dp,
                            when {
                                isUnread -> VibeCyan.copy(alpha = 0.55f)
                                isPinned -> VibeGold.copy(alpha = 0.45f)
                                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = { onSelectConversation(conv.id) },
                                onLongClick = { conversationMenuId = conv.id }
                            )
                            .testTag("conversation_${conv.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .heightIn(min = 88.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box {
                                VibeAvatar(
                                    avatarUrl = displayAvatar,
                                    username = displayName,
                                    size = 64.dp,
                                    vipLevel = 0L,
                                    online = isOnline
                                )
                                if (conv.isGroupChat) {
                                    Surface(
                                        shape = CircleShape,
                                        color = VibeViolet,
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(18.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.Groups,
                                                contentDescription = "Group chat",
                                                tint = Color.White,
                                                modifier = Modifier.size(11.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val inboxVipLevel = if (conv.isGroupChat || isOfficialBot) 0L else (peerProfile?.let { if (it.isVipActive) it.vipLevel else 0L } ?: 0L)
                                    if (inboxVipLevel > 0L) {
                                        Text(
                                            text = displayName,
                                            color = Color(0xFFFF8A00),
                                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                    } else {
                                        VipShiningNameText(
                                            text = displayName,
                                            vipLevel = 0L,
                                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                    }
                                    if (isOfficialBot) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = VibeGold.copy(alpha = 0.18f)
                                        ) {
                                            Text(
                                                text = "BOT",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = VibeGold,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier
                                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                                                    .testTag("official_bot_badge_${conv.id}")
                                            )
                                        }
                                    }
                                    if (conv.isGroupChat) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = VibeCyan.copy(alpha = 0.16f)
                                        ) {
                                            Text(
                                                text = "${conv.participantIds.size}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = VibeCyan,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                    if (isPinned) {
                                        Icon(
                                            imageVector = Icons.Filled.PushPin,
                                            contentDescription = "Pinned",
                                            tint = VibeGold,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = conv.lastMessage,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isUnread) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (isUnread) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isUnread) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = VibePink,
                                    modifier = Modifier.padding(end = 2.dp)
                                ) {
                                    Text("1", color = Color.White, fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp))
                                }
                            }
                            Column(
                                modifier = Modifier.width(92.dp).fillMaxHeight(),
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = formatInboxTimestamp(conv.updatedAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Box {
                                DropdownMenu(
                                    expanded = conversationMenuId == conv.id,
                                    onDismissRequest = { conversationMenuId = null },
                                    modifier = Modifier.background(Color.White)
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(if (isPinned) "Unpin" else "Pin", color = Color.Black) },
                                        leadingIcon = { Icon(Icons.Filled.PushPin, contentDescription = null, tint = VibeViolet) },
                                        onClick = {
                                            onTogglePinConversation(conv.id, !isPinned)
                                            conversationMenuId = null
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Delete", color = Color.Black) },
                                        leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null, tint = VibeCoral) },
                                        onClick = {
                                            val accountRef = FirebaseFirestore.getInstance().collection("users")
                                                .document(currentUser.userId).collection("private").document("account")
                                            accountRef.set(
                                                mapOf(
                                                    "hiddenConversationIds" to FieldValue.arrayUnion(conv.id),
                                                    "hiddenConversationAt" to mapOf(conv.id to FieldValue.serverTimestamp())
                                                ),
                                                com.google.firebase.firestore.SetOptions.merge()
                                            ).addOnFailureListener { error ->
                                                android.util.Log.w("VibePlay", "Unable to hide inbox conversation", error)
                                            }
                                            // Clear the existing history only for this account. Shared message documents
                                            // remain intact for every other participant.
                                            FirebaseFirestore.getInstance().collection("conversations").document(conv.id)
                                                .collection("messages").get()
                                                .addOnSuccessListener { snapshot ->
                                                    snapshot.documents.chunked(450).forEach { chunk ->
                                                        val batch = FirebaseFirestore.getInstance().batch()
                                                        chunk.forEach { message ->
                                                            batch.update(message.reference, "deletedFor", FieldValue.arrayUnion(currentUser.userId))
                                                        }
                                                        batch.commit().addOnFailureListener { error ->
                                                            android.util.Log.w("VibePlay", "Unable to clear conversation history for this user", error)
                                                        }
                                                    }
                                                }
                                                .addOnFailureListener { error ->
                                                    android.util.Log.w("VibePlay", "Unable to load conversation history for per-user deletion", error)
                                                }
                                            conversationMenuId = null
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(if (conv.id in mutedConversationIds) "Unmute Notifications" else "Mute Notifications", color = Color.Black) },
                                        leadingIcon = { Icon(Icons.Filled.Notifications, contentDescription = null, tint = VibeCyan) },
                                        onClick = {
                                            val accountRef = FirebaseFirestore.getInstance().collection("users")
                                                .document(currentUser.userId).collection("private").document("account")
                                            val fieldValue = if (conv.id in mutedConversationIds) {
                                                FieldValue.arrayRemove(conv.id)
                                            } else {
                                                FieldValue.arrayUnion(conv.id)
                                            }
                                            accountRef.set(
                                                mapOf("mutedConversationIds" to fieldValue),
                                                com.google.firebase.firestore.SetOptions.merge()
                                            ).addOnFailureListener { error ->
                                                android.util.Log.w("VibePlay", "Unable to update inbox mute preference", error)
                                            }
                                            conversationMenuId = null
                                        }
                                    )
                                }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewChatSheet) {
        val candidates = activeUsers.filter { it.userId != currentUser.userId && it.userId !in blockedUserIds }
        NewChatPickerSheet(
            users = candidates,
            onPickUser = { peer ->
                showNewChatSheet = false
                onOpenConversationWithUser(peer)
            },
            onDismiss = { showNewChatSheet = false }
        )
    }

    if (showCreateGroupSheet) {
        val followingCandidates = remember(followingList, activeUsers, blockedUserIds, currentUser.userId) {
            followingList
                .filter { it.peerId.isNotBlank() && it.peerId != currentUser.userId && it.peerId !in blockedUserIds }
                .map { edge ->
                    activeUsers.firstOrNull { it.userId == edge.peerId }
                        ?: UserProfile(
                            userId = edge.peerId,
                            username = edge.peerName.ifBlank { "VibeUser" },
                            avatarUrl = edge.peerAvatarUrl,
                            gender = edge.peerGender
                        )
                }
        }
        CreateGroupSheet(
            followingCandidates = followingCandidates,
            onCreateGroup = { groupName, groupAvatarUrl, members ->
                showCreateGroupSheet = false
                onCreateGroupChat(groupName, groupAvatarUrl, members)
            },
            onDismiss = { showCreateGroupSheet = false }
        )
    }

}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun ChatDetailScreen(
    currentUser: UserProfile,
    conversation: Conversation,
    activeUsers: List<UserProfile>,
    followingList: List<FollowEdge>,
    blockedUserIds: List<String>,
    isPinned: Boolean,
    observeMessages: (String) -> Flow<List<DirectMessage>>,
    loadOlderMessages: suspend (String, DirectMessage) -> List<DirectMessage> = { _, _ -> emptyList() },
    onBack: () -> Unit,
    onSendMessage: (String, String?, DirectMessage?, (Boolean) -> Unit) -> Unit,
    onSendGif: (String, String, DirectMessage?, (Boolean) -> Unit) -> Unit,
    onMarkRead: () -> Unit,
    onTogglePin: (Boolean) -> Unit,
    activeGifts: List<GiftCatalogItem>,
    onSendGift: (GiftCatalogItem, Long, String?) -> Unit,
    onInspectPeer: (String) -> Unit,
    onAddGroupMembers: (List<UserProfile>) -> Unit,
    onRemoveGroupMember: (String) -> Unit,
    onUpdateGroupDetails: (String, String) -> Unit,
    onLeaveGroup: () -> Unit,
    onBlockUser: (String) -> Unit,
    onSubmitReport: (targetType: String, targetId: String, targetName: String, reason: String, details: String) -> Unit
) {
    BackHandler(onBack = onBack)

    val isGroup = conversation.isGroupChat
    val peerId = conversation.participantIds.firstOrNull { it != currentUser.userId } ?: ""
    val isOfficialBot = !isGroup && peerId == OFFICIAL_BOT_UID
    val peerProfile = activeUsers.firstOrNull { it.userId == peerId }
    var livePeerVipLevel by remember(peerId) { mutableStateOf<Long?>(null) }
    DisposableEffect(peerId, isGroup, isOfficialBot) {
        if (peerId.isBlank() || isGroup || isOfficialBot) {
            livePeerVipLevel = 0L
            onDispose { }
        } else {
            val registration = FirebaseFirestore.getInstance()
                .collection("users")
                .document(peerId)
                .addSnapshotListener { snapshot, error ->
                    if (error == null && snapshot != null && snapshot.exists()) {
                        // isVipActive is a computed UserProfile property, not a stored Firestore field.
                        // Deserialize the profile so expiry and the actual VIP tier match Profile screens.
                        val latestProfile = snapshot.toObject(UserProfile::class.java)
                        livePeerVipLevel = if (latestProfile?.isVipActive == true) {
                            latestProfile.vipLevel.coerceIn(1L, 12L)
                        } else {
                            0L
                        }
                    }
                }
            onDispose { registration.remove() }
        }
    }
    val effectivePeerVipLevel = livePeerVipLevel
        ?: (peerProfile?.let { if (it.isVipActive) it.vipLevel else 0L } ?: 0L)
    val headerTitle = if (isGroup) {
        conversation.groupName.ifBlank { "Group Chat" }
    } else {
        peerProfile?.username ?: conversation.participantNames[peerId] ?: "VibeUser"
    }
    val headerAvatar = if (isGroup) {
        conversation.groupAvatarUrl
    } else {
        peerProfile?.avatarUrl ?: conversation.participantAvatars[peerId] ?: ""
    }
    val relationshipPairId = remember(currentUser.userId, peerId) {
        if (isGroup || peerId.isBlank() || isOfficialBot) "" else {
            val raw = listOf(currentUser.userId, peerId).sorted().joinToString(":")
            MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }
        }
    }
    var serverPairFamiliarity by remember(relationshipPairId) { mutableStateOf(0L) }
    var giftHistoryFamiliarity by remember(relationshipPairId) { mutableStateOf(0L) }
    val pairFamiliarity = maxOf(serverPairFamiliarity, giftHistoryFamiliarity)
    var pairTagStatus by remember(relationshipPairId) { mutableStateOf("NONE") }
    var pairTagType by remember(relationshipPairId) { mutableStateOf("") }
    DisposableEffect(relationshipPairId) {
        if (relationshipPairId.isBlank()) {
            onDispose { }
        } else {
            val registration = FirebaseFirestore.getInstance()
                .collection("relationship_pairs").document(relationshipPairId)
                .addSnapshotListener { snapshot, _ ->
                    serverPairFamiliarity = (snapshot?.getLong("familiarityPoints") ?: 0L).coerceAtLeast(0L)
                    pairTagStatus = snapshot?.getString("tagStatus") ?: "NONE"
                    pairTagType = snapshot?.getString("tagType")
                        ?: snapshot?.getString("acceptedTagType").orEmpty()
                }
            val giftsRegistration = FirebaseFirestore.getInstance()
                .collection("gift_transactions")
                .whereArrayContains("participantIds", currentUser.userId)
                .addSnapshotListener { snapshot, _ ->
                    val coinsBetweenPair = snapshot?.documents
                        ?.asSequence()
                        ?.filter { gift ->
                            val senderId = gift.getString("senderId")
                            val recipientId = gift.getString("recipientId")
                            (senderId == currentUser.userId && recipientId == peerId) ||
                                (senderId == peerId && recipientId == currentUser.userId)
                        }
                        ?.sumOf { gift -> (gift.getLong("coinCost") ?: 0L).coerceAtLeast(0L) }
                        ?: 0L
                    giftHistoryFamiliarity = coinsBetweenPair / 5L
                }
            onDispose {
                registration.remove()
                giftsRegistration.remove()
            }
        }
    }

    val chatInviteRepository = remember { BffSpaceRepository() }
    val chatInviteScope = rememberCoroutineScope()
    var chatRelationshipInvites by remember(conversation.id, currentUser.userId) {
        mutableStateOf<List<BffIncomingInvite>>(emptyList())
    }
    var chatInviteBusyId by remember { mutableStateOf<String?>(null) }
    var chatInviteError by remember { mutableStateOf("") }
    LaunchedEffect(conversation.id, currentUser.userId, peerId, isGroup, isOfficialBot) {
        if (!isGroup && peerId.isNotBlank() && !isOfficialBot) {
            // Keep the open chat in sync with invitations arriving after the screen
            // was opened. A one-shot load left incoming requests invisible until reopen.
            while (true) {
                runCatching { chatInviteRepository.loadIncomingInvites(currentUser.userId) }
                    .onSuccess { all ->
                        chatInviteError = ""
                        chatRelationshipInvites = all.filter { invite ->
                            val validPair = invite.inviterId.isNotBlank() &&
                                invite.invitedTo.isNotBlank() &&
                                invite.inviterId != invite.invitedTo &&
                                peerId.isNotBlank() &&
                                peerId != currentUser.userId
                            validPair && (
                                (invite.inviterId == peerId && invite.invitedTo == currentUser.userId) ||
                                (invite.inviterId == currentUser.userId && invite.invitedTo == peerId)
                            )
                        }.sortedBy { it.createdAt }
                    }
                    .onFailure { chatInviteError = it.localizedMessage ?: "Could not load relationship invitations." }
                delay(15_000)
            }
        }
    }
    val messages by observeMessages(conversation.id).collectAsStateWithLifecycle(initialValue = emptyList())
    var olderMessages by remember(conversation.id) { mutableStateOf<List<DirectMessage>>(emptyList()) }
    var loadingOlder by remember(conversation.id) { mutableStateOf(false) }
    var hasMoreOlder by remember(conversation.id) { mutableStateOf(true) }
    var olderLoadError by remember(conversation.id) { mutableStateOf("") }
    var olderLoadRequest by remember(conversation.id) { mutableStateOf(0) }
    LaunchedEffect(conversation.id, olderLoadRequest) {
        if (olderLoadRequest > 0 && !loadingOlder && hasMoreOlder) {
            val oldest = (olderMessages + messages).minWithOrNull(
                compareBy<DirectMessage> { it.createdAt?.seconds ?: Long.MAX_VALUE }
                    .thenBy { it.createdAt?.nanoseconds ?: Int.MAX_VALUE }
            )
            if (oldest != null) {
                loadingOlder = true
                olderLoadError = ""
                try {
                    val page = loadOlderMessages(conversation.id, oldest)
                    if (page.isEmpty()) hasMoreOlder = false
                    else olderMessages = (olderMessages + page).distinctBy { it.id }
                } catch (error: Exception) {
                    olderLoadError = error.localizedMessage ?: "Could not load older messages."
                } finally {
                    loadingOlder = false
                }
            } else hasMoreOlder = false
        }
    }
    val allMessages = remember(messages, olderMessages) {
        (olderMessages + messages).distinctBy { it.id }
            .sortedWith(compareBy<DirectMessage> { it.createdAt?.seconds ?: Long.MAX_VALUE }
                .thenBy { it.createdAt?.nanoseconds ?: Int.MAX_VALUE })
    }
    val visibleMessages = remember(allMessages, currentUser.userId) {
        allMessages.filterNot { currentUser.userId in it.deletedFor }
    }
    val listState = rememberLazyListState()
    var inputText by remember { mutableStateOf("") }
    var pendingImageUri by remember { mutableStateOf<String?>(null) }
    var sendingMessage by remember { mutableStateOf(false) }
    var fullScreenImageUri by remember { mutableStateOf<String?>(null) }
    var showReportDialog by remember { mutableStateOf(false) }
    var showGroupInfoSheet by remember { mutableStateOf(false) }
    var showGiftPicker by remember { mutableStateOf(false) }
    var showGifPicker by remember { mutableStateOf(false) }
    var showEmojiPicker by remember { mutableStateOf(false) }
    var gifSearchText by remember { mutableStateOf("") }
    var gifResults by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var gifLoading by remember { mutableStateOf(false) }
    var gifError by remember { mutableStateOf("") }
    var suggestedGifs by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var gifSuggestionsLoading by remember { mutableStateOf(false) }
    var showGiftRecipientPicker by remember { mutableStateOf(false) }
    var selectedGiftQuantity by remember { mutableStateOf(1L) }
    var selectedGiftCategory by remember { mutableStateOf("All") }
    var selectedInboxGift by remember { mutableStateOf<GiftCatalogItem?>(null) }
    var selectedGiftRecipientId by remember(conversation.id) { mutableStateOf(conversation.participantIds.firstOrNull { it != currentUser.userId }.orEmpty()) }
    var inboxGiftBurst by remember(conversation.id) { mutableStateOf<GiftBurstEvent?>(null) }
    var selectedActionMessage by remember { mutableStateOf<DirectMessage?>(null) }
    var replyTarget by remember { mutableStateOf<DirectMessage?>(null) }
    LaunchedEffect(inputText) {
        val query = inputText.trim()
        suggestedGifs = emptyList()
        if (query.isBlank()) {
            gifSuggestionsLoading = false
        } else {
            gifSuggestionsLoading = true
            delay(650)
            try {
                val apiKey = com.example.BuildConfig.GIPHY_API_KEY.trim()
                if (apiKey.isNotBlank()) {
                    val results = withContext(Dispatchers.IO) {
                        val encoded = java.net.URLEncoder.encode(query, "UTF-8")
                        val requestUrl = "https://api.giphy.com/v1/gifs/search?api_key=$apiKey&limit=30&rating=pg&q=$encoded"
                        val connection = java.net.URL(requestUrl).openConnection() as java.net.HttpURLConnection
                        connection.connectTimeout = 10000
                        connection.readTimeout = 10000
                        try {
                            val responseCode = connection.responseCode
                            if (responseCode !in 200..299) emptyList()
                            else {
                                val json = org.json.JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
                                val data = json.getJSONArray("data")
                                (0 until data.length()).mapNotNull { index ->
                                    val item = data.getJSONObject(index)
                                    val images = item.getJSONObject("images")
                                    val rendition = images.optJSONObject("fixed_height_small") ?: images.optJSONObject("fixed_height")
                                    val url = rendition?.optString("url").orEmpty()
                                    if (url.startsWith("https://") && url.contains("giphy.com/")) url to item.optString("id") else null
                                }
                            }
                        } finally { connection.disconnect() }
                    }
                    suggestedGifs = results
                }
            } catch (_: Exception) {
                suggestedGifs = emptyList()
            } finally {
                gifSuggestionsLoading = false
            }
        }
    }
    val voiceContext = androidx.compose.ui.platform.LocalContext.current
    var voiceMode by remember { mutableStateOf(false) }
    var voiceRecording by remember { mutableStateOf(false) }
    var voicePaused by remember { mutableStateOf(false) }
    var voiceElapsedMs by remember { mutableStateOf(0L) }
    var voiceRecorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var voiceFile by remember { mutableStateOf<java.io.File?>(null) }
    var voiceStart by remember { mutableStateOf(0L) }
    var playingVoice by remember { mutableStateOf<String?>(null) }
    var voiceProgressMs by remember { mutableStateOf(0L) }
    var voicePlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    LaunchedEffect(playingVoice) {
        while (playingVoice != null) {
            voiceProgressMs = voicePlayer?.currentPosition?.toLong() ?: 0L
            kotlinx.coroutines.delay(100L)
        }
    }
    var voiceStatus by remember { mutableStateOf("") }
    fun startInboxVoiceRecording() {
        try {
            val file = java.io.File(voiceContext.cacheDir, "inbox_voice_" + System.currentTimeMillis() + ".m4a")
            val rec = if (android.os.Build.VERSION.SDK_INT >= 31) MediaRecorder(voiceContext) else MediaRecorder()
            rec.setAudioSource(MediaRecorder.AudioSource.MIC); rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC); rec.setAudioEncodingBitRate(24000); rec.setAudioSamplingRate(22050)
            rec.setOutputFile(file.absolutePath); rec.prepare(); rec.start()
            voiceRecorder = rec; voiceFile = file; voiceStart = android.os.SystemClock.elapsedRealtime(); voiceElapsedMs = 0L; voicePaused = false; voiceRecording = true
            voiceStatus = ""
        } catch (e: Exception) { voiceStatus = e.localizedMessage ?: "Recording failed." }
    }
    val voicePermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) voiceStatus = "Hold the mic to record a voice note."
        else voiceStatus = "Microphone permission is required."
    }
    fun stopAndSendVoice() {
        val rec = voiceRecorder ?: return
        val file = voiceFile
        val duration = voiceElapsedMs.coerceIn(1L, 120000L)
        try {
            rec.stop(); rec.release(); voiceRecorder = null; voiceRecording = false; voicePaused = false
            if (file == null || !file.exists() || file.length() == 0L) { voiceStatus = "Voice note is empty."; return }
            val encoded = Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
            if (encoded.length > 700000) { voiceStatus = "Voice note too large; record a shorter note."; file.delete(); return }
            val db = FirebaseFirestore.getInstance(); val conv = db.collection("conversations").document(conversation.id)
            val msg = conv.collection("messages").document(); val batch = db.batch()
            batch.set(msg, mapOf("participantIds" to conversation.participantIds, "senderId" to currentUser.userId,
                "senderName" to currentUser.username, "senderAvatarUrl" to currentUser.avatarUrl, "senderGender" to currentUser.gender,
                "type" to "VOICE", "text" to "", "voiceData" to encoded, "voiceDurationMs" to duration,
                "chatBubbleId" to currentUser.activeChatBubbleId,
                "read" to false, "createdAt" to FieldValue.serverTimestamp()))
            batch.update(conv, mapOf("lastMessage" to "Voice note", "lastSenderId" to currentUser.userId,
                "unreadBy" to conversation.participantIds.filter { it != currentUser.userId }, "updatedAt" to FieldValue.serverTimestamp()))
            batch.commit().addOnSuccessListener { voiceStatus = ""; file.delete() }
                .addOnFailureListener { err -> voiceStatus = err.localizedMessage ?: "Voice note send failed."; file.delete() }
        } catch (e: Exception) { try { rec.release() } catch (_: Exception) {}; voiceRecorder = null; voiceRecording = false; voiceStatus = e.localizedMessage ?: "Voice note failed."; file?.delete() }
    }
    fun cancelVoiceRecording() {
        try { voiceRecorder?.run { reset(); release() } } catch (_: Exception) {}
        voiceRecorder = null
        voiceRecording = false
        voicePaused = false
        voiceElapsedMs = 0L
        voiceFile?.delete()
        voiceFile = null
        voiceStatus = ""
    }

    fun toggleVoicePause() {
        val recorder = voiceRecorder ?: return
        try {
            if (voicePaused) {
                if (android.os.Build.VERSION.SDK_INT >= 24) recorder.resume()
                voicePaused = false
            } else if (android.os.Build.VERSION.SDK_INT >= 24) {
                recorder.pause()
                voicePaused = true
            }
        } catch (e: Exception) { voiceStatus = e.localizedMessage ?: "Could not pause recording." }
    }

    LaunchedEffect(voiceRecording, voicePaused) {
        while (voiceRecording && !voicePaused) {
            delay(250)
            voiceElapsedMs = (voiceElapsedMs + 250L).coerceAtMost(120000L)
        }
    }

    fun playVoice(message: DirectMessage) {
        try {
            if (!message.read && message.senderId != currentUser.userId) {
                FirebaseFirestore.getInstance().collection("conversations").document(conversation.id)
                    .collection("messages").document(message.id).update("read", true)
                    .addOnFailureListener { error -> android.util.Log.w("InboxVoice", "Unable to mark voice note as listened", error) }
            }
            voicePlayer?.release()
            val file = java.io.File(voiceContext.cacheDir, "voice_play_" + message.id + ".m4a")
            file.writeBytes(Base64.decode(message.voiceData, Base64.DEFAULT))
            val mp = MediaPlayer(); voicePlayer = mp; mp.setDataSource(file.absolutePath)
            mp.setOnPreparedListener { playingVoice = message.id; it.start() }
            mp.setOnCompletionListener { playingVoice = null; it.release(); voicePlayer = null; file.delete() }; mp.prepareAsync()
        } catch (e: Exception) { voiceStatus = e.localizedMessage ?: "Playback failed." }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { pendingImageUri = it.toString() }
    }

    LaunchedEffect(conversation.id, conversation.unreadBy) {
        onMarkRead()
    }

    var lastGiftSoundMessageId by remember(conversation.id) { mutableStateOf("") }
    var giftHistoryInitialized by remember(conversation.id) { mutableStateOf(false) }

    LaunchedEffect(messages.size, messages.lastOrNull()?.id) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    // The first Firestore snapshot is message history, not a newly received gift.
    // Only trigger the full-screen burst for a gift that arrives after this chat is open.
    LaunchedEffect(conversation.id, messages.lastOrNull()?.id) {
        val latestMessage = messages.lastOrNull() ?: return@LaunchedEffect
        if (!giftHistoryInitialized) {
            lastGiftSoundMessageId = latestMessage.id
            giftHistoryInitialized = true
            return@LaunchedEffect
        }
        if (latestMessage.type == "GIFT" && latestMessage.id.isNotBlank() &&
            latestMessage.id != lastGiftSoundMessageId
        ) {
            lastGiftSoundMessageId = latestMessage.id
            inboxGiftBurst = GiftBurstEvent(
                id = latestMessage.id,
                senderName = latestMessage.senderName,
                recipientName = latestMessage.recipientName.ifBlank { headerTitle },
                giftName = latestMessage.giftName.ifBlank { "Virtual Gift" },
                coinCost = latestMessage.giftCoins,
                giftId = latestMessage.giftId,
                quantity = latestMessage.giftQuantity.coerceIn(1L, 999L)
            )
        } else if (latestMessage.id.isNotBlank()) {
            lastGiftSoundMessageId = latestMessage.id
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            if (isGroup) {
                                showGroupInfoSheet = true
                            } else if (!isOfficialBot && peerId.isNotBlank()) {
                                onInspectPeer(peerId)
                            }
                        }
                        .testTag(if (isGroup) "chat_header_group_info" else "chat_header_profile")
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Inbox")
                    }
                    VibeAvatar(
                        avatarUrl = headerAvatar,
                        username = headerTitle,
                        size = 50.dp,
                        vipLevel = if (isGroup) 0L else effectivePeerVipLevel,
                        online = if (isGroup) false else (peerProfile?.let { it.online && it.showOnlineStatus } ?: false)
                    )
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            val headerVipLevel = if (isGroup) 0L else effectivePeerVipLevel
                            if (headerVipLevel > 0L) {
                                Text(
                                    text = headerTitle,
                                    color = Color(0xFFFF8A00),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                VipShiningNameText(
                                    text = headerTitle,
                                    vipLevel = 0L,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (!isGroup && effectivePeerVipLevel > 0L) VipMiniBadge(effectivePeerVipLevel)
                        }
                        Text(
                            text = when {
                                isGroup -> "${conversation.participantIds.size} members · Tap for info"
                                isOfficialBot -> "BOT"
                                peerProfile?.online == true && peerProfile.showOnlineStatus -> "Online"
                                else -> "Offline"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                isGroup -> VibeCyan
                                isOfficialBot -> VibeGold
                                peerProfile?.online == true && peerProfile.showOnlineStatus -> VibeEmerald
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
                Row {
                    IconButton(
                        onClick = { onTogglePin(!isPinned) },
                        modifier = Modifier.testTag("chat_detail_pin_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PushPin,
                            contentDescription = if (isPinned) "Unpin chat" else "Pin chat",
                            tint = if (isPinned) VibeGold else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (isGroup) {
                        IconButton(
                            onClick = { showGroupInfoSheet = true },
                            modifier = Modifier.testTag("chat_group_info_button")
                        ) {
                            Icon(Icons.Filled.Groups, contentDescription = "Group settings", tint = VibeCyan)
                        }
                    } else {
                        IconButton(onClick = { showReportDialog = true }) {
                            Icon(Icons.Filled.Flag, contentDescription = "Report user")
                        }
                        IconButton(onClick = { onBlockUser(peerId); onBack() }) {
                            Icon(Icons.Filled.Block, contentDescription = "Block user", tint = VibeCoral)
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "load_older_messages") {
                if (hasMoreOlder) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        OutlinedButton(
                            onClick = { if (!loadingOlder) olderLoadRequest++ },
                            enabled = !loadingOlder,
                            modifier = Modifier.testTag("dm_load_older_button")
                        ) {
                            if (loadingOlder) CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            else Text("Load 10 older messages")
                        }
                        if (olderLoadError.isNotBlank()) {
                            Text(olderLoadError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                } else if (visibleMessages.isNotEmpty()) {
                    Text("You're all caught up", modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelSmall)
                }
            }
            if (chatRelationshipInvites.isNotEmpty()) {
                items(chatRelationshipInvites, key = { "relationship_invite_${it.inviteId}" }) { invite ->
                    val isSender = invite.inviterId == currentUser.userId
                    val tagLabel = when (invite.tagType) {
                        "COUPLE" -> "Couple"
                        "BESTIE" -> "Bestie"
                        "BRO" -> "Bro"
                        "CONFIDANT" -> "Confidant"
                        else -> "Relationship"
                    }
                    val expired = invite.status == "EXPIRED" ||
                        (invite.status == "PENDING" && invite.expiresAt > 0L &&
                            invite.expiresAt <= System.currentTimeMillis() / 1000L)
                    val finalStatus = if (expired) "EXPIRED" else invite.status
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.5.dp, Brush.horizontalGradient(listOf(VibePink, VibeViolet, VibeGold)))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = if (isSender) "You sent a $tagLabel tag invitation"
                                    else "${invite.inviterName} sent you a $tagLabel tag invitation",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center
                            )
                            if (invite.tagType == "COUPLE") {
                                Image(
                                    painter = painterResource(id = R.drawable.butterfly_love_ring),
                                    contentDescription = "Couple ring",
                                    modifier = Modifier.size(164.dp),
                                    contentScale = ContentScale.Fit
                                )
                            } else {
                                Text(
                                    text = when (invite.tagType) {
                                        "BESTIE" -> "✦ BESTIE ✦"
                                        "BRO" -> "✦ BRO ✦"
                                        else -> "✦ CONFIDANT ✦"
                                    },
                                    color = VibeViolet,
                                    fontWeight = FontWeight.Black,
                                    style = MaterialTheme.typography.headlineMedium
                                )
                            }
                            Text(
                                text = invite.proposalMessage.ifBlank {
                                    when (invite.tagType) {
                                        "COUPLE" -> "A little ring, a special promise. Will you be my partner? 💍"
                                        "BESTIE" -> "Would you like to be my Bestie?"
                                        "BRO" -> "Would you like to be my Bro?"
                                        else -> "Would you like to be my Confidant?"
                                    }
                                },
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.bodyLarge
                            )
                            if (finalStatus == "EXPIRED") {
                                Text(
                                    "EXPIRED",
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            } else {
                                val canRespond = finalStatus == "PENDING" && !isSender
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        modifier = Modifier.weight(1f),
                                        enabled = canRespond && chatInviteBusyId == null,
                                        onClick = {
                                            chatInviteBusyId = invite.inviteId
                                            chatInviteError = ""
                                            chatInviteScope.launch {
                                                runCatching {
                                                    chatInviteRepository.respondToIncomingInvite(
                                                        currentUser.userId, invite.inviteId, true
                                                    )
                                                }.onSuccess {
                                                    chatRelationshipInvites = chatRelationshipInvites.map {
                                                        if (it.inviteId == invite.inviteId) it.copy(status = "ACCEPTED") else it
                                                    }
                                                }.onFailure {
                                                    chatInviteError = it.localizedMessage ?: "Could not accept invitation."
                                                }
                                                chatInviteBusyId = null
                                            }
                                        }
                                    ) { Text("Accept") }
                                    OutlinedButton(
                                        modifier = Modifier.weight(1f),
                                        enabled = canRespond && chatInviteBusyId == null,
                                        onClick = {
                                            chatInviteBusyId = invite.inviteId
                                            chatInviteError = ""
                                            chatInviteScope.launch {
                                                runCatching {
                                                    chatInviteRepository.respondToIncomingInvite(
                                                        currentUser.userId, invite.inviteId, false
                                                    )
                                                }.onSuccess {
                                                    chatRelationshipInvites = chatRelationshipInvites.map {
                                                        if (it.inviteId == invite.inviteId) it.copy(status = "REJECTED") else it
                                                    }
                                                }.onFailure {
                                                    chatInviteError = it.localizedMessage ?: "Could not reject invitation."
                                                }
                                                chatInviteBusyId = null
                                            }
                                        }
                                    ) { Text("Reject") }
                                }
                                if (finalStatus != "PENDING") {
                                    Text(
                                        finalStatus,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold
                                    )
                                } else if (isSender) {
                                    Text(
                                        "WAITING FOR RESPONSE",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            if (chatInviteError.isNotBlank()) {
                                Text(chatInviteError, color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
            }
            itemsIndexed(
                visibleMessages,
                key = { index, msg -> msg.id.ifBlank { "dm_${index}_${msg.senderId}_${msg.text.hashCode()}" } }
            ) { messageIndex, msg ->
                val isOfficialBotMessage = msg.senderId == OFFICIAL_BOT_UID
                var gifLoadFailed by remember(msg.id, msg.gifUrl) { mutableStateOf(false) }
                if (msg.type == "SYSTEM" && !isOfficialBotMessage) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = VibeCyan.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.labelSmall,
                                color = VibeCyan,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }
                    return@itemsIndexed
                }

                val isMine = msg.senderId == currentUser.userId
                val senderProfile = activeUsers.firstOrNull { it.userId == msg.senderId }
                val senderName = msg.senderName.ifBlank {
                    senderProfile?.username
                        ?: conversation.participantNames[msg.senderId]
                        ?: if (isMine) currentUser.username else "VibeUser"
                }
                val senderAvatar = msg.senderAvatarUrl.ifBlank {
                    senderProfile?.avatarUrl
                        ?: conversation.participantAvatars[msg.senderId]
                        ?: if (isMine) currentUser.avatarUrl else ""
                }
                val senderGender = if (msg.senderGender != "UNSPECIFIED" && msg.senderGender.isNotBlank()) {
                    msg.senderGender
                } else {
                    senderProfile?.gender ?: if (isMine) currentUser.gender else "UNSPECIFIED"
                }

                val previousTimestamp = visibleMessages.getOrNull(messageIndex - 1)?.createdAt
                val currentTimestamp = msg.createdAt
                val shouldShowTimestamp = previousTimestamp == null || currentTimestamp == null ||
                    currentTimestamp.toDate().time - previousTimestamp.toDate().time > 60_000L
                val timeText = if (shouldShowTimestamp) formatInboxTimestamp(currentTimestamp) else ""
                if (timeText.isNotBlank()) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(
                            text = timeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
                    verticalAlignment = Alignment.Bottom
                ) {
                    if (!isMine && msg.senderId.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .then(if (isOfficialBotMessage) Modifier else Modifier.clickable { onInspectPeer(msg.senderId) })
                                .testTag("dm_sender_avatar_${msg.id}")
                        ) {
                            VibeAvatar(
                                avatarUrl = senderAvatar,
                                username = senderName,
                                size = 45.dp
                            )
                        }
                    }
                    Box(modifier = Modifier.wrapContentSize(Alignment.BottomEnd)) {
                    val isGifMessage = msg.type == "GIF" && msg.gifUrl.isNotBlank()
                    val hasEquippedChatBubble = msg.chatBubbleId.isNotBlank() && msg.type in setOf("TEXT", "VOICE")
                    Surface(
                        shape = if (isGifMessage || hasEquippedChatBubble) RoundedCornerShape(4.dp) else RoundedCornerShape(18.dp),
                        color = when {
                            isGifMessage || hasEquippedChatBubble -> Color.Transparent
                            isMine -> VibeViolet
                            isOfficialBotMessage -> VibeGold.copy(alpha = 0.10f)
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        },
                        modifier = Modifier.widthIn(max = if (isGifMessage) 290.dp else if (hasEquippedChatBubble) 270.dp else 210.dp)
                            .combinedClickable(onClick = {}, onLongClick = { if (!isOfficialBotMessage) selectedActionMessage = msg })
                    ) {
                        Column(modifier = Modifier.padding(if (isGifMessage || hasEquippedChatBubble) 0.dp else 10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            if (msg.replyToId.isNotBlank()) {
                                Surface(color = if (isMine) Color.White.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(9.dp), modifier = Modifier.fillMaxWidth()) {
                                    Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("↪ ${msg.replyToSenderName.ifBlank { "Message" }}", style = MaterialTheme.typography.labelSmall,
                                            color = if (isMine) Color.White else VibeCyan, fontWeight = FontWeight.Bold)
                                        Text(msg.replyToText, style = MaterialTheme.typography.bodySmall, maxLines = 2,
                                            color = if (isMine) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                            if (msg.type == "GIFT") {
                                val giftInfinite = rememberInfiniteTransition(label = "inbox_gift_${msg.id}")
                                val giftFloat by giftInfinite.animateFloat(
                                    initialValue = -4f,
                                    targetValue = 4f,
                                    animationSpec = infiniteRepeatable(tween(550), repeatMode = RepeatMode.Reverse),
                                    label = "inbox_gift_float"
                                )
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(22.dp),
                                    color = Color.Transparent,
                                    border = BorderStroke(1.5.dp, Brush.horizontalGradient(listOf(VibeGold, VibePink, VibeCyan)))
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .background(Brush.verticalGradient(listOf(Color(0xFF21134D), Color(0xFF32165D), Color(0xFF173A59))))
                                            .padding(14.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text("SPECIAL GIFT", color = VibeGold, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.labelMedium)
                                        GiftCatalogArtwork(
                                            gift = GiftCatalogItem(id = msg.giftId, name = msg.giftName.ifBlank { "Virtual Gift" }),
                                            modifier = Modifier
                                                .offset(y = giftFloat.dp)
                                                .size(148.dp)
                                        )
                                        Text(msg.giftName.ifBlank { "Virtual Gift" }, color = Color.White, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleMedium)
                                        if (msg.giftQuantity > 1L) Text("Combo ×${msg.giftQuantity}", color = VibeCyan, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                        Text("${senderName} sent a gift!", color = VibeGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                        Text("Get Charms +${CharmProgression.fromReceivedGiftCoins(msg.giftCoins)}", color = VibeGold, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                            if (msg.type == "VOICE" && msg.voiceData.isNotBlank()) {
                                val voiceBubbleName = when (msg.chatBubbleId) {
                                    "star_witch" -> "yuna_bubble_sakura"
                                    "fire_dragon" -> "yuna_bubble_planet"
                                    "neon_diamonds" -> "yuna_bubble_moon"
                                    "cute_chick_kitty" -> "yuna_bubble_kitten"
                                    "cyber_mecha" -> "yuna_bubble_butterfly"
                                    "steampunk_brass" -> "yuna_bubble_music"
                                    else -> ""
                                }
                                val voiceContext = androidx.compose.ui.platform.LocalContext.current
                                val voiceBubbleRes = if (voiceBubbleName.isBlank()) 0 else voiceContext.resources.getIdentifier(voiceBubbleName, "drawable", voiceContext.packageName)
                                val useVoiceBubble = voiceBubbleRes != 0
                                val totalSeconds = ((msg.voiceDurationMs + 999L) / 1000L).coerceAtLeast(1L)
                                Box(
                                    modifier = Modifier
                                        .width(if (useVoiceBubble) 220.dp else 88.dp)
                                        .height(if (useVoiceBubble) 68.dp else 42.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (!isMine && !msg.read) {
                                        Box(
                                            modifier = Modifier.align(Alignment.CenterStart).offset(x = (-5).dp)
                                                .size(11.dp).clip(CircleShape).background(VibePink)
                                        )
                                    }
                                    if (useVoiceBubble) {
                                        Image(painter = painterResource(voiceBubbleRes), contentDescription = null,
                                            modifier = Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
                                        ChatBubbleCornerMotion(msg.chatBubbleId, Modifier.align(Alignment.TopEnd).padding(end = 5.dp, top = 3.dp))
                                    } else {
                                        Box(
                                            Modifier.fillMaxSize()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (isMine) Color(0xFFD9F0F5) else MaterialTheme.colorScheme.surfaceVariant)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxSize().padding(horizontal = if (useVoiceBubble) 42.dp else 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = if (totalSeconds < 60L) "${totalSeconds}″" else String.format(Locale.US, "%d:%02d", totalSeconds / 60L, totalSeconds % 60L),
                                            color = if (useVoiceBubble) Color.White else Color(0xFF27313A),
                                            fontWeight = FontWeight.Medium,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        IconButton(
                                            onClick = { if (playingVoice == msg.id) { voicePlayer?.pause(); playingVoice = null } else playVoice(msg) },
                                            modifier = Modifier.size(if (useVoiceBubble) 28.dp else 30.dp)
                                        ) {
                                            Icon(if (playingVoice == msg.id) Icons.Filled.Stop else Icons.Filled.GraphicEq,
                                                contentDescription = if (playingVoice == msg.id) "Stop voice note" else "Play voice note",
                                                tint = if (useVoiceBubble) Color.White else Color(0xFF27313A),
                                                modifier = Modifier.size(22.dp))
                                        }
                                    }
                                }
                            }
                            if (msg.type == "GIF") {
                                if (msg.gifUrl.isBlank() || gifLoadFailed) {
                                    Text(
                                        "GIF couldn't load",
                                        modifier = Modifier.padding(12.dp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                } else {
                                    AsyncImage(
                                        model = msg.gifUrl,
                                        contentDescription = "Animated GIF",
                                        modifier = Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(12.dp)),
                                        contentScale = ContentScale.Fit,
                                        onError = { gifLoadFailed = true }
                                    )
                                }
                            }
                            if (msg.type == "IMAGE" && (msg.imageData.isNotBlank() || msg.imageUri.isNotBlank())) {
                                val imageCreatedAt = msg.createdAt?.toDate()?.time
                                val imageExpired = imageCreatedAt != null &&
                                    System.currentTimeMillis() - imageCreatedAt >= 7L * 24L * 60L * 60L * 1000L
                                if (imageExpired) {
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(110.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "Photo expired",
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        }
                                    }
                                } else {
                                    val chatImageModel: Any = remember(msg.imageData, msg.imageUri) {
                                        if (msg.imageData.isNotBlank()) Base64.decode(msg.imageData, Base64.DEFAULT)
                                        else msg.imageUri
                                    }
                                    AsyncImage(
                                        model = chatImageModel,
                                        contentDescription = "Open shared photo",
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(170.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { fullScreenImageUri = if (msg.imageData.isNotBlank()) msg.imageData else msg.imageUri },
                                        contentScale = ContentScale.Crop
                                    )
                                }
                            }
                            if (msg.text.isNotBlank()) {
                                if (msg.type == "TEXT" && msg.chatBubbleId.isNotBlank()) {
                                    val bubbleDrawableName = when (msg.chatBubbleId) {
                                        "star_witch" -> "yuna_bubble_sakura"
                                        "fire_dragon" -> "yuna_bubble_planet"
                                        "neon_diamonds" -> "yuna_bubble_moon"
                                        "cute_chick_kitty" -> "yuna_bubble_kitten"
                                        "cyber_mecha" -> "yuna_bubble_butterfly"
                                        "steampunk_brass" -> "yuna_bubble_music"
                                        else -> ""
                                    }
                                    val bubbleContext = androidx.compose.ui.platform.LocalContext.current
                                    val bubbleRes = if (bubbleDrawableName.isBlank()) 0 else bubbleContext.resources.getIdentifier(bubbleDrawableName, "drawable", bubbleContext.packageName)
                                    if (bubbleRes != 0) {
                                        // Grow naturally for short messages, then wrap longer messages at the max width.
                                        val bubbleWidth = (76 + msg.text.length * 5).coerceIn(104, 280).dp
                                        val charsPerLine = (bubbleWidth.value * 0.76f / 8.2f).coerceAtLeast(9f)
                                        val explicitLines = msg.text.count { it == '\n' } + 1
                                        val estimatedLines = maxOf(explicitLines, ceil(msg.text.length / charsPerLine).toInt()).coerceIn(1, 14)
                                        val bubbleHeight = (30 + estimatedLines * 25).coerceIn(56, 380).dp
                                        Box(Modifier.width(bubbleWidth).height(bubbleHeight), contentAlignment = Alignment.Center) {
                                            Image(painter = painterResource(bubbleRes), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
                                            Text(
                                                text = msg.text,
                                                modifier = Modifier.fillMaxWidth(0.72f).padding(horizontal = 2.dp, vertical = 20.dp),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = Color.White,
                                                textAlign = TextAlign.Center,
                                                maxLines = 10,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            ChatBubbleCornerMotion(msg.chatBubbleId, Modifier.align(Alignment.TopEnd).padding(end = 5.dp, top = 3.dp))
                                        }
                                    } else {
                                        Text(msg.text, style = MaterialTheme.typography.bodyLarge, color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface)
                                    }
                                } else {
                                    Text(msg.text, style = MaterialTheme.typography.bodyLarge, color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                    val menuOpen = selectedActionMessage?.id == msg.id
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { selectedActionMessage = null },
                        modifier = Modifier.background(Color.White).widthIn(min = 180.dp)
                    ) {
                        DropdownMenuItem(text = { Text("Copy", color = Color.Black) }, onClick = {
                            val clipboard = voiceContext.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                            clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Message", msg.text))
                            selectedActionMessage = null
                        })
                        DropdownMenuItem(text = { Text("Reply", color = Color.Black) }, onClick = {
                            replyTarget = msg
                            selectedActionMessage = null
                        })
                        val canRecall = isMine && !msg.recalled && msg.createdAt?.toDate()?.time?.let { System.currentTimeMillis() - it <= 180_000L } == true
                        if (canRecall) DropdownMenuItem(text = { Text("Recall", color = Color.Black) }, onClick = {
                            FirebaseFirestore.getInstance().collection("conversations").document(conversation.id).collection("messages").document(msg.id)
                                .update(mapOf("recalled" to true, "text" to "Message recalled", "imageData" to "", "imageUri" to "", "voiceData" to ""))
                            selectedActionMessage = null
                        })
                        DropdownMenuItem(text = { Text("Delete for me", color = Color.Black) }, onClick = {
                            FirebaseFirestore.getInstance().collection("conversations").document(conversation.id).collection("messages").document(msg.id)
                                .update("deletedFor", FieldValue.arrayUnion(currentUser.userId))
                            selectedActionMessage = null
                        })
                    }
                    }
                    if (isMine && msg.senderId.isNotBlank()) {
                        Spacer(Modifier.width(6.dp))
                        Box(modifier = Modifier.testTag("dm_sender_avatar_${msg.id}")) {
                            VibeAvatar(
                                avatarUrl = senderAvatar,
                                username = senderName,
                                size = 45.dp
                            )
                        }
                    }
                }
            }
        }

        if (voiceStatus.isNotBlank()) Text(voiceStatus, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp), style = MaterialTheme.typography.labelSmall)

        fullScreenImageUri?.let { imageUri ->
            Dialog(
                onDismissRequest = { fullScreenImageUri = null },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                        .clickable { fullScreenImageUri = null },
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = remember(imageUri) {
                            if (imageUri.startsWith("https://") || imageUri.startsWith("http://")) imageUri
                            else Base64.decode(imageUri, Base64.DEFAULT)
                        },
                        contentDescription = "Full-size shared photo",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                    IconButton(
                        onClick = { fullScreenImageUri = null },
                        modifier = Modifier.align(Alignment.TopEnd).padding(16.dp)
                            .background(Color.Black.copy(alpha = 0.45f), CircleShape)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close full-size photo", tint = Color.White)
                    }
                }
            }
        }

        replyTarget?.let { target ->
            Surface(color = VibeCyan.copy(alpha = 0.10f), shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 3.dp)) {
                Row(Modifier.padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Replying to ${target.senderName.ifBlank { "message" }}", color = VibeCyan, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                        Text(if (target.recalled) "Message recalled" else if (target.type == "IMAGE") "Photo" else if (target.type == "VOICE") "Voice note" else target.text,
                            maxLines = 1, style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = { replyTarget = null }) { Icon(Icons.Filled.Close, contentDescription = "Cancel reply") }
                }
            }
        }
        if (!isGroup && !isOfficialBot) {
            Box(
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 12.dp, end = 14.dp)
            ) {
                FamiliarityHeartIndicator(
                    value = pairFamiliarity,
                    modifier = Modifier.size(width = 76.dp, height = 72.dp)
                )
            }
        }
        }
        pendingImageUri?.let { uriStr ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AsyncImage(
                            model = uriStr,
                            contentDescription = "Selected photo attachment",
                            modifier = Modifier.size(52.dp).clip(RoundedCornerShape(10.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Text("Photo attached", style = MaterialTheme.typography.labelMedium, color = VibeCyan)
                    }
                    IconButton(onClick = { if (!sendingMessage) pendingImageUri = null }, enabled = !sendingMessage) {
                        Icon(Icons.Filled.Close, contentDescription = "Remove attachment")
                    }
                }
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (inputText.isNotBlank() && (suggestedGifs.isNotEmpty() || gifSuggestionsLoading)) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(82.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (gifSuggestionsLoading && suggestedGifs.isEmpty()) {
                        Box(Modifier.weight(1f).height(72.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                        }
                    } else {
                        suggestedGifs.take(4).forEach { gif ->
                            AsyncImage(
                                model = gif.first,
                                contentDescription = "GIF suggestion",
                                modifier = Modifier.weight(1f).height(72.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        sendingMessage = true
                                        onSendGif(gif.first, gif.second, replyTarget) { success ->
                                            sendingMessage = false
                                            if (success) { inputText = ""; replyTarget = null }
                                        }
                                    },
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier.width(68.dp).height(72.dp).clickable {
                            gifSearchText = inputText.trim()
                            gifResults = emptyList()
                            gifError = ""
                            showGifPicker = true
                        },
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Icon(Icons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("View All", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
            if (voiceRecording) {
                Surface(
                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 6.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = Color.DarkGray.copy(alpha = 0.82f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Filled.Mic, contentDescription = null, tint = Color.White)
                        Text("%02d:%02d".format(voiceElapsedMs / 60000L, (voiceElapsedMs / 1000L) % 60L), color = Color.White, fontWeight = FontWeight.Bold)
                        Text("Slide up to cancel", color = Color.White, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = {
                    photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }, modifier = Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant).testTag("chat_pick_image_button")) {
                    Icon(Icons.Filled.Image, contentDescription = "Share image", tint = VibeCyan)
                }
                IconButton(onClick = { showEmojiPicker = true }, modifier = Modifier.size(44.dp).testTag("chat_emoji_button")) {
                    Icon(Icons.Filled.Face, contentDescription = "Emoji", tint = Color.Black, modifier = Modifier.size(26.dp))
                }
                if (!voiceMode) {
                    IconButton(
                        onClick = { voiceMode = true },
                        modifier = Modifier.size(44.dp).testTag("chat_voice_note_button")
                    ) {
                        Icon(Icons.Filled.Mic, contentDescription = "Open voice recording", tint = VibeCyan)
                    }
                } else {
                    Box(
                        modifier = Modifier.width(176.dp).height(40.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(if (voiceRecording) Color(0xFFE6E7E9) else MaterialTheme.colorScheme.surfaceVariant)
                            .testTag("chat_voice_note_button")
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    val longPress = awaitLongPressOrCancellation(down.id)
                                    if (longPress != null) {
                                        val permitted = androidx.core.content.ContextCompat.checkSelfPermission(
                                            voiceContext, android.Manifest.permission.RECORD_AUDIO
                                        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                                        if (!permitted) voicePermission.launch(android.Manifest.permission.RECORD_AUDIO)
                                        else if (!voiceRecording) startInboxVoiceRecording()
                                        var cancelGesture = false
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                            if (change.position.y < down.position.y - 76.dp.toPx()) cancelGesture = true
                                            if (!change.pressed) {
                                                if (voiceRecording) {
                                                    if (cancelGesture) cancelVoiceRecording() else stopAndSendVoice()
                                                }
                                                break
                                            }
                                            change.consume()
                                        }
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            if (voiceRecording) "RELEASE TO SEND" else "HOLD TO SPEAK",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                if (!isOfficialBot) {
                    IconButton(onClick = {
                        selectedGiftRecipientId = conversation.participantIds.firstOrNull { it != currentUser.userId }.orEmpty()
                        showGiftPicker = true
                    }, modifier = Modifier.size(44.dp).clip(CircleShape).background(VibeGold.copy(alpha = 0.16f)).testTag("inbox_send_gift_button")) {
                        Icon(Icons.Filled.CardGiftcard, contentDescription = "Send gift", tint = VibeGold)
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f).height(44.dp).testTag("chat_message_input"),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(start = 14.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicTextField(
                            value = inputText,
                            onValueChange = { inputText = it.take(1000) },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            decorationBox = { innerTextField ->
                                Box(contentAlignment = Alignment.CenterStart) {
                                    if (inputText.isEmpty()) {
                                        Text(
                                            "Write a message...",
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                    innerTextField()
                                }
                            }
                        )
                        IconButton(
                            onClick = { voiceMode = !voiceMode },
                            modifier = Modifier.size(36.dp).testTag("chat_voice_note_button")
                        ) {
                            Icon(
                                Icons.Filled.Mic,
                                contentDescription = "Voice message",
                                tint = VibeCyan,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
                IconButton(
                    enabled = !sendingMessage,
                    onClick = {
                        if (!sendingMessage && (inputText.isNotBlank() || pendingImageUri != null)) {
                            val textToSend = inputText
                            val imageToSend = pendingImageUri
                            val replyToSend = replyTarget
                            inputText = ""
                            pendingImageUri = null
                            replyTarget = null
                            sendingMessage = true
                            onSendMessage(textToSend, imageToSend, replyToSend) { success ->
                                sendingMessage = false
                                if (!success) {
                                    if (inputText.isBlank()) inputText = textToSend
                                    if (pendingImageUri == null) pendingImageUri = imageToSend
                                    if (replyTarget == null) replyTarget = replyToSend
                                }
                            }
                        }
                    },
                    modifier = Modifier.size(48.dp).clip(CircleShape).background(VibeViolet).testTag("chat_send_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send message", tint = Color.White)
                }
            }
    }

        }

    if (showEmojiPicker) {
        val emojiItems = listOf(
            "angry" to R.drawable.emoji_angry, "celebrate" to R.drawable.emoji_celebrate,
            "cry" to R.drawable.emoji_cry, "dizzy" to R.drawable.emoji_dizzy,
            "eat" to R.drawable.emoji_eat, "hug" to R.drawable.emoji_hug,
            "hype" to R.drawable.emoji_hype, "laugh" to R.drawable.emoji_laugh,
            "love" to R.drawable.emoji_love, "party" to R.drawable.emoji_party,
            "sing" to R.drawable.emoji_sing, "sleep" to R.drawable.emoji_sleep
        )
        ModalBottomSheet(onDismissRequest = { showEmojiPicker = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(modifier = Modifier.weight(1f).height(42.dp), color = VibeViolet.copy(alpha = 0.14f), shape = RoundedCornerShape(12.dp)) {
                        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Face, contentDescription = null, tint = VibeViolet)
                            Spacer(Modifier.width(6.dp))
                            Text("Emoji", color = VibeViolet, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Surface(modifier = Modifier.weight(1f).height(42.dp).clickable { showEmojiPicker = false; showGifPicker = true }, color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(12.dp)) {
                        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                            Text("GIF", color = VibeCyan, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                LazyVerticalGrid(columns = GridCells.Fixed(4), modifier = Modifier.height(260.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(emojiItems) { item ->
                        Image(painter = painterResource(item.second), contentDescription = item.first,
                            modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)).clickable {
                                inputText = (inputText + " :" + item.first + ":").trimStart()
                                showEmojiPicker = false
                            }, contentScale = ContentScale.Fit)
                    }
                }
            }
        }
    }

    if (showGifPicker) {
        val gifScope = rememberCoroutineScope()
        fun loadGifs(query: String) {
            gifLoading = true
            gifError = ""
            gifScope.launch {
                try {
                    val apiKey = com.example.BuildConfig.GIPHY_API_KEY.trim()
                    if (apiKey.isBlank()) {
                        gifResults = emptyList()
                        gifError = "GIF service is not configured. Add GIPHY_API_KEY to GitHub Actions secrets and rebuild."
                        return@launch
                    }
                    val items = withContext(Dispatchers.IO) {
                        val encoded = java.net.URLEncoder.encode(query.trim(), "UTF-8")
                        val endpoint = if (encoded.isBlank()) "trending" else "search"
                        val queryPart = if (encoded.isBlank()) "" else "&q=$encoded"
                        val requestUrl = "https://api.giphy.com/v1/gifs/$endpoint?api_key=$apiKey&limit=30&rating=pg$queryPart"
                        val connection = java.net.URL(requestUrl).openConnection() as java.net.HttpURLConnection
                        connection.connectTimeout = 12000
                        connection.readTimeout = 12000
                        try {
                            val responseCode = connection.responseCode
                            val responseStream = if (responseCode in 200..299) connection.inputStream else connection.errorStream
                            val responseText = responseStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                            if (responseCode !in 200..299) {
                                throw IllegalStateException("GIPHY request failed (HTTP $responseCode). Check the API key.")
                            }
                            val json = org.json.JSONObject(responseText)
                            val data = json.getJSONArray("data")
                            (0 until data.length()).mapNotNull { index ->
                                val item = data.getJSONObject(index)
                                val images = item.getJSONObject("images")
                                val rendition = images.optJSONObject("fixed_height") ?: images.optJSONObject("downsized")
                                val url = rendition?.optString("url").orEmpty()
                                if (url.startsWith("https://") && url.contains("giphy.com/")) url to item.optString("id") else null
                            }
                        } finally { connection.disconnect() }
                    }
                    gifResults = items
                    if (items.isEmpty()) gifError = "No GIFs found."
                } catch (error: Exception) {
                    gifError = error.localizedMessage ?: "Could not load GIFs. Check API key and connection."
                } finally { gifLoading = false }
            }
        }
        LaunchedEffect(showGifPicker) { if (showGifPicker && gifResults.isEmpty()) loadGifs("") }
        ModalBottomSheet(onDismissRequest = { showGifPicker = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            Column(Modifier.fillMaxWidth().height(500.dp).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("GIFs · Powered by GIPHY", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = gifSearchText, onValueChange = { gifSearchText = it },
                        modifier = Modifier.weight(1f), singleLine = true, placeholder = { Text("Search GIFs") })
                    Button(onClick = { loadGifs(gifSearchText) }, enabled = !gifLoading) { Text("Search") }
                }
                when {
                    gifLoading -> Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    gifError.isNotBlank() -> Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { Text(gifError, color = MaterialTheme.colorScheme.error) }
                    else -> LazyVerticalGrid(columns = GridCells.Fixed(2), modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(gifResults) { gif ->
                            AsyncImage(model = gif.first, contentDescription = "Select GIF",
                                modifier = Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(10.dp)).clickable {
                                    showGifPicker = false
                                    sendingMessage = true
                                    onSendGif(gif.first, gif.second, replyTarget) { success ->
                                        sendingMessage = false
                                        if (success) replyTarget = null
                                    }
                                }, contentScale = ContentScale.Crop)
                        }
                    }
                }
            }
        }
    }

    if (showGiftPicker && !isOfficialBot) {
        val categories = listOf("All", "Daily", "Love", "Premium", "VIP")
        val recipients = remember(isGroup, conversation, activeUsers, peerId, peerProfile) {
            if (isGroup) conversation.participantIds.mapNotNull { memberId ->
                if (memberId == currentUser.userId) Triple(memberId, currentUser.username.ifBlank { "You" }, currentUser.avatarUrl)
                else {
                    val profile = activeUsers.firstOrNull { it.userId == memberId }
                    Triple(memberId, profile?.username ?: conversation.participantNames[memberId].orEmpty().ifBlank { "Member" },
                        profile?.avatarUrl ?: conversation.participantAvatars[memberId].orEmpty())
                }
            } else listOf(Triple(peerId, headerTitle, headerAvatar))
        }
        val visibleGifts = remember(activeGifts, selectedGiftCategory) {
            if (selectedGiftCategory == "All") activeGifts else activeGifts.filter { it.category.equals(selectedGiftCategory, ignoreCase = true) }
        }
        LaunchedEffect(visibleGifts) {
            if (selectedInboxGift !in visibleGifts) selectedInboxGift = visibleGifts.firstOrNull()
        }
        ModalBottomSheet(
            onDismissRequest = { showGiftPicker = false },
            containerColor = Color(0xFF17131F),
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            dragHandle = {
                Box(Modifier.padding(top = 9.dp, bottom = 5.dp).size(width = 42.dp, height = 4.dp)
                    .background(Color(0xFF77717F), RoundedCornerShape(50)))
            }
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().fillMaxHeight(0.47f)
                    .padding(start = 14.dp, end = 14.dp, top = 2.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (isGroup) {
                    Row(
                        Modifier.fillMaxWidth().height(42.dp).clip(RoundedCornerShape(8.dp))
                            .clickable { showGiftRecipientPicker = true }
                            .background(Color(0xFF24202D)).padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Choose a gifts recipient >", color = Color.White,
                            style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        recipients.firstOrNull { it.first == selectedGiftRecipientId }?.let { member ->
                            VibeAvatar(avatarUrl = member.third, username = member.second, size = 32.dp,
                                modifier = Modifier.border(2.dp, VibePink, CircleShape).padding(2.dp))
                        }
                    }
                } else {
                    Row(Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically) {
                        VibeAvatar(avatarUrl = headerAvatar, username = headerTitle, size = 32.dp,
                            modifier = Modifier.border(2.dp, VibePink, CircleShape).padding(2.dp))
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(18.dp), contentPadding = PaddingValues(horizontal = 2.dp)) {
                    items(categories) { category ->
                        Column(
                            modifier = Modifier.clickable { selectedGiftCategory = category }.padding(vertical = 5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(category, color = if (selectedGiftCategory == category) VibePink else Color(0xFFAAA2B5),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selectedGiftCategory == category) FontWeight.Bold else FontWeight.Normal)
                            if (selectedGiftCategory == category) Spacer(Modifier.padding(top = 3.dp).width(23.dp).height(2.dp).background(VibePink, RoundedCornerShape(2.dp)))
                        }
                    }
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentPadding = PaddingValues(top = 2.dp, bottom = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    items(visibleGifts, key = { it.id }) { gift ->
                        val chosen = selectedInboxGift?.id == gift.id
                        Column(
                            modifier = Modifier.fillMaxWidth()
                                .background(if (chosen) Color(0xFF393047).copy(alpha = 0.8f) else Color.Transparent, RoundedCornerShape(9.dp))
                                .border(if (chosen) 1.dp else 0.dp, if (chosen) VibePink else Color.Transparent, RoundedCornerShape(9.dp))
                                .clickable { selectedInboxGift = gift }
                                .padding(vertical = 3.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            GiftCatalogArtwork(gift = gift, modifier = Modifier.size(54.dp))
                            Text(gift.name, color = Color(0xFFF4EDF8), style = MaterialTheme.typography.labelSmall, maxLines = 1, textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("🪙", fontSize = 11.sp)
                                Text("${gift.coinCost}", color = Color.White, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                val chosenGift = selectedInboxGift
                val totalCost = (chosenGift?.coinCost ?: 0L) * selectedGiftQuantity
                var comboMenuExpanded by remember { mutableStateOf(false) }
                Row(
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Surface(shape = RoundedCornerShape(9.dp), color = Color(0xFF302A3A)) {
                        Row(Modifier.padding(horizontal = 7.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("🪙", fontSize = 15.sp)
                            Spacer(Modifier.width(3.dp))
                            Text("${currentUser.coinBalance}", color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Surface(
                            shape = RoundedCornerShape(9.dp), color = Color(0xFF302A3A),
                            modifier = Modifier.clickable { comboMenuExpanded = true }.testTag("inbox_gift_combo_selector")
                        ) {
                            Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("${selectedGiftQuantity}x", color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                Text("⌃", color = Color(0xFFAAA2B5), style = MaterialTheme.typography.titleMedium)
                            }
                        }
                        DropdownMenu(expanded = comboMenuExpanded, onDismissRequest = { comboMenuExpanded = false }, containerColor = Color(0xFF302A3A)) {
                            listOf(1L, 5L, 10L, 50L, 99L).forEach { qty ->
                                DropdownMenuItem(
                                    text = { Text("${qty}x", color = if (selectedGiftQuantity == qty) VibePink else Color.White,
                                        fontWeight = if (selectedGiftQuantity == qty) FontWeight.Bold else FontWeight.Normal) },
                                    onClick = { selectedGiftQuantity = qty; comboMenuExpanded = false }
                                )
                            }
                        }
                    }
                    Button(
                        onClick = {
                            if (chosenGift != null) {
                                val recipient = if (isGroup) selectedGiftRecipientId else peerId
                                onSendGift(chosenGift, selectedGiftQuantity, recipient)
                                showGiftPicker = false
                                selectedGiftQuantity = 1L
                            }
                        },
                        enabled = chosenGift != null && totalCost <= currentUser.coinBalance &&
                            (!isGroup || recipients.any { it.first == selectedGiftRecipientId }),
                        colors = ButtonDefaults.buttonColors(containerColor = VibePink),
                        contentPadding = PaddingValues(horizontal = 13.dp, vertical = 0.dp),
                        modifier = Modifier.height(42.dp).testTag("inbox_confirm_send_gift_button")
                    ) { Text("SEND", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge) }
                }
            }
        }
    }

    if (showGiftRecipientPicker) {
        val groupRecipients = conversation.participantIds.filter { it != currentUser.userId }.mapNotNull { memberId ->
            val profile = activeUsers.firstOrNull { it.userId == memberId }
            Triple(memberId, profile?.username ?: conversation.participantNames[memberId].orEmpty().ifBlank { "Member" },
                profile?.avatarUrl ?: conversation.participantAvatars[memberId].orEmpty())
        }
        AlertDialog(
            onDismissRequest = { showGiftRecipientPicker = false },
            title = { Text("Choose a gifts recipient") },
            text = {
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    items(groupRecipients, key = { it.first }) { member ->
                        Row(Modifier.fillMaxWidth().clickable {
                            selectedGiftRecipientId = member.first
                            showGiftRecipientPicker = false
                        }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            VibeAvatar(avatarUrl = member.third, username = member.second, size = 42.dp)
                            Text(member.second, color = Color.White)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showGiftRecipientPicker = false }) { Text("Close") } }
        )
    }

    GiftBurstOverlay(event = inboxGiftBurst, onFinished = { inboxGiftBurst = null }, modifier = Modifier.fillMaxSize())

    if (showReportDialog) {
        ReportUserOrRoomDialog(
            targetName = headerTitle,
            onDismiss = { showReportDialog = false },
            onSubmit = { reason, details ->
                onSubmitReport("USER", peerId, headerTitle, reason, details)
                showReportDialog = false
            }
        )
    }

    if (showGroupInfoSheet && isGroup) {
        GroupInfoSheet(
            currentUser = currentUser,
            conversation = conversation,
            activeUsers = activeUsers,
            followingList = followingList,
            blockedUserIds = blockedUserIds,
            onInspectMember = { memberId ->
                showGroupInfoSheet = false
                onInspectPeer(memberId)
            },
            onUpdateDetails = { newName, newAvatar ->
                onUpdateGroupDetails(newName, newAvatar)
            },
            onAddMembers = { newMembers ->
                onAddGroupMembers(newMembers)
            },
            onRemoveMember = { memberId ->
                onRemoveGroupMember(memberId)
            },
            onLeaveGroup = {
                showGroupInfoSheet = false
                onLeaveGroup()
            },
            onDismiss = { showGroupInfoSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewChatPickerSheet(
    users: List<UserProfile>,
    onPickUser: (UserProfile) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text("Start Private Chat", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            if (users.isEmpty()) {
                item {
                    Text("No other users available yet.", style = MaterialTheme.typography.bodySmall)
                }
            } else {
                items(users, key = { it.userId }) { user ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPickUser(user) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        VibeAvatar(user.avatarUrl, user.username, size = 44.dp, vipLevel = if (user.isVipActive) user.vipLevel else 0L)
                        Column {
                            Text(user.username, fontWeight = FontWeight.SemiBold)
                            Text(user.vibeId, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateGroupSheet(
    followingCandidates: List<UserProfile>,
    onCreateGroup: (groupName: String, groupAvatarUrl: String, members: List<UserProfile>) -> Unit,
    onDismiss: () -> Unit
) {
    var groupName by remember { mutableStateOf("") }
    var groupAvatarUrl by remember { mutableStateOf("") }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { groupAvatarUrl = it.toString() }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .testTag("create_group_sheet"),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.GroupAdd, contentDescription = null, tint = VibeViolet)
                    Text("Create Group Chat", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
            }
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .clickable {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .testTag("create_group_pick_photo_button")
                    ) {
                        VibeAvatar(
                            avatarUrl = groupAvatarUrl,
                            username = groupName.ifBlank { "Group" },
                            size = 58.dp
                        )
                    }
                    OutlinedTextField(
                        value = groupName,
                        onValueChange = { groupName = it.take(60) },
                        label = { Text("Group Name") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("create_group_name_input")
                    )
                }
            }
            item {
                Text(
                    text = "Select Following Members (${selectedIds.size} selected)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = VibeCyan
                )
            }
            if (followingCandidates.isEmpty()) {
                item {
                    Text(
                        text = "Follow users in Explore or Rooms first to add them to a group chat.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(followingCandidates, key = { "grp_cand_${it.userId}" }) { member ->
                    val checked = member.userId in selectedIds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedIds = if (checked) selectedIds - member.userId else selectedIds + member.userId
                            }
                            .padding(vertical = 4.dp)
                            .testTag("create_group_member_${member.userId}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            VibeAvatar(member.avatarUrl, member.username, size = 45.dp, vipLevel = if (member.isVipActive) member.vipLevel else 0L)
                            Column {
                                Text(member.username, fontWeight = FontWeight.SemiBold)
                                if (member.vibeId.isNotBlank()) {
                                    Text(member.vibeId, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { isChecked ->
                                selectedIds = if (isChecked) selectedIds + member.userId else selectedIds - member.userId
                            }
                        )
                    }
                }
            }
            item {
                Button(
                    onClick = {
                        val chosen = followingCandidates.filter { it.userId in selectedIds }
                        onCreateGroup(groupName.trim(), groupAvatarUrl.trim(), chosen)
                    },
                    enabled = groupName.isNotBlank() && selectedIds.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = VibeViolet),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("confirm_create_group_button")
                ) {
                    Text("Create Group (${selectedIds.size})", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GroupInfoSheet(
    currentUser: UserProfile,
    conversation: Conversation,
    activeUsers: List<UserProfile>,
    followingList: List<FollowEdge>,
    blockedUserIds: List<String>,
    onInspectMember: (String) -> Unit,
    onUpdateDetails: (String, String) -> Unit,
    onAddMembers: (List<UserProfile>) -> Unit,
    onRemoveMember: (String) -> Unit,
    onLeaveGroup: () -> Unit,
    onDismiss: () -> Unit
) {
    val isGroupManager = currentUser.userId == conversation.ownerId || currentUser.userId in conversation.adminIds
    var editedName by remember(conversation.groupName) { mutableStateOf(conversation.groupName) }
    var editedAvatar by remember(conversation.groupAvatarUrl) { mutableStateOf(conversation.groupAvatarUrl) }
    var showAddPicker by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { editedAvatar = it.toString() }
    }

    val addableFollowing = remember(followingList, activeUsers, conversation.participantIds, blockedUserIds) {
        followingList
            .filter {
                it.peerId.isNotBlank() &&
                    it.peerId !in conversation.participantIds &&
                    it.peerId !in blockedUserIds
            }
            .map { edge ->
                activeUsers.firstOrNull { it.userId == edge.peerId }
                    ?: UserProfile(
                        userId = edge.peerId,
                        username = edge.peerName.ifBlank { "VibeUser" },
                        avatarUrl = edge.peerAvatarUrl,
                        gender = edge.peerGender
                    )
            }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .testTag("group_info_sheet"),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Group, contentDescription = null, tint = VibeCyan)
                    Text("Group Chat Settings", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
            }
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .then(
                                if (isGroupManager) {
                                    Modifier.clickable {
                                        photoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                } else {
                                    Modifier
                                }
                            )
                            .testTag("group_edit_photo_button")
                    ) {
                        VibeAvatar(
                            avatarUrl = editedAvatar,
                            username = editedName.ifBlank { "Group" },
                            size = 58.dp
                        )
                    }
                    OutlinedTextField(
                        value = editedName,
                        onValueChange = { if (isGroupManager) editedName = it.take(60) },
                        label = { Text("Group Name") },
                        enabled = isGroupManager,
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (isGroupManager) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { onUpdateDetails(editedName.trim(), editedAvatar.trim()) },
                        enabled = editedName.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = VibeViolet),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("group_save_details_button")
                    ) {
                        Text("Save Group Info", fontWeight = FontWeight.Bold)
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Members (${conversation.participantIds.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = VibeCyan
                    )
                    if (isGroupManager) {
                        TextButton(
                            onClick = { showAddPicker = !showAddPicker },
                            modifier = Modifier.testTag("group_toggle_add_members")
                        ) {
                            Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (showAddPicker) "Done" else "Add Members")
                        }
                    }
                }
            }

            if (showAddPicker && isGroupManager) {
                if (addableFollowing.isEmpty()) {
                    item {
                        Text(
                            text = "All people you follow are already in this group.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(addableFollowing, key = { "add_grp_${it.userId}" }) { candidate ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = VibeCyan.copy(alpha = 0.08f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    VibeAvatar(candidate.avatarUrl, candidate.username, size = 34.dp)
                                    Text(candidate.username, fontWeight = FontWeight.Medium)
                                }
                                OutlinedButton(onClick = { onAddMembers(listOf(candidate)) }) {
                                    Text("Add")
                                }
                            }
                        }
                    }
                }
            }

            items(conversation.participantIds, key = { "grp_mem_$it" }) { memberId ->
                val profile = activeUsers.firstOrNull { it.userId == memberId }
                val memberName = profile?.username ?: conversation.participantNames[memberId] ?: "VibeUser"
                val memberAvatar = profile?.avatarUrl ?: conversation.participantAvatars[memberId] ?: ""
                val isGroupOwner = memberId == conversation.ownerId
                val isAdmin = memberId in conversation.adminIds
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onInspectMember(memberId) }
                        .padding(vertical = 4.dp)
                        .testTag("group_member_row_$memberId"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        VibeAvatar(memberAvatar, memberName, size = 45.dp, vipLevel = profile?.let { if (it.isVipActive) it.vipLevel else 0L } ?: 0L)
                        Column {
                            VipShiningNameText(
                                text = memberName,
                                vipLevel = profile?.let { if (it.isVipActive) it.vipLevel else 0L } ?: 0L,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                            if (isGroupOwner || isAdmin) {
                                Text(
                                    text = if (isGroupOwner) "Group Owner" else "Group Admin",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VibeGold
                                )
                            }
                        }
                    }
                    if (isGroupManager && !isGroupOwner && memberId != currentUser.userId) {
                        IconButton(
                            onClick = { onRemoveMember(memberId) },
                            modifier = Modifier.testTag("group_remove_member_$memberId")
                        ) {
                            Icon(Icons.Filled.PersonRemove, contentDescription = "Remove $memberName", tint = VibeCoral)
                        }
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = onLeaveGroup,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = VibeCoral),
                    border = BorderStroke(1.dp, VibeCoral.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("group_leave_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Leave Group", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsCenterSheet(
    currentUserId: String,
    notifications: List<AppNotification>,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: () -> Unit = {},
    onOpenRoomById: (String) -> Unit,
    onOpenConversationById: (String) -> Unit = {},
    onOpenUserById: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    var respondingInviteId by remember { mutableStateOf<String?>(null) }
    var inviteResponseMessage by remember { mutableStateOf("") }
    val relationshipFirestore = remember { FirebaseFirestore.getInstance() }
    val bffSpaceRepository = remember { BffSpaceRepository() }
    var d1Invites by remember(currentUserId) { mutableStateOf<List<BffIncomingInvite>>(emptyList()) }
    var d1InviteLoading by remember(currentUserId) { mutableStateOf(true) }
    var d1InviteError by remember(currentUserId) { mutableStateOf("") }
    val inviteScope = rememberCoroutineScope()
    LaunchedEffect(currentUserId) {
        d1InviteLoading = true
        d1InviteError = ""
        try {
            d1Invites = bffSpaceRepository.loadIncomingInvites(currentUserId)
        } catch (error: Exception) {
            d1InviteError = error.localizedMessage ?: "Could not load invitations."
        } finally {
            d1InviteLoading = false
        }
    }
    val hasUnread = notifications.any { !it.read }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Notifications", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    if (hasUnread) {
                        TextButton(
                            onClick = onMarkAllRead,
                            modifier = Modifier.testTag("mark_all_notifications_read")
                        ) {
                            Text("Mark All Read")
                        }
                    }
                }
            }

            if (d1InviteLoading) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Checking relationship invitations…", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            if (d1InviteError.isNotBlank()) {
                item {
                    Text(
                        d1InviteError,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                    )
                }
            }
            items(d1Invites, key = { "d1-invite-${it.inviteId}" }) { invite ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = VibeViolet.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, VibeViolet.copy(alpha = 0.28f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            VibeAvatar(
                                avatarUrl = invite.inviterAvatarUrl.ifBlank { "firestore-avatar://${invite.inviterId}" },
                                username = invite.inviterName,
                                size = 44.dp
                            )
                            Column(Modifier.weight(1f)) {
                                Text("${invite.inviterName} sent you a ${invite.tagType.lowercase().replaceFirstChar { it.uppercase() }} invitation", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    invite.proposalMessage.ifBlank { "Would you like to accept this invitation?" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text("NEW", style = MaterialTheme.typography.labelSmall, color = VibePink, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            "Familiarity: ${invite.familiarityPoints}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                modifier = Modifier.weight(1f),
                                enabled = respondingInviteId == null,
                                onClick = {
                                    respondingInviteId = invite.inviteId
                                    inviteResponseMessage = ""
                                    inviteScope.launch {
                                        try {
                                            bffSpaceRepository.respondToIncomingInvite(currentUserId, invite.inviteId, true)
                                            d1Invites = d1Invites.filterNot { it.inviteId == invite.inviteId }
                                            inviteResponseMessage = "Invitation accepted."
                                        } catch (error: Exception) {
                                            inviteResponseMessage = error.localizedMessage ?: "Could not accept invitation."
                                        } finally {
                                            respondingInviteId = null
                                        }
                                    }
                                }
                            ) { Text(if (respondingInviteId == invite.inviteId) "Please wait…" else "Accept") }
                            OutlinedButton(
                                modifier = Modifier.weight(1f),
                                enabled = respondingInviteId == null,
                                onClick = {
                                    respondingInviteId = invite.inviteId
                                    inviteResponseMessage = ""
                                    inviteScope.launch {
                                        try {
                                            bffSpaceRepository.respondToIncomingInvite(currentUserId, invite.inviteId, false)
                                            d1Invites = d1Invites.filterNot { it.inviteId == invite.inviteId }
                                            inviteResponseMessage = "Invitation rejected."
                                        } catch (error: Exception) {
                                            inviteResponseMessage = error.localizedMessage ?: "Could not reject invitation."
                                        } finally {
                                            respondingInviteId = null
                                        }
                                    }
                                }
                            ) { Text("Reject") }
                        }
                    }
                }
            }
            if (inviteResponseMessage.isNotBlank() && respondingInviteId == null) {
                item {
                    Text(inviteResponseMessage, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
            if (notifications.isEmpty() && d1Invites.isEmpty() && !d1InviteLoading) {
                item {
                    Text(
                        text = "You're all caught up! Followers, gifts, invites & messages appear here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(notifications, key = { it.id }) { item ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (!item.read) VibeViolet.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (item.type == "RELATIONSHIP_INVITE") Modifier
                                else Modifier.clickable {
                                    onMarkRead(item.id)
                                    when (item.type) {
                                        "ROOM_INVITE", "GIFT" -> if (item.targetId.isNotBlank()) onOpenRoomById(item.targetId)
                                        "MESSAGE" -> if (item.targetId.isNotBlank()) onOpenConversationById(item.targetId)
                                        "FOLLOW" -> if (item.senderId.isNotBlank()) onOpenUserById(item.senderId)
                                    }
                                }
                            )
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (item.type == "RELATIONSHIP_INVITE") {
                                    VibeAvatar(
                                        avatarUrl = item.senderAvatarUrl.ifBlank { "firestore-avatar://${item.senderId}" },
                                        username = item.senderName.ifBlank { "Friend" },
                                        size = 44.dp
                                    )
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(item.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (!item.read) {
                                    Text("NEW", style = MaterialTheme.typography.labelSmall, color = VibePink, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (item.type == "RELATIONSHIP_INVITE") {
                                RelationshipProposalPreview(inviteId = item.targetId)
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            respondingInviteId = item.targetId
                                            inviteResponseMessage = ""
                                            respondRelationshipInviteFree(
                                                firestore = relationshipFirestore,
                                                inviteId = item.targetId,
                                                currentUserId = currentUserId,
                                                accept = true,
                                                onSuccess = {
                                                    respondingInviteId = null
                                                    onMarkRead(item.id)
                                                    inviteResponseMessage = "Invitation accepted! Your BFF tag is now active."
                                                },
                                                onFailure = { message ->
                                                    respondingInviteId = null
                                                    inviteResponseMessage = message
                                                }
                                            )
                                        },
                                        enabled = respondingInviteId == null && item.targetId.isNotBlank()
                                    ) {
                                        Text(if (respondingInviteId == item.targetId) "Please wait…" else "Accept")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            respondingInviteId = item.targetId
                                            inviteResponseMessage = ""
                                            respondRelationshipInviteFree(
                                                firestore = relationshipFirestore,
                                                inviteId = item.targetId,
                                                currentUserId = currentUserId,
                                                accept = false,
                                                onSuccess = {
                                                    respondingInviteId = null
                                                    onMarkRead(item.id)
                                                    inviteResponseMessage = "Relationship invitation declined."
                                                },
                                                onFailure = { message ->
                                                    respondingInviteId = null
                                                    inviteResponseMessage = message
                                                }
                                            )
                                        },
                                        enabled = respondingInviteId == null && item.targetId.isNotBlank()
                                    ) {
                                        Text("Reject")
                                    }
                                }
                                if (inviteResponseMessage.isNotBlank() && respondingInviteId == null) {
                                    Text(
                                        inviteResponseMessage,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun RelationshipProposalPreview(inviteId: String) {
    var tagType by remember(inviteId) { mutableStateOf("COUPLE") }
    var ringId by remember(inviteId) { mutableStateOf("") }
    var ringName by remember(inviteId) { mutableStateOf("Couple Ring") }
    var proposalMessage by remember(inviteId) { mutableStateOf("A little ring, a special promise. Will you be my partner? 💍") }
    DisposableEffect(inviteId) {
        val registration = FirebaseFirestore.getInstance()
            .collection("relationship_invites").document(inviteId)
            .addSnapshotListener { snapshot, _ ->
                tagType = snapshot?.getString("tagType").orEmpty().ifBlank { "COUPLE" }
                ringId = snapshot?.getString("ringId").orEmpty()
                ringName = snapshot?.getString("ringName").orEmpty().ifBlank { "Couple Ring" }
                proposalMessage = snapshot?.getString("proposalMessage").orEmpty().ifBlank {
                    when (tagType) {
                        "CONFIDANT" -> "Would you like to be my Confidant?"
                        "BESTIE" -> "Would you like to be my Bestie?"
                        "BRO" -> "Would you like to be my Bro?"
                        else -> "A little ring, a special promise. Will you be my partner? 💍"
                    }
                }
            }
        onDispose { registration.remove() }
    }
    val isCouple = tagType == "COUPLE"
    val label = tagType.lowercase().replaceFirstChar { it.uppercase() }
    val transition = rememberInfiniteTransition(label = "proposal-ring")
    val scale by transition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "proposal-ring-scale"
    )
    Surface(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp),
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFFFFF5FA),
        border = BorderStroke(1.dp, Color(0xFFEAB6D0))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                if (isCouple) "A SPECIAL COUPLE PROPOSAL" else "A SPECIAL $label INVITATION",
                color = Color(0xFFB34D83), fontWeight = FontWeight.ExtraBold, fontSize = 12.sp
            )
            if (isCouple) {
                Image(
                    painter = painterResource(id = com.example.R.drawable.butterfly_love_ring),
                    contentDescription = ringName,
                    modifier = Modifier.size(148.dp).graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    },
                    contentScale = ContentScale.Fit
                )
                Text(ringName, color = Color(0xFF713A79), fontWeight = FontWeight.Bold)
            }
            Text(
                proposalMessage,
                color = Color(0xFF49364E),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
        }
    }
}



private data class VisitorRow(
    val id: String,
    val name: String,
    val avatarUrl: String,
    val visitedAt: Timestamp?
)

@Composable
private fun VisitorsCenterScreen(
    currentUser: UserProfile,
    onBack: () -> Unit,
    onOpenUserById: (String) -> Unit,
    onViewed: () -> Unit
) {
    val db = remember { FirebaseFirestore.getInstance() }
    var visitors by remember { mutableStateOf<List<VisitorRow>>(emptyList()) }
    var totalVisitors by remember { mutableStateOf(0L) }
    var subscriptionExpiry by remember { mutableStateOf<Timestamp?>(null) }
    var loading by remember { mutableStateOf(true) }
    var purchasing by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var hasAccess by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { onViewed() }

    val purchase: (Int) -> Unit = { days ->
        purchasing = true
        message = ""
        db.runTransaction { tx ->
            val ref = db.collection("users").document(currentUser.userId)
            val snap = tx.get(ref)
            val balance = snap.getLong("coinBalance") ?: 0L
            val currentExpiry = snap.getTimestamp("visitorsExpiresAt")?.toDate()?.time ?: 0L
            val price = if (days == 3) 50000L else 500000L
            if (balance < price) throw IllegalStateException("Not enough coins.")
            val expiry = maxOf(System.currentTimeMillis(), currentExpiry) + days * 24L * 60L * 60L * 1000L
            tx.update(ref, mapOf(
                "coinBalance" to balance - price,
                "visitorsExpiresAt" to Timestamp(java.util.Date(expiry)),
                "visitorsSubscriptionUpdatedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ))
        }.addOnSuccessListener {
            purchasing = false
            message = "Visitors subscription extended by $days days."
        }.addOnFailureListener { error ->
            purchasing = false
            message = error.localizedMessage ?: "Purchase failed. Try again."
        }
    }

    DisposableEffect(currentUser.userId, hasAccess) {
        val profileListener = db.collection("users").document(currentUser.userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    message = "Unable to load visitor information."
                    loading = false
                    return@addSnapshotListener
                }
                subscriptionExpiry = snapshot?.getTimestamp("visitorsExpiresAt")
                totalVisitors = (snapshot?.getLong("totalVisitors") ?: 0L).coerceAtLeast(0L)
                hasAccess = subscriptionExpiry?.toDate()?.time?.let { it > System.currentTimeMillis() } == true
                loading = false
            }
        val visitorsListener = if (hasAccess) {
            db.collection("users").document(currentUser.userId)
                .collection("visitors")
                .orderBy("visitedAt", Query.Direction.DESCENDING)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) return@addSnapshotListener
                    visitors = snapshot?.documents.orEmpty().map { doc ->
                        VisitorRow(
                            id = doc.id,
                            name = doc.getString("visitorName") ?: "VibeUser",
                            avatarUrl = doc.getString("visitorAvatarUrl").orEmpty(),
                            visitedAt = doc.getTimestamp("visitedAt")
                        )
                    }
                }
        } else null
        onDispose {
            profileListener.remove()
            visitorsListener?.remove()
            if (!hasAccess) visitors = emptyList()
        }
    }

    LaunchedEffect(subscriptionExpiry) {
        val expiryMillis = subscriptionExpiry?.toDate()?.time ?: return@LaunchedEffect
        val remaining = expiryMillis - System.currentTimeMillis()
        if (remaining > 0L) {
            kotlinx.coroutines.delay(remaining)
            hasAccess = false
            visitors = emptyList()
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text("Visitors", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
        if (loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = VibeCyan)
            }
        } else if (!hasAccess) {
            Column(
                Modifier.fillMaxWidth().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(shape = RoundedCornerShape(16.dp), color = VibeCyan.copy(alpha = 0.08f), border = BorderStroke(1.dp, VibeCyan.copy(alpha = 0.3f))) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Total Visitors", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Unique profile visitors", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(totalVisitors.toString(), style = MaterialTheme.typography.headlineMedium, color = VibeCyan, fontWeight = FontWeight.Bold)
                    }
                }
                Text("See who visited your profile", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Subscribe to see who visited your profile. Your visit history will be saved.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Surface(shape = RoundedCornerShape(18.dp), color = VibeCyan.copy(alpha = 0.08f), border = BorderStroke(1.dp, VibeCyan.copy(alpha = 0.35f))) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("3 Days", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("50,000 coins", color = VibeGold, fontWeight = FontWeight.Bold)
                        Button(onClick = { purchase(3) }, enabled = !purchasing, modifier = Modifier.fillMaxWidth()) {
                            Text(if (purchasing) "Please wait..." else "Buy for 50,000 coins")
                        }
                    }
                }
                Surface(shape = RoundedCornerShape(18.dp), color = VibeGold.copy(alpha = 0.08f), border = BorderStroke(1.dp, VibeGold.copy(alpha = 0.35f))) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("30 Days", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("5,00,000 coins", color = VibeGold, fontWeight = FontWeight.Bold)
                        Button(onClick = { purchase(30) }, enabled = !purchasing, modifier = Modifier.fillMaxWidth()) {
                            Text(if (purchasing) "Please wait..." else "Buy for 5,00,000 coins")
                        }
                    }
                }
                if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
                Surface(shape = RoundedCornerShape(16.dp), color = VibeCyan.copy(alpha = 0.08f), border = BorderStroke(1.dp, VibeCyan.copy(alpha = 0.3f))) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Total Visitors", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Unique profile visitors", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(totalVisitors.toString(), style = MaterialTheme.typography.headlineMedium, color = VibeCyan, fontWeight = FontWeight.Bold)
                    }
                }
                Text("Subscription active", color = VibeEmerald, fontWeight = FontWeight.Bold)
                Text(
                    "Valid till " + (subscriptionExpiry?.toDate()?.let {
                        SimpleDateFormat("dd MMM yyyy, hh:mm:ss a", Locale.getDefault()).format(it)
                    } ?: ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (message.isNotBlank()) Text(message, style = MaterialTheme.typography.bodySmall)
            }
            if (visitors.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text("No profile visits yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(visitors, key = { it.id }) { visitor ->
                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)) {
                            Row(
                                Modifier.fillMaxWidth().clickable { onOpenUserById(visitor.id) }.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                VibeAvatar(visitor.avatarUrl, visitor.name, size = 46.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(visitor.name, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        visitor.visitedAt?.toDate()?.let { formatVisitorAge(it.time) } ?: "Just now",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}


@OptIn(ExperimentalFoundationApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun FamilyInboxChatScreen(
    familyId: String,
    familyName: String,
    familyCoverUrl: String,
    currentUser: UserProfile,
    onBack: () -> Unit,
    onOpenFamilyScreen: () -> Unit = {}
) {
    val db = remember { FirebaseFirestore.getInstance() }
    val context = androidx.compose.ui.platform.LocalContext.current
    var messages by remember { mutableStateOf<List<Map<String, Any>>>(emptyList()) }
    var messageText by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var sendError by remember { mutableStateOf<String?>(null) }
    var fullScreenFamilyImage by remember { mutableStateOf<String?>(null) }
    var replyTarget by remember { mutableStateOf<Map<String, Any>?>(null) }
    var activeMenuId by remember { mutableStateOf<String?>(null) }
    var familyVoiceMode by remember { mutableStateOf(false) }
    var recording by remember { mutableStateOf(false) }
    var recordingPaused by remember { mutableStateOf(false) }
    var recordingElapsedMs by remember { mutableStateOf(0L) }
    var recorder by remember { mutableStateOf<android.media.MediaRecorder?>(null) }
    var recordingFile by remember { mutableStateOf<java.io.File?>(null) }
    var recordingStartedAt by remember { mutableStateOf(0L) }
    var playingMessageId by remember { mutableStateOf<String?>(null) }
    var player by remember { mutableStateOf<android.media.MediaPlayer?>(null) }
    var familyMembers by remember(familyId) { mutableStateOf<List<Map<String, Any>>>(emptyList()) }
    var showFamilyGifPicker by remember { mutableStateOf(false) }
    var familyGifQuery by remember { mutableStateOf("") }
    var familyGifResults by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var familyGifLoading by remember { mutableStateOf(false) }
    var familyGifError by remember { mutableStateOf("") }
    var showFamilyGiftPicker by remember { mutableStateOf(false) }
    var selectedFamilyGift by remember { mutableStateOf<GiftCatalogItem?>(null) }
    var selectedFamilyGiftRecipient by remember { mutableStateOf<String?>(null) }
    var selectedFamilyGiftQuantity by remember { mutableStateOf(1L) }
    var selectedFamilyGiftCategory by remember { mutableStateOf("All") }
    var sendingFamilyGift by remember { mutableStateOf(false) }
    val familyGiftCatalog = remember { VibeCatalogDefaults.defaultGifts.filter { it.active && it.coinCost > 0L } }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null && !sending) {
            sending = true
            sendError = null
            try {
                val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, bounds) }
                require(bounds.outWidth > 0 && bounds.outHeight > 0) { "Invalid image selected." }
                var sample = 1
                while (bounds.outWidth / sample > 1280 || bounds.outHeight / sample > 1280) sample *= 2
                val opts = android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
                val bitmap = context.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, opts) }
                    ?: error("Could not read selected photo.")
                val output = java.io.ByteArrayOutputStream()
                bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 76, output)
                bitmap.recycle()
                val encoded = Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
                require(encoded.length <= 819200) { "Photo is too large. Choose a smaller image." }
                val photoPayload = mutableMapOf<String, Any>(
                    "senderId" to currentUser.userId, "senderName" to currentUser.username,
                    "senderAvatarUrl" to currentUser.avatarUrl, "text" to "", "type" to "IMAGE",
                    "imageData" to encoded, "createdAt" to FieldValue.serverTimestamp()
                )
                replyTarget?.let { target ->
                    photoPayload["replyToId"] = target["messageId"] as? String ?: ""
                    photoPayload["replyToSenderId"] = target["senderId"] as? String ?: ""
                    photoPayload["replyToSenderName"] = target["senderName"] as? String ?: "Member"
                    photoPayload["replyToText"] = (target["text"] as? String).orEmpty().ifBlank { when (target["type"] as? String) { "IMAGE" -> "Photo"; "VOICE" -> "Voice note"; else -> "Message" } }.take(300)
                }
                db.collection("families").document(familyId).collection("messages").add(photoPayload)
                    .addOnSuccessListener { sending = false; replyTarget = null }
                    .addOnFailureListener { sending = false; sendError = it.localizedMessage ?: "Photo could not be sent." }
            } catch (e: Exception) {
                sending = false
                sendError = e.localizedMessage ?: "Photo could not be prepared."
            }
        }
    }
    fun startFamilyVoiceRecording() {
        try {
            val file = java.io.File(context.cacheDir, "family_voice_${System.currentTimeMillis()}.m4a")
            val mediaRecorder = android.media.MediaRecorder()
            mediaRecorder.setAudioSource(android.media.MediaRecorder.AudioSource.MIC)
            mediaRecorder.setOutputFormat(android.media.MediaRecorder.OutputFormat.MPEG_4)
            mediaRecorder.setAudioEncoder(android.media.MediaRecorder.AudioEncoder.AAC)
            mediaRecorder.setAudioEncodingBitRate(32000)
            mediaRecorder.setAudioSamplingRate(22050)
            mediaRecorder.setOutputFile(file.absolutePath)
            mediaRecorder.prepare()
            mediaRecorder.start()
            recorder = mediaRecorder
            recordingFile = file
            recordingStartedAt = android.os.SystemClock.elapsedRealtime()
            recordingElapsedMs = 0L
            recordingPaused = false
            recording = true
        } catch (e: Exception) { sendError = e.localizedMessage ?: "Could not start voice recording." }
    }
    val recordPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) sendError = "Hold the mic to record a voice note."
        else sendError = "Microphone permission is required to record a voice note."
    }

    LaunchedEffect(recording, recordingPaused) {
        while (recording && !recordingPaused) {
            kotlinx.coroutines.delay(250)
            recordingElapsedMs = (recordingElapsedMs + 250L).coerceAtMost(120000L)
        }
    }

    fun discardFamilyRecording() {
        try { recorder?.run { reset(); release() } } catch (_: Exception) {}
        recorder = null; recording = false; recordingPaused = false
        recordingElapsedMs = 0L; recordingStartedAt = 0L
        try { recordingFile?.delete() } catch (_: Exception) {}
        recordingFile = null
    }

    fun toggleFamilyRecordingPause() {
        val activeRecorder = recorder ?: return
        if (android.os.Build.VERSION.SDK_INT < 24) return
        try {
            if (recordingPaused) { activeRecorder.resume(); recordingPaused = false }
            else { activeRecorder.pause(); recordingPaused = true }
        } catch (e: Exception) { sendError = e.localizedMessage ?: "Could not pause recording." }
    }

    fun sendFamilyVoiceRecording() {
        try {
            recorder?.stop(); recorder?.release(); recorder = null
            recording = false; recordingPaused = false
            val file = recordingFile ?: return
            if (!file.exists()) return
            val durationMs = recordingElapsedMs.coerceIn(1L, 120000L)
            val encoded = Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
            if (encoded.length > 700000) { sendError = "Voice note is too large. Record a shorter note."; discardFamilyRecording(); return }
            sending = true
            val voicePayload = mutableMapOf<String, Any>(
                "senderId" to currentUser.userId, "senderName" to currentUser.username,
                "senderAvatarUrl" to currentUser.avatarUrl, "text" to "", "type" to "VOICE",
                "voiceData" to encoded, "voiceDurationMs" to durationMs,
                "createdAt" to FieldValue.serverTimestamp()
            )
            replyTarget?.let { target ->
                voicePayload["replyToId"] = target["messageId"] as? String ?: ""
                voicePayload["replyToSenderId"] = target["senderId"] as? String ?: ""
                voicePayload["replyToSenderName"] = target["senderName"] as? String ?: "Member"
                voicePayload["replyToText"] = (target["text"] as? String).orEmpty().ifBlank { when (target["type"] as? String) { "IMAGE" -> "Photo"; "VOICE" -> "Voice note"; else -> "Message" } }.take(300)
            }
            db.collection("families").document(familyId).collection("messages").add(voicePayload)
                .addOnSuccessListener { sending = false; file.delete(); recordingFile = null; recordingStartedAt = 0L; recordingElapsedMs = 0L; replyTarget = null }
                .addOnFailureListener { sending = false; sendError = it.localizedMessage ?: "Voice note could not be sent." }
        } catch (e: Exception) { sendError = e.localizedMessage ?: "Could not finish voice note."; discardFamilyRecording() }
    }

    DisposableEffect(familyId) {
        val memberListener = db.collection("families").document(familyId).collection("members")
            .addSnapshotListener { snapshot, error ->
                if (error != null) sendError = error.localizedMessage ?: "Could not load Family members."
                else familyMembers = snapshot?.documents?.mapNotNull { doc -> doc.data?.plus("userId" to doc.id) }.orEmpty()
            }
        val listener = db.collection("families").document(familyId).collection("messages")
            .orderBy("createdAt", Query.Direction.ASCENDING).limitToLast(100)
            .addSnapshotListener { snapshot, error ->
                if (error != null) sendError = error.localizedMessage ?: "Could not load Family messages."
                else messages = snapshot?.documents
                    ?.mapNotNull { doc ->
                        doc.data?.toMutableMap()?.apply {
                            // Resolve pending serverTimestamp values consistently with
                            // the Direct/Group message observer before rendering/sorting.
                            doc.getTimestamp(
                                "createdAt",
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )?.let { put("createdAt", it) }
                            put("messageId", doc.id)
                        }
                    }
                    ?.sortedWith(
                        compareBy<Map<String, Any?>> {
                            (it["createdAt"] as? Timestamp)?.seconds ?: Long.MAX_VALUE
                        }.thenBy {
                            (it["createdAt"] as? Timestamp)?.nanoseconds ?: Int.MAX_VALUE
                        }
                    )
                    .orEmpty()
            }
        onDispose {
            listener.remove()
            memberListener.remove()
            try { recorder?.release() } catch (_: Exception) {}
            try { player?.release() } catch (_: Exception) {}
        }
    }

    fun sendFamilyText() {
        val clean = messageText.trim()
        if (clean.isBlank() || sending) return
        sending = true
        val target = replyTarget
        val payload = mutableMapOf<String, Any>(
            "senderId" to currentUser.userId, "senderName" to currentUser.username,
            "senderAvatarUrl" to currentUser.avatarUrl, "text" to clean,
            "type" to "TEXT", "createdAt" to FieldValue.serverTimestamp()
        )
        currentUser.activeChatBubbleId.takeIf { it.isNotBlank() }?.let { payload["chatBubbleId"] = it }
        if (target != null) {
            payload["replyToId"] = target["messageId"] as? String ?: ""
            payload["replyToSenderId"] = target["senderId"] as? String ?: ""
            payload["replyToSenderName"] = target["senderName"] as? String ?: "Member"
            payload["replyToText"] = (target["text"] as? String).orEmpty().ifBlank { when (target["type"] as? String) { "IMAGE" -> "Photo"; "VOICE" -> "Voice note"; else -> "Message" } }.take(300)
        }
        db.collection("families").document(familyId).collection("messages").add(payload)
            .addOnSuccessListener { messageText = ""; replyTarget = null; sending = false }
            .addOnFailureListener { sending = false; sendError = it.localizedMessage ?: "Message could not be sent." }
    }

    suspend fun searchFamilyGifs(query: String) {
        familyGifLoading = true
        familyGifError = ""
        try {
            val apiKey = com.example.BuildConfig.GIPHY_API_KEY.trim()
            require(apiKey.isNotBlank()) { "GIF service is not configured. Add GIPHY_API_KEY and rebuild." }
            val results = withContext(Dispatchers.IO) {
                val encoded = java.net.URLEncoder.encode(query.trim(), "UTF-8")
                val url = "https://api.giphy.com/v1/gifs/search?api_key=$apiKey&limit=30&rating=pg&q=$encoded"
                val connection = java.net.URL(url).openConnection() as java.net.HttpURLConnection
                connection.connectTimeout = 10000
                connection.readTimeout = 10000
                try {
                    check(connection.responseCode in 200..299) { "GIF search failed." }
                    val json = org.json.JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
                    val data = json.getJSONArray("data")
                    (0 until data.length()).mapNotNull { index ->
                        val item = data.getJSONObject(index)
                        val images = item.getJSONObject("images")
                        val rendition = images.optJSONObject("fixed_height") ?: images.optJSONObject("original")
                        val gifUrl = rendition?.optString("url").orEmpty()
                        if (gifUrl.startsWith("https://") && gifUrl.contains("giphy.com/")) gifUrl to item.optString("id") else null
                    }
                } finally { connection.disconnect() }
            }
            familyGifResults = results
            if (results.isEmpty()) familyGifError = "No GIFs found."
        } catch (e: Exception) {
            familyGifError = e.localizedMessage ?: "Could not load GIFs."
        } finally { familyGifLoading = false }
    }

    fun sendFamilyGif(gif: Pair<String, String>) {
        if (sending || gif.first.length > 600 || !gif.first.startsWith("https://") || !gif.first.contains("giphy.com/")) {
            sendError = "This GIF link is invalid. Choose another GIF."
            return
        }
        sending = true
        sendError = null
        val payload = mutableMapOf<String, Any>(
            "senderId" to currentUser.userId, "senderName" to currentUser.username,
            "senderAvatarUrl" to currentUser.avatarUrl, "text" to "", "type" to "GIF",
            "gifUrl" to gif.first, "gifId" to gif.second.take(80),
            // Match Firestore's request.time validation; client clocks can be ahead.
            "createdAt" to FieldValue.serverTimestamp()
        )
        replyTarget?.let { target ->
            payload["replyToId"] = target["messageId"] as? String ?: ""
            payload["replyToSenderId"] = target["senderId"] as? String ?: ""
            payload["replyToSenderName"] = target["senderName"] as? String ?: "Member"
            payload["replyToText"] = (target["text"] as? String).orEmpty().ifBlank {
                when (target["type"] as? String) { "IMAGE" -> "Photo"; "VOICE" -> "Voice note"; "GIF" -> "GIF"; else -> "Message" }
            }.take(300)
        }
        db.collection("families").document(familyId).collection("messages").add(payload)
            .addOnSuccessListener { sending = false; showFamilyGifPicker = false; replyTarget = null; familyGifError = "" }
            .addOnFailureListener { e ->
                sending = false
                familyGifError = e.localizedMessage ?: "GIF could not be sent."
                sendError = familyGifError
            }
    }

    fun sendFamilyChatGift(gift: GiftCatalogItem) {
        val recipientId = selectedFamilyGiftRecipient ?: return
        val recipient = familyMembers.firstOrNull { it["userId"] == recipientId } ?: run {
            sendError = "Choose a Family member first."; return
        }
        if (sendingFamilyGift) return
        val quantity = selectedFamilyGiftQuantity.coerceIn(1L, 99L)
        val totalCost = gift.coinCost * quantity
        if (totalCost <= 0L || currentUser.coinBalance < totalCost) { sendError = "Not enough coins."; return }
        sendingFamilyGift = true
        val familyRef = db.collection("families").document(familyId)
        val senderRef = db.collection("users").document(currentUser.userId)
        val recipientRef = db.collection("users").document(recipientId)
        val senderMemberRef = familyRef.collection("members").document(currentUser.userId)
        val recipientMemberRef = familyRef.collection("members").document(recipientId)
        val membershipRef = senderRef.collection("family").document("current")
        val transactionRef = db.collection("gift_transactions").document()
        val messageRef = familyRef.collection("messages").document()
        db.runTransaction { tx ->
            val familySnap = tx.get(familyRef)
            val senderSnap = tx.get(senderRef)
            val recipientSnap = if (recipientId == currentUser.userId) senderSnap else tx.get(recipientRef)
            val senderMember = tx.get(senderMemberRef)
            val recipientMember = if (recipientId == currentUser.userId) senderMember else tx.get(recipientMemberRef)
            val membership = tx.get(membershipRef)
            check(familySnap.exists() && senderSnap.exists() && recipientSnap.exists() && senderMember.exists() &&
                recipientMember.exists() && membership.getString("familyId") == familyId) { "Both accounts must be members of this Family." }
            val memberIds = familySnap.get("memberIds") as? List<*> ?: emptyList<Any>()
            check(recipientId in memberIds) { "Recipient is no longer in this Family." }
            val balance = senderSnap.getLong("coinBalance") ?: 0L
            require(balance >= totalCost) { "Not enough coins. Need $totalCost coins." }
            val senderXp = senderSnap.getLong("xp") ?: 0L
            val senderUpdates = mutableMapOf<String, Any>(
                "coinBalance" to balance - totalCost,
                "totalGiftsSent" to ((senderSnap.getLong("totalGiftsSent") ?: 0L) + quantity),
                "totalGiftCoinsSent" to ((senderSnap.getLong("totalGiftCoinsSent") ?: 0L) + totalCost),
                "xp" to senderXp + totalCost / 5L,
                "level" to com.example.data.model.LevelProgression.levelForXp(senderXp + totalCost / 5L),
                "lastGiftTransactionId" to transactionRef.id, "updatedAt" to FieldValue.serverTimestamp()
            )
            if (recipientId == currentUser.userId) {
                senderUpdates["totalGiftsReceived"] = (senderSnap.getLong("totalGiftsReceived") ?: 0L) + quantity
                senderUpdates["totalGiftCoinsReceived"] = (senderSnap.getLong("totalGiftCoinsReceived") ?: 0L) + totalCost
                tx.update(senderRef, senderUpdates)
            } else {
                tx.update(senderRef, senderUpdates)
                val recipientXp = recipientSnap.getLong("xp") ?: 0L
                tx.update(recipientRef, mapOf(
                    "totalGiftsReceived" to ((recipientSnap.getLong("totalGiftsReceived") ?: 0L) + quantity),
                    "totalGiftCoinsReceived" to ((recipientSnap.getLong("totalGiftCoinsReceived") ?: 0L) + totalCost),
                    "xp" to recipientXp + totalCost / 5L,
                    "level" to com.example.data.model.LevelProgression.levelForXp(recipientXp + totalCost / 5L),
                    "lastGiftTransactionId" to transactionRef.id, "updatedAt" to FieldValue.serverTimestamp()
                ))
            }
            tx.update(familyRef, familyChatGiftExpFields(familySnap, totalCost, transactionRef.id))
            val recipientName = recipient["username"] as? String ?: "Family member"
            tx.set(transactionRef, mapOf(
                "senderId" to currentUser.userId, "senderName" to currentUser.username,
                "recipientId" to recipientId, "recipientName" to recipientName, "roomId" to "",
                "familyId" to familyId, "source" to "FAMILY_CHAT", "giftId" to gift.id,
                "giftName" to gift.name, "coinCost" to totalCost, "quantity" to quantity,
                "participantIds" to listOf(currentUser.userId, recipientId), "createdAt" to FieldValue.serverTimestamp()
            ))
            tx.set(messageRef, mapOf(
                "senderId" to currentUser.userId, "senderName" to currentUser.username,
                "senderAvatarUrl" to currentUser.avatarUrl, "recipientId" to recipientId, "recipientName" to recipientName,
                "text" to "Sent ${gift.name} to $recipientName!", "type" to "GIFT", "giftId" to gift.id,
                "giftName" to gift.name, "giftCoins" to totalCost, "giftQuantity" to quantity,
                "giftTransactionId" to transactionRef.id, "createdAt" to FieldValue.serverTimestamp()
            ))
        }.addOnSuccessListener {
            sendingFamilyGift = false; showFamilyGiftPicker = false; selectedFamilyGift = null; sendError = null
        }.addOnFailureListener { e ->
            sendingFamilyGift = false; sendError = e.localizedMessage ?: "Family gift could not be sent."
        }
    }

    val familyChatListState = rememberLazyListState()
    val visibleFamilyMessages = messages.filter {
        !(it["deletedFor"] as? List<*>)?.contains(currentUser.userId).orFalse()
    }

    LaunchedEffect(visibleFamilyMessages.size) {
        if (visibleFamilyMessages.isNotEmpty()) {
            familyChatListState.animateScrollToItem(visibleFamilyMessages.lastIndex)
        }
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).imePadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
            VibeAvatar(
                avatarUrl = familyCoverUrl,
                username = familyName,
                size = 42.dp
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(familyName, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Family group chat", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(
                onClick = onOpenFamilyScreen,
                modifier = Modifier
                    .padding(end = 6.dp)
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Color(0xFF8B5BCB), Color(0xFF5D3A91))))
                    .border(1.5.dp, Color(0xFFE7C878), CircleShape)
                    .testTag("family_chat_home_button")
            ) {
                Icon(
                    Icons.Filled.Home,
                    contentDescription = "Open my Family",
                    tint = Color.White,
                    modifier = Modifier.size(23.dp)
                )
            }
        }
        Divider()
        LazyColumn(
            state = familyChatListState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            items(visibleFamilyMessages,
                key = { it["messageId"] as? String ?: it.hashCode().toString() }) { item ->
                val id = item["messageId"] as? String ?: ""
                val mine = item["senderId"] == currentUser.userId
                val recalled = item["recalled"] == true
                val familyGifUrl = item["gifUrl"] as? String ?: ""
                var familyGifLoadFailed by remember(id, familyGifUrl) { mutableStateOf(false) }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start, verticalAlignment = Alignment.Bottom) {
                    if (!mine) {
                        VibeAvatar(
                            avatarUrl = (item["senderAvatarUrl"] as? String).orEmpty().ifBlank {
                                "firestore-avatar://" + (item["senderId"] as? String).orEmpty()
                            },
                            username = item["senderName"] as? String ?: "Member",
                            size = 45.dp
                        )
                        Spacer(Modifier.width(7.dp))
                    }
                    Column(horizontalAlignment = if (mine) Alignment.End else Alignment.Start, modifier = Modifier.widthIn(max = 290.dp)) {
                        if (!mine) Text(item["senderName"] as? String ?: "Family member",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val bubbleId = item["chatBubbleId"] as? String ?: ""
                        val bubbleDrawableName = when (bubbleId) {
                            "star_witch" -> "yuna_bubble_sakura"
                            "fire_dragon" -> "yuna_bubble_planet"
                            "neon_diamonds" -> "yuna_bubble_moon"
                            "cute_chick_kitty" -> "yuna_bubble_kitten"
                            "cyber_mecha" -> "yuna_bubble_butterfly"
                            "steampunk_brass" -> "yuna_bubble_music"
                            else -> ""
                        }
                        val bubbleContext = androidx.compose.ui.platform.LocalContext.current
                        val bubbleDrawableId = if (item["type"] == "TEXT" && bubbleDrawableName.isNotBlank()) bubbleContext.resources.getIdentifier(bubbleDrawableName, "drawable", bubbleContext.packageName) else 0
                        Box {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (bubbleDrawableId != 0) Color.Transparent else if (mine) VibeViolet else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.combinedClickable(onClick = {}, onLongClick = { activeMenuId = id })
                        ) {
                            Box {
                                if (bubbleDrawableId != 0) Image(painter = painterResource(bubbleDrawableId), contentDescription = null, modifier = Modifier.matchParentSize(), contentScale = ContentScale.FillBounds)
                                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                val replyText = item["replyToText"] as? String ?: ""
                                if (replyText.isNotBlank()) Text("↪ ${item["replyToSenderName"] ?: "Member"}: $replyText",
                                    style = MaterialTheme.typography.labelSmall, color = if (mine) Color.White.copy(alpha = .8f) else Color.Gray)
                                when {
                                    recalled -> Text("Message recalled", color = MaterialTheme.colorScheme.onSurfaceVariant, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)
                                    item["type"] == "IMAGE" -> {
                                        val image = item["imageData"] as? String ?: ""
                                        val imageCreatedAt = (item["createdAt"] as? Timestamp)?.toDate()?.time
                                        val imageExpired = imageCreatedAt != null &&
                                            System.currentTimeMillis() - imageCreatedAt >= 7L * 24L * 60L * 60L * 1000L
                                        if (image.isNotBlank() && imageExpired) {
                                            Text(
                                                text = "Photo expired",
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                style = MaterialTheme.typography.bodyMedium,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
                                            )
                                        } else if (image.isNotBlank()) {
                                            AsyncImage(
                                                model = Base64.decode(image, Base64.DEFAULT),
                                                contentDescription = "Open shared family photo",
                                                modifier = Modifier.size(190.dp).clip(RoundedCornerShape(10.dp))
                                                    .clickable { fullScreenFamilyImage = image },
                                                contentScale = ContentScale.Crop
                                            )
                                        }
                                    }
                                    item["type"] == "GIF" -> {
                                        if (!familyGifUrl.startsWith("https://") || !familyGifUrl.contains("giphy.com/") || familyGifLoadFailed) {
                                            Text("GIF couldn't load", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        } else {
                                            AsyncImage(model = familyGifUrl, contentDescription = "Animated Family chat GIF",
                                                modifier = Modifier.widthIn(max = 230.dp).heightIn(max = 190.dp).clip(RoundedCornerShape(10.dp)),
                                                contentScale = ContentScale.Fit,
                                                onError = { familyGifLoadFailed = true })
                                        }
                                    }
                                    item["type"] == "VOICE" -> {
                                        val totalSeconds = ((((item["voiceDurationMs"] as? Number)?.toLong() ?: 0L) + 999L) / 1000L).coerceAtLeast(1L)
                                        Row(
                                            Modifier.width(88.dp).height(42.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (mine) Color(0xFFD9F0F5) else MaterialTheme.colorScheme.surfaceVariant)
                                                .padding(horizontal = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                if (totalSeconds < 60L) "${totalSeconds}″" else String.format(Locale.US, "%d:%02d", totalSeconds / 60L, totalSeconds % 60L),
                                                color = Color(0xFF27313A),
                                                fontWeight = FontWeight.Medium,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                            IconButton(onClick = {
                                                try {
                                                    if (playingMessageId == id) { player?.stop(); player?.release(); player = null; playingMessageId = null }
                                                    else {
                                                        player?.release()
                                                        val bytes = Base64.decode(item["voiceData"] as? String ?: "", Base64.DEFAULT)
                                                        val file = java.io.File(context.cacheDir, "family_play_${id}.m4a")
                                                        file.writeBytes(bytes)
                                                        player = android.media.MediaPlayer().apply {
                                                            setDataSource(file.absolutePath)
                                                            setOnCompletionListener { playingMessageId = null; release(); player = null }
                                                            prepare(); start()
                                                        }
                                                        playingMessageId = id
                                                    }
                                                } catch (e: Exception) { sendError = e.localizedMessage ?: "Could not play voice note." }
                                            }, modifier = Modifier.size(30.dp)) {
                                                Icon(if (playingMessageId == id) Icons.Filled.Stop else Icons.Filled.GraphicEq,
                                                    contentDescription = if (playingMessageId == id) "Stop voice note" else "Play voice note",
                                                    tint = Color(0xFF27313A), modifier = Modifier.size(22.dp))
                                            }
                                        }
                                    }
                                    else -> Text(item["text"] as? String ?: "", style = MaterialTheme.typography.bodyLarge,
                                        color = if (mine) Color.White else MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                        androidx.compose.material3.DropdownMenu(
                            expanded = activeMenuId == id,
                            onDismissRequest = { activeMenuId = null },
                            modifier = Modifier.background(Color.White)
                        ) {
                            androidx.compose.material3.DropdownMenuItem(text = { Text("Copy", color = Color.Black) }, onClick = {
                                val copied = when (item["type"] as? String) {
                                    "VOICE" -> "Voice note"
                                    "IMAGE" -> "Photo"
                                    else -> item["text"] as? String ?: ""
                                }
                                val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Message", copied))
                                activeMenuId = null
                            })
                            androidx.compose.material3.DropdownMenuItem(text = { Text("Reply", color = Color.Black) }, onClick = {
                                replyTarget = item
                                activeMenuId = null
                            })
                            if (mine && !recalled) {
                                androidx.compose.material3.DropdownMenuItem(text = { Text("Recall", color = Color.Black) }, onClick = {
                                    activeMenuId = null
                                    val created = item["createdAt"] as? com.google.firebase.Timestamp
                                    val within = created != null && System.currentTimeMillis() - created.toDate().time <= 180000L
                                    if (!within) sendError = "You can recall a message only within 3 minutes."
                                    else db.collection("families").document(familyId).collection("messages").document(id)
                                        .update(mapOf("recalled" to true, "text" to "Message recalled", "imageData" to "", "voiceData" to ""))
                                        .addOnFailureListener { sendError = it.localizedMessage ?: "Could not recall message." }
                                })
                            }
                            androidx.compose.material3.DropdownMenuItem(text = { Text("Delete for me", color = Color.Black) }, onClick = {
                                activeMenuId = null
                                db.collection("families").document(familyId).collection("messages").document(id)
                                    .update("deletedFor", FieldValue.arrayUnion(currentUser.userId))
                                    .addOnFailureListener { sendError = it.localizedMessage ?: "Could not delete message." }
                            })
                        }
                        }
                    }
                    }
                    if (mine) {
                        Spacer(Modifier.width(7.dp))
                        VibeAvatar(
                            avatarUrl = (item["senderAvatarUrl"] as? String).orEmpty().ifBlank {
                                currentUser.avatarUrl.ifBlank { "firestore-avatar://" + currentUser.userId }
                            },
                            username = currentUser.username,
                            size = 45.dp
                        )
                    }
                }
            }
        }
        sendError?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = 16.dp)) }
        if (replyTarget != null) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Replying to ${replyTarget?.get("senderName") ?: "Member"}", modifier = Modifier.weight(1f), color = VibeEmerald)
                TextButton(onClick = { replyTarget = null }) { Text("Cancel") }
            }
        }
        if (recording) {
            Surface(
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 6.dp),
                shape = RoundedCornerShape(12.dp),
                color = Color.DarkGray.copy(alpha = 0.82f)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Filled.Mic, contentDescription = null, tint = Color.White)
                    Text("%02d:%02d".format(recordingElapsedMs / 60000L, (recordingElapsedMs / 1000L) % 60L), color = Color.White, fontWeight = FontWeight.Bold)
                    Text("Slide up to cancel", color = Color.White, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { messageText = messageText + "😊" }, enabled = !sending) {
                Icon(Icons.Default.Face, contentDescription = "Emoji", tint = Color.Black)
            }
            OutlinedTextField(value = messageText, onValueChange = { messageText = it.take(1000) },
                modifier = Modifier.weight(1f).height(54.dp), placeholder = { Text("Write a message....") },
                shape = RoundedCornerShape(28.dp), singleLine = true, maxLines = 1,
                trailingIcon = {
                    IconButton(onClick = { familyVoiceMode = !familyVoiceMode }, modifier = Modifier.testTag("family_chat_voice_note_button")) {
                        Icon(Icons.Default.Mic, contentDescription = "Voice message", tint = VibeCyan)
                    }
                })
            IconButton(
                onClick = {
                    showFamilyGifPicker = true
                    familyGifError = ""
                    if (familyGifResults.isEmpty()) {
                        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main).launch { searchFamilyGifs("") }
                    }
                },
                enabled = !sending,
                modifier = Modifier.size(42.dp).testTag("family_chat_send_gif_button")
            ) { Text("GIF", color = VibeCyan, fontWeight = FontWeight.Bold) }
            IconButton(
                onClick = { showFamilyGiftPicker = true; sendError = null },
                enabled = !sendingFamilyGift,
                modifier = Modifier.size(44.dp).clip(CircleShape)
                    .background(Color(0xFFFFC857).copy(alpha = 0.18f))
                    .testTag("family_chat_send_gift_button")
            ) {
                Icon(Icons.Filled.CardGiftcard, contentDescription = "Send Family gift", tint = Color(0xFFE0A52E))
            }
            if (!familyVoiceMode) {
                IconButton(
                    onClick = { familyVoiceMode = true },
                    modifier = Modifier.size(44.dp).testTag("family_chat_voice_note_button")
                ) {
                    Icon(Icons.Filled.Mic, contentDescription = "Open voice recording", tint = VibeCyan)
                }
            } else {
                Box(
                    modifier = Modifier.width(176.dp).height(40.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(if (recording) Color(0xFFE6E7E9) else MaterialTheme.colorScheme.surfaceVariant)
                        .testTag("family_chat_voice_note_button")
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val longPress = awaitLongPressOrCancellation(down.id)
                                if (longPress != null) {
                                    val permitted = androidx.core.content.ContextCompat.checkSelfPermission(
                                        context, android.Manifest.permission.RECORD_AUDIO
                                    ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                                    if (!permitted) recordPermission.launch(android.Manifest.permission.RECORD_AUDIO)
                                    else if (!recording) startFamilyVoiceRecording()
                                    var cancelGesture = false
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        if (change.position.y < down.position.y - 76.dp.toPx()) cancelGesture = true
                                        if (!change.pressed) {
                                            if (recording) {
                                                if (cancelGesture) discardFamilyRecording() else sendFamilyVoiceRecording()
                                            }
                                            break
                                        }
                                        change.consume()
                                    }
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (recording) "RELEASE TO SEND" else "HOLD TO SPEAK",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            IconButton(enabled = messageText.isNotBlank() && !sending, onClick = ::sendFamilyText) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send Family message", tint = VibeEmerald)
            }
        }
    }
    fullScreenFamilyImage?.let { imageData ->
        Dialog(
            onDismissRequest = { fullScreenFamilyImage = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color.Black)
                    .clickable { fullScreenFamilyImage = null },
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = remember(imageData) { Base64.decode(imageData, Base64.DEFAULT) },
                    contentDescription = "Full-size family photo",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
                IconButton(
                    onClick = { fullScreenFamilyImage = null },
                    modifier = Modifier.align(Alignment.TopEnd).padding(16.dp)
                        .background(Color.Black.copy(alpha = 0.45f), CircleShape)
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close full-size photo", tint = Color.White)
                }
            }
        }
    }

    if (showFamilyGifPicker) {
        Dialog(onDismissRequest = { if (!familyGifLoading) showFamilyGifPicker = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(modifier = Modifier.fillMaxWidth(0.94f).fillMaxHeight(0.78f),
                shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.fillMaxSize().padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("GIFs · Powered by GIPHY", modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        IconButton(onClick = { showFamilyGifPicker = false }) { Icon(Icons.Default.Close, contentDescription = "Close GIF picker") }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(value = familyGifQuery, onValueChange = { familyGifQuery = it },
                            modifier = Modifier.weight(1f), singleLine = true, placeholder = { Text("Search GIFs") })
                        Button(onClick = { kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main).launch { searchFamilyGifs(familyGifQuery) } },
                            enabled = !familyGifLoading) { Text("Search") }
                    }
                    when {
                        familyGifLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                        familyGifError.isNotBlank() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(familyGifError, color = MaterialTheme.colorScheme.error) }
                        else -> LazyVerticalGrid(columns = GridCells.Fixed(2), modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(familyGifResults) { gif ->
                                AsyncImage(model = gif.first, contentDescription = "Select GIF",
                                    modifier = Modifier.fillMaxWidth().height(125.dp).clip(RoundedCornerShape(10.dp))
                                        .clickable(enabled = !sending) { sendFamilyGif(gif) }, contentScale = ContentScale.Crop)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFamilyGiftPicker) {
        val categories = listOf("All", "Daily", "Love", "Premium", "VIP")
        val visibleGifts = if (selectedFamilyGiftCategory == "All") familyGiftCatalog
            else familyGiftCatalog.filter { it.category.equals(selectedFamilyGiftCategory, ignoreCase = true) }
        LaunchedEffect(visibleGifts) { if (selectedFamilyGift !in visibleGifts) selectedFamilyGift = visibleGifts.firstOrNull() }
        ModalBottomSheet(
            onDismissRequest = { if (!sendingFamilyGift) showFamilyGiftPicker = false },
            containerColor = Color(0xFF17131F),
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(Modifier.fillMaxWidth().heightIn(max = 650.dp).padding(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("Send Family Gift", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                var recipientPickerOpen by remember { mutableStateOf(false) }
                val chosenRecipient = familyMembers.firstOrNull { it["userId"] == selectedFamilyGiftRecipient }
                Row(
                    Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF302A3A)).clickable { recipientPickerOpen = true }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Choose a gifts recipient >", color = Color.White,
                        style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    chosenRecipient?.let { member ->
                        VibeAvatar(
                            avatarUrl = member["avatarUrl"] as? String ?: member["photoUrl"] as? String ?: "",
                            username = member["username"] as? String ?: "Member", size = 32.dp,
                            modifier = Modifier.border(2.dp, VibePink, CircleShape).padding(2.dp)
                        )
                    }
                }
                if (recipientPickerOpen) {
                    AlertDialog(
                        onDismissRequest = { recipientPickerOpen = false },
                        title = { Text("Choose a gifts recipient") },
                        text = {
                            LazyColumn(Modifier.heightIn(max = 360.dp)) {
                                items(familyMembers, key = { it["userId"] as? String ?: "" }) { member ->
                                    val memberId = member["userId"] as? String ?: return@items
                                    val memberName = member["username"] as? String ?: "Member"
                                    Row(
                                        Modifier.fillMaxWidth().clickable {
                                            selectedFamilyGiftRecipient = memberId
                                            recipientPickerOpen = false
                                        }.padding(vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        VibeAvatar(
                                            avatarUrl = member["avatarUrl"] as? String ?: member["photoUrl"] as? String ?: "",
                                            username = memberName, size = 42.dp
                                        )
                                        Text(if (memberId == currentUser.userId) "$memberName (You)" else memberName,
                                            color = Color.White)
                                    }
                                }
                            }
                        },
                        confirmButton = { TextButton(onClick = { recipientPickerOpen = false }) { Text("Close") } }
                    )
                }
                androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    items(categories) { category ->
                        Text(category, color = if (selectedFamilyGiftCategory == category) Color(0xFFE7C878) else Color(0xFFAAA2B5),
                            modifier = Modifier.clickable { selectedFamilyGiftCategory = category }.padding(vertical = 6.dp),
                            fontWeight = if (selectedFamilyGiftCategory == category) FontWeight.Bold else FontWeight.Normal)
                    }
                }
                LazyVerticalGrid(columns = GridCells.Fixed(4), modifier = Modifier.fillMaxWidth().height(300.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    items(visibleGifts, key = { it.id }) { gift ->
                        val chosen = selectedFamilyGift?.id == gift.id
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp))
                            .background(if (chosen) Color(0xFF393047) else Color.Transparent)
                            .border(if (chosen) 1.dp else 0.dp, if (chosen) Color(0xFFE7C878) else Color.Transparent, RoundedCornerShape(9.dp))
                            .clickable { selectedFamilyGift = gift }.padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            GiftCatalogArtwork(gift = gift, modifier = Modifier.size(52.dp))
                            Text(gift.name, color = Color.White, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${gift.coinCost} Coins", color = Color(0xFFE7C878), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    var quantityMenu by remember { mutableStateOf(false) }
                    Box {
                        TextButton(onClick = { quantityMenu = true }) { Text("${selectedFamilyGiftQuantity}x ▾", color = Color.White) }
                        DropdownMenu(expanded = quantityMenu, onDismissRequest = { quantityMenu = false }, containerColor = Color(0xFF302A3A)) {
                            listOf(1L, 5L, 10L, 50L, 99L).forEach { q ->
                                DropdownMenuItem(text = { Text("${q}x", color = Color.White) },
                                    onClick = { selectedFamilyGiftQuantity = q; quantityMenu = false })
                            }
                        }
                    }
                    val total = (selectedFamilyGift?.coinCost ?: 0L) * selectedFamilyGiftQuantity
                    Text("Balance: ${currentUser.coinBalance}", color = Color.White, style = MaterialTheme.typography.labelMedium)
                    Button(enabled = selectedFamilyGift != null && selectedFamilyGiftRecipient != null &&
                        total <= currentUser.coinBalance && !sendingFamilyGift,
                        onClick = { selectedFamilyGift?.let(::sendFamilyChatGift) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF9B18E8))) {
                        Text(if (sendingFamilyGift) "SENDING…" else "SEND")
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

private fun familyChatGiftExpFields(
    family: com.google.firebase.firestore.DocumentSnapshot,
    coinCost: Long,
    giftId: String
): Map<String, Any> {
    val requirements = listOf(40000L, 80000L, 160000L, 300000L, 600000L, 1000000L, 1400000L, 1800000L, 2400000L, 3100000L, 4000000L, 5100000L, 6500000L, 8200000L, 10400000L, 13100000L, 16500000L, 20700000L, 26000000L, 32600000L, 40800000L, 51100000L, 64000000L, 80100000L, 100200000L, 125400000L, 156800000L, 196100000L, 245200000L, 306600000L)
    val oldTotal = family.getLong("familyExpTotal") ?: 0L
    val accumulated = (family.getLong("familyExpRemainderCoins") ?: 0L) + coinCost
    val total = oldTotal + accumulated / 10L
    var remaining = total
    var level = 1
    requirements.forEach { required -> if (remaining >= required && level < 30) { remaining -= required; level++ } }
    val required = if (level >= 30) 0L else requirements[level - 1]
    val weekCalendar = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Asia/Kolkata")).apply {
        firstDayOfWeek = java.util.Calendar.MONDAY
        set(java.util.Calendar.DAY_OF_WEEK, java.util.Calendar.MONDAY)
    }
    val weekKey = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).apply {
        timeZone = java.util.TimeZone.getTimeZone("Asia/Kolkata")
    }.format(weekCalendar.time)
    val weeklyExp = if (family.getString("weeklyExpWeekKey") == weekKey) (family.getLong("weeklyExp") ?: 0L) else 0L
    return mapOf(
        "familyExpTotal" to total,
        "weeklyExp" to weeklyExp + accumulated / 10L,
        "weeklyExpWeekKey" to weekKey,
        "familyExpRemainderCoins" to accumulated % 10L,
        "familyLevel" to level,
        "familyLevelExp" to remaining,
        "familyLevelRequiredExp" to required,
        "lastFamilyGiftTransactionId" to giftId,
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

private fun Boolean?.orFalse(): Boolean = this == true


private fun formatVisitorAge(visitedAtMillis: Long): String {
    val elapsed = (System.currentTimeMillis() - visitedAtMillis).coerceAtLeast(0L)
    return if (elapsed < 24L * 60L * 60L * 1000L) {
        SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(java.util.Date(visitedAtMillis))
    } else {
        val days = elapsed / (24L * 60L * 60L * 1000L)
        "$days day" + if (days == 1L) " ago" else "s ago"
    }
}


private fun showYunaMessageNotification(context: Context, notificationId: Int, title: String, body: String) {
    if (android.os.Build.VERSION.SDK_INT >= 33 &&
        androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
    ) return
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val channelId = "yuna_message_notifications"
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
        val channel = NotificationChannel(channelId, "Messages", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Private, group and family chat messages"
            enableVibration(true)
            setSound(android.provider.Settings.System.DEFAULT_NOTIFICATION_URI, null)
        }
        manager.createNotificationChannel(channel)
    }
    val builder = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
        android.app.Notification.Builder(context, channelId)
    } else {
        @Suppress("DEPRECATION")
        android.app.Notification.Builder(context).setPriority(android.app.Notification.PRIORITY_HIGH)
            .setSound(android.provider.Settings.System.DEFAULT_NOTIFICATION_URI)
    }
    val notification = builder
        .setSmallIcon(android.R.drawable.ic_dialog_email)
        .setContentTitle(title.take(80))
        .setContentText(body.take(180))
        .setStyle(android.app.Notification.BigTextStyle().bigText(body.take(400)))
        .setAutoCancel(true)
        .setCategory(android.app.Notification.CATEGORY_MESSAGE)
        .build()
    manager.notify(notificationId, notification)
}


@Composable
private fun FamiliarityHeartIndicator(value: Long, modifier: Modifier = Modifier) {
    // 10,000 familiarity fills the heart to 50%.
    // Each additional 50 lakh familiarity adds exactly 1%.
    // It therefore takes 50 x 50 lakh familiarity beyond halfway to fill.
    val halfAt = 10_000L
    val familiarityPerPercent = 5_000_000L // 50 lakh
    val extra = (value.coerceAtLeast(0L) - halfAt).coerceAtLeast(0L)
    val progress = when {
        value <= 0L -> 0f
        value < halfAt -> 0.5f * (value.toFloat() / halfAt.toFloat())
        else -> (0.5 + 0.01 * (extra.toDouble() / familiarityPerPercent.toDouble())).coerceAtMost(1.0).toFloat()
    }
    val complete = progress >= 1f
    val transition = rememberInfiniteTransition(label = "familiarity-heart")
    val wavePhase by transition.animateFloat(0f, 2f * Math.PI.toFloat(), infiniteRepeatable(tween(1900), RepeatMode.Restart), label = "heart-wave")
    val glow by transition.animateFloat(0.45f, 0.95f, infiniteRepeatable(tween(1250), RepeatMode.Reverse), label = "heart-glow")
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(15.dp),
        color = Color(0xFF17152F),
        border = BorderStroke(1.4.dp, Brush.linearGradient(listOf(Color(0xFFFFE7A3), Color(0xFFB978D6), Color(0xFF79E8F5)))),
        shadowElevation = 5.dp
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 5.dp, vertical = 3.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Canvas(Modifier.size(width = 42.dp, height = 38.dp)) {
                val w = size.width
                val h = size.height
                val heart = Path().apply {
                    moveTo(w * 0.5f, h * 0.91f)
                    cubicTo(w * 0.43f, h * 0.83f, w * 0.07f, h * 0.57f, w * 0.07f, h * 0.32f)
                    cubicTo(w * 0.07f, h * 0.10f, w * 0.34f, h * 0.04f, w * 0.5f, h * 0.25f)
                    cubicTo(w * 0.66f, h * 0.04f, w * 0.93f, h * 0.10f, w * 0.93f, h * 0.32f)
                    cubicTo(w * 0.93f, h * 0.57f, w * 0.57f, h * 0.83f, w * 0.5f, h * 0.91f)
                    close()
                }
                drawPath(heart, Brush.linearGradient(listOf(Color(0xFF38205D), Color(0xFF151E43))))
                clipPath(heart) {
                    val waterTop = h * (0.87f - progress * 0.77f)
                    val wave = Path().apply {
                        moveTo(0f, waterTop)
                        for (step in 0..24) {
                            val x = w * step / 24f
                            val y = waterTop + kotlin.math.sin(step / 24f * 2f * Math.PI.toFloat() + wavePhase) * (if (complete) 0f else 1.5f)
                            lineTo(x, y)
                        }
                        lineTo(w, h); lineTo(0f, h); close()
                    }
                    drawPath(wave, Brush.verticalGradient(listOf(Color(0xFF8DEBFF), Color(0xFF42A8D8), Color(0xFF7160C9))))
                    if (complete) listOf(0.22f to 0.30f, 0.76f to 0.25f, 0.82f to 0.55f).forEach { (x, y) ->
                        drawCircle(Color.White.copy(alpha = glow), 1.4.dp.toPx(), androidx.compose.ui.geometry.Offset(w * x, h * y))
                    }
                }
                drawPath(heart, Brush.linearGradient(listOf(Color(0xFFFFE7A3), Color(0xFFD79A42), Color(0xFFFFF1C7), Color(0xFFB978D6))), style = Stroke(width = 2.1.dp.toPx()))
                drawPath(heart, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.9f), Color(0xFFB9F4FF).copy(alpha = 0.7f))), style = Stroke(width = 0.8.dp.toPx()))
            }
            Text("%,d".format(Locale.US, value.coerceAtLeast(0L)), color = Color(0xFFFFF1C7), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, maxLines = 1, softWrap = false)
        }
    }
}
