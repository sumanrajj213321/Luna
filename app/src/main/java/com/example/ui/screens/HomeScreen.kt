package com.example.ui.screens

import com.example.ui.util.formatCoinBalance

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asImageBitmap
import coil.compose.AsyncImage
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import kotlinx.coroutines.delay
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.RoomCategory
import com.example.data.model.UserProfile
import com.example.data.model.VibeShopCatalog
import com.example.data.model.VoiceRoom
import com.example.ui.components.VibeCoinIcon
import com.example.ui.components.VibeAvatar
import com.example.ui.components.VoiceRoomCard
import com.example.ui.state.UiState
import com.example.ui.theme.VibeCyan
import com.example.ui.theme.VibeEmerald
import com.example.ui.theme.VibeGold
import com.example.ui.theme.VibePink
import com.example.ui.theme.VibeViolet

@Composable
fun HomeScreen(
    currentUser: UserProfile,
    roomsState: UiState<List<VoiceRoom>>,
    activeUsers: List<UserProfile>,
    topGifterUsers: List<UserProfile>,
    recentRoomIds: List<String>,
    unreadNotificationCount: Int,
    blockedUserIds: List<String>,
    followingIds: Set<String> = emptySet(),
    onOpenRoom: (VoiceRoom) -> Unit,
    onCreateRoomClick: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenGiftRanking: () -> Unit,
    onClaimDailyReward: () -> Unit,
    onOpenUserProfile: (UserProfile) -> Unit,
    onVerifyPasscode: (VoiceRoom, String) -> Boolean,
    onOpenGame: () -> Unit,
    onOpenShop: () -> Unit,
    isOfficialAdmin: Boolean = false,
    onOpenAdmin: () -> Unit = {},
    onOpenEvent: (String) -> Unit = {},
    onOpenFamily: () -> Unit = {},
    onOpenRelationships: () -> Unit = {},
    onOpenTasks: () -> Unit = {},
    onOpenVip: () -> Unit = {},
    onOpenFriends: () -> Unit = {},
    onOpenInvite: () -> Unit = {},
    onOpenBackpack: () -> Unit = {}
) {
    val uriHandler = LocalUriHandler.current
    var activeHomeBanner by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(3000)
            activeHomeBanner = (activeHomeBanner + 1) % 2
        }
    }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(RoomCategory.ALL) }
    var topFamilyCoverUrls by remember { mutableStateOf<List<String?>>(emptyList()) }
    DisposableEffect(Unit) {
        val listener = FirebaseFirestore.getInstance().collection("families")
            .orderBy("familyExpTotal", Query.Direction.DESCENDING).limit(3)
            .addSnapshotListener { snapshot, _ ->
                topFamilyCoverUrls = snapshot?.documents.orEmpty().take(3).map { doc ->
                    (doc.getString("coverUrl") ?: doc.getString("familyDpUrl") ?: doc.getString("familyImageUrl"))
                        ?.takeIf { it.isNotBlank() }
                }
            }
        onDispose { listener.remove() }
    }
    var passwordPromptRoom by remember { mutableStateOf<VoiceRoom?>(null) }
    var enteredPin by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }

    val onlineUsers = remember(activeUsers, currentUser.userId, blockedUserIds, followingIds) {
        activeUsers.filter {
            it.userId != currentUser.userId &&
                it.userId !in blockedUserIds &&
                it.online &&
                it.showOnlineStatus
        }.sortedByDescending { it.userId in followingIds }.take(15)
    }

    // The same home search supports room IDs and public Vibe IDs (VP-xxxxxx),
    // including users who are not currently online.
    val matchingUsers = remember(activeUsers, searchQuery, currentUser.userId, blockedUserIds) {
        val query = searchQuery.trim()
        if (query.isBlank()) emptyList() else {
            val normalizedId = query.removePrefix("ID-").removePrefix("id-")
            activeUsers.filter { user ->
                user.userId != currentUser.userId &&
                    user.userId !in blockedUserIds &&
                    (user.userId.equals(query, ignoreCase = true) ||
                     user.vibeId.equals(normalizedId, ignoreCase = true) ||
                     user.vibeId.substringAfterLast("-").equals(normalizedId, ignoreCase = true))
            }.take(8)
        }
    }

    val handleRoomTap: (VoiceRoom) -> Unit = { room ->
        if (room.hasPassword && !room.isOwner(currentUser.userId)) {
            enteredPin = ""
            pinError = null
            passwordPromptRoom = room
        } else {
            onOpenRoom(room)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Yuna",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Hey ${currentUser.username}, jump into a live stage",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFFFFF9F0),
                        border = BorderStroke(1.5.dp, Color(0xFFFFD59A)),
                        modifier = Modifier.testTag("home_coin_balance")
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 9.dp, end = 5.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            // Keep the original Yuna coin artwork; only update the balance-pill styling.
                            VibeCoinIcon(modifier = Modifier.size(27.dp))
                            Text(
                                text = formatCoinBalance(currentUser.coinBalance),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF30263F),
                                maxLines = 1
                            )
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .background(Color(0xFFFF9818), CircleShape)
                                    .clickable { onOpenShop() }
                                    .testTag("home_coin_recharge_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = "Recharge coins",
                                    tint = Color.White,
                                    modifier = Modifier.size(23.dp)
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier.testTag("home_notifications_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadNotificationCount > 0) {
                                    Badge { Text("$unreadNotificationCount") }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Notifications,
                                contentDescription = "Notifications"
                            )
                        }
                    }
                }
            }
        }

        // Auto-rotating campaign slider: both banners share one fixed aspect ratio.
        item(key = "home_campaign_banner_slider") {
            val applicationFormUrl = "https://docs.google.com/forms/d/e/1FAIpQLSf3VwNwf67OgS3CHkSVEX2SwgADooQcg7DFE-3Nbyy1fTVI1Q/viewform"
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .aspectRatio(1080f / 292f)
                    .clickable {
                        if (activeHomeBanner == 0) {
                            runCatching { uriHandler.openUri(applicationFormUrl) }
                        } else {
                            onOpenShop()
                        }
                    }
                    .testTag(if (activeHomeBanner == 0) "home_verified_singer_banner" else "home_vip_banner"),
                shape = RectangleShape,
                color = Color(0xFF21102F),
                border = BorderStroke(1.dp, Color(0xFFB98BFF).copy(alpha = 0.75f))
            ) {
                AnimatedContent(
                    targetState = activeHomeBanner,
                    transitionSpec = {
                        if (targetState > initialState) {
                            (slideInHorizontally { it } + fadeIn()) togetherWith
                                (slideOutHorizontally { -it } + androidx.compose.animation.fadeOut())
                        } else {
                            (slideInHorizontally { -it } + fadeIn()) togetherWith
                                (slideOutHorizontally { it } + androidx.compose.animation.fadeOut())
                        }
                    },
                    label = "home_campaign_banner_slide"
                ) { bannerIndex ->
                    AsyncImage(
                        model = if (bannerIndex == 0) {
                            "https://raw.githubusercontent.com/sumanrajj213321/Luna/main/app/src/main/res/drawable-nodpi/verified_singer_home_banner.png"
                        } else {
                            "https://raw.githubusercontent.com/sumanrajj213321/Luna/main/app/src/main/res/drawable-nodpi/vip_home_banner.jpg"
                        },
                        contentDescription = if (bannerIndex == 0) {
                            "Verified Singer campaign. Tap to apply."
                        } else {
                            "90% Discount On VIP Purchase. Tap to open VIP shop."
                        },
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
            }
        }

        // Screenshot-inspired Home category shortcuts.
        item(key = "home_category_shortcuts") {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HomeCategoryTile(
                    title = "Ranking",
                    subtitle = "Top Gifters",
                    accent = Color(0xFFFFD76A),
                    modifier = Modifier.weight(1f),
                    topUsers = topGifterUsers.filter { it.totalGiftCoinsSent > 0L }.sortedByDescending { it.totalGiftCoinsSent }.take(6),
                    onClick = onOpenGiftRanking
                )
                HomeCategoryTile(
                    title = "Family",
                    subtitle = "Your community",
                    accent = Color(0xFF70D7F4),
                    modifier = Modifier.weight(1f),
                    familyCoverUrls = topFamilyCoverUrls.filterNotNull(),
                    onClick = onOpenFamily
                )
                HomeCategoryTile(
                    title = "Friendship/CP",
                    subtitle = "COMING SOON",
                    accent = Color(0xFFC69BFF),
                    modifier = Modifier.weight(1f),
                    comingSoon = true,
                    onClick = {}
                )
            }
        }

        // Eight fixed shortcut slots: six active now and two reserved for future tabs.
        item(key = "home_quick_action_tabs") {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HomeQuickActionTile("Relationship", Icons.Filled.Favorite, Color(0xFF9A67D8), Modifier.weight(1f), onOpenRelationships)
                    HomeQuickActionTile("Tasks", Icons.Filled.CheckCircle, Color(0xFF20A66A), Modifier.weight(1f), onOpenTasks)
                    HomeQuickActionTile("Store", Icons.Filled.Store, Color(0xFFE84D79), Modifier.weight(1f), onOpenShop)
                    HomeQuickActionTile("My VIP", Icons.Filled.Star, Color(0xFF8A63D2), Modifier.weight(1f), onOpenVip)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HomeQuickActionTile("Friends", Icons.Filled.People, Color(0xFF3998A8), Modifier.weight(1f), onOpenFriends)
                    HomeQuickActionTile("Games", Icons.Filled.SportsEsports, Color(0xFFDA9A35), Modifier.weight(1f), onOpenGame)
                    HomeQuickActionTile("Invite", Icons.Filled.People, Color(0xFF3998A8), Modifier.weight(1f), onOpenInvite)
                    HomeQuickActionTile("Backpack", Icons.Filled.CardGiftcard, Color(0xFFDA9A35), Modifier.weight(1f), onOpenBackpack)
                }
            }
        }

        // Two-column live-room grid. Keep the existing room join/password flow.
        when (val state = roomsState) {
            is UiState.Success -> {
                val allLiveRooms = state.data
                    .filter { it.status.equals("LIVE", ignoreCase = true) }
                    .sortedWith(compareByDescending<VoiceRoom> { it.featured }
                        .thenByDescending { it.listenerCount + it.activeSpeakersCount })
                val visibleRooms = allLiveRooms.filter { room ->
                    selectedCategory == RoomCategory.ALL ||
                        room.category.equals(selectedCategory.label, ignoreCase = true)
                }
                if (allLiveRooms.isNotEmpty()) {
                    item(key = "home_popular_rooms_title") {
                        SectionTitle("Popular Rooms", "${visibleRooms.size} live")
                    }
                    item(key = "home_room_category_filters") {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(RoomCategory.entries) { category ->
                                FilterChip(
                                    selected = selectedCategory == category,
                                    onClick = { selectedCategory = category },
                                    label = { Text(category.label) }
                                )
                            }
                        }
                    }
                    if (visibleRooms.isNotEmpty()) items(
                        visibleRooms.chunked(2),
                        key = { row -> "home_room_row_${row.first().id}" }
                    ) { roomRow ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            roomRow.forEach { room ->
                                VoiceRoomCard(
                                    room = room,
                                    onClick = { handleRoomTap(room) },
                                    modifier = Modifier.weight(1f),
                                    isLiveHot = room.featured,
                                    showAnnouncement = false
                                )
                            }
                            if (roomRow.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                } else {
                    item(key = "home_popular_rooms_empty") {
                        EmptyRoomsPrompt(onCreateRoomClick)
                    }
                }
            }
            is UiState.Loading -> {
                item(key = "home_rooms_loading") {
                    Box(Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = VibeCyan)
                    }
                }
            }
            is UiState.Error -> {
                item(key = "home_rooms_error") {
                    Text(
                        text = "Rooms could not be loaded. Pull to refresh.",
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        // User ID search stays on Home; room search lives only in Rooms.
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search user ID...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.testTag("home_clear_search_button")
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("home_search_input")
            )
        }

        // Exact user-ID results from the shared search box.
        if (matchingUsers.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Matching Users", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(matchingUsers, key = { "search_user_${it.userId}" }) { user ->
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onOpenUserProfile(user) }
                                    .padding(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                VibeAvatar(
                                    avatarUrl = user.avatarUrl,
                                    username = user.username,
                                    size = 42.dp,
                                    vipLevel = if (user.isVipActive) user.vipLevel else 0L
                                )
                                Column {
                                    Text(user.username, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                    Text("ID-${user.vibeId}", style = MaterialTheme.typography.labelSmall, color = VibeCyan)
                                }
                            }
                        }
                    }
                }
            }
        }

            item(key = "home_public_moments_feed") {
            HomeMomentsFeed(currentUser.userId)
        }

        // Online Following & Active Creators Strip
        if (onlineUsers.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Following & Online",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${onlineUsers.size} active",
                            style = MaterialTheme.typography.labelMedium,
                            color = VibeEmerald
                        )
                    }

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(onlineUsers, key = { it.userId }) { user ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(72.dp)
                                    .clickable { onOpenUserProfile(user) }
                                    .testTag("online_user_${user.userId}")
                            ) {
                                VibeAvatar(
                                    avatarUrl = user.avatarUrl,
                                    username = user.username,
                                    size = 54.dp,
                                    vipLevel = if (user.isVipActive) user.vipLevel else 0L,
                                    online = user.online && user.showOnlineStatus,
                                    frameColorArgb = VibeShopCatalog.frames.firstOrNull { it.id == user.activeFrameId && user.isFrameActive(it.id) }?.colorArgb
                                )
                                Spacer(modifier = Modifier.height(5.dp))
                                Text(
                                    text = user.username,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

    }

}



