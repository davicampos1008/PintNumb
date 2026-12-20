package com.example.data.artworks

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.model.ArtworkGeometry
import com.example.model.PaintRegion
import com.example.model.PaletteColor
import com.example.model.Vec2
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.DataInputStream
import java.io.InputStream
import java.io.PushbackInputStream
import java.util.zip.GZIPInputStream

/**
 * Loads and caches precomputed smooth vector paint-by-number geometry (.pbn)
 * and Full-HD WebP artwork bitmaps with bounded LRU memory budgets and zero UI-thread blocking.
 */
object PbnAssetLoader {

    // Bounded LRU cache for parsed geometries so browsing all 133+ works stays fast and bounded
    private val geometryCache = object : LruCache<String, ArtworkGeometry>(16) {}

    // Cache up to 4 Full-HD 1024x1024 ARGB_8888 bitmaps (~16 MB max) for crisp canvas rendering
    private val fullHdBitmapCache = object : LruCache<Int, ImageBitmap>(4) {}

    // Cache up to 145 opaque 256x256 RGB_565 card thumbnails (~19 MB total) so all artworks stay hot in RAM
    private val thumbBitmapCache = object : LruCache<Int, ImageBitmap>(145) {}

    // Cache pre-composited 256x256 in-progress thumbnails keyed by "artworkId:filledCount" so gallery scrolling stays 120fps
    private val inProgressPreviewCache = object : LruCache<String, ImageBitmap>(64) {}

    fun offlinePackDir(context: Context, artworkId: String): java.io.File =
        java.io.File(java.io.File(context.applicationContext.filesDir, "offline_artworks"), artworkId)

    fun offlinePbnFile(context: Context, artworkId: String): java.io.File =
        java.io.File(offlinePackDir(context, artworkId), "geometry.pbn")

    fun offlineArtworkFile(context: Context, artworkId: String): java.io.File =
        java.io.File(offlinePackDir(context, artworkId), "artwork.img")

    fun getCachedGeometry(artworkId: String): ArtworkGeometry? = synchronized(geometryCache) {
        geometryCache.get(artworkId)
    }

    fun getCachedFullHdBitmap(@DrawableRes resId: Int): ImageBitmap? = synchronized(fullHdBitmapCache) {
        fullHdBitmapCache.get(resId)
    }

    fun getCachedThumbnail(@DrawableRes resId: Int): ImageBitmap? = synchronized(thumbBitmapCache) {
        thumbBitmapCache.get(resId)
    }

    fun getCachedInProgressPreview(artworkId: String, filledCount: Int): ImageBitmap? =
        synchronized(inProgressPreviewCache) {
            inProgressPreviewCache.get("$artworkId:$filledCount")
        }

    suspend fun loadGeometry(context: Context, artworkId: String): ArtworkGeometry {
        getCachedGeometry(artworkId)?.let { return it }
        return withContext(Dispatchers.IO) {
            getCachedGeometry(artworkId)?.let { return@withContext it }
            val parsed = parsePbnAsset(context.applicationContext, artworkId)
            parsed.spatialGrid // Pre-warm 8x8 spatial bucket index off the main thread
            synchronized(geometryCache) {
                geometryCache.put(artworkId, parsed)
            }
            parsed
        }
    }

    suspend fun loadFullHdBitmap(
        context: Context,
        @DrawableRes resId: Int,
        artworkId: String? = null
    ): ImageBitmap {
        getCachedFullHdBitmap(resId)?.let { return it }
        return withContext(Dispatchers.IO) {
            getCachedFullHdBitmap(resId)?.let { return@withContext it }
            val appCtx = context.applicationContext
            val opts = BitmapFactory.Options().apply {
                inScaled = false // Preserve exact 1024x1024 Full-HD resolution without density blow-up
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val offlineFile = artworkId?.let { offlineArtworkFile(appCtx, it) }
            val bmp = if (offlineFile != null && offlineFile.isFile && offlineFile.length() > 1024L) {
                BitmapFactory.decodeFile(offlineFile.absolutePath, opts)
                    ?: BitmapFactory.decodeResource(appCtx.resources, resId, opts)
            } else {
                BitmapFactory.decodeResource(appCtx.resources, resId, opts)
            } ?: throw IllegalStateException("Falha ao decodificar ilustração Full HD ($resId)")
            val img = bmp.asImageBitmap()
            synchronized(fullHdBitmapCache) {
                fullHdBitmapCache.put(resId, img)
            }
            img
        }
    }

    suspend fun prewarmArtwork(context: Context, artworkId: String, @DrawableRes resId: Int) {
        loadGeometry(context, artworkId)
        loadFullHdBitmap(context, resId, artworkId)
    }

    suspend fun loadThumbnailBitmap(context: Context, @DrawableRes resId: Int): ImageBitmap {
        getCachedThumbnail(resId)?.let { return it }
        return withContext(Dispatchers.IO) {
            getCachedThumbnail(resId)?.let { return@withContext it }
            val opts = BitmapFactory.Options().apply {
                inScaled = false
                inSampleSize = 4 // 256x256 ultra-fast gallery thumbnail: 4x faster decode & GPU upload
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val bmp = BitmapFactory.decodeResource(context.applicationContext.resources, resId, opts)
                ?: throw IllegalStateException("Falha ao decodificar miniatura ($resId)")
            val img = bmp.asImageBitmap()
            synchronized(thumbBitmapCache) {
                thumbBitmapCache.put(resId, img)
            }
            img
        }
    }

    suspend fun renderInProgressPreview(
        artworkId: String,
        thumbAndroid: Bitmap,
        geometry: ArtworkGeometry,
        filledRegions: Set<Int>
    ): ImageBitmap {
        val cacheKey = "$artworkId:${filledRegions.size}"
        synchronized(inProgressPreviewCache) {
            inProgressPreviewCache.get(cacheKey)?.let { return it }
        }
        return withContext(Dispatchers.Default) {
            synchronized(inProgressPreviewCache) {
                inProgressPreviewCache.get(cacheKey)?.let { return@withContext it }
            }
            val size = 256
            val out = Bitmap.createBitmap(size, size, Bitmap.Config.RGB_565)
            val canvas = android.graphics.Canvas(out)

            // Pure black-and-white grayscale for unpainted areas
            val satMatrix = android.graphics.ColorMatrix().apply { setSaturation(0f) }
            val bgPaint = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = android.graphics.ColorMatrixColorFilter(satMatrix)
            }
            val dstRect = android.graphics.Rect(0, 0, size, size)
            canvas.drawBitmap(thumbAndroid, null, dstRect, bgPaint)

            if (filledRegions.isNotEmpty()) {
                val shader = android.graphics.BitmapShader(
                    thumbAndroid,
                    android.graphics.Shader.TileMode.CLAMP,
                    android.graphics.Shader.TileMode.CLAMP
                )
                val m = android.graphics.Matrix()
                m.setScale(
                    1000f / thumbAndroid.width.coerceAtLeast(1),
                    1000f / thumbAndroid.height.coerceAtLeast(1)
                )
                shader.setLocalMatrix(m)
                val fillPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    style = android.graphics.Paint.Style.FILL_AND_STROKE
                    strokeWidth = 0.9f
                    this.shader = shader
                }
                val clipPath = android.graphics.Path().apply {
                    fillType = android.graphics.Path.FillType.WINDING
                    for (region in geometry.regions) {
                        if (region.id !in filledRegions) continue
                        for (coords in region.loops) {
                            val ptCount = coords.size / 2
                            if (ptCount < 3) continue
                            moveTo(coords[0], coords[1])
                            for (i in 1 until ptCount) {
                                lineTo(coords[i * 2], coords[i * 2 + 1])
                            }
                            close()
                        }
                    }
                }
                canvas.save()
                val scale = size / 1000f
                canvas.scale(scale, scale)
                canvas.drawPath(clipPath, fillPaint)
                canvas.restore()
            }

            val result = out.asImageBitmap()
            synchronized(inProgressPreviewCache) {
                inProgressPreviewCache.put(cacheKey, result)
            }
            result
        }
    }

