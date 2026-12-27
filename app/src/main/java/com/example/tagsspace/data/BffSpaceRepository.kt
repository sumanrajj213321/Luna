package com.example.tagsspace.data

import com.example.BuildConfig
import com.example.tagsspace.model.BffSpaceData
import com.example.tagsspace.model.BondTag
import com.example.tagsspace.model.BondType
import com.example.tagsspace.model.BondUser
import com.example.tagsspace.theme.BondThemes
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** BFF Space profile and tag reads are served by the authenticated Yuna D1 Worker. */
class BffSpaceRepository {
    private val client = OkHttpClient()

    suspend fun load(currentUserId: String): BffSpaceData = withContext(Dispatchers.IO) {
        require(currentUserId.isNotBlank()) { "Sign in to view BFF Space." }
        val firebaseUser = FirebaseAuth.getInstance().currentUser
            ?: error("Sign in to view BFF Space.")
        check(firebaseUser.uid == currentUserId) { "BFF Space identity mismatch. Sign in again." }
        val token = firebaseUser.getIdToken(false).await().token
            ?: error("Unable to authenticate with Yuna D1 API.")
        val baseUrl = BuildConfig.YUNA_API_BASE_URL.trimEnd('/')
        require(baseUrl.startsWith("https://")) { "Yuna D1 API must use HTTPS." }
        val request = Request.Builder().url("$baseUrl/v1/bff-space")
            .header("Authorization", "Bearer $token").header("Accept", "application/json").get().build()
        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val message = runCatching { JSONObject(body).optString("error") }.getOrNull()
                error(message?.takeIf { it.isNotBlank() } ?: "BFF Space D1 request failed (${response.code}).")
            }
            val root = JSONObject(body)
            val userJson = root.getJSONObject("user")
            val currentUser = BondUser(userJson.optString("id", currentUserId), userJson.optString("name", "Yuna user"), userJson.optString("avatarUrl", ""))
            val now = System.currentTimeMillis()
            val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
            val source = root.optJSONArray("tags")
            val tags = buildList {
                if (source != null) for (index in 0 until source.length()) {
                    val item = source.optJSONObject(index) ?: continue
                    val type = when (item.optString("tag_type").uppercase()) {
                        "BRO" -> BondType.BRO
                        "BESTIE" -> BondType.BESTIE
                        "CONFIDANT" -> BondType.CONFIDENT
                        "COUPLE" -> BondType.CP
                        else -> continue
                    }
                    val seconds = item.optLong("started_at", 0L)
                    val started = seconds.takeIf { it > 0L }?.let { Date(it * 1000L) }
                    val points = item.optLong("intimacy_points", 0L).coerceAtLeast(0L)
                    add(BondTag(
                        id = item.optString("tag_id"), userId = item.optString("partner_id"),
                        name = item.optString("partner_name", "Yuna user"), avatarUrl = item.optString("partner_avatar_url", ""),
                        bondType = type, level = BondThemes.calculateLevelFromPoints(points),
                        intimacyPoints = points, nextLevelPoints = points,
                        startedAt = started?.let { dateFormat.format(it) } ?: "Recently",
                        daysTogether = started?.let { ((now - it.time).coerceAtLeast(0L) / 86_400_000L).toInt() } ?: 0,
                        isTopLevel = false
                    ))
                }
            }.sortedWith(compareByDescending<BondTag> { it.bondType == BondType.CP }.thenByDescending { it.intimacyPoints })
            BffSpaceData(currentUser, tags.size, tags.count { it.bondType == BondType.CP }, null, null, tags)
        }
    }
}