private data class HomeMomentPost(
    val id: String,
    val ownerId: String,
    val photoBase64: String,
    val quote: String,
    val createdAtMillis: Long
)

@Composable
private fun HomeMomentsFeed(currentUserId: String) {
    var posts by remember { mutableStateOf<List<HomeMomentPost>>(emptyList()) }
    val likeCounts = remember { mutableStateMapOf<String, Int>() }
    var selectedFeed by remember { mutableStateOf("Recent") }
    var followingIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var loading by remember { mutableStateOf(true) }
    val db = remember { FirebaseFirestore.getInstance() }

    DisposableEffect(currentUserId) {
        val registration = db.collection("users").document(currentUserId).collection("following").addSnapshotListener { snapshot, _ -> followingIds = snapshot?.documents?.map { it.id }?.toSet().orEmpty() }
        onDispose { registration.remove() }
    }

    DisposableEffect(currentUserId) {
        val registration = db.collectionGroup("moments")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(40)
            .addSnapshotListener { snapshot, error ->
                if (error == null) {
                    posts = snapshot?.documents.orEmpty().mapNotNull { doc ->
                        val ownerId = doc.getString("ownerId").orEmpty()
                        val photo = doc.getString("photoBase64").orEmpty()
                        if (doc.getString("mediaType") != "image" ||
                            doc.getString("contentType") != "image/jpeg" ||
                            ownerId.isBlank() || photo.isBlank()) null
                        else HomeMomentPost(
                            id = doc.id,
                            ownerId = ownerId,
                            photoBase64 = photo,
                            quote = doc.getString("quote").orEmpty(),
                            createdAtMillis = doc.getTimestamp("createdAt")?.toDate()?.time ?: 0L
                        )
                    }
                }
                loading = false
            }
        onDispose { registration.remove() }
    }

    val postIds = posts.map { it.id }
    DisposableEffect(postIds) {
        val listeners = posts.map { post ->
            db.collection("users").document(post.ownerId).collection("moments")
                .document(post.id).collection("likes")
                .addSnapshotListener { snapshot, _ ->
                    likeCounts[post.id] = snapshot?.size() ?: 0
                }
        }
        onDispose { listeners.forEach { it.remove() } }
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Community Photos", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                Text("See what everyone is sharing", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = VibeCyan)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("My Following", "Recent").forEach { tab ->
                FilterChip(
                    selected = selectedFeed == tab,
                    onClick = { selectedFeed = tab },
                    label = { Text(tab) },
                    modifier = Modifier.testTag(if (tab == "My Following") "home_my_following_tab" else "home_recent_tab")
                )
            }
        }
        if (loading) {
            Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(modifier = Modifier.size(26.dp), color = VibeCyan)
            }
        } else if (posts.isEmpty() || (selectedFeed == "My Following" && posts.none { it.ownerId in followingIds })) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ) {
                Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = VibeCyan, modifier = Modifier.size(30.dp))
                    Text("No photos shared yet", fontWeight = FontWeight.Bold)
                    Text("Photos shared in user profiles will appear here for everyone.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            val visiblePosts = if (selectedFeed == "My Following") posts.filter { it.ownerId in followingIds } else posts
            visiblePosts.sortedByDescending { it.createdAtMillis }.forEach { post ->
                HomeMomentCard(post = post, currentUserId = currentUserId, mostLiked = false)
            }
        }
    }
}

