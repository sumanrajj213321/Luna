package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query

private data class FamilyRankingEntry(
    val id: String, val name: String, val coverUrl: String, val memberCount: Long,
    val level: Long, val totalExp: Long, val levelExp: Long, val levelRequiredExp: Long
)

@Composable
fun FamilyRankingScreen(onBack: () -> Unit) {
    val db = remember { FirebaseFirestore.getInstance() }
    var families by remember { mutableStateOf<List<FamilyRankingEntry>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        var registration: ListenerRegistration? = db.collection("families")
            .orderBy("familyExpTotal", Query.Direction.DESCENDING)
            .limit(100)
            .addSnapshotListener { snapshot, exception ->
                if (exception != null) {
                    error = exception.localizedMessage ?: "Could not load family rankings"
                    loading = false
                } else {
                    families = snapshot?.documents.orEmpty().map { doc ->
                        FamilyRankingEntry(
                            id = doc.id,
                            name = doc.getString("name") ?: "Unnamed Family",
                            coverUrl = doc.getString("coverUrl") ?: doc.getString("ownerAvatarUrl").orEmpty(),
                            memberCount = doc.getLong("memberCount") ?: 0L,
                            level = doc.getLong("familyLevel") ?: 1L,
                            totalExp = doc.getLong("familyExpTotal") ?: 0L,
                            levelExp = doc.getLong("familyLevelExp") ?: 0L,
                            levelRequiredExp = (doc.getLong("familyLevelRequiredExp") ?: 40000L).coerceAtLeast(1L)
                        )
                    }.sortedByDescending { it.totalExp }
                    loading = false
                    error = null
                }
            }
        onDispose { registration?.remove() }
    }

    val purple = Color(0xFF8F24D8)
    val muted = Color(0xFF9299A7)
    Column(Modifier.fillMaxSize().background(Color(0xFFFFFEFF))) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color(0xFF292333)) }
            Text("Family Ranking", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        Text("Families ranked by total EXP", color = muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 24.dp, bottom = 14.dp))
        when {
            loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = purple) }
            error != null -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) { Text(error.orEmpty(), color = Color(0xFFB3261E)) }
            families.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Groups, contentDescription = null, tint = muted, modifier = Modifier.size(42.dp))
                    Text("No family rankings yet", color = muted)
                }
            }
            else -> LazyColumn(contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                itemsIndexed(families, key = { _, item -> item.id }) { index, family ->
                    val rank = index + 1
                    val progress = (family.levelExp.toFloat() / family.levelRequiredExp.toFloat()).coerceIn(0f, 1f)
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFFF8F6FB)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(82.dp), contentAlignment = Alignment.Center) {
                            AsyncImage(model = family.coverUrl.takeIf { it.isNotBlank() }, contentDescription = family.name,
                                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop)
                            Surface(color = when (rank) { 1 -> Color(0xFFFFC94D); 2 -> Color(0xFFC4CAD4); 3 -> Color(0xFFCF9369); else -> purple },
                                shape = RoundedCornerShape(8.dp), modifier = Modifier.align(Alignment.TopEnd).padding(3.dp)) {
                                Text("Lv.${family.level}", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp))
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(family.name, color = Color(0xFF29252F), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${family.memberCount}/800 members", color = muted, style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(8.dp))
                            Text("Total EXP ${String.format("%,d", family.totalExp)}", color = Color(0xFF5C3A7A), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(4.dp))
                            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(8.dp)), color = Color(0xFFFFC400), trackColor = Color(0xFFE5E1E9))
                        }
                        Spacer(Modifier.width(8.dp))
                        Text("No. $rank", color = muted, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}
