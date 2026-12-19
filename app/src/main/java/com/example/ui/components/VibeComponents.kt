package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Female
import androidx.compose.material.icons.filled.Male
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import android.graphics.drawable.AnimatedImageDrawable
import android.view.TextureView
import android.widget.FrameLayout
import android.view.ViewGroup
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.common.Player
import androidx.media3.common.MediaItem
import androidx.media3.common.C
import androidx.media3.common.AudioAttributes
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.Path
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import android.net.Uri
import android.os.Build
import android.widget.VideoView
import android.view.View
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.request.CachePolicy
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import android.content.Context
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import android.util.Base64
import com.example.BuildConfig
import com.example.R
import com.example.data.model.GiftBurstEvent
import com.example.data.model.GiftCatalogItem
import com.example.data.model.UserProfile
import com.example.data.model.VibeCatalogDefaults
import com.example.data.model.VoiceRoom
import com.example.ui.theme.VibeCyan
import com.example.ui.theme.VibeEmerald
import com.example.ui.theme.VibeGold
import com.example.ui.theme.VibeMaleBlue
import com.example.ui.theme.VibePink
import com.example.ui.theme.VibeViolet
import com.example.ui.theme.VibeVioletBright
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.tasks.await

/**
 * Shared VibePlay coin artwork. The single and pile variants use the same
 * glossy gold face, raised rim and curved C emblem.
 */
@Composable
fun ChatBubbleCornerSparkle(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "bubble_corner_sparkle")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bubble_sparkle_phase"
    )
    Canvas(modifier = modifier) {
        val pulse = 0.45f + 0.55f * kotlin.math.abs(kotlin.math.sin(phase * Math.PI * 2.0)).toFloat()
        val unit = size.minDimension
        val left = Offset(unit * 0.12f, unit * 0.18f)
        val right = Offset(size.width - unit * 0.13f, size.height - unit * 0.17f)
        fun sparkle(center: Offset, radius: Float, color: Color, alpha: Float) {
            val path = Path().apply {
                moveTo(center.x, center.y - radius)
                quadraticTo(center.x + radius * 0.18f, center.y - radius * 0.18f, center.x + radius, center.y)
                quadraticTo(center.x + radius * 0.18f, center.y + radius * 0.18f, center.x, center.y + radius)
                quadraticTo(center.x - radius * 0.18f, center.y + radius * 0.18f, center.x - radius, center.y)
                quadraticTo(center.x - radius * 0.18f, center.y - radius * 0.18f, center.x, center.y - radius)
                close()
            }
            drawPath(path, color.copy(alpha = alpha))
        }
        val gold = Color(0xFFFFD98A)
        val pink = Color(0xFFFFB7D5)
        sparkle(Offset(left.x + unit * 0.12f, left.y + unit * 0.04f), unit * 0.035f, gold, pulse)
        sparkle(Offset(right.x - unit * 0.10f, right.y - unit * 0.03f), unit * 0.028f, gold, 1f - pulse * 0.35f)
        // Tiny four-petal flower ornaments, drawn as shapes rather than emoji.
        val flower = Offset(left.x + unit * 0.02f, left.y + unit * 0.11f)
        val petal = unit * 0.018f
        for (angle in listOf(0f, 90f, 180f, 270f)) {
            val rad = Math.toRadians(angle.toDouble())
            drawCircle(pink.copy(alpha = 0.72f * pulse), petal, Offset(flower.x + kotlin.math.cos(rad).toFloat() * petal, flower.y + kotlin.math.sin(rad).toFloat() * petal))
        }
        drawCircle(Color(0xFFFFE8A8).copy(alpha = pulse), petal * 0.48f, flower)
    }
}

@Composable
fun VibeCoinIcon(modifier: Modifier = Modifier, pile: Boolean = false) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val goldFace = Brush.linearGradient(
            listOf(Color(0xFFFFF18A), Color(0xFFFFC52E), Color(0xFFFF9418), Color(0xFFFFD84A)),
            start = Offset(0f, 0f), end = Offset(w, h)
        )
        val rim = Brush.linearGradient(
            listOf(Color(0xFFFFF4A8), Color(0xFFE58A08), Color(0xFFFFD34A), Color(0xFFB95A05)),
            start = Offset(0f, 0f), end = Offset(w, h)
        )
        fun coin(cx: Float, cy: Float, rx: Float, ry: Float) {
            drawOval(rim, Offset(cx-rx, cy-ry), androidx.compose.ui.geometry.Size(rx*2f, ry*2f))
            drawOval(Color(0xFF9E4B05).copy(alpha=0.32f), Offset(cx-rx*0.84f,cy-ry*0.78f), androidx.compose.ui.geometry.Size(rx*1.68f,ry*1.58f))
            drawOval(goldFace, Offset(cx-rx*0.84f,cy-ry*0.88f), androidx.compose.ui.geometry.Size(rx*1.68f,ry*1.68f))
            drawOval(Color.White.copy(alpha=0.48f), Offset(cx-rx*0.62f,cy-ry*0.77f), androidx.compose.ui.geometry.Size(rx*0.78f,ry*0.28f))
            drawArc(
                color = Color(0xFFB96808), startAngle = 48f, sweepAngle = 264f,
                useCenter = false, topLeft = Offset(cx-rx*0.34f,cy-ry*0.40f),
                size = androidx.compose.ui.geometry.Size(rx*0.68f,ry*0.80f),
                style = Stroke(width = minOf(rx,ry)*0.22f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            )
            drawArc(
                color = Color(0xFFFFF7BD), startAngle = 48f, sweepAngle = 264f,
                useCenter = false, topLeft = Offset(cx-rx*0.34f,cy-ry*0.40f),
                size = androidx.compose.ui.geometry.Size(rx*0.68f,ry*0.80f),
                style = Stroke(width = minOf(rx,ry)*0.10f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            )
        }
        if (pile) {
            coin(w*0.34f,h*0.39f,w*0.27f,h*0.22f)
            coin(w*0.67f,h*0.39f,w*0.27f,h*0.22f)
            coin(w*0.50f,h*0.66f,w*0.43f,h*0.30f)
        } else {
            coin(w*0.5f,h*0.5f,w*0.46f,h*0.46f)
        }
    }
}

@DrawableRes
fun coverDrawableRes(coverKey: String): Int = when (coverKey) {
    "reference_music" -> R.drawable.img_reference_music_room
    "reference_lofi" -> R.drawable.img_reference_lofi_room
    "reference_city" -> R.drawable.img_reference_city_room
    "reference_gaming" -> R.drawable.img_reference_gaming_room
    "chill_lounge" -> R.drawable.img_cover_chill_lounge
    "music_arena" -> R.drawable.img_cover_music_arena
    "vip_crown" -> R.drawable.img_cover_vip_crown
    else -> R.drawable.img_hero_party_stage
}

private object VibeAvatarMemoryCache {
    private const val MAX_ENTRIES = 40
    private val entries = object : LinkedHashMap<String, ByteArray>(MAX_ENTRIES, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ByteArray>?): Boolean =
            size > MAX_ENTRIES
    }

    @Synchronized
    fun get(key: String): ByteArray? = entries[key]

    @Synchronized
    fun put(key: String, value: ByteArray) {
        entries[key] = value
    }

    private fun diskFile(context: Context, key: String): java.io.File {
        val safeKey = Base64.encodeToString(key.toByteArray(Charsets.UTF_8), Base64.URL_SAFE or Base64.NO_WRAP)
        return java.io.File(java.io.File(context.filesDir, "avatar_cache"), "$safeKey.img")
    }

    suspend fun getOrReadDisk(context: Context, key: String): ByteArray? {
        get(key)?.let { return it }
        return withContext(Dispatchers.IO) {
            runCatching {
                diskFile(context, key).takeIf { it.isFile && it.length() > 0L }?.readBytes()
            }.getOrNull()?.also { put(key, it) }
        }
    }

    suspend fun putPersistent(context: Context, key: String, value: ByteArray) {
        put(key, value)
        withContext(Dispatchers.IO) {
            runCatching {
                val file = diskFile(context, key)
                file.parentFile?.mkdirs()
                val temp = java.io.File(file.parentFile, file.name + ".tmp")
                temp.writeBytes(value)
                if (temp.length() == value.size.toLong()) {
                    if (file.exists()) file.delete()
                    temp.renameTo(file)
                } else temp.delete()
            }
        }
    }
}

