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
import com.example.util.safeUserErrorMessage
import com.example.data.repository.UserRepository
import com.example.tagsspace.ui.components.BagGiftItem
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
    startOnTagsList: Boolean = false,
    initialSelectedTagId: String? = null,
    viewerId: String? = null,
    publicProfileName: String = "",
    publicProfileAvatarUrl: String = "",
    publicProfileGender: String = ""
) {
    val repository = remember { BffSpaceRepository() }
    val appContext = LocalContext.current
    val dailyGiftRepository = remember(appContext) { UserRepository(appContext) }
    var data by remember(userId) { mutableStateOf<com.example.tagsspace.model.BffSpaceData?>(null) }
    var loading by remember(userId) { mutableStateOf(true) }
    var error by remember(userId) { mutableStateOf<String?>(null) }
    var walletBalance by remember(userId) { mutableStateOf<Long?>(null) }
    var dailyBagGifts by remember(userId) { mutableStateOf<List<BagGiftItem>>(emptyList()) }
    var ownedRingIds by remember(userId) { mutableStateOf<Set<String>>(emptySet()) }
    var recentCoupleGifts by remember(userId) { mutableStateOf<List<GiftItem>>(emptyList()) }
    var coupleBlessingTotal by remember(userId) { mutableStateOf(0L) }
    var coupleCoverUrl by remember(userId) { mutableStateOf("") }
    var coupleCoverError by remember(userId) { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    var selectedTag by remember(userId) { mutableStateOf<BondTag?>(null) }
    var showTagsList by remember(userId, startOnTagsList) { mutableStateOf(startOnTagsList) }
    var showProfile by remember(userId) { mutableStateOf(false) }
    var showCoupleHome by remember(userId) { mutableStateOf(false) }
    LaunchedEffect(data?.tags, initialSelectedTagId) {
        val requestedTagId = initialSelectedTagId?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        selectedTag = data?.tags?.firstOrNull { it.id == requestedTagId }
    }
    LaunchedEffect(userId, viewerId, repository) {
        loading = true
        error = null
        try {
            if (!viewerId.isNullOrBlank()) {
                // Public profiles must use the authenticated viewer's public-tags
                // endpoint; repository.load(userId) is intentionally owner-only.
                val publicTags = repository.loadPublicTags(
                    appContext, viewerId, userId, forceRefresh = true
                )
                data = com.example.tagsspace.model.BffSpaceData(
                    user = com.example.tagsspace.model.BondUser(
                        id = userId,
                        name = publicProfileName.ifBlank { "Yuna user" },
                        avatarUrl = publicProfileAvatarUrl,
                        gender = publicProfileGender
                    ),
                    totalBondsCount = publicTags.size,
                    totalCpCount = publicTags.count { it.bondType == BondType.CP },
                    cpBond = null,
                    exclusiveBond = null,
                    tags = publicTags
                )
                loading = false
            } else {
                // Load the core BFF cards first; do not block the screen on wallet,
                // gifts history or couple-cover requests.
                val loadedSpace = repository.load(userId)
                // Warm the exact same persistent cache consumed by own-profile BFF cards.
                repository.saveCachedPublicTags(appContext, userId, userId, loadedSpace.tags)
                data = loadedSpace
                loading = false
                dailyBagGifts = dailyGiftRepository.loadDailyGiftBag().getOrNull().orEmpty()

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
                    coverTask.await()?.let { result ->
                        result.onSuccess { coupleCoverUrl = it; coupleCoverError = "" }
                            .onFailure { coupleCoverError = safeUserErrorMessage(it.localizedMessage, "Could not load Couple cover.") }
                    }
                }
            }
        } catch (e: Exception) {
            error = safeUserErrorMessage(e.localizedMessage, "Unable to load this space.")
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
            // D1 may store the catalogue's canonical ring key or an older alias.
            // Keep known Butterfly keys on Butterfly; normalize any other non-empty
            // Couple ring key to the current Celestial Wings artwork.
            fun normalizedCoupleRingId(rawId: String?): String? {
                val id = rawId?.trim()?.lowercase().orEmpty()
                if (id.isBlank()) return null
                return if (id in setOf("butterfly_love", "butterfly_love_ring")) {
                    "butterfly_love"
                } else {
                    "new_cp_ring"
                }
            }
            val selectedCoupleRingId = normalizedCoupleRingId(coupleTag.ringId)
                ?: ownedRingIds.firstNotNullOfOrNull { normalizedCoupleRingId(it) }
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
                rings = ownedRingIds.mapNotNull { rawRingId ->
                    val ringId = normalizedCoupleRingId(rawRingId) ?: return@mapNotNull null
                    RingItem(
                        id = ringId,
                        name = if (ringId == "new_cp_ring") "Celestial Wings" else "Butterfly Love",
                        imageUrl = "android.resource://com.example/" + if (ringId == "new_cp_ring")
                            com.example.R.drawable.new_cp_ring_thumbnail else com.example.R.drawable.butterfly_love_ring,
                        tier = RingTier.LEGENDARY,
                        unlocked = true,
                        equipped = ringId == selectedCoupleRingId
                    )
                }.distinctBy { it.id },
                equippedRing = selectedCoupleRingId?.let { ringId ->
                    RingItem(
                        id = ringId,
                        name = if (ringId == "new_cp_ring") "Celestial Wings" else "Butterfly Love",
                        imageUrl = "android.resource://com.example/" + if (ringId == "new_cp_ring") com.example.R.drawable.new_cp_ring_thumbnail else com.example.R.drawable.butterfly_love_ring,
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
                bagGifts = dailyBagGifts,
                onSendBagGift = { item ->
                    repository.sendCoupleBagGift(userId, item.id)
                    dailyBagGifts = dailyGiftRepository.loadDailyGiftBag().getOrNull().orEmpty()
                    val history = repository.loadRecentCoupleGifts(userId)
                    recentCoupleGifts = history.gifts
                    coupleBlessingTotal = history.blessingTotal
                },
                onSendGift = { gift ->
                    repository.sendCoupleGift(userId, coupleTag.userId, coupleTag.name, gift)
                    walletBalance = repository.loadWallet(userId).coinBalance
                    val history = repository.loadRecentCoupleGifts(userId)
                    recentCoupleGifts = history.gifts
                    coupleBlessingTotal = history.blessingTotal
                },
                onTopUpCoins = { },
                onEquipRing = { ringId ->
                    repository.equipCoupleRing(userId, coupleTag.id, ringId)
                    data = repository.load(userId)
                },
                coverError = coupleCoverError,
                onCoverSelected = { uri ->
                    scope.launch {
                        coupleCoverError = ""
                        try { coupleCoverUrl = repository.uploadAndSaveCoupleCover(userId, coupleTag.id, uri) }
                        catch (e: Exception) { coupleCoverError = safeUserErrorMessage(e.localizedMessage, "Could not save cover. Please try again.") }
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
                partnerBUserId = tag.userId,
                partnerBGender = tag.partnerGender,
                bondType = tag.bondType,
                level = if (tag.bondType == BondType.CP) maxOf(1, tag.level) else tag.level,
                intimacyPoints = tag.intimacyPoints,
                daysTogether = tag.daysTogether,
                startedAt = tag.startedAt,
                isTopLevel = tag.isTopLevel,
                note = tag.note,
                onBreakRelationship = if (viewerId.isNullOrBlank()) ({
                    scope.launch {
                        try {
                            repository.breakRelationship(userId, tag.userId)
                            data = repository.load(userId)
                            val history = repository.loadRecentCoupleGifts(userId)
                            recentCoupleGifts = history.gifts
                            coupleBlessingTotal = history.blessingTotal
                            selectedTag = null
                            showCoupleHome = false
                            coupleCoverUrl = ""
                        } catch (e: Exception) {
                            error = e.localizedMessage ?: "Could not end relationship."
                        }
                    }
                }) else null,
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
