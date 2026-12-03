package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue
import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

private data class AdminEventRow(
    val id: String,
    val title: String,
    val subtitle: String,
    val description: String,
    val bannerImageUrl: String,
    val registrationUrl: String,
    val status: String,
    val totalGiftCoins: Long,
    val participantCount: Long,
    val startsAt: Timestamp?,
    val endsAt: Timestamp?
)

private data class EventLeaderRow(
    val id: String,
    val username: String,
    val eventGiftCoins: Long,
    val giftCount: Long
)

private data class EventGiftRow(
    val id: String,
    val senderName: String,
    val recipientId: String,
    val coinCost: Long,
    val quantity: Long
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminEventsScreen(onBack: () -> Unit, isOfficialAdmin: Boolean) {
    val db = remember { FirebaseFirestore.getInstance() }
    val functions = remember { FirebaseFunctions.getInstance("asia-south1") }
    var canManageEvents by remember { mutableStateOf(isOfficialAdmin) }
    LaunchedEffect(isOfficialAdmin) {
        canManageEvents = isOfficialAdmin
        if (!canManageEvents) {
            val uid = FirebaseAuth.getInstance().currentUser?.uid
            if (!uid.isNullOrBlank()) {
                canManageEvents = runCatching {
                    val user = db.collection("users").document(uid).get().await()
                    user.exists() && user.getString("vibeId").orEmpty()
                        .trim().uppercase(Locale.ROOT).removePrefix("VP-") == "102033"
                }.getOrDefault(false)
            }
        }
    }
    val events = remember { mutableStateListOf<AdminEventRow>() }
    var selectedEvent by remember { mutableStateOf<AdminEventRow?>(null) }
    var selectedParticipant by remember { mutableStateOf<EventLeaderRow?>(null) }
    val participantGifts = remember { mutableStateListOf<EventGiftRow>() }
    val leaderboard = remember { mutableStateListOf<EventLeaderRow>() }
    var loading by remember { mutableStateOf(true) }
    var message by remember { mutableStateOf<String?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    var title by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var bannerUrl by remember { mutableStateOf("") }
    var registrationUrl by remember { mutableStateOf("") }
    var startsAt by remember { mutableStateOf("") }
    var endsAt by remember { mutableStateOf("") }
    var editingId by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }

    DisposableEffect(canManageEvents) {
        if (!canManageEvents) {
            loading = false
            onDispose { }
        } else {
            val registration = db.collection("events").addSnapshotListener { snapshot, error ->
                if (error != null) {
                    message = error.localizedMessage ?: "Unable to load events"
                    loading = false
                } else {
                    events.clear()
                    snapshot?.documents?.forEach { doc ->
                        events.add(
                            AdminEventRow(
                                id = doc.id,
                                title = doc.getString("title").orEmpty(),
                                subtitle = doc.getString("subtitle").orEmpty(),
                                description = doc.getString("description").orEmpty(),
                                bannerImageUrl = doc.getString("bannerImageUrl").orEmpty(),
                                registrationUrl = doc.getString("registrationUrl").orEmpty(),
                                status = doc.getString("status").orEmpty(),
                                totalGiftCoins = doc.getLong("totalGiftCoins") ?: 0L,
                                participantCount = doc.getLong("participantCount") ?: 0L,
                                startsAt = doc.getTimestamp("startsAt"),
                                endsAt = doc.getTimestamp("endsAt")
                            )
                        )
                    }
                    loading = false
                }
            }
            onDispose { registration.remove() }
        }
    }

    DisposableEffect(selectedEvent?.id, canManageEvents) {
        val eventId = selectedEvent?.id
        if (!canManageEvents || eventId.isNullOrBlank()) {
            leaderboard.clear()
            onDispose { }
        } else {
            val registration = db.collection("events").document(eventId)
                .collection("leaderboard")
                .orderBy("eventGiftCoins", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .limit(100)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        message = error.localizedMessage ?: "Unable to load leaderboard"
                    } else {
                        leaderboard.clear()
                        snapshot?.documents?.forEach { doc ->
                            leaderboard.add(
                                EventLeaderRow(
                                    id = doc.id,
                                    username = doc.getString("username") ?: "VibePlay user",
                                    eventGiftCoins = doc.getLong("eventGiftCoins") ?: 0L,
                                    giftCount = doc.getLong("giftCount") ?: 0L
                                )
                            )
                        }
                    }
                }
            onDispose { registration.remove() }
        }
    }

    DisposableEffect(selectedEvent?.id, selectedParticipant?.id, canManageEvents) {
        val eventId = selectedEvent?.id
        val userId = selectedParticipant?.id
        if (!canManageEvents || eventId.isNullOrBlank() || userId.isNullOrBlank()) {
            participantGifts.clear()
            onDispose { }
        } else {
            val registration = db.collection("events").document(eventId)
                .collection("gift_entries").whereEqualTo("senderId", userId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        message = error.localizedMessage ?: "Unable to load gift history"
                    } else {
                        participantGifts.clear()
                        snapshot?.documents
                            ?.sortedByDescending { it.getTimestamp("createdAt")?.seconds ?: 0L }
                            ?.take(50)
                            ?.forEach { doc ->
                                participantGifts.add(
                                    EventGiftRow(
                                        id = doc.id,
                                        senderName = doc.getString("senderName") ?: selectedParticipant?.username ?: "VibePlay user",
                                        recipientId = doc.getString("recipientId").orEmpty(),
                                        coinCost = doc.getLong("coinCost") ?: 0L,
                                        quantity = doc.getLong("quantity") ?: 1L
                                    )
                                )
                            }
                    }
                }
            onDispose { registration.remove() }
        }
    }

    fun openEditor(event: AdminEventRow?) {
        selectedEvent = null
        editingId = event?.id.orEmpty()
        title = event?.title.orEmpty()
        subtitle = event?.subtitle.orEmpty()
        description = event?.description.orEmpty()
        bannerUrl = event?.bannerImageUrl.orEmpty()
        registrationUrl = event?.registrationUrl.orEmpty()
        val isoFormatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        startsAt = event?.startsAt?.toDate()?.let(isoFormatter::format).orEmpty()
        endsAt = event?.endsAt?.toDate()?.let(isoFormatter::format).orEmpty()
        showEditor = true
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (canManageEvents) "Event Control Center" else "Events") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (canManageEvents) {
                        IconButton(onClick = { openEditor(null) }) {
                            Icon(Icons.Filled.Add, contentDescription = "Create event")
                        }
                    }
                }
            )
        }
    ) { padding ->
        if (!canManageEvents) {
            Column(Modifier.fillMaxSize().padding(padding).padding(24.dp), verticalArrangement = Arrangement.Center) {
                Text("This area is available to the VibePlay Official account only.")
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF211332)),
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(18.dp)) {
                            Text("SUPER ADMIN", color = Color(0xFFE8C7FF), fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(6.dp))
                            Text("Events, banners & live coin leaderboard", color = Color.White, style = MaterialTheme.typography.titleLarge)
                            Text("Rankings count verified gift coins sent only during each event.", color = Color(0xFFD7C8E2))
                        }
                    }
                }
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Your events", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Button(onClick = { openEditor(null) }) { Icon(Icons.Filled.Add, null); Text(" Create") }
                    }
                }
                if (loading) item { CircularProgressIndicator() }
                items(events, key = { it.id }) { event ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { selectedEvent = event },
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(event.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(event.status, color = Color(0xFF7A45D8), fontWeight = FontWeight.SemiBold)
                            }
                            if (event.subtitle.isNotBlank()) Text(event.subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.EmojiEvents, null, tint = Color(0xFFE0A52D))
                                Text(" ${event.totalGiftCoins} event gift coins", fontWeight = FontWeight.Bold)
                            }
                            Text(
                                "${event.participantCount} participants · Event gift leaderboard",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { openEditor(event) }) { Text("Edit") }
                                if (event.status != "CANCELLED" && event.status != "ENDED") {
                                    TextButton(onClick = { runAdminAction(db, event.id, "cancel", saving = { saving = it }, onMessage = { message = it }) }) {
                                        Text("Cancel event")
                                    }
                                }
                                if (event.status == "ACTIVE" || event.status == "SCHEDULED") {
                                    TextButton(onClick = { runAdminAction(functions, event.id, "pause", saving = { saving = it }, onMessage = { message = it }) }) {
                                        Icon(Icons.Filled.Pause, null); Text(" Pause")
                                    }
                                    TextButton(onClick = { runAdminAction(functions, event.id, "end", saving = { saving = it }, onMessage = { message = it }) }) {
                                        Icon(Icons.Filled.Stop, null); Text(" End")
                                    }
                                } else if (event.status == "PAUSED") {
                                    TextButton(onClick = { runAdminAction(functions, event.id, "resume", saving = { saving = it }, onMessage = { message = it }) }) {
                                        Icon(Icons.Filled.PlayArrow, null); Text(" Resume")
                                    }
                                }
                                TextButton(onClick = { selectedEvent = event }) { Text("Leaderboard") }
                            }
                        }
                    }
                }
                if (events.isEmpty() && !loading) item { Text("No events yet. Create your first event banner.") }
                message?.let { text -> item { Text(text, color = MaterialTheme.colorScheme.error) } }
            }
        }
    }

    if (showEditor) {
        AlertDialog(
            onDismissRequest = { if (!saving) showEditor = false },
            title = { Text(if (editingId.isBlank()) "Create event" else "Edit event") },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { OutlinedTextField(title, { title = it }, label = { Text("Event name") }, singleLine = true) }
                    item { OutlinedTextField(subtitle, { subtitle = it }, label = { Text("Subtitle") }, singleLine = true) }
                    item { OutlinedTextField(description, { description = it }, label = { Text("Description") }, minLines = 2) }
                    item { OutlinedTextField(bannerUrl, { bannerUrl = it }, label = { Text("Banner image HTTPS URL") }, singleLine = true) }
                    item { OutlinedTextField(registrationUrl, { registrationUrl = it }, label = { Text("Google Form / registration HTTPS URL") }, singleLine = true) }
                    item { OutlinedTextField(startsAt, { startsAt = it }, label = { Text("Start (ISO UTC, e.g. 2026-12-10T12:00:00Z") }, singleLine = true) }
                    item { OutlinedTextField(endsAt, { endsAt = it }, label = { Text("End (ISO UTC, e.g. 2026-12-12T12:00:00Z") }, singleLine = true) }
                    item { Text("Use direct HTTPS links. Event coin ranking is calculated from verified gift transactions only.", style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(enabled = !saving, onClick = {
                    val isoParser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssX", Locale.US).apply {
                        isLenient = false
                        timeZone = TimeZone.getTimeZone("UTC")
                    }
                    val startMs = runCatching { isoParser.parse(startsAt.trim())?.time }.getOrNull()
                    val endMs = runCatching { isoParser.parse(endsAt.trim())?.time }.getOrNull()
                    if (title.trim().length < 3 || startMs == null || endMs == null || endMs <= startMs) {
                        message = "Enter a valid name and ISO start/end date."
                    } else {
                        saving = true
                        val eventRef = if (editingId.isNotBlank()) {
                            db.collection("events").document(editingId)
                        } else {
                            db.collection("events").document()
                        }
                        val uid = FirebaseAuth.getInstance().currentUser?.uid
                        if (uid.isNullOrBlank()) {
                            saving = false
                            message = "Please sign in again."
                        } else {
                            eventRef.get()
                                .addOnSuccessListener { existing ->
                                    val now = System.currentTimeMillis()
                                    val oldStatus = existing.getString("status").orEmpty()
                                    val computedStatus = if (startMs > now) "SCHEDULED" else if (endMs > now) "ACTIVE" else "ENDED"
                                    val status = if (oldStatus in listOf("PAUSED", "CANCELLED", "ENDED")) oldStatus else computedStatus
                                    val payload = hashMapOf<String, Any>(
                                        "title" to title.trim(),
                                        "subtitle" to subtitle.trim(),
                                        "description" to description.trim(),
                                        "bannerImageUrl" to bannerUrl.trim(),
                                        "registrationUrl" to registrationUrl.trim(),
                                        "startsAt" to Timestamp(java.util.Date(startMs)),
                                        "endsAt" to Timestamp(java.util.Date(endMs)),
                                        "status" to status,
                                        "leaderboardFrozen" to (status == "ENDED" || status == "CANCELLED"),
                                        "createdBy" to (existing.getString("createdBy") ?: uid),
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                    if (!existing.exists()) {
                                        payload["createdAt"] = FieldValue.serverTimestamp()
                                        payload["totalGiftCoins"] = 0L
                                        payload["giftTransactionCount"] = 0L
                                        payload["participantCount"] = 0L
                                    }
                                    eventRef.set(payload, com.google.firebase.firestore.SetOptions.merge())
                                        .addOnSuccessListener {
                                            saving = false
                                            showEditor = false
                                            message = "Event saved successfully."
                                        }
                                        .addOnFailureListener { error ->
                                            saving = false
                                            message = error.localizedMessage ?: "Unable to save event."
                                        }
                                }
                                .addOnFailureListener { error ->
                                    saving = false
                                    message = error.localizedMessage ?: "Unable to verify event access."
                                }
                        }
                    }
                }) { Text(if (saving) "Saving…" else "Save event") }
            },
            dismissButton = { TextButton(onClick = { showEditor = false }) { Text("Cancel") } }
        )
    }

    selectedParticipant?.let { participant ->
        AlertDialog(
            onDismissRequest = { selectedParticipant = null },
            title = { Text("${participant.username} · Gift History") },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { Text("Event gift coins: ${participant.eventGiftCoins}", fontWeight = FontWeight.Bold) }
                    item { Text("Recent verified gift transactions", color = MaterialTheme.colorScheme.primary) }
                    items(participantGifts, key = { it.id }) { gift ->
                        Column(Modifier.fillMaxWidth()) {
                            Text("${gift.senderName} · ${gift.coinCost} coins", fontWeight = FontWeight.SemiBold)
                            Text("Quantity: ${gift.quantity} · Recipient ID: ${gift.recipientId}", style = MaterialTheme.typography.bodySmall)
                        }
                        Divider()
                    }
                    if (participantGifts.isEmpty()) item { Text("No gift details available yet.") }
                }
            },
            confirmButton = { TextButton(onClick = { selectedParticipant = null }) { Text("Close") } }
        )
    }

    selectedEvent?.let { event ->
        AlertDialog(
            onDismissRequest = { selectedEvent = null },
            title = { Text("${event.title} · Leaderboard") },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    item { Text("Top 100 · Event gift coins only", color = MaterialTheme.colorScheme.primary) }
                    items(leaderboard.size) { index ->
                        val row = leaderboard[index]
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            TextButton(onClick = { selectedParticipant = row }) {
                                Text("${index + 1}. ${row.username}")
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("${row.eventGiftCoins}", fontWeight = FontWeight.Bold)
                                Text("${row.giftCount} gifts", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    if (leaderboard.isEmpty()) item { Text("No verified gift coins yet.") }
                }
            },
            confirmButton = { TextButton(onClick = { selectedEvent = null }) { Text("Close") } }
        )
    }
}

