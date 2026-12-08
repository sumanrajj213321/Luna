package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.music.MusicLibraryClient
import kotlinx.coroutines.launch

@Composable
internal fun ContributeSongSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val client = remember { MusicLibraryClient() }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var title by remember { mutableStateOf("") }
    var artist by remember { mutableStateOf("") }
    var rightsConfirmed by remember { mutableStateOf(false) }
    var uploading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        selectedUri = uri
        if (uri != null && title.isBlank()) {
            title = uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.')?.take(120).orEmpty()
        }
    }

    AlertDialog(
        onDismissRequest = { if (!uploading) onDismiss() },
        shape = RoundedCornerShape(24.dp),
        title = { Text("Contribute a Song") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Add a track to the public Music Library. Other signed-in users can search for it and add it to a room queue.")
                Button(onClick = { picker.launch(arrayOf("audio/*")) }, enabled = !uploading, modifier = Modifier.fillMaxWidth()) {
                    Text(if (selectedUri == null) "Choose audio file" else "Choose another audio file")
                }
                selectedUri?.let { Text(it.lastPathSegment?.substringAfterLast('/') ?: "Audio selected", style = MaterialTheme.typography.bodySmall) }
                OutlinedTextField(value = title, onValueChange = { title = it.take(120) }, label = { Text("Song title") }, singleLine = true)
                OutlinedTextField(value = artist, onValueChange = { artist = it.take(80) }, label = { Text("Artist") }, singleLine = true)
                Text("Only upload music you created or have permission to share publicly.", style = MaterialTheme.typography.bodySmall)
                Row {
                    androidx.compose.material3.Checkbox(checked = rightsConfirmed, onCheckedChange = { rightsConfirmed = it }, enabled = !uploading)
                    Text("I have the rights or permission to share this song.", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 12.dp))
                }
                message?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                if (uploading) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator()
                    Text("Uploading song…")
                }
            }
        },
        confirmButton = {
            Button(
                enabled = selectedUri != null && title.isNotBlank() && artist.isNotBlank() && rightsConfirmed && !uploading && client.isConfigured,
                onClick = {
                    val uri = selectedUri ?: return@Button
                    uploading = true
                    message = null
                    scope.launch {
                        try {
                            client.contributeSong(context.contentResolver, uri, title, artist)
                            message = "Song published to the public Music Library."
                            uploading = false
                            onDismiss()
                        } catch (failure: Exception) {
                            message = failure.localizedMessage ?: "Upload failed. Please try again."
                            uploading = false
                        }
                    }
                }
            ) { Text("Publish song") }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !uploading) { Text("Cancel") } }
    )
}
