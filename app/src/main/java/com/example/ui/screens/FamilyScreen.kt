package com.example.ui.screens



import com.example.R
import com.example.ui.components.FamilyTaillight
import com.example.ui.components.VibeAvatar
import com.example.ui.components.VibeCoinIcon
import com.example.ui.components.GiftCatalogArtwork
import com.example.data.model.VibeShopCatalog
import com.example.data.model.VibeCatalogDefaults
import com.example.data.model.GiftCatalogItem

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.EventSeat
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Redeem
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.Dialog
import android.media.AudioManager
import android.net.Uri
import android.media.ToneGenerator
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.google.firebase.auth.FirebaseAuth
import android.os.Handler
import android.os.Looper
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread
import java.util.UUID
import androidx.compose.ui.unit.dp
import com.example.data.model.UserProfile
import com.example.service.ChatPushNotifier
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions

private fun familyGiftExpFieldsScreen(family: com.google.firebase.firestore.DocumentSnapshot, coinCost: Long, giftId: String): Map<String, Any> {
    val requirements = listOf(40000L,80000L,160000L,300000L,600000L,1000000L,1400000L,1800000L,2400000L,3100000L,4000000L,5100000L,6500000L,8200000L,10400000L,13100000L,16500000L,20700000L,26000000L,32600000L,40800000L,51100000L,64000000L,80100000L,100200000L,125400000L,156800000L,196100000L,245200000L,306600000L)
    val oldTotal = family.getLong("familyExpTotal") ?: 0L
    val oldRemainder = family.getLong("familyExpRemainderCoins") ?: 0L
    val accumulated = oldRemainder + coinCost
    val earnedExp = accumulated / 10L
    val total = oldTotal + earnedExp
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
    val currentWeeklyExp = if (family.getString("weeklyExpWeekKey") == weekKey) (family.getLong("weeklyExp") ?: 0L) else 0L
    return mapOf("familyExpTotal" to total, "familyExpRemainderCoins" to accumulated % 10L,
        "familyLevel" to level, "familyLevelExp" to remaining, "familyLevelRequiredExp" to required,
        "weeklyExp" to currentWeeklyExp + earnedExp, "weeklyExpWeekKey" to weekKey,
        "lastFamilyGiftTransactionId" to giftId, "updatedAt" to FieldValue.serverTimestamp())
}


private fun formatFamilyMessageTime(value: Any?): String {
    val date = (value as? com.google.firebase.Timestamp)?.toDate() ?: return ""
    val zone = java.util.TimeZone.getTimeZone("Asia/Kolkata")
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
    return java.text.SimpleDateFormat(pattern, java.util.Locale.getDefault()).apply { timeZone = zone }.format(date)
}

private val FamilyAccent = Color(0xFF8B5CC7)
private fun familyCapacity(level: Int): Int = level.coerceIn(1, 30) * 50
private fun familyLevelColor(level: Int): Color {
    val colors = listOf(0xFF8B5CC7,0xFF00AFA3,0xFF2878D0,0xFFD18A16,0xFF269B58,0xFFD94B55,0xFF9B59B6,0xFF1689A8,0xFF6C7D20,0xFFE07832,0xFF5265C9,0xFFB63D8D,0xFF397F72,0xFF805A36,0xFF44546A,0xFFB06B22,0xFF5B8C2A,0xFFAD465F,0xFF386CA8,0xFF8062B5,0xFF168C83,0xFFC05D2B,0xFF647AAB,0xFF9A7B22,0xFF4E8A58,0xFFB04C9B,0xFF2F7C9B,0xFF8C573E,0xFF5D6D35,0xFFB34C43)
    return Color(colors[level.coerceIn(1,30)-1])
}
private val FAMILY_LEVEL_EXP_REQUIREMENTS = listOf(
    40_000L, 80_000L, 160_000L, 300_000L, 600_000L, 1_000_000L,
    1_400_000L, 1_800_000L, 2_400_000L, 3_100_000L, 4_000_000L,
    5_100_000L, 6_500_000L, 8_200_000L, 10_400_000L, 13_100_000L,
    16_500_000L, 20_700_000L, 26_000_000L, 32_600_000L, 40_800_000L,
    51_100_000L, 64_000_000L, 80_100_000L, 100_200_000L, 125_400_000L,
    156_800_000L, 196_100_000L, 245_200_000L, 306_600_000L
)

