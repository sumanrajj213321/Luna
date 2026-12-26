package com.example.tagsspace.data

import com.example.tagsspace.model.BffSpaceData
import com.example.tagsspace.model.BondTag
import com.example.tagsspace.model.BondType
import com.example.tagsspace.model.BondUser
import com.example.tagsspace.theme.BondThemes
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Loads BFF Space only from Yuna's current per-tag relationship collection.
 * Legacy relationship_public_tags are intentionally not read.
 */
class BffSpaceRepository(
    private val firestore: FirebaseFirestore
) {
    suspend fun load(currentUserId: String): BffSpaceData {
        require(currentUserId.isNotBlank()) { "Sign in to view BFF Space." }
        val authenticatedUid = FirebaseAuth.getInstance().currentUser?.uid
        check(authenticatedUid == currentUserId) {
            "BFF Space identity mismatch. Please sign out and sign in again."
        }

        val currentUser = try {
            firestore.collection("users")
                .document(currentUserId).get().await().toBondUser(currentUserId)
        } catch (error: Exception) {
            throw IllegalStateException(
                "BFF Space could not read your profile: ${error.localizedMessage ?: "permission denied"}",
                error
            )
        }

        val tagSnapshot = try {
            firestore.collection("users").document(currentUserId)
                .collection("relationship_tags")
                .get().await()
        } catch (error: Exception) {
            val firestoreCode = (error as? FirebaseFirestoreException)?.code?.name ?: "UNKNOWN"
            throw IllegalStateException(
                "BFF Space could not read your relationship tags [$firestoreCode]. " +
                    "Signed-in account check passed. ${error.localizedMessage ?: "Permission denied."}",
                error
            )
        }

        val tags = tagSnapshot.documents.mapNotNull { document ->
            val ids = (document.get("userIds") as? List<*>)?.filterIsInstance<String>().orEmpty()
            val status = document.getString("status")?.uppercase()
            if (ids.size != 2 || currentUserId !in ids || status !in setOf("ACTIVE", "ACCEPTED")) {
                return@mapNotNull null
            }
            val partnerId = ids.firstOrNull { it != currentUserId } ?: return@mapNotNull null
            // A stale tag must not blank the whole Relationship screen if the
            // other account is no longer publicly readable (for example, suspended).
            val partner = try {
                val partnerSnapshot = firestore.collection("users").document(partnerId).get().await()
                if (!partnerSnapshot.exists()) return@mapNotNull null
                partnerSnapshot.toBondUser(partnerId)
            } catch (_: Exception) {
                return@mapNotNull null
            }
            val type = when (document.getString("tagType")?.uppercase()) {
                "BRO" -> BondType.BRO
                "BESTIE" -> BondType.BESTIE
                "CONFIDANT" -> BondType.CONFIDENT
                "COUPLE" -> BondType.CP
                else -> return@mapNotNull null
            }
            val points = (document.getLong("intimacyPoints")
                ?: document.getLong("familiarityPoints") ?: 0L).coerceAtLeast(0L)
            val started = (document.getTimestamp("tagStartedAt") ?: document.getTimestamp("createdAt"))?.toDate()
            BondTag(
                id = document.id,
                userId = partner.id,
                name = partner.name,
                avatarUrl = partner.avatarUrl,
                bondType = type,
                level = BondThemes.calculateLevelFromPoints(points),
                intimacyPoints = points,
                nextLevelPoints = points,
                startedAt = started?.let { dateFormat.format(it) } ?: "Recently",
                daysTogether = started?.let {
                    ((System.currentTimeMillis() - it.time).coerceAtLeast(0L) / 86_400_000L).toInt()
                } ?: 0,
                isTopLevel = false
            )
        }.sortedWith(
            compareByDescending<BondTag> { it.bondType == BondType.CP }
                .thenByDescending { it.intimacyPoints }
        )

        return BffSpaceData(
            user = currentUser,
            totalBondsCount = tags.size,
            totalCpCount = tags.count { it.bondType == BondType.CP },
            cpBond = null,
            exclusiveBond = null,
            tags = tags
        )
    }

    private fun com.google.firebase.firestore.DocumentSnapshot.toBondUser(id: String) =
        BondUser(
            id = id,
            name = getString("username")?.takeIf { it.isNotBlank() } ?: "Yuna user",
            avatarUrl = getString("avatarUrl").orEmpty()
        )

    private companion object {
        val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    }
}
