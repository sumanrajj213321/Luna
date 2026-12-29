package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.style.TextAlign
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.focus.onFocusChanged
import kotlinx.coroutines.delay
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Female
import androidx.compose.material.icons.filled.Male
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import coil.compose.AsyncImage
import com.example.R
import com.example.tagsspace.model.BondTag
import com.example.tagsspace.model.BondType
import com.example.tagsspace.ui.components.TagsGrid
import com.example.data.model.FollowEdge
import com.example.data.model.GiftTransaction
import com.example.data.model.GiftCatalogItem
import com.example.data.model.VibeCatalogDefaults
import com.example.ui.components.RoomAvatarImage
import com.example.ui.components.CharmEmblem
import com.example.ui.components.GiftCatalogArtwork
import com.example.data.model.UserProfile
import com.example.data.model.LevelProgression
import com.example.data.model.VibeShopCatalog
import com.example.data.model.VoiceRoom
import com.example.ui.components.BiologicalGenderBadge
import com.example.ui.components.LevelBadge
import com.example.ui.components.ReportUserOrRoomDialog
import com.example.ui.components.VibeAvatar
import com.example.ui.components.VipMiniBadge
import com.example.ui.components.premiumShimmer
import com.example.ui.components.VipShiningNameText
import com.example.ui.theme.VibeCoral
import com.example.ui.theme.VibeCyan
import com.example.ui.theme.VibeEmerald
import com.example.ui.theme.VibeGold
import com.example.ui.theme.VibePink
import com.example.ui.theme.VibeViolet
import com.example.util.countryOptions
import com.example.util.countryOptionForName
import com.example.util.countryFlagEmoji

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun EditProfileSheet(
    profile: UserProfile,
    onDismiss: () -> Unit,
    onSave: (
        username: String,
        bio: String,
        avatarUrl: String,
        coverUrl: String,
        gender: String,
        age: Long,
        showAge: Boolean,
        showGender: Boolean,
        showOnlineStatus: Boolean,
        profileTags: List<String>,
        country: String,
        onComplete: (Result<Unit>) -> Unit
    ) -> Unit
) {
    var username by remember(profile.username) { mutableStateOf(profile.username) }
    var bio by remember(profile.bio) { mutableStateOf(profile.bio) }
    var avatarUrl by remember(profile.avatarUrl) { mutableStateOf(profile.avatarUrl) }
    var coverUrl by remember(profile.coverUrl) { mutableStateOf(profile.coverUrl) }
    var gender by remember(profile.gender) { mutableStateOf(profile.gender) }
    var ageText by remember(profile.age) {
        mutableStateOf(if (profile.age > 0L) profile.age.toString() else "")
    }
    var ageError by remember { mutableStateOf<String?>(null) }
    val ageBringIntoViewRequester = remember { BringIntoViewRequester() }
    val ageScrollScope = rememberCoroutineScope()
    var saveError by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    var showAge by remember(profile.showAge) { mutableStateOf(profile.showAge) }
    var showGender by remember(profile.showGender) { mutableStateOf(profile.showGender) }
    var showOnline by remember(profile.showOnlineStatus) { mutableStateOf(profile.showOnlineStatus) }
    var selectedCountry by remember(profile.location) { mutableStateOf(countryOptionForName(profile.location)?.name.orEmpty()) }
    var showCountryPicker by remember { mutableStateOf(false) }
    val countryLocked = profile.countryLastChangedAt?.toDate()?.time?.let { System.currentTimeMillis() < it + 30L * 24 * 60 * 60 * 1000 } == true
    val countryUnlockDate = profile.countryLastChangedAt?.toDate()?.time?.plus(30L * 24 * 60 * 60 * 1000L)
    var selectedProfileTags by remember(profile.userId) { mutableStateOf(profile.profileTags.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(4)) }
    var customProfileTag by remember { mutableStateOf("") }
    val recommendedProfileTags = listOf("Diva", "Social", "Detective", "Lucky", "2000's Kid", "Music Lover", "Traveller", "Gamer", "Introvert", "Extrovert", "Foodie", "Dreamer", "Fashionista", "Bookworm", "Anime Lover", "Artist", "Nature Lover", "Funny")

    var pendingAvatarUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCoverUri by remember { mutableStateOf<Uri?>(null) }

    val avatarPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> pendingAvatarUri = uri }

    val coverPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> pendingCoverUri = uri }

    pendingAvatarUri?.let { selectedUri ->
        ImageCropDialog(
            imageUri = selectedUri,
            title = "Adjust Profile Photo",
            aspectRatio = 1f,
            onCancel = { pendingAvatarUri = null },
            onApply = { croppedUri ->
                avatarUrl = croppedUri.toString()
                pendingAvatarUri = null
            }
        )
    }
    pendingCoverUri?.let { selectedUri ->
        ImageCropDialog(
            imageUri = selectedUri,
            title = "Adjust Cover Photo",
            aspectRatio = 2.55f,
            onCancel = { pendingCoverUri = null },
            onApply = { croppedUri ->
                coverUrl = croppedUri.toString()
                pendingCoverUri = null
            }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = true
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(0.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Text(
                        "Edit Profile & Privacy",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Button(
                        enabled = !isSaving,
                        onClick = {
                            val parsedAge = if (ageText.isBlank()) 0L else ageText.toLongOrNull() ?: -1L
                            if (parsedAge != 0L && parsedAge !in 13L..120L) {
                                ageError = "Enter an exact age between 13 and 120, or clear the field."
                            } else if (!isSaving) {
                                isSaving = true
                                saveError = null
                                onSave(username, bio, avatarUrl, coverUrl, gender, parsedAge, showAge, showGender, showOnline, selectedProfileTags, selectedCountry) { result ->
                                    isSaving = false
                                    result.onSuccess { onDismiss() }
                                        .onFailure { error -> saveError = error.localizedMessage ?: "Profile update failed. Please try again." }
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = VibeViolet),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        modifier = Modifier.height(40.dp).testTag("save_profile_button")
                    ) {
                        Text(if (isSaving) "Saving..." else "Save")
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f, fill = true)
                        .fillMaxWidth()
                        .imePadding()
                        .verticalScroll(rememberScrollState(), enabled = true)
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
            Text("Country", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            OutlinedButton(onClick = { if (!countryLocked) showCountryPicker = true }, enabled = !countryLocked, modifier = Modifier.fillMaxWidth().testTag("edit_profile_country")) {
                Text(if (selectedCountry.isBlank()) "🌐  Select your country" else "${countryOptionForName(selectedCountry)?.flag.orEmpty()}  $selectedCountry")
            }
            if (countryLocked && countryUnlockDate != null) {
                Text("Country can be changed again after " + java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.getDefault()).format(java.util.Date(countryUnlockDate)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else Text("You can change your country once every 30 days.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (showCountryPicker) {
                var countryQuery by remember { mutableStateOf("") }
                AlertDialog(onDismissRequest = { showCountryPicker = false }, title = { Text("Select country") },
                    text = {
                        Column {
                            OutlinedTextField(value = countryQuery, onValueChange = { countryQuery = it }, label = { Text("Search country") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                                items(countryOptions.filter { it.name.contains(countryQuery, ignoreCase = true) }) { option ->
                                    TextButton(onClick = { selectedCountry = option.name; showCountryPicker = false }, modifier = Modifier.fillMaxWidth()) {
                                        Text("${option.flag}  ${option.name}", modifier = Modifier.fillMaxWidth())
                                    }
                                }
                            }
                        }
                    }, confirmButton = { TextButton(onClick = { showCountryPicker = false }) { Text("Close") } })
            }

            // Keep Age near the top so it is reachable immediately without scrolling
            // through the photo previews, profile tags, and other lower settings.
            OutlinedTextField(
                value = ageText,
                onValueChange = { raw ->
                    val digits = raw.filter { it.isDigit() }.take(3)
                    ageText = digits
                    ageError = null
                },
                label = { Text("Exact Age (13–120 years)") },
                placeholder = { Text("e.g. 21") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                isError = ageError != null,
                supportingText = ageError?.let { err -> { Text(err) } },
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewRequester(ageBringIntoViewRequester)
                    .onFocusChanged { focusState ->
                        if (focusState.isFocused) {
                            ageScrollScope.launch {
                                delay(180)
                                ageBringIntoViewRequester.bringIntoView()
                            }
                        }
                    }
                    .testTag("edit_profile_age_input")
            )

            Text("Profile Tags · Choose up to 4", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Recommended tags", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                recommendedProfileTags.forEach { tag ->
                    FilterChip(selected = tag in selectedProfileTags, onClick = {
                        selectedProfileTags = if (tag in selectedProfileTags) selectedProfileTags - tag
                        else if (selectedProfileTags.size < 4) selectedProfileTags + tag else selectedProfileTags
                    }, label = { Text(tag) })
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(value = customProfileTag, onValueChange = { customProfileTag = it.take(24) }, modifier = Modifier.weight(1f), label = { Text("Create your own tag") }, singleLine = true)
                Button(onClick = {
                    val tag = customProfileTag.trim().replace(Regex("\\s+"), " ")
                    if (tag.isNotBlank() && selectedProfileTags.size < 4 && selectedProfileTags.none { it.equals(tag, true) }) {
                        selectedProfileTags = selectedProfileTags + tag
                        customProfileTag = ""
                    }
                }, enabled = selectedProfileTags.size < 4 && customProfileTag.isNotBlank()) { Text("Add") }
            }
            if (selectedProfileTags.isNotEmpty()) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    selectedProfileTags.forEach { tag -> FilterChip(selected = true, onClick = { selectedProfileTags = selectedProfileTags - tag }, label = { Text("$tag ×") }) }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Avatar Photo")
                }
                OutlinedButton(
                    onClick = { coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Cover Photo")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    VibeAvatar(
                        avatarUrl = avatarUrl,
                        username = username,
                        size = 76.dp,
                        vipLevel = if (profile.isVipActive) profile.vipLevel else 0L
                    )
                    Text("Profile DP", style = MaterialTheme.typography.labelSmall)
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text("Cover Preview", style = MaterialTheme.typography.labelSmall)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(76.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        if (coverUrl.isNotBlank()) {
                            AsyncImage(
                                model = coverUrl,
                                contentDescription = "Selected cover photo preview",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("No cover selected", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = username,
                onValueChange = { username = it.take(30) },
                label = { Text("Username") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = bio,
                onValueChange = { bio = it.take(200) },
                label = { Text("Signature") },
                placeholder = { Text("Write your signature...") },
                supportingText = { Text("${bio.length}/200") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            val genderLocked = profile.gender != "UNSPECIFIED" || profile.genderChangeCount >= 1L
            Text(
                if (genderLocked) "Gender" else "Gender (choose once)",
                style = MaterialTheme.typography.labelLarge
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("UNSPECIFIED", "FEMALE", "MALE", "NON_BINARY").forEach { g ->
                    FilterChip(
                        selected = gender == g,
                        enabled = !genderLocked,
                        onClick = { gender = g },
                        label = {
                            when (g) {
                                "FEMALE" -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Filled.Female, contentDescription = null, tint = Color(0xFFE84393), modifier = Modifier.size(16.dp))
                                    Text("Female", style = MaterialTheme.typography.labelSmall)
                                }
                                "MALE" -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Filled.Male, contentDescription = null, tint = Color(0xFF2563EB), modifier = Modifier.size(16.dp))
                                    Text("Male", style = MaterialTheme.typography.labelSmall)
                                }
                                "NON_BINARY" -> Text("Non-binary", style = MaterialTheme.typography.labelSmall)
                                else -> Text("Unspecified", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    )
                }
            }
            if (genderLocked) {
                Text(
                    "Your gender selection is permanent and cannot be edited.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }




            // Extra scroll tail keeps the final controls clear of the keyboard.
            Spacer(modifier = Modifier.height(72.dp))
                }

            }
        }
    }
}

@Composable
fun ImageCropDialog(
    imageUri: Uri,
    title: String = "Adjust Photo",
    aspectRatio: Float = 1f,
    onCancel: () -> Unit,
    onApply: (Uri) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var sourceBitmap by remember(imageUri) { mutableStateOf<Bitmap?>(null) }
    var loadError by remember(imageUri) { mutableStateOf<String?>(null) }
    var zoom by remember(imageUri) { mutableStateOf(1f) }
    var offsetX by remember(imageUri) { mutableStateOf(0f) }
    var offsetY by remember(imageUri) { mutableStateOf(0f) }
    var previewSize by remember(imageUri) { mutableStateOf(IntSize.Zero) }
    var rotation by remember(imageUri) { mutableIntStateOf(0) }
    var flipped by remember(imageUri) { mutableStateOf(false) }
    var saving by remember(imageUri) { mutableStateOf(false) }
    var saveError by remember(imageUri) { mutableStateOf<String?>(null) }

    LaunchedEffect(imageUri) {
        val decoded = withContext(Dispatchers.IO) {
            context.contentResolver.openInputStream(imageUri)?.use { BitmapFactory.decodeStream(it) }
        }
        if (decoded == null) loadError = "This photo could not be opened. Please choose another photo."
        else sourceBitmap = decoded
    }

    fun saveCrop() {
        val original = sourceBitmap ?: return
        if (previewSize.width <= 0 || previewSize.height <= 0 || saving) return
        saving = true
        saveError = null
        val z = zoom; val dx = offsetX; val dy = offsetY
        val size = previewSize; val turn = rotation; val flip = flipped
        scope.launch {
            try {
                val croppedUri = withContext(Dispatchers.IO) {
                    val outputWidth = 1200
                    val outputHeight = (outputWidth / aspectRatio).toInt().coerceAtLeast(1)
                    val result = Bitmap.createBitmap(outputWidth, outputHeight, Bitmap.Config.ARGB_8888)
                    val canvas = AndroidCanvas(result)
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                    canvas.drawColor(android.graphics.Color.BLACK)
                    val swapped = turn % 180 != 0
                    val visualW = if (swapped) original.height else original.width
                    val visualH = if (swapped) original.width else original.height
                    val fitScale = (if (aspectRatio > 1f) max(outputWidth.toFloat() / visualW, outputHeight.toFloat() / visualH) else min(outputWidth.toFloat() / visualW, outputHeight.toFloat() / visualH)) * z
                    val drawW = original.width * fitScale
                    val drawH = original.height * fitScale
                    val sx = outputWidth.toFloat() / size.width
                    val sy = outputHeight.toFloat() / size.height
                    canvas.save()
                    canvas.translate(outputWidth / 2f + dx * sx, outputHeight / 2f + dy * sy)
                    canvas.rotate(turn.toFloat())
                    canvas.scale(if (flip) -1f else 1f, 1f)
                    canvas.drawBitmap(original, null, RectF(-drawW / 2f, -drawH / 2f, drawW / 2f, drawH / 2f), paint)
                    canvas.restore()
                    val outputFile = File(context.filesDir, "image_crop_" + System.currentTimeMillis() + ".jpg")
                    val compressed = try {
                        FileOutputStream(outputFile).use { output ->
                            result.compress(Bitmap.CompressFormat.JPEG, 90, output).also { output.flush() }
                        }
                    } finally { result.recycle() }
                    check(compressed && outputFile.exists() && outputFile.length() > 0L) {
                        "Could not prepare the photo. Please try again."
                    }
                    Uri.fromFile(outputFile)
                }
                onApply(croppedUri)
            } catch (error: Exception) {
                saveError = error.localizedMessage ?: "Could not prepare this photo. Please try again."
            } finally { saving = false }
        }
    }

    Dialog(onDismissRequest = onCancel,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Surface(Modifier.fillMaxSize(), color = Color.Black) {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(Modifier.fillMaxWidth().height(54.dp).zIndex(2f), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = onCancel, enabled = !saving) { Text("‹  Back", color = Color.White) }
                    Text(title, color = Color.White, style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold, maxLines = 1)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        TextButton(onClick = { rotation = (rotation + 90) % 360; offsetX = 0f; offsetY = 0f },
                            enabled = sourceBitmap != null && !saving) { Text("↻ Rotate", color = Color.White) }
                        TextButton(onClick = { saveCrop() },
                            enabled = sourceBitmap != null && !saving && loadError == null) {
                            Text(if (saving) "Saving…" else "Save", color = Color(0xFFBFA0FF), fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().zIndex(2f).padding(bottom = 10.dp), horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { flipped = !flipped }, enabled = sourceBitmap != null && !saving) {
                        Text(if (flipped) "✓ Flip" else "⇋ Flip", color = Color.White)
                    }
                    Text("Drag to position · Pinch to zoom", color = Color.LightGray,
                        style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 14.dp))
                }
                val bitmap = sourceBitmap
                if (bitmap != null) {
                    Box(Modifier.fillMaxWidth().weight(1f).heightIn(max = 420.dp).clipToBounds().onSizeChanged { previewSize = it }
                        .pointerInput(bitmap, previewSize, rotation, flipped) {
                            detectTransformGestures { _, pan, gestureZoom, _ ->
                                zoom = (zoom * gestureZoom).coerceIn(1f, 5f)
                                val w = previewSize.width.toFloat()
                                val h = previewSize.height.toFloat()
                                if (w > 0f && h > 0f) {
                                    val swapped = rotation % 180 != 0
                                    val imageW = if (swapped) bitmap.height else bitmap.width
                                    val imageH = if (swapped) bitmap.width else bitmap.height
                                    val base = if (aspectRatio > 1f) max(w / imageW, h / imageH) else min(w / imageW, h / imageH)
                                    val maxX = ((imageW * base * zoom - w) / 2f).coerceAtLeast(0f)
                                    val maxY = ((imageH * base * zoom - h) / 2f).coerceAtLeast(0f)
                                    offsetX = (offsetX + pan.x).coerceIn(-maxX, maxX)
                                    offsetY = (offsetY + pan.y).coerceIn(-maxY, maxY)
                                }
                            }
                        }, contentAlignment = Alignment.Center) {
                        Image(bitmap.asImageBitmap(), contentDescription = "Photo crop preview",
                            contentScale = if (aspectRatio > 1f) ContentScale.Crop else ContentScale.Fit,
                            modifier = Modifier.fillMaxSize().graphicsLayer {
                                rotationZ = rotation.toFloat()
                                scaleX = zoom * if (flipped) -1f else 1f
                                scaleY = zoom
                                translationX = offsetX
                                translationY = offsetY
                            })
                        Canvas(Modifier.fillMaxSize()) {
                            val stroke = 1.dp.toPx()
                            val thirdW = size.width / 3f
                            val thirdH = size.height / 3f
                            for (i in 1..2) {
                                drawLine(Color.White.copy(alpha = 0.58f), Offset(thirdW * i, 0f),
                                    Offset(thirdW * i, size.height), strokeWidth = stroke)
                                drawLine(Color.White.copy(alpha = 0.58f), Offset(0f, thirdH * i),
                                    Offset(size.width, thirdH * i), strokeWidth = stroke)
                            }
                            drawRect(Color.White.copy(alpha = 0.9f), style = Stroke(width = 1.5.dp.toPx()))
                        }
                    }
                    Row(Modifier.fillMaxWidth().zIndex(2f).padding(top = 10.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(onClick = { zoom = (zoom - 0.25f).coerceAtLeast(1f) }) { Text("−", color = Color.White, fontSize = 22.sp) }
                        Text("Zoom " + "%.1f".format(zoom) + "×", color = Color.White, style = MaterialTheme.typography.labelLarge)
                        TextButton(onClick = { zoom = (zoom + 0.25f).coerceAtMost(5f) }) { Text("+", color = Color.White, fontSize = 22.sp) }
                        TextButton(onClick = { zoom = 1f; offsetX = 0f; offsetY = 0f; rotation = 0; flipped = false }) {
                            Text("Reset", color = Color(0xFFBFA0FF))
                        }
                    }
                } else {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(loadError ?: "Loading photo…", color = Color.White)
                    }
                }
                saveError?.let { Text(it, color = Color(0xFFFF8A80), style = MaterialTheme.typography.bodySmall) }
            }
        }
    }
}
@Composable
private fun PrivacySwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VipMembershipSheet(
    profile: UserProfile,
    onDismiss: () -> Unit,
    onUpgradeVip: (Int) -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Image(
                    painter = painterResource(id = R.drawable.img_cover_vip_crown),
                    contentDescription = "VIP Crown Showcase",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(20.dp)),
                    contentScale = ContentScale.Crop
                )
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("VIP Membership", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Balance: ${profile.coinBalance} Coins", style = MaterialTheme.typography.labelLarge, color = VibeGold, fontWeight = FontWeight.Bold)
                }
            }
            item {
                val activeTier = VibeCatalogDefaults.vipTiers.firstOrNull { it.level == profile.vipLevel.coerceIn(0L, 10L).toInt() }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (activeTier != null) VibeGold.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = if (activeTier != null) "Current Status: ${activeTier.title}" else "Current Status: Standard Member",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (activeTier != null) VibeGold else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = activeTier?.perks?.joinToString(" · ")
                                ?: "Upgrade to unlock VIP badges, stage entrance banners, and XP boosts.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            items(VibeCatalogDefaults.vipTiers, key = { it.level }) { tier ->
                val accent = Color(tier.badgeColorHex)
                val owned = profile.vipLevel >= tier.level
                val canAfford = profile.coinBalance >= tier.coinPrice
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = accent.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Filled.Star, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                                Text(tier.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = accent)
                            }
                            Text("${tier.coinPrice} Coins", style = MaterialTheme.typography.labelMedium, color = VibeGold, fontWeight = FontWeight.Bold)
                        }
                        Text("Entrance: ${tier.entranceEffect}", style = MaterialTheme.typography.labelSmall, color = VibeCyan)
                        Text(tier.perks.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Button(
                            onClick = { onUpgradeVip(tier.level) },
                            enabled = !owned && canAfford,
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = when {
                                    owned -> "Unlocked"
                                    canAfford -> "Activate VIP ${tier.level}"
                                    else -> "Need ${tier.coinPrice - profile.coinBalance} more coins"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GiftHistorySheet(
    transactions: List<GiftTransaction>,
    currentUserId: String,
    allUsers: List<UserProfile> = emptyList(),
    isOwnProfile: Boolean = true,
    isPrivate: Boolean = false,
    onPrivateChange: (Boolean) -> Unit = {},
    onDismiss: () -> Unit
) {
    val received = remember(transactions, currentUserId) {
        transactions.filter { it.recipientId == currentUserId }
            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            .take(10)
    }
    val usersById = remember(allUsers) { allUsers.associateBy { it.userId } }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = Color.White) {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                Row(
                    Modifier.fillMaxWidth().height(58.dp).padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = Color(0xFF333333))
                    }
                    Text("History", color = Color(0xFF292929), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
                if (isOwnProfile) {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Make Gift Record private", color = Color(0xFF333333), fontSize = 16.sp, fontWeight = FontWeight.Medium)
                        Switch(checked = isPrivate, onCheckedChange = onPrivateChange)
                    }
                    Text(
                        if (isPrivate) "Only you can see your received gift records."
                        else "Your received gift records are visible to other users.",
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                        color = Color(0xFF9299A6),
                        fontSize = 14.sp
                    )
                } else if (isPrivate) {
                    Text(
                        "This user's gift record is private.",
                        modifier = Modifier.fillMaxWidth().padding(22.dp),
                        color = Color(0xFF9299A6),
                        fontSize = 15.sp
                    )
                }
                if (!isPrivate || isOwnProfile) {
                    Text(
                        "Gift records",
                        modifier = Modifier.fillMaxWidth().background(Color(0xFFF3F3F3)).padding(horizontal = 18.dp, vertical = 10.dp),
                        color = Color(0xFF9299A6),
                        fontSize = 13.sp
                    )
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(22.dp)
                    ) {
                        if (received.isEmpty()) {
                            item {
                                Text(
                                    "No gifts received yet.",
                                    modifier = Modifier.padding(vertical = 20.dp),
                                    color = Color(0xFF9299A6)
                                )
                            }
                        } else {
                            items(received, key = { it.id }) { tx ->
                                val sender = usersById[tx.senderId]
                                Row(
                                    Modifier.fillMaxWidth().heightIn(min = 66.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    if (!sender?.avatarUrl.isNullOrBlank()) {
                                        AsyncImage(
                                            model = sender?.avatarUrl,
                                            contentDescription = tx.senderName,
                                            modifier = Modifier.size(58.dp).clip(CircleShape),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        VibeAvatar("", tx.senderName, size = 58.dp)
                                    }
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Text(tx.senderName.ifBlank { "Unknown user" }, color = Color(0xFF292929), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            tx.createdAt?.toDate()?.let {
                                                java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()).format(it)
                                            } ?: "",
                                            color = Color(0xFF9299A6),
                                            fontSize = 14.sp
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.width(62.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        val historyGift = remember(tx.giftId, tx.giftName) {
                                            val normalizedName = tx.giftName.trim().lowercase()
                                                .replace(Regex("[^a-z0-9]+"), " ")
                                                .trim()
                                            VibeCatalogDefaults.defaultGifts.firstOrNull { gift ->
                                                gift.id.equals(tx.giftId, ignoreCase = true)
                                            } ?: VibeCatalogDefaults.defaultGifts.firstOrNull { gift ->
                                                gift.name.trim().lowercase()
                                                    .replace(Regex("[^a-z0-9]+"), " ").trim() == normalizedName
                                            }
                                        }
                                        if (historyGift != null) {
                                            GiftCatalogArtwork(
                                                gift = historyGift,
                                                modifier = Modifier.size(54.dp)
                                            )
                                        } else {
                                            Text(
                                                tx.giftName.ifBlank { "Gift" },
                                                color = Color(0xFF777184),
                                                fontSize = 10.sp,
                                                maxLines = 2,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                        Text("x${tx.quantity.coerceAtLeast(1L)}", color = Color(0xFF9299A6), fontSize = 13.sp, fontWeight = FontWeight.Bold)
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
fun SocialGraphSheet(
    title: String = "Followers & Following",
    initialTab: Int = 0,
    following: List<FollowEdge>,
    followers: List<FollowEdge>,
    blockedUsers: List<UserProfile> = emptyList(),
    showBlockedTab: Boolean = true,
    showFriendsTab: Boolean = false,
    showOnlyBlockedTab: Boolean = false,
    onInspectUserById: ((String) -> Unit)? = null,
    onFollowUser: ((FollowEdge) -> Unit)? = null,
    onUnblockUser: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    val friends = remember(following, followers) {
        val followerIds = followers.map { it.peerId }.toSet()
        following.filter { it.peerId in followerIds }
    }
    val tabCount = if (showOnlyBlockedTab) 1 else (if (showFriendsTab) 1 else 0) + 2 + (if (showBlockedTab) 1 else 0)
    val initialIndex = (initialTab + if (showFriendsTab) 1 else 0).coerceIn(0, tabCount - 1)
    var selectedTab by remember(initialTab, showBlockedTab, showFriendsTab) { mutableIntStateOf(initialIndex) }
    var searchQuery by remember { mutableStateOf("") }
    val tabLabels = buildList {
        if (showOnlyBlockedTab) add("Blocked") else {
            if (showFriendsTab) add("Friend")
            add("Followers")
            add("Following")
            if (showBlockedTab) add("Blocked")
        }
    }
    val selectedEdges = when (tabLabels.getOrNull(selectedTab)) {
        "Friend" -> friends
        "Followers" -> followers
        "Following" -> following
        else -> emptyList()
    }
    val filteredEdges = remember(selectedEdges, searchQuery) {
        if (searchQuery.isBlank()) selectedEdges
        else selectedEdges.filter { it.peerName.contains(searchQuery, ignoreCase = true) || it.peerId.contains(searchQuery, ignoreCase = true) }
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFFFFFFFF)) {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                Row(
                    Modifier.fillMaxWidth().height(54.dp).padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = Color(0xFF333333))
                    }
                    tabLabels.forEachIndexed { index, label ->
                        Column(
                            modifier = Modifier.weight(1f).clickable { selectedTab = index }.padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(label, color = Color(0xFF252525),
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp, maxLines = 1)
                            Spacer(Modifier.height(4.dp))
                            Box(Modifier.width(if (selectedTab == index) 28.dp else 0.dp).height(4.dp)
                                .clip(RoundedCornerShape(4.dp)).background(Color(0xFFFF4D83)))
                        }
                    }
                }
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
                    placeholder = { Text("Please enter name or ID", color = Color(0xFF9AA0AA)) },
                    singleLine = true,
                    shape = RoundedCornerShape(28.dp)
                )
                if (tabLabels.getOrNull(selectedTab) == "Blocked") {
                    LazyColumn(Modifier.fillMaxWidth().weight(1f).padding(horizontal = 20.dp), contentPadding = PaddingValues(vertical = 12.dp)) {
                        val filtered = blockedUsers.filter { searchQuery.isBlank() || it.username.contains(searchQuery, true) || it.userId.contains(searchQuery, true) }
                        items(filtered, key = { "blk_${it.userId}" }) { user ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    VibeAvatar(user.avatarUrl, user.username, size = 48.dp)
                                    Text(user.username, color = Color(0xFF333333), fontWeight = FontWeight.Medium)
                                }
                                TextButton(onClick = { onUnblockUser(user.userId) }) { Text("Unblock") }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 18.dp),
                        contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (filteredEdges.isEmpty()) {
                            item {
                                Text(
                                    when (tabLabels.getOrNull(selectedTab)) {
                                        "Friend" -> "No friends yet."
                                        "Followers" -> "No followers yet."
                                        else -> "Not following anyone yet."
                                    },
                                    color = Color(0xFF8B8F98), modifier = Modifier.padding(12.dp)
                                )
                            }
                        } else {
                            items(filteredEdges, key = { "edge_${tabLabels.getOrNull(selectedTab)}_${it.peerId}" }) { edge ->
                                val isMutual = friends.any { it.peerId == edge.peerId }
                                val tab = tabLabels.getOrNull(selectedTab)
                                FollowEdgeRow(
                                    edge = edge,
                                    onClick = if (onInspectUserById != null) {
                                        { onDismiss(); onInspectUserById(edge.peerId) }
                                    } else null,
                                    trailing = when {
                                        isMutual -> "mutual"
                                        tab == "Followers" -> "follow"
                                        tab == "Following" -> "following"
                                        else -> null
                                    },
                                    onFollow = { onFollowUser?.invoke(edge) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FollowEdgeRow(
    edge: FollowEdge,
    onClick: (() -> Unit)?,
    trailing: String? = null,
    onFollow: () -> Unit = {}
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            )
            .padding(vertical = 6.dp)
            .testTag("follow_edge_row_${edge.peerId}")
    ) {
        VibeAvatar(edge.peerAvatarUrl, edge.peerName, size = 56.dp)
        Text(
            text = edge.peerName,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
        when (trailing) {
            "mutual" -> Text(
                text = "⇄",
                color = Color(0xFF9EA4AE),
                fontSize = 25.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.testTag("mutual_follow_${edge.peerId}")
            )
            "follow" -> TextButton(onClick = onFollow) {
                Text("Follow", color = Color(0xFFFF4D83), fontSize = 15.sp)
            }
            "following" -> Text(
                text = "Following",
                color = Color(0xFF8E929B),
                fontSize = 14.sp,
                modifier = Modifier.testTag("following_state_${edge.peerId}")
            )
        }
    }
}


@Composable
fun VerifiedSingerTag() {
    AsyncImage(
        model = R.drawable.officially_verified_tag_fixed,
        contentDescription = "Officially Verified",
        modifier = Modifier
            .width(238.dp)
            .height(34.dp)
            .premiumShimmer(),
        contentScale = ContentScale.Fit
    )
}
@Composable
fun RoomQuickProfileDialog(
    targetUser: UserProfile,
    currentUserId: String,
    isFollowing: Boolean,
    onDismiss: () -> Unit,
    onStartChat: () -> Unit,
    onSendGift: () -> Unit,
    onAddFriend: () -> Unit,
    onViewFullProfile: () -> Unit,
    onSubmitReport: (reason: String, details: String) -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var showReport by remember { mutableStateOf(false) }
    var showUnfollowConfirmation by remember { mutableStateOf(false) }
    var targetFollowsCurrent by remember(targetUser.userId, currentUserId) { mutableStateOf(false) }
    DisposableEffect(targetUser.userId, currentUserId) {
        if (targetUser.userId.isBlank() || currentUserId.isBlank() || targetUser.userId == currentUserId) {
            targetFollowsCurrent = false
            onDispose { }
        } else {
            val registration = FirebaseFirestore.getInstance()
                .collection("users").document(targetUser.userId)
                .collection("following").document(currentUserId)
                .addSnapshotListener { snapshot, _ -> targetFollowsCurrent = snapshot?.exists() == true }
            onDispose { registration.remove() }
        }
    }
    val isFriend = isFollowing && targetFollowsCurrent
    val gender = targetUser.gender.trim().lowercase()
    val genderIcon = when (gender) {
        "male", "m", "man" -> Icons.Filled.Male
        "female", "f", "woman" -> Icons.Filled.Female
        else -> null
    }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = Color.White,
            shadowElevation = 18.dp
        ) {
            Column(Modifier.fillMaxWidth()) {
                Box(Modifier.fillMaxWidth().height(112.dp)) {
                    if (targetUser.coverUrl.isNotBlank()) {
                        AsyncImage(
                            model = targetUser.coverUrl,
                            contentDescription = "Profile cover photo",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFFDDE5FF), Color(0xFFF5E6F1)))))
                    }
                    Box(Modifier.align(Alignment.TopEnd).padding(8.dp)) {
                        Box(
                            modifier = Modifier.size(42.dp).clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.94f)),
                            contentAlignment = Alignment.Center
                        ) {
                            IconButton(onClick = { menuExpanded = true }) {
                                Icon(Icons.Filled.MoreVert, contentDescription = "More options", tint = Color.Black)
                            }
                        }
                        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                            DropdownMenuItem(
                                text = { Text("Report") },
                                leadingIcon = { Icon(Icons.Filled.Flag, contentDescription = null) },
                                onClick = { menuExpanded = false; showReport = true }
                            )
                        }
                    }
                }
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth().offset(y = (-26).dp).clickable(onClick = onViewFullProfile),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        VibeAvatar(
                            avatarUrl = targetUser.avatarUrl,
                            username = targetUser.username,
                            size = 82.dp,
                            vipLevel = if (targetUser.isVipActive) targetUser.vipLevel else 0L,
                            userId = targetUser.userId
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    targetUser.username,
                                    color = Color(0xFF17171B),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                genderIcon?.let {
                                    Icon(it, contentDescription = gender, tint = if (gender.startsWith("f")) Color(0xFFE85D9E) else Color(0xFF438FEF), modifier = Modifier.size(22.dp))
                                }
                            }
                            Text(
                                "ID: " + targetUser.vibeId.ifBlank { "—" },
                                color = Color(0xFF9299B0),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        QuickProfileAction(Color(0xFF42A5F5), "Chat", Icons.Filled.ChatBubble, onStartChat)
                        QuickProfileAction(Color(0xFFF06A91), "Gifts", Icons.Filled.CardGiftcard, onSendGift)
                        val relationshipLabel = if (isFriend) "Friend" else if (isFollowing) "Following" else "Follow"
                        val relationshipIcon = when {
                            isFriend -> Icons.Filled.People
                            isFollowing -> Icons.Filled.PersonRemove
                            else -> Icons.Filled.PersonAdd
                        }
                        QuickProfileAction(Color(0xFF4DCE9B), relationshipLabel, relationshipIcon) {
                            if (isFollowing) showUnfollowConfirmation = true else onAddFriend()
                        }
                    }
                }
            }
        }
    }
    if (showUnfollowConfirmation) {
        AlertDialog(
            onDismissRequest = { showUnfollowConfirmation = false },
            title = { Text("Unfollow " + targetUser.username + "?") },
            text = { Text("Are you sure you want to unfollow this user?") },
            confirmButton = {
                TextButton(onClick = {
                    showUnfollowConfirmation = false
                    onAddFriend()
                }) { Text("Okay") }
            },
            dismissButton = {
                TextButton(onClick = { showUnfollowConfirmation = false }) { Text("Cancel") }
            }
        )
    }
    if (showReport) {
        ReportUserOrRoomDialog(
            targetName = targetUser.username,
            onDismiss = { showReport = false },
            onSubmit = { reason, details ->
                onSubmitReport(reason, details)
                showReport = false
            }
        )
    }
}

@Composable
private fun QuickProfileAction(
    color: Color,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Surface(
            modifier = Modifier.size(76.dp).clickable(onClick = onClick),
            shape = CircleShape,
            color = color
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(30.dp))
            }
        }
        Text(label, color = Color(0xFF56545E), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
    }
}


private fun publicProfileCount(value: Long): String = when {
    value >= 1_000_000_000L -> String.format(java.util.Locale.US, "%.1fB", value / 1_000_000_000.0)
    value >= 1_000_000L -> String.format(java.util.Locale.US, "%.1fM", value / 1_000_000.0)
    value >= 1_000L -> String.format(java.util.Locale.US, "%.1fK", value / 1_000.0)
    else -> value.coerceAtLeast(0L).toString()
}

@Composable
private fun PublicProfileStat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center) {
        Text(value, style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Black,
            maxLines = 1, softWrap = false)
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}

@Composable
fun PublicProfileSheet(
    targetUser: UserProfile,
    liveRooms: List<VoiceRoom> = emptyList(),
    onJoinUserRoom: (VoiceRoom) -> Unit = {},
    currentUserId: String = "",
    isFollowing: Boolean,
    followersList: List<FollowEdge> = emptyList(),
    followingList: List<FollowEdge> = emptyList(),
    giftHistory: List<GiftTransaction> = emptyList(),
    myHostedRoom: VoiceRoom?,
    onDismiss: () -> Unit,
    onToggleFollow: (currentlyFollowing: Boolean) -> Unit,
    onStartChat: () -> Unit,
    onSendGift: () -> Unit = {},
    onInviteToRoom: (VoiceRoom) -> Unit,
    onBlockUser: () -> Unit,
    onInspectUserById: ((String) -> Unit)? = null,
    onSubmitReport: (reason: String, details: String) -> Unit
) {
    val relationshipContext = LocalContext.current
    var showReport by remember { mutableStateOf(false) }
    var showProfileMenu by remember { mutableStateOf(false) }
    var selectedGiftPrice by remember { mutableStateOf<GiftCatalogItem?>(null) }
    var followSheetTab by remember { mutableStateOf<Int?>(null) }
    var showUnfollowConfirmation by remember { mutableStateOf(false) }
    var viewerFollowsTarget by remember(currentUserId, targetUser.userId) { mutableStateOf(isFollowing) }
    LaunchedEffect(isFollowing) { viewerFollowsTarget = isFollowing }
    DisposableEffect(currentUserId, targetUser.userId) {
        if (currentUserId.isBlank() || targetUser.userId.isBlank() || currentUserId == targetUser.userId) onDispose { }
        else {
            val registration = FirebaseFirestore.getInstance().collection("users").document(currentUserId)
                .collection("following").document(targetUser.userId)
                .addSnapshotListener { snapshot, error -> if (error == null) viewerFollowsTarget = snapshot?.exists() == true }
            onDispose { registration.remove() }
        }
    }
    var targetFollowsCurrent by remember(currentUserId, targetUser.userId) { mutableStateOf(false) }
    DisposableEffect(currentUserId, targetUser.userId) {
        if (currentUserId.isBlank() || targetUser.userId.isBlank() || currentUserId == targetUser.userId) {
            targetFollowsCurrent = false
            onDispose { }
        } else {
            val registration = FirebaseFirestore.getInstance()
                .collection("users").document(targetUser.userId)
                .collection("following").document(currentUserId)
                .addSnapshotListener { snapshot, _ ->
                    targetFollowsCurrent = snapshot?.exists() == true
                }
            onDispose { registration.remove() }
        }
    }
    val isFriend = viewerFollowsTarget && targetFollowsCurrent
    val followButtonLabel = when {
        isFriend -> "Friend"
        viewerFollowsTarget -> "Following"
        else -> "Follow"
    }
    val publicRelationshipTags = remember(targetUser.userId) {
        mutableStateListOf<Map<String, String>>()
    }
    var showPublicRelationship by remember(targetUser.userId) { mutableStateOf(true) }
    val isSelf = currentUserId.isNotBlank() && targetUser.userId == currentUserId
    var activeUserRoom by remember(targetUser.userId) { mutableStateOf<VoiceRoom?>(null) }
    var publicCountry by remember(targetUser.userId, targetUser.location) { mutableStateOf(targetUser.location) }
    var publicProfileTags by remember(targetUser.userId, targetUser.profileTags) {
        mutableStateOf(targetUser.profileTags.map { it.trim() }.filter { it.isNotBlank() }.distinct())
    }
    var publicCharmCoins by remember(targetUser.userId) { mutableLongStateOf(targetUser.totalGiftCoinsReceived) }
    var publicEquippedTitleIds by remember(targetUser.userId) { mutableStateOf(targetUser.equippedTitleIds) }
    DisposableEffect(targetUser.userId) {
        val registration = FirebaseFirestore.getInstance()
            .collection("users")
            .document(targetUser.userId)
            .addSnapshotListener { snapshot, error ->
                if (error == null && snapshot != null) {
                    publicProfileTags = (snapshot.get("profileTags") as? List<*>)
                        ?.filterIsInstance<String>()
                        ?.map { it.trim() }
                        ?.filter { it.isNotBlank() }
                        ?.distinct()
                        .orEmpty()
                    publicCharmCoins = snapshot.getLong("totalGiftCoinsReceived")
                        ?: snapshot.getLong("totalGiftCoins")
                        ?: publicCharmCoins
                    publicEquippedTitleIds = (snapshot.get("equippedTitleIds") as? List<*>)
                        ?.filterIsInstance<String>()
                        ?.map { it.trim() }
                        ?.filter { it.isNotBlank() }
                        ?.distinct()
                        ?: publicEquippedTitleIds
                }
            }
        onDispose { registration.remove() }
    }
    DisposableEffect(targetUser.userId, targetUser.location) {
        if (targetUser.location.isNotBlank() || targetUser.userId.isBlank()) onDispose { }
        else {
            val registration = FirebaseFirestore.getInstance().collection("users").document(targetUser.userId)
                .addSnapshotListener { snapshot, error ->
                    if (error == null) publicCountry = snapshot?.getString("location") ?: snapshot?.getString("country").orEmpty()
                }
            onDispose { registration.remove() }
        }
    }
    var ownerRoomsByOwnerId by remember(targetUser.userId) { mutableStateOf<List<VoiceRoom>>(emptyList()) }
    var ownerRoomsByHostId by remember(targetUser.userId) { mutableStateOf<List<VoiceRoom>>(emptyList()) }
    DisposableEffect(targetUser.userId) {
        val db = FirebaseFirestore.getInstance()
        val ownerRegistration = db.collection("rooms").whereEqualTo("ownerId", targetUser.userId)
            .addSnapshotListener { snapshot, error ->
                if (error == null) ownerRoomsByOwnerId = snapshot?.documents.orEmpty().mapNotNull { doc ->
                    doc.toObject(VoiceRoom::class.java)?.copy(id = doc.id)
                }
            }
        val hostRegistration = db.collection("rooms").whereEqualTo("hostId", targetUser.userId)
            .addSnapshotListener { snapshot, error ->
                if (error == null) ownerRoomsByHostId = snapshot?.documents.orEmpty().mapNotNull { doc ->
                    doc.toObject(VoiceRoom::class.java)?.copy(id = doc.id)
                }
            }
        onDispose {
            ownerRegistration.remove()
            hostRegistration.remove()
        }
    }

    LaunchedEffect(currentUserId, targetUser.userId) {
        if (currentUserId.isNotBlank() && targetUser.userId.isNotBlank() && currentUserId != targetUser.userId) {
            val db = FirebaseFirestore.getInstance()
            val visitorProfileRef = db.collection("users").document(currentUserId)
            val profileRef = db.collection("users").document(targetUser.userId)
            val visitorRef = profileRef.collection("visitors").document(currentUserId)
            visitorProfileRef.get().addOnSuccessListener { visitor ->
                val visitorName = (visitor.getString("username") ?: "VibeUser").take(60)
                val visitorAvatar = visitor.getString("avatarUrl").orEmpty().take(500)
                db.runTransaction { transaction ->
                    val existingVisit = transaction.get(visitorRef)
                    val profile = transaction.get(profileRef)
                    if (profile.exists()) {
                        transaction.set(visitorRef, mapOf(
                            "visitorId" to currentUserId,
                            "visitorName" to visitorName,
                            "visitorAvatarUrl" to visitorAvatar,
                            "visitedAt" to FieldValue.serverTimestamp()
                        ))
                        // A first-time visitor increments the unique count in the same
                        // atomic transaction. Repeat visits only refresh visitedAt.
                        if (!existingVisit.exists()) {
                            val previousCount = (profile.getLong("totalVisitors") ?: 0L).coerceAtLeast(0L)
                            transaction.update(profileRef, mapOf(
                                "totalVisitors" to previousCount + 1L,
                                "totalVisitorsUpdatedAt" to FieldValue.serverTimestamp()
                            ))
                        }
                    }
                }
            }
        }
    }

    DisposableEffect(targetUser.userId, liveRooms.map { it.id }) {
        activeUserRoom = null
        val registrations = liveRooms.filter { it.status == "LIVE" }.map { room ->
            FirebaseFirestore.getInstance()
                .collection("rooms")
                .document(room.id)
                .collection("room_sessions")
                .whereEqualTo("userId", targetUser.userId)
                .limit(1)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) return@addSnapshotListener
                    val session = snapshot?.documents?.firstOrNull()
                    val lastSeenMillis = session?.getTimestamp("lastSeenAt")?.toDate()?.time
                        ?: session?.getTimestamp("joinedAt")?.toDate()?.time
                    val isFresh = session != null && lastSeenMillis != null &&
                        System.currentTimeMillis() - lastSeenMillis <= 60_000L
                    if (isFresh) {
                        activeUserRoom = room
                    } else if (activeUserRoom?.id == room.id) {
                        activeUserRoom = null
                    }
                }
        }
        onDispose { registrations.forEach { it.remove() } }
    }

    val roomTextTransition = rememberInfiniteTransition(label = "profile_room_presence")
    val roomTextShake by roomTextTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(85), repeatMode = RepeatMode.Reverse),
        label = "profile_room_presence_shake"
    )

    var firestoreCoverBitmap by remember(targetUser.userId, targetUser.coverUrl) {
        mutableStateOf<Bitmap?>(null)
    }
    var publicGiftTransactions by remember(targetUser.userId) {
        mutableStateOf<List<GiftTransaction>>(emptyList())
    }
    var showAllPublicMoments by remember(targetUser.userId) { mutableStateOf(false) }
    var publicMoments by remember(targetUser.userId) {
        mutableStateOf<List<Map<String, Any>>>(emptyList())
    }
    val usesFirestoreCover = targetUser.coverUrl.startsWith("firestore-cover://")

    DisposableEffect(targetUser.userId, targetUser.coverUrl) {
        firestoreCoverBitmap = null
        if (usesFirestoreCover) {
            val coverRegistration = FirebaseFirestore.getInstance()
                .collection("users")
                .document(targetUser.userId)
                .collection("cover")
                .document("image")
                .addSnapshotListener { snapshot, error ->
                    if (error == null) {
                        val encoded = snapshot?.getString("data")
                        firestoreCoverBitmap = try {
                            encoded?.let { value ->
                                val bytes = android.util.Base64.decode(value, android.util.Base64.DEFAULT)
                                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                            }
                        } catch (_: Exception) {
                            null
                        }
                    }
                }
            onDispose { coverRegistration.remove() }
        } else {
            onDispose { }
        }
    }

    DisposableEffect(targetUser.userId) {
        val giftRegistration = FirebaseFirestore.getInstance()
            .collection("public_gift_wall")
            .whereEqualTo("recipientId", targetUser.userId)
            .addSnapshotListener { snapshot, error ->
                if (error == null) {
                    publicGiftTransactions = snapshot?.documents.orEmpty().mapNotNull { doc ->
                        // Require both the current projection version and an explicitly approved gift ID.
                        // This prevents older/retired gift records from appearing even if they carry wallVersion 2.
                        if (doc.getLong("wallVersion") != 2L) return@mapNotNull null
                        val recipient = doc.getString("recipientId").orEmpty()
                        val giftId = doc.getString("giftId").orEmpty()
                        if (giftId !in setOf(
                                "gift_sunset_love",
                                "gift_royal_vows",
                                "gift_sunlit_dream",
                                "gift_prism_muse",
                                "gift_royal_garden"
                            )
                        ) return@mapNotNull null
                        val giftName = doc.getString("giftName").orEmpty()
                        if (recipient.isBlank() || giftId.isBlank() || giftName.isBlank()) {
                            null
                        } else {
                            GiftTransaction(
                                id = doc.id,
                                senderId = doc.getString("senderId").orEmpty(),
                                recipientId = recipient,
                                giftId = giftId,
                                giftName = giftName,
                                coinCost = doc.getLong("coinCost") ?: 0L,
                                quantity = doc.getLong("quantity") ?: 1L,
                                createdAt = doc.getTimestamp("createdAt")
                            )
                        }
                    }.sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
            }
        onDispose { giftRegistration.remove() }
    }

    // Public profile sheet must load the target user's Moments too; the full ProfileScreen
    // is only used for the signed-in user's own tab.
    DisposableEffect(targetUser.userId) {
        val momentsRegistration = FirebaseFirestore.getInstance()
            .collection("users")
            .document(targetUser.userId)
            .collection("moments")
            .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error == null) {
                    publicMoments = snapshot?.documents.orEmpty()
                        .filter { doc ->
                            doc.getString("mediaType") == "image" &&
                                doc.getString("contentType") == "image/jpeg" &&
                                !doc.getString("photoBase64").isNullOrBlank()
                        }
                        .map { doc -> doc.data.orEmpty() + mapOf("id" to doc.id) }
                } else {
                    android.util.Log.w("VibePlayProfile", "Unable to load public profile Moments", error)
                }
            }
        onDispose { momentsRegistration.remove() }
    }

    DisposableEffect(currentUserId, targetUser.userId) {
        publicRelationshipTags.clear()
        if (targetUser.userId.isBlank()) {
            onDispose { }
        } else {
            // Public profile sheets must query the target user's public relationship
            // projection. The authenticated /v1/bff-space endpoint is scoped to the
            // signed-in account, so adding ?userId= here cannot load another user's tags.
            val relationshipDb = FirebaseFirestore.getInstance()
            var familiarityByPair = emptyMap<String, Long>()
            val registrations = mutableListOf<com.google.firebase.firestore.ListenerRegistration>()
            val familiarityRegistration = relationshipDb.collection("relationship_pairs")
                .whereArrayContains("userIds", targetUser.userId)
                .addSnapshotListener { snapshot, error ->
                    if (error == null) {
                        familiarityByPair = snapshot?.documents.orEmpty().associate { doc ->
                            doc.id to (doc.getLong("familiarityPoints") ?: 0L).coerceAtLeast(0L)
                        }
                        val updated = publicRelationshipTags.map { tag ->
                            val pairId = tag["pairId"].orEmpty()
                            tag.toMutableMap().apply {
                                this["familiarityPoints"] = (familiarityByPair[pairId]
                                    ?: tag["familiarityPoints"]?.toLongOrNull() ?: 0L).toString()
                            }
                        }
                        publicRelationshipTags.clear()
                        publicRelationshipTags.addAll(updated)
                    }
                }
            registrations.add(familiarityRegistration)
            val tagsRegistration = relationshipDb.collection("relationship_public_tags")
                .whereArrayContains("userIds", targetUser.userId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        android.util.Log.w("YunaProfile", "Unable to load public relationship tags", error)
                        return@addSnapshotListener
                    }
                    val activeDocs = snapshot?.documents.orEmpty().filter { doc ->
                        val ids = (doc.get("userIds") as? List<*>)?.filterIsInstance<String>().orEmpty()
                        val status = doc.getString("status")?.uppercase()
                        targetUser.userId in ids && ids.size == 2 &&
                            (status == null || status in setOf("ACTIVE", "ACCEPTED")) &&
                            doc.getString("tagType")?.uppercase() in setOf("COUPLE", "BRO", "BESTIE", "CONFIDANT")
                    }
                    if (activeDocs.isEmpty()) {
                        publicRelationshipTags.clear()
                    } else {
                        val loaded = java.util.concurrent.ConcurrentHashMap<String, Map<String, String>>()
                        val remaining = java.util.concurrent.atomic.AtomicInteger(activeDocs.size)
                        activeDocs.forEach { doc ->
                            val ids = (doc.get("userIds") as? List<*>)?.filterIsInstance<String>().orEmpty()
                            val partnerId = ids.firstOrNull { it != targetUser.userId }
                            if (partnerId.isNullOrBlank()) {
                                if (remaining.decrementAndGet() == 0) {
                                    val ordered = loaded.values.sortedWith(
                                        compareBy<Map<String, String>> { if (it["tagType"] == "COUPLE") 0 else 1 }
                                            .thenByDescending { it["familiarityPoints"]?.toLongOrNull() ?: 0L }
                                    )
                                    publicRelationshipTags.clear()
                                    publicRelationshipTags.addAll(ordered)
                                }
                                return@forEach
                            }
                            relationshipDb.collection("users").document(partnerId).get()
                                .addOnSuccessListener { partner ->
                                    if (partner.exists()) {
                                        val pairId = doc.getString("pairId").orEmpty()
                                        loaded[doc.id] = mapOf(
                                            "partnerId" to partnerId,
                                            "partnerName" to (partner.getString("username")
                                                ?: partner.getString("displayName").orEmpty()),
                                            "partnerAvatarUrl" to partner.getString("avatarUrl").orEmpty(),
                                            "tagType" to doc.getString("tagType").orEmpty().uppercase(),
                                            "pairId" to pairId,
                                            "tagPairId" to doc.id,
                                            "familiarityPoints" to (familiarityByPair[pairId] ?: 0L).toString()
                                        )
                                    }
                                    if (remaining.decrementAndGet() == 0) {
                                        val ordered = loaded.values.sortedWith(
                                            compareBy<Map<String, String>> { if (it["tagType"] == "COUPLE") 0 else 1 }
                                                .thenByDescending { it["familiarityPoints"]?.toLongOrNull() ?: 0L }
                                        )
                                        publicRelationshipTags.clear()
                                        publicRelationshipTags.addAll(ordered)
                                    }
                                }
                                .addOnFailureListener { failure ->
                                    android.util.Log.w("YunaProfile", "Unable to load relationship partner profile", failure)
                                    if (remaining.decrementAndGet() == 0) {
                                        val ordered = loaded.values.sortedWith(
                                            compareBy<Map<String, String>> { if (it["tagType"] == "COUPLE") 0 else 1 }
                                                .thenByDescending { it["familiarityPoints"]?.toLongOrNull() ?: 0L }
                                        )
                                        publicRelationshipTags.clear()
                                        publicRelationshipTags.addAll(ordered)
                                    }
                                }
                        }
                    }
                }
            registrations.add(tagsRegistration)
            onDispose { registrations.forEach { it.remove() } }
        }
    }

    Box(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize(),
            shape = RoundedCornerShape(0.dp),
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(
                1.5.dp,
                Brush.linearGradient(
                    listOf(
                        VibeCyan.copy(alpha = 0.95f),
                        VibeViolet.copy(alpha = 0.9f),
                        VibeGold.copy(alpha = 0.9f),
                        VibePink.copy(alpha = 0.9f),
                        VibeCyan.copy(alpha = 0.95f)
                    )
                )
            ),
            shadowElevation = 14.dp
        ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 2.dp)
                .padding(bottom = if (!isSelf) 82.dp else 2.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(36.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                }
                Spacer(Modifier.weight(1f))
                Box {
                    IconButton(onClick = { showProfileMenu = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "Profile options", tint = MaterialTheme.colorScheme.onSurface)
                    }
                    DropdownMenu(expanded = showProfileMenu, onDismissRequest = { showProfileMenu = false }) {
                        DropdownMenuItem(text = { Text("Report") }, leadingIcon = { Icon(Icons.Filled.Flag, null) }, onClick = { showProfileMenu = false; showReport = true })
                        DropdownMenuItem(text = { Text("Block", color = VibeCoral) }, leadingIcon = { Icon(Icons.Filled.Block, null, tint = VibeCoral) }, onClick = { showProfileMenu = false; onBlockUser(); onDismiss() })
                    }
                }
            }
            // Public profile header mirrors the signed-in ProfileScreen geometry:
            // cover, overlapping avatar, country, identity and current progression row.
            val publicTitleArtworks = mapOf(
                "boss" to (R.drawable.boss to "Boss"),
                "diamond_duchess" to (R.drawable.diamond_duchess to "Diamond Duchess"),
                "elite_ruler" to (R.drawable.elite_ruler to "Elite Ruler"),
                "pk_king" to (R.drawable.pk_king to "PK King"),
                "pk_queen" to (R.drawable.pk_queen to "PK Queen"),
                "pure_love" to (R.drawable.pure_love to "Pure Love"),
                "royal_phantom" to (R.drawable.royal_phantom to "Royal Phantom"),
                "singer" to (R.drawable.singer to "Singer"),
                "super_rich" to (R.drawable.super_rich to "Super Rich"),
                "vibe_master" to (R.drawable.vibe_master to "Vibe Master"),
                "vip_member" to (R.drawable.vip_member to "VIP Member")
            )
            val publicEquippedTitles = publicEquippedTitleIds
                .map { it.trim().lowercase() }
                .distinct()
                .mapNotNull { publicTitleArtworks[it] }
                .take(6)
            val publicTitleRows = (publicEquippedTitles.size + 2) / 3
            val publicProfileHeaderHeight = 270.dp + (publicTitleRows * 46).dp + if (publicTitleRows == 0) 2.dp else 0.dp
            Box(modifier = Modifier.fillMaxWidth().height(publicProfileHeaderHeight)) {
                Box(Modifier.fillMaxWidth().height(142.dp)) {
                    when {
                        usesFirestoreCover && firestoreCoverBitmap != null -> AsyncImage(
                            model = firestoreCoverBitmap, contentDescription = "Profile cover",
                            modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop
                        )
                        !usesFirestoreCover && targetUser.coverUrl.isNotBlank() -> AsyncImage(
                            model = targetUser.coverUrl, contentDescription = "Profile cover",
                            modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop
                        )
                        else -> Image(
                            painter = painterResource(id = R.drawable.img_hero_party_stage),
                            contentDescription = "Default profile cover",
                            modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop
                        )
                    }
                }
                val countryName = publicCountry.trim()
                val countryFlag = countryOptionForName(countryName)?.flag ?: countryFlagEmoji(countryName)
                if (countryName.isNotBlank()) {
                    Row(
                        modifier = Modifier.align(Alignment.TopEnd).padding(top = 145.dp, end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(countryFlag, fontSize = 20.sp)
                        Text(countryOptionForName(countryName)?.name ?: countryName,
                            color = Color(0xFF9296A8), style = MaterialTheme.typography.bodyMedium)
                    }
                }
                VibeAvatar(
                    avatarUrl = targetUser.avatarUrl, username = targetUser.username,
                    size = 82.dp, vipLevel = 0L,
                    online = targetUser.online && targetUser.showOnlineStatus,
                    frameColorArgb = null,
                    newcomerFrame = targetUser.activeFrameId == "newcomer_frame" && targetUser.isFrameActive("newcomer_frame"),
                    frameArtworkId = targetUser.activeFrameId.takeIf {
                        it.matches(Regex("uploaded_frame_[0-9]{2}")) && targetUser.isFrameActive(it)
                    },
                    userId = targetUser.userId,
                    modifier = Modifier.align(Alignment.TopStart).padding(start = 15.dp, top = 96.dp)
                )
                Column(
                    modifier = Modifier.align(Alignment.TopStart).fillMaxWidth()
                        .padding(start = 8.dp, end = 8.dp, top = 204.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        VipShiningNameText(
                            text = targetUser.username,
                            vipLevel = if (targetUser.isVipActive) targetUser.vipLevel else 0L,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                        if (targetUser.isVipActive) VipMiniBadge(targetUser.vipLevel)
                    }
                    Text(
                        "ID: ${targetUser.vibeId.removePrefix("VP-")}",
                        Modifier.testTag("public_profile_id"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BiologicalGenderBadge(gender = targetUser.gender, showGender = targetUser.showGender, compact = true)
                        LevelBadge(level = LevelProgression.levelForXp(targetUser.xp))
                        val publicCharms = com.example.data.model.CharmProgression.fromReceivedGiftCoins(publicCharmCoins)
                        val publicCharmLevel = com.example.data.model.CharmProgression.levelFor(publicCharms)
                        if (publicCharmLevel > 0) {
                            CharmProfileBanner(level = publicCharmLevel.toInt(), totalCharms = publicCharms)
                        }
                    }
                    if (publicEquippedTitles.isNotEmpty()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(top = 2.dp, start = 0.dp, end = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            publicEquippedTitles.chunked(3).forEach { titleRow ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    titleRow.forEach { (artwork, titleName) ->
                                        Box(
                                            modifier = Modifier.weight(1f).height(38.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Image(
                                                painter = painterResource(artwork),
                                                contentDescription = titleName,
                                                modifier = Modifier.fillMaxWidth().height(38.dp),
                                                contentScale = ContentScale.FillBounds
                                            )
                                        }
                                    }
                                    repeat(3 - titleRow.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        }
                    }
                    if (publicProfileTags.isNotEmpty()) {
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            publicProfileTags.take(5).forEach { tag ->
                                val titleStyle = when (tag.trim().lowercase()) {
                                    "vip member" -> Triple("♛", Color(0xFFE8E2D6), Color(0xFF66563B))
                                    "top gifters", "top gifter" -> Triple("✧", Color(0xFFE9E5F1), Color(0xFF55496D))
                                    "voice king" -> Triple("◖", Color(0xFFDDEAF0), Color(0xFF35586B))
                                    "explorer" -> Triple("✦", Color(0xFFE5EAF2), Color(0xFF465A78))
                                    "meowians" -> Triple("⌁", Color(0xFFEAE5F1), Color(0xFF5B4D73))
                                    else -> Triple("✧", Color(0xFFE7EAF0), Color(0xFF465366))
                                }
                                val darkTheme = MaterialTheme.colorScheme.background == Color(0xFF080F25)
                                Surface(shape = RoundedCornerShape(13.dp),
                                    color = if (darkTheme) Color(0xFF1B2948) else titleStyle.second,
                                    border = BorderStroke(1.dp, if (darkTheme) Color(0xFF34496F) else Color.White.copy(alpha = 0.96f)),
                                    shadowElevation = 1.dp) {
                                    Row(Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Box(Modifier.size(20.dp).clip(CircleShape)
                                            .background(if (darkTheme) Color(0xFF293B60) else Color.White.copy(alpha = 0.82f)),
                                            contentAlignment = Alignment.Center) {
                                            Text(titleStyle.first, fontSize = 12.sp, color = titleStyle.third, fontWeight = FontWeight.Bold)
                                        }
                                        Text(tag, style = MaterialTheme.typography.labelSmall,
                                            color = if (darkTheme) Color(0xFFE6EEFF) else titleStyle.third,
                                            fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                    if (targetUser.userId == "1fLIHgOyAJV6LNbHBXNeVg9JR6v1" ||
                        targetUser.vibeId.trim().uppercase().removePrefix("VP-") == "102033") {
                        VerifiedSingerTag()
                    }
                }
            }

            if (activeUserRoom != null && !isSelf) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { translationX = roomTextShake * 2.2f }
                        .clickable {
                            activeUserRoom?.let(onJoinUserRoom)
                        }
                        .testTag("public_profile_in_chat_room"),
                    shape = RoundedCornerShape(14.dp),
                    color = VibeEmerald.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, VibeEmerald.copy(alpha = 0.75f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            "●  IN CHAT ROOM · TAP TO JOIN",
                            color = VibeEmerald,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = if (MaterialTheme.colorScheme.background == Color(0xFF080F25)) Color(0xFF21152F) else Color(0xFFFFFCF7),
                border = BorderStroke(1.5.dp, Brush.linearGradient(
                    listOf(Color(0xFF35DCD2), Color(0xFF9B82E8), Color(0xFFEF91C4))
                ))
            ) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    PublicProfileStat(value = publicProfileCount(targetUser.totalGiftCoinsReceived), label = "Total Gifts", modifier = Modifier.weight(1f))
                    Box(Modifier.width(1.dp).height(38.dp).background(Color(0xFFB45CFF)))
                    PublicProfileStat(value = publicProfileCount(targetUser.followersCount), label = "Followers", modifier = Modifier.weight(1f))
                    Box(Modifier.width(1.dp).height(38.dp).background(Color(0xFFB45CFF)))
                    PublicProfileStat(value = publicProfileCount(targetUser.followingCount), label = "Following", modifier = Modifier.weight(1f))
                }
            }
            if (targetUser.bio.isNotBlank()) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 2.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("❝", color = Color(0xFFEA4B9A), fontSize = 27.sp, fontWeight = FontWeight.Black)
                        Spacer(Modifier.width(7.dp))
                        Text("Signature", color = MaterialTheme.colorScheme.onSurface, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Text(targetUser.bio, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp, modifier = Modifier.padding(start = 12.dp))
                }
            }




            val publicGiftWall = remember(giftHistory, publicGiftTransactions, targetUser.userId) {
                publicGiftTransactions
                    .distinctBy { it.id }
                    .filter { transaction ->
                        transaction.recipientId == targetUser.userId &&
                            transaction.giftName.isNotBlank()
                    }.groupBy { it.giftId.ifBlank { it.giftName.trim().lowercase() } }
                    .map { (_, transactions) ->
                        val first = transactions.first()
                        GiftCatalogItem(id = first.giftId, name = first.giftName, coinCost = first.coinCost) to
                            transactions.sumOf { it.quantity.coerceAtLeast(1L) }
                    }.sortedByDescending { it.second }
            }
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Gift Wall", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text("${publicGiftWall.size} gifts", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (publicGiftWall.isEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    ) {
                        Text("Gifts received will appear here", modifier = Modifier.padding(14.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                } else {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        publicGiftWall.forEach { (gift, quantity) ->
                            Surface(
                                modifier = Modifier.width(104.dp).clickable {
                                    selectedGiftPrice = gift
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.58f),
                                border = BorderStroke(1.dp, VibeCyan.copy(alpha = 0.20f))
                            ) {
                                Column(Modifier.padding(horizontal = 8.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Box(Modifier.size(38.dp), contentAlignment = Alignment.Center) {
                                        GiftCatalogArtwork(gift = gift, modifier = Modifier.size(36.dp))
                                    }
                                    Text(gift.name, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("×$quantity", style = MaterialTheme.typography.labelSmall, color = VibeCyan, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                }
            }

            val publicBffTags = remember(publicRelationshipTags) {
                publicRelationshipTags.mapNotNull { tag ->
                    val type = when (tag["tagType"]?.uppercase()) {
                        "COUPLE" -> BondType.CP
                        "BRO" -> BondType.BRO
                        "BESTIE" -> BondType.BESTIE
                        "CONFIDANT" -> BondType.CONFIDENT
                        else -> null
                    } ?: return@mapNotNull null
                    BondTag(
                        id = "${targetUser.userId}_${tag["partnerId"].orEmpty()}",
                        userId = tag["partnerId"].orEmpty(),
                        name = tag["partnerName"].orEmpty(),
                        avatarUrl = tag["partnerAvatarUrl"].orEmpty(),
                        bondType = type,
                        level = 1,
                        intimacyPoints = 0L,
                        nextLevelPoints = 0L,
                        startedAt = "Recently",
                        daysTogether = 0
                    )
                }
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 1.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("BFF Space", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    Text("View all", color = Color(0xFF8170B9), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                if (publicBffTags.isNotEmpty()) {
                    TagsGrid(tags = publicBffTags, onTagClick = { })
                } else {
                    Text(
                        "No active tags yet. Open BFF Space to create a bond.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(vertical = 10.dp)
                    )
                }
            }
            val ownedRooms = (ownerRoomsByOwnerId + ownerRoomsByHostId + liveRooms.filter {
                it.effectiveOwnerId == targetUser.userId || it.hostId == targetUser.userId
            }).distinctBy { it.id }
            if (ownedRooms.isNotEmpty()) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Rooms", color = MaterialTheme.colorScheme.onSurface, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                        Text("${ownedRooms.size} rooms", color = Color(0xFF85808A), fontSize = 12.sp)
                    }
                    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(ownedRooms, key = { it.id }) { ownedRoom ->
                            Surface(
                                modifier = Modifier.width(190.dp).clickable { onJoinUserRoom(ownedRoom) },
                                shape = RoundedCornerShape(16.dp),
                                color = Color(0xFF1B2948),
                                border = BorderStroke(1.dp, Color(0xFFE8C7DE))
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (ownedRoom.coverUrl.isNotBlank()) {
                                        AsyncImage(model = ownedRoom.coverUrl, contentDescription = ownedRoom.title, modifier = Modifier.fillMaxWidth().height(82.dp), contentScale = ContentScale.Crop)
                                    } else {
                                        Box(Modifier.fillMaxWidth().height(82.dp).background(Brush.horizontalGradient(listOf(Color(0xFFE5DDF5), Color(0xFFF6DCE8)))), contentAlignment = Alignment.Center) {
                                            val roomAvatar = ownedRoom.hostAvatarUrl.ifBlank { targetUser.avatarUrl }
                                            if (roomAvatar.isNotBlank()) AsyncImage(model = roomAvatar, contentDescription = "${ownedRoom.title} room avatar", modifier = Modifier.size(54.dp).clip(CircleShape), contentScale = ContentScale.Crop)
                                            else Text("🎙️", fontSize = 30.sp)
                                        }
                                    }
                                    Column(Modifier.padding(horizontal = 10.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            val roomDp = ownedRoom.roomAvatarUrl.ifBlank { ownedRoom.hostAvatarUrl.ifBlank { targetUser.avatarUrl } }
                                            if (roomDp.isNotBlank()) {
                                                RoomAvatarImage(roomId = ownedRoom.id, avatarUrl = roomDp, modifier = Modifier.size(42.dp).clip(CircleShape), contentScale = ContentScale.Crop)
                                            } else {
                                                Box(Modifier.size(42.dp).clip(CircleShape).background(Brush.horizontalGradient(listOf(Color(0xFFE5DDF5), Color(0xFFF6DCE8)))), contentAlignment = Alignment.Center) {
                                                    Text("🎙️", fontSize = 22.sp)
                                                }
                                            }
                                            Text(ownedRoom.title.ifBlank { "Voice Room" }, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                        }
                                        Text("${ownedRoom.category} · ${ownedRoom.listenerCount} listening", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, maxLines = 1)
                                        Text(if (ownedRoom.status == "LIVE") "● LIVE · Tap to join" else "Room", color = if (ownedRoom.status == "LIVE") Color(0xFF10A875) else Color(0xFF6E657A), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isSelf) {
                Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFFEAF9F8), modifier = Modifier.fillMaxWidth()) {
                    Text("This is your public profile card.", style = MaterialTheme.typography.bodySmall, color = Color(0xFF238F88), modifier = Modifier.padding(12.dp))
                }
            }
        }

    }
        if (!isSelf) {
            Row(
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .navigationBarsPadding().background(if (MaterialTheme.colorScheme.background == Color(0xFF080F25)) Color(0xFF101B35) else MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Button(
                    onClick = { if (viewerFollowsTarget) showUnfollowConfirmation = true else onToggleFollow(false) },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("public_profile_follow_button"),
                    shape = RoundedCornerShape(25.dp),
                    contentPadding = PaddingValues(horizontal = 5.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isFriend) Color(0xFF27B98A) else if (viewerFollowsTarget) Color(0xFFEEE5F8) else Color(0xFF793BE8),
                        contentColor = if (viewerFollowsTarget && !isFriend) Color(0xFF6D36C8) else Color.White
                    )
                ) {
                    Icon(if (isFriend) Icons.Filled.People else if (viewerFollowsTarget) Icons.Filled.PersonRemove else Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(followButtonLabel, fontWeight = FontWeight.SemiBold, maxLines = 1, fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = onStartChat,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("public_profile_message_button"),
                    shape = RoundedCornerShape(25.dp),
                    contentPadding = PaddingValues(horizontal = 5.dp),
                    border = BorderStroke(1.dp, Color(0xFFE5DDEB)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF793BE8))
                ) {
                    Icon(Icons.Filled.ChatBubble, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("Chat", fontWeight = FontWeight.SemiBold, maxLines = 1, fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = onSendGift,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("public_profile_send_gifts_button"),
                    shape = RoundedCornerShape(25.dp),
                    contentPadding = PaddingValues(horizontal = 5.dp),
                    border = BorderStroke(1.dp, Color(0xFFF1C6D9)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFE84C91))
                ) {
                    Icon(Icons.Filled.CardGiftcard, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("Send Gifts", fontWeight = FontWeight.SemiBold, maxLines = 1, fontSize = 12.sp)
                }
            }
        }

    }

    if (showUnfollowConfirmation) {
        AlertDialog(onDismissRequest = { showUnfollowConfirmation = false },
            title = { Text("Unfollow ${targetUser.username}?") },
            text = { Text("Are you sure you want to unfollow this user?") },
            confirmButton = { TextButton(onClick = { showUnfollowConfirmation = false; onToggleFollow(true) }) { Text("Okay") } },
            dismissButton = { TextButton(onClick = { showUnfollowConfirmation = false }) { Text("Cancel") } })
    }
    followSheetTab?.let { tab ->
        SocialGraphSheet(
            title = "${targetUser.username}'s Network",
            initialTab = tab,
            following = followingList,
            followers = followersList,
            showBlockedTab = false,
            onInspectUserById = { peerId ->
                followSheetTab = null
                onDismiss()
                onInspectUserById?.invoke(peerId)
            },
            onDismiss = { followSheetTab = null }
        )
    }

    if (showAllPublicMoments) {
        AlertDialog(
            onDismissRequest = { showAllPublicMoments = false },
            title = { Text("${targetUser.username}'s Moments") },
            text = {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(420.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(publicMoments, key = { it["id"] as? String ?: it.hashCode().toString() }) { moment ->
                        val encoded = moment["photoBase64"] as? String
                        val bitmap = remember(encoded) {
                            encoded?.let {
                                runCatching {
                                    val bytes = android.util.Base64.decode(it, android.util.Base64.DEFAULT)
                                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                }.getOrNull()
                            }
                        }
                        if (bitmap != null) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = "Moment by ${targetUser.username}",
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)),
                                    contentScale = ContentScale.FillWidth
                                )
                                val quote = moment["quote"] as? String ?: ""
                                if (quote.isNotBlank()) Text(quote, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAllPublicMoments = false }) { Text("Close") }
            }
        )
    }

    if (showReport) {
        ReportUserOrRoomDialog(
            targetName = targetUser.username,
            onDismiss = { showReport = false },
            onSubmit = { reason, details ->
                onSubmitReport(reason, details)
                showReport = false
            }
        )
    }

    selectedGiftPrice?.let { gift ->
        AlertDialog(
            onDismissRequest = { selectedGiftPrice = null },
            title = { Text(gift.name) },
            text = { Text("${gift.coinCost} coins") },
            confirmButton = {
                TextButton(onClick = { selectedGiftPrice = null }) { Text("OK") }
            }
        )
    }
}


@Composable
fun ProfileBadgeStrip(badgeIds: List<String>, modifier: Modifier = Modifier) {
    val badges = com.example.data.model.VibeShopCatalog.badges.filter { it.id in badgeIds }.take(5)
    if (badges.isNotEmpty()) {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "Badges",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onSurface
            )
            androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
                // Four complete badges fit on the profile at rest; extra badges remain swipeable.
                val itemSize = ((maxWidth - 28.dp) / 4).coerceIn(72.dp, 88.dp)
                val badgeRowState = androidx.compose.foundation.lazy.rememberLazyListState()
                androidx.compose.foundation.lazy.LazyRow(
                    state = badgeRowState,
                    flingBehavior = androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior(lazyListState = badgeRowState),
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(badges, key = { it.id }) { badge ->
                        Box(
                            modifier = Modifier.size(itemSize),
                            contentAlignment = Alignment.Center
                        ) {
                            BadgeArtwork(
                                badgeId = badge.id,
                                badgeSize = itemSize - 2.dp,
                                animated = false
                            )
                        }
                    }
                }
            }
        }
    }
}
