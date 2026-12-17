package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.data.firebase.ArtworkProgressDoc
import com.example.data.firebase.PintaNumRepository
import com.example.data.firebase.UserProfileDoc
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject

interface AtelierDataSource {
    fun observeUserProfile(userId: String): Flow<UserProfileDoc?>
    fun observeAllArtworkProgress(userId: String): Flow<Map<String, ArtworkProgressDoc>>
    suspend fun ensureProfileExists(displayName: String): Result<Unit>
    suspend fun saveArtworkProgress(
        artworkId: String,
        filledRegions: Set<Int>,
        totalRegions: Int,
        existingDocExists: Boolean
    ): Result<Unit>

    suspend fun awardCompletionReward(
        profile: UserProfileDoc,
        artworkId: String,
        rewardCoins: Int,
        rewardHints: Int
    ): Result<Boolean>

    suspend fun unlockArtwork(
        profile: UserProfileDoc,
        artworkId: String,
        cost: Int
    ): Result<Unit>

    suspend fun claimDailyReward(
        profile: UserProfileDoc,
        todayKey: String,
        yesterdayKey: String
    ): Result<Pair<Int, Int>>

    suspend fun consumeHint(profile: UserProfileDoc): Result<Unit>
    suspend fun buyHintPack(profile: UserProfileDoc, packSize: Int = 3, cost: Int = 30): Result<Unit>
    suspend fun resetArtworkProgress(artworkId: String): Result<Unit>
}

/**
 * Local data source used exclusively when the user enters Guest Test Mode without signing in.
 * Never touches Firebase Auth or Firestore. When initialized with an Android Context, persists
 * coins, hints, unlocked artworks, and all painting progress asynchronously to SharedPreferences
 * so closing the app or installing an APK update never erases progress.
 */
