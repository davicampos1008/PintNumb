package com.example.data.firebase

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Artista",
    val coins: Long = 60L,
    val hints: Long = 5L,
    val completedCount: Long = 0L,
    val unlockedArtworkIds: List<String> = emptyList(),
    val claimedRewardArtworkIds: List<String> = emptyList(),
    val dailyRewardDate: String = "",
    val streakDays: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ArtworkProgressDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val artworkId: String = "",
    val filledRegionIds: List<Long> = emptyList(),
    val totalRegions: Long = 1L,
    val status: String = STATUS_IN_PROGRESS,
    val rewardClaimed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val filledSet: Set<Int> by lazy(LazyThreadSafetyMode.NONE) {
        if (filledRegionIds.isEmpty()) {
            emptySet()
        } else {
            HashSet<Int>(filledRegionIds.size * 2).apply {
                for (id in filledRegionIds) add(id.toInt())
            }
        }
    }

    val completed: Boolean
        get() = status == STATUS_COMPLETED

    companion object {
        const val STATUS_IN_PROGRESS = "IN_PROGRESS"
        const val STATUS_COMPLETED = "COMPLETED"
    }
}
