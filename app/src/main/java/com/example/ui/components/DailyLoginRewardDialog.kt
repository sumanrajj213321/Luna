package com.example.ui.components

import android.graphics.Bitmap
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import kotlin.math.PI
import kotlin.math.sin
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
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
import androidx.compose.foundation.layout.height
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import com.example.util.safeUserErrorMessage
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
    onClaimed: (Int) -> Unit,
    onClose: () -> Unit,
    activeRewardDay: Int
) {
    val context = LocalContext.current
    var claiming by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }
    val fixedRewards = listOf(40, 80, 100, 150, 200, 250)

    Dialog(onDismissRequest = onClose) {
        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp),
            shape = RoundedCornerShape(26.dp),
            color = Color(0xFFFFFBFF),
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
                            tint = Color(0xFF6A238F),
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFFEEDBFF)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        RewardCatCutout(modifier = Modifier.size(76.dp))
                        Column(
                            modifier = Modifier.weight(1f).padding(start = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                "Daily Login Rewards",
                                color = Color(0xFF5B168A),
                                fontSize = 21.sp,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                "A little surprise every day ✨",
                                color = Color(0xFF75429A),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        AnimatedRewardGiftIcon(modifier = Modifier.size(42.dp))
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
                        subtitle = "",
                        modifier = Modifier.weight(1.35f),
                        mystery = true,
                        highlighted = activeRewardDay == 7
                    )
                }

                Text(
                    "Chance to get 180K coins on 7th day",
                    color = Color(0xFF6E22A5),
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
                                result.onSuccess { (_, coins) -> playRewardClaimSound(context); onClaimed(coins.toInt()) }
                                    .onFailure { errorText = safeUserErrorMessage(it.localizedMessage, "Unable to claim. Please try again.") }
                            }
                        }
                    },
                    enabled = !claiming,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF9B18E8),
                        contentColor = Color.White,
                        disabledContainerColor = Color(0xFFC77AEF)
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
        color = if (highlighted) Color(0xFFE5C6FF) else Color(0xFFFAF3FF),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (highlighted) Color(0xFFB34BEB) else Color(0xFFD9B5F2)
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 3.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                "Day $day",
                color = Color(0xFF64218C),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            if (mystery) {
                AnimatedRewardCat(modifier = Modifier.size(76.dp), jump = highlighted)
            } else if (animateCoin) {
                AnimatedRewardCoinIcon(modifier = Modifier.size(34.dp))
            } else {
                VibeCoinIcon(modifier = Modifier.size(27.dp))
            }
            Text(
                reward,
                color = Color(0xFF7918B5),
                fontSize = if (mystery) 11.sp else 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
            if (subtitle.isNotBlank()) {
                Text(
                    subtitle,
                    color = Color(0xFF86649B),
                    fontSize = 10.sp,
                    maxLines = 1,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}


@Composable
private fun AnimatedRewardGiftIcon(
    modifier: Modifier = Modifier,
    jump: Boolean = false
) {
    val transition = rememberInfiniteTransition(label = "daily_reward_gift")
    val lift by transition.animateFloat(
        initialValue = if (jump) 0f else -3f,
        targetValue = if (jump) 0f else 3f,
        animationSpec = if (jump) {
            infiniteRepeatable(
                animation = keyframes {
                    durationMillis = 1150
                    0f at 0
                    -16f at 170 using FastOutSlowInEasing
                    0f at 360 using FastOutSlowInEasing
                    0f at 1150
                }
            )
        } else {
            infiniteRepeatable(
                animation = tween(durationMillis = 520, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            )
        },
        label = "daily_reward_gift_bounce"
    )
    val glow by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850),
            repeatMode = RepeatMode.Reverse
        ),
        label = "daily_reward_gift_glow"
    )
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val radius = 2.dp.toPx()
            val sparkle = Color(0xFFFFD45C).copy(alpha = glow)
            drawCircle(sparkle, radius, Offset(size.width * 0.16f, size.height * 0.23f))
            drawCircle(sparkle, radius, Offset(size.width * 0.84f, size.height * 0.72f))
        }
        Canvas(modifier = Modifier.size(34.dp).offset(y = lift.dp)) {
            val w = size.width
            val h = size.height
            val box = Color(0xFF8E24D8)
            val light = Color(0xFFFFD76A)
            drawRoundRect(box, Offset(w * .16f, h * .37f), androidx.compose.ui.geometry.Size(w * .68f, h * .53f), androidx.compose.ui.geometry.CornerRadius(w * .08f))
            drawRoundRect(light, Offset(w * .45f, h * .37f), androidx.compose.ui.geometry.Size(w * .11f, h * .53f), androidx.compose.ui.geometry.CornerRadius(w * .02f))
            drawRoundRect(Color(0xFFB84CFA), Offset(w * .10f, h * .27f), androidx.compose.ui.geometry.Size(w * .80f, h * .16f), androidx.compose.ui.geometry.CornerRadius(w * .05f))
            drawCircle(light, w * .17f, Offset(w * .38f, h * .20f), style = androidx.compose.ui.graphics.drawscope.Stroke(w * .10f))
            drawCircle(light, w * .17f, Offset(w * .62f, h * .20f), style = androidx.compose.ui.graphics.drawscope.Stroke(w * .10f))
            drawCircle(light, w * .06f, Offset(w * .50f, h * .20f))
        }
    }
}

