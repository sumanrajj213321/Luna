package com.example.tagsspace.data

import com.example.BuildConfig
import com.example.tagsspace.model.BffSpaceData
import com.example.tagsspace.model.BondTag
import com.example.tagsspace.model.BondType
import com.example.tagsspace.model.BondUser
import com.example.tagsspace.model.GiftItem
import com.example.tagsspace.model.CoinGift
import com.example.data.model.LevelProgression
import com.google.firebase.firestore.FieldValue
import com.example.tagsspace.theme.BondThemes
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import android.net.Uri
import android.content.Context
import org.json.JSONArray
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.MediaType.Companion.toMediaType
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Loads the signed-in user's BFF profile and relationship cards from the
 * authenticated Yuna D1 API. Firestore is deliberately not used for these reads.
 */
data class BffWallet(
    val coinBalance: Long?,
    val ownedRingIds: Set<String>
)
data class CoupleGiftHistory(
    val gifts: List<GiftItem>,
    val blessingTotal: Long,
    val blessingGiftCount: Long
)
data class BffIncomingInvite(
    val inviteId: String,
    val inviterId: String,
    val inviterName: String,
    val inviterAvatarUrl: String,
    val invitedTo: String,
    val tagType: String,
    val ringId: String,
    val proposalMessage: String,
    val status: String,
    val createdAt: Long,
    val familiarityPoints: Long,
    val expiresAt: Long
)

class BffSpaceRepository {
    companion object {
        private data class CachedBffSpace(val data: BffSpaceData, val savedAt: Long)
        private val spaceCache = java.util.concurrent.ConcurrentHashMap<String, CachedBffSpace>()
        private data class CachedPublicTags(val tags: List<BondTag>, val savedAt: Long)
        private val publicTagsCache = java.util.concurrent.ConcurrentHashMap<String, CachedPublicTags>()
        private const val SPACE_CACHE_TTL_MS = 60_000L
        private const val PUBLIC_TAGS_CACHE_TTL_MS = 60_000L
        val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

        fun invalidateSpaceCache(userId: String) {
            if (userId.isNotBlank()) spaceCache.remove(userId)
        }
    }

    private val client = OkHttpClient.Builder()
        .callTimeout(20, TimeUnit.SECONDS)
        .build()

