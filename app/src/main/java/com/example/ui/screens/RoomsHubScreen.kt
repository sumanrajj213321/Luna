package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.FollowEdge
import com.example.data.model.RoomCategory
import com.example.data.model.RoomCoverPreset
import com.example.data.model.UserProfile
import com.example.data.model.VoiceRoom
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import com.example.ui.components.VoiceRoomCard
import com.example.ui.components.VibeAvatar
import com.example.ui.components.RoomCoverImage
import com.example.ui.components.coverDrawableRes
import com.example.ui.state.UiState
import com.example.ui.theme.VibeCyan
import com.example.ui.theme.VibePink
import com.example.ui.theme.VibeViolet

private const val ROOM_CATALOG_BASE_URL = "https://yuna-catalog.sumanrajj213321.workers.dev"

private data class D1RoomCover(val key: String, val label: String)

private suspend fun loadD1RoomCovers(): List<D1RoomCover> = withContext(Dispatchers.IO) {
    val user = Firebase.auth.currentUser ?: throw IllegalStateException("Sign in is required.")
    val token = user.getIdToken(false).await().token
        ?: throw IllegalStateException("Could not refresh sign-in token.")
    val connection = URL("$ROOM_CATALOG_BASE_URL/v1/catalog?type=room_background").openConnection() as HttpURLConnection
    try {
        connection.requestMethod = "GET"
        connection.connectTimeout = 12000
        connection.readTimeout = 15000
        connection.setRequestProperty("Authorization", "Bearer $token")
        connection.setRequestProperty("Accept", "application/json")
        connection.setRequestProperty("User-Agent", "YunaAndroid/1.0")
        val status = connection.responseCode
        val stream = if (status in 200..299) connection.inputStream else connection.errorStream
        val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        if (status !in 200..299) throw IllegalStateException("Room catalogue request failed ($status).")
        val rows = JSONObject(body).optJSONArray("items") ?: return@withContext emptyList()
        val validKeys = RoomCoverPreset.entries.map { it.key }.toSet()
        buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val key = row.optString("id").trim()
                val label = row.optString("name").trim()
                if (key in validKeys && label.isNotBlank()) add(D1RoomCover(key, label))
            }
        }.distinctBy { it.key }.sortedBy { cover -> RoomCoverPreset.entries.indexOfFirst { it.key == cover.key } }
    } finally {
        connection.disconnect()
    }
}

@Composable
fun RoomsHubScreen(
    currentUser: UserProfile,
    roomsState: UiState<List<VoiceRoom>>,
    recentRoomIds: List<String> = emptyList(),
    followingList: List<FollowEdge> = emptyList(),
    hasCreatedRoom: Boolean = currentUser.hasCreatedRoom,
    createdRoomId: String = currentUser.createdRoomId,
    isCreatingRoom: Boolean = false,
    onCreateRoom: (
        title: String,
        announcement: String,
        category: String,
        coverKey: String,
        locked: Boolean,
        rawPassword: String
    ) -> Unit,
    onOpenRoom: (VoiceRoom) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var announcement by remember { mutableStateOf("Welcome! Respect everyone & have fun.") }
    var category by remember { mutableStateOf(RoomCategory.CHILL) }
    var coverPreset by remember { mutableStateOf(RoomCoverPreset.PARTY_STAGE) }
    var d1RoomCovers by remember { mutableStateOf<List<D1RoomCover>>(emptyList()) }
    LaunchedEffect(Unit) { d1RoomCovers = runCatching { loadD1RoomCovers() }.getOrDefault(emptyList()) }
    var locked by remember { mutableStateOf(false) }
    var usePassword by remember { mutableStateOf(false) }
    var roomPassword by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }
    var selectedRoomTab by remember { mutableStateOf("Following") }
    var showJoinRoomDialog by remember { mutableStateOf(false) }
    var roomIdToJoin by remember { mutableStateOf("") }
    var joinRoomError by remember { mutableStateOf<String?>(null) }
    var showRoomCreateForm by remember { mutableStateOf(false) }

    val liveRooms = (roomsState as? UiState.Success)?.data ?: emptyList()
    val followingIds = remember(followingList) { followingList.map { it.peerId }.filter { it.isNotBlank() }.toSet() }
    val followingRooms = remember(liveRooms, followingIds) {
        liveRooms.filter { room ->
            room.hostId in followingIds ||
                room.effectiveOwnerId in followingIds ||
                room.activeMemberIds.any { memberId -> memberId in followingIds }
        }.distinctBy { it.id }
            .sortedByDescending { it.listenerCount + it.activeSpeakersCount }
    }
    val adminRooms = remember(liveRooms, currentUser.userId) {
        liveRooms.filter { room ->
            room.isRoomAdmin(currentUser.userId) || currentUser.userId in room.activeAdminIds
        }.distinctBy { it.id }
            .sortedByDescending { it.listenerCount + it.activeSpeakersCount }
    }
    val recentlyJoinedRooms = remember(liveRooms, recentRoomIds) {
        recentRoomIds.mapNotNull { roomId -> liveRooms.firstOrNull { it.id == roomId } }
            .distinctBy { it.id }
    }
    val myCreatedLiveRoom = remember(liveRooms, createdRoomId, currentUser.userId) {
        liveRooms.firstOrNull {
            (createdRoomId.isNotBlank() && it.id == createdRoomId) ||
                it.creatorId == currentUser.userId ||
                it.ownerId == currentUser.userId ||
                it.hostId == currentUser.userId
        } ?: createdRoomId.takeIf { hasCreatedRoom && it.isNotBlank() }?.let { roomId ->
            // Keep the permanent-room entry available even if the public LIVE-room
            // feed has not loaded yet. Navigation opens the room by its document ID.
            VoiceRoom(
                id = roomId,
                creatorId = currentUser.userId,
                hostId = currentUser.userId,
                ownerId = currentUser.userId,
                hostName = currentUser.username,
                ownerName = currentUser.username
            )
        }
    }

    val roomsCanvasColor = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) {
        Color(0xFF08080A)
    } else {
        MaterialTheme.colorScheme.background
    }

    val myRoom = remember(liveRooms, myCreatedLiveRoom, currentUser.userId) {
        liveRooms.firstOrNull { it.isOwner(currentUser.userId) } ?: myCreatedLiveRoom
    }
    val selectedRooms = when (selectedRoomTab) {
        "Following" -> followingRooms
        "Admin" -> adminRooms
        else -> recentlyJoinedRooms
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(roomsCanvasColor),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "my_room_entry") {
            Surface(
                modifier = Modifier.fillMaxWidth().testTag("my_room_entry_card"),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, VibeCyan.copy(alpha = 0.24f))
            ) {
                if (myRoom == null) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(76.dp).clip(RoundedCornerShape(16.dp))
                                .background(VibeCyan.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = VibeCyan, modifier = Modifier.size(38.dp))
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(
                                "Create My Room",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "Create your own voice room and invite friends",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = { showRoomCreateForm = true },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 7.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = VibeViolet),
                                modifier = Modifier.testTag("create_my_room_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                                Text("Create My Room", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(92.dp).clip(RoundedCornerShape(16.dp))
                            ) {
                                RoomCoverImage(
                                    roomId = myRoom.id,
                                    coverUrl = myRoom.coverUrl,
                                    fallbackCoverKey = myRoom.coverKey,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    myRoom.title.ifBlank { "My Room" },
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                    VibeAvatar(
                                        avatarUrl = currentUser.avatarUrl,
                                        username = currentUser.username,
                                        size = 30.dp,
                                        vipLevel = if (currentUser.isVipActive) currentUser.vipLevel else 0L
                                    )
                                    Column {
                                        Text(
                                            currentUser.username,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            "Room owner · ID: ${myRoom.publicRoomId.ifBlank { myRoom.id }}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                        Button(
                            onClick = { onOpenRoom(myRoom) },
                            modifier = Modifier.fillMaxWidth().testTag("enter_my_room_button"),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(vertical = 11.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = VibeViolet)
                        ) {
                            Text("Enter My Room", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Three room feeds only: Following, Admin and Recent. No extra Me/Popular
        // header tabs or duplicate section heading.
        item(key = "room_membership_tabs") {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf("Following", "Admin", "Recent").forEach { tab ->
                    val selected = selectedRoomTab == tab
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedRoomTab = tab }
                            .testTag("rooms_tab_${tab.lowercase()}")
                            .padding(horizontal = 3.dp, vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            tab,
                            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Box(
                            Modifier
                                .width(if (selected) 34.dp else 0.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (selected) VibeCyan else Color.Transparent)
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                Text(
                    "${selectedRooms.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = VibeCyan
                )
            }
        }

        if (selectedRooms.isNotEmpty()) {
            items(selectedRooms.chunked(2), key = { row -> "rooms_${selectedRoomTab.lowercase()}_${row.first().id}" }) { roomRow ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    roomRow.forEach { room ->
                        VoiceRoomCard(
                            room = room,
                            onClick = { onOpenRoom(room) },
                            modifier = Modifier.weight(1f),
                            isLiveHot = room.featured
                        )
                    }
                    if (roomRow.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        } else {
            item(key = "selected_rooms_empty") {
                Surface(
                    modifier = Modifier.fillMaxWidth().height(240.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
                ) {
                    Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = VibeCyan.copy(alpha = 0.65f), modifier = Modifier.size(44.dp))
                            Text(
                                when (selectedRoomTab) {
                                    "Following" -> "No rooms from people you follow are live"
                                    "Admin" -> "No rooms where you are an admin"
                                    else -> "No recently visited rooms"
                                },
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }

        if (!hasCreatedRoom && showRoomCreateForm) {
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it.take(60); validationError = null },
                        label = { Text("Room Title") },
                        placeholder = { Text("Late Night Lo-Fi & Chill") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_room_title_input")
                    )

                    OutlinedTextField(
                        value = announcement,
                        onValueChange = { announcement = it.take(200) },
                        label = { Text("Room Announcement") },
                        maxLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_room_announcement_input")
                    )

                    Text(
                        text = "Category",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(RoomCategory.creatableCategories) { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = VibeViolet,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    Text(
                        text = "Stage Cover Art",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    val availableCovers = if (d1RoomCovers.isNotEmpty()) d1RoomCovers else RoomCoverPreset.entries.map { D1RoomCover(it.key, it.label) }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(availableCovers, key = { it.key }) { cover ->
                            val preset = RoomCoverPreset.fromKey(cover.key)
                            val selected = coverPreset == preset
                            Box(
                                modifier = Modifier
                                    .width(136.dp)
                                    .height(84.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) VibeCyan else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable { coverPreset = preset }
                            ) {
                                Image(
                                    painter = painterResource(id = coverDrawableRes(preset.key)),
                                    contentDescription = preset.label,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .background(Color.Black.copy(alpha = 0.62f))
                                        .padding(horizontal = 6.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = cover.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) VibeCyan else Color.White,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = VibePink, modifier = Modifier.size(18.dp))
                            Column {
                                Text("Lock Speaker Seats", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text("Require host approval to speak", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(checked = locked, onCheckedChange = { locked = it })
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Password, contentDescription = null, tint = VibeCyan, modifier = Modifier.size(18.dp))
                            Column {
                                Text("Room Passcode", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text("Optional PIN required to enter", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(checked = usePassword, onCheckedChange = { usePassword = it })
                    }

                    if (usePassword) {
                        OutlinedTextField(
                            value = roomPassword,
                            onValueChange = { roomPassword = it.take(16) },
                            label = { Text("Enter Room Passcode") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    validationError?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium)
                    }

                    Button(
                        onClick = {
                            if (hasCreatedRoom || isCreatingRoom) return@Button
                            if (title.trim().length < 2) {
                                validationError = "Please enter a room title (at least 2 characters)."
                            } else if (usePassword && roomPassword.trim().length < 3) {
                                validationError = "Passcode must be at least 3 characters."
                            } else {
                                onCreateRoom(
                                    title.trim(),
                                    announcement.trim(),
                                    category.label,
                                    coverPreset.key,
                                    locked,
                                    if (usePassword) roomPassword.trim() else ""
                                )
                            }
                        },
                        enabled = !hasCreatedRoom && !isCreatingRoom,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = VibeViolet),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("launch_voice_room_button")
                    ) {
                        if (isCreatingRoom) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Creating Stage...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Launch 9-Seat Stage as ${currentUser.username}",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        }


    }

    if (showJoinRoomDialog) {
        AlertDialog(
            onDismissRequest = { showJoinRoomDialog = false },
            title = { Text("Join Voice Room") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter the room ID to join an active room.")
                    OutlinedTextField(
                        value = roomIdToJoin,
                        onValueChange = { value ->
                            roomIdToJoin = value.filter { it.isLetterOrDigit() || it == '-' }.take(40)
                            joinRoomError = null
                        },
                        label = { Text("Room ID") },
                        singleLine = true,
                        isError = joinRoomError != null,
                        modifier = Modifier.fillMaxWidth().testTag("join_room_id_input")
                    )
                    joinRoomError?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = liveRooms.firstOrNull { it.id.equals(roomIdToJoin.trim(), ignoreCase = true) }
                        when {
                            roomIdToJoin.isBlank() -> joinRoomError = "Enter a room ID."
                            target == null -> joinRoomError = "Room not found or it is no longer live."
                            else -> { showJoinRoomDialog = false; onOpenRoom(target) }
                        }
                    },
                    modifier = Modifier.testTag("confirm_join_room")
                ) { Text("Join") }
            },
            dismissButton = {
                TextButton(onClick = { showJoinRoomDialog = false }) { Text("Cancel") }
            }
        )
    }
}
