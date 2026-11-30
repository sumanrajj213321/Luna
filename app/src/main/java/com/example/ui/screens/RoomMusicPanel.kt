package com.example.ui.screens

import android.provider.OpenableColumns
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.VolumeDown
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.core.content.ContextCompat
import com.example.service.RoomMusicPlaybackService
import com.example.data.model.RoomMusicState
import com.example.data.music.MusicLibraryClient
import com.example.data.music.MusicTrack
import com.google.firebase.auth.FirebaseAuth
import kotlin.math.abs
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private fun roomMusicFailureMessage(failure: Throwable): String {
    val causes = generateSequence(failure) { it.cause }.toList()
    val firestore = causes.filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>().firstOrNull()
    if (firestore != null) {
        return when (firestore.code) {
            com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "Firestore denied the room queue update (PERMISSION_DENIED). Verify this account is the room host/admin or currently occupies a speaker/partner seat."
            com.google.firebase.firestore.FirebaseFirestoreException.Code.UNAUTHENTICATED ->
                "Your sign-in expired. Sign in again, then retry."
            com.google.firebase.firestore.FirebaseFirestoreException.Code.UNAVAILABLE ->
                "Firestore is temporarily unavailable. Check your connection and retry."
            else -> "Room queue update failed (${firestore.code}): ${firestore.localizedMessage ?: "No additional details"}"
        }
    }
    return causes.lastOrNull()?.localizedMessage?.takeIf { it.isNotBlank() }
        ?: failure.localizedMessage?.takeIf { it.isNotBlank() }
        ?: "Room queue update failed (${failure.javaClass.simpleName})."
}

