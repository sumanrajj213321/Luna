package com.example.tagsspace.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import com.example.tagsspace.model.CoinGift
import com.example.tagsspace.model.CoupleHomeData
import com.example.tagsspace.model.GiftItem
import com.example.data.model.GiftCatalogItem
import com.example.data.model.VibeCatalogDefaults
import com.example.ui.components.GiftCatalogArtwork
import com.example.tagsspace.model.RingItem
import com.example.tagsspace.theme.BondThemes
import com.example.tagsspace.ui.components.SendCoinGiftDialog
import com.example.tagsspace.ui.components.BagGiftItem
import com.example.ui.components.VibeAvatar

enum class CoupleHomeTab {
    RING_BOX, RECENT_GIFTS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoupleHomeScreen(
    data: CoupleHomeData,
    userCoinBalance: Long,
    onSendGift: suspend (CoinGift) -> Unit,
    onTopUpCoins: () -> Unit,
    onCoverSelected: (Uri) -> Unit,
    onEquipRing: suspend (String) -> Unit,
    bagGifts: List<BagGiftItem> = emptyList(),
    onSendBagGift: (suspend (BagGiftItem) -> Unit)? = null,
    onBack: () -> Unit,
    coverError: String = "",
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val screenScope = rememberCoroutineScope()
    var selectedTab by remember { mutableStateOf(CoupleHomeTab.RING_BOX) }
    var ringsList by remember(data.rings) { mutableStateOf(data.rings) }
    var showSendGiftDialog by remember { mutableStateOf(false) }
    var coverScale by remember { mutableFloatStateOf(1f) }
    var coverOffsetX by remember { mutableFloatStateOf(0f) }
    var coverOffsetY by remember { mutableFloatStateOf(0f) }
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) { coverScale = 1f; coverOffsetX = 0f; coverOffsetY = 0f; onCoverSelected(uri) }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color(0xFF1E172B),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Couple Home",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White
                        )
                        Text(
                            text = "${data.partnerA.name} and ${data.partnerB.name} became a couple on ${data.anniversaryDate}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFFE2E8F0).copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Cozy Night Romantic Window Background
            AsyncImage(
                model = data.coverImageUrl.ifBlank { "https://images.unsplash.com/photo-1518199266791-5375a83190b7?w=1200" },
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .graphicsLayer {
                        scaleX = coverScale
                        scaleY = coverScale
                        translationX = coverOffsetX
                        translationY = coverOffsetY
                    }
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            coverScale = (coverScale * zoom).coerceIn(1f, 4f)
                            coverOffsetX += pan.x
                            coverOffsetY += pan.y
                        }
                    }
            )
            // Night sky gradient scrim
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x661E172B),
                                Color(0xDD1E172B)
                            )
                        )
                    )
            )

            Column(modifier = Modifier.fillMaxSize()) {
                // Couple Top Overview Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Left: Married avatars & days
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(0.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .border(2.dp, Color(0xFFF59E0B), CircleShape)
                                    .clip(CircleShape)
                            ) {
                                VibeAvatar(
                                    avatarUrl = data.partnerA.avatarUrl.takeIf { it.startsWith("https://", ignoreCase = true) } ?: "firestore-avatar://${data.partnerA.id}",
                                    username = data.partnerA.name,
                                    size = 44.dp,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            // Keep the ring smaller and fully visible between both DPs.
                            AsyncImage(
                                model = when (ringsList.firstOrNull { it.equipped }?.id ?: data.equippedRing?.id) {
                                    "new_cp_ring" -> com.example.R.drawable.new_cp_ring_thumbnail
                                    "butterfly_love", "butterfly_love_ring" -> com.example.R.drawable.butterfly_love_ring
                                    else -> com.example.R.drawable.butterfly_love_ring
                                },
                                contentDescription = ringsList.firstOrNull { it.equipped }?.name
                                    ?: data.equippedRing?.name ?: "Couple ring",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(32.dp)
                            )

                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .border(2.dp, Color(0xFFF59E0B), CircleShape)
                                    .clip(CircleShape)
                            ) {
                                VibeAvatar(
                                    avatarUrl = data.partnerB.avatarUrl.takeIf { it.startsWith("https://", ignoreCase = true) } ?: "firestore-avatar://${data.partnerB.id}",
                                    username = data.partnerB.name,
                                    size = 44.dp,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "Married for ${data.daysTogether} days",
                            color = Color(0xFFE2E8F0),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(
                            onClick = { coverPicker.launch("image/*") },
                            contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp)
                        ) {
                            Text("✦ Change cover", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        if (coverError.isNotBlank()) {
                            Text(
                                text = coverError,
                                color = Color(0xFFFFB4AB),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.widthIn(max = 190.dp)
                            )
                        }
                    }

                    // Right: LOVE LV10 & BLESSING Stat Pills
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // LOVE LV 10
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFF2C2240).copy(alpha = 0.9f))
                                .border(1.dp, Color(0xFFF43F5E), RoundedCornerShape(50))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFF43F5E)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(imageVector = Icons.Default.Favorite, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                }
                                Column(horizontalAlignment = Alignment.Start) {
                                    val currentLoveLevel = BondThemes.calculateCpLevelFromExp(data.lovePoints)
                                    Text(
                                        text = "CP LV $currentLoveLevel",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFFDA4AF)
                                    )
                                    Text(
                                        text = BondThemes.formatIntimacyNumber(data.lovePoints),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        // BLESSING
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFF2C2240).copy(alpha = 0.9f))
                                .border(1.dp, Color(0xFFF59E0B), RoundedCornerShape(50))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFF59E0B)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(imageVector = Icons.Default.CardGiftcard, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                }
                                Column(horizontalAlignment = Alignment.Start) {
                                    Text(
                                        text = "BLESSING",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFFDE68A)
                                    )
                                    Text(
                                        text = BondThemes.formatIntimacyNumber(data.blessingPoints),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Bottom Content Sheet with Rounded Top Corners
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                        .background(Color.White)
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Tab Row: Ring Box vs Recent gifts
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 14.dp, start = 20.dp, end = 20.dp),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            // Ring Box Tab
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clickable { selectedTab = CoupleHomeTab.RING_BOX }
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "Ring Box",
                                    fontSize = 15.sp,
                                    fontWeight = if (selectedTab == CoupleHomeTab.RING_BOX) FontWeight.ExtraBold else FontWeight.Medium,
                                    color = if (selectedTab == CoupleHomeTab.RING_BOX) Color(0xFF7C3AED) else Color(0xFF64748B)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                if (selectedTab == CoupleHomeTab.RING_BOX) {
                                    Box(
                                        modifier = Modifier
                                            .width(24.dp)
                                            .height(3.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(Color(0xFF7C3AED))
                                    )
                                } else {
                                    Spacer(modifier = Modifier.height(3.dp))
                                }
                            }

                            // Recent gifts Tab
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clickable { selectedTab = CoupleHomeTab.RECENT_GIFTS }
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "Recent gifts",
                                    fontSize = 15.sp,
                                    fontWeight = if (selectedTab == CoupleHomeTab.RECENT_GIFTS) FontWeight.ExtraBold else FontWeight.Medium,
                                    color = if (selectedTab == CoupleHomeTab.RECENT_GIFTS) Color(0xFF7C3AED) else Color(0xFF64748B)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                if (selectedTab == CoupleHomeTab.RECENT_GIFTS) {
                                    Box(
                                        modifier = Modifier
                                            .width(24.dp)
                                            .height(3.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(Color(0xFF7C3AED))
                                    )
                                } else {
                                    Spacer(modifier = Modifier.height(3.dp))
                                }
                            }
                        }

                        Divider(color = Color(0xFFF1F5F9), thickness = 1.dp)

                        // Tab 1: Ring Box View
                        if (selectedTab == CoupleHomeTab.RING_BOX) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Text(
                                    text = "Rings: ${ringsList.size}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF475569),
                                    modifier = Modifier.padding(bottom = 12.dp)
                                )

                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(4),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    contentPadding = PaddingValues(bottom = 24.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(ringsList) { ring ->
                                        RingItemCard(
                                            ring = ring,
                                            onEquip = {
                                                ringsList = ringsList.map {
                                                    it.copy(equipped = it.id == ring.id)
                                                }
                                                // Persist the equipped ring so every Couple Home/profile
                                                // surface resolves the same active ring after refresh.
                                                screenScope.launch {
                                                    runCatching { onEquipRing(ring.id) }
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Tab 2: Recent Gifts View
                        if (selectedTab == CoupleHomeTab.RECENT_GIFTS) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(
                                        start = 16.dp,
                                        end = 16.dp,
                                        top = 8.dp,
                                        bottom = 80.dp
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(data.recentGifts) { gift ->
                                        GiftItemRow(gift = gift)
                                    }
                                }

                                // Bottom Floating Send Gift Button
                                Button(
                                    onClick = { showSendGiftDialog = true },
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp, vertical = 16.dp)
                                        .height(50.dp)
                                        .shadow(8.dp, RoundedCornerShape(25.dp), spotColor = Color(0xFFEC4899)),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFF43F5E)
                                    ),
                                    shape = RoundedCornerShape(25.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CardGiftcard,
                                        contentDescription = "Gift",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Send Gift",
                                        fontSize = 15.sp,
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

    // Send Coin Gift Interactive Modal
    if (showSendGiftDialog) {
        SendCoinGiftDialog(
            partnerName = "Couple Blessings",
            userCoinBalance = userCoinBalance,
            onTopUpCoins = onTopUpCoins,
            onSendGift = { gift ->
                onSendGift(gift)
                showSendGiftDialog = false
            },
            onDismiss = { showSendGiftDialog = false },
            bagGifts = bagGifts,
            onSendBagGift = onSendBagGift
        )
    }
}

@Composable
fun RingItemCard(
    ring: RingItem,
    onEquip: () -> Unit
) {
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .shadow(
                elevation = if (ring.equipped) 4.dp else 1.dp,
                shape = RoundedCornerShape(16.dp),
                spotColor = if (ring.equipped) Color(0xFFF59E0B) else Color.Transparent
            )
            .clip(RoundedCornerShape(16.dp))
            .background(if (ring.equipped) Color(0xFFFEF9C3) else Color(0xFFF8FAFC))
            .border(
                width = if (ring.equipped) 2.dp else 1.dp,
                color = if (ring.equipped) Color(0xFFF59E0B) else Color(0xFFE2E8F0),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onEquip)
            .padding(6.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            AsyncImage(
                model = when (ring.id.trim().lowercase()) {
                    "new_cp_ring" -> com.example.R.drawable.new_cp_ring_thumbnail
                    "butterfly_love", "butterfly_love_ring" -> com.example.R.drawable.butterfly_love_ring
                    else -> ring.imageUrl.takeIf { it.startsWith("https://", ignoreCase = true) }
                        ?: com.example.R.drawable.butterfly_love_ring
                },
                contentDescription = ring.name,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(52.dp)
            )
            if (ring.equipped) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "EQUIPPED",
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFFB45309)
                )
            }
        }
    }
}

