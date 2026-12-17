package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.data.artworks.PbnAssetLoader
import com.example.model.Artwork
import com.example.model.ArtworkGeometry
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlin.math.roundToInt

private val SoftDesaturatedPreviewFilter: ColorFilter by lazy {
    val m = ColorMatrix().apply { setToSaturation(0.12f) }
    val brighten = ColorMatrix(
        floatArrayOf(
            0.78f, 0f, 0f, 0f, 52f,
            0f, 0.78f, 0f, 0f, 52f,
            0f, 0f, 0.78f, 0f, 52f,
            0f, 0f, 0f, 1f, 0f
        )
    )
    brighten.timesAssign(m)
    ColorFilter.colorMatrix(brighten)
}

enum class PreviewRenderMode {
    /** Full vibrant Full-HD artwork (completed gallery cards & hero previews) */
    FULL_COLOR,
    /** Happy Color gallery card: full vibrant HD when unstarted/completed, live HD region reveal when in progress */
    PROGRESS_TINTED,
    /** Pure monochrome sketch preview */
    LINE_ART
}

@Composable
fun ArtworkPreviewCanvas(
    artwork: Artwork,
    filledRegions: Set<Int>,
    mode: PreviewRenderMode = PreviewRenderMode.PROGRESS_TINTED,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var thumbBitmap by remember(artwork.drawableResId) {
        mutableStateOf(PbnAssetLoader.getCachedThumbnail(artwork.drawableResId))
    }

    val needsGeometry = (mode == PreviewRenderMode.LINE_ART) ||
        (mode == PreviewRenderMode.PROGRESS_TINTED &&
            filledRegions.isNotEmpty() &&
            filledRegions.size < artwork.totalRegions)

    var geometry by remember(artwork.id) {
        mutableStateOf<ArtworkGeometry?>(PbnAssetLoader.getCachedGeometry(artwork.id))
    }

    LaunchedEffect(artwork.drawableResId) {
        if (thumbBitmap == null) {
            try {
                thumbBitmap = PbnAssetLoader.loadThumbnailBitmap(context, artwork.drawableResId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("ArtworkPreviewCanvas", "Falha ao carregar miniatura ${artwork.id}", e)
            }
        }
    }

    LaunchedEffect(artwork.id, needsGeometry) {
        if (needsGeometry && geometry == null) {
            try {
                geometry = PbnAssetLoader.loadGeometry(context, artwork.id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("ArtworkPreviewCanvas", "Falha ao carregar geometria ${artwork.id}", e)
            }
        }
    }

    val softDesaturatedFilter = SoftDesaturatedPreviewFilter

    val filledPath = remember(geometry, filledRegions, needsGeometry) {
        if (!needsGeometry || geometry == null || filledRegions.isEmpty()) {
            null
        } else {
            Path().apply {
                fillType = PathFillType.NonZero
                for (region in geometry!!.regions) {
                    if (region.id in filledRegions) {
                        region.appendTo(this)
                    }
                }
            }
        }
    }

    val outlinePath = remember(geometry, mode) {
        if (mode != PreviewRenderMode.LINE_ART || geometry == null) {
            null
        } else {
            Path().apply {
                fillType = PathFillType.NonZero
                for (region in geometry!!.regions) {
                    region.appendTo(this)
                }
            }
        }
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .background(Color(0xFFF6F2EE))
    ) {
        val bmp = thumbBitmap
        if (bmp != null) {
            when {
                mode == PreviewRenderMode.FULL_COLOR ||
                    (mode == PreviewRenderMode.PROGRESS_TINTED &&
                        (filledRegions.isEmpty() || filledRegions.size >= artwork.totalRegions)) -> {
                    Image(
                        bitmap = bmp,
                        contentDescription = artwork.title,
                        contentScale = ContentScale.Crop,
                        filterQuality = FilterQuality.High,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                mode == PreviewRenderMode.PROGRESS_TINTED -> {
                    // In-progress Happy Color card: soft sketch base + vibrant Full-HD painted regions!
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width.roundToInt().coerceAtLeast(1)
                        val h = size.height.roundToInt().coerceAtLeast(1)
                        drawImage(
                            image = bmp,
                            dstOffset = IntOffset.Zero,
                            dstSize = IntSize(w, h),
                            colorFilter = softDesaturatedFilter,
                            filterQuality = FilterQuality.High
                        )
                        val clip = filledPath
                        if (clip != null) {
                            val sx = size.width / 1000f
                            val sy = size.height / 1000f
                            withTransform({
                                scale(scaleX = sx, scaleY = sy, pivot = Offset.Zero)
                            }) {
                                clipPath(clip) {
                                    drawImage(
                                        image = bmp,
                                        dstOffset = IntOffset.Zero,
                                        dstSize = IntSize(1000, 1000),
                                        filterQuality = FilterQuality.High
                                    )
                                }
                            }
                        }
                    }
                }

                else -> {
                    // LINE_ART mode
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(Color(0xFFFAF7F4))
                        val lines = outlinePath
                        if (lines != null) {
                            val sx = size.width / 1000f
                            val sy = size.height / 1000f
                            withTransform({
                                scale(scaleX = sx, scaleY = sy, pivot = Offset.Zero)
                            }) {
                                drawPath(
                                    path = lines,
                                    color = Color(0xFF4A4054).copy(alpha = 0.55f),
                                    style = Stroke(width = 2.0f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
