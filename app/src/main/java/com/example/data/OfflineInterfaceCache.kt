package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.example.BuildConfig
import com.example.data.artworks.ArtworkCatalog
import com.example.data.firebase.ArtworkProgressDoc
import com.example.data.firebase.UserProfileDoc
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class CachedInterfaceConfig(
    val lastSyncEpochMs: Long = 0L,
    val remoteVersionTag: String = "",
    val featuredTitle: String = "Cinema, Carros & Contos Mágicos",
    val featuredSubtitle: String = "Carros, Clássicos Disney, Super-Heróis, Mundo Bruxo e Pixar",
    val featuredBadge: String = "COLEÇÃO ESPECIAL"
)

/**
 * Persistent offline mirror of the app's interface configuration, user profile,
 * and drawing progress.
 *
 * Whenever internet is available, fresh cloud snapshots and remote interface metadata
 * are synced and saved locally so navigating Explorar, Minhas Obras, and Recompensas
 * works seamlessly offline with zero network dependency.
 */
class OfflineInterfaceCache(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadInterfaceConfig(): CachedInterfaceConfig {
        val raw = prefs.getString(KEY_INTERFACE_CONFIG, null)
        if (raw.isNullOrBlank()) return CachedInterfaceConfig()
        return runCatching {
            val obj = JSONObject(raw)
            CachedInterfaceConfig(
                lastSyncEpochMs = obj.optLong("lastSyncEpochMs", 0L),
                remoteVersionTag = obj.optString("remoteVersionTag", ""),
                featuredTitle = obj.optString("featuredTitle", "Cinema, Carros & Contos Mágicos")
                    .ifBlank { "Cinema, Carros & Contos Mágicos" },
                featuredSubtitle = obj.optString(
                    "featuredSubtitle",
                    "Carros, Clássicos Disney, Super-Heróis, Mundo Bruxo e Pixar"
                ).ifBlank { "Carros, Clássicos Disney, Super-Heróis, Mundo Bruxo e Pixar" },
                featuredBadge = obj.optString("featuredBadge", "COLEÇÃO ESPECIAL")
                    .ifBlank { "COLEÇÃO ESPECIAL" }
            )
        }.getOrDefault(CachedInterfaceConfig())
    }

    fun saveInterfaceConfig(config: CachedInterfaceConfig) {
        val obj = JSONObject().apply {
            put("lastSyncEpochMs", config.lastSyncEpochMs)
            put("remoteVersionTag", config.remoteVersionTag)
            put("featuredTitle", config.featuredTitle)
            put("featuredSubtitle", config.featuredSubtitle)
            put("featuredBadge", config.featuredBadge)
            put("catalogCount", ArtworkCatalog.allArtworks.size)
        }
        prefs.edit().putString(KEY_INTERFACE_CONFIG, obj.toString()).apply()
    }

    fun loadCachedProfile(userId: String): UserProfileDoc? {
        val raw = prefs.getString(profileKey(userId), null) ?: return null
        return runCatching {
            val obj = JSONObject(raw)
            UserProfileDoc(
                id = obj.optString("id", userId),
                userId = obj.optString("userId", userId),
                displayName = obj.optString("displayName", "Artista"),
                coins = obj.optLong("coins", 60L),
                hints = obj.optLong("hints", 5L),
                completedCount = obj.optLong("completedCount", 0L),
                unlockedArtworkIds = obj.optJSONArray("unlockedArtworkIds").toStringList(),
                claimedRewardArtworkIds = obj.optJSONArray("claimedRewardArtworkIds").toStringList(),
                dailyRewardDate = obj.optString("dailyRewardDate", ""),
                streakDays = obj.optLong("streakDays", 0L)
            )
        }.getOrNull()
    }

    fun saveCachedProfile(userId: String, profile: UserProfileDoc) {
        val obj = JSONObject().apply {
            put("id", profile.id)
            put("userId", profile.userId.ifBlank { userId })
            put("displayName", profile.displayName)
            put("coins", profile.coins)
            put("hints", profile.hints)
            put("completedCount", profile.completedCount)
            put("unlockedArtworkIds", JSONArray(profile.unlockedArtworkIds))
            put("claimedRewardArtworkIds", JSONArray(profile.claimedRewardArtworkIds))
            put("dailyRewardDate", profile.dailyRewardDate)
            put("streakDays", profile.streakDays)
        }
        prefs.edit().putString(profileKey(userId), obj.toString()).apply()
    }

    fun loadCachedProgressMap(userId: String): Map<String, ArtworkProgressDoc> {
        val raw = prefs.getString(progressKey(userId), null) ?: return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            val result = LinkedHashMap<String, ArtworkProgressDoc>(root.length())
            val keys = root.keys()
            while (keys.hasNext()) {
                val artId = keys.next()
                val obj = root.optJSONObject(artId) ?: continue
                val filledArr = obj.optJSONArray("filledRegionIds")
                val filledList = ArrayList<Long>(filledArr?.length() ?: 0)
                if (filledArr != null) {
                    for (i in 0 until filledArr.length()) {
                        filledList.add(filledArr.optLong(i))
                    }
                }
                result[artId] = ArtworkProgressDoc(
                    id = artId,
                    userId = userId,
                    artworkId = artId,
                    filledRegionIds = filledList,
                    totalRegions = obj.optLong("totalRegions", 0L),
                    status = obj.optString("status", ArtworkProgressDoc.STATUS_IN_PROGRESS),
                    rewardClaimed = obj.optBoolean("rewardClaimed", false)
                )
            }
            result
        }.getOrDefault(emptyMap())
    }

    fun saveCachedProgressMap(userId: String, progressMap: Map<String, ArtworkProgressDoc>) {
        val root = JSONObject()
        for ((artId, doc) in progressMap) {
            val obj = JSONObject().apply {
                put("filledRegionIds", JSONArray(doc.filledRegionIds))
                put("totalRegions", doc.totalRegions)
                put("status", doc.status)
                put("rewardClaimed", doc.rewardClaimed)
            }
            root.put(artId, obj)
        }
        prefs.edit().putString(progressKey(userId), root.toString()).apply()
    }

    /**
     * When online, checks remote repository metadata (version.json / optional interface_manifest.json)
     * and persists the refreshed interface snapshot locally for seamless offline browsing.
     */
    suspend fun syncOnlineInterfaceIfConnected(repoSlugOverride: String? = null): CachedInterfaceConfig {
        val current = loadInterfaceConfig()
        if (!isCurrentlyOnline(appContext)) return current

        return withContext(Dispatchers.IO) {
            val repo = (repoSlugOverride ?: BuildConfig.GITHUB_REPO).trim()
                .removePrefix("https://github.com/")
                .removeSuffix(".git")
                .trim('/')

            var refreshed = current.copy(lastSyncEpochMs = System.currentTimeMillis())
            if (repo.contains('/')) {
                // Best-effort non-blocking fetch of remote interface_manifest.json or version.json from CDN
                val manifestUrl = "https://github.com/$repo/releases/latest/download/interface_manifest.json"
                val versionUrl = "https://github.com/$repo/releases/latest/download/version.json"
                fetchJsonOrNull(manifestUrl)?.let { obj ->
                    refreshed = refreshed.copy(
                        remoteVersionTag = obj.optString("versionName", refreshed.remoteVersionTag),
                        featuredTitle = obj.optString("featuredTitle", refreshed.featuredTitle)
                            .ifBlank { refreshed.featuredTitle },
                        featuredSubtitle = obj.optString("featuredSubtitle", refreshed.featuredSubtitle)
                            .ifBlank { refreshed.featuredSubtitle },
                        featuredBadge = obj.optString("featuredBadge", refreshed.featuredBadge)
                            .ifBlank { refreshed.featuredBadge }
                    )
                } ?: fetchJsonOrNull(versionUrl)?.let { obj ->
                    val tag = obj.optString("tagName", obj.optString("versionName", ""))
                    if (tag.isNotBlank()) {
                        refreshed = refreshed.copy(remoteVersionTag = tag)
                    }
                }
            }
            saveInterfaceConfig(refreshed)
            refreshed
        }
    }

    private fun fetchJsonOrNull(urlString: String): JSONObject? {
        var conn: HttpURLConnection? = null
        return runCatching {
            conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                connectTimeout = 3500
                readTimeout = 3500
                instanceFollowRedirects = true
                requestMethod = "GET"
                setRequestProperty("Accept", "application/json")
            }
            if (conn?.responseCode in 200..299) {
                val body = conn!!.inputStream.bufferedReader().use { it.readText() }
                if (body.isNotBlank()) JSONObject(body) else null
            } else {
                null
            }
        }.getOrNull().also {
            conn?.disconnect()
        }
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        val list = ArrayList<String>(length())
        for (i in 0 until length()) {
            val v = optString(i)
            if (v.isNotBlank()) list.add(v)
        }
        return list
    }

    private fun profileKey(userId: String) = "offline_profile_$userId"
    private fun progressKey(userId: String) = "offline_progress_$userId"

    companion object {
        private const val PREFS_NAME = "pintanum_offline_interface"
        private const val KEY_INTERFACE_CONFIG = "cached_interface_config"

        fun isCurrentlyOnline(context: Context): Boolean {
            return runCatching {
                val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                    ?: return true
                val net = cm.activeNetwork ?: return false
                val caps = cm.getNetworkCapabilities(net) ?: return false
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            }.getOrDefault(true)
        }

        fun observeIsOnline(context: Context): Flow<Boolean> = callbackFlow {
            val appCtx = context.applicationContext
            trySend(isCurrentlyOnline(appCtx))
            val cm = appCtx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            if (cm == null) {
                awaitClose {}
                return@callbackFlow
            }
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    trySend(true)
                }

                override fun onLost(network: Network) {
                    trySend(isCurrentlyOnline(appCtx))
                }

                override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                    trySend(caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))
                }
            }
            val registered = runCatching {
                cm.registerDefaultNetworkCallback(callback)
                true
            }.getOrDefault(false)

            awaitClose {
                if (registered) {
                    runCatching { cm.unregisterNetworkCallback(callback) }
                }
            }
        }.distinctUntilChanged()
    }
}