private fun runAdminAction(
    db: FirebaseFirestore,
    eventId: String,
    action: String,
    saving: (Boolean) -> Unit,
    onMessage: (String) -> Unit
) {
    saving(true)
    val ref = db.collection("events").document(eventId)
    ref.get()
        .addOnSuccessListener { snapshot ->
            if (!snapshot.exists()) {
                saving(false)
                onMessage("Event not found.")
                return@addOnSuccessListener
            }
            val status = when (action) {
                "cancel" -> "CANCELLED"
                "end" -> "ENDED"
                "pause" -> "PAUSED"
                "resume" -> {
                    val start = snapshot.getTimestamp("startsAt")?.toDate()?.time ?: 0L
                    val end = snapshot.getTimestamp("endsAt")?.toDate()?.time ?: 0L
                    if (end <= System.currentTimeMillis() || start <= 0L) {
                        saving(false)
                        onMessage("This event has ended. Create a new event instead.")
                        return@addOnSuccessListener
                    }
                    if (start > System.currentTimeMillis()) "SCHEDULED" else "ACTIVE"
                }
                else -> {
                    saving(false)
                    onMessage("Unsupported event action.")
                    return@addOnSuccessListener
                }
            }
            val updates = hashMapOf<String, Any>(
                "status" to status,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (action == "cancel" || action == "end") {
                updates["leaderboardFrozen"] = true
                updates[if (action == "cancel") "cancelledAt" else "endedAt"] = FieldValue.serverTimestamp()
            } else if (action == "resume") {
                updates["leaderboardFrozen"] = false
            }
            ref.update(updates)
                .addOnSuccessListener { saving(false); onMessage("Event updated successfully.") }
                .addOnFailureListener { error ->
                    saving(false)
                    onMessage(error.localizedMessage ?: "Unable to update event.")
                }
        }
        .addOnFailureListener { error ->
            saving(false)
            onMessage(error.localizedMessage ?: "Unable to load event.")
        }
}