    suspend fun load(currentUserId: String): BffSpaceData {
        require(currentUserId.isNotBlank()) { "Sign in to view BFF Space." }
        spaceCache[currentUserId]?.let { cached ->
            if (System.currentTimeMillis() - cached.savedAt <= SPACE_CACHE_TTL_MS) return cached.data
            spaceCache.remove(currentUserId, cached)
        }
        // Keep Firebase token/profile network work off the Compose main thread as well.
        // Task.await() is suspending, but the underlying SDK may perform connection cleanup
        // when its continuation resumes; isolate the whole preflight on IO.
        val preflight = withContext(Dispatchers.IO) {
            val user = FirebaseAuth.getInstance().currentUser
                ?: error("Your session expired. Please sign in again.")
            check(user.uid == currentUserId) { "BFF Space identity mismatch. Please sign in again." }
            val token = user.getIdToken(false).await().token
                ?: error("Could not verify your session. Please sign in again.")
            val baseUrl = BuildConfig.YUNA_API_BASE_URL.trimEnd('/')
            val profileSnapshot = FirebaseFirestore.getInstance()
                .collection("users").document(currentUserId).get().await()
            Triple(user, token, baseUrl to profileSnapshot)
        }
        val user = preflight.first
        val token = preflight.second
        val baseUrl = preflight.third.first
        val profileSnapshot = preflight.third.second
        val accountStatus = profileSnapshot.getString("accountStatus")
        check(accountStatus.isNullOrBlank() || accountStatus.equals("ACTIVE", ignoreCase = true)) {
            "This account is not active."
        }
        val profileName = profileSnapshot.getString("username")
            ?.takeIf { it.isNotBlank() }
            ?: profileSnapshot.getString("displayName")?.takeIf { it.isNotBlank() }
            ?: user.displayName?.takeIf { it.isNotBlank() }
            ?: "Yuna user"
        val profileAvatar = profileSnapshot.getString("avatarUrl")
            ?.takeIf { it.isNotBlank() }
            ?: user.photoUrl?.toString().orEmpty()
        check(baseUrl.startsWith("https://")) { "Yuna API URL is not configured securely." }

        val syncBody = JSONObject()
            .put("username", profileName)
            .put("avatarUrl", profileAvatar)
            .toString()
        val syncRequest = Request.Builder()
            .url("$baseUrl/v1/bff/profile/sync")
            .header("Authorization", "Bearer $token")
            .header("Content-Type", "application/json")
            .post(syncBody.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()
        withContext(Dispatchers.IO) {
            client.newCall(syncRequest).execute().use { response ->
                if (!response.isSuccessful) {
                    val body = response.body?.string().orEmpty()
                    val message = runCatching { JSONObject(body).optString("error") }.getOrNull()
                    throw IllegalStateException(message?.takeIf { it.isNotBlank() }
                        ?: "Could not sync your BFF profile (HTTP ${response.code}).")
                }
            }
        }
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
            avatarUrl = userJson.optString("avatarUrl"),
            gender = userJson.optString("gender").ifBlank { userJson.optString("sex") }
        )
        val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        val rows = payload.optJSONArray("tags")
        val d1Tags = buildList {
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
                // CP EXP is tracked separately; when older API rows only expose gift coins,
                // apply the agreed 10 coins = 5 CP EXP conversion.
                val cpExp = row.optLong("cp_exp", -1L).takeIf { it >= 0L } ?: (points / 2L)
                val startedEpoch = row.optLong("started_at", 0L)
                val started = if (startedEpoch > 0L) Date(startedEpoch * 1000L) else null
                add(BondTag(
                    id = row.optString("tag_id"),
                    userId = row.optString("partner_id"),
                    name = row.optString("partner_name").ifBlank { "Yuna user" },
                    avatarUrl = row.optString("partner_avatar_url"),
                    bondType = type,
                    level = if (type == BondType.CP) BondThemes.calculateCpLevelFromExp(cpExp)
                        else BondThemes.calculateLevelFromPoints(points),
                    intimacyPoints = points,
                    nextLevelPoints = points,
                    startedAt = started?.let { dateFormat.format(it) } ?: "Recently",
                    daysTogether = started?.let { ((System.currentTimeMillis() - it.time).coerceAtLeast(0L) / 86_400_000L).toInt() } ?: 0,
                    isTopLevel = points >= BondThemes.LEVEL_THRESHOLDS.last().minPoints,
                    ringId = row.optString("ring_id").takeIf { it.isNotBlank() },
                    partnerGender = row.optString("partner_gender").ifBlank { row.optString("gender") }
                ))
            }
        }
        // Relationship cards are D1-authoritative. An empty D1 result stays empty;
        // never silently read the legacy Firestore projection.
        val tags = d1Tags.sortedWith(
            compareByDescending<BondTag> { it.bondType == BondType.CP }
                .thenByDescending { it.intimacyPoints }
        )

        fun toBondCard(tag: BondTag, title: String) =
            com.example.tagsspace.model.ExclusiveBond(
                id = tag.id,
                partnerA = currentUser,
                partnerB = BondUser(
                    id = tag.userId,
                    name = tag.name,
                    avatarUrl = tag.avatarUrl,
                    gender = tag.partnerGender
                ),
                bannerImageUrl = "",
                daysTogether = tag.daysTogether,
                level = tag.level,
                bondType = tag.bondType,
                intimacyPoints = tag.intimacyPoints,
                cpExp = if (tag.bondType == BondType.CP) {
                    val source = rows?.let { array ->
                        (0 until array.length()).asSequence()
                            .mapNotNull { array.optJSONObject(it) }
                            .firstOrNull { it.optString("tag_id") == tag.id }
                    }
                    source?.optLong("cp_exp", -1L)?.takeIf { it >= 0L } ?: (tag.intimacyPoints / 2L)
                } else 0L,
                title = title,
                ringId = tag.ringId
            )