/**
 * Removes only the bright, neutral background connected to the image edges.
 * White fur inside the cat silhouette remains intact.
 */

/** A bright three-note chime for the daily reward claim action. */
private fun playRewardClaimSound(context: Context) {
    val sampleRate = 44_100
    val durationSeconds = 1.18
    val pcm = ShortArray((sampleRate * durationSeconds).toInt())
    // Punchy celebratory hit followed by a bright, layered rising reward fanfare.
    val notes = listOf(
        Triple(523.25, 0.08, 0.52),
        Triple(659.25, 0.12, 0.62),
        Triple(783.99, 0.27, 0.68),
        Triple(1046.50, 0.48, 0.66),
        Triple(1318.51, 0.66, 0.48)
    )
    for (i in pcm.indices) {
        val time = i.toDouble() / sampleRate
        var mixed = 0.0
        notes.forEach { (frequency, start, length) ->
            val local = time - start
            if (local >= 0.0 && local <= length) {
                val attack = (local / 0.009).coerceIn(0.0, 1.0)
                val release = ((length - local) / 0.16).coerceIn(0.0, 1.0)
                val envelope = minOf(attack, release)
                mixed += (sin(2.0 * PI * frequency * local) +
                    sin(2.0 * PI * frequency * 2.0 * local) * 0.28 +
                    sin(2.0 * PI * frequency * 3.0 * local) * 0.10) * envelope * 0.19
            }
        }
        // Short low-frequency impact adds a satisfying claim-button punch.
        if (time in 0.0..0.24) {
            val impactEnvelope = (1.0 - time / 0.24).coerceIn(0.0, 1.0)
            mixed += sin(2.0 * PI * (105.0 - 55.0 * time / 0.24) * time) * impactEnvelope * 0.32
        }
        pcm[i] = (mixed.coerceIn(-0.98, 0.98) * Short.MAX_VALUE).toInt().toShort()
    }

    var track: AudioTrack? = null
    try {
        val format = AudioFormat.Builder()
            .setSampleRate(sampleRate)
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        track = AudioTrack.Builder()
            .setAudioAttributes(attributes)
            .setAudioFormat(format)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(pcm.size * 2)
            .build()
        track.write(pcm, 0, pcm.size)
        track.setVolume(1.0f)
        track.play()
        val playingTrack = track
        Handler(Looper.getMainLooper()).postDelayed({
            runCatching {
                if (playingTrack.playState == AudioTrack.PLAYSTATE_PLAYING) playingTrack.stop()
                playingTrack.release()
            }
        }, (durationSeconds * 1000).toLong() + 220L)
    } catch (_: Exception) {
        runCatching { track?.release() }
    }
}