@Composable
fun FamilyScreen(currentUser: UserProfile, onBack: () -> Unit, initialFamilyId: String? = null) {
    val db = remember { FirebaseFirestore.getInstance() }
    val context = LocalContext.current
    val pushScope = rememberCoroutineScope()
    var familyId by remember { mutableStateOf<String?>(initialFamilyId) }
    var ownFamilyId by remember { mutableStateOf<String?>(null) }
    var family by remember { mutableStateOf<Map<String, Any>?>(null) }
    var members by remember { mutableStateOf<List<Map<String, Any>>>(emptyList()) }
    var joinRequests by remember { mutableStateOf<List<Map<String, Any>>>(emptyList()) }
    var familyMessages by remember { mutableStateOf<List<Map<String, Any>>>(emptyList()) }
    var familyActivity by remember { mutableStateOf<List<Map<String, Any>>>(emptyList()) }
    var discoverFamilies by remember { mutableStateOf<List<Map<String, Any>>>(emptyList()) }
    // Local display cache for the 24-hour Applied window. The authoritative
    // request timestamp/status remains in Firestore.
    var appliedAtByFamily by remember { mutableStateOf<Map<String, Long>>(emptyMap()) }
    var showLeaveFamilyDialog by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableStateOf("Daily") }
    var name by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var tags by remember { mutableStateOf("") }
    var bulletin by remember { mutableStateOf("") }
    var joinId by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var familyChatFullScreen by remember { mutableStateOf(false) }
    var savingTaillight by remember { mutableStateOf(false) }
    var chatText by remember { mutableStateOf("") }
    var activityCaption by remember { mutableStateOf("") }
    var activityMediaUrl by remember { mutableStateOf("") }
    var activityType by remember { mutableStateOf("POST") }
    var showLocationPicker by remember { mutableStateOf(false) }
    var showAnnouncementDialog by remember { mutableStateOf(false) }
    var announcementDraft by remember { mutableStateOf("") }
    var showRolePermissionsDialog by remember { mutableStateOf(false) }
    var showManageRolesDialog by remember { mutableStateOf(false) }
    var selectedRoleMember by remember { mutableStateOf<Map<String, Any>?>(null) }
    var showFamilyEditDialog by remember { mutableStateOf(false) }
    var familyNameDraft by remember { mutableStateOf("") }
    var showFamilyNameDialog by remember { mutableStateOf(false) }
    var taillightDraft by remember { mutableStateOf("") }
    var showTaillightDialog by remember { mutableStateOf(false) }
    var showFamilyInfoDialog by remember { mutableStateOf(false) }
    var showDetailsDialog by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var uploadingCover by remember { mutableStateOf(false) }
    var coverUploadError by remember { mutableStateOf<String?>(null) }
    var pendingFamilyCoverUri by remember { mutableStateOf<Uri?>(null) }
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) pendingFamilyCoverUri = uri
    }
    pendingFamilyCoverUri?.let { selectedUri ->
        ImageCropDialog(
            imageUri = selectedUri,
            title = "Adjust Family DP",
            aspectRatio = 1f,
            onCancel = { pendingFamilyCoverUri = null },
            onApply = { croppedUri ->
                pendingFamilyCoverUri = null
                val id = familyId
                if (id != null) {
                    uploadingCover = true
                    coverUploadError = null
                    FirebaseAuth.getInstance().currentUser?.getIdToken(false)
                        ?.addOnSuccessListener { tokenResult ->
                            thread(name = "family-cover-upload") {
                                try {
                                    // ImageCropDialog writes a JPEG into app-private storage (file:// URI).
                                    // ContentResolver.getType() returns null for file URIs, so use the
                                    // known output format as a safe fallback and keep provider MIME types.
                                    val mime = context.contentResolver.getType(croppedUri)
                                        ?.lowercase()?.substringBefore(";")
                                        ?: if (croppedUri.scheme == "file") "image/jpeg"
                                        else throw IllegalStateException("Could not read image type.")
                                    if (mime !in setOf("image/jpeg", "image/png", "image/webp")) {
                                        throw IllegalStateException("Choose a JPG, PNG or WebP image.")
                                    }
                                    val bytes = context.contentResolver.openInputStream(croppedUri)?.use { it.readBytes() }
                                        ?: throw IllegalStateException("Could not read selected image.")
                                    if (bytes.isEmpty() || bytes.size > 5 * 1024 * 1024) {
                                        throw IllegalStateException("Family DP must be smaller than 5 MB.")
                                    }
                                    val endpoint = com.example.BuildConfig.MUSIC_API_BASE_URL.trimEnd('/') + "/v1/family-covers/" + id
                                    val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                                        requestMethod = "POST"
                                        connectTimeout = 20000
                                        readTimeout = 30000
                                        doOutput = true
                                        setRequestProperty("Authorization", "Bearer " + tokenResult.token)
                                        setRequestProperty("Content-Type", mime)
                                        setFixedLengthStreamingMode(bytes.size)
                                    }
                                    val status = try {
                                        connection.outputStream.use { it.write(bytes) }
                                        connection.responseCode
                                    } finally { }
                                    val responseText = (if (status in 200..299) connection.inputStream else connection.errorStream)
                                        ?.bufferedReader()?.use { it.readText() }.orEmpty()
                                    connection.disconnect()
                                    if (status !in 200..299) throw IllegalStateException(
                                        Regex("\\\"error\\\"\\s*:\\s*\\\"([^\\\"]+)\\\"")
                                            .find(responseText)?.groupValues?.getOrNull(1) ?: "Family DP upload failed (HTTP $status)."
                                    )
                                    Handler(Looper.getMainLooper()).post {
                                        db.collection("families").document(id).update(
                                            mapOf("coverUrl" to endpoint, "updatedAt" to FieldValue.serverTimestamp())
                                        ).addOnSuccessListener { uploadingCover = false }
                                            .addOnFailureListener {
                                                uploadingCover = false
                                                coverUploadError = it.localizedMessage ?: "Could not save Family DP."
                                            }
                                    }
                                } catch (e: Exception) {
                                    Handler(Looper.getMainLooper()).post {
                                        uploadingCover = false
                                        coverUploadError = e.localizedMessage ?: "Family DP upload failed."
                                    }
                                }
                            }
                        }?.addOnFailureListener {
                            uploadingCover = false
                            coverUploadError = it.localizedMessage ?: "Could not authenticate Family DP upload."
                        } ?: run {
                            uploadingCover = false
                            coverUploadError = "Please sign in again and retry."
                        }
                }
            }
        )
    }
    val isCurrentFamilyMember = familyId != null && familyId == ownFamilyId
    val isViewingAnotherFamily = familyId != null && ownFamilyId != null && familyId != ownFamilyId
    val currentFamilyRole = members.firstOrNull { it["userId"] == currentUser.userId }?.get("role") as? String
        ?: if (family?.get("ownerId") == currentUser.userId) "Owner" else "Member"
    val isFamilyLeader = currentFamilyRole == "Owner" || currentFamilyRole == "Leader"
    val canReviewFamilyRequests = isFamilyLeader || currentFamilyRole == "Co-Leader"

    DisposableEffect(currentUser.userId) {
        var familyReg: com.google.firebase.firestore.ListenerRegistration? = null
        var membersReg: com.google.firebase.firestore.ListenerRegistration? = null
        var joinRequestsReg: com.google.firebase.firestore.ListenerRegistration? = null
        var messagesReg: com.google.firebase.firestore.ListenerRegistration? = null
        var activityReg: com.google.firebase.firestore.ListenerRegistration? = null
        val discoverReg = db.collection("families").orderBy("updatedAt", com.google.firebase.firestore.Query.Direction.DESCENDING).limit(30).addSnapshotListener { result, discoverError ->
            if (discoverError != null) error = discoverError.localizedMessage
            val listedDocs = result?.documents.orEmpty()
            discoverFamilies = listedDocs.mapNotNull { it.data?.plus("familyId" to it.id) }
            // Restore the current user's pending Applied state when the screen
            // is reopened, using each Family's own request document.
            listedDocs.forEach { familyDoc ->
                familyDoc.reference.collection("joinRequests").document(currentUser.userId)
                    .get()
                    .addOnSuccessListener { request ->
                        val createdAt = request.getTimestamp("createdAt")?.toDate()?.time
                        if (request.getString("status") == "PENDING" && createdAt != null) {
                            appliedAtByFamily = appliedAtByFamily + (familyDoc.id to createdAt)
                        } else if (request.exists()) {
                            appliedAtByFamily = appliedAtByFamily - familyDoc.id
                        }
                    }
            }
        }
        val membershipReg = db.collection("users").document(currentUser.userId)
            .collection("family").document("current")
            .addSnapshotListener { snap, e ->
                if (e != null) { error = e.localizedMessage; return@addSnapshotListener }
                val membershipId = snap?.getString("familyId").orEmpty()
                ownFamilyId = membershipId.ifBlank { null }
                val id = initialFamilyId?.takeIf { it.isNotBlank() } ?: membershipId
                familyId = id.ifBlank { null }
                familyReg?.remove(); membersReg?.remove(); joinRequestsReg?.remove(); messagesReg?.remove(); activityReg?.remove()
                if (id.isNotBlank()) {
                    familyReg = db.collection("families").document(id).addSnapshotListener { doc, fe ->
                        if (fe != null) error = fe.localizedMessage
                        family = doc?.data
                        joinRequestsReg?.remove()
                        fun listenForRequests() {
                            joinRequestsReg = db.collection("families").document(id).collection("joinRequests")
                                .whereEqualTo("status", "PENDING")
                                .addSnapshotListener { result, requestError ->
                                    if (requestError != null) error = requestError.localizedMessage
                                    joinRequests = result?.documents?.mapNotNull { item -> item.data?.plus("requestId" to item.id) } ?: emptyList()
                                }
                        }
                        if (doc?.getString("ownerId") == currentUser.userId) {
                            listenForRequests()
                        } else {
                            db.collection("families").document(id).collection("members").document(currentUser.userId)
                                .get().addOnSuccessListener { memberDoc ->
                                    if (memberDoc.getString("role") == "Co-Leader") listenForRequests()
                                    else { joinRequests = emptyList(); joinRequestsReg = null }
                                }
                        }
                    }
                    membersReg = db.collection("families").document(id).collection("members")
                        .addSnapshotListener { result, me ->
                            if (me != null) error = me.localizedMessage
                            members = result?.documents?.mapNotNull { it.data } ?: emptyList()
                        }
                    messagesReg = db.collection("families").document(id).collection("messages")
                        .orderBy("createdAt").limit(150)
                        .addSnapshotListener { result, chatError ->
                            if (chatError != null) error = chatError.localizedMessage
                            familyMessages = result?.documents?.mapNotNull { doc -> doc.data?.plus("messageId" to doc.id) } ?: emptyList()
                        }
                    activityReg = db.collection("families").document(id).collection("activity")
                        .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING).limit(100)
                        .addSnapshotListener { result, activityError ->
                            if (activityError != null) error = activityError.localizedMessage
                            familyActivity = result?.documents?.mapNotNull { doc -> doc.data?.plus("activityId" to doc.id) } ?: emptyList()
                        }
                } else { family = null; members = emptyList(); joinRequests = emptyList(); familyMessages = emptyList(); familyActivity = emptyList() }
            }
        onDispose { membershipReg.remove(); familyReg?.remove(); membersReg?.remove(); joinRequestsReg?.remove(); messagesReg?.remove(); activityReg?.remove(); discoverReg.remove() }
    }

    fun joinFamily() {
        val id = joinId.trim()
        if (id.isBlank()) { error = "Enter a Family ID."; return }
        busy = true
        val familyRef = db.collection("families").document(id)
        val memberRef = familyRef.collection("members").document(currentUser.userId)
        val membershipRef = db.collection("users").document(currentUser.userId).collection("family").document("current")
        val requestRef = familyRef.collection("joinRequests").document(currentUser.userId)
        db.runTransaction { tx ->
            val familySnap = tx.get(familyRef)
            check(familySnap.exists()) { "Family not found." }
            check(!tx.get(membershipRef).exists()) { "You already belong to a Family." }
            val requestSnap = tx.get(requestRef)
            val count = (familySnap.getLong("memberCount") ?: 0L).toInt()
            val max = familyCapacity((familySnap.getLong("familyLevel") ?: 1L).toInt())
            check(count < max) { "This Family is full." }
            val requiresApproval = familySnap.getBoolean("requiresApproval") == true
            if (requiresApproval && requestSnap.getString("status") != "APPROVED") {
                val requestStatus = requestSnap.getString("status")
                val createdAt = requestSnap.getTimestamp("createdAt")?.toDate()?.time ?: 0L
                val expiredPending = requestStatus == "PENDING" &&
                    createdAt > 0L && System.currentTimeMillis() - createdAt >= 24L * 60L * 60L * 1000L
                if (!requestSnap.exists()) {
                    tx.set(requestRef, mapOf(
                        "userId" to currentUser.userId,
                        "username" to currentUser.username,
                        "avatarUrl" to currentUser.avatarUrl,
                        "status" to "PENDING",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ))
                } else if (requestStatus == "REJECTED" || expiredPending) {
                    // Rejected applicants may apply again immediately. A still-pending
                    // request may be refreshed only after its 24-hour Applied window.
                    tx.update(requestRef, mapOf(
                        "userId" to currentUser.userId,
                        "username" to currentUser.username,
                        "avatarUrl" to currentUser.avatarUrl,
                        "status" to "PENDING",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ))
                }
                return@runTransaction "REQUESTED"
            }
            tx.set(memberRef, mapOf("userId" to currentUser.userId, "username" to currentUser.username, "avatarUrl" to currentUser.avatarUrl, "role" to "Member", "joinedAt" to FieldValue.serverTimestamp()))
            tx.set(membershipRef, mapOf("familyId" to id, "familyName" to (familySnap.getString("name") ?: "Family"), "role" to "Member", "updatedAt" to FieldValue.serverTimestamp()))
            tx.update(familyRef, mapOf("memberCount" to count + 1, "memberIds" to FieldValue.arrayUnion(currentUser.userId), "updatedAt" to FieldValue.serverTimestamp()))
            if (requestSnap.exists()) tx.update(requestRef, mapOf("status" to "JOINED", "updatedAt" to FieldValue.serverTimestamp()))
            "JOINED"
        }.addOnSuccessListener { result ->
            busy = false
            if (result == "REQUESTED") {
                appliedAtByFamily = appliedAtByFamily + (id to System.currentTimeMillis())
                error = "Applied successfully. Waiting for Family approval."
            } else {
                appliedAtByFamily = appliedAtByFamily - id
                error = null
            }
        }.addOnFailureListener {
            busy = false
            error = it.localizedMessage ?: "Could not join Family."
        }
    }

    fun respondToFamilyJoinRequest(userId: String, approved: Boolean) {
        val id = familyId ?: return
        val familyRef = db.collection("families").document(id)
        val requestRef = familyRef.collection("joinRequests").document(userId)
        val memberRef = familyRef.collection("members").document(userId)
        val membershipRef = db.collection("users").document(userId).collection("family").document("current")
        db.runTransaction { tx ->
            val familySnap = tx.get(familyRef)
            val actorSnap = tx.get(familyRef.collection("members").document(currentUser.userId))
            val requestSnap = tx.get(requestRef)
            val existingMember = tx.get(memberRef)
            val existingMembership = tx.get(membershipRef)
            check(familySnap.exists() && requestSnap.exists()) { "Family request no longer exists." }
            check(requestSnap.getString("status") == "PENDING") { "This request has already been reviewed." }
            val actorRole = if (familySnap.getString("ownerId") == currentUser.userId) "Leader" else actorSnap.getString("role") ?: "Member"
            check(actorRole == "Leader" || actorRole == "Co-Leader") { "Only Leader or Co-Leader can review requests." }
            if (approved) {
                check(!existingMembership.exists() && !existingMember.exists()) { "This user already belongs to a Family." }
                val count = (familySnap.getLong("memberCount") ?: 0L).toInt()
                val max = familyCapacity((familySnap.getLong("familyLevel") ?: 1L).toInt())
                check(count < max) { "This Family is full." }
                val memberName = requestSnap.getString("username") ?: "Yuna user"
                val avatar = requestSnap.getString("avatarUrl") ?: ""
                tx.set(memberRef, mapOf(
                    "userId" to userId, "username" to memberName, "avatarUrl" to avatar,
                    "role" to "Member", "joinedAt" to FieldValue.serverTimestamp()
                ))
                tx.set(membershipRef, mapOf(
                    "familyId" to id, "familyName" to (familySnap.getString("name") ?: "Family"),
                    "role" to "Member", "updatedAt" to FieldValue.serverTimestamp()
                ))
                tx.update(familyRef, mapOf(
                    "memberCount" to count + 1,
                    "memberIds" to FieldValue.arrayUnion(userId),
                    "updatedAt" to FieldValue.serverTimestamp()
                ))
            }
            tx.update(requestRef, mapOf(
                "status" to if (approved) "JOINED" else "REJECTED",
                "reviewedBy" to currentUser.userId,
                "updatedAt" to FieldValue.serverTimestamp()
            ))
            approved
        }.addOnFailureListener { error = it.localizedMessage ?: "Could not review Family request." }
    }

    fun sendFamilyMessage() {
        val text = chatText.trim()
        val id = familyId ?: return
        if (text.isBlank()) return
        if (text.length > 1000) { error = "Message is too long."; return }
        val message = mapOf(
            "senderId" to currentUser.userId,
            "senderName" to currentUser.username,
            "text" to text,
            "type" to "TEXT",
            "createdAt" to FieldValue.serverTimestamp()
        )
        db.collection("families").document(id).collection("messages").add(message)
            .addOnSuccessListener { savedMessage ->
                chatText = ""
                pushScope.launch {
                    ChatPushNotifier.notify("family", id, savedMessage.id)
                }
            }
            .addOnFailureListener { error = it.localizedMessage ?: "Message could not be sent." }
    }

    fun publishFamilyActivity() {
        val id = familyId ?: return
        val caption = activityCaption.trim()
        val url = activityMediaUrl.trim()
        if (caption.isBlank()) { error = "Add a caption first."; return }
        if (caption.length > 500) { error = "Caption is too long."; return }
        if (url.isNotBlank() && (!url.startsWith("https://") || url.length > 1000)) {
            error = "Media link must be a valid HTTPS URL."; return
        }
        db.collection("families").document(id).collection("activity").add(mapOf(
            "type" to activityType, "caption" to caption, "mediaUrl" to url,
            "authorId" to currentUser.userId, "authorName" to currentUser.username,
            "createdAt" to FieldValue.serverTimestamp()
        )).addOnSuccessListener {
            activityCaption = ""; activityMediaUrl = ""
        }.addOnFailureListener { error = it.localizedMessage ?: "Could not publish." }
    }

    fun createFamily() {
        val cleanName = name.trim()
        if (cleanName.length !in 3..20) { error = "Family name must be 3–20 characters."; return }
        if (location.isBlank()) { error = "Search and select a Family location first."; return }
        if (busy) return
        busy = true

        fun tryCreateFamily(remainingAttempts: Int) {
            if (remainingAttempts <= 0) {
                busy = false
                error = "Could not generate an available Family ID. Please try again."
                return
            }
            val shortId = kotlin.random.Random.nextInt(1000, 10000).toString()
            val ref = db.collection("families").document(shortId)
            val memberRef = ref.collection("members").document(currentUser.userId)
            val userFamilyRef = db.collection("users").document(currentUser.userId)
                .collection("family").document("current")

            db.runTransaction { tx ->
                val existing = tx.get(ref)
                if (existing.exists()) throw IllegalStateException("FAMILY_ID_TAKEN")
                tx.set(ref, mapOf(
                    "familyId" to shortId, "name" to cleanName, "ownerId" to currentUser.userId,
                    "ownerName" to currentUser.username, "ownerAvatarUrl" to "",
                    "coverUrl" to "", "location" to location.trim(), "familyTaillight" to "", "bulletin" to bulletin.trim(),
                    "tags" to tags.split(",").map { it.trim() }.filter { it.isNotBlank() }.take(8),
                    "memberCount" to 1, "maxMembers" to 50, "familyLevel" to 1L, "familyExpTotal" to 0L, "familyExpRemainderCoins" to 0L, "familyLevelExp" to 0L, "familyLevelRequiredExp" to 40000L, "memberIds" to listOf(currentUser.userId),
                    "createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp()
                ))
                tx.set(memberRef, mapOf(
                    "userId" to currentUser.userId, "username" to currentUser.username,
                    "avatarUrl" to currentUser.avatarUrl, "role" to "Owner",
                    "joinedAt" to FieldValue.serverTimestamp()
                ))
                tx.set(userFamilyRef, mapOf(
                    "familyId" to shortId, "familyName" to cleanName, "role" to "Owner",
                    "updatedAt" to FieldValue.serverTimestamp()
                ))
                shortId
            }.addOnSuccessListener { createdId ->
                busy = false
                error = null
                familyId = createdId
            }.addOnFailureListener { exception ->
                val message = exception.localizedMessage.orEmpty()
                if (message.contains("FAMILY_ID_TAKEN")) {
                    tryCreateFamily(remainingAttempts - 1)
                } else {
                    busy = false
                    error = "Family creation failed: ${message.ifBlank { "Please try again." }}"
                }
            }
        }

        tryCreateFamily(20)
    }

    if (showLocationPicker) {
        FamilyLocationPicker(
            currentValue = if (familyId != null) (family?.get("location") as? String).orEmpty() else location,
            onDismiss = { showLocationPicker = false },
            onSave = { chosen ->
            location = chosen
            showLocationPicker = false
            familyId?.let { id ->
                db.collection("families").document(id).update(mapOf("location" to chosen, "updatedAt" to FieldValue.serverTimestamp()))
                    .addOnFailureListener { error = it.localizedMessage ?: "Could not update location." }
            }
        })
    }
    if (showAnnouncementDialog) {
        AlertDialog(
            onDismissRequest = { showAnnouncementDialog = false },
            title = { Text("Family Announcement") },
            text = {
                OutlinedTextField(
                    value = announcementDraft,
                    onValueChange = { announcementDraft = it.take(500) },
                    label = { Text("Announcement") },
                    supportingText = { Text("${announcementDraft.length}/500 characters") },
                    modifier = Modifier.fillMaxWidth(), minLines = 3, maxLines = 5
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val id = familyId
                    if (id != null && announcementDraft.trim().isNotBlank()) {
                        db.collection("families").document(id).update(mapOf(
                            "bulletin" to announcementDraft.trim(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )).addOnSuccessListener { showAnnouncementDialog = false }
                            .addOnFailureListener { error = it.localizedMessage ?: "Could not update announcement." }
                    } else if (announcementDraft.isBlank()) {
                        error = "Announcement cannot be empty."
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAnnouncementDialog = false }) { Text("Cancel") } }
        )
    }

    if (showRolePermissionsDialog) {
        AlertDialog(
            onDismissRequest = { showRolePermissionsDialog = false },
            title = { Text("Family Role Permissions") },
            text = {
                Column(Modifier.fillMaxWidth().heightIn(max = 460.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Leader", fontWeight = FontWeight.Bold, color = FamilyAccent)
                    Text("Can manage every member and role, remove members, accept or reject join requests, and edit the Family name, DP and welcome message.")
                    Divider()
                    Text("Co-Leader", fontWeight = FontWeight.Bold, color = FamilyAccent)
                    Text("Can manage Admins and normal members, remove them, and review join requests. Cannot manage the Leader.")
                    Divider()
                    Text("Admin", fontWeight = FontWeight.Bold, color = FamilyAccent)
                    Text("Can manage or remove normal Family members only.")
                    Divider()
                    Text("Member", fontWeight = FontWeight.Bold, color = FamilyAccent)
                    Text("Can participate in Family activities; no role-management permissions.")
                    Text("Spotlight titles such as Prince/Princess, Boss, Top Gifter and Top Star are display titles, not management permissions.", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                }
            },
            confirmButton = { TextButton(onClick = { showRolePermissionsDialog = false }) { Text("Done") } }
        )
    }

    if (showManageRolesDialog) {
        AlertDialog(
            onDismissRequest = { showManageRolesDialog = false },
            title = { Text("Manage Family Roles") },
            text = {
                Column(Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Select a member below to manage their Family role, display title, or membership.")
                    members.sortedBy { member -> when (member["role"] as? String) { "Owner", "Leader" -> 0; "Co-Leader" -> 1; "Admin" -> 2; else -> 3 } }.forEach { member ->
                        Row(Modifier.fillMaxWidth().clickable {
                            showManageRolesDialog = false
                            selectedRoleMember = member
                        }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            FamilyMemberAvatar(member = member, size = 38.dp)
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(member["username"] as? String ?: "Member", fontWeight = FontWeight.SemiBold)
                                Text((member["role"] as? String ?: "Member") + (member["familyTitle"] as? String)?.let { " · $it" }.orEmpty(), color = Color.Gray, style = MaterialTheme.typography.labelSmall)
                            }
                            val memberRole = member["role"] as? String ?: "Member"
                            val titleAssigned = (member["familyTitle"] as? String).orEmpty().isNotBlank()
                            val mayManageTitle = member["userId"] != currentUser.userId &&
                                (currentFamilyRole == "Owner" || currentFamilyRole == "Leader" ||
                                    (currentFamilyRole == "Co-Leader" && memberRole !in listOf("Owner", "Leader", "Co-Leader")))
                            if (titleAssigned && mayManageTitle) {
                                TextButton(onClick = {
                                    val memberId = member["userId"] as? String ?: return@TextButton
                                    db.collection("families").document(familyId!!).collection("members").document(memberId)
                                        .update(mapOf("familyTitle" to "", "updatedAt" to FieldValue.serverTimestamp()))
                                        .addOnFailureListener { error = it.localizedMessage ?: "Could not remove role title." }
                                }) { Text("Remove from role", color = Color(0xFFD32F5F), style = MaterialTheme.typography.labelSmall) }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showManageRolesDialog = false }) { Text("Done") } }
        )
    }

    selectedRoleMember?.let { target ->
        val targetId = target["userId"] as? String ?: ""
        val targetRole = target["role"] as? String ?: "Member"
        val targetIsLeader = targetRole == "Owner" || targetRole == "Leader"
        val canManageTarget = targetId != currentUser.userId && !targetIsLeader && when (currentFamilyRole) {
            "Owner", "Leader" -> true
            "Co-Leader" -> targetRole == "Admin" || targetRole == "Member"
            "Admin" -> targetRole == "Member"
            else -> false
        }
        AlertDialog(
            onDismissRequest = { selectedRoleMember = null },
            title = { Text(target["username"] as? String ?: "Family member") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Current role: $targetRole")
                    if (canManageTarget) {
                        listOf("Co-Leader", "Admin", "Member").filter { role ->
                            when (currentFamilyRole) { "Owner", "Leader" -> true; "Co-Leader" -> role != "Co-Leader"; else -> role == "Member" }
                        }.forEach { role ->
                            TextButton(onClick = {
                                val id = familyId
                                if (id != null) {
                                    val familyRef = db.collection("families").document(id)
                                    val memberRef = familyRef.collection("members").document(targetId)
                                    val membershipRef = db.collection("users").document(targetId).collection("family").document("current")
                                    db.runTransaction { tx ->
                                        val familySnap = tx.get(familyRef)
                                        val actorSnap = tx.get(familyRef.collection("members").document(currentUser.userId))
                                        val targetSnap = tx.get(memberRef)
                                        val membershipSnap = tx.get(membershipRef)
                                        val actorRole = if (familySnap.getString("ownerId") == currentUser.userId) "Leader" else actorSnap.getString("role") ?: "Member"
                                        val oldRole = targetSnap.getString("role") ?: "Member"
                                        val permitted = targetId != currentUser.userId && oldRole != "Owner" && oldRole != "Leader" && when (actorRole) {
                                            "Leader" -> true
                                            "Co-Leader" -> oldRole == "Admin" || oldRole == "Member"
                                            "Admin" -> oldRole == "Member"
                                            else -> false
                                        }
                                        check(permitted) { "You do not have permission to change this member's role." }
                                        tx.update(memberRef, mapOf("role" to role, "updatedAt" to FieldValue.serverTimestamp()))
                                        if (membershipSnap.exists()) tx.update(membershipRef, mapOf("role" to role, "updatedAt" to FieldValue.serverTimestamp()))
                                    }.addOnSuccessListener { selectedRoleMember = null }
                                        .addOnFailureListener { error = it.localizedMessage ?: "Could not update member role."; selectedRoleMember = null }
                                }
                            }) { Text("Set $role") }
                        }
                        if (currentFamilyRole != "Admin") {
                            listOf("Prince", "Princess", "Boss", "Top Gifter", "Top Star").forEach { title ->
                                TextButton(onClick = {
                                    val id = familyId
                                    if (id != null) db.collection("families").document(id).collection("members").document(targetId)
                                        .update(mapOf("familyTitle" to title, "updatedAt" to FieldValue.serverTimestamp()))
                                        .addOnFailureListener { error = it.localizedMessage ?: "Could not update member title." }
                                    selectedRoleMember = null
                                }) { Text("Set title: $title") }
                            }
                            TextButton(onClick = {
                                val id = familyId
                                if (id != null) db.collection("families").document(id).collection("members").document(targetId)
                                    .update(mapOf("familyTitle" to "", "updatedAt" to FieldValue.serverTimestamp()))
                                    .addOnFailureListener { error = it.localizedMessage ?: "Could not clear member title." }
                                selectedRoleMember = null
                            }) { Text("Remove display title") }
                        }
                        TextButton(onClick = {
                            val id = familyId
                            if (id != null) {
                                val familyRef = db.collection("families").document(id)
                                val memberRef = familyRef.collection("members").document(targetId)
                                val membershipRef = db.collection("users").document(targetId).collection("family").document("current")
                                db.runTransaction { tx ->
                                    val familySnap = tx.get(familyRef)
                                    val actorSnap = tx.get(familyRef.collection("members").document(currentUser.userId))
                                    val targetSnap = tx.get(memberRef)
                                    val membershipSnap = tx.get(membershipRef)
                                    val actorRole = if (familySnap.getString("ownerId") == currentUser.userId) "Leader" else actorSnap.getString("role") ?: "Member"
                                    val oldRole = targetSnap.getString("role") ?: "Member"
                                    val permitted = targetId != currentUser.userId && oldRole != "Owner" && oldRole != "Leader" && when (actorRole) {
                                        "Leader" -> true
                                        "Co-Leader" -> oldRole == "Admin" || oldRole == "Member"
                                        "Admin" -> oldRole == "Member"
                                        else -> false
                                    }
                                    check(permitted) { "You do not have permission to remove this member." }
                                    tx.delete(memberRef)
                                    if (membershipSnap.exists()) tx.delete(membershipRef)
                                    tx.update(familyRef, mapOf("memberIds" to FieldValue.arrayRemove(targetId), "memberCount" to ((familySnap.getLong("memberCount") ?: 1L) - 1L).coerceAtLeast(1L), "updatedAt" to FieldValue.serverTimestamp()))
                                }.addOnSuccessListener { selectedRoleMember = null }
                                    .addOnFailureListener { error = it.localizedMessage ?: "Could not remove member."; selectedRoleMember = null }
                            }
                        }, colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFD32F5F))) { Text("Remove from Family") }
                    } else Text("You do not have permission to manage this member.")
                }
            },
            confirmButton = { TextButton(onClick = { selectedRoleMember = null }) { Text("Close") } }
        )
    }

    if (showFamilyEditDialog) {
        AlertDialog(
            onDismissRequest = { showFamilyEditDialog = false },
            title = { Text("Edit Family") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { showFamilyEditDialog = false; familyNameDraft = family?.get("name") as? String ?: ""; showFamilyNameDialog = true }) { Text("Edit Family Name") }
                    TextButton(onClick = { showFamilyEditDialog = false; coverPicker.launch("image/*") }) { Text("Change Family DP") }
                    TextButton(onClick = {
                        showFamilyEditDialog = false
                        taillightDraft = family?.get("familyTaillight") as? String ?: ""
                        showTaillightDialog = true
                    }) { Text("Change Family Taillight") }
                    TextButton(onClick = { showFamilyEditDialog = false; announcementDraft = family?.get("bulletin") as? String ?: ""; showAnnouncementDialog = true }) { Text("Edit Welcome Message") }
                    TextButton(onClick = { showFamilyEditDialog = false; showManageRolesDialog = true }) { Text("Manage Roles") }
                }
            },
            confirmButton = { TextButton(onClick = { showFamilyEditDialog = false }) { Text("Close") } }
        )
    }

    if (showLeaveFamilyDialog) {
        AlertDialog(onDismissRequest = { showLeaveFamilyDialog = false }, title = { Text("Leave Family?") },
            text = { Text("You will leave this Family and can join another one later. The Family itself will remain active.") },
            confirmButton = { TextButton(onClick = {
                val id = familyId
                if (id != null && !busy) {
                    busy = true
                    val familyRef = db.collection("families").document(id)
                    val memberRef = familyRef.collection("members").document(currentUser.userId)
                    val membershipRef = db.collection("users").document(currentUser.userId).collection("family").document("current")
                    db.runTransaction { tx ->
                        val fs = tx.get(familyRef); val ms = tx.get(memberRef); val us = tx.get(membershipRef)
                        check(fs.exists() && ms.exists() && us.exists()) { "Family membership was not found." }
                        check(fs.getString("ownerId") != currentUser.userId && ms.getString("role") != "Owner") { "The Family leader must transfer leadership before leaving." }
                        val ids = (fs.get("memberIds") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                        check(currentUser.userId in ids && ids.size > 1) { "You are not a removable member of this Family." }
                        tx.update(familyRef, mapOf("memberIds" to FieldValue.arrayRemove(currentUser.userId), "memberCount" to (ids.size - 1), "updatedAt" to FieldValue.serverTimestamp()))
                        tx.delete(memberRef); tx.delete(membershipRef)
                    }.addOnSuccessListener { busy = false; showLeaveFamilyDialog = false; familyId = null; family = null; members = emptyList(); selectedTab = "Daily" }
                     .addOnFailureListener { busy = false; error = it.localizedMessage ?: "Could not leave Family."; showLeaveFamilyDialog = false }
                }
            }) { Text(if (busy) "Leaving…" else "Leave", color = Color(0xFFD32F5F)) } },
            dismissButton = { TextButton(onClick = { showLeaveFamilyDialog = false }) { Text("Cancel") } })
    }

    if (showFamilyInfoDialog) {
        val currentLevel = ((family?.get("familyLevel") as? Number)?.toInt() ?: 1).coerceIn(1, 30)
        AlertDialog(
            onDismissRequest = { showFamilyInfoDialog = false },
            title = { Text("Family EXP Rules") },
            text = {
                Column(Modifier.fillMaxWidth().heightIn(max = 480.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Gifts between members of this Family in Family Chat, Group Chats, Inbox and Voice Rooms earn shared Family EXP. Self-gifts also count.")
                    Text("10 Coins = 1 Family EXP", color = FamilyAccent, fontWeight = FontWeight.Bold)
                    Text("Self-gifts also count when both gift accounts belong to the same Family.")
                    Text("Current Level: $currentLevel / 30  •  Capacity: ${familyCapacity(currentLevel)} members", fontWeight = FontWeight.Bold, color = familyLevelColor(currentLevel))
                    Divider()
                    FAMILY_LEVEL_EXP_REQUIREMENTS.forEachIndexed { index, exp ->
                        Text("Level ${index + 1} to ${index + 2}: $exp EXP  •  ${exp * 10} Coins")
                    }
                    Text("EXP is credited from verified gift transactions and shared by all Family members.", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                    Divider()
                    Text("Role Permissions", fontWeight = FontWeight.Bold, color = FamilyAccent)
                    Text("Leader: manages all roles and members, accepts/rejects requests, and edits Family details.")
                    Text("Co-Leader: manages Admins and normal members, and reviews join requests.")
                    Text("Admin: manages normal members only.")
                    Text("Member: no management permissions.")
                    if (isCurrentFamilyMember && family?.get("ownerId") != currentUser.userId) TextButton(onClick = { showFamilyInfoDialog = false; showLeaveFamilyDialog = true }) { Text("Leave Family", color = Color(0xFFD32F5F), fontWeight = FontWeight.Bold) }
                    if (isViewingAnotherFamily) Text("You are in another Family.", color = Color(0xFFD32F5F), fontWeight = FontWeight.Bold)
                }
            },
            confirmButton = { TextButton(onClick = { showFamilyInfoDialog = false }) { Text("Okay") } }
        )
    }

    if (showDetailsDialog) {
        AlertDialog(
            onDismissRequest = { showDetailsDialog = false },
            title = { Text("Edit Family Details") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = bulletin, onValueChange = { bulletin = it }, label = { Text("Family Bulletin") }, modifier = Modifier.fillMaxWidth(), minLines = 2, maxLines = 4)
                    OutlinedTextField(value = tags, onValueChange = { tags = it }, label = { Text("Family Tags (comma separated)") }, modifier = Modifier.fillMaxWidth(), minLines = 2, maxLines = 3)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val id = familyId
                    val cleanTags = tags.split(",").map { it.trim() }.filter { it.isNotBlank() && !it.equals("Sing", true) && !it.equals("Singing", true) }.take(8)
                    if (bulletin.length > 500 || cleanTags.any { it.length > 24 }) {
                        error = "Bulletin must be 500 characters or less; each tag must be 24 characters or less."
                    } else if (id != null) {
                        db.collection("families").document(id).update(mapOf(
                            "bulletin" to bulletin.trim(), "tags" to cleanTags,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )).addOnSuccessListener { showDetailsDialog = false }
                            .addOnFailureListener { error = it.localizedMessage ?: "Could not update Family details." }
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showDetailsDialog = false }) { Text("Cancel") } }
        )
    }

    if (showFamilyNameDialog) {
        AlertDialog(
            onDismissRequest = { showFamilyNameDialog = false },
            title = { Text("Edit Family Name") },
            text = {
                OutlinedTextField(
                    value = familyNameDraft,
                    onValueChange = { familyNameDraft = it.take(20) },
                    label = { Text("Family Name") },
                    supportingText = { Text("${familyNameDraft.length}/20 characters (minimum 3)") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val id = familyId
                    val cleanName = familyNameDraft.trim()
                    if (cleanName.length !in 3..20) {
                        error = "Family name must be 3–20 characters."
                    } else if (id != null && family?.get("ownerId") == currentUser.userId) {
                        db.collection("families").document(id).update(
                            mapOf("name" to cleanName, "updatedAt" to FieldValue.serverTimestamp())
                        ).addOnSuccessListener { showFamilyNameDialog = false }
                            .addOnFailureListener { error = it.localizedMessage ?: "Could not update Family name." }
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showFamilyNameDialog = false }) { Text("Cancel") } }
        )
    }

    if (showTaillightDialog) {
        AlertDialog(
            onDismissRequest = { showTaillightDialog = false },
            title = { Text("Family Taillight") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = taillightDraft,
                        onValueChange = { taillightDraft = it.take(10) },
                        label = { Text("Taillight name") },
                        singleLine = true,
                        supportingText = { Text("${taillightDraft.length}/10 characters (minimum 3)") }
                    )
                    if (taillightDraft.isNotBlank()) {
                        FamilyTaillight(
                            name = taillightDraft.trim(),
                            modifier = Modifier.fillMaxWidth().height(76.dp),
                            textSize = 17.sp,
                            familyLevel = ((family?.get("familyLevel") as? Number)?.toInt() ?: 1).coerceIn(1, 30)
                        )
                    }
                }
            },
            confirmButton = { TextButton(
                enabled = !savingTaillight && taillightDraft.trim().length in 3..10,
                onClick = {
                    val id = familyId ?: return@TextButton
                    val value = taillightDraft.trim()
                    if (value.length !in 3..10) { error = "Taillight name must be 3–10 characters."; return@TextButton }
                    savingTaillight = true
                    db.collection("families").document(id).update(
                        mapOf("familyTaillight" to value, "updatedAt" to FieldValue.serverTimestamp())
                    ).addOnSuccessListener {
                        family = family?.toMutableMap()?.apply { put("familyTaillight", value) }
                        savingTaillight = false
                        showTaillightDialog = false
                    }.addOnFailureListener {
                        savingTaillight = false
                        error = it.localizedMessage ?: "Could not update Family Taillight."
                    }
                }
            ) { Text(if (savingTaillight) "Saving…" else "Save") } },
            dismissButton = { TextButton(onClick = { showTaillightDialog = false }) { Text("Cancel") } }
        )
    }

    if (familyChatFullScreen && familyId != null) {
        FamilyInboxChatScreen(
            familyId = familyId!!,
            familyName = family?.get("name") as? String ?: "Family",
            familyCoverUrl = family?.get("coverUrl") as? String ?: "",
            currentUser = currentUser,
            onBack = { familyChatFullScreen = false }
        )
        return
    }

    Scaffold(
        topBar = {
            Row(Modifier.fillMaxWidth().height(56.dp).background(Color(0xFFFAF8FF)), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back", tint = Color(0xFF30283D)) }
                Text("Family", style = MaterialTheme.typography.titleLarge.copy(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic), fontWeight = FontWeight.ExtraBold, color = Color(0xFF8B5CC7), modifier = Modifier.weight(1f))
                TextButton(onClick = { showFamilyInfoDialog = true }) { Text("ⓘ Info", color = Color(0xFF9B18E8)) }
                if (familyId != null && isFamilyLeader) TextButton(onClick = { showFamilyEditDialog = true }) { Text("✎ Edit", color = Color(0xFF9B18E8)) }
                if (familyId != null && canReviewFamilyRequests) TextButton(onClick = { selectedTab = "Requests" }) { Text("Requests${if (joinRequests.isNotEmpty()) " (${joinRequests.size})" else ""}", color = Color(0xFF9B18E8)) }
                if (familyId != null) TextButton(onClick = {
                    val inviteId = family?.get("familyId") as? String ?: familyId.orEmpty()
                    val inviteName = family?.get("name") as? String ?: "our Family"
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "Join my Yuna Family: $inviteName\\nFamily ID: $inviteId\\nOpen Yuna and enter this Family ID to join.")
                    }
                    context.startActivity(Intent.createChooser(send, "Invite to Family"))
                }) { Text("➤ Invite", color = Color(0xFF9B18E8)) }
            }
        },
        containerColor = Color(0xFFFAF8FF)
    ) { padding ->
        if (isViewingAnotherFamily) {
            Surface(color = Color(0xFFFFE9E9), modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp), shape = RoundedCornerShape(12.dp)) {
                Text("You're in another Family. You can view this Family, but its tasks are locked.", color = Color(0xFFB3261E), fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall)
            }
        }
        if (familyId == null) {
            LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                item {
                    Surface(color = Color(0xFF111A2A), contentColor = Color(0xFFF7F3E8), shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFFB88A3B), RoundedCornerShape(22.dp))) {
                        Column(Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Groups, null, tint = FamilyAccent, modifier = Modifier.size(54.dp))
                            Text("Create Your Family", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                            Text("Start your own community on Yuna.", color = Color.Gray)
                        }
                    }
                }
                item {
                    Surface(color = Color(0xFF111A2A), contentColor = Color(0xFFF7F3E8), shape = RoundedCornerShape(22.dp)) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(name, { name = it.take(20) }, Modifier.fillMaxWidth(), label = { Text("Family Name") }, supportingText = { Text("${name.length}/20 characters (minimum 3)") }, singleLine = true)
                            Box(
                                modifier = Modifier.fillMaxWidth().clickable { showLocationPicker = true }
                            ) {
                                OutlinedTextField(
                                    value = location,
                                    onValueChange = {},
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Family Location · Select country and state") },
                                    placeholder = { Text("Tap to choose country / state") },
                                    trailingIcon = { Text("Select", color = FamilyAccent, fontWeight = FontWeight.SemiBold) },
                                    singleLine = true,
                                    enabled = false
                                )
                            }
                            OutlinedTextField(tags, { tags = it }, Modifier.fillMaxWidth(), label = { Text("Family Tags") })
                            OutlinedTextField(bulletin, { bulletin = it }, Modifier.fillMaxWidth(), label = { Text("Bulletin / Welcome Message") }, minLines = 3)
                            Divider()
                            Text("Already have a Family ID?", fontWeight = FontWeight.SemiBold)
                            OutlinedTextField(joinId, { joinId = it }, Modifier.fillMaxWidth(), label = { Text("Enter Family ID") }, singleLine = true)
                            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                            Text("Families you can join", fontWeight = FontWeight.Bold, color = Color(0xFFE2B9F7))
                            if (discoverFamilies.isEmpty()) Text("No Families available right now.", color = Color.Gray)
                            discoverFamilies.forEach { listed ->
                                val listedId = listed["familyId"] as? String ?: ""
                                val listedLevel = ((listed["familyLevel"] as? Number)?.toInt() ?: 1).coerceIn(1, 30)
                                val listedCount = (listed["memberCount"] as? Number)?.toInt() ?: 0
                                val listedMax = familyCapacity(listedLevel)
                                val full = listedCount >= listedMax
                                val appliedAt = appliedAtByFamily[listedId]
                                val alreadyApplied = appliedAt != null &&
                                    System.currentTimeMillis() - appliedAt < 24L * 60L * 60L * 1000L
                                Surface(
                                    color = Color(0xFF1A2638),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth().graphicsLayer(alpha = if (alreadyApplied) 0.62f else 1f)
                                ) {
                                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(listed["name"] as? String ?: "Family", fontWeight = FontWeight.Bold)
                                            Text("Lv.$listedLevel • $listedCount/$listedMax members", color = familyLevelColor(listedLevel), style = MaterialTheme.typography.bodySmall)
                                            if (full) Text("Family Full", color = Color(0xFFE36B73), style = MaterialTheme.typography.labelSmall)
                                        }
                                        OutlinedButton(
                                            onClick = { joinId = listedId; joinFamily() },
                                            enabled = !busy && !full && !alreadyApplied && listedId.isNotBlank()
                                        ) {
                                            Text(when {
                                                full -> "Full"
                                                alreadyApplied -> "Applied"
                                                else -> "Join"
                                            })
                                        }
                                    }
                                }
                            }
                            OutlinedButton(onClick = ::joinFamily, enabled = !busy && joinId.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Join Family") }
                            Button(onClick = ::createFamily, enabled = !busy, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = FamilyAccent)) {
                                if (busy) CircularProgressIndicator(Modifier.size(18.dp), color = Color.White)
                                else Text("Create Family", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        } else {
            val f = family.orEmpty()
            LazyColumn(Modifier.fillMaxSize().background(Color(0xFFFAF8FF)).padding(padding), contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    val familyHeaderShape = RoundedCornerShape(24.dp)
                    val ownerId = f["ownerId"] as? String ?: ""
                    Surface(
                        color = Color.Transparent,
                        shape = familyHeaderShape,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
                            .border(2.dp, Brush.linearGradient(listOf(Color(0xFFD8B15A), Color(0xFF8D7440), Color(0xFF45DFFF), Color(0xFFD8B15A))), familyHeaderShape)
                    ) {
                        Box(
                            Modifier.fillMaxWidth().height(230.dp)
                                .background(Brush.linearGradient(listOf(Color(0xFFFFF9FF), Color(0xFFF1E5FC), Color(0xFFFFF8FF))))
                        ) {
                            val cover = (f["coverUrl"] as? String).orEmpty()
                            if (cover.isNotBlank()) {
                                AsyncImage(
                                    model = cover,
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize().graphicsLayer(alpha = 0.09f),
                                    contentScale = ContentScale.Crop
                                )
                            }
                            Box(Modifier.fillMaxSize().background(
                                Brush.verticalGradient(listOf(Color(0x08FFFFFF), Color(0x12FFFFFF), Color(0x18FFFFFF)))
                            ))
                            if (ownerId == currentUser.userId) {
                                IconButton(
                                    onClick = { if (!uploadingCover) coverPicker.launch("image/*") },
                                    enabled = !uploadingCover,
                                    modifier = Modifier.align(Alignment.TopEnd).padding(top = 30.dp, end = 8.dp)
                                        .size(38.dp)
                                        .background(Color(0x88001F1D), RoundedCornerShape(50))
                                        .border(1.dp, Color(0xFFE7C878), RoundedCornerShape(50))
                                ) {
                                    if (uploadingCover) CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp), color = Color(0xFFE7C878), strokeWidth = 2.dp
                                    ) else Icon(Icons.Default.Edit, contentDescription = "Edit Family cover", tint = Color(0xFFF0D99A), modifier = Modifier.size(19.dp))
                                }
                            }
                            Column(
                                Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Box(
                                        Modifier.size(100.dp)
                                            .background(
                                                Brush.linearGradient(listOf(Color(0xFFFFE6A0), Color(0xFFD69B35), Color(0xFFFFF0B8), Color(0xFFB77A22))),
                                                RoundedCornerShape(21.dp)
                                            )
                                            .border(1.5.dp, Color(0xFFFFD978), RoundedCornerShape(21.dp))
                                            .padding(5.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (cover.isNotBlank()) {
                                            AsyncImage(model = cover, contentDescription = "Family DP", modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(15.dp)).border(1.dp, Color(0xFFFFE7A5), RoundedCornerShape(15.dp)), contentScale = ContentScale.Crop)
                                        }
                                    }
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = f["name"] as? String ?: "Family",
                                                color = Color(0xFF35105B),
                                                style = MaterialTheme.typography.headlineSmall.copy(fontSize = 29.sp, lineHeight = 32.sp),
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        Text(
                                            "Family ID: ${f["familyId"] ?: familyId}  •  Members: ${f["memberCount"] ?: members.size}/${familyCapacity(((f["familyLevel"] as? Number)?.toInt() ?: 1))}",
                                            color = Color(0xFF766B82),
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1
                                        )
                                    }
                                }
                                val familyLevel = ((f["familyLevel"] as? Number)?.toInt() ?: 1).coerceIn(1, 30)
                                val expNow = (f["familyLevelExp"] as? Number)?.toLong() ?: 0L
                                val expMax = ((f["familyLevelRequiredExp"] as? Number)?.toLong() ?: 40000L).coerceAtLeast(1L)
                                val totalFamilyExp = (f["familyExpTotal"] as? Number)?.toLong() ?: 0L
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text("Total EXP", color = Color(0xFF35105B), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier.size(58.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Image(
                                                painter = painterResource(R.drawable.family_level_badge),
                                                contentDescription = "Family level $familyLevel",
                                                modifier = Modifier.fillMaxSize(),
                                                contentScale = ContentScale.Fit
                                            )
                                            val levelShieldColors = listOf(
                                                Color(0xFF8B20C6), Color(0xFF1769AA), Color(0xFF16866A),
                                                Color(0xFFC04472), Color(0xFFB56A16), Color(0xFF4657B8),
                                                Color(0xFF8B4A9E), Color(0xFF247D91), Color(0xFF9B3F35),
                                                Color(0xFF477A35), Color(0xFF6A50B5), Color(0xFFB23C8A),
                                                Color(0xFF2873C7), Color(0xFF9A641D), Color(0xFF287E69),
                                                Color(0xFF763EAA), Color(0xFFB44E42), Color(0xFF3D629D),
                                                Color(0xFF9A3E65), Color(0xFF557B28), Color(0xFF5C45A6),
                                                Color(0xFFB05B20), Color(0xFF247F83), Color(0xFF873C91),
                                                Color(0xFF3F6EBA), Color(0xFF9D4D36), Color(0xFF367B4C),
                                                Color(0xFF7044A1), Color(0xFFB13E70), Color(0xFF346B91)
                                            )
                                            val shieldColor = levelShieldColors[(familyLevel - 1).coerceIn(0, 29)]
                                            Canvas(Modifier.fillMaxSize()) {
                                                val w = size.width
                                                val h = size.height
                                                val shield = Path().apply {
                                                    moveTo(w * 0.50f, h * 0.23f)
                                                    lineTo(w * 0.78f, h * 0.34f)
                                                    lineTo(w * 0.75f, h * 0.65f)
                                                    lineTo(w * 0.50f, h * 0.82f)
                                                    lineTo(w * 0.25f, h * 0.65f)
                                                    lineTo(w * 0.22f, h * 0.34f)
                                                    close()
                                                }
                                                drawPath(shield, shieldColor)
                                                drawPath(shield, Color(0xFFFFD86A), style = Stroke(width = 1.5.dp.toPx()))
                                            }
                                            Text(
                                                "Lv.$familyLevel",
                                                color = Color(0xFFFFF4F9),
                                                fontSize = 15.sp,
                                                lineHeight = 17.sp,
                                                fontWeight = FontWeight.Black,
                                                textAlign = TextAlign.Center,
                                                maxLines = 1
                                            )
                                        }
                                        Box(
                                            Modifier.weight(1f).padding(horizontal = 7.dp).height(12.dp)
                                                .clip(RoundedCornerShape(20.dp))
                                                .background(Color(0xFFE9E3F0))
                                                .border(1.5.dp, Color(0xFFBCA5D8), RoundedCornerShape(20.dp))
                                        ) {
                                            Box(
                                                Modifier.fillMaxWidth((expNow.toFloat() / expMax.toFloat()).coerceIn(0f, 1f))
                                                    .fillMaxHeight()
                                                    .clip(RoundedCornerShape(20.dp))
                                                    .background(Brush.horizontalGradient(listOf(Color(0xFF9B6BCB), Color(0xFFE6A6D7))))
                                            )
                                        }
                                        Text("${String.format("%,d", expNow)}/${String.format("%,d", expMax)}", color = Color(0xFF35105B), style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        f["bulletin"] as? String ?: "Welcome to our family ✨",
                                        color = Color(0xFF35105B), maxLines = 2, modifier = Modifier.weight(1f),
                                        style = MaterialTheme.typography.bodySmall
                                    )

                                }
                            }
                        }
                    }
                }
                item {
                    Row(Modifier.fillMaxWidth().background(Color(0xFFFAF8FF)).horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                        listOf("Daily", "Members", "Chat", "Rankings", "Requests").forEach { tab ->
                            Column(Modifier.clickable { selectedTab = tab }, horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(tab, color = if (selectedTab == tab) FamilyAccent else Color(0xFF81778F), fontWeight = if (selectedTab == tab) FontWeight.Bold else FontWeight.Medium)
                                if (selectedTab == tab) Spacer(Modifier.padding(top = 4.dp).width(24.dp).height(3.dp).background(FamilyAccent, RoundedCornerShape(3.dp)))
                            }
                        }
                    }
                }
                when (selectedTab) {
                    "Daily" -> {
                        item { FamilyDailyContent(f = f, familyId = familyId.orEmpty(), currentUserId = currentUser.userId, members = members, isCurrentFamilyMember = isCurrentFamilyMember, onOpenChat = { selectedTab = "Chat" }, onOpenMembers = { selectedTab = "Members" }) }
                    }
                    "Chat" -> {
                        item {
                            val familyCover = (f["coverUrl"] as? String).orEmpty()
                            Surface(
                                color = Color.White,
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp)
                                    .clickable { familyChatFullScreen = true }
                            ) {
                                Row(
                                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier.size(76.dp).clip(RoundedCornerShape(50))
                                            .background(Brush.sweepGradient(listOf(
                                                Color(0xFF8B5CC7), Color(0xFFFFB7DC),
                                                Color(0xFF72DCEB), Color(0xFFB99BE8),
                                                Color(0xFF8B5CC7)
                                            )))
                                            .border(1.5.dp, Color(0xFFFFFFFF), RoundedCornerShape(50))
                                            .padding(4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (familyCover.isNotBlank()) {
                                            AsyncImage(
                                                model = familyCover,
                                                contentDescription = "Family cover",
                                                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(50)),
                                                contentScale = ContentScale.Crop
                                            )
                                        } else {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = Color(0xFFECE5F7),
                                                modifier = Modifier.fillMaxSize()
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(Icons.Filled.Groups, contentDescription = null,
                                                        tint = Color(0xFF8B5CC7),
                                                        modifier = Modifier.size(30.dp))
                                                }
                                            }
                                        }
                                    }
                                    Spacer(Modifier.width(14.dp))
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text("${f["name"] as? String ?: "Family"} [Family]",
                                            fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("Open Family group chat", color = Color(0xFFCFB5E4),
                                            style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }
                    }
                    "Members" -> {
                        item { FamilyMembersContent(members = members, currentRole = currentFamilyRole, onMemberLongPress = { selectedRoleMember = it }) }
                    }
                    "Requests" -> {
                        item {
                            if (canReviewFamilyRequests) FamilyJoinRequestsCard(
                                requests = joinRequests,
                                onRespond = { userId, approved -> respondToFamilyJoinRequest(userId, approved) }
                            ) else Text("Only Leader and Co-Leader can review join requests.", modifier = Modifier.padding(16.dp))
                        }
                    }
                    "Info" -> {
                        item {
                            Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Surface(color = Color.White, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().clickable { showRolePermissionsDialog = true }.border(1.dp, Color(0xFFE5D3F8), RoundedCornerShape(18.dp))) {
                                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) { Text("Role Permissions", fontWeight = FontWeight.Bold, color = Color(0xFF35105B)); Text("Leader · Co-Leader · Admin · Member", color = Color.Gray, style = MaterialTheme.typography.bodySmall) }
                                        Text("›", color = FamilyAccent, fontSize = 24.sp)
                                    }
                                }
                            }
                            FamilyInfoCard(
                                f = f, familyId = familyId, members = members,
                                taillight = f["familyTaillight"] as? String ?: "",
                                onEditLocation = { showLocationPicker = true },
                                onChangeCover = { if (f["ownerId"] == currentUser.userId && !uploadingCover) coverPicker.launch("image/*") },
                                uploadingCover = uploadingCover,
                                coverUploadError = coverUploadError,
                                onEditTaillight = {
                                    taillightDraft = f["familyTaillight"] as? String ?: ""
                                    showTaillightDialog = true
                                },
                                onEditDetails = {
                                    bulletin = f["bulletin"] as? String ?: ""
                                    tags = ((f["tags"] as? List<*>)?.filterIsInstance<String>() ?: emptyList()).joinToString(", ")
                                    showDetailsDialog = true
                                },
                                onOpenGroups = { selectedTab = "Members" },
                                onOpenAlbum = { selectedTab = "Album" },
                                requiresApproval = f["requiresApproval"] == true,
                                onLeaveFamily = { showLeaveFamilyDialog = true },
                                onRequiresApprovalChange = { enabled ->
                                    db.collection("families").document(familyId!!).update(
                                        mapOf("requiresApproval" to enabled, "updatedAt" to FieldValue.serverTimestamp())
                                    ).addOnFailureListener { error = it.localizedMessage ?: "Could not update join settings." }
                                }
                            )
                        }
                        if (canReviewFamilyRequests) {
                            item {
                                FamilyJoinRequestsCard(
                                    requests = joinRequests,
                                    onRespond = { userId, approved -> respondToFamilyJoinRequest(userId, approved) }
                                )
                            }
                        }
                    }
                    "Moment", "Album", "Activity" -> {
                        item {
                            FamilyActivityContent(
                                tab = selectedTab, familyId = familyId.orEmpty(), currentUserId = currentUser.userId,
                                activities = familyActivity, members = members,
                                caption = activityCaption, onCaptionChange = { activityCaption = it },
                                mediaUrl = activityMediaUrl, onMediaUrlChange = { activityMediaUrl = it },
                                onPublish = {
                                    activityType = when (selectedTab) { "Moment" -> "MOMENT"; "Album" -> "ALBUM"; else -> "POST" }
                                    publishFamilyActivity()
                                }
                            )
                        }
                    }
                    "Rankings" -> {
                        item { FamilyRankingsContent(members = members) }
                    }
                }
            }
        }
    }
}


