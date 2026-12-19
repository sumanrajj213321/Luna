package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.UserProfile
import com.example.data.model.VibeShopCatalog

@Composable
fun BackpackScreen(
    profile: UserProfile,
    onBack: () -> Unit,
    onEquip: (String, String?) -> Unit
) {
    val frames = VibeShopCatalog.frames.filter { profile.isFrameActive(it.id) }
    val titles = VibeShopCatalog.titles.filter { profile.isTitleActive(it.id) }
    val bubbles = VibeShopCatalog.chatBubbles.filter { it.id in profile.ownedChatBubbleIds }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text("My Backpack", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
        Text(
            "Your purchased frames, titles and chat bubbles. Wear or remove them here.",
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (frames.isEmpty() && titles.isEmpty() && bubbles.isEmpty()) {
                item {
                    Text(
                        "Your Backpack is empty. Items you purchase will appear here.",
                        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
            items(frames, key = { "backpack_frame_${it.id}" }) { frame ->
                val equipped = profile.activeFrameId == frame.id
                val context = LocalContext.current
                val drawableName = frame.id.replace("uploaded_frame_", "yuna_frame_")
                val drawableId = context.resources.getIdentifier(drawableName, "drawable", context.packageName)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = Color(frame.colorArgb).copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, Color(frame.colorArgb).copy(alpha = 0.55f))
                ) {
                    Column(Modifier.fillMaxWidth().padding(7.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.fillMaxWidth().height(76.dp), contentAlignment = Alignment.Center) {
                            if (drawableId != 0) AsyncImage(model = drawableId, contentDescription = "Profile frame preview", modifier = Modifier.size(70.dp), contentScale = ContentScale.Fit)
                        }
                        Text("Profile Frame", style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center, maxLines = 2, minLines = 2)
                        Text("3-day cosmetic", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                        Button(onClick = { onEquip("FRAME", if (equipped) null else frame.id) }, modifier = Modifier.fillMaxWidth()) { Text(if (equipped) "Remove" else "Wear", maxLines = 1) }
                    }
                }
            }
            items(titles, key = { "backpack_title_${it.id}" }) { title ->
                val equipped = title.id in profile.equippedTitleIds
                val artwork = when (title.id) {
                    "boss" -> R.drawable.boss
                    "diamond_duchess" -> R.drawable.diamond_duchess
                    "elite_ruler" -> R.drawable.elite_ruler
                    "pk_king" -> R.drawable.pk_king
                    "pk_queen" -> R.drawable.pk_queen
                    "pure_love" -> R.drawable.pure_love
                    "royal_phantom" -> R.drawable.royal_phantom
                    "singer" -> R.drawable.singer
                    "super_rich" -> R.drawable.super_rich
                    "vibe_master" -> R.drawable.vibe_master
                    "vip_member" -> R.drawable.vip_member
                    else -> 0
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = Color(title.colorArgb).copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, Color(title.colorArgb).copy(alpha = 0.55f))
                ) {
                    Column(Modifier.fillMaxWidth().padding(7.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (artwork != 0) {
                            Image(painterResource(artwork), contentDescription = title.title, modifier = Modifier.fillMaxWidth().height(76.dp), contentScale = ContentScale.Fit)
                        } else {
                            Spacer(Modifier.fillMaxWidth().height(76.dp))
                        }
                        Text(title.title, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center, maxLines = 2, minLines = 2)
                        Text("3 days", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Button(onClick = { onEquip("TITLE", title.id) }, modifier = Modifier.fillMaxWidth()) { Text(if (equipped) "Remove" else "Wear", maxLines = 1) }
                    }
                }
            }
            items(bubbles, key = { "backpack_bubble_${it.id}" }) { bubble ->
                val equipped = profile.activeChatBubbleId == bubble.id
                val context = LocalContext.current
                val drawableName = when (bubble.id) {
                    "star_witch" -> "asset_01_star_witch_transparent"
                    "fire_dragon" -> "asset_02_fire_dragon_transparent"
                    "neon_diamonds" -> "asset_04_neon_diamonds_transparent"
                    "cute_chick_kitty" -> "asset_05_cute_chick_kitty_transparent"
                    "cyber_mecha" -> "asset_06_cyber_mecha_transparent"
                    else -> "asset_08_steampunk_brass_transparent"
                }
                val drawableId = context.resources.getIdentifier(drawableName, "drawable", context.packageName)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = Color(bubble.colorArgb).copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, Color(bubble.colorArgb).copy(alpha = 0.55f))
                ) {
                    Column(Modifier.fillMaxWidth().padding(7.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.fillMaxWidth().height(76.dp), contentAlignment = Alignment.Center) {
                            if (drawableId != 0) Image(painterResource(drawableId), contentDescription = bubble.title, modifier = Modifier.size(70.dp), contentScale = ContentScale.Fit)
                        }
                        Text(bubble.title, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center, maxLines = 2, minLines = 2)
                        Text("Chat Bubble", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                        Button(onClick = { onEquip("CHAT_BUBBLE", if (equipped) null else bubble.id) }, modifier = Modifier.fillMaxWidth()) { Text(if (equipped) "Remove" else "Wear", maxLines = 1) }
                    }
                }
            }
        }
    }
}