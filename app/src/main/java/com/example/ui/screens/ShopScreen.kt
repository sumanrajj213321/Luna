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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.ui.components.VibeCoinIcon
import com.example.ui.components.VibeAvatar
import com.example.ui.components.VipMiniBadge
import com.example.ui.components.premiumShimmer
import com.example.ui.theme.VibeGold
import com.example.ui.theme.VibeViolet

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
    var showPurchaseSuccess by remember { mutableStateOf(false) }
    var previousOwnedFrames by remember { mutableStateOf(profile.ownedFrameIds) }
    var previousOwnedTitles by remember { mutableStateOf(profile.ownedTitleIds) }
    LaunchedEffect(profile.ownedFrameIds, profile.ownedTitleIds) {
        val newFramePurchased = profile.ownedFrameIds.any { it !in previousOwnedFrames }
        val newTitlePurchased = profile.ownedTitleIds.any { it !in previousOwnedTitles }
        if (newFramePurchased || newTitlePurchased) showPurchaseSuccess = true
        previousOwnedFrames = profile.ownedFrameIds
        previousOwnedTitles = profile.ownedTitleIds
    }
    val visibleFrames = VibeShopCatalog.frames
    if (showPurchaseSuccess) {
        AlertDialog(
            onDismissRequest = { showPurchaseSuccess = false },
            title = { Text("Successfully purchased!") },
            text = { Text("Check your bagpack.") },
            confirmButton = {
                Button(onClick = {
                    showPurchaseSuccess = false
                    selectedTab = 3
                }) { Text("Check your bagpack") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showPurchaseSuccess = false }) {
                    Text("Close")
                }
            }
        )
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
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("VIP", "Decoration", "Titles", "Bagpack").forEachIndexed { index, label ->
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
                2 -> "Profile titles · manage your purchased titles"
                else -> "Your purchased frames and titles"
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
                        items(VibeCatalogDefaults.vipTiers, key = { "vip_${it.level}" }) { tier ->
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
                                status = if (equipped) "Remove" else "Wear",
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
                    items(visibleFrames.chunked(3)) { frameRow ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        frameRow.forEach { item ->
                            val owned = profile.isFrameActive(item.id)
                            val equipped = profile.activeFrameId == item.id && owned
                            FrameArtworkGridCard(
                                modifier = Modifier.weight(1f),
                                title = item.title,
                                imageRes = listOf(
                                    R.drawable.profile_frame_01, R.drawable.profile_frame_02,
                                    R.drawable.profile_frame_03, R.drawable.profile_frame_04,
                                    R.drawable.profile_frame_05, R.drawable.profile_frame_06,
                                    R.drawable.profile_frame_07, R.drawable.profile_frame_08,
                                    R.drawable.profile_frame_09, R.drawable.profile_frame_10,
                                    R.drawable.profile_frame_11, R.drawable.profile_frame_12,
                                    R.drawable.profile_frame_13
                                )[visibleFrames.indexOf(item)],
                                price = item.coinPrice,
                                accent = Color(item.colorArgb),
                                status = when {
                                    equipped -> "Remove"
                                    owned -> "Wear"
                                    else -> "Buy"
                                },
                                enabled = equipped || owned || profile.coinBalance >= item.coinPrice,
                                onClick = {
                                    when {
                                        equipped -> onEquip("FRAME", null)
                                        owned -> onEquip("FRAME", item.id)
                                        else -> onPurchase("FRAME", item.id)
                                    }
                                }
                            )
                        }
                        repeat(3 - frameRow.size) { Spacer(modifier = Modifier.weight(1f)) }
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
                        "Equipped: ${profile.equippedTitleIds.size.coerceAtMost(6)}/6",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
                items(VibeShopCatalog.titles.chunked(3), key = { row -> row.first().id }) { titleRow ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        titleRow.forEach { title ->
                            val owned = profile.isTitleActive(title.id)
                            val equipped = title.id in profile.equippedTitleIds
                            val titleSlotsFull = profile.equippedTitleIds.size >= 6 && !equipped
                            val artwork = when (title.id) {
                                "pure_love" -> R.drawable.pure_love
                                "verified_host" -> R.drawable.verified_host
                                "verified_singer" -> R.drawable.verified_singer
                                "vibe_king" -> R.drawable.vibe_king
                                "vibe_master" -> R.drawable.vibe_master
                                "vip_member" -> R.drawable.vip_member
                                "voice_host" -> R.drawable.voice_host
                                else -> R.drawable.pure_love
                            }
                            TitleShopCard(
                                modifier = Modifier.weight(1f),
                                title = title.title,
                                artworkRes = artwork,
                                price = title.coinPrice,
                                accent = Color(title.colorArgb),
                                status = if (equipped) "Remove" else if (titleSlotsFull) "6/6 Full" else if (owned) "Wear" else "Buy",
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

            if (selectedTab == 3) {
                item(key = "bagpack_header") {
                    Text("MY BAGPACK", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 6.dp, bottom = 4.dp))
                    Text("Purchased items stay here after you remove them from your profile.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                val ownedFrames = VibeShopCatalog.frames.filter { profile.isFrameActive(it.id) }
                val ownedTitles = VibeShopCatalog.titles.filter { profile.isTitleActive(it.id) }
                if (ownedFrames.isEmpty() && ownedTitles.isEmpty()) {
                    item(key = "bagpack_empty") {
                        Text("Your bagpack is empty. Purchased frames and titles will appear here.", modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                items(ownedFrames, key = { "bag_frame_${it.id}" }) { frame ->
                    val equipped = profile.activeFrameId == frame.id
                    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), color = Color(frame.colorArgb).copy(alpha = 0.08f), border = BorderStroke(1.dp, Color(frame.colorArgb).copy(alpha = 0.55f))) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Image(painter = painterResource(listOf(R.drawable.profile_frame_01, R.drawable.profile_frame_02, R.drawable.profile_frame_03, R.drawable.profile_frame_04, R.drawable.profile_frame_05, R.drawable.profile_frame_06, R.drawable.profile_frame_07, R.drawable.profile_frame_08, R.drawable.profile_frame_09, R.drawable.profile_frame_10, R.drawable.profile_frame_11, R.drawable.profile_frame_12, R.drawable.profile_frame_13)[VibeShopCatalog.frames.indexOf(frame)]), contentDescription = frame.title, modifier = Modifier.size(64.dp), contentScale = ContentScale.Fit)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(frame.title, fontWeight = FontWeight.Bold)
                                Text("Profile Frame", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Button(onClick = { onEquip("FRAME", if (equipped) null else frame.id) }, colors = ButtonDefaults.buttonColors(containerColor = Color(frame.colorArgb))) { Text(if (equipped) "Remove" else "Wear") }
                        }
                    }
                }
                items(ownedTitles, key = { "bag_title_${it.id}" }) { title ->
                    val equipped = title.id in profile.equippedTitleIds
                    val artwork = when (title.id) {
                        "pure_love" -> R.drawable.pure_love
                        "verified_host" -> R.drawable.verified_host
                        "verified_singer" -> R.drawable.verified_singer
                        "vibe_king" -> R.drawable.vibe_king
                        "vibe_master" -> R.drawable.vibe_master
                        "vip_member" -> R.drawable.vip_member
                        "voice_host" -> R.drawable.voice_host
                        else -> R.drawable.pure_love
                    }
                    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), color = Color(title.colorArgb).copy(alpha = 0.08f), border = BorderStroke(1.dp, Color(title.colorArgb).copy(alpha = 0.55f))) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Image(painter = painterResource(artwork), contentDescription = title.title, modifier = Modifier.size(64.dp), contentScale = ContentScale.Fit)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(title.title, fontWeight = FontWeight.Bold)
                                Text("Profile Title", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Button(onClick = { onEquip("TITLE", title.id) }, colors = ButtonDefaults.buttonColors(containerColor = Color(title.colorArgb))) { Text(if (equipped) "Remove" else "Wear") }
                        }
                    }
                }
            }
            if (selectedTab == 1 && profile.isFrameActive(profile.activeFrameId)) {
                item {
                    Button(onClick = { onEquip("FRAME", null) }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = VibeViolet)) {
                        Text("Remove")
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
            Text(when { equipped -> "Remove"; owned && !canEquip -> "6/6 Full"; owned -> "Wear"; canAfford -> "Buy"; else -> "Need coins" }, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1)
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


@Composable
private fun FrameArtworkGridCard(
    modifier: Modifier,
    title: String,
    imageRes: Int,
    price: Long,
    accent: Color,
    status: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Column(modifier = modifier.padding(horizontal = 4.dp, vertical = 8.dp), horizontalAlignment = Alignment.Start, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Surface(shape = RoundedCornerShape(14.dp), color = accent.copy(alpha = 0.12f), modifier = Modifier.fillMaxWidth()) {
            Image(painter = painterResource(imageRes), contentDescription = title, modifier = Modifier.fillMaxWidth().height(132.dp).padding(5.dp), contentScale = ContentScale.Fit)
        }
        Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 2, minLines = 2, overflow = TextOverflow.Ellipsis)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            VibeCoinIcon(modifier = Modifier.size(16.dp))
            Text(price.toString(), style = MaterialTheme.typography.titleSmall, color = VibeGold, fontWeight = FontWeight.Bold)
        }
        Button(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp), shape = RoundedCornerShape(8.dp)) {
            Text(status, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}