        val coupleBond = tags.firstOrNull { it.bondType == BondType.CP }
            ?.let { toBondCard(it, "Couple") }
        val exclusiveBond = tags.firstOrNull { it.bondType != BondType.CP }
            ?.let { toBondCard(it, it.bondType.label) }

        return BffSpaceData(
            user = currentUser,
            totalBondsCount = tags.size,
            totalCpCount = tags.count { it.bondType == BondType.CP },
            cpBond = coupleBond,
            exclusiveBond = exclusiveBond,
            tags = tags
        ).also { loaded -> spaceCache[currentUserId] = CachedBffSpace(loaded, System.currentTimeMillis()) }
    }


    /** Public read for another user's profile. The API authenticates the viewer and
     * returns only active public relationship cards for the requested profile. */
    fun readCachedPublicTags(context: Context, viewerId: String, profileUserId: String): List<BondTag> {
        if (viewerId.isBlank() || profileUserId.isBlank()) return emptyList()
        val key = "public_relationship_tags_${viewerId}_${profileUserId}"
        val raw = context.applicationContext.getSharedPreferences("yuna_relationship_cache", Context.MODE_PRIVATE)
            .getString(key, null) ?: return emptyList()
        return runCatching {
            val rows = JSONArray(raw)
            buildList {
                for (index in 0 until rows.length()) {
                    val row = rows.optJSONObject(index) ?: continue
                    val type = when (row.optString("type")) {
                        "CP" -> BondType.CP
                        "BRO" -> BondType.BRO
                        "BESTIE" -> BondType.BESTIE
                        "CONFIDENT" -> BondType.CONFIDENT
                        else -> continue
                    }
                    add(BondTag(
                        id = row.optString("id"), userId = row.optString("userId"),
                        name = row.optString("name"), avatarUrl = row.optString("avatarUrl"),
                        bondType = type, level = row.optInt("level", 1),
                        intimacyPoints = row.optLong("points", 0L), nextLevelPoints = row.optLong("points", 0L),
                        startedAt = row.optString("startedAt", "Recently"), daysTogether = row.optInt("daysTogether", 0),
                        isTopLevel = row.optBoolean("isTopLevel", false),
                        ringId = row.optString("ringId").takeIf { it.isNotBlank() }
                    ))
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveCachedPublicTags(context: Context, viewerId: String, profileUserId: String, tags: List<BondTag>) {
        if (viewerId.isBlank() || profileUserId.isBlank()) return
        val cacheKey = "$viewerId:$profileUserId"
        publicTagsCache[cacheKey] = CachedPublicTags(tags, System.currentTimeMillis())
        val rows = JSONArray()
        tags.forEach { tag ->
            rows.put(JSONObject()
                .put("id", tag.id).put("userId", tag.userId).put("name", tag.name)
                .put("avatarUrl", tag.avatarUrl).put("type", tag.bondType.name)
                .put("level", tag.level).put("points", tag.intimacyPoints)
                .put("startedAt", tag.startedAt).put("daysTogether", tag.daysTogether)
                .put("isTopLevel", tag.isTopLevel).put("ringId", tag.ringId ?: ""))
        }
        context.applicationContext.getSharedPreferences("yuna_relationship_cache", Context.MODE_PRIVATE)
            .edit().putString("public_relationship_tags_${viewerId}_${profileUserId}", rows.toString()).apply()
    }

    suspend fun loadPublicTags(context: Context, viewerId: String, profileUserId: String, forceRefresh: Boolean = false): List<BondTag> {
        require(viewerId.isNotBlank() && profileUserId.isNotBlank()) { "Profile is unavailable." }
        val cacheKey = "$viewerId:$profileUserId"
        if (!forceRefresh) publicTagsCache[cacheKey]?.let { cached ->
            if (System.currentTimeMillis() - cached.savedAt <= PUBLIC_TAGS_CACHE_TTL_MS) return cached.tags
            publicTagsCache.remove(cacheKey, cached)
        }
        val user = FirebaseAuth.getInstance().currentUser
            ?: error("Your session expired. Please sign in again.")
        check(user.uid == viewerId) { "Profile identity mismatch. Please sign in again." }
        val token = user.getIdToken(false).await().token
            ?: error("Could not verify your session. Please sign in again.")
        val request = Request.Builder()
            .url(BuildConfig.YUNA_API_BASE_URL.trimEnd('/') + "/v1/bff-space?userId=" + java.net.URLEncoder.encode(profileUserId, "UTF-8"))
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
            .get().build()
        val payload = withContext(Dispatchers.IO) {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val message = runCatching { JSONObject(body).optString("error") }.getOrNull()
                    throw IllegalStateException(message?.takeIf { it.isNotBlank() }
                        ?: "Public relationship cards are unavailable (HTTP ${response.code}).")
                }
                JSONObject(body)
            }
        }
        val rows = payload.optJSONArray("tags") ?: JSONArray()
        val loadedTags = buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val type = when (row.optString("tag_type").uppercase()) {
                    "COUPLE" -> BondType.CP
                    "BRO" -> BondType.BRO
                    "BESTIE" -> BondType.BESTIE
                    "CONFIDANT" -> BondType.CONFIDENT
                    else -> continue
                }
                val points = row.optLong("intimacy_points", 0L).coerceAtLeast(0L)
                val cpExp = row.optLong("cp_exp", -1L).takeIf { it >= 0L } ?: (points / 2L)
                val startedEpoch = row.optLong("started_at", 0L)
                val started = if (startedEpoch > 0L) Date(startedEpoch * 1000L) else null
                add(BondTag(
                    id = row.optString("tag_id"),
                    userId = row.optString("partner_id"),
                    name = row.optString("partner_name").ifBlank { "Yuna user" },
                    avatarUrl = row.optString("partner_avatar_url"),
                    bondType = type,
                    level = if (type == BondType.CP) BondThemes.calculateCpLevelFromExp(cpExp)
                        else BondThemes.calculateLevelFromPoints(points),
                    intimacyPoints = points,
                    nextLevelPoints = points,
                    startedAt = started?.let { dateFormat.format(it) } ?: "Recently",
                    daysTogether = started?.let { ((System.currentTimeMillis() - it.time).coerceAtLeast(0L) / 86_400_000L).toInt() } ?: 0,
                    isTopLevel = points >= BondThemes.LEVEL_THRESHOLDS.last().minPoints,
                    ringId = row.optString("ring_id").takeIf { it.isNotBlank() }
                ))
            }
        }
        saveCachedPublicTags(context, viewerId, profileUserId, loadedTags)
        return loadedTags
    }

    suspend fun loadIncomingInvites(currentUserId: String): List<BffIncomingInvite> {
        val user = FirebaseAuth.getInstance().currentUser
            ?: error("Your session expired. Please sign in again.")
        check(user.uid == currentUserId) { "Invitation identity mismatch." }
        val token = user.getIdToken(false).await().token
            ?: error("Could not verify your session.")
        val request = Request.Builder()
            .url(BuildConfig.YUNA_API_BASE_URL.trimEnd('/') + "/v1/bff/invites")
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
            .get().build()
        val payload = withContext(Dispatchers.IO) {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val message = runCatching { JSONObject(body).optString("error") }.getOrNull()
                    throw IllegalStateException(message?.takeIf { it.isNotBlank() } ?: "Invitations unavailable (HTTP ${response.code}).")
                }
                JSONObject(body)
            }
        }
        val rows = payload.optJSONArray("invites")
        return buildList {
            if (rows != null) for (i in 0 until rows.length()) {
                val row = rows.optJSONObject(i) ?: continue
                val id = row.optString("invite_id")
                if (id.isBlank()) continue
                add(BffIncomingInvite(
                    inviteId = id,
                    inviterId = row.optString("inviter_id"),
                    inviterName = row.optString("inviter_name").ifBlank { "Friend" },
                    inviterAvatarUrl = "",
                    invitedTo = row.optString("invited_to"),
                    tagType = row.optString("tag_type").uppercase(),
                    ringId = row.optString("ring_id"),
                    proposalMessage = row.optString("proposal_message"),
                    status = row.optString("status", "PENDING").uppercase(),
                    createdAt = row.optLong("created_at", 0L),
                    familiarityPoints = row.optLong("familiarity_points", 0L).coerceAtLeast(0L),
                    expiresAt = row.optLong("expires_at", 0L)
                ))
            }
        }
    }

    suspend fun respondToIncomingInvite(currentUserId: String, inviteId: String, accept: Boolean) {
        invalidateSpaceCache(currentUserId)
        val user = FirebaseAuth.getInstance().currentUser
            ?: error("Your session expired. Please sign in again.")
        check(user.uid == currentUserId) { "Invitation identity mismatch." }
        val token = user.getIdToken(false).await().token
            ?: error("Could not verify your session.")
        val body = JSONObject()
            .put("inviteId", inviteId)
            .put("decision", if (accept) "ACCEPT" else "REJECT")
            .toString()
        val request = Request.Builder()
            .url(BuildConfig.YUNA_API_BASE_URL.trimEnd('/') + "/v1/bff/invites/respond")
            .header("Authorization", "Bearer $token")
            .header("Content-Type", "application/json")
            .post(body.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()
        withContext(Dispatchers.IO) {
            client.newCall(request).execute().use { response ->
                val responseBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val message = runCatching { JSONObject(responseBody).optString("error") }.getOrNull()
                    throw IllegalStateException(message?.takeIf { it.isNotBlank() } ?: "Could not respond to invitation (HTTP ${response.code}).")
                }
            }
        }
    }

    suspend fun loadWallet(currentUserId: String): BffWallet {
        val user = FirebaseAuth.getInstance().currentUser
            ?: error("Your session expired. Please sign in again.")
        check(user.uid == currentUserId) { "BFF wallet identity mismatch." }
        val token = user.getIdToken(false).await().token
            ?: error("Could not verify your session.")
        val request = Request.Builder()
            .url(BuildConfig.YUNA_API_BASE_URL.trimEnd('/') + "/v1/bff/wallet")
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
            .get().build()
        val payload = withContext(Dispatchers.IO) {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val message = runCatching { JSONObject(body).optString("error") }.getOrNull()
                    throw IllegalStateException(message?.takeIf { it.isNotBlank() } ?: "BFF wallet unavailable (HTTP ${response.code}).")
                }
                JSONObject(body)
            }
        }
        // Keep the server's exact integer string intact until the checked Long conversion.
        // Never use optLong here: JSONObject would silently round a large numeric token.
        val balance = if (payload.isNull("coinBalance")) null else
            payload.optString("coinBalance").toLongOrNull()?.coerceAtLeast(0L)
                ?: error("The Yuna wallet balance is outside the supported app range. No coins were changed.")
        val ringArray = payload.optJSONArray("rings")
        val ringIds = buildSet { if (ringArray != null) for (i in 0 until ringArray.length()) ringArray.optString(i).takeIf { it.isNotBlank() }?.let(::add) }
        return BffWallet(balance, ringIds)
    }

    suspend fun breakRelationship(currentUserId: String, partnerId: String): String {
        invalidateSpaceCache(currentUserId)
        val user = FirebaseAuth.getInstance().currentUser ?: error("Please sign in again.")
        check(user.uid == currentUserId && partnerId.isNotBlank() && partnerId != currentUserId) {
            "Invalid relationship participant."
        }
        val token = user.getIdToken(false).await().token ?: error("Could not verify your session.")
        val request = Request.Builder()
            .url(BuildConfig.YUNA_API_BASE_URL.trimEnd('/') + "/v1/bff/relationship/break")
            .header("Authorization", "Bearer $token")
            .header("Content-Type", "application/json")
            .post(JSONObject().put("partnerId", partnerId).toString()
                .toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()
        return withContext(Dispatchers.IO) {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                val payload = runCatching { JSONObject(body) }.getOrNull()
                if (!response.isSuccessful) throw IllegalStateException(
                    payload?.optString("error")?.takeIf { it.isNotBlank() }
                        ?: "Could not end this relationship (HTTP ${response.code})."
                )
                payload?.optString("message").orEmpty()
            }
        }
    }

    suspend fun sendCoupleGift(currentUserId: String, partnerId: String, partnerName: String, gift: CoinGift) {
        invalidateSpaceCache(currentUserId)
        val user = FirebaseAuth.getInstance().currentUser ?: error("Please sign in again.")
        check(user.uid == currentUserId) { "Couple blessing identity mismatch." }
        require(gift.id.isNotBlank() && gift.id.length <= 160 && gift.coinCost > 0L) { "Invalid gift selection." }
        val token = user.getIdToken(false).await().token ?: error("Could not verify your session.")
        val payload = JSONObject()
            .put("giftId", "couple_" + java.util.UUID.randomUUID().toString())
            .put("giftName", gift.name.take(60))
            .put("coinCost", gift.coinCost)
            .put("giftImageUrl", gift.imageUrl)
        val request = Request.Builder()
            .url(BuildConfig.YUNA_API_BASE_URL.trimEnd('/') + "/v1/bff/couple-gifts")
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()
        withContext(Dispatchers.IO) {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val message = runCatching { JSONObject(body).optString("error") }.getOrNull()
                    throw IllegalStateException(message?.takeIf { it.isNotBlank() }
                        ?: "Couple blessing gift could not be sent (HTTP ${response.code}).")
                }
            }
        }
    }

    suspend fun sendCoupleBagGift(currentUserId: String, itemId: String) {
        invalidateSpaceCache(currentUserId)
        val user = FirebaseAuth.getInstance().currentUser ?: error("Please sign in again.")
        check(user.uid == currentUserId) { "Couple blessing identity mismatch." }
        require(itemId.isNotBlank() && itemId.length <= 180) { "Invalid Bag item." }
        val token = user.getIdToken(false).await().token ?: error("Could not verify your session.")
        val payload = JSONObject().put("itemId", itemId)
        val request = Request.Builder()
            .url(BuildConfig.YUNA_API_BASE_URL.trimEnd('/') + "/v1/bff/couple-gifts/bag")
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()
        withContext(Dispatchers.IO) {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val message = runCatching { JSONObject(body).optString("error") }.getOrNull()
                    throw IllegalStateException(message?.takeIf { it.isNotBlank() }
                        ?: "Bag gift could not be sent (HTTP ${response.code}).")
                }
            }
        }
    }

    suspend fun loadRecentCoupleGifts(currentUserId: String): CoupleGiftHistory {
        val user = FirebaseAuth.getInstance().currentUser
            ?: error("Your session expired. Please sign in again.")
        check(user.uid == currentUserId) { "BFF gift identity mismatch." }
        val token = user.getIdToken(false).await().token
            ?: error("Could not verify your session.")
        val request = Request.Builder()
            .url(BuildConfig.YUNA_API_BASE_URL.trimEnd('/') + "/v1/bff/couple-gifts")
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
            .get().build()
        val payload = withContext(Dispatchers.IO) {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val message = runCatching { JSONObject(body).optString("error") }.getOrNull()
                    throw IllegalStateException(message?.takeIf { it.isNotBlank() }
                        ?: "Couple gifts unavailable (HTTP ${response.code}).")
                }
                JSONObject(body)
            }
        }
        val rows = payload.optJSONArray("gifts")
        val gifts = buildList {
            if (rows != null) for (i in 0 until rows.length()) {
                val row = rows.optJSONObject(i) ?: continue
                val coins = row.optLong("coin_cost", 0L).coerceAtLeast(0L)
                val epoch = row.optLong("processed_at", 0L)
                val sentAt = if (epoch > 0L) dateFormat.format(Date(epoch * 1000L)) else "Recently"
                add(GiftItem(
                    id = row.optString("gift_id"),
                    senderName = row.optString("sender_name").ifBlank { "Yuna user" },
                    senderAvatar = row.optString("sender_avatar_url"),
                    giftName = row.optString("gift_name").ifBlank { "Gift" },
                    senderId = row.optString("sender_id"),
                    giftImageUrl = row.optString("gift_image_url"),
                    sentAt = sentAt,
                    giftValue = coins
                ))
            }
        }
        return CoupleGiftHistory(
            gifts = gifts,
            blessingTotal = payload.optLong("blessingTotal", 0L).coerceAtLeast(0L),
            blessingGiftCount = payload.optLong("blessingGiftCount", 0L).coerceAtLeast(0L)
        )
    }

    suspend fun loadCoupleCover(currentUserId: String): String {
        val user = FirebaseAuth.getInstance().currentUser ?: error("Please sign in again.")
        check(user.uid == currentUserId) { "Couple cover identity mismatch." }
        val token = user.getIdToken(false).await().token ?: error("Could not verify your session.")
        val request = Request.Builder()
            .url(BuildConfig.YUNA_API_BASE_URL.trimEnd('/') + "/v1/bff/couple-cover")
            .header("Authorization", "Bearer $token").get().build()
        return withContext(Dispatchers.IO) {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) throw IllegalStateException(
                    runCatching { JSONObject(body).optString("error") }.getOrNull()
                        ?.takeIf { it.isNotBlank() } ?: "Could not load Couple Home cover."
                )
                JSONObject(body).optString("coverImageUrl")
            }
        }
    }

    suspend fun equipCoupleRing(currentUserId: String, coupleId: String, ringId: String) {
        val user = FirebaseAuth.getInstance().currentUser ?: error("Please sign in again.")
        check(user.uid == currentUserId) { "Couple ring identity mismatch." }
        require(coupleId.isNotBlank() && ringId.isNotBlank()) { "Invalid ring selection." }
        val token = user.getIdToken(false).await().token ?: error("Could not verify your session.")
        val body = JSONObject().put("coupleId", coupleId).put("ringId", ringId).toString()
        val request = Request.Builder()
            .url(BuildConfig.YUNA_API_BASE_URL.trimEnd('/') + "/v1/bff/rings/equip")
            .header("Authorization", "Bearer $token")
            .header("Content-Type", "application/json")
            .post(body.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()
        withContext(Dispatchers.IO) {
            client.newCall(request).execute().use { response ->
                val responseBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val message = runCatching { JSONObject(responseBody).optString("error") }.getOrNull()
                    throw IllegalStateException(message?.takeIf { it.isNotBlank() }
                        ?: "Could not equip this couple ring (HTTP ${response.code}).")
                }
            }
        }
        invalidateSpaceCache(currentUserId)
    }

    suspend fun uploadAndSaveCoupleCover(currentUserId: String, coupleId: String, imageUri: Uri): String {
        val user = FirebaseAuth.getInstance().currentUser ?: error("Please sign in again.")
        check(user.uid == currentUserId) { "Couple cover identity mismatch." }
        val safePair = coupleId.replace(Regex("[^A-Za-z0-9_-]"), "_")
        // Use the bucket configured by google-services.json instead of a hard-coded
        // bucket URL, and a unique object name so old cached/deleted cover objects
        // cannot leave a stale download token behind.
        val storage = FirebaseStorage.getInstance("gs://vibeplay-anshu.firebasestorage.app")
        val objectName = "couple_${safePair}_${java.util.UUID.randomUUID()}.jpg"
        val fileRef = storage.reference.child("profile-covers/$currentUserId/$objectName")
        val contentType = "image/jpeg"
        val uploadMetadata = com.google.firebase.storage.StorageMetadata.Builder()
            .setContentType(contentType)
            .build()
        val uploadSnapshot = fileRef.putFile(imageUri, uploadMetadata).await()
        check(uploadSnapshot.metadata != null) { "Cover upload did not complete." }
        val downloadUrl = fileRef.downloadUrl.await().toString()
        check(downloadUrl.startsWith("https://")) { "Firebase Storage returned an invalid cover URL." }
        val token = user.getIdToken(false).await().token ?: error("Could not verify your session.")
        val body = JSONObject().put("coverImageUrl", downloadUrl).toString()
        val request = Request.Builder()
            .url(BuildConfig.YUNA_API_BASE_URL.trimEnd('/') + "/v1/bff/couple-cover")
            .header("Authorization", "Bearer $token")
            .header("Content-Type", "application/json")
            .put(body.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()
        withContext(Dispatchers.IO) {
            client.newCall(request).execute().use { response ->
                val responseBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) throw IllegalStateException(
                    runCatching { JSONObject(responseBody).optString("error") }.getOrNull()
                        ?.takeIf { it.isNotBlank() } ?: "Could not save Couple Home cover."
                )
            }
        }
        return downloadUrl
    }

}