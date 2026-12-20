package com.example.ui.screens

import com.example.ui.util.formatCoinBalance

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.Image
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.UserProfile
import com.example.data.model.VibeCatalogDefaults
import com.example.data.model.VibeShopCatalog
import com.example.data.model.ShopCosmeticItem
import com.example.data.model.VipTier
import com.example.ui.components.VibeCoinIcon
import com.example.ui.components.VibeAvatar
import com.example.ui.components.VipMiniBadge
import com.example.ui.components.premiumShimmer
import com.example.ui.theme.VibeGold
import com.example.ui.theme.VibeViolet


private const val YUNA_CATALOG_BASE_URL = "https://yuna-catalog.sumanrajj213321.workers.dev"

private suspend fun loadD1ShopItems(type: String): List<ShopCosmeticItem> = withContext(Dispatchers.IO) {
    val user = Firebase.auth.currentUser ?: throw IllegalStateException("Sign in is required.")
    val token = user.getIdToken(false).await().token
        ?: throw IllegalStateException("Could not refresh sign-in token.")
    val connection = URL("$YUNA_CATALOG_BASE_URL/v1/catalog?type=$type").openConnection() as HttpURLConnection
    try {
        connection.requestMethod = "GET"
        connection.connectTimeout = 12000
        connection.readTimeout = 15000
        connection.setRequestProperty("Authorization", "Bearer $token")
        connection.setRequestProperty("Accept", "application/json")
        connection.setRequestProperty("User-Agent", "YunaAndroid/1.0")
        val status = connection.responseCode
        val stream = if (status in 200..299) connection.inputStream else connection.errorStream
        val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        if (status !in 200..299) {
            val message = runCatching { JSONObject(body).optString("error") }.getOrNull().orEmpty()
            throw IllegalStateException(message.ifBlank { "Catalogue request failed ($status)." })
        }
        val rows = JSONObject(body).optJSONArray("items") ?: return@withContext emptyList()
        buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val payload = runCatching { JSONObject(row.optString("payload", "{}")) }.getOrDefault(JSONObject())
                val colorText = payload.optString("colorArgb", "0xFF8B2BFF").removePrefix("0x").removePrefix("#")
                val color = runCatching { java.lang.Long.parseUnsignedLong(colorText, 16) }.getOrDefault(0xFF8B2BFFL)
                add(ShopCosmeticItem(
                    id = row.optString("id"),
                    title = row.optString("name"),
                    coinPrice = row.optLong("price"),
                    colorArgb = color,
                    subtitle = payload.optString("subtitle", payload.optString("description", row.optString("category")))
                ))
            }
        }
    } finally {
        connection.disconnect()
    }
}


private suspend fun loadD1VipTiers(): List<VipTier> = withContext(Dispatchers.IO) {
    val user = Firebase.auth.currentUser ?: throw IllegalStateException("Sign in is required.")
    val token = user.getIdToken(false).await().token
        ?: throw IllegalStateException("Could not refresh sign-in token.")
    val connection = URL("$YUNA_CATALOG_BASE_URL/v1/catalog?type=vip").openConnection() as HttpURLConnection
    try {
        connection.requestMethod = "GET"
        connection.connectTimeout = 12000
        connection.readTimeout = 15000
        connection.setRequestProperty("Authorization", "Bearer $token")
        connection.setRequestProperty("Accept", "application/json")
        connection.setRequestProperty("User-Agent", "YunaAndroid/1.0")
        val status = connection.responseCode
        val stream = if (status in 200..299) connection.inputStream else connection.errorStream
        val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        if (status !in 200..299) {
            val message = runCatching { JSONObject(body).optString("error") }.getOrNull().orEmpty()
            throw IllegalStateException(message.ifBlank { "VIP catalogue request failed ($status)." })
        }
        val rows = JSONObject(body).optJSONArray("items") ?: return@withContext emptyList()
        buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val id = row.optString("id")
                val level = id.removePrefix("vip_").toIntOrNull() ?: continue
                if (level !in 1..12) continue
                val payload = runCatching { JSONObject(row.optString("payload", "{}")) }.getOrDefault(JSONObject())
                val colorText = payload.optString("colorArgb", "0xFF8B2BFF").removePrefix("0x").removePrefix("#")
                val color = runCatching { java.lang.Long.parseUnsignedLong(colorText, 16) }.getOrDefault(0xFF8B2BFFL)
                val benefitsJson = payload.optJSONArray("benefits")
                val benefits = buildList {
                    if (benefitsJson != null) {
                        for (benefitIndex in 0 until benefitsJson.length()) {
                            val benefit = benefitsJson.optString(benefitIndex).trim()
                            if (benefit.isNotEmpty()) add(benefit)
                        }
                    }
                }
                add(VipTier(
                    level = level,
                    title = row.optString("name"),
                    coinPrice = row.optLong("price"),
                    badgeColorHex = color,
                    entranceEffect = payload.optString("arrival"),
                    perks = benefits
                ))
            }
        }.sortedBy { it.level }
    } finally {
        connection.disconnect()
    }
}

