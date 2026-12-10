package com.example.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.UserProfile
import com.example.data.model.CharmProgression
import com.example.ui.components.CharmEmblem
import com.example.ui.components.VipMiniBadge
import com.example.util.countryFlagEmoji

private val ProfileInk = Color(0xFF2D2438)
private val ProfileMuted = Color(0xFF6E657A)
private val ProfilePink = Color(0xFFC95B8A)
private val ProfileGold = Color(0xFFF5C84C)

data class UserProfileUiState(
    val userId: String? = null,
    val userName: String? = null,
    val avatarUrl: String? = null,
    val coverUrl: String? = null,
    val frameUrl: String? = null,
    val isOnline: Boolean? = null,
    val activeRoomId: String? = null,
    val gender: String? = null,
    val vipLevel: Int? = null,
    val country: String? = null,
    val flagEmoji: String? = null,
    val level: Long? = null,
    val traits: List<String> = emptyList(),
    val charmsCount: Long? = null,
    val charmRank: String? = null,
    val followersCount: Long? = null,
    val followingCount: Long? = null,
    val voiceIntroUrl: String? = null,
    val voiceIntroDurationSec: Int? = null,
    val signatureText: String? = null,
    val badges: List<ProfileBadgeUi> = emptyList(),
    val cpName: String? = null,
    val cpLevel: Int? = null,
    val visitors: List<ProfileVisitorUi> = emptyList(),
    val topGuardName: String? = null,
    val guardRank: Int? = null
) {
    companion object {
        fun from(profile: UserProfile, charms: Long, charmRank: String) = UserProfileUiState(
            userId = profile.vibeId.ifBlank { profile.userId },
            userName = profile.username,
            avatarUrl = profile.avatarUrl,
            coverUrl = profile.coverUrl,
            isOnline = profile.online && profile.showOnlineStatus,
            gender = profile.gender,
            vipLevel = if (profile.isVipActive) profile.vipLevel.toInt() else 0,
            country = profile.location.takeIf { it.isNotBlank() },
            flagEmoji = countryFlagEmoji(profile.location),
            level = com.example.data.model.LevelProgression.levelForXp(profile.xp),
            traits = profile.profileTags,
            charmsCount = charms,
            charmRank = charmRank,
            followersCount = profile.followersCount,
            followingCount = profile.followingCount,
            signatureText = profile.bio.takeIf { it.isNotBlank() },
            badges = profile.activeBadgeIds.map { ProfileBadgeUi(id = it) }
        )
    }
}

data class ProfileBadgeUi(val id: String, val imageUrl: String? = null)
data class ProfileVisitorUi(val userId: String, val name: String? = null, val avatarUrl: String? = null)