@Composable
private fun HomeMomentCard(post: HomeMomentPost, currentUserId: String, mostLiked: Boolean) {
    val db = remember { FirebaseFirestore.getInstance() }
    var username by remember(post.ownerId) { mutableStateOf("VibePlay User") }
    var avatarUrl by remember(post.ownerId) { mutableStateOf("") }
    var likeCount by remember(post.id) { mutableStateOf(0) }
    var liked by remember(post.id, currentUserId) { mutableStateOf(false) }
    var likeBusy by remember(post.id) { mutableStateOf(false) }
    var isFollowing by remember(post.ownerId, currentUserId) { mutableStateOf(false) }
    var followBusy by remember(post.ownerId, currentUserId) { mutableStateOf(false) }
    val momentRef = remember(post.ownerId, post.id) {
        db.collection("users").document(post.ownerId).collection("moments").document(post.id)
    }

    DisposableEffect(post.ownerId) {
        val profileListener = db.collection("users").document(post.ownerId)
            .addSnapshotListener { snapshot, _ ->
                username = snapshot?.getString("username")?.takeIf { it.isNotBlank() } ?: "VibePlay User"
                avatarUrl = snapshot?.getString("avatarUrl")
                    ?.takeIf { it.isNotBlank() }
                    ?: snapshot?.getString("profilePhotoUrl")
                    ?.takeIf { it.isNotBlank() }
                    ?: snapshot?.getString("photoUrl")
                    ?.takeIf { it.isNotBlank() }
                    ?: snapshot?.getString("avatar")
                    .orEmpty()
            }
        onDispose { profileListener.remove() }
    }
    DisposableEffect(post.id, currentUserId) {
        val likesListener = momentRef.collection("likes").addSnapshotListener { snapshot, _ ->
            likeCount = snapshot?.size() ?: 0
            liked = snapshot?.documents?.any { it.id == currentUserId } == true
        }
        onDispose { likesListener.remove() }
    }
    DisposableEffect(post.ownerId, currentUserId) {
        val followingRef = db.collection("users").document(currentUserId)
            .collection("following").document(post.ownerId)
        val followListener = followingRef.addSnapshotListener { snapshot, _ ->
            isFollowing = snapshot?.exists() == true
        }
        onDispose { followListener.remove() }
    }

    val photoBitmap = remember(post.photoBase64) {
        runCatching {
            val bytes = Base64.decode(post.photoBase64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        }.getOrNull()
    }

    Surface(
        modifier = Modifier.fillMaxWidth().testTag("home_moment_${post.id}"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                VibeAvatar(
                    avatarUrl = avatarUrl,
                    username = username,
                    size = 42.dp
                )
                Column(Modifier.weight(1f)) {
                    Text(username, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("VibePlay Moment", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (post.ownerId != currentUserId) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(enabled = !followBusy) {
                                followBusy = true
                                val myUserRef = db.collection("users").document(currentUserId)
                                val targetUserRef = db.collection("users").document(post.ownerId)
                                val followingRef = myUserRef.collection("following").document(post.ownerId)
                                val followerRef = targetUserRef.collection("followers").document(currentUserId)
                                db.runTransaction { tx ->
                                    val mySnap = tx.get(myUserRef)
                                    val targetSnap = tx.get(targetUserRef)
                                    val followingSnap = tx.get(followingRef)
                                    val followerSnap = tx.get(followerRef)
                                    val myCount = mySnap.getLong("followingCount") ?: 0L
                                    val targetCount = targetSnap.getLong("followersCount") ?: 0L
                                    if (followingSnap.exists()) {
                                        tx.delete(followingRef)
                                        if (followerSnap.exists()) tx.delete(followerRef)
                                        tx.update(myUserRef, mapOf(
                                            "followingCount" to (myCount - 1L).coerceAtLeast(0L),
                                            "updatedAt" to FieldValue.serverTimestamp()
                                        ))
                                        if (followerSnap.exists()) tx.update(targetUserRef, mapOf(
                                            "followersCount" to (targetCount - 1L).coerceAtLeast(0L),
                                            "updatedAt" to FieldValue.serverTimestamp()
                                        ))
                                    } else {
                                        val myName = mySnap.getString("username")?.takeIf { it.isNotBlank() } ?: "VibePlay User"
                                        val myAvatar = mySnap.getString("avatarUrl").orEmpty()
                                        val edgeTime = FieldValue.serverTimestamp()
                                        tx.set(followingRef, mapOf(
                                            "peerId" to post.ownerId,
                                            "peerName" to username,
                                            "peerAvatarUrl" to avatarUrl,
                                            "peerGender" to "UNSPECIFIED",
                                            "createdAt" to edgeTime
                                        ))
                                        tx.set(followerRef, mapOf(
                                            "peerId" to currentUserId,
                                            "peerName" to myName,
                                            "peerAvatarUrl" to myAvatar,
                                            "peerGender" to "UNSPECIFIED",
                                            "createdAt" to edgeTime
                                        ))
                                        tx.update(myUserRef, mapOf(
                                            "followingCount" to myCount + 1L,
                                            "updatedAt" to FieldValue.serverTimestamp()
                                        ))
                                        if (!followerSnap.exists()) tx.update(targetUserRef, mapOf(
                                            "followersCount" to targetCount + 1L,
                                            "updatedAt" to FieldValue.serverTimestamp()
                                        ))
                                    }
                                }.addOnCompleteListener { followBusy = false }
                            },
                        color = if (isFollowing) MaterialTheme.colorScheme.surfaceVariant else VibeCyan.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, if (isFollowing) MaterialTheme.colorScheme.outline else VibeCyan)
                    ) {
                        Text(
                            if (followBusy) "..." else if (isFollowing) "Following" else "Follow",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            color = if (isFollowing) MaterialTheme.colorScheme.onSurfaceVariant else VibeCyan,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
                if (mostLiked) Text("♥ $likeCount", color = VibePink, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
            }
            if (photoBitmap != null) {
                Image(
                    bitmap = photoBitmap,
                    contentDescription = "Photo shared by $username",
                    modifier = Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(14.dp)),
                    contentScale = ContentScale.Fit
                )
            } else {
                Box(Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
                    Text("Photo unavailable", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (post.quote.isNotBlank()) Text(post.quote, style = MaterialTheme.typography.bodyMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        if (!likeBusy && currentUserId.isNotBlank()) {
                            likeBusy = true
                            val likeRef = momentRef.collection("likes").document(currentUserId)
                            val task = if (liked) likeRef.delete()
                                else likeRef.set(mapOf("userId" to currentUserId, "createdAt" to FieldValue.serverTimestamp()))
                            task.addOnCompleteListener { likeBusy = false }
                        }
                    },
                    enabled = !likeBusy && currentUserId.isNotBlank(),
                    modifier = Modifier.testTag("home_moment_like_${post.id}")
                ) {
                    Icon(
                        imageVector = if (liked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = if (liked) "Unlike photo" else "Like photo",
                        tint = if (liked) VibePink else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text("$likeCount likes", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            }
            HomeMomentComments(momentRef, currentUserId)
        }
    }
}

@Composable
private fun HomeMomentComments(momentRef: com.google.firebase.firestore.DocumentReference, currentUserId: String) {
    var comments by remember(momentRef.path) { mutableStateOf<List<com.google.firebase.firestore.DocumentSnapshot>>(emptyList()) }
    var draft by remember(momentRef.path) { mutableStateOf("") }
    DisposableEffect(momentRef.path) {
        val listener = momentRef.collection("comments").orderBy("createdAt", Query.Direction.ASCENDING).addSnapshotListener { snap, _ -> comments = snap?.documents.orEmpty() }
        onDispose { listener.remove() }
    }
    Column {
        Text("Comments", fontWeight = FontWeight.Bold)
        comments.forEach { comment -> HomeMomentCommentReplies(momentRef, comment, currentUserId) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = draft, onValueChange = { draft = it.take(500) }, modifier = Modifier.weight(1f), placeholder = { Text("Write a comment...") }, singleLine = true)
            IconButton(onClick = { val value = draft.trim(); if (value.isNotEmpty()) momentRef.collection("comments").add(mapOf("authorId" to currentUserId, "text" to value, "createdAt" to FieldValue.serverTimestamp())).addOnSuccessListener { draft = "" } }, enabled = draft.isNotBlank()) { Icon(Icons.Filled.Add, contentDescription = "Post comment") }
        }
    }
}


@Composable
private fun HomeMomentCommentReplies(momentRef: com.google.firebase.firestore.DocumentReference, comment: com.google.firebase.firestore.DocumentSnapshot, currentUserId: String) {
    val commentRef = remember(momentRef.path, comment.id) { momentRef.collection("comments").document(comment.id) }
    var replies by remember(comment.id) { mutableStateOf<List<com.google.firebase.firestore.DocumentSnapshot>>(emptyList()) }
    var draft by remember(comment.id) { mutableStateOf("") }
    var showReply by remember(comment.id) { mutableStateOf(false) }
    DisposableEffect(commentRef.path) {
        val listener = commentRef.collection("replies").orderBy("createdAt", Query.Direction.ASCENDING).addSnapshotListener { snap, _ -> replies = snap?.documents.orEmpty() }
        onDispose { listener.remove() }
    }
    Column {
        Text(comment.getString("text").orEmpty(), style = MaterialTheme.typography.bodySmall)
        TextButton(onClick = { showReply = !showReply }) { Text(if (showReply) "Cancel" else "Reply") }
        replies.forEach { reply -> Text("Reply: " + reply.getString("text").orEmpty(), modifier = Modifier.padding(start = 12.dp), style = MaterialTheme.typography.bodySmall) }
        if (showReply) Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = draft, onValueChange = { draft = it.take(500) }, modifier = Modifier.weight(1f), placeholder = { Text("Write a reply...") }, singleLine = true)
            IconButton(onClick = { val value = draft.trim(); if (value.isNotEmpty()) commentRef.collection("replies").add(mapOf("authorId" to currentUserId, "text" to value, "createdAt" to FieldValue.serverTimestamp())).addOnSuccessListener { draft = ""; showReply = false } }, enabled = draft.isNotBlank()) { Icon(Icons.Filled.Add, contentDescription = "Post reply") }
        }
    }
}

@Composable
private fun HomeCategoryTile(
    title: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier,
    comingSoon: Boolean = false,
    topUsers: List<UserProfile> = emptyList(),
    familyCoverUrls: List<String> = emptyList(),
    onClick: () -> Unit
) {
    val isRanking = title == "Ranking"
    val isFamily = title == "Family"
    val deepAccent = when {
        isRanking -> Color(0xFF8A3B72)
        isFamily -> Color(0xFF43318F)
        else -> Color(0xFF762A9C)
    }
    Surface(
        modifier = modifier
            .height(120.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(enabled = !comingSoon, onClick = onClick)
            .testTag("home_category_${title.lowercase().replace("/", "_")}"),
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        border = BorderStroke(1.8.dp, Color.White.copy(alpha = 0.92f)),
        shadowElevation = 9.dp
    ) {
        Box(Modifier.fillMaxSize()) {
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = when {
                            isRanking -> listOf(Color(0xFFFFE5C2), Color(0xFFFFB7A9), Color(0xFFFFC85B))
                            isFamily -> listOf(Color(0xFFB6E9FF), Color(0xFF8DA8FF), Color(0xFFBDA6FF))
                            else -> listOf(Color(0xFFFFC2F0), Color(0xFFD49BFF), Color(0xFF986FEA))
                        },
                        start = Offset(0f, 0f),
                        end = Offset(w, h)
                    ),
                    cornerRadius = CornerRadius(20.dp.toPx())
                )
                // Subtle jewel-like facets add texture without making the card noisy.
                for (row in 0..3) {
                    for (col in 0..4) {
                        val cx = w * (col + 0.5f) / 5f
                        val cy = h * (row + 0.5f) / 4f
                        val r = h * 0.12f
                        val facet = Path().apply {
                            moveTo(cx, cy - r)
                            lineTo(cx + r, cy)
                            lineTo(cx, cy + r)
                            lineTo(cx - r, cy)
                            close()
                        }
                        drawPath(facet, Color.White.copy(alpha = 0.10f))
                    }
                }
                // A softly lit stage/pedestal anchors each illustration.
                drawRoundRect(
                    color = deepAccent.copy(alpha = 0.14f),
                    topLeft = Offset(w * 0.08f, h * 0.76f),
                    size = Size(w * 0.84f, h * 0.17f),
                    cornerRadius = CornerRadius(10.dp.toPx())
                )
                if (isRanking) {
                    // Keep the lower caption zone clear; portraits are rendered above it.
                    val gold = Color(0xFFFFC928)
                    val crown = Path().apply {
                        moveTo(w*.43f,h*.35f); lineTo(w*.40f,h*.24f); lineTo(w*.47f,h*.29f)
                        lineTo(w*.50f,h*.20f); lineTo(w*.53f,h*.29f); lineTo(w*.60f,h*.24f)
                        lineTo(w*.57f,h*.35f); close()
                    }
                    drawPath(crown, gold.copy(alpha = .75f))
                } else if (isFamily) {
                    // Three friendly portrait medallions with a shared crown.
                    val centers = listOf(.30f, .50f, .70f)
                    centers.forEachIndexed { index, x ->
                        val cy = if (index == 1) .57f else .62f
                        val radius = h * if (index == 1) .19f else .155f
                        drawCircle(Color(0xFFFFF5E5), radius, Offset(w*x, h*cy))
                        drawCircle(Color(0xFF2F7187).copy(alpha = .75f), radius, Offset(w*x, h*cy), style = Stroke(2.2.dp.toPx()))
                        drawCircle(if (index == 1) Color(0xFFB96F83) else Color(0xFF456B8A), radius*.27f, Offset(w*x, h*(cy-.04f)))
                        drawRoundRect(if (index == 1) Color(0xFFB96F83) else Color(0xFF456B8A), Offset(w*x-radius*.46f,h*(cy+.015f)), Size(radius*.92f,radius*.48f), CornerRadius(radius))
                    }
                    val crown = Path().apply {
                        moveTo(w*.42f,h*.32f); lineTo(w*.39f,h*.21f); lineTo(w*.47f,h*.26f)
                        lineTo(w*.50f,h*.17f); lineTo(w*.53f,h*.26f); lineTo(w*.61f,h*.21f)
                        lineTo(w*.58f,h*.32f); close()
                    }
                    drawPath(crown, Color(0xFFFFC928))
                } else {
                    // Couple/heart emblem, intentionally static (no animation).
                    val heart = Path().apply {
                        moveTo(w*.50f,h*.77f)
                        cubicTo(w*.40f,h*.66f,w*.20f,h*.53f,w*.28f,h*.39f)
                        cubicTo(w*.35f,h*.27f,w*.46f,h*.33f,w*.50f,h*.43f)
                        cubicTo(w*.54f,h*.33f,w*.65f,h*.27f,w*.72f,h*.39f)
                        cubicTo(w*.80f,h*.53f,w*.60f,h*.66f,w*.50f,h*.77f)
                        close()
                    }
                    drawPath(heart, Color(0xFFFF4F91))
                    drawPath(heart, Color(0xFFFFD7EA), style = Stroke(2.2.dp.toPx()))
                    drawCircle(Color(0xFFFFE7F1), h*.105f, Offset(w*.25f,h*.43f))
                    drawCircle(Color(0xFFFFE7F1), h*.105f, Offset(w*.75f,h*.43f))
                    drawCircle(Color(0xFF76517D), h*.055f, Offset(w*.25f,h*.43f))
                    drawCircle(Color(0xFF76517D), h*.055f, Offset(w*.75f,h*.43f))
                }
                // Tiny highlights around the artwork.
                listOf(Offset(w*.12f,h*.30f), Offset(w*.86f,h*.28f), Offset(w*.82f,h*.55f)).forEach {
                    drawCircle(Color.White.copy(alpha = .75f), h*.018f, it)
                }
            }
            if (isFamily) {
                Row(
                    modifier = Modifier.align(Alignment.Center).fillMaxWidth(0.94f).offset(y = 7.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    (0 until 3).forEach { index ->
                        val url = familyCoverUrls.getOrNull(index)
                        Box(
                            modifier = Modifier.weight(1f).size(if (index == 1) 43.dp else 39.dp)
                                .clip(CircleShape).background(Color.White, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!url.isNullOrBlank()) {
                                AsyncImage(
                                    model = url,
                                    contentDescription = "Top family " + (index + 1),
                                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }
                    }
                }
            }
            if (isRanking && topUsers.isNotEmpty()) {
                Box(Modifier.fillMaxSize()) {
                    // Show only the original three podium gifter portraits.
                    Row(
                        modifier = Modifier.align(Alignment.Center).fillMaxWidth(0.94f).offset(y = 7.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        topUsers.take(3).forEachIndexed { index, user ->
                            HomeRankingPortrait(user = user, rank = index + 1, size = if (index == 1) 43.dp else 39.dp, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 7.dp, vertical = 7.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = deepAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (comingSoon) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = .78f),
                        border = BorderStroke(1.dp, Color(0xFF9D70D9).copy(alpha = .45f))
                    ) {
                        Text(
                            "COMING SOON",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF7040B5),
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                } else {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = deepAccent,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeQuickActionTile(
    title: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(78.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("home_quick_action_${title.lowercase().replace(" ", "_")}"),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFFF7F6FA),
        border = BorderStroke(1.dp, Color(0xFFE6E3EB))
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 2.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(accent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(20.dp))
            }
            Text(
                title,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF403858),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HomeQuickActionPlaceholder(modifier: Modifier = Modifier) {
    Box(modifier = modifier.height(78.dp))
}

@Composable
private fun HomeRankingPortrait(
    user: UserProfile,
    rank: Int,
    size: Dp,
    modifier: Modifier = Modifier
) {
    // Keep the original simple three-DP look: no oversized crown/wings podium frame.
    VibeAvatar(
        avatarUrl = user.avatarUrl,
        username = user.username,
        size = size * 0.82f,
        vipLevel = if (user.isVipActive) user.vipLevel else 0L,
        modifier = modifier
    )
}

@Composable
private fun SectionTitle(title: String, badge: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = badge,
            style = MaterialTheme.typography.labelMedium,
            color = VibeCyan
        )
    }
}

@Composable
private fun EmptyRoomsPrompt(onCreateRoomClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(VibeViolet.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = VibeCyan,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = "No Live Voice Rooms Yet",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Be the first to launch a 9-seat voice party stage and invite friends!",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onCreateRoomClick,
                colors = ButtonDefaults.buttonColors(containerColor = VibeViolet),
                modifier = Modifier.testTag("empty_create_room_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Create 9-Seat Room")
            }
        }
    }
}


@Composable
private fun HomeShortcutCard(
    title: String,
    subtitle: String,
    accent: Color,
    symbol: String,
    modifier: Modifier = Modifier,
    isGame: Boolean,
    onClick: () -> Unit
) {
    val motion = rememberInfiniteTransition(label = "home_shortcut_motion")
    val drift by motion.animateFloat(-7f, 7f, infiniteRepeatable(tween(if (isGame) 1250 else 1850), RepeatMode.Reverse), label = "shortcut_drift")
    val glow by motion.animateFloat(0.12f, 0.34f, infiniteRepeatable(tween(1650), RepeatMode.Reverse), label = "shortcut_glow")
    val spin by motion.animateFloat(-12f, 12f, infiniteRepeatable(tween(2800), RepeatMode.Reverse), label = "shortcut_spin")

    Surface(
        modifier = modifier.clip(RoundedCornerShape(20.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = accent.copy(alpha = 0.13f),
        border = BorderStroke(1.4.dp, accent.copy(alpha = 0.9f))
    ) {
        Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(accent.copy(alpha = glow + 0.12f), Color.Transparent, accent.copy(alpha = 0.08f))))) {
            Row(Modifier.fillMaxSize().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Surface(shape = RoundedCornerShape(14.dp), color = accent.copy(alpha = 0.24f)) {
                    Box(Modifier.size(46.dp), contentAlignment = Alignment.Center) {
                        Canvas(Modifier.size(31.dp).graphicsLayer { translationY = drift * 0.32f; rotationZ = if (isGame) spin * 0.25f else spin * 0.12f }) {
                            val w = size.width; val h = size.height
                            if (isGame) {
                                val body = Path().apply {
                                    moveTo(w*.18f,h*.38f); quadraticTo(w*.20f,h*.22f,w*.36f,h*.25f)
                                    lineTo(w*.64f,h*.25f); quadraticTo(w*.80f,h*.22f,w*.82f,h*.38f)
                                    lineTo(w*.94f,h*.68f); quadraticTo(w*.98f,h*.86f,w*.80f,h*.84f)
                                    lineTo(w*.66f,h*.68f); lineTo(w*.34f,h*.68f); lineTo(w*.20f,h*.84f)
                                    quadraticTo(w*.02f,h*.86f,w*.06f,h*.68f); close()
                                }
                                drawPath(body, accent, style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round))
                                drawLine(accent, Offset(w*.24f,h*.43f), Offset(w*.24f,h*.59f), 2.4.dp.toPx(), cap = StrokeCap.Round)
                                drawLine(accent, Offset(w*.16f,h*.51f), Offset(w*.32f,h*.51f), 2.4.dp.toPx(), cap = StrokeCap.Round)
                                drawCircle(accent, 2.2.dp.toPx(), Offset(w*.70f,h*.46f))
                                drawCircle(accent, 2.2.dp.toPx(), Offset(w*.80f,h*.58f))
                            } else {
                                drawRoundRect(accent, Offset(w*.18f,h*.34f), Size(w*.64f,h*.56f), CornerRadius(4.dp.toPx()), style = Stroke(2.6.dp.toPx()))
                                drawArc(accent, 180f, 180f, false, Offset(w*.34f,h*.08f), Size(w*.32f,h*.48f), style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round))
                                drawLine(accent, Offset(w*.5f,h*.48f), Offset(w*.5f,h*.70f), 2.dp.toPx(), cap = StrokeCap.Round)
                            }
                        }
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Icon(Icons.Filled.AutoAwesome, null, tint = accent.copy(alpha = 0.62f + glow * 0.8f),
                modifier = Modifier.align(Alignment.TopEnd).padding(end = 12.dp, top = 7.dp).size(17.dp).graphicsLayer {
                    translationY = drift; rotationZ = spin; scaleX = 0.88f + glow; scaleY = 0.88f + glow
                })
            Icon(Icons.Filled.AutoAwesome, null, tint = accent.copy(alpha = 0.38f + glow),
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 34.dp, bottom = 11.dp).size(10.dp).graphicsLayer {
                    translationY = -drift; rotationZ = -spin * 1.4f
                })
            Text(symbol, modifier = Modifier.align(Alignment.TopStart).padding(start = 13.dp, top = 7.dp).graphicsLayer {
                translationY = -drift * 0.45f; alpha = 0.48f + glow
            }, color = accent, fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelSmall)
        }
    }
}
