package com.example.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import com.example.R

data class AnimatedRoomBackgroundPreset(val key: String, val label: String)
object AnimatedRoomBackgroundPresets {
    // Keep a single shared background; legacy keys resolve to Sakura.
    val entries = listOf(AnimatedRoomBackgroundPreset("sakura", "Sakura"))
    fun find(key: String): AnimatedRoomBackgroundPreset = entries.first()
}
@Composable
fun AnimatedRoomBackground(backgroundKey: String, modifier: Modifier = Modifier) {
    AsyncImage(
        model = R.drawable.yuna_sakura_8_flowers_8_petals_small,
        contentDescription = "Sakura room background",
        modifier = modifier,
        contentScale = ContentScale.Crop
    )
}
