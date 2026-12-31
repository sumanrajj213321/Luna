package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.FollowEdge
import com.example.data.model.UserProfile
import com.example.data.model.VibeShopCatalog
import com.example.data.model.VoiceRoom
import com.example.ui.components.LevelBadge
import com.example.ui.components.VibeAvatar
import com.example.ui.components.VipMiniBadge
import com.example.ui.components.VipShiningNameText
import com.example.ui.components.VoiceRoomCard
import com.example.ui.state.UiState
import com.example.ui.theme.VibeCyan
import com.example.ui.theme.VibePink
import com.example.ui.theme.VibeViolet

@Composable
fun ExploreScreen(
    currentUser: UserProfile,
    roomsState: UiState<List<VoiceRoom>>,
    activeUsers: List<UserProfile>,
    followingList: List<FollowEdge>,
    blockedUserIds: List<String>,
    onOpenRoom: (VoiceRoom) -> Unit,
    onOpenUserProfile: (UserProfile) -> Unit,
    onToggleFollow: (UserProfile, Boolean) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedExploreTab by remember { mutableStateOf("Recommended") }
    var showSearch by remember { mutableStateOf(false) }

    val searchText = query.trim()
    val followingIds = remember(followingList) { followingList.map { it.peerId }.toSet() }
    val exploreCanvasColor = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) {
        Color(0xFF08080A)
    } else {
        MaterialTheme.colorScheme.background
    }

    val filteredUsers = remember(activeUsers, searchText, currentUser.userId, blockedUserIds) {
        activeUsers
            .filter { user ->
                val matchesId = user.userId.equals(searchText, ignoreCase = true) ||
                    user.userId.contains(searchText, ignoreCase = true) ||
                    user.vibeId.contains(searchText, ignoreCase = true)
                val isCurrentUserDirectMatch = user.userId == currentUser.userId && matchesId
                (user.userId != currentUser.userId || isCurrentUserDirectMatch) &&
                    user.userId !in blockedUserIds &&
                    (searchText.isBlank() ||
                        matchesId ||
                        user.username.contains(searchText, ignoreCase = true) ||
                        user.bio.contains(searchText, ignoreCase = true))
            }
            .sortedByDescending { user ->
                if (searchText.isNotBlank() &&
                    (user.userId.equals(searchText, ignoreCase = true) ||
                        user.vibeId.equals(searchText, ignoreCase = true))
                ) 1 else 0
            }
    }

    val rooms = remember(roomsState, searchText, blockedUserIds) {
        val list = (roomsState as? UiState.Success)?.data ?: emptyList()
        list.filter { room ->
            val matchesRoomId = room.id.equals(searchText, ignoreCase = true) || room.id.contains(searchText, ignoreCase = true)
            val matchesRoomText = room.title.contains(searchText, ignoreCase = true) || room.hostName.contains(searchText, ignoreCase = true)
            room.hostId !in blockedUserIds && (searchText.isBlank() || matchesRoomId || matchesRoomText)
        }.sortedByDescending { room -> if (searchText.isNotBlank() && room.id.equals(searchText, ignoreCase = true)) 1 else 0 }
    }
    val gameRooms = remember(rooms) { rooms.filter { it.category.equals("Gaming", true) || it.category.equals("Game", true) } }

    val newRooms = remember(rooms) {
        rooms.sortedByDescending { it.createdAt?.seconds ?: 0L }
    }
    val popularRooms = remember(rooms) {
        rooms.sortedByDescending { it.listenerCount + it.activeSpeakersCount }
    }

    if (selectedExploreTab == "Family") {
        FamilyScreen(currentUser = currentUser, onBack = { selectedExploreTab = "Recommended" })
        return
    }
    val exploreTabs = listOf("Recommended", "Game", "Family", "Following")
    LazyColumn(
        modifier = Modifier.fillMaxSize()
            .background(exploreCanvasColor)
            .pointerInput(selectedExploreTab) {
                var horizontalDistance = 0f
                detectHorizontalDragGestures(
                    onHorizontalDrag = { change, dragAmount ->
                        horizontalDistance += dragAmount
                        change.consume()
                    },
                    onDragEnd = {
                        val currentIndex = exploreTabs.indexOf(selectedExploreTab).coerceAtLeast(0)
                        if (horizontalDistance <= -60f && currentIndex < exploreTabs.lastIndex) {
                            selectedExploreTab = exploreTabs[currentIndex + 1]
                        } else if (horizontalDistance >= 60f && currentIndex > 0) {
                            selectedExploreTab = exploreTabs[currentIndex - 1]
                        }
                        horizontalDistance = 0f
                    },
                    onDragCancel = { horizontalDistance = 0f }
                )
            },
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    exploreTabs.forEach { tab ->
                        Column(
                            modifier = Modifier.clickable { selectedExploreTab = tab }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = tab,
                                maxLines = 1,
                                softWrap = false,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (selectedExploreTab == tab) FontWeight.Bold else FontWeight.Medium,
                                color = if (selectedExploreTab == tab) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            androidx.compose.foundation.layout.Box(
                                Modifier.width(if (selectedExploreTab == tab) 28.dp else 0.dp).height(3.dp)
                                    .background(if (selectedExploreTab == tab) VibePink else Color.Transparent, RoundedCornerShape(50))
                            )
                        }
                    }
                    IconButton(onClick = { showSearch = !showSearch; if (!showSearch) query = "" }) {
                        Icon(Icons.Filled.Search, contentDescription = "Search")
                    }
                }
                if (showSearch) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Search users, Vibe ID (VP-...), or rooms...") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            if (query.isNotBlank()) IconButton(onClick = { query = "" }, modifier = Modifier.testTag("explore_clear_search_button")) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().testTag("explore_search_input")
                    )
                }
            }
        }

        if (selectedExploreTab == "Recommended") {
        // Trending Users
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = VibePink, modifier = Modifier.size(20.dp))
                Text(
                    text = "Trending Creators & Users",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (filteredUsers.isEmpty()) {
            item {
                Text(
                    text = "No matching users found yet. Invite friends to join VibePlay!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(if (searchText.isBlank()) filteredUsers.take(12) else filteredUsers, key = { it.userId }) { user ->
                val isFollowing = user.userId in followingIds
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenUserProfile(user) }
                        .testTag("explore_user_${user.userId}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        VibeAvatar(
                            avatarUrl = user.avatarUrl,
                            username = user.username,
                            size = 52.dp,
                            vipLevel = if (user.isVipActive) user.vipLevel else 0L,
                            online = user.online && user.showOnlineStatus,
                            frameColorArgb = VibeShopCatalog.frames.firstOrNull { it.id == user.activeFrameId && user.isFrameActive(it.id) }?.colorArgb,
                            userId = user.userId
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                VipShiningNameText(
                                    text = user.username,
                                    vipLevel = if (user.isVipActive) user.vipLevel else 0L,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                LevelBadge(user.level)
                                if (user.isVipActive) VipMiniBadge(user.vipLevel)
                            }
                            val ageTag = if (user.showAge && user.formattedAge != null) " · ${user.formattedAge}" else ""
                            Text(
                                text = "${user.vibeId}$ageTag · ${user.followersCount} followers",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = { onToggleFollow(user, isFollowing) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isFollowing) MaterialTheme.colorScheme.surface else VibeViolet,
                                contentColor = if (isFollowing) MaterialTheme.colorScheme.onSurface else Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp),
                            modifier = Modifier
                                .height(40.dp)
                                .testTag("explore_follow_${user.userId}")
                        ) {
                            Text(if (isFollowing) "Following" else "Follow", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        } else if (selectedExploreTab == "Game") {
            item { Text("Game Rooms", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
            if (gameRooms.isEmpty()) item { Text("No live game rooms yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            else items(gameRooms.chunked(2), key = { row -> "game_" + row.first().id }) { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { room -> VoiceRoomCard(room = room, onClick = { onOpenRoom(room) }, modifier = Modifier.weight(1f)) }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        } else if (selectedExploreTab == "Following") {
            item { Text("Following", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
            val followedUsers = filteredUsers.filter { it.userId in followingIds }
            if (followedUsers.isEmpty()) {
                item { Text("You are not following anyone yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            } else {
                items(followedUsers, key = { "following_" + it.userId }) { user ->
                    val isFollowing = true
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth().clickable { onOpenUserProfile(user) }
                    ) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            VibeAvatar(avatarUrl = user.avatarUrl, username = user.username, size = 52.dp, vipLevel = if (user.isVipActive) user.vipLevel else 0L, online = user.online && user.showOnlineStatus, frameColorArgb = VibeShopCatalog.frames.firstOrNull { it.id == user.activeFrameId && user.isFrameActive(it.id) }?.colorArgb, userId = user.userId)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    VipShiningNameText(text = user.username, vipLevel = if (user.isVipActive) user.vipLevel else 0L, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    LevelBadge(user.level)
                                    if (user.isVipActive) VipMiniBadge(user.vipLevel)
                                }
                                Text("${user.vibeId} · ${user.followersCount} followers", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Button(onClick = { onToggleFollow(user, isFollowing) }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surface, contentColor = MaterialTheme.colorScheme.onSurface), contentPadding = PaddingValues(horizontal = 14.dp), modifier = Modifier.height(40.dp)) { Text("Following", style = MaterialTheme.typography.labelMedium) }
                        }
                    }
                }
            }
        }

        // New Rooms
        if (selectedExploreTab == "Recommended" && newRooms.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.NewReleases, contentDescription = null, tint = VibeCyan, modifier = Modifier.size(20.dp))
                    Text(
                        text = "New Rooms",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(newRooms, key = { "new_${it.id}" }) { room ->
                        VoiceRoomCard(
                            room = room,
                            onClick = { onOpenRoom(room) },
                            modifier = Modifier.width(252.dp)
                        )
                    }
                }
            }
        }

        // Popular Rooms
        if (selectedExploreTab == "Recommended" && popularRooms.isNotEmpty()) {
            item {
                Text(
                    text = "Popular & Recommended",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            items(popularRooms.chunked(2), key = { row -> "exp_pop_${row.first().id}" }) { roomRow ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    roomRow.forEach { room ->
                        VoiceRoomCard(
                            room = room,
                            onClick = { onOpenRoom(room) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (roomRow.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
