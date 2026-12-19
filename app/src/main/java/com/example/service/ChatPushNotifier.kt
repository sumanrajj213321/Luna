package com.example.service

import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

/**
 * Best-effort notification dispatch. Message persistence is authoritative;
 * push failures must never cause a successfully sent chat message to fail.
 */
object ChatPushNotifier {
    private const val ENDPOINT = "https://vibeplay-agora-token.sumanrajj213321.workers.dev/notifications/send"

    suspend fun notify(scope: String, parentId: String, messageId: String) {
        if (scope != "conversation" && scope != "family") return
        if (parentId.isBlank() || messageId.isBlank()) return
        val user = FirebaseAuth.getInstance().currentUser ?: return
        try {
            val token = user.getIdToken(false).await().token ?: return
            withContext(Dispatchers.IO) {
                val connection = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 8000
                    readTimeout = 12000
                    doOutput = true
                    setRequestProperty("Authorization", "Bearer $token")
                    setRequestProperty("Content-Type", "application/json")
                }
                try {
                    val body = """{"scope":"$scope","parentId":"$parentId","messageId":"$messageId"}"""
                    connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                    connection.responseCode
                } finally {
                    connection.disconnect()
                }
            }
        } catch (_: Exception) {
            // Do not fail or delay the chat send if push delivery is unavailable.
        }
    }
}