    private fun openAssetStream(context: Context, artworkId: String): Pair<String, InputStream> {
        val offlineFile = offlinePbnFile(context, artworkId)
        if (offlineFile.isFile && offlineFile.length() > 16L) {
            return offlineFile.absolutePath to java.io.FileInputStream(offlineFile)
        }
        val primaryPath = "pbn/$artworkId.pbn"
        return try {
            primaryPath to context.assets.open(primaryPath)
        } catch (_: Exception) {
            val fallbackPath = "pbn/$artworkId.pbn.gz"
            fallbackPath to context.assets.open(fallbackPath)
        }
    }

    private fun unwrapIfGzipped(raw: InputStream): InputStream {
        val pb = PushbackInputStream(BufferedInputStream(raw, 16384), 2)
        val b0 = pb.read()
        val b1 = pb.read()
        if (b0 != -1 && b1 != -1) {
            pb.unread(b1)
            pb.unread(b0)
            if (b0 == 0x1F && b1 == 0x8B) {
                return BufferedInputStream(GZIPInputStream(pb), 16384)
            }
        } else if (b0 != -1) {
            pb.unread(b0)
        }
        return pb
    }

    private fun parsePbnAsset(context: Context, artworkId: String): ArtworkGeometry {
        val (path, rawStream) = openAssetStream(context, artworkId)
        rawStream.use { raw ->
            DataInputStream(unwrapIfGzipped(raw)).use { dis ->
                val b0 = dis.readByte().toInt()
                val b1 = dis.readByte().toInt()
                val b2 = dis.readByte().toInt()
                val b3 = dis.readByte().toInt()
                require(b0 == 'P'.code && b1 == 'B'.code && b2 == 'N'.code && (b3 == '2'.code || b3 == '1'.code)) {
                    "Formato PBN inválido em $path"
                }
                val isV2 = (b3 == '2'.code)

                val paletteCount = dis.readUnsignedShort()
                val palette = ArrayList<PaletteColor>(paletteCount)
                for (i in 0 until paletteCount) {
                    val argb = dis.readInt()
                    val name = dis.readUTF()
                    palette.add(
                        PaletteColor(
                            number = i + 1,
                            name = name,
                            color = Color(argb)
                        )
                    )
                }

                val regionCount = dis.readUnsignedShort()
                val regions = ArrayList<PaintRegion>(regionCount)
                for (r in 0 until regionCount) {
                    val id = dis.readUnsignedShort()
                    val colorNumber = if (isV2) dis.readUnsignedShort() else dis.readUnsignedByte()
                    val labelX = dis.readUnsignedShort() / 10f
                    val labelY = dis.readUnsignedShort() / 10f
                    val labelRadius = dis.readUnsignedShort() / 10f
                    val loopCount = dis.readUnsignedByte()

                    var minX = Float.MAX_VALUE
                    var maxX = -Float.MAX_VALUE
                    var minY = Float.MAX_VALUE
                    var maxY = -Float.MAX_VALUE

                    val loops = ArrayList<FloatArray>(loopCount)
                    for (li in 0 until loopCount) {
                        val ptCount = dis.readUnsignedShort()
                        val coords = FloatArray(ptCount * 2)
                        for (pi in 0 until ptCount) {
                            val x = dis.readUnsignedShort() / 10f
                            val y = dis.readUnsignedShort() / 10f
                            coords[pi * 2] = x
                            coords[pi * 2 + 1] = y
                            if (x < minX) minX = x
                            if (x > maxX) maxX = x
                            if (y < minY) minY = y
                            if (y > maxY) maxY = y
                        }
                        loops.add(coords)
                    }

                    regions.add(
                        PaintRegion(
                            id = id,
                            colorNumber = colorNumber,
                            loops = loops,
                            labelPos = Vec2(labelX, labelY),
                            labelRadius = labelRadius.coerceIn(4f, 130f),
                            minX = minX,
                            maxX = maxX,
                            minY = minY,
                            maxY = maxY
                        )
                    )
                }

                return ArtworkGeometry(
                    artworkId = artworkId,
                    palette = palette,
                    regions = regions
                )
            }
        }
    }
}
