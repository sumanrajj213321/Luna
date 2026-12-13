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
    // Sakura is the only room background. Legacy keys resolve to this asset.
    val entries = listOf(AnimatedRoomBackgroundPreset("sakura", "Sakura"))
    fun find(key: String): AnimatedRoomBackgroundPreset = entries.first()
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

    AsyncImage(
        model = R.drawable.yuna_sakura_8_flowers_8_petals_small,
        imageLoader = gifImageLoader,
        onError = { state -> android.util.Log.e("SakuraRoomBackground", "Unable to load Sakura GIF", state.result.throwable) },
        contentDescription = "Sakura room background",
        modifier = modifier,
        contentScale = contentScale
    )
}