@Composable
fun VibeAvatar(
    avatarUrl: String,
    username: String,
    size: Dp = 48.dp,
    vipLevel: Long = 0L,
    online: Boolean = false,
    speaking: Boolean = false,
    modifier: Modifier = Modifier,
    frameColorArgb: Long? = null,
    newcomerFrame: Boolean = false,
    userId: String? = null,
    frameArtworkId: String? = null
) {
    val firestoreAvatar = avatarUrl.startsWith("firestore-avatar://")
    val firestoreAvatarUid = if (firestoreAvatar) avatarUrl.removePrefix("firestore-avatar://").substringBefore("?") else ""
    var firestoreAvatarBytes by remember(avatarUrl) { mutableStateOf<ByteArray?>(null) }
    var avatarImageLoaded by remember(avatarUrl) { mutableStateOf(false) }
    var avatarLoadFailed by remember(avatarUrl) { mutableStateOf(false) }
    var avatarRetryCount by remember(avatarUrl) { mutableStateOf(0) }
    val avatarContext = LocalContext.current
    val uploadedFrameRes = when (frameArtworkId) {
            "uploaded_frame_01", "yuna_frame_01" -> R.drawable.yuna_frame_01
            "uploaded_frame_02", "yuna_frame_02" -> R.drawable.yuna_frame_02
            "uploaded_frame_03", "yuna_frame_03" -> R.drawable.yuna_frame_03
            "uploaded_frame_04", "yuna_frame_04" -> R.drawable.yuna_frame_04
            "uploaded_frame_05", "yuna_frame_05" -> R.drawable.yuna_frame_05
            "uploaded_frame_06", "yuna_frame_06" -> R.drawable.yuna_frame_06
            "uploaded_frame_07", "yuna_frame_07" -> R.drawable.yuna_frame_07
            "uploaded_frame_08", "yuna_frame_08" -> R.drawable.yuna_frame_08
            "uploaded_frame_09", "yuna_frame_09" -> R.drawable.yuna_frame_09
            "uploaded_frame_10", "yuna_frame_10" -> R.drawable.yuna_frame_10
            "uploaded_frame_11", "yuna_frame_11" -> R.drawable.yuna_frame_11
            "uploaded_frame_12", "yuna_frame_12" -> R.drawable.yuna_frame_12
            "uploaded_frame_13", "yuna_frame_13" -> R.drawable.yuna_frame_13
            "uploaded_frame_14", "yuna_frame_14" -> R.drawable.yuna_frame_14
            "uploaded_frame_15", "yuna_frame_15" -> R.drawable.yuna_frame_15
            "uploaded_frame_16", "yuna_frame_16" -> R.drawable.yuna_frame_16
            "uploaded_frame_17", "yuna_frame_17" -> R.drawable.yuna_frame_17
            "uploaded_frame_18", "yuna_frame_18" -> R.drawable.yuna_frame_18
            "uploaded_frame_19", "yuna_frame_19" -> R.drawable.yuna_frame_19
            "uploaded_frame_20", "yuna_frame_20" -> R.drawable.yuna_frame_20
            "uploaded_frame_21", "yuna_frame_21" -> R.drawable.yuna_frame_21
            "uploaded_frame_22", "yuna_frame_22" -> R.drawable.yuna_frame_22
            "uploaded_frame_23", "yuna_frame_23" -> R.drawable.yuna_frame_23
            "uploaded_frame_24", "yuna_frame_24" -> R.drawable.yuna_frame_24
            "uploaded_frame_25", "yuna_frame_25" -> R.drawable.yuna_frame_25
            "uploaded_frame_26", "yuna_frame_26" -> R.drawable.yuna_frame_26
            "uploaded_frame_27", "yuna_frame_27" -> R.drawable.yuna_frame_27
            "uploaded_frame_28", "yuna_frame_28" -> R.drawable.yuna_frame_28
            "uploaded_frame_29", "yuna_frame_29" -> R.drawable.yuna_frame_29
            "uploaded_frame_30", "yuna_frame_30" -> R.drawable.yuna_frame_30
            "uploaded_frame_31", "yuna_frame_31" -> R.drawable.yuna_frame_31
            "uploaded_frame_32", "yuna_frame_32" -> R.drawable.yuna_frame_32
            "uploaded_frame_33", "yuna_frame_33" -> R.drawable.yuna_frame_33
            "uploaded_frame_34", "yuna_frame_34" -> R.drawable.yuna_frame_34
            "uploaded_frame_35", "yuna_frame_35" -> R.drawable.yuna_frame_35
            "uploaded_frame_36", "yuna_frame_36" -> R.drawable.yuna_frame_36
            "uploaded_frame_37", "yuna_frame_37" -> R.drawable.yuna_frame_37
            "uploaded_frame_38", "yuna_frame_38" -> R.drawable.yuna_frame_38
        else -> 0
    }
    // Uploaded frame assets have different transparent margins and opening sizes.
    // Keep the avatar circle unchanged and calibrate artwork scale per frame.
    val uploadedFrameScale = when (frameArtworkId) {
        "uploaded_frame_01", "yuna_frame_01" -> 1.52f
        "uploaded_frame_02", "yuna_frame_02" -> 1.48f
        "uploaded_frame_03", "yuna_frame_03" -> 1.54f
        "uploaded_frame_04", "yuna_frame_04" -> 1.50f
        "uploaded_frame_05", "yuna_frame_05" -> 1.52f
        "uploaded_frame_06", "yuna_frame_06" -> 1.50f
        "uploaded_frame_07", "yuna_frame_07" -> 1.50f
        "uploaded_frame_08", "yuna_frame_08" -> 1.52f
        "uploaded_frame_09", "yuna_frame_09" -> 1.50f
        "uploaded_frame_10", "yuna_frame_10" -> 1.48f
        "uploaded_frame_11", "yuna_frame_11" -> 1.50f
        "uploaded_frame_12", "yuna_frame_12" -> 1.50f
        "uploaded_frame_13", "yuna_frame_13" -> 1.52f
        "uploaded_frame_14", "yuna_frame_14" -> 1.50f
        "uploaded_frame_15", "yuna_frame_15" -> 1.48f
        "uploaded_frame_16", "yuna_frame_16" -> 1.52f
        "uploaded_frame_17", "yuna_frame_17" -> 1.48f
        "uploaded_frame_18", "yuna_frame_18" -> 1.50f
        "uploaded_frame_19", "yuna_frame_19" -> 1.52f
        "uploaded_frame_20", "yuna_frame_20" -> 1.50f
        "uploaded_frame_21", "yuna_frame_21" -> 1.48f
        "uploaded_frame_22", "yuna_frame_22" -> 1.50f
        "uploaded_frame_23", "yuna_frame_23" -> 1.52f
        "uploaded_frame_24", "yuna_frame_24" -> 1.50f
        "uploaded_frame_25", "yuna_frame_25" -> 1.48f
        "uploaded_frame_26", "yuna_frame_26" -> 1.50f
        "uploaded_frame_27", "yuna_frame_27" -> 1.48f
        "uploaded_frame_28", "yuna_frame_28" -> 1.50f
        "uploaded_frame_29", "yuna_frame_29" -> 1.52f
        "uploaded_frame_30", "yuna_frame_30" -> 1.48f
        "uploaded_frame_31", "yuna_frame_31" -> 1.50f
        "uploaded_frame_32", "yuna_frame_32" -> 1.48f
        "uploaded_frame_33", "yuna_frame_33" -> 1.52f
        "uploaded_frame_34", "yuna_frame_34" -> 1.48f
        "uploaded_frame_35", "yuna_frame_35" -> 1.50f
        "uploaded_frame_36", "yuna_frame_36" -> 1.48f
        "uploaded_frame_37", "yuna_frame_37" -> 1.50f
        "uploaded_frame_38", "yuna_frame_38" -> 1.48f
        else -> 1.50f
    }
    val uploadedFrameLoader = remember(avatarContext) {
        ImageLoader.Builder(avatarContext)
            .components { add(GifDecoder.Factory()) }
            .build()
    }

    LaunchedEffect(avatarUrl) {
        if (firestoreAvatar && firestoreAvatarUid.isNotBlank()) {
            // Reuse the same decoded photo across profile, room, chat and seat avatars.
            // Reuse a persisted copy before requesting Firestore again.
            val cached = VibeAvatarMemoryCache.getOrReadDisk(avatarContext, avatarUrl)
            if (cached != null) {
                firestoreAvatarBytes = cached
                return@LaunchedEffect
            }
            val avatarRef = FirebaseFirestore.getInstance()
                .collection("users").document(firestoreAvatarUid)
                .collection("avatar").document("image")
            // Check Firestore's on-device cache before waiting for the network.
            val localBytes = runCatching {
                val localSnapshot = avatarRef.get(com.google.firebase.firestore.Source.CACHE).await()
                val encoded = localSnapshot.getString("data")
                if (encoded.isNullOrBlank()) null else withContext(Dispatchers.IO) {
                    Base64.decode(encoded, Base64.DEFAULT)
                }
            }.getOrNull()
            if (localBytes != null && localBytes.isNotEmpty()) {
                VibeAvatarMemoryCache.putPersistent(avatarContext, avatarUrl, localBytes)
                firestoreAvatarBytes = localBytes
                return@LaunchedEffect
            }
            // Retry network only when neither memory, disk nor Firestore's local cache has the photo.
            repeat(2) { attempt ->
                val loaded = runCatching {
                    val snapshot = avatarRef.get(com.google.firebase.firestore.Source.SERVER).await()
                    val encoded = snapshot.getString("data")
                    if (encoded.isNullOrBlank()) null else withContext(Dispatchers.IO) {
                        Base64.decode(encoded, Base64.DEFAULT)
                    }
                }.getOrNull()
                if (loaded != null && loaded.isNotEmpty()) {
                    VibeAvatarMemoryCache.putPersistent(avatarContext, avatarUrl, loaded)
                    firestoreAvatarBytes = loaded
                    return@LaunchedEffect
                }
                if (attempt == 0) delay(350L)
            }
        }
    }

    // Remote avatar URLs occasionally fail during a short network interruption.
    // Retry twice, while always showing the user's initial instead of an empty circle.
    LaunchedEffect(avatarUrl, avatarLoadFailed) {
        if (avatarLoadFailed && !firestoreAvatar && avatarRetryCount < 2) {
            delay(700L * (avatarRetryCount + 1))
            avatarRetryCount += 1
            avatarLoadFailed = false
        }
    }
    val displayVipLevel = vipLevel.coerceIn(0L, 10L)
    val isNeonCyanFrame = frameColorArgb == 0xFF22D3EEL
    val isAuroraFrame = frameColorArgb == 0xFF34D399L
    val isRoseGoldFrame = frameColorArgb == 0xFFF472B6L
    val isRoyalGoldFrame = frameColorArgb == 0xFFFBBF24L
    val isGalaxyFrame = frameColorArgb == 0xFFA78BFAL
    val isNewYear2027Frame = frameColorArgb == 0xFF87CEFA
    val isPurpleMusicFrame = frameColorArgb == 0xFF8B2BFFL
    val isVipEliteAnimatedFrame = frameColorArgb == 0xFFEF4A25L
    val luxuryVipLevel = when (frameColorArgb) {
        0xFFFF5A36L -> 1
        0xFFE83252L -> 2
        0xFF9B5CFFL -> 3
        0xFF398BFFL -> 4
        0xFF20C997L -> 5
        0xFFD18BFFL -> 6
        0xFF42D9E8L -> 7
        0xFFFFC247L -> 8
        else -> null
    }
    val isLuxuryVipFrame = luxuryVipLevel != null
    val bannerVipLevel = when (frameColorArgb) {
        0xFFD4AF37L -> 1
        0xFFC9A227L -> 2
        0xFFE0B84FL -> 3
        0xFFB8860BL -> 4
        0xFFF2C14EL -> 5
        0xFFAA771CL -> 6
        0xFFE6BE65L -> 7
        0xFF967117L -> 8
        else -> null
    }
    val dragonVipLevel = when (frameColorArgb) {
        0xFFB87333L -> 1
        0xFF8C5A2BL -> 2
        0xFF6F42C1L -> 3
        0xFF2563EBL -> 4
        0xFF0F9D78L -> 5
        0xFF9333EAL -> 6
        0xFF0891B2L -> 7
        0xFFCA8A04L -> 8
        else -> null
    }
    val vipColor = remember(displayVipLevel) {
        val tier = VibeCatalogDefaults.vipTiers.firstOrNull { it.level == displayVipLevel.toInt() }
        if (tier != null) Color(tier.badgeColorHex) else null
    }
    val infinite = rememberInfiniteTransition(label = "speaking_pulse")
    val pulseAlpha by infinite.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    // Equipped frames animate with a soft shimmer on every avatar instance
    // (profile, room seats, chat and other places using VibeAvatar).
    val borderBrush = when {
        frameColorArgb != null -> Brush.linearGradient(
            listOf(
                Color(frameColorArgb).copy(alpha = pulseAlpha),
                Color(frameColorArgb).copy(alpha = 0.38f + (pulseAlpha * 0.42f)),
                Color.White.copy(alpha = pulseAlpha)
            )
        )
        speaking -> Brush.linearGradient(listOf(VibeCyan, VibePink.copy(alpha = pulseAlpha)))
        vipColor != null -> Brush.linearGradient(listOf(vipColor, VibeGold))
        else -> Brush.linearGradient(
            listOf(
                MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            )
        )
    }

    Box(
        modifier = modifier
            .size(size)
            .drawBehind {
                if (frameColorArgb != null && uploadedFrameRes == 0 && !isNeonCyanFrame && !isLuxuryVipFrame) {
                    val frameColor = Color(frameColorArgb)
                    val centerX = this.size.width / 2f
                    val centerY = this.size.height / 2f
                    val radius = this.size.minDimension / 2f - 2.dp.toPx()
                    // Premium double halo and four animated jewel glints.
                    drawCircle(
                        color = frameColor.copy(alpha = 0.72f * pulseAlpha),
                        radius = radius,
                        center = androidx.compose.ui.geometry.Offset(centerX, centerY),
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.62f * pulseAlpha),
                        radius = radius - 3.dp.toPx(),
                        center = androidx.compose.ui.geometry.Offset(centerX, centerY),
                        style = Stroke(width = 0.8.dp.toPx())
                    )
                    for (angle in listOf(-135.0, -45.0, 45.0, 135.0)) {
                        val radians = Math.toRadians(angle)
                        val x = centerX + cos(radians).toFloat() * radius
                        val y = centerY + sin(radians).toFloat() * radius
                        drawCircle(
                            color = Color.White.copy(alpha = pulseAlpha),
                            radius = 2.1.dp.toPx(),
                            center = androidx.compose.ui.geometry.Offset(x, y)
                        )
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .border(
                    width = if (uploadedFrameRes != 0 || isNeonCyanFrame || isLuxuryVipFrame) 0.dp else if (frameColorArgb != null || speaking || vipLevel > 0) 3.5.dp else 1.5.dp,
                    brush = borderBrush,
                    shape = CircleShape
                )
                .padding(if (uploadedFrameRes != 0 || isNeonCyanFrame) 0.dp else 2.5.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(
                            VibeViolet.copy(alpha = 0.85f),
                            VibeCyan.copy(alpha = 0.75f)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            // Decode avatars at a bounded size instead of their full source resolution.
            // Stable keys allow every avatar instance to reuse the same decoded image.
            val avatarImageModel: Any? = if (firestoreAvatar) {
                firestoreAvatarBytes?.let { bytes ->
                    ImageRequest.Builder(avatarContext)
                        .data(bytes)
                        .size(256)
                        .memoryCacheKey(avatarUrl)
                        .diskCacheKey(avatarUrl)
                        .crossfade(false)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .build()
                }
            } else {
                avatarUrl.takeIf { it.isNotBlank() }?.let { url ->
                    ImageRequest.Builder(avatarContext)
                        .data(url)
                        .size(256)
                        .memoryCacheKey(url)
                        .diskCacheKey(url)
                        .crossfade(false)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .build()
                }
            }
            if (avatarImageModel != null) {
                AsyncImage(
                    model = avatarImageModel,
                    contentDescription = "$username avatar",
                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                    contentScale = ContentScale.Crop,
                    onSuccess = { avatarImageLoaded = true; avatarLoadFailed = false },
                    onError = { avatarImageLoaded = false; avatarLoadFailed = true }
                )
            }
            // Keep a reliable visible fallback during loading and after any image error.
            if (!avatarImageLoaded) {
                Box(
                    modifier = Modifier.fillMaxSize().background(
                        Brush.linearGradient(listOf(VibeViolet, VibeCyan)),
                        CircleShape
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = username.trim().take(1).uppercase().ifBlank { "V" },
                        style = if (size < 36.dp) MaterialTheme.typography.labelMedium else MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        if (uploadedFrameRes != 0) {
            AsyncImage(
                model = ImageRequest.Builder(avatarContext)
                    .data(uploadedFrameRes)
                    .crossfade(false)
                    .build(),
                imageLoader = uploadedFrameLoader,
                contentDescription = "Equipped profile frame",
                modifier = Modifier.align(Alignment.Center).requiredSize(size * uploadedFrameScale),
                contentScale = ContentScale.Fit
            )
        }
        if (newcomerFrame) {
            val newcomerFrameLoader = remember(avatarContext) {
                ImageLoader.Builder(avatarContext)
                    .components { add(GifDecoder.Factory()) }
                    .build()
            }
            AsyncImage(
                model = ImageRequest.Builder(avatarContext)
                    .data(R.drawable.newcomer_frame_1)
                    .crossfade(false)
                    .build(),
                imageLoader = newcomerFrameLoader,
                contentDescription = "Newcomer animated profile frame",
                modifier = Modifier.align(Alignment.Center).requiredSize(size * 1.72f),
                contentScale = ContentScale.Fit
            )
        }
        if (isNewYear2027Frame) {
            NewYear2027FrameOverlay(Modifier.align(Alignment.Center).requiredSize(size * 1.82f), pulseAlpha)
        }
        if (isPurpleMusicFrame) {
            val purpleMusicFrameLoader = remember(avatarContext) {
                ImageLoader.Builder(avatarContext)
                    .components { add(GifDecoder.Factory()) }
                    .build()
            }
            AsyncImage(
                model = ImageRequest.Builder(avatarContext)
                    .data(R.drawable.purple_music_transparent_v3)
                    .crossfade(false)
                    .build(),
                imageLoader = purpleMusicFrameLoader,
                contentDescription = "Purple Music animated profile frame",
                modifier = Modifier.align(Alignment.Center).requiredSize(size * 1.48f),
                contentScale = ContentScale.Fit
            )
        }

        // The official admin frame is a separate animated asset. Keep it independent
        // from the Purple Music color so the shared violet accent cannot select it.
        if (isVipEliteAnimatedFrame) {
            val vipEliteFrameLoader = remember(avatarContext) {
                ImageLoader.Builder(avatarContext)
                    .components { add(GifDecoder.Factory()) }
                    .build()
            }
            AsyncImage(
                model = ImageRequest.Builder(avatarContext)
                    .data(R.drawable.vip_elite_frame)
                    .crossfade(false)
                    .build(),
                imageLoader = vipEliteFrameLoader,
                contentDescription = "VIP Elite animated avatar frame",
                modifier = Modifier.align(Alignment.Center).requiredSize(size * 1.25f),
                contentScale = ContentScale.Fit
            )
        }
        if (isNeonCyanFrame) {
            NeonAuroraFrameOverlay(
                modifier = Modifier.align(Alignment.Center).requiredSize(size * 1.55f),
                pulseAlpha = pulseAlpha
            )
        }
        if (isAuroraFrame) {
            AuroraPremiumFrameOverlay(
                modifier = Modifier.align(Alignment.Center).requiredSize(size * 1.55f),
                pulseAlpha = pulseAlpha
            )
        }
        if (isGalaxyFrame) {
            GalaxyFrameOverlay(Modifier.align(Alignment.Center).requiredSize(size * 1.55f), pulseAlpha)
        }
        if (isRoyalGoldFrame) {
            RoyalGoldFrameOverlay(Modifier.align(Alignment.Center).requiredSize(size * 1.55f), pulseAlpha)
        }
        if (isRoseGoldFrame) {
            RoseGoldFrameOverlay(Modifier.align(Alignment.Center).requiredSize(size * 1.55f), pulseAlpha)
        }
        if (dragonVipLevel != null) {
            VipDragonFrameOverlay(
                vipLevel = dragonVipLevel,
                modifier = Modifier.align(Alignment.Center).requiredSize(size * 1.72f),
                pulseAlpha = pulseAlpha
            )
        }
        if (bannerVipLevel != null) {
            LuxuryVipFrameOverlay(
                vipLevel = bannerVipLevel,
                avatarSize = size,
                modifier = Modifier.align(Alignment.Center).requiredSize(size * 1.68f),
                pulseAlpha = pulseAlpha
            )
        }
        if (luxuryVipLevel != null) {
            LuxuryVipFrameOverlay(
                vipLevel = luxuryVipLevel,
                avatarSize = size,
                modifier = Modifier.align(Alignment.Center).requiredSize(size * 1.68f),
                pulseAlpha = pulseAlpha
            )
        }
        if (online) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(size * 0.28f)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(VibeEmerald)
            )
        }
    }
}


@Composable
private fun LuxuryVipFrameOverlay(
    vipLevel: Int,
    avatarSize: Dp,
    modifier: Modifier = Modifier,
    pulseAlpha: Float
) {
    // A continuous travelling highlight gives the gold artwork visible motion
    // while keeping the original frame illustration and transparent centre intact.
    val motion = rememberInfiniteTransition(label = "luxury_gold_frame_motion_$vipLevel")
    val sweepAngle by motion.animateFloat(
        initialValue = -90f,
        targetValue = 270f,
        animationSpec = infiniteRepeatable(tween(3200, easing = LinearEasing)),
        label = "luxury_gold_frame_sweep"
    )
    val shimmerPhase by motion.animateFloat(
        initialValue = 0f,
        targetValue = (2f * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(2100, easing = LinearEasing)),
        label = "luxury_gold_frame_shimmer"
    )

    Box(modifier = modifier, contentAlignment = Alignment.BottomCenter) {
        Image(
            painter = painterResource(R.drawable.vip_luxury_gold_frame),
            contentDescription = "Animated luxury gold VIP $vipLevel frame",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit
        )
        Canvas(Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height * 0.49f
            val radius = size.minDimension * 0.315f
            val glowAlpha = (0.35f + 0.45f * (0.5f + 0.5f * kotlin.math.sin(shimmerPhase))) * pulseAlpha

            // A travelling gold-white arc moves around the frame perimeter.
            drawArc(
                brush = Brush.sweepGradient(
                    listOf(
                        Color.Transparent,
                        Color(0xFFFFB52E).copy(alpha = glowAlpha),
                        Color(0xFFFFF4C2).copy(alpha = 0.95f),
                        Color(0xFFFFB52E).copy(alpha = glowAlpha),
                        Color.Transparent
                    )
                ),
                startAngle = sweepAngle,
                sweepAngle = 64f,
                useCenter = false,
                topLeft = Offset(cx - radius, cy - radius),
                size = androidx.compose.ui.geometry.Size(radius * 2f, radius * 2f),
                style = Stroke(width = 3.2.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
            )

            // Four moving sparkle points follow the rotating highlight.
            for (index in 0..3) {
                val angle = Math.toRadians((sweepAngle + index * 90f).toDouble())
                val point = Offset(
                    cx + kotlin.math.cos(angle).toFloat() * radius,
                    cy + kotlin.math.sin(angle).toFloat() * radius
                )
                val sparkle = 0.55f + 0.45f * kotlin.math.sin(shimmerPhase + index).toFloat()
                drawCircle(
                    Color(0xFFFFF4C2).copy(alpha = sparkle.coerceIn(0.15f, 1f)),
                    (1.5f + sparkle * 1.4f).dp.toPx(),
                    point
                )
            }
        }

        // VIP number remains the same; only the frame's light effects move.
        Text(
            text = "VIP $vipLevel",
            color = Color(0xFFFFE6A0),
            fontSize = (avatarSize.value * 0.18f).coerceIn(8f, 17f).sp,
            fontWeight = FontWeight.Black,
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(y = -(avatarSize * 0.31f))
                .drawBehind {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            listOf(Color.Transparent, Color(0x99FFB52E).copy(alpha = pulseAlpha), Color.Transparent)
                        )
                    )
                }
        )
    }
}


@Composable
private fun VipDragonFrameOverlay(
    vipLevel: Int,
    modifier: Modifier = Modifier,
    pulseAlpha: Float
) {
    val palette = listOf(
        Color(0xFFB87333), Color(0xFF8C5A2B), Color(0xFF6F42C1), Color(0xFF2563EB),
        Color(0xFF0F9D78), Color(0xFF9333EA), Color(0xFF0891B2), Color(0xFFCA8A04)
    )
    val accent = palette[(vipLevel - 1).coerceIn(0, 7)]
    val motion = rememberInfiniteTransition(label = "vip_dragon_motion_$vipLevel")
    val phase by motion.animateFloat(
        initialValue = 0f,
        targetValue = (2f * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(3200, easing = LinearEasing)),
        label = "vip_flame_phase"
    )
    val sweepAngle by motion.animateFloat(
        initialValue = -45f,
        targetValue = 315f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing)),
        label = "vip_fire_sweep"
    )
    val gemPulse by motion.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(780, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "vip_crown_gem_pulse"
    )
    Box(modifier = modifier, contentAlignment = Alignment.BottomCenter) {
        Canvas(Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height * 0.49f
            val r = size.minDimension * 0.285f
            val wave = kotlin.math.sin(phase)
            val glow = accent.copy(alpha = 0.30f + pulseAlpha * 0.48f)
            val hot = Color(0xFFFFF2C4).copy(alpha = 0.45f + gemPulse * 0.5f)

            // Multi-layer transparent ring: the avatar photo remains visible through the centre.
            drawCircle(glow, r + 3.dp.toPx(), Offset(cx, cy), style = Stroke(4.dp.toPx()))
            drawCircle(accent.copy(alpha = 0.9f), r, Offset(cx, cy), style = Stroke(1.8.dp.toPx()))
            drawCircle(Color.White.copy(alpha = 0.42f * pulseAlpha), r - 4.dp.toPx(), Offset(cx, cy), style = Stroke(0.9.dp.toPx()))

            // Mirrored dragon bodies with animated flame whiskers and breathing glow.
            for (side in listOf(-1f, 1f)) {
                val breathe = wave * r * 0.035f
                val dragon = Path().apply {
                    moveTo(cx + side * r * 0.98f, cy - r * 0.55f)
                    cubicTo(
                        cx + side * r * (1.60f + wave * 0.035f), cy - r * 1.24f - breathe,
                        cx + side * r * (1.82f + wave * 0.025f), cy - r * 0.10f,
                        cx + side * r * 1.12f, cy + r * 0.12f
                    )
                    cubicTo(
                        cx + side * r * (1.58f - wave * 0.035f), cy + r * 0.62f,
                        cx + side * r * 1.08f, cy + r * 1.08f + breathe,
                        cx + side * r * 0.78f, cy + r * 0.72f
                    )
                }
                drawPath(dragon, glow, style = Stroke(7.dp.toPx()))
                drawPath(dragon, accent, style = Stroke(2.4.dp.toPx()))
                drawPath(dragon, hot.copy(alpha = 0.5f), style = Stroke(0.9.dp.toPx()))

                // Three moving flame tongues along each dragon's outer edge.
                for (i in 0..2) {
                    val t = phase + i * 1.7f + if (side < 0f) 0.8f else 0f
                    val baseX = cx + side * r * (1.18f + i * 0.12f)
                    val baseY = cy - r * 0.48f + i * r * 0.48f
                    val flick = kotlin.math.sin(t) * r * 0.12f
                    val flame = Path().apply {
                        moveTo(baseX, baseY + r * 0.16f)
                        cubicTo(
                            baseX + side * (r * 0.22f + flick), baseY - r * 0.02f,
                            baseX + side * (r * 0.10f - flick), baseY - r * 0.28f,
                            baseX + side * flick, baseY - r * (0.48f + 0.05f * kotlin.math.cos(t))
                        )
                    }
                    drawPath(flame, accent.copy(alpha = 0.72f), style = Stroke(2.4.dp.toPx()))
                    drawPath(flame, hot.copy(alpha = 0.7f), style = Stroke(0.8.dp.toPx()))
                }

                // Scales, eye glint, and three lower claws.
                for (i in 0..3) {
                    val y = cy - r * 0.34f + i * r * 0.31f
                    drawLine(accent.copy(alpha = 0.9f), Offset(cx + side * r * 1.04f, y), Offset(cx + side * r * 1.34f, y + r * 0.13f), 2.dp.toPx())
                }
                drawCircle(hot, 2.1.dp.toPx(), Offset(cx + side * r * 1.11f, cy - r * 0.48f))
                for (i in 0..2) {
                    val x = cx + side * (r * (0.82f + i * 0.13f))
                    val y = cy + r * 1.00f
                    val claw = Path().apply {
                        moveTo(x, y)
                        quadraticTo(x + side * r * 0.13f, y + r * 0.04f, x + side * r * (0.15f + i * 0.015f), y + r * (0.22f + wave * 0.025f))
                    }
                    drawPath(claw, accent, style = Stroke(2.2.dp.toPx()))
                }
            }

            // Crown with a pulsing centre jewel and animated glint.
            val crown = Path().apply {
                moveTo(cx - r * 0.55f, cy - r * 0.92f)
                lineTo(cx - r * 0.62f, cy - r * 1.38f)
                lineTo(cx - r * 0.20f, cy - r * 1.12f)
                lineTo(cx, cy - r * 1.55f)
                lineTo(cx + r * 0.20f, cy - r * 1.12f)
                lineTo(cx + r * 0.62f, cy - r * 1.38f)
                lineTo(cx + r * 0.55f, cy - r * 0.92f)
                close()
            }
            drawPath(crown, accent.copy(alpha = 0.96f), style = Stroke(3.5.dp.toPx()))
            drawPath(crown, hot, style = Stroke(1.dp.toPx()))
            val gem = Offset(cx, cy - r * 1.13f)
            drawCircle(accent.copy(alpha = 0.25f + gemPulse * 0.35f), r * 0.19f, gem)
            drawCircle(hot, r * 0.095f * gemPulse, gem)
            drawCircle(Color.White.copy(alpha = gemPulse), r * 0.035f, Offset(gem.x - r * 0.035f, gem.y - r * 0.035f))

            // Rotating fire sweep around the avatar ring.
            drawArc(
                brush = Brush.sweepGradient(listOf(Color.Transparent, accent, hot, accent, Color.Transparent)),
                startAngle = sweepAngle,
                sweepAngle = 86f,
                useCenter = false,
                topLeft = Offset(cx - r - 6.dp.toPx(), cy - r - 6.dp.toPx()),
                size = androidx.compose.ui.geometry.Size((r + 6.dp.toPx()) * 2f, (r + 6.dp.toPx()) * 2f),
                style = Stroke(width = 4.5.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
            )

            // Sparks travel around the frame rather than staying fixed in place.
            for (i in 0..15) {
                val a = Math.toRadians((i * 22.5) + sweepAngle * (if (i % 2 == 0) 1.0 else -0.72))
                val radius = r * (1.40f + (i % 4) * 0.075f)
                val drift = kotlin.math.sin(phase + i) * r * 0.045f
                val point = Offset(
                    cx + kotlin.math.cos(a).toFloat() * (radius + drift),
                    cy + kotlin.math.sin(a).toFloat() * (radius + drift)
                )
                val alpha = (0.28f + 0.72f * (0.5f + 0.5f * kotlin.math.sin(phase + i))).coerceIn(0f, 1f)
                drawCircle(accent.copy(alpha = alpha), (1.2f + (i % 3) * 0.65f) * density, point)
                if (i % 3 == 0) drawCircle(Color.White.copy(alpha = alpha * 0.8f), 0.8.dp.toPx(), point)
            }
        }

    }
}
@Composable
private fun NeonAuroraFrameOverlay(
    modifier: Modifier = Modifier,
    pulseAlpha: Float
) {
    val motion = rememberInfiniteTransition(label = "neon_aurora_motion")
    val sweep by motion.animateFloat(0f, 360f, animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing)), label = "neon_sweep")
    val sparkle by motion.animateFloat(0f, 1f, animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing)), label = "neon_sparkle")
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val cyan = Color(0xFF22D3EE).copy(alpha = 0.72f + pulseAlpha * 0.25f)
        val ice = Color(0xFFB9F7FF).copy(alpha = 0.72f * pulseAlpha)
        val blue = Color(0xFF168BFF).copy(alpha = 0.78f * pulseAlpha)
        val ring = h.coerceAtMost(w) * 0.322f

        // Bright circular rim sits just outside the unchanged full-size avatar.
        drawCircle(cyan, ring, androidx.compose.ui.geometry.Offset(cx, cy), style = Stroke(3.2.dp.toPx()))
        drawCircle(ice, ring - 5.dp.toPx(), androidx.compose.ui.geometry.Offset(cx, cy), style = Stroke(1.2.dp.toPx()))
        drawCircle(blue.copy(alpha = 0.55f), ring + 4.dp.toPx(), androidx.compose.ui.geometry.Offset(cx, cy), style = Stroke(1.4.dp.toPx()))
        drawArc(brush = Brush.sweepGradient(listOf(Color.Transparent, ice, cyan, Color.Transparent)), startAngle = sweep, sweepAngle = 82f, useCenter = false, topLeft = androidx.compose.ui.geometry.Offset(cx-ring-4.dp.toPx(),cy-ring-4.dp.toPx()), size = androidx.compose.ui.geometry.Size((ring+4.dp.toPx())*2f,(ring+4.dp.toPx())*2f), style = Stroke(width=5.dp.toPx(), cap=androidx.compose.ui.graphics.StrokeCap.Round))

        // Crown above the avatar.
        val crown = Path().apply {
            moveTo(cx - ring * 0.72f, cy - ring * 0.55f)
            lineTo(cx - ring * 0.82f, cy - ring * 1.05f)
            lineTo(cx - ring * 0.35f, cy - ring * 0.78f)
            lineTo(cx, cy - ring * 1.32f)
            lineTo(cx + ring * 0.35f, cy - ring * 0.78f)
            lineTo(cx + ring * 0.82f, cy - ring * 1.05f)
            lineTo(cx + ring * 0.72f, cy - ring * 0.55f)
            close()
        }
        drawPath(crown, cyan, style = Stroke(3.dp.toPx()))
        drawPath(crown, ice.copy(alpha = 0.72f), style = Stroke(1.dp.toPx()))
        drawLine(ice, androidx.compose.ui.geometry.Offset(cx - ring * 0.72f, cy - ring * 0.55f), androidx.compose.ui.geometry.Offset(cx + ring * 0.72f, cy - ring * 0.55f), 3.dp.toPx())

        // Feather-like wings on both sides.
        for (side in listOf(-1f, 1f)) {
            val wing = Path().apply {
                moveTo(cx + side * ring * 0.82f, cy - ring * 0.28f)
                cubicTo(cx + side * ring * 1.35f, cy - ring * 0.65f, cx + side * ring * 1.55f, cy - ring * 0.05f, cx + side * ring * 1.08f, cy + ring * 0.38f)
                cubicTo(cx + side * ring * 1.42f, cy + ring * 0.15f, cx + side * ring * 1.24f, cy + ring * 0.78f, cx + side * ring * 0.68f, cy + ring * 0.74f)
            }
            drawPath(wing, cyan, style = Stroke(3.dp.toPx()))
            drawPath(wing, ice, style = Stroke(1.dp.toPx()))
            for (i in 0..2) {
                val y = cy - ring * 0.12f + i * ring * 0.27f
                drawLine(blue, androidx.compose.ui.geometry.Offset(cx + side * ring * 0.82f, y), androidx.compose.ui.geometry.Offset(cx + side * ring * (1.22f - i * 0.12f), y + ring * 0.18f), 2.dp.toPx())
            }
        }

        // Crystal centerpiece and hanging jewel details.
        fun diamond(x: Float, y: Float, r: Float) {
            val p = Path().apply {
                moveTo(x, y - r)
                lineTo(x + r * 0.62f, y)
                lineTo(x, y + r)
                lineTo(x - r * 0.62f, y)
                close()
            }
            drawPath(p, cyan, style = Stroke(2.dp.toPx()))
            drawPath(p, ice.copy(alpha = pulseAlpha), style = Stroke(0.8.dp.toPx()))
        }
        diamond(cx, cy - ring * 1.27f, ring * 0.13f)
        diamond(cx, cy + ring * 1.13f, ring * 0.18f)
        diamond(cx - ring * 1.02f, cy + ring * 0.78f, ring * 0.09f)
        diamond(cx + ring * 1.02f, cy + ring * 0.78f, ring * 0.09f)

        // Small animated glints around the rim.
        val glints = listOf(
            androidx.compose.ui.geometry.Offset(cx - ring * 1.02f, cy - ring * 0.72f),
            androidx.compose.ui.geometry.Offset(cx + ring * 1.02f, cy - ring * 0.72f),
            androidx.compose.ui.geometry.Offset(cx - ring * 1.08f, cy + ring * 0.18f),
            androidx.compose.ui.geometry.Offset(cx + ring * 1.08f, cy + ring * 0.18f)
        )
        glints.forEach {
            drawCircle(ice, 2.4.dp.toPx() * pulseAlpha, it)
            drawLine(ice, androidx.compose.ui.geometry.Offset(it.x - 5.dp.toPx(), it.y), androidx.compose.ui.geometry.Offset(it.x + 5.dp.toPx(), it.y), 1.dp.toPx())
            drawLine(ice, androidx.compose.ui.geometry.Offset(it.x, it.y - 5.dp.toPx()), androidx.compose.ui.geometry.Offset(it.x, it.y + 5.dp.toPx()), 1.dp.toPx())
        }
    }
}


@Composable
private fun AuroraPremiumFrameOverlay(
    modifier: Modifier = Modifier,
    pulseAlpha: Float
) {
    val motion = rememberInfiniteTransition(label = "aurora_premium_motion")
    val sweep by motion.animateFloat(0f, 360f, animationSpec = infiniteRepeatable(tween(3200, easing = LinearEasing)), label = "aurora_sweep")
    val shimmer by motion.animateFloat(0.35f, 1f, animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), repeatMode = RepeatMode.Reverse), label = "aurora_shimmer")
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val r = h.coerceAtMost(w) * 0.322f
        val gold = Color(0xFFFFD98A).copy(alpha = 0.92f * pulseAlpha)
        val champagne = Color(0xFFFFF0C2).copy(alpha = 0.92f * pulseAlpha)
        val emerald = Color(0xFF35D6A0).copy(alpha = 0.88f * pulseAlpha)
        val amethyst = Color(0xFFB99AFF).copy(alpha = 0.82f * pulseAlpha)
        val center = androidx.compose.ui.geometry.Offset(cx, cy)

        // Luxury Art-Deco double bezel: deliberately unlike Neon Aurora's cyan ring.
        drawCircle(gold, r + 3.dp.toPx(), center, style = Stroke(3.8.dp.toPx()))
        drawCircle(champagne, r - 3.dp.toPx(), center, style = Stroke(1.4.dp.toPx()))
        drawCircle(emerald.copy(alpha = 0.72f * pulseAlpha), r + 8.dp.toPx(), center, style = Stroke(1.1.dp.toPx()))
        drawArc(brush = Brush.sweepGradient(listOf(Color.Transparent, champagne, emerald, amethyst, Color.Transparent)), startAngle=sweep, sweepAngle=95f, useCenter=false, topLeft=androidx.compose.ui.geometry.Offset(cx-r-8.dp.toPx(),cy-r-8.dp.toPx()), size=androidx.compose.ui.geometry.Size((r+8.dp.toPx())*2f,(r+8.dp.toPx())*2f), style=Stroke(width=4.dp.toPx(),cap=androidx.compose.ui.graphics.StrokeCap.Round))

        // Elegant fan-shaped sunburst crest instead of a crown.
        val crest = Path().apply {
            moveTo(cx - r * 0.62f, cy - r * 0.70f)
            cubicTo(cx - r * 0.52f, cy - r * 1.13f, cx - r * 0.20f, cy - r * 1.24f, cx, cy - r * 1.40f)
            cubicTo(cx + r * 0.20f, cy - r * 1.24f, cx + r * 0.52f, cy - r * 1.13f, cx + r * 0.62f, cy - r * 0.70f)
        }
        drawPath(crest, gold, style = Stroke(3.2.dp.toPx()))
        for (i in -3..3) {
            val x = cx + i * r * 0.145f
            val height = (1.08f - kotlin.math.abs(i) * 0.10f) * r
            drawLine(champagne, androidx.compose.ui.geometry.Offset(x, cy - r * 0.78f), androidx.compose.ui.geometry.Offset(x, cy - height), 1.5.dp.toPx())
        }
        drawCircle(emerald, r * 0.105f, androidx.compose.ui.geometry.Offset(cx, cy - r * 1.28f))
        drawCircle(champagne, r * 0.045f, androidx.compose.ui.geometry.Offset(cx, cy - r * 1.28f))

        // Mirrored laurel branches with gold leaves; no wing silhouettes.
        for (side in listOf(-1f, 1f)) {
            val branch = Path().apply {
                moveTo(cx + side * r * 0.82f, cy + r * 0.72f)
                cubicTo(cx + side * r * 1.38f, cy + r * 0.28f, cx + side * r * 1.36f, cy - r * 0.42f, cx + side * r * 0.78f, cy - r * 0.78f)
            }
            drawPath(branch, gold, style = Stroke(2.6.dp.toPx()))
            for (i in 0..4) {
                val t = i / 4f
                val x = cx + side * r * (0.88f + 0.36f * kotlin.math.sin(t * Math.PI).toFloat())
                val y = cy + r * (0.58f - t * 1.22f)
                val leaf = Path().apply {
                    moveTo(x, y)
                    cubicTo(x + side * r * 0.28f, y - r * 0.02f, x + side * r * 0.30f, y - r * 0.20f, x + side * r * 0.08f, y - r * 0.22f)
                    cubicTo(x - side * r * 0.02f, y - r * 0.12f, x - side * r * 0.02f, y - r * 0.04f, x, y)
                }
                drawPath(leaf, if (i % 2 == 0) emerald else gold, style = Stroke(2.dp.toPx()))
            }
        }

        // Faceted emerald pendant at six o'clock.
        val jewel = Path().apply {
            moveTo(cx, cy + r * 1.22f)
            lineTo(cx + r * 0.20f, cy + r * 1.43f)
            lineTo(cx, cy + r * 1.68f)
            lineTo(cx - r * 0.20f, cy + r * 1.43f)
            close()
        }
        drawPath(jewel, emerald, style = Stroke(2.8.dp.toPx()))
        drawLine(champagne, androidx.compose.ui.geometry.Offset(cx, cy + r * 1.27f), androidx.compose.ui.geometry.Offset(cx, cy + r * 1.62f), 1.2.dp.toPx())
        drawCircle(amethyst, r * 0.065f, androidx.compose.ui.geometry.Offset(cx - r * 1.08f, cy + r * 0.62f))
        drawCircle(amethyst, r * 0.065f, androidx.compose.ui.geometry.Offset(cx + r * 1.08f, cy + r * 0.62f))

        // Slow luminous accents across the gold-and-emerald detailing.
        val glints = listOf(
            androidx.compose.ui.geometry.Offset(cx - r * 1.08f, cy - r * 0.48f),
            androidx.compose.ui.geometry.Offset(cx + r * 1.08f, cy - r * 0.48f),
            androidx.compose.ui.geometry.Offset(cx - r * 0.70f, cy + r * 0.96f),
            androidx.compose.ui.geometry.Offset(cx + r * 0.70f, cy + r * 0.96f)
        )
        glints.forEach { point ->
            drawCircle(champagne, 2.8.dp.toPx() * pulseAlpha, point)
            drawCircle(emerald.copy(alpha = 0.7f * pulseAlpha), 5.dp.toPx() * pulseAlpha, point, style = Stroke(1.dp.toPx()))
        }
    }
}


@Composable
private fun GalaxyFrameOverlay(modifier: Modifier, pulseAlpha: Float) {
    Canvas(modifier) {
        val cx=size.width/2f; val cy=size.height/2f; val r=size.minDimension*0.322f
        val violet=Color(0xFFB69CFF).copy(alpha=pulseAlpha)
        val blue=Color(0xFF68C8FF).copy(alpha=pulseAlpha)
        val white=Color(0xFFF1E9FF).copy(alpha=pulseAlpha)
        drawCircle(violet,r,androidx.compose.ui.geometry.Offset(cx,cy),style=Stroke(2.4.dp.toPx(),pathEffect=androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(),4.dp.toPx()))))
        drawCircle(blue,r+7.dp.toPx(),androidx.compose.ui.geometry.Offset(cx,cy),style=Stroke(1.2.dp.toPx()))
        // Orbiting elliptical rings and a pair of planetary satellites.
        drawOval(violet,topLeft=androidx.compose.ui.geometry.Offset(cx-r*1.48f,cy-r*.42f),size=androidx.compose.ui.geometry.Size(r*2.96f,r*.84f),style=Stroke(2.dp.toPx()))
        drawOval(blue,topLeft=androidx.compose.ui.geometry.Offset(cx-r*1.36f,cy-r*.30f),size=androidx.compose.ui.geometry.Size(r*2.72f,r*.60f),style=Stroke(1.dp.toPx()))
        drawCircle(white,r*.12f,androidx.compose.ui.geometry.Offset(cx-r*1.36f,cy-r*.28f))
        drawCircle(blue,r*.09f,androidx.compose.ui.geometry.Offset(cx+r*1.36f,cy+r*.28f))
        // Star-shaped constellation accents.
        val stars=listOf(androidx.compose.ui.geometry.Offset(cx,cy-r*1.38f),androidx.compose.ui.geometry.Offset(cx-r*1.10f,cy-r*.92f),androidx.compose.ui.geometry.Offset(cx+r*1.10f,cy-r*.92f),androidx.compose.ui.geometry.Offset(cx-r*1.12f,cy+r*.88f),androidx.compose.ui.geometry.Offset(cx+r*1.12f,cy+r*.88f),androidx.compose.ui.geometry.Offset(cx,cy+r*1.42f))
        stars.forEachIndexed { i,p ->
            val q=Path().apply { moveTo(p.x,p.y-r*.10f); lineTo(p.x+r*.055f,p.y-r*.055f); lineTo(p.x+r*.10f,p.y); lineTo(p.x+r*.055f,p.y+r*.055f); lineTo(p.x,p.y+r*.10f); lineTo(p.x-r*.055f,p.y+r*.055f); lineTo(p.x-r*.10f,p.y); lineTo(p.x-r*.055f,p.y-r*.055f); close() }
            drawPath(q,if(i%2==0) white else blue)
            drawCircle(violet,r*.045f,p)
        }
    }
}

@Composable
private fun RoyalGoldFrameOverlay(modifier: Modifier, pulseAlpha: Float) {
    Canvas(modifier) {
        val cx=size.width/2f; val cy=size.height/2f; val r=size.minDimension*.322f
        val gold=Color(0xFFFFD45C).copy(alpha=pulseAlpha); val light=Color(0xFFFFF0B0).copy(alpha=pulseAlpha)
        val dark=Color(0xFFB87916).copy(alpha=pulseAlpha)
        drawCircle(gold,r,androidx.compose.ui.geometry.Offset(cx,cy),style=Stroke(4.dp.toPx()))
        drawCircle(light,r-6.dp.toPx(),androidx.compose.ui.geometry.Offset(cx,cy),style=Stroke(1.3.dp.toPx()))
        // Regal shield crest, flanked by ornamental scrollwork.
        val shield=Path().apply { moveTo(cx-r*.55f,cy-r*.62f); lineTo(cx+r*.55f,cy-r*.62f); lineTo(cx+r*.48f,cy-r*1.05f); lineTo(cx,cy-r*1.35f); lineTo(cx-r*.48f,cy-r*1.05f); close() }
        drawPath(shield,dark,style=Stroke(3.dp.toPx())); drawPath(shield,light,style=Stroke(1.2.dp.toPx()))
        for(side in listOf(-1f,1f)) {
            val scroll=Path().apply { moveTo(cx+side*r*.82f,cy-r*.42f); cubicTo(cx+side*r*1.45f,cy-r*.68f,cx+side*r*1.52f,cy+r*.12f,cx+side*r*1.02f,cy+r*.32f); cubicTo(cx+side*r*1.40f,cy+r*.58f,cx+side*r*.92f,cy+r*.92f,cx+side*r*.72f,cy+r*.68f) }
            drawPath(scroll,gold,style=Stroke(3.dp.toPx()))
            for(i in 0..2) drawCircle(light,(3-i*.45f).dp.toPx(),androidx.compose.ui.geometry.Offset(cx+side*r*(1.03f+i*.13f),cy-r*.20f+i*r*.42f))
        }
        // Faceted gold medallion at the base.
        val gem=Path().apply { moveTo(cx,cy+r*1.13f); lineTo(cx+r*.22f,cy+r*1.38f); lineTo(cx,cy+r*1.63f); lineTo(cx-r*.22f,cy+r*1.38f); close() }
        drawPath(gem,gold,style=Stroke(3.dp.toPx())); drawLine(light,androidx.compose.ui.geometry.Offset(cx,cy+r*1.18f),androidx.compose.ui.geometry.Offset(cx,cy+r*1.58f),1.4.dp.toPx())
    }
}

@Composable
private fun RoseGoldFrameOverlay(modifier: Modifier, pulseAlpha: Float) {
    val motion = rememberInfiniteTransition(label = "rose_gold_frame_motion")
    val sweep by motion.animateFloat(0f, 360f, animationSpec = infiniteRepeatable(tween(2800, easing = LinearEasing)), label = "rose_gold_sweep")
    val glow by motion.animateFloat(0.35f, 1f, animationSpec = infiniteRepeatable(tween(950, easing = FastOutSlowInEasing), repeatMode = RepeatMode.Reverse), label = "rose_gold_glow")
    Canvas(modifier) {
        val cx=size.width/2f; val cy=size.height/2f; val r=size.minDimension*.322f
        val rose=Color(0xFFFF9DB7).copy(alpha=pulseAlpha); val blush=Color(0xFFFFE0E8).copy(alpha=pulseAlpha); val copper=Color(0xFFB96878).copy(alpha=pulseAlpha)
        drawCircle(rose,r,androidx.compose.ui.geometry.Offset(cx,cy),style=Stroke(3.dp.toPx()))
        drawCircle(blush,r-5.dp.toPx(),androidx.compose.ui.geometry.Offset(cx,cy),style=Stroke(1.1.dp.toPx()))
        drawCircle(Color(0xFFFFC6D4).copy(alpha=0.45f+glow*0.35f),r+7.dp.toPx(),androidx.compose.ui.geometry.Offset(cx,cy),style=Stroke(1.2.dp.toPx()))
        drawArc(brush=Brush.sweepGradient(listOf(Color.Transparent,blush,rose,copper,Color.Transparent)),startAngle=sweep,sweepAngle=88f,useCenter=false,topLeft=androidx.compose.ui.geometry.Offset(cx-r-7.dp.toPx(),cy-r-7.dp.toPx()),size=androidx.compose.ui.geometry.Size((r+7.dp.toPx())*2f,(r+7.dp.toPx())*2f),style=Stroke(width=4.5.dp.toPx(),cap=androidx.compose.ui.graphics.StrokeCap.Round))
        // Floral garlands: paired petals create a soft feminine filigree silhouette.
        for(side in listOf(-1f,1f)) {
            for(i in 0..3) {
                val x=cx+side*r*(.82f+i*.13f); val y=cy-r*.60f+i*r*.38f
                val petal=Path().apply { moveTo(x,y); cubicTo(x+side*r*.28f,y-r*.20f,x+side*r*.43f,y+r*.08f,x,y+r*.18f); cubicTo(x-side*r*.12f,y+r*.05f,x-side*r*.12f,y-r*.10f,x,y); close() }
                drawPath(petal,if(i%2==0) rose else copper,style=Stroke(2.2.dp.toPx()))
                drawCircle(blush,r*.045f,androidx.compose.ui.geometry.Offset(x,y))
            }
            val vine=Path().apply { moveTo(cx+side*r*.78f,cy+r*.72f); cubicTo(cx+side*r*1.25f,cy+r*.35f,cx+side*r*1.25f,cy-r*.20f,cx+side*r*.78f,cy-r*.65f) }
            drawPath(vine,copper,style=Stroke(1.8.dp.toPx()))
        }
        // Floral rosette at twelve o'clock and dangling teardrop pearl below.
        for(i in 0..7) {
            val angle=i*Math.PI/4.0
            val x=cx+kotlin.math.cos(angle).toFloat()*r*.20f; val y=cy-r*1.28f+kotlin.math.sin(angle).toFloat()*r*.20f
            drawOval(color=rose,topLeft=androidx.compose.ui.geometry.Offset(x-r*.075f,y-r*.13f),size=androidx.compose.ui.geometry.Size(r*.15f,r*.26f),style=Stroke(1.5.dp.toPx()))
        }
        drawCircle(blush,r*.075f,androidx.compose.ui.geometry.Offset(cx,cy-r*1.28f))
        val drop=Path().apply { moveTo(cx,cy+r*1.10f); cubicTo(cx+r*.36f,cy+r*1.40f,cx+r*.12f,cy+r*1.65f,cx,cy+r*1.68f); cubicTo(cx-r*.12f,cy+r*1.65f,cx-r*.36f,cy+r*1.40f,cx,cy+r*1.10f) }
        drawPath(drop,rose,style=Stroke(2.6.dp.toPx())); drawCircle(blush,r*.045f,androidx.compose.ui.geometry.Offset(cx,cy+r*1.40f))
    }
}


@Composable
private fun NewYear2027FrameOverlay(modifier: Modifier, pulseAlpha: Float) {
    val motion = rememberInfiniteTransition(label = "new_year_2027_glitter")
    val sweep by motion.animateFloat(0f, 360f, animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing)), label = "new_year_sweep")
    val shimmer by motion.animateFloat(0.35f, 1f, animationSpec = infiniteRepeatable(tween(700, easing = FastOutSlowInEasing), repeatMode = RepeatMode.Reverse), label = "new_year_shimmer")
    val balloonFloat by motion.animateFloat(0f, 1f, animationSpec = infiniteRepeatable(tween(6200, easing = LinearEasing), repeatMode = RepeatMode.Reverse), label = "new_year_balloon_float")
    Box(modifier = modifier) {
        Canvas(Modifier.fillMaxSize()) {
            val cx = size.width / 2f; val cy = size.height / 2f
            val r = size.minDimension * 0.322f
            val sky = Color(0xFF87CEFA); val ice = Color(0xFFEAF9FF)
            drawCircle(Color(0xFF42B9F5).copy(alpha = 0.92f * pulseAlpha), r + 2.dp.toPx(), Offset(cx, cy), style = Stroke(4.5.dp.toPx()))
            drawCircle(ice.copy(alpha = 0.92f * shimmer), r - 3.dp.toPx(), Offset(cx, cy), style = Stroke(1.8.dp.toPx()))
            drawCircle(sky.copy(alpha = 0.85f * pulseAlpha), r + 8.dp.toPx(), Offset(cx, cy), style = Stroke(1.4.dp.toPx()))
            drawArc(Brush.sweepGradient(listOf(Color.Transparent, ice, sky, Color.White, Color.Transparent)), sweep, 100f, false,
                Offset(cx-r-8.dp.toPx(), cy-r-8.dp.toPx()), androidx.compose.ui.geometry.Size((r+8.dp.toPx())*2f, (r+8.dp.toPx())*2f),
                style = Stroke(5.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round))
            for (i in 0..27) {
                val angle = Math.toRadians(i * 12.85 + sweep * (if (i % 2 == 0) 1.0 else -0.55))
                val radius = r * (1.12f + (i % 4) * 0.10f)
                val twinkle = (0.28f + 0.72f * (0.5f + 0.5f * kotlin.math.sin(Math.toRadians(sweep.toDouble()) + i))).toFloat()
                val p = Offset(cx + kotlin.math.cos(angle).toFloat() * radius, cy + kotlin.math.sin(angle).toFloat() * radius)
                drawCircle(if (i % 3 == 0) Color.White.copy(alpha = twinkle) else ice.copy(alpha = twinkle), (1.2f + (i % 3) * 0.8f).dp.toPx(), p)
                if (i % 5 == 0) {
                    drawLine(Color.White.copy(alpha = twinkle), Offset(p.x-4.dp.toPx(),p.y), Offset(p.x+4.dp.toPx(),p.y), 1.dp.toPx())
                    drawLine(Color.White.copy(alpha = twinkle), Offset(p.x,p.y-4.dp.toPx()), Offset(p.x,p.y+4.dp.toPx()), 1.dp.toPx())
                }
            }
            // Colorful balloons drift gently around the frame instead of flapping wings.
            val balloonColors = listOf(
                Color(0xFFFF5D8F), Color(0xFFFFC857), Color(0xFF55DDE0),
                Color(0xFF9B7EDE), Color(0xFF72D6A0), Color(0xFFFF8C42)
            )
            for (i in 0 until 12) {
                val angle = Math.toRadians(i * 30.0 - 90.0)
                val drift = kotlin.math.sin(balloonFloat * Math.PI * 2.0 + i * 0.72).toFloat()
                val radius = r * (1.20f + (i % 3) * 0.055f)
                val x = cx + kotlin.math.cos(angle).toFloat() * radius + drift * 3.5.dp.toPx()
                val y = cy + kotlin.math.sin(angle).toFloat() * radius + drift * 4.5.dp.toPx()
                val balloonWidth = (8.5f + (i % 3) * 1.7f).dp.toPx()
                val balloonHeight = balloonWidth * 1.28f
                val color = balloonColors[i % balloonColors.size]
                drawOval(
                    brush = Brush.linearGradient(
                        listOf(Color.White.copy(alpha = 0.95f), color, color.copy(alpha = 0.82f)),
                        start = Offset(x - balloonWidth / 2f, y - balloonHeight / 2f),
                        end = Offset(x + balloonWidth / 2f, y + balloonHeight / 2f)
                    ),
                    topLeft = Offset(x - balloonWidth / 2f, y - balloonHeight / 2f),
                    size = androidx.compose.ui.geometry.Size(balloonWidth, balloonHeight)
                )
                drawOval(
                    Color.White.copy(alpha = 0.72f),
                    topLeft = Offset(x - balloonWidth * 0.22f, y - balloonHeight * 0.30f),
                    size = androidx.compose.ui.geometry.Size(balloonWidth * 0.16f, balloonHeight * 0.32f)
                )
                val knot = Path().apply {
                    moveTo(x - 2.dp.toPx(), y + balloonHeight * 0.43f)
                    lineTo(x + 2.dp.toPx(), y + balloonHeight * 0.43f)
                    lineTo(x, y + balloonHeight * 0.58f)
                    close()
                }
                drawPath(knot, color)
                val string = Path().apply {
                    moveTo(x, y + balloonHeight * 0.58f)
                    cubicTo(x + drift * 2.dp.toPx(), y + balloonHeight * 0.82f,
                        x - drift * 2.dp.toPx(), y + balloonHeight * 1.05f,
                        x + drift * 1.5.dp.toPx(), y + balloonHeight * 1.24f)
                }
                drawPath(string, Color.White.copy(alpha = 0.82f), style = Stroke(0.85.dp.toPx()))
            }
        }
        Box(Modifier.align(Alignment.BottomCenter).padding(horizontal=8.dp).fillMaxWidth(.72f).height(25.dp)
            .background(Brush.horizontalGradient(listOf(Color(0xFF4AAFE8),Color(0xFFDDF6FF),Color(0xFF5BBCEB))),RoundedCornerShape(7.dp))
            .border(1.dp,Color.White.copy(alpha=.9f*shimmer),RoundedCornerShape(7.dp)),contentAlignment=Alignment.Center) {
            Text("2027",color=Color(0xFFF8FCFF),fontWeight=FontWeight.Black,style=MaterialTheme.typography.labelLarge,letterSpacing=3.sp)
        }
    }
}

@Composable
fun VipShiningNameText(
    text: String,
    vipLevel: Long,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    textAlign: TextAlign? = null,
    whiteBaseVipShimmer: Boolean = false,
    shimmerDurationMillis: Int = 1900
) {
    if (vipLevel > 0L) {
        val displayVipLevel = vipLevel.coerceIn(1L, 10L)
        val tier = VibeCatalogDefaults.vipTiers.firstOrNull { it.level == displayVipLevel.toInt() }
        val tierColor = tier?.let { Color(it.badgeColorHex) } ?: VibeViolet
        val shimmer = rememberInfiniteTransition(label = "vip_name_tier_shimmer")
        val shimmerOffset by shimmer.animateFloat(
            initialValue = -260f,
            targetValue = 260f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = shimmerDurationMillis.coerceAtLeast(1), easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "vip_name_shimmer_offset"
        )
        val tierShimmerBrush = Brush.linearGradient(
            colors = if (whiteBaseVipShimmer) {
                listOf(
                    Color.White,
                    tierColor.copy(alpha = 0.55f),
                    tierColor,
                    Color.White,
                    tierColor.copy(alpha = 0.72f),
                    Color.White
                )
            } else {
                listOf(
                    tierColor.copy(alpha = 0.62f),
                    tierColor,
                    Color.White.copy(alpha = 0.96f),
                    tierColor.copy(alpha = 0.78f),
                    tierColor
                )
            },
            start = Offset(shimmerOffset, 0f),
            end = Offset(shimmerOffset + 260f, 90f)
        )
        Text(
            text = text,
            modifier = modifier,
            style = style.copy(brush = tierShimmerBrush),
            maxLines = maxLines,
            overflow = overflow,
            textAlign = textAlign
        )
    } else {
        Text(
            text = text,
            modifier = modifier,
            style = style,
            maxLines = maxLines,
            overflow = overflow,
            textAlign = textAlign
        )
    }
}

private val vipRoyalPalette = listOf(
    Color(0xFF3CCFCF), Color(0xFFE84D91), Color(0xFF43B581), Color(0xFFFF9A3C),
    Color(0xFFFFC247), Color(0xFF7955D9), Color(0xFFB64DE3), Color(0xFF4AA7E8),
    Color(0xFFD64B58), Color(0xFF8A5AE8)
)

private fun vipTierLabel(level: Long): String = "VIP $level"

private fun vipTierColor(level: Long): Color =
    VibeCatalogDefaults.vipTiers.firstOrNull { it.level == level.toInt() }
        ?.let { Color(it.badgeColorHex) }
        ?: vipRoyalPalette[(level.coerceIn(1L, 10L) - 1L).toInt()]

@Composable
fun VipBadgePill(vipLevel: Long, modifier: Modifier = Modifier, compact: Boolean = false) {
    val level = vipLevel.coerceIn(0L, 10L)
    if (level <= 0L) return
    val accent = vipTierColor(level)
    val deep = Color(0xFF211331)
    val badgeGradient = Brush.horizontalGradient(listOf(deep, accent.copy(alpha = 0.88f), deep))
    val borderGradient = Brush.horizontalGradient(listOf(Color(0xFFFFF0B8), accent, Color(0xFFFFD66B)))
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(if (compact) 10.dp else 14.dp),
        color = Color.Transparent,
        border = BorderStroke(if (compact) 1.5.dp else 2.dp, borderGradient)
    ) {
        Row(
            modifier = Modifier.background(badgeGradient).padding(
                horizontal = if (compact) 7.dp else 11.dp,
                vertical = if (compact) 3.dp else 6.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
        ) {
            Icon(Icons.Filled.Star, null, tint = Color(0xFFFFE6A0),
                modifier = Modifier.size(if (compact) 12.dp else 16.dp))
            Text(vipTierLabel(level),
                style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelLarge,
                color = Color.White, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
fun Modifier.premiumShimmer(): Modifier {
    val transition = rememberInfiniteTransition(label = "premium-badge-shimmer")
    val shift by transition.animateFloat(
        initialValue = -0.9f,
        targetValue = 1.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "premium-shimmer-shift"
    )
    return this.graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen).drawWithContent {
        drawContent()
        val startX = size.width * shift
        // Keep the highlight inside the rendered content's alpha mask.
        // SrcAtop prevents a rectangular shimmer tile over transparent PNG pixels.
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.White.copy(alpha = 0.52f),
                    Color(0xFFFFE9A8).copy(alpha = 0.34f),
                    Color.Transparent
                ),
                start = Offset(startX, 0f),
                end = Offset(startX + size.width * 0.62f, size.height)
            ),
            blendMode = BlendMode.SrcAtop
        )
    }
}

@Composable
fun VipBadgeArtwork(vipLevel: Int, modifier: Modifier = Modifier) {
    val level = vipLevel.coerceIn(1, 10)
    val badgeRes = when (level) {
        1 -> R.drawable.vip1mostnew
        2 -> R.drawable.vip2mostnew
        3 -> R.drawable.vip3mostnew
        4 -> R.drawable.vip4mostnew
        5 -> R.drawable.vip5mostnew
        6 -> R.drawable.vip6mostnew
        7 -> R.drawable.vip7mostnew
        8 -> R.drawable.vip8mostnew
        9 -> R.drawable.vip9mostnew
        else -> R.drawable.vip10mostnew
    }
    val context = LocalContext.current
    // The supplied VIP artwork is JPEG, so its black canvas is baked into the
    // pixels. Key only neutral near-black pixels to alpha; preserve navy blues.
    val transparentBitmap = remember(context, badgeRes) {
        val decoded = BitmapFactory.decodeResource(context.resources, badgeRes)
        decoded?.copy(android.graphics.Bitmap.Config.ARGB_8888, true)?.also { bitmap ->
            val pixels = IntArray(bitmap.width * bitmap.height)
            bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
            for (index in pixels.indices) {
                val pixel = pixels[index]
                val red = android.graphics.Color.red(pixel)
                val green = android.graphics.Color.green(pixel)
                val blue = android.graphics.Color.blue(pixel)
                val darkest = minOf(red, green, blue)
                val brightest = maxOf(red, green, blue)
                val spread = brightest - darkest
                if (brightest <= 18 && spread <= 14) {
                    pixels[index] = android.graphics.Color.TRANSPARENT
                } else if (brightest <= 42 && spread <= 12) {
                    val fade = ((brightest - 18) / 24f).coerceIn(0f, 1f)
                    pixels[index] = android.graphics.Color.argb(
                        (android.graphics.Color.alpha(pixel) * fade).toInt(),
                        red, green, blue
                    )
                }
            }
            bitmap.setPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        }
    }
    if (transparentBitmap != null) {
        Image(
            bitmap = transparentBitmap.asImageBitmap(),
            contentDescription = "VIP $level badge",
            modifier = modifier,
            contentScale = ContentScale.Fit
        )
    } else {
        Image(
            painter = painterResource(badgeRes),
            contentDescription = "VIP $level badge",
            modifier = modifier,
            contentScale = ContentScale.Fit
        )
    }
}

@Composable
fun VipMiniBadge(vipLevel: Long, modifier: Modifier = Modifier) {
    VipBadgeArtwork(
        vipLevel = vipLevel.coerceIn(1L, 10L).toInt(),
        modifier = modifier.size(32.dp)
    )
}

