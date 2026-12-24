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
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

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
    val scope = rememberCoroutineScope()
    var data by remember(userId) { mutableStateOf<com.example.tagsspace.model.BffSpaceData?>(null) }
    var loading by remember(userId) { mutableStateOf(true) }
    var error by remember(userId) { mutableStateOf<String?>(null) }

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
        data != null -> BffSpaceScreen(
            data = data!!,
            onNavigateToCoupleHome = onOpenRelationshipInvites,
            onNavigateToCpSpace = { onOpenRelationshipInvites() },
            onNavigateToExclusiveSpace = { onOpenRelationshipInvites() },
            onNavigateToTagSpace = { onOpenRelationshipInvites() },
            onNavigateToTagsList = onOpenRelationshipInvites,
            onNavigateToProfile = onBack
        )
    }
}
