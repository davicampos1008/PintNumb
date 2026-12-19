package com.example.ui.components

import android.util.Log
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
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.example.data.artworks.PbnAssetLoader
import com.example.model.Artwork
import com.example.model.ArtworkGeometry
import kotlinx.coroutines.CancellationException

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
    /** Happy Color gallery card: full vibrant HD when unstarted/completed, live cached HD region reveal when in progress */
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
    val filledCount = filledRegions.size
    val isInProgress = mode == PreviewRenderMode.PROGRESS_TINTED &&
        filledCount > 0 &&
        filledCount < artwork.totalRegions

    var thumbBitmap by remember(artwork.drawableResId) {
        mutableStateOf(PbnAssetLoader.getCachedThumbnail(artwork.drawableResId))
    }

    var inProgressBitmap by remember(artwork.id, filledCount, isInProgress) {
        mutableStateOf(
            if (isInProgress) {
                PbnAssetLoader.getCachedInProgressPreview(artwork.id, filledCount)
            } else {
                null
            }
        )
    }

    val needsGeometry = (mode == PreviewRenderMode.LINE_ART) || (isInProgress && inProgressBitmap == null)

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

    LaunchedEffect(artwork.id, filledCount, isInProgress, thumbBitmap, geometry) {
        val bmp = thumbBitmap
        val geom = geometry
        if (isInProgress && inProgressBitmap == null && bmp != null && geom != null) {
            try {
                inProgressBitmap = PbnAssetLoader.renderInProgressPreview(
                    artworkId = artwork.id,
                    thumbAndroid = bmp.asAndroidBitmap(),
                    geometry = geom,
                    filledRegions = filledRegions
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("ArtworkPreviewCanvas", "Falha ao compor prévia ${artwork.id}", e)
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
        when {
            mode == PreviewRenderMode.LINE_ART && outlinePath != null -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(Color(0xFFFAF7F4))
                    val sx = size.width / 1000f
                    val sy = size.height / 1000f
                    withTransform({
                        scale(scaleX = sx, scaleY = sy, pivot = Offset.Zero)
                    }) {
                        drawPath(
                            path = outlinePath,
                            color = Color(0xFF4A4054).copy(alpha = 0.55f),
                            style = Stroke(width = 2.0f)
                        )
                    }
                }
            }

            isInProgress && inProgressBitmap != null -> {
                Image(
                    bitmap = inProgressBitmap!!,
                    contentDescription = artwork.title,
                    contentScale = ContentScale.Crop,
                    filterQuality = FilterQuality.Medium,
                    modifier = Modifier.fillMaxSize()
                )
            }

            isInProgress && bmp != null -> {
                // Soft desaturated sketch shown immediately with zero path overhead while preview renders off-thread
                Image(
                    bitmap = bmp,
                    contentDescription = artwork.title,
                    contentScale = ContentScale.Crop,
                    colorFilter = SoftDesaturatedPreviewFilter,
                    filterQuality = FilterQuality.Low,
                    modifier = Modifier.fillMaxSize()
                )
            }

            bmp != null -> {
                Image(
                    bitmap = bmp,
                    contentDescription = artwork.title,
                    contentScale = ContentScale.Crop,
                    filterQuality = FilterQuality.Medium,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
