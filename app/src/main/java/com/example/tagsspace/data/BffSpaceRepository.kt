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
import java.util.concurrent.TimeUnit

/**
 * Loads the signed-in user's BFF profile and relationship cards from the
 * authenticated Yuna D1 API. Firestore is deliberately not used for these reads.
 */
class BffSpaceRepository {
    private val client = OkHttpClient.Builder()
        .callTimeout(20, TimeUnit.SECONDS)
        .build()

    suspend fun load(currentUserId: String): BffSpaceData {
        require(currentUserId.isNotBlank()) { "Sign in to view BFF Space." }
        val user = FirebaseAuth.getInstance().currentUser
            ?: error("Your session expired. Please sign in again.")
        check(user.uid == currentUserId) { "BFF Space identity mismatch. Please sign in again." }
        val token = user.getIdToken(false).await().token
            ?: error("Could not verify your session. Please sign in again.")
        val baseUrl = BuildConfig.YUNA_API_BASE_URL.trimEnd('/')
        check(baseUrl.startsWith("https://")) { "Yuna API URL is not configured securely." }

        val request = Request.Builder()
            .url("$baseUrl/v1/bff-space")
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
            .get()
            .build()

        val payload = withContext(Dispatchers.IO) {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val message = runCatching { JSONObject(body).optString("error") }.getOrNull()
                    throw IllegalStateException(message?.takeIf { it.isNotBlank() }
                        ?: "BFF Space service unavailable (HTTP ${response.code}).")
                }
                JSONObject(body)
            }
        }

        val userJson = payload.optJSONObject("user")
            ?: error("BFF profile is not available in D1 yet.")
        val currentUser = BondUser(
            id = userJson.optString("id", currentUserId),
            name = userJson.optString("name").ifBlank { "Yuna user" },
            avatarUrl = userJson.optString("avatarUrl")
        )
        val rows = payload.optJSONArray("tags")
        val tags = buildList {
            if (rows != null) for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val type = when (row.optString("tag_type").uppercase()) {
                    "BRO" -> BondType.BRO
                    "BESTIE" -> BondType.BESTIE
                    "CONFIDANT" -> BondType.CONFIDENT
                    "COUPLE" -> BondType.CP
                    else -> continue
                }
                val points = row.optLong("intimacy_points", 0L).coerceAtLeast(0L)
                val startedEpoch = row.optLong("started_at", 0L)
                val started = if (startedEpoch > 0L) Date(startedEpoch * 1000L) else null
                add(BondTag(
                    id = row.optString("tag_id"),
                    userId = row.optString("partner_id"),
                    name = row.optString("partner_name").ifBlank { "Yuna user" },
                    avatarUrl = row.optString("partner_avatar_url"),
                    bondType = type,
                    level = BondThemes.calculateLevelFromPoints(points),
                    intimacyPoints = points,
                    nextLevelPoints = points,
                    startedAt = started?.let { dateFormat.format(it) } ?: "Recently",
                    daysTogether = started?.let {
                        ((System.currentTimeMillis() - it.time).coerceAtLeast(0L) / 86_400_000L).toInt()
                    } ?: 0,
                    isTopLevel = points >= BondThemes.LEVEL_THRESHOLDS.last().minPoints
                ))
            }
        }.sortedWith(
            compareByDescending<BondTag> { it.bondType == BondType.CP }
                .thenByDescending { it.intimacyPoints }
        )

        val coupleBond = tags.firstOrNull { it.bondType == BondType.CP }?.let { tag ->
            com.example.tagsspace.model.ExclusiveBond(
                id = tag.id,
                partnerA = currentUser,
                partnerB = BondUser(
                    id = tag.userId,
                    name = tag.name,
                    avatarUrl = tag.avatarUrl
                ),
                bannerImageUrl = "",
                daysTogether = tag.daysTogether,
                level = tag.level,
                bondType = tag.bondType,
                intimacyPoints = tag.intimacyPoints,
                title = "Couple"
            )
        }

        return BffSpaceData(
            user = currentUser,
            totalBondsCount = tags.size,
            totalCpCount = tags.count { it.bondType == BondType.CP },
            cpBond = coupleBond,
            exclusiveBond = null,
            tags = tags
        )
    }

    private companion object {
        val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    }
}