@Composable
fun GiftItemRow(gift: GiftItem) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFFFAFAFA))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Sender Info
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFE2E8F0))
            ) {
                VibeAvatar(
                    avatarUrl = gift.senderAvatar.takeIf { it.startsWith("https://", ignoreCase = true) }
                        ?: "firestore-avatar://${gift.senderId}",
                    username = gift.senderName,
                    size = 44.dp,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Column {
                Text(
                    text = gift.senderName,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFE11D48)
                )
                Text(
                    text = gift.sentAt,
                    fontSize = 11.sp,
                    color = Color(0xFF64748B)
                )
            }
        }

        // Glowing Gift Graphic & Name
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = gift.giftName,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF334155),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF1E1035))
            ) {
                val catalogGift = remember(gift.giftName) {
                    VibeCatalogDefaults.defaultGifts.firstOrNull {
                        it.name.equals(gift.giftName, ignoreCase = true)
                    } ?: GiftCatalogItem(id = "gift_unknown", name = gift.giftName)
                }
                if (gift.giftImageUrl.startsWith("https://", ignoreCase = true)) {
                    AsyncImage(
                        model = gift.giftImageUrl,
                        contentDescription = gift.giftName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    GiftCatalogArtwork(gift = catalogGift, modifier = Modifier.fillMaxSize())
                }
            }
        }
    }
}