@Composable
fun ShopScreen(
    profile: UserProfile,
    onBack: () -> Unit,
    onUpgradeVip: (Int) -> Unit,
    onPurchase: (String, String) -> Unit,
    onEquip: (String, String?) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedDecorationTab by remember { mutableIntStateOf(0) }
    var visibleFrames by remember { mutableStateOf(VibeShopCatalog.frames) }
    var visibleTitles by remember { mutableStateOf(VibeShopCatalog.titles) }
    var visibleVipTiers by remember { mutableStateOf(VibeCatalogDefaults.vipTiers) }
    var catalogLoaded by remember { mutableStateOf(false) }
    var catalogError by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        try {
            val frames = loadD1ShopItems("frame")
            val titles = loadD1ShopItems("title")
            val vipTiers = loadD1VipTiers()
            if (frames.isNotEmpty()) visibleFrames = frames
            if (titles.isNotEmpty()) visibleTitles = titles
            if (vipTiers.isNotEmpty()) visibleVipTiers = vipTiers
            catalogLoaded = frames.isNotEmpty() && titles.isNotEmpty() && vipTiers.isNotEmpty()
        } catch (_: Exception) {
            catalogError = true
        }
    }
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(onClick = onBack) {
                    Icon(androidx.compose.material.icons.Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text("Meowians Shop", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) { VibeCoinIcon(modifier = Modifier.size(20.dp)); Text("${formatCoinBalance(profile.coinBalance)} Coins", color = VibeGold, fontWeight = FontWeight.Bold) }
        }
        if (catalogLoaded) {
            Text("Catalogue synced", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        } else if (catalogError) {
            Text("Showing saved catalogue while connection is unavailable", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("VIP", "Decoration", "Titles").forEachIndexed { index, label ->
                FilterChip(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    label = { Text(label, fontWeight = FontWeight.Bold) }
                )
            }
        }
        if (selectedTab == 1) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            ) {
                listOf("Profile Frame", "Chat Bubble", "Entrance").forEachIndexed { index, label ->
                    FilterChip(
                        selected = selectedDecorationTab == index,
                        onClick = { selectedDecorationTab = index },
                        label = { Text(label, fontWeight = FontWeight.Bold) }
                    )
                }
            }
        }
        Text(
            when (selectedTab) {
                0 -> "Upgrade your VIP level with coins"
                1 -> when (selectedDecorationTab) {
                    0 -> "Premium avatar frames · shown around your profile photo"
                    1 -> "Chat bubble decorations"
                    else -> "Entrance decorations"
                }
                else -> "Profile titles · equip up to 3 at once"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 10.dp)
        )
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (selectedTab) {
                0 -> item(key = "vip_membership_slider") {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(visibleVipTiers, key = { "vip_${it.level}" }) { tier ->
                            val color = Color(tier.badgeColorHex)
                            val owned = profile.isVipActive && profile.vipLevel >= tier.level
                            val badgeRes = when (tier.level) {
                                in 1..12 -> listOf(
                                    R.drawable.v1, R.drawable.v2, R.drawable.v3, R.drawable.v4,
                                    R.drawable.v5, R.drawable.v6, R.drawable.v7, R.drawable.v8,
                                    R.drawable.v9, R.drawable.v10, R.drawable.v11, R.drawable.v12
                                )[tier.level - 1]
                                else -> R.drawable.v12
                            }
                            Surface(
                                modifier = Modifier.width(310.dp),
                                shape = RoundedCornerShape(28.dp),
                                color = Color(0xFFFFFBF5),
                                border = BorderStroke(1.5.dp, color.copy(alpha = 0.8f)),
                                shadowElevation = 8.dp
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text("YUNA • EXCLUSIVE MEMBERSHIP", color = color, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold)
                                    Image(
                                        painter = painterResource(badgeRes),
                                        contentDescription = "${tier.title} badge",
                                        modifier = Modifier.size(176.dp).premiumShimmer(),
                                        contentScale = ContentScale.Fit
                                    )
                                    Text(tier.title, color = color, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
                                    Text("30 DAYS OF PREMIUM STATUS", color = Color(0xFF756A78), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    Text(tier.perks.joinToString("  •  "), color = Color(0xFF4F4655), style = MaterialTheme.typography.bodyMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                                        VibeCoinIcon(modifier = Modifier.size(24.dp))
                                        Text("${tier.coinPrice.toString().reversed().chunked(3).joinToString(",").reversed()} Coins", color = VibeGold, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                                    }
                                    Button(
                                        onClick = { onUpgradeVip(tier.level) },
                                        enabled = !owned && profile.coinBalance >= tier.coinPrice,
                                        modifier = Modifier.fillMaxWidth().height(52.dp),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Color.White)
                                    ) {
                                        Text(if (owned) "OWNED" else if (profile.coinBalance >= tier.coinPrice) "PURCHASE VIP" else "NEED ${tier.coinPrice - profile.coinBalance} MORE COINS", fontWeight = FontWeight.ExtraBold)
                                    }
                                    Text("Swipe left or right • ${tier.level}/12", color = Color(0xFF8B8190), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
                1 -> if (selectedDecorationTab == 0) {
                    if (profile.vibeId.trim().uppercase().removePrefix("VP-") == "102033") {
                        item(key = "official_admin_frame_toggle") {
                            val equipped = profile.officialFrameEquipped
                            FrameGridCard(
                                modifier = Modifier.fillMaxWidth(0.48f),
                                title = "Official Frame",
                                price = 0L,
                                accent = Color(0xFF8B2BFF),
                                status = if (equipped) "Unequip" else "Equip",
                                enabled = true,
                                onClick = {
                                    onEquip("FRAME", if (equipped) "__unequip_super_admin_frame" else "super_admin_frame")
                                },
                                avatarUrl = profile.avatarUrl,
                                frameColorArgb = 0xFF8B2BFF,
                                officialFramePreview = true
                            )
                        }
                    }
                    items(visibleFrames.chunked(4)) { frameRow ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        frameRow.forEach { item ->
                            val owned = profile.isFrameActive(item.id)
                            val equipped = profile.activeFrameId == item.id && owned
                            FrameGridCard(
                                modifier = Modifier.weight(1f),
                                title = if (item.id == "purple_music") "Purple Music" else if (item.id == "newcomer_frame") "NEWCOMER" else item.title,
                                price = item.coinPrice,
                                showPrice = item.id != "newcomer_frame",
                                subtitle = if (item.id == "newcomer_frame") "FREE • 7 DAYS • NO COINS" else null,
                                accent = Color(item.colorArgb),
                                status = when {
                                    equipped -> if (item.id == "newcomer_frame") "Unequip" else "Equipped"
                                    item.id == "newcomer_frame" && !owned -> "FREE"
                                    owned -> "Equip"
                                    else -> "Buy"
                                },
                                enabled = if (item.id == "newcomer_frame") owned else
                                    (equipped || owned || profile.coinBalance >= item.coinPrice),
                                onClick = {
                                    when {
                                        item.id == "newcomer_frame" && !owned -> Unit
                                        equipped -> onEquip("FRAME", null)
                                        owned -> onEquip("FRAME", item.id)
                                        else -> onPurchase("FRAME", item.id)
                                    }
                                },
                                avatarUrl = profile.avatarUrl,
                                frameColorArgb = item.colorArgb,
                                newcomerFramePreview = item.id == "newcomer_frame"
                            )
                        }
                        repeat(4 - frameRow.size) { Spacer(modifier = Modifier.weight(1f)) }
                    }
                }
                } else if (selectedDecorationTab == 1) {
                    item {
                        Text("Chat Bubble decorations will appear here.", modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    }
                } else {
                    item {
                        Text("Entrance decorations will appear here.", modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    }
                }
            }
            if (selectedTab == 2) {
                item(key = "title_equipped_count") {
                    Text(
                        "Equipped: ${profile.equippedTitleIds.size.coerceAtMost(3)}/3",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
                items(visibleTitles.chunked(3), key = { row -> row.first().id }) { titleRow ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        titleRow.forEach { title ->
                            val owned = profile.isTitleActive(title.id)
                            val equipped = title.id in profile.equippedTitleIds
                            val titleSlotsFull = profile.equippedTitleIds.size >= 3 && !equipped
                            val artwork = when (title.id) {
                                "diamond_soul" -> R.drawable.diamond_soul
                                "heart_keeper" -> R.drawable.heart_keeper
                                "meowians" -> R.drawable.meowians
                                "power_speaker" -> R.drawable.power_speaker_transparent
                                "royal_elite" -> R.drawable.royal_elite_transparent
                                "star_voyager" -> R.drawable.star_voyager
                                "vibe_icon" -> R.drawable.vibe_icon
                                "voice_legend" -> R.drawable.voice_legend
                                else -> 0
                            }
                            TitleShopCard(
                                modifier = Modifier.weight(1f),
                                title = title.title,
                                artworkRes = artwork,
                                price = title.coinPrice,
                                accent = Color(title.colorArgb),
                                status = if (equipped) "Unequip" else if (titleSlotsFull) "3/3 Full" else if (owned) "Equip" else "Buy",
                                enabled = equipped || (owned && !titleSlotsFull) || (!owned && profile.coinBalance >= title.coinPrice),
                                onClick = {
                                    if (owned) onEquip("TITLE", title.id)
                                    else onPurchase("TITLE", title.id)
                                }
                            )
                        }
                        repeat(3 - titleRow.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            if (selectedTab == 1 && profile.isFrameActive(profile.activeFrameId)) {
                item {
                    Button(onClick = { onEquip("FRAME", null) }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = VibeViolet)) {
                        Text("Remove equipped frame")
                    }
                }
            }
        }
    }
}

@Composable
private fun TitleShopCard(
    modifier: Modifier = Modifier,
    title: String,
    artworkRes: Int,
    price: Long,
    accent: Color,
    status: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.08f),
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 5.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (artworkRes != 0) {
                Image(
                    painter = painterResource(artworkRes),
                    contentDescription = title,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    contentScale = ContentScale.Fit
                )
            }
            Text(title, style = MaterialTheme.typography.labelMedium, color = accent, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("3 days", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                VibeCoinIcon(modifier = Modifier.size(13.dp))
                Text("$price", style = MaterialTheme.typography.labelSmall, color = VibeGold, fontWeight = FontWeight.Bold, maxLines = 1)
            }
            Button(
                onClick = onClick,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth().height(27.dp),
                contentPadding = PaddingValues(horizontal = 2.dp, vertical = 0.dp),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black)
            ) {
                Text(status, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
    }
}

@Composable
private fun BadgeGridCard(
    modifier: Modifier,
    badge: ShopCosmeticItem,
    owned: Boolean,
    equipped: Boolean,
    canEquip: Boolean,
    canAfford: Boolean,
    onClick: () -> Unit
) {
    val accent = Color(badge.colorArgb)
    Column(
        modifier = modifier.padding(horizontal = 5.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        BadgeArtwork(badgeId = badge.id, badgeSize = 104.dp, animated = false)
        Text(badge.title, style = MaterialTheme.typography.labelMedium, color = accent, fontWeight = FontWeight.Bold, maxLines = 2, minLines = 2)
        if (badge.coinPrice > 0L) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            VibeCoinIcon(modifier = Modifier.size(13.dp))
            Text("${badge.coinPrice}", style = MaterialTheme.typography.labelSmall, color = VibeGold, fontWeight = FontWeight.Bold)
        } else Text("FREE", style = MaterialTheme.typography.labelSmall, color = VibeGold, fontWeight = FontWeight.Bold)
        Button(onClick = onClick, enabled = if (owned) canEquip else canAfford, modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 2.dp, vertical = 5.dp), shape = RoundedCornerShape(9.dp), colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black)) {
            Text(when { equipped -> "Remove"; owned && !canEquip -> "6/6 Full"; owned -> "Equip"; canAfford -> "Buy"; else -> "Need coins" }, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

@Composable
private fun FrameGridCard(
    modifier: Modifier = Modifier,
    title: String,
    price: Long,
    accent: Color,
    status: String,
    showPrice: Boolean = true,
    subtitle: String? = null,
    enabled: Boolean,
    onClick: () -> Unit,
    avatarUrl: String,
    frameColorArgb: Long,
    officialFramePreview: Boolean = false,
    newcomerFramePreview: Boolean = false
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            VibeAvatar(
                avatarUrl = avatarUrl,
                username = "Preview",
                size = 48.dp,
                frameColorArgb = frameColorArgb,
                newcomerFrame = newcomerFramePreview
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = accent,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                minLines = 2
            )
            if (title == "Purple Music") {
                Text("3D", style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.ExtraBold)
            }
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold, maxLines = 2)
            }
            if (showPrice) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    VibeCoinIcon(modifier = Modifier.size(14.dp))
                    Text("$price", style = MaterialTheme.typography.labelSmall, color = VibeGold, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
            Button(
                onClick = onClick,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 2.dp, vertical = 5.dp),
                shape = RoundedCornerShape(9.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black)
            ) {
                Text(status, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
    }
}

@Composable
private fun ShopCard(
    title: String,
    subtitle: String,
    price: Long,
    accent: Color,
    status: String,
    enabled: Boolean,
    onClick: () -> Unit,
    icon: String,
    vipLevel: Int? = null,
    previewAvatarUrl: String = "",
    previewFrameColorArgb: Long? = null
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = accent.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (previewFrameColorArgb != null) {
                VibeAvatar(
                    avatarUrl = previewAvatarUrl,
                    username = "Preview",
                    size = 58.dp,
                    frameColorArgb = previewFrameColorArgb
                )
            } else if (vipLevel != null) {
                VipMiniBadge(vipLevel = vipLevel.toLong())
            } else {
                Text(icon, style = MaterialTheme.typography.headlineMedium)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = accent, fontWeight = FontWeight.ExtraBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) { VibeCoinIcon(modifier = Modifier.size(18.dp)); Text("$price Coins", style = MaterialTheme.typography.labelLarge, color = VibeGold, fontWeight = FontWeight.Bold) }
            }
            Button(
                onClick = onClick,
                enabled = enabled,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black)
            ) {
                Text(status, fontWeight = FontWeight.Bold)
            }
        }
    }
}
