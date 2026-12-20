package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import com.example.data.artworks.ArtworkCatalog
import com.example.data.artworks.PbnAssetLoader
import com.example.model.Artwork
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

sealed interface OfflinePackState {
    data object NotDownloaded : OfflinePackState
    data class Downloading(val progress: Float) : OfflinePackState
    data class Downloaded(val sizeBytes: Long) : OfflinePackState
}

/**
 * Manages per-drawing offline packs stored persistently inside `filesDir/offline_artworks/<id>/`.
 *
 * Once downloaded & saved:
 * - `geometry.pbn` (vector color regions + palette)
 * - `artwork.img` (1024x1024 Full-HD artwork)
 * - `pack.meta` (integrity marker)
 * The drawing opens and plays 100% offline with zero network dependency.
 */
class OfflineArtworkManager(context: Context) {

    private val appContext = context.applicationContext
    private val downloadMutex = Mutex()
    private val _packStates = MutableStateFlow<Map<String, OfflinePackState>>(emptyMap())
    val packStates: StateFlow<Map<String, OfflinePackState>> = _packStates.asStateFlow()

    private fun isCurrentVersionPackOnDisk(artworkId: String): Boolean {
        val dir = PbnAssetLoader.offlinePackDir(appContext, artworkId)
        val pbn = PbnAssetLoader.offlinePbnFile(appContext, artworkId)
        val img = PbnAssetLoader.offlineArtworkFile(appContext, artworkId)
        val meta = File(dir, META_FILE)
        if (!meta.isFile || !pbn.isFile || pbn.length() <= 16L || !img.isFile || img.length() <= 1024L) {
            return false
        }
        val packVersion = runCatching {
            JSONObject(meta.readText()).optInt("packVersion", 1)
        }.getOrDefault(1)
        return packVersion >= PACK_FORMAT_VERSION
    }

    suspend fun scanExistingOfflinePacks(preExistingStartedIds: Collection<String> = emptySet()) {
        withContext(Dispatchers.IO) {
            val found = HashMap<String, OfflinePackState>()
            for (art in ArtworkCatalog.allArtworks) {
                if (isCurrentVersionPackOnDisk(art.id)) {
                    val pbn = PbnAssetLoader.offlinePbnFile(appContext, art.id)
                    val img = PbnAssetLoader.offlineArtworkFile(appContext, art.id)
                    found[art.id] = OfflinePackState.Downloaded(pbn.length() + img.length())
                }
            }
            if (found.isNotEmpty()) {
                _packStates.update { cur -> cur + found }
            }
            // Auto-materialize or upgrade any artwork the user already started so offline saves stay fresh & color-pure
            for (artId in preExistingStartedIds) {
                if (!isCurrentVersionPackOnDisk(artId)) {
                    ArtworkCatalog.getById(artId)?.let { art ->
                        runCatching { materializePackToDisk(art, emitProgress = false) }
                    }
                }
            }
        }
    }

    fun isDownloaded(artworkId: String): Boolean {
        val inState = _packStates.value[artworkId] is OfflinePackState.Downloaded
        if (inState) return true
        return isCurrentVersionPackOnDisk(artworkId)
    }

    /**
     * Downloads/saves an artwork pack into local offline storage (`filesDir/offline_artworks/<id>/`)
     * and pre-warms its geometry & Full-HD bitmap so opening it works 100% offline.
     */
    suspend fun ensureDownloadedAndPrewarmed(artwork: Artwork): Result<Unit> = downloadMutex.withLock {
        if (isDownloaded(artwork.id)) {
            withContext(Dispatchers.IO) {
                PbnAssetLoader.prewarmArtwork(appContext, artwork.id, artwork.drawableResId)
            }
            return@withLock Result.success(Unit)
        }
        return@withLock runCatching {
            materializePackToDisk(artwork, emitProgress = true)
            PbnAssetLoader.prewarmArtwork(appContext, artwork.id, artwork.drawableResId)
        }.onFailure {
            _packStates.update { cur -> cur - artwork.id }
        }
    }

