package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import kotlin.random.Random

data class AnimatedRoomBackgroundPreset(val key: String, val label: String, val drawableRes: Int)

object AnimatedRoomBackgroundPresets {
    val entries = listOf(
        AnimatedRoomBackgroundPreset("grey", "Grey", R.drawable.bg1_grey),
        AnimatedRoomBackgroundPreset("moonlit_sky", "Moonlit Sky", R.drawable.bg2),
        AnimatedRoomBackgroundPreset("starlight_shore", "Starlight Shore", R.drawable.bg3),
        AnimatedRoomBackgroundPreset("sakura_moon", "Sakura Moon", R.drawable.bg4),
        AnimatedRoomBackgroundPreset("golden_horizon", "Golden Horizon", R.drawable.bg5),
        AnimatedRoomBackgroundPreset("sunset_balcony", "Sunset Balcony", R.drawable.bg6),
        AnimatedRoomBackgroundPreset("cherry_blossom_lane", "Cherry Blossom Lane", R.drawable.bg7),
        AnimatedRoomBackgroundPreset("enchanted_forest", "Enchanted Forest", R.drawable.bg8),
        AnimatedRoomBackgroundPreset("violet_butterfly", "Violet Butterfly", R.drawable.bg9),
        AnimatedRoomBackgroundPreset("twilight_city", "Twilight City", R.drawable.bg10),
        AnimatedRoomBackgroundPreset("skywheel_dusk", "Skywheel Dusk", R.drawable.bg11),
        AnimatedRoomBackgroundPreset("lantern_castle", "Lantern Castle", R.drawable.bg12),
        AnimatedRoomBackgroundPreset("moon_lantern_garden", "Moon Lantern Garden", R.drawable.bg13),
        AnimatedRoomBackgroundPreset("crimson_clouds", "Crimson Clouds", R.drawable.bg14),
        AnimatedRoomBackgroundPreset("alpine_serenity", "Alpine Serenity", R.drawable.bg15),
        AnimatedRoomBackgroundPreset("waterfall_paradise", "Waterfall Paradise", R.drawable.bg16)
    )

    private val nonGreyEntries = entries.drop(1)
    private fun unlockOrder(roomId: String): List<AnimatedRoomBackgroundPreset> =
        nonGreyEntries.shuffled(Random(roomId.hashCode()))

    fun unlockLevel(key: String, roomId: String): Long =
        if (key == "grey") 1L
        else (unlockOrder(roomId).indexOfFirst { it.key == key } + 1).coerceAtLeast(1).toLong()

    fun isUnlocked(key: String, roomId: String, roomLevel: Long): Boolean =
        key == "grey" || roomLevel.coerceIn(1L, 20L) >= unlockLevel(key, roomId)

    fun find(key: String): AnimatedRoomBackgroundPreset =
        entries.firstOrNull { it.key == key } ?: entries.first()
}

@Composable
fun AnimatedRoomBackground(backgroundKey: String, modifier: Modifier = Modifier) {
    val preset = AnimatedRoomBackgroundPresets.find(backgroundKey)
    Image(
        painter = painterResource(id = preset.drawableRes),
        contentDescription = "${preset.label} room background",
        modifier = modifier.fillMaxSize(),
        contentScale = ContentScale.Crop
    )
}
