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
import com.example.R
import com.example.tagsspace.data.BffSpaceRepository
import com.example.tagsspace.model.BondTag
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun YunaBffSpaceRoute(
    userId: String,
    onBack: () -> Unit,
    onOpenRelationshipInvites: () -> Unit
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
    var showTagsList by remember(userId) { mutableStateOf(false) }
    var showProfile by remember(userId) { mutableStateOf(false) }

    LaunchedEffect(userId, repository) {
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

    when {
        loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(error.orEmpty(), color = MaterialTheme.colorScheme.error)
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
            onNavigateToCoupleHome = onOpenRelationshipInvites,
            onBack = { showProfile = false }
        )
        data != null && showTagsList -> TagsListScreen(
            tags = data!!.tags,
            onTagClick = { selectedTag = it },
            onBack = { showTagsList = false }
        )
        data != null -> BffSpaceScreen(
            data = data!!,
            onNavigateToCoupleHome = onOpenRelationshipInvites,
            onNavigateToCpSpace = { onOpenRelationshipInvites() },
            onNavigateToExclusiveSpace = { onOpenRelationshipInvites() },
            onNavigateToTagSpace = { selectedTag = it },
            onNavigateToTagsList = { showTagsList = true },
            onNavigateToProfile = { showProfile = true }
        )
    }
}
