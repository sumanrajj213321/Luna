package com.example.data.music

import android.content.ContentResolver
import android.provider.OpenableColumns
import android.net.Uri
import com.example.BuildConfig
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class MusicTrack(
    val id: String,
    val title: String,
    val artist: String,
    val size: Long,
    val contentType: String,
    val uploadedBy: String,
    val contributorName: String = ""
)

/**
 * Authenticated client for the VibePlay music Worker.
 * The API base URL is intentionally empty until the Worker is deployed and its URL is known.
 */
class MusicLibraryClient(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()
) {
    private val baseUrl: String
        get() = BuildConfig.MUSIC_API_BASE_URL.trim().trimEnd('/')

    val isConfigured: Boolean
        get() = baseUrl.startsWith("https://")

    private suspend fun authorizedRequest(path: String): Request.Builder {
        if (!isConfigured) throw IllegalStateException(
            "Music storage setup is pending. Deploy the VibePlay music Worker first."
        )
        val token = auth.currentUser?.getIdToken(false)?.await()?.token
            ?: throw IllegalStateException("Please sign in again to use the music library.")
        return Request.Builder()
            .url(baseUrl + path)
            .header("Authorization", "Bearer $token")
    }

    /**
     * Admin-only cleanup of existing VibePlay music objects. The Worker validates
     * the signed-in Firebase UID before it deletes anything and returns a fresh
     * post-delete listing so the UI can show verified remaining counts.
     */
    suspend fun purgeOldMusic(): JSONObject {
        val request = authorizedRequest("/admin/purge-old-music")
            .post(ByteArray(0).toRequestBody(null))
            .build()
        return withContext(Dispatchers.IO) {
            http.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                val result = runCatching { JSONObject(body) }.getOrElse {
                    throw IOException("Music cleanup returned an unreadable response (HTTP ${response.code}).")
                }
                if (!response.isSuccessful) {
                    throw IOException(errorMessage(body, "Music cleanup failed (HTTP ${response.code})."))
                }
                result
            }
        }
    }

    suspend fun listTracks(): List<MusicTrack> {
        val request = authorizedRequest("/v1/music").get().build()
        return withContext(Dispatchers.IO) {
            http.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) throw IOException(errorMessage(body, "Could not load music library."))
                val array = JSONObject(body).optJSONArray("tracks") ?: return@withContext emptyList()
                (0 until array.length()).mapNotNull { index ->
                    val item = array.optJSONObject(index) ?: return@mapNotNull null
                    val id = item.optString("id")
                    if (id.isBlank()) return@mapNotNull null
                    MusicTrack(
                        id = id,
                        title = item.optString("title", "Untitled"),
                        artist = item.optString("artist", "Unknown artist"),
                        size = item.optLong("size"),
                        contentType = item.optString("contentType", "audio/mpeg"),
                        uploadedBy = item.optString("uploadedBy")
                    )
                }
            }
        }
    }

    suspend fun upload(
        resolver: ContentResolver,
        uri: Uri,
        title: String,
        artist: String
    ): MusicTrack {
        val fileName = withContext(Dispatchers.IO) {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameColumn = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameColumn >= 0) cursor.getString(nameColumn) else null
                } else null
            }
        }?.take(120)?.takeIf { it.isNotBlank() }
            ?: uri.lastPathSegment?.substringAfterLast('/')?.take(120)
            ?: "audio"
        val extension = fileName.substringAfterLast('.', "").lowercase()
        val detectedMime = resolver.getType(uri)?.substringBefore(';')?.trim()?.lowercase()
            ?: "application/octet-stream"
        val extensionMime = when (extension) {
            "mp3" -> "audio/mpeg"
            "m4a", "mp4" -> "audio/mp4"
            "aac" -> "audio/aac"
            "ogg", "oga", "opus" -> "audio/ogg"
            "wav" -> "audio/wav"
            "flac" -> "audio/flac"
            else -> ""
        }
        // Providers disagree on MIME aliases; normalize common audio types and use the
        // actual filename extension only when the provider reports a generic/unknown type.
        val mime = when (detectedMime) {
            "video/mp4", "application/mp4", "audio/m4a", "audio/x-m4a" -> "audio/mp4"
            "audio/mp3", "audio/x-mp3" -> "audio/mpeg"
            "audio/x-wav", "audio/wave", "audio/vnd.wave" -> "audio/wav"
            "audio/x-flac" -> "audio/flac"
            "audio/x-aac" -> "audio/aac"
            "application/ogg", "audio/opus", "audio/x-opus+ogg" -> "audio/ogg"
            "application/octet-stream", "application/x-unknown", "" -> extensionMime
            else -> detectedMime
        }
        if (mime !in setOf("audio/mpeg", "audio/mp4", "audio/aac", "audio/ogg", "audio/wav", "audio/flac")) {
            throw IllegalArgumentException("Unsupported audio format. Choose MP3, M4A, AAC, OGG, WAV or FLAC.")
        }
        val maxBytes = 15 * 1024 * 1024
        val declaredSize = withContext(Dispatchers.IO) {
            resolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val sizeColumn = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (sizeColumn >= 0 && !cursor.isNull(sizeColumn)) cursor.getLong(sizeColumn) else -1L
                } else -1L
            } ?: -1L
        }
        if (declaredSize > maxBytes) {
            throw IllegalArgumentException("Audio file must be 15 MB or smaller.")
        }
        val bytes = withContext(Dispatchers.IO) {
            resolver.openInputStream(uri)?.use { input ->
                val output = ByteArrayOutputStream(
                    if (declaredSize in 1..maxBytes.toLong()) declaredSize.toInt() else 8192
                )
                val buffer = ByteArray(8192)
                var total = 0
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    if (total > maxBytes) {
                        throw IllegalArgumentException("Audio file must be 15 MB or smaller.")
                    }
                    output.write(buffer, 0, count)
                }
                output.toByteArray()
            } ?: throw IOException("Could not read the selected audio file.")
        }
        if (bytes.isEmpty()) throw IllegalArgumentException("Selected audio file is empty.")
        val fileBody = bytes.toRequestBody(mime.toMediaTypeOrNull())
        val safeTitle = title.trim().take(120).ifBlank {
            fileName.substringBeforeLast('.', fileName).take(120).ifBlank { "Untitled" }
        }
        val safeArtist = artist.trim().take(80).ifBlank { "Unknown artist" }
        val multipart = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("title", safeTitle)
            .addFormDataPart("artist", safeArtist)
            .addFormDataPart("file", fileName, fileBody)
            .build()
        val request = authorizedRequest("/v1/music").post(multipart).build()
        return withContext(Dispatchers.IO) {
            http.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) throw IOException(errorMessage(body, "Music upload failed."))
                val item = JSONObject(body)
                MusicTrack(
                    id = item.optString("id"),
                    title = item.optString("title", title),
                    artist = item.optString("artist", safeArtist),
                    size = item.optLong("size", bytes.size.toLong()),
                    contentType = item.optString("contentType", mime),
                    uploadedBy = item.optString("uploadedBy")
                )
            }
        }
    }

    /** Public catalogue: searchable by title and artist for every signed-in member. */
    suspend fun searchCommunityTracks(query: String = ""): List<MusicTrack> {
        val encoded = URLEncoder.encode(query.trim(), "UTF-8").replace("+", "%20")
        val request = authorizedRequest("/v1/community-music?q=$encoded").get().build()
        return withContext(Dispatchers.IO) {
            http.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) throw IOException(errorMessage(body, "Could not search Community Music."))
                val array = JSONObject(body).optJSONArray("tracks") ?: return@withContext emptyList()
                (0 until array.length()).mapNotNull { index ->
                    val item = array.optJSONObject(index) ?: return@mapNotNull null
                    val id = item.optString("id")
                    if (id.isBlank()) return@mapNotNull null
                    MusicTrack(id, item.optString("title", "Untitled"), item.optString("artist", "Unknown artist"),
                        item.optLong("size"), item.optString("contentType", "audio/mpeg"), item.optString("uploadedBy"),
                        item.optString("contributorName", "Yuna user"))
                }
            }
        }
    }

    /** Publishes a user-contributed audio file directly to the shared public catalogue. */
    suspend fun contributeSong(
        resolver: ContentResolver, uri: Uri, title: String, artist: String
    ): MusicTrack {
        val fileName = withContext(Dispatchers.IO) {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME).takeIf { it >= 0 } ?: 0) else null
            }
        }?.take(120)?.takeIf { it.isNotBlank() } ?: "audio.mp3"
        val ext = fileName.substringAfterLast('.', "").lowercase()
        val mimeByExt = mapOf("mp3" to "audio/mpeg", "m4a" to "audio/mp4", "aac" to "audio/aac",
            "ogg" to "audio/ogg", "oga" to "audio/ogg", "opus" to "audio/ogg",
            "wav" to "audio/wav", "flac" to "audio/flac")
        val mime = mimeByExt[ext] ?: throw IllegalArgumentException("Choose MP3, M4A, AAC, OGG, WAV or FLAC.")
        val bytes = withContext(Dispatchers.IO) {
            resolver.openInputStream(uri)?.use { input ->
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                var total = 0
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    if (total > 15 * 1024 * 1024) throw IllegalArgumentException("Audio file must be 15 MB or smaller.")
                    output.write(buffer, 0, count)
                }
                output.toByteArray()
            } ?: throw IOException("Could not read the selected audio file.")
        }
        if (bytes.isEmpty()) throw IllegalArgumentException("Selected audio file is empty.")
        val safeTitle = title.trim().take(120).ifBlank { fileName.substringBeforeLast('.') }
        val safeArtist = artist.trim().take(80).ifBlank { "Unknown artist" }
        val multipart = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("title", safeTitle).addFormDataPart("artist", safeArtist)
            .addFormDataPart("file", fileName, bytes.toRequestBody(mime.toMediaTypeOrNull())).build()
        val request = authorizedRequest("/v1/community-music").post(multipart).build()
        return withContext(Dispatchers.IO) {
            http.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) throw IOException(errorMessage(body, "Community upload failed."))
                val item = JSONObject(body)
                MusicTrack(item.optString("id"), item.optString("title", safeTitle), item.optString("artist", safeArtist),
                    item.optLong("size", bytes.size.toLong()), item.optString("contentType", mime), item.optString("uploadedBy"),
                    item.optString("contributorName", "Yuna user"))
            }
        }
    }

    suspend fun deleteMyRoomTracks(roomId: String): List<String> {
        val encodedRoom = URLEncoder.encode(roomId, "UTF-8").replace("+", "%20")
        val request = authorizedRequest("/v1/music/room-user-tracks?roomId=$encodedRoom").delete().build()
        return withContext(Dispatchers.IO) {
            http.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) throw IOException(errorMessage(body, "Could not remove your room songs."))
                val array = JSONObject(body).optJSONArray("deleted") ?: return@withContext emptyList()
                (0 until array.length()).mapNotNull { array.optString(it).takeIf(String::isNotBlank) }
            }
        }
    }

    suspend fun delete(trackId: String) {
        val encoded = URLEncoder.encode(trackId, "UTF-8").replace("+", "%20")
        val request = authorizedRequest("/v1/music/$encoded").delete().build()
        withContext(Dispatchers.IO) {
            http.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) throw IOException(errorMessage(body, "Could not remove track."))
            }
        }
    }

    suspend fun streamUrl(trackId: String, roomId: String): String {
        val encoded = URLEncoder.encode(trackId, "UTF-8").replace("+", "%20")
        val encodedRoom = URLEncoder.encode(roomId, "UTF-8").replace("+", "%20")
        return baseUrl + "/v1/music/$encoded?roomId=$encodedRoom"
    }

    private fun errorMessage(body: String, fallback: String): String =
        runCatching { JSONObject(body).optString("error").takeIf { it.isNotBlank() } }
            .getOrNull() ?: fallback
}
