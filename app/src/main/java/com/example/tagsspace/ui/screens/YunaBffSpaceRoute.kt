package com.example.tagsspace.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import android.net.Uri
import kotlinx.coroutines.launch
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import com.example.tagsspace.data.BffSpaceRepository
import com.example.tagsspace.model.BondTag
import com.example.tagsspace.model.BondType
import com.example.tagsspace.model.CoupleHomeData
import com.example.tagsspace.model.RingItem
import com.example.tagsspace.model.RingTier
import com.example.tagsspace.model.GiftItem
import com.example.tagsspace.ui.screens.CoupleHomeScreen

@Composable
fun YunaBffSpaceRoute(
    userId: String,
    onBack: () -> Unit,
    onOpenRelationshipInvites: () -> Unit,
    startOnTagsList: Boolean = false
) {
    val repository = remember { BffSpaceRepository() }
    val appContext = LocalContext.current
    var data by remember(userId) { mutableStateOf<com.example.tagsspace.model.BffSpaceData?>(null) }
    var loading by remember(userId) { mutableStateOf(true) }
    var error by remember(userId) { mutableStateOf<String?>(null) }
    var walletBalance by remember(userId) { mutableStateOf<Long?>(null) }
    var ownedRingIds by remember(userId) { mutableStateOf<Set<String>>(emptySet()) }
    var recentCoupleGifts by remember(userId) { mutableStateOf<List<GiftItem>>(emptyList()) }
    var coupleBlessingTotal by remember(userId) { mutableStateOf(0L) }
    var coupleCoverUrl by remember(userId) { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    var selectedTag by remember(userId) { mutableStateOf<BondTag?>(null) }
    var showTagsList by remember(userId, startOnTagsList) { mutableStateOf(startOnTagsList) }
    var showProfile by remember(userId) { mutableStateOf(false) }
    var showCoupleHome by remember(userId) { mutableStateOf(false) }
    LaunchedEffect(userId, repository) {
        loading = true
        error = null
        try {
            // Load the core BFF cards first; do not block the screen on wallet,
            // gifts history or couple-cover requests.
            val loadedSpace = repository.load(userId)
            // Warm the exact same persistent cache consumed by own-profile BFF cards.
            repository.saveCachedPublicTags(appContext, userId, userId, loadedSpace.tags)
            data = loadedSpace
            loading = false

            // Independent secondary requests run together and update their own
            // sections as soon as each response is ready.
            coroutineScope {
                val walletTask = async { runCatching { repository.loadWallet(userId) } }
                val giftsTask = async { runCatching { repository.loadRecentCoupleGifts(userId) } }
                val coverTask = async {
                    if (loadedSpace.tags.any { it.bondType == BondType.CP }) {
                        runCatching { repository.loadCoupleCover(userId) }
                    } else null
                }
                walletTask.await().getOrNull()?.let { wallet ->
                    walletBalance = wallet.coinBalance
                    ownedRingIds = wallet.ownedRingIds
                }
                giftsTask.await().getOrNull()?.let { history ->
                    recentCoupleGifts = history.gifts
                    coupleBlessingTotal = history.blessingTotal
                }
                coverTask.await()?.getOrNull()?.let { coupleCoverUrl = it }
            }
        } catch (e: Exception) {
            error = e.localizedMessage ?: "Unable to load BFF Space."
            loading = false
        }
    }

    val coupleTag = data?.tags?.firstOrNull { it.bondType == BondType.CP }
    when {
        loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(error.orEmpty(), color = MaterialTheme.colorScheme.error)
        }
        data != null && showCoupleHome && coupleTag != null -> {
            val selectedCoupleRingId = coupleTag.ringId?.takeIf { it == "butterfly_love" || it == "new_cp_ring" }
                ?: ownedRingIds.firstOrNull { it == "new_cp_ring" || it == "butterfly_love" }
            val homeData = CoupleHomeData(
                coupleId = coupleTag.id,
                partnerA = data!!.user,
                partnerB = com.example.tagsspace.model.BondUser(
                    id = coupleTag.userId,
                    name = coupleTag.name,
                    avatarUrl = coupleTag.avatarUrl
                ),
                anniversaryDate = coupleTag.startedAt,
                daysTogether = coupleTag.daysTogether,
                loveLevel = maxOf(1, coupleTag.level),
                lovePoints = coupleTag.intimacyPoints * 5L,
                blessingPoints = coupleBlessingTotal,
                rings = ownedRingIds.mapNotNull { ringId ->
                    when (ringId) {
                        "butterfly_love" -> RingItem(
                            id = ringId,
                            name = "Butterfly Love",
                            imageUrl = "android.resource://com.example/" + com.example.R.drawable.butterfly_love_ring,
                            tier = RingTier.LEGENDARY,
                            unlocked = true,
                            equipped = ringId == selectedCoupleRingId
                        )
                        "new_cp_ring" -> RingItem(
                            id = ringId,
                            name = "Celestial Wings",
                            imageUrl = "android.resource://com.example/" + com.example.R.drawable.new_cp_ring,
                            tier = RingTier.LEGENDARY,
                            unlocked = true,
                            equipped = ringId == selectedCoupleRingId
                        )
                        else -> null
                    }
                },
                equippedRing = selectedCoupleRingId?.let { ringId ->
                    RingItem(
                        id = ringId,
                        name = if (ringId == "new_cp_ring") "Celestial Wings" else "Butterfly Love",
                        imageUrl = "android.resource://com.example/" + if (ringId == "new_cp_ring") com.example.R.drawable.new_cp_ring else com.example.R.drawable.butterfly_love_ring,
                        tier = RingTier.LEGENDARY,
                        unlocked = true,
                        equipped = true
                    )
                },
                recentGifts = recentCoupleGifts,
                coverImageUrl = coupleCoverUrl,
            )
            CoupleHomeScreen(
                data = homeData,
                userCoinBalance = walletBalance ?: 0L,
                onSendGift = { gift ->
                    scope.launch {
                        try {
                            repository.sendCoupleGift(userId, coupleTag.userId, coupleTag.name, gift)
                            walletBalance = repository.loadWallet(userId).coinBalance
                            val history = repository.loadRecentCoupleGifts(userId)
                            recentCoupleGifts = history.gifts
                            coupleBlessingTotal = history.blessingTotal
                        } catch (e: Exception) {
                            error = e.localizedMessage ?: "Could not send couple gift."
                        }
                    }
                },
                onTopUpCoins = { },
                onCoverSelected = { uri ->
                    scope.launch {
                        try { coupleCoverUrl = repository.uploadAndSaveCoupleCover(userId, coupleTag.id, uri) }
                        catch (e: Exception) { error = e.localizedMessage ?: "Could not save cover." }
                    }
                },
                onBack = { showCoupleHome = false }
            )
        }
        data != null && selectedTag != null -> {
            val tag = selectedTag!!
            IntimateSpaceScreen(
                partnerA = data!!.user,
                partnerBName = tag.name,
                partnerBAvatarUrl = tag.avatarUrl,
                bondType = tag.bondType,
                level = if (tag.bondType == BondType.CP) maxOf(1, tag.level) else tag.level,
                intimacyPoints = tag.intimacyPoints,
                daysTogether = tag.daysTogether,
                startedAt = tag.startedAt,
                isTopLevel = tag.isTopLevel,
                note = tag.note,
                onBreakRelationship = {
                    scope.launch {
                        try {
                            repository.breakRelationship(userId, tag.userId)
                            data = repository.load(userId)
                            repository.loadRecentCoupleGifts(userId).getOrNull()?.let { history ->
                                recentCoupleGifts = history.gifts
                                coupleBlessingTotal = history.blessingTotal
                            }
                            selectedTag = null
                            showCoupleHome = false
                            coupleCoverUrl = ""
                        } catch (e: Exception) {
                            error = e.localizedMessage ?: "Could not end relationship."
                        }
                    }
                },
                onBack = { selectedTag = null }
            )
        }
        data != null && showProfile -> ProfileScreen(
            userName = data!!.user.name,
            userAvatarUrl = data!!.user.avatarUrl,
            coupleData = coupleTag?.let { tag ->
                CoupleHomeData(
                    coupleId = tag.id,
                    partnerA = data!!.user,
                    partnerB = com.example.tagsspace.model.BondUser(
                        id = tag.userId,
                        name = tag.name,
                        avatarUrl = tag.avatarUrl
                    ),
                    anniversaryDate = tag.startedAt,
                    daysTogether = tag.daysTogether,
                    loveLevel = tag.level,
                    lovePoints = tag.intimacyPoints,
                    blessingPoints = coupleBlessingTotal,
                    rings = emptyList(),
                    recentGifts = recentCoupleGifts,
                    equippedRing = null,
                    coverImageUrl = coupleCoverUrl
                )
            },
            tags = data!!.tags,
            onViewAllTags = { showProfile = false; showTagsList = true },
            onTagClick = { selectedTag = it },
            onNavigateToCoupleHome = {
                if (coupleTag != null) showCoupleHome = true else onOpenRelationshipInvites()
            },
            onBack = { showProfile = false }
        )
        data != null && showTagsList -> TagsListScreen(
            tags = data!!.tags,
            onTagClick = { selectedTag = it },
            onBack = { showTagsList = false }
        )
        data != null -> BffSpaceScreen(
            data = data!!,
            onNavigateToCoupleHome = {
                if (coupleTag != null) showCoupleHome = true else onOpenRelationshipInvites()
            },
            onNavigateToCpSpace = {
                if (coupleTag != null) selectedTag = coupleTag else onOpenRelationshipInvites()
            },
            onNavigateToExclusiveSpace = { onOpenRelationshipInvites() },
            onNavigateToTagSpace = { selectedTag = it },
            onNavigateToTagsList = { showTagsList = true },
            onNavigateToProfile = { showProfile = true },
            onSendTagRequest = onOpenRelationshipInvites
        )
    }
}