@Composable
private fun AnimatedRewardCat(modifier: Modifier = Modifier, jump: Boolean) {
    val transition = rememberInfiniteTransition(label = "day_seven_reward_cat")
    val lift by transition.animateFloat(
        initialValue = 0f,
        targetValue = if (jump) -11f else 0f,
        animationSpec = if (jump) infiniteRepeatable(
            animation = keyframes {
                durationMillis = 1150
                0f at 0
                -11f at 180 using FastOutSlowInEasing
                0f at 390 using FastOutSlowInEasing
                0f at 1150
            }
        ) else infiniteRepeatable(animation = tween(1150)),
        label = "day_seven_cat_jump"
    )
    RewardCatCutout(modifier = modifier.offset(y = lift.dp))
}

@Composable
private fun RewardCatCutout(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val catBitmap = remember(context) {
        val source = BitmapFactory.decodeResource(context.resources, R.drawable.daily_reward_cat)
        val width = source.width
        val height = source.height
        val pixels = IntArray(width * height)
        source.getPixels(pixels, 0, width, 0, 0, width, height)
        val visited = BooleanArray(pixels.size)
        val queue = IntArray(pixels.size)
        var head = 0
        var tail = 0

        fun isBackground(color: Int): Boolean {
            val red = AndroidColor.red(color)
            val green = AndroidColor.green(color)
            val blue = AndroidColor.blue(color)
            val brightest = maxOf(red, green, blue)
            val darkest = minOf(red, green, blue)
            return brightest >= 190 && brightest - darkest <= 28
        }
        fun enqueue(index: Int) {
            if (index in pixels.indices && !visited[index] && isBackground(pixels[index])) {
                visited[index] = true
                queue[tail++] = index
            }
        }
        for (x in 0 until width) {
            enqueue(x)
            enqueue((height - 1) * width + x)
        }
        for (y in 0 until height) {
            enqueue(y * width)
            enqueue(y * width + width - 1)
        }
        while (head < tail) {
            val index = queue[head++]
            pixels[index] = pixels[index] and 0x00FFFFFF
            val x = index % width
            val y = index / width
            if (x > 0) enqueue(index - 1)
            if (x < width - 1) enqueue(index + 1)
            if (y > 0) enqueue(index - width)
            if (y < height - 1) enqueue(index + width)
        }
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, width, 0, 0, width, height)
        }.asImageBitmap()
    }
    Image(
        bitmap = catBitmap,
        contentDescription = "VibePlay reward cat",
        modifier = modifier,
        contentScale = ContentScale.Fit
    )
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

@Composable
fun DailyRewardClaimedDialog(
    coins: Int,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp),
            shape = RoundedCornerShape(22.dp),
            color = Color.White,
            shadowElevation = 20.dp
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFF9B18E8),
                    shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 16.dp, bottomEnd = 16.dp)
                ) {
                    Text("You got", modifier = Modifier.padding(vertical = 12.dp), color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Surface(color = Color(0xFFF0E0FF), shape = RoundedCornerShape(14.dp)) {
                        Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            VibeCoinIcon(modifier = Modifier.size(66.dp))
                            if (coins > 0) {
                                Text("x$coins", color = Color(0xFF8D8D8D), fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            } else {
                                Text("Added to Backpack", color = Color(0xFF7B2CBF), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    if (coins > 0) Text("Gold", color = Color(0xFF54206F), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    else Text("Mystery Gift", color = Color(0xFF54206F), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
                Text("Chance to get 180K coins on 7th day", color = Color(0xFF7B2CBF), fontSize = 14.sp, textAlign = TextAlign.Center, fontWeight = FontWeight.Medium)
                Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp), shape = RoundedCornerShape(50), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF9B18E8), contentColor = Color.White)) {
                    Text("OK", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}