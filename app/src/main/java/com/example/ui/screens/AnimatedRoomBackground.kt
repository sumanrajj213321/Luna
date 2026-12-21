package com.example.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.GifDecoder
import com.example.R

data class AnimatedRoomBackgroundPreset(val key: String, val label: String)

object AnimatedRoomBackgroundPresets {
    // Keep these keys aligned with the active D1 room_background catalogue.
    val entries = listOf(
        AnimatedRoomBackgroundPreset("scarlet_moon", "Scarlet Moon"),
        AnimatedRoomBackgroundPreset("sakura", "Sakura")
    )
    fun find(key: String): AnimatedRoomBackgroundPreset =
        entries.firstOrNull { it.key == key } ?: entries.first()
}

@Composable
fun AnimatedRoomBackground(
    backgroundKey: String = "sakura",
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current
    // Coil does not animate GIFs unless a GIF decoder is registered explicitly.
    val gifImageLoader = remember(context) {
        ImageLoader.Builder(context)
            .components {
                // Use Coil's dedicated GIF decoder on every Android version.
                // This avoids platform ImageDecoder differences for packaged GIF resources.
                add(GifDecoder.Factory())
            }
            .build()
    }

    val preset = AnimatedRoomBackgroundPresets.find(backgroundKey)
    val imageModel = when (preset.key) {
        "scarlet_moon" -> R.drawable.scarlet_moon
        else -> R.drawable.yuna_sakura_8_flowers_8_petals_small
    }

    AsyncImage(
        model = imageModel,
        imageLoader = gifImageLoader,
        onError = { state -> android.util.Log.e("RoomBackground", "Unable to load room background", state.result.throwable) },
        contentDescription = "Room background: " + preset.label,
        modifier = modifier,
        contentScale = contentScale
    )
}
