package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.window.Dialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.Image
import com.example.R
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun DailyLoginRewardDialog(
    onClaim: ((Result<Pair<Int, Long>>) -> Unit) -> Unit,
    onClaimed: () -> Unit,
    onClose: () -> Unit,
    activeRewardDay: Int
) {
    var claiming by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }
    val fixedRewards = listOf(40, 80, 100, 150, 200, 250)

    Dialog(onDismissRequest = onClose) {
        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp),
            shape = RoundedCornerShape(26.dp),
            color = Color(0xFFFFFCF7),
            shadowElevation = 18.dp
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    IconButton(onClick = onClose, modifier = Modifier.size(30.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close daily rewards",
                            tint = Color(0xFF8D4A26),
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFFFFE7B6)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Image(painter = painterResource(R.drawable.daily_reward_cat), contentDescription = "VibePlay reward cat", modifier = Modifier.size(66.dp), contentScale = ContentScale.Fit)
                        Column(
                            modifier = Modifier.weight(1f).padding(start = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                "Daily Login Rewards",
                                color = Color(0xFF9B3C13),
                                fontSize = 21.sp,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                "A little surprise every day ✨",
                                color = Color(0xFF9A5B2A),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Text("🎁", fontSize = 34.sp)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    fixedRewards.take(4).forEachIndexed { index, coins ->
                        RewardDayTile(
                            day = index + 1,
                            reward = "$coins",
                            modifier = Modifier.weight(1f),
                            highlighted = index + 1 == activeRewardDay,
                            animateCoin = index + 1 == activeRewardDay
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    fixedRewards.drop(4).forEachIndexed { index, coins ->
                        RewardDayTile(
                            day = index + 5,
                            reward = "$coins",
                            modifier = Modifier.weight(1f),
                            highlighted = index + 5 == activeRewardDay,
                            animateCoin = index + 5 == activeRewardDay
                        )
                    }
                    RewardDayTile(
                        day = 7,
                        reward = "Mystery Gift",
                        subtitle = "400–500 coins",
                        modifier = Modifier.weight(1.35f),
                        mystery = true,
                        highlighted = activeRewardDay == 7
                    )
                }

                Text(
                    "Get up to 3,000 coins during the first month",
                    color = Color(0xFF22B95A),
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium
                )

                errorText?.let {
                    Text(
                        it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center
                    )
                }

                Button(
                    onClick = {
                        if (!claiming) {
                            claiming = true
                            errorText = null
                            onClaim { result ->
                                claiming = false
                                result.onSuccess { onClaimed() }
                                    .onFailure { errorText = it.localizedMessage ?: "Unable to claim. Please try again." }
                            }
                        }
                    },
                    enabled = !claiming,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFF8700),
                        contentColor = Color.White,
                        disabledContainerColor = Color(0xFFFFB45C)
                    )
                ) {
                    if (claiming) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Claim", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun RewardDayTile(
    day: Int,
    reward: String,
    modifier: Modifier = Modifier,
    subtitle: String = "Coins",
    highlighted: Boolean = false,
    mystery: Boolean = false,
    animateCoin: Boolean = false
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(13.dp),
        color = if (highlighted) Color(0xFFFFE2A0) else Color(0xFFFFF4D7),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (highlighted) Color(0xFFFF8B32) else Color(0xFFFFC36B)
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 3.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                "Day $day",
                color = Color(0xFF9B4B1B),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            if (mystery) {
                Text("🎁", fontSize = 26.sp)
            } else if (animateCoin) {
                AnimatedRewardCoinIcon(modifier = Modifier.size(34.dp))
            } else {
                VibeCoinIcon(modifier = Modifier.size(27.dp))
            }
            Text(
                reward,
                color = Color(0xFFE85C17),
                fontSize = if (mystery) 11.sp else 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
            if (subtitle.isNotBlank()) {
                Text(
                    subtitle,
                    color = Color(0xFF9A6B43),
                    fontSize = 10.sp,
                    maxLines = 1,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}


@Composable
private fun AnimatedRewardCoinIcon(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "personal_reward_coin")
    val lift by transition.animateFloat(
        initialValue = -3.5f,
        targetValue = 3.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1700, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "personal_reward_coin_lift"
    )
    val sparkleAlpha by transition.animateFloat(
        initialValue = 0.2f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "personal_reward_coin_sparkle"
    )
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        VibeCoinIcon(modifier = Modifier.offset(y = lift.dp).size(27.dp))
        Canvas(modifier = Modifier.matchParentSize()) {
            val radius = 1.8.dp.toPx()
            val gold = Color(0xFFFFD65A).copy(alpha = sparkleAlpha)
            val points = listOf(
                Offset(size.width * 0.13f, size.height * 0.30f),
                Offset(size.width * 0.84f, size.height * 0.20f),
                Offset(size.width * 0.82f, size.height * 0.82f),
                Offset(size.width * 0.20f, size.height * 0.78f)
            )
            points.forEach { point ->
                drawCircle(color = gold, radius = radius, center = point)
                drawLine(
                    color = gold.copy(alpha = sparkleAlpha * 0.72f),
                    start = Offset(point.x - radius * 1.7f, point.y),
                    end = Offset(point.x + radius * 1.7f, point.y),
                    strokeWidth = 1.dp.toPx()
                )
                drawLine(
                    color = gold.copy(alpha = sparkleAlpha * 0.72f),
                    start = Offset(point.x, point.y - radius * 1.7f),
                    end = Offset(point.x, point.y + radius * 1.7f),
                    strokeWidth = 1.dp.toPx()
                )
            }
        }
    }
}