@Composable
fun YunaProfileContent(
    state: UserProfileUiState,
    onCopyId: () -> Unit,
    onEdit: () -> Unit,
    onWallet: () -> Unit,
    onStore: () -> Unit,
    onVip: () -> Unit,
    onBackpack: () -> Unit,
    onPlayVoiceIntro: (String) -> Unit,
    onRecordVoiceIntro: () -> Unit,
    onSettings: () -> Unit,
    onFollowers: () -> Unit,
    onFollowing: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().background(Color(0xFFFAF8F6)),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp).height(166.dp)) {
            Box(
                Modifier.fillMaxWidth().height(146.dp).clip(RoundedCornerShape(13.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFFE5DDF5), Color(0xFFF6DCE8))))
            ) {
                if (!state.coverUrl.isNullOrBlank()) {
                    AsyncImage(model = state.coverUrl, contentDescription = "Profile cover", modifier = Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                }
            }
            if (!state.flagEmoji.isNullOrBlank()) {
                Text(
                    text = state.flagEmoji,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(end = 10.dp, bottom = 7.dp),
                    fontSize = 25.sp,
                    lineHeight = 28.sp
                )
            }
            Surface(
                modifier = Modifier.align(Alignment.TopEnd).padding(9.dp).size(48.dp).clickable(onClick = onSettings),
                shape = RoundedCornerShape(13.dp),
                color = Color(0xFF3B185F),
                border = androidx.compose.foundation.BorderStroke(2.dp, ProfileGold),
                shadowElevation = 7.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Settings, contentDescription = "Profile settings", tint = ProfileGold, modifier = Modifier.size(25.dp))
                }
            }
            Box(Modifier.align(Alignment.BottomStart).padding(start = 4.dp)) {
                Box(Modifier.size(82.dp).background(Brush.linearGradient(listOf(ProfileGold, Color(0xFFFFF0B3), Color(0xFFB78337))), CircleShape).padding(4.dp)) {
                    Box(Modifier.fillMaxSize().background(Color.White, CircleShape).padding(3.dp).clip(CircleShape)) {
                        if (!state.avatarUrl.isNullOrBlank()) {
                            AsyncImage(model = state.avatarUrl, contentDescription = "User avatar", modifier = Modifier.fillMaxSize().clip(CircleShape), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                        } else {
                            Box(Modifier.fillMaxSize().background(Color(0xFFE9DDF3)), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Person, contentDescription = null, tint = Color(0xFF8A6A9C), modifier = Modifier.size(46.dp))
                            }
                        }
                    }
                }
                Text("✦", modifier = Modifier.align(Alignment.TopStart).offset(x = (-6).dp, y = 12.dp), color = ProfileGold, fontSize = 21.sp)
                Text("✦", modifier = Modifier.align(Alignment.TopEnd).offset(x = 6.dp, y = 12.dp), color = ProfileGold, fontSize = 21.sp)
                if (state.isOnline == true) {
                    Box(Modifier.align(Alignment.BottomEnd).size(25.dp).background(Color.White, CircleShape).padding(3.dp).background(Color(0xFF10B981), CircleShape))
                }
            }
            if (!state.activeRoomId.isNullOrBlank()) {
                Surface(
                    modifier = Modifier.align(Alignment.BottomStart).padding(start = 126.dp, bottom = 10.dp).clickable { },
                    shape = CircleShape,
                    color = Color.Transparent,
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = .55f))
                ) {
                    Row(
                        Modifier.background(Brush.horizontalGradient(listOf(Color(0xFFE84393), Color(0xFF3B82F6), Color(0xFF00CFE8)))).padding(horizontal = 13.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Mic, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Text("Live in Room ${state.activeRoomId}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                        Icon(Icons.Default.GraphicEq, null, tint = Color.White, modifier = Modifier.size(17.dp))
                    }
                }
            }
        }

        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(state.userName.orEmpty(), color = ProfilePink, fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                when (state.gender?.uppercase()) {
                    "FEMALE", "GIRL" -> Icon(Icons.Default.Female, null, tint = Color(0xFFE84393), modifier = Modifier.size(23.dp).graphicsLayer { scaleX = 1.08f; scaleY = 1.08f })
                    "MALE", "BOY" -> Icon(Icons.Default.Male, null, tint = Color(0xFF2563EB), modifier = Modifier.size(23.dp).graphicsLayer { scaleX = 1.08f; scaleY = 1.08f })
                }
                if (state.vipLevel == 8) {
                    VipMiniBadge(8L)
                } else if ((state.vipLevel ?: 0) > 0) {
                    Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFF7C3AED)) {
                        Text("V${state.vipLevel}", modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp), color = Color.White, fontWeight = FontWeight.Black, fontSize = 11.sp)
                    }
                }
                Spacer(Modifier.weight(1f))
                Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFFE7D8F7)) {
                    Text("Lv.${state.level ?: 1}", modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), color = Color(0xFF6E3B9E), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("ID: ${state.userId.orEmpty().removePrefix("VP-")}", modifier = Modifier.clickable(onClick = onCopyId), color = ProfileInk, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Icon(Icons.Default.ContentCopy, contentDescription = "Copy user ID", tint = ProfileMuted, modifier = Modifier.size(15.dp).clickable(onClick = onCopyId))
            }
            Text("✎  Edit Profile", modifier = Modifier.clickable(onClick = onEdit), color = ProfileMuted, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        }

        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            ProfileQuickAction(Icons.Default.AccountBalanceWallet, "Wallet", onWallet)
            ProfileQuickAction(Icons.Default.Storefront, "Store", onStore)
            ProfileQuickAction(Icons.Default.WorkspacePremium, "VIP Center", onVip)
            ProfileQuickAction(Icons.Default.Backpack, "Backpack", onBackpack)
        }

        if (state.traits.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                state.traits.forEach { trait ->
                    Surface(shape = CircleShape, color = Color.White, border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2B6C9))) {
                        val sakuraTransition = androidx.compose.animation.core.rememberInfiniteTransition(label = "profile_trait_sakura")
                        val sakuraAlpha by sakuraTransition.animateFloat(
                            initialValue = 0.45f,
                            targetValue = 1f,
                            animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                                animation = androidx.compose.animation.core.tween(1400, easing = androidx.compose.animation.core.LinearEasing),
                                repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
                            ),
                            label = "sakura_glow"
                        )
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text("🌸", modifier = Modifier.graphicsLayer { alpha = sakuraAlpha }, fontSize = 10.sp)
                            Text(trait, color = ProfilePink, fontSize = 10.sp)
                        }
                    }
                }
            }
        }

        Surface(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp).shadow(3.dp, RoundedCornerShape(20.dp)),
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFFD8D6DC),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF8E8A99))
        ) {
            Row(Modifier.background(Brush.horizontalGradient(listOf(Color(0xFFD8D6DC), Color(0xFFF1EFF4), Color(0xFFB8B5C0)))).padding(vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1.2f).clickable { }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val charmLevel = CharmProgression.levelFor(state.charmsCount ?: 0L).toInt().coerceAtLeast(1)
                        CharmEmblem(level = charmLevel, size = 39.dp, showRankLabel = true)
                        Spacer(Modifier.width(7.dp))
                        Column {
                            Text("CHARMS", color = Color(0xFF6E3B9E), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text((state.charmsCount ?: 0L).toString(), color = ProfileInk, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Box(Modifier.width(1.dp).height(47.dp).background(Color(0xFFAAA6B1)))
                ProfileStatBlock(state.followersCount ?: 0L, "Followers", Modifier.weight(1f), onFollowers)
                Box(Modifier.width(1.dp).height(47.dp).background(Color(0xFFAAA6B1)))
                ProfileStatBlock(state.followingCount ?: 0L, "Following", Modifier.weight(1f), onFollowing)
            }
        }

        if (!state.voiceIntroUrl.isNullOrBlank()) {
            Row(
                Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp).clip(RoundedCornerShape(18.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFFEFE6FA), Color(0xFFE7F3FA))))
                    .clickable { onPlayVoiceIntro(state.voiceIntroUrl) }.padding(horizontal = 13.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Text("Voice Intro", color = ProfileInk, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Text("${state.voiceIntroDurationSec ?: 0}s", color = ProfileMuted, fontSize = 12.sp)
                ProfileWaveform(Modifier.weight(1f))
                Surface(shape = CircleShape, color = Color.White.copy(alpha = .8f), border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFD7B9E9))) {
                    Text("Tap to listen 🎵", modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), color = Color(0xFF6E3B9E), fontSize = 11.sp)
                }
            }
        } else {
            OutlinedButton(onClick = onRecordVoiceIntro, modifier = Modifier.padding(horizontal = 18.dp)) {
                Icon(Icons.Default.Mic, null)
                Spacer(Modifier.width(7.dp))
                Text("Record Voice Intro")
            }
        }

        if (!state.signatureText.isNullOrBlank()) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("❝", color = ProfilePink, fontSize = 30.sp, fontWeight = FontWeight.Black)
                    Spacer(Modifier.width(8.dp))
                    Text("Signature", color = ProfileInk, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                }
                Text(state.signatureText, color = ProfileInk, fontSize = 16.sp, modifier = Modifier.padding(start = 12.dp))
            }
        }

        if (state.badges.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp).horizontalScroll(rememberScrollState()).clip(CircleShape).background(Color(0xFFECE8F0)).padding(horizontal = 10.dp, vertical = 7.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                state.badges.forEach { badge ->
                    if (!badge.imageUrl.isNullOrBlank()) {
                        AsyncImage(model = badge.imageUrl, contentDescription = badge.id, modifier = Modifier.size(62.dp), contentScale = androidx.compose.ui.layout.ContentScale.Fit)
                    } else {
                        Icon(Icons.Default.MilitaryTech, contentDescription = badge.id, tint = ProfilePink, modifier = Modifier.size(45.dp))
                    }
                }
            }
        }

        if (state.cpName != null || state.visitors.isNotEmpty() || state.topGuardName != null) {
            Surface(Modifier.fillMaxWidth().padding(horizontal = 18.dp), shape = RoundedCornerShape(22.dp), color = Color(0xFFFFF9FC), border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE9D6E4))) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Profile Overview", color = ProfileInk, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("Recent Visitors", color = ProfileMuted, fontSize = 12.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        if (state.cpName != null) Text("💞 CP: ${state.cpName} (Level ${state.cpLevel ?: 1})", color = ProfileInk, fontSize = 12.sp)
                        if (state.topGuardName != null) Text("👑 Top Guard: ${state.topGuardName} (Rank ${state.guardRank ?: 0})", color = ProfileInk, fontSize = 12.sp)
                    }
                    if (state.visitors.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy((-10).dp)) {
                            state.visitors.take(8).forEach { visitor ->
                                AsyncImage(model = visitor.avatarUrl, contentDescription = visitor.name ?: visitor.userId, modifier = Modifier.size(34.dp).clip(CircleShape).background(Color(0xFFE7D8F7)).border(2.dp, Color.White, CircleShape), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileQuickAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Column(Modifier.width(76.dp).clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(vertical = 7.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Icon(icon, null, tint = ProfilePink, modifier = Modifier.size(31.dp))
        Text(label, color = ProfileInk, fontSize = 12.sp, maxLines = 1)
    }
}

@Composable
private fun ProfileStatBlock(value: Long, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(modifier.clickable(onClick = onClick).padding(vertical = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value.toString(), color = ProfileInk, fontSize = 21.sp, fontWeight = FontWeight.Medium)
        Text(label, color = ProfileInk, fontSize = 11.sp)
    }
}

@Composable
private fun ProfileWaveform(modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
        val heights = listOf(8, 14, 20, 11, 25, 17, 9, 22, 13, 19, 7, 15, 23, 10)
        heights.forEachIndexed { index, height ->
            Box(Modifier.width(2.dp).height(height.dp).clip(CircleShape).background(if (index % 3 == 0) Color(0xFFEC4899) else Color(0xFF8B5CF6)))
        }
    }
}
