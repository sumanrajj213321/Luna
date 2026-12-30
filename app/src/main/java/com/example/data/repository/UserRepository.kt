package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.Log
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.FollowEdge
import com.example.data.model.PrivateAccount
import com.example.data.model.RoomCreationLock
import com.example.data.model.UserProfile
import com.example.data.model.VibeCatalogDefaults
import com.example.util.countryOptionForName
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.firestore.snapshots
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

class UserRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }


    private suspend fun ensureWelcomeInbox(uid: String, username: String, avatarUrl: String) {
        val botUid = "VIBEPLAY_OFFICIAL_BOT"
        val botName = "VibePlay Official"
        val conversationId = "bot_${uid}"
        val conversationRef = db.collection("conversations").document(conversationId)
        val messageRef = conversationRef.collection("messages").document("welcome_10_lakh_bonus")
        if (!conversationRef.get().await().exists()) {
            conversationRef.set(mapOf(
                "conversationType" to "DIRECT", "groupName" to "", "groupAvatarUrl" to "",
                "ownerId" to "", "adminIds" to emptyList<String>(),
                "participantIds" to listOf(uid, botUid),
                "participantNames" to mapOf(uid to username, botUid to botName),
                "participantAvatars" to mapOf(uid to avatarUrl, botUid to ""),
                "lastMessage" to "🎉 10 lakh coins welcome bonus credited!",
                "lastSenderId" to botUid, "unreadBy" to listOf(uid),
                "createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp()
            )).await()
        }
        if (!messageRef.get().await().exists()) {
            messageRef.set(mapOf(
                "participantIds" to listOf(uid, botUid), "senderId" to botUid,
                "recipientId" to uid,
                "senderName" to botName, "senderAvatarUrl" to "", "type" to "SYSTEM",
                "text" to "🎉 10 LAKH COINS WELCOME BONUS!\n\nCongratulations! 🥳 VibePlay ki taraf se aapke account mein 10,00,000 bonus coins add kiye gaye hain.\n\n❤️ Enjoy VibePlay, send gifts and have fun!\n\n— Team VibePlay",
                "read" to false, "createdAt" to FieldValue.serverTimestamp()
            )).await()
        }
    }


    suspend fun ensureCurrentUserProfile(user: FirebaseUser): Result<UserProfile> {
        val docPath = "users/${user.uid}"
        var failingOperation = OperationType.GET
        var failingPath = docPath
        return try {
            val userRef = db.collection("users").document(user.uid)
            val snap = userRef.get().await()
            if (!snap.exists()) {
                val safeName = (user.displayName?.takeIf { it.isNotBlank() } ?: "VibeStar")
                    .take(30)
                    .let { if (it.length < 2) "VibeStar" else it }
                val numericCode = (abs(user.uid.hashCode()) % 900000) + 100000
                // Keep the legacy six-digit base stable and append two random digits for an eight-digit public ID.
                val vibeId = "$numericCode${kotlin.random.Random.nextInt(10, 100)}"
                val payload = mapOf(
                    "userId" to user.uid,
                    "vibeId" to vibeId,
                    "username" to safeName,
                    "bio" to "Ready to vibe in voice rooms!",
                    "avatarUrl" to (user.photoUrl?.toString() ?: ""),
                    "coverUrl" to "",
                    "gender" to "UNSPECIFIED",
                    "genderChangeCount" to 0L,
                    "age" to 0L,
                    "dateOfBirth" to "",
                    "location" to "",
                    "profileSetupComplete" to false,
                    "showAge" to false,
                    "showGender" to true,
                    "showOnlineStatus" to true,
                    "online" to true,
                    "level" to 1L,
                    "xp" to 0L,
                    "vipLevel" to 0L,
                    "ownedTitleIds" to emptyList<String>(),
                    "activeTitleId" to "",
                    "ownedFrameIds" to emptyList<String>(),
                    "activeFrameId" to "",
                    "coinBalance" to 1_000_500L,
                    "welcomeBonusGranted" to true,
                    "welcomeBonusGrantedAt" to FieldValue.serverTimestamp(),
                    "totalGiftsReceived" to 0L,
                    "totalGiftsSent" to 0L,
                    "totalGiftCoinsReceived" to 0L,
                    "totalGiftCoinsSent" to 0L,
                    "followersCount" to 0L,
                    "followingCount" to 0L,
                    "accountStatus" to "ACTIVE",
                    "role" to "USER",
                    "lastDailyClaimDay" to "",
                    "hasCreatedRoom" to false,
                    "createdRoomId" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                failingOperation = OperationType.CREATE
                failingPath = docPath
                userRef.set(payload).await()

                val privatePayload = mapOf(
                    "userId" to user.uid,
                    "email" to (user.email ?: ""),
                    "blockedUserIds" to emptyList<String>(),
                    "pinnedConversationIds" to emptyList<String>(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                failingOperation = OperationType.CREATE
                failingPath = "$docPath/private/account"
                userRef.collection("private").document("account").set(privatePayload).await()
            }

            // Welcome inbox setup is deliberately best-effort and must not block profile loading.
            try {
                failingOperation = OperationType.GET
                failingPath = docPath
                val latestProfile = userRef.get().await()
                if (latestProfile.getBoolean("welcomeBonusGranted") == true) {
                    ensureWelcomeInbox(
                        user.uid,
                        user.displayName?.takeIf { it.isNotBlank() } ?: latestProfile.getString("username") ?: "VibeStar",
                        user.photoUrl?.toString() ?: latestProfile.getString("avatarUrl") ?: ""
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.w("VibePlayUserRepository", "Welcome inbox setup failed; continuing profile initialization.", e)
            }

            failingOperation = OperationType.GET
            failingPath = docPath
            val refreshed = userRef.get().await()
                .toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: UserProfile(userId = user.uid, username = user.displayName ?: "VibeStar")
            Result.success(refreshed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, failingOperation, failingPath)
            Result.failure(e)
        }
    }

    suspend fun getUserProfileOnce(userId: String): Result<UserProfile?> {
        val docPath = "users/$userId"
        return try {
            requireUserId()
            val snap = db.collection("users").document(userId).get().await()
            val profile = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    fun observeGiftRankings(): Flow<List<UserProfile>> =
        db.collection("users")
            .whereEqualTo("accountStatus", "ACTIVE")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    suspend fun fetchUserProfileFromServer(userId: String): UserProfile? =
        db.collection("users").document(userId)
            .get(com.google.firebase.firestore.Source.SERVER)
            .await()
            .toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

    fun observeUserProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    private fun presenceClock(): Flow<Long> = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(5_000L)
        }
    }

    fun observeActiveUsers(): Flow<List<UserProfile>> =
        combine(
            db.collection("users")
                .whereEqualTo("accountStatus", "ACTIVE")
                // Explore only renders the first 12 users. Keep a small, recent
                // candidate window instead of downloading every active account
                // to every client. This bounds the initial listener read cost.
                .orderBy("lastSeenAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .limit(50)
                .snapshots(),
            presenceClock()
        ) { snapshot, nowMillis ->
            snapshot.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .map { profile ->
                    val lastSeenMillis = profile.lastSeenAt?.toDate()?.time
                    val fresh = lastSeenMillis != null &&
                        (nowMillis - lastSeenMillis) in -10_000L..35_000L
                    profile.copy(online = profile.online && fresh)
                }
                .sortedByDescending { it.level * 1000L + it.totalGiftsReceived }
        }

    fun observePrivateAccount(userId: String): Flow<PrivateAccount?> =
        db.collection("users").document(userId).collection("private").document("account")
            .snapshots()
            .map { snap ->
                snap.toObject(PrivateAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeRoomCreationLock(userId: String): Flow<RoomCreationLock?> =
        db.collection("room_creation_locks").document(userId)
            .snapshots()
            .map { snap ->
                snap.toObject(RoomCreationLock::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeFollowing(userId: String): Flow<List<FollowEdge>> =
        db.collection("users").document(userId).collection("following")
            .snapshots()
            .map { snap ->
                snap.toObjects(FollowEdge::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeFollowers(userId: String): Flow<List<FollowEdge>> =
        db.collection("users").document(userId).collection("followers")
            .snapshots()
            .map { snap ->
                snap.toObjects(FollowEdge::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    /**
     * Compress selected profile images below Firestore's safe document-field
     * budget. Some high-detail photos remain large even at low JPEG quality,
     * so progressively reduce dimensions instead of aborting the whole profile save.
     */
    private fun compressProfileImage(bitmap: Bitmap, maxBytes: Int): ByteArray {
        var working = bitmap
        var ownsWorking = false
        try {
            while (true) {
                var quality = 84
                var bytes: ByteArray
                do {
                    val output = ByteArrayOutputStream()
                    working.compress(Bitmap.CompressFormat.JPEG, quality, output)
                    bytes = output.toByteArray()
                    quality -= 8
                } while (bytes.size > maxBytes && quality >= 32)

                if (bytes.size <= maxBytes) return bytes

                val nextWidth = (working.width * 0.82f).toInt().coerceAtLeast(1)
                val nextHeight = (working.height * 0.82f).toInt().coerceAtLeast(1)
                if (nextWidth < 320 || nextHeight < 320) {
                    throw IllegalArgumentException("This photo could not be compressed enough. Please choose another photo.")
                }
                val smaller = Bitmap.createScaledBitmap(working, nextWidth, nextHeight, true)
                if (ownsWorking) working.recycle()
                working = smaller
                ownsWorking = true
            }
        } finally {
            if (ownsWorking && !working.isRecycled) working.recycle()
        }
    }

    private suspend fun saveAvatarToFirestore(uid: String, uri: Uri) {
        val resolver = FirebaseApp.getInstance().applicationContext.contentResolver
        val original = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            ?: throw IllegalArgumentException("Could not read the selected profile photo.")
        try {
            val maxSide = 512
            val scale = minOf(1f, maxSide.toFloat() / maxOf(original.width, original.height))
            val resized = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    original,
                    (original.width * scale).toInt().coerceAtLeast(1),
                    (original.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else original
            try {
                val bytes = compressProfileImage(resized, 600 * 1024)
                val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
                db.collection("users").document(uid).collection("avatar").document("image").set(
                    mapOf(
                        "data" to encoded,
                        "contentType" to "image/jpeg",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } finally {
                if (resized !== original) resized.recycle()
            }
        } finally {
            original.recycle()
        }
    }

    private suspend fun saveCoverToFirestore(uid: String, uri: Uri) {
        val resolver = FirebaseApp.getInstance().applicationContext.contentResolver
        val original = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            ?: throw IllegalArgumentException("Could not read the selected cover photo.")
        try {
            val maxSide = 1280
            val scale = minOf(1f, maxSide.toFloat() / maxOf(original.width, original.height))
            val resized = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    original,
                    (original.width * scale).toInt().coerceAtLeast(1),
                    (original.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else original
            try {
                // Keep comfortably below both the Firestore 1 MiB document limit
                // and the matching security-rule string-size limit.
                val bytes = compressProfileImage(resized, 600 * 1024)
                val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
                db.collection("users").document(uid).collection("cover").document("image").set(
                    mapOf(
                        "data" to encoded,
                        "contentType" to "image/jpeg",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } finally {
                if (resized !== original) resized.recycle()
            }
        } finally {
            original.recycle()
        }
    }

    suspend fun updateProfile(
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
        country: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val docPath = "users/$uid"
        return try {
            val currentUid = requireUserId()
            val cleanName = username.trim().take(30)
            require(cleanName.length >= 2) { "Username must be at least 2 characters." }
            require(age == 0L || age in 13L..120L) { "Please enter an exact age between 13 and 120 (or leave blank)." }
            val cleanBio = bio.trim().take(200)
            val cleanTags = profileTags.map { it.trim().replace(Regex("\\s+"), " ").take(24) }
                .filter { it.isNotBlank() }.distinct().take(4)
            val cleanCountry = countryOptionForName(country)?.name.orEmpty()
            require(cleanCountry.isNotBlank()) { "Please select a valid country." }
            val savedAvatarUrl = if (avatarUrl.startsWith("content://") || avatarUrl.startsWith("file://")) {
                saveAvatarToFirestore(currentUid, Uri.parse(avatarUrl))
                "firestore-avatar://$currentUid?updated=${System.currentTimeMillis()}"
            } else {
                avatarUrl
            }
            val savedCoverUrl = if (coverUrl.startsWith("content://") || coverUrl.startsWith("file://")) {
                saveCoverToFirestore(currentUid, Uri.parse(coverUrl))
                "firestore-cover://$currentUid?updated=${System.currentTimeMillis()}"
            } else {
                coverUrl
            }
            val profileRef = db.collection("users").document(currentUid)
            db.runTransaction { transaction ->
                val snapshot = transaction.get(profileRef)
                require(snapshot.exists()) { "Profile not found." }
                val oldGender = snapshot.getString("gender") ?: "UNSPECIFIED"
                val oldCountry = countryOptionForName(snapshot.getString("location").orEmpty())?.name.orEmpty()
                val oldCountryChangedAt = snapshot.getTimestamp("countryLastChangedAt")
                val countryChanged = oldCountry != cleanCountry
                if (countryChanged && oldCountryChangedAt != null) {
                    val unlockAt = oldCountryChangedAt.toDate().time + 30L * 24L * 60L * 60L * 1000L
                    require(System.currentTimeMillis() >= unlockAt) { "You can change your country only once every 30 days." }
                }
                val genderChanges = snapshot.getLong("genderChangeCount") ?: 0L
                require(gender in setOf("UNSPECIFIED", "FEMALE", "MALE", "NON_BINARY")) {
                    "Please select a valid gender."
                }
                require(
                    oldGender == gender ||
                        (oldGender == "UNSPECIFIED" && genderChanges == 0L &&
                            gender in setOf("FEMALE", "MALE", "NON_BINARY"))
                ) {
                    "Gender is permanent after your first selection and cannot be changed."
                }
                val updates = mutableMapOf<String, Any>(
                    "username" to cleanName,
                    "bio" to cleanBio,
                    "profileTags" to cleanTags,
                    "location" to cleanCountry,
                    "avatarUrl" to savedAvatarUrl.take(500),
                    "coverUrl" to savedCoverUrl.take(500),
                    "age" to age,
                    "showAge" to showAge,
                    "showGender" to showGender,
                    "showOnlineStatus" to showOnlineStatus,
                    "genderChangeCount" to if (oldGender == gender) genderChanges else genderChanges + 1L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (showOnlineStatus) updates["online"] = true
                if (countryChanged) updates["countryLastChangedAt"] = FieldValue.serverTimestamp()
                // Always include gender so legacy profiles missing this field can pass profile validation.
                updates["gender"] = gender
                transaction.update(profileRef, updates)
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }


    suspend fun completeProfileSetup(
        username: String,
        gender: String,
        location: String,
        dateOfBirth: String,
        avatarUri: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Please sign in again."))
        val path = "users/$uid"
        return try {
            val name = username.trim().take(30)
            require(name.length in 2..30) { "Please enter a name with at least 2 characters." }
            require(gender in setOf("MALE", "FEMALE", "NON_BINARY")) { "Please select your gender." }
            require(location.trim().isNotBlank() && location.length <= 80) { "Please select your location." }
            val dobFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
            val dobDate = dobFormat.parse(dateOfBirth) ?: throw IllegalArgumentException("Please select a valid date of birth.")
            val todayCalendar = java.util.Calendar.getInstance()
            val dobCalendar = java.util.Calendar.getInstance().apply { time = dobDate }
            require(dobDate.before(Date()) && dobCalendar.get(java.util.Calendar.YEAR) >= todayCalendar.get(java.util.Calendar.YEAR) - 120) { "Please select a valid date of birth." }
            var calculatedAge = todayCalendar.get(java.util.Calendar.YEAR) - dobCalendar.get(java.util.Calendar.YEAR)
            if (todayCalendar.get(java.util.Calendar.DAY_OF_YEAR) < dobCalendar.get(java.util.Calendar.DAY_OF_YEAR)) calculatedAge--
            require(calculatedAge >= 13) { "You must meet the app's minimum age requirement." }
            val profileRef = db.collection("users").document(uid)
            val snap = profileRef.get().await()
            require(snap.exists()) { "Profile not found. Please sign in again." }
            require((snap.getString("dateOfBirth") ?: "").isBlank()) { "Date of birth has already been saved and cannot be changed." }
            val savedAvatar = if (avatarUri.startsWith("content://") || avatarUri.startsWith("file://")) {
                saveAvatarToFirestore(uid, Uri.parse(avatarUri))
                "firestore-avatar://$uid?updated=${System.currentTimeMillis()}"
            } else avatarUri
            val age = calculatedAge.toLong()
            db.runTransaction { tx ->
                val current = tx.get(profileRef)
                require((current.getString("dateOfBirth") ?: "").isBlank()) { "Date of birth has already been saved and cannot be changed." }
                tx.update(profileRef, mapOf(
                    "username" to name,
                    "gender" to gender,
                    "genderChangeCount" to 1L,
                    "location" to location.trim().take(80),
                    "dateOfBirth" to dateOfBirth,
                    "age" to age,
                    "avatarUrl" to savedAvatar.take(500),
                    "profileSetupComplete" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                ))
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setOnlineStatus(online: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val docPath = "users/$uid"
        return try {
            db.collection("users").document(uid).update(
                buildMap {
                    put("online", online)
                    put("updatedAt", FieldValue.serverTimestamp())
                    if (online) put("lastSeenAt", FieldValue.serverTimestamp())
                }
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun loadDailyGiftBag(): Result<List<com.example.tagsspace.ui.components.BagGiftItem>> {
        return try {
            val uid = requireUserId()
            val now = Timestamp.now()
            val snapshot = db.collection("users").document(uid)
                .collection("dailyGiftBag").get().await()
            val items = snapshot.documents.mapNotNull { doc ->
                val expiresAt = doc.getTimestamp("expiresAt") ?: return@mapNotNull null
                if (expiresAt <= now) return@mapNotNull null
                val giftId = doc.getString("giftId") ?: return@mapNotNull null
                val name = doc.getString("giftName") ?: return@mapNotNull null
                val value = doc.getLong("coinValue") ?: return@mapNotNull null
                val remaining = (expiresAt.toDate().time - System.currentTimeMillis()).coerceAtLeast(0L)
                val days = (remaining + 86_399_999L) / 86_400_000L
                com.example.tagsspace.ui.components.BagGiftItem(
                    id = doc.id, giftId = giftId, name = name, coinValue = value,
                    expiresLabel = "$days day(s)"
                )
            }.sortedBy { it.name }
            Result.success(items)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun claimDailyLoginReward(profile: UserProfile): Result<Pair<Int, Long>> {
        val docPath = "users/${profile.userId}"
        return try {
            val uid = requireUserId()
            check(uid == profile.userId) { "You can claim only your own daily reward." }

            // Keep daily rewards on Firebase's free Firestore client path. The old
            // callable required Cloud Build billing/API permissions and returned NOT_FOUND
            // until a paid Cloud Functions deployment was available.
            val ist = java.util.TimeZone.getTimeZone("Asia/Kolkata")
            val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = ist }
            val todayCalendar = java.util.Calendar.getInstance(ist)
            val today = dateFormat.format(todayCalendar.time)
            todayCalendar.add(java.util.Calendar.DAY_OF_YEAR, -1)
            val yesterday = dateFormat.format(todayCalendar.time)

            val userRef = db.collection("users").document(uid)
            var claimedDay = 0
            var claimedCoins = 0L
            // Day 7 randomly awards one of the five highest-value gifts in the
            // daily mystery pool. The gift is an expiring bag item, not coin credit.
            val premiumDailyGifts = listOf(
                Triple("gift_eternal_trinity", "Eternal Trinity", 180_000L),
                Triple("gift_royal_vows", "Royal Vows", 99_999L),
                Triple("gift_ocean_mermaid", "Ocean Mermaid", 70_000L),
                Triple("gift_royal_cruise", "Royal Cruise", 69_999L),
                Triple("gift_royal_romance", "Royal Romance", 55_000L)
            )
            val dailyGiftRef = userRef.collection("dailyGiftBag").document(today)
            db.runTransaction { transaction ->
                val snapshot = transaction.get(userRef)
                check(snapshot.exists()) { "Your profile could not be found. Please reopen the app." }
                check(snapshot.getString("accountStatus") == "ACTIVE") {
                    "This account cannot claim daily rewards."
                }

                val lastClaimDay = snapshot.getString("lastDailyClaimDay").orEmpty()
                check(lastClaimDay != today) { "Today's login reward has already been claimed." }
                val previousStreak = (snapshot.getLong("loginRewardStreakDay") ?: 0L).coerceAtLeast(0L)
                val day = if (lastClaimDay == yesterday) ((previousStreak % 7L) + 1L).toInt() else 1
                val mysteryGift = if (day == 7) premiumDailyGifts.random() else null
                val reward = when (day) {
                    1 -> 40L
                    2 -> 80L
                    3 -> 100L
                    4 -> 150L
                    5 -> 200L
                    6 -> 250L
                    else -> 0L
                }
                val balance = snapshot.getLong("coinBalance") ?: 0L
                check(balance >= 0L && balance <= Long.MAX_VALUE - reward) {
                    "Your coin balance is invalid. Please contact support."
                }

                transaction.update(userRef, mapOf(
                    "coinBalance" to (balance + reward),
                    "lastDailyClaimDay" to today,
                    "lastDailyClaimAt" to FieldValue.serverTimestamp(),
                    "loginRewardStreakDay" to day.toLong(),
                    "loginRewardLastDay" to today,
                    "updatedAt" to FieldValue.serverTimestamp()
                ))
                mysteryGift?.let { gift ->
                    transaction.set(dailyGiftRef, mapOf(
                        "giftId" to gift.first,
                        "giftName" to gift.second,
                        "coinValue" to gift.third,
                        "quantity" to 1L,
                        "source" to "DAILY_LOGIN_DAY_7",
                        "claimDay" to today,
                        "claimedAt" to FieldValue.serverTimestamp(),
                        "expiresAt" to Timestamp(Date(System.currentTimeMillis() + 7L * 24L * 60L * 60L * 1000L))
                    ))
                }
                claimedDay = day
                claimedCoins = reward
                null
            }.await()

            Result.success(claimedDay to claimedCoins)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }


    suspend fun purchaseShopCosmetic(category: String, itemId: String): Result<Unit> {
        val uid = requireUserId()
        val docPath = "users/$uid"
        return try {
            if (category == "CHAT_BUBBLE") {
                val prices = mapOf(
                    "star_witch" to 1500L,
                    "fire_dragon" to 2000L,
                    "neon_diamonds" to 2500L,
                    "cute_chick_kitty" to 1500L,
                    "cyber_mecha" to 2500L,
                    "steampunk_brass" to 2000L
                )
                val price = prices[itemId] ?: throw IllegalArgumentException("Invalid chat bubble item.")
                val profileRef = db.collection("users").document(uid)
                db.runTransaction { transaction ->
                    val snapshot = transaction.get(profileRef)
                    require(snapshot.exists()) { "Profile not found." }
                    val coinBalance = snapshot.getLong("coinBalance") ?: 0L
                    require(coinBalance >= price) { "Not enough coins. Need $price coins." }
                    val owned = (snapshot.get("ownedChatBubbleIds") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                    require(itemId !in owned) { "You already own this chat bubble." }
                    transaction.update(profileRef, mapOf(
                        "coinBalance" to coinBalance - price,
                        "ownedChatBubbleIds" to (owned + itemId),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ))
                    null
                }.await()
                return Result.success(Unit)
            }
            val profileRef = db.collection("users").document(uid)
            db.runTransaction { transaction ->
                val snapshot = transaction.get(profileRef)
                require(snapshot.exists()) { "Profile not found." }
                val coinBalance = snapshot.getLong("coinBalance") ?: 0L
                val now = System.currentTimeMillis()
                val expiryDuration = 3L * 24 * 60 * 60 * 1000
                when (category) {
                    "TITLE" -> {
                        val item = com.example.data.model.VibeShopCatalog.titles.firstOrNull { it.id == itemId }
                            ?: throw IllegalArgumentException("Invalid title item.")
                        val prices = mapOf(
                            "boss" to 1000L, "diamond_duchess" to 2000L,
                            "elite_ruler" to 3000L, "pk_king" to 4000L,
                            "pk_queen" to 5000L, "pure_love" to 6000L,
                            "royal_phantom" to 7000L, "singer" to 8000L,
                            "super_rich" to 9000L, "vibe_master" to 10000L,
                            "vip_member" to 11000L
                        )
                        val price = prices[itemId] ?: throw IllegalArgumentException("Invalid title item.")
                        val expiryMap = (snapshot.get("titleExpiresAt") as? Map<*, *>)
                            ?.entries?.mapNotNull { (key, value) -> (key as? String)?.let { it to value } }?.toMap()
                            ?: emptyMap()
                        val currentExpiry = expiryMap[itemId] as? Timestamp
                        require(currentExpiry == null || currentExpiry.toDate().time <= now) {
                            "You already own this title. It expires first."
                        }
                        require(coinBalance >= price) { "Not enough coins. Need $price coins." }
                        val owned = (snapshot.get("ownedTitleIds") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                        val expiry = Timestamp(Date(now + expiryDuration))
                        transaction.update(profileRef, mapOf(
                            "coinBalance" to coinBalance - price,
                            "ownedTitleIds" to if (itemId in owned) owned else owned + itemId,
                            "titleExpiresAt" to (expiryMap + (itemId to expiry)),
                            "updatedAt" to FieldValue.serverTimestamp()
                        ))
                    }
                    "FRAME" -> {
                        val item = com.example.data.model.VibeShopCatalog.frames.firstOrNull { it.id == itemId }
                            ?: throw IllegalArgumentException("Invalid frame item.")
                        val price = item.coinPrice
                        val expiryMap = (snapshot.get("frameExpiresAt") as? Map<*, *>)
                            ?.entries?.mapNotNull { (key, value) -> (key as? String)?.let { it to value } }?.toMap()
                            ?: emptyMap()
                        val currentExpiry = expiryMap[itemId] as? Timestamp
                        require(currentExpiry == null || currentExpiry.toDate().time <= now) {
                            "You already own this frame. It expires first."
                        }
                        require(coinBalance >= price) { "Not enough coins. Need $price coins." }
                        val owned = (snapshot.get("ownedFrameIds") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                        val expiryMillis = when {
                            itemId.startsWith("uploaded_frame_") || itemId == "purple_music" -> expiryDuration
                            itemId == "new_year_2027" -> 30L * 24 * 60 * 60 * 1000
                            itemId.startsWith("vip_dragon_") || itemId.startsWith("vip_gold_banner_") ->
                                (snapshot.get("vipExpiresAt") as? Timestamp)?.toDate()?.time
                                    ?: throw IllegalArgumentException("An active VIP subscription is required.")
                            else -> 7L * 24 * 60 * 60 * 1000
                        }
                        val expiry = if (itemId.startsWith("vip_dragon_") || itemId.startsWith("vip_gold_banner_"))
                            Timestamp(Date(expiryMillis)) else Timestamp(Date(now + expiryMillis))
                        transaction.update(profileRef, mapOf(
                            "coinBalance" to coinBalance - price,
                            "ownedFrameIds" to if (itemId in owned) owned else owned + itemId,
                            "activeFrameId" to itemId,
                            "frameExpiresAt" to (expiryMap + (itemId to expiry)),
                            "lastFramePurchaseAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        ))
                    }
                    else -> throw IllegalArgumentException("Unsupported shop category.")
                }
                Unit
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun equipShopCosmetic(category: String, itemId: String?): Result<Unit> {
        val uid = requireUserId()
        val docPath = "users/$uid"
        return try {
            val profileRef = db.collection("users").document(uid)
            if (category == "CHAT_BUBBLE") {
                db.runTransaction { transaction ->
                    val snapshot = transaction.get(profileRef)
                    require(snapshot.exists()) { "Profile not found." }
                    val owned = (snapshot.get("ownedChatBubbleIds") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                    val bubbleId = itemId?.takeIf { it.isNotBlank() }.orEmpty()
                    if (bubbleId.isNotEmpty()) {
                        require(com.example.data.model.VibeShopCatalog.chatBubbles.any { it.id == bubbleId }) { "Invalid chat bubble." }
                        require(bubbleId in owned) { "Purchase this chat bubble before wearing it." }
                    }
                    transaction.update(profileRef, mapOf(
                        "activeChatBubbleId" to bubbleId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ))
                }.await()
                return Result.success(Unit)
            }
            if (category == "TITLE") {
                db.runTransaction { transaction ->
                    val snapshot = transaction.get(profileRef)
                    require(snapshot.exists()) { "Profile not found." }
                    val owned = (snapshot.get("ownedTitleIds") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                    val validShopTitleIds = com.example.data.model.VibeShopCatalog.titles.mapTo(hashSetOf()) { it.id }
                    val expiryMap = snapshot.get("titleExpiresAt") as? Map<*, *> ?: emptyMap<Any, Any>()
                    val now = System.currentTimeMillis()
                    // Ignore legacy/removed title IDs so the transaction uses the same
                    // six-slot count shown by the current Titles shop.
                    // Expired or unowned entries must not reserve a slot.
                    // Merge the legacy primary field with the multi-equip list.
                    // Some older profile documents have both fields but an incomplete list.
                    val storedActive = (
                        (snapshot.get("activeTitleIds") as? List<*>)?.filterIsInstance<String>().orEmpty() +
                            listOfNotNull(snapshot.getString("activeTitleId")?.takeIf { it.isNotBlank() })
                        ).filter { it.isNotBlank() }.distinct()
                    val active = storedActive.filter { activeId ->
                        val expiryValue = expiryMap[activeId]
                        val expiryTime = when (expiryValue) {
                            is Timestamp -> expiryValue.toDate().time
                            is Date -> expiryValue.time
                            is Number -> expiryValue.toLong()
                            else -> null
                        }
                        activeId in validShopTitleIds && activeId in owned &&
                            (expiryTime == null || expiryTime > now)
                    }.distinct().toMutableList()
                    val titleId = itemId?.takeIf { it.isNotBlank() }
                    if (titleId == null) {
                        active.clear()
                    } else {
                        require(com.example.data.model.VibeShopCatalog.titles.any { it.id == titleId }) { "Invalid title." }
                        val expiryValue = expiryMap[titleId]
                        val expiryTime = when (expiryValue) {
                            is Timestamp -> expiryValue.toDate().time
                            is Date -> expiryValue.time
                            is Number -> expiryValue.toLong()
                            else -> null
                        }
                        require(titleId in owned && (expiryTime == null || expiryTime > System.currentTimeMillis())) {
                            "Purchase this title before equipping it."
                        }
                        if (titleId in active) active.remove(titleId) else {
                            require(active.size < 6) { "You can equip up to 6 titles." }
                            active.add(titleId)
                        }
                    }
                    transaction.update(profileRef, mapOf(
                        "activeTitleIds" to active.take(6),
                        "activeTitleId" to active.firstOrNull().orEmpty(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ))
                }.await()
                return Result.success(Unit)
            }
            if (category == "BADGE") {
                db.runTransaction { transaction ->
                    val snapshot = transaction.get(profileRef)
                    require(snapshot.exists()) { "Profile not found." }
                    val owned = (snapshot.get("ownedBadgeIds") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                    val active = (snapshot.get("activeBadgeIds") as? List<*>)?.filterIsInstance<String>()?.distinct()?.toMutableList() ?: mutableListOf()
                    val badgeId = itemId?.takeIf { it.isNotBlank() }
                    if (badgeId == null) {
                        active.clear()
                    } else {
                        require(com.example.data.model.VibeShopCatalog.badges.any { it.id == badgeId }) { "Invalid badge." }
                        require(badgeId in owned) { "Purchase this badge before equipping it." }
                        if (badgeId in active) active.remove(badgeId) else {
                            require(active.size < 5) { "You can equip up to 5 badges." }
                            active.add(badgeId)
                        }
                    }
                    transaction.update(profileRef, mapOf(
                        "activeBadgeIds" to active.take(5),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ))
                }.await()
                return Result.success(Unit)
            }
            require(category == "FRAME") { "Unsupported shop category." }
            if (itemId == "super_admin_frame" || itemId == "__unequip_super_admin_frame") {
                val profileRef = db.collection("users").document(uid)
                db.runTransaction { transaction ->
                    val snapshot = transaction.get(profileRef)
                    require(snapshot.exists()) { "Profile not found." }
                    val vibeId = (snapshot.getString("vibeId") ?: "").uppercase().removePrefix("VP-")
                    require(vibeId == "102033") { "Official frame is reserved for the official account." }
                    transaction.update(profileRef, mapOf(
                        "officialFrameEquipped" to (itemId == "super_admin_frame"),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ))
                }.await()
            } else {
                val frameId = itemId?.takeIf { it.isNotBlank() } ?: ""
                val profileRef = db.collection("users").document(uid)
                db.runTransaction { transaction ->
                    val snapshot = transaction.get(profileRef)
                    require(snapshot.exists()) { "Profile not found." }
                    if (frameId == "vip_elite_frame_14") {
                        throw IllegalArgumentException("VIP levels above 10 are no longer available.")
                    } else if (frameId.isNotEmpty()) {
                        val owned = (snapshot.get("ownedFrameIds") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                        val expiryMap = snapshot.get("frameExpiresAt") as? Map<*, *> ?: emptyMap<Any, Any>()
                        val expiry = expiryMap[frameId] as? Timestamp
                        require(frameId in owned && expiry != null && expiry.toDate().time > System.currentTimeMillis()) {
                            "Purchase this frame before equipping it."
                        }
                    }
                    transaction.update(profileRef, mapOf(
                        "activeFrameId" to frameId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ))
                }.await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upgradeVipTier(profile: UserProfile, targetTierLevel: Int): Result<Unit> {
        val docPath = "users/${profile.userId}"
        return try {
            val uid = requireUserId()
            check(uid == profile.userId)
            val tier = VibeCatalogDefaults.vipTiers.firstOrNull { it.level == targetTierLevel }
                ?: throw IllegalArgumentException("Invalid VIP tier")
            val userRef = db.collection("users").document(uid)

            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val storedVip = snap.getLong("vipLevel") ?: profile.vipLevel
                val storedExpiry = snap.getTimestamp("vipExpiresAt")
                val currentVip = if (storedExpiry?.toDate()?.after(java.util.Date()) == true) storedVip else 0L
                val currentCoins = snap.getLong("coinBalance") ?: profile.coinBalance
                require(targetTierLevel > currentVip) { "You already hold this VIP tier or higher." }
                require(currentCoins >= tier.coinPrice) { "Insufficient coins. Need ${tier.coinPrice} coins." }
                tx.update(
                    userRef,
                    mapOf(
                        "coinBalance" to (currentCoins - tier.coinPrice),
                        "vipLevel" to targetTierLevel.toLong(),
                        "vipExpiresAt" to Timestamp(java.util.Date(System.currentTimeMillis() + 30L * 24L * 60L * 60L * 1000L)),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleFollow(
        currentUser: UserProfile,
        targetUser: UserProfile,
        currentlyFollowing: Boolean
    ): Result<Unit> {
        val path = "users/${currentUser.userId}/following/${targetUser.userId}"
        return try {
            val uid = requireUserId()
            check(uid == currentUser.userId && uid != targetUser.userId)
            val myUserRef = db.collection("users").document(uid)
            val targetUserRef = db.collection("users").document(targetUser.userId)
            val myFollowingRef = myUserRef.collection("following").document(targetUser.userId)
            val theirFollowerRef = targetUserRef.collection("followers").document(uid)

            val didFollow = db.runTransaction { tx ->
                val mySnap = tx.get(myUserRef)
                val targetSnap = tx.get(targetUserRef)
                val myFollowingSnap = tx.get(myFollowingRef)
                val theirFollowerSnap = tx.get(theirFollowerRef)

                val myFollowingCount = mySnap.getLong("followingCount") ?: currentUser.followingCount
                val targetFollowersCount = targetSnap.getLong("followersCount") ?: targetUser.followersCount
                val isActuallyFollowing = myFollowingSnap.exists()

                if (isActuallyFollowing || (currentlyFollowing && theirFollowerSnap.exists())) {
                    if (myFollowingSnap.exists()) tx.delete(myFollowingRef)
                    if (theirFollowerSnap.exists()) tx.delete(theirFollowerRef)
                    if (myFollowingSnap.exists()) {
                        tx.update(
                            myUserRef,
                            mapOf(
                                "followingCount" to (myFollowingCount - 1L).coerceAtLeast(0L),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    if (theirFollowerSnap.exists()) {
                        tx.update(
                            targetUserRef,
                            mapOf(
                                "followersCount" to (targetFollowersCount - 1L).coerceAtLeast(0L),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    false
                } else if (!myFollowingSnap.exists()) {
                    tx.set(
                        myFollowingRef,
                        mapOf(
                            "peerId" to targetUser.userId,
                            "peerName" to targetUser.username,
                            "peerAvatarUrl" to targetUser.avatarUrl,
                            "peerGender" to targetUser.gender,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.set(
                        theirFollowerRef,
                        mapOf(
                            "peerId" to uid,
                            "peerName" to currentUser.username,
                            "peerAvatarUrl" to currentUser.avatarUrl,
                            "peerGender" to currentUser.gender,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.update(
                        myUserRef,
                        mapOf(
                            "followingCount" to myFollowingCount + 1L,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    // A stale follower edge can exist without the matching following edge.
                    // Only increment the target counter when this transaction creates that edge.
                    if (!theirFollowerSnap.exists()) {
                        tx.update(
                            targetUserRef,
                            mapOf(
                                "followersCount" to targetFollowersCount + 1L,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    true
                } else {
                    false
                }
            }.await()

            // Notifications are best-effort and must never roll back a successful follow.
            if (didFollow) {
                try {
                    db.collection("notifications").add(
                        mapOf(
                            "recipientId" to targetUser.userId,
                            "senderId" to uid,
                            "senderName" to currentUser.username,
                            "type" to "FOLLOW",
                            "title" to "New Follower",
                            "body" to "${currentUser.username} started following you.",
                            "targetId" to uid,
                            "read" to false,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } catch (_: Exception) {
                    // Follow state is already committed; notification failure is non-fatal.
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun blockOrUnblockUser(targetUserId: String, block: Boolean, currentBlocked: List<String>): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/private/account"
        return try {
            val currentUid = requireUserId()
            val updated = if (block) {
                (currentBlocked + targetUserId).distinct().take(200)
            } else {
                currentBlocked.filter { it != targetUserId }
            }
            val accountRef = db.collection("users").document(currentUid).collection("private").document("account")
            db.runTransaction { tx ->
                val snap = tx.get(accountRef)
                @Suppress("UNCHECKED_CAST")
                val existingPins = (snap.get("pinnedConversationIds") as? List<String>) ?: emptyList()
                val existingEmail = snap.getString("email") ?: (auth.currentUser?.email ?: "")
                tx.set(
                    accountRef,
                    mapOf(
                        "userId" to currentUid,
                        "email" to existingEmail,
                        "blockedUserIds" to updated,
                        "pinnedConversationIds" to existingPins,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
