package com.example.ui.screens

import com.example.ui.util.formatCoinBalance

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import android.net.Uri
import android.os.ParcelFileDescriptor
import java.io.InputStream
import android.content.Intent
import android.util.Base64
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Close
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import androidx.compose.ui.draw.shadow
import com.example.tagsspace.model.BondType
import com.example.tagsspace.model.BondTag
import com.example.tagsspace.ui.components.TagCard
import com.example.tagsspace.ui.components.TagsGrid
import com.example.tagsspace.model.BondUser
import com.example.tagsspace.ui.components.BondEmblemIcon
import com.example.service.YunaMessagingService
import com.example.data.model.FollowEdge
import com.example.ui.components.GiftCatalogArtwork
import com.example.ui.components.RoomAvatarImage
import com.example.data.model.GiftTransaction
import com.example.data.model.GiftCatalogItem
import com.example.data.model.VibeCatalogDefaults
import com.example.data.model.LevelProgression
import com.example.data.model.CharmProgression
import com.example.data.model.UserProfile
import com.example.data.model.VoiceRoom
import com.example.data.model.VibeShopCatalog
import com.example.ui.components.BackendIntegrationGuideSheet
import com.example.ui.components.BiologicalGenderBadge
import com.example.ui.components.LevelBadge
import com.example.ui.components.VibeCoinIcon
import com.example.ui.components.VibeAvatar
import com.example.ui.components.VipMiniBadge
import com.example.ui.components.premiumShimmer
import com.example.ui.components.FamilyTaillight
import com.example.ui.components.VipShiningNameText
import com.example.ui.theme.VibeCoral
import com.example.ui.theme.VibeCyan
import com.example.ui.theme.VibeGold
import com.example.ui.theme.VibePink
import com.example.ui.theme.VibeViolet
import com.example.util.countryFlagEmoji
import com.example.util.countryOptionForName
import com.example.data.firebase.AuthHelper
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@Composable
fun ProfileScreen(
    profile: UserProfile,
    darkTheme: Boolean,
    roomEffectsEnabled: Boolean = true,
    followingList: List<FollowEdge>,
    followersList: List<FollowEdge>,
    giftHistory: List<GiftTransaction>,
    allUsers: List<UserProfile> = emptyList(),
    onOpenTopGifters: () -> Unit = {},
    blockedUsers: List<UserProfile>,
    onToggleDarkTheme: (Boolean) -> Unit,
    onToggleRoomEffects: (Boolean) -> Unit = {},
    onEditProfile: (String, String, String, String, String, Long, Boolean, Boolean, Boolean, List<String>, String, (Result<Unit>) -> Unit) -> Unit,
    onUpgradeVip: (Int) -> Unit,
    onClaimDailyReward: () -> Unit,
    onInspectUserById: ((String) -> Unit)? = null,
    onCopyVibeId: ((String) -> Unit)? = null,
    onUnblockUser: (String) -> Unit,
    onOpenNotifications: () -> Unit,
    onSignOut: () -> Unit,
    onOpenShop: () -> Unit = {},
    onOpenRelationships: () -> Unit = {},
    onViewAllRelationshipTags: () -> Unit = {},
    onOpenCharmLevels: () -> Unit = {},
    isOfficialAdmin: Boolean = false,
    onOpenAdmin: () -> Unit = {}
) {
    val clipboardManager = LocalClipboardManager.current
    val profileContext = LocalContext.current
    val isOwnProfile = FirebaseAuth.getInstance().currentUser?.uid == profile.userId
    // Keep the Settings shortcut aligned with the server-side official admin allowlist.
    val canManageEvents = isOfficialAdmin || profile.vibeId.trim().uppercase().removePrefix("VP-") == "102033"
    val isMusicPurgeAdmin = isOwnProfile && profile.userId == "1fLIHgOyAJV6LNbHBXNeVg9JR6v1"
    var showEditSheet by remember { mutableStateOf(false) }
    var showProfileOptions by remember { mutableStateOf(false) }
    var showVipSheet by remember { mutableStateOf(false) }
    var showGiftHistory by remember { mutableStateOf(false) }
    var showFullGiftWall by remember { mutableStateOf(false) }
    var giftWallTab by remember { mutableStateOf(0) }
    var giftRecordPrivate by remember(profile.userId) { mutableStateOf(false) }
    DisposableEffect(profile.userId) {
        val registration = FirebaseFirestore.getInstance()
            .collection("users").document(profile.userId)
            .addSnapshotListener { snapshot, _ ->
                giftRecordPrivate = snapshot?.getBoolean("giftRecordPrivate") ?: false
            }
        onDispose { registration.remove() }
    }
    var showLevelInfo by remember { mutableStateOf(false) }
    var selectedGiftPrice by remember { mutableStateOf<GiftCatalogItem?>(null) }
    var showSocialSheet by remember { mutableStateOf(false) }
    var showBlockedList by remember { mutableStateOf(false) }
    var socialInitialTab by remember { mutableStateOf(0) }
    var showSetupGuide by remember { mutableStateOf(false) }
    var showContributeSong by remember { mutableStateOf(false) }
    var showNotificationSettings by remember { mutableStateOf(false) }
    val notificationPrefs = remember(profile.userId) { profileContext.getSharedPreferences("yuna_notification_settings_${profile.userId}", android.content.Context.MODE_PRIVATE) }
    var messageNotificationsEnabled by remember(profile.userId) { mutableStateOf(notificationPrefs.getBoolean("messages_enabled", true)) }
    var showOnlinePresence by remember(profile.userId, profile.showOnlineStatus) { mutableStateOf(profile.showOnlineStatus) }
    LaunchedEffect(showNotificationSettings, profile.userId) {
        if (showNotificationSettings) {
            messageNotificationsEnabled = notificationPrefs.getBoolean("messages_enabled", true)
        }
    }
    LaunchedEffect(profile.userId) {
        if (com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid == profile.userId) {
            YunaMessagingService.syncToken(profileContext, profile.userId)
        }
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        messageNotificationsEnabled = granted
        notificationPrefs.edit().putBoolean("messages_enabled", granted).apply()
        if (com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid == profile.userId) YunaMessagingService.syncToken(profileContext, profile.userId)
    }

    var uploadingMoment by remember(profile.userId) { mutableStateOf(false) }
    var coverLoadFailed by remember(profile.coverUrl) { mutableStateOf(false) }
    var familyTaillight by remember(profile.userId) { mutableStateOf("") }
    var familyTaillightLevel by remember(profile.userId) { mutableStateOf(1) }
    var sakuraActivatedAtMillis by remember(profile.userId) { mutableStateOf<Long?>(null) }

    // Listen to the recipient's stored Sakura Kiss activation on own and public profiles.
    DisposableEffect(profile.userId) {
        // Use the same named Firestore database as RoomRepository.sendVirtualGift().
        // Reading the default database here misses effects written to the configured app database.
        val firestore = FirebaseFirestore.getInstance(
            profileContext.applicationContext.getString(R.string.firestore_database_id)
        )
        val registration = firestore
            .collection("users").document(profile.userId)
            .collection("profile_effects").document("sakura_kiss")
            .addSnapshotListener { snapshot, _ ->
                val activatedAt = snapshot?.getTimestamp("activatedAt")
                sakuraActivatedAtMillis = if (
                    snapshot?.getString("giftId") == "gift_blue_sakura_kiss" && activatedAt != null
                ) activatedAt.toDate().time else null
            }
        onDispose { registration.remove() }
    }

    DisposableEffect(profile.userId) {
        val db = FirebaseFirestore.getInstance()
        var familyRegistration: com.google.firebase.firestore.ListenerRegistration? = null
        val membershipRef = db.collection("users").document(profile.userId)
            .collection("family").document("current")
        val registration = membershipRef.addSnapshotListener { membership, _ ->
            val familyId = membership?.getString("familyId").orEmpty()
            familyRegistration?.remove()
            familyRegistration = null
            if (familyId.isBlank()) {
                familyTaillight = ""
                familyTaillightLevel = 1
            } else {
                familyRegistration = db.collection("families").document(familyId)
                    .addSnapshotListener { family, _ ->
                        familyTaillight = family?.getString("familyTaillight")?.trim().orEmpty()
                        familyTaillightLevel = ((family?.getLong("familyLevel") ?: 1L).toInt()).coerceIn(1, 20)
                    }
            }
        }
        onDispose { registration.remove(); familyRegistration?.remove() }
    }
    var firestoreCoverBitmap by remember(profile.userId, profile.coverUrl) { mutableStateOf<Bitmap?>(null) }
    val isFirestoreCover = profile.coverUrl.startsWith("firestore-cover://")

    DisposableEffect(profile.userId, profile.coverUrl) {
        if (!isFirestoreCover) {
            firestoreCoverBitmap = null
            onDispose { }
        } else {
            val registration = FirebaseFirestore.getInstance()
                .collection("users")
                .document(profile.userId)
                .collection("cover")
                .document("image")
                .addSnapshotListener { snapshot, _ ->
                    val encoded = snapshot?.getString("data")
                    firestoreCoverBitmap = try {
                        encoded?.let { value ->
                            val bytes = android.util.Base64.decode(value, android.util.Base64.DEFAULT)
                            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        }
                    } catch (_: Exception) {
                        null
                    }
                }
            onDispose { registration.remove() }
        }
    }

    var ownProfileRooms by remember(profile.userId) { mutableStateOf<List<VoiceRoom>>(emptyList()) }
    DisposableEffect(profile.userId, isOwnProfile) {
        if (!isOwnProfile || profile.userId.isBlank()) onDispose { }
        else {
            val db = FirebaseFirestore.getInstance()
            val ownerRegistration = db.collection("rooms").whereEqualTo("ownerId", profile.userId)
                .addSnapshotListener { snapshot, error ->
                    if (error == null) ownProfileRooms = (ownProfileRooms.filter { it.hostId == profile.userId } + snapshot?.documents.orEmpty().mapNotNull { doc -> doc.toObject(VoiceRoom::class.java)?.copy(id = doc.id) }).distinctBy { it.id }
                }
            val hostRegistration = db.collection("rooms").whereEqualTo("hostId", profile.userId)
                .addSnapshotListener { snapshot, error ->
                    if (error == null) ownProfileRooms = (ownProfileRooms.filter { it.effectiveOwnerId == profile.userId } + snapshot?.documents.orEmpty().mapNotNull { doc -> doc.toObject(VoiceRoom::class.java)?.copy(id = doc.id) }).distinctBy { it.id }
                }
            onDispose { ownerRegistration.remove(); hostRegistration.remove() }
        }
    }

    val (xpInLevel, xpNeededForNextLevel) = LevelProgression.progressInLevel(profile.xp)
    val giftCoinsIn = giftHistory.filter { it.recipientId == profile.userId }.sumOf { it.coinCost }
    val giftCoinsOut = giftHistory.filter { it.senderId == profile.userId }.sumOf { it.coinCost }
    // Use the same currently-established Charm progression as the Charms screen.
    // The user-defined Charm count rule will be connected separately later.
    val profileCharmLevel = CharmProgression.levelFor(
        CharmProgression.fromReceivedGiftCoins(profile.totalGiftCoinsReceived)
    ).toInt().coerceIn(0, 21)
    var showLinkedRelationship by remember(profile.userId) { mutableStateOf(true) }
    var linkedPartnerId by remember(profile.userId) { mutableStateOf("") }
    var linkedPartnerName by remember(profile.userId) { mutableStateOf("") }
    var linkedPartnerAvatar by remember(profile.userId) { mutableStateOf("") }
    var linkedTagType by remember(profile.userId) { mutableStateOf("") }
    var allRelationshipTags by remember(profile.userId) { mutableStateOf<List<Map<String, String>>>(emptyList()) }
    var showAllRelationshipTags by remember(profile.userId) { mutableStateOf(false) }
    var selectedFeaturedPartnerId by remember(profile.userId) { mutableStateOf("") }
    var relationshipFeatureStatus by remember(profile.userId) { mutableStateOf("") }

    val currentFeaturedPartnerId by rememberUpdatedState(selectedFeaturedPartnerId)
    // The own profile must use the same D1-authoritative relationship feed as BFF Space.
    // The legacy Firestore public-tag listener below is retained only for other users' profiles.
    LaunchedEffect(profile.userId, isOwnProfile) {
        if (isOwnProfile) {
            runCatching {
                val data = com.example.tagsspace.data.BffSpaceRepository().load(profile.userId)
                val mapped = data.tags.map { tag ->
                    mapOf(
                        "partnerId" to tag.userId,
                        "partnerName" to tag.name,
                        "partnerAvatarUrl" to tag.avatarUrl,
                        "tagType" to when (tag.bondType) {
                            BondType.CP -> "COUPLE"
                            BondType.BRO -> "BRO"
                            BondType.BESTIE -> "BESTIE"
                            BondType.CONFIDENT, BondType.LUCKY -> "CONFIDANT"
                        },
                        "pairId" to tag.id,
                        "tagPairId" to tag.id,
                        "familiarityPoints" to tag.intimacyPoints.toString(),
                        "daysTogether" to tag.daysTogether.toString()
                    )
                }
                allRelationshipTags = mapped
                val featured = mapped.firstOrNull { it["partnerId"] == selectedFeaturedPartnerId }
                    ?: mapped.firstOrNull { it["tagType"] == "COUPLE" }
                    ?: mapped.firstOrNull()
                linkedPartnerId = featured?.get("partnerId").orEmpty()
                linkedPartnerName = featured?.get("partnerName").orEmpty()
                linkedPartnerAvatar = featured?.get("partnerAvatarUrl").orEmpty()
                linkedTagType = featured?.get("tagType").orEmpty()
            }
        }
    }

    DisposableEffect(profile.userId) {
        val relationshipDb = FirebaseFirestore.getInstance(
            profileContext.applicationContext.getString(R.string.firestore_database_id)
        )
        val selectionRegistration = relationshipDb
            .collection("relationship_profile_selection")
            .document(profile.userId)
            .addSnapshotListener { snapshot, _ ->
                selectedFeaturedPartnerId = snapshot?.getString("partnerId").orEmpty()
            }
        val firestore = relationshipDb
        var familiarityByPair = emptyMap<String, Long>()
        val tagsRegistration = firestore.collection("relationship_public_tags")
            .whereArrayContains("userIds", profile.userId)
            .addSnapshotListener { snapshot, _ ->
                val activeDocs = snapshot?.documents.orEmpty().filter { doc ->
                    val ids = (doc.get("userIds") as? List<*>)?.filterIsInstance<String>().orEmpty()
                    val status = doc.getString("status")?.uppercase()
                    profile.userId in ids && ids.size == 2 &&
                        (status == null || status in setOf("ACTIVE", "ACCEPTED")) &&
                        doc.getString("tagType")?.uppercase() in setOf("COUPLE", "BRO", "BESTIE", "CONFIDANT")
                }
                if (activeDocs.isEmpty()) {
                    allRelationshipTags = emptyList()
                    linkedPartnerId = ""
                    linkedPartnerName = ""
                    linkedPartnerAvatar = ""
                    linkedTagType = ""
                } else {
                    activeDocs.forEach { doc ->
                        val ids = (doc.get("userIds") as? List<*>)?.filterIsInstance<String>().orEmpty()
                        val partnerId = ids.firstOrNull { it != profile.userId } ?: return@forEach
                        firestore.collection("users").document(partnerId).get()
                            .addOnSuccessListener { partner ->
                                if (!partner.exists()) return@addOnSuccessListener
                                val tag = mapOf(
                                    "partnerId" to partnerId,
                                    "partnerName" to partner.getString("username").orEmpty(),
                                    "partnerAvatarUrl" to partner.getString("avatarUrl").orEmpty(),
                                    "tagType" to doc.getString("tagType").orEmpty().uppercase(),
                                    "pairId" to doc.getString("pairId").orEmpty(),
                                    "tagPairId" to doc.id,
                                    "familiarityPoints" to (familiarityByPair[doc.getString("pairId").orEmpty()] ?: 0L).toString()
                                )
                                val updated = (allRelationshipTags.filterNot { it["tagPairId"] == doc.id } + tag)
                                    .sortedWith(
                                        compareBy<Map<String, String>> { if (it["tagType"] == "COUPLE") 0 else 1 }
                                            .thenByDescending { it["familiarityPoints"]?.toLongOrNull() ?: 0L }
                                    )
                                allRelationshipTags = updated
                                val featured = updated.firstOrNull { it["partnerId"] == currentFeaturedPartnerId }
                                    ?: updated.firstOrNull { it["tagType"] == "COUPLE" }
                                    ?: updated.firstOrNull()
                                linkedPartnerId = featured?.get("partnerId").orEmpty()
                                linkedPartnerName = featured?.get("partnerName").orEmpty()
                                linkedPartnerAvatar = featured?.get("partnerAvatarUrl").orEmpty()
                                linkedTagType = featured?.get("tagType").orEmpty()
                            }
                            .addOnFailureListener {
                                // A failed partner profile read must not restore legacy public-tag cards.
                            }
                    }
                }
            }
        val familiarityRegistration = firestore.collection("relationship_pairs")
            .whereArrayContains("userIds", profile.userId)
            .addSnapshotListener { snapshot, _ ->
                familiarityByPair = snapshot?.documents.orEmpty().associate {
                    it.id to (it.getLong("familiarityPoints") ?: 0L).coerceAtLeast(0L)
                }
                allRelationshipTags = allRelationshipTags.map { tag ->
                    val points = familiarityByPair[tag["pairId"]] ?: tag["familiarityPoints"]?.toLongOrNull() ?: 0L
                    tag.toMutableMap().apply { this["familiarityPoints"] = points.toString() }
                }
            }
        onDispose {
            selectionRegistration.remove()
            tagsRegistration.remove()
            familiarityRegistration.remove()
        }
    }

    if (uploadingMoment) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                CircularProgressIndicator(color = VibeCyan)
                Text("Uploading Moment…", fontWeight = FontWeight.Bold)
                Text("Please wait while your photo is being shared.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    } else {
    Box(Modifier.fillMaxSize()) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {

        // Grow the header only for title rows that are actually equipped.
        // The charm banner sits in the identity row above titles and must remain visible
        // regardless of whether any title artwork is equipped.
        val equippedTitleCount = profile.equippedTitleIds.map { it.trim().lowercase() }.distinct().count { it in setOf("boss", "diamond_duchess", "elite_ruler", "pk_king", "pk_queen", "pure_love", "royal_phantom", "singer", "super_rich", "vibe_master", "vip_member") }.coerceAtMost(6)
        val equippedTitleRows = (equippedTitleCount + 2) / 3
        val profileHeaderHeight = 270.dp + (equippedTitleRows * 46).dp + if (equippedTitleRows == 0) 2.dp else 0.dp

        // Full, uncropped cover with a compact identity row beneath it.
        item(key = "profile_cover_header") {
            Box(
                modifier = Modifier.fillMaxWidth().height(profileHeaderHeight).padding(horizontal = 14.dp)
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(142.dp).graphicsLayer { scaleX = 1.085f }.background(MaterialTheme.colorScheme.background)
                ) {
                    if (profile.coverUrl.isNotBlank()) {
                        if (isFirestoreCover) {
                            if (firestoreCoverBitmap != null) {
                                Image(
                                    bitmap = firestoreCoverBitmap!!.asImageBitmap(),
                                    contentDescription = "Profile cover photo",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Box(
                                    modifier = Modifier.fillMaxSize().background(
                                        Brush.linearGradient(listOf(Color(0xFF24152F), Color(0xFF59416A), Color(0xFF24152F)))
                                    ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = VibeCyan, strokeWidth = 2.dp)
                                }
                            }
                        } else {
                            AsyncImage(
                                model = profile.coverUrl,
                                contentDescription = "Profile cover photo",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }
                    } else {
                        Box(Modifier.fillMaxSize().background(
                            Brush.linearGradient(listOf(Color(0xFFE9DDF3), Color(0xFFF8E7EF), Color(0xFFDDF5F1)))
                        ))
                    }
                }

                // Country label and level badge are stacked at the upper-right,
                // keeping the level directly below the flag and above the family title.
                countryOptionForName(profile.location)?.let { country ->
                    Row(
                        modifier = Modifier.align(Alignment.TopEnd).padding(top = 145.dp, end = 8.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(country.flag, fontSize = 20.sp)
                        Text(country.name, color = Color(0xFF9296A8), style = MaterialTheme.typography.bodyMedium)
                    }
                }
                VibeAvatar(
                    avatarUrl = profile.avatarUrl,
                    username = profile.username,
                    size = 82.dp,
                    vipLevel = 0L,
                    online = profile.online && profile.showOnlineStatus,
                    frameColorArgb = null,
                    newcomerFrame = profile.activeFrameId == "newcomer_frame" && profile.isFrameActive("newcomer_frame"),
                    frameArtworkId = profile.activeFrameId.takeIf {
                        it.matches(Regex("uploaded_frame_[0-9]{2}")) && profile.isFrameActive(it)
                    },
                    modifier = Modifier.align(Alignment.TopStart).padding(start = 15.dp, top = 96.dp)
                )

                Column(
                    modifier = Modifier.align(Alignment.TopStart).fillMaxWidth()
                        .padding(start = 8.dp, end = 8.dp, top = 204.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        VipShiningNameText(
                            text = profile.username,
                            vipLevel = if (profile.isVipActive) profile.vipLevel else 0L,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            maxLines = 1,
                            shimmerDurationMillis = 2300
                        )
                        if (profile.isVipActive) VipMiniBadge(profile.vipLevel, modifier = Modifier.premiumShimmer())
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "ID: " + profile.vibeId.removePrefix("VP-"),
                            modifier = Modifier.clickable {
                                clipboardManager.setText(AnnotatedString(profile.vibeId))
                                onCopyVibeId?.invoke(profile.vibeId)
                            },
                            color = Color(0xFF9296A8),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Normal,
                            fontSize = 11.sp,
                            maxLines = 1
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BiologicalGenderBadge(gender = profile.gender, showGender = true, compact = true, modifier = Modifier.size(20.dp))
                        LevelBadge(
                            level = LevelProgression.levelForXp(profile.xp),
                            modifier = Modifier.clickable { showLevelInfo = true }
                        )
                        if (profileCharmLevel > 0) {
                            CharmProfileBanner(
                                level = profileCharmLevel,
                                totalCharms = CharmProgression.fromReceivedGiftCoins(profile.totalGiftCoinsReceived)
                            )
                        }
                    }

                    // Only show the 11 uploaded original title artworks. Old/unknown
                    // title IDs are intentionally omitted instead of rendering text pills.
                    val titleArtworks = mapOf(
                        "boss" to (R.drawable.boss to "Boss"),
                        "diamond_duchess" to (R.drawable.diamond_duchess to "Diamond Duchess"),
                        "elite_ruler" to (R.drawable.elite_ruler to "Elite Ruler"),
                        "pk_king" to (R.drawable.pk_king to "PK King"),
                        "pk_queen" to (R.drawable.pk_queen to "PK Queen"),
                        "pure_love" to (R.drawable.pure_love to "Pure Love"),
                        "royal_phantom" to (R.drawable.royal_phantom to "Royal Phantom"),
                        "singer" to (R.drawable.singer to "Singer"),
                        "super_rich" to (R.drawable.super_rich to "Super Rich"),
                        "vibe_master" to (R.drawable.vibe_master to "Vibe Master"),
                        "vip_member" to (R.drawable.vip_member to "VIP Member")
                    )
                    val normalTitleLimit = 6
                    val equippedTitles = profile.equippedTitleIds
                        .map { it.trim().lowercase() }
                        .distinct()
                        .mapNotNull { titleId -> titleArtworks[titleId] }
                        .take(normalTitleLimit)
                        .toMutableList()
                    // Official Admin is no longer displayed as a profile title.
                    if (equippedTitles.isNotEmpty()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(top = 2.dp, start = 0.dp, end = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            equippedTitles.chunked(3).forEach { titleRow ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    titleRow.forEach { (artwork, titleName) ->
                                        Box(
                                            modifier = Modifier.weight(1f).height(38.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Image(
                                                painter = painterResource(artwork),
                                                contentDescription = titleName,
                                                modifier = Modifier.fillMaxWidth().height(38.dp),
                                                contentScale = ContentScale.FillBounds
                                            )
                                            // Tiny, low-opacity glints stay inside the title artwork.
                                            Text(
                                                "✦",
                                                modifier = Modifier.align(Alignment.TopEnd).padding(end = 7.dp, top = 3.dp),
                                                color = Color.White.copy(alpha = 0.48f),
                                                fontSize = 7.sp
                                            )
                                        }
                                    }
                                    repeat(3 - titleRow.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        }
                    }
                    // Keep the original compact spacing; no empty title row is reserved.
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                            if (linkedTagType.isNotBlank() && !linkedTagType.equals("COUPLE", ignoreCase = true)) {
                            val relationshipLabel = when (linkedTagType.uppercase()) {
                                "BRO" -> "Bro"
                                "BESTIE" -> "Bestie"
                                "CONFIDANT" -> "Confidant"
                                else -> linkedTagType.replaceFirstChar { it.uppercase() }
                            }
                            val relationshipColor = when (linkedTagType.uppercase()) {
                                "COUPLE" -> Color(0xFF2F9EDB)
                                "BRO" -> Color(0xFF8B70E8)
                                "BESTIE" -> Color(0xFFE66BA8)
                                "CONFIDANT" -> Color(0xFF28B99A)
                                else -> Color(0xFF8B70E8)
                            }
                            Surface(
                                modifier = Modifier
                                    .height(26.dp)
                                    .clickable { onOpenRelationships() },
                                shape = RoundedCornerShape(10.dp),
                                color = relationshipColor.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, relationshipColor.copy(alpha = 0.65f))
                            ) {
                                Text(
                                    relationshipLabel,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    color = relationshipColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                            }
                        }
                        if (familyTaillight.isNotBlank()) {
                            FamilyTaillight(
                                name = familyTaillight,
                                modifier = Modifier
                                    .offset(x = if (profileCharmLevel > 0 && linkedTagType.isNotBlank()) (-4).dp else 0.dp)
                                    .width(112.dp).height(36.dp),
                                textSize = 11.sp,
                                familyLevel = familyTaillightLevel
                            )
                        }

                    }
                }

                if (isOwnProfile) {
                    Box(Modifier.align(Alignment.TopEnd).padding(end = 8.dp, top = 6.dp)) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(Color(0xB3221238))
                                .then(Modifier)
                                .testTag("profile_options_chevron")
                                .clickable { showProfileOptions = !showProfileOptions },
                            contentAlignment = Alignment.Center
                        ) {
                            // Keep the hexagon control legible over both light and dark cover photos.
                            Canvas(modifier = Modifier.size(31.dp)) {
                                val inset = size.width * 0.08f
                                val path = Path().apply {
                                    moveTo(size.width * 0.5f, inset)
                                    lineTo(size.width - inset, size.height * 0.28f)
                                    lineTo(size.width - inset, size.height * 0.72f)
                                    lineTo(size.width * 0.5f, size.height - inset)
                                    lineTo(inset, size.height * 0.72f)
                                    lineTo(inset, size.height * 0.28f)
                                    close()
                                }
                                drawPath(path, Color.White, style = Stroke(width = 2.8.dp.toPx()))
                                drawCircle(
                                    color = Color.White,
                                    radius = size.minDimension * 0.105f,
                                    style = Stroke(width = 2.6.dp.toPx())
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "profile_tags_and_stats") {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                        // Keep profile tags directly below the ID/title area when no title is equipped.
                        if (profile.profileTags.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth()
                                    .padding(top = if (profile.equippedTitleIds.isEmpty()) 2.dp else 0.dp)
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                profile.profileTags.take(5).forEach { tag ->
                                    val titleStyle = when (tag.trim().lowercase()) {
                                        "vip member" -> Triple("♛", Color(0xFFE8E2D6), Color(0xFF66563B))
                                        "top gifters", "top gifter" -> Triple("✧", Color(0xFFE9E5F1), Color(0xFF55496D))
                                        "voice king" -> Triple("◖", Color(0xFFDDEAF0), Color(0xFF35586B))
                                        "explorer" -> Triple("✦", Color(0xFFE5EAF2), Color(0xFF465A78))
                                        "meowians" -> Triple("⌁", Color(0xFFEAE5F1), Color(0xFF5B4D73))
                                        else -> Triple("✧", Color(0xFFE7EAF0), Color(0xFF465366))
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(13.dp),
                                        color = if (darkTheme) Color(0xFF1B2948) else titleStyle.second,
                                        border = BorderStroke(1.dp, if (darkTheme) Color(0xFF34496F) else Color.White.copy(alpha = 0.96f)),
                                        shadowElevation = 1.dp
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier.size(20.dp).clip(CircleShape)
                                                    .background(if (darkTheme) Color(0xFF293B60) else Color.White.copy(alpha = 0.82f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(titleStyle.first, fontSize = 12.sp, color = titleStyle.third, fontWeight = FontWeight.Bold)
                                            }
                                            Text(
                                                tag,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (darkTheme) Color(0xFFE6EEFF) else titleStyle.third,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                            // 6dp gap between the profile tags and the charms/stats card.
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                        Surface(
                            modifier = Modifier.fillMaxWidth().testTag("profile_stats_panel"),
                            shape = RoundedCornerShape(18.dp),
                            color = if (darkTheme) Color(0xFF21152F) else Color(0xFFFFFCF7),
                            border = BorderStroke(1.5.dp, Brush.linearGradient(listOf(Color(0xFF35DCD2), Color(0xFF9B82E8), Color(0xFFEF91C4))))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ProfileStat(
                                    value = formatGiftCount(profile.totalGiftCoinsReceived.coerceAtLeast(0L)),
                                    label = "Total Gifts",
                                    modifier = Modifier.weight(1f)
                                        .clickable(enabled = isOwnProfile || !giftRecordPrivate) { showGiftHistory = true }
                                        .testTag("profile_total_gifts_stat")
                                )
                                Box(Modifier.width(1.dp).height(38.dp).background(if (darkTheme) Color(0xFFB45CFF) else Color(0xFFE8B4CE)))
                                ProfileStat(value = formatGiftCount(profile.followersCount.coerceAtLeast(0L)), label = "Followers", modifier = Modifier.weight(1f).clickable(enabled = isOwnProfile) { socialInitialTab = 0; showSocialSheet = true }.testTag("profile_followers_stat"))
                                Box(Modifier.width(1.dp).height(38.dp).background(if (darkTheme) Color(0xFFB45CFF) else Color(0xFFE8B4CE)))
                                ProfileStat(value = formatGiftCount(profile.followingCount.coerceAtLeast(0L)), label = "Following", modifier = Modifier.weight(1f).clickable(enabled = isOwnProfile) { socialInitialTab = 1; showSocialSheet = true }.testTag("profile_following_stat"))
                            }
                        }
    
            }
        }

        

        


        

        // Four independent relationship slots: Confidant, Bestie, Bro and Couple.
        item(key = "profile_relationship_section") {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 1.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenRelationships),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("BFF Space", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    Row(
                        modifier = Modifier.clickable(onClick = onViewAllRelationshipTags),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text("View all", color = Color(0xFF8170B9), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Icon(
                            Icons.Filled.ChevronRight,
                            contentDescription = "View all relationship tags",
                            tint = Color(0xFF8170B9),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                // Render the same full-size couple-style cards as BFF Space.
                // Show the three highest-EXP relationships in the profile preview,
                // regardless of relationship type. View All continues to open the full list.
                val relationshipTags = allRelationshipTags
                    .sortedByDescending { it["familiarityPoints"]?.toLongOrNull() ?: 0L }
                    .take(3)
                    .mapNotNull { activeTag ->
                        val type = when (activeTag["tagType"]?.uppercase()) {
                            "COUPLE" -> BondType.CP
                            "BRO" -> BondType.BRO
                            "BESTIE" -> BondType.BESTIE
                            "CONFIDANT", "LUCKY" -> BondType.CONFIDENT
                            else -> null
                        } ?: return@mapNotNull null
                        val points = activeTag["familiarityPoints"]?.toLongOrNull() ?: 0L
                        BondTag(
                            id = activeTag["tagPairId"].orEmpty(),
                            userId = activeTag["partnerId"].orEmpty(),
                            name = activeTag["partnerName"].orEmpty(),
                            avatarUrl = activeTag["partnerAvatarUrl"].orEmpty(),
                            bondType = type,
                            level = if (type == BondType.CP) com.example.tagsspace.theme.BondThemes.calculateCpLevelFromExp(points / 2L)
                                else com.example.tagsspace.theme.BondThemes.calculateLevelFromPoints(points),
                            intimacyPoints = points,
                            nextLevelPoints = points,
                            startedAt = "Recently",
                            daysTogether = activeTag["daysTogether"]?.toIntOrNull() ?: 0
                        )
                    }
                if (relationshipTags.isEmpty()) {
                    Text(
                        "No active tags yet. Open BFF Space to create a bond.",
                        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenRelationships).padding(vertical = 12.dp),
                        color = Color(0xFF81788A),
                        fontSize = 13.sp
                    )
                } else {
                    TagsGrid(
                        tags = relationshipTags,
                        onTagClick = { onOpenRelationships() }
                    )
                }
            }
        }

        // Signature uses the user-editable Bio field.
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 0.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("❝", color = if (darkTheme) Color(0xFFFF75C8) else Color(0xFFEF4B9A), fontSize = 30.sp, fontWeight = FontWeight.Black)
                    Text("Signature", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)

                }
                Text(profile.bio.ifBlank { if (isOwnProfile) "Write your bio in Edit Profile" else "No bio added yet" }, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(start = 12.dp, bottom = 8.dp))
            }
        }

        // Top Gifters: show only the top three sender avatars, matching the compact profile row.
        item {
            val topGifters = remember(giftHistory, allUsers, profile.userId) {
                val usersById = allUsers.associateBy { it.userId }
                giftHistory.asSequence()
                    .filter { it.recipientId == profile.userId && it.senderId.isNotBlank() && it.senderId != profile.userId }
                    .groupBy { it.senderId }
                    .mapNotNull { (senderId, transactions) ->
                        val sender = usersById[senderId] ?: return@mapNotNull null
                        sender to transactions.sumOf { it.coinCost.coerceAtLeast(0L) * it.quantity.coerceAtLeast(1L) }
                    }
                    .filter { it.second > 0L }
                    .sortedByDescending { it.second }
                    .take(3)
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Top Fans", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    topGifters.forEach { (gifter, _) ->
                        AsyncImage(
                            model = gifter.avatarUrl,
                            contentDescription = "Open Top Fans ranking",
                            modifier = Modifier.size(48.dp).clip(CircleShape).clickable(onClick = onOpenTopGifters),
                            contentScale = ContentScale.Crop
                        )
                    }
                    if (topGifters.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = "View Top Fans ranking",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp).clickable(onClick = onOpenTopGifters)
                        )
                    }
                }
            }
            if (topGifters.isEmpty()) {
                Text(
                    "Top fans will appear here",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(start = 20.dp, bottom = 8.dp)
                )
            }
        }

        // Gift Wall: rotate through received gifts with a gentle pulse and per-gift quantity.
        item {
            val receivedGiftWall = remember(giftHistory, profile.userId) {
                val roomGiftCatalog = VibeCatalogDefaults.defaultGifts
                    .filter { it.active }
                    .associateBy { it.id }
                giftHistory
                    .asSequence()
                    .filter { transaction ->
                        transaction.recipientId == profile.userId &&
                            transaction.giftId.isNotBlank() &&
                            transaction.giftId in roomGiftCatalog
                    }
                    .groupBy { it.giftId }
                    .mapNotNull { (giftId, transactions) ->
                        val catalogGift = roomGiftCatalog[giftId] ?: return@mapNotNull null
                        catalogGift to transactions.sumOf { it.quantity.coerceAtLeast(1L) }
                    }
                    .sortedByDescending { it.second }
            }
            val totalReceivedGiftCount = remember(giftHistory, profile.userId) {
                giftHistory.asSequence()
                    .filter { it.recipientId == profile.userId && it.giftId.isNotBlank() }
                    .sumOf { it.quantity.coerceAtLeast(1L) }
            }
            val giftCycle = rememberInfiniteTransition(label = "profile_gift_wall_cycle")
            val giftCyclePosition by giftCycle.animateFloat(
                initialValue = 0f,
                targetValue = receivedGiftWall.size.coerceAtLeast(1).toFloat(),
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = (receivedGiftWall.size.coerceAtLeast(1) * 2200).coerceAtLeast(2200),
                        easing = LinearEasing
                    ),
                    repeatMode = RepeatMode.Restart
                ),
                label = "profile_gift_wall_rotation"
            )
            val giftPulse by giftCycle.animateFloat(
                initialValue = 0.94f,
                targetValue = 1.04f,
                animationSpec = infiniteRepeatable(
                    animation = tween(850, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "profile_gift_wall_pulse"
            )
            val starTwinkle by giftCycle.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(700, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "profile_gift_wall_star_twinkle"
            )
            val starDrift by giftCycle.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(2600, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "profile_gift_wall_star_drift"
            )
            val featuredGiftEntry = receivedGiftWall.getOrNull(
                giftCyclePosition.toInt().coerceIn(0, receivedGiftWall.lastIndex.coerceAtLeast(0))
            )
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { showFullGiftWall = true },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Gift Wall", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                    Icon(Icons.Filled.ChevronRight, contentDescription = "View Gift Wall", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Surface(
                    modifier = Modifier.fillMaxWidth().height(82.dp).clickable { showFullGiftWall = true },
                    shape = RoundedCornerShape(18.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, Color(0xFFB77A82).copy(alpha = 0.65f))
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize().background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF351021), Color(0xFF64233F), Color(0xFF351021))
                            )
                        ).padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val gold = Color(0xFFFFD987)
                            val points = listOf(
                                Offset(size.width * .12f, size.height * .22f),
                                Offset(size.width * .22f, size.height * .76f),
                                Offset(size.width * .30f, size.height * .22f),
                                Offset(size.width * .38f, size.height * .78f),
                                Offset(size.width * .49f, size.height * .38f),
                                Offset(size.width * .57f, size.height * .18f),
                                Offset(size.width * .68f, size.height * .82f),
                                Offset(size.width * .78f, size.height * .30f),
                                Offset(size.width * .88f, size.height * .24f),
                                Offset(size.width * .94f, size.height * .72f)
                            )
                            points.forEachIndexed { index, point ->
                                val radius = if (index % 3 == 0) 3.5.dp.toPx() else 2.5.dp.toPx()
                                val phase = (starTwinkle + index * 0.17f) % 1f
                                val pulse = 0.5f + 0.5f * kotlin.math.sin(phase * 6.28318f)
                                val alpha = 0.35f + pulse * 0.65f
                                val driftX = kotlin.math.sin((starDrift * 6.28318f) + index * 1.7f) * 7.dp.toPx()
                                val driftY = kotlin.math.cos((starDrift * 6.28318f) + index * 1.3f) * 4.dp.toPx()
                                val animatedPoint = Offset(point.x + driftX, point.y + driftY)
                                val animatedRadius = radius * (0.75f + pulse * 0.65f)
                                drawCircle(gold.copy(alpha = alpha * 0.22f), animatedRadius * 2.2f, animatedPoint)
                                drawCircle(gold.copy(alpha = alpha), animatedRadius, animatedPoint)
                                drawLine(gold.copy(alpha = alpha * 0.9f), Offset(animatedPoint.x - animatedRadius * 2.8f, animatedPoint.y), Offset(animatedPoint.x + animatedRadius * 2.8f, animatedPoint.y), strokeWidth = 1.2.dp.toPx())
                                drawLine(gold.copy(alpha = alpha * 0.9f), Offset(animatedPoint.x, animatedPoint.y - animatedRadius * 2.8f), Offset(animatedPoint.x, animatedPoint.y + animatedRadius * 2.8f), strokeWidth = 1.2.dp.toPx())
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(width = 76.dp, height = 60.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(Color(0xFFFFF0F5).copy(alpha = .96f))
                                    .border(1.dp, Color(0xFFFFD88C), RoundedCornerShape(13.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (featuredGiftEntry != null) {
                                    key(featuredGiftEntry.first.id) {
                                        GiftCatalogArtwork(
                                            gift = featuredGiftEntry.first,
                                            modifier = Modifier.size(58.dp).graphicsLayer {
                                                scaleX = giftPulse
                                                scaleY = giftPulse
                                            }
                                        )
                                    }
                                } else {
                                    Icon(Icons.Filled.CardGiftcard, contentDescription = null, tint = Color(0xFF8B3156), modifier = Modifier.size(35.dp))
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Text(
                                    formatGiftCount(totalReceivedGiftCount),
                                    color = Color(0xFFFFE8B5),
                                    fontSize = 23.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Text("Gifts", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    if (featuredGiftEntry != null) {
                                        Text(
                                            "×${formatGiftCount(featuredGiftEntry.second)}",
                                            color = Color(0xFFFFE8B5),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "profile_owned_rooms") {
            if (isOwnProfile && ownProfileRooms.isNotEmpty()) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("My Rooms", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                        Text("${ownProfileRooms.size} rooms", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(ownProfileRooms, key = { it.id }) { room ->
                            Surface(Modifier.width(190.dp), shape = RoundedCornerShape(16.dp), color = Color(0xFFFFF9FC), border = BorderStroke(1.dp, Color(0xFFE8C7DE))) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (room.coverUrl.isNotBlank()) {
                                        AsyncImage(model = room.coverUrl, contentDescription = room.title, modifier = Modifier.fillMaxWidth().height(82.dp), contentScale = ContentScale.Crop)
                                    } else {
                                        Box(Modifier.fillMaxWidth().height(82.dp).background(Brush.horizontalGradient(listOf(Color(0xFFE5DDF5), Color(0xFFF6DCE8)))), contentAlignment = Alignment.Center) {
                                            val avatar = room.hostAvatarUrl.ifBlank { profile.avatarUrl }
                                            if (avatar.isNotBlank()) AsyncImage(model = avatar, contentDescription = "${room.title} room image", modifier = Modifier.size(54.dp).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop)
                                            else Text("🎙️", fontSize = 30.sp)
                                        }
                                    }
                                    Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                        val roomDp = room.roomAvatarUrl.ifBlank { room.hostAvatarUrl.ifBlank { profile.avatarUrl } }
                                        if (roomDp.isNotBlank()) {
                                            RoomAvatarImage(roomId = room.id, avatarUrl = roomDp, modifier = Modifier.size(46.dp).clip(CircleShape), contentScale = ContentScale.Crop)
                                        } else {
                                            Box(Modifier.size(46.dp).clip(CircleShape).background(Brush.horizontalGradient(listOf(Color(0xFFE5DDF5), Color(0xFFF6DCE8)))), contentAlignment = Alignment.Center) {
                                                Text("🎙️", fontSize = 22.sp)
                                            }
                                        }
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text(room.title.ifBlank { "Voice Room" }, color = Color(0xFF2D2438), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("${room.category} · ${room.listenerCount} listening", color = Color(0xFF6E657A), fontSize = 11.sp, maxLines = 1)
                                            Text(if (room.status == "LIVE") "● LIVE" else "Room", color = if (room.status == "LIVE") Color(0xFF10A875) else Color(0xFF6E657A), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Wallet and account actions are grouped in the top-right profile menu.

    }

    val sakuraTransition = rememberInfiniteTransition(label = "sakura_profile_effect")
    val sakuraDrift by sakuraTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(18000, easing = LinearEasing)),
        label = "sakura_petals_drift"
    )
    val sakuraActive = sakuraActivatedAtMillis?.let { activatedAt ->
        System.currentTimeMillis() < activatedAt + 24L * 60L * 60L * 1000L
    } == true
    if (sakuraActive) {
        // Keep the actual Blue Sakura Kiss animated gift artwork visible on one
        // fixed side of the profile, at the restrained scale shown in the reference.
        val giftFloat by sakuraTransition.animateFloat(
            initialValue = -3f,
            targetValue = 3f,
            animationSpec = infiniteRepeatable(
                animation = tween(2200, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "profile_sakura_gift_float"
        )
        // Use Coil's animated-image decoder so the character in the WebP can
        // perform its native eye-blink animation; do not draw a heart overlay.
        val giftImageLoader = remember(profileContext) {
            coil.ImageLoader.Builder(profileContext).components {
                add(coil.decode.ImageDecoderDecoder.Factory())
            }.build()
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 145.dp, end = 6.dp)
                .size(width = 230.dp, height = 430.dp)
                .graphicsLayer { translationY = giftFloat.dp.toPx() },
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = coil.request.ImageRequest.Builder(profileContext)
                    .data("https://raw.githubusercontent.com/sumanrajj213321/Luna/main/gift-assets/blue_sakura_kiss_v2_alpha.webp")
                    .crossfade(false)
                    .build(),
                imageLoader = giftImageLoader,
                contentDescription = "Blue Sakura Kiss profile gift effect",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit
            )
        // A light, spaced-out shower of the same icy-blue sakura petals used by
        // the Blue Sakura Kiss gift artwork. Keep the petals individually large
        // and readable; avoid the dense field of tiny pink dots.
        val petals = remember(profile.userId) {
            List(10) { index ->
                Triple(
                    ((index * 37) % 100) / 100f,
                    ((index * 43) % 100) / 100f,
                    11f + (index % 3) * 2.2f
                )
            }
        }
        Canvas(Modifier.fillMaxSize()) {
            val petalColors = listOf(
                Color(0xFF8EDBFF),
                Color(0xFFC8F0FF),
                Color(0xFFE7FAFF)
            )
            petals.forEachIndexed { index, petal ->
                val phase = (petal.second + sakuraDrift) % 1f
                val x = petal.first * size.width +
                    kotlin.math.sin((sakuraDrift * 6.283f) + index * 1.7f) * 18.dp.toPx()
                val y = phase * (size.height + 48.dp.toPx()) - 24.dp.toPx()
                val width = petal.third * 1.15f.dp.toPx()
                val height = petal.third * 1.9f.dp.toPx()
                val center = androidx.compose.ui.geometry.Offset(x, y)
                val petalPath = androidx.compose.ui.graphics.Path().apply {
                    moveTo(x, y - height * 0.58f)
                    cubicTo(
                        x + width * 0.78f, y - height * 0.28f,
                        x + width * 0.62f, y + height * 0.34f,
                        x, y + height * 0.52f
                    )
                    cubicTo(
                        x - width * 0.62f, y + height * 0.34f,
                        x - width * 0.78f, y - height * 0.28f,
                        x, y - height * 0.58f
                    )
                    close()
                }
                rotate(
                    degrees = (sakuraDrift * 360f + index * 41f) % 360f,
                    pivot = center
                ) {
                    drawPath(
                        path = petalPath,
                        brush = Brush.linearGradient(
                            colors = petalColors,
                            start = androidx.compose.ui.geometry.Offset(x - width, y - height),
                            end = androidx.compose.ui.geometry.Offset(x + width, y + height)
                        ),
                        alpha = 0.88f
                    )
                    drawPath(
                        path = petalPath,
                        color = Color(0xFF67C8F4).copy(alpha = 0.58f),
                        style = Stroke(width = 0.8.dp.toPx())
                    )
                }
            }
        }
    }
    }

        if (showProfileOptions && isOwnProfile) {
            Dialog(
                onDismissRequest = { showProfileOptions = false },
                properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(0.dp),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Column(Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().background(Color(0xFF24152F)).padding(horizontal = 18.dp, vertical = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            IconButton(onClick = { showProfileOptions = false }) {
                                Icon(Icons.Filled.Close, contentDescription = "Close settings", tint = Color.White)
                            }
                            Column(Modifier.weight(1f)) {
                                Text("Settings", color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                Text("Account, profile and preferences", color = Color(0xFFD7C7E8), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Column(
                            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    VibeCoinIcon(modifier = Modifier.size(30.dp))
                                    Column {
                                        Text("Coins Balance", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                        Text("${formatCoinBalance(profile.coinBalance)} coins", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                            ProfileSettingsRow(Icons.Filled.Edit, "Edit Profile", "Update photo, cover, signature and privacy", VibeViolet) {
                                showProfileOptions = false
                                showEditSheet = true
                            }
                            ProfileSettingsRow(Icons.Filled.AutoAwesome, "VibePlay Shop", "Frames, badges and profile items", VibeGold) {
                                showProfileOptions = false
                                onOpenShop()
                            }
                            ProfileSettingsRow(Icons.Filled.Block, "Block List", "View blocked users and unblock them", VibeViolet) {
                                showProfileOptions = false
                                showBlockedList = true
                            }
                            ProfileSettingsRow(Icons.Filled.GraphicEq, "Contribute a Song", "Upload a song to the public Music Library", VibePink) {
                                showProfileOptions = false
                                showContributeSong = true
                            }
                            ProfileSettingsRow(Icons.Filled.Notifications, "Notification", "Turn message notifications on or off", VibeCyan) {
                                showProfileOptions = false
                                showNotificationSettings = true
                            }
                            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 15.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(Icons.Filled.Visibility, contentDescription = null, tint = VibeCyan)
                                    Column(Modifier.weight(1f)) {
                                        Text("Show Online Presence", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                        Text("Let others see when you're online", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Switch(
                                        checked = showOnlinePresence,
                                        onCheckedChange = { enabled ->
                                            showOnlinePresence = enabled
                                            FirebaseFirestore.getInstance().collection("users").document(profile.userId)
                                                .update("showOnlineStatus", enabled)
                                        }
                                    )
                                }
                            }
                            Surface(shape = RoundedCornerShape(16.dp), color = if (darkTheme) Color(0xFF131F3D) else Color.White, modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.dp, if (darkTheme) Color(0xFF293B60) else Color.Transparent)) {
                                Row(
                                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 15.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(Icons.Filled.DarkMode, contentDescription = null, tint = if (darkTheme) Color(0xFFA9C8FF) else VibeViolet)
                                    Column(Modifier.weight(1f)) {
                                        Text("Midnight Navy Dark Theme", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                        Text("Apply dark colors across Yuna", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Switch(checked = darkTheme, onCheckedChange = onToggleDarkTheme)
                                }
                            }
                            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 15.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = VibePink)
                                    Column(Modifier.weight(1f)) {
                                        Text("Stage gifts and VIP animations", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                        Text("Show animated effects in voice rooms", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Switch(checked = roomEffectsEnabled, onCheckedChange = onToggleRoomEffects)
                                }
                            }
                            ProfileSettingsRow(Icons.AutoMirrored.Filled.Logout, "Secure Logout", "Sign out of this account", VibeCoral, destructive = true) {
                                showProfileOptions = false
                                onSignOut()
                            }
                            Spacer(Modifier.height(20.dp))
                        }
                    }
                }
            }
        }

    if (showNotificationSettings) {
        AlertDialog(
            onDismissRequest = { showNotificationSettings = false },
            title = { Text("Notification") },
            text = {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Message notifications")
                    Switch(
                        checked = messageNotificationsEnabled,
                        onCheckedChange = { enabled ->
                            if (!enabled) {
                                messageNotificationsEnabled = false
                                notificationPrefs.edit().putBoolean("messages_enabled", false).apply()
                                YunaMessagingService.syncToken(profileContext, profile.userId)
                            } else if (android.os.Build.VERSION.SDK_INT >= 33 &&
                                androidx.core.content.ContextCompat.checkSelfPermission(profileContext, android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
                            ) {
                                notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                messageNotificationsEnabled = true
                                notificationPrefs.edit().putBoolean("messages_enabled", true).apply()
                                YunaMessagingService.syncToken(profileContext, profile.userId)
                            }
                        }
                    )
                }
            },
            confirmButton = { TextButton(onClick = { showNotificationSettings = false }) { Text("Done") } }
        )
    }

    if (showLevelInfo) {
        val currentLevel = LevelProgression.levelForXp(profile.xp)
        val xpProgress = LevelProgression.progressInLevel(profile.xp)
        val xpForNext = xpProgress.second
        val remainingXp = (xpForNext - xpProgress.first).coerceAtLeast(0L)
        val giftCoinsNeeded = remainingXp * 5L
        AlertDialog(
            onDismissRequest = { showLevelInfo = false },
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("LEVEL PROGRESSION", color = Color(0xFF9B78FF), fontWeight = FontWeight.ExtraBold)
                    Text("Level $currentLevel", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Total XP: ${profile.xp}")
                    Text("This level: ${xpProgress.first} / $xpForNext XP")
                    LinearProgressIndicator(
                        progress = { (xpProgress.first.toFloat() / xpForNext.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(8.dp)),
                        color = Color(0xFF9B78FF),
                        trackColor = Color(0xFFE9E1FF)
                    )
                    Text("How XP is earned", fontWeight = FontWeight.Bold, color = Color(0xFF8C63E8))
                    Text("• Send a gift: every 5 gift coins spent = 1 XP")
                    Text("• Receive a gift: every 5 gift coins received = 1 XP")
                    Text("• Daily reward: +50 XP")
                    Text("Gift XP uses whole-number calculation per transaction (gift coin value ÷ 5).")
                    Text("Next level calculation", fontWeight = FontWeight.Bold, color = Color(0xFF8C63E8))
                    Text("You need $remainingXp more XP.")
                    Text("At 5 gift coins per XP, that is $giftCoinsNeeded gift coins sent or received.")
                    Text("Level $currentLevel → ${currentLevel + 1}: $xpForNext XP = ${xpForNext * 5L} gift coins.")
                }
            },
            confirmButton = {
                TextButton(onClick = { showLevelInfo = false }) { Text("Got it") }
            }
        )
    }

    if (showEditSheet) {
        EditProfileSheet(
            profile = profile,
            onDismiss = { showEditSheet = false },
            onSave = onEditProfile
        )
    }

    if (showVipSheet) {
        VipMembershipSheet(
            profile = profile,
            onDismiss = { showVipSheet = false },
            onUpgradeVip = onUpgradeVip
        )
    }

    if (showGiftHistory) {
        GiftHistorySheet(
            transactions = giftHistory,
            currentUserId = profile.userId,
            allUsers = allUsers,
            isOwnProfile = isOwnProfile,
            isPrivate = giftRecordPrivate,
            onPrivateChange = { makePrivate ->
                giftRecordPrivate = makePrivate
                FirebaseFirestore.getInstance().collection("users").document(profile.userId)
                    .update("giftRecordPrivate", makePrivate)
            },
            onDismiss = { showGiftHistory = false }
        )
    }

    if (showSocialSheet && isOwnProfile) {
        SocialGraphSheet(
            title = "Followers & Following",
            initialTab = socialInitialTab,
            following = followingList,
            followers = followersList,
            showBlockedTab = false,
            showFriendsTab = true,
            showOnlyBlockedTab = false,
            onInspectUserById = onInspectUserById,
            onFollowUser = { edge ->
                val db = FirebaseFirestore.getInstance()
                val uid = profile.userId
                if (uid.isNotBlank() && edge.peerId.isNotBlank() && uid != edge.peerId) {
                    val myUser = db.collection("users").document(uid)
                    val targetUser = db.collection("users").document(edge.peerId)
                    val myFollowing = myUser.collection("following").document(edge.peerId)
                    val theirFollower = targetUser.collection("followers").document(uid)
                    db.runTransaction { tx ->
                        val mine = tx.get(myFollowing)
                        val theirs = tx.get(theirFollower)
                        if (!mine.exists()) {
                            tx.set(myFollowing, mapOf(
                                "peerId" to edge.peerId,
                                "peerName" to edge.peerName,
                                "peerAvatarUrl" to edge.peerAvatarUrl,
                                "peerGender" to edge.peerGender,
                                "createdAt" to FieldValue.serverTimestamp()
                            ))
                            tx.update(myUser, "followingCount", FieldValue.increment(1L))
                        }
                        if (!theirs.exists()) {
                            tx.set(theirFollower, mapOf(
                                "peerId" to uid,
                                "peerName" to profile.username,
                                "peerAvatarUrl" to profile.avatarUrl,
                                "peerGender" to profile.gender,
                                "createdAt" to FieldValue.serverTimestamp()
                            ))
                            tx.update(targetUser, "followersCount", FieldValue.increment(1L))
                        }
                    }
                }
            },
            onDismiss = { showSocialSheet = false }
        )
    }

    if (showBlockedList && isOwnProfile) {
        AlertDialog(
            onDismissRequest = { showBlockedList = false },
            title = { Text("Blocked Users", fontWeight = FontWeight.Bold) },
            text = {
                if (blockedUsers.isEmpty()) {
                    Text("You haven't blocked anyone.")
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(blockedUsers, key = { it.userId }) { blockedUser ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                VibeAvatar(
                                    avatarUrl = blockedUser.avatarUrl,
                                    username = blockedUser.username,
                                    size = 42.dp
                                )
                                Text(
                                    blockedUser.username,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = FontWeight.SemiBold
                                )
                                TextButton(onClick = { onUnblockUser(blockedUser.userId) }) {
                                    Text("Unblock")
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBlockedList = false }) { Text("Close") }
            }
        )
    }

    if (showSetupGuide) {
        BackendIntegrationGuideSheet(onDismiss = { showSetupGuide = false })
    }

    if (showContributeSong && isOwnProfile) {
        ContributeSongSheet(onDismiss = { showContributeSong = false })
    }

    if (showFullGiftWall) {
        val wallGifts = remember(giftHistory, profile.userId) {
            val catalog = VibeCatalogDefaults.defaultGifts.filter { it.active }.associateBy { it.id }
            giftHistory.asSequence()
                .filter { it.recipientId == profile.userId && it.giftId in catalog.keys }
                .groupBy { it.giftId }
                .mapNotNull { (id, txs) -> catalog[id]?.let { it to txs.sumOf { tx -> tx.quantity.coerceAtLeast(1L) } } }
                .sortedByDescending { it.second }
        }
        Dialog(
            onDismissRequest = { showFullGiftWall = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            val starTransition = rememberInfiniteTransition(label = "gift_wall_stars")
            val starShift by starTransition.animateFloat(
                initialValue = 0f, targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(24000, easing = LinearEasing), RepeatMode.Restart),
                label = "gift_wall_star_drift"
            )
            Box(
                Modifier.fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color(0xFF100B29), Color(0xFF241344), Color(0xFF090817))))
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    repeat(90) { i ->
                        val x = ((i * 73f) % size.width)
                        val y = ((i * 137f + starShift * size.height) % size.height)
                        val r = if (i % 7 == 0) 1.8f else 0.8f
                        drawCircle(Color(0xFFFFE7B0).copy(alpha = if (i % 4 == 0) 0.72f else 0.34f), r, androidx.compose.ui.geometry.Offset(x, y))
                    }
                }
                Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 24.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("‹", color = Color.White, fontSize = 34.sp, modifier = Modifier.clickable { showFullGiftWall = false }.padding(horizontal = 10.dp))
                        Text("Gift Wall", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("✧", color = Color(0xFFFFD98A), fontSize = 25.sp)
                    }
                    Spacer(Modifier.height(18.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        listOf("Gift Wall", "Gift Badge", "Received").forEachIndexed { index, label ->
                            Column(Modifier.weight(1f).clickable { giftWallTab = index }, horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(label, color = if (giftWallTab == index) Color(0xFFFFD98A) else Color(0xFFB9B1D0), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(7.dp))
                                Box(Modifier.fillMaxWidth().height(if (giftWallTab == index) 2.dp else 1.dp).background(if (giftWallTab == index) Color(0xFFFFD98A) else Color(0xFF51466D)))
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    if (giftWallTab == 1) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No gift badges yet", color = Color(0xFFD8D0EA), fontSize = 14.sp)
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(4),
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 24.dp),
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            items(wallGifts.size) { index ->
                                val (gift, quantity) = wallGifts[index]
                                Column(
                                    Modifier.fillMaxWidth()
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(Brush.verticalGradient(listOf(Color(0xFF55365E), Color(0xFF241A3B))))
                                        .border(1.dp, Color(0xFFFFD98A).copy(alpha = 0.65f), RoundedCornerShape(9.dp))
                                        .clickable { selectedGiftPrice = gift; showFullGiftWall = false }
                                        .padding(6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(Modifier.fillMaxWidth().height(68.dp), contentAlignment = Alignment.Center) {
                                        GiftCatalogArtwork(gift = gift, modifier = Modifier.size(62.dp))
                                    }
                                    Text(gift.name, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("×$quantity", color = Color(0xFFFFD98A), fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedGiftPrice?.let { gift ->
        AlertDialog(
            onDismissRequest = { selectedGiftPrice = null },
            title = { Text(gift.name) },
            text = { Text("${gift.coinCost} coins") },
            confirmButton = {
                TextButton(onClick = { selectedGiftPrice = null }) { Text("OK") }
            }
        )
    }


}
}

}

private fun openMomentUriStream(
    context: android.content.Context,
    uri: Uri,
    mimeType: String = "*/*"
): InputStream? {
    val resolver = context.contentResolver

    // Prefer the Photo Picker-aware API where available, then fall back to
    // standard document-provider access methods.
    if (android.os.Build.VERSION.SDK_INT >= 36 && uri.scheme == "content") {
        runCatching {
            android.provider.MediaStore.openAssetFileDescriptor(resolver, uri, "r", null)
                ?.createInputStream()
        }.getOrNull()?.let { return it }
    }
    runCatching { resolver.openAssetFileDescriptor(uri, "r")?.createInputStream() }
        .getOrNull()?.let { return it }
    runCatching { resolver.openTypedAssetFileDescriptor(uri, mimeType, null)?.createInputStream() }
        .getOrNull()?.let { return it }
    runCatching { resolver.openInputStream(uri) }.getOrNull()?.let { return it }
    return runCatching {
        resolver.openFileDescriptor(uri, "r")?.let { ParcelFileDescriptor.AutoCloseInputStream(it) }
    }.getOrNull()
}

private fun decodeMomentPhotoBitmap(context: android.content.Context, uri: Uri): Bitmap {
    if (android.os.Build.VERSION.SDK_INT >= 28) {
        runCatching {
            val source = android.graphics.ImageDecoder.createSource(context.contentResolver, uri)
            android.graphics.ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.isMutableRequired = true
                val maxDimension = maxOf(info.size.width, info.size.height)
                if (maxDimension > 1600) {
                    val scale = 1600f / maxDimension
                    decoder.setTargetSize(
                        (info.size.width * scale).toInt().coerceAtLeast(1),
                        (info.size.height * scale).toInt().coerceAtLeast(1)
                    )
                }
            }
        }.getOrNull()?.let { return it }
    }

    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    openMomentUriStream(context, uri, "image/*")?.use { BitmapFactory.decodeStream(it, null, bounds) }
        ?: throw IllegalArgumentException("Could not read selected photo. Please choose the photo again.")
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
        throw IllegalArgumentException("Unsupported or unreadable photo format. Please choose a JPG or PNG photo.")
    }
    var sampleSize = 1
    while (bounds.outWidth / sampleSize > 1600 || bounds.outHeight / sampleSize > 1600) {
        sampleSize *= 2
    }
    val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    return openMomentUriStream(context, uri, "image/*")?.use {
        BitmapFactory.decodeStream(it, null, options)
    } ?: throw IllegalArgumentException("Could not decode selected photo. Please choose another photo.")
}

private fun ensureMomentPhotoUnderLimit(context: android.content.Context, uri: Uri) {
    val limitBytes = 100 * 1024
    var total = 0
    openMomentUriStream(context, uri, "image/*")?.use { input ->
        val buffer = ByteArray(8192)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            total += count
            if (total > limitBytes) {
                throw IllegalArgumentException("Photo size is over 100 KB. Please choose a photo of 100 KB or less.")
            }
        }
    } ?: throw IllegalArgumentException("Could not read selected photo. Please choose it again.")
    if (total == 0) throw IllegalArgumentException("Selected photo is empty.")
}

private fun compressMomentPhoto(context: android.content.Context, uri: Uri): ByteArray {
    var bitmap = decodeMomentPhotoBitmap(context, uri)
    try {
        while (true) {
            for (quality in listOf(90, 80, 70, 60, 50, 40, 30, 20, 15)) {
                val output = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality, output)
                val bytes = output.toByteArray()
                if (bytes.size in 1..(100 * 1024)) return bytes
            }
            val nextWidth = (bitmap.width * 0.75f).toInt().coerceAtLeast(1)
            val nextHeight = (bitmap.height * 0.75f).toInt().coerceAtLeast(1)
            if (nextWidth == bitmap.width || nextHeight == bitmap.height) {
                throw IllegalStateException("Photo size must be 100 KB or less.")
            }
            val smaller = Bitmap.createScaledBitmap(bitmap, nextWidth, nextHeight, true)
            if (smaller !== bitmap) bitmap.recycle()
            bitmap = smaller
        }
    } finally {
        if (!bitmap.isRecycled) bitmap.recycle()
    }


}

private fun formatGiftCount(value: Long): String {
    if (value < 1_000L) return value.toString()

    val displayValue = when {
        value >= 999_950_000L && value < 1_000_000_000L -> 1_000_000_000L
        value >= 999_950L && value < 1_000_000L -> 1_000_000L
        else -> value
    }
    val divisor: Double
    val suffix: String
    when {
        displayValue >= 1_000_000_000L -> {
            divisor = 1_000_000_000.0
            suffix = "B"
        }
        displayValue >= 1_000_000L -> {
            divisor = 1_000_000.0
            suffix = "M"
        }
        else -> {
            divisor = 1_000.0
            suffix = "K"
        }
    }
    val scaled = displayValue / divisor
    val digits = if (scaled >= 100.0 || scaled % 1.0 == 0.0) 0 else 1
    return "%.${digits}f%s".format(java.util.Locale.US, scaled, suffix)
}



@Composable
private fun ProfileSettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
    destructive: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, color = if (destructive) VibeCoral else Color(0xFF21172B), fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = Color(0xFF817889), style = MaterialTheme.typography.bodySmall)
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Color(0xFFAAA1B2))
        }
    }
}


@Composable
private fun RelationshipProfileTagCard(
    modifier: Modifier = Modifier,
    tagTitle: String? = null,
    tagLevel: String = "LV1",
    ownerName: String = "",
    ownerAvatarUrl: String = "",
    partnerName: String = "",
    partnerAvatarUrl: String = "",
    icon: ImageVector?,
    onClick: () -> Unit
) {
    val bondType = when (tagTitle?.uppercase()) {
        "COUPLE" -> BondType.CP
        "BESTIE" -> BondType.BESTIE
        "BRO" -> BondType.BRO
        "CONFIDANT" -> BondType.CONFIDENT
        else -> BondType.LUCKY
    }
    val level = tagLevel.removePrefix("LV").toIntOrNull() ?: 1
    val points = com.example.tagsspace.theme.BondThemes.calculateLevelFromPoints(0L).toLong()
    val profileTag = BondTag(
        id = "profile-${tagTitle.orEmpty()}-$partnerName",
        userId = "",
        name = partnerName.ifBlank { "User" },
        avatarUrl = partnerAvatarUrl,
        bondType = bondType,
        level = level,
        intimacyPoints = points,
        nextLevelPoints = 0L,
        startedAt = "",
        daysTogether = 0
    )
    // Reuse the exact BFF Space TagsGrid card component so both screens stay visually identical.
    TagCard(tag = profileTag, modifier = modifier, onClick = onClick)
}
@Composable
private fun ProfileQuickAction(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier.width(76.dp).clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick).padding(vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(32.dp))
        Text(label, color = Color(0xFF28232D), fontSize = 12.sp, maxLines = 1)
    }
}

@Composable
private fun ProfileStat(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(horizontal = 4.dp, vertical = 6.dp)
    ) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ProfileActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentTint: Color = VibeCyan,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accentTint)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}


@Composable
private fun MomentEngagement(ownerId: String, momentId: String) {
    val uid = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
    val db = FirebaseFirestore.getInstance()
    val momentRef = remember(ownerId, momentId) {
        db.collection("users").document(ownerId).collection("moments").document(momentId)
    }
    var liked by remember(uid, momentId) { mutableStateOf(false) }
    var likeCount by remember(momentId) { mutableStateOf(0) }
    var comments by remember(momentId) { mutableStateOf<List<DocumentSnapshot>>(emptyList()) }
    var commentText by remember(momentId) { mutableStateOf("") }
    var sending by remember(momentId) { mutableStateOf(false) }

    DisposableEffect(uid, ownerId, momentId) {
        val likesListener = momentRef.collection("likes")
            .addSnapshotListener { snapshot, _ ->
                likeCount = snapshot?.size() ?: 0
                liked = uid.isNotBlank() && snapshot?.documents?.any { it.id == uid } == true
            }
        val commentsListener = momentRef.collection("comments")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .limit(100)
            .addSnapshotListener { snapshot, _ ->
                comments = snapshot?.documents.orEmpty()
            }
        onDispose {
            likesListener.remove()
            commentsListener.remove()
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (liked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                contentDescription = if (liked) "Unlike moment" else "Like moment",
                tint = if (liked) VibePink else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(21.dp).clickable(enabled = uid.isNotBlank()) {
                    val likeRef = momentRef.collection("likes").document(uid)
                    if (liked) likeRef.delete()
                    else likeRef.set(mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp()))
                }
            )
            Text(" $likeCount", style = MaterialTheme.typography.labelMedium)
        }
        Text("💬 ${comments.size} comments", style = MaterialTheme.typography.labelMedium)
    }

    if (comments.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            comments.forEach { comment ->
                MomentCommentItem(
                    momentRef = momentRef,
                    comment = comment,
                    currentUserId = uid
                )
            }
        }
    }

    if (uid.isNotBlank()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            OutlinedTextField(
                value = commentText,
                onValueChange = { if (it.length <= 500) commentText = it },
                placeholder = { Text("Write a comment…") },
                modifier = Modifier.weight(1f),
                maxLines = 3,
                singleLine = false
            )
            Icon(
                Icons.Filled.Send,
                contentDescription = "Post comment",
                tint = VibeCyan,
                modifier = Modifier.size(25.dp).clickable(enabled = commentText.isNotBlank() && !sending) {
                    sending = true
                    val value = commentText.trim()
                    val data = mapOf(
                        "authorId" to uid,
                        "text" to value,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                    momentRef.collection("comments").add(data)
                        .addOnSuccessListener {
                            commentText = ""
                            sending = false
                        }
                        .addOnFailureListener { sending = false }
                }
            )
        }
    }
}

@Composable
private fun MomentCommentItem(
    momentRef: com.google.firebase.firestore.DocumentReference,
    comment: DocumentSnapshot,
    currentUserId: String
) {
    val commentId = comment.id
    val commentRef = remember(momentRef.path, commentId) {
        momentRef.collection("comments").document(commentId)
    }
    var liked by remember(commentId, currentUserId) { mutableStateOf(false) }
    var count by remember(commentId) { mutableStateOf(0) }
    DisposableEffect(commentId, currentUserId) {
        val listener = commentRef.collection("likes").addSnapshotListener { snapshot, _ ->
            count = snapshot?.size() ?: 0
            liked = currentUserId.isNotBlank() && snapshot?.documents?.any { it.id == currentUserId } == true
        }
        onDispose { listener.remove() }
    }
    Column(
        modifier = Modifier.fillMaxWidth().background(
            MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
            RoundedCornerShape(10.dp)
        ).padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(comment.getString("text").orEmpty(), style = MaterialTheme.typography.bodySmall)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (liked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                contentDescription = "Like comment",
                tint = if (liked) VibePink else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp).clickable(enabled = currentUserId.isNotBlank()) {
                    val likeRef = commentRef.collection("likes").document(currentUserId)
                    if (liked) likeRef.delete()
                    else likeRef.set(mapOf("userId" to currentUserId, "createdAt" to FieldValue.serverTimestamp()))
                }
            )
            Text(" $count", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private suspend fun <T> awaitMomentTask(task: Task<T>): T =
    suspendCancellableCoroutine { continuation ->
        task.addOnSuccessListener { result ->
            if (continuation.isActive) continuation.resume(result)
        }.addOnFailureListener { error ->
            if (continuation.isActive) continuation.resumeWithException(error)
        }.addOnCanceledListener {
            continuation.cancel()
        }
    }
// Profile singer badge sizing refined to match supplied reference.
// Keep profile content compact directly below the singer badge.

// Super Admin profile frame wiring is restricted to official Vibe ID 102033.

/** Shows exactly one active Charm banner. A level change disposes the previous
 * drawable composition immediately so an older level can never remain stacked. */
@Composable
private fun CharmProfileBanner(level: Int, totalCharms: Long) {
    val rank = level.coerceIn(1, 21)
    val countText = formatGiftCount(totalCharms.coerceAtLeast(0L))

    // Keep the original compact purple-banner silhouette, with a distinct
    // level-specific hue. The uploaded large charm artwork is intentionally
    // not rendered in this banner; the level is a small foreground circle.
    val bannerColors = when (rank) {
        1 -> listOf(Color(0xFF3B087C), Color(0xFF650CC0), Color(0xFF35106D))
        2 -> listOf(Color(0xFF064B43), Color(0xFF087F70), Color(0xFF033B36))
        3 -> listOf(Color(0xFF063B83), Color(0xFF0878C9), Color(0xFF052B69))
        4 -> listOf(Color(0xFF8A3B06), Color(0xFFCA6B0B), Color(0xFF713006))
        5 -> listOf(Color(0xFF7A1234), Color(0xFFC52B55), Color(0xFF5D0D2A))
        6 -> listOf(Color(0xFF07546B), Color(0xFF078CA6), Color(0xFF063B55))
        7 -> listOf(Color(0xFF40520A), Color(0xFF819D18), Color(0xFF304008))
        8 -> listOf(Color(0xFF4B246F), Color(0xFF8746B5), Color(0xFF35194F))
        9 -> listOf(Color(0xFF075B48), Color(0xFF0A9A73), Color(0xFF034333))
        10 -> listOf(Color(0xFF24527C), Color(0xFF4A91C7), Color(0xFF173B63))
        11 -> listOf(Color(0xFF751B20), Color(0xFFC53B3B), Color(0xFF541216))
        12 -> listOf(Color(0xFF4B286D), Color(0xFF9560B9), Color(0xFF321B50))
        13 -> listOf(Color(0xFF8A300D), Color(0xFFD65A16), Color(0xFF672007))
        14 -> listOf(Color(0xFF176078), Color(0xFF42A9C1), Color(0xFF10465D))
        15 -> listOf(Color(0xFF315B20), Color(0xFF6F9D37), Color(0xFF234217))
        16 -> listOf(Color(0xFF8A176A), Color(0xFFD13A9E), Color(0xFF64104C))
        17 -> listOf(Color(0xFF4C3C8C), Color(0xFF8170D0), Color(0xFF30245F))
        18 -> listOf(Color(0xFF075D91), Color(0xFF12A5D0), Color(0xFF06436D))
        19 -> listOf(Color(0xFF9A3D08), Color(0xFFE47712), Color(0xFF6D2706))
        20 -> listOf(Color(0xFF34415D), Color(0xFF697D9D), Color(0xFF202D48))
        else -> listOf(Color(0xFF17645E), Color(0xFF31A69A), Color(0xFF0D4745))
    }

    Box(
        modifier = Modifier
            .width(92.dp)
            .height(37.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(72.dp)
                .height(21.dp),
            shape = RoundedCornerShape(
                topStart = 15.dp,
                bottomStart = 15.dp,
                topEnd = 16.dp,
                bottomEnd = 16.dp
            ),
            color = Color.Transparent,
            border = BorderStroke(
                1.4.dp,
                Brush.horizontalGradient(
                    listOf(Color(0xFFFFE6A0), Color(0xFFD99A35), Color(0xFFFFD875))
                )
            )
        ) {
            Box(
                modifier = Modifier
                    .background(Brush.horizontalGradient(bannerColors))
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = countText,
                    color = Color(0xFFFFF2D2),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        // Screenshot-matched compact gold winged emerald crest with crown.
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(width = 37.dp, height = 37.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val gold = Color(0xFFFFC64B)
                val paleGold = Color(0xFFFFF0A6)
                val deepGold = Color(0xFF9A4C08)

                // Layered feather-like wings, flaring out from the shield.
                val leftWing = Path().apply {
                    moveTo(w * .39f, h * .37f)
                    cubicTo(w * .27f, h * .20f, w * .12f, h * .12f, w * .04f, h * .22f)
                    cubicTo(w * .08f, h * .39f, w * .19f, h * .55f, w * .37f, h * .65f)
                    close()
                }
                val rightWing = Path().apply {
                    moveTo(w * .61f, h * .37f)
                    cubicTo(w * .73f, h * .20f, w * .88f, h * .12f, w * .96f, h * .22f)
                    cubicTo(w * .92f, h * .39f, w * .81f, h * .55f, w * .63f, h * .65f)
                    close()
                }
                val wingBrush = Brush.linearGradient(listOf(paleGold, gold, deepGold))
                drawPath(leftWing, wingBrush)
                drawPath(rightWing, wingBrush)
                drawPath(leftWing, deepGold, style = Stroke(width = 1.dp.toPx()))
                drawPath(rightWing, deepGold, style = Stroke(width = 1.dp.toPx()))
                for (i in 0..3) {
                    val t = i * .065f
                    val y = h * (.25f + t)
                    drawLine(paleGold, Offset(w * .10f, y), Offset(w * (.34f - t), h * (.43f + t)), strokeWidth = 1.7.dp.toPx())
                    drawLine(paleGold, Offset(w * .90f, y), Offset(w * (.66f + t), h * (.43f + t)), strokeWidth = 1.7.dp.toPx())
                }

                // Deep emerald shield with double gold edging.
                val shield = Path().apply {
                    moveTo(w * .29f, h * .30f)
                    lineTo(w * .71f, h * .30f)
                    lineTo(w * .79f, h * .56f)
                    lineTo(w * .50f, h * .88f)
                    lineTo(w * .21f, h * .56f)
                    close()
                }
                drawPath(shield, Brush.verticalGradient(listOf(bannerColors[1], bannerColors[0], bannerColors[2])))
                drawPath(shield, deepGold, style = Stroke(width = 3.dp.toPx()))
                drawPath(shield, paleGold, style = Stroke(width = 1.2.dp.toPx()))

                // Ornate three-point crown above the shield.
                val crown = Path().apply {
                    moveTo(w * .30f, h * .28f)
                    lineTo(w * .25f, h * .12f)
                    lineTo(w * .40f, h * .20f)
                    lineTo(w * .50f, h * .04f)
                    lineTo(w * .60f, h * .20f)
                    lineTo(w * .75f, h * .12f)
                    lineTo(w * .70f, h * .28f)
                    close()
                }
                drawPath(crown, Brush.verticalGradient(listOf(paleGold, gold, deepGold)))
                drawPath(crown, deepGold, style = Stroke(width = 1.dp.toPx()))
                drawCircle(paleGold, radius = 2.dp.toPx(), center = Offset(w * .50f, h * .20f))
                drawCircle(paleGold, radius = 1.6.dp.toPx(), center = Offset(w * .50f, h * .92f))
            }
            Text(
                text = rank.toString(),
                color = Color(0xFFFFF2B8),
                fontSize = if (rank >= 10) 10.sp else 12.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1
            )
        }
    }
}
