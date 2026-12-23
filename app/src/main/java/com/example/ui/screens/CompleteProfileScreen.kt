package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.util.countryOptions
import com.example.util.countryOptionForName
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompleteProfileScreen(
    initialName: String,
    initialAvatar: String,
    onSubmit: (String, String, String, String, String, (Result<Unit>) -> Unit) -> Unit
) {
    var name by remember { mutableStateOf(initialName.take(30)) }
    var gender by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("India") }
    var locationMenuExpanded by remember { mutableStateOf(false) }
    val selectedCountry = countryOptionForName(location)
    var dob by remember { mutableStateOf("") }
    var avatarUri by remember { mutableStateOf(initialAvatar) }
    var showDatePicker by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var dateConfirmed by remember { mutableStateOf(false) }
    var pendingAvatarUri by remember { mutableStateOf<android.net.Uri?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) pendingAvatarUri = uri
    }
    pendingAvatarUri?.let { selectedUri ->
        ImageCropDialog(
            imageUri = selectedUri,
            title = "Adjust Profile Photo",
            aspectRatio = 1f,
            onCancel = { pendingAvatarUri = null },
            onApply = { croppedUri ->
                avatarUri = croppedUri.toString()
                pendingAvatarUri = null
            }
        )
    }
    val dateState = rememberDatePickerState()
    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).apply { timeZone = TimeZone.getTimeZone("UTC") } }

    Column(
        Modifier.fillMaxSize().background(Color.White).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        Text("Complete your profile", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Color(0xFF17251F))
        Box(Modifier.size(128.dp), contentAlignment = Alignment.Center) {
            Surface(Modifier.fillMaxSize(), shape = CircleShape, color = Color(0xFFE8EEF2)) {
                Box(contentAlignment = Alignment.Center) {
                    if (avatarUri.isNotBlank()) {
                        AsyncImage(
                            model = avatarUri,
                            contentDescription = "Selected profile photo",
                            modifier = Modifier.fillMaxSize().clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Icon(
                            Icons.Filled.Person,
                            contentDescription = "Add profile photo",
                            tint = Color(0xFF9FB4C2),
                            modifier = Modifier.size(76.dp)
                        )
                    }
                }
            }
            Surface(Modifier.align(Alignment.BottomEnd).size(42.dp).clickable { picker.launch("image/*") }, shape = CircleShape, color = Color.White, shadowElevation = 4.dp) {
                Box(contentAlignment = Alignment.Center) { Icon(Icons.Filled.Edit, "Choose profile photo", tint = Color(0xFF00BCD4)) }
            }
        }
        Text(if (avatarUri.isNotBlank()) "Photo selected" else "Add your profile photo", color = Color.Gray)
        Spacer(Modifier.height(8.dp))
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Your name", fontWeight = FontWeight.SemiBold, color = Color(0xFF333333))
            OutlinedTextField(name, { name = it.take(30) }, Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text("Enter your name") }, shape = RoundedCornerShape(28.dp))
        }
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Please choose your gender", fontWeight = FontWeight.SemiBold, color = Color(0xFF333333))
            Text("You can’t change this after selecting.", color = Color.Gray, style = MaterialTheme.typography.bodyMedium)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf("MALE" to "Male", "FEMALE" to "Female", "NON_BINARY" to "Prefer not to say").forEach { (value, label) ->
                    FilterChip(selected = gender == value, onClick = { gender = value }, label = { Text(label) }, modifier = Modifier.weight(1f))
                }
            }
        }
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Location", fontWeight = FontWeight.SemiBold, color = Color(0xFF333333))
            ExposedDropdownMenuBox(
                expanded = locationMenuExpanded,
                onExpandedChange = { locationMenuExpanded = it },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = location,
                    onValueChange = {},
                    readOnly = true,
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    singleLine = true,
                    shape = RoundedCornerShape(28.dp),
                    leadingIcon = {
                        Text(selectedCountry?.flag ?: "🌐", style = MaterialTheme.typography.titleLarge)
                    },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = locationMenuExpanded) },
                    placeholder = { Text("Select country") }
                )
                ExposedDropdownMenu(
                    expanded = locationMenuExpanded,
                    onDismissRequest = { locationMenuExpanded = false },
                    modifier = Modifier.heightIn(max = 320.dp)
                ) {
                    countryOptions.forEach { country ->
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(country.flag, style = MaterialTheme.typography.titleLarge)
                                    Text(country.name)
                                }
                            },
                            onClick = {
                                location = country.name
                                locationMenuExpanded = false
                            }
                        )
                    }
                }
            }
        }
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Date of birth", fontWeight = FontWeight.SemiBold, color = Color(0xFF333333))
            OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(28.dp)) {
                Text(if (dob.isBlank()) "Select date of birth" else dob)
            }
            Text("Please check carefully. Your date of birth cannot be changed after saving.", color = Color(0xFF777777), style = MaterialTheme.typography.bodySmall)
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center) }
        Button(
            onClick = {
                error = null
                loading = true
                onSubmit(name, gender, location, dob, avatarUri) { result ->
                    loading = false
                    result.exceptionOrNull()?.let { error = it.localizedMessage ?: "Could not save profile." }
                }
            },
            enabled = !loading && name.trim().length >= 2 && gender.isNotBlank() && location.isNotBlank() && dob.isNotBlank(),
            modifier = Modifier.fillMaxWidth().height(58.dp),
            shape = RoundedCornerShape(32.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD91A), contentColor = Color(0xFF242424))
        ) {
            if (loading) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
            else Text("Next", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
        }
        Spacer(Modifier.height(12.dp))
    }

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val millis = dateState.selectedDateMillis
                    if (millis != null) {
                        dob = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date(millis))
                        dateConfirmed = true
                    }
                    showDatePicker = false
                }) { Text("Confirm") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }
        ) { DatePicker(state = dateState, showModeToggle = false) }
    }
}
