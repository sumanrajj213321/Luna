package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query

private data class FamilyRankingEntry(
    val id: String, val name: String, val coverUrl: String, val memberCount: Long,
    val level: Long, val totalExp: Long, val levelExp: Long, val levelRequiredExp: Long,
    val bulletin: String, val tags: List<String>, val requiresApproval: Boolean
)

private fun rankingFamilyCapacity(level: Int): Int = level.coerceIn(1, 30) * 50

@Composable
fun FamilyRankingScreen(onBack: () -> Unit, onOpenMyFamily: () -> Unit = {}) {
    val db = remember { FirebaseFirestore.getInstance() }
    val user = FirebaseAuth.getInstance().currentUser
    val userId = user?.uid.orEmpty()
    var families by remember { mutableStateOf<List<FamilyRankingEntry>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var selectedFamily by remember { mutableStateOf<FamilyRankingEntry?>(null) }
    var busyFamilyId by remember { mutableStateOf<String?>(null) }
    var joinedFamilyId by remember { mutableStateOf<String?>(null) }
    var requestStatuses by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var membershipKnown by remember { mutableStateOf(false) }

    DisposableEffect(userId) {
        var registration: ListenerRegistration? = null
        var membershipRegistration: ListenerRegistration? = null
        if (userId.isNotBlank()) {
            membershipRegistration = db.collection("users").document(userId)
                .collection("family").document("current")
                .addSnapshotListener { snapshot, exception ->
                    if (exception != null) {
                        error = exception.localizedMessage ?: "Could not check Family membership."
                    } else {
                        joinedFamilyId = snapshot?.getString("familyId")?.takeIf { it.isNotBlank() }
                        membershipKnown = true
                    }
                }
        } else {
            membershipKnown = true
        }
        registration = db.collection("families")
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
                            coverUrl = doc.getString("coverUrl").orEmpty(),
                            memberCount = doc.getLong("memberCount") ?: 0L,
                            level = doc.getLong("familyLevel") ?: 1L,
                            totalExp = doc.getLong("familyExpTotal") ?: 0L,
                            levelExp = doc.getLong("familyLevelExp") ?: 0L,
                            levelRequiredExp = (doc.getLong("familyLevelRequiredExp") ?: 40000L).coerceAtLeast(1L),
                            bulletin = doc.getString("bulletin").orEmpty(),
                            tags = (doc.get("tags") as? List<*>)?.filterIsInstance<String>() ?: emptyList(),
                            requiresApproval = doc.getBoolean("requiresApproval") == true
                        )
                    }.sortedByDescending { it.totalExp }
                    loading = false
                    error = null
                }
            }
        onDispose {
            registration?.remove()
            membershipRegistration?.remove()
        }
    }

    fun joinFamily(target: FamilyRankingEntry) {
        if (userId.isBlank()) {
            error = "Please sign in to join a Family."
            return
        }
        if (joinedFamilyId != null) {
            error = "You already belong to a Family."
            return
        }
        if (busyFamilyId != null) return
        busyFamilyId = target.id
        error = null
        val familyRef = db.collection("families").document(target.id)
        val memberRef = familyRef.collection("members").document(userId)
        val membershipRef = db.collection("users").document(userId).collection("family").document("current")
        val requestRef = familyRef.collection("joinRequests").document(userId)
        db.runTransaction { tx ->
            val familySnap = tx.get(familyRef)
            check(familySnap.exists()) { "Family not found." }
            check(!tx.get(membershipRef).exists()) { "You already belong to a Family." }
            val requestSnap = tx.get(requestRef)
            val count = (familySnap.getLong("memberCount") ?: 0L).toInt()
            val capacity = rankingFamilyCapacity((familySnap.getLong("familyLevel") ?: 1L).toInt())
            check(count < capacity) { "This Family is full." }
            val requiresApproval = familySnap.getBoolean("requiresApproval") == true
            if (requiresApproval && requestSnap.getString("status") != "APPROVED") {
                tx.set(requestRef, mapOf(
                    "userId" to userId,
                    "username" to (user?.displayName ?: "Yuna user"),
                    "avatarUrl" to (user?.photoUrl?.toString() ?: ""),
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ))
                return@runTransaction "REQUESTED"
            }
            tx.set(memberRef, mapOf(
                "userId" to userId,
                "username" to (user?.displayName ?: "Yuna user"),
                "avatarUrl" to (user?.photoUrl?.toString() ?: ""),
                "role" to "Member",
                "joinedAt" to FieldValue.serverTimestamp()
            ))
            tx.set(membershipRef, mapOf(
                "familyId" to target.id,
                "familyName" to (familySnap.getString("name") ?: "Family"),
                "role" to "Member",
                "updatedAt" to FieldValue.serverTimestamp()
            ))
            tx.update(familyRef, mapOf(
                "memberCount" to count + 1,
                "memberIds" to FieldValue.arrayUnion(userId),
                "updatedAt" to FieldValue.serverTimestamp()
            ))
            if (requestSnap.exists()) tx.update(requestRef, mapOf("status" to "JOINED", "updatedAt" to FieldValue.serverTimestamp()))
            "JOINED"
        }.addOnSuccessListener { result ->
            busyFamilyId = null
            if (result == "REQUESTED") {
                requestStatuses = requestStatuses + (target.id to "PENDING")
                error = "Join request sent. The Family owner must approve it."
            } else {
                joinedFamilyId = target.id
                requestStatuses = requestStatuses + (target.id to "JOINED")
                error = null
            }
        }.addOnFailureListener { exception ->
            busyFamilyId = null
            error = exception.localizedMessage ?: "Could not join Family."
        }
    }

    @Composable
    fun JoinAction(family: FamilyRankingEntry, compact: Boolean = false) {
        val full = family.memberCount >= rankingFamilyCapacity(family.level.toInt())
        val status = requestStatuses[family.id]
        val alreadyInThisFamily = joinedFamilyId == family.id
        val unavailable = joinedFamilyId != null && !alreadyInThisFamily
        val label = when {
            busyFamilyId == family.id -> "Joining…"
            alreadyInThisFamily -> "Joined"
            status == "PENDING" -> "Request sent"
            full -> "Full"
            unavailable -> "Already in a Family"
            !membershipKnown || userId.isBlank() -> "Sign in"
            else -> "Join"
        }
        val action = {
            if (alreadyInThisFamily) onOpenMyFamily() else joinFamily(family)
        }
        if (compact) {
            OutlinedButton(
                onClick = action,
                enabled = alreadyInThisFamily || (!full && !unavailable && status != "PENDING" && busyFamilyId == null && membershipKnown && userId.isNotBlank())
            ) { Text(label) }
        } else {
            Button(
                onClick = action,
                enabled = alreadyInThisFamily || (!full && !unavailable && status != "PENDING" && busyFamilyId == null && membershipKnown && userId.isNotBlank()),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8F24D8)),
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (alreadyInThisFamily) "Open Family" else label, fontWeight = FontWeight.Bold) }
        }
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
            error != null && families.isEmpty() -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) { Text(error.orEmpty(), color = Color(0xFFB3261E)) }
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
                    Surface(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable { selectedFamily = family },
                        color = Color(0xFFF8F6FB),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            val familyDpShape = RoundedCornerShape(12.dp)
                            Box(
                                Modifier.size(72.dp)
                                    .border(2.dp, Brush.linearGradient(listOf(Color(0xFFD8B15A), Color(0xFF8D7440), Color(0xFF45DFFF), Color(0xFFD8B15A))), familyDpShape)
                                    .padding(2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                AsyncImage(model = family.coverUrl.takeIf { it.isNotBlank() }, contentDescription = family.name,
                                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)), contentScale = ContentScale.Crop)
                                Surface(color = when (rank) { 1 -> Color(0xFFFFC94D); 2 -> Color(0xFFC4CAD4); 3 -> Color(0xFFCF9369); else -> purple },
                                    shape = RoundedCornerShape(8.dp), modifier = Modifier.align(Alignment.TopEnd).padding(3.dp)) {
                                    Text("Lv.${family.level}", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp))
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(family.name, color = Color(0xFF29252F), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${family.memberCount}/${rankingFamilyCapacity(family.level.toInt())} members", color = muted, style = MaterialTheme.typography.bodySmall)
                                Spacer(Modifier.height(6.dp))
                                Text("Total EXP ${String.format("%,d", family.totalExp)}", color = Color(0xFF5C3A7A), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.height(4.dp))
                                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(8.dp)), color = Color(0xFFFFC400), trackColor = Color(0xFFE5E1E9))
                                Spacer(Modifier.height(7.dp))
                                JoinAction(family, compact = true)
                            }
                            Spacer(Modifier.width(8.dp))
                            Text("No. $rank", color = muted, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
        }
    }

    selectedFamily?.let { family ->
        AlertDialog(
            onDismissRequest = { selectedFamily = null },
            title = { Text(family.name, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    AsyncImage(
                        model = family.coverUrl.takeIf { it.isNotBlank() },
                        contentDescription = family.name,
                        modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Text("Level ${family.level}  •  ${family.memberCount}/${rankingFamilyCapacity(family.level.toInt())} members")
                    Text("Total EXP ${String.format("%,d", family.totalExp)}")
                    Text(if (family.requiresApproval) "Joining requires Family owner approval." else "Anyone can join while seats are available.")
                    if (family.bulletin.isNotBlank()) Text(family.bulletin)
                    if (family.tags.isNotEmpty()) Text("Tags: ${family.tags.joinToString(" • ")}")
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                JoinAction(family)
            },
            dismissButton = {
                TextButton(onClick = { selectedFamily = null }) { Text("Close") }
            }
        )
    }
}
