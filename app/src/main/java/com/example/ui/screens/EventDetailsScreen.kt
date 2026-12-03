package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class PublicEventLeader(val username: String, val coins: Long)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventDetailsScreen(eventId: String, onBack: () -> Unit) {
    val context = LocalContext.current
    var data by remember(eventId) { mutableStateOf<Map<String, Any>?>(null) }
    var loading by remember(eventId) { mutableStateOf(true) }
    var error by remember(eventId) { mutableStateOf<String?>(null) }
    val leaderboard = remember(eventId) { mutableStateListOf<PublicEventLeader>() }

    DisposableEffect(eventId) {
        if (eventId.isBlank()) {
            loading = false
            error = "Event not found."
            onDispose { }
        } else {
            val registration = FirebaseFirestore.getInstance().collection("events")
                .document(eventId).addSnapshotListener { snapshot, exception ->
                    if (exception != null) {
                        error = exception.localizedMessage ?: "Unable to load event."
                        loading = false
                    } else {
                        data = snapshot?.takeIf { it.exists() }?.data
                        if (data == null) error = "This event is no longer available."
                        loading = false
                    }
                }
            onDispose { registration.remove() }
        }
    }

    DisposableEffect(eventId) {
        if (eventId.isBlank()) {
            onDispose { }
        } else {
            val registration = FirebaseFirestore.getInstance().collection("events")
                .document(eventId).collection("leaderboard")
                .orderBy("eventGiftCoins", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .limit(10)
                .addSnapshotListener { snapshot, _ ->
                    leaderboard.clear()
                    snapshot?.documents?.forEach { doc ->
                        leaderboard.add(
                            PublicEventLeader(
                                username = doc.getString("username") ?: "VibePlay user",
                                coins = doc.getLong("eventGiftCoins") ?: 0L
                            )
                        )
                    }
                }
            onDispose { registration.remove() }
        }
    }

    val title = data?.get("title") as? String ?: "VibePlay Event"
    val subtitle = data?.get("subtitle") as? String ?: ""
    val description = data?.get("description") as? String ?: ""
    val banner = data?.get("bannerImageUrl") as? String ?: ""
    val registrationUrl = data?.get("registrationUrl") as? String ?: ""
    val status = data?.get("status") as? String ?: "UPCOMING"
    val startsAt = data?.get("startsAt") as? com.google.firebase.Timestamp
    val endsAt = data?.get("endsAt") as? com.google.firebase.Timestamp
    val totalCoins = data?.get("totalGiftCoins") as? Long ?: 0L
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Event Details") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        when {
            loading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            data == null -> Box(Modifier.fillMaxSize().padding(padding).padding(24.dp), contentAlignment = Alignment.Center) {
                Text(error ?: "Event unavailable.")
            }
            else -> Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Card(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFF24153B))) {
                    Box(Modifier.fillMaxWidth().height(210.dp)) {
                        if (banner.startsWith("https://")) {
                            AsyncImage(model = banner, contentDescription = title, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        } else {
                            Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF6C3BA8), Color(0xFF20142F), Color(0xFFB55A86)))))
                        }
                        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.28f)))
                        Column(Modifier.align(Alignment.BottomStart).padding(18.dp)) {
                            Text(status.replace('_', ' '), color = Color(0xFFFFD98B), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Text(title, color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                            if (subtitle.isNotBlank()) Text(subtitle, color = Color.White.copy(alpha = 0.9f))
                        }
                    }
                }
                if (description.isNotBlank()) {
                    Text("About this event", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(description, style = MaterialTheme.typography.bodyLarge)
                }
                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Event schedule", fontWeight = FontWeight.Bold)
                        Text("Starts: " + (startsAt?.toDate()?.let { dateFormat.format(it) } ?: "To be announced"))
                        Text("Ends: " + (endsAt?.toDate()?.let { dateFormat.format(it) } ?: "To be announced"))
                        Text("Event gift coins: ${totalCoins}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        Text("Leaderboard counts only verified gift coins sent during this event.", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Text("Event leaderboard", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Top 10 · Event gift coins", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        if (leaderboard.isEmpty()) {
                            Text("Leaderboard will appear when verified event gifts are sent.", style = MaterialTheme.typography.bodySmall)
                        } else {
                            leaderboard.forEachIndexed { index, leader ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("${index + 1}. ${leader.username}", modifier = Modifier.weight(1f))
                                    Text("${leader.coins}", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                if (registrationUrl.startsWith("https://")) {
                    Button(
                        onClick = {
                            runCatching {
                                context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(registrationUrl)))
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("Register / Join Event")
                        Spacer(Modifier.height(1.dp))
                        Icon(Icons.Filled.OpenInNew, contentDescription = null)
                    }
                }
            }
        }
    }
}
