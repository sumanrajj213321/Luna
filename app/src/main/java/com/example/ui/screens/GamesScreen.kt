package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.UserProfile
import com.example.ui.components.VibeAvatar
import com.example.ui.components.VibeCoinIcon

@Composable
fun GamesScreen(
    currentUser: UserProfile,
    onOpenSpy: () -> Unit,
    onOpenGameRoom: () -> Unit,
    onOpenRanking: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenFriends: () -> Unit
) {
    val games = listOf(
        GameTile("Mimic Fun", "Talk, laugh and guess", Color(0xFFB95E4C), Color(0xFFE99579), "🎤", true),
        GameTile("Who's the Spy", "Find the spy among friends", Color(0xFF1686D8), Color(0xFF48C1F4), "🕵️", true),
        GameTile("Petrol Pump Simulator", "Run your own station", Color(0xFFE78316), Color(0xFFFFC34D), "⛽", false),
        GameTile("Paint to Hide", "Hide in plain sight", Color(0xFFE88A13), Color(0xFFFFC04B), "🎨", false),
        GameTile("Trickster's Cafe", "A clever card challenge", Color(0xFF8C493B), Color(0xFFC57B53), "🐊", false),
        GameTile("Hide And Seek", "Ready or not?", Color(0xFF08AFAE), Color(0xFF56D7CE), "🙈", false),
        GameTile("Space Werewolf", "Mystery among the stars", Color(0xFF6544B5), Color(0xFF9B7CF0), "👾", false),
        GameTile("Oh My Card", "Play your next card", Color(0xFF6EBB42), Color(0xFFA4E66C), "🃏", false)
    )
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(Color.White),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    VibeAvatar(avatarUrl = currentUser.avatarUrl, username = currentUser.username, size = 54.dp)
                    Surface(color = Color(0xFFF8F8FA), shape = RoundedCornerShape(30.dp)) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            VibeCoinIcon(Modifier.size(28.dp))
                            Text("  ${currentUser.coinBalance}", color = Color(0xFF20243A), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            Text("  +", color = Color(0xFFFF8A24), fontWeight = FontWeight.Bold, fontSize = 24.sp)
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { onOpenGameRoom() }) {
                    Icon(Icons.Filled.Event, contentDescription = "Events", tint = Color(0xFF08C9D0), modifier = Modifier.size(34.dp))
                    Text("Events", color = Color.Gray, fontSize = 13.sp)
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 26.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                QuickGameAction("🏆", "Ranking", onOpenRanking)
                QuickGameAction("📋", "Tasks", onOpenTasks)
                QuickGameAction("👥", "Friends", onOpenFriends)
            }
        }
        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Games", color = Color(0xFF20223A), fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
                Surface(color = Color(0xFFF7F8FB), shape = RoundedCornerShape(24.dp), modifier = Modifier.clickable { onOpenGameRoom() }) {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.SportsEsports, null, tint = Color(0xFF28304A), modifier = Modifier.size(19.dp))
                        Text(" Game Room", color = Color(0xFF28304A), fontSize = 14.sp)
                    }
                }
            }
            Row(Modifier.padding(start = 20.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Recently played :", color = Color(0xFF9CA2B8), fontSize = 14.sp)
                Spacer(Modifier.size(10.dp))
                Surface(color = Color(0xFFF8F8FA), shape = RoundedCornerShape(14.dp)) {
                    Text("🎲  Jackaroo", Modifier.padding(horizontal = 12.dp, vertical = 9.dp), color = Color(0xFF30344A), fontSize = 14.sp)
                }
            }
        }
        item {
            GameBanner(games[0], Modifier.fillMaxWidth().padding(horizontal = 18.dp).height(112.dp), onClick = {})
        }
        item {
            GameBanner(games[1], Modifier.fillMaxWidth().padding(horizontal = 18.dp).height(112.dp), onClick = onOpenSpy)
        }
        items(3) { index ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GameBanner(games[2 + index * 2], Modifier.weight(1f).height(112.dp), onClick = {})
                GameBanner(games[3 + index * 2], Modifier.weight(1f).height(112.dp), onClick = {})
            }
        }
        item { Spacer(Modifier.height(10.dp)) }
    }
}

@Composable
private fun QuickGameAction(emoji: String, label: String, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable(onClick = onClick).padding(4.dp)) {
        Box(
            Modifier.size(72.dp).clip(RoundedCornerShape(24.dp))
                .background(Brush.linearGradient(listOf(Color(0xFFB5EAFB), Color(0xFF56C4E8)))),
            contentAlignment = Alignment.Center
        ) { Text(emoji, fontSize = 36.sp) }
        Text(label, color = Color(0xFF30334A), fontSize = 14.sp)
    }
}

private data class GameTile(
    val title: String,
    val subtitle: String,
    val start: Color,
    val end: Color,
    val emoji: String,
    val active: Boolean
)

@Composable
private fun GameBanner(tile: GameTile, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        modifier = modifier.clip(RoundedCornerShape(22.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = tile.start
    ) {
        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(tile.start, tile.end)))) {
            Text(
                tile.title,
                Modifier.align(Alignment.CenterStart).padding(start = 18.dp, end = 78.dp),
                color = Color.White,
                fontSize = if (tile.title.length > 17) 16.sp else 19.sp,
                lineHeight = 21.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(tile.emoji, Modifier.align(Alignment.CenterEnd).padding(end = 12.dp), fontSize = 56.sp)
            if (tile.active) {
                Surface(Modifier.align(Alignment.TopStart), color = Color(0xFFFF7951), shape = RoundedCornerShape(bottomEnd = 14.dp, topStart = 22.dp)) {
                    Text("New", Modifier.padding(horizontal = 11.dp, vertical = 4.dp), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
