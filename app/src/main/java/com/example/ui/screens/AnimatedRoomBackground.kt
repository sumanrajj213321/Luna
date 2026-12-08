package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.yuna.R

data class AnimatedRoomBackgroundPreset(val key: String, val label: String)
object AnimatedRoomBackgroundPresets {
    val entries = listOf(AnimatedRoomBackgroundPreset("scarlet_moon", "Scarlet Moon"))
    fun find(key: String): AnimatedRoomBackgroundPreset = entries.first()
}
@Composable
fun AnimatedRoomBackground(backgroundKey: String, modifier: Modifier = Modifier) {
    Image(painter = painterResource(id = R.drawable.scarlet_moon), contentDescription = "Scarlet Moon room background", modifier = modifier.fillMaxSize(), contentScale = ContentScale.Crop)
}
