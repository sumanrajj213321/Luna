package com.example.tagsspace.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.ImageLoader
import coil.decode.GifDecoder
import androidx.compose.ui.platform.LocalContext
import com.example.tagsspace.model.BondType
import com.example.tagsspace.model.BondUser
import com.example.tagsspace.model.CoinGift
import com.example.tagsspace.model.ExclusiveBond
import com.example.tagsspace.theme.BondThemes
import com.example.tagsspace.ui.components.BondEmblemIcon
import com.example.tagsspace.ui.components.CpBannerCard
import com.example.tagsspace.ui.components.SendCoinGiftDialog
import com.example.ui.components.VibeAvatar

enum class IntimateSpaceVariant {
    STANDARD,  // Red Bow, Blue Glove, Green Clover
    GALAXY,    // Purple Puzzle, Cosmic wallpaper, Editable quote
    CP         // CP LV10 pink/gold banner, Become CP already, Heart card
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IntimateSpaceScreen(
    partnerA: BondUser,
    partnerBName: String,
    partnerBAvatarUrl: String,
    partnerBUserId: String = "",
    partnerBGender: String = "",
    bondType: BondType,
    level: Int,
    intimacyPoints: Long,
    daysTogether: Int,
    startedAt: String,
    isTopLevel: Boolean = false,
    note: String? = null,
    backgroundImageUrl: String? = null,
    cpBond: ExclusiveBond? = null,
    userCoinBalance: Long = 650000L,
    onSendGift: ((CoinGift) -> Unit)? = null,
    onTopUpCoins: (() -> Unit)? = null,
    onBreakRelationship: (() -> Unit)? = null,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coupleRingLoader = remember(context) { ImageLoader.Builder(context).components { add(GifDecoder.Factory()) }.build() }

    BackHandler { onBack() }

    val dynamicLevel = BondThemes.calculateLevelFromPoints(intimacyPoints).coerceAtLeast(level)

    fun normalizedGender(value: String): String = when (value.trim().lowercase()) {
        "male", "m", "man", "boy" -> "male"
        "female", "f", "woman", "girl" -> "female"
        else -> ""
    }
    val genderA = normalizedGender(partnerA.gender)
    val genderB = normalizedGender(partnerBGender)
    val isMaleFemaleCouple = bondType == BondType.CP &&
        ((genderA == "male" && genderB == "female") ||
         (genderA == "female" && genderB == "male"))
    val variant = when {
        bondType == BondType.CP -> IntimateSpaceVariant.CP
        bondType == BondType.CONFIDENT || !backgroundImageUrl.isNullOrEmpty() -> IntimateSpaceVariant.GALAXY
        else -> IntimateSpaceVariant.STANDARD
    }

    var currentNote by remember { mutableStateOf(note ?: "⚡") }
    var showEditNoteDialog by remember { mutableStateOf(false) }
    var showSendGiftDialog by remember { mutableStateOf(false) }
    var showBreakRelationshipConfirmation by remember { mutableStateOf(false) }
    var heartCount by remember { mutableIntStateOf(0) }

    val themePrimary = BondThemes.getPrimaryColor(bondType, dynamicLevel)
    val lightBg = BondThemes.getLightBgColor(bondType)
    val progress = BondThemes.calculateProgress(intimacyPoints, dynamicLevel)

    val animatedFraction by animateFloatAsState(
        targetValue = progress.fraction,
        animationSpec = tween(durationMillis = 800),
        label = "progress"
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = when (variant) {
            IntimateSpaceVariant.GALAXY -> Color(0xFF0F0B1E)
            IntimateSpaceVariant.CP -> Color(0xFFF6F0FD)
            IntimateSpaceVariant.STANDARD -> lightBg
        },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Intimate Space",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            color = if (variant == IntimateSpaceVariant.GALAXY) Color.White else Color(0xFF0F172A)
                        )
                        if (variant != IntimateSpaceVariant.CP) {
                            Text(
                                text = "${bondType.label} since $startedAt",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (variant == IntimateSpaceVariant.GALAXY) Color(0xFFC084FC) else Color(0xFF64748B)
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = if (variant == IntimateSpaceVariant.GALAXY) Color.White else Color(0xFF0F172A)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        },
        bottomBar = {
            if (onBreakRelationship != null) {
                Surface(color = if (variant == IntimateSpaceVariant.GALAXY) Color(0xFF0F0B1E) else Color.Transparent) {
                    OutlinedButton(
                        onClick = { showBreakRelationshipConfirmation = true },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp).height(48.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFB42318)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFDC6B65)),
                        shape = RoundedCornerShape(22.dp)
                    ) { Text("Break Relationship", fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (variant) {
                // ==========================================
                // VARIANT 3: CP INTIMACY BOND (Screenshot 3)
                // ==========================================
                IntimateSpaceVariant.CP -> {
                    if (isMaleFemaleCouple) {
                        AsyncImage(
                            model = com.example.R.drawable.eee939dc8136221d7367206f6529768f,
                            contentDescription = "Couple intimate-space background",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier.fillMaxSize()
                                .background(Color(0x66F6F0FD))
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Top CP Banner Card
                            if (cpBond != null) {
                                CpBannerCard(
                                    bond = cpBond,
                                    onClick = { }
                                )
                            }

                            Spacer(modifier = Modifier.height(24.dp))

                            // Match the standard Intimate Space hero: relationship emblem
                            // in a soft circular medallion, followed by the time together.
                            Box(
                                modifier = Modifier
                                    .size(176.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFE8EDFF))
                                    .border(2.dp, Color(0xFFB9C8F4), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(144.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.radialGradient(
                                                listOf(Color.White, Color(0xFFD9E2FF), Color(0xFFB9C8F4))
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BondEmblemIcon(type = BondType.CP, size = 96.dp)
                                }
                            }
                            Spacer(modifier = Modifier.height(18.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White,
                                shadowElevation = 4.dp,
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("❤️", fontSize = 18.sp)
                                    Text(
                                        text = "$daysTogether days together",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF1E293B)
                                    )
                                }
                            }
                        }

                        // Bottom CP Level Card
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 24.dp)
                                .shadow(8.dp, RoundedCornerShape(24.dp), spotColor = Color(0xFFEC4899)),
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceAround,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        VibeAvatar(
                                            avatarUrl = partnerA.avatarUrl.takeIf { it.startsWith("https://", ignoreCase = true) } ?: "firestore-avatar://${partnerA.id}",
                                            username = partnerA.name,
                                            size = 58.dp
                                        )
                                        Text(partnerA.name, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1E293B), maxLines = 1)
                                    }
                                    AsyncImage(
                                        model = com.example.R.drawable.new_cp_ring,
                                        imageLoader = coupleRingLoader,
                                        contentDescription = "Couple ring with wings",
                                        modifier = Modifier.size(58.dp),
                                        contentScale = ContentScale.Fit
                                    )
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        VibeAvatar(
                                            avatarUrl = partnerBAvatarUrl.takeIf { it.startsWith("https://", ignoreCase = true) } ?: "firestore-avatar://${partnerBUserId}",
                                            username = partnerBName,
                                            size = 58.dp
                                        )
                                        Text(partnerBName, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1E293B), maxLines = 1)
                                    }
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                // Top row: Level Pill (Left) and Yellow Heart (Right)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // LV Pill
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(
                                                if (dynamicLevel >= 16) BondThemes.MythicTierGradient
                                                else Brush.horizontalGradient(listOf(Color(0xFFA855F7), Color(0xFFEC4899)))
                                            )
                                            .padding(horizontal = 14.dp, vertical = 5.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            AsyncImage(
                                                model = if (dynamicLevel >= 16) com.example.R.drawable.diamond_soul else com.example.R.drawable.pure_love,
                                                contentDescription = if (dynamicLevel >= 16) "Diamond level emblem" else "Love level emblem",
                                                modifier = Modifier.size(18.dp),
                                                contentScale = ContentScale.Fit
                                            )
                                            Text(
                                                text = "LV $dynamicLevel",
                                                color = Color.White,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Black
                                            )
                                        }
                                    }

                                }

