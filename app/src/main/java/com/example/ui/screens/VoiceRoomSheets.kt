package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import com.example.ui.components.RoomAvatarImage
import com.example.ui.components.CharmEmblem
import com.example.ui.components.VibeCoinIcon
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.GiftCatalogItem
import com.example.data.model.PartnerSeatState
import com.example.data.model.RoomCategory
import com.example.data.model.RoomCoverPreset
import com.example.data.model.RoomListener
import com.example.data.model.RoomOnlineMember
import com.example.data.model.SpeakerRequest
import com.example.data.model.UserProfile
import com.example.data.model.VibeCatalogDefaults
import com.example.data.model.VoiceRoom
import com.example.data.model.VoiceSeat
import com.example.data.model.VoiceStage
import com.example.ui.components.GiftCatalogArtwork
import com.example.ui.components.PreloadGiftVideo
import com.example.ui.components.VibeAvatar
import com.example.ui.components.coverDrawableRes
import com.example.ui.components.VipMiniBadge
import com.example.ui.theme.VibeCoral
import com.example.ui.theme.VibeCyan
import com.example.ui.theme.VibeEmerald
import com.example.ui.theme.VibeGold
import com.example.ui.theme.VibePink
import com.example.ui.theme.VibeViolet
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoomGiftStoreSheet(
    currentUser: UserProfile,
    stage: VoiceStage,
    onlineMembers: List<RoomOnlineMember> = emptyList(),
    gifts: List<GiftCatalogItem>,
    initialRecipientId: String? = null,
    onDismiss: () -> Unit,
    onSendGift: (recipientId: String, recipientName: String, gift: GiftCatalogItem, quantity: Long) -> Unit,
    onComboAvailable: (recipientId: String, recipientName: String, gift: GiftCatalogItem) -> Unit = { _, _, _ -> }
) {
    val stageRecipients = remember(stage, onlineMembers) {
        onlineMembers.filter { it.userId.isNotBlank() }.distinctBy { it.userId }.ifEmpty {
            (listOf(stage.hostSeat) + stage.speakerSeats).filter { it.isOccupied }.map { seat ->
                RoomOnlineMember(
                    userId = seat.occupantId, username = seat.occupantName,
                    avatarUrl = seat.occupantAvatarUrl, vipLevel = seat.occupantVipLevel,
                    stageRole = if (seat.isHostSeat) "HOST" else "SPEAKER",
                    seatIndex = seat.seatIndex.toInt()
                )
            }
        }
    }
    var selectedRecipient by remember(stageRecipients, initialRecipientId) {
        mutableStateOf(stageRecipients.firstOrNull { it.userId == initialRecipientId } ?: stageRecipients.firstOrNull())
    }
    var sendToAll by remember(stageRecipients, initialRecipientId) { mutableStateOf(false) }
    val giftOptions = remember(gifts) { gifts.distinctBy { it.id } }
    val giftCategories = remember { listOf("All", "Daily", "Love", "Premium", "VIP", "Bag") }
    var familyBagItems by remember(currentUser.userId) { mutableStateOf<List<Map<String, Any>>>(emptyList()) }
    DisposableEffect(currentUser.userId) {
        val uid = currentUser.userId.ifBlank { FirebaseAuth.getInstance().currentUser?.uid.orEmpty() }
        var registration: ListenerRegistration? = null
        if (uid.isNotBlank()) {
            registration = FirebaseFirestore.getInstance().collection("users").document(uid)
                .collection("familyGiftBag").addSnapshotListener { snapshot, _ ->
                    familyBagItems = snapshot?.documents?.map { doc ->
                        (doc.data ?: emptyMap()).toMutableMap().apply { put("_docId", doc.id) }
                    } ?: emptyList()
                }
        }
        onDispose { registration?.remove() }
    }
    var selectedCategory by remember { mutableStateOf("All") }
    val visibleGifts = remember(giftOptions, selectedCategory) {
        if (selectedCategory == "All") giftOptions else giftOptions.filter { it.category.equals(selectedCategory, ignoreCase = true) }
    }
    var selectedGift by remember(gifts) { mutableStateOf(gifts.firstOrNull()) }
    LaunchedEffect(visibleGifts) {
        if (selectedGift !in visibleGifts) selectedGift = visibleGifts.firstOrNull()
    }
    var selectedQuantity by remember { mutableStateOf(1L) }
    var showInsufficientCoins by remember { mutableStateOf(false) }
    PreloadGiftVideo(selectedGift)
    val giftSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = giftSheetState,
        containerColor = Color(0xFF17131F),
        dragHandle = {
            Box(
                Modifier.padding(top = 9.dp, bottom = 5.dp).size(width = 42.dp, height = 4.dp)
                    .background(Color(0xFF77717F), RoundedCornerShape(50))
            )
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.47f)
                .padding(start = 14.dp, end = 14.dp, top = 2.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // Compact recipient avatar strip, matching the reference video's top row.
            Row(
                modifier = Modifier.fillMaxWidth().height(40.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LazyRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        Text(
                            "All",
                            color = if (sendToAll) VibeCyan else Color(0xFFAAA2B5),
                            modifier = Modifier
                                .background(if (sendToAll) Color(0xFF263847) else Color(0xFF302A3A), RoundedCornerShape(20.dp))
                                .clickable { sendToAll = true }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    items(stageRecipients, key = { it.userId }) { member ->
                        VibeAvatar(
                            avatarUrl = member.avatarUrl,
                            username = member.username,
                            size = 31.dp,
                            vipLevel = member.vipLevel,
                            modifier = Modifier
                                .border(
                                    width = if (!sendToAll && selectedRecipient?.userId == member.userId) 2.dp else 0.dp,
                                    color = VibePink,
                                    shape = CircleShape
                                )
                                .clickable { selectedRecipient = member; sendToAll = false }
                                .padding(2.dp)
                        )
                    }
                }
            }

            // Horizontal gift tabs; the row can be swiped just like the reference.
            LazyRow(horizontalArrangement = Arrangement.spacedBy(18.dp), contentPadding = PaddingValues(horizontal = 2.dp)) {
                items(giftCategories) { cat ->
                    Column(
                        modifier = Modifier.clickable { selectedCategory = cat }.padding(vertical = 5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(cat, color = if (selectedCategory == cat) VibePink else Color(0xFFAAA2B5), style = MaterialTheme.typography.labelLarge, fontWeight = if (selectedCategory == cat) FontWeight.Bold else FontWeight.Normal)
                        if (selectedCategory == cat) Spacer(Modifier.padding(top = 3.dp).width(23.dp).height(2.dp).background(VibePink, RoundedCornerShape(2.dp)))
                    }
                }
            }

            // Bag displays rewards claimed from Family; it is part of this Room Gifts panel.
            if (selectedCategory == "Bag") {
                if (familyBagItems.isEmpty()) {
                    Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        Text("Your Family Bag is empty", color = Color(0xFFAAA2B5), style = MaterialTheme.typography.bodyMedium)
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        contentPadding = PaddingValues(top = 2.dp, bottom = 3.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(familyBagItems, key = { it["_docId"]?.toString().orEmpty() }) { item ->
                            val giftId = item["giftId"]?.toString().orEmpty()
                            val gift = remember(giftId, giftOptions) {
                                giftOptions.firstOrNull { it.id == giftId }
                                    ?: VibeCatalogDefaults.defaultGifts.firstOrNull { it.id == giftId }
                            }
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp, horizontal = 2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                if (gift != null) GiftCatalogArtwork(gift = gift, modifier = Modifier.size(54.dp))
                                else Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = VibeGold, modifier = Modifier.size(54.dp))
                                Text(item["giftName"]?.toString() ?: gift?.name ?: "Family Reward", color = Color(0xFFF4EDF8), style = MaterialTheme.typography.labelSmall, maxLines = 1, textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis)
                                Text("Qty: ${item["quantity"] ?: 1}", color = Color.White, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            } else {
            // Open four-column gift gallery without individual card backgrounds.
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(top = 2.dp, bottom = 3.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(visibleGifts, key = { it.id }) { gift ->
                    val chosen = selectedGift?.id == gift.id
                    Column(
                        modifier = Modifier.fillMaxWidth()
                            .background(if (chosen) Color(0xFF393047).copy(alpha = 0.8f) else Color.Transparent, RoundedCornerShape(9.dp))
                            .border(if (chosen) 1.dp else 0.dp, if (chosen) VibePink else Color.Transparent, RoundedCornerShape(9.dp))
                            .clickable { selectedGift = gift }
                            .padding(vertical = 3.dp, horizontal = 2.dp)
                            .testTag("gift_item_${gift.id}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        GiftCatalogArtwork(gift = gift, modifier = Modifier.size(54.dp))
                        Text(gift.name, color = Color(0xFFF4EDF8), style = MaterialTheme.typography.labelSmall, maxLines = 1, textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            VibeCoinIcon(Modifier.size(11.dp))
                            Text("${gift.coinCost}", color = Color.White, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
            }

            val giftToSend = selectedGift
            val recipientToSend = selectedRecipient
            val recipientCount = if (sendToAll) stageRecipients.size.coerceAtLeast(1) else 1
            val totalCost = runCatching {
                java.lang.Math.multiplyExact(java.lang.Math.multiplyExact(giftToSend?.coinCost ?: 0L, selectedQuantity), recipientCount.toLong())
            }.getOrDefault(Long.MAX_VALUE)
            val canAfford = giftToSend != null && currentUser.coinBalance >= totalCost &&
                stageRecipients.isNotEmpty() && (sendToAll || recipientToSend != null)

            // The paid-send controls are hidden while browsing claimed Bag rewards.
            if (selectedCategory != "Bag") {
            Row(
                modifier = Modifier.fillMaxWidth().height(46.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Surface(shape = RoundedCornerShape(9.dp), color = Color(0xFF302A3A)) {
                    Row(Modifier.padding(horizontal = 7.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        VibeCoinIcon(Modifier.size(17.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("${currentUser.coinBalance}", color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    var comboMenuExpanded by remember { mutableStateOf(false) }
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = Color(0xFF302A3A),
                        modifier = Modifier
                            .clickable { comboMenuExpanded = true }
                            .testTag("gift_combo_selector")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("${selectedQuantity}x", color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            Text("⌃", color = Color(0xFFAAA2B5), style = MaterialTheme.typography.titleMedium)
                        }
                    }
                    DropdownMenu(
                        expanded = comboMenuExpanded,
                        onDismissRequest = { comboMenuExpanded = false },
                        containerColor = Color(0xFF302A3A)
                    ) {
                        listOf(1L, 5L, 10L, 50L, 99L).forEach { qty ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "${qty}x",
                                        color = if (selectedQuantity == qty) VibePink else Color.White,
                                        fontWeight = if (selectedQuantity == qty) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    selectedQuantity = qty
                                    comboMenuExpanded = false
                                },
                                modifier = Modifier.testTag("gift_qty_$qty")
                            )
                        }
                    }
                }
                Button(
                    onClick = {
                        if (giftToSend != null) {
                            if (currentUser.coinBalance < totalCost) {
                                showInsufficientCoins = true
                            } else if (canAfford) {
                                if (sendToAll) stageRecipients.forEach { onSendGift(it.userId, it.username, giftToSend, selectedQuantity) }
                                else if (recipientToSend != null) {
                                    onSendGift(recipientToSend.userId, recipientToSend.username, giftToSend, selectedQuantity)
                                    onComboAvailable(recipientToSend.userId, recipientToSend.username, giftToSend)
                                }
                                onDismiss()
                            }
                        }
                    },
                    enabled = giftToSend != null && stageRecipients.isNotEmpty() && (sendToAll || recipientToSend != null),
                    colors = ButtonDefaults.buttonColors(containerColor = VibePink),
                    contentPadding = PaddingValues(horizontal = 13.dp, vertical = 0.dp),
                    modifier = Modifier.height(42.dp).testTag("confirm_send_gift_button")
                ) {
                    Text("SEND", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                }
            }
            }
        }
    }
    if (showInsufficientCoins) {
        AlertDialog(
            onDismissRequest = { showInsufficientCoins = false },
            title = { Text("Not enough coins") },
            confirmButton = {
                TextButton(onClick = { showInsufficientCoins = false }) {
                    Text("OK")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HostSettingsSheet(
    room: VoiceRoom,
    stage: VoiceStage,
    effectiveRoomLevel: Long,
    isOwner: Boolean = true,
    onDismiss: () -> Unit,
    onSaveSettings: (title: String, announcement: String, category: String, coverKey: String, keepCustomCover: Boolean, backgroundKey: String, locked: Boolean, newPassword: String?) -> Unit,
    onUploadCover: (Uri) -> Unit = {},
    onUploadRoomAvatar: (Uri) -> Unit = {},
    onMuteAllSpeakers: () -> Unit = {},
    onTransferOwnership: (VoiceSeat) -> Unit,
    onEndRoom: () -> Unit,
    onUnblockRoomMember: (String) -> Unit = {}
) {
    var title by remember(room.title) { mutableStateOf(room.title) }
    var announcement by remember(room.announcement) { mutableStateOf(room.announcement) }
    var selectedCategory by remember(room.category) { mutableStateOf(RoomCategory.fromString(room.category)) }
    var selectedCoverKey by remember(room.coverKey) { mutableStateOf(room.coverKey) }
    var keepCustomCover by remember(room.coverUrl) { mutableStateOf(room.coverUrl.isNotBlank()) }
    var selectedBackgroundKey by remember(room.id, room.roomBackgroundKey) {
        mutableStateOf(AnimatedRoomBackgroundPresets.find(room.roomBackgroundKey).key)
    }
    var locked by remember(room.locked) { mutableStateOf(room.locked) }
    var changePassword by remember { mutableStateOf(false) }
    var newPassword by remember { mutableStateOf("") }
    var transferTarget by remember { mutableStateOf<VoiceSeat?>(null) }
    var confirmEndRoom by remember { mutableStateOf(false) }
    var pendingRoomCoverUri by remember { mutableStateOf<Uri?>(null) }
    var pendingRoomAvatarUri by remember { mutableStateOf<Uri?>(null) }
    val avatarPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) pendingRoomAvatarUri = uri
    }
    val coverPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) pendingRoomCoverUri = uri
    }

    pendingRoomCoverUri?.let { selectedUri ->
        ImageCropDialog(
            imageUri = selectedUri,
            title = "Adjust Room Cover",
            aspectRatio = 16f / 9f,
            onCancel = { pendingRoomCoverUri = null },
            onApply = { croppedUri ->
                pendingRoomCoverUri = null
                onUploadCover(croppedUri)
            }
        )
    }

    pendingRoomAvatarUri?.let { selectedUri ->
        ImageCropDialog(
            imageUri = selectedUri,
            title = "Adjust Room DP",
            aspectRatio = 1f,
            onCancel = { pendingRoomAvatarUri = null },
            onApply = { croppedUri ->
                pendingRoomAvatarUri = null
                onUploadRoomAvatar(croppedUri)
            }
        )
    }

    val eligibleSpeakers = remember(stage.speakerSeats) {
        stage.speakerSeats.filter { it.isOccupied && !it.isHostSeat }
    }
    val canEndRoom = isOwner || !room.effectiveOwnerOnline

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (isOwner) "Host Stage Controls" else "Room Admin Stage Controls",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    if (!isOwner && room.adminIds.isNotEmpty()) {
                        Text(
                            text = "Managing stage while room owner ${room.effectiveOwnerName} is ${if (room.effectiveOwnerOnline) "online" else "offline"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = VibeCyan
                        )
                    }
                }
            }
            item {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(60) },
                    label = { Text("Room Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                OutlinedTextField(
                    value = announcement,
                    onValueChange = { announcement = it.take(200) },
                    label = { Text("Room Announcement") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Room Category", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(RoomCategory.creatableCategories) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat.label) }
                            )
                        }
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Room DP", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        RoomAvatarImage(roomId = room.id, avatarUrl = room.roomAvatarUrl, modifier = Modifier.size(64.dp).clip(CircleShape))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Separate image for your room", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            OutlinedButton(onClick = { avatarPickerLauncher.launch("image/*") }, modifier = Modifier.fillMaxWidth().testTag("room_avatar_upload_button")) {
                                Text("Upload Room DP")
                            }
                        }
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Room Cover Gallery", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    OutlinedButton(
                        onClick = { keepCustomCover = true; coverPickerLauncher.launch("image/*") },
                        modifier = Modifier.fillMaxWidth().testTag("room_cover_upload_button")
                    ) {
                        Text("Upload from Gallery")
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(RoomCoverPreset.entries) { preset ->
                            val selected = !keepCustomCover && selectedCoverKey == preset.key
                            Column(
                                modifier = Modifier
                                    .width(150.dp)
                                    .clickable { selectedCoverKey = preset.key; keepCustomCover = false }
                                    .testTag("room_cover_${preset.key}"),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = coverDrawableRes(preset.key)),
                                    contentDescription = preset.label,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(82.dp),
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                )
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) VibeCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Room Background", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Text("Grey is always unlocked. One new random background unlocks at each room level from 1 to 15; all 16 are unlocked from level 15 onward.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(AnimatedRoomBackgroundPresets.entries, key = { it.key }) { preset ->
                            // Match the room header's effective level, including ledger-backed EXP fallback.
                            val unlocked = AnimatedRoomBackgroundPresets.isUnlocked(preset.key, room.id, effectiveRoomLevel)
                            val selected = selectedBackgroundKey == preset.key
                            Column(
                                modifier = Modifier.width(142.dp).clip(RoundedCornerShape(12.dp))
                                    .then(if (selected) Modifier.border(2.dp, VibeCyan, RoundedCornerShape(12.dp)) else Modifier)
                                    .clickable(enabled = unlocked) { selectedBackgroundKey = preset.key }
                                    .padding(6.dp).testTag("room_background_${preset.key}"),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(Modifier.fillMaxWidth().height(112.dp).clip(RoundedCornerShape(9.dp))) {
                                    AnimatedRoomBackground(preset.key, Modifier.fillMaxSize())
                                    if (!unlocked) {
                                        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)), contentAlignment = Alignment.Center) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Icon(Icons.Filled.Lock, contentDescription = "Locked", tint = Color.White)
                                                Text("Level ${AnimatedRoomBackgroundPresets.unlockLevel(preset.key, room.id)}", color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    } else if (selected) {
                                        Icon(Icons.Filled.Check, contentDescription = "Selected", tint = VibeCyan, modifier = Modifier.align(Alignment.TopEnd).padding(5.dp))
                                    }
                                }
                                Text(preset.label, style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) VibeCyan else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = VibePink)
                        Column {
                            Text("Lock Room Stage", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("Passcode required to enter this room", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(checked = locked, onCheckedChange = { locked = it })
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Update / Clear Room Passcode", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = changePassword, onCheckedChange = { changePassword = it })
                }
                if (changePassword) {
                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = { newPassword = it.take(16) },
                        label = { Text("New Passcode (blank to remove)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            item {
                Button(
                    onClick = {
                        onSaveSettings(
                            title,
                            announcement,
                            selectedCategory.label,
                            selectedCoverKey,
                            keepCustomCover,
                            selectedBackgroundKey,
                            locked,
                            if (changePassword) newPassword else null
                        )
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VibeViolet),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Save Stage Settings", fontWeight = FontWeight.Bold)
                }
            }
            if (isOwner && room.bannedUserIds.isNotEmpty()) {
                item {
                    Text(
                        text = "Banned from this room (${room.bannedUserIds.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = VibeCoral
                    )
                }
                items(room.bannedUserIds, key = { "banned_room_user_$it" }) { bannedId ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = bannedId,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        OutlinedButton(
                            onClick = { onUnblockRoomMember(bannedId) },
                            modifier = Modifier.testTag("unblock_room_member_$bannedId")
                        ) {
                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Unblock")
                        }
                    }
                }
            }

            if (eligibleSpeakers.isNotEmpty()) {
                item {
                    OutlinedButton(
                        onClick = {
                            onMuteAllSpeakers()
                            onDismiss()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("host_mute_all_button")
                    ) {
                        Icon(Icons.Filled.MicOff, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Mute All Stage Speakers", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (isOwner && eligibleSpeakers.isNotEmpty()) {
                item {
                    Text(
                        text = "Transfer Ownership Safely",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = VibeCyan
                    )
                }
                items(eligibleSpeakers, key = { "xfer_${it.seatIndex}" }) { seat ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                VibeAvatar(seat.occupantAvatarUrl, seat.occupantName, size = 36.dp, vipLevel = seat.occupantVipLevel, frameColorArgb = seat.occupantFrameColorArgb)
                                Text("${seat.occupantName} (Seat ${seat.seatIndex})", style = MaterialTheme.typography.bodyMedium)
                            }
                            OutlinedButton(onClick = { transferTarget = seat }) {
                                Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Make Host")
                            }
                        }
                    }
                }
            }

            if (canEndRoom) {
                item {
                    OutlinedButton(
                        onClick = { confirmEndRoom = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = VibeCoral),
                        border = BorderStroke(1.dp, VibeCoral.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("host_end_room_button")
                    ) {
                        Text("End Voice Room for Everyone", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    transferTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { transferTarget = null },
            title = { Text("Transfer Room Ownership?") },
            text = {
                Text("${target.occupantName} will become the dedicated Host in Seat 0 and receive full host controls.")
            },
            confirmButton = {
                Button(onClick = {
                    onTransferOwnership(target)
                    transferTarget = null
                    onDismiss()
                }) {
                    Text("Confirm Transfer")
                }
            },
            dismissButton = {
                TextButton(onClick = { transferTarget = null }) { Text("Cancel") }
            }
        )
    }

    if (confirmEndRoom) {
        AlertDialog(
            onDismissRequest = { confirmEndRoom = false },
            title = { Text("End Voice Room?") },
            text = { Text("All speakers and listeners will be disconnected from \"${room.title}\".") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmEndRoom = false
                        onDismiss()
                        onEndRoom()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VibeCoral)
                ) {
                    Text("End Room")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmEndRoom = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoomOnlineMembersSheet(
    isHost: Boolean,
    isOwner: Boolean = isHost,
    currentUserId: String = "",
    onlineUsers: List<RoomOnlineMember> = emptyList(),
    listeners: List<RoomListener>,
    hasOpenSpeakerSeat: Boolean = false,
    onAssignListenerToOpenSeat: ((RoomListener) -> Unit)? = null,
    onOpenUserProfile: ((String) -> Unit)? = null,
    onToggleRoomAdmin: ((userId: String, username: String, promote: Boolean) -> Unit)? = null,
    onReportListener: (RoomListener) -> Unit,
    blockedUserIds: List<String> = emptyList(),
    onBlockListener: (RoomListener) -> Unit,
    onUnblockListener: (RoomListener) -> Unit = {},
    onKickMember: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    // Only show users verified by the live room session + online presence stream.
    // Never repopulate the list from stale listener documents.
    val displayMembers = onlineUsers

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .testTag("room_online_members_sheet"),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "Online in Room (${displayMembers.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.testTag("online_members_sheet_title")
                )
            }
            if (displayMembers.isEmpty()) {
                item {
                    Text(
                        text = "No online members right now.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(displayMembers, key = { "online_${it.userId}" }) { member ->
                    val roleLabel = when (member.stageRole) {
                        "HOST" -> "Host · Seat 0"
                        "SPEAKER" -> "Speaker · Seat ${member.seatIndex ?: "-"}"
                        else -> "Listener (Audience)"
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (onOpenUserProfile != null) {
                                        Modifier.clickable {
                                            onDismiss()
                                            onOpenUserProfile(member.userId)
                                        }
                                    } else {
                                        Modifier
                                    }
                                )
                                .testTag("online_member_row_${member.userId}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            VibeAvatar(member.avatarUrl, member.username, size = 38.dp, vipLevel = member.vipLevel, frameColorArgb = member.frameColorArgb)
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = member.username,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    VipMiniBadge(vipLevel = member.vipLevel)
                                    if (member.isRoomAdmin && member.stageRole != "HOST") {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = VibeGold.copy(alpha = 0.2f)
                                        ) {
                                            Text(
                                                text = "Admin",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = VibeGold,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = roleLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (member.stageRole == "HOST") VibeGold else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (member.userId != currentUserId) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (isOwner && member.stageRole != "HOST" && onToggleRoomAdmin != null) {
                                    IconButton(
                                        onClick = {
                                            onToggleRoomAdmin(member.userId, member.username, !member.isRoomAdmin)
                                        },
                                        modifier = Modifier.testTag("member_admin_toggle_${member.userId}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AdminPanelSettings,
                                            contentDescription = if (member.isRoomAdmin) "Remove Room Admin" else "Promote to Room Admin",
                                            tint = if (member.isRoomAdmin) VibeGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                                if (isHost && member.stageRole == "LISTENER" && hasOpenSpeakerSeat && onAssignListenerToOpenSeat != null) {
                                    val listenerModel = RoomListener(
                                        userId = member.userId,
                                        username = member.username,
                                        avatarUrl = member.avatarUrl,
                                        vipLevel = member.vipLevel,
                                        gender = member.gender
                                    )
                                    IconButton(
                                        onClick = { onAssignListenerToOpenSeat(listenerModel) },
                                        modifier = Modifier.testTag("listeners_sheet_assign_${member.userId}")
                                    ) {
                                        Icon(Icons.Filled.PersonAdd, contentDescription = "Seat ${member.username}", tint = VibeCyan, modifier = Modifier.size(19.dp))
                                    }
                                }
                                val listenerModel = RoomListener(
                                    userId = member.userId,
                                    username = member.username,
                                    avatarUrl = member.avatarUrl,
                                    vipLevel = member.vipLevel,
                                    gender = member.gender
                                )
                                IconButton(onClick = { onReportListener(listenerModel) }) {
                                    Icon(Icons.Filled.Flag, contentDescription = "Report user", modifier = Modifier.size(18.dp))
                                }
                                if (member.userId in blockedUserIds) {
                                    IconButton(onClick = { onUnblockListener(listenerModel) }) {
                                        Icon(Icons.Filled.Check, contentDescription = "Unblock user", tint = VibeCyan, modifier = Modifier.size(18.dp))
                                    }
                                } else {
                                    IconButton(onClick = { onBlockListener(listenerModel) }) {
                                        Icon(Icons.Filled.Block, contentDescription = "Block user", tint = VibeCoral, modifier = Modifier.size(18.dp))
                                    }
                                }
                                if (isOwner && member.stageRole != "HOST") {
                                    IconButton(
                                        onClick = { onKickMember(member.userId) },
                                        modifier = Modifier.testTag("kick_room_member_${member.userId}")
                                    ) {
                                        Icon(Icons.Filled.PersonRemove, contentDescription = "Kick and ban from room", tint = VibeCoral, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SpeakerSeatActionDialog(
    seat: VoiceSeat,
    isCurrentUserHost: Boolean,
    isCurrentUserOwner: Boolean = isCurrentUserHost,
    isOccupantRoomAdmin: Boolean = false,
    ownerOnline: Boolean = true,
    isMySeat: Boolean,
    onDismiss: () -> Unit,
    onToggleMute: () -> Unit,
    onRemoveFromSeat: () -> Unit,
    onToggleRoomAdmin: ((Boolean) -> Unit)? = null,
    onQuickGift: (() -> Unit)? = null,
    onViewProfile: (() -> Unit)? = null,
    onReportUser: () -> Unit,
    onBlockUser: () -> Unit,
    onKickUser: (() -> Unit)? = null,
    canKickOccupant: Boolean = false
) {
    val hostOfflineSeat = seat.isHostSeat && !ownerOnline
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = if (onViewProfile != null && seat.occupantId.isNotBlank()) {
                    Modifier.clickable { onDismiss(); onViewProfile() }
                } else {
                    Modifier
                }
            ) {
                if (hostOfflineSeat) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.PersonOff,
                                contentDescription = "Host offline",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                } else {
                    VibeAvatar(seat.occupantAvatarUrl, seat.occupantName, size = 42.dp, vipLevel = seat.occupantVipLevel)
                }
                Column {
                    Text(seat.occupantName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = when {
                            hostOfflineSeat -> "Dedicated Host Seat (0) · OFFLINE"
                            seat.isHostSeat -> "Dedicated Host Seat (0)"
                            isOccupantRoomAdmin -> "Speaker Seat ${seat.seatIndex} · Room Admin"
                            else -> "Speaker Seat ${seat.seatIndex}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (hostOfflineSeat) VibeCoral else VibeCyan
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (onViewProfile != null && seat.occupantId.isNotBlank()) {
                    OutlinedButton(
                        onClick = { onDismiss(); onViewProfile() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("seat_dialog_view_profile")
                    ) {
                        Text("View Profile")
                    }
                }
                if (!hostOfflineSeat && (isMySeat || isCurrentUserHost)) {
                    Button(
                        onClick = { onToggleMute(); onDismiss() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = if (seat.muted) Icons.Filled.Mic else Icons.Filled.MicOff,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (seat.muted) "Unmute Microphone" else "Mute Microphone")
                    }
                }
                if (!seat.isHostSeat && !isMySeat && canKickOccupant && onKickUser != null) {
                    OutlinedButton(
                        onClick = { onKickUser(); onDismiss() },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = VibeCoral),
                        modifier = Modifier.fillMaxWidth().testTag("seat_dialog_kick_user")
                    ) {
                        Icon(Icons.Filled.PersonRemove, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Kick from Room")
                    }
                }
                if (!seat.isHostSeat && (isMySeat || isCurrentUserHost)) {
                    OutlinedButton(
                        onClick = { onRemoveFromSeat(); onDismiss() },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = VibeCoral),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.PersonRemove, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isMySeat) "Step Down to Listener" else "Lift Up · Remove from Seat")
                    }
                }
                if (isCurrentUserOwner && !seat.isHostSeat && !isMySeat && onToggleRoomAdmin != null) {
                    OutlinedButton(
                        onClick = {
                            onToggleRoomAdmin(!isOccupantRoomAdmin)
                            onDismiss()
                        },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (isOccupantRoomAdmin) VibeCoral else VibeGold
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("seat_dialog_toggle_admin")
                    ) {
                        Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isOccupantRoomAdmin) "Remove Room Admin" else "Make Room Admin")
                    }
                }
                if (!isMySeat) {
                    if (onQuickGift != null && !hostOfflineSeat) {
                        Button(
                            onClick = { onDismiss(); onQuickGift() },
                            colors = ButtonDefaults.buttonColors(containerColor = VibePink),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("seat_dialog_send_gift")
                        ) {
                            Text("Send Gift to ${seat.occupantName}", fontWeight = FontWeight.Bold)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { onReportUser(); onDismiss() },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Flag, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Report")
                        }
                        OutlinedButton(
                            onClick = { onBlockUser(); onDismiss() },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = VibeCoral),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Block")
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeatManagerActionSheet(
    seatIndex: Int,
    isLocked: Boolean,
    isOccupied: Boolean,
    isMuted: Boolean = false,
    showTakeSeat: Boolean,
    onCloseSeat: () -> Unit,
    onMute: () -> Unit,
    onInvite: () -> Unit,
    onTakeSeat: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 8.dp)
                    .width(48.dp)
                    .height(5.dp)
                    .background(Color(0xFFB8BEC5), RoundedCornerShape(50))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Seat $seatIndex", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (isLocked) "Open Seat" else "Close Seat",
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onCloseSeat)
                    .padding(vertical = 17.dp),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            HorizontalDivider(color = Color(0xFFE8E8EC))
            Text(
                text = if (isMuted) "Unmute" else "Mute",
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onMute)
                    .padding(vertical = 17.dp),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            HorizontalDivider(color = Color(0xFFE8E8EC))
            Text(
                "Invite",
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onInvite)
                    .padding(vertical = 17.dp),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (showTakeSeat) {
                HorizontalDivider(color = Color(0xFFE8E8EC))
                Text(
                    "Take a Seat",
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onTakeSeat)
                        .padding(vertical = 17.dp),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleMedium,
                    color = VibeViolet,
                    fontWeight = FontWeight.SemiBold
                )
            }
            HorizontalDivider(color = Color(0xFFE8E8EC))
            Text(
                "Cancel",
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onDismiss)
                    .padding(vertical = 17.dp),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InviteSpeakerSheet(
    targetSeatIndex: Int,
    room: VoiceRoom,
    stage: VoiceStage,
    listeners: List<RoomListener>,
    onlineMembers: List<RoomOnlineMember> = emptyList(),
    followingProfiles: List<UserProfile>,
    followingIds: Set<String> = emptySet(),
    partnerSeat: PartnerSeatState? = null,
    onToggleSeatLock: ((Boolean) -> Unit)? = null,
    onToggleSeatMute: ((Boolean) -> Unit)? = null,
    onModeratePartnerSeat: ((Boolean) -> Unit)? = null,
    onOpenUserProfile: ((String) -> Unit)? = null,
    onAssignToSeat: (userId: String, username: String, avatarUrl: String, vipLevel: Long, gender: String) -> Unit,
    onInviteUserToRoom: (userId: String) -> Unit,
    onDismiss: () -> Unit
) {
    val targetSeat = stage.speakerSeats.firstOrNull { it.seatIndex.toInt() == targetSeatIndex }
    val seatedUserIds = remember(stage, partnerSeat) {
        ((listOf(stage.hostSeat) + stage.speakerSeats).map { it.occupantId } +
            listOfNotNull(partnerSeat?.occupantId?.takeIf { it.isNotBlank() }))
            .filter { it.isNotBlank() }
            .toSet()
    }
    val unseatedListeners = remember(onlineMembers, listeners, seatedUserIds) {
        onlineMembers.filter { it.userId.isNotBlank() && it.userId !in seatedUserIds }.distinctBy { it.userId }
            .ifEmpty { listeners.filter { it.userId !in seatedUserIds }.map { listener ->
                RoomOnlineMember(userId = listener.userId, username = listener.username, avatarUrl = listener.avatarUrl, vipLevel = listener.vipLevel, gender = listener.gender, stageRole = "LISTENER")
            } }
    }
    val listenerIds = remember(unseatedListeners) { unseatedListeners.map { it.userId }.toSet() }
    val ownerId = room.effectiveOwnerId
    val availableFollowing = remember(followingProfiles, seatedUserIds, ownerId, followingIds) {
        followingProfiles.filter { it.userId != ownerId && it.userId != room.hostId && it.userId !in seatedUserIds }.sortedByDescending { it.userId in followingIds }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .testTag("invite_speaker_sheet"),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Invite Speaker · Seat $targetSeatIndex",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Invite a room listener or someone you follow to this seat. They must accept the seat invitation before being seated.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (targetSeat != null && onToggleSeatLock != null) {
                        val locked = targetSeat.seatLocked
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.padding(top = 6.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Filled.Lock, contentDescription = null, tint = if (locked) VibePink else VibeCyan, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = if (locked) "Seat $targetSeatIndex Locked" else "Lock Seat $targetSeatIndex",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Switch(
                                    checked = locked,
                                    onCheckedChange = { nextLocked ->
                                        onToggleSeatLock(nextLocked)
                                    },
                                    modifier = Modifier.testTag("invite_sheet_lock_seat_toggle")
                                )
                            }
                        }
                    }
                    val seatMicMuted = targetSeat?.muted ?: partnerSeat?.muted
                    val hasOccupiedTarget = targetSeat?.isOccupied == true || (targetSeat == null && partnerSeat?.isOccupied == true)
                    val onChangeMute = when {
                        targetSeat?.isOccupied == true && onToggleSeatMute != null -> onToggleSeatMute
                        targetSeat == null && partnerSeat?.isOccupied == true && onModeratePartnerSeat != null -> onModeratePartnerSeat
                        else -> null
                    }
                    if (hasOccupiedTarget && seatMicMuted != null && onChangeMute != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.padding(top = 6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(
                                        if (seatMicMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                                        contentDescription = null,
                                        tint = if (seatMicMuted) VibePink else VibeCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(if (seatMicMuted) "Unmute Microphone" else "Mute Microphone", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                }
                                Switch(
                                    checked = seatMicMuted,
                                    onCheckedChange = onChangeMute,
                                    modifier = Modifier.testTag("invite_sheet_mute_seat_toggle")
                                )
                            }
                        }
                    }
                }
            }

            // Section 2: Room Listeners
            item {
                Text(
                    text = "Online Users in This Room (${unseatedListeners.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = VibeCyan
                )
            }
            if (unseatedListeners.isEmpty()) {
                item {
                    Text(
                        text = "No other users are currently online in this room.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(unseatedListeners, key = { "room_user_${it.userId}" }) { listener ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        onAssignToSeat(listener.userId, listener.username, listener.avatarUrl, listener.vipLevel, listener.gender)
                                        onDismiss()
                                    },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                VibeAvatar(listener.avatarUrl, listener.username, size = 38.dp, vipLevel = listener.vipLevel)
                                Column {
                                    Text(listener.username, fontWeight = FontWeight.Medium)
                                    Text("Online in this room · Tap to invite", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Button(
                                onClick = {
                                    onAssignToSeat(listener.userId, listener.username, listener.avatarUrl, listener.vipLevel, listener.gender)
                                    onDismiss()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = VibeViolet),
                                modifier = Modifier.testTag("invite_sheet_assign_listener_${listener.userId}")
                            ) {
                                Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Invite")
                            }
                        }
                    }
                }
            }

            // Section 3: Following Contacts
            item {
                Text(
                    text = "Following Contacts (${availableFollowing.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = VibePink
                )
            }
            if (availableFollowing.isEmpty()) {
                item {
                    Text(
                        text = "Follow users from Explore to invite them straight to your stage.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(availableFollowing, key = { "following_${it.userId}" }) { contact ->
                    val isInRoom = contact.userId in listenerIds
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .then(
                                        if (onOpenUserProfile != null) {
                                            Modifier.clickable {
                                                onDismiss()
                                                onOpenUserProfile(contact.userId)
                                            }
                                        } else {
                                            Modifier
                                        }
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                VibeAvatar(
                                    avatarUrl = contact.avatarUrl,
                                    username = contact.username,
                                    size = 38.dp,
                                    vipLevel = contact.vipLevel,
                                    online = contact.online && contact.showOnlineStatus
                                )
                                Column {
                                    Text(contact.username, fontWeight = FontWeight.Medium)
                                    Text(
                                        text = when {
                                            isInRoom -> "In room · Ready for Seat $targetSeatIndex"
                                            contact.online && contact.showOnlineStatus -> "Following · Online"
                                            else -> "Following · Send room invite"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (isInRoom) {
                                Button(
                                    onClick = {
                                        onAssignToSeat(contact.userId, contact.username, contact.avatarUrl, contact.vipLevel, contact.gender)
                                        onDismiss()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = VibeViolet),
                                    modifier = Modifier.testTag("invite_sheet_assign_following_${contact.userId}")
                                ) {
                                    Text("Invite")
                                }
                            } else {
                                OutlinedButton(
                                    onClick = {
                                        onInviteUserToRoom(contact.userId)
                                    },
                                    modifier = Modifier.testTag("invite_sheet_invite_following_${contact.userId}")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Invite")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SeatInvitationDialog(
    request: SpeakerRequest,
    onAcceptInvitation: () -> Unit = {},
    onRejectInvitation: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val seatLabel = when (request.preferredSeatIndex) {
        9L -> "the Partner Seat"
        in 1L..8L -> "Seat ${request.preferredSeatIndex}"
        else -> "an open speaker seat"
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.PersonAdd, contentDescription = null, tint = VibeGold)
                Text(if (request.preferredSeatIndex == 9L) "Partner Seat Invitation" else "Seat Invitation", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Text(
                "The Room Owner or Admin invited you to join $seatLabel. Your seat will be assigned only after you accept."
            )
        },
        confirmButton = {
            Button(
                    onClick = { onAcceptInvitation(); onDismiss() },
                    colors = ButtonDefaults.buttonColors(containerColor = VibeEmerald),
                    modifier = Modifier.testTag("accept_seat_invitation_button")
                ) { Text("Accept") }
        },
        dismissButton = {
            TextButton(
                    onClick = { onRejectInvitation(); onDismiss() },
                    modifier = Modifier.testTag("reject_seat_invitation_button")
                ) { Text("Reject") }
        }
    )
}
