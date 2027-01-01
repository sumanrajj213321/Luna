package com.example

import android.os.Bundle
import coil.Coil
import coil.ImageLoader
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import android.app.Activity
import android.content.ContextWrapper
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import com.example.data.model.GlobalGiftAnnouncement
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.tasks.await
import androidx.navigation.navArgument
import com.example.data.firebase.AuthHelper
import com.example.data.firebase.PreferencesRepository
import com.example.data.model.UserProfile
import com.example.data.model.VoiceRoom
import com.example.data.repository.InboxRepository
import com.example.data.repository.NotificationRepository
import com.example.data.repository.RoomRepository
import com.example.data.repository.UserRepository
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BackpackScreen
import com.example.ui.screens.AdminEventsScreen
import com.example.ui.components.DailyLoginRewardDialog
import com.example.ui.components.DailyRewardClaimedDialog
import com.example.ui.screens.CompleteProfileScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.GiftRankingScreen
import com.example.ui.screens.TopGiftersScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.FamilyScreen
import com.example.ui.screens.FamilyRankingScreen
import com.example.ui.screens.InboxScreen
import com.example.ui.screens.NotificationsCenterSheet
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.EventDetailsScreen
import com.example.ui.screens.CharmLevelsScreen
import com.example.ui.screens.ShopScreen
import com.example.tagsspace.ui.screens.YunaBffSpaceRoute
import com.example.ui.screens.RelationshipScreen
import com.example.ui.screens.PublicProfileSheet
import com.example.ui.screens.RoomQuickProfileDialog
import com.example.ui.screens.RoomsHubScreen
import com.example.ui.screens.RoomMusicPlayback
import com.example.ui.screens.VoiceRoomScreen
import com.example.ui.state.RoomViewModel
import com.example.ui.state.UiState
import com.example.ui.state.VibePlayViewModel
import com.example.ui.theme.VibeCoral
import com.example.ui.theme.VibeGold
import com.example.ui.theme.VibePlayTheme
import com.example.ui.theme.VibeViolet
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth

private sealed class MainTab(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    data object Home : MainTab("home", "Home", Icons.Filled.Home)
    data object Explore : MainTab("explore", "Explore", Icons.Filled.Explore)
    data object Rooms : MainTab("rooms", "Rooms", Icons.Filled.GraphicEq)
    data object Inbox : MainTab("inbox", "Inbox", Icons.Filled.ChatBubble)
    data object Profile : MainTab("profile", "Profile", Icons.Filled.Person)
}

private const val ROUTE_VOICE_ROOM = "room/{roomId}"
private const val OFFICIAL_ADMIN_UID = "u1FN0fPZ23TNt3wC8Yfed8tQ6tH3"

class MainActivity : ComponentActivity() {
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            // Re-dispatch edge-to-edge insets when the app regains focus so Compose
            // receives fresh window geometry after returning from the system task switcher.
            window.decorView.post {
                window.decorView.requestApplyInsets()
                window.decorView.invalidate()
            }
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: android.content.Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        com.example.data.firebase.FacebookAuthHelper.onActivityResult(requestCode, resultCode, data)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Register animated GIF decoders on Coil's process-wide ImageLoader.
        // Every AsyncImage in Inbox, Family and other chat surfaces uses this loader.
        val gifImageLoader = ImageLoader.Builder(applicationContext)
            .components {
                if (android.os.Build.VERSION.SDK_INT >= 28) {
                    add(ImageDecoderDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }
            .build()
        Coil.setImageLoader(gifImageLoader)
        enableEdgeToEdge()
        val prefs = PreferencesRepository(applicationContext)
        setContent {
            val authFlow = remember { AuthHelper.authStateFlow() }
            val themePrefs = remember { applicationContext.getSharedPreferences("yuna_appearance", Context.MODE_PRIVATE) }
            var darkTheme by remember { mutableStateOf(themePrefs.getBoolean("midnight_navy_enabled", false)) }
            val currentUser by authFlow.collectAsStateWithLifecycle(
                initialValue = Firebase.auth.currentUser
            )
            VibePlayTheme(darkTheme = darkTheme) {                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    if (currentUser == null) {
                        AuthScreen(onAuthSuccess = {})
                    } else {
                        val user = currentUser!!
                        key(user.uid) {
                            AuthenticatedVibePlayApp(
                                uid = user.uid,
                                firebaseUser = user,
                                darkTheme = darkTheme,
                                onToggleDarkTheme = { enabled ->
                                    darkTheme = enabled
                                    themePrefs.edit().putBoolean("midnight_navy_enabled", enabled).apply()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedVibePlayApp(
    uid: String,
    firebaseUser: FirebaseUser,
    darkTheme: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }


    val viewModel: VibePlayViewModel = viewModel(
        key = "vibe_$uid",
        factory = viewModelFactory {
            initializer {
                VibePlayViewModel(
                    currentUserId = uid,
                    firebaseUser = firebaseUser,
                    userRepository = UserRepository(appContext),
                    roomRepository = RoomRepository(appContext),
                    inboxRepository = InboxRepository(appContext),
                    notificationRepository = NotificationRepository(appContext),
                    preferencesRepository = PreferencesRepository(appContext)
                )
            }
        }
    )

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> viewModel.startOnlineHeartbeat()
                Lifecycle.Event.ON_STOP -> viewModel.stopOnlineHeartbeat()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            viewModel.startOnlineHeartbeat()
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.stopOnlineHeartbeat()
        }
    }

    val profileState by viewModel.currentUserProfile.collectAsStateWithLifecycle()
    val roomsState by viewModel.liveRooms.collectAsStateWithLifecycle()
    val activeUsers by viewModel.activeUsers.collectAsStateWithLifecycle()
    val privateAccount by viewModel.privateAccount.collectAsStateWithLifecycle()
    val followingList by viewModel.followingList.collectAsStateWithLifecycle()
    val followersList by viewModel.followersList.collectAsStateWithLifecycle()
    val pinnedConversationIds by viewModel.pinnedConversationIds.collectAsStateWithLifecycle()
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val giftHistory by viewModel.giftHistory.collectAsStateWithLifecycle()
    val giftRankings by viewModel.giftRankings.collectAsStateWithLifecycle()
    val activeGifts by viewModel.activeGiftsCatalog.collectAsStateWithLifecycle()
    val latestGlobalGiftAnnouncement by viewModel.latestGlobalGiftAnnouncement.collectAsStateWithLifecycle()
    val recentRoomIds by viewModel.recentRoomIds.collectAsStateWithLifecycle()
    val roomEffectsEnabled by viewModel.roomEffectsEnabled.collectAsStateWithLifecycle()
    val roomCreationLock by viewModel.roomCreationLock.collectAsStateWithLifecycle()
    val hasCreatedRoom by viewModel.hasCreatedRoom.collectAsStateWithLifecycle()
    val isCreatingRoom by viewModel.isCreatingRoom.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            if (msg.contains("daily login coins claimed", ignoreCase = true)) {
                // The reward confirmation dialog is the success feedback; avoid
                // showing a second snackbar over it.
                playRewardClaimSound(context)
            } else {
                snackbarHostState.showSnackbar(msg)
            }
            viewModel.clearStatusMessage()
        }
    }

    val signOutAction = {
        // Never let this device keep room audio after the account signs out.
        RoomMusicPlayback.release()
        AuthHelper.signOut(
            credentialManager = credentialManager,
            scope = scope,
            onBeforeSignOut = { viewModel.setOfflineBeforeSignOut() }
        )
    }

    when (val state = profileState) {
        is UiState.Loading -> {
            // Keep the authenticated transition quiet: no loading copy or
            // account-switch/sign-out prompt while the profile is resolving.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            )
        }

        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.widthIn(max = 440.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Unable to Load Profile", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(state.message, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { viewModel.retryProfileInit() },
                                colors = ButtonDefaults.buttonColors(containerColor = VibeViolet),
                                modifier = Modifier.testTag("retry_profile_button")
                            ) {
                                Text("Retry")
                            }
                            Button(
                                onClick = signOutAction,
                                colors = ButtonDefaults.buttonColors(containerColor = VibeCoral),
                                modifier = Modifier.testTag("error_sign_out_button")
                            ) {
                                Text("Sign Out")
                            }
                        }
                    }
                }
            }
        }

        is UiState.Success -> {
            val currentUser = state.data
            // Legacy Google accounts may predate the profileSetupComplete flag.
            // If their saved profile already has a DOB, age, or chosen gender,
            // keep the existing profile and do not force them through first-time setup.
            val hasLegacyProfileDetails = currentUser.dateOfBirth.isNotBlank() ||
                currentUser.age > 0L ||
                currentUser.gender != "UNSPECIFIED"
            if (!currentUser.profileSetupComplete && !hasLegacyProfileDetails) {
                CompleteProfileScreen(
                    initialName = currentUser.username.ifBlank { firebaseUser.displayName.orEmpty() },
                    initialAvatar = currentUser.avatarUrl.ifBlank { firebaseUser.photoUrl?.toString().orEmpty() },
                    onSubmit = { name, gender, location, dob, avatar, callback ->
                        viewModel.completeProfileSetup(name, gender, location, dob, avatar, callback)
                    }
                )
                return
            }

            if (currentUser.accountStatus == "BANNED" || currentUser.accountStatus == "SUSPENDED") {
                AccountRestrictedScreen(
                    status = currentUser.accountStatus,
                    onSignOut = signOutAction
                )
                return
            }

            val navController = rememberNavController()
            val backStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = backStackEntry?.destination?.route

            var selectedConversationId by remember { mutableStateOf<String?>(null) }
            var activeRoomId by remember { mutableStateOf<String?>(null) }
            var leaveActiveRoomForSwitch by remember { mutableStateOf<(() -> Unit)?>(null) }
            var inspectedUser by remember { mutableStateOf<UserProfile?>(null) }
            var showFullProfileFromRoom by remember { mutableStateOf(false) }
            var roomQuickGiftTargetId by remember { mutableStateOf<String?>(null) }
            var showNotificationsSheet by remember { mutableStateOf(false) }
            var passwordPromptRoom by remember { mutableStateOf<VoiceRoom?>(null) }
            var enteredPin by remember { mutableStateOf("") }
            var pinError by remember { mutableStateOf<String?>(null) }

            val blockedIds = privateAccount?.blockedUserIds ?: emptyList()
            val liveRoomsList = (roomsState as? UiState.Success)?.data ?: emptyList()
            val myHostedRoom = liveRoomsList.firstOrNull { it.isOwner(currentUser.userId) }
            val unreadNotifications = notifications.count { !it.read }
            val unreadConversations = conversations.count { it.unreadBy.contains(currentUser.userId) }
            val inboxBadgeCount = unreadConversations + unreadNotifications
            val followingIds = remember(followingList) { followingList.map { it.peerId }.toSet() }

            val openRoomDirect: (VoiceRoom) -> Unit = { room ->
                val previousRoomId = activeRoomId
                if (!previousRoomId.isNullOrBlank() && previousRoomId != room.id) {
                    // A room kept in the back stack must not keep this user seated
                    // while they enter a different room from the floating mini-room.
                    leaveActiveRoomForSwitch?.invoke()
                    leaveActiveRoomForSwitch = null
                    navController.popBackStack("room/$previousRoomId", inclusive = true)
                }
                activeRoomId = room.id
                viewModel.recordRoomVisited(room.id)
                navController.navigate("room/${room.id}") {
                    launchSingleTop = true
                }
            }

            val tryOpenRoom: (VoiceRoom) -> Unit = { room ->
                if (room.hasPassword && !room.isOwner(currentUser.userId)) {
                    enteredPin = ""
                    pinError = null
                    passwordPromptRoom = room
                } else {
                    openRoomDirect(room)
                }
            }

            val isOfficialAdmin = uid == OFFICIAL_ADMIN_UID
            val mainTabs = remember(isOfficialAdmin) {
                listOf(MainTab.Home, MainTab.Explore, MainTab.Rooms, MainTab.Inbox, MainTab.Profile) +
                    if (isOfficialAdmin) emptyList() else emptyList()
            }
            val showTopLevelNav = (currentRoute ?: MainTab.Home.route) in mainTabs.map { it.route } || activeRoomId != null
            val isVoiceRoomScreen = currentRoute == ROUTE_VOICE_ROOM || currentRoute?.startsWith("room/") == true

            var todayIst by remember(uid) { mutableStateOf(currentIstDateKey()) }
            var showDailyRewardDialog by remember(uid) { mutableStateOf(false) }
            var claimedDailyRewardCoins by remember(uid) { mutableStateOf<Int?>(null) }
            var dismissedDailyRewardDate by remember(uid) { mutableStateOf("") }
            var showNewcomerWelcome by remember(uid) { mutableStateOf(false) }
            LaunchedEffect(
                currentUser.newcomerFrameGrantedAt,
                currentUser.newcomerFrameWelcomeSeen,
                currentUser.newcomerFrameExpiresAt
            ) {
                showNewcomerWelcome =
                    currentUser.newcomerFrameGrantedAt != null &&
                    !currentUser.newcomerFrameWelcomeSeen &&
                    currentUser.newcomerFrameExpiresAt?.toDate()?.after(Date()) == true
            }
            LaunchedEffect(uid, currentUser.role) {
                if (currentUser.role.uppercase() in setOf("ADMIN", "SUPER_ADMIN")) {
                    val rolloutPrefs = context.getSharedPreferences("newcomer_frame_rollout", Context.MODE_PRIVATE)
                    if (!rolloutPrefs.getBoolean("existing_users_granted", false)) {
                        runCatching {
                            com.google.firebase.functions.FirebaseFunctions
                                .getInstance("asia-south1")
                                .getHttpsCallable("grantNewcomerFramesToExistingUsers")
                                .call().await()
                        }.onSuccess {
                            rolloutPrefs.edit().putBoolean("existing_users_granted", true).apply()
                            android.util.Log.i("NewcomerFrame", "Existing-user frame rollout completed.")
                        }.onFailure {
                            android.util.Log.e("NewcomerFrame", "Existing-user frame rollout failed.", it)
                        }
                    }
                }
            }

            val activeDailyRewardDay = if (currentUser.lastDailyClaimDay == previousIstDateKey()) {
                ((currentUser.loginRewardStreakDay % 7L) + 1L).toInt()
            } else 1

            LaunchedEffect(uid) {
                val ist = TimeZone.getTimeZone("Asia/Kolkata")
                while (true) {
                    val nextMidnight = Calendar.getInstance(ist).apply {
                        add(Calendar.DAY_OF_YEAR, 1)
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }.timeInMillis
                    delay((nextMidnight - System.currentTimeMillis()).coerceAtLeast(1_000L))
                    todayIst = currentIstDateKey()
                }
            }

            LaunchedEffect(currentUser.lastDailyClaimDay, todayIst, isVoiceRoomScreen, dismissedDailyRewardDate) {
                if (currentUser.lastDailyClaimDay != todayIst &&
                    dismissedDailyRewardDate != todayIst && !isVoiceRoomScreen
                ) {
                    showDailyRewardDialog = true
                } else if (currentUser.lastDailyClaimDay == todayIst || dismissedDailyRewardDate == todayIst) {
                    showDailyRewardDialog = false
                }
            }

            val switchTab: (MainTab) -> Unit = { tab ->
                if (tab != MainTab.Inbox) {
                    selectedConversationId = null
                }
                navController.navigate(tab.route) {
                    // Always return to the root tab graph before switching tabs.
                    // This avoids a stale active-room route intercepting Home navigation.
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            }

            BackHandler(enabled = true) {
                val tabRoutes = setOf(MainTab.Home.route, MainTab.Explore.route, MainTab.Rooms.route, MainTab.Inbox.route, MainTab.Profile.route)
                when {
                    currentRoute?.startsWith("room/") == true -> navController.popBackStack()
                    currentRoute in tabRoutes && currentRoute != MainTab.Home.route -> switchTab(MainTab.Home)
                    currentRoute != null && currentRoute !in tabRoutes && navController.previousBackStackEntry != null -> navController.popBackStack()
                    else -> {
                        var activityContext: android.content.Context = context
                        while (activityContext is ContextWrapper && activityContext !is Activity) activityContext = activityContext.baseContext
                        (activityContext as? Activity)?.finish()
                    }
                }
            }

            val blockedProfiles = remember(blockedIds, activeUsers) {
                blockedIds.map { blockedId ->
                    activeUsers.firstOrNull { it.userId == blockedId }
                        ?: UserProfile(userId = blockedId, username = "User ${blockedId.take(6)}")
                }
            }
            val inspectUserById: (String) -> Unit = { targetId ->
                if (targetId.isNotBlank()) {
                    if (targetId == currentUser.userId) {
                        inspectedUser = currentUser
                    } else {
                        val fallback = activeUsers.firstOrNull { it.userId == targetId }
                            ?: followingList.firstOrNull { it.peerId == targetId }?.let {
                                UserProfile(
                                    userId = it.peerId,
                                    username = it.peerName,
                                    avatarUrl = it.peerAvatarUrl,
                                    gender = it.peerGender
                                )
                            }
                            ?: followersList.firstOrNull { it.peerId == targetId }?.let {
                                UserProfile(
                                    userId = it.peerId,
                                    username = it.peerName,
                                    avatarUrl = it.peerAvatarUrl,
                                    gender = it.peerGender
                                )
                            }
                        if (targetId != currentUser.userId) {
                            val db = com.google.firebase.firestore.FirebaseFirestore.getInstance()
                            val ownerRef = db.collection("users").document(targetId)
                            val visitorRef = ownerRef.collection("visitors").document(currentUser.userId)
                            db.runTransaction { tx ->
                                val owner = tx.get(ownerRef)
                                val prior = tx.get(visitorRef)
                                val visitData = mapOf(
                                    "visitorId" to currentUser.userId,
                                    "visitorName" to currentUser.username,
                                    "visitorAvatarUrl" to currentUser.avatarUrl,
                                    "visitedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                                )
                                if (prior.exists()) {
                                    tx.update(visitorRef, "visitedAt", com.google.firebase.firestore.FieldValue.serverTimestamp())
                                } else {
                                    tx.set(visitorRef, visitData)
                                    tx.update(ownerRef, mapOf(
                                        "totalVisitors" to (owner.getLong("totalVisitors") ?: 0L) + 1L,
                                        "totalVisitorsUpdatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                                    ))
                                }
                            }.addOnFailureListener { error ->
                                android.util.Log.w("VibePlay", "Unable to record profile visit", error)
                            }
                        }
                        viewModel.inspectUser(targetId, fallback) { loaded ->
                            inspectedUser = loaded
                        }
                    }
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavigationRail = maxWidth >= 600.dp
                // Compact layouts: let the editor reclaim space while the keyboard is open.
                val density = LocalDensity.current
                val isImeVisible = WindowInsets.ime.getBottom(density) > 0

                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.systemBars,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        if (showTopLevelNav && !isVoiceRoomScreen && !useNavigationRail && !isImeVisible && !(currentRoute == MainTab.Inbox.route && selectedConversationId != null)) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                tonalElevation = 0.dp
                            ) {
                                mainTabs.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { switchTab(tab) },
                                        icon = {
                                            if (tab == MainTab.Inbox && inboxBadgeCount > 0) {
                                                BadgedBox(badge = { Badge { Text("$inboxBadgeCount") } }) {
                                                    Icon(tab.icon, contentDescription = tab.label)
                                                }
                                            } else {
                                                Icon(tab.icon, contentDescription = tab.label)
                                            }
                                        },
                                        label = { Text(tab.label, maxLines = 1) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = Color(0xFF00C6B2),
                                            selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                            indicatorColor = if (darkTheme) Color(0xFF173D4B) else Color(0xFFDDF5F0),
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        modifier = Modifier.testTag("nav_${tab.route}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .consumeWindowInsets(innerPadding)
                            .imePadding()
                    ) {
                        if (showTopLevelNav && !isVoiceRoomScreen && useNavigationRail) {
                            NavigationRail(modifier = Modifier.fillMaxHeight()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                mainTabs.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { switchTab(tab) },
                                        icon = {
                                            if (tab == MainTab.Inbox && inboxBadgeCount > 0) {
                                                BadgedBox(badge = { Badge { Text("$inboxBadgeCount") } }) {
                                                    Icon(tab.icon, contentDescription = tab.label)
                                                }
                                            } else {
                                                Icon(tab.icon, contentDescription = tab.label)
                                            }
                                        },
                                        label = { Text(tab.label) },
                                        modifier = Modifier.testTag("rail_${tab.route}")
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            NavHost(
                                navController = navController,
                                startDestination = MainTab.Home.route,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                composable(MainTab.Home.route) {
                                    val inviteContext = androidx.compose.ui.platform.LocalContext.current
                                    HomeScreen(
                                        currentUser = currentUser,
                                        roomsState = roomsState,
                                        activeUsers = activeUsers,
                                        topGifterUsers = giftRankings,
                                        recentRoomIds = recentRoomIds,
                                        unreadNotificationCount = unreadNotifications,
                                        blockedUserIds = blockedIds,
                                        followingIds = followingIds,
                                        onOpenRoom = tryOpenRoom,
                                        onCreateRoomClick = { switchTab(MainTab.Rooms) },
                                        onOpenNotifications = { showNotificationsSheet = true },
                                        onOpenGiftRanking = { navController.navigate("gift_rankings") },
                                        onClaimDailyReward = { viewModel.claimDailyReward(currentUser) },
                                        onOpenUserProfile = { target ->
                                            inspectUserById(target.userId)
                                        },
                                        onVerifyPasscode = { r, pin -> viewModel.verifyRoomPasscode(r, pin) },
                                        onOpenGame = { viewModel.showStatus("New games coming soon") },
                                        onOpenShop = { navController.navigate("shop") },
                                        isOfficialAdmin = isOfficialAdmin,
                                        onOpenAdmin = { navController.navigate("admin-events") },
                                        onOpenEvent = { eventId -> navController.navigate("event/$eventId") },
                                        onOpenFamily = { navController.navigate("family_rankings") },
                                        onOpenRelationships = { navController.navigate("bff_space") },
                                        onOpenTasks = { viewModel.showStatus("Tasks are coming soon") },
                                        onOpenVip = { navController.navigate("shop") },
                                        onOpenFriends = { switchTab(MainTab.Explore) },
                                        onOpenInvite = {
                                            val inviteText = "Join me on Yuna! Download the app: https://play.google.com/store/apps/details?id=${inviteContext.packageName}"
                                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, inviteText)
                                            }
                                            inviteContext.startActivity(Intent.createChooser(sendIntent, "Invite friends to Yuna"))
                                        },
                                        onOpenBackpack = { navController.navigate("backpack") }
                                    )
                                }

                                composable("family") {
                                    FamilyScreen(currentUser = currentUser, onBack = { navController.popBackStack() })
                                }

                                composable("family_view/{familyId}") { entry ->
                                    FamilyScreen(
                                        currentUser = currentUser,
                                        onBack = { navController.popBackStack() },
                                        initialFamilyId = entry.arguments?.getString("familyId")
                                    )
                                }

                                composable("family_rankings") {
                                    FamilyRankingScreen(
                                        onBack = { navController.popBackStack() },
                                        onOpenMyFamily = { navController.navigate("family") },
                                        onOpenFamily = { id -> navController.navigate("family_view/$id") }
                                    )
                                }
                                composable("admin-events") {
                                    AdminEventsScreen(
                                        onBack = { navController.popBackStack() },
                                        isOfficialAdmin = isOfficialAdmin
                                    )
                                }

                                composable("event/{eventId}") { entry ->
                                    EventDetailsScreen(
                                        eventId = entry.arguments?.getString("eventId").orEmpty(),
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable("gift_rankings") {
                                    GiftRankingScreen(
                                        users = giftRankings,
                                        onBack = { navController.popBackStack() },
                                        onOpenUserProfile = { target ->
                                            viewModel.inspectUser(target.userId, target) { inspectedUser = it }
                                        }
                                    )
                                }

                                composable("top_gifters") {
                                    TopGiftersScreen(
                                        recipient = currentUser,
                                        transactions = giftHistory,
                                        users = giftRankings,
                                        onBack = { navController.popBackStack() },
                                        onOpenUserProfile = { target ->
                                            viewModel.inspectUser(target.userId, target) { inspectedUser = it }
                                        }
                                    )
                                }

                                composable(MainTab.Explore.route) {
                                    ExploreScreen(
                                        currentUser = currentUser,
                                        roomsState = roomsState,
                                        activeUsers = activeUsers,
                                        followingList = followingList,
                                        blockedUserIds = blockedIds,
                                        onOpenRoom = tryOpenRoom,
                                        onOpenUserProfile = { target ->
                                            viewModel.inspectUser(target.userId, target) { inspectedUser = it }
                                        },
                                        onToggleFollow = { target, currentlyFollowing ->
                                            viewModel.toggleFollow(currentUser, target, currentlyFollowing)
                                        }
                                    )
                                }

                                composable(MainTab.Rooms.route) {
                                    RoomsHubScreen(
                                        currentUser = currentUser,
                                        roomsState = roomsState,
                                        recentRoomIds = recentRoomIds,
                                        followingList = followingList,
                                        hasCreatedRoom = hasCreatedRoom || currentUser.hasCreatedRoom,
                                        createdRoomId = roomCreationLock?.roomId?.ifBlank { currentUser.createdRoomId }
                                            ?: currentUser.createdRoomId,
                                        isCreatingRoom = isCreatingRoom,
                                        onCreateRoom = { title, ann, cat, coverKey, locked, rawPwd ->
                                            viewModel.createVoiceRoom(
                                                host = currentUser,
                                                title = title,
                                                announcement = ann,
                                                category = cat,
                                                coverKey = coverKey,
                                                locked = locked,
                                                rawPassword = rawPwd,
                                                onCreated = { createdRoomId ->
                                                    activeRoomId = createdRoomId
                                                    navController.navigate("room/$createdRoomId") {
                                                        launchSingleTop = true
                                                    }
                                                }
                                            )
                                        },
                                        onOpenRoom = tryOpenRoom
                                    )
                                }

                                composable(MainTab.Inbox.route) {
                                    InboxScreen(
                                        currentUser = currentUser,
                                        onOpenFamilyScreen = { navController.navigate("family") },
                                        conversations = conversations,
                                        activeUsers = activeUsers,
                                        followingList = followingList,
                                        notifications = notifications,
                                        blockedUserIds = blockedIds,
                                        pinnedConversationIds = pinnedConversationIds,
                                        selectedConversationId = selectedConversationId,
                                        onSelectConversation = { selectedConversationId = it },
                                        onOpenConversationWithUser = { peer ->
                                            viewModel.openConversation(currentUser, peer) { convId ->
                                                selectedConversationId = convId
                                            }
                                        },
                                        onCreateGroupChat = { groupName, groupAvatarUrl, members ->
                                            viewModel.createGroupChat(
                                                creator = currentUser,
                                                groupName = groupName,
                                                groupAvatarUrl = groupAvatarUrl,
                                                members = members
                                            ) { convId ->
                                                selectedConversationId = convId
                                            }
                                        },
                                        onAddGroupMembers = { conv, members ->
                                            viewModel.addGroupMembers(conv, currentUser, members)
                                        },
                                        onRemoveGroupMember = { conv, targetUid ->
                                            viewModel.removeGroupMember(conv, currentUser, targetUid)
                                        },
                                        onUpdateGroupDetails = { conv, name, avatar ->
                                            viewModel.updateGroupDetails(conv, name, avatar)
                                        },
                                        onLeaveGroup = { conv ->
                                            viewModel.leaveGroup(conv, currentUser) {
                                                selectedConversationId = null
                                            }
                                        },
                                        onTogglePinConversation = { convId, pin ->
                                            viewModel.togglePinConversation(convId, pin)
                                        },
                                        activeGifts = activeGifts,
                                        onSendGift = { conv, gift, quantity, recipientId ->
                                            viewModel.sendInboxGift(conv, currentUser, gift, quantity, recipientId)
                                        },
                                        observeMessages = { convId -> viewModel.observeDirectMessages(convId) },
                                        loadOlderMessages = { convId, oldest -> viewModel.loadOlderDirectMessages(convId, oldest) },
                                        onSendMessage = { conv, text, imageUri, replyTo, onComplete ->
                                            viewModel.sendDirectMessage(conv, currentUser, text, imageUri, replyTo, onComplete)
                                        },
                                        onSendGifMessage = { conv, url, id, replyTo, onComplete -> viewModel.sendDirectGifMessage(conv, currentUser, url, id, replyTo, onComplete) },
                                        onMarkConversationRead = { viewModel.markConversationRead(it) },
                                        onMarkNotificationRead = { viewModel.markNotificationRead(it) },
                                        onMarkAllNotificationsRead = { viewModel.markAllNotificationsRead(notifications) },
                                        onOpenRoomById = { roomId ->
                                            val target = liveRoomsList.firstOrNull { it.id == roomId }
                                            if (target != null) {
                                                tryOpenRoom(target)
                                            } else {
                                                viewModel.showStatus("That voice room has ended.")
                                            }
                                        },
                                        onOpenUserById = inspectUserById,
                                        onBlockUser = { targetId -> viewModel.toggleBlockUser(targetId, block = true) },
                                        onSubmitReport = { type, id, name, reason, details ->
                                            viewModel.submitReport(currentUser, type, id, name, reason, details)
                                        }
                                    )
                                }

                                composable(MainTab.Profile.route) {
                                    ProfileScreen(
                                        profile = currentUser,
                                        darkTheme = darkTheme,
                                        roomEffectsEnabled = roomEffectsEnabled,
                                        followingList = followingList,
                                        followersList = followersList,
                                        giftHistory = giftHistory,
                                        allUsers = giftRankings,
                                        onOpenTopGifters = { navController.navigate("top_gifters") },
                                        blockedUsers = blockedProfiles,
                                        onToggleDarkTheme = onToggleDarkTheme,
                                        onToggleRoomEffects = { viewModel.setRoomEffects(it) },
                                        onEditProfile = { name, bio, avatar, cover, gender, age, showAge, showGender, showOnline, profileTags, country, onComplete ->
                                            viewModel.updateProfile(name, bio, avatar, cover, gender, age, showAge, showGender, showOnline, profileTags, country, onComplete)
                                        },
                                        onUpgradeVip = { tier -> viewModel.upgradeVip(currentUser, tier) },
                                        onClaimDailyReward = { viewModel.claimDailyReward(currentUser) },
                                        onInspectUserById = inspectUserById,
                                        onCopyVibeId = { vibeId -> viewModel.showStatus("Copied Vibe ID: $vibeId") },
                                        onUnblockUser = { targetId -> viewModel.toggleBlockUser(targetId, block = false) },
                                        onOpenNotifications = { showNotificationsSheet = true },
                                        onSignOut = signOutAction,
                                        onOpenShop = { navController.navigate("shop") },
                                        onOpenRelationships = { navController.navigate("bff_space") },
                                        onOpenRelationshipTag = { _ ->
                                            // Profile relationship cards open the full BFF Space overview,
                                            // not a tag-specific Intimate Space screen.
                                            navController.navigate("bff_space") {
                                                launchSingleTop = true
                                            }
                                        },
                                        onViewAllRelationshipTags = { navController.navigate("bff_tags") },
                                        onOpenCharmLevels = { navController.navigate("charm-levels") },
                                        onOpenAllRooms = { navController.navigate(MainTab.Rooms.route) },
                                        onOpenProfileRoom = tryOpenRoom,
                                        isOfficialAdmin = isOfficialAdmin,
                                        onOpenAdmin = { navController.navigate("admin-events") }
                                    )
                                }

                                composable("charm-levels") {
                                    CharmLevelsScreen(
                                        profile = currentUser,
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable("shop") {
                                    ShopScreen(
                                        profile = currentUser,
                                        onBack = { navController.popBackStack() },
                                        onUpgradeVip = { tier -> viewModel.upgradeVip(currentUser, tier) },
                                        onPurchase = { category, itemId -> viewModel.purchaseShopCosmetic(category, itemId) },
                                        onEquip = { category, itemId -> viewModel.equipShopCosmetic(category, itemId) }
                                    )
                                }

                                composable("backpack") {
                                    BackpackScreen(
                                        profile = currentUser,
                                        onBack = { navController.popBackStack() },
                                        onEquip = { category, itemId -> viewModel.equipShopCosmetic(category, itemId) }
                                    )
                                }

                                composable("bff_space") {
                                    YunaBffSpaceRoute(
                                        userId = uid,
                                        onBack = { navController.popBackStack() },
                                        onOpenRelationshipInvites = { navController.navigate("relationships") }
                                    )
                                }
                                composable("bff_space/tag/{tagId}") { entry ->
                                    YunaBffSpaceRoute(
                                        userId = uid,
                                        onBack = { navController.popBackStack() },
                                        onOpenRelationshipInvites = { navController.navigate("relationships") },
                                        initialSelectedTagId = entry.arguments?.getString("tagId")
                                    )
                                }
                                composable("bff_tags") {
                                    YunaBffSpaceRoute(
                                        userId = uid,
                                        onBack = { navController.popBackStack() },
                                        onOpenRelationshipInvites = { navController.navigate("relationships") },
                                        startOnTagsList = true
                                    )
                                }
                                composable(
                                    route = "bff_profile_tags/{profileUserId}?profileName={profileName}&avatar={avatar}&gender={gender}",
                                    arguments = listOf(
                                        navArgument("profileName") { type = NavType.StringType; defaultValue = "" },
                                        navArgument("avatar") { type = NavType.StringType; defaultValue = "" },
                                        navArgument("gender") { type = NavType.StringType; defaultValue = "" }
                                    )
                                ) { entry ->
                                    val profileUserId = entry.arguments?.getString("profileUserId").orEmpty()
                                    YunaBffSpaceRoute(
                                        userId = profileUserId,
                                        viewerId = uid,
                                        publicProfileName = entry.arguments?.getString("profileName").orEmpty(),
                                        publicProfileAvatarUrl = entry.arguments?.getString("avatar").orEmpty(),
                                        publicProfileGender = entry.arguments?.getString("gender").orEmpty(),
                                        onBack = { navController.popBackStack() },
                                        onOpenRelationshipInvites = { },
                                        startOnTagsList = true
                                    )
                                }
                                composable(
                                    route = "bff_profile/{profileUserId}?profileName={profileName}&avatar={avatar}&gender={gender}",
                                    arguments = listOf(
                                        navArgument("profileName") { type = NavType.StringType; defaultValue = "" },
                                        navArgument("avatar") { type = NavType.StringType; defaultValue = "" },
                                        navArgument("gender") { type = NavType.StringType; defaultValue = "" }
                                    )
                                ) { entry ->
                                    val profileUserId = entry.arguments?.getString("profileUserId").orEmpty()
                                    YunaBffSpaceRoute(
                                        userId = profileUserId,
                                        viewerId = uid,
                                        publicProfileName = entry.arguments?.getString("profileName").orEmpty(),
                                        publicProfileAvatarUrl = entry.arguments?.getString("avatar").orEmpty(),
                                        publicProfileGender = entry.arguments?.getString("gender").orEmpty(),
                                        onBack = { navController.popBackStack() },
                                        onOpenRelationshipInvites = { }
                                    )
                                }

                                composable("relationships") {
                                    RelationshipScreen(
                                        currentUserId = uid,
                                        followingList = followingList,
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable(
                                    route = ROUTE_VOICE_ROOM,
                                    arguments = listOf(navArgument("roomId") { type = NavType.StringType })
                                ) { entry ->
                                    val roomId = entry.arguments?.getString("roomId") ?: return@composable
                                    key(uid, roomId) {
                                        val roomVm: RoomViewModel = viewModel(
                                            key = "room_${uid}_$roomId",
                                            factory = viewModelFactory {
                                                initializer {
                                                    RoomViewModel(
                                                        roomId = roomId,
                                                        currentUserId = uid,
                                                        roomRepository = RoomRepository(appContext)
                                                    )
                                                }
                                            }
                                        )
                                        val followingProfiles = remember(activeUsers, followingList, blockedIds) {
                                            followingList
                                                .filter { it.peerId.isNotBlank() && it.peerId !in blockedIds }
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
                                        SideEffect {
                                                                                        leaveActiveRoomForSwitch = { roomVm.leaveRoom {} }
                                        }
                                        VoiceRoomScreen(
                                            roomViewModel = roomVm,
                                            onMinimizeToPip = {
                                                // Preserve the active room ID before navigating away so the
                                                // floating return-to-room card is always rendered on Home.
                                                val roomIdToKeep = activeRoomId
                                                    ?: currentRoute?.takeIf { it.startsWith("room/") }
                                                        ?.substringAfter("room/")
                                                        ?.takeIf { it.isNotBlank() }
                                                if (!roomIdToKeep.isNullOrBlank()) {
                                                    activeRoomId = roomIdToKeep
                                                }
                                                switchTab(MainTab.Home)
                                            },
                                            currentUser = currentUser,
                                            activeGifts = activeGifts,
                                            blockedUserIds = blockedIds,
                                            followingProfiles = followingProfiles,
                                            followingIds = followingIds,
                                            roomEffectsEnabled = roomEffectsEnabled,
                                            onInviteUserToRoom = { targetId, targetRoom ->
                                                viewModel.inviteFriendToRoom(currentUser, targetId, targetRoom)
                                            },
                                            onOpenUserProfile = inspectUserById,
                                            quickGiftTargetId = roomQuickGiftTargetId,
                                            onQuickGiftHandled = { roomQuickGiftTargetId = null },
                                            onBack = {
                                                RoomMusicPlayback.release()
                                                                                                activeRoomId = null
                                                leaveActiveRoomForSwitch = null
                                                navController.popBackStack()
                                            },
                                            onSubmitReport = { type, id, name, reason, details ->
                                                viewModel.submitReport(currentUser, type, id, name, reason, details)
                                            },
                                            onBlockUser = { targetId -> viewModel.toggleBlockUser(targetId, block = true) },
                                            onUnblockUser = { targetId -> viewModel.toggleBlockUser(targetId, block = false) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                activeRoomId?.takeIf { roomId ->
                    currentRoute?.startsWith("room/") != true && currentRoute != "room/$roomId"
                }?.let { roomId ->
                    val miniRoom = liveRoomsList.firstOrNull { it.id == roomId }
                    Surface(
                        onClick = {
                            navController.navigate("room/$roomId") { launchSingleTop = true }
                        },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 14.dp, bottom = 92.dp)
                            .width(188.dp)
                            .testTag("floating_return_to_room"),
                        shape = RoundedCornerShape(24.dp),
                        color = Color(0xFF24102F),
                        contentColor = Color.White,
                        border = BorderStroke(1.dp, VibeViolet),
                        shadowElevation = 10.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = VibeViolet,
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.GraphicEq, contentDescription = null, modifier = Modifier.size(22.dp))
                                }
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    miniRoom?.title?.ifBlank { "Voice room" } ?: "Voice room",
                                    maxLines = 1,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text("Tap to return", style = MaterialTheme.typography.bodySmall, color = Color(0xFFCDBBD2))
                            }
                        }
                    }
                }
                GlobalGiftAnnouncementTicker(
                    announcement = latestGlobalGiftAnnouncement,
                    onJoinRoom = { roomId ->
                        liveRoomsList.firstOrNull { it.id == roomId }?.let { room ->
                            tryOpenRoom(room)
                        } ?: run {
                            activeRoomId = roomId
                                            navController.navigate("room/$roomId") {
                                launchSingleTop = true
                            }
                        }
                    },
                    modifier = Modifier.align(Alignment.TopStart).fillMaxWidth()
                )
            }

            inspectedUser?.let { target ->
                val isFollowing = followingList.any { it.peerId == target.userId }
                if (isVoiceRoomScreen && !showFullProfileFromRoom) {
                    RoomQuickProfileDialog(
                        targetUser = target,
                        currentUserId = currentUser.userId,
                        isFollowing = isFollowing,
                        onDismiss = {
                            showFullProfileFromRoom = false
                            inspectedUser = null
                            viewModel.clearInspectedUser()
                        },
                        onStartChat = {
                            showFullProfileFromRoom = false
                            inspectedUser = null
                            viewModel.clearInspectedUser()
                            viewModel.openConversation(currentUser, target) { convId ->
                                selectedConversationId = convId
                                switchTab(MainTab.Inbox)
                            }
                        },
                        onSendGift = {
                            showFullProfileFromRoom = false
                            roomQuickGiftTargetId = target.userId
                            inspectedUser = null
                            viewModel.clearInspectedUser()
                        },
                        onAddFriend = { viewModel.toggleFollow(currentUser, target, isFollowing) },
                        onViewFullProfile = {
                            showFullProfileFromRoom = true
                            inspectUserById(target.userId)
                        },
                        onSubmitReport = { reason, details ->
                            viewModel.submitReport(currentUser, "USER", target.userId, target.username, reason, details)
                        }
                    )
                } else {
                    PublicProfileSheet(
                    targetUser = target,
                    liveRooms = liveRoomsList,
                    onJoinUserRoom = { room ->
                        inspectedUser = null
                        viewModel.clearInspectedUser()
                        tryOpenRoom(room)
                    },
                    currentUserId = currentUser.userId,
                    isFollowing = isFollowing,
                    followersList = if (target.userId == currentUser.userId) followersList else emptyList(),
                    followingList = if (target.userId == currentUser.userId) followingList else emptyList(),
                    giftHistory = giftHistory,
                    myHostedRoom = myHostedRoom,
                    onDismiss = {
                        showFullProfileFromRoom = false
                        inspectedUser = null
                        viewModel.clearInspectedUser()
                    },
                    onToggleFollow = { currentlyFollowing -> viewModel.toggleFollow(currentUser, target, currentlyFollowing) },
                    onStartChat = {
                        inspectedUser = null
                        viewModel.clearInspectedUser()
                        viewModel.openConversation(currentUser, target) { convId ->
                            selectedConversationId = convId
                            switchTab(MainTab.Inbox)
                        }
                    },
                    onSendGift = {
                        // Public-profile gifts are sent as Inbox gifts, independent of room presence.
                        inspectedUser = null
                        viewModel.clearInspectedUser()
                        viewModel.openConversation(currentUser, target) { convId ->
                            selectedConversationId = convId
                            switchTab(MainTab.Inbox)
                        }
                    },
                    onInviteToRoom = { hosted ->
                        viewModel.inviteFriendToRoom(currentUser, target.userId, hosted)
                    },
                    onBlockUser = { viewModel.toggleBlockUser(target.userId, block = true) },
                    onInspectUserById = inspectUserById,
                    onOpenRelationshipTag = { tag ->
                        inspectedUser = null
                        viewModel.clearInspectedUser()
                        navController.navigate(
                            "bff_profile/${target.userId}" +
                                "?profileName=${android.net.Uri.encode(target.username)}" +
                                "&avatar=${android.net.Uri.encode(target.avatarUrl)}" +
                                "&gender=${android.net.Uri.encode(target.gender)}"
                        )
                    },
                    onViewAllRelationshipTags = {
                        inspectedUser = null
                        viewModel.clearInspectedUser()
                        navController.navigate(
                            "bff_profile_tags/${target.userId}" +
                                "?profileName=${android.net.Uri.encode(target.username)}" +
                                "&avatar=${android.net.Uri.encode(target.avatarUrl)}" +
                                "&gender=${android.net.Uri.encode(target.gender)}"
                        )
                    },
                    onSubmitReport = { reason, details ->
                        viewModel.submitReport(currentUser, "USER", target.userId, target.username, reason, details)
                    }
                    )
                }
            }

            if (showNotificationsSheet) {
                NotificationsCenterSheet(
                    currentUserId = currentUser.userId,
                    notifications = notifications,
                    onMarkRead = { viewModel.markNotificationRead(it) },
                    onMarkAllRead = { viewModel.markAllNotificationsRead(notifications) },
                    onOpenRoomById = { roomId ->
                        showNotificationsSheet = false
                        val target = liveRoomsList.firstOrNull { it.id == roomId }
                        if (target != null) {
                            tryOpenRoom(target)
                        } else {
                            viewModel.showStatus("That voice room has ended.")
                        }
                    },
                    onOpenConversationById = { convId ->
                        showNotificationsSheet = false
                        selectedConversationId = convId
                        switchTab(MainTab.Inbox)
                    },
                    onOpenUserById = { targetId ->
                        showNotificationsSheet = false
                        inspectUserById(targetId)
                    },
                    onDismiss = { showNotificationsSheet = false }
                )
            }

            if (showNewcomerWelcome && !isVoiceRoomScreen) {
                AlertDialog(
                    onDismissRequest = { },
                    title = { Text("Congratulations!") },
                    text = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Image(
                                painter = painterResource(R.drawable.newcomer_frame_1),
                                contentDescription = "Newcomer animated frame preview",
                                modifier = Modifier.size(164.dp)
                            )
                            Text(
                                "You received a FREE Newcomer frame! It has been added to your profile and equipped automatically for 7 days.",
                                textAlign = TextAlign.Center
                            )
                        }
                    },
                    confirmButton = {
                        Button(onClick = {
                            showNewcomerWelcome = false
                            scope.launch {
                                runCatching {
                                    com.google.firebase.functions.FirebaseFunctions
                                        .getInstance("asia-south1")
                                        .getHttpsCallable("markNewcomerFrameWelcomeSeen")
                                        .call().await()
                                }.onFailure {
                                    android.util.Log.w("NewcomerFrame", "Could not mark welcome popup as seen.", it)
                                }
                            }
                        }) { Text("Okay") }
                    }
                )
            }

            if (showDailyRewardDialog && !isVoiceRoomScreen) {
                DailyLoginRewardDialog(
                    onClaim = { onResult ->
                        viewModel.claimDailyReward(currentUser, onResult)
                    },
                    onClaimed = { coins ->
                        showDailyRewardDialog = false
                        claimedDailyRewardCoins = coins
                    },
                    onClose = {
                        dismissedDailyRewardDate = todayIst
                        showDailyRewardDialog = false
                    },
                    activeRewardDay = activeDailyRewardDay
                )
            }

            claimedDailyRewardCoins?.let { coins ->
                DailyRewardClaimedDialog(coins = coins, onDismiss = { claimedDailyRewardCoins = null })
            }

            passwordPromptRoom?.let { targetRoom ->
                AlertDialog(
                    onDismissRequest = { passwordPromptRoom = null },
                    title = { Text("Enter Room Passcode") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "\"${targetRoom.title}\" is password-protected by ${targetRoom.hostName}.",
                                style = MaterialTheme.typography.bodySmall
                            )
                            OutlinedTextField(
                                value = enteredPin,
                                onValueChange = { enteredPin = it; pinError = null },
                                label = { Text("Room Passcode") },
                                singleLine = true,
                                isError = pinError != null,
                                modifier = Modifier.fillMaxWidth()
                            )
                            pinError?.let {
                                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    },
                    confirmButton = {
                        Button(onClick = {
                            if (viewModel.verifyRoomPasscode(targetRoom, enteredPin)) {
                                passwordPromptRoom = null
                                openRoomDirect(targetRoom)
                            } else {
                                pinError = "Incorrect passcode. Try again."
                            }
                        }) {
                            Text("Join Room")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { passwordPromptRoom = null }) { Text("Cancel") }
                    }
                )
            }
        }
    }
}

@Composable
private fun GlobalGiftAnnouncementTicker(
    announcement: GlobalGiftAnnouncement?,
    onJoinRoom: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var displayed by remember { mutableStateOf<GlobalGiftAnnouncement?>(null) }
    var lastId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(announcement?.id) {
        val item = announcement ?: return@LaunchedEffect
        val fresh = item.createdAt?.seconds?.let { it >= (System.currentTimeMillis() / 1000L) - 30L } == true
        if (lastId == null) {
            lastId = item.id
            if (fresh) {
                displayed = item
                delay(9_500L)
                if (displayed?.id == item.id) displayed = null
            }
        } else if (item.id != lastId) {
            lastId = item.id
            displayed = item
            delay(9_500L)
            if (displayed?.id == item.id) displayed = null
        }
    }
    BoxWithConstraints(modifier = modifier) {
        val item = displayed
        val x by animateDpAsState(if (item == null) maxWidth else -maxWidth, tween(9_000), label = "gift_ticker")
        if (item != null) {
            Surface(
                modifier = Modifier.align(Alignment.TopStart).padding(top = 8.dp).offset(x = x)
                    .fillMaxWidth(0.96f).height(54.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, VibeGold.copy(alpha = 0.85f), RoundedCornerShape(10.dp)),
                color = androidx.compose.ui.graphics.Color(0xE91A1428),
                shape = RoundedCornerShape(10.dp), shadowElevation = 8.dp
            ) {
                Box(
                    modifier = Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(
                        VibeViolet.copy(alpha = 0.92f),
                        androidx.compose.ui.graphics.Color(0xEE241A38),
                        VibeGold.copy(alpha = 0.30f)
                    ))).padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "★ ${item.senderName} sent ${item.giftName} to ${item.recipientName} • ${item.totalCoins} Coins • Go to see",
                            modifier = Modifier.weight(1f),
                            color = androidx.compose.ui.graphics.Color.White,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 2,
                            textAlign = TextAlign.Start
                        )
                        Button(
                            onClick = { onJoinRoom(item.roomId) },
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.height(36.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VibeGold,
                                contentColor = androidx.compose.ui.graphics.Color(0xFF1A1428)
                            )
                        ) {
                            Text("Join", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountRestrictedScreen(
    status: String,
    onSignOut: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, VibeCoral.copy(alpha = 0.5f)),
            modifier = Modifier.widthIn(max = 460.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Shield,
                    contentDescription = null,
                    tint = VibeCoral,
                    modifier = Modifier.size(48.dp)
                )
                Text(
                    text = if (status == "BANNED") "Account Banned" else "Account Suspended",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Your VibePlay account is currently $status due to community moderation guidelines. Please contact support or sign out.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onSignOut,
                    colors = ButtonDefaults.buttonColors(containerColor = VibeViolet),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("restricted_logout_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Sign Out", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}


/**
 * A short, original four-note rising bell chime for a successful daily reward claim.
 * Synthesized locally so the app does not depend on a network sound or a missing asset.
 */
private fun previousIstDateKey(): String {
    val calendar = Calendar.getInstance(TimeZone.getTimeZone("Asia/Kolkata"))
    calendar.add(Calendar.DAY_OF_YEAR, -1)
    return SimpleDateFormat("yyyy-MM-dd", Locale.US)
        .apply { timeZone = TimeZone.getTimeZone("Asia/Kolkata") }
        .format(calendar.time)
}

private fun currentIstDateKey(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US)
        .apply { timeZone = TimeZone.getTimeZone("Asia/Kolkata") }
        .format(Date())

private suspend fun playRewardClaimSound(context: Context) {
    val sampleRate = 44_100
    val noteFrequencies = doubleArrayOf(784.0, 988.0, 1_174.0, 1_568.0)
    val noteDurationSeconds = 0.14
    val gapSeconds = 0.025
    val noteSamples = (sampleRate * noteDurationSeconds).toInt()
    val gapSamples = (sampleRate * gapSeconds).toInt()
    val pcm = ShortArray(noteFrequencies.size * (noteSamples + gapSamples))

    noteFrequencies.forEachIndexed { noteIndex, frequency ->
        val start = noteIndex * (noteSamples + gapSamples)
        for (sampleIndex in 0 until noteSamples) {
            val time = sampleIndex.toDouble() / sampleRate
            val envelope = exp(-5.5 * sampleIndex / noteSamples.toDouble())
            val fundamental = sin(2.0 * PI * frequency * time)
            val harmonic = sin(4.0 * PI * frequency * time)
            val value = (fundamental * 0.72 + harmonic * 0.28) * envelope * 0.48
            pcm[start + sampleIndex] = (value * Short.MAX_VALUE)
                .toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    val audioTrack = AudioTrack.Builder()
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .setAudioFormat(
            AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(sampleRate)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()
        )
        .setTransferMode(AudioTrack.MODE_STATIC)
        .setBufferSizeInBytes(pcm.size * 2)
        .build()

    try {
        val written = audioTrack.write(pcm, 0, pcm.size, AudioTrack.WRITE_BLOCKING)
        if (written > 0) {
            audioTrack.play()
            kotlinx.coroutines.delay((pcm.size * 1_000L / sampleRate) + 80L)
        }
    } finally {
        audioTrack.release()
    }
}