                                Spacer(modifier = Modifier.height(18.dp))

                                // Intimacy Points Text
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Intimacy ",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF1E293B)
                                    )
                                    Text(
                                        text = BondThemes.formatIntimacyNumber(intimacyPoints),
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color(0xFF0F172A)
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // Progress Bar
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(Color(0xFFE2E8F0))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(animatedFraction)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(
                                                if (dynamicLevel >= 16) BondThemes.MythicTierGradient
                                                else Brush.horizontalGradient(listOf(Color(0xFFA855F7), Color(0xFFEC4899)))
                                            )
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // LV / Status text
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "LV$dynamicLevel",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF64748B)
                                    )
                                    Text(
                                        text = if (progress.isTopLevel) "Highest level" else progress.statusText,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF64748B)
                                    )
                                }

                                // Interactive Send Gift Button
                                if (onSendGift != null) {
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Button(
                                        onClick = { showSendGiftDialog = true },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(44.dp)
                                            .shadow(4.dp, RoundedCornerShape(22.dp), spotColor = Color(0xFFEC4899)),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEC4899)),
                                        shape = RoundedCornerShape(22.dp)
                                    ) {
                                        Text(
                                            text = "Send Coin Gift 🎁",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // ==========================================
                // VARIANT 2: GALAXY BOND (Screenshot 12 - Ishara~)
                // ==========================================
                IntimateSpaceVariant.GALAXY -> {
                    // Space Wallpaper
                    AsyncImage(
                        model = if (isMaleFemaleCouple) com.example.R.drawable.eee939dc8136221d7367206f6529768f else backgroundImageUrl ?: "https://images.unsplash.com/photo-1506703719100-a0f3a48c0f86?w=1200",
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Gradient overlay
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color(0x33000000), Color(0x990F0B1E))
                                )
                            )
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Center 3D Puzzle Emblem
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1.3f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(200.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.15f))
                                    .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                BondEmblemIcon(type = BondType.CONFIDENT, size = 120.dp)
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // "♥ 10 days together" pill
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.White.copy(alpha = 0.25f))
                                    .border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(50))
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(text = "🤍", fontSize = 11.sp)
                                    Text(
                                        text = "$daysTogether days together",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        // Bottom Card with Editable Quote Box & Send Gift Button
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 24.dp)
                                .shadow(8.dp, RoundedCornerShape(24.dp), spotColor = Color(0xFFA855F7)),
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                // Dual Avatars
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceAround
                                ) {
                                    // User A (Vivan)
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        VibeAvatar(
                                            avatarUrl = partnerA.avatarUrl.takeIf { it.startsWith("https://", ignoreCase = true) } ?: "firestore-avatar://${partnerA.id}",
                                            username = partnerA.name,
                                            size = 64.dp,
                                            modifier = Modifier.border(2.dp, Color(0xFFC084FC), CircleShape)
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = partnerA.name,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF0F172A)
                                        )
                                    }

                                    // Puzzle Connector
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFF3E8FF)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        BondEmblemIcon(type = BondType.CONFIDENT, size = 24.dp)
                                    }

                                    // User B (Ishara~)
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Box(
                                            modifier = Modifier
                                                .size(64.dp)
                                                .border(2.dp, Color(0xFFF472B6), CircleShape)
                                                .clip(CircleShape)
                                                .background(Color(0xFFFDF2F8))
                                        ) {
                                            VibeAvatar(
                                                avatarUrl = partnerBAvatarUrl.takeIf { it.startsWith("https://", ignoreCase = true) } ?: "firestore-avatar://${partnerBUserId}",
                                                username = partnerBName,
                                                size = 64.dp
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = partnerBName,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF0F172A),
                                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(18.dp))

                                // Level Pill & Intimacy Points
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(
                                                if (dynamicLevel >= 16) BondThemes.MythicTierGradient
                                                else Brush.horizontalGradient(listOf(Color(0xFF9333EA), Color(0xFFA855F7)))
                                            )
                                            .padding(horizontal = 12.dp, vertical = 4.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(text = if (dynamicLevel >= 16) "💎" else "🧩", fontSize = 11.sp)
                                            Text(
                                                text = "LV $dynamicLevel",
                                                color = Color.White,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Black
                                            )
                                        }
                                    }

                                    Text(
                                        text = if (progress.isTopLevel) BondThemes.formatIntimacyNumber(intimacyPoints)
                                               else "${BondThemes.formatIntimacyNumber(intimacyPoints)} / ${BondThemes.formatIntimacyNumber(progress.targetPoints)}",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color(0xFF0F172A)
                                    )
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                // Progress Bar
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(Color(0xFFE2E8F0))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(animatedFraction)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(
                                                if (dynamicLevel >= 16) BondThemes.MythicTierGradient
                                                else Brush.horizontalGradient(listOf(Color(0xFF9333EA), Color(0xFFA855F7)))
                                            )
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Text(
                                    text = progress.statusText,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF64748B)
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                // Editable Quote/Note Box matching Screenshot: `"" ⚡`
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFFF8FAFC))
                                        .clickable { showEditNoteDialog = true }
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "“ ”  $currentNote",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF9333EA)
                                        )

                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Edit Note",
                                            tint = Color(0xFF9333EA).copy(alpha = 0.6f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                // Interactive Send Gift Button
                                if (onSendGift != null) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Button(
                                        onClick = { showSendGiftDialog = true },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(44.dp)
                                            .shadow(4.dp, RoundedCornerShape(22.dp), spotColor = Color(0xFF9333EA)),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF9333EA)),
                                        shape = RoundedCornerShape(22.dp)
                                    ) {
                                        Text(
                                            text = "Send Coin Gift 🎁",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // ==========================================
                // VARIANT 1: STANDARD INTIMACY BOND (Screenshots 1, 2, 4)
                // ==========================================
                IntimateSpaceVariant.STANDARD -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Top Centered 3D Emblem & Days Together Pill
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1.3f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(200.dp)
                                    .shadow(12.dp, CircleShape, spotColor = themePrimary)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(
                                                Color.White,
                                                lightBg.copy(alpha = 0.85f),
                                                themePrimary.copy(alpha = 0.25f)
                                            )
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                BondEmblemIcon(type = bondType, size = 120.dp)
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Pill: "♥ X days together"
                            Box(
                                modifier = Modifier
                                    .shadow(3.dp, RoundedCornerShape(50))
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.White)
                                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(50))
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = when (bondType) {
                                            BondType.BESTIE -> "❤️"
                                            BondType.LUCKY -> "💚"
                                            else -> "💙"
                                        },
                                        fontSize = 11.sp
                                    )
                                    Text(
                                        text = "$daysTogether days together",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0F172A)
                                    )
                                }
                            }
                        }

                        // Bottom Status Card
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 24.dp)
                                .shadow(8.dp, RoundedCornerShape(24.dp), spotColor = themePrimary.copy(alpha = 0.3f)),
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                // Dual Avatars
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceAround
                                ) {
                                    // User A (Vivan)
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Box(
                                            modifier = Modifier
                                                .size(64.dp)
                                                .border(2.dp, themePrimary.copy(alpha = 0.4f), CircleShape)
                                                .clip(CircleShape)
                                                .background(lightBg),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            VibeAvatar(
                                                avatarUrl = partnerA.avatarUrl.takeIf { it.startsWith("https://", ignoreCase = true) } ?: "firestore-avatar://${partnerA.id}",
                                                username = partnerA.name,
                                                size = 60.dp
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = partnerA.name,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF0F172A)
                                        )
                                    }

                                    // Middle Icon
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(lightBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        BondEmblemIcon(type = bondType, size = 26.dp)
                                    }

                                    // User B
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Box(
                                            modifier = Modifier
                                                .size(64.dp)
                                                .border(2.dp, themePrimary.copy(alpha = 0.4f), CircleShape)
                                                .clip(CircleShape)
                                                .background(lightBg)
                                        ) {
                                            VibeAvatar(
                                                avatarUrl = partnerBAvatarUrl.takeIf { it.startsWith("https://", ignoreCase = true) } ?: "firestore-avatar://${partnerBUserId}",
                                                username = partnerBName,
                                                size = 60.dp
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = partnerBName,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF0F172A),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(20.dp))

                                // Level Pill & Intimacy Points
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(
                                                if (dynamicLevel >= 16) BondThemes.MythicTierGradient
                                                else Brush.horizontalGradient(listOf(themePrimary, themePrimary))
                                            )
                                            .padding(horizontal = 12.dp, vertical = 4.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(text = if (dynamicLevel >= 16) "💎" else bondType.emoji, fontSize = 11.sp)
                                            Text(
                                                text = "LV $dynamicLevel",
                                                color = Color.White,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Black
                                            )
                                        }
                                    }

                                    Text(
                                        text = if (progress.isTopLevel) {
                                            BondThemes.formatIntimacyNumber(intimacyPoints)
                                        } else {
                                            "${BondThemes.formatIntimacyNumber(intimacyPoints)} / ${BondThemes.formatIntimacyNumber(progress.targetPoints)}"
                                        },
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color(0xFF0F172A)
                                    )
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                // Progress Bar
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(Color(0xFFE2E8F0))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(animatedFraction)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(
                                                if (dynamicLevel >= 16) BondThemes.MythicTierGradient
                                                else Brush.horizontalGradient(listOf(themePrimary, themePrimary))
                                            )
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Text(
                                    text = progress.statusText,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF64748B),
                                    textAlign = TextAlign.Center
                                )

                                // Interactive Send Gift Button
                                if (onSendGift != null) {
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Button(
                                        onClick = { showSendGiftDialog = true },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(44.dp)
                                            .shadow(4.dp, RoundedCornerShape(22.dp), spotColor = themePrimary),
                                        colors = ButtonDefaults.buttonColors(containerColor = themePrimary),
                                        shape = RoundedCornerShape(22.dp)
                                    ) {
                                        Text(
                                            text = "Send Coin Gift 🎁",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Confirm before permanently breaking the relationship.
    if (showBreakRelationshipConfirmation && onBreakRelationship != null) {
        AlertDialog(
            onDismissRequest = { showBreakRelationshipConfirmation = false },
            title = {
                Text("Break Relationship?")
            },
            text = {
                Text("Are you sure you want to break this relationship? This action will remove the tag.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showBreakRelationshipConfirmation = false
                        onBreakRelationship.invoke()
                    }
                ) {
                    Text("OK", color = Color(0xFFB42318))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showBreakRelationshipConfirmation = false }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    // Dialog to edit note in Galaxy bond
    if (showEditNoteDialog) {
        var editInput by remember { mutableStateOf(currentNote) }
        AlertDialog(
            onDismissRequest = { showEditNoteDialog = false },
            title = {
                Text(
                    text = "Edit Space Note ⚡",
                    fontWeight = FontWeight.Black,
                    fontSize = 18.sp
                )
            },
            text = {
                OutlinedTextField(
                    value = editInput,
                    onValueChange = { editInput = it },
                    label = { Text("Note / Quote") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    currentNote = editInput
                    showEditNoteDialog = false
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditNoteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Interactive Send Coin Gift Modal
    if (showSendGiftDialog && onSendGift != null) {
        SendCoinGiftDialog(
            partnerName = partnerBName,
            userCoinBalance = userCoinBalance,
            onTopUpCoins = onTopUpCoins ?: {},
            onSendGift = { gift ->
                onSendGift(gift)
                showSendGiftDialog = false
            },
            onDismiss = { showSendGiftDialog = false }
        )
    }
}
