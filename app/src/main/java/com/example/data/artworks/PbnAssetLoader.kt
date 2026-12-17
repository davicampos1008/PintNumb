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

    // Bounded LRU cache for parsed geometries so browsing all 68+ works never grows RAM unboundedly
    private val geometryCache = object : LruCache<String, ArtworkGeometry>(10) {}

    // Cache up to 3 Full-HD 1024x1024 ARGB_8888 bitmaps (~12 MB max) for crisp canvas rendering
    private val fullHdBitmapCache = object : LruCache<Int, ImageBitmap>(3) {}

    // Cache up to 28 opaque 512x512 RGB_565 card thumbnails (~14 MB max — half the RAM of ARGB_8888!)
    private val thumbBitmapCache = object : LruCache<Int, ImageBitmap>(28) {}

    fun getCachedGeometry(artworkId: String): ArtworkGeometry? = synchronized(geometryCache) {
        geometryCache.get(artworkId)
    }

    fun getCachedFullHdBitmap(@DrawableRes resId: Int): ImageBitmap? = synchronized(fullHdBitmapCache) {
        fullHdBitmapCache.get(resId)
    }

    fun getCachedThumbnail(@DrawableRes resId: Int): ImageBitmap? = synchronized(thumbBitmapCache) {
        thumbBitmapCache.get(resId)
    }

    suspend fun loadGeometry(context: Context, artworkId: String): ArtworkGeometry {
        getCachedGeometry(artworkId)?.let { return it }
        return withContext(Dispatchers.IO) {
            getCachedGeometry(artworkId)?.let { return@withContext it }
            val parsed = parsePbnAsset(context.applicationContext, artworkId)
            synchronized(geometryCache) {
                geometryCache.put(artworkId, parsed)
            }
            parsed
        }
    }

    suspend fun loadFullHdBitmap(context: Context, @DrawableRes resId: Int): ImageBitmap {
        getCachedFullHdBitmap(resId)?.let { return it }
        return withContext(Dispatchers.IO) {
            getCachedFullHdBitmap(resId)?.let { return@withContext it }
            val opts = BitmapFactory.Options().apply {
                inScaled = false // Preserve exact 1024x1024 Full-HD resolution without density blow-up
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val bmp = BitmapFactory.decodeResource(context.applicationContext.resources, resId, opts)
                ?: throw IllegalStateException("Falha ao decodificar ilustração Full HD ($resId)")
            val img = bmp.asImageBitmap()
            synchronized(fullHdBitmapCache) {
                fullHdBitmapCache.put(resId, img)
            }
            img
        }
    }

    suspend fun loadThumbnailBitmap(context: Context, @DrawableRes resId: Int): ImageBitmap {
        getCachedThumbnail(resId)?.let { return it }
        return withContext(Dispatchers.IO) {
            getCachedThumbnail(resId)?.let { return@withContext it }
            val opts = BitmapFactory.Options().apply {
                inScaled = false
                inSampleSize = 2 // 512x512 crisp gallery thumbnail
                inPreferredConfig = Bitmap.Config.RGB_565 // Opaque WebP artwork: 50% less RAM & faster upload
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

    private fun openAssetStream(context: Context, artworkId: String): Pair<String, InputStream> {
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