class LocalGuestAtelierDataSource(
    context: Context? = null
) : AtelierDataSource {

    private val prefs: SharedPreferences? =
        context?.applicationContext?.getSharedPreferences(GUEST_PREFS_NAME, Context.MODE_PRIVATE)

    private val profileFlow = MutableStateFlow<UserProfileDoc?>(loadInitialProfile())
    private val progressFlow = MutableStateFlow<Map<String, ArtworkProgressDoc>>(loadInitialProgress())

    override fun observeUserProfile(userId: String): Flow<UserProfileDoc?> = profileFlow.asStateFlow()

    override fun observeAllArtworkProgress(userId: String): Flow<Map<String, ArtworkProgressDoc>> =
        progressFlow.asStateFlow()

    override suspend fun ensureProfileExists(displayName: String): Result<Unit> = Result.success(Unit)

    override suspend fun saveArtworkProgress(
        artworkId: String,
        filledRegions: Set<Int>,
        totalRegions: Int,
        existingDocExists: Boolean
    ): Result<Unit> {
        val sorted = filledRegions.filter { it in 0 until totalRegions }.sorted().map { it.toLong() }
        val isComplete = sorted.size >= totalRegions
        val doc = ArtworkProgressDoc(
            id = artworkId,
            userId = GUEST_USER_ID,
            artworkId = artworkId,
            filledRegionIds = sorted,
            totalRegions = totalRegions.toLong(),
            status = if (isComplete) {
                ArtworkProgressDoc.STATUS_COMPLETED
            } else {
                ArtworkProgressDoc.STATUS_IN_PROGRESS
            },
            rewardClaimed = isComplete
        )
        progressFlow.update { it + (artworkId to doc) }
        persistArtworkDoc(doc)
        return Result.success(Unit)
    }

    override suspend fun awardCompletionReward(
        profile: UserProfileDoc,
        artworkId: String,
        rewardCoins: Int,
        rewardHints: Int
    ): Result<Boolean> {
        val current = profileFlow.value ?: profile
        val alreadyClaimed = artworkId in current.claimedRewardArtworkIds
        if (alreadyClaimed) {
            val updated = current.copy(completedCount = current.completedCount + 1L)
            profileFlow.value = updated
            persistProfile(updated)
            return Result.success(false)
        }
        val updated = current.copy(
            coins = current.coins + rewardCoins.toLong(),
            hints = current.hints + rewardHints.toLong(),
            completedCount = current.completedCount + 1L,
            claimedRewardArtworkIds = (current.claimedRewardArtworkIds + artworkId).distinct()
        )
        profileFlow.value = updated
        persistProfile(updated)
        return Result.success(true)
    }

    override suspend fun unlockArtwork(
        profile: UserProfileDoc,
        artworkId: String,
        cost: Int
    ): Result<Unit> {
        val current = profileFlow.value ?: profile
        if (current.coins < cost) return Result.failure(IllegalStateException("Moedas insuficientes."))
        val updated = current.copy(
            coins = (current.coins - cost.toLong()).coerceAtLeast(0L),
            unlockedArtworkIds = (current.unlockedArtworkIds + artworkId).distinct()
        )
        profileFlow.value = updated
        persistProfile(updated)
        return Result.success(Unit)
    }

    override suspend fun claimDailyReward(
        profile: UserProfileDoc,
        todayKey: String,
        yesterdayKey: String
    ): Result<Pair<Int, Int>> {
        val current = profileFlow.value ?: profile
        if (current.dailyRewardDate == todayKey) return Result.success(0 to 0)
        val nextStreak = if (current.dailyRewardDate == yesterdayKey) current.streakDays + 1L else 1L
        val bonusCoins = PintaNumRepository.DAILY_BASE_COINS + ((nextStreak.toInt() - 1).coerceIn(0, 6) * 10)
        val bonusHints = PintaNumRepository.DAILY_BONUS_HINTS
        val updated = current.copy(
            coins = current.coins + bonusCoins.toLong(),
            hints = current.hints + bonusHints.toLong(),
            dailyRewardDate = todayKey,
            streakDays = nextStreak
        )
        profileFlow.value = updated
        persistProfile(updated)
        return Result.success(bonusCoins to bonusHints)
    }

    override suspend fun consumeHint(profile: UserProfileDoc): Result<Unit> {
        val current = profileFlow.value ?: profile
        if (current.hints <= 0L) return Result.failure(IllegalStateException("Sem dicas."))
        val updated = current.copy(hints = (current.hints - 1L).coerceAtLeast(0L))
        profileFlow.value = updated
        persistProfile(updated)
        return Result.success(Unit)
    }

    override suspend fun buyHintPack(profile: UserProfileDoc, packSize: Int, cost: Int): Result<Unit> {
        val current = profileFlow.value ?: profile
        if (current.coins < cost) return Result.failure(IllegalStateException("Moedas insuficientes."))
        val updated = current.copy(
            coins = (current.coins - cost.toLong()).coerceAtLeast(0L),
            hints = (current.hints + packSize.toLong()).coerceAtMost(999L)
        )
        profileFlow.value = updated
        persistProfile(updated)
        return Result.success(Unit)
    }

    override suspend fun resetArtworkProgress(artworkId: String): Result<Unit> {
        progressFlow.update { it - artworkId }
        prefs?.edit()?.remove(ARTWORK_KEY_PREFIX + artworkId)?.apply()
        return Result.success(Unit)
    }

    private fun loadInitialProfile(): UserProfileDoc {
        val defaultDoc = UserProfileDoc(
            id = GUEST_USER_ID,
            userId = GUEST_USER_ID,
            displayName = "Modo Teste",
            coins = 200L,
            hints = 8L,
            completedCount = 0L,
            unlockedArtworkIds = emptyList(),
            claimedRewardArtworkIds = emptyList(),
            dailyRewardDate = "",
            streakDays = 0L
        )
        val raw = prefs?.getString(KEY_PROFILE_JSON, null) ?: return defaultDoc
        return runCatching {
            val j = JSONObject(raw)
            UserProfileDoc(
                id = GUEST_USER_ID,
                userId = GUEST_USER_ID,
                displayName = j.optString("displayName", "Modo Teste"),
                coins = j.optLong("coins", 200L),
                hints = j.optLong("hints", 8L),
                completedCount = j.optLong("completedCount", 0L),
                unlockedArtworkIds = j.optJSONArray("unlocked")?.toStringList().orEmpty(),
                claimedRewardArtworkIds = j.optJSONArray("claimed")?.toStringList().orEmpty(),
                dailyRewardDate = j.optString("dailyDate", ""),
                streakDays = j.optLong("streakDays", 0L)
            )
        }.getOrDefault(defaultDoc)
    }

    private fun persistProfile(doc: UserProfileDoc) {
        val store = prefs ?: return
        val j = JSONObject().apply {
            put("displayName", doc.displayName)
            put("coins", doc.coins)
            put("hints", doc.hints)
            put("completedCount", doc.completedCount)
            put("unlocked", JSONArray(doc.unlockedArtworkIds))
            put("claimed", JSONArray(doc.claimedRewardArtworkIds))
            put("dailyDate", doc.dailyRewardDate)
            put("streakDays", doc.streakDays)
        }
        store.edit().putString(KEY_PROFILE_JSON, j.toString()).apply()
    }

    private fun loadInitialProgress(): Map<String, ArtworkProgressDoc> {
        val store = prefs ?: return emptyMap()
        val result = HashMap<String, ArtworkProgressDoc>()
        for ((key, value) in store.all) {
            if (!key.startsWith(ARTWORK_KEY_PREFIX) || value !is String) continue
            val artworkId = key.removePrefix(ARTWORK_KEY_PREFIX)
            runCatching {
                val j = JSONObject(value)
                val fillsRaw = j.optString("fills", "")
                val fills = if (fillsRaw.isBlank()) {
                    emptyList()
                } else {
                    fillsRaw.split(',').mapNotNull { it.toLongOrNull() }
                }
                val doc = ArtworkProgressDoc(
                    id = artworkId,
                    userId = GUEST_USER_ID,
                    artworkId = artworkId,
                    filledRegionIds = fills,
                    totalRegions = j.optLong("total", 1L),
                    status = j.optString("status", ArtworkProgressDoc.STATUS_IN_PROGRESS),
                    rewardClaimed = j.optBoolean("rewardClaimed", false)
                )
                result[artworkId] = doc
            }
        }
        return result
    }

    private fun persistArtworkDoc(doc: ArtworkProgressDoc) {
        val store = prefs ?: return
        val j = JSONObject().apply {
            put("fills", doc.filledRegionIds.joinToString(","))
            put("total", doc.totalRegions)
            put("status", doc.status)
            put("rewardClaimed", doc.rewardClaimed)
        }
        store.edit().putString(ARTWORK_KEY_PREFIX + doc.artworkId, j.toString()).apply()
    }

    private fun JSONArray.toStringList(): List<String> =
        (0 until length()).mapNotNull { optString(it, null) }

    companion object {
        const val GUEST_USER_ID = "local_guest_test"
        private const val GUEST_PREFS_NAME = "pintanum_guest_store"
        private const val KEY_PROFILE_JSON = "guest_profile_json"
        private const val ARTWORK_KEY_PREFIX = "guest_art_"
    }
}
