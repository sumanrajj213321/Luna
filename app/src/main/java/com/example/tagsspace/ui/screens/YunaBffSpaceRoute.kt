package com.example.tagsspace.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Button
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.R
import com.example.tagsspace.data.BffSpaceRepository
import com.example.tagsspace.model.BondTag
import com.example.tagsspace.model.BondType
import com.example.tagsspace.model.CoupleHomeData
import com.example.tagsspace.model.RingItem
import com.example.tagsspace.ui.screens.CoupleHomeScreen
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun YunaBffSpaceRoute(
    userId: String,
    onBack: () -> Unit,
    onOpenRelationshipInvites: () -> Unit,
    startOnTagsList: Boolean = false
) {
    val context = LocalContext.current
    val firestore = remember {
        FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
    }
    val repository = remember(firestore) { BffSpaceRepository(firestore) }
    var data by remember(userId) { mutableStateOf<com.example.tagsspace.model.BffSpaceData?>(null) }
    var loading by remember(userId) { mutableStateOf(true) }
    var error by remember(userId) { mutableStateOf<String?>(null) }
    var selectedTag by remember(userId) { mutableStateOf<BondTag?>(null) }
    var showTagsList by remember(userId, startOnTagsList) { mutableStateOf(startOnTagsList) }
    var showProfile by remember(userId) { mutableStateOf(false) }
    var showCoupleHome by remember(userId) { mutableStateOf(false) }
    var loadAttempt by remember(userId) { mutableIntStateOf(0) }

    LaunchedEffect(userId, repository, loadAttempt) {
        loading = true
        error = null
        try {
            data = repository.load(userId)
        } catch (e: Exception) {
            error = e.localizedMessage ?: "Unable to load BFF Space."
        } finally {
            loading = false
        }
    }

    val coupleTag = data?.tags?.firstOrNull { it.bondType == BondType.CP }
    when {
        loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            androidx.compose.foundation.layout.Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)
            ) {
                Text(error.orEmpty(), color = MaterialTheme.colorScheme.error)
                Button(onClick = { loadAttempt += 1 }) { Text("Try again") }
                Button(onClick = onBack) { Text("Go back") }
            }
        }
        data != null && showCoupleHome && coupleTag != null -> {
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
                loveLevel = coupleTag.level,
                lovePoints = coupleTag.intimacyPoints,
                blessingPoints = coupleTag.intimacyPoints,
                rings = emptyList<RingItem>(),
                recentGifts = emptyList(),
                equippedRing = null
            )
            CoupleHomeScreen(
                data = homeData,
                userCoinBalance = 0L,
                onSendGift = { },
                onTopUpCoins = { },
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
                level = tag.level,
                intimacyPoints = tag.intimacyPoints,
                daysTogether = tag.daysTogether,
                startedAt = tag.startedAt,
                isTopLevel = tag.isTopLevel,
                note = tag.note,
                onBack = { selectedTag = null }
            )
        }
        data != null && showProfile -> ProfileScreen(
            userName = data!!.user.name,
            userAvatarUrl = data!!.user.avatarUrl,
            coupleData = null,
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
            onNavigateToProfile = { showProfile = true }
        )
    }
}
