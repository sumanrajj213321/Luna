package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.tasks.await
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.CharmProgression
import com.example.ui.components.CharmEmblem
import com.example.data.model.UserProfile

private val CharmPurple = Color(0xFF8955F6)
private val CharmInk = Color(0xFF25243A)
private val CharmMuted = Color(0xFF9699B3)
private val CharmGold = Color(0xFFFFD84D)

private const val YUNA_CHARM_CATALOG_URL = "https://yuna-catalog.sumanrajj213321.workers.dev"

suspend fun loadD1CharmMilestones(): List<Long> = withContext(Dispatchers.IO) {
    val user = Firebase.auth.currentUser ?: throw IllegalStateException("Sign in is required.")
    val token = user.getIdToken(false).await().token ?: throw IllegalStateException("Missing sign-in token.")
    val connection = URL("$YUNA_CHARM_CATALOG_URL/v1/catalog?type=charm").openConnection() as HttpURLConnection
    try {
        connection.requestMethod = "GET"
        connection.connectTimeout = 12000
        connection.readTimeout = 15000
        connection.setRequestProperty("Authorization", "Bearer $token")
        connection.setRequestProperty("Accept", "application/json")
        val status = connection.responseCode
        val stream = if (status in 200..299) connection.inputStream else connection.errorStream
        val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        check(status in 200..299) { "Charm catalogue request failed ($status)." }
        val rows = JSONObject(body).optJSONArray("items") ?: return@withContext emptyList()
        val parsed = buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val payload = runCatching { JSONObject(row.optString("payload", "{}")) }.getOrDefault(JSONObject())
                val threshold = payload.optLong("threshold", 0L)
                if (threshold > 0L) add(row.optInt("sortOrder", index) to threshold)
            }
        }.sortedBy { it.first }.map { it.second }
        if (parsed.size == CharmProgression.milestones.size) parsed else emptyList()
    } finally {
        connection.disconnect()
    }
}

@Composable
fun CharmLevelsScreen(
    profile: UserProfile,
    onBack: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var milestones by remember { mutableStateOf(CharmProgression.milestones) }
    LaunchedEffect(Unit) {
        runCatching { loadD1CharmMilestones() }
            .onSuccess { remote -> if (remote.isNotEmpty()) milestones = remote }
            .onFailure { android.util.Log.w("CharmLevels", "Using local charm milestones", it) }
    }
    val charms = CharmProgression.fromReceivedGiftCoins(profile.totalGiftCoinsReceived)
    val level = milestones.indexOfLast { charms >= it }.let { if (it < 0) 0L else it + 1L }
    val nextGoal = milestones.firstOrNull { charms < it }
    val previousGoal = milestones.lastOrNull { charms >= it } ?: 0L
    val progress = if (nextGoal == null) 1f else
        ((charms - previousGoal).toFloat() / (nextGoal - previousGoal).toFloat()).coerceIn(0f, 1f)

    Column(
        modifier = Modifier.fillMaxSize().background(Color.White)
    ) {
        Box(
            modifier = Modifier.fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color(0xFF7545F6), Color(0xFFB48AFF), Color.White)))
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Spacer(Modifier.weight(1f))
                    Text("Charms", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    Box(Modifier.width(48.dp))
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 34.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    TextButton(onClick = { selectedTab = 0 }) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Charm", color = if (selectedTab == 0) Color.White else Color.White.copy(alpha = .65f), fontWeight = FontWeight.Bold)
                            if (selectedTab == 0) Box(Modifier.padding(top = 3.dp).size(width = 30.dp, height = 3.dp).clip(CircleShape).background(Color(0xFF25DDF5)))
                        }
                    }
                    TextButton(onClick = { selectedTab = 1 }) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Active Levels", color = if (selectedTab == 1) Color.White else Color.White.copy(alpha = .65f), fontWeight = FontWeight.Bold)
                            if (selectedTab == 1) Box(Modifier.padding(top = 3.dp).size(width = 30.dp, height = 3.dp).clip(CircleShape).background(Color(0xFF25DDF5)))
                        }
                    }
                }
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(top = 18.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = Color.White,
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = profile.avatarUrl,
                            contentDescription = "Profile photo",
                            modifier = Modifier.size(76.dp).clip(CircleShape).background(Color(0xFFEDEAF8))
                        )
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(profile.username, color = CharmInk, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(5.dp))
                            Text("${CharmProgression.nameForLevel(level)}  ·  $charms Charms", color = CharmMuted, fontSize = 17.sp)
                        }
                    }
                }
                if (nextGoal != null) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 36.dp)
                            .clip(RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp))
                            .background(Color(0xFFDCE3FF).copy(alpha = .92f))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                            Text("Need ${(nextGoal - charms).coerceAtLeast(0)} to reach ${CharmProgression.nameForLevel(level + 1L)}", color = Color(0xFF6255B5), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            Spacer(Modifier.width(5.dp))
                            CharmEmblem(level = (level + 1L).toInt(), size = 19.dp)
                        }
                        LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().padding(top = 7.dp).height(4.dp).clip(CircleShape), color = CharmPurple, trackColor = Color.White)
                    }
                }
            }
        }

        if (selectedTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                            .background(Brush.verticalGradient(listOf(Color(0xFF171024), Color(0xFF26143C), Color(0xFF120B1D))))
                            .border(1.dp, Color(0xFF7545A0), RoundedCornerShape(18.dp))
                            .padding(horizontal = 8.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Yuna – Charm Level Badges", color = Color(0xFFFFE6B0), fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Text("Star  ✦  Diamond  ✦  Crown  ✦  Divine", color = Color(0xFFC18BFF), fontSize = 11.sp)
                        Spacer(Modifier.height(10.dp))
                        for (row in 0 until 3) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 5.dp)
                                    .clip(RoundedCornerShape(13.dp)).background(Color(0xFF21152F))
                                    .border(1.dp, Color(0xFF593875), RoundedCornerShape(13.dp))
                                    .padding(vertical = 6.dp, horizontal = 2.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                for (column in 0 until 7) {
                                    val badgeLevel = row * 7 + column + 1
                                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        CharmEmblem(level = badgeLevel, size = 38.dp)
                                        Text(
                                            CharmProgression.nameForLevel(badgeLevel.toLong()),
                                            modifier = Modifier.fillMaxWidth().padding(top = 3.dp),
                                            color = Color(0xFFFFDDA8),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false,
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text("Active Charms", fontSize = 21.sp, color = Color.Black, fontWeight = FontWeight.Bold)
                }
                itemsIndexed(milestones.filter { charms >= it }) { index, milestone ->
                    Row(
                        modifier = Modifier.fillMaxWidth().background(Color(0xFFF6F4FA), RoundedCornerShape(14.dp)).padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(1.dp)) { val charmIndex = milestones.indexOf(milestone) + 1; CharmEmblem(level = charmIndex, size = 40.dp, showLevel = false) }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(CharmProgression.nameForLevel(CharmProgression.milestones.indexOf(milestone) + 1L), fontWeight = FontWeight.Bold, color = CharmInk)
                            Text("${formatCharmGoal(milestone)} Charms", color = CharmMuted)
                        }
                        Text("ACTIVE", color = Color(0xFF2AA876), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                if (charms < (milestones.firstOrNull() ?: 1L)) {
                    item { Text("No Charm Level unlocked yet. Receive room gifts to unlock your first icon.", color = CharmMuted) }
                }
            }
        }
    }
}

private fun formatCharmGoal(value: Long): String = when {
    value >= 1_000_000L -> "${value / 1_000_000L}m"
    value >= 1_000L -> "${value / 1_000L}k"
    else -> value.toString()
}