@OptIn(UnstableApi::class)
@Composable
internal fun RoomMusicPanel(
    roomId: String,
    visible: Boolean,
    roomMusic: RoomMusicState?,
    canAdd: Boolean,
    isManager: Boolean,
    currentUserId: String,
    canUpload: Boolean,
    onUpdateRoomMusic: (trackId: String, status: String, positionMs: Long, queueTrackIds: List<String>) -> Unit,
    onUpdateRoomMusicLoop: (Boolean, Long) -> Unit = { _, _ -> },
    onAddTrackToQueue: suspend (trackId: String, title: String, artist: String, contentType: String) -> Result<Unit>,
    onEnqueueTrackToQueue: suspend (trackId: String, title: String, artist: String, contentType: String) -> Result<Unit>,
    onAdvanceQueue: (expectedTrackId: String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val scope = rememberCoroutineScope()
    val client = remember { MusicLibraryClient() }
    val player = remember { RoomMusicPlayback.get(context) }
    var tracks by remember { mutableStateOf<List<MusicTrack>>(emptyList()) }
    var search by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var volume by remember { mutableFloatStateOf(player.volume) }
    var showMySongs by remember { mutableStateOf(false) }
    var addingTrackId by remember { mutableStateOf<String?>(null) }
    var showDeleteOldSongsConfirm by remember { mutableStateOf(false) }
    // A room's persisted PLAYING state must not autoplay for a newly joined device.
    // Playback is enabled only after a live PLAY action or a natural track transition.
    var roomMusicHasInitialState by remember(roomId) { mutableStateOf(false) }
    var previousRoomTrackId by remember(roomId) { mutableStateOf("") }
    var previousRoomStatus by remember(roomId) { mutableStateOf("STOPPED") }
    var roomMusicPlaybackTransition by remember(roomId) { mutableStateOf(false) }
    // Optimistically reflect the loop switch on this device while Firestore syncs.
    var loopOne by remember(roomMusic?.loopOne) {
        mutableStateOf(roomMusic?.loopOne ?: false)
    }
    // Keep the shared loop preference applied while the room panel is hidden.
    // Do not reset repeat mode when the dialog is dismissed.
    LaunchedEffect(loopOne) {
        player.repeatMode = if (loopOne) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
    }
    var pendingUploadUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var uploadTitle by remember { mutableStateOf("") }
    var uploadArtist by remember { mutableStateOf("") }

    // Advance the shared queue when the current track finishes. Only a room music
    // controller writes the next shared state, so listeners do not race one another.
    DisposableEffect(player, roomMusic?.trackId, roomMusic?.queueTrackIds, roomMusic?.loopOne, isManager, currentUserId, roomMusic?.trackAddedByUserId) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    val finishedTrackId = roomMusic?.trackId.orEmpty()
                    if (finishedTrackId.isNotBlank() && roomMusic?.loopOne != true && (isManager || roomMusic?.trackAddedByUserId == currentUserId)) {
                        onAdvanceQueue(finishedTrackId)
                    }
                }
            }

            override fun onPlayerError(playbackError: androidx.media3.common.PlaybackException) {
                error = playbackError.localizedMessage ?: "This audio file could not be played."
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    suspend fun refreshLibrary() {
        loading = true
        error = null
        try {
            tracks = client.listTracks()
        } catch (e: Exception) {
            error = e.localizedMessage ?: "Could not load music."
        } finally {
            loading = false
        }
    }

    // Every room member loads the shared catalogue on room entry, not only when opening the panel.
    LaunchedEffect(Unit) {
        if (client.isConfigured) refreshLibrary()
        else error = "Music storage setup pending: Worker deployment is required."
    }

    LaunchedEffect(visible) {
        if (visible && client.isConfigured) refreshLibrary()
    }

    LaunchedEffect(roomId, isManager, roomMusic?.trackId, roomMusic?.queueTrackIds, roomMusic?.queueTrackMetadata, tracks) {
        if (!isManager) return@LaunchedEffect
        val state = roomMusic ?: return@LaunchedEffect
        val queue = state.queueTrackIds
        val metadata = state.queueTrackMetadata
        fun isLegacyPhirKabhi(id: String, title: String): Boolean {
            val normalizedTitle = title.trim()
            val idMatches = id.contains("phir", ignoreCase = true) &&
                id.contains("kabhi", ignoreCase = true)
            val normalizedId = id.lowercase().replace(Regex("[^a-z0-9]"), "")
            val titleMatches = normalizedTitle.contains("phir kabhi", ignoreCase = true) ||
                (normalizedTitle.contains("phir", ignoreCase = true) && normalizedTitle.contains("kabhi", ignoreCase = true))
            return titleMatches || idMatches || normalizedId.contains("phirkabhi")
        }

        // The old seeded item can be in the upcoming queue OR already be the
        // active track. Remove it even if an old seed wrote an uploader ID.
        val staleSeedIds = queue.filter { id ->
            isLegacyPhirKabhi(
                id,
                metadata[id]?.get("title").orEmpty().ifBlank {
                    tracks.firstOrNull { it.id == id }?.title.orEmpty()
                }
            )
        }
        val activeTrackId = state.trackId
        val activeTrackIsLegacySeed = activeTrackId.isNotBlank() && isLegacyPhirKabhi(
            activeTrackId,
            tracks.firstOrNull { it.id == activeTrackId }?.title.orEmpty()
        )
        if (staleSeedIds.isNotEmpty() || activeTrackIsLegacySeed) {
            val cleanQueue = queue.filterNot { it in staleSeedIds }
            if (activeTrackIsLegacySeed) {
                player.pause()
                player.clearMediaItems()
                onUpdateRoomMusic("", "STOPPED", 0L, cleanQueue)
            } else {
                onUpdateRoomMusic(
                    activeTrackId,
                    state.status,
                    player.currentPosition.coerceAtLeast(0L),
                    cleanQueue
                )
            }
        }
    }

    // Every participant in this room plays the same room-scoped track locally.
    // Firestore room state synchronizes track position/status; this effect runs
    // even while Share Songs is hidden so listeners hear the room's current song.
    // Library refreshes happen whenever the panel is reopened. They must not rebuild the
    // ExoPlayer media source: doing so restarted the same room song after every screen load.
    // Room state changes, not private-library list refreshes, control playback.
    LaunchedEffect(roomId, roomMusic?.trackId, roomMusic?.status) {
        val state = roomMusic ?: return@LaunchedEffect
        val shouldStartPlayback = roomMusicHasInitialState &&
            state.status == "PLAYING" &&
            (previousRoomStatus != "PLAYING" || previousRoomTrackId != state.trackId)
        roomMusicPlaybackTransition = shouldStartPlayback
        roomMusicHasInitialState = true
        previousRoomTrackId = state.trackId
        previousRoomStatus = state.status
        if (!client.isConfigured) return@LaunchedEffect
        if (state.trackId.isBlank() || state.status == "STOPPED") {
            player.pause()
            player.clearMediaItems()
            return@LaunchedEffect
        }
        val track = tracks.firstOrNull { it.id == state.trackId } ?: run {
            // The library is private to each uploader; use shared room now-playing metadata.
            val extension = state.trackId.substringAfterLast('.', "").lowercase()
            val mime = state.currentTrackContentType.takeIf { it.isNotBlank() } ?: when (extension) {
                "mp3" -> "audio/mpeg"
                "m4a", "mp4" -> "audio/mp4"
                "aac" -> "audio/aac"
                "ogg", "oga", "opus" -> "audio/ogg"
                "flac" -> "audio/flac"
                else -> "audio/wav"
            }
            MusicTrack(
                state.trackId,
                state.currentTrackTitle.ifBlank { "Room music" },
                state.currentTrackArtist.ifBlank { "Playing in this room" },
                0L,
                mime,
                state.trackAddedByUserId
            )
        }
        try {
            val token = FirebaseAuth.getInstance().currentUser?.getIdToken(false)?.await()?.token
                ?: throw IllegalStateException("Please sign in again.")
            val sourceFactory = DefaultHttpDataSource.Factory()
                .setDefaultRequestProperties(mapOf("Authorization" to "Bearer $token"))
            val mediaItem = MediaItem.Builder()
                .setUri(client.streamUrl(track.id, roomId))
                .setMimeType(track.contentType)
                .build()
            val mediaSource = DefaultMediaSourceFactory(sourceFactory)
                .createMediaSource(mediaItem)
            // ExoPlayer retains playWhenReady across media-item changes; force a
            // paused preparation so entering/re-entering a room cannot autoplay.
            player.playWhenReady = false
            player.setMediaSource(mediaSource)
            player.prepare()
            val updatedAtMs = state.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
            val elapsed = if (state.status == "PLAYING") {
                (System.currentTimeMillis() - updatedAtMs).coerceAtLeast(0L)
            } else 0L
            player.seekTo((state.positionMs + elapsed).coerceAtLeast(0L))
            if (shouldStartPlayback) player.play() else player.pause()
            if (state.status == "STOPPED") player.seekTo(0L)
        } catch (e: Exception) {
            player.pause()
            player.clearMediaItems()
            RoomMusicPlayback.stopBackground(context)
            error = e.localizedMessage ?: "Could not load this audio file."
            android.widget.Toast.makeText(
                context,
                error ?: "Could not load this audio file.",
                android.widget.Toast.LENGTH_LONG
            ).show()
        }
    }

    // Keep every device aligned to the same room playback clock. This also
    // corrects drift when a listener joins late or receives a delayed Firestore update.
    LaunchedEffect(roomMusic?.trackId, roomMusic?.status, roomMusic?.positionMs, roomMusic?.updatedAt, roomMusicPlaybackTransition) {
        val state = roomMusic ?: return@LaunchedEffect
        if (state.trackId.isBlank() || state.status == "STOPPED") {
            player.pause()
            player.clearMediaItems()
            RoomMusicPlayback.stopBackground(context)
            return@LaunchedEffect
        }
        when (state.status) {
            "PLAYING" -> {
                if (roomMusicPlaybackTransition) {
                    val updatedAtMs = state.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                    val elapsedMs = (System.currentTimeMillis() - updatedAtMs).coerceAtLeast(0L)
                    val expectedPosition = (state.positionMs + elapsedMs).coerceAtLeast(0L)
                    if (abs(player.currentPosition - expectedPosition) > 1_800L) {
                        player.seekTo(expectedPosition)
                    }
                    player.play()
                    RoomMusicPlayback.startBackground(context)
                } else {
                    // Existing PLAYING state on first room snapshot is stale from this
                    // device's point of view; prepare silently and wait for a new Play action.
                    player.pause()
                    RoomMusicPlayback.stopBackground(context)
                }
            }
            "PAUSED" -> {
                if (abs(player.currentPosition - state.positionMs) > 1_000L) {
                    player.seekTo(state.positionMs.coerceAtLeast(0L))
                }
                player.pause()
                RoomMusicPlayback.stopBackground(context)
            }
            "STOPPED" -> {
                player.pause()
                player.seekTo(0L)
                RoomMusicPlayback.stopBackground(context)
            }
        }
    }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingUploadUri = uri
            val suggested = context.contentResolver.query(
                uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (index >= 0) cursor.getString(index) else null
                } else null
            }?.substringBeforeLast('.')?.take(120).orEmpty()
            uploadTitle = suggested
            uploadArtist = ""
        }
    }

    if (pendingUploadUri != null) {
        AlertDialog(
            onDismissRequest = { pendingUploadUri = null },
            title = { Text("Upload song") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = uploadTitle,
                        onValueChange = { uploadTitle = it.take(120) },
                        label = { Text("Song title") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = uploadArtist,
                        onValueChange = { uploadArtist = it.take(80) },
                        label = { Text("Artist") },
                        singleLine = true
                    )
                    Text("This song is saved only in your private library. It will be shared only while playing in this room.")
                }
            },
            confirmButton = {
                TextButton(enabled = uploadTitle.isNotBlank() && uploadArtist.isNotBlank() && !loading, onClick = {
                    val uri = pendingUploadUri ?: return@TextButton
                    pendingUploadUri = null
                    scope.launch {
                        loading = true
                        error = null
                        try {
                            val uploadedTrack = client.upload(context.contentResolver, uri, uploadTitle, uploadArtist)
                            onEnqueueTrackToQueue(uploadedTrack.id, uploadedTrack.title, uploadedTrack.artist, uploadedTrack.contentType).getOrThrow()
                            refreshLibrary()
                        } catch (e: Exception) {
                            error = e.localizedMessage ?: "Upload failed."
                        } finally {
                            loading = false
                        }
                    }
                }) { Text("Upload") }
            },
            dismissButton = { TextButton(onClick = { pendingUploadUri = null }) { Text("Cancel") } }
        )
    }

    if (!visible) return

    val currentTrack = tracks.firstOrNull { it.id == roomMusic?.trackId }
        ?: roomMusic?.trackId?.takeIf { it.isNotBlank() }?.let { id ->
            MusicTrack(
                id,
                roomMusic?.currentTrackTitle?.takeIf { it.isNotBlank() } ?: "Room music",
                roomMusic?.currentTrackArtist?.takeIf { it.isNotBlank() } ?: "Playing in this room",
                0L,
                roomMusic?.currentTrackContentType?.takeIf { it.isNotBlank() } ?: "audio/mpeg",
                roomMusic?.trackAddedByUserId.orEmpty()
            )
        }
    val firstQueuedTrackId = roomMusic?.queueTrackIds?.firstOrNull().orEmpty()
    val canPlayQueuedTrack = currentTrack == null && firstQueuedTrackId.isNotBlank() &&
        (isManager || roomMusic?.queueTrackAddedByUserIds?.get(firstQueuedTrackId) == currentUserId)
    val queueTracks = roomMusic?.queueTrackIds.orEmpty().map { id ->
        tracks.firstOrNull { it.id == id } ?: run {
            val metadata = roomMusic?.queueTrackMetadata?.get(id).orEmpty()
            val extension = id.substringAfterLast('.', "").lowercase()
            val mime = metadata["contentType"]?.takeIf { it.isNotBlank() } ?: when (extension) {
                "mp3" -> "audio/mpeg"
                "m4a", "mp4" -> "audio/mp4"
                "aac" -> "audio/aac"
                "ogg", "oga", "opus" -> "audio/ogg"
                "flac" -> "audio/flac"
                else -> "audio/wav"
            }
            MusicTrack(id, metadata["title"]?.takeIf { it.isNotBlank() } ?: "Room music", metadata["artist"]?.takeIf { it.isNotBlank() } ?: "Shared in this room", 0L, mime, roomMusic?.queueTrackAddedByUserIds?.get(id).orEmpty())
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.64f).padding(horizontal = 12.dp),
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            shadowElevation = 18.dp
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                if (showDeleteOldSongsConfirm) {
                    AlertDialog(
                        onDismissRequest = { showDeleteOldSongsConfirm = false },
                        title = { Text("Delete all old songs?") },
                        text = { Text("This permanently deletes every song uploaded to your private library. It also clears the current room song and queue. Only songs uploaded again afterward will be available here.") },
                        confirmButton = {
                            TextButton(
                                enabled = !loading,
                                onClick = {
                                    showDeleteOldSongsConfirm = false
                                    scope.launch {
                                        loading = true
                                        error = null
                                        try {
                                            client.deleteAll()
                                            tracks = emptyList()
                                            player.pause()
                                            player.clearMediaItems()
                                            RoomMusicPlayback.stopBackground(context)
                                            roomMusicPlaybackTransition = false
                                            onUpdateRoomMusic("", "STOPPED", 0L, emptyList())
                                            android.widget.Toast.makeText(context, "Old songs deleted. Upload songs again to play.", android.widget.Toast.LENGTH_LONG).show()
                                        } catch (failure: Exception) {
                                            error = failure.localizedMessage ?: "Could not delete old songs."
                                        } finally {
                                            loading = false
                                        }
                                    }
                                }
                            ) { Text("DELETE ALL", color = Color(0xFFB3261E)) }
                        },
                        dismissButton = {
                            TextButton(onClick = { showDeleteOldSongsConfirm = false }) { Text("CANCEL") }
                        }
                    )
                }
                error?.let { message ->
                    Text(message, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                        color = Color(0xFFB3261E), style = MaterialTheme.typography.bodySmall)
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = Color(0xFF424242))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Share Songs",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color(0xFF292333)
                        )
                        Text(
                            "Listen together in this room",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF92909B)
                        )
                    }
                    if (canUpload && tracks.isNotEmpty()) {
                        TextButton(
                            enabled = !loading && client.isConfigured,
                            onClick = { showDeleteOldSongsConfirm = true }
                        ) { Text("DELETE OLD", color = Color(0xFFB3261E), maxLines = 1) }
                    }
                    IconButton(
                        enabled = canUpload && !loading && client.isConfigured,
                        onClick = { picker.launch(arrayOf("audio/*", "video/mp4", "application/mp4")) }
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Upload song", tint = Color(0xFFFF3F75))
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 3.dp),
                    color = Color(0xFFFFF1F6),
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        MusicArtworkTile(size = 54)
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (currentTrack == null) "ROOM PLAYING" else "NOW PLAYING",
                                color = Color(0xFFFF3F75),
                                style = MaterialTheme.typography.labelSmall
                            )
                            Text(
                                currentTrack?.title ?: "Choose a song",
                                color = Color(0xFF292333),
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1
                            )
                            Text(
                                currentTrack?.artist ?: "Add music to the room queue",
                                color = Color(0xFF898491),
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1
                            )
                        }
                        if (roomMusic?.status == "PLAYING") {
                            Icon(Icons.Filled.Equalizer, contentDescription = "Playing", tint = Color(0xFFFF3F75), modifier = Modifier.size(26.dp))
                        }
                    }
                }

                Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.MusicNote, contentDescription = null, tint = Color(0xFF777777))
                        Text(
                            "Loop (1)",
                            modifier = Modifier.weight(1f),
                            color = Color(0xFF333333),
                            style = MaterialTheme.typography.titleMedium
                        )
                        androidx.compose.material3.Switch(
                            checked = loopOne,
                            onCheckedChange = { enabled ->
                                loopOne = enabled
                                player.repeatMode = if (enabled) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
                                onUpdateRoomMusicLoop(enabled, player.currentPosition.coerceAtLeast(0L))
                            },
                            enabled = isManager
                        )
                        IconButton(
                            enabled = isManager || roomMusic?.trackAddedByUserId == currentUserId,
                            onClick = {
                                player.pause()
                                player.clearMediaItems()
                                RoomMusicPlayback.stopBackground(context)
                                roomMusicPlaybackTransition = false
                                onUpdateRoomMusic("", "STOPPED", 0L, emptyList())
                            }
                        ) { Icon(Icons.Filled.Delete, contentDescription = "Clear queue", tint = Color(0xFF969BA5)) }
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 120.dp).verticalScroll(rememberScrollState())
                    ) {
                    queueTracks.forEachIndexed { index, track ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(52.dp).background(Color(0xFFFFE6EF), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) { Icon(Icons.Filled.MusicNote, contentDescription = null, tint = Color(0xFFFF3F75)) }
                            Column(Modifier.weight(1f)) {
                                Text(track.title, color = Color(0xFFFF3F75), maxLines = 1)
                                Text(track.artist, color = Color(0xFF858B98), style = MaterialTheme.typography.bodySmall, maxLines = 1)
                            }
                            if (track.id == roomMusic?.trackId && roomMusic?.status == "PLAYING") {
                                Icon(Icons.Filled.Equalizer, contentDescription = "Playing", tint = Color(0xFFFF3F75))
                            } else {
                                TextButton(
                                    enabled = (isManager || roomMusic?.queueTrackAddedByUserIds?.get(track.id) == currentUserId) && index > 0,
                                    onClick = {
                                        val queue = roomMusic?.queueTrackIds.orEmpty().toMutableList()
                                        val from = queue.indexOf(track.id)
                                        if (from > 0) {
                                            val item = queue.removeAt(from)
                                            queue.add(from - 1, item)
                                            onUpdateRoomMusic(roomMusic?.trackId.orEmpty(), roomMusic?.status ?: "STOPPED", player.currentPosition.coerceAtLeast(0L), queue)
                                        }
                                    }
                                ) { Text("↑", color = Color(0xFF777777)) }
                            }
                            IconButton(
                                enabled = isManager || roomMusic?.queueTrackAddedByUserIds?.get(track.id) == currentUserId,
                                onClick = {
                                    val state = roomMusic
                                    val queue = state?.queueTrackIds.orEmpty().filterNot { it == track.id }
                                    if (state?.trackId == track.id) {
                                        player.pause()
                                        player.clearMediaItems()
                                        RoomMusicPlayback.stopBackground(context)
                                        onUpdateRoomMusic("", "STOPPED", 0L, queue)
                                    } else {
                                        onUpdateRoomMusic(
                                            state?.trackId.orEmpty(),
                                            state?.status ?: "STOPPED",
                                            player.currentPosition.coerceAtLeast(0L),
                                            queue
                                        )
                                    }
                                }
                            ) { Icon(Icons.Filled.Delete, contentDescription = "Remove", tint = Color(0xFF969BA5)) }
                        }
                    }
                }

                val visibleTracks = tracks
                if (visibleTracks.isEmpty() && !loading) {
                    Column(
                        modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Filled.MusicNote, contentDescription = null, tint = Color(0xFFFFD9E6), modifier = Modifier.size(84.dp))
                        Text(
                            "You haven't uploaded any music yet",
                            color = Color(0xFF9299A8),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Button(
                            onClick = {
                                picker.launch(arrayOf("audio/*", "video/mp4", "application/mp4"))
                            },
                            enabled = canUpload && client.isConfigured && !loading,
                            modifier = Modifier.padding(top = 18.dp),
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = Color(0xFFFF3F75))
                        ) { Text("ADD", color = Color.White) }
                    }
                } else {
                    androidx.compose.foundation.lazy.LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(visibleTracks.size) { index ->
                            val track = visibleTracks[index]
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable(enabled = canAdd && addingTrackId != track.id) {
                                    // Selecting a library row is an explicit Play action.
                                    // The separate ADD button below remains queue-only.
                                    RoomMusicPlayback.allowPlaybackAfterUserAction()
                                    roomMusicPlaybackTransition = true
                                    val remainingQueue = roomMusic?.queueTrackIds.orEmpty().filterNot { it == track.id }
                                    onUpdateRoomMusic(track.id, "PLAYING", 0L, remainingQueue)
                                }.padding(horizontal = 18.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                MusicArtworkTile(size = 54)
                                Column(Modifier.weight(1f)) {
                                    Text(track.title, color = Color(0xFF333333), maxLines = 1)
                                    Text(track.artist, color = Color(0xFF8C929F), style = MaterialTheme.typography.bodySmall, maxLines = 1)
                                }
                                TextButton(
                                    enabled = canAdd && addingTrackId != track.id,
                                    onClick = {
                                        RoomMusicPlayback.allowPlaybackAfterUserAction()
                                        scope.launch {
                                            addingTrackId = track.id
                                            error = null
                                            try {
                                                onAddTrackToQueue(track.id, track.title, track.artist, track.contentType).getOrThrow()
                                                // The repository atomically writes the active track and queue.
                                                // Firestore snapshot drives synchronized ExoPlayer playback.
                                            } catch (failure: Exception) {
                                                error = roomMusicFailureMessage(failure)
                                                android.widget.Toast.makeText(
                                                    context,
                                                    error ?: "Could not add or play this song.",
                                                    android.widget.Toast.LENGTH_LONG
                                                ).show()
                                            } finally {
                                                addingTrackId = null
                                            }
                                        }
                                    }
                                ) { Text(if (addingTrackId == track.id) "ADDING…" else "ADD", color = Color(0xFFFF3F75)) }
                                if (track.uploadedBy == FirebaseAuth.getInstance().currentUser?.uid) {
                                    IconButton(onClick = {
                                        scope.launch {
                                            loading = true
                                            error = null
                                            try {
                                                client.delete(track.id)
                                                refreshLibrary()
                                            } catch (e: Exception) {
                                                error = e.localizedMessage ?: "Could not delete your upload."
                                            } finally {
                                                loading = false
                                            }
                                        }
                                    }, enabled = !loading) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete my upload", tint = Color(0xFF969BA5))
                                    }
                                }
                            }
                        }
                    }
                }

                if (loading) LinearProgressIndicator(color = Color(0xFFFF3F75), modifier = Modifier.fillMaxWidth())
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color.White,
                    shadowElevation = 12.dp
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MusicArtworkTile(size = 48)
                            Column(Modifier.weight(1f)) {
                                Text(
                                    currentTrack?.title ?: "Nothing playing",
                                    color = Color(0xFF292333),
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1
                                )
                                Text(
                                    currentTrack?.artist ?: "Select a song from the list",
                                    color = Color(0xFF898491),
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1
                                )
                            }
                            IconButton(
                                enabled = canPlayQueuedTrack ||
                                    (currentTrack != null && (isManager || roomMusic?.trackAddedByUserId == currentUserId)),
                                onClick = {
                                    val id = roomMusic?.trackId.orEmpty()
                                    if (id.isNotBlank()) {
                                        if (player.isPlaying) {
                                            onUpdateRoomMusic(id, "PAUSED", player.currentPosition.coerceAtLeast(0L), roomMusic?.queueTrackIds.orEmpty())
                                            player.pause()
                                        } else {
                                            RoomMusicPlayback.allowPlaybackAfterUserAction()
                                            roomMusicPlaybackTransition = true
                                            onUpdateRoomMusic(id, "PLAYING", player.currentPosition.coerceAtLeast(0L), roomMusic?.queueTrackIds.orEmpty())
                                            player.play()
                                        }
                                    } else {
                                        // Explicit Play starts the first queued track; adding a
                                        // track never promotes it to active playback by itself.
                                        val queuedId = roomMusic?.queueTrackIds?.firstOrNull()
                                        if (!queuedId.isNullOrBlank()) {
                                            RoomMusicPlayback.allowPlaybackAfterUserAction()
                                            roomMusicPlaybackTransition = true
                                            onUpdateRoomMusic(
                                                queuedId,
                                                "PLAYING",
                                                0L,
                                                roomMusic?.queueTrackIds.orEmpty().drop(1)
                                            )
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    if (player.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = "Play or pause",
                                    tint = Color(0xFFFF3F75),
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            IconButton(
                                enabled = isManager || roomMusic?.trackAddedByUserId == currentUserId,
                                onClick = {
                                    val currentId = roomMusic?.trackId.orEmpty()
                                    if (currentId.isNotBlank()) {
                                        RoomMusicPlayback.allowPlaybackAfterUserAction()
                                        onAdvanceQueue(currentId)
                                    }
                                }
                            ) { Icon(Icons.Filled.SkipNext, contentDescription = "Next song", tint = Color(0xFF666666)) }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "VOLUME",
                                color = Color(0xFF898491),
                                style = MaterialTheme.typography.labelSmall
                            )
                            Text(
                                "${(volume * 100).toInt()}%",
                                color = Color(0xFF898491),
                                style = MaterialTheme.typography.labelSmall
                            )
                            Spacer(Modifier.width(4.dp))
                            IconButton(
                                onClick = {
                                    volume = (volume - 0.1f).coerceAtLeast(0f)
                                    player.volume = volume
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Filled.VolumeDown, contentDescription = "Volume down", tint = Color(0xFF898491))
                            }
                            Slider(
                                value = volume,
                                onValueChange = {
                                    volume = it
                                    player.volume = it
                                },
                                modifier = Modifier.weight(1f),
                                colors = androidx.compose.material3.SliderDefaults.colors(
                                    thumbColor = Color(0xFFFF3F75),
                                    activeTrackColor = Color(0xFFFF3F75)
                                )
                            )
                            IconButton(
                                onClick = {
                                    volume = (volume + 0.1f).coerceAtMost(1f)
                                    player.volume = volume
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Filled.VolumeUp, contentDescription = "Volume up", tint = Color(0xFF898491))
                            }
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun MusicArtworkTile(size: Int) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .background(
                brush = androidx.compose.ui.graphics.Brush.linearGradient(
                    listOf(Color(0xFFFF6D9B), Color(0xFF8B5CF6))
                ),
                shape = RoundedCornerShape(14.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.Filled.MusicNote,
            contentDescription = "Song artwork",
            tint = Color.White,
            modifier = Modifier.size((size * 0.48f).dp)
        )
    }
}

/** Keeps room-scoped playback alive while the room screen is temporarily covered. */
internal object RoomMusicPlayback {
    @Volatile private var sharedPlayer: ExoPlayer? = null
    @Volatile private var appContext: Context? = null

    fun allowPlaybackAfterUserAction() = Unit

    fun startBackground(context: Context) {
        val intent = Intent(context.applicationContext, RoomMusicPlaybackService::class.java)
        ContextCompat.startForegroundService(context.applicationContext, intent)
    }

    fun stopBackground(context: Context) {
        context.applicationContext.stopService(
            Intent(context.applicationContext, RoomMusicPlaybackService::class.java)
        )
    }

    @Synchronized
    fun get(context: Context): ExoPlayer {
        appContext = context.applicationContext
        return sharedPlayer ?: ExoPlayer.Builder(context.applicationContext).build().apply {
            setAudioAttributes(
                androidx.media3.common.AudioAttributes.Builder()
                    .setUsage(androidx.media3.common.C.USAGE_MEDIA)
                    .setContentType(androidx.media3.common.C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                true
            )
            setHandleAudioBecomingNoisy(true)
        }.also { sharedPlayer = it }
    }

    @Synchronized
    fun release() {
        sharedPlayer?.let { player ->
            runCatching { player.stop() }
            player.release()
        }
        sharedPlayer = null
        appContext?.let { stopBackground(it) }
    }
}
