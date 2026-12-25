package com.example.tagsspace.data

import com.example.tagsspace.model.BffSpaceData
import com.example.tagsspace.model.BondTag
import com.example.tagsspace.model.BondType
import com.example.tagsspace.model.BondUser
import com.example.tagsspace.theme.BondThemes
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Loads the BFF-space view from Yuna's live relationship_tag_pairs and users
 * collections. Deliberately does not use MockTagsData: an empty result stays empty.
 */
class BffSpaceRepository(
    private val firestore: FirebaseFirestore
) {
    suspend fun load(currentUserId: String): BffSpaceData {
        require(currentUserId.isNotBlank()) { "Sign in to view BFF Space." }

        val currentSnapshot = firestore.collection("users")
            .document(currentUserId).get().await()
        val currentUser = currentSnapshot.toBondUser(currentUserId)

        // Keep legacy Couple cards visible while the app migrates to per-tag records.
        val tagSnapshot = firestore.collection("relationship_tag_pairs")
            .whereArrayContains("userIds", currentUserId).get().await()
        val legacySnapshot = firestore.collection("relationship_public_tags")
            .whereArrayContains("userIds", currentUserId).get().await()

        data class TagRecord(val id: String, val ids: List<String>, val type: String, val started: Date?, val points: Long)
        val records = tagSnapshot.documents.mapNotNull { doc ->
            val ids = (doc.get("userIds") as? List<*>)?.filterIsInstance<String>().orEmpty()
            val status = doc.getString("status")?.uppercase()
            if (ids.size != 2 || currentUserId !in ids || status !in setOf("ACTIVE", "ACCEPTED")) null
            else TagRecord(doc.id, ids, doc.getString("tagType")?.uppercase().orEmpty(),
                doc.getTimestamp("createdAt")?.toDate(),
                doc.getLong("intimacyPoints") ?: doc.getLong("familiarityPoints") ?: 0L)
        } + legacySnapshot.documents.mapNotNull { doc ->
            val ids = (doc.get("userIds") as? List<*>)?.filterIsInstance<String>().orEmpty()
            if (ids.size != 2 || currentUserId !in ids) null
            else TagRecord(doc.getString("tagPairId") ?: doc.id, ids,
                doc.getString("tagType")?.uppercase().orEmpty(), doc.getTimestamp("updatedAt")?.toDate(), 0L)
        }
        val uniqueRecords = records.distinctBy { record ->
            record.type + ":" + record.ids.filter { it != currentUserId }.sorted().joinToString(":")
        }
        val tags = uniqueRecords.mapNotNull { record ->
            val partnerId = record.ids.firstOrNull { it != currentUserId } ?: return@mapNotNull null
            val partnerSnapshot = firestore.collection("users").document(partnerId).get().await()
            if (!partnerSnapshot.exists()) return@mapNotNull null
            val partner = partnerSnapshot.toBondUser(partnerId)
            val type = when (record.type) {
                "BRO" -> BondType.BRO
                "BESTIE" -> BondType.BESTIE
                "CONFIDANT" -> BondType.CONFIDENT
                "COUPLE" -> BondType.CP
                else -> return@mapNotNull null
            }
            val points = record.points.coerceAtLeast(0L)
            BondTag(id = record.id, userId = partner.id, name = partner.name, avatarUrl = partner.avatarUrl,
                bondType = type, level = BondThemes.calculateLevelFromPoints(points),
                intimacyPoints = points, nextLevelPoints = points,
                startedAt = record.started?.let { dateFormat.format(it) } ?: "Recently",
                daysTogether = record.started?.let {
                    ((System.currentTimeMillis() - it.time).coerceAtLeast(0L) / 86_400_000L).toInt()
                } ?: 0, isTopLevel = false)
        }.sortedWith(compareByDescending<BondTag> { it.bondType == BondType.CP }.thenByDescending { it.intimacyPoints))
        // The original BFF design has a separate exclusive card. Yuna's current
        // backend stores the relationship as individual accepted tag documents;
        // do not invent a second relationship or fabricate anniversary data here.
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
