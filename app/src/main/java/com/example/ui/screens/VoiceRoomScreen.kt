package com.example.ui.screens

import com.example.R

import android.Manifest
import android.net.Uri
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex

import androidx.compose.ui.graphics.drawscope.rotate
import java.nio.ByteBuffer
import kotlin.math.roundToLong
import java.security.MessageDigest
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.ListenerRegistration
import com.example.data.agora.VoiceConnectionState
import com.example.data.model.CharmProgression
import com.example.data.model.PkScoring
import com.example.data.model.PartnerSeatState
import com.example.data.model.GiftBurstEvent
import com.example.data.model.GiftBurstTarget
import com.example.data.model.GiftCatalogItem
import com.example.data.model.GiftTransaction
import com.example.data.model.RoomLevelProgression
import com.example.data.model.RoomListener
import com.example.data.model.RoomMessage
import com.example.data.model.RoomMusicState
import com.example.data.model.RoomOnlineMember
import com.example.data.model.SpeakerRequest
import com.example.data.model.UserProfile
import com.example.data.model.VoiceRoom
import com.example.data.model.VoiceSeat
import com.example.data.model.VoiceStage
import com.example.ui.components.ChatBubbleCornerSparkle
import com.example.ui.components.ChatBubbleCornerMotion
import com.example.ui.components.GiftBurstOverlay
import com.example.ui.components.GiftCatalogArtwork
import com.example.ui.components.FamilyTaillight
import com.example.ui.components.ReportUserOrRoomDialog
import com.example.ui.components.VibeAvatar
import com.example.ui.components.VibeCoinIcon
import com.example.ui.components.VipMiniBadge
import com.example.ui.components.LevelBadge
import com.example.ui.components.VipShiningNameText
import com.example.ui.components.VipEntranceOverlay
import com.example.ui.components.coverDrawableRes
import com.example.ui.components.RoomCoverImage
import com.example.ui.state.RoomViewModel
import com.example.ui.theme.VibeCoral
import com.example.ui.theme.VibeCyan
import com.example.ui.theme.VibeEmerald
import com.example.ui.theme.VibeGold
import com.example.ui.theme.VibePink
import com.example.ui.theme.VibeViolet
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import com.google.firebase.Timestamp
import java.util.Calendar
import java.util.TimeZone

@Composable
fun VoiceRoomScreen(
    roomViewModel: RoomViewModel,
    currentUser: UserProfile,
    activeGifts: List<GiftCatalogItem>,
    blockedUserIds: List<String>,
    followingProfiles: List<UserProfile> = emptyList(),
    followingIds: Set<String> = emptySet(),
    roomEffectsEnabled: Boolean = true,
    onInviteUserToRoom: (userId: String, room: VoiceRoom) -> Unit = { _, _ -> },
    onOpenUserProfile: ((String) -> Unit)? = null,
    quickGiftTargetId: String? = null,
    onQuickGiftHandled: () -> Unit = {},
    onMinimizeToPip: () -> Unit = {},
    onBack: () -> Unit,
    onSubmitReport: (targetType: String, targetId: String, targetName: String, reason: String, details: String) -> Unit,
    onBlockUser: (String) -> Unit,
    onUnblockUser: (String) -> Unit = {},
    onUnblockRoomMember: (String) -> Unit = {}
) {
    val room by roomViewModel.room.collectAsStateWithLifecycle()
    val stage by roomViewModel.voiceStage.collectAsStateWithLifecycle()
    val messages by roomViewModel.messages.collectAsStateWithLifecycle()
    val roomGiftTransactions by roomViewModel.roomGiftTransactions.collectAsStateWithLifecycle()
    val listeners by roomViewModel.listeners.collectAsStateWithLifecycle()
    val onlineUsers by roomViewModel.onlineUsers.collectAsStateWithLifecycle()
    val mySeatInvitation by roomViewModel.mySeatInvitation.collectAsStateWithLifecycle()
    val voiceConnection by roomViewModel.voiceConnectionState.collectAsStateWithLifecycle()
    val activeSpeakerUids by roomViewModel.activeSpeakerUids.collectAsStateWithLifecycle()
    val giftBurst by roomViewModel.giftBurst.collectAsStateWithLifecycle()
    val vipEntrance by roomViewModel.vipEntrance.collectAsStateWithLifecycle()
    val roomError by roomViewModel.roomError.collectAsStateWithLifecycle()
    val roomMusic by roomViewModel.roomMusic.collectAsStateWithLifecycle()
    val partnerSeat by roomViewModel.partnerSeat.collectAsStateWithLifecycle()
    val roomSessionRemoved by roomViewModel.roomSessionRemoved.collectAsStateWithLifecycle()

    LaunchedEffect(roomSessionRemoved) {
        if (roomSessionRemoved) {
            RoomMusicPlayback.release()
            onBack()
        }
    }

    BackHandler {
        onMinimizeToPip()
    }

    LaunchedEffect(activeGifts) {
        roomViewModel.updateGiftsCatalog(activeGifts)
    }

    LaunchedEffect(room?.id, room?.status) {
        val loaded = room
        if (loaded != null) {
            roomViewModel.onRoomLoaded(loaded, currentUser)
            if (loaded.status == "ENDED") {
                RoomMusicPlayback.release()
                onBack()
            }
        }
    }

    val currentRoom = room
    val currentStage = stage
    if (currentRoom == null || currentStage == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    VoiceRoomStageContent(
        currentRoom = currentRoom,
        currentStage = currentStage,
        partnerSeat = partnerSeat,
        currentUser = currentUser,
        messages = messages,
        giftTransactions = roomGiftTransactions,
        listeners = listeners,
        onlineUsers = onlineUsers,
        voiceConnection = voiceConnection,
        activeSpeakerUids = activeSpeakerUids,
        giftBurst = giftBurst,
        vipEntrance = vipEntrance,
        roomEffectsEnabled = roomEffectsEnabled,
        roomError = roomError,
        roomMusic = roomMusic,
        onUpdateRoomMusic = { trackId, status, positionMs, queueTrackIds ->
            roomViewModel.updateRoomMusic(trackId, status, positionMs, queueTrackIds)
        },
        onUpdateRoomMusicLoop = { loopOne, positionMs -> roomViewModel.updateRoomMusicLoop(loopOne, positionMs) },
        onAddTrackToQueue = { trackId, title, artist, contentType -> roomViewModel.addTrackToRoomMusicQueue(trackId, title, artist, contentType) },
        onEnqueueTrackToQueue = { trackId, title, artist, contentType -> roomViewModel.enqueueTrackToRoomMusicQueue(trackId, title, artist, contentType) },
        onAdvanceRoomMusicQueue = { trackId -> roomViewModel.advanceRoomMusicQueue(trackId) },
        onClearError = { roomViewModel.clearError() },
        activeGifts = activeGifts,
        blockedUserIds = blockedUserIds,
        followingProfiles = followingProfiles,
        followingIds = followingIds,
        onInviteUserToRoom = onInviteUserToRoom,
        onOpenUserProfile = onOpenUserProfile,
        quickGiftTargetId = quickGiftTargetId,
        onQuickGiftHandled = onQuickGiftHandled,
        onMinimizeToPip = onMinimizeToPip,
        onBack = onBack,
        onLeaveRoom = {
            roomViewModel.leaveRoom {
                RoomMusicPlayback.release()
                onBack()
            }
        },
        onSendRoomMessage = { text -> roomViewModel.sendRoomMessage(currentUser, text) },
        onSendRoomEmoji = { targetUserId, emojiId -> roomViewModel.sendRoomEmoji(currentUser, targetUserId, emojiId) },
        onToggleSeatMute = { seat -> roomViewModel.toggleSeatMute(seat) },
        onEnableMicrophone = { roomViewModel.enableMicrophone() },
        onToggleSeatLock = { seat, locked -> roomViewModel.toggleSeatLock(seat, locked) },
        onMuteAllSpeakers = { roomViewModel.muteAllSpeakers() },
        onJoinSpeakerSeat = { seatIndex -> roomViewModel.joinSpeakerSeat(currentRoom, seatIndex, currentUser) },
        onJoinPartnerSeat = { roomViewModel.joinPartnerSeat(currentRoom, currentUser) },
        onLeavePartnerSeat = { roomViewModel.leavePartnerSeat(currentUser) },
        onModeratePartnerSeat = { muted, remove -> roomViewModel.moderatePartnerSeat(muted, remove) },
        mySeatInvitation = mySeatInvitation,
        onAcceptSeatInvitation = { req -> roomViewModel.respondToSeatInvitation(req, true) },
        onRejectSeatInvitation = { req -> roomViewModel.respondToSeatInvitation(req, false) },
        onClearGiftBurst = { roomViewModel.clearGiftBurst() },
        onClearVipEntrance = { roomViewModel.clearVipEntrance() },
        onSendGift = { recId, recName, gift, qty ->
            roomViewModel.sendGift(currentUser, recId, recName, gift, qty)
        },
        onUpdateRoomSettings = { t, ann, cat, cover, keepCustom, backgroundKey, lock, pwd ->
            roomViewModel.updateRoomSettings(t, ann, cat, cover, keepCustom, backgroundKey, lock, pwd)
        },
        onUploadRoomCover = { uri -> roomViewModel.uploadRoomCover(uri) },
        onUploadRoomAvatar = { uri -> roomViewModel.uploadRoomAvatar(uri) },
        onTransferOwnership = { targetSeat ->
            roomViewModel.transferOwnership(currentRoom, targetSeat)
        },
        onPromoteOrDemoteAdmin = { targetUserId, targetUsername, promote ->
            roomViewModel.promoteOrDemoteAdmin(targetUserId, targetUsername, promote)
        },
        onEndRoom = {
            roomViewModel.endRoom {
                RoomMusicPlayback.release()
                onBack()
            }
        },
        onHostAssignUserToSeat = { seatIndex, targetUserId, username, avatarUrl, vipLevel, gender ->
            roomViewModel.hostAssignUserToSeat(
                room = currentRoom,
                seatIndex = seatIndex,
                userId = targetUserId,
                username = username,
                avatarUrl = avatarUrl,
                vipLevel = vipLevel,
                gender = gender
            )
        },
        onVacateSpeakerSeat = { seatIndex ->
            roomViewModel.vacateSpeakerSeat(seatIndex, currentUser)
        },
        onHostRemoveSpeaker = { seatIndex ->
            roomViewModel.hostRemoveSpeaker(seatIndex)
        },
        onSubmitReport = onSubmitReport,
        onBlockUser = onBlockUser,
        onUnblockUser = onUnblockUser,
        onKickMember = { targetId -> roomViewModel.kickRoomMember(targetId) },
        onUnblockRoomMember = { targetId -> roomViewModel.unblockRoomMember(targetId) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun VoiceRoomStageContent(
    currentRoom: VoiceRoom,
    currentStage: VoiceStage,
    partnerSeat: PartnerSeatState? = null,
    currentUser: UserProfile,
    messages: List<RoomMessage>,
    giftTransactions: List<GiftTransaction> = emptyList(),
    listeners: List<RoomListener>,
    onlineUsers: List<RoomOnlineMember> = emptyList(),
    voiceConnection: VoiceConnectionState,
    activeSpeakerUids: Set<Int> = emptySet(),
    giftBurst: GiftBurstEvent?,
    vipEntrance: UserProfile? = null,
    roomEffectsEnabled: Boolean = true,
    roomError: String?,
    roomMusic: RoomMusicState? = null,
    onUpdateRoomMusic: (trackId: String, status: String, positionMs: Long, queueTrackIds: List<String>) -> Unit = { _, _, _, _ -> },
    onUpdateRoomMusicLoop: (loopOne: Boolean, positionMs: Long) -> Unit = { _, _ -> },
    onAddTrackToQueue: suspend (trackId: String, title: String, artist: String, contentType: String) -> Result<Unit> = { _, _, _, _ -> Result.success(Unit) },
    onEnqueueTrackToQueue: suspend (trackId: String, title: String, artist: String, contentType: String) -> Result<Unit> = { _, _, _, _ -> Result.success(Unit) },
    onAdvanceRoomMusicQueue: (expectedTrackId: String) -> Unit = {},
    onClearError: () -> Unit,
    activeGifts: List<GiftCatalogItem>,
    blockedUserIds: List<String>,
    followingProfiles: List<UserProfile> = emptyList(),
    followingIds: Set<String> = emptySet(),
    onInviteUserToRoom: (userId: String, room: VoiceRoom) -> Unit = { _, _ -> },
    onOpenUserProfile: ((String) -> Unit)? = null,
    quickGiftTargetId: String? = null,
    onQuickGiftHandled: () -> Unit = {},
    onMinimizeToPip: () -> Unit = {},
    onBack: () -> Unit,
    onLeaveRoom: () -> Unit,
    onSendRoomMessage: (String) -> Unit,
    onSendRoomEmoji: (targetSeatUserId: String, emojiId: String) -> Unit = { _, _ -> },
    onToggleSeatMute: (VoiceSeat) -> Unit,
    onEnableMicrophone: () -> Unit,
    onToggleSeatLock: (VoiceSeat, Boolean) -> Unit = { _, _ -> },
    onMuteAllSpeakers: () -> Unit = {},
    onJoinSpeakerSeat: (seatIndex: Int) -> Unit,
    onJoinPartnerSeat: () -> Unit = {},
    onLeavePartnerSeat: () -> Unit = {},
    onModeratePartnerSeat: (muted: Boolean?, remove: Boolean) -> Unit = { _, _ -> },
    mySeatInvitation: SpeakerRequest? = null,
    onAcceptSeatInvitation: (SpeakerRequest) -> Unit = {},
    onRejectSeatInvitation: (SpeakerRequest) -> Unit = {},
    onClearGiftBurst: () -> Unit,
    onClearVipEntrance: () -> Unit = {},
    onSendGift: (recipientId: String, recipientName: String, gift: GiftCatalogItem, quantity: Long) -> Unit,
    onUpdateRoomSettings: (title: String, announcement: String, category: String, coverKey: String, keepCustomCover: Boolean, backgroundKey: String, locked: Boolean, passcode: String?) -> Unit,
    onUploadRoomCover: (Uri) -> Unit,
    onUploadRoomAvatar: (Uri) -> Unit = {},
    onTransferOwnership: (VoiceSeat) -> Unit,
    onPromoteOrDemoteAdmin: (userId: String, username: String, promote: Boolean) -> Unit = { _, _, _ -> },
    onEndRoom: () -> Unit,
    onHostAssignUserToSeat: (seatIndex: Int, userId: String, username: String, avatarUrl: String, vipLevel: Long, gender: String) -> Unit,
    onVacateSpeakerSeat: (seatIndex: Int) -> Unit,
    onHostRemoveSpeaker: (seatIndex: Int) -> Unit,
    onSubmitReport: (targetType: String, targetId: String, targetName: String, reason: String, details: String) -> Unit,
    onBlockUser: (String) -> Unit,
    onUnblockUser: (String) -> Unit = {},
    onKickMember: (String) -> Unit = {},
    onUnblockRoomMember: (String) -> Unit = {}
) {
    var showPkRanking by remember { mutableStateOf(false) }
    var showRoomExitSheet by remember { mutableStateOf(false) }
    BackHandler { showRoomExitSheet = true }
    var pkVictoryResult by remember { mutableStateOf<PkVictoryResult?>(null) }
    var pkVictoryDismissedAt by remember { mutableStateOf<Long?>(null) }
    var pkClockNow by remember { mutableStateOf(System.currentTimeMillis()) }
    val roomEnteredAtMillis = remember(currentRoom.id) { System.currentTimeMillis() }
    LaunchedEffect(currentRoom.pkEnabled, currentRoom.pkStartedAt, currentRoom.pkDurationMinutes) {
        while (currentRoom.pkEnabled) {
            pkClockNow = System.currentTimeMillis()
            delay(1000L)
        }
    }
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val chatInputFocusRequester = remember { FocusRequester() }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val chatListState = rememberLazyListState()
    val visibleMessages = messages.filter { it.type != "EMOJI" && it.senderId !in blockedUserIds }
    val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val roomGiftCoinsFromLedger = remember(currentRoom.id, giftTransactions) {
        giftTransactions.filter { it.roomId == currentRoom.id }.sumOf { it.coinCost.coerceAtLeast(0L) }
    }
    // Prefer the server aggregate, while the ledger remains a safe fallback during
    // trigger propagation or when opening a legacy room before its first backfill.
    val roomGiftCoins = maxOf(currentRoom.roomGiftCoinsTotal, roomGiftCoinsFromLedger)
    val roomExp = maxOf(
        currentRoom.roomExpTotal,
        RoomLevelProgression.expFromGiftCoins(roomGiftCoins)
    )
    val roomLevel = maxOf(
        currentRoom.roomLevel.coerceIn(1L, RoomLevelProgression.MAX_LEVEL),
        RoomLevelProgression.levelForExp(roomExp)
    )
    val roomExpIntoLevel = RoomLevelProgression.expIntoLevel(roomExp)
    val roomExpToNextLevel = RoomLevelProgression.expForNextLevel(roomExp)

    // Partner Seat is observed only from rooms/{roomId}/partner_seat/current.

    var chatInput by remember { mutableStateOf("") }
    var isChatInputFocused by remember { mutableStateOf(false) }
    var showGiftSheet by remember { mutableStateOf(false) }
    var comboGift by remember(currentRoom.id) { mutableStateOf<Triple<String, String, GiftCatalogItem>?>(null) }
    var comboCount by remember(currentRoom.id) { mutableStateOf(0) }
    var comboTimerToken by remember(currentRoom.id) { mutableStateOf(0) }
    val comboCountdown = remember(comboTimerToken) { Animatable(0f) }
    val density = LocalDensity.current
    LaunchedEffect(comboTimerToken) {
        if (comboTimerToken > 0) {
            comboCountdown.snapTo(0f)
            comboCountdown.animateTo(1f, animationSpec = tween(4_000, easing = LinearEasing))
            comboGift = null
            comboCount = 0
        }
    }
    var showEmojiPicker by remember { mutableStateOf(false) }
    var localSeatEmojiTargetId by remember { mutableStateOf("") }
    var localSeatEmojiId by remember { mutableStateOf("") }
    var localSeatEmojiEventId by remember { mutableStateOf("") }
    var giftIntroFinishedFor by remember { mutableStateOf("") }
    var giftShowcaseFor by remember { mutableStateOf("") }
    val seatAvatarCenters = remember { mutableStateMapOf<String, Offset>() }
    var comboButtonCenter by remember { mutableStateOf(Offset.Zero) }
    var roomRootBounds by remember { mutableStateOf(Offset.Zero) }
    var giftFlightStart by remember { mutableStateOf(Offset.Zero) }
    var giftFlightTargets by remember { mutableStateOf<Map<String, Offset>>(emptyMap()) }
    var giftFlightTargetStartProgress by remember { mutableStateOf<Map<String, Float>>(emptyMap()) }
    var giftFlightEnd by remember { mutableStateOf(Offset.Zero) }
    var giftFlightCenter by remember { mutableStateOf(Offset.Zero) }
    var giftFlightRunning by remember { mutableStateOf(false) }
    val giftFlightProgress = remember { Animatable(0f) }
    val animatedRoomGiftIds = remember {
        setOf(
            "gift_kiss_you", "gift_royal_garden", "gift_couple_kiss", "gift_royal_ride",
            "gift_sakura_moon", "gift_blue_sakura_kiss", "gift_royal_romance",
            "gift_neon_car", "gift_ocean_mermaid", "gift_royal_cruise", "gift_eternal_trinity",
            "gift_sunset_love", "gift_royal_vows", "gift_enchanted_heart",
            "gift_sunlit_dream", "gift_prism_muse"
        )
    }
    LaunchedEffect(giftBurst?.id) {
        val activeGift = giftBurst
        // Stop the previous batch immediately. While the next batch is waiting
        // for measured seat positions, never render its artwork on stale coordinates.
        giftFlightRunning = false
        giftIntroFinishedFor = ""
        giftFlightTargets = emptyMap()
        giftFlightTargetStartProgress = emptyMap()
        giftFlightProgress.snapTo(0f)
        if (activeGift != null) {
            // Resolve seat membership separately from measured positions: the owner
            // keeps the permanent Host seat while offline, so their DP remains a valid target.
            val targets = activeGift.batchTargets.ifEmpty {
                listOf(GiftBurstTarget(activeGift.recipientId, activeGift.recipientName, activeGift.giftId, activeGift.quantity))
            }
            val senderCurrentlySeated = currentRoom.effectiveOwnerId == activeGift.senderId ||
                currentStage.hostSeat.occupantId == activeGift.senderId ||
                currentStage.speakerSeats.any { it.occupantId == activeGift.senderId } ||
                partnerSeat?.occupantId == activeGift.senderId
            var senderPoint = seatAvatarCenters[activeGift.senderId]
            fun missingTargetSeat(): Boolean = targets.any { target ->
                seatAvatarCenters[target.recipientId] == null
            }
            var attempts = 0
            while (attempts < 30 && giftBurst?.id == activeGift.id &&
                ((senderCurrentlySeated && senderPoint == null) || missingTargetSeat() ||
                    (!senderCurrentlySeated && comboButtonCenter == Offset.Zero))) {
                delay(100L)
                senderPoint = seatAvatarCenters[activeGift.senderId]
                attempts++
            }
            if (giftBurst?.id != activeGift.id) {
                giftFlightRunning = false
            } else if (missingTargetSeat() ||
                (!senderCurrentlySeated && comboButtonCenter == Offset.Zero)) {
                // A recipient must have a measured occupied-seat avatar, and an off-seat
                // sender must have the real combo-button position. Never guess screen coordinates.
                giftFlightRunning = false
                onClearGiftBurst()
            } else {
                // Seated senders launch from their DP; off-seat senders use the existing combo control.
                val actualSenderPoint = senderPoint.takeIf { senderCurrentlySeated }
                giftFlightStart = actualSenderPoint ?: comboButtonCenter
                // Freeze every occupied recipient avatar centre for this flight.
                // Layout changes during animation must not move the destination.
                val measuredTargets = targets.mapNotNull { target ->
                    seatAvatarCenters[target.recipientId]?.let { target.recipientId to it }
                }.toMap()
                if (measuredTargets.size != targets.size) {
                    giftFlightRunning = false
                    onClearGiftBurst()
                } else {
                    giftFlightTargets = measuredTargets
                    giftFlightTargetStartProgress = measuredTargets.keys.associateWith { 0f }
                    giftFlightCenter = Offset(roomRootBounds.x / 2f, roomRootBounds.y / 2f)
                    giftFlightProgress.snapTo(0f)
                    giftFlightRunning = true
                    // Keep the centre showcase readable before the fan-out begins.
                    giftFlightProgress.animateTo(1f, animationSpec = tween(900, easing = FastOutSlowInEasing))
                    if (giftBurst?.id == activeGift.id) delay(450L)
                    if (giftBurst?.id == activeGift.id) {
                        giftFlightProgress.animateTo(2f, animationSpec = tween(1_100, easing = FastOutSlowInEasing))
                    }
                    giftFlightRunning = false
                    if (giftBurst?.id == activeGift.id) {
                        if (activeGift.giftId in animatedRoomGiftIds) giftIntroFinishedFor = activeGift.id
                        else onClearGiftBurst()
                    }
                }
            }
        }
    }
    // Same-sender gifts can be appended to the active batch while its
    // centre showcase is already running. Resolve those newly added seat
    // centres independently without restarting the showcase animation.
    LaunchedEffect(giftBurst?.id, giftBurst?.batchTargets) {
        val activeId = giftBurst?.id ?: return@LaunchedEffect
        val targetsAtUpdate = giftBurst?.batchTargets.orEmpty()
        if (targetsAtUpdate.isEmpty()) return@LaunchedEffect
        var attempts = 0
        while (attempts < 30 && giftBurst?.id == activeId && !giftFlightRunning) {
            delay(50L)
            attempts++
        }
        if (giftBurst?.id != activeId || !giftFlightRunning) return@LaunchedEffect

        val missingIds = targetsAtUpdate.map { it.recipientId }.distinct()
            .filterNot { it in giftFlightTargets }
        if (missingIds.isEmpty()) return@LaunchedEffect

        attempts = 0
        while (attempts < 30 && giftBurst?.id == activeId &&
            missingIds.any { seatAvatarCenters[it] == null }) {
            delay(50L)
            attempts++
        }
        if (giftBurst?.id != activeId) return@LaunchedEffect

        val newlyMeasured = missingIds.mapNotNull { recipientId ->
            seatAvatarCenters[recipientId]?.let { recipientId to it }
        }.toMap()
        if (newlyMeasured.isNotEmpty()) {
            val currentProgress = giftFlightProgress.value
            val fanOutProgress = if (currentProgress > 1f) (currentProgress - 1f).coerceIn(0f, 0.98f) else 0f
            giftFlightTargets = giftFlightTargets + newlyMeasured
            giftFlightTargetStartProgress = giftFlightTargetStartProgress +
                newlyMeasured.keys.associateWith { fanOutProgress }
        }
    }
    LaunchedEffect(localSeatEmojiEventId) {
        val eventId = localSeatEmojiEventId
        if (eventId.isNotBlank()) {
            delay(2600L)
            if (localSeatEmojiEventId == eventId) {
                localSeatEmojiTargetId = ""
                localSeatEmojiId = ""
                localSeatEmojiEventId = ""
            }
        }
    }
    var preselectedGiftRecipientId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(quickGiftTargetId) {
        if (!quickGiftTargetId.isNullOrBlank()) {
            preselectedGiftRecipientId = quickGiftTargetId
            showGiftSheet = true
            onQuickGiftHandled()
        }
    }
    var showHostSettings by remember { mutableStateOf(false) }
    var showRoomMusic by remember { mutableStateOf(false) }
    var showRoomControlMenu by remember { mutableStateOf(false) }
    var showPkControls by remember { mutableStateOf(false) }
    var showOnlineMembers by remember { mutableStateOf(false) }
    var showRoomInfo by remember { mutableStateOf(false) }
    var showRoomBlocklist by remember { mutableStateOf(false) }
    var showRoomExpDetails by remember { mutableStateOf(false) }
    var showInvitationDialog by remember { mutableStateOf(false) }
    LaunchedEffect(mySeatInvitation?.id, mySeatInvitation?.status) {
        if (mySeatInvitation?.status == "INVITED") showInvitationDialog = true
    }
    var inviteTargetSeatIndex by remember { mutableStateOf<Int?>(null) }
    var showSeatActionSheet by remember { mutableStateOf(false) }
    var activeSeatDialog by remember { mutableStateOf<VoiceSeat?>(null) }
    var showPartnerSeatActions by remember { mutableStateOf(false) }
    var reportTarget by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    var pendingSeatAfterPermission by remember { mutableStateOf<Int?>(null) }
    var pendingPartnerSeatAfterPermission by remember { mutableStateOf(false) }
    var pendingPartnerSeatJoin by remember(currentRoom.id) { mutableStateOf(false) }
    LaunchedEffect(partnerSeat?.occupantId, roomError) {
        if (partnerSeat?.occupantId == currentUser.userId || !roomError.isNullOrBlank()) {
            pendingPartnerSeatJoin = false
        }
    }
    val displayedPartnerSeat = if (
        pendingPartnerSeatJoin && partnerSeat?.occupantId != currentUser.userId
    ) {
        PartnerSeatState(
            occupantId = currentUser.userId,
            occupantName = currentUser.username,
            occupantAvatarUrl = currentUser.avatarUrl,
            occupantVipLevel = currentUser.vipLevel,
            muted = false
        )
    } else partnerSeat
    var pendingMicEnable by remember { mutableStateOf(false) }

    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPermission = granted
        if (granted) {
            val pendingSeat = pendingSeatAfterPermission
            pendingSeatAfterPermission = null
            if (pendingSeat != null) {
                onJoinSpeakerSeat(pendingSeat)
            } else if (pendingPartnerSeatAfterPermission) {
                pendingPartnerSeatAfterPermission = false
                pendingPartnerSeatJoin = true
                onClearError()
                onJoinPartnerSeat()
            } else if (pendingMicEnable) {
                pendingMicEnable = false
                onEnableMicrophone()
            }
        } else {
            pendingSeatAfterPermission = null
            pendingPartnerSeatAfterPermission = false
            pendingPartnerSeatJoin = false
            pendingMicEnable = false
            scope.launch {
                snackbarHostState.showSnackbar("Microphone permission is required to speak on stage.")
            }
        }
    }

    LaunchedEffect(roomError) {
        roomError?.let {
            snackbarHostState.showSnackbar(it)
            onClearError()
        }
    }

    LaunchedEffect(messages.lastOrNull()?.id, messages.size, isImeVisible, currentRoom.announcement) {
        if (messages.isNotEmpty() || currentRoom.announcement.isNotBlank()) {
            chatListState.animateScrollToItem(visibleMessages.size)
        }
    }

    val isOwner = currentRoom.isOwner(currentUser.userId)
    val isRoomAdmin = currentRoom.isRoomAdmin(currentUser.userId)
    val isManager = currentRoom.isManager(currentUser.userId)
    val allNineSeats = listOf(currentStage.hostSeat) + currentStage.speakerSeats
    val mySeat = allNineSeats.firstOrNull { it.occupantId == currentUser.userId }
    val recentSeatEmojis = remember(messages) {
        val now = System.currentTimeMillis()
        messages.filter { message ->
            message.type == "EMOJI" && message.targetSeatUserId.isNotBlank() &&
                message.createdAt?.toDate()?.time?.let { now - it in 0L..3200L } == true
        }.groupBy { it.targetSeatUserId }.mapValues { (_, events) ->
            events.maxByOrNull { it.createdAt?.toDate()?.time ?: 0L }!!
        }
    }
    val computedOnlineUsers = remember(onlineUsers, currentRoom, currentStage, listeners, isOwner) {
        // Keep the signed-in owner visible on their own room even while the room-session
        // presence snapshot is still catching up after entry.
        val displayRoom = if (isOwner && !currentRoom.effectiveOwnerOnline) {
            currentRoom.copy(ownerOnline = true)
        } else currentRoom
        val derived = VoiceStage.buildOnlineMembersList(displayRoom, currentStage, listeners)
        (onlineUsers + derived).distinctBy { it.userId }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { snackbarData ->
                Surface(
                    shape = RoundedCornerShape(11.dp),
                    color = Color.White,
                    shadowElevation = 6.dp,
                    modifier = Modifier.widthIn(max = 280.dp)
                ) {
                    Text(
                        text = snackbarData.visuals.message,
                        color = Color.Black,
                        fontSize = 14.sp,
                        lineHeight = 18.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                    )
                }
            }
        },
        containerColor = Color.Transparent,

    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .onGloballyPositioned { coordinates ->
                    roomRootBounds = Offset(coordinates.size.width.toFloat(), coordinates.size.height.toFloat())
                }
        ) {
            // Keep the room owner's selected background visible in normal rooms and PK mode.
            // PK UI is layered above this shared background instead of replacing it.
            AnimatedRoomBackground(backgroundKey = currentRoom.roomBackgroundKey, modifier = Modifier.fillMaxSize())
            if (currentRoom.pkEnabled) {
                Canvas(Modifier.fillMaxSize()) {
                    val points = listOf(
                        Offset(size.width * 0.08f, size.height * 0.08f),
                        Offset(size.width * 0.84f, size.height * 0.12f),
                        Offset(size.width * 0.22f, size.height * 0.38f),
                        Offset(size.width * 0.92f, size.height * 0.57f),
                        Offset(size.width * 0.12f, size.height * 0.78f),
                        Offset(size.width * 0.72f, size.height * 0.91f)
                    )
                    points.forEachIndexed { index, point ->
                        drawCircle(
                            color = if (index % 2 == 0) Color(0xFF62DFFF).copy(alpha = 0.20f) else Color(0xFFFF69C7).copy(alpha = 0.22f),
                            radius = (2 + index % 3).dp.toPx(),
                            center = point
                        )
                    }
                }
            }
            Box(
                modifier = Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF0B0A20).copy(alpha = 0.05f),
                            VibeViolet.copy(alpha = 0.035f),
                            Color(0xFF080918).copy(alpha = 0.12f)
                        )
                    )
                )
            )

            // Keep the chat and room controls over the animated room background,
            // including when the keyboard is hidden or shown.
            Surface(
                color = Color.Transparent,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .align(Alignment.BottomCenter)
                    // Keep the keyboard toolbar above the full-screen room content.
                    // This preserves drawing and touch priority while the IME is visible.
                    .zIndex(2f)
                    .testTag("room_bottom_control_bar")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        OutlinedTextField(
                            value = chatInput,
                            onValueChange = { chatInput = it.take(400) },
                            placeholder = { Text("Type...", maxLines = 1, fontSize = 14.sp) },
                            singleLine = true,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Send),
                            keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                                onSend = {
                                    val message = chatInput.trim()
                                    if (message.isNotEmpty()) {
                                        onSendRoomMessage(message)
                                        chatInput = ""
                                        keyboardController?.hide()
                                    }
                                }
                            ),
                            shape = RoundedCornerShape(24.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedPlaceholderColor = Color.White.copy(alpha = 0.72f),
                                unfocusedPlaceholderColor = Color.White.copy(alpha = 0.72f),
                                cursorColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .border(
                                    BorderStroke(1.4.dp, Brush.linearGradient(listOf(VibeCyan, VibePink, VibeViolet))),
                                    RoundedCornerShape(24.dp)
                                )
                                .focusRequester(chatInputFocusRequester)
                                .onFocusChanged { isChatInputFocused = it.isFocused }
                                .testTag("room_chat_input")
                        )

                        if (chatInput.isNotBlank()) {
                            Button(
                                onClick = {
                                    val message = chatInput.trim()
                                    if (message.isNotEmpty()) {
                                        onSendRoomMessage(message)
                                        chatInput = ""
                                        keyboardController?.hide()
                                    }
                                },
                                enabled = chatInput.isNotBlank(),
                                modifier = Modifier.size(48.dp).testTag("room_send_chat_button"),
                                shape = CircleShape,
                                contentPadding = PaddingValues(0.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = VibePink,
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Send chat message",
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                preselectedGiftRecipientId = null
                                showGiftSheet = true
                                keyboardController?.hide()
                            },
                            modifier = Modifier.size(36.dp).testTag("room_chat_open_gifts")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CardGiftcard,
                                contentDescription = "Send a gift in room",
                                tint = VibeGold
                            )
                        }

                        // Animated reactions are sent to the signed-in user's occupied seat.
                        // Match the compact outlined smiley control from the reference room toolbar.
                        Surface(
                            shape = CircleShape,
                            color = if (showEmojiPicker) Color.White.copy(alpha = 0.10f) else Color.Transparent,
                            modifier = Modifier.size(36.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    if (mySeat == null && partnerSeat?.occupantId != currentUser.userId) {
                                        scope.launch { snackbarHostState.showSnackbar("Join a seat before sending an animated emoji.") }
                                    } else {
                                        showEmojiPicker = true
                                    }
                                },
                                modifier = Modifier.fillMaxSize().testTag("room_open_emoji_picker")
                            ) {
                                Canvas(Modifier.size(24.dp)) {
                                    val stroke = 1.8.dp.toPx()
                                    val c = Color.White
                                    val center = Offset(size.width / 2f, size.height / 2f)
                                    val radius = size.minDimension * 0.43f
                                    drawCircle(c, radius, center, style = Stroke(width = stroke))
                                    val eyeY = center.y - radius * 0.22f
                                    drawCircle(c, stroke * 0.72f, Offset(center.x - radius * 0.34f, eyeY))
                                    drawCircle(c, stroke * 0.72f, Offset(center.x + radius * 0.34f, eyeY))
                                    drawArc(
                                        color = c,
                                        startAngle = 18f,
                                        sweepAngle = 144f,
                                        useCenter = false,
                                        topLeft = Offset(center.x - radius * 0.48f, center.y - radius * 0.05f),
                                        size = Size(radius * 0.96f, radius * 0.72f),
                                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                                    )
                                }
                            }
                        }

                        // Button 1: Microphone (always visible)
                        val micBg = when {
                            mySeat == null -> MaterialTheme.colorScheme.surfaceVariant
                            mySeat.muted -> VibeCoral
                            else -> VibeEmerald
                        }
                        val micTint = if (mySeat == null) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            Color.White
                        }
                        Surface(
                            shape = CircleShape,
                            color = micBg,
                            modifier = Modifier.size(36.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    when {
                                        mySeat != null -> {
                                            if (!hasAudioPermission) {
                                                pendingMicEnable = true
                                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                            } else {
                                                onToggleSeatMute(mySeat)
                                            }
                                        }
                                        else -> {
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Tap an open seat to join the stage.")
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("room_mic_toggle_button")
                            ) {
                                Icon(
                                    imageVector = if (mySeat == null || mySeat.muted) Icons.Filled.MicOff else Icons.Filled.Mic,
                                    contentDescription = when {
                                        mySeat == null -> "Microphone unavailable as listener"
                                        mySeat.muted -> "Unmute mic"
                                        else -> "Mute mic"
                                    },
                                    tint = micTint,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // Bottom square menu for managers; seated members retain their seat controls.
                        if (isManager) {
                            val menuPulse = rememberInfiniteTransition(label = "bottom_room_menu_pulse")
                            val menuGlow by menuPulse.animateFloat(
                                0.72f, 1f,
                                infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                                label = "bottom_room_menu_glow"
                            )
                            val menuTilt by menuPulse.animateFloat(
                                -2.5f, 2.5f,
                                infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                                label = "bottom_room_menu_tilt"
                            )
                            val menuScale by menuPulse.animateFloat(
                                0.96f, 1.04f,
                                infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                                label = "bottom_room_menu_scale"
                            )
                            Surface(
                                modifier = Modifier.size(42.dp).clickable { showRoomControlMenu = true }.testTag("room_control_menu_button"),
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFF10172F),
                                border = BorderStroke(1.5.dp, Brush.linearGradient(listOf(
                                    Color(0xFF43E8FF).copy(alpha = menuGlow),
                                    Color(0xFFFF4FCB).copy(alpha = menuGlow),
                                    Color(0xFFFFC96B).copy(alpha = menuGlow)
                                ))),
                                shadowElevation = 8.dp
                            ) {
                                Column(
                                    Modifier.fillMaxSize().graphicsLayer {
                                        rotationZ = menuTilt
                                        scaleX = menuScale
                                        scaleY = menuScale
                                    },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("♫", color = Color(0xFF61E8FF), fontSize = 12.sp, fontWeight = FontWeight.Black)
                                        Text("PK", color = Color(0xFFFF9B58), fontSize = 9.sp, fontWeight = FontWeight.Black)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("♡", color = Color(0xFFFFC96B), fontSize = 12.sp, fontWeight = FontWeight.Black)
                                        Text("⚙", color = Color(0xFFB9A5FF), fontSize = 11.sp, fontWeight = FontWeight.Black)
                                    }
                                }
                            }
                        } else if (mySeat != null) {
                            Surface(shape = CircleShape, color = VibeEmerald, modifier = Modifier.size(40.dp)) {
                                IconButton(
                                    onClick = { activeSeatDialog = mySeat },
                                    modifier = Modifier.fillMaxSize().testTag("my_speaker_seat_button")
                                ) {
                                    Icon(Icons.Filled.MoreVert, contentDescription = "Manage my speaker seat", tint = Color.White, modifier = Modifier.size(20.dp))
                                }
                            }
                        }

                        // Button 3: Virtual Gift (always visible, opaque solid color)
                        Surface(
                            shape = CircleShape,
                            color = VibePink,
                            modifier = Modifier.size(40.dp).onGloballyPositioned { coordinates ->
                                comboButtonCenter = coordinates.positionInRoot() + Offset(coordinates.size.width / 2f, coordinates.size.height / 2f)
                            }
                        ) {
                            IconButton(
                                onClick = {
                                    preselectedGiftRecipientId = null
                                    showGiftSheet = true
                                },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("room_open_gifts_button")
                            ) {
                                val giftMotion = rememberInfiniteTransition(label = "gift_box_open_close")
                                val lidAngle by giftMotion.animateFloat(
                                    initialValue = 0f,
                                    targetValue = -38f,
                                    animationSpec = infiniteRepeatable(
                                        animation = tween(520, easing = FastOutSlowInEasing),
                                        repeatMode = RepeatMode.Reverse
                                    ),
                                    label = "gift_box_lid_angle"
                                )
                                val sparkleAlpha by giftMotion.animateFloat(
                                    initialValue = 0.18f,
                                    targetValue = 1f,
                                    animationSpec = infiniteRepeatable(
                                        animation = tween(420, easing = FastOutSlowInEasing),
                                        repeatMode = RepeatMode.Reverse
                                    ),
                                    label = "gift_box_sparkle"
                                )
                                val sparkleRise by giftMotion.animateFloat(
                                    initialValue = 5f,
                                    targetValue = -5f,
                                    animationSpec = infiniteRepeatable(
                                        animation = tween(520, easing = FastOutSlowInEasing),
                                        repeatMode = RepeatMode.Reverse
                                    ),
                                    label = "gift_box_sparkle_rise"
                                )
                                Box(Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                                    Text("✦", Modifier.align(Alignment.TopEnd).offset(x = 2.dp, y = sparkleRise.dp), color = Color(0xFFFFE7A3).copy(alpha = sparkleAlpha), fontSize = 10.sp)
                                    Text("✧", Modifier.align(Alignment.TopStart).offset(x = (-1).dp, y = (-sparkleRise).dp), color = Color.White.copy(alpha = sparkleAlpha), fontSize = 9.sp)
                                    Text("✧", Modifier.align(Alignment.TopCenter).offset(y = (-7).dp + sparkleRise.dp), color = Color(0xFFFFD66B).copy(alpha = sparkleAlpha), fontSize = 8.sp)
                                    Box(
                                        Modifier.align(Alignment.Center).offset(y = 3.dp).width(19.dp).height(13.dp)
                                            .background(Color(0xFFFFD66B), RoundedCornerShape(bottomStart = 3.dp, bottomEnd = 3.dp))
                                    )
                                    Box(
                                        Modifier.align(Alignment.Center).offset(y = 3.dp).width(4.dp).height(13.dp)
                                            .background(Color(0xFFFFF1C2), RoundedCornerShape(1.dp))
                                    )
                                    Box(
                                        Modifier.align(Alignment.Center).offset(y = (-5).dp).width(23.dp).height(5.dp)
                                            .graphicsLayer {
                                                rotationZ = lidAngle
                                                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.08f, 1f)
                                            }
                                            .background(Color(0xFFFFE7A3), RoundedCornerShape(2.dp))
                                    )
                                    Box(
                                        Modifier.align(Alignment.Center).offset(y = (-5).dp).width(4.dp).height(5.dp)
                                            .graphicsLayer {
                                                rotationZ = lidAngle
                                                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.08f, 1f)
                                            }
                                            .background(Color(0xFFFFB52E), RoundedCornerShape(1.dp))
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .padding(bottom = 78.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                // 1. Top Room Bar — room category stays visible; the 9-seat label is removed.
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape((8 + (roomLevel % 4L).toInt() * 3).dp),
                            color = Color.Black.copy(alpha = 0.22f),
                            border = BorderStroke(
                                (1.5f + ((roomLevel - 1L) % 4L).toFloat() * 0.45f).dp,
                                Brush.linearGradient(roomLevelPalette(roomLevel))
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                RoomLevelBadge(
                                    level = roomLevel,
                                    modifier = Modifier
                                        .clickable { showRoomExpDetails = true }
                                        .testTag("room_level_exp_details")
                                )
                                Text(
                                    text = currentRoom.title.ifBlank { "Voice Room" },
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    shape = RoundedCornerShape(7.dp),
                                    color = VibeCyan.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, VibeCyan.copy(alpha = 0.55f))
                                ) {
                                    Text(
                                        text = "Chat",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        color = VibeCyan,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.Transparent,
                            modifier = Modifier
                                .clickable { showOnlineMembers = true }
                                .testTag("room_listeners_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.Person, contentDescription = "Online users", tint = VibeCyan, modifier = Modifier.size(17.dp))
                                Text(
                                    text = "${computedOnlineUsers.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.testTag("room_online_count_text")
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    putExtra(Intent.EXTRA_TEXT, "Join my VibePlay voice room \"${currentRoom.title}\" (Room ID: ${currentRoom.id})!")
                                    type = "text/plain"
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share Voice Room"))
                            },
                            modifier = Modifier.size(32.dp).testTag("room_share_button")
                        ) { Icon(Icons.Filled.Share, contentDescription = "Share room", tint = VibeCyan) }
                        IconButton(
                            onClick = { showRoomExitSheet = true },
                            modifier = Modifier.size(32.dp).testTag("leave_room_button")
                        ) { Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Exit room", tint = VibeCoral) }
                        if (currentRoom.locked) {
                            Icon(Icons.Filled.Lock, contentDescription = "Locked", tint = VibePink, modifier = Modifier.size(16.dp))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 76.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Text(
                            text = "ID:${currentRoom.publicRoomId.ifBlank { currentRoom.id }}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            softWrap = true,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).testTag("room_id_text")
                        )
                        if (!isManager) {
                            IconButton(
                                onClick = { reportTarget = Triple("ROOM", currentRoom.id, currentRoom.title) },
                                modifier = Modifier.size(30.dp).testTag("report_room_button")
                            ) { Icon(Icons.Filled.Flag, contentDescription = "Report room", modifier = Modifier.size(17.dp)) }
                        }
                        Surface(
                            modifier = Modifier.clickable { showRoomMusic = true }.testTag("room_music_status_button"),
                            shape = RoundedCornerShape(16.dp),
                            color = if (roomMusic?.status == "PLAYING" && !roomMusic.trackId.isBlank()) Color(0xFF35204A) else Color(0xFF211D2D),
                            border = BorderStroke(1.dp, Color(0xFFB76BFF).copy(alpha = 0.55f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.MusicNote, contentDescription = null, tint = Color(0xFFE4B5FF), modifier = Modifier.size(13.dp))
                                Text(
                                    if (roomMusic?.status == "PLAYING" && !roomMusic.trackId.isBlank()) "Playing" else "No Songs",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    maxLines = 1
                                )
                            }
                        }
                        RoomGiftRankingStrip(giftTransactions, onOpenUserProfile, roomGiftCoins)
                    }
                }

                // 3. THE STRICT 9-SEAT STAGE (1 Host Seat + 8 Regular Speaker Seats)
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("nine_seat_stage")
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 0.dp, vertical = 7.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                        // Keep the dedicated owner seat in its original stage position, beside the Partner seat.
                        if (currentRoom.partnerSeatEnabled) {
                            BoxWithConstraints(modifier = Modifier.fillMaxWidth().heightIn(min = 90.dp)) {
                                val ownerPartnerSeatGap = (maxWidth * 0.25f - 72.dp).coerceAtLeast(0.dp)
                                // Match the actual empty edge gap in the four-column normal-seat row.
                                // Spread the owner and partner seats to opposite sides of the stage.
                                HostPartnerHeartbeatConnector(Modifier.fillMaxWidth().height(82.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.Top
                                ) {
                                HostSeatTile(
                                modifier = Modifier.width(83.dp).onGloballyPositioned { coordinates ->
                                    if (currentStage.hostSeat.occupantId.isNotBlank()) seatAvatarCenters[currentStage.hostSeat.occupantId] = coordinates.positionInRoot() + Offset(coordinates.size.width / 2f, with(density) { 41.5.dp.toPx() })
                                },
                                seat = currentStage.hostSeat,
                                ownerOnline = currentRoom.effectiveOwnerOnline || isOwner,
                                isSpeaking = (currentRoom.effectiveOwnerOnline || isOwner) && !currentStage.hostSeat.muted &&
                                    agoraUidForUser(currentStage.hostSeat.occupantId) in activeSpeakerUids,
                                roomMusic = roomMusic,
                                relationshipActive = partnerSeat?.isOccupied == true,
                                activeEmojiId = recentSeatEmojis[currentStage.hostSeat.occupantId]?.emojiId
                                    ?.takeIf { it.isNotBlank() }
                                    ?: localSeatEmojiId.takeIf { localSeatEmojiTargetId == currentStage.hostSeat.occupantId }.orEmpty(),
                                emojiEventId = recentSeatEmojis[currentStage.hostSeat.occupantId]?.id
                                    ?.takeIf { it.isNotBlank() }
                                    ?: localSeatEmojiEventId.takeIf { localSeatEmojiTargetId == currentStage.hostSeat.occupantId }.orEmpty(),
                                hideIdentity = isImeVisible && currentStage.hostSeat.occupantId == currentUser.userId,
                                onClick = { onOpenUserProfile?.invoke(currentStage.hostSeat.occupantId) }
                            )
                                Spacer(modifier = Modifier.width(ownerPartnerSeatGap))
                                PartnerSeatTile(
                                    partnerSeat = displayedPartnerSeat,
                                    isSpeaking = partnerSeat?.let {
                                        it.isOccupied && !it.muted &&
                                            agoraUidForUser(it.occupantId) in activeSpeakerUids
                                    } == true,
                                    roomMusic = roomMusic,
                                    activeEmojiId = recentSeatEmojis[partnerSeat?.occupantId.orEmpty()]?.emojiId
                                        ?.takeIf { it.isNotBlank() }
                                        ?: localSeatEmojiId.takeIf { localSeatEmojiTargetId == partnerSeat?.occupantId }.orEmpty(),
                                    emojiEventId = recentSeatEmojis[partnerSeat?.occupantId.orEmpty()]?.id
                                        ?.takeIf { it.isNotBlank() }
                                        ?: localSeatEmojiEventId.takeIf { localSeatEmojiTargetId == partnerSeat?.occupantId }.orEmpty(),
                                    isLocked = currentRoom.partnerSeatLocked,
                                    isOwner = isOwner,
                                    isMySeat = partnerSeat?.occupantId == currentUser.userId,
                                    isManager = isManager,
                                    modifier = Modifier.width(83.dp).onGloballyPositioned { coordinates ->
                                        partnerSeat?.occupantId?.takeIf { it.isNotBlank() }?.let { seatAvatarCenters[it] = coordinates.positionInRoot() + Offset(coordinates.size.width / 2f, with(density) { 41.5.dp.toPx() }) }
                                    },
                                    onModerate = onModeratePartnerSeat,
                                    onInviteClick = { inviteTargetSeatIndex = 9 },
                                    onClick = {
                                        when {
                                            pendingPartnerSeatJoin -> Unit
                                            isManager -> {
                                                showSeatActionSheet = false
                                                inviteTargetSeatIndex = null
                                                showPartnerSeatActions = true
                                            }
                                            partnerSeat?.occupantId == currentUser.userId -> onLeavePartnerSeat()
                                            currentRoom.partnerSeatLocked -> scope.launch { snackbarHostState.showSnackbar("Partner Seat is locked.") }
                                            partnerSeat?.isOccupied == true -> scope.launch { snackbarHostState.showSnackbar("Partner Seat is already occupied.") }
                                            mySeat != null -> scope.launch { snackbarHostState.showSnackbar("Leave your regular speaker seat first.") }
                                            !hasAudioPermission -> {
                                                pendingPartnerSeatJoin = true
                                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                            }
                                            else -> {
                                                pendingPartnerSeatJoin = true
                                                onClearError()
                                                onJoinPartnerSeat()
                                            }
                                        }
                                    }
                                )
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.Top
                            ) {
                                HostSeatTile(
                                modifier = Modifier.width(100.dp),
                                seat = currentStage.hostSeat,
                                ownerOnline = currentRoom.effectiveOwnerOnline || isOwner,
                                isSpeaking = (currentRoom.effectiveOwnerOnline || isOwner) && !currentStage.hostSeat.muted &&
                                    agoraUidForUser(currentStage.hostSeat.occupantId) in activeSpeakerUids,
                                roomMusic = roomMusic,
                                relationshipActive = partnerSeat?.isOccupied == true,
                                activeEmojiId = recentSeatEmojis[currentStage.hostSeat.occupantId]?.emojiId
                                    ?.takeIf { it.isNotBlank() }
                                    ?: localSeatEmojiId.takeIf { localSeatEmojiTargetId == currentStage.hostSeat.occupantId }.orEmpty(),
                                emojiEventId = recentSeatEmojis[currentStage.hostSeat.occupantId]?.id
                                    ?.takeIf { it.isNotBlank() }
                                    ?: localSeatEmojiEventId.takeIf { localSeatEmojiTargetId == currentStage.hostSeat.occupantId }.orEmpty(),
                                hideIdentity = isImeVisible && currentStage.hostSeat.occupantId == currentUser.userId,
                                onClick = { onOpenUserProfile?.invoke(currentStage.hostSeat.occupantId) }
                            )
                            }
                        }

                val pkStartedAtMillis = currentRoom.pkStartedAt?.toDate()?.time
                val pkGiftTransactions = remember(giftTransactions, pkStartedAtMillis) {
                    if (pkStartedAtMillis == null) giftTransactions
                    else giftTransactions.filter { it.createdAt?.toDate()?.time?.let { created -> created >= pkStartedAtMillis } == true }
                }
                if (currentRoom.pkEnabled) {
                    val blueMemberIds = currentStage.speakerSeats
                        .filter { it.seatIndex in 1L..4L && it.isOccupied }
                        .map { it.occupantId }
                        .toSet()
                    val redMemberIds = currentStage.speakerSeats
                        .filter { it.seatIndex in 5L..8L && it.isOccupied }
                        .map { it.occupantId }
                        .toSet()
                    val blueScore = PkScoring.scoreForRecipients(pkGiftTransactions, blueMemberIds)
                    val redScore = PkScoring.scoreForRecipients(pkGiftTransactions, redMemberIds)
                    val animatedBlueScore by animateFloatAsState(
                        targetValue = blueScore.toFloat(),
                        animationSpec = tween(450, easing = FastOutSlowInEasing),
                        label = "pk-blue-score"
                    )
                    val animatedRedScore by animateFloatAsState(
                        targetValue = redScore.toFloat(),
                        animationSpec = tween(450, easing = FastOutSlowInEasing),
                        label = "pk-red-score"
                    )
                    val pkEndAt = currentRoom.pkStartedAt?.toDate()?.time?.plus(currentRoom.pkDurationMinutes.coerceIn(5L, 15L) * 60_000L)
                    val pkSecondsLeft = if (pkEndAt == null) currentRoom.pkDurationMinutes.coerceIn(5L, 15L) * 60L else ((pkEndAt - pkClockNow).coerceAtLeast(0L) / 1000L)
                    val pkTimerText = "%02d:%02d".format(pkSecondsLeft / 60L, pkSecondsLeft % 60L)
                    LaunchedEffect(currentRoom.pkStartedAt, currentRoom.pkDurationMinutes, currentRoom.pkEnabled) {
                        if (currentRoom.pkEnabled && pkEndAt != null) {
                            val waitMs = (pkEndAt - System.currentTimeMillis()).coerceAtLeast(0L)
                            if (waitMs > 0L) delay(waitMs)
                            val teamA = currentStage.speakerSeats.filter { it.seatIndex in 1L..4L && it.isOccupied }
                            val teamB = currentStage.speakerSeats.filter { it.seatIndex in 5L..8L && it.isOccupied }
                            fun rankTeam(seats: List<VoiceSeat>): List<PkVictoryPlayer> =
                                seats.map { seat ->
                                    PkVictoryPlayer(seat.occupantId, seat.occupantName, seat.occupantAvatarUrl,
                                        PkScoring.scoreForRecipients(pkGiftTransactions, setOf(seat.occupantId)))
                                }.sortedByDescending { it.charms }
                            val scoreA = PkScoring.scoreForRecipients(pkGiftTransactions, teamA.map { it.occupantId }.toSet())
                            val scoreB = PkScoring.scoreForRecipients(pkGiftTransactions, teamB.map { it.occupantId }.toSet())
                            val startedAt = currentRoom.pkStartedAt.toDate().time
                            if (roomEnteredAtMillis <= startedAt && pkVictoryDismissedAt != startedAt) {
                                pkVictoryResult = PkVictoryResult(
                                    teamName = when { scoreA > scoreB -> "TEAM A"; scoreB > scoreA -> "TEAM B"; else -> "TIE" },
                                    teamAScore = scoreA, teamBScore = scoreB,
                                    players = when { scoreA > scoreB -> rankTeam(teamA); scoreB > scoreA -> rankTeam(teamB); else -> emptyList() },
                                    startedAtMillis = startedAt
                                )
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            color = Color.Transparent,
                            border = BorderStroke(1.dp, Color(0xFFFF6AA7).copy(alpha = 0.65f))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth()
                                    .background(Brush.horizontalGradient(listOf(Color(0xFFE91E63), Color(0xFF8E245F), Color(0xFF174AAB), Color(0xFF03A9F4))))
                                    .padding(horizontal = 9.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(animatedBlueScore.roundToLong().toString(), color = Color.White, fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelLarge)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text("PK", color = Color.White, fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelSmall)
                                    Text(pkTimerText, color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                                Text(animatedRedScore.roundToLong().toString(), color = Color.White, fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        Surface(
                            modifier = Modifier.size(34.dp).clickable { showPkRanking = true }.testTag("pk_ranking_open"),
                            shape = CircleShape, color = Color(0xFF25143F),
                            border = BorderStroke(1.dp, Color(0xFFFFD166))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("🏆", fontSize = 17.sp)
                            }
                        }
                    }
                }


                        if (currentRoom.pkEnabled) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.Top) {
                                PkBattleTeamPanel(
                                    modifier = Modifier.weight(1f), title = "TEAM A",
                                    seats = currentStage.speakerSeats.filter { it.seatIndex in 1L..4L },
                                    teamColor = Color(0xFFE91E63),
                                    isRoomAdmin = { currentRoom.isRoomAdmin(it.occupantId) },
                                    isSpeaking = { it.isOccupied && !it.muted && agoraUidForUser(it.occupantId) in activeSpeakerUids },
                                    roomMusic = roomMusic,
                                    giftTransactions = pkGiftTransactions,
                                    onOpenUserProfile = onOpenUserProfile ?: {},
                                    onSeatClick = { seat ->
                                        when {
                                            seat.isOccupied -> onOpenUserProfile?.invoke(seat.occupantId)
                                            isManager -> inviteTargetSeatIndex = seat.seatIndex.toInt()
                                            mySeat != null -> scope.launch { snackbarHostState.showSnackbar("You are already speaking on a seat.") }
                                            seat.seatLocked -> scope.launch { snackbarHostState.showSnackbar("Seat is locked.") }
                                            !hasAudioPermission -> { pendingSeatAfterPermission = seat.seatIndex.toInt(); micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                                            else -> onJoinSpeakerSeat(seat.seatIndex.toInt())
                                        }
                                    },
                                    onGiftClick = { seat ->
                                        if (seat.isOccupied) { preselectedGiftRecipientId = seat.occupantId; showGiftSheet = true }
                                        else scope.launch { snackbarHostState.showSnackbar("This seat is empty.") }
                                    }
                                )
                                PkBattleTeamPanel(
                                    modifier = Modifier.weight(1f), title = "TEAM B",
                                    seats = currentStage.speakerSeats.filter { it.seatIndex in 5L..8L },
                                    teamColor = Color(0xFF03A9F4),
                                    isRoomAdmin = { currentRoom.isRoomAdmin(it.occupantId) },
                                    isSpeaking = { it.isOccupied && !it.muted && agoraUidForUser(it.occupantId) in activeSpeakerUids },
                                    roomMusic = roomMusic,
                                    giftTransactions = pkGiftTransactions,
                                    onOpenUserProfile = onOpenUserProfile ?: {},
                                    onSeatClick = { seat ->
                                        when {
                                            seat.isOccupied -> activeSeatDialog = seat
                                            isManager && mySeat != null && !isOwner -> {
                                                if (seat.seatLocked) scope.launch { snackbarHostState.showSnackbar("Seat is locked.") }
                                                else if (!hasAudioPermission) { pendingSeatAfterPermission = seat.seatIndex.toInt(); micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                                                else onJoinSpeakerSeat(seat.seatIndex.toInt())
                                            }
                                            isManager -> inviteTargetSeatIndex = seat.seatIndex.toInt()
                                            mySeat != null -> scope.launch { snackbarHostState.showSnackbar("You are already speaking on a seat.") }
                                            seat.seatLocked -> scope.launch { snackbarHostState.showSnackbar("Seat is locked.") }
                                            !hasAudioPermission -> { pendingSeatAfterPermission = seat.seatIndex.toInt(); micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                                            else -> onJoinSpeakerSeat(seat.seatIndex.toInt())
                                        }
                                    },
                                    onGiftClick = { seat ->
                                        if (seat.isOccupied) { preselectedGiftRecipientId = seat.occupantId; showGiftSheet = true }
                                        else scope.launch { snackbarHostState.showSnackbar("This seat is empty.") }
                                    }
                                )
                            if (isManager && currentRoom.pkStartedAt != null) {
                                val pkEndMillis = currentRoom.pkStartedAt.toDate().time + currentRoom.pkDurationMinutes.coerceIn(5L, 15L) * 60_000L
                                if (pkClockNow >= pkEndMillis) {
                                    TextButton(
                                        onClick = {
                                            FirebaseFirestore.getInstance().collection("rooms").document(currentRoom.id)
                                                .update(mapOf(
                                                    "pkEnabled" to true,
                                                    "pkStartedAt" to FieldValue.serverTimestamp(),
                                                    "updatedAt" to FieldValue.serverTimestamp()
                                                ))
                                                .addOnFailureListener { error ->
                                                    scope.launch { snackbarHostState.showSnackbar(error.localizedMessage ?: "Unable to restart PK.") }
                                                }
                                        },
                                        modifier = Modifier.fillMaxWidth().testTag("pk_restart_button")
                                    ) {
                                        Text("↻  START PK AGAIN", color = Color(0xFFB56CFF), fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            }
                        } else {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(top = 0.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                currentStage.speakerSeats.chunked(4).forEach { rowSeats ->
                                    Box(modifier = Modifier.fillMaxWidth().heightIn(min = 82.dp)) {
                                        SeatPairHeartbeatVeins(
                                            Modifier.fillMaxWidth().height(82.dp),
                                            pairsPerRow = 2
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 0.dp),
                                            horizontalArrangement = Arrangement.SpaceEvenly,
                                            verticalAlignment = Alignment.Top
                                        ) {
                                        rowSeats.forEach { seat ->
                                            SpeakerSeatTile(
                                                seat = seat,
                                                isRoomAdmin = seat.isOccupied && currentRoom.isRoomAdmin(seat.occupantId),
                                                isSpeaking = seat.isOccupied && !seat.muted && agoraUidForUser(seat.occupantId) in activeSpeakerUids,
                                                roomMusic = roomMusic,
                                                relationshipActive = false,
                                                activeEmojiId = recentSeatEmojis[seat.occupantId]?.emojiId
                                                    ?.takeIf { it.isNotBlank() }
                                                    ?: localSeatEmojiId.takeIf { localSeatEmojiTargetId == seat.occupantId }.orEmpty(),
                                                emojiEventId = recentSeatEmojis[seat.occupantId]?.id
                                                    ?.takeIf { it.isNotBlank() }
                                                    ?: localSeatEmojiEventId.takeIf { localSeatEmojiTargetId == seat.occupantId }.orEmpty(),
                                                modifier = Modifier.weight(1f).onGloballyPositioned { coordinates ->
                                                    if (seat.isOccupied) seatAvatarCenters[seat.occupantId] = coordinates.positionInRoot() + Offset(coordinates.size.width / 2f, with(density) { 36.dp.toPx() })
                                                },
                                                onClick = {
                                                    when {
                                                        seat.isOccupied -> activeSeatDialog = seat
                                                        isManager && mySeat != null && !isOwner -> {
                                                            if (seat.seatLocked) scope.launch { snackbarHostState.showSnackbar("Seat is locked.") }
                                                            else if (!hasAudioPermission) { pendingSeatAfterPermission = seat.seatIndex.toInt(); micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                                                            else onJoinSpeakerSeat(seat.seatIndex.toInt())
                                                        }
                                                        isManager -> { inviteTargetSeatIndex = seat.seatIndex.toInt(); showSeatActionSheet = true }
                                                        mySeat != null -> scope.launch { snackbarHostState.showSnackbar("You are already speaking on a seat.") }
                                                        seat.seatLocked -> scope.launch { snackbarHostState.showSnackbar("Seat is locked.") }
                                                        !hasAudioPermission -> { pendingSeatAfterPermission = seat.seatIndex.toInt(); micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                                                        else -> onJoinSpeakerSeat(seat.seatIndex.toInt())
                                                    }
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

                // 4. Live Text Chat Stream
                LazyColumn(
                    state = chatListState,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 116.dp)
                        .fillMaxWidth()
                        .testTag("room_chat_messages_list"),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    // The announcement is the first chat item on each room entry.
                    // New messages are appended after it, naturally moving it upward.
                    if (currentRoom.announcement.isNotBlank()) {
                        item(key = "room_announcement_${currentRoom.id}_$roomEnteredAtMillis") {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = VibeGold.copy(alpha = 0.13f),
                                border = BorderStroke(1.dp, VibeGold.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth().testTag("room_chat_announcement")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Text("📢", style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        text = currentRoom.announcement,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                    itemsIndexed(
                        items = visibleMessages,
                        key = { index, msg ->
                            msg.id.ifBlank { "room_msg_${index}_${msg.senderId}_${msg.text.hashCode()}" }
                        }
                    ) { _, msg ->
                        val bgColor = Color.Transparent
                        val canOpenProfile = msg.type != "SYSTEM" &&
                            msg.type != "GIFT" &&
                            msg.senderId.isNotBlank() &&
                            onOpenUserProfile != null
                        Box(
                            modifier = if (canOpenProfile) {
                                Modifier
                                    .clickable { onOpenUserProfile!!(msg.senderId) }
                                    .testTag("room_chat_msg_${msg.id}")
                            } else {
                                Modifier
                            },
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 2.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                if (msg.type != "SYSTEM") {
                                    VibeAvatar(
                                        avatarUrl = msg.senderAvatarUrl,
                                        username = msg.senderName,
                                        size = 32.dp,
                                        vipLevel = msg.senderVipLevel,
                                    frameColorArgb = msg.senderFrameColorArgb,
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            if (msg.senderVipLevel > 0L) {
                                                VipShiningNameText(
                                                    text = msg.senderName.ifBlank { "User" },
                                                    vipLevel = msg.senderVipLevel,
                                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            } else {
                                                Text(
                                                    text = msg.senderName.ifBlank { "User" },
                                                    color = Color(0xFFB8B8C2),
                                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            LevelBadge(
                                                level = msg.senderLevel.coerceAtLeast(1L)
                                            )
                                            if (msg.senderId.isNotBlank()) {
                                                RoomSenderFamilyTaillight(senderId = msg.senderId)
                                            }
                                            if (msg.senderVipLevel > 0) {
                                                VipMiniBadge(msg.senderVipLevel)
                                            }
                                        }
                                        // Room text bubbles use the same compact, content-sized artwork layout as Inbox.
                                        if (msg.type == "TEXT" && msg.chatBubbleId.isNotBlank()) {
                                            val bubbleRes = when (msg.chatBubbleId) {
                                                "star_witch" -> R.drawable.yuna_bubble_sakura
                                                "fire_dragon" -> R.drawable.yuna_bubble_planet
                                                "neon_diamonds" -> R.drawable.yuna_bubble_moon
                                                "cute_chick_kitty" -> R.drawable.yuna_bubble_kitten
                                                "cyber_mecha" -> R.drawable.yuna_bubble_butterfly
                                                "steampunk_brass" -> R.drawable.yuna_bubble_music
                                                else -> 0
                                            }
                                            if (bubbleRes != 0) {
                                                val bubbleWidth = (70 + msg.text.length * 6).coerceIn(112, 260).dp
                                                val bubbleHeight = if (msg.text.length > 34) 76.dp else 62.dp
                                                Box(
                                                    modifier = Modifier.width(bubbleWidth).height(bubbleHeight).padding(top = 1.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Image(
                                                        painter = painterResource(bubbleRes),
                                                        contentDescription = null,
                                                        modifier = Modifier.fillMaxSize(),
                                                        contentScale = ContentScale.Fit
                                                    )
                                                    ChatBubbleCornerMotion(msg.chatBubbleId, Modifier.align(Alignment.TopEnd).padding(end = 5.dp, top = 3.dp))
                                                    ChatBubbleCornerSparkle(Modifier.fillMaxSize())
                                                    Text(
                                                        msg.text,
                                                        modifier = Modifier.fillMaxWidth(0.78f).padding(horizontal = 4.dp, vertical = 8.dp)
                                                            .testTag("room_chat_message_text"),
                                                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium),
                                                        color = Color.White,
                                                        textAlign = TextAlign.Center,
                                                        maxLines = 4,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            } else {
                                                Text(msg.text, modifier = Modifier.padding(top = 1.dp).testTag("room_chat_message_text"), style = MaterialTheme.typography.bodySmall.copy(fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium), color = Color.White, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                            }
                                        } else {
                                            Surface(
                                                modifier = Modifier.padding(top = 2.dp).widthIn(max = 270.dp),
                                                shape = RoundedCornerShape(16.dp),
                                                color = Color(0xFF1F2025)
                                            ) {
                                                Text(
                                                    msg.text,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                                        .testTag("room_chat_message_text"),
                                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium),
                                                    color = Color.White,
                                                    maxLines = 4,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        if (msg.type == "GIFT") {
                                            Text(
                                                text = "Get Charms +${CharmProgression.fromReceivedGiftCoins(msg.giftCoins)}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = VibeGold
                                            )
                                        }
                                    }
                                } else {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        if (msg.senderName.isNotBlank()) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                VipShiningNameText(
                                                    text = msg.senderName,
                                                    vipLevel = msg.senderVipLevel,
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (msg.senderVipLevel > 0L) {
                                                    VipMiniBadge(msg.senderVipLevel)
                                                }
                                            }
                                        }
                                        Text(
                                            text = msg.text,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (msg.type == "GIFT") {
                                            Text(
                                                text = "Get Charms +${CharmProgression.fromReceivedGiftCoins(msg.giftCoins)}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = VibeGold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (roomEffectsEnabled) {
                VipEntranceOverlay(
                    user = vipEntrance,
                    onFinished = onClearVipEntrance,
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 46.dp)
                )
            }
            // Gift animations are independent of the optional VIP effects toggle.
            giftBurst?.takeIf { giftIntroFinishedFor == it.id && it.giftId in animatedRoomGiftIds }?.let { animatedGift ->
                GiftBurstOverlay(event = animatedGift, onFinished = onClearGiftBurst, quantityOverride = if (comboGift != null) comboCount.toLong() else null, modifier = Modifier.fillMaxSize())
            }
            if (giftFlightRunning && giftBurst != null) {
                val flightProgress = giftFlightProgress.value.coerceIn(0f, 2f)
                val firstLeg = flightProgress <= 1f
                val legT = if (firstLeg) flightProgress else flightProgress - 1f
                val legStart = if (firstLeg) giftFlightStart else giftFlightCenter
                val targets = giftBurst.batchTargets.ifEmpty {
                    listOf(GiftBurstTarget(giftBurst.recipientId, giftBurst.recipientName, giftBurst.giftId, giftBurst.quantity))
                }
                // Only draw recipients whose seat centres were measured and frozen
                // when this flight started. Never send a late/unmeasured target to a
                // different recipient via the primary-recipient fallback.
                val flightTargets = targets.filter { it.recipientId in giftFlightTargets }
                flightTargets.forEachIndexed { targetIndex, target ->
                    // Before the centre showcase, render one shared gift only.
                    // After the showcase, send one straight flight to each recipient simultaneously.
                    if (!firstLeg || targetIndex == 0) {
                    val endPoint = giftFlightTargets.getValue(target.recipientId)
                    val legEnd = if (firstLeg) giftFlightCenter else endPoint
                    // A recipient added after fan-out begins starts at the centre,
                    // then completes its own remaining segment instead of appearing mid-flight.
                    val targetStartProgress = giftFlightTargetStartProgress[target.recipientId] ?: 0f
                    val targetLegT = if (firstLeg) legT else
                        ((legT - targetStartProgress) / (1f - targetStartProgress).coerceAtLeast(0.02f)).coerceIn(0f, 1f)
                    // Straight centre-to-centre travel keeps the gift aligned with each DP.
                    val flightX = legStart.x + (legEnd.x - legStart.x) * targetLegT
                    val flightY = legStart.y + (legEnd.y - legStart.y) * targetLegT
                    val flightScale = if (firstLeg) 0.82f + targetLegT * 1.78f else 2.60f * (1f - targetLegT) + 0.015f
                    val flightGift = activeGifts.firstOrNull { it.id == target.giftId }
                    if (flightGift != null) {
                        GiftCatalogArtwork(
                            gift = flightGift,
                            modifier = Modifier.size(42.dp)
                                // Place the gift at its true centre first, then scale the artwork
                                // around that centre. Scaling an inner offset multiplies the
                                // travel distance and makes the gift miss the recipient avatar.
                                .offset { androidx.compose.ui.unit.IntOffset((flightX - with(density) { 21.dp.toPx() }).roundToInt(), (flightY - with(density) { 21.dp.toPx() }).roundToInt()) }
                                .graphicsLayer {
                                    scaleX = flightScale
                                    scaleY = flightScale
                                    alpha = if (!firstLeg && targetLegT > 0.96f) ((1f - targetLegT) / 0.04f).coerceIn(0f, 1f) else 1f
                                }
                                .zIndex(125f)
                        )
                    }
                    }
                }
            }
            giftBurst?.let { bannerGift ->
                val bannerArtwork = activeGifts.firstOrNull { it.id == bannerGift.giftId }
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 12.dp, bottom = 106.dp)
                        .zIndex(130f)
                        .background(
                            brush = Brush.horizontalGradient(
                                listOf(Color(0xFF9146F5), Color(0xFFE83E9D))
                            ),
                            shape = RoundedCornerShape(50)
                        )
                        .padding(start = 7.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VibeAvatar(
                        avatarUrl = bannerGift.senderAvatarUrl,
                        username = bannerGift.senderName,
                        size = 42.dp
                    )
                    Column(verticalArrangement = Arrangement.Center) {
                        Text(
                            text = bannerGift.senderName,
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                        Text(
                            text = "Send to ${bannerGift.recipientName}",
                            color = Color.White.copy(alpha = 0.92f),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    }
                    if (bannerArtwork != null) {
                        GiftCatalogArtwork(
                            gift = bannerArtwork,
                            modifier = Modifier.size(width = 52.dp, height = 48.dp)
                        )
                    }
                    Text(
                        text = "x${bannerGift.quantity}",
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
            comboGift?.let { combo ->
                val comboMotion = rememberInfiniteTransition(label = "combo_button_motion")
                val comboPulse by comboMotion.animateFloat(
                    initialValue = 0.96f,
                    targetValue = 1.04f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(720, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "combo_pulse"
                )
                val comboOrbit by comboMotion.animateFloat(
                    initialValue = 0f,
                    targetValue = 360f,
                    animationSpec = infiniteRepeatable(animation = tween(2200, easing = LinearEasing)),
                    label = "combo_orbit"
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 10.dp, bottom = 190.dp)
                        .size(94.dp)
                        .zIndex(100f)
                        .testTag("room_gift_combo_button")
                        .clickable {
                            onSendGift(combo.first, combo.second, combo.third, 1L)
                            comboCount += 1
                            comboTimerToken += 1
                        },
                    contentAlignment = Alignment.Center
                ) {
                    // Reference-style layered neon rings and a four-second draining timer.
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val radius = size.minDimension * 0.46f
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(Color(0x6659F5E5), Color(0x332A9BCE), Color.Transparent),
                                center = center,
                                radius = radius * 1.25f
                            ),
                            radius = radius * 1.25f,
                            center = center
                        )
                        drawCircle(Color(0x3326D8F4), radius * 0.91f, center, style = Stroke(7.dp.toPx()))
                        drawCircle(Color(0x5538E9D1), radius * 0.78f, center, style = Stroke(3.dp.toPx()))
                        rotate(comboOrbit, center) {
                            drawArc(
                                brush = Brush.sweepGradient(
                                    listOf(Color(0xFF70F6E4), Color(0xFF47B8F3), Color(0xFFFFE56B), Color(0xFF70F6E4)),
                                    center
                                ),
                                startAngle = -90f,
                                sweepAngle = 285f,
                                useCenter = false,
                                topLeft = Offset(center.x - radius * 0.91f, center.y - radius * 0.91f),
                                size = Size(radius * 1.82f, radius * 1.82f),
                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        drawArc(
                            color = Color.White.copy(alpha = 0.30f),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(center.x - radius * 0.99f, center.y - radius * 0.99f),
                            size = Size(radius * 1.98f, radius * 1.98f),
                            style = Stroke(width = 2.dp.toPx())
                        )
                        drawArc(
                            color = Color(0xFF8AF7D9),
                            startAngle = -90f,
                            sweepAngle = 360f * (1f - comboCountdown.value.coerceIn(0f, 1f)),
                            useCenter = false,
                            topLeft = Offset(center.x - radius * 0.99f, center.y - radius * 0.99f),
                            size = Size(radius * 1.98f, radius * 1.98f),
                            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .graphicsLayer {
                                scaleX = comboPulse
                                scaleY = comboPulse
                            }
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(Color(0xFF75F6E5), Color(0xFF20B9C9), Color(0xFF174B78))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(Modifier.fillMaxSize()) {
                            drawCircle(Color.White.copy(alpha = 0.18f), style = Stroke(1.5.dp.toPx()))
                            drawCircle(Color(0xFFB5FFF0).copy(alpha = 0.28f), radius = size.minDimension * 0.38f, style = Stroke(2.dp.toPx()))
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                "Combo",
                                color = Color.White,
                                fontWeight = FontWeight.Black,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1
                            )
                            Text(
                                "×$comboCount",
                                color = Color(0xFFB9FF8A),
                                fontWeight = FontWeight.ExtraBold,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPkRanking && currentRoom.pkEnabled) {
        PkTeamRankingDialog(
            teamA = currentStage.speakerSeats.filter { it.seatIndex in 1L..4L },
            teamB = currentStage.speakerSeats.filter { it.seatIndex in 5L..8L },
            transactions = giftTransactions,
            pkStartedAtMillis = currentRoom.pkStartedAt?.toDate()?.time,
            onDismiss = { showPkRanking = false },
            onOpenUserProfile = { userId -> showPkRanking = false; onOpenUserProfile?.invoke(userId) }
        )
    }

    pkVictoryResult?.let { result ->
        PkVictoryResultDialog(
            result = result,
            onDismiss = { pkVictoryDismissedAt = result.startedAtMillis; pkVictoryResult = null },
            onOpenUserProfile = { userId -> onOpenUserProfile?.invoke(userId) }
        )
    }

    if (showRoomExitSheet) {
        Dialog(onDismissRequest = { showRoomExitSheet = false }, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
            Box(Modifier.fillMaxSize().background(Color(0xE6090718)), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(46.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            Modifier.size(116.dp)
                                .shadow(22.dp, CircleShape, ambientColor = Color(0xFFB94DFF), spotColor = Color(0xFFFF67D4))
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(Color(0xFFFFD6F5), Color(0xFFC34DFF), Color(0xFF6425B8))))
                                .border(3.dp, Brush.linearGradient(listOf(Color(0xFFFFF0C2), Color(0xFFFF72D2), Color(0xFFFFD88A))), CircleShape)
                                .clickable { onMinimizeToPip(); showRoomExitSheet = false }
                                .testTag("room_keep_minimize_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(Modifier.fillMaxSize().padding(8.dp).border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape))
                            Icon(Icons.Filled.KeyboardArrowUp, "Keep room open in background", tint = Color(0xFF351044), modifier = Modifier.size(54.dp))
                        }
                        Text("Keep", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleLarge.copy(shadow = androidx.compose.ui.graphics.Shadow(Color(0xFFB94DFF), blurRadius = 12f)))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            Modifier.size(116.dp)
                                .shadow(22.dp, CircleShape, ambientColor = Color(0xFFFFC76A), spotColor = Color(0xFFFF83D0))
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(Color(0xFFFFF0C7), Color(0xFFE8B86D), Color(0xFFB96B9C), Color(0xFF5B2C86))))
                                .border(3.dp, Brush.linearGradient(listOf(Color(0xFFFFF8D9), Color(0xFFFFC76A), Color(0xFFFF8BD8))), CircleShape)
                                .clickable { showRoomExitSheet = false; onLeaveRoom() }
                                .testTag("room_confirm_exit_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(Modifier.fillMaxSize().padding(8.dp).border(1.dp, Color.White.copy(alpha = 0.38f), CircleShape))
                            Icon(Icons.Filled.PowerSettingsNew, "Exit room", tint = Color(0xFF48233D), modifier = Modifier.size(52.dp))
                        }
                        Text("Exit", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleLarge.copy(shadow = androidx.compose.ui.graphics.Shadow(Color(0xFFFFB85C), blurRadius = 12f)))
                    }
                }
            }
        }
    }

    if (showEmojiPicker) {
        val emojiOptions = listOf(
            "laugh" to "Laugh",
            "cry" to "Cry",
            "sing" to "Sing",
            "sleep" to "Sleep",
            "eat" to "Eat",
            "angry" to "Angry",
            "love" to "Love",
            "hug" to "Hug",
            "party" to "Party",
            "dizzy" to "Dizzy",
            "hype" to "Hype",
            "celebrate" to "Celebrate"
        )
        ModalBottomSheet(
            onDismissRequest = { showEmojiPicker = false },
            containerColor = Color(0xFF211D35),
            contentColor = Color.White
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Animated Emoji", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("Choose a reaction for your seat", color = Color(0xFFBEB5D2), style = MaterialTheme.typography.bodySmall)
                    }
                    Text("✨", fontSize = 25.sp)
                }
                emojiOptions.chunked(4).forEach { rowOptions ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rowOptions.forEach { (id, label) ->
                            Surface(
                                modifier = Modifier.weight(1f).clickable {
                                    val target = mySeat?.occupantId
                                        ?: partnerSeat?.occupantId?.takeIf { it == currentUser.userId }
                                    if (target != null) {
                                        localSeatEmojiTargetId = target
                                        localSeatEmojiId = id
                                        localSeatEmojiEventId = "local-" + System.nanoTime()
                                        onSendRoomEmoji(target, id)
                                    } else {
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Join a seat first to use animated reactions.")
                                        }
                                    }
                                    showEmojiPicker = false
                                },
                                shape = RoundedCornerShape(16.dp),
                                color = Color(0xFF302A49),
                                border = BorderStroke(1.dp, VibeViolet.copy(alpha = 0.55f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    MascotReactionGraphic(id, Modifier.size(76.dp))

                                    Text(label, fontSize = 11.sp, color = Color.White, maxLines = 1)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    if (showGiftSheet) {
        RoomGiftStoreSheet(
            currentUser = currentUser,
            stage = currentStage,
            onlineMembers = onlineUsers,
            gifts = activeGifts,
            initialRecipientId = preselectedGiftRecipientId,
            onDismiss = {
                showGiftSheet = false
                preselectedGiftRecipientId = null
            },
            onSendGift = { recId, recName, gift, qty ->
                onSendGift(recId, recName, gift, qty)
            },
            onComboAvailable = { recId, recName, gift ->
                val sameCombo = comboGift?.let { it.first == recId && it.third.id == gift.id } == true
                comboGift = Triple(recId, recName, gift)
                comboCount = if (sameCombo) comboCount + 1 else 1
                comboTimerToken += 1
            }
        )
    }

    if (showHostSettings && isManager) {
        HostSettingsSheet(
            room = currentRoom,
            stage = currentStage,
            effectiveRoomLevel = roomLevel,
            isOwner = isOwner,
            onDismiss = { showHostSettings = false },
            onSaveSettings = { t, ann, cat, cover, keepCustom, backgroundKey, lock, pwd ->
                onUpdateRoomSettings(t, ann, cat, cover, keepCustom, backgroundKey, lock, pwd)
            },
            onUploadCover = onUploadRoomCover,
            onUploadRoomAvatar = onUploadRoomAvatar,
            onMuteAllSpeakers = onMuteAllSpeakers,
            onTransferOwnership = { targetSeat ->
                onTransferOwnership(targetSeat)
            },
            onEndRoom = {
                onEndRoom()
            },
            onUnblockRoomMember = onUnblockRoomMember
        )
    }

    inviteTargetSeatIndex?.let { seatIndex ->
        if (isManager && !showSeatActionSheet) {
            val targetSeat = currentStage.speakerSeats.firstOrNull { it.seatIndex.toInt() == seatIndex }
            InviteSpeakerSheet(
                targetSeatIndex = seatIndex,
                room = currentRoom,
                stage = currentStage,
                listeners = listeners,
                onlineMembers = onlineUsers,
                followingProfiles = followingProfiles,
                followingIds = followingIds,
                partnerSeat = partnerSeat,
                onToggleSeatLock = targetSeat?.let { s ->
                    { locked -> onToggleSeatLock(s, locked) }
                },
                onToggleSeatMute = targetSeat?.let { s ->
                    { muted -> if (s.muted != muted) onToggleSeatMute(s) }
                },
                onModeratePartnerSeat = if (seatIndex == 9) { muted ->
                    onModeratePartnerSeat(muted, false)
                } else null,
                onOpenUserProfile = onOpenUserProfile,
                onAssignToSeat = { targetUserId, username, avatarUrl, vipLevel, gender ->
                    onHostAssignUserToSeat(
                        seatIndex,
                        targetUserId,
                        username,
                        avatarUrl,
                        vipLevel,
                        gender
                    )
                },
                onInviteUserToRoom = { targetId ->
                    onInviteUserToRoom(targetId, currentRoom)
                    scope.launch {
                        snackbarHostState.showSnackbar("Room invitation sent!")
                    }
                },
                onDismiss = { inviteTargetSeatIndex = null }
            )
        }
    }

    if (showSeatActionSheet && isManager) {
        val seatIndex = inviteTargetSeatIndex
        val targetSeat = seatIndex?.let { index -> currentStage.speakerSeats.firstOrNull { it.seatIndex.toInt() == index } }
        if (seatIndex != null && targetSeat != null) {
            SeatManagerActionSheet(
                seatIndex = seatIndex,
                isLocked = targetSeat.seatLocked,
                isOccupied = targetSeat.isOccupied,
                isMuted = targetSeat.muted,
                showTakeSeat = isRoomAdmin && !targetSeat.isOccupied,
                onCloseSeat = {
                    onToggleSeatLock(targetSeat, !targetSeat.seatLocked)
                    showSeatActionSheet = false
                    inviteTargetSeatIndex = null
                },
                onMute = {
                    onToggleSeatMute(targetSeat)
                    showSeatActionSheet = false
                    inviteTargetSeatIndex = null
                },
                onInvite = {
                    showSeatActionSheet = false
                },
                onTakeSeat = {
                    showSeatActionSheet = false
                    inviteTargetSeatIndex = null
                    if (!hasAudioPermission) {
                        pendingSeatAfterPermission = seatIndex
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    } else {
                        onJoinSpeakerSeat(seatIndex)
                    }
                },
                onDismiss = {
                    showSeatActionSheet = false
                    inviteTargetSeatIndex = null
                }
            )
        }
    }

    if (showInvitationDialog) {
        mySeatInvitation?.takeIf { it.status == "INVITED" }?.let { invitation ->
            SeatInvitationDialog(
                request = invitation,
                onAcceptInvitation = { onAcceptSeatInvitation(invitation) },
                onRejectInvitation = { onRejectSeatInvitation(invitation) },
                onDismiss = { showInvitationDialog = false }
            )
        }
    }

    if (showRoomExpDetails) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showRoomExpDetails = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RoomLevelBadge(level = roomLevel)
                    Text("Room EXP Details", fontWeight = FontWeight.ExtraBold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("Room: ${currentRoom.title}", fontWeight = FontWeight.SemiBold)
                    Text("Room Level $roomLevel / ${RoomLevelProgression.MAX_LEVEL}", color = VibeGold, fontWeight = FontWeight.Bold)
                    Text("Total room gift value: %,d coins".format(roomGiftCoins))
                    Text("Room EXP earned: %,d".format(roomExp))
                    Text("Conversion: 10 room gift coins = 1 Room EXP")
                    if (roomExpToNextLevel == null) {
                        Text("This room has reached the maximum level.")
                    } else {
                        Text("Progress in this level: %,d / %,d EXP".format(roomExpIntoLevel, RoomLevelProgression.EXP_PER_LEVEL))
                        Text("EXP needed for Level ${roomLevel + 1}: %,d".format(roomExpToNextLevel))
                        androidx.compose.material3.LinearProgressIndicator(
                            progress = { roomExpIntoLevel.toFloat() / RoomLevelProgression.EXP_PER_LEVEL.toFloat() },
                            modifier = Modifier.fillMaxWidth(),
                            color = roomLevelPalette(roomLevel).first()
                        )
                    }
                    Text(
                        "Room EXP is separate from every user's personal level and EXP.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showRoomExpDetails = false }) { Text("Close") }
            }
        )
    }

    if (showRoomInfo) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showRoomInfo = false },
            title = { Text("Room information") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Name: ${currentRoom.title}")
                    Text("Category: ${currentRoom.category}")
                    Text("Room ID: ${currentRoom.publicRoomId.ifBlank { currentRoom.id }}")
                    if (currentRoom.announcement.isNotBlank()) Text("Announcement: ${currentRoom.announcement}")
                    Text("Online users: ${computedOnlineUsers.size}")
                    if (isOwner) {
                        OutlinedButton(
                            onClick = { showRoomBlocklist = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.Block, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Blocklist (${currentRoom.bannedUserIds.size})")
                        }
                    }
                    if (isManager) {
                        HorizontalDivider()
                        Text("Room controls", fontWeight = FontWeight.Bold)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Partner Seat Enable/Disable", style = MaterialTheme.typography.bodyMedium)
                                Text("Show the owner's partner seat", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = currentRoom.partnerSeatEnabled,
                                onCheckedChange = { enabled ->
                                    FirebaseFirestore.getInstance().collection("rooms").document(currentRoom.id)
                                        .update(
                                            buildMap<String, Any> {
                                                put("partnerSeatEnabled", enabled)
                                                if (enabled) put("partnerSeatLocked", false)
                                                put("updatedAt", com.google.firebase.firestore.FieldValue.serverTimestamp())
                                            }
                                        )
                                        .addOnFailureListener { error -> scope.launch { snackbarHostState.showSnackbar(error.localizedMessage ?: "Partner Seat setting failed") } }
                                }
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Partner Seat Lock/Unlock", style = MaterialTheme.typography.bodyMedium)
                                Text("Lock the partner seat against joining", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = currentRoom.partnerSeatLocked,
                                enabled = currentRoom.partnerSeatEnabled,
                                onCheckedChange = { locked ->
                                    FirebaseFirestore.getInstance().collection("rooms").document(currentRoom.id)
                                        .update(mapOf("partnerSeatLocked" to locked, "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()))
                                        .addOnFailureListener { error -> scope.launch { snackbarHostState.showSnackbar(error.localizedMessage ?: "Partner Seat lock failed") } }
                                }
                            )
                        }
                        Text("PK duration", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(5L, 10L, 15L).forEach { minutes ->
                                TextButton(
                                    onClick = {
                                        FirebaseFirestore.getInstance().collection("rooms").document(currentRoom.id)
                                            .update(mapOf("pkDurationMinutes" to minutes, "updatedAt" to FieldValue.serverTimestamp()))
                                            .addOnFailureListener { error -> scope.launch { snackbarHostState.showSnackbar(error.localizedMessage ?: "PK duration update failed") } }
                                    },
                                    enabled = isManager && !currentRoom.pkEnabled
                                ) {
                                    Text(if (currentRoom.pkDurationMinutes == minutes) "✓ $minutes min" else "$minutes min")
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("PK Mode", style = MaterialTheme.typography.bodyMedium)
                                Text("Enable or disable PK battles in this room", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = currentRoom.pkEnabled,
                                onCheckedChange = { enabled ->
                                    val updates = if (enabled) mapOf(
                                        "pkEnabled" to true,
                                        "pkStartedAt" to FieldValue.serverTimestamp(),
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    ) else mapOf(
                                        "pkEnabled" to false,
                                        "pkStartedAt" to null,
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                    FirebaseFirestore.getInstance().collection("rooms").document(currentRoom.id)
                                        .update(updates)
                                        .addOnFailureListener { error -> scope.launch { snackbarHostState.showSnackbar(error.localizedMessage ?: "PK setting failed") } }
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showRoomInfo = false }) { Text("Close") }
            }
        )
    }

    if (showRoomBlocklist) {
        AlertDialog(
            onDismissRequest = { showRoomBlocklist = false },
            title = { Text("Room Blocklist") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (currentRoom.bannedUserIds.isEmpty()) {
                        Text("No blocked users.")
                    } else {
                        currentRoom.bannedUserIds.forEach { blockedId ->
                            val blockedProfile = currentRoom.bannedUserProfiles[blockedId].orEmpty()
                            val blockedName = blockedProfile["username"].orEmpty().ifBlank { blockedId }
                            val blockedAvatar = blockedProfile["avatarUrl"].orEmpty()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AsyncImage(
                                    model = blockedAvatar.takeIf { it.isNotBlank() },
                                    contentDescription = "$blockedName profile photo",
                                    modifier = Modifier.size(42.dp).clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(blockedName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("ID: $blockedId", style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                TextButton(onClick = { onUnblockRoomMember(blockedId) }) {
                                    Text("Unblock")
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showRoomBlocklist = false }) { Text("Close") }
            }
        )
    }

    if (showOnlineMembers) {
        val firstOpenSeat = VoiceStage.findAvailableSpeakerSeat(currentStage)
        RoomOnlineMembersSheet(
            isHost = isManager,
            isOwner = isOwner,
            currentUserId = currentUser.userId,
            onlineUsers = computedOnlineUsers,
            listeners = listeners,
            hasOpenSpeakerSeat = firstOpenSeat != null,
            onAssignListenerToOpenSeat = { listener ->
                firstOpenSeat?.let { openSeat ->
                    onHostAssignUserToSeat(
                        openSeat.seatIndex.toInt(),
                        listener.userId,
                        listener.username,
                        listener.avatarUrl,
                        listener.vipLevel,
                        listener.gender
                    )
                    showOnlineMembers = false
                }
            },
            onOpenUserProfile = onOpenUserProfile,
            onToggleRoomAdmin = onPromoteOrDemoteAdmin,
            onReportListener = { listener: RoomListener ->
                showOnlineMembers = false
                reportTarget = Triple("USER", listener.userId, listener.username)
            },
            blockedUserIds = blockedUserIds,
            onBlockListener = { listener ->
                onBlockUser(listener.userId)
            },
            onUnblockListener = { listener -> onUnblockUser(listener.userId) },
            onKickMember = onKickMember,
            onDismiss = { showOnlineMembers = false }
        )
    }


    if (showRoomControlMenu) {
        Dialog(onDismissRequest = { showRoomControlMenu = false }) {
            Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = Color(0xFF0B1230),
                border = BorderStroke(1.5.dp, Brush.linearGradient(listOf(Color(0xFF53DFFF), Color(0xFFB66BFF), Color(0xFFFF68C8)))),
                shadowElevation = 22.dp) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("ROOM CONTROLS", color = Color(0xFFFFDFA3), fontSize = 17.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        RoomControlMenuTile("♫", "MUSIC", Color(0xFFB83CFF), Color(0xFF35DFFF), Modifier.weight(1f)) { showRoomControlMenu = false; showRoomMusic = true }
                        if (isManager) {
                            RoomControlMenuTile("PK", "PK MODE", Color(0xFF168BFF), Color(0xFFFF673F), Modifier.weight(1f)) { showRoomControlMenu = false; showPkControls = true }
                        }
                    }
                    if (isManager) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            RoomControlMenuTile("♡", "PARTNER SEAT", Color(0xFFFFB84D), Color(0xFFFFE8A6), Modifier.weight(1f)) { showRoomControlMenu = false; showPartnerSeatActions = true }
                            RoomControlMenuTile("⚙", "ROOM SETTINGS", Color(0xFF8B57FF), Color(0xFF49DFFF), Modifier.weight(1f)) { showRoomControlMenu = false; showHostSettings = true }
                        }
                    }
                    TextButton(onClick = { showRoomControlMenu = false }, modifier = Modifier.align(Alignment.End)) { Text("Close", color = Color(0xFF9FEAFF)) }
                }
            }
        }
    }

    if (showPkControls && isManager) {
        Dialog(onDismissRequest = { showPkControls = false }) {
            Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = Color(0xFF0B1230),
                border = BorderStroke(1.5.dp, Brush.linearGradient(listOf(Color(0xFF57DFFF), Color(0xFFB45EFF), Color(0xFFFF6A83)))),
                shadowElevation = 22.dp) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text("PK", Modifier.align(Alignment.CenterHorizontally), color = Color(0xFFFFC1A0), fontSize = 36.sp, fontWeight = FontWeight.Black)
                    Text("PK MODE CONTROLS", Modifier.align(Alignment.CenterHorizontally), color = Color(0xFFFFDFA3), fontSize = 18.sp, fontWeight = FontWeight.Black)
                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Text("PK Duration", color = Color(0xFFFFDFA3), fontWeight = FontWeight.Bold)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            listOf(5L, 10L, 15L).forEach { minutes ->
                                val selected = currentRoom.pkDurationMinutes == minutes
                                Surface(Modifier.weight(1f).clickable(enabled = !currentRoom.pkEnabled) {
                                    FirebaseFirestore.getInstance().collection("rooms").document(currentRoom.id)
                                        .update(mapOf("pkDurationMinutes" to minutes, "updatedAt" to FieldValue.serverTimestamp()))
                                        .addOnFailureListener { error -> scope.launch { snackbarHostState.showSnackbar(error.localizedMessage ?: "PK duration update failed") } }
                                }, shape = RoundedCornerShape(18.dp), color = if (selected) Color(0xFF8A35D8) else Color(0xFF17274B),
                                    border = BorderStroke(1.dp, if (selected) Color(0xFF56E9FF) else Color(0xFF7B6BBA))) {
                                    Text("${if (selected) "✓ " else ""}${minutes} min", Modifier.padding(vertical = 10.dp), color = Color.White, textAlign = TextAlign.Center, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        if (currentRoom.pkEnabled) Text("Duration cannot be changed while PK is running.", color = Color(0xFFB8B4D5), fontSize = 11.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("PK Mode", color = Color(0xFFFFDFA3), fontWeight = FontWeight.Bold)
                            Text("Enable or disable PK battles in this room", color = Color(0xFFB8B4D5), fontSize = 12.sp)
                        }
                        Switch(checked = currentRoom.pkEnabled, onCheckedChange = { enabled ->
                            val updates = if (enabled) mapOf("pkEnabled" to true, "pkStartedAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp())
                            else mapOf("pkEnabled" to false, "pkStartedAt" to null, "updatedAt" to FieldValue.serverTimestamp())
                            FirebaseFirestore.getInstance().collection("rooms").document(currentRoom.id).update(updates)
                                .addOnFailureListener { error -> scope.launch { snackbarHostState.showSnackbar(error.localizedMessage ?: "PK setting failed") } }
                        })
                    }
                    TextButton(onClick = { showPkControls = false }, Modifier.align(Alignment.End)) { Text("Close", color = Color(0xFF9FEAFF)) }
                }
            }
        }
    }


    if (showPartnerSeatActions && isManager) {
        Dialog(onDismissRequest = { showPartnerSeatActions = false }) {
            Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = Color(0xFF0B1230),
                border = BorderStroke(1.5.dp, Brush.linearGradient(listOf(Color(0xFFFFD77A), Color(0xFFB45EFF), Color(0xFF4EDFFF)))),
                shadowElevation = 22.dp) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(15.dp)) {
                    Text("♡", Modifier.align(Alignment.CenterHorizontally), color = Color(0xFFFFD77A), fontSize = 38.sp)
                    Text("PARTNER SEAT CONTROLS", Modifier.align(Alignment.CenterHorizontally), color = Color(0xFFFFDFA3), fontSize = 17.sp, fontWeight = FontWeight.Black)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Partner Seat Visibility", color = Color(0xFFFFDFA3), fontWeight = FontWeight.Bold)
                            Text("Show on stage", color = Color.White, fontSize = 13.sp)
                        }
                        Switch(checked = currentRoom.partnerSeatEnabled, onCheckedChange = { enabled ->
                            FirebaseFirestore.getInstance().collection("rooms").document(currentRoom.id).update(buildMap<String, Any> {
                                put("partnerSeatEnabled", enabled)
                                if (enabled) put("partnerSeatLocked", false)
                                put("updatedAt", FieldValue.serverTimestamp())
                            }).addOnFailureListener { error -> scope.launch { snackbarHostState.showSnackbar(error.localizedMessage ?: "Partner Seat setting failed") } }
                        })
                    }
                    HorizontalDivider(color = Color(0xFF39466D))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Seat Management", color = Color(0xFFFFDFA3), fontWeight = FontWeight.Bold)
                            Text("Lock seat", color = Color.White, fontSize = 13.sp)
                        }
                        Switch(checked = currentRoom.partnerSeatLocked, enabled = currentRoom.partnerSeatEnabled, onCheckedChange = { locked ->
                            FirebaseFirestore.getInstance().collection("rooms").document(currentRoom.id)
                                .update(mapOf("partnerSeatLocked" to locked, "updatedAt" to FieldValue.serverTimestamp()))
                                .addOnFailureListener { error -> scope.launch { snackbarHostState.showSnackbar(error.localizedMessage ?: "Partner Seat lock failed") } }
                        })
                    }
                    Text("Locking the seat prevents other users from joining the partner seat.", color = Color(0xFFBDB7DB), fontSize = 12.sp, lineHeight = 17.sp)
                    if (partnerSeat?.isOccupied == true) {
                        TextButton(onClick = { onModeratePartnerSeat(!partnerSeat.muted, false); showPartnerSeatActions = false }) {
                            Text(if (partnerSeat.muted) "Unmute partner microphone" else "Mute partner microphone", color = Color(0xFF9FEAFF))
                        }
                    }
                    TextButton(onClick = { showPartnerSeatActions = false; inviteTargetSeatIndex = 9 }) { Text("Invite to Partner Seat", color = Color(0xFF9FEAFF)) }
                    TextButton(onClick = { showPartnerSeatActions = false }, Modifier.align(Alignment.End)) { Text("Close", color = Color(0xFF9FEAFF)) }
                }
            }
        }
    }

    activeSeatDialog?.let { seat ->
        SpeakerSeatActionDialog(
            seat = seat,
            isCurrentUserHost = isManager,
            isCurrentUserOwner = isOwner,
            isOccupantRoomAdmin = !seat.isHostSeat && currentRoom.isRoomAdmin(seat.occupantId),
            ownerOnline = if (seat.isHostSeat) currentRoom.effectiveOwnerOnline else true,
            isMySeat = seat.occupantId == currentUser.userId,
            onDismiss = { activeSeatDialog = null },
            onToggleMute = { onToggleSeatMute(seat) },
            onRemoveFromSeat = {
                if (seat.occupantId == currentUser.userId) {
                    onVacateSpeakerSeat(seat.seatIndex.toInt())
                } else {
                    onHostRemoveSpeaker(seat.seatIndex.toInt())
                }
            },
            onToggleRoomAdmin = { promote ->
                onPromoteOrDemoteAdmin(seat.occupantId, seat.occupantName, promote)
            },
            onQuickGift = {
                preselectedGiftRecipientId = seat.occupantId
                showGiftSheet = true
            },
            onViewProfile = onOpenUserProfile?.let { openProfile ->
                { openProfile(seat.occupantId) }
            },
            onReportUser = {
                reportTarget = Triple("USER", seat.occupantId, seat.occupantName)
            },
            onBlockUser = {
                onBlockUser(seat.occupantId)
            },
            onKickUser = { onKickMember(seat.occupantId) },
            canKickOccupant = isOwner || !currentRoom.isRoomAdmin(seat.occupantId)
        )
    }

    RoomMusicPanel(
        roomId = currentRoom.id,
        visible = showRoomMusic,
        roomMusic = roomMusic,
        // Adding is available to any occupied host/speaker/partner seat.
        // Management is checked per track inside RoomMusicPanel.
        canAdd = mySeat?.isOccupied == true || partnerSeat?.occupantId == currentUser.userId,
        isManager = isManager,
        currentUserId = currentUser.userId,
        canUpload = mySeat?.isOccupied == true || partnerSeat?.occupantId == currentUser.userId,
        onUpdateRoomMusic = onUpdateRoomMusic,
        onUpdateRoomMusicLoop = onUpdateRoomMusicLoop,
        onAddTrackToQueue = onAddTrackToQueue,
        onEnqueueTrackToQueue = onEnqueueTrackToQueue,
        onAdvanceQueue = onAdvanceRoomMusicQueue,
        onDismiss = { showRoomMusic = false }
    )

    reportTarget?.let { (type, id, name) ->
        ReportUserOrRoomDialog(
            targetName = name,
            onDismiss = { reportTarget = null },
            onSubmit = { reason, details ->
                onSubmitReport(type, id, name, reason, details)
                reportTarget = null
            }
        )
    }

}

@Composable
private fun LiveKitStatusPill(
    state: VoiceConnectionState,
    hasAudioPermission: Boolean,
    onOpenGuide: () -> Unit
) {
    val (label, tint) = when (state) {
        is VoiceConnectionState.Connected ->
            "Agora Voice Connected · ${if (hasAudioPermission) "Mic Ready" else "Mic Permission Needed"}" to VibeEmerald
        is VoiceConnectionState.Connecting ->
            "Connecting Agora Audio..." to VibeCyan
        is VoiceConnectionState.Unconfigured ->
            "Voice service not configured yet" to VibeGold
        is VoiceConnectionState.Error ->
            "Agora Audio: ${state.message}" to VibeCoral
        VoiceConnectionState.Disconnected ->
            "Agora Ready" to VibeCyan
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = tint.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenGuide)
            .testTag("livekit_status_banner")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = tint,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}


@Composable
private fun MusicNotePulse(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "music_note_pulse")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(520), repeatMode = RepeatMode.Reverse),
        label = "music_note_alpha"
    )
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        listOf(
            Alignment.TopCenter,
            Alignment.CenterEnd,
            Alignment.BottomCenter,
            Alignment.CenterStart
        ).forEachIndexed { index, alignment ->
            Icon(
                imageVector = Icons.Filled.MusicNote,
                contentDescription = if (index == 0) "Music playing" else null,
                tint = if (index % 2 == 0) VibeCyan.copy(alpha = alpha) else VibePink.copy(alpha = alpha),
                modifier = Modifier
                    .align(alignment)
                    .size(13.dp)
            )
        }
    }
}

@Composable
private fun VoiceActivityRings(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "voice_activity_rings")
    val firstProgress by transition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.55f,
        animationSpec = infiniteRepeatable(tween(900), repeatMode = RepeatMode.Restart),
        label = "voice_ring_one"
    )
    val secondProgress by transition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.55f,
        animationSpec = infiniteRepeatable(tween(900, delayMillis = 450), repeatMode = RepeatMode.Restart),
        label = "voice_ring_two"
    )
    Canvas(modifier = modifier) {
        // Start near the avatar edge and expand well beyond it like the old seat wavefront.
        val baseRadius = size.minDimension * 0.42f
        drawCircle(
            color = VibeCyan.copy(alpha = (1f - (firstProgress - 0.88f) / 0.67f) * 0.82f),
            radius = baseRadius * firstProgress,
            style = Stroke(width = 2.dp.toPx())
        )
        drawCircle(
            color = VibeViolet.copy(alpha = (1f - (secondProgress - 0.88f) / 0.67f) * 0.82f),
            radius = baseRadius * secondProgress,
            style = Stroke(width = 2.dp.toPx())
        )
    }
}

private fun agoraUidForUser(userId: String): Int {
    if (userId.isBlank()) return -1
    val digest = MessageDigest.getInstance("SHA-256").digest(userId.toByteArray(Charsets.UTF_8))
    return (ByteBuffer.wrap(digest, 0, 4).int and 0x7fffffff).takeIf { it != 0 } ?: 1
}

@Composable
private fun RelationshipHeartCharm(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "relationship-heart-charm")
    val scale by transition.animateFloat(
        initialValue = 0.9f, targetValue = 1.1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "relationship-heart-scale"
    )
    Box(
        modifier = modifier.size(20.dp).graphicsLayer { scaleX = scale; scaleY = scale }
            .background(Color(0xFF3B1027).copy(alpha = 0.92f), CircleShape),
        contentAlignment = Alignment.Center
    ) { Text("♥", color = Color(0xFFFF5A9E), fontSize = 12.sp, fontWeight = FontWeight.Black) }
}

@Composable
private fun SeatPairHeartbeatVeins(modifier: Modifier = Modifier, pairsPerRow: Int = 2) {
    val transition = rememberInfiniteTransition(label = "seat-pair-heartbeat")
    val pulse by transition.animateFloat(
        initialValue = 0.45f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(850, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "seat-pair-heartbeat-pulse"
    )
    val flow by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1700, easing = LinearEasing), RepeatMode.Restart),
        label = "seat-pair-heartbeat-flow"
    )
    Canvas(modifier = modifier) {
        val d = density
        val y = 36f * d
        val centers = if (pairsPerRow == 1) {
            listOf(size.width * 0.25f to size.width * 0.75f)
        } else {
            listOf(
                size.width * 0.125f to size.width * 0.375f,
                size.width * 0.625f to size.width * 0.875f
            )
        }
        centers.forEach { (leftCenter, rightCenter) ->
            // Normal seat avatars are 64dp: terminate on their actual outer edges.
            val start = leftCenter + 32f * d
            val end = rightCenter - 32f * d
            if (end <= start) return@forEach
            val mid = (start + end) / 2f
            val wire = Path().apply {
                moveTo(start, y)
                lineTo(mid - 16f * d, y)
                lineTo(mid - 9f * d, y - 5f * d)
                lineTo(mid - 4f * d, y + 5f * d)
                lineTo(mid + 1f * d, y - 10f * d)
                lineTo(mid + 7f * d, y + 7f * d)
                lineTo(mid + 12f * d, y)
                lineTo(end, y)
            }
            drawPath(wire, Color(0xFF75F4FF).copy(alpha = 0.32f * pulse), style = Stroke(width = 6f * d, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(wire, Color(0xFFE8FFFF).copy(alpha = 0.98f), style = Stroke(width = 1.55f * d, cap = StrokeCap.Round, join = StrokeJoin.Round))
            val markerX = start + 3f * d + ((end - start - 6f * d) * flow)
            drawCircle(Color.White.copy(alpha = pulse), 2.1f * d, Offset(markerX, y))
        }
    }
}

@Composable
private fun HostPartnerHeartbeatConnector(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "host-partner-heartbeat")
    val pulse by transition.animateFloat(
        initialValue = 0.45f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(850, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "host-partner-heartbeat-pulse"
    )
    val flow by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1700, easing = LinearEasing), RepeatMode.Restart),
        label = "host-partner-heartbeat-flow"
    )
    Canvas(modifier = modifier) {
        val d = density
        // Match the normal-seat ECG wire span exactly: normal wire endpoints
        // are 32dp inside the 12.5% / 37.5% seat centers. Host/partner
        // avatar centers are positioned to preserve that same edge-to-edge span.
        val start = size.width * 0.375f + 32f * d
        val end = size.width * 0.625f - 32f * d
        if (end <= start) return@Canvas
        val y = 41.5f * d
        val mid = (start + end) / 2f
        val wire = Path().apply {
            moveTo(start, y)
            lineTo(mid - 16f * d, y)
            lineTo(mid - 9f * d, y - 5f * d)
            lineTo(mid - 4f * d, y + 5f * d)
            lineTo(mid + 1f * d, y - 10f * d)
            lineTo(mid + 7f * d, y + 7f * d)
            lineTo(mid + 12f * d, y)
            lineTo(end, y)
        }
        drawPath(wire, Color(0xFF75F4FF).copy(alpha = 0.32f * pulse), style = Stroke(width = 6f * d, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(wire, Color(0xFFE8FFFF).copy(alpha = 0.98f), style = Stroke(width = 1.55f * d, cap = StrokeCap.Round, join = StrokeJoin.Round))
        val markerX = start + 2f * d + ((end - start - 4f * d) * flow)
        drawCircle(Color.White.copy(alpha = pulse), 2.1f * d, Offset(markerX, y))
    }
}

@Composable
private fun PkCaptainTile(
    avatarUrl: String,
    username: String,
    vipLevel: Long,
    frameColorArgb: Long?,
    teamColor: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(104.dp), contentAlignment = Alignment.Center) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = CircleShape,
                color = teamColor.copy(alpha = 0.16f),
                border = BorderStroke(3.dp, teamColor)
            ) {}
            VibeAvatar(
                avatarUrl = avatarUrl,
                username = username,
                size = 86.dp,
                vipLevel = vipLevel,
                frameColorArgb = frameColorArgb
            )
        }
        Text(
            username.ifBlank { "Team Captain" },
            color = Color.White,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PkBattleTeamPanel(
    modifier: Modifier = Modifier,
    title: String,
    seats: List<VoiceSeat>,
    teamColor: Color,
    isRoomAdmin: (VoiceSeat) -> Boolean,
    isSpeaking: (VoiceSeat) -> Boolean,
    roomMusic: RoomMusicState?,
    giftTransactions: List<GiftTransaction>,
    onOpenUserProfile: (String) -> Unit,
    onSeatClick: (VoiceSeat) -> Unit,
    onGiftClick: (VoiceSeat) -> Unit
) {
    val ranking = remember(seats, giftTransactions) {
        val seatByUser = seats.filter { it.isOccupied }.associateBy { it.occupantId }
        giftTransactions.asSequence()
            .filter { it.recipientId in seatByUser.keys }
            .groupBy { it.recipientId }
            .mapNotNull { (userId, gifts) ->
                val seat = seatByUser[userId] ?: return@mapNotNull null
                val totalCoins = gifts.sumOf { it.coinCost.coerceAtLeast(0L) }
                PkRecipientRank(userId, seat.occupantName.ifBlank { gifts.lastOrNull()?.recipientName.orEmpty() }, seat.occupantAvatarUrl, totalCoins / CharmProgression.COINS_PER_CHARM)
            }
            .filter { it.charms > 0L }
            .sortedByDescending { it.charms }
    }
    Surface(modifier, shape = RoundedCornerShape(13.dp), color = teamColor.copy(alpha = 0.13f), border = BorderStroke(1.dp, teamColor.copy(alpha = 0.85f))) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 3.dp, vertical = 5.dp), verticalArrangement = Arrangement.spacedBy(3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                title,
                color = teamColor,
                fontWeight = FontWeight.ExtraBold,
                style = MaterialTheme.typography.titleSmall.copy(letterSpacing = 1.1.sp)
            )
            seats.chunked(2).forEach { pair ->
                Box(Modifier.fillMaxWidth()) {
                    SeatPairHeartbeatVeins(Modifier.fillMaxWidth().height(70.dp), pairsPerRow = 1)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        pair.forEach { seat ->
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                SpeakerSeatTile(
                                    seat,
                                    isRoomAdmin = seat.isOccupied && isRoomAdmin(seat),
                                    isSpeaking = isSpeaking(seat),
                                    roomMusic = roomMusic,
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { onSeatClick(seat) }
                                )
                                Surface(
                                    modifier = Modifier.padding(top = 1.dp).fillMaxWidth(0.88f).clickable { onGiftClick(seat) },
                                    shape = RoundedCornerShape(50),
                                    color = teamColor.copy(alpha = 0.95f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CardGiftcard,
                                        contentDescription = "Send gift",
                                        tint = Color.White,
                                        modifier = Modifier.padding(vertical = 3.dp).size(15.dp)
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
            if (ranking.isNotEmpty()) {
                HorizontalDivider(color = teamColor.copy(alpha = 0.45f))
                ranking.take(3).forEachIndexed { index, rank ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                            .clickable { onOpenUserProfile(rank.userId) }
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text("${index + 1}", color = teamColor, fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelSmall)
                        VibeAvatar(avatarUrl = rank.avatarUrl, username = rank.username, size = 24.dp)
                        Text(rank.username, modifier = Modifier.weight(1f), color = Color.White, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

private data class PkRecipientRank(
    val userId: String,
    val username: String,
    val avatarUrl: String,
    val charms: Long
)

@Composable
private fun DedicatedPartnerSeatVein(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "dedicated-partner-vein")
    val pulse by transition.animateFloat(
        initialValue = 0.18f,
        targetValue = 0.58f,
        animationSpec = infiniteRepeatable(
            tween(1700, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "dedicated-partner-vein-pulse"
    )
    val flow by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(2300, easing = FastOutSlowInEasing),
            RepeatMode.Restart
        ),
        label = "dedicated-partner-vein-flow"
    )
    Canvas(modifier = modifier) {
        val d = density
        val y = size.height * 0.43f
        val start = Offset(0f, y)
        val end = Offset(size.width, y)
        val mid = size.width * 0.5f
        val path = Path().apply {
            moveTo(start.x, start.y)
            lineTo(mid - 18f * d, y)
            lineTo(mid - 12f * d, y - 7f * d)
            lineTo(mid - 5f * d, y + 9f * d)
            lineTo(mid + 2f * d, y - 12f * d)
            lineTo(mid + 9f * d, y + 6f * d)
            lineTo(mid + 16f * d, y)
            lineTo(end.x, end.y)
        }
        drawPath(path, Color(0xFFFF5A9E).copy(alpha = pulse * 0.24f),
            style = Stroke(width = 8f * d, cap = StrokeCap.Round))
        drawPath(path, Color(0xFFFFD9E9).copy(alpha = pulse),
            style = Stroke(width = 2f * d, cap = StrokeCap.Round))
        val marker = Offset(size.width * flow, y)
        drawCircle(Color(0xFFFFB4D5).copy(alpha = pulse), 3f * d, marker)
        val heartScale = 1f + pulse * 0.16f
        drawCircle(Color(0xFFFF5A9E).copy(alpha = pulse), 4.2f * d * heartScale,
            Offset(mid, y - 1f * d))
    }
}

@Composable
private fun RelationshipHeartVein(partnerSeatIndex: Int, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "relationship-heart-vein")
    val pulse by transition.animateFloat(
        initialValue = 0.28f, targetValue = 0.82f,
        animationSpec = infiniteRepeatable(tween(1450, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "relationship-heart-vein-pulse"
    )
    val flow by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "relationship-heart-vein-flow"
    )
    Canvas(modifier = modifier) {
        val density = this.density
        val host = Offset(size.width * 0.5f, 62f * density)
        val column = ((partnerSeatIndex - 1).coerceIn(0, 7) % 4)
        val target = Offset(
            size.width * ((column + 0.5f) / 4f),
            (if (partnerSeatIndex <= 4) 190f else 270f) * density
        )
        val midX = (host.x + target.x) * 0.5f
        val midY = (host.y + target.y) * 0.5f
        val bend = (if (target.x >= host.x) 1f else -1f) * 13f * density
        // A soft double curve gives the connecting vein a subtle heart-like pulse.
        val path = Path().apply {
            moveTo(host.x, host.y)
            cubicTo(
                host.x + bend, host.y + 38f * density,
                midX + bend, midY - 24f * density,
                midX, midY
            )
            cubicTo(
                midX - bend, midY + 24f * density,
                target.x - bend, target.y - 38f * density,
                target.x, target.y
            )
        }
        drawPath(path, Color(0xFFFF4F98).copy(alpha = pulse * 0.20f), style = Stroke(width = 9f * density, cap = StrokeCap.Round))
        drawPath(path, Color(0xFFFF77B5).copy(alpha = pulse), style = Stroke(width = 2.1f * density, cap = StrokeCap.Round))
        val marker = Offset(
            host.x + (target.x - host.x) * flow,
            host.y + (target.y - host.y) * flow
        )
        drawCircle(Color(0xFFFFB4D5).copy(alpha = pulse), radius = 3.1f * density, center = marker)
    }
}

@Composable
private fun PartnerSeatTile(
    partnerSeat: PartnerSeatState?,
    modifier: Modifier = Modifier,
    isSpeaking: Boolean = false,
    roomMusic: RoomMusicState? = null,
    activeEmojiId: String = "",
    emojiEventId: String = "",
    isLocked: Boolean,
    isOwner: Boolean,
    isMySeat: Boolean = false,
    isManager: Boolean = false,
    onModerate: (muted: Boolean?, remove: Boolean) -> Unit = { _, _ -> },
    onInviteClick: () -> Unit = {},
    onClick: () -> Unit = {}
) {
    Column(
        modifier = modifier
            .clickable(
                enabled = isManager || (!isOwner && (!isLocked || isMySeat)),
                onClick = onClick
            )
            .testTag("dedicated_partner_seat"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier.size(83.dp),
                contentAlignment = Alignment.Center
            ) {
                val isMusicPlayingHere = partnerSeat?.isOccupied == true &&
                    roomMusic?.status == "PLAYING" &&
                    roomMusic.updatedBy == partnerSeat.occupantId
                if (partnerSeat?.isOccupied == true && (isSpeaking || isMusicPlayingHere)) {
                    VoiceActivityRings(modifier = Modifier.size(79.dp))
                }
                if (isMusicPlayingHere) {
                    MusicNotePulse(modifier = Modifier.size(79.dp))
                }
                if (partnerSeat?.isOccupied == true) {
                    VibeAvatar(
                        avatarUrl = partnerSeat.occupantAvatarUrl,
                        username = partnerSeat.occupantName,
                        size = 75.dp,
                        vipLevel = partnerSeat.occupantVipLevel,
                        speaking = isSpeaking,
                        userId = partnerSeat.occupantId
                    )
                } else {
                    Surface(
                        modifier = Modifier.size(75.dp),
                        shape = CircleShape,
                        color = Color(0xFF32145F).copy(alpha = 0.22f),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isLocked) VibePink.copy(alpha = 0.55f) else VibeCyan.copy(alpha = 0.55f)
                        )
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isLocked) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = "Partner seat locked",
                                    tint = Color(0xFFFF9CC8),
                                    modifier = Modifier.size(25.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = "Join partner seat",
                                    tint = Color(0xFF00D5E8),
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                    }
                }
                if (activeEmojiId.isNotBlank()) {
                    AnimatedSeatEmoji(activeEmojiId, emojiEventId, Modifier.align(Alignment.TopCenter))
                }
            }
        }
        Text(
            partnerSeat?.takeIf { it.isOccupied }?.occupantName ?: "Partner",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        val seatStatus = when {
            isLocked -> "Locked"
            partnerSeat?.isOccupied == true && partnerSeat.muted -> "Mic off"
            else -> null
        }
        if (seatStatus != null) {
            Text(
                seatStatus,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

    }
}

@Composable
private fun MascotReactionGraphic(
    emojiId: String,
    modifier: Modifier = Modifier
) {
    // Each reaction uses its own original kitten artwork. Keep the artwork
    // untouched: no synthetic eyes, mouth, scaling, bouncing, or rotation.
    val imageRes = when (emojiId) {
        "laugh" -> R.drawable.emoji_laugh
        "cry" -> R.drawable.emoji_cry
        "sing" -> R.drawable.emoji_sing
        "sleep" -> R.drawable.emoji_sleep
        "eat" -> R.drawable.emoji_eat
        "angry" -> R.drawable.emoji_angry
        "love" -> R.drawable.emoji_love
        "hug" -> R.drawable.emoji_hug
        "party" -> R.drawable.emoji_party
        "dizzy" -> R.drawable.emoji_dizzy
        "hype" -> R.drawable.emoji_hype
        "celebrate" -> R.drawable.emoji_celebrate
        else -> R.drawable.emoji_laugh
    }
    Image(
        painter = painterResource(id = imageRes),
        contentDescription = "$emojiId reaction",
        modifier = modifier,
        contentScale = ContentScale.Fit
    )
}

@Composable
private fun AnimatedSeatEmoji(emojiId: String, eventId: String, modifier: Modifier = Modifier) {
    var visible by remember(eventId) { mutableStateOf(true) }
    LaunchedEffect(eventId) {
        delay(3200L)
        visible = false
    }
    val motion = rememberInfiniteTransition(label = "seat-reaction-effects")
    val phase by motion.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(1050),
            RepeatMode.Restart
        ),
        label = "reaction-effect-phase"
    )
    val sparkleAlpha by motion.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(520, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "reaction-sparkle-alpha"
    )
    if (visible) {
        Box(
            modifier = modifier.size(92.dp),
            contentAlignment = Alignment.Center
        ) {
            // The mascot itself stays anchored: only its reaction props/effects move.
            MascotReactionGraphic(emojiId, Modifier.fillMaxSize())
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                fun point(x: Float, y: Float) = Offset(w * x, h * y)
                when (emojiId) {
                    "cry" -> {
                        // Two visible tear streams fall from the eyes and fade near the chin.
                        repeat(2) { index ->
                            val p = (phase + index * 0.48f) % 1f
                            val x = if (index == 0) 0.36f else 0.64f
                            val y = 0.43f + p * 0.43f
                            val tear = Path().apply {
                                moveTo(w * x, h * y)
                                cubicTo(w * (x - .09f), h * (y - .12f), w * (x - .04f), h * (y - .20f), w * x, h * (y - .22f))
                                cubicTo(w * (x + .06f), h * (y - .13f), w * (x + .08f), h * (y - .06f), w * x, h * y)
                                close()
                            }
                            drawPath(tear, Color(0xFF69D9FF).copy(alpha = 1f - p * .45f))
                            drawCircle(Color.White.copy(alpha = 1f - p), w * .012f, point(x - .018f, y - .12f))
                        }
                    }
                    "angry" -> {
                        // Rising layered flame tongues above the mascot; no mascot movement.
                        repeat(3) { index ->
                            val flicker = ((phase + index * .31f) % 1f)
                            val x = .27f + index * .23f
                            val baseY = .38f
                            val tipY = .10f + flicker * .10f
                            val flame = Path().apply {
                                moveTo(w * (x - .12f), h * baseY)
                                cubicTo(w * (x - .18f), h * (baseY - .12f), w * (x - .02f), h * (tipY + .08f), w * x, h * tipY)
                                cubicTo(w * (x + .13f), h * (tipY + .14f), w * (x + .15f), h * (baseY - .08f), w * (x + .12f), h * baseY)
                                close()
                            }
                            drawPath(flame, if (index == 1) Color(0xFFFFD45C) else Color(0xFFFF7043), alpha = .92f)
                            val core = Path().apply {
                                moveTo(w * (x - .045f), h * baseY)
                                quadraticTo(w * x, h * (tipY + .12f), w * (x + .045f), h * baseY)
                                close()
                            }
                            drawPath(core, Color(0xFFFFF0A6).copy(alpha = .85f))
                        }
                    }
                    "hype" -> {
                        // A golden arrow visibly travels across the mascot and exits the frame.
                        val travel = phase
                        val startX = -.12f + travel * 1.12f
                        val y = .40f - kotlin.math.sin(travel * Math.PI).toFloat() * .12f
                        val tail = point(startX - .23f, y + .10f)
                        val tip = point(startX, y)
                        drawLine(Color(0xFFFFD36E), tail, tip, strokeWidth = w * .045f, cap = StrokeCap.Round)
                        val arrowHead = Path().apply {
                            moveTo(tip.x, tip.y)
                            lineTo(tip.x - w * .13f, tip.y - h * .045f)
                            lineTo(tip.x - w * .09f, tip.y + h * .07f)
                            close()
                        }
                        drawPath(arrowHead, Color(0xFFFFF0B0))
                        drawLine(Color(0xFFFF8FBF), point(startX - .27f, y + .12f), point(startX - .34f, y + .18f), w * .018f, StrokeCap.Round)
                        drawLine(Color(0xFFFF8FBF), point(startX - .27f, y + .12f), point(startX - .25f, y + .22f), w * .018f, StrokeCap.Round)
                        drawCircle(Color(0xFFFF7DB8).copy(alpha = 1f - travel), w * .035f, point(startX - .38f, y + .18f))
                    }
                    "love", "hug" -> {
                        repeat(3) { index ->
                            val p = (phase + index * .33f) % 1f
                            drawCircle(Color(0xFFFF79B8).copy(alpha = 1f - p), w * (.025f + .012f * (1f - p)), point(.25f + index * .25f, .55f - p * .42f))
                        }
                    }
                    "sing" -> {
                        repeat(2) { index ->
                            val p = (phase + index * .5f) % 1f
                            val x = if (index == 0) .18f else .82f
                            val y = .36f - p * .25f
                            drawCircle(Color(0xFFFFD36E).copy(alpha = 1f - p), w * .035f, point(x, y))
                            drawLine(Color(0xFFFF8AC6), point(x, y), point(x, y - h * .09f), w * .018f, StrokeCap.Round)
                        }
                    }
                    "party", "celebrate" -> {
                        repeat(8) { index ->
                            val p = (phase + index * .13f) % 1f
                            val x = .12f + index * .105f
                            val y = .18f + p * .62f
                            drawCircle(if (index % 2 == 0) Color(0xFFFFD36E) else Color(0xFFFF7DB8), w * .018f, point(x, y), alpha = 1f - p * .55f)
                        }
                    }
                    "sleep" -> {
                        drawCircle(Color(0xFFFFD36E).copy(alpha = 1f - phase), w * .035f, point(.78f, .20f - phase * .16f))
                        drawCircle(Color(0xFFFFD36E).copy(alpha = 1f - phase), w * .022f, point(.88f, .10f - phase * .16f))
                    }
                    "dizzy" -> {
                        repeat(3) { index ->
                            val angle = (phase * 6.28318f) + index * 2.094f
                            val x = .5f + kotlin.math.cos(angle) * .36f
                            val y = .38f + kotlin.math.sin(angle) * .23f
                            drawCircle(Color(0xFFFFD36E).copy(alpha = sparkleAlpha), w * .025f, point(x, y))
                        }
                    }
                    else -> {
                        drawCircle(Color(0xFFFFD36E).copy(alpha = sparkleAlpha), w * .025f, point(.82f, .18f))
                        drawCircle(Color(0xFFFF8FC5).copy(alpha = sparkleAlpha), w * .018f, point(.17f, .42f))
                    }
                }


            }
        }
    }
}

@Composable
private fun HostSeatTile(
    modifier: Modifier = Modifier,
    seat: VoiceSeat,
    ownerOnline: Boolean,
    isSpeaking: Boolean,
    roomMusic: RoomMusicState? = null,
    relationshipActive: Boolean = false,
    activeEmojiId: String = "",
    emojiEventId: String = "",
    hideIdentity: Boolean = false,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag("host_seat_0")
    ) {
        Box(modifier = Modifier.size(83.dp), contentAlignment = Alignment.Center) {
            val isMusicPlayingHere = roomMusic?.status == "PLAYING" && roomMusic.updatedBy == seat.occupantId
            if ((ownerOnline && isSpeaking) || isMusicPlayingHere) {
                VoiceActivityRings(modifier = Modifier.size(79.dp))
            }
            if (isMusicPlayingHere) {
                MusicNotePulse(modifier = Modifier.size(79.dp))
            }
            Box(contentAlignment = Alignment.BottomEnd, modifier = Modifier.alpha(if (ownerOnline) 1f else 0.42f)) {
                VibeAvatar(
                    avatarUrl = seat.occupantAvatarUrl,
                    username = seat.occupantName,
                    size = 75.dp,
                    vipLevel = seat.occupantVipLevel,
                    speaking = ownerOnline && isSpeaking,
                    frameColorArgb = seat.occupantFrameColorArgb,
                    userId = seat.occupantId
                )
                if (relationshipActive) RelationshipHeartCharm(Modifier.align(Alignment.TopEnd))
                if (ownerOnline) {
                    Surface(
                        shape = CircleShape,
                        color = if (seat.muted) VibeCoral else VibeEmerald,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surface)
                    ) {
                        Icon(
                            imageVector = if (seat.muted) Icons.Filled.MicOff else Icons.Filled.Mic,
                            contentDescription = if (seat.muted) "Host muted" else "Host mic active",
                            tint = Color.White,
                            modifier = Modifier.padding(4.dp).size(14.dp)
                        )
                    }
                } else {
                    Surface(
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 5.dp),
                        shape = RoundedCornerShape(5.dp),
                        color = Color.Black.copy(alpha = 0.84f)
                    ) {
                        Text(
                            text = "OFFLINE",
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
            if (activeEmojiId.isNotBlank()) {
                AnimatedSeatEmoji(activeEmojiId, emojiEventId, Modifier.align(Alignment.TopCenter))
            }
        }
        if (!hideIdentity) {
            Spacer(modifier = Modifier.height(6.dp))
            if (seat.occupantVipLevel > 0L) {
                VipShiningNameText(
                    text = seat.occupantName,
                    vipLevel = seat.occupantVipLevel,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    whiteBaseVipShimmer = true,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                Text(
                    text = seat.occupantName,
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SpeakerSeatTile(
    seat: VoiceSeat,
    isRoomAdmin: Boolean = false,
    isSpeaking: Boolean = false,
    roomMusic: RoomMusicState? = null,
    relationshipActive: Boolean = false,
    activeEmojiId: String = "",
    emojiEventId: String = "",
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .padding(horizontal = 3.dp)
            .clickable(onClick = onClick)
            .testTag("speaker_seat_${seat.seatIndex}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (seat.isOccupied) {
            Box(modifier = Modifier.size(72.dp), contentAlignment = Alignment.Center) {
                val isMusicPlayingHere = roomMusic?.status == "PLAYING" &&
                    roomMusic?.updatedBy == seat.occupantId
                if (isSpeaking || isMusicPlayingHere) {
                    VoiceActivityRings(modifier = Modifier.size(68.dp))
                }
                if (isMusicPlayingHere) {
                    MusicNotePulse(modifier = Modifier.size(68.dp))
                }
                Box(contentAlignment = Alignment.BottomEnd) {
                    VibeAvatar(
                        avatarUrl = seat.occupantAvatarUrl,
                        username = seat.occupantName,
                        size = 64.dp,
                        vipLevel = seat.occupantVipLevel,
                        speaking = isSpeaking,
                        frameColorArgb = seat.occupantFrameColorArgb,
                        userId = seat.occupantId
                    )
                    if (relationshipActive) RelationshipHeartCharm(Modifier.align(Alignment.TopEnd))
                    if (seat.muted) {
                        Surface(
                            modifier = Modifier.align(Alignment.BottomEnd).offset(x = 6.dp, y = 5.dp).size(21.dp),
                            shape = CircleShape,
                            color = VibeCoral,
                            border = BorderStroke(1.dp, Color.White)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MicOff,
                                contentDescription = "Microphone muted",
                                tint = Color.White,
                                modifier = Modifier.padding(4.dp).size(13.dp)
                            )
                        }
                    }
                }
                if (activeEmojiId.isNotBlank()) {
                    AnimatedSeatEmoji(activeEmojiId, emojiEventId, Modifier.align(Alignment.TopCenter))
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = seat.occupantName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
            if (seat.seatLocked) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = VibePink.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, VibePink.copy(alpha = 0.7f)),
                    modifier = Modifier.padding(top = 3.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Seat locked",
                            tint = VibePink,
                            modifier = Modifier.size(10.dp)
                        )
                        Text(
                            text = "LOCKED",
                            style = MaterialTheme.typography.labelSmall,
                            color = VibePink,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        } else {
            Box(modifier = Modifier.size(72.dp), contentAlignment = Alignment.Center) {
                Surface(
                    modifier = Modifier.size(64.dp),
                    shape = CircleShape,
                    color = Color(0xFFBDB8B5).copy(alpha = 0.30f),
                    border = BorderStroke(
                        width = 1.dp,
                        color = Color(0xFFD8D2CF).copy(alpha = 0.24f)
                    )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (seat.seatLocked) Icons.Filled.Lock else Icons.Filled.Add,
                            contentDescription = if (seat.seatLocked) "Seat locked" else "Empty speaker seat",
                            tint = if (seat.seatLocked) Color.White else Color(0xFFE7E0D7),
                            modifier = Modifier.size(if (seat.seatLocked) 23.dp else 27.dp)
                        )
                    }
                }
                if (seat.muted) {
                    Surface(
                        modifier = Modifier.align(Alignment.BottomEnd).offset(x = 1.dp, y = 1.dp).size(21.dp),
                        shape = CircleShape,
                        color = VibeCoral,
                        border = BorderStroke(1.dp, Color.White)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MicOff,
                            contentDescription = "Seat microphone muted",
                            tint = Color.White,
                            modifier = Modifier.padding(4.dp).size(13.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Seat ${seat.seatIndex}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )

        }
    }
}


private data class RoomGiftRankingEntry(val userId: String, val username: String, val coins: Long)

private fun aggregateRoomGiftRanks(
    transactions: List<GiftTransaction>,
    receivers: Boolean,
    cutoffMillis: Long
): List<RoomGiftRankingEntry> = transactions
    .filter { (it.createdAt?.toDate()?.time ?: 0L) >= cutoffMillis }
    .groupBy { if (receivers) it.recipientId else it.senderId }
    .mapNotNull { (userId, rows) ->
        if (userId.isBlank()) null else {
            val first = rows.first()
            RoomGiftRankingEntry(
                userId,
                (if (receivers) first.recipientName else first.senderName).ifBlank { "Vibe User" },
                rows.sumOf { it.coinCost.coerceAtLeast(0L) }
            )
        }
    }
    .sortedByDescending { it.coins }
    .take(10)

@Composable
private fun RoomGiftRankingIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val gold = Color(0xFFFFD36A)
        val brightGold = Color(0xFFFFF0B0)
        val purple = Color(0xFFB56CFF)
        val stroke = 1.8.dp.toPx()
        val cup = Path().apply {
            moveTo(size.width * 0.24f, size.height * 0.18f)
            lineTo(size.width * 0.76f, size.height * 0.18f)
            lineTo(size.width * 0.69f, size.height * 0.57f)
            quadraticTo(size.width * 0.5f, size.height * 0.78f, size.width * 0.31f, size.height * 0.57f)
            close()
        }
        drawPath(cup, gold)
        drawPath(cup, brightGold.copy(alpha = 0.95f), style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke))
        drawLine(gold, Offset(size.width * 0.24f, size.height * 0.27f), Offset(size.width * 0.11f, size.height * 0.27f), stroke)
        drawLine(gold, Offset(size.width * 0.11f, size.height * 0.27f), Offset(size.width * 0.14f, size.height * 0.48f), stroke)
        drawLine(gold, Offset(size.width * 0.14f, size.height * 0.48f), Offset(size.width * 0.34f, size.height * 0.57f), stroke)
        drawLine(gold, Offset(size.width * 0.76f, size.height * 0.27f), Offset(size.width * 0.89f, size.height * 0.27f), stroke)
        drawLine(gold, Offset(size.width * 0.89f, size.height * 0.27f), Offset(size.width * 0.86f, size.height * 0.48f), stroke)
        drawLine(gold, Offset(size.width * 0.86f, size.height * 0.48f), Offset(size.width * 0.66f, size.height * 0.57f), stroke)
        drawLine(brightGold, Offset(size.width * 0.5f, size.height * 0.76f), Offset(size.width * 0.5f, size.height * 0.88f), stroke)
        drawLine(gold, Offset(size.width * 0.36f, size.height * 0.9f), Offset(size.width * 0.64f, size.height * 0.9f), stroke * 1.5f)
        drawLine(gold, Offset(size.width * 0.4f, size.height * 0.84f), Offset(size.width * 0.6f, size.height * 0.84f), stroke)
        val gem = Path().apply {
            moveTo(size.width * 0.5f, size.height * 0.31f)
            lineTo(size.width * 0.61f, size.height * 0.42f)
            lineTo(size.width * 0.5f, size.height * 0.53f)
            lineTo(size.width * 0.39f, size.height * 0.42f)
            close()
        }
        drawPath(gem, purple)
        drawPath(gem, brightGold, style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke * 0.7f))
        drawCircle(brightGold, radius = stroke * 0.65f, center = Offset(size.width * 0.5f, size.height * 0.08f))
    }
}

@Composable
private fun RoomRankPositionBadge(index: Int) {
    val medal = when (index) {
        0 -> Color(0xFFFFD54F)
        1 -> Color(0xFFC7D0DA)
        2 -> Color(0xFFCD8B55)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        modifier = Modifier.size(if (index < 3) 30.dp else 28.dp),
        shape = CircleShape,
        color = if (index < 3) medal.copy(alpha = 0.18f) else Color.Transparent,
        border = if (index < 3) BorderStroke(1.5.dp, medal) else BorderStroke(0.dp, Color.Transparent)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = (index + 1).toString(),
                color = medal,
                fontWeight = FontWeight.ExtraBold,
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}

@Composable
private fun RoomGiftRankingStrip(
    transactions: List<GiftTransaction>,
    onOpenUserProfile: ((String) -> Unit)?,
    totalCoins: Long = 0L
) {
    var showRanking by remember { mutableStateOf(false) }
    var rankingAvatarUrls by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var selectedType by remember { mutableStateOf(0) }
    var selectedPeriod by remember { mutableStateOf(2) }
    val timezone = remember { TimeZone.getTimeZone("Asia/Kolkata") }
    val cutoffMillis = remember(selectedPeriod) {
        when (selectedPeriod) {
            0 -> Calendar.getInstance(timezone).apply {
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            1 -> Calendar.getInstance(timezone).apply {
                firstDayOfWeek = Calendar.MONDAY
                set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            else -> 0L
        }
    }
    val ranking = remember(transactions, selectedType, cutoffMillis) {
        aggregateRoomGiftRanks(transactions, selectedType == 1, cutoffMillis)
    }
    LaunchedEffect(showRanking, ranking) {
        if (showRanking) ranking.forEach { entry ->
            if (entry.userId !in rankingAvatarUrls) {
                FirebaseFirestore.getInstance().collection("users").document(entry.userId).get()
                    .addOnSuccessListener { document ->
                        val avatar = document.getString("avatarUrl").orEmpty()
                        if (avatar.isNotBlank()) rankingAvatarUrls = rankingAvatarUrls + (entry.userId to avatar)
                    }
            }
        }
    }
    Surface(
        modifier = Modifier.height(34.dp).clickable { showRanking = true }.testTag("room_gift_rankings_entry"),
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF17142D).copy(alpha = 0.92f),
        border = BorderStroke(1.dp, VibeGold.copy(alpha = 0.9f))
    ) {
        Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            RoomGiftRankingIcon(Modifier.size(21.dp))
            val amountLabel = when {
                totalCoins >= 1_000_000L -> "%.0fM".format(totalCoins / 1_000_000.0)
                totalCoins >= 1_000L -> "%.0fK".format(totalCoins / 1_000.0)
                else -> totalCoins.toString()
            }
            Text(amountLabel, color = Color(0xFFFFE08A), fontSize = 11.sp, fontWeight = FontWeight.Black, maxLines = 1)
            Text("›", color = Color(0xFFFFD166), fontSize = 17.sp, fontWeight = FontWeight.Black)
        }
    }

    if (showRanking) Dialog(
        onDismissRequest = { showRanking = false },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 10.dp),
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFFFFFEFC),
            border = BorderStroke(1.5.dp, Color(0xFFD8B65F))
        ) {
            Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 12.dp)) {
                Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Room Rankings", Modifier.weight(1f), color = Color(0xFF292331), fontSize = 21.sp, fontWeight = FontWeight.SemiBold)
                    TextButton(onClick = { showRanking = false }) { Text("Close", color = Color(0xFF8653D8), fontSize = 16.sp) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Top Gifters", "Top Receivers").forEachIndexed { index, label ->
                        Surface(
                            Modifier.weight(1f).clickable { selectedType = index },
                            shape = RoundedCornerShape(13.dp),
                            color = if (selectedType == index) Color(0xFFE9DDFB) else Color(0xFFF7F5F8)
                        ) {
                            Text(label, Modifier.padding(vertical = 11.dp), color = Color(0xFF342C3D), textAlign = TextAlign.Center, fontSize = 14.sp, fontWeight = if (selectedType == index) FontWeight.Bold else FontWeight.Medium)
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    listOf("Daily", "Weekly", "Total").forEachIndexed { index, label ->
                        TextButton(onClick = { selectedPeriod = index }) {
                            Text(label, color = if (selectedPeriod == index) Color(0xFFD69A28) else Color(0xFF858A91), fontWeight = if (selectedPeriod == index) FontWeight.Bold else FontWeight.Medium, fontSize = 15.sp)
                        }
                    }
                }
                HorizontalDivider(color = Color(0xFFF0E8D8), thickness = 1.dp)
                if (ranking.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No room gifts for this period yet.", color = Color(0xFF858A91), fontSize = 14.sp)
                    }
                } else {
                    LazyColumn(
                        Modifier.fillMaxWidth().weight(1f),
                        contentPadding = PaddingValues(top = 12.dp, bottom = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item(key = "room_rank_first") {
                            RoomRankingChampionCard(ranking[0], rankingAvatarUrls[ranking[0].userId].orEmpty()) {
                                onOpenUserProfile?.invoke(ranking[0].userId); showRanking = false
                            }
                        }
                        itemsIndexed(ranking.drop(1).take(2), key = { index, row -> "podium_${index}_${row.userId}" }) { index, row ->
                            val rank = index + 2
                            RoomRankingPodiumCard(row, rankingAvatarUrls[row.userId].orEmpty(), rank) {
                                onOpenUserProfile?.invoke(row.userId); showRanking = false
                            }
                        }
                        itemsIndexed(ranking.drop(3), key = { index, row -> "rank_${index + 4}_${row.userId}" }) { index, row ->
                            val rank = index + 4
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                    .clickable { onOpenUserProfile?.invoke(row.userId); showRanking = false }
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(11.dp)
                            ) {
                                Text(rank.toString(), Modifier.width(22.dp), color = Color(0xFF92979D), fontSize = 15.sp, textAlign = TextAlign.Center)
                                VibeAvatar(avatarUrl = rankingAvatarUrls[row.userId].orEmpty(), username = row.username, size = 48.dp)
                                Text(row.username, Modifier.weight(1f), color = Color(0xFF28252B), maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                Column(horizontalAlignment = Alignment.End) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        VibeCoinIcon(modifier = Modifier.size(19.dp))
                                        Text("%,d".format(row.coins), color = Color(0xFF3B3029), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Text("Gift coins", color = Color(0xFF92979D), fontSize = 11.sp)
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
private fun RoomRankingChampionCard(entry: RoomGiftRankingEntry, avatarUrl: String, onClick: () -> Unit) {
    Surface(
        Modifier.fillMaxWidth().height(236.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFFFFE9A8),
        border = BorderStroke(2.dp, Color(0xFFD6A83D)),
        shadowElevation = 8.dp
    ) {
        Box {
            Canvas(Modifier.fillMaxSize()) {
                val sparkle = Color(0xFFFFC94D)
                for (i in 0 until 34) {
                    val x = size.width * (((i * 37) % 97) / 100f)
                    val y = size.height * (((i * 53) % 91) / 100f)
                    drawCircle(sparkle.copy(alpha = if (i % 3 == 0) 0.45f else 0.2f), (1.2 + (i % 3)).dp.toPx(), androidx.compose.ui.geometry.Offset(x, y))
                }
            }
            Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Text("👑", fontSize = 34.sp)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🥇", fontSize = 32.sp)
                        Text("1", color = Color(0xFF9A6A19), fontWeight = FontWeight.Black, fontSize = 17.sp)
                    }
                    Box(Modifier.size(104.dp).border(5.dp, Color(0xFFFFF6D8), CircleShape).padding(4.dp).border(3.dp, Color(0xFFC9942F), CircleShape), contentAlignment = Alignment.Center) {
                        VibeAvatar(avatarUrl = avatarUrl, username = entry.username, size = 88.dp)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("⭐", fontSize = 31.sp)
                        Text("TOP 1", color = Color(0xFF9A6A19), fontWeight = FontWeight.Black, fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(entry.username, color = Color(0xFF251D24), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    VibeCoinIcon(Modifier.size(24.dp))
                    Text("%,d".format(entry.coins), color = Color(0xFF805018), fontSize = 21.sp, fontWeight = FontWeight.Black)
                }
                Text("Gift coins", color = Color(0xFF98733B), fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun RoomRankingPodiumCard(entry: RoomGiftRankingEntry, avatarUrl: String, rank: Int, onClick: () -> Unit) {
    val isSilver = rank == 2
    val borderColor = if (isSilver) Color(0xFF9DAAB8) else Color(0xFFC18A60)
    val cardBrush = if (isSilver) Brush.verticalGradient(listOf(Color(0xFFF9FCFF), Color(0xFFDCE5EF))) else Brush.verticalGradient(listOf(Color(0xFFFFF4E9), Color(0xFFE8C6AA)))
    Surface(
        Modifier.fillMaxWidth().height(112.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(19.dp),
        color = Color.Transparent,
        border = BorderStroke(2.dp, borderColor),
        shadowElevation = 4.dp
    ) {
        Row(Modifier.fillMaxSize().background(cardBrush).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.width(38.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (isSilver) "🥈" else "🥉", fontSize = 27.sp)
                Text(rank.toString(), color = if (isSilver) Color(0xFF68798A) else Color(0xFF9B6848), fontWeight = FontWeight.Black, fontSize = 16.sp)
            }
            Box(Modifier.size(76.dp).border(3.dp, borderColor.copy(alpha = 0.9f), CircleShape).padding(4.dp), contentAlignment = Alignment.Center) {
                VibeAvatar(avatarUrl = avatarUrl, username = entry.username, size = 64.dp)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(entry.username, color = Color(0xFF29252A), fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    VibeCoinIcon(Modifier.size(21.dp))
                    Text("%,d".format(entry.coins), color = Color(0xFF6D4B2E), fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                }
                Text("Gift coins", color = Color(0xFF85858A), fontSize = 11.sp)
            }
            Text(if (isSilver) "✦" else "❖", color = borderColor, fontSize = 27.sp, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
private fun PkTeamRankingDialog(
    teamA: List<VoiceSeat>,
    teamB: List<VoiceSeat>,
    transactions: List<GiftTransaction>,
    pkStartedAtMillis: Long?,
    onDismiss: () -> Unit,
    onOpenUserProfile: (String) -> Unit
) {
    val activePkTransactions = remember(transactions, pkStartedAtMillis) {
        if (pkStartedAtMillis == null) transactions else transactions.filter { it.createdAt?.toDate()?.time?.let { created -> created >= pkStartedAtMillis } == true }
    }
    var selectedTeam by remember { mutableStateOf(0) }
    val seats = if (selectedTeam == 0) teamA else teamB
    val ranks = remember(seats, activePkTransactions) {
        seats.filter { it.isOccupied }.map { seat ->
            val charms = PkScoring.scoreForRecipients(activePkTransactions, setOf(seat.occupantId))
            PkVictoryPlayer(seat.occupantId, seat.occupantName, seat.occupantAvatarUrl, charms)
        }.sortedByDescending { it.charms }
    }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF21143F),
            border = BorderStroke(1.5.dp, Color(0xFFFF65C8))
        ) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("PK RANKING", color = Color.White, fontWeight = FontWeight.Black, fontSize = 18.sp)
                    Text("✕", color = Color.White, modifier = Modifier.clickable(onClick = onDismiss).padding(5.dp))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("TEAM A", "TEAM B").forEachIndexed { index, label ->
                        Surface(
                            modifier = Modifier.weight(1f).clickable { selectedTeam = index },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selectedTeam == index) (if (index == 0) Color(0xFFE91E63) else Color(0xFF03A9F4)) else Color.White.copy(alpha = 0.08f)
                        ) {
                            Text(label, Modifier.padding(vertical = 9.dp), color = Color.White, textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Text("Rank · Player · Total charms", color = Color(0xFFCFC6E8), style = MaterialTheme.typography.labelSmall)
                if (ranks.isEmpty()) {
                    Text("No gifts received by this team yet.", color = Color.White.copy(alpha = 0.7f), modifier = Modifier.padding(vertical = 20.dp))
                } else {
                    ranks.forEachIndexed { index, player ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.07f))
                                .clickable { onOpenUserProfile(player.userId) }
                                .padding(horizontal = 9.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Text("#${index + 1}", color = Color(0xFFFFD166), fontWeight = FontWeight.Black)
                            VibeAvatar(avatarUrl = player.avatarUrl, username = player.username, size = 38.dp)
                            Text(player.username, Modifier.weight(1f), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("%,d".format(player.charms), color = Color(0xFFFFD166), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

private data class PkVictoryPlayer(val userId: String, val username: String, val avatarUrl: String, val charms: Long)
private data class PkVictoryResult(
    val teamName: String, val teamAScore: Long, val teamBScore: Long,
    val players: List<PkVictoryPlayer>, val startedAtMillis: Long
)

@Composable
private fun PkVictoryResultDialog(result: PkVictoryResult, onDismiss: () -> Unit, onOpenUserProfile: (String) -> Unit) {
    LaunchedEffect(result.startedAtMillis) { delay(8_000L); onDismiss() }
    val winner = result.players.firstOrNull()
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 72.dp, bottomEnd = 72.dp),
            color = Color(0xFF21143F),
            border = BorderStroke(2.dp, Brush.linearGradient(listOf(Color(0xFFFF65C8), Color(0xFF56E8FF), Color(0xFFFF65C8)))),
            shadowElevation = 22.dp
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Text("Close 8s", color = Color.White, modifier = Modifier.clip(RoundedCornerShape(20.dp))
                        .background(Color.White.copy(alpha = 0.12f)).clickable(onClick = onDismiss)
                        .padding(horizontal = 13.dp, vertical = 6.dp), fontWeight = FontWeight.Bold)
                }
                Text("⚡  PK  ⚡", color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Black)
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFFFF2785), Color(0xFF6334C8), Color(0xFF00BFFF))))
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("%,d".format(result.teamAScore), color = Color.White, fontWeight = FontWeight.Black)
                    Text("%,d".format(result.teamBScore), color = Color.White, fontWeight = FontWeight.Black)
                }
                Text(if (result.teamName == "TIE") "PK Draw!" else "Congrats ${result.teamName}",
                    color = Color(0xFFFF80B9), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                if (winner != null) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Box(contentAlignment = Alignment.TopCenter) {
                            Surface(shape = CircleShape, color = Color(0xFFFFC857), border = BorderStroke(3.dp, Color(0xFFFFE7A0))) {
                                VibeAvatar(avatarUrl = winner.avatarUrl, username = winner.username, size = 88.dp)
                            }
                            Text("🏆", fontSize = 22.sp)
                        }
                        Text("%,d charms".format(winner.charms), color = Color.White, fontWeight = FontWeight.Black, fontSize = 16.sp)
                        Text(winner.username, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1)
                        Text("MVP", color = Color(0xFFFFD166), fontWeight = FontWeight.Black)
                    }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    HorizontalDivider(Modifier.weight(1f), color = Color.White.copy(alpha = 0.5f))
                    Text("  ${result.teamName} RANKING  ", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    HorizontalDivider(Modifier.weight(1f), color = Color.White.copy(alpha = 0.5f))
                }
                result.players.take(4).forEachIndexed { index, player ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.07f)).clickable { onOpenUserProfile(player.userId) }
                        .padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("#${index + 1}", color = Color(0xFFFFD166), fontWeight = FontWeight.Black)
                        VibeAvatar(avatarUrl = player.avatarUrl, username = player.username, size = 32.dp)
                        Text(player.username, Modifier.weight(1f), color = Color.White, maxLines = 1,
                            overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                        Text("%,d".format(player.charms), color = Color(0xFFFFD166), fontWeight = FontWeight.Black, fontSize = 12.sp)
                    }
                }
                Text("Tap a player to view profile", color = Color.White.copy(alpha = 0.65f), fontSize = 11.sp)
            }
        }
    }
}

private fun roomLevelPalette(level: Long): List<Color> = when (((level - 1L).coerceIn(0L, 19L)).toInt()) {
    0 -> listOf(Color(0xFF70E1F5), Color(0xFFFFD194))
    1 -> listOf(Color(0xFFB8C0CC), Color(0xFF6F8299))
    2 -> listOf(Color(0xFFCD7F32), Color(0xFFFFD08A))
    3 -> listOf(Color(0xFF42E695), Color(0xFF3BB2B8))
    4 -> listOf(Color(0xFF4776E6), Color(0xFF8E54E9))
    5 -> listOf(Color(0xFFFF512F), Color(0xFFDD2476))
    6 -> listOf(Color(0xFF00C9FF), Color(0xFF92FE9D))
    7 -> listOf(Color(0xFFF7971E), Color(0xFFFFD200))
    8 -> listOf(Color(0xFFDA22FF), Color(0xFF9733EE))
    9 -> listOf(Color(0xFF11998E), Color(0xFF38EF7D))
    10 -> listOf(Color(0xFFFC466B), Color(0xFF3F5EFB))
    11 -> listOf(Color(0xFF654EA3), Color(0xFFEAAFC8))
    12 -> listOf(Color(0xFF56CCF2), Color(0xFF2F80ED))
    13 -> listOf(Color(0xFFFDC830), Color(0xFFF37335))
    14 -> listOf(Color(0xFF00F5A0), Color(0xFF00D9F5))
    15 -> listOf(Color(0xFFFF6A00), Color(0xFFEE0979))
    16 -> listOf(Color(0xFFB993D6), Color(0xFF8CA6DB))
    17 -> listOf(Color(0xFF43C6AC), Color(0xFFF8FFAE))
    18 -> listOf(Color(0xFFFFD700), Color(0xFFFFFFFF))
    else -> listOf(Color(0xFFFF00CC), Color(0xFF333399))
}

@Composable
private fun RoomLevelBadge(level: Long, modifier: Modifier = Modifier) {
    val safeLevel = level.coerceIn(1L, RoomLevelProgression.MAX_LEVEL)
    val palette = roomLevelPalette(safeLevel)
    val sparkle = rememberInfiniteTransition(label = "room_level_crystal_sparkle")
    val phase by sparkle.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "room_level_crystal_sparkle_phase"
    )

    Box(
        modifier = modifier.size(42.dp).testTag("room_level_crest"),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.room_level_badge_new),
            contentDescription = "Room level $safeLevel",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit,
            colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(
                palette.first().copy(alpha = 0.42f),
                androidx.compose.ui.graphics.BlendMode.SrcAtop
            )
        )
        Canvas(Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            // Keep sparkle subtle and inside the crystal; the badge itself stays still.
            for (i in 0 until 3) {
                val p = (phase + i * 0.333f) % 1f
                val x = cx + (i - 1) * size.width * 0.13f
                val y = cy + (p - 0.5f) * size.height * 0.30f
                val alpha = (1f - p) * 0.55f
                val radius = (0.65f + (1f - p) * 0.55f).dp.toPx()
                drawCircle(Color.White.copy(alpha = alpha), radius, Offset(x, y))
                drawLine(
                    Color.White.copy(alpha = alpha * 0.8f),
                    Offset(x - radius * 1.5f, y),
                    Offset(x + radius * 1.5f, y),
                    0.65.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
        Text(
            text = safeLevel.toString(),
            color = Color.White,
            fontSize = 15.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelLarge.copy(
                shadow = androidx.compose.ui.graphics.Shadow(
                    color = Color(0xFF17202B),
                    blurRadius = 4f
                )
            )
        )
    }
}

@Composable
private fun RoomSenderFamilyTaillight(senderId: String) {
    var taillightName by remember(senderId) { mutableStateOf("") }
    var familyLevel by remember(senderId) { mutableStateOf(1) }

    DisposableEffect(senderId) {
        var familyListener: ListenerRegistration? = null
        val membershipListener = FirebaseFirestore.getInstance()
            .collection("users")
            .document(senderId)
            .collection("family")
            .document("current")
            .addSnapshotListener { membership, _ ->
                val familyId = membership?.getString("familyId").orEmpty()
                familyListener?.remove()
                familyListener = null
                if (familyId.isBlank()) {
                    taillightName = ""
                    familyLevel = 1
                } else {
                    familyListener = FirebaseFirestore.getInstance()
                        .collection("families")
                        .document(familyId)
                        .addSnapshotListener { family, _ ->
                            taillightName = family?.getString("familyTaillight").orEmpty().trim()
                            familyLevel = ((family?.getLong("familyLevel") ?: 1L).toInt()).coerceIn(1, 20)
                        }
                }
            }
        onDispose {
            membershipListener.remove()
            familyListener?.remove()
        }
    }

    if (taillightName.isNotBlank()) {
        FamilyTaillight(
            name = taillightName,
            modifier = Modifier.width(112.dp).height(36.dp),
            textSize = 11.sp,
            familyLevel = familyLevel,
            labelHeightFraction = 0.25f
        )
    }
}

@Composable
private fun RoomControlMenuTile(icon: String, label: String, startColor: Color, endColor: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(modifier.height(112.dp).clickable(onClick = onClick), shape = RoundedCornerShape(17.dp), color = Color(0xFF111B3A),
        border = BorderStroke(1.dp, Brush.linearGradient(listOf(startColor, endColor))), shadowElevation = 7.dp) {
        Column(Modifier.fillMaxSize().padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Box(Modifier.size(54.dp).background(Brush.linearGradient(listOf(startColor.copy(alpha = 0.34f), endColor.copy(alpha = 0.22f))), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                Text(icon, color = Color.White, fontSize = if (icon == "PK") 23.sp else 30.sp, fontWeight = FontWeight.Black)
            }
            Spacer(Modifier.height(8.dp))
            Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
        }
    }
}