    private suspend fun materializePackToDisk(artwork: Artwork, emitProgress: Boolean) {
        withContext(Dispatchers.IO) {
            if (emitProgress) {
                _packStates.update { it + (artwork.id to OfflinePackState.Downloading(0.15f)) }
            }
            val dir = PbnAssetLoader.offlinePackDir(appContext, artwork.id)
            if (!dir.exists()) dir.mkdirs()

            // 1. Copy & verify PBN geometry file atomically
            val pbnDest = PbnAssetLoader.offlinePbnFile(appContext, artwork.id)
            val pbnTmp = File(dir, "geometry.pbn.tmp")
            openBundledPbnStream(artwork.id).use { input ->
                FileOutputStream(pbnTmp).use { out ->
                    input.copyTo(out, bufferSize = 16384)
                }
            }
            if (pbnTmp.length() < 16L) {
                throw IllegalStateException("Arquivo de geometria inválido para ${artwork.id}")
            }
            if (pbnDest.exists()) pbnDest.delete()
            if (!pbnTmp.renameTo(pbnDest)) {
                pbnTmp.copyTo(pbnDest, overwrite = true)
                pbnTmp.delete()
            }

            if (emitProgress) {
                _packStates.update { it + (artwork.id to OfflinePackState.Downloading(0.55f)) }
                delay(65L)
            }

            // 2. Persist Full-HD illustration directly into offline pack folder (zero-loss raw stream copy; Bitmap fallback)
            val imgDest = PbnAssetLoader.offlineArtworkFile(appContext, artwork.id)
            val imgTmp = File(dir, "artwork.img.tmp")
            val copiedRaw = runCatching {
                appContext.resources.openRawResource(artwork.drawableResId).use { input ->
                    FileOutputStream(imgTmp).use { out ->
                        input.copyTo(out, bufferSize = 32768)
                    }
                }
                imgTmp.length() >= 1024L
            }.getOrDefault(false)

            if (!copiedRaw) {
                val opts = BitmapFactory.Options().apply {
                    inScaled = false
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val bmp = BitmapFactory.decodeResource(appContext.resources, artwork.drawableResId, opts)
                    ?: throw IllegalStateException("Falha ao baixar ilustração Full HD (${artwork.id})")
                try {
                    FileOutputStream(imgTmp).use { out ->
                        val ok = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            bmp.compress(Bitmap.CompressFormat.WEBP_LOSSY, 92, out)
                        } else {
                            @Suppress("DEPRECATION")
                            bmp.compress(Bitmap.CompressFormat.WEBP, 92, out)
                        }
                        if (!ok) {
                            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                        }
                    }
                } finally {
                    bmp.recycle()
                }
            }
            if (imgDest.exists()) imgDest.delete()
            if (!imgTmp.renameTo(imgDest)) {
                imgTmp.copyTo(imgDest, overwrite = true)
                imgTmp.delete()
            }

            if (emitProgress) {
                _packStates.update { it + (artwork.id to OfflinePackState.Downloading(0.90f)) }
                delay(55L)
            }

            // 3. Write completion metadata marker with version 2 (color-pure PBN2 division)
            val sizeBytes = pbnDest.length() + imgDest.length()
            val metaFile = File(dir, META_FILE)
            val metaJson = JSONObject().apply {
                put("packVersion", PACK_FORMAT_VERSION)
                put("artworkId", artwork.id)
                put("colorCount", artwork.colorCount)
                put("totalRegions", artwork.totalRegions)
                put("sizeBytes", sizeBytes)
                put("downloadedAtMs", System.currentTimeMillis())
            }
            metaFile.writeText(metaJson.toString())
            PbnAssetLoader.invalidateGeometryCache(artwork.id)

            _packStates.update { it + (artwork.id to OfflinePackState.Downloaded(sizeBytes)) }
        }
    }

    private fun openBundledPbnStream(artworkId: String): java.io.InputStream {
        return try {
            appContext.assets.open("pbn/$artworkId.pbn")
        } catch (_: Exception) {
            appContext.assets.open("pbn/$artworkId.pbn.gz")
        }
    }

    companion object {
        private const val META_FILE = "pack.meta"
        const val PACK_FORMAT_VERSION = 2
    }
}