@Composable
fun LevelBadge(level: Long, modifier: Modifier = Modifier) {
    // ID levels 1–21 each have a distinct badge palette; higher levels cycle safely.
    val palettes = listOf(
        listOf(Color(0xFFB8F4FF), Color(0xFF2878D8), Color(0xFFE9FFFF)),
        listOf(Color(0xFF8DEBD7), Color(0xFF167D78), Color(0xFFE1FFF7)),
        listOf(Color(0xFFC5B5FF), Color(0xFF5A43C8), Color(0xFFF2ECFF)),
        listOf(Color(0xFF9FE7FF), Color(0xFF2679B8), Color(0xFFEAFBFF)),
        listOf(Color(0xFF91B8FF), Color(0xFF3158B7), Color(0xFFEAF0FF)),
        listOf(Color(0xFFD0B5FF), Color(0xFF7545C8), Color(0xFFF7EDFF)),
        listOf(Color(0xFFFFE49A), Color(0xFFB47B1E), Color(0xFFFFF7D8)),
        listOf(Color(0xFFFFC77C), Color(0xFFB85A27), Color(0xFFFFE8C7)),
        listOf(Color(0xFFFFA98A), Color(0xFFB74444), Color(0xFFFFE4D8)),
        listOf(Color(0xFFFFD3A0), Color(0xFF9F673B), Color(0xFFFFF1DE)),
        listOf(Color(0xFFFFB879), Color(0xFF9D4E2D), Color(0xFFFFE2C9)),
        listOf(Color(0xFFFFD96D), Color(0xFF946515), Color(0xFFFFF4C2)),
        listOf(Color(0xFFDAB6FF), Color(0xFF7945B9), Color(0xFFF6E9FF)),
        listOf(Color(0xFFC5A0FF), Color(0xFF633BB1), Color(0xFFEFE4FF)),
        listOf(Color(0xFFE8A8FF), Color(0xFF963FAF), Color(0xFFFFE8FF)),
        listOf(Color(0xFFFFB8EA), Color(0xFF9A4EBB), Color(0xFFFFE8F8)),
        listOf(Color(0xFFBBA8FF), Color(0xFF5942BD), Color(0xFFEFEAFF)),
        listOf(Color(0xFFFFA8C9), Color(0xFFB33F76), Color(0xFFFFE5EF)),
        listOf(Color(0xFFB6F5FF), Color(0xFF3B94B8), Color(0xFFE8FDFF)),
        listOf(Color(0xFFFFE7A3), Color(0xFFA77A28), Color(0xFFFFF7DB)),
        listOf(Color(0xFFFFC6F1), Color(0xFF8549C4), Color(0xFFFFECFA))
    )
    val palette = palettes[(level - 1L).coerceAtLeast(0L).rem(palettes.size.toLong()).toInt()]
    val shape = when ((level - 1L).coerceAtLeast(0L).rem(3L).toInt()) {
        0 -> RoundedCornerShape(7.dp)
        1 -> RoundedCornerShape(50)
        else -> RoundedCornerShape(topStart = 3.dp, topEnd = 10.dp, bottomEnd = 3.dp, bottomStart = 10.dp)
    }
    Surface(
        modifier = modifier,
        shape = shape,
        color = palette[1].copy(alpha = 0.20f),
        border = BorderStroke(1.dp, Brush.linearGradient(listOf(palette[0], palette[1], palette[2])))
    ) {
        Box(
            modifier = Modifier
                .background(Brush.linearGradient(listOf(palette[0].copy(alpha = 0.34f), palette[1].copy(alpha = 0.18f))))
                .padding(horizontal = 7.dp, vertical = 3.dp)
        ) {
            Text(
                text = "Lv.$level",
                style = MaterialTheme.typography.labelSmall,
                color = palette[1],
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
fun BiologicalGenderBadge(
    gender: String,
    showGender: Boolean = true,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (!showGender) return
    val normalized = gender.trim().uppercase()
    val tint: Color
    val desc: String
    val genderIcon: ImageVector
    when (normalized) {
        "MALE" -> {
            genderIcon = Icons.Filled.Male
            tint = Color(0xFF2563EB)
            desc = "Male"
        }
        "FEMALE" -> {
            genderIcon = Icons.Filled.Female
            tint = Color(0xFFE84393)
            desc = "Female"
        }
        else -> return
    }
    if (compact) {
        Icon(
            imageVector = genderIcon,
            contentDescription = desc,
            tint = tint,
            modifier = modifier.size(19.dp).testTag("gender_badge_${normalized.lowercase()}")
        )
    } else {
        Surface(
            modifier = modifier.testTag("gender_badge_${normalized.lowercase()}"),
            shape = RoundedCornerShape(50),
            color = tint.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, tint.copy(alpha = 0.6f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(imageVector = genderIcon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
                Text(desc, style = MaterialTheme.typography.labelSmall, color = tint, fontWeight = FontWeight.Bold)
            }
        }
    }
}


@Composable
fun RoomCoverImage(
    roomId: String,
    coverUrl: String,
    fallbackCoverKey: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current
    val isFirestoreCover = coverUrl.startsWith("firestore-room-cover://")
    val bitmap by produceState<android.graphics.Bitmap?>(initialValue = null, roomId, coverUrl) {
        value = null
        if (isFirestoreCover) {
            value = withContext(Dispatchers.IO) {
                runCatching {
                    val databaseId = context.getString(R.string.firestore_database_id)
                    val snapshot = FirebaseFirestore.getInstance(databaseId)
                        .collection("rooms").document(roomId)
                        .collection("cover").document("image").get().await()
                    val encoded = snapshot.getString("data") ?: return@runCatching null
                    val bytes = Base64.decode(encoded, Base64.DEFAULT)
                    android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                }.getOrNull()
            }
        }
    }
    when {
        isFirestoreCover && bitmap != null -> Image(
            bitmap = bitmap!!.asImageBitmap(),
            contentDescription = "Room cover",
            modifier = modifier,
            contentScale = contentScale
        )
        isFirestoreCover -> Image(
            painter = painterResource(id = coverDrawableRes(fallbackCoverKey)),
            contentDescription = "Room cover",
            modifier = modifier,
            contentScale = contentScale
        )
        coverUrl.isNotBlank() -> AsyncImage(
            model = coverUrl,
            contentDescription = "Room cover",
            modifier = modifier,
            contentScale = contentScale
        )
        else -> Image(
            painter = painterResource(id = coverDrawableRes(fallbackCoverKey)),
            contentDescription = "Room cover",
            modifier = modifier,
            contentScale = contentScale
        )
    }
}


@Composable
fun RoomAvatarImage(
    roomId: String,
    avatarUrl: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current
    val isFirestoreAvatar = avatarUrl.startsWith("firestore-room-avatar://")
    val bitmap by produceState<android.graphics.Bitmap?>(initialValue = null, roomId, avatarUrl) {
        value = null
        if (isFirestoreAvatar) {
            value = withContext(Dispatchers.IO) {
                runCatching {
                    val databaseId = context.getString(R.string.firestore_database_id)
                    val snapshot = FirebaseFirestore.getInstance(databaseId)
                        .collection("rooms").document(roomId)
                        .collection("room_avatar").document("image").get().await()
                    val encoded = snapshot.getString("data") ?: return@runCatching null
                    val bytes = Base64.decode(encoded, Base64.DEFAULT)
                    android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                }.getOrNull()
            }
        }
    }
    when {
        isFirestoreAvatar && bitmap != null -> Image(bitmap = bitmap!!.asImageBitmap(), contentDescription = "Room avatar", modifier = modifier, contentScale = contentScale)
        isFirestoreAvatar -> Box(modifier = modifier.background(Brush.horizontalGradient(listOf(Color(0xFFE5DDF5), Color(0xFFF6DCE8)))), contentAlignment = Alignment.Center) { Text("🎙️") }
        avatarUrl.isNotBlank() -> AsyncImage(model = avatarUrl, contentDescription = "Room avatar", modifier = modifier, contentScale = contentScale)
        else -> Box(modifier = modifier.background(Brush.horizontalGradient(listOf(Color(0xFFE5DDF5), Color(0xFFF6DCE8)))), contentAlignment = Alignment.Center) { Text("🎙️") }
    }
}

@Composable
fun VoiceRoomCard(
    room: VoiceRoom,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isLiveHot: Boolean = false,
    showAnnouncement: Boolean = true
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("room_card_${room.id}"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (room.featured) VibeGold.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
        )
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
            ) {
                RoomCoverImage(
                    roomId = room.id,
                    coverUrl = room.coverUrl,
                    fallbackCoverKey = when {
                        room.coverUrl.isNotBlank() -> room.coverKey
                        room.category.equals("Music", true) -> "reference_music"
                        room.category.equals("Gaming", true) -> "reference_gaming"
                        room.category.equals("Chill", true) -> "reference_lofi"
                        room.category.equals("Chat", true) -> "reference_city"
                        else -> room.coverKey
                    },
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.15f),
                                    Color.Black.copy(alpha = 0.72f)
                                )
                            )
                        )
                )

                if (isLiveHot) {
                    Surface(
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFEF4444).copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, Color(0xFFFF9A82))
                    ) {
                        Text(
                            text = "LIVE",
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
                if (room.status.equals("LIVE", ignoreCase = true)) {
                    Surface(
                        modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = Color.Black.copy(alpha = 0.76f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Canvas(modifier = Modifier.size(15.dp)) {
                                val iconColor = VibeCyan
                                val unit = size.minDimension
                                drawCircle(iconColor, radius = unit * 0.13f, center = Offset(unit * 0.5f, unit * 0.25f))
                                drawCircle(iconColor, radius = unit * 0.105f, center = Offset(unit * 0.19f, unit * 0.39f))
                                drawCircle(iconColor, radius = unit * 0.105f, center = Offset(unit * 0.81f, unit * 0.39f))
                                drawArc(iconColor, 195f, 150f, false, topLeft = Offset(unit * 0.28f, unit * 0.43f), size = androidx.compose.ui.geometry.Size(unit * 0.44f, unit * 0.43f), style = Stroke(width = unit * 0.11f))
                                drawArc(iconColor, 195f, 145f, false, topLeft = Offset(0f, unit * 0.57f), size = androidx.compose.ui.geometry.Size(unit * 0.39f, unit * 0.32f), style = Stroke(width = unit * 0.09f))
                                drawArc(iconColor, 200f, 145f, false, topLeft = Offset(unit * 0.61f, unit * 0.57f), size = androidx.compose.ui.geometry.Size(unit * 0.39f, unit * 0.32f), style = Stroke(width = unit * 0.09f))
                            }
                            Text(
                                text = "${room.listenerCount + room.activeSpeakersCount}",
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Top Row: Category + Lock/Featured Badges
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = VibeViolet.copy(alpha = 0.85f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.GraphicEq,
                                contentDescription = null,
                                tint = VibeCyan,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = room.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (room.featured) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = VibeGold.copy(alpha = 0.9f)
                            ) {
                                Text(
                                    text = "HOT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.Black,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                        if (room.hasPassword) {
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.6f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Password,
                                    contentDescription = "Password protected",
                                    tint = VibeGold,
                                    modifier = Modifier
                                        .padding(5.dp)
                                        .size(14.dp)
                                )
                            }
                        } else if (room.locked) {
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.6f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = "Room locked",
                                    tint = VibePink,
                                    modifier = Modifier
                                        .padding(5.dp)
                                        .size(14.dp)
                                )
                            }
                        }
                    }
                }

                // Bottom Overlay: Title
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp)
                ) {
                    Text(
                        text = room.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (showAnnouncement && room.announcement.isNotBlank()) {
                        Text(
                            text = room.announcement,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.8f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    VibeAvatar(
                        avatarUrl = room.hostAvatarUrl,
                        username = room.hostName,
                        size = 28.dp
                    )
                    Text(
                        text = room.hostName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF242033),
                    border = BorderStroke(1.dp, VibeCyan.copy(alpha = 0.28f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = if (isLiveHot) "${room.listenerCount} viewers" else "${room.activeSpeakersCount.coerceIn(0L, 8L)}/8 Seats Filled",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        Box(
                            modifier = Modifier
                                .width(42.dp)
                                .height(3.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFF4A4655))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(room.activeSpeakersCount.coerceIn(0L, 8L).toFloat() / 8f)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(VibeCyan)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun createRoyalGardenChime(context: Context): File {
    val sampleRate = 22050
    val durationSeconds = 3.8
    val sampleCount = (sampleRate * durationSeconds).toInt()
    val pcm = ByteArray(sampleCount * 2)
    val notes = doubleArrayOf(523.25, 659.25, 783.99, 1046.50, 783.99, 1046.50)
    for (i in 0 until sampleCount) {
        val t = i.toDouble() / sampleRate
        var sample = 0.0
        notes.forEachIndexed { index, frequency ->
            val start = index * 0.48
            val local = t - start
            if (local >= 0.0 && local < 1.05) {
                val attack = (local / 0.025).coerceIn(0.0, 1.0)
                val decay = kotlin.math.exp(-local * 2.8)
                val envelope = attack * decay
                val phase = 2.0 * Math.PI * frequency * local
                val bell = kotlin.math.sin(phase) +
                    0.42 * kotlin.math.sin(phase * 2.01) +
                    0.18 * kotlin.math.sin(phase * 3.92)
                sample += bell * envelope * 0.22
            }
        }
        // A soft airy shimmer underneath the chimes gives it a lush, magical feel.
        val fade = (1.0 - t / durationSeconds).coerceIn(0.0, 1.0)
        val shimmer = kotlin.math.sin(2.0 * Math.PI * 1568.0 * t) *
            kotlin.math.sin(2.0 * Math.PI * 0.7 * t) * 0.025 * fade
        val value = ((sample + shimmer).coerceIn(-0.92, 0.92) * 32767.0).toInt()
        pcm[i * 2] = (value and 0xff).toByte()
        pcm[i * 2 + 1] = ((value shr 8) and 0xff).toByte()
    }
    val file = File(context.cacheDir, "royal-garden-chime.wav")
    FileOutputStream(file).use { out ->
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        header.put("RIFF".toByteArray(Charsets.US_ASCII))
        header.putInt(36 + pcm.size)
        header.put("WAVE".toByteArray(Charsets.US_ASCII))
        header.put("fmt ".toByteArray(Charsets.US_ASCII))
        header.putInt(16); header.putShort(1); header.putShort(1)
        header.putInt(sampleRate); header.putInt(sampleRate * 2)
        header.putShort(2); header.putShort(16)
        header.put("data".toByteArray(Charsets.US_ASCII)); header.putInt(pcm.size)
        out.write(header.array()); out.write(pcm)
    }
    return file
}

private fun giftGifSourceUrl(giftId: String): String? = when (giftId) {
    "gift_royal_garden" -> "https://raw.githubusercontent.com/sumanrajj213321/Luna/main/gift-assets/royal_garden.gif"
    else -> null
}

private const val SAKURA_MOON_ANIMATION_URL = "https://raw.githubusercontent.com/sumanrajj213321/Luna/main/gift-assets/sakura_moon_sorceress_alpha_hq.webp"
private const val BLUE_SAKURA_KISS_ANIMATION_URL = "https://raw.githubusercontent.com/sumanrajj213321/Luna/main/gift-assets/blue_sakura_kiss_v2_alpha.webp"
private const val BLUE_SAKURA_KISS_POSTER_URL = "https://raw.githubusercontent.com/sumanrajj213321/Luna/main/gift-assets/blue_sakura_kiss_poster.png"
private const val BLUE_SAKURA_KISS_AUDIO_URL = "https://raw.githubusercontent.com/sumanrajj213321/Luna/main/gift-assets/blue_sakura_kiss_v2_sound.mp3"
private const val SAKURA_MOON_POSTER_URL = "https://raw.githubusercontent.com/sumanrajj213321/Luna/main/gift-assets/sakura_moon_sorceress_poster.png"
private const val SAKURA_MOON_AUDIO_URL = "https://raw.githubusercontent.com/sumanrajj213321/Luna/main/gift-assets/sakura_moon_sorceress_sound.mp3"
private const val ROYAL_ROMANCE_ANIMATION_URL = "https://raw.githubusercontent.com/sumanrajj213321/Luna/main/gift-assets/royal_romance_alpha.webp"
private const val ROYAL_ROMANCE_POSTER_URL = "https://raw.githubusercontent.com/sumanrajj213321/Luna/main/gift-assets/royal_romance_poster.png"
private const val ROYAL_ROMANCE_AUDIO_URL = "https://raw.githubusercontent.com/sumanrajj213321/Luna/main/gift-assets/royal_romance_sound.mp3"
private const val NEON_CAR_ANIMATION_URL = "https://raw.githubusercontent.com/sumanrajj213321/Luna/main/gift-assets/neon_car_transparent.webp"
private const val NEON_CAR_POSTER_URL = "https://raw.githubusercontent.com/sumanrajj213321/Luna/main/gift-assets/neon_car_poster.png"
private const val NEON_CAR_AUDIO_URL = "https://raw.githubusercontent.com/sumanrajj213321/Luna/main/gift-assets/neon_car_sound.mp3"
private const val OCEAN_MERMAID_ANIMATION_URL = "https://raw.githubusercontent.com/sumanrajj213321/Luna/main/gift-assets/mermaid_transparent_upload.webp"
private const val OCEAN_MERMAID_POSTER_URL = "https://raw.githubusercontent.com/sumanrajj213321/Luna/main/gift-assets/mermaid_transparent_poster_medium.png"
private const val OCEAN_MERMAID_AUDIO_URL = "https://raw.githubusercontent.com/sumanrajj213321/Luna/main/gift-assets/mermaid_sound.mp3"
private const val ETERNAL_TRINITY_ANIMATION_URL = "https://raw.githubusercontent.com/sumanrajj213321/Luna/main/gift-assets/eternal_trinity_transparentt%20%282%29.webm"
private const val ETERNAL_TRINITY_POSTER_URL = "https://raw.githubusercontent.com/sumanrajj213321/Luna/main/gift-assets/eterna_trinity_poster.png"
private const val ETERNAL_TRINITY_AUDIO_URL = "https://raw.githubusercontent.com/sumanrajj213321/Luna/main/gift-assets/eternal_trinity_sound.mp3"
private const val ROYAL_CRUISE_ANIMATION_URL = "https://raw.githubusercontent.com/sumanrajj213321/Luna/main/gift-assets/royal_cruise_alpha_hq-1.webp"
private const val ROYAL_CRUISE_POSTER_URL = "https://raw.githubusercontent.com/sumanrajj213321/Luna/main/gift-assets/royal_cruise_poster.png"
private const val ROYAL_CRUISE_AUDIO_URL = "https://raw.githubusercontent.com/sumanrajj213321/Luna/main/gift-assets/royal_cruise_sound.mp3"

private fun giftWebpAnimationUrl(giftId: String): String? = when (giftId) {
    "gift_neon_car" -> NEON_CAR_ANIMATION_URL
    "gift_ocean_mermaid" -> OCEAN_MERMAID_ANIMATION_URL
    "gift_royal_cruise" -> ROYAL_CRUISE_ANIMATION_URL
    else -> null
}

private fun giftWebpPosterUrl(giftId: String): String? = when (giftId) {
    "gift_neon_car" -> NEON_CAR_POSTER_URL
    "gift_ocean_mermaid" -> OCEAN_MERMAID_POSTER_URL
    else -> null
}

private fun giftWebpAudioUrl(giftId: String): String? = when (giftId) {
    "gift_neon_car" -> NEON_CAR_AUDIO_URL
    "gift_ocean_mermaid" -> OCEAN_MERMAID_AUDIO_URL
    "gift_royal_cruise" -> ROYAL_CRUISE_AUDIO_URL
    else -> null
}

private fun giftVideoSourceUrl(giftId: String): String? = when (giftId) {
    "gift_eternal_trinity" -> "https://raw.githubusercontent.com/sumanrajj213321/Luna/main/gift-assets/eternal_trinity_transparentt%20%282%29.webm"
    "gift_sunset_love" -> "https://raw.githubusercontent.com/sumanrajj213321/Luna/main/gift-assets/sunset_love_gift.mp4"
    "gift_royal_vows" -> "https://raw.githubusercontent.com/sumanrajj213321/Luna/main/gift-assets/From%20Klickpin.com-%20Discover%20Simple%20family%20dinner%20ideas%20that%20are%20trending%20right%20now%20across%20Pinterest%20boards%20for%20ideas%20worth%20saving%20right%20now-pin-id%20%28online-video-cutter.com%29.mp4"
    "gift_enchanted_heart" -> "https://raw.githubusercontent.com/sumanrajj213321/Luna/main/gift-assets/enchanted_heart_gift.mp4"
    "gift_sunlit_dream" -> "https://raw.githubusercontent.com/sumanrajj213321/Luna/main/From%20Klickpin.com-%20Save%20Modern%20weekend%20getaway%20inspiration%20that%20make%20your%20next%20project%20look%20polished%20and%20expensive%20for%20your%20next%20inspiration%20board%20%28online-video-cutter.com%29.mp4"
    "gift_prism_muse" -> "https://raw.githubusercontent.com/sumanrajj213321/Luna/main/From%20Klickpin.com-%20Try%20this%20cozy%20easy%20makeup%20roundup%20that%20make%20everything%20look%20instantly%20polished%20with%20smart%20steps%20cute%20details%20and%20cozy%20vibes%20and.mp4"
    else -> null
}

@Composable
fun PreloadGiftVideo(gift: GiftCatalogItem?) {
    val context = LocalContext.current
    LaunchedEffect(gift?.id) {
        val activeGift = gift ?: return@LaunchedEffect
        if (activeGift.id == "gift_sakura_moon") {
            cacheGiftAsset(context, activeGift.id, "webp", SAKURA_MOON_ANIMATION_URL)
            cacheGiftAsset(context, activeGift.id, "mp3", SAKURA_MOON_AUDIO_URL)
            return@LaunchedEffect
        }
        if (activeGift.id == "gift_blue_sakura_kiss") {
            cacheGiftAsset(context, activeGift.id, "webp", BLUE_SAKURA_KISS_ANIMATION_URL)
            cacheGiftAsset(context, activeGift.id, "mp3", BLUE_SAKURA_KISS_AUDIO_URL)
            return@LaunchedEffect
        }
        if (activeGift.id == "gift_royal_romance") {
            cacheGiftAsset(context, activeGift.id, "webp", ROYAL_ROMANCE_ANIMATION_URL)
            cacheGiftAsset(context, activeGift.id, "mp3", ROYAL_ROMANCE_AUDIO_URL)
            return@LaunchedEffect
        }
        if (activeGift.id == "gift_royal_cruise") {
            cacheGiftAsset(context, activeGift.id, "webp", ROYAL_CRUISE_ANIMATION_URL)
            cacheGiftAsset(context, activeGift.id, "mp3", ROYAL_CRUISE_AUDIO_URL)
            return@LaunchedEffect
        }
        if (activeGift.id == "gift_eternal_trinity") {
            cacheGiftAsset(context, activeGift.id, "mp3", ETERNAL_TRINITY_AUDIO_URL)
            cacheGiftVideo(context, activeGift.id, ETERNAL_TRINITY_ANIMATION_URL)
            return@LaunchedEffect
        }
        val webpUrl = giftWebpAnimationUrl(activeGift.id)
        val audioUrl = giftWebpAudioUrl(activeGift.id)
        if (webpUrl != null && audioUrl != null) {
            cacheGiftAsset(context, activeGift.id, "webp", webpUrl)
            cacheGiftAsset(context, activeGift.id, "mp3", audioUrl)
            return@LaunchedEffect
        }
        val sourceUrl = giftVideoSourceUrl(activeGift.id) ?: return@LaunchedEffect
        // Begin downloading the selected gift while the user is reviewing it,
        // so its MP4 (including original audio) is ready before Send is tapped.
        cacheGiftVideo(context, activeGift.id, sourceUrl)
    }
}

private suspend fun cacheGiftAsset(context: Context, giftId: String, extension: String, sourceUrl: String): File? =
    withContext(Dispatchers.IO) {
        val cacheFile = File(context.cacheDir, "gift-$giftId.$extension")
        if (cacheFile.exists() && cacheFile.length() > 0L) return@withContext cacheFile
        runCatching {
            val tempFile = File(context.cacheDir, "gift-$giftId.$extension.tmp")
            val connection = java.net.URL(sourceUrl).openConnection().apply {
                connectTimeout = 12_000
                readTimeout = 30_000
                useCaches = true
            }
            connection.getInputStream().use { input ->
                tempFile.outputStream().use { output -> input.copyTo(output) }
            }
            if (tempFile.length() > 0L) {
                if (cacheFile.exists()) cacheFile.delete()
                if (tempFile.renameTo(cacheFile)) cacheFile else null
            } else {
                tempFile.delete()
                null
            }
        }.getOrNull()
    }

private suspend fun cacheGiftVideo(context: Context, giftId: String, sourceUrl: String): java.io.File? =
    withContext(Dispatchers.IO) {
        val extension = if (sourceUrl.substringBefore("?").endsWith(".webm", ignoreCase = true)) "webm" else "mp4"
        val cacheFile = java.io.File(context.cacheDir, "gift-video-$giftId.$extension")
        if (cacheFile.exists() && cacheFile.length() > 0L) return@withContext cacheFile
        runCatching {
            val tempFile = java.io.File(context.cacheDir, "gift-video-$giftId.tmp")
            val connection = java.net.URL(sourceUrl).openConnection().apply {
                connectTimeout = 12_000
                readTimeout = 30_000
                useCaches = true
            }
            connection.getInputStream().use { input ->
                tempFile.outputStream().use { output -> input.copyTo(output) }
            }
            if (tempFile.length() > 0L) {
                if (cacheFile.exists()) cacheFile.delete()
                if (tempFile.renameTo(cacheFile)) cacheFile else null
            } else {
                tempFile.delete()
                null
            }
        }.getOrNull()
    }

@Composable
fun GiftCatalogArtwork(gift: GiftCatalogItem, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    if (gift.id == "gift_sakura_moon" || gift.id == "gift_blue_sakura_kiss" || gift.id == "gift_royal_romance" ||
        gift.id == "gift_neon_car" || gift.id == "gift_ocean_mermaid" || gift.id == "gift_eternal_trinity" ||
        gift.id == "gift_royal_cruise") {
        val posterUrl = when (gift.id) {
            "gift_sakura_moon" -> SAKURA_MOON_POSTER_URL
            "gift_blue_sakura_kiss" -> BLUE_SAKURA_KISS_POSTER_URL
            "gift_royal_romance" -> ROYAL_ROMANCE_POSTER_URL
            "gift_eternal_trinity" -> ETERNAL_TRINITY_POSTER_URL
            "gift_royal_cruise" -> ROYAL_CRUISE_POSTER_URL
            else -> giftWebpPosterUrl(gift.id)
        }
        AsyncImage(
            model = posterUrl,
            contentDescription = gift.name,
            modifier = modifier,
            contentScale = ContentScale.Fit
        )
        return
    }
    val videoGiftThumbnail by produceState<android.graphics.Bitmap?>(initialValue = null, gift.id, context) {
        val sourceUrl = giftVideoSourceUrl(gift.id)
        value = if (sourceUrl == null) null else {
            val cachedFile = cacheGiftVideo(context, gift.id, sourceUrl)
            if (gift.id in setOf("gift_sunset_love", "gift_royal_vows", "gift_enchanted_heart", "gift_sunlit_dream", "gift_prism_muse") && cachedFile != null) {
                withContext(Dispatchers.IO) {
                    runCatching {
                        MediaMetadataRetriever().let { retriever ->
                            try {
                                retriever.setDataSource(cachedFile.absolutePath)
                                retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                                    ?: retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                            } finally {
                                retriever.release()
                            }
                        }
                    }.getOrNull()
                }
            } else null
        }
    }
    if (gift.id in setOf("gift_sunset_love", "gift_royal_vows", "gift_enchanted_heart", "gift_sunlit_dream", "gift_prism_muse") && videoGiftThumbnail != null) {
        Image(
            bitmap = videoGiftThumbnail!!.asImageBitmap(),
            contentDescription = gift.name,
            modifier = modifier.clip(RoundedCornerShape(12.dp)),
            contentScale = ContentScale.Crop
        )
        return
    }
    val staticGiftAssetUrl = when (gift.id) {
        "gift_fish" -> "fish.png"
        "gift_royal_cat" -> "royal_cat.png"
        "gift_coca_cola" -> "coca_cola.png"
        "gift_sakura" -> "sakura.png"
        "gift_rose" -> "rose.png"
        "gift_teddy" -> "teddy.png"
        "gift_love_wheel" -> "love_wheel.png"
        "gift_bunny" -> "bunny.png"
        "gift_rose_bouquet" -> "rose_bouquet.png"
        "gift_kiss" -> "kiss.png"
        "gift_love_hug" -> "love_hug.png"
        "gift_golden_mic" -> "golden_mic.png"
        "gift_chocolate" -> "chocolate.png"
        "gift_icecream" -> "icecream.png"
        "gift_diamond_heels" -> "diamond_heels.png"
        "gift_diamond_ring" -> "diamond_ring.png"
        "gift_lipstick" -> "lipstick.png"
        "gift_perfume" -> "perfume.png"
        "gift_love_letter" -> "love_letter.png"
        "gift_new_year" -> "new_year.png"
        "gift_hearts" -> "hearts.png"
        "gift_sakura_moon" -> "sakura_moon_sorceress_poster.png"
        "gift_blue_sakura_kiss" -> "blue_sakura_kiss_poster.png"
        "gift_royal_romance" -> "royal_romance_poster.png"
        "gift_neon_car" -> "neon_car_poster.png"
        "gift_ocean_mermaid" -> "mermaid_transparent_poster_medium.png"
        "gift_eternal_trinity" -> "eterna_trinity_poster.png"
        "gift_royal_cruise" -> "royal_cruise_poster.png"
        else -> null
    }?.let { "https://raw.githubusercontent.com/sumanrajj213321/Luna/main/gift-assets/$it" }
    if (staticGiftAssetUrl != null) {
        AsyncImage(
            model = staticGiftAssetUrl,
            contentDescription = gift.name,
            modifier = modifier,
            contentScale = ContentScale.Fit
        )
        return
    }
    if (gift.id == "gift_royal_garden") {
        Image(
            painter = painterResource(R.drawable.royal_garden_thumbnail),
            contentDescription = gift.name,
            modifier = modifier.clip(RoundedCornerShape(10.dp)),
            contentScale = ContentScale.Fit
        )
        return
    }
    if (gift.id == "gift_kiss_you") {
        // Static poster is generated from the fullest-reveal frame of the exact GIF.
        Image(
            painter = painterResource(R.drawable.kiss_you_thumbnail),
            contentDescription = gift.name,
            modifier = modifier.clip(RoundedCornerShape(10.dp)),
            contentScale = ContentScale.Fit
        )
        return
    }
    // Distinct premium palettes keep every gift recognizable in the catalog.
    val colors = when (gift.id) {
        "gift_lollipop" -> listOf(Color(0xFFFF82B8), Color(0xFF8E2B78))
        "gift_red_rose", "gift_rose" -> listOf(Color(0xFFFF647F), Color(0xFF6E183D))
        "gift_teddy_bear" -> listOf(Color(0xFFE9B77D), Color(0xFF75452F))
        "gift_kiss_you" -> listOf(Color(0xFFFF78AE), Color(0xFF7C235B))
        "gift_ice_cream" -> listOf(Color(0xFFFFC2E2), Color(0xFF8A5AC2))
        "gift_rose_bouquet", "gift_bouquet" -> listOf(Color(0xFFFFA6C8), Color(0xFF7D315F))
        "gift_diamond_ring" -> listOf(Color(0xFFB9F5FF), Color(0xFF315D9C))
        "gift_neon_beat" -> listOf(Color(0xFFB37BFF), Color(0xFF321B78))
        "gift_crystal_wolf" -> listOf(Color(0xFF76F0FF), Color(0xFF174C78))
        "gift_royal_phoenix" -> listOf(Color(0xFFFFD36D), Color(0xFF9C351F))
        "gift_moonlight_yacht" -> listOf(Color(0xFF83E8F4), Color(0xFF173D68))
        "gift_galaxy_crown" -> listOf(Color(0xFFFFD879), Color(0xFF552B91))
        "gift_dragon_flight" -> listOf(Color(0xFFB99AFF), Color(0xFF34206F))
        "gift_ocean_palace" -> listOf(Color(0xFF72F2E9), Color(0xFF14528B))
        "gift_sunset_love" -> listOf(Color(0xFFFFB36B), Color(0xFF9D3D72))
        "gift_royal_vows", "gift_royal_garden" -> listOf(Color(0xFFFFD76A), Color(0xFF8B1E3F))
        "gift_prism_muse" -> listOf(Color(0xFFE0A7FF), Color(0xFF5137A8))
        "gift_royal_ride" -> listOf(Color(0xFFFFD76A), Color(0xFF173B45))
        "gift_couple_kiss", "gift_love_promise", "gift_moonlight_dance" -> listOf(Color(0xFFFF8DBB), Color(0xFF713A91))
        "gift_crystal_wave", "gift_diamond_rain" -> listOf(Color(0xFF37D9E8), Color(0xFF2450A4))
        "gift_vibe_universe" -> listOf(Color(0xFF9B70F5), Color(0xFF22215D))
        else -> listOf(Color(0xFF42D5C7), Color(0xFF3153A5))
    }
    // Gift catalogue artwork stays still; only the send overlay animates.
    val giftPulse = 1f
    val giftTilt = 0f
    Box(modifier = modifier.clip(RoundedCornerShape(12.dp)).background(Brush.linearGradient(colors))) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val c = Offset(size.width * 0.5f, size.height * 0.48f)
        val u = size.minDimension * 0.22f
        val white = Color.White
        val gold = Color(0xFFFFE6A3)
        drawCircle(colors.first().copy(alpha = 0.12f + (giftPulse - 0.94f) * 0.35f), u * 2.05f * giftPulse, c, style = Stroke(2.dp.toPx()))
        rotate(giftTilt, pivot = c) {
        fun diamond(x: Float, y: Float, r: Float, color: Color) {
            val p = Path().apply { moveTo(x,y-r); lineTo(x+r*0.72f,y); lineTo(x,y+r); lineTo(x-r*0.72f,y); close() }
            drawPath(p,color); drawLine(white,Offset(x,y-r),Offset(x,y+r),1.2.dp.toPx())
        }
        when (gift.id) {
            "gift_lollipop" -> {
                drawLine(Color(0xFFFFE8C7), Offset(c.x, c.y + u * 0.25f), Offset(c.x + u * 0.18f, c.y + u * 1.65f), u * 0.22f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                drawCircle(Color(0xFFFF4F9A), u * 0.9f, Offset(c.x, c.y - u * 0.45f))
                drawCircle(Color(0xFFFFC8E1), u * 0.62f, Offset(c.x - u * 0.12f, c.y - u * 0.58f), style = Stroke(u * 0.12f))
                drawCircle(gold, u * 0.16f, Offset(c.x + u * 0.42f, c.y - u * 0.78f))
            }
            "gift_red_rose", "gift_rose" -> {
                drawLine(Color(0xFF4DB879), Offset(c.x, c.y + u * 0.1f), Offset(c.x - u * 0.12f, c.y + u * 1.55f), u * 0.16f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                for (i in 0..5) {
                    val a = i * (Math.PI.toFloat() / 3f)
                    drawCircle(if (i % 2 == 0) Color(0xFFE92865) else Color(0xFFFF6B91), u * 0.42f, Offset(c.x + cos(a) * u * 0.42f, c.y - u * 0.45f + sin(a) * u * 0.42f))
                }
                drawCircle(Color(0xFFFFD3E2), u * 0.2f, Offset(c.x, c.y - u * 0.45f))
            }
            "gift_teddy_bear" -> {
                val fur = Color(0xFFB9774C)
                drawCircle(fur, u * 0.42f, Offset(c.x - u * 0.72f, c.y - u * 0.78f))
                drawCircle(fur, u * 0.42f, Offset(c.x + u * 0.72f, c.y - u * 0.78f))
                drawOval(fur, Offset(c.x - u * 1.02f, c.y - u * 0.78f), androidx.compose.ui.geometry.Size(u * 2.04f, u * 2.25f))
                drawCircle(Color(0xFFFFD5B6), u * 0.52f, Offset(c.x, c.y - u * 0.25f))
                drawCircle(Color(0xFF38231E), u * 0.09f, Offset(c.x - u * 0.28f, c.y - u * 0.38f))
                drawCircle(Color(0xFF38231E), u * 0.09f, Offset(c.x + u * 0.28f, c.y - u * 0.38f))
                drawCircle(Color(0xFFFF4E83), u * 0.34f, Offset(c.x, c.y + u * 0.68f))
                drawCircle(gold, u * 0.12f, Offset(c.x, c.y + u * 0.68f))
            }
            "gift_kiss_you" -> {
                val lip = Path().apply { moveTo(c.x, c.y + u * 0.9f); cubicTo(c.x-u*1.9f,c.y-u*0.1f,c.x-u*1.1f,c.y-u*1.1f,c.x,c.y-u*0.42f); cubicTo(c.x+u*1.1f,c.y-u*1.1f,c.x+u*1.9f,c.y-u*0.1f,c.x,c.y+u*0.9f) }
                drawPath(lip, Color(0xFFE92F78)); drawPath(lip, Color(0xFFFFB5CE), style = Stroke(u * 0.09f))
                drawCircle(white.copy(alpha = 0.8f), u * 0.12f, Offset(c.x-u*0.55f,c.y-u*0.35f))
            }
            "gift_ice_cream" -> {
                val cone = Path().apply { moveTo(c.x-u*0.7f,c.y+u*0.05f); lineTo(c.x+u*0.7f,c.y+u*0.05f); lineTo(c.x,c.y+u*1.65f); close() }
                drawPath(cone, Color(0xFFD99B55)); drawLine(Color(0xFFFFDDA7),Offset(c.x-u*0.4f,c.y+u*0.45f),Offset(c.x+u*0.32f,c.y+u*1.25f),u*0.08f)
                drawCircle(Color(0xFFFF8BB8),u*0.72f,Offset(c.x,c.y-u*0.42f)); drawCircle(Color(0xFFFFD3E7),u*0.5f,Offset(c.x-u*0.2f,c.y-u*0.62f))
                drawCircle(Color(0xFFB88BFF),u*0.2f,Offset(c.x+u*0.48f,c.y-u*0.9f))
            }
            "gift_rose_bouquet", "gift_bouquet" -> {
                drawLine(Color(0xFF4AAB72),Offset(c.x-u*0.45f,c.y+u*0.3f),Offset(c.x,c.y+u*1.6f),u*0.13f)
                drawLine(Color(0xFF4AAB72),Offset(c.x+u*0.45f,c.y+u*0.3f),Offset(c.x,c.y+u*1.6f),u*0.13f)
                for(i in 0..6){val a=i*Math.PI.toFloat()/3.5f;val p=Offset(c.x+cos(a)*u*0.8f,c.y-u*0.6f+sin(a)*u*0.65f);drawCircle(if(i%2==0)Color(0xFFFF6B9D) else Color(0xFFFFD1E0),u*0.4f,p)}
                drawLine(gold,Offset(c.x-u*0.7f,c.y+u*0.45f),Offset(c.x+u*0.7f,c.y+u*0.45f),u*0.1f)
            }
            "gift_diamond_ring" -> {
                drawCircle(gold,u*1.02f,c,style=Stroke(u*0.22f))
                drawCircle(Color(0xFF8DEBFF),u*0.62f,Offset(c.x,c.y-u*0.6f))
                diamond(c.x,c.y-u*0.72f,u*0.62f,white)
                drawLine(Color(0xFFB8F5FF),Offset(c.x-u*0.35f,c.y-u*0.8f),Offset(c.x+u*0.35f,c.y-u*0.8f),u*0.1f)
            }
            "gift_neon_beat" -> {
                drawRoundRect(Color(0xFF25204F),Offset(c.x-u*1.3f,c.y-u*0.7f),androidx.compose.ui.geometry.Size(u*2.6f,u*1.7f),androidx.compose.ui.geometry.CornerRadius(u*0.5f))
                drawArc(Color(0xFFB78BFF),190f,160f,false,Offset(c.x-u*0.95f,c.y-u*1.45f),androidx.compose.ui.geometry.Size(u*1.9f,u*2.1f),style=Stroke(u*0.24f))
                drawArc(Color(0xFF4BE7FF),190f,160f,false,Offset(c.x-u*0.65f,c.y-u*1.15f),androidx.compose.ui.geometry.Size(u*1.3f,u*1.65f),style=Stroke(u*0.14f))
                for(i in -1..1)drawLine(gold,Offset(c.x+i*u*0.45f,c.y-u*0.2f),Offset(c.x+i*u*0.45f,c.y+u*0.5f),u*0.1f)
            }
            "gift_crystal_wolf" -> {
                val head=Path().apply{moveTo(c.x,c.y-u*1.25f);lineTo(c.x-u*1.05f,c.y-u*0.5f);lineTo(c.x-u*0.85f,c.y+u*0.72f);lineTo(c.x,c.y+u*1.2f);lineTo(c.x+u*0.85f,c.y+u*0.72f);lineTo(c.x+u*1.05f,c.y-u*0.5f);close()}
                drawPath(head,Color(0xFF49D7F1));drawPath(head,Color(0xFFB7F7FF),style=Stroke(u*0.1f))
                drawLine(Color(0xFF173B72),Offset(c.x-u*0.7f,c.y-u*0.15f),Offset(c.x-u*0.12f,c.y+u*0.1f),u*0.12f)
                drawLine(Color(0xFF173B72),Offset(c.x+u*0.7f,c.y-u*0.15f),Offset(c.x+u*0.12f,c.y+u*0.1f),u*0.12f)
                diamond(c.x,c.y+u*0.52f,u*0.22f,white)
            }
            "gift_moonlight_yacht" -> {
                val hull=Path().apply{moveTo(c.x-u*1.5f,c.y+u*0.35f);lineTo(c.x+u*1.5f,c.y+u*0.35f);lineTo(c.x+u*0.95f,c.y+u*1.0f);lineTo(c.x-u*0.95f,c.y+u*1.0f);close()}
                drawPath(hull,Color(0xFFB6EFFF));drawPath(hull,gold,style=Stroke(u*0.1f))
                drawLine(white,Offset(c.x,c.y-u*1.25f),Offset(c.x,c.y+u*0.3f),u*0.1f)
                val sail=Path().apply{moveTo(c.x+u*0.08f,c.y-u*1.15f);lineTo(c.x+u*1.1f,c.y+u*0.1f);lineTo(c.x+u*0.08f,c.y+u*0.1f);close()}
                drawPath(sail,Color(0xFF83DFFF));drawLine(gold,Offset(c.x-u*1.2f,c.y+u*1.25f),Offset(c.x+u*1.2f,c.y+u*1.25f),u*0.08f)
            }
            "gift_sunset_love" -> {
                drawCircle(Color(0xFFFF9A78),u*0.92f,Offset(c.x,c.y-u*0.35f))
                drawRect(Color(0xFF6E3A8E),Offset(c.x-u*1.45f,c.y+u*0.1f),androidx.compose.ui.geometry.Size(u*2.9f,u*0.95f))
                for(i in -1..1)drawLine(Color(0xFFFFD0A1),Offset(c.x+i*u*0.7f,c.y+u*0.15f),Offset(c.x+i*u*0.7f,c.y+u*0.95f),u*0.06f)
            }
            "gift_royal_vows" -> {
                drawCircle(gold,u*0.95f,Offset(c.x-u*0.48f,c.y))
                drawCircle(Color(0xFF8B1E3F),u*0.76f,Offset(c.x+u*0.48f,c.y))
                drawCircle(Color(0xFFFFE6A3),u*0.18f,Offset(c.x,c.y-u*0.92f));diamond(c.x,c.y-u*1.25f,u*0.38f,white)
            }
            "gift_prism_muse" -> {
                for(i in 0..5){val a=i*Math.PI.toFloat()/3f;val p=Path().apply{moveTo(c.x,c.y);lineTo(c.x+cos(a)*u*1.45f,c.y+sin(a)*u*1.45f);lineTo(c.x+cos(a+0.5f)*u*0.8f,c.y+sin(a+0.5f)*u*0.8f);close()};drawPath(p,listOf(Color(0xFFFF7EC5),Color(0xFF8DEBFF),Color(0xFFB48CFF))[i%3])}
                drawCircle(white,u*0.2f,c)
            }
            "gift_aurora_bloom" -> {
                for(i in 0..7){val a=i*Math.PI.toFloat()/4f;drawCircle(Color(0xFFFFD5F0),u*0.5f,Offset(c.x+kotlin.math.cos(a)*u*0.72f,c.y+kotlin.math.sin(a)*u*0.72f))}
                drawCircle(gold,u*0.4f,c);drawLine(white,Offset(c.x,c.y+u*0.4f),Offset(c.x,c.y+u*1.6f),3.dp.toPx())
            }
            "gift_starfall" -> { diamond(c.x,c.y,u*1.3f,gold);drawLine(white,Offset(c.x-u*1.5f,c.y+u*1.4f),Offset(c.x+u*1.4f,c.y-u*1.4f),3.dp.toPx()) }
            "gift_crystal_wave" -> { val p=Path().apply{moveTo(0f,size.height*0.7f);cubicTo(size.width*0.25f,size.height*0.05f,size.width*0.65f,size.height*0.98f,size.width,size.height*0.25f);lineTo(size.width,size.height);lineTo(0f,size.height);close()};drawPath(p,Color(0xFF8CFBFF));drawLine(white,Offset(0f,size.height*0.7f),Offset(size.width,size.height*0.25f),2.dp.toPx()) }
            "gift_love_promise" -> { val p=Path().apply{moveTo(c.x,c.y+u*1.2f);cubicTo(c.x-u*2f,c.y,c.x-u*1.2f,c.y-u*1.5f,c.x,c.y-u*0.45f);cubicTo(c.x+u*1.2f,c.y-u*1.5f,c.x+u*2f,c.y,c.x,c.y+u*1.2f)};drawPath(p,Color(0xFFFFD0E4));drawPath(p,gold,style=Stroke(2.dp.toPx())) }
            "gift_couple_kiss" -> { drawCircle(Color(0xFFFFD8C8),u*0.65f,Offset(c.x-u*0.72f,c.y-u*0.45f));drawCircle(Color(0xFFFFD8C8),u*0.65f,Offset(c.x+u*0.72f,c.y-u*0.45f));drawOval(Color(0xFF512B59),Offset(c.x-u*1.35f,c.y-u*1.15f),androidx.compose.ui.geometry.Size(u*1.25f,u*0.7f));drawOval(Color(0xFF29365C),Offset(c.x+u*0.1f,c.y-u*1.15f),androidx.compose.ui.geometry.Size(u*1.25f,u*0.7f));drawRoundRect(Color(0xFFFF8DBB),Offset(c.x-u*1.35f,c.y+u*0.2f),androidx.compose.ui.geometry.Size(u*2.7f,u*1.35f),androidx.compose.ui.geometry.CornerRadius(u*0.5f)) }
            "gift_moonlight_dance" -> { drawCircle(gold,u*1.05f,Offset(c.x+u*0.55f,c.y-u*0.45f));drawCircle(colors.first(),u*0.92f,Offset(c.x+u*0.95f,c.y-u*0.75f));drawLine(white,Offset(c.x-u*0.7f,c.y-u*0.2f),Offset(c.x+u*0.7f,c.y+u*0.7f),4.dp.toPx());drawLine(gold,Offset(c.x-u*0.7f,c.y-u*0.2f),Offset(c.x-u*1.1f,c.y+u*1.25f),3.dp.toPx()) }
            "gift_royal_phoenix" -> { val p=Path().apply{moveTo(c.x,c.y+u*1.4f);cubicTo(c.x-u*2f,c.y+u*0.2f,c.x-u*1.8f,c.y-u*1.5f,c.x,c.y-u*0.4f);cubicTo(c.x+u*1.8f,c.y-u*1.5f,c.x+u*2f,c.y+u*0.2f,c.x,c.y+u*1.4f)};drawPath(p,gold);drawCircle(Color(0xFFFF8A36),u*0.42f,c) }
            "gift_galaxy_crown" -> { val p=Path().apply{moveTo(c.x-u*1.3f,c.y-u*0.7f);lineTo(c.x-u,c.y+u*0.65f);lineTo(c.x+u,c.y+u*0.65f);lineTo(c.x+u*1.3f,c.y-u*0.7f);lineTo(c.x+u*0.35f,c.y-u*0.1f);lineTo(c.x,c.y-u*1.1f);lineTo(c.x-u*0.35f,c.y-u*0.1f);close()};drawPath(p,gold) }
            "gift_diamond_rain" -> { diamond(c.x,c.y,u,white);diamond(c.x-u*1.1f,c.y-u*0.8f,u*0.42f,gold);diamond(c.x+u*1.15f,c.y+u*0.75f,u*0.48f,white) }
            "gift_dragon_flight" -> { val p=Path().apply{moveTo(c.x-u*1.5f,c.y+u*0.7f);cubicTo(c.x-u*0.3f,c.y-u*1.8f,c.x+u*0.3f,c.y+u*1.8f,c.x+u*1.5f,c.y-u*0.7f);lineTo(c.x+u*0.65f,c.y-u*0.35f);lineTo(c.x+u*0.95f,c.y-u*1.35f);lineTo(c.x-u*0.15f,c.y-u*0.6f);close()};drawPath(p,Color(0xFFD6B9FF));drawPath(p,white,style=Stroke(2.dp.toPx())) }
            "gift_ocean_palace" -> { drawRoundRect(Color(0xFFB6F8FF),Offset(c.x-u*1.35f,c.y-u*0.2f),androidx.compose.ui.geometry.Size(u*2.7f,u*1.35f),androidx.compose.ui.geometry.CornerRadius(u*0.12f));for(i in -1..1){val x=c.x+i*u*0.9f;val p=Path().apply{moveTo(x-u*0.42f,c.y-u*0.2f);lineTo(x,c.y-u*1.15f);lineTo(x+u*0.42f,c.y-u*0.2f);close()};drawPath(p,gold)} }
            "gift_vibe_universe" -> { drawCircle(white,u*0.48f,c);drawCircle(gold,u,c,style=Stroke(3.dp.toPx()));drawOval(white,Offset(c.x-u*1.5f,c.y-u*0.48f),androidx.compose.ui.geometry.Size(u*3f,u*0.95f),style=Stroke(3.dp.toPx())) }
            "gift_royal_ride" -> {
                // Static preview mirrors the Royal Ride overlay: twilight forest,
                // white horse, blue-and-crimson royal outfit, gold crown and sparks.
                val forest = Color(0xFF071C22)
                for (i in 0..4) {
                    val tx = c.x - u * 1.9f + i * u * 0.95f
                    val top = c.y + u * 0.05f - (i % 2) * u * 0.35f
                    drawPath(Path().apply {
                        moveTo(tx, c.y + u * 1.55f)
                        lineTo(tx - u * 0.42f, top)
                        lineTo(tx + u * 0.42f, top)
                        close()
                    }, forest.copy(alpha = 0.92f))
                }
                val horseColor = Color(0xFFF4F0E7)
                val horseY = c.y + u * 0.55f
                // Horse body, neck, head, mane and four legs follow the side profile
                // used by the full-screen Royal Ride animation.
                drawOval(Color.Black.copy(alpha = 0.22f), Offset(c.x-u*1.25f,horseY+u*0.48f), androidx.compose.ui.geometry.Size(u*2.45f,u*0.28f))
                drawOval(horseColor, Offset(c.x-u*1.15f,horseY-u*0.32f), androidx.compose.ui.geometry.Size(u*1.75f,u*0.78f))
                drawLine(horseColor,Offset(c.x+u*0.38f,horseY-u*0.02f),Offset(c.x+u*0.72f,horseY-u*0.9f),u*0.27f,cap=androidx.compose.ui.graphics.StrokeCap.Round)
                drawCircle(horseColor,u*0.27f,Offset(c.x+u*0.82f,horseY-u*0.91f))
                drawLine(Color(0xFFB9C6D5),Offset(c.x+u*0.66f,horseY-u*1.04f),Offset(c.x+u*0.4f,horseY-u*0.64f),u*0.1f,cap=androidx.compose.ui.graphics.StrokeCap.Round)
                drawPath(Path().apply { moveTo(c.x-u*1.12f,horseY-u*0.1f); cubicTo(c.x-u*1.55f,horseY-u*0.65f,c.x-u*1.5f,horseY+u*0.35f,c.x-u*1.28f,horseY+u*0.45f) },Color(0xFFDFE8F0),style=Stroke(u*0.12f))
                for (i in 0..3) {
                    val lx = c.x-u*0.78f+i*u*0.47f
                    drawLine(horseColor,Offset(lx,horseY+u*0.2f),Offset(lx+(if(i%2==0)-u*0.08f else u*0.08f),horseY+u*0.92f),u*0.12f,cap=androidx.compose.ui.graphics.StrokeCap.Round)
                }
                // Royal rider in the same navy-blue and crimson colors as the overlay.
                val riderX = c.x-u*0.1f
                drawRoundRect(Color(0xFF263B68),Offset(riderX-u*0.28f,horseY-u*1.0f),androidx.compose.ui.geometry.Size(u*0.56f,u*0.72f),androidx.compose.ui.geometry.CornerRadius(u*0.12f))
                drawPath(Path().apply {
                    moveTo(riderX-u*0.24f,horseY-u*0.38f)
                    lineTo(riderX+u*0.34f,horseY-u*0.38f)
                    lineTo(riderX+u*0.72f,horseY+u*0.42f)
                    lineTo(riderX-u*0.52f,horseY+u*0.42f)
                    close()
                },Color(0xFF7D3152))
                drawCircle(Color(0xFFF0C9A7),u*0.2f,Offset(riderX,horseY-u*1.15f))
                drawArc(gold,205f,130f,false,Offset(riderX-u*0.22f,horseY-u*1.42f),androidx.compose.ui.geometry.Size(u*0.44f,u*0.3f),style=Stroke(u*0.075f))
                drawLine(gold,Offset(riderX+u*0.16f,horseY-u*0.5f),Offset(c.x+u*0.9f,horseY-u*0.82f),u*0.045f,cap=androidx.compose.ui.graphics.StrokeCap.Round)
                for(i in 0..8) {
                    val px=c.x-u*1.45f+(i%5)*u*0.68f
                    val py=c.y-u*1.7f+(i/5)*u*0.35f
                    drawCircle(gold.copy(alpha=0.9f),2.dp.toPx(),Offset(px,py))
                }
            }
            else -> diamond(c.x,c.y,u,white)
        }
        for(i in 0..3)drawCircle(white.copy(alpha=0.75f),1.8.dp.toPx(),Offset(size.width*(0.16f+i*0.22f),size.height*(0.16f+(i%2)*0.68f)))
        }
    }
}
}

@Composable
fun GiftBurstOverlay(event: GiftBurstEvent?, onFinished: () -> Unit, quantityOverride: Long? = null, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val kissYou = event?.giftId == "gift_kiss_you"
    val royalGarden = event?.giftId == "gift_royal_garden"
    // Kiss You uses the two-character kiss sequence as well as its uploaded artwork.
    val couple = event?.giftId == "gift_couple_kiss" || kissYou
    val royalRide = event?.giftId == "gift_royal_ride"
    val sakuraMoon = event?.giftId == "gift_sakura_moon"
    val blueSakuraKiss = event?.giftId == "gift_blue_sakura_kiss"
    val royalRomance = event?.giftId == "gift_royal_romance"
    val neonCar = event?.giftId == "gift_neon_car"
    val oceanMermaid = event?.giftId == "gift_ocean_mermaid"
    val royalCruise = event?.giftId == "gift_royal_cruise"
    val eternalTrinity = event?.giftId == "gift_eternal_trinity"
    val newTransparentWebpGift = neonCar || oceanMermaid || royalCruise
    // Video gifts play their exact uploaded source videos, including Eternal Trinity.
    val videoGift = event?.giftId in setOf("gift_eternal_trinity", "gift_sunset_love", "gift_royal_vows", "gift_enchanted_heart", "gift_sunlit_dream", "gift_prism_muse")
    var videoUrl by remember(event?.id) { mutableStateOf<String?>(null) }
    var videoReady by remember(event?.id) { mutableStateOf(false) }
    var videoLoadFailed by remember(event?.id) { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }
    val giftEntrance = rememberInfiniteTransition(label = "gift_burst_artwork")
    val giftScale by giftEntrance.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(tween(720, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "gift_burst_scale"
    )
    val giftRotation by giftEntrance.animateFloat(
        initialValue = -3.5f,
        targetValue = 3.5f,
        animationSpec = infiniteRepeatable(tween(1450, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "gift_burst_rotation"
    )
    val currentOnFinished by rememberUpdatedState(onFinished)
    var royalGardenPlayer by remember(event?.id) { mutableStateOf<MediaPlayer?>(null) }
    var sakuraMoonPlayer by remember(event?.id) { mutableStateOf<MediaPlayer?>(null) }
    var royalRomancePlayer by remember(event?.id) { mutableStateOf<MediaPlayer?>(null) }
    var eternalTrinityPlayer by remember(event?.id) { mutableStateOf<MediaPlayer?>(null) }
    var newWebpGiftPlayer by remember(event?.id) { mutableStateOf<MediaPlayer?>(null) }
    LaunchedEffect(event?.id, sakuraMoon, blueSakuraKiss) {
        if ((sakuraMoon || blueSakuraKiss) && event != null) {
            val cachedAudio = withContext(Dispatchers.IO) {
                File(context.cacheDir, "gift-${event.giftId}.mp3").takeIf { it.exists() && it.length() > 0L }
            }
            val player = MediaPlayer()
            runCatching {
                player.setAudioAttributes(android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build())
                player.setDataSource(cachedAudio?.absolutePath ?: if (blueSakuraKiss) BLUE_SAKURA_KISS_AUDIO_URL else SAKURA_MOON_AUDIO_URL)
                player.setVolume(0.9f, 0.9f)
                player.setOnPreparedListener { prepared -> prepared.start() }
                player.setOnCompletionListener { completed ->
                    completed.release()
                    if (sakuraMoonPlayer === completed) sakuraMoonPlayer = null
                }
                player.setOnErrorListener { failed, _, _ ->
                    failed.release()
                    if (sakuraMoonPlayer === failed) sakuraMoonPlayer = null
                    true
                }
                player.prepareAsync()
                sakuraMoonPlayer = player
            }.onFailure {
                runCatching { player.release() }
            }
        }
    }
    DisposableEffect(sakuraMoonPlayer) {
        onDispose {
            sakuraMoonPlayer?.let { player ->
                runCatching { player.stop() }
                runCatching { player.release() }
            }
        }
    }
    LaunchedEffect(event?.id, royalRomance) {
        if (royalRomance && event != null) {
            val cachedAudio = withContext(Dispatchers.IO) {
                File(context.cacheDir, "gift-gift_royal_romance.mp3").takeIf { it.exists() && it.length() > 0L }
            }
            val player = MediaPlayer()
            runCatching {
                player.setAudioAttributes(android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build())
                player.setDataSource(cachedAudio?.absolutePath ?: ROYAL_ROMANCE_AUDIO_URL)
                player.setVolume(0.9f, 0.9f)
                player.setOnPreparedListener { prepared -> prepared.start() }
                player.setOnCompletionListener { completed ->
                    completed.release()
                    if (royalRomancePlayer === completed) royalRomancePlayer = null
                }
                player.setOnErrorListener { failed, _, _ ->
                    failed.release()
                    if (royalRomancePlayer === failed) royalRomancePlayer = null
                    true
                }
                player.prepareAsync()
                royalRomancePlayer = player
            }.onFailure {
                runCatching { player.release() }
            }
        }
    }
    DisposableEffect(royalRomancePlayer) {
        onDispose {
            royalRomancePlayer?.let { player ->
                runCatching { player.stop() }
                runCatching { player.release() }
            }
        }
    }

    // Eternal Trinity uses its separately uploaded MP3.
    LaunchedEffect(event?.id, eternalTrinity) {
        if (eternalTrinity && event != null) {
            val cachedAudio = withContext(Dispatchers.IO) {
                File(context.cacheDir, "gift-${event.giftId}.mp3").takeIf { it.exists() && it.length() > 0L }
            }
            val player = MediaPlayer()
            runCatching {
                player.setAudioAttributes(android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build())
                player.setDataSource(cachedAudio?.absolutePath ?: ETERNAL_TRINITY_AUDIO_URL)
                player.setVolume(0.95f, 0.95f)
                player.setOnPreparedListener { prepared -> prepared.start() }
                player.setOnCompletionListener { completed ->
                    if (eternalTrinityPlayer === completed) eternalTrinityPlayer = null
                }
                player.setOnErrorListener { failed, _, _ ->
                    if (eternalTrinityPlayer === failed) eternalTrinityPlayer = null
                    true
                }
                // Publish ownership before prepareAsync so callbacks cannot race
                // ahead of the Compose disposal effect.
                eternalTrinityPlayer = player
                player.prepareAsync()
            }.onFailure {
                runCatching { player.release() }
            }
        }
    }
    DisposableEffect(eternalTrinityPlayer) {
        onDispose {
            eternalTrinityPlayer?.let { player ->
                runCatching { if (player.isPlaying) player.stop() }
                // Completion/error callbacks only clear state; disposal owns release.
                runCatching { player.release() }
            }
        }
    }
    LaunchedEffect(event?.id, newTransparentWebpGift) {
        val audioUrl = event?.giftId?.let(::giftWebpAudioUrl)
        if (newTransparentWebpGift && event != null && audioUrl != null) {
            val cachedAudio = withContext(Dispatchers.IO) {
                File(context.cacheDir, "gift-${event.giftId}.mp3").takeIf { it.exists() && it.length() > 0L }
            }
            val player = MediaPlayer()
            runCatching {
                player.setAudioAttributes(android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build())
                player.setDataSource(cachedAudio?.absolutePath ?: audioUrl)
                player.setVolume(0.95f, 0.95f)
                player.setOnPreparedListener { prepared -> prepared.start() }
                player.setOnCompletionListener { completed ->
                    completed.release()
                    if (newWebpGiftPlayer === completed) newWebpGiftPlayer = null
                }
                player.setOnErrorListener { failed, _, _ ->
                    failed.release()
                    if (newWebpGiftPlayer === failed) newWebpGiftPlayer = null
                    true
                }
                player.prepareAsync()
                newWebpGiftPlayer = player
            }.onFailure {
                runCatching { player.release() }
            }
        }
    }
    DisposableEffect(newWebpGiftPlayer) {
        onDispose {
            newWebpGiftPlayer?.let { player ->
                runCatching { player.stop() }
                runCatching { player.release() }
            }
        }
    }
    LaunchedEffect(event?.id, royalGarden) {
        if (royalGarden && event != null) {
            val soundFile = withContext(Dispatchers.IO) { createRoyalGardenChime(context) }
            runCatching {
                MediaPlayer().apply {
                    setAudioAttributes(android.media.AudioAttributes.Builder()
                        .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                        .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build())
                    setDataSource(soundFile.absolutePath)
                    setVolume(0.82f, 0.82f)
                    setOnCompletionListener { it.release(); royalGardenPlayer = null }
                    prepare()
                    start()
                    royalGardenPlayer = this
                }
            }
        }
    }
    DisposableEffect(royalGardenPlayer) {
        onDispose {
            royalGardenPlayer?.let { player -> runCatching { player.stop() }; player.release() }
        }
    }
    val exoPlayer = remember(event?.id) {
        if (videoGift) {
            ExoPlayer.Builder(context).build().apply {
                val giftAudioAttributes = AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build()
                // Do not request audio focus: the room's shared song must continue underneath.
                setAudioAttributes(giftAudioAttributes, false)
                // Eternal Trinity audio is played from its separately uploaded MP3.
                volume = if (eternalTrinity) 0f else 1f
            }
        } else null
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onRenderedFirstFrame() {
                videoReady = true
            }
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                videoLoadFailed = true
            }
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) currentOnFinished()
            }
        }
        exoPlayer?.addListener(listener)
        onDispose {
            exoPlayer?.removeListener(listener)
            exoPlayer?.release()
        }
    }

    LaunchedEffect(event?.id, videoUrl, exoPlayer) {
        if (videoGift && videoUrl != null && exoPlayer != null) {
            videoReady = false
            videoLoadFailed = false
            val activeVideoUrl = videoUrl ?: return@LaunchedEffect
            exoPlayer.setMediaItem(MediaItem.fromUri(activeVideoUrl))
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
        }
    }

    // A failed remote video must not leave the gift overlay stuck on screen.
    LaunchedEffect(event?.id, videoLoadFailed) {
        if (videoGift && event != null && videoLoadFailed) {
            delay(1800L)
            currentOnFinished()
        }
    }

    LaunchedEffect(event?.id) {
        if (event == null) {
            progress.snapTo(0f)
            return@LaunchedEffect
        }
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(if (sakuraMoon || royalRomance) 16000 else if (blueSakuraKiss || newTransparentWebpGift) 8000 else if (videoGift) 6900 else if (royalRide) 8500 else 5000, easing = LinearEasing)
        )
    }

    LaunchedEffect(event?.id) {
        val active = event
        if (active != null) {
            val sourceUrl = giftVideoSourceUrl(active.giftId)
            if (sourceUrl != null) {
                // Catalog artwork preloads these clips into app cache. Prefer the local
                // copy so video frames and their original audio start without a network wait.
                val cachedFile = withContext(Dispatchers.IO) {
                    java.io.File(context.cacheDir, "gift-video-${active.giftId}.${if (sourceUrl.substringBefore("?").endsWith(".webm", ignoreCase = true)) "webm" else "mp4"}")
                        .takeIf { it.exists() && it.length() > 0L }
                }
                videoUrl = cachedFile?.toURI()?.toString() ?: sourceUrl
            } else {
                // Gift visuals must never request or emit STREAM_MUSIC audio:
                // keep the shared room song uninterrupted while the animation runs.
                delay(if (active.giftId == "gift_sakura_moon" || active.giftId == "gift_royal_romance") 16000L else if (active.giftId == "gift_blue_sakura_kiss" || active.giftId == "gift_neon_car" || active.giftId == "gift_ocean_mermaid" || active.giftId == "gift_royal_cruise") 8000L else if (active.giftId == "gift_royal_ride") 8500L else if (active.giftId == "gift_kiss_you") 6700L else if (active.giftId == "gift_royal_garden") 6270L else 5000L)
                onFinished()
            }
        }
    }

    // Only gifts with a dedicated uploaded/custom animation may open this fullscreen overlay.
    // Ordinary catalog gifts complete the DP flight in VoiceRoomScreen and must not get
    // the generic particles, rays, backdrop, or oversized catalog artwork.
    val hasDedicatedAnimation = event?.giftId in setOf(
        "gift_kiss_you", "gift_royal_garden", "gift_couple_kiss", "gift_royal_ride",
        "gift_sakura_moon", "gift_blue_sakura_kiss", "gift_royal_romance",
        "gift_neon_car", "gift_ocean_mermaid", "gift_royal_cruise", "gift_eternal_trinity",
        "gift_sunset_love", "gift_royal_vows", "gift_enchanted_heart",
        "gift_sunlit_dream", "gift_prism_muse"
    )
    if (event != null && hasDedicatedAnimation) {
        val accent = when {
            royalRide -> Color(0xFFFFD98A)
            couple -> Color(0xFFFF8DBB)
            else -> when (event.giftId) {
                "gift_lollipop" -> Color(0xFFFF72B6)
                "gift_red_rose", "gift_rose" -> Color(0xFFE84A68)
                "gift_teddy_bear" -> Color(0xFFD69A62)
                "gift_kiss_you" -> Color(0xFFFF7FAE)
                "gift_ice_cream" -> Color(0xFFE5A5FF)
                "gift_rose_bouquet", "gift_bouquet" -> Color(0xFFFF5D91)
                "gift_diamond_ring" -> Color(0xFF9ADFFF)
                "gift_neon_beat" -> Color(0xFFB46BFF)
                "gift_crystal_wolf" -> Color(0xFF55DDF5)
                "gift_royal_phoenix" -> Color(0xFFFFA640)
                "gift_moonlight_yacht" -> Color(0xFF63DCEB)
                "gift_galaxy_crown" -> Color(0xFFFFC857)
                "gift_dragon_flight" -> Color(0xFFB58BFF)
                "gift_ocean_palace" -> Color(0xFF45D8D0)
                "gift_sunset_love" -> Color(0xFFFFB36B)
                "gift_royal_vows" -> Color(0xFFFFD76A)
                "gift_prism_muse", "gift_sakura_moon" -> Color(0xFFE0A7FF)
                "gift_royal_romance" -> Color(0xFF67D6A5)
                "gift_love_promise", "gift_moonlight_dance" -> Color(0xFFFF78B7)
                "gift_crystal_wave", "gift_diamond_rain" -> Color(0xFF55DDF5)
                "gift_vibe_universe" -> Color(0xFFB58BFF)
                else -> Color(0xFF8B9CFF)
            }
        }
        Box(
            modifier.fillMaxSize().zIndex(100f)
                .then(
                when {
                    kissYou || royalGarden || sakuraMoon || blueSakuraKiss || royalRomance || newTransparentWebpGift || eternalTrinity -> Modifier.background(Color.Transparent)
                    videoGift && videoUrl != null && !videoLoadFailed -> Modifier.background(Color.Black)
                    else -> Modifier.background(Brush.verticalGradient(if (royalRide) listOf(Color(0xFF061A27), Color(0xFF123B38), Color(0xFF302C3E), Color(0xFF080F1C)) else listOf(Color(0xFF08091E), Color(0xFF171039), Color(0xFF260F36), Color(0xFF08091E))))
                }
            )
        ) {
            if (videoGift && videoUrl != null && !videoLoadFailed) {
                // Draw an animated fallback immediately underneath the invisible
                // VideoView. This prevents SurfaceView's black buffer from blanking the screen.
                if (!videoReady && !eternalTrinity) {
                    Canvas(Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        drawRect(
                            Brush.radialGradient(
                                listOf(accent.copy(alpha = 0.38f), Color(0xFF090817), Color.Black),
                                Offset(w * 0.5f, h * 0.48f),
                                w * 0.9f
                            )
                        )
                        for (i in 0..85) {
                            val x = ((i * 73) % 997) / 997f * w
                            val y = ((i * 137) % 991) / 991f * h
                            val twinkle = 0.35f + 0.65f * kotlin.math.abs(
                                kotlin.math.sin(progress.value * 6.28f + i * 0.37f)
                            )
                            drawCircle(
                                accent.copy(alpha = twinkle),
                                (1.2f + (i % 3)) * density,
                                Offset(x, y)
                            )
                        }
                        val pulse = 0.82f + 0.18f * kotlin.math.sin(progress.value * 6.28f)
                        drawCircle(
                            accent.copy(alpha = 0.18f),
                            size.minDimension * 0.22f * pulse,
                            Offset(w * 0.5f, h * 0.48f)
                        )
                    }
                }
                if (exoPlayer != null) {
                    // TextureView renders inside the Compose view hierarchy. PlayerView's
                    // default SurfaceView can be composited above sibling Compose layers
                    // on some Android devices, making the gift video appear invisible
                    // even while its audio is playing.
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            // AndroidView must own a regular ViewGroup, never the TextureView.
                            // Keep the TextureView as a child and do not assign it a background.
                            val container = FrameLayout(ctx)
                            val textureView = TextureView(ctx)
                            if (eternalTrinity) textureView.isOpaque = false
                            container.addView(
                                textureView,
                                FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            )
                            exoPlayer.setVideoTextureView(textureView)
                            container
                        },
                        update = { /* TextureView is attached once in factory; avoid rebinding on recomposition. */ },
                        onRelease = { container ->
                            (container.getChildAt(0) as? TextureView)?.let(exoPlayer::clearVideoTextureView)
                        }
                    )
                }
            } else if (royalRide) {
                Canvas(Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val t = progress.value
                    val gold = Color(0xFFFFD98A)
                    val horse = Color(0xFFF4F0E7)
                    drawCircle(Brush.radialGradient(listOf(Color(0xFFBDEFFF).copy(alpha = 0.25f), Color.Transparent), Offset(w * 0.75f, h * 0.2f), w * 0.65f), w * 0.65f, Offset(w * 0.75f, h * 0.2f))
                    for (i in 0..8) {
                        val x = (i * 137 % 997) / 997f * w
                        val top = h * (0.45f + (i % 4) * 0.04f)
                        val p = Path().apply { moveTo(x, h); lineTo(x - w * 0.07f, top); lineTo(x + w * 0.07f, top); close() }
                        drawPath(p, Color(0xFF071C22).copy(alpha = 0.9f))
                    }
                    for (i in 0..5) {
                        val x = w * (0.12f + ((i * 0.17f + t * 0.4f) % 0.78f))
                        val y = h * (0.25f + (i % 3) * 0.14f + 0.025f * kotlin.math.sin((t * 8f + i).toDouble()).toFloat())
                        drawCircle(gold, 3.dp.toPx(), Offset(x, y))
                        drawCircle(Color(0xFFBDEFFF), 2.dp.toPx(), Offset(x + 5.dp.toPx(), y - 3.dp.toPx()))
                    }
                    val travel = ((t - 0.08f) / 0.82f).coerceIn(0f, 1f)
                    val cx = -w * 0.25f + w * 1.3f * travel
                    val cy = h * 0.68f
                    val s = w * 0.2f
                    drawOval(Color.Black.copy(alpha = 0.3f), Offset(cx - s, cy + s * 0.55f), androidx.compose.ui.geometry.Size(s * 2f, s * 0.2f))
                    drawOval(horse, Offset(cx - s * 0.7f, cy - s * 0.2f), androidx.compose.ui.geometry.Size(s * 1.4f, s * 0.62f))
                    drawLine(horse, Offset(cx + s * 0.4f, cy - s * 0.05f), Offset(cx + s * 0.72f, cy - s * 0.78f), s * 0.25f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                    drawCircle(horse, s * 0.25f, Offset(cx + s * 0.78f, cy - s * 0.78f))
                    drawLine(Color(0xFFB9C6D5), Offset(cx + s * 0.55f, cy - s * 0.8f), Offset(cx + s * 0.25f, cy - s * 0.48f), s * 0.09f)
                    val stride = kotlin.math.sin((t * 42f).toDouble()).toFloat() * s * 0.12f
                    for (i in 0..3) {
                        val lx = cx - s * 0.5f + i * s * 0.34f
                        val swing = if (i % 2 == 0) stride else -stride
                        drawLine(horse, Offset(lx, cy + s * 0.2f), Offset(lx + swing, cy + s * 0.75f), s * 0.1f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                    }
                    val rx = cx - s * 0.12f
                    drawRoundRect(Color(0xFF263B68), Offset(rx - s * 0.2f, cy - s * 0.78f), androidx.compose.ui.geometry.Size(s * 0.46f, s * 0.6f), androidx.compose.ui.geometry.CornerRadius(s * 0.12f))
                    drawPath(Path().apply { moveTo(rx - s * 0.18f, cy - s * 0.3f); lineTo(rx + s * 0.35f, cy - s * 0.3f); lineTo(rx + s * 0.6f, cy + s * 0.25f); lineTo(rx - s * 0.4f, cy + s * 0.25f); close() }, Color(0xFF7D3152))
                    drawCircle(Color(0xFFF0C9A7), s * 0.16f, Offset(rx, cy - s * 0.92f))
                    drawArc(gold, 205f, 130f, false, Offset(rx - s * 0.18f, cy - s * 1.13f), androidx.compose.ui.geometry.Size(s * 0.36f, s * 0.25f), style = Stroke(s * 0.045f))
                    for (i in 0..24) {
                        val px = cx - s + ((i * 47) % 113) / 113f * s * 2.3f
                        val py = cy - s * (0.9f + ((i * 31) % 100) / 100f)
                        drawCircle(gold.copy(alpha = 0.55f), (1.2f + (i % 3)) * density, Offset(px, py))
                    }
                }
            } else if (!videoGift || !videoReady || videoLoadFailed) {
                // Keep an animated visual on screen while a remote gift video buffers,
                // and fall back to it if the clip cannot be loaded.
                if (!sakuraMoon && !blueSakuraKiss && !royalRomance && !newTransparentWebpGift && !eternalTrinity && !kissYou && !royalGarden) {
                Canvas(Modifier.fillMaxSize()) {
                    val w=size.width; val h=size.height
                    if (kissYou) {
                        val center = Offset(w * 0.5f, h * 0.48f)
                        val pulse = 0.92f + 0.08f * kotlin.math.sin(progress.value * Math.PI.toFloat() * 6f)
                        for (i in 0..26) {
                            val phase = (progress.value * 1.25f + i * 0.071f) % 1f
                            val x = w * (0.12f + ((i * 47) % 83) / 100f)
                            val y = h * (0.78f - phase * 0.66f)
                            val size = (2.5f + (i % 4) * 1.4f) * density
                            val alpha = (1f - phase) * 0.8f
                            if (i % 3 == 0) {
                                val heart = Path().apply {
                                    moveTo(x, y + size)
                                    cubicTo(x - size * 1.8f, y - size * 0.2f, x - size, y - size * 1.7f, x, y - size * 0.7f)
                                    cubicTo(x + size, y - size * 1.7f, x + size * 1.8f, y - size * 0.2f, x, y + size)
                                }
                                drawPath(heart, Color(0xFFFF8DBB).copy(alpha = alpha))
                            } else {
                                drawCircle(Color.White.copy(alpha = alpha), size * 0.55f, Offset(x, y))
                            }
                        }
                        for (i in 0..7) {
                            val angle = i * (Math.PI.toFloat() * 2f / 8f) + progress.value * 0.9f
                            val radius = w * (0.17f + (i % 2) * 0.045f)
                            val sparkle = Offset(center.x + kotlin.math.cos(angle) * radius, center.y + kotlin.math.sin(angle) * radius)
                            drawCircle(Color(0xFFFFD9EC).copy(alpha = 0.45f + 0.45f * kotlin.math.abs(kotlin.math.sin(progress.value * 8f + i))), (2f + i % 3) * density, sparkle)
                        }
                    } else {
                        for(i in 0..70) {
                            val x=((i*73)%997)/997f*w; val y=((i*137)%991)/991f*h
                            val drift=((progress.value*1.8f+i*0.11f)%1f)
                            drawCircle(if(i%3==0) accent.copy(alpha=0.78f) else Color.White.copy(alpha=0.55f),(2f+(i%4)*1.2f)*density,Offset(x,(y-drift*h*0.18f+h)%h))
                        }
                    }
                    if (couple && !kissYou) {
                        val approach=(progress.value*1.55f).coerceIn(0f,1f)
                        // Bring both characters close enough for a clear mutual kiss.
                        val lx=w*(0.25f+0.205f*approach); val rx=w*(0.75f-0.205f*approach)
                        val y=h*0.43f; val r=w*0.075f
                        val kissProgress=((progress.value-0.68f)/0.32f).coerceIn(0f,1f)
                        val lean=r*(0.16f+0.28f*kotlin.math.sin(kissProgress*Math.PI.toFloat()))
                        drawOval(Color(0xFF5A2D58),Offset(lx-r*1.05f,y-r*1.25f),androidx.compose.ui.geometry.Size(r*2.1f,r*2.55f))
                        drawCircle(Color(0xFFFFD8C8),r*0.88f,Offset(lx+lean,y))
                        drawOval(Color(0xFF3A234C),Offset(lx-r,y-r*1.12f),androidx.compose.ui.geometry.Size(r*2f,r*0.82f))
                        drawCircle(Color(0xFF35213D),r*0.075f,Offset(lx-r*0.3f,y)); drawCircle(Color(0xFF35213D),r*0.075f,Offset(lx+r*0.3f,y))
                        drawCircle(Color(0xFFFF91B6),r*0.13f,Offset(lx-r*0.48f,y+r*0.28f)); drawCircle(Color(0xFFFF91B6),r*0.13f,Offset(lx+r*0.48f,y+r*0.28f))
                        drawRoundRect(Color(0xFFFF78B7),Offset(lx-r*1.12f,y+r*0.92f),androidx.compose.ui.geometry.Size(r*2.24f,h*0.28f),androidx.compose.ui.geometry.CornerRadius(r*0.55f))
                        drawCircle(Color(0xFF20243D),r*1.05f,Offset(rx,y-r*0.12f)); drawCircle(Color(0xFFFFDCCB),r*0.86f,Offset(rx-lean,y))
                        drawOval(Color(0xFF20243D),Offset(rx-r,y-r*1.08f),androidx.compose.ui.geometry.Size(r*2f,r*0.72f))
                        drawCircle(Color(0xFF27304A),r*0.075f,Offset(rx-r*0.3f,y)); drawCircle(Color(0xFF27304A),r*0.075f,Offset(rx+r*0.3f,y))
                        drawRoundRect(Color(0xFF5B8DDA),Offset(rx-r*1.12f,y+r*0.92f),androidx.compose.ui.geometry.Size(r*2.24f,h*0.28f),androidx.compose.ui.geometry.CornerRadius(r*0.55f))
                        if(progress.value>0.68f) {
                            val glow=kissProgress
                            // Tiny heart appears exactly as their faces meet.
                            val heartSize=r*(0.18f+0.20f*glow)
                            val heart=Path().apply {
                                moveTo(w*0.5f,y+r*0.24f)
                                cubicTo(w*0.5f-heartSize*1.8f,y-heartSize*0.2f,w*0.5f-heartSize,y-heartSize*1.8f,w*0.5f,y-heartSize*0.72f)
                                cubicTo(w*0.5f+heartSize,y-heartSize*1.8f,w*0.5f+heartSize*1.8f,y-heartSize*0.2f,w*0.5f,y+r*0.24f)
                            }
                            drawPath(heart,Color(0xFFFF6FAE).copy(alpha=glow))
                            for(i in 0..8) { val angle=i*(Math.PI.toFloat()*2f/9f); val rad=r*(1.3f+glow*0.8f); drawCircle(Color(0xFFFFC4DF).copy(alpha=glow),r*0.055f,Offset(w*0.5f+kotlin.math.cos(angle)*rad,y+kotlin.math.sin(angle)*rad)) }
                        }
                    } else if (!kissYou && !royalGarden) {
                                            val center=Offset(w*0.5f,h*0.48f); val g=w*(0.13f+0.035f*kotlin.math.sin(progress.value*Math.PI.toFloat()))
                            val shape=Path().apply { moveTo(center.x,center.y-g); lineTo(center.x+g*0.72f,center.y); lineTo(center.x,center.y+g); lineTo(center.x-g*0.72f,center.y); close() }
                            drawPath(shape,accent); drawPath(shape,Color.White.copy(alpha=0.85f),style=Stroke(width=3.dp.toPx()))
                            for(i in 0..11) { val angle=i*(Math.PI.toFloat()*2f/12f); val inner=g*1.35f; val outer=g*(1.8f+progress.value*0.45f); drawLine(accent,Offset(center.x+kotlin.math.cos(angle)*inner,center.y+kotlin.math.sin(angle)*inner),Offset(center.x+kotlin.math.cos(angle)*outer,center.y+kotlin.math.sin(angle)*outer),strokeWidth=3.dp.toPx()) }
                    }
                }
                }
                if (sakuraMoon || blueSakuraKiss) {
                    val sakuraImageLoader = remember(context) {
                        ImageLoader.Builder(context).components {
                            if (Build.VERSION.SDK_INT >= 28) add(ImageDecoderDecoder.Factory())
                        }.build()
                    }
                    // Load the animated WebP directly through Coil. The old manual
                    // cache path could return null (or a stale partial file), which
                    // left the audio playing while no image was ever composed.
                    val sakuraAnimationUrl = if (blueSakuraKiss) BLUE_SAKURA_KISS_ANIMATION_URL else SAKURA_MOON_ANIMATION_URL
                    // Keep the same request for the lifetime of this gift event.
                    // Gift progress updates recompose this overlay many times per second;
                    // rebuilding ImageRequest on every frame restarts animated WebP playback.
                    val sakuraAnimationRequest = remember(event?.id, sakuraAnimationUrl) {
                        ImageRequest.Builder(context)
                            .data(sakuraAnimationUrl)
                            .crossfade(false)
                            .listener(onSuccess = { _, result ->
                                (result.drawable as? AnimatedImageDrawable)?.repeatCount = 0
                            })
                            .build()
                    }
                    AsyncImage(
                        model = sakuraAnimationRequest,
                        imageLoader = sakuraImageLoader,
                        contentDescription = if (blueSakuraKiss) "Blue Sakura Kiss transparent animated gift" else "Sakura Moon transparent animated gift",
                        modifier = Modifier
                            .align(Alignment.Center)
                            // Use the complete room overlay instead of a fixed-height
                            // viewport. Fit preserves the full transparent animation canvas.
                            .fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                } else if (royalRomance) {
                    val royalRomanceImageLoader = remember(context) {
                        ImageLoader.Builder(context).components {
                            if (Build.VERSION.SDK_INT >= 28) add(ImageDecoderDecoder.Factory())
                        }.build()
                    }
                    // Reuse the same request across animation progress recompositions.
                    val royalRomanceAnimationRequest = remember(event?.id) {
                        ImageRequest.Builder(context)
                            .data(ROYAL_ROMANCE_ANIMATION_URL)
                            .crossfade(false)
                            .listener(onSuccess = { _, result ->
                                (result.drawable as? AnimatedImageDrawable)?.repeatCount = 0
                            })
                            .build()
                    }
                    AsyncImage(
                        model = royalRomanceAnimationRequest,
                        imageLoader = royalRomanceImageLoader,
                        contentDescription = "Royal Romance transparent animated gift",
                        modifier = Modifier
                            .align(Alignment.Center)
                            // Keep the entire animation visible; do not crop its canvas.
                            .fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                } else if (newTransparentWebpGift) {
                    // Render only the transparent animated WebP. Never show a poster
                    // or static fallback; the user wants animation-only playback.
                    val newGiftImageLoader = remember(context) {
                        ImageLoader.Builder(context).components {
                            if (Build.VERSION.SDK_INT >= 28) add(ImageDecoderDecoder.Factory())
                        }.build()
                    }
                    val animationUrl = event.giftId.let(::giftWebpAnimationUrl)
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(animationUrl)
                            .crossfade(false)
                            .build(),
                        imageLoader = newGiftImageLoader,
                        contentDescription = "${event.giftName} transparent animated gift",
                        modifier = Modifier
                            .align(Alignment.Center)
                            .fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
            } else if (kissYou) {
                    // Render the uploaded transparent 6.7-second GIF itself.
                    // Do not draw the old placeholder couple underneath it.
                    val kissYouGifLoader = remember(context) {
                        ImageLoader.Builder(context)
                            .components { add(GifDecoder.Factory()) }
                            .build()
                    }
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(R.drawable.file_0000000009ac82089a3a470baa548d83)
                            .crossfade(false)
                            .build(),
                        imageLoader = kissYouGifLoader,
                        contentDescription = "Kiss You animated couple gift",
                        modifier = Modifier
                            .align(Alignment.Center)
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp)
                            .height(340.dp)
                            .graphicsLayer {
                                val romanticPulse = 1f + 0.035f * kotlin.math.sin(progress.value * Math.PI.toFloat() * 8f)
                                scaleX = romanticPulse
                                scaleY = romanticPulse
                                translationY = -8.dp.toPx() * kotlin.math.sin(progress.value * Math.PI.toFloat() * 2f)
                                rotationZ = 1.2f * kotlin.math.sin(progress.value * Math.PI.toFloat() * 4f)
                            },
                        contentScale = ContentScale.Fit
                    )
                } else if (royalGarden) {
                    val crownGifLoader = remember(context) {
                        ImageLoader.Builder(context)
                            .components { add(GifDecoder.Factory()) }
                            .build()
                    }
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(giftGifSourceUrl("gift_royal_garden"))
                            .crossfade(false)
                            .build(),
                        imageLoader = crownGifLoader,
                        contentDescription = "Royal Garden animated gift",
                        modifier = Modifier
                            .align(Alignment.Center)
                            .fillMaxWidth(0.94f)
                            .height(460.dp),
                        contentScale = ContentScale.Fit
                    )
                } else if (!videoGift && !couple && !sakuraMoon && !blueSakuraKiss && !royalRomance) {
                    GiftCatalogArtwork(
                        gift = GiftCatalogItem(id = event.giftId, name = event.giftName, coinCost = event.coinCost),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .graphicsLayer {
                                scaleX = if (kissYou) 0.92f + 0.10f * kotlin.math.sin(progress.value * Math.PI.toFloat() * 6f) else giftScale
                                scaleY = if (kissYou) 0.92f + 0.10f * kotlin.math.sin(progress.value * Math.PI.toFloat() * 6f) else giftScale
                                rotationZ = if (kissYou) 1.5f * kotlin.math.sin(progress.value * Math.PI.toFloat() * 4f) else giftRotation
                                translationY = if (kissYou) -progress.value * 22.dp.toPx() else -progress.value * 18.dp.toPx()
                                alpha = if (kissYou) (1f - (progress.value - 0.88f).coerceAtLeast(0f) / 0.12f).coerceIn(0f, 1f) else 1f
                            }
                            .size(if (kissYou) 300.dp else 230.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 34.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                Text(event.giftName, color = Color.White, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
                if (event.quantity > 1L) {
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        color = accent.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, accent)
                    ) {
                        Text(
                            "×${event.quantity} COMBO",
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 7.dp),
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("For ${event.recipientName}  ·  ${event.coinCost} coins", color = accent, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)

            }
        }
    }
}

@Composable
fun VipEntranceOverlay(
    user: UserProfile?,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(user?.userId, user?.vipLevel) {
        if (user != null) {
            delay(3000L)
            onFinished()
        }
    }

    AnimatedVisibility(
        visible = user != null && user.vipLevel > 0L,
        enter = fadeIn() + slideInVertically { -it } + scaleIn(initialScale = 0.9f),
        exit = fadeOut() + slideOutVertically { -it },
        modifier = modifier.testTag("vip_entrance_overlay")
    ) {
        user?.let { vip ->
            val displayVipLevel = vip.vipLevel.coerceIn(0L, 8L)
            val tier = VibeCatalogDefaults.vipTiers.firstOrNull { it.level == displayVipLevel.toInt() }
            val accent = tier?.let { Color(it.badgeColorHex) } ?: VibeGold
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.Transparent,
                border = BorderStroke(1.5.dp, Brush.horizontalGradient(listOf(accent, VibeGold)))
            ) {
                Row(
                    modifier = Modifier
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.88f),
                                    accent.copy(alpha = 0.42f),
                                    Color.Black.copy(alpha = 0.88f)
                                )
                            )
                        )
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    VibeAvatar(
                        avatarUrl = vip.avatarUrl,
                        username = vip.username,
                        size = 34.dp,
                        vipLevel = displayVipLevel
                    )
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            VipBadgePill(displayVipLevel)
                            Text(
                                text = "${vip.username} entered the stage!",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        tier?.let {
                            Text(
                                text = it.entranceEffect,
                                style = MaterialTheme.typography.labelSmall,
                                color = accent
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackendIntegrationGuideSheet(onDismiss: () -> Unit) {
    val livekitUrlConfigured = BuildConfig.LIVEKIT_URL.trim().let {
        it.isNotBlank() && !it.equals("UNCONFIGURED", ignoreCase = true) &&
            (it.startsWith("wss://") || it.startsWith("ws://"))
    }
    val livekitEndpointConfigured = BuildConfig.LIVEKIT_TOKEN_ENDPOINT.trim().let {
        it.isNotBlank() && !it.equals("UNCONFIGURED", ignoreCase = true) &&
            (it.startsWith("https://") || it.startsWith("http://"))
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.CloudQueue,
                    contentDescription = null,
                    tint = VibeCyan,
                    modifier = Modifier.size(28.dp)
                )
                Text(
                    text = "Backend & LiveKit Setup",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            StatusIntegrationRow(
                title = "Firebase Auth (Google Sign-In)",
                active = true,
                detail = "Connected via Jetpack Credential Manager & google-services.json."
            )
            StatusIntegrationRow(
                title = "Cloud Firestore Database",
                active = true,
                detail = "Rooms, 9-seat stages, chat, gifts, inbox & notifications sync live."
            )
            StatusIntegrationRow(
                title = "LiveKit Voice Server (Optional)",
                active = livekitUrlConfigured,
                detail = if (livekitUrlConfigured) "Configured in BuildConfig" else "Voice service not configured yet. Optional during preview; set LIVEKIT_URL in AI Studio Secrets when ready."
            )
            StatusIntegrationRow(
                title = "LiveKit Token Backend (Optional)",
                active = livekitEndpointConfigured,
                detail = if (livekitEndpointConfigured) "Configured in BuildConfig" else "Optional during preview; set LIVEKIT_TOKEN_ENDPOINT in AI Studio Secrets when deploying your token server."
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Optional Firebase Console Services",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "• Email/Password & Phone OTP Auth: Enable in Firebase Console → Authentication → Sign-in method.\n" +
                            "• Firebase Storage: Enable Storage bucket in Firebase Console to upload avatar/chat photos across devices.\n" +
                            "• Firebase Cloud Messaging (FCM): Register FCM service for background push notifications.\n" +
                            "• Server-Side Wallet Validation: Add Cloud Functions to enforce atomic server coin minting & IAP receipts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Got it")
            }
            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}

@Composable
private fun StatusIntegrationRow(title: String, active: Boolean, detail: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(
            1.dp,
            if (active) VibeEmerald.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = if (active) VibeEmerald else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(20.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun ReportUserOrRoomDialog(
    targetName: String,
    onDismiss: () -> Unit,
    onSubmit: (reason: String, details: String) -> Unit
) {
    val reasons = listOf("Harassment or Abuse", "Spam or Scam", "Inappropriate Audio/Content", "Impersonation")
    var selectedReason by remember { mutableStateOf(reasons.first()) }
    var details by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Report $targetName") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Select a reason for community moderation review:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                reasons.forEach { reason ->
                    FilterChip(
                        selected = selectedReason == reason,
                        onClick = { selectedReason = reason },
                        label = { Text(reason) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it.take(400) },
                    label = { Text("Additional context (optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(selectedReason, details) },
                modifier = Modifier.testTag("submit_report_button")
            ) {
                Text("Submit Report")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun PurpleMusicFrameOverlay(modifier: Modifier = Modifier, pulseAlpha: Float) {
    val motion = rememberInfiniteTransition(label = "purple_music_frame")
    val sweep by motion.animateFloat(initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "purple_music_sweep")
    Canvas(modifier = modifier) {
        val cx = size.width / 2f; val cy = size.height / 2f
        val radius = size.minDimension * .435f
        val violet = Color(0xFFB34CFF); val electric = Color(0xFF7B16FF)
        drawCircle(violet.copy(alpha = .72f * pulseAlpha), radius, style = Stroke(width = size.minDimension * .035f))
        drawCircle(Color.White.copy(alpha = .82f * pulseAlpha), radius * .94f, style = Stroke(width = size.minDimension * .009f))
        drawCircle(electric.copy(alpha = .55f), radius * 1.04f, style = Stroke(width = size.minDimension * .012f))
        drawArc(brush = Brush.sweepGradient(listOf(Color.Transparent, violet, Color.White, electric, Color.Transparent)),
            startAngle = sweep - 48f, sweepAngle = 92f, useCenter = false,
            topLeft = Offset(cx-radius, cy-radius), size = androidx.compose.ui.geometry.Size(radius*2f, radius*2f),
            style = Stroke(width = size.minDimension * .045f))
        val crown = Path().apply {
            moveTo(cx-radius*.42f, cy-radius*.78f); lineTo(cx-radius*.22f, cy-radius*1.12f)
            lineTo(cx, cy-radius*.84f); lineTo(cx+radius*.22f, cy-radius*1.12f)
            lineTo(cx+radius*.42f, cy-radius*.78f); close()
        }
        drawPath(crown, Brush.linearGradient(listOf(Color.White, violet, electric)))
        val bottom = Path().apply {
            moveTo(cx-radius*.32f, cy+radius*.78f); lineTo(cx, cy+radius*1.12f)
            lineTo(cx+radius*.32f, cy+radius*.78f); close()
        }
        drawPath(bottom, Brush.linearGradient(listOf(electric, violet, Color.White)))
        for (i in 0 until 32) {
            val angle = Math.toRadians(i * 11.25)
            drawCircle(Color(0xFFDCD5F5).copy(alpha=.8f), size.minDimension*.012f,
                Offset(cx+cos(angle).toFloat()*radius*1.01f, cy+sin(angle).toFloat()*radius*1.01f))
        }
        for (i in 0 until 4) {
            val angle = Math.toRadians(sweep.toDouble()+i*90.0)
            val x=cx+cos(angle).toFloat()*radius; val y=cy+sin(angle).toFloat()*radius
            drawCircle(Color.White.copy(alpha=pulseAlpha), size.minDimension*.025f, Offset(x,y))
            drawCircle(violet.copy(alpha=.55f), size.minDimension*.055f, Offset(x,y), style=Stroke(width=size.minDimension*.009f))
        }
        val nx=cx+radius*.47f; val ny=cy+radius*.48f
        val note=Path().apply {
            moveTo(nx,ny-radius*.20f); lineTo(nx+radius*.18f,ny-radius*.25f); lineTo(nx+radius*.18f,ny+radius*.04f)
            cubicTo(nx+radius*.18f,ny+radius*.16f,nx+radius*.02f,ny+radius*.19f,nx-radius*.02f,ny+radius*.10f)
            cubicTo(nx-radius*.06f,ny+radius*.02f,nx+radius*.04f,ny-radius*.03f,nx+radius*.11f,ny+radius*.01f)
            lineTo(nx+radius*.11f,ny-radius*.14f); lineTo(nx,ny-radius*.11f); close()
        }
        drawPath(note, Color.White, style=Stroke(width=size.minDimension*.014f))
        drawCircle(violet, size.minDimension*.035f, Offset(nx-radius*.02f,ny+radius*.11f))
    }
}
