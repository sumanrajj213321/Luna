package com.example.ui.screens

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.data.model.UserProfile
import com.example.ui.components.VibeAvatar
import com.example.ui.components.VibeCoinIcon
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val RankingGold = Color(0xFFFFD66B)
private val RankingSilver = Color(0xFFDCEBFF)
private val RankingBronze = Color(0xFFFFB47D)
private val RankingPurple = Color(0xFF9B55FF)

@Composable
fun GiftRankingScreen(
    users: List<UserProfile>,
    onBack: () -> Unit,
    onOpenUserProfile: (UserProfile) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedPeriod by remember { mutableIntStateOf(2) }
    val todayKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val weekKey = remember {
        val calendar = Calendar.getInstance().apply {
            firstDayOfWeek = Calendar.MONDAY
            set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        }
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(calendar.time)
    }

    fun score(user: UserProfile): Long = when (selectedPeriod) {
        0 -> if (user.dailyGiftCoinsDate == todayKey) {
            if (selectedTab == 0) user.dailyGiftCoinsSent else user.dailyGiftCoinsReceived
        } else 0L
        1 -> if (user.weeklyGiftCoinsWeek == weekKey) {
            if (selectedTab == 0) user.weeklyGiftCoinsSent else user.weeklyGiftCoinsReceived
        } else 0L
        else -> if (selectedTab == 0) user.totalGiftCoinsSent else user.totalGiftCoinsReceived
    }

    val rankedUsers = remember(users, selectedTab, selectedPeriod, todayKey, weekKey) {
        users.filter { score(it) > 0L }.sortedByDescending { score(it) }
    }
    val topThree = rankedUsers.take(3)
    val remaining = rankedUsers.drop(3)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF100416),
                        Color(0xFF260A35),
                        Color(0xFF12091D),
                        Color(0xFF08090D)
                    )
                )
            )
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "ranking_header") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 12.dp, top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Spacer(Modifier.weight(1f))
                    Text("Coins Ranking", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = {}) {
                        Icon(Icons.Filled.HelpOutline, contentDescription = "Ranking information", tint = RankingGold)
                    }
                }
            }

            item(key = "ranking_periods") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TabRow(
                        selectedTabIndex = selectedPeriod,
                        containerColor = Color(0x553D2949),
                        contentColor = RankingGold
                    ) {
                        listOf("Daily", "Weekly", "Total").forEachIndexed { index, label ->
                            Tab(
                                selected = selectedPeriod == index,
                                onClick = { selectedPeriod = index },
                                text = {
                                    Text(
                                        label,
                                        color = if (selectedPeriod == index) RankingGold else Color.White.copy(alpha = 0.72f),
                                        fontWeight = if (selectedPeriod == index) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        listOf("Top Gifters", "Top Receivers").forEachIndexed { index, label ->
                            Surface(
                                modifier = Modifier.weight(1f).padding(horizontal = 5.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable { selectedTab = index },
                                shape = RoundedCornerShape(20.dp),
                                color = if (selectedTab == index) Color(0xFF5B2D75) else Color(0x332D2038),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (selectedTab == index) RankingGold.copy(alpha = 0.8f) else Color.White.copy(alpha = 0.14f)
                                )
                            ) {
                                Text(
                                    label,
                                    modifier = Modifier.padding(vertical = 9.dp),
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            if (topThree.isNotEmpty()) {
                item(key = "ranking_podium") {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(248.dp),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(0.94f).height(76.dp),
                                shape = RoundedCornerShape(topStart = 110.dp, topEnd = 110.dp, bottomStart = 28.dp, bottomEnd = 28.dp),
                                color = Color(0xFF21132D),
                                border = androidx.compose.foundation.BorderStroke(2.dp, RankingGold.copy(alpha = 0.7f)),
                                shadowElevation = 16.dp
                            ) {
                                Box(
                                    modifier = Modifier.background(
                                        Brush.verticalGradient(listOf(Color(0xFF725080), Color(0xFF17101E)))
                                    )
                                )
                            }
                            Column(
                                modifier = Modifier.align(Alignment.TopCenter).clickable { onOpenUserProfile(topThree[0]) },
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                RankingAvatar(user = topThree[0], rank = 1, size = 126.dp)
                                Text(
                                    topThree[0].username,
                                    color = Color.White,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text("TOP 1", color = RankingGold, fontSize = 13.sp, fontWeight = FontWeight.Black)
                                RankingCoins(score(topThree[0]), large = true)
                            }
                        }

                        if (topThree.size > 1) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                topThree.drop(1).forEachIndexed { index, user ->
                                    val rank = index + 2
                                    Column(
                                        modifier = Modifier.weight(1f)
                                            .clip(RoundedCornerShape(22.dp))
                                            .background(
                                                Brush.verticalGradient(
                                                    if (rank == 2) listOf(Color(0xFF344B70), Color(0xFF15243D))
                                                    else listOf(Color(0xFF60412D), Color(0xFF241813))
                                                )
                                            )
                                            .border(
                                                1.5.dp,
                                                if (rank == 2) RankingSilver.copy(alpha = 0.8f) else RankingBronze.copy(alpha = 0.8f),
                                                RoundedCornerShape(22.dp)
                                            )
                                            .clickable { onOpenUserProfile(user) }
                                            .padding(horizontal = 8.dp, vertical = 12.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        RankingAvatar(user = user, rank = rank, size = 94.dp)
                                        Text(
                                            user.username,
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 15.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text("TOP $rank", color = if (rank == 2) RankingSilver else RankingBronze, fontWeight = FontWeight.Black, fontSize = 12.sp)
                                        RankingCoins(score(user))
                                    }
                                }
                                if (topThree.size == 2) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            if (rankedUsers.isEmpty()) {
                item(key = "ranking_empty") {
                    Box(Modifier.fillMaxWidth().height(220.dp), contentAlignment = Alignment.Center) {
                        Text("No coins ranking data yet", color = Color.White.copy(alpha = 0.75f))
                    }
                }
            }

            if (remaining.isNotEmpty()) {
                itemsIndexed(remaining, key = { index, user -> "rank_${index + 4}_${user.userId}" }) { index, user ->
                    val rank = index + 4
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                            .clickable { onOpenUserProfile(user) },
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xCC100E15),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF8D713C).copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(rank.toString(), color = RankingGold, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            VibeAvatar(
                                avatarUrl = user.avatarUrl,
                                username = user.username,
                                size = 58.dp,
                                vipLevel = if (user.isVipActive) user.vipLevel else 0L
                            )
                            Column(Modifier.weight(1f)) {
                                Text(user.username, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(if (selectedTab == 0) "Top Gifter" else "Top Receiver", color = Color(0xFFB7A9C5), fontSize = 11.sp)
                            }
                            RankingCoins(score(user))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RankingAvatar(user: UserProfile, rank: Int, size: androidx.compose.ui.unit.Dp) {
    val frameColor = when (rank) {
        1 -> RankingGold
        2 -> RankingSilver
        else -> RankingBronze
    }
    val glowColor = when (rank) {
        1 -> Color(0xFFB75CFF)
        2 -> Color(0xFF42A9FF)
        else -> Color(0xFFFF8B55)
    }
    Box(
        modifier = Modifier.size(size + 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier.size(size + 12.dp)
                .clip(CircleShape)
                .background(glowColor.copy(alpha = 0.18f))
                .border(4.dp, frameColor, CircleShape)
                .padding(5.dp)
                .border(2.dp, glowColor, CircleShape)
                .padding(3.dp)
        ) {
            VibeAvatar(
                avatarUrl = user.avatarUrl,
                username = user.username,
                size = size,
                vipLevel = if (user.isVipActive) user.vipLevel else 0L
            )
        }
        Text(
            text = when (rank) { 1 -> "♛"; 2 -> "✦"; else -> "❖" },
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 0.dp),
            color = frameColor,
            fontSize = if (rank == 1) 29.sp else 24.sp,
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
private fun RankingCoins(value: Long, large: Boolean = false) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        VibeCoinIcon(modifier = Modifier.size(if (large) 22.dp else 18.dp))
        Text(
            "%,d".format(value),
            color = RankingGold,
            fontSize = if (large) 18.sp else 14.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
    }
}