@Composable
private fun FamilyDailyContent(
    f: Map<String, Any>,
    familyId: String,
    currentUserId: String,
    members: List<Map<String, Any>>,
    isCurrentFamilyMember: Boolean,
    onOpenChat: () -> Unit,
    onOpenMembers: () -> Unit
) {
    val weeklyExp = (f["weeklyExp"] as? Number)?.toInt() ?: 0
    var rewardPopup by remember { mutableStateOf<Int?>(null) }
    var dailyCounts by remember { mutableStateOf<Map<String, Long>>(emptyMap()) }
    var taskBusy by remember { mutableStateOf("") }
    var taskMessage by remember { mutableStateOf("") }
    val dayKey = remember { java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).apply { timeZone = java.util.TimeZone.getTimeZone("Asia/Kolkata") }.format(java.util.Date()) }
    val dailyProgressRef = remember(familyId, currentUserId, dayKey) {
        FirebaseFirestore.getInstance().collection("families").document(familyId)
            .collection("dailyTaskProgress").document("${currentUserId}_${dayKey}")
    }
    DisposableEffect(dailyProgressRef) {
        val registration = dailyProgressRef.addSnapshotListener { snap, _ ->
            val raw = snap?.get("counts") as? Map<*, *> ?: emptyMap<Any, Any>()
            dailyCounts = raw.mapNotNull { (key, value) -> (key as? String)?.let { it to ((value as? Number)?.toLong() ?: 0L) } }.toMap()
        }
        onDispose { registration.remove() }
    }
    fun claimDailyTask(task: String) {
        if (taskBusy.isNotBlank()) return
        taskBusy = task
        FirebaseFunctions.getInstance("asia-south1").getHttpsCallable("claimFamilyDailyTask")
            .call(mapOf("familyId" to familyId, "task" to task))
            .addOnSuccessListener { taskBusy = ""; taskMessage = "Coins claimed successfully!" }
            .addOnFailureListener { error -> taskBusy = ""; taskMessage = error.localizedMessage ?: "Claim failed." }
    }
    val purple = Color(0xFF9B18E8)
    val deepPurple = Color(0xFF35105B)
    val border = Color(0xFFE8D5FA)
    val cardBrush = Brush.linearGradient(listOf(Color(0xFFFFFCFF), Color(0xFFF5EAFE), Color(0xFFFFF8FF)))
    val buttonBrush = Brush.linearGradient(listOf(Color(0xFFD32CFA), Color(0xFF9410DF)))
    data class FamilyTask(val icon: androidx.compose.ui.graphics.vector.ImageVector, val title: String, val reward: String, val action: String)
    val tasks = listOf(
        FamilyTask(Icons.Filled.CalendarMonth, "Family Check-in", "+500 Coins", "CHECK IN"),
        FamilyTask(Icons.Filled.ChatBubbleOutline, "Send a message in Family group chat", "+500 Coins", "OPEN CHAT"),
        FamilyTask(Icons.Filled.CardGiftcard, "Send gifts to a family member", "+500 Coins", "SEND GIFT"),
        FamilyTask(Icons.Filled.EventSeat, "Seat in a chat room for 5 mins", "+2,000 Coins", "GO TO ROOM"),
        FamilyTask(Icons.Filled.Favorite, "Interact with family members (Like/Reply)", "+500 Coins", "INTERACT")
    )

    fun playClaimSound() {
        val tone = ToneGenerator(AudioManager.STREAM_MUSIC, 100)
        tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 120)
        Handler(Looper.getMainLooper()).postDelayed({ tone.startTone(ToneGenerator.TONE_PROP_ACK, 170) }, 130)
        Handler(Looper.getMainLooper()).postDelayed({ tone.startTone(ToneGenerator.TONE_PROP_BEEP, 140) }, 310)
        Handler(Looper.getMainLooper()).postDelayed({ tone.startTone(ToneGenerator.TONE_PROP_ACK, 240) }, 460)
        Handler(Looper.getMainLooper()).postDelayed({ tone.release() }, 740)
    }

    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Surface(
            color = Color.Transparent,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth().border(1.5.dp, border, RoundedCornerShape(24.dp))
        ) {
            Column(
                Modifier.fillMaxWidth().background(cardBrush).padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Weekly EXP", color = deepPurple, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                    Text("Rankings ›", color = purple, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { rewardPopup = -1 })
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.width(70.dp)) {
                        Text("EXP", color = purple, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
                        Text(weeklyExp.toString(), color = deepPurple, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    }
                    Box(Modifier.width(1.dp).height(58.dp).background(Color(0xFFD6B8EF)))
                    val rewardItems = listOf(
                        Triple(30000, "Sunlit Dream", "gift_sunlit_dream"),
                        Triple(50000, "Sakura Moon", "gift_sakura_moon"),
                        Triple(80000, "Royal Vows", "gift_royal_vows"),
                        Triple(150000, "Eternal Trinity", "gift_eternal_trinity")
                    )
                    val rewardPulse = rememberInfiniteTransition(label = "weekly_reward_pulse")
                    val rewardScale = rewardPulse.animateFloat(
                        initialValue = 1f, targetValue = 1.07f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(1500, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse
                        ), label = "weekly_reward_scale"
                    )
                    rewardItems.forEachIndexed { index, reward ->
                        val (target, giftName, giftId) = reward
                        val gift = remember(giftId) { VibeCatalogDefaults.defaultGifts.firstOrNull { it.id == giftId } }
                        val reached = weeklyExp >= target
                        Column(
                            Modifier.weight(1f).clickable { rewardPopup = index }
                                .padding(vertical = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                Modifier.graphicsLayer {
                                    val pulse = if (reached) rewardScale.value else 1f
                                    scaleX = pulse; scaleY = pulse
                                    shadowElevation = if (reached) 12f else 0f
                                }
                            ) {
                                if (gift != null) GiftCatalogArtwork(gift = gift, modifier = Modifier.size(43.dp))
                                else Icon(Icons.Filled.CardGiftcard, contentDescription = giftName, tint = purple, modifier = Modifier.size(43.dp))
                            }
                            Text("%,d".format(target), color = deepPurple, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
                            Text(if (reached) "CLAIM" else giftName, color = if (reached) purple else deepPurple,
                                style = MaterialTheme.typography.labelSmall, fontWeight = if (reached) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 2, textAlign = TextAlign.Center, lineHeight = 12.sp)
                        }
                        if (index != rewardItems.lastIndex) Box(Modifier.width(1.dp).height(48.dp).background(Color(0xFFD6B8EF)))
                    }
                }
            }
        }

        if (isCurrentFamilyMember) {
            Surface(
                color = Color.Transparent,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth().border(1.5.dp, border, RoundedCornerShape(24.dp))
            ) {
                Column(
                    Modifier.fillMaxWidth().background(cardBrush).padding(horizontal = 12.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Daily Tasks", color = deepPurple, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                        Spacer(Modifier.width(8.dp))
                        Text("(${listOf("checkIn","message","gift","room","interact").count { (dailyCounts[it] ?: 0L) >= if (it == "room") 5L else 1L }}/5)", color = purple, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    }
                    if (taskMessage.isNotBlank()) Text(taskMessage, color = deepPurple, style = MaterialTheme.typography.labelSmall)
                    tasks.forEachIndexed { index, task ->
                        Surface(
                            color = Color.Transparent,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth().border(1.5.dp, border, RoundedCornerShape(20.dp))
                        ) {
                            Row(
                                Modifier.fillMaxWidth().background(cardBrush).padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(Modifier.width(76.dp), contentAlignment = Alignment.Center) {
                                    Icon(task.icon, contentDescription = task.title, tint = purple, modifier = Modifier.size(42.dp))
                                }
                                Box(Modifier.width(2.dp).height(48.dp).background(Color(0xFFD0A5F0)))
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(task.title, color = deepPurple, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge, lineHeight = 19.sp)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        VibeCoinIcon(Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(task.reward, color = deepPurple, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
                                    }
                                }
                                Spacer(Modifier.width(6.dp))
                                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                    val taskKey = listOf("checkIn","message","gift","room","interact")[index]
                                    val progress = dailyCounts[taskKey] ?: 0L
                                    val target = if (index == 3) 5L else 1L
                                    val complete = progress >= target
                                    Text(if (index == 3) "${(progress.coerceAtMost(5L))}/5 min" else "${if (complete) 1 else 0}/1", color = deepPurple, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                    Box(
                                        modifier = Modifier.background(buttonBrush, RoundedCornerShape(24.dp))
                                            .clickable(enabled = taskBusy.isBlank() && (complete || index == 0 || index == 1 || index == 2 || index == 4)) {
                                                when {
                                                    complete -> claimDailyTask(taskKey)
                                                    index == 0 -> {
                                                        taskBusy = taskKey
                                                        FirebaseFunctions.getInstance("asia-south1").getHttpsCallable("recordFamilyDailyCheckIn")
                                                            .call(mapOf("familyId" to familyId))
                                                            .addOnSuccessListener { taskBusy = ""; taskMessage = "Check-in completed. Claim your coins!" }
                                                            .addOnFailureListener { e -> taskBusy = ""; taskMessage = e.localizedMessage ?: "Check-in failed." }
                                                    }
                                                    index == 1 -> onOpenChat()
                                                    index == 2 || index == 4 -> onOpenMembers()
                                                    else -> taskMessage = "Room time tracking is not connected yet."
                                                }
                                            }.padding(horizontal = 14.dp, vertical = 9.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(if (taskBusy == taskKey) "PLEASE WAIT" else if (complete) "CLAIM" else task.action, color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }
    
            Surface(color = Color.Transparent, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth().border(1.5.dp, border, RoundedCornerShape(22.dp))) {
                Column(Modifier.fillMaxWidth().background(cardBrush).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("✦ Family Spotlight", color = deepPurple, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                        Text("Manage ›", color = purple, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { onOpenMembers() })
                    }
                    val spotlight = members.sortedBy { member -> when (member["role"] as? String) { "Owner", "Leader" -> 0; "Co-Leader" -> 1; "Admin" -> 2; else -> 3 } }.take(5)
                    if (spotlight.isEmpty()) Text("Your Family Spotlight will appear here.", color = Color.Gray)
                    else Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        spotlight.forEach { member ->
                            val role = member["role"] as? String ?: "Member"
                            val title = member["familyTitle"] as? String ?: when (role) { "Owner", "Leader" -> "Leader"; "Co-Leader" -> "Co-Leader"; "Admin" -> "Admin"; else -> "Member" }
                            Column(Modifier.width(78.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                FamilySpotlightAvatarFrame(member = member, size = 76.dp, role = role)
                                Text(member["username"] as? String ?: "Member", color = deepPurple, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Surface(color = when (role) { "Owner", "Leader" -> Color(0xFFFFE5A1); "Co-Leader" -> Color(0xFFEAD7FF); "Admin" -> Color(0xFFDCEAFF); else -> Color(0xFFF0E5F7) }, shape = RoundedCornerShape(50)) {
                                    Text(title, Modifier.padding(horizontal = 7.dp, vertical = 3.dp), color = deepPurple, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Surface(color = Color(0xFFF5EAFE), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth().border(1.dp, border, RoundedCornerShape(20.dp))) {
                Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Groups, contentDescription = null, tint = purple, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Family tasks locked", color = deepPurple, fontWeight = FontWeight.Bold)
                        Text("Join this Family to access and complete its tasks.", color = deepPurple, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }

    rewardPopup?.let { index ->
        val weeklyRewards = listOf(
            Triple(30000, "Sunlit Dream", "gift_sunlit_dream"),
            Triple(50000, "Sakura Moon", "gift_sakura_moon"),
            Triple(80000, "Royal Vows", "gift_royal_vows"),
            Triple(150000, "Eternal Trinity", "gift_eternal_trinity")
        )
        val selected = weeklyRewards.getOrNull(index)
        val selectedGift = selected?.let { reward -> VibeCatalogDefaults.defaultGifts.firstOrNull { it.id == reward.third } }
        var claiming by remember(index) { mutableStateOf(false) }
        var claimMessage by remember(index) { mutableStateOf("") }
        Dialog(onDismissRequest = { if (!claiming) rewardPopup = null }) {
            Surface(shape = RoundedCornerShape(24.dp), color = Color(0xFFFFFAFF)) {
                Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(selected?.second ?: "Weekly Reward", color = deepPurple, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    if (selectedGift != null) GiftCatalogArtwork(gift = selectedGift, modifier = Modifier.size(112.dp))
                    Text(selected?.let { "%,d EXP".format(it.first) } ?: "", color = purple, fontWeight = FontWeight.SemiBold)
                    if (claimMessage.isNotBlank()) Text(claimMessage, color = deepPurple, style = MaterialTheme.typography.bodySmall)
                    Button(enabled = !claiming && selected != null && selectedGift != null && weeklyExp >= (selected?.first ?: Int.MAX_VALUE), onClick = {
                        val reward = selected ?: return@Button
                        val gift = selectedGift ?: return@Button
                        if (familyId.isBlank() || currentUserId.isBlank()) { claimMessage = "Family or account unavailable."; return@Button }
                        claiming = true
                        val db = FirebaseFirestore.getInstance()
                        val claimRef = db.collection("families").document(familyId).collection("rewardClaims").document("${currentUserId}_${reward.first}")
                        val bagRef = db.collection("users").document(currentUserId).collection("familyGiftBag").document("${familyId}_${reward.third}")
                        db.runTransaction { tx ->
                            if (tx.get(claimRef).exists()) throw IllegalStateException("Already claimed")
                            tx.set(claimRef, mapOf("userId" to currentUserId, "familyId" to familyId, "targetExp" to reward.first, "giftId" to gift.id, "giftName" to gift.name, "coinValue" to gift.coinCost, "claimedAt" to FieldValue.serverTimestamp()))
                            tx.set(bagRef, mapOf("giftId" to gift.id, "giftName" to gift.name, "coinValue" to gift.coinCost, "quantity" to FieldValue.increment(1), "source" to "FAMILY_WEEKLY_EXP", "familyId" to familyId, "claimedAt" to FieldValue.serverTimestamp()), com.google.firebase.firestore.SetOptions.merge())
                            null
                        }.addOnSuccessListener { claiming = false; claimMessage = "Added to your Bag!"; playClaimSound() }
                         .addOnFailureListener { error -> claiming = false; claimMessage = error.localizedMessage ?: "Claim failed. Please try again." }
                    }) { Text(if (claiming) "CLAIMING…" else "CLAIM") }
                    TextButton(onClick = { rewardPopup = null }) { Text("CLOSE") }
                }
            }
        }
    }
}

@Composable
private fun FamilySpotlightAvatarFrame(
    member: Map<String, Any>,
    size: androidx.compose.ui.unit.Dp,
    role: String
) {
    val gold = Color(0xFFFFD36B)
    val deepGold = Color(0xFFB87919)
    val accent = when (role) {
        "Owner", "Leader" -> Color(0xFFFFC44D)
        "Co-Leader" -> Color(0xFFB978FF)
        "Admin" -> Color(0xFFFF78B8)
        else -> Color(0xFF65BFFF)
    }
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Box(
            Modifier.fillMaxSize(0.94f)
                .background(Brush.linearGradient(listOf(gold, accent, Color(0xFF7C35C7), gold)), CircleShape)
                .border(1.5.dp, Color(0xFFFFF0B5), CircleShape)
                .padding(5.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier.fillMaxSize()
                    .background(Brush.linearGradient(listOf(Color(0xFF35105B), accent, Color(0xFF6B238F))), CircleShape)
                    .padding(3.dp),
                contentAlignment = Alignment.Center
            ) {
                FamilyMemberAvatar(member = member, size = size * 0.69f)
            }
        }
        // Crown crest and jeweled side ornaments create a distinct role frame.
        Text("♛", modifier = Modifier.align(Alignment.TopCenter).offset(y = (-size * 0.18f)),
            color = gold, fontSize = (size.value * 0.38f).sp,
            style = MaterialTheme.typography.titleLarge.copy(
                shadow = androidx.compose.ui.graphics.Shadow(Color(0xFF6B238F), androidx.compose.ui.geometry.Offset(1.5f, 2f), 3f)
            ))
        Text("❧", modifier = Modifier.align(Alignment.CenterStart).offset(x = (-size * 0.08f)),
            color = gold, fontSize = (size.value * 0.28f).sp)
        Text("❧", modifier = Modifier.align(Alignment.CenterEnd).offset(x = (size * 0.08f)).graphicsLayer { scaleX = -1f },
            color = gold, fontSize = (size.value * 0.28f).sp)
        Box(Modifier.align(Alignment.BottomCenter).offset(y = (size * 0.015f)).size(size * 0.13f)
            .background(Brush.linearGradient(listOf(Color(0xFFFFF0A8), accent)), CircleShape)
            .border(1.dp, Color.White, CircleShape))
    }
}

@Composable
private fun FamilyMemberAvatar(member: Map<String, Any>, size: androidx.compose.ui.unit.Dp) {
    val userId = member["userId"] as? String ?: ""
    var profile by remember(userId) { mutableStateOf<UserProfile?>(null) }
    DisposableEffect(userId) {
        if (userId.isBlank()) { onDispose { } } else {
            val registration = FirebaseFirestore.getInstance().collection("users").document(userId)
                .addSnapshotListener { snapshot, _ -> profile = snapshot?.toObject(UserProfile::class.java) }
            onDispose { registration.remove() }
        }
    }
    val user = profile
    val frameColor = user?.let { person ->
        VibeShopCatalog.frames.firstOrNull { it.id == person.activeFrameId && person.isFrameActive(it.id) }?.colorArgb
    }
    VibeAvatar(
        avatarUrl = user?.avatarUrl?.takeIf { it.isNotBlank() } ?: (member["avatarUrl"] as? String).orEmpty(),
        username = user?.username?.takeIf { it.isNotBlank() } ?: (member["username"] as? String ?: "Member"),
        size = size,
        vipLevel = if (user?.isVipActive == true) user.vipLevel else 0L,
        frameColorArgb = frameColor,
        userId = userId
    )
}
@Composable
private fun FamilyRankingsContent(members: List<Map<String, Any>>) {
    var rankingTab by remember { mutableStateOf("Top Contributors") }
    val field = when (rankingTab) { "Top Charm" -> "weeklyGiftCoinsReceived"; "Top Gifters" -> "weeklyGiftCoinsSent"; else -> "weeklyExp" }
    val ranked = remember(members, field) { members.sortedByDescending { (it[field] as? Number)?.toLong() ?: 0L } }
    val topThree = ranked.take(3)
    val metric = when (rankingTab) { "Top Charm" -> "Charm"; "Top Gifters" -> "Coins"; else -> "EXP" }
    // Keep EXP yellow; Charm and Coins use separate non-green colors.
    val metricColor = when (rankingTab) {
        "Top Charm" -> Color(0xFF9B55C9)
        "Top Gifters" -> Color(0xFF3978D4)
        else -> Color(0xFFFFB83F)
    }
    Column(Modifier.fillMaxWidth().background(Color.White)) {
        Text("Rankings", Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 20.dp), textAlign = TextAlign.Center,
            color = Color(0xFF292A31), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
            listOf("Top Contributors", "Top Charm", "Top Gifters").forEach { tab ->
                Column(Modifier.weight(1f).clickable { rankingTab = tab }.padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(tab, color = if (rankingTab == tab) Color(0xFF36363D) else Color(0xFF969BA8), style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                    Spacer(Modifier.padding(top = 8.dp).width(30.dp).height(4.dp).background(if (rankingTab == tab) Color(0xFFFF4081) else Color.Transparent, RoundedCornerShape(8.dp)))
                }
            }
        }
        Text("Ranked by total " + metric + " contribution in the past 7 days", Modifier.fillMaxWidth().background(Color(0xFFF6F7F9)).padding(14.dp), color = Color(0xFFA7ACB8), style = MaterialTheme.typography.bodySmall)
        if (ranked.isEmpty()) Text("No member rankings yet.", color = Color.Gray, modifier = Modifier.padding(24.dp))
        else {
            Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 28.dp, bottom = 24.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Bottom) {
                listOf(1, 0, 2).filter { it < topThree.size }.forEach { rank ->
                    val member = topThree[rank]
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Box(contentAlignment = Alignment.BottomCenter) {
                            FamilyMemberAvatar(member, if (rank == 0) 112.dp else 96.dp)
                            Surface(color = when (rank) { 0 -> Color(0xFFFFB83F); 1 -> Color(0xFF9DAFC8); else -> Color(0xFFCD8756) }, shape = CircleShape, modifier = Modifier.offset(y = 13.dp).size(34.dp).border(2.dp, Color.White, CircleShape)) {
                                Box(contentAlignment = Alignment.Center) { Text((rank + 1).toString(), color = Color.White, fontWeight = FontWeight.Bold) }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(member["username"] as? String ?: "Member", color = Color(0xFF33333A), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
                        Surface(
                            color = if ((member["role"] as? String) in listOf("Owner", "Leader")) Color(0xFFFFE5A1) else Color(0xFFFFD9E4),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                if ((member["role"] as? String) == "Owner") "Leader" else (member["role"] as? String ?: "Member"),
                                color = if ((member["role"] as? String) in listOf("Owner", "Leader")) Color(0xFF35105B) else Color(0xFFFF4D83),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(metric + " " + ((member[field] as? Number)?.toLong() ?: 0L).toString(), color = metricColor, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
            ranked.drop(3).forEachIndexed { index, member ->
                val score = (member[field] as? Number)?.toLong() ?: 0L
                Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp).heightIn(min = 92.dp).padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    FamilyMemberAvatar(member, 66.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(member["username"] as? String ?: "Member", color = Color(0xFF33333A), fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium)
                        Surface(
                            color = if ((member["role"] as? String) in listOf("Owner", "Leader")) Color(0xFFFFE5A1) else Color(0xFFFFD9E4),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                if ((member["role"] as? String) == "Owner") "Leader" else (member["role"] as? String ?: "Member"),
                                color = if ((member["role"] as? String) in listOf("Owner", "Leader")) Color(0xFF35105B) else Color(0xFFFF4D83),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(metric + " " + score.toString(), color = metricColor, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                    }
                    Text("No." + (index + 4).toString(), color = Color(0xFF969BA8), style = MaterialTheme.typography.headlineSmall)
                }
                if (index != ranked.drop(3).lastIndex) Spacer(Modifier.fillMaxWidth().padding(horizontal = 18.dp).height(1.dp).background(Color(0xFFF0F0F2)))
            }
        }
    }
}

@Composable
private fun FamilyActivityContent(
    tab: String,
    familyId: String,
    currentUserId: String,
    activities: List<Map<String, Any>>,
    members: List<Map<String, Any>>,
    caption: String,
    onCaptionChange: (String) -> Unit,
    mediaUrl: String,
    onMediaUrlChange: (String) -> Unit,
    onPublish: () -> Unit
) {
    val kind = when (tab) { "Moment" -> "MOMENT"; "Album" -> "ALBUM"; else -> "POST" }
    val filtered = activities.filter { post -> post["type"] == kind || (tab == "Activity" && (post["type"] == "MOMENT" || post["type"] == "ALBUM" || post["type"] == "POST")) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(color = Color(0xFF111A2A), contentColor = Color(0xFFF7F3E8), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFF8D7440), RoundedCornerShape(20.dp))) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(when (tab) { "Moment" -> "Share a Family Moment"; "Album" -> "Family Album"; else -> "Family Activity" },
                    style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = caption, onValueChange = onCaptionChange, modifier = Modifier.fillMaxWidth(),
                    label = { Text("Write a caption") }, minLines = 2, maxLines = 4)
                OutlinedTextField(value = mediaUrl, onValueChange = onMediaUrlChange, modifier = Modifier.fillMaxWidth(),
                    label = { Text("Photo / media URL (HTTPS)") }, singleLine = true)
                Button(onClick = onPublish, modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = FamilyAccent)) { Text("Publish") }
                Text("Only HTTPS media links are accepted here. Direct photo uploads are not included yet.",
                    color = Color.Gray, style = MaterialTheme.typography.bodySmall)
            }
        }
        if (filtered.isEmpty()) {
            Surface(color = Color(0xFF111A2A), contentColor = Color(0xFFF7F3E8), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFF8D7440), RoundedCornerShape(20.dp))) {
                Text(if (tab == "Album") "Your Family Album is empty." else "No Family posts yet.",
                    Modifier.padding(22.dp), color = Color.Gray)
            }
        } else {
            filtered.forEach { post ->
                Surface(color = Color(0xFF111A2A), contentColor = Color(0xFFF7F3E8), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFF8D7440), RoundedCornerShape(20.dp))) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(post["authorName"] as? String ?: "Family member", fontWeight = FontWeight.SemiBold)
                        Text(post["caption"] as? String ?: "", color = Color(0xFFF1FFF9))
                        val url = post["mediaUrl"] as? String ?: ""
                        if (url.isNotBlank()) Text(url, color = Color(0xFF4776C7), style = MaterialTheme.typography.bodySmall)

                    }
                }
            }
        }
    }
}

@Composable
private fun FamilyChatContent(
    messages: List<Map<String, Any>>,
    currentUserId: String,
    message: String,
    onMessageChange: (String) -> Unit,
    onSend: () -> Unit
) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(color = Color(0xFF111A2A), contentColor = Color(0xFFF7F3E8), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFF8D7440), RoundedCornerShape(20.dp))) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Family Group Chat", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                if (messages.isEmpty()) {
                    Text("No messages yet. Say hello to your Family!", color = Color.Gray, modifier = Modifier.padding(vertical = 28.dp))
                } else {
                    messages.takeLast(150).forEach { item ->
                        val mine = item["senderId"] == currentUserId
                        Column(
                            Modifier.fillMaxWidth(),
                            horizontalAlignment = if (mine) Alignment.End else Alignment.Start
                        ) {
                            val messageTime = formatFamilyMessageTime(item["createdAt"])
                            if (messageTime.isNotBlank()) {
                                Text(messageTime, color = Color.Gray, style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.align(Alignment.CenterHorizontally))
                            }
                            Text(if (mine) "You" else (item["senderName"] as? String ?: "Member"),
                                color = Color.Gray, style = MaterialTheme.typography.labelSmall)
                            Surface(
                                color = if (mine) Color(0xFF182235) else Color(0xFF182235),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text(item["text"] as? String ?: "",
                                    Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                                    color = Color(0xFF38343D))
                            }
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = message, onValueChange = onMessageChange,
                modifier = Modifier.weight(1f), placeholder = { Text("Write a message...") }, maxLines = 4)
            Spacer(Modifier.width(8.dp))
            Button(onClick = onSend, enabled = message.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = FamilyAccent)) {
                Icon(Icons.Default.Send, contentDescription = "Send message")
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FamilyMembersContent(
    members: List<Map<String, Any>>,
    currentRole: String,
    onMemberLongPress: (Map<String, Any>) -> Unit
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(color = Color(0xFFFFFBFF), contentColor = Color(0xFF35105B), shape = RoundedCornerShape(20.dp), modifier = Modifier.border(1.dp, Color(0xFFE8D5FA), RoundedCornerShape(20.dp))) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("All Family Members", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                members.sortedBy { member -> when (member["role"] as? String) { "Owner", "Leader" -> 0; "Co-Leader" -> 1; "Admin" -> 2; else -> 3 } }.forEach { member ->
                    Row(Modifier.fillMaxWidth().combinedClickable(onClick = {}, onLongClick = { onMemberLongPress(member) }), verticalAlignment = Alignment.CenterVertically) {
                        FamilyMemberAvatar(member = member, size = 48.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(member["username"] as? String ?: "Member", fontWeight = FontWeight.SemiBold)
                            val role = member["role"] as? String ?: "Member"
                            val title = member["familyTitle"] as? String
                            Surface(color = when (role) { "Owner", "Leader" -> Color(0xFFFFE7A8); "Co-Leader" -> Color(0xFFEBD9FF); "Admin" -> Color(0xFFDCEBFF); else -> Color(0xFFF1EAF7) }, shape = RoundedCornerShape(50)) {
                                Text((if (role == "Owner") "Leader" else role) + (title?.let { " · $it" } ?: ""), Modifier.padding(horizontal = 9.dp, vertical = 3.dp), color = Color(0xFF4B286B), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FamilyInfoCard(
    f: Map<String, Any>,
    familyId: String?,
    members: List<Map<String, Any>>,
    taillight: String,
    onEditLocation: () -> Unit,
    onChangeCover: () -> Unit,
    uploadingCover: Boolean,
    coverUploadError: String?,
    onEditTaillight: () -> Unit,
    onEditDetails: () -> Unit,
    onOpenGroups: () -> Unit,
    onOpenAlbum: () -> Unit,
    requiresApproval: Boolean,
    onRequiresApprovalChange: (Boolean) -> Unit,
    onLeaveFamily: () -> Unit
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(color = Color(0xFF111A2A), contentColor = Color(0xFFF7F3E8), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFF8D7440), RoundedCornerShape(20.dp))) {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Family Cover", fontWeight = FontWeight.Bold, color = Color(0xFFE2B9F7))
                TextButton(onClick = onChangeCover, enabled = !uploadingCover) { Text(if (uploadingCover) "Uploading…" else "Change") }
                val cover = f["coverUrl"] as? String ?: ""
                if (cover.isNotBlank()) {
                    AsyncImage(model = cover, contentDescription = "Family DP", modifier = Modifier.size(76.dp).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop)
                } else {
                    Spacer(Modifier.size(76.dp))
                }
            }
            if (!coverUploadError.isNullOrBlank()) {
                Text(coverUploadError, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
            }
        }
        Surface(color = Color(0xFF111A2A), contentColor = Color(0xFFF7F3E8), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFF8D7440), RoundedCornerShape(20.dp))) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Members", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("${f["memberCount"] ?: members.size}/${familyCapacity(((f["familyLevel"] as? Number)?.toInt() ?: 1))}", color = Color.Gray)
                }
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    members.take(12).forEach { member ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(66.dp)) {
                            val avatar = member["avatarUrl"] as? String ?: ""
                            if (avatar.isNotBlank()) AsyncImage(model = avatar, contentDescription = null, modifier = Modifier.size(54.dp).background(Color(0xFFF1EAF2), RoundedCornerShape(50)), contentScale = ContentScale.Crop)
                            else Icon(Icons.Default.Groups, null, tint = FamilyAccent, modifier = Modifier.size(54.dp))
                            Text(member["username"] as? String ?: "Member", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Text("Invite members from the Family page.", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
            }
        }
        Surface(color = Color(0xFF111A2A), contentColor = Color(0xFFF7F3E8), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFF8D7440), RoundedCornerShape(20.dp))) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(22.dp)) {
                FamilyRow("Name", f["name"] as? String ?: "—")
                FamilyRow("ID", f["familyId"] as? String ?: familyId ?: "—")
                Column(
                    Modifier.fillMaxWidth().clickable(onClick = onEditTaillight),
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Family Taillight", color = Color(0xFFE2B9F7), fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Text("Edit", color = Color(0xFF9B7837), style = MaterialTheme.typography.labelLarge)
                    }
                    if (taillight.isNotBlank()) {
                        FamilyTaillight(
                            name = taillight,
                            modifier = Modifier.width(230.dp).height(76.dp),
                            textSize = 17.sp,
                            familyLevel = ((f["familyLevel"] as? Number)?.toInt() ?: 1).coerceIn(1, 30)
                        )
                    } else {
                        Text("Set your decorative Taillight", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Row(Modifier.fillMaxWidth().clickable(onClick = onEditLocation), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Family Location", color = Color(0xFFE2B9F7), fontWeight = FontWeight.SemiBold)
                    Text(f["location"] as? String ?: "Select location", color = Color(0xFFE2B9F7))
                }
                Row(Modifier.fillMaxWidth().clickable(onClick = onOpenGroups), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Family Groups", color = Color(0xFFE2B9F7), fontWeight = FontWeight.SemiBold)
                    Text("›", color = Color.LightGray)
                }
            }
        }
        Surface(color = Color(0xFF111A2A), contentColor = Color(0xFFF7F3E8), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFF8D7440), RoundedCornerShape(20.dp))) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Join approval", fontWeight = FontWeight.Bold)
                        Text(if (requiresApproval) "Owner approval required before joining" else "Anyone with the Family ID can join", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                    }
                    if (f["ownerId"] == FirebaseAuth.getInstance().currentUser?.uid) {
                        Switch(checked = requiresApproval, onCheckedChange = onRequiresApprovalChange)
                    }
                }
                Text("Family Tag", fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ((f["tags"] as? List<*>)?.filterIsInstance<String>() ?: emptyList()).filterNot { it.equals("Sing", ignoreCase = true) || it.equals("Singing", ignoreCase = true) }.take(5).forEach { tag ->
                        Surface(color = Color(0xFF182235), shape = RoundedCornerShape(20.dp)) {
                            Text(tag, Modifier.padding(horizontal = 9.dp, vertical = 5.dp), color = Color(0xFF9B7837), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Family Details", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    TextButton(onClick = onEditDetails) { Icon(Icons.Default.Edit, null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Edit") }
                }
                Text("Bulletin", fontWeight = FontWeight.SemiBold)
                Text(f["bulletin"] as? String ?: "No bulletin yet.", color = Color.Gray)
                if (f["ownerId"] != FirebaseAuth.getInstance().currentUser?.uid) {
                    Divider()
                    TextButton(onClick = onLeaveFamily, colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFD32F5F))) { Text("Leave Family", fontWeight = FontWeight.Bold) }
                }
                Text("Family Titles", fontWeight = FontWeight.Bold)
                Text("Member titles are not enabled yet.", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun FamilyJoinRequestsCard(
    requests: List<Map<String, Any>>,
    onRespond: (String, Boolean) -> Unit
) {
    Surface(
        color = Color(0xFFFFFBFF),
        contentColor = Color(0xFF35105B),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
            .border(1.dp, Color(0xFFE8D5FA), RoundedCornerShape(20.dp))
            .border(1.dp, Color(0xFFB88A3B), RoundedCornerShape(20.dp))
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Family Join Requests", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
            if (requests.isEmpty()) Text("No pending requests.", color = Color.Gray)
            requests.forEach { request ->
                val userId = request["requestId"] as? String ?: request["userId"] as? String ?: return@forEach
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(request["username"] as? String ?: "Yuna user", fontWeight = FontWeight.SemiBold)
                        Text("Pending approval", color = Color.Gray, style = MaterialTheme.typography.labelSmall)
                    }
                    TextButton(onClick = { onRespond(userId, false) }) { Text("Reject", color = Color(0xFFFF8A8A)) }
                    Button(onClick = { onRespond(userId, true) }, colors = ButtonDefaults.buttonColors(containerColor = FamilyAccent)) {
                        Text("Accept", color = Color(0xFF0B1220))
                    }
                }
            }
        }
    }
}

@Composable
private fun FamilyRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Color(0xFFE2B9F7), fontWeight = FontWeight.SemiBold)
        Text(value, color = Color(0xFFE2B9F7))
    }
}


@Composable
private @OptIn(ExperimentalMaterial3Api::class)
fun FamilyInboxChatScreenInternal(
    familyId: String,
    familyName: String,
    familyCoverUrl: String,
    currentUser: UserProfile,
    onBack: () -> Unit
) {
    val db = remember { FirebaseFirestore.getInstance() }
    val pushScope = rememberCoroutineScope()
    var messages by remember(familyId) { mutableStateOf<List<Map<String, Any>>>(emptyList()) }
    var members by remember(familyId) { mutableStateOf<List<Map<String, Any>>>(emptyList()) }
    var draft by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var sending by remember { mutableStateOf(false) }
    var showRecipientPicker by remember { mutableStateOf(false) }
    var showGiftPicker by remember { mutableStateOf(false) }
    var showEmojiPicker by remember { mutableStateOf(false) }
    var giftRecipient by remember { mutableStateOf<Map<String, Any>?>(null) }
    var sendingGift by remember { mutableStateOf(false) }
    var selectedFamilyGift by remember { mutableStateOf<GiftCatalogItem?>(null) }
    var selectedFamilyGiftCategory by remember { mutableStateOf("All") }
    var selectedFamilyGiftQuantity by remember { mutableStateOf(1L) }
    val gifts = remember { VibeCatalogDefaults.defaultGifts.filter { it.active && it.coinCost > 0L } }

    LaunchedEffect(members, currentUser.userId) {
        if (giftRecipient == null && members.size == 1 &&
            (members.firstOrNull()?.get("userId") as? String) == currentUser.userId) {
            giftRecipient = members.first()
        }
    }

    DisposableEffect(familyId) {
        val messageReg = db.collection("families").document(familyId).collection("messages")
            .orderBy("createdAt").limit(150)
            .addSnapshotListener { snap, error ->
                if (error != null) errorText = error.localizedMessage
                messages = snap?.documents?.mapNotNull { doc -> doc.data?.plus("messageId" to doc.id) } ?: emptyList()
            }
        val memberReg = db.collection("families").document(familyId).collection("members")
            .addSnapshotListener { snap, error ->
                if (error != null) errorText = error.localizedMessage
                members = snap?.documents?.mapNotNull { doc -> doc.data?.plus("userId" to doc.id) } ?: emptyList()
            }
        onDispose { messageReg.remove(); memberReg.remove() }
    }

    fun sendText() {
        val text = draft.trim()
        if (text.isBlank() || sending) return
        if (text.length > 1000) { errorText = "Message is too long."; return }
        sending = true
        val familyRef = db.collection("families").document(familyId)
        val memberRef = familyRef.collection("members").document(currentUser.userId)
        val membershipRef = db.collection("users").document(currentUser.userId).collection("family").document("current")
        val messageRef = familyRef.collection("messages").document()
        db.runTransaction { tx ->
            val familySnap = tx.get(familyRef)
            val memberSnap = tx.get(memberRef)
            val membershipSnap = tx.get(membershipRef)
            check(familySnap.exists() && memberSnap.exists() && membershipSnap.getString("familyId") == familyId) {
                "You are no longer a member of this Family."
            }
            tx.set(messageRef, mapOf(
                "senderId" to currentUser.userId,
                "senderName" to currentUser.username,
                "senderAvatarUrl" to currentUser.avatarUrl,
                "text" to text,
                "type" to "TEXT",
                "createdAt" to FieldValue.serverTimestamp()
            ))
        }.addOnSuccessListener {
            draft = ""
            sending = false
            pushScope.launch {
                ChatPushNotifier.notify("family", familyId, messageRef.id)
            }
        }.addOnFailureListener { sending = false; errorText = it.localizedMessage ?: "Message could not be sent." }
    }

    fun sendFamilyGift(gift: GiftCatalogItem, recipient: Map<String, Any>, quantity: Long) {
        if (sendingGift) return
        val recipientId = recipient["userId"] as? String ?: return
        val recipientName = recipient["username"] as? String ?: "Family member"
        val senderId = currentUser.userId
        val totalCost = gift.coinCost * quantity
        if (totalCost <= 0L) { errorText = "Invalid gift price."; return }
        sendingGift = true
        val familyRef = db.collection("families").document(familyId)
        val senderUserRef = db.collection("users").document(senderId)
        val recipientUserRef = db.collection("users").document(recipientId)
        val senderMemberRef = familyRef.collection("members").document(senderId)
        val recipientMemberRef = familyRef.collection("members").document(recipientId)
        val senderMembershipRef = senderUserRef.collection("family").document("current")
        val giftRef = db.collection("gift_transactions").document()
        val messageRef = familyRef.collection("messages").document()
        db.runTransaction { tx ->
            val familySnap = tx.get(familyRef)
            val senderUser = tx.get(senderUserRef)
            val recipientUser = if (recipientId == senderId) senderUser else tx.get(recipientUserRef)
            val senderMember = tx.get(senderMemberRef)
            val recipientMember = if (recipientId == senderId) senderMember else tx.get(recipientMemberRef)
            val senderMembership = tx.get(senderMembershipRef)
            check(familySnap.exists() && senderUser.exists() && recipientUser.exists()) { "Family member profile is unavailable." }
            check(senderMember.exists() && recipientMember.exists()) { "Both accounts must be Family members." }
            val familyMemberIds = familySnap.get("memberIds") as? List<*> ?: emptyList<Any>()
            check(senderMembership.getString("familyId") == familyId && recipientId in familyMemberIds) {
                "Gifts can only be sent between members of this Family."
            }
            val balance = senderUser.getLong("coinBalance") ?: 0L
            require(balance >= totalCost) { "Not enough coins. Need $totalCost coins." }
            val senderXp = senderUser.getLong("xp") ?: 0L
            val senderUpdates = mutableMapOf<String, Any>(
                "coinBalance" to (balance - totalCost),
                "totalGiftsSent" to ((senderUser.getLong("totalGiftsSent") ?: 0L) + quantity),
                "totalGiftCoinsSent" to ((senderUser.getLong("totalGiftCoinsSent") ?: 0L) + totalCost),
                "xp" to (senderXp + totalCost / 5L),
                "level" to com.example.data.model.LevelProgression.levelForXp(senderXp + totalCost / 5L),
                "lastGiftTransactionId" to giftRef.id,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (recipientId == senderId) {
                senderUpdates["totalGiftsReceived"] = (senderUser.getLong("totalGiftsReceived") ?: 0L) + quantity
                senderUpdates["totalGiftCoinsReceived"] = (senderUser.getLong("totalGiftCoinsReceived") ?: 0L) + totalCost
                tx.update(senderUserRef, senderUpdates)
            } else {
                tx.update(senderUserRef, senderUpdates)
                val recipientXp = recipientUser.getLong("xp") ?: 0L
                tx.update(recipientUserRef, mapOf(
                    "totalGiftsReceived" to ((recipientUser.getLong("totalGiftsReceived") ?: 0L) + quantity),
                    "totalGiftCoinsReceived" to ((recipientUser.getLong("totalGiftCoinsReceived") ?: 0L) + totalCost),
                    "xp" to (recipientXp + totalCost / 5L),
                    "level" to com.example.data.model.LevelProgression.levelForXp(recipientXp + totalCost / 5L),
                    "lastGiftTransactionId" to giftRef.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                ))
            }
            tx.update(familyRef, familyGiftExpFieldsScreen(familySnap, totalCost, giftRef.id))
            tx.set(giftRef, mapOf(
                "senderId" to senderId, "senderName" to currentUser.username,
                "recipientId" to recipientId, "recipientName" to recipientName,
                "roomId" to "", "giftId" to gift.id, "giftName" to gift.name,
                "coinCost" to totalCost, "quantity" to quantity,
                "participantIds" to listOf(senderId, recipientId),
                "familyId" to familyId, "source" to "FAMILY_CHAT",
                "createdAt" to FieldValue.serverTimestamp()
            ))
            tx.set(messageRef, mapOf(
                "senderId" to senderId, "senderName" to currentUser.username,
                "senderAvatarUrl" to currentUser.avatarUrl,
                "recipientId" to recipientId, "recipientName" to recipientName,
                "text" to "Sent ${gift.name} to ${recipientName}!",
                "type" to "GIFT", "giftId" to gift.id, "giftName" to gift.name,
                "giftCoins" to totalCost, "giftQuantity" to quantity,
                "giftTransactionId" to giftRef.id,
                "createdAt" to FieldValue.serverTimestamp()
            ))
        }.addOnSuccessListener {
            sendingGift = false
            showGiftPicker = false
            giftRecipient = null
            errorText = null
        }.addOnFailureListener {
            sendingGift = false
            errorText = it.localizedMessage ?: "Gift could not be sent."
        }
    }

    Scaffold(
        topBar = {
            Row(
                Modifier.fillMaxWidth().height(58.dp).background(Color(0xFF080D18)).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back", tint = Color.White) }
                Column(Modifier.weight(1f)) {
                    Text(familyName, color = Color.White, fontWeight = FontWeight.Bold)
                    Text("Family group chat", color = Color(0xFFE2B9F7), style = MaterialTheme.typography.labelSmall)
                }
                IconButton(onClick = { showGiftPicker = true; showRecipientPicker = false }) {
                    Icon(Icons.Default.CardGiftcard, "Send Family gift", tint = Color(0xFFE7C878))
                }
            }
        },
        containerColor = Color(0xFF080D18)
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).imePadding()) {
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(messages, key = { it["messageId"] as? String ?: it.hashCode().toString() }) { item ->
                    val mine = item["senderId"] == currentUser.userId
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = if (mine) Alignment.End else Alignment.Start) {
                        Text(if (mine) "You" else (item["senderName"] as? String ?: "Member"),
                            color = Color(0xFFE2B9F7), style = MaterialTheme.typography.labelSmall)
                        val messageTime = formatFamilyMessageTime(item["createdAt"])
                        if (messageTime.isNotBlank()) {
                            Text(messageTime, color = Color(0xFFAAA2B5),
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(top = 2.dp, bottom = 2.dp))
                        }
                        val isGift = item["type"] == "GIFT"
                        Surface(
                            color = if (isGift) Color(0xFF3C2B12) else if (mine) Color(0xFF182235) else Color(0xFF182235),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.widthIn(max = 300.dp)
                        ) {
                            Column(Modifier.padding(horizontal = 14.dp, vertical = 11.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (isGift) {
                                    Text("🎁 ${item["giftName"] as? String ?: "Gift"}", color = Color(0xFFE7C878), fontWeight = FontWeight.Bold)
                                    Text("${(item["giftCoins"] as? Number)?.toLong() ?: 0L} Coins", color = Color.White, style = MaterialTheme.typography.labelMedium)
                                    Text(item["text"] as? String ?: "Family gift sent", color = Color.White)
                                } else {
                                    Text(item["text"] as? String ?: "", color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
            errorText?.let { msg ->
                Text(msg, color = Color(0xFFFF8A8A), modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp))
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = draft, onValueChange = { draft = it.take(1000) },
                    modifier = Modifier.weight(1f), placeholder = { Text("Write a message…") }, maxLines = 4
                )
                IconButton(onClick = { showEmojiPicker = true }) {
                    Icon(Icons.Filled.Face, contentDescription = "Emoji", tint = Color.Black, modifier = Modifier.size(26.dp))
                }
                IconButton(onClick = { showGiftPicker = true; showRecipientPicker = false }) {
                    Icon(Icons.Default.CardGiftcard, "Send gift", tint = Color(0xFFE7C878))
                }
                IconButton(onClick = ::sendText, enabled = draft.isNotBlank() && !sending) {
                    Icon(Icons.Default.Send, "Send message", tint = FamilyAccent)
                }
            }
        }
    }

    if (showEmojiPicker) {
        val familyEmojiItems = listOf(
            "angry" to R.drawable.emoji_angry, "celebrate" to R.drawable.emoji_celebrate,
            "cry" to R.drawable.emoji_cry, "dizzy" to R.drawable.emoji_dizzy,
            "eat" to R.drawable.emoji_eat, "hug" to R.drawable.emoji_hug,
            "hype" to R.drawable.emoji_hype, "laugh" to R.drawable.emoji_laugh,
            "love" to R.drawable.emoji_love, "party" to R.drawable.emoji_party,
            "sing" to R.drawable.emoji_sing, "sleep" to R.drawable.emoji_sleep
        )
        ModalBottomSheet(
            onDismissRequest = { showEmojiPicker = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color(0xFFF7F6FA)
        ) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text("Emoji", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFF292530))
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier.height(280.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(familyEmojiItems) { item ->
                        Image(
                            painter = painterResource(item.second),
                            contentDescription = item.first,
                            modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)).clickable {
                                draft = (draft + " :" + item.first + ":").trimStart()
                                showEmojiPicker = false
                            },
                            contentScale = ContentScale.Fit
                        )
                    }
                }
            }
        }
    }

    if (showRecipientPicker) {
        AlertDialog(onDismissRequest = { showRecipientPicker = false },
            title = { Text("Choose a gifts recipient") },
            text = {
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    items(members, key = { it["userId"] as? String ?: it.hashCode().toString() }) { member ->
                        val memberId = member["userId"] as? String ?: ""
                        val avatar = member["avatarUrl"] as? String ?: member["photoUrl"] as? String ?: ""
                        val name = member["username"] as? String ?: "Member"
                        Row(Modifier.fillMaxWidth().clickable { giftRecipient = member; showRecipientPicker = false }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            VibeAvatar(avatarUrl = avatar, username = name, size = 42.dp)
                            Text(if (memberId == currentUser.userId) "$name (You · self gift)" else name, modifier = Modifier.weight(1f))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showRecipientPicker = false }) { Text("Close") } }
        )
    }

    if (showGiftPicker) {
        val categories = listOf("All", "Daily", "Love", "Premium", "VIP")
        val visibleGifts = if (selectedFamilyGiftCategory == "All") gifts else
            gifts.filter { it.category.equals(selectedFamilyGiftCategory, ignoreCase = true) }
        LaunchedEffect(visibleGifts) {
            if (selectedFamilyGift !in visibleGifts) selectedFamilyGift = visibleGifts.firstOrNull()
        }
        ModalBottomSheet(
            onDismissRequest = { if (!sendingGift) showGiftPicker = false },
            containerColor = Color(0xFF17131F),
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            dragHandle = {
                Box(Modifier.padding(top = 9.dp, bottom = 5.dp).size(width = 42.dp, height = 4.dp)
                    .background(Color(0xFF77717F), RoundedCornerShape(50)))
            }
        ) {
            Column(
                Modifier.fillMaxWidth().fillMaxHeight(0.50f)
                    .padding(start = 14.dp, end = 14.dp, top = 2.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Text("Send Family Gift", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth().height(42.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF24202D)).clickable { showRecipientPicker = true }.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Choose a gifts recipient >", color = Color.White, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    giftRecipient?.let { member ->
                        val avatar = member["avatarUrl"] as? String ?: member["photoUrl"] as? String ?: ""
                        val name = member["username"] as? String ?: "Member"
                        VibeAvatar(avatarUrl = avatar, username = name, size = 32.dp, modifier = Modifier.border(2.dp, FamilyAccent, CircleShape).padding(2.dp))
                    }
                }
                androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(18.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp)) {
                    items(categories) { category ->
                        Column(Modifier.clickable { selectedFamilyGiftCategory = category }.padding(vertical = 5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(category, color = if (selectedFamilyGiftCategory == category) FamilyAccent else Color(0xFFAAA2B5),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selectedFamilyGiftCategory == category) FontWeight.Bold else FontWeight.Normal)
                            if (selectedFamilyGiftCategory == category) Spacer(Modifier.padding(top = 3.dp).width(23.dp).height(2.dp).background(FamilyAccent, RoundedCornerShape(2.dp)))
                        }
                    }
                }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4), modifier = Modifier.fillMaxWidth().weight(1f),
                    contentPadding = PaddingValues(top = 2.dp, bottom = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    items(visibleGifts, key = { it.id }) { gift ->
                        val chosen = selectedFamilyGift?.id == gift.id
                        Column(
                            Modifier.fillMaxWidth()
                                .background(if (chosen) Color(0xFF393047).copy(alpha = 0.8f) else Color.Transparent, RoundedCornerShape(9.dp))
                                .border(if (chosen) 1.dp else 0.dp, if (chosen) FamilyAccent else Color.Transparent, RoundedCornerShape(9.dp))
                                .clickable { selectedFamilyGift = gift }.padding(vertical = 3.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            GiftCatalogArtwork(gift = gift, modifier = Modifier.size(54.dp))
                            Text(gift.name, color = Color(0xFFF4EDF8), style = MaterialTheme.typography.labelSmall,
                                maxLines = 1, textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                VibeCoinIcon(Modifier.size(13.dp))
                                Text("${gift.coinCost}", color = Color(0xFFE7C878), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
                errorText?.let { message ->
                    Text(message, color = Color(0xFFFF8A8A), style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp))
                }
                val chosenGift = selectedFamilyGift
                val totalCost = (chosenGift?.coinCost ?: 0L) * selectedFamilyGiftQuantity
                var comboMenuExpanded by remember { mutableStateOf(false) }
                Row(Modifier.fillMaxWidth().height(46.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Surface(shape = RoundedCornerShape(9.dp), color = Color(0xFF302A3A)) {
                        Row(Modifier.padding(horizontal = 7.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                            VibeCoinIcon(Modifier.size(18.dp)); Spacer(Modifier.width(4.dp))
                            Text("Balance: ${currentUser.coinBalance}", color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Surface(shape = RoundedCornerShape(9.dp), color = Color(0xFF302A3A),
                            modifier = Modifier.clickable { comboMenuExpanded = true }) {
                            Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("${selectedFamilyGiftQuantity}x", color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                Text("⌃", color = Color(0xFFAAA2B5), style = MaterialTheme.typography.titleMedium)
                            }
                        }
                        DropdownMenu(expanded = comboMenuExpanded, onDismissRequest = { comboMenuExpanded = false }, containerColor = Color(0xFF302A3A)) {
                            listOf(1L, 5L, 10L, 50L, 99L).forEach { qty ->
                                DropdownMenuItem(text = { Text("${qty}x", color = if (selectedFamilyGiftQuantity == qty) FamilyAccent else Color.White) },
                                    onClick = { selectedFamilyGiftQuantity = qty; comboMenuExpanded = false })
                            }
                        }
                    }
                    Button(
                        onClick = { if (chosenGift != null) giftRecipient?.let { sendFamilyGift(chosenGift, it, selectedFamilyGiftQuantity) } },
                        enabled = chosenGift != null && giftRecipient != null && totalCost <= currentUser.coinBalance && !sendingGift,
                        colors = ButtonDefaults.buttonColors(containerColor = FamilyAccent),
                        contentPadding = PaddingValues(horizontal = 13.dp, vertical = 0.dp),
                        modifier = Modifier.height(42.dp)
                    ) { Text(if (sendingGift) "SENDING" else "SEND", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge) }
                }
            }
        }
    }
}