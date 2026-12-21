package com.example.ui.canvas

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.CanvasResumeState
import com.example.data.artworks.PbnAssetLoader
import com.example.model.Artwork
import com.example.model.PaintRegion
import com.example.model.PaletteColor
import com.example.model.RegionGeometry
import com.example.model.Vec2
import com.example.ui.theme.CoralRose
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.LocalAtelierColors
import com.example.ui.theme.MarigoldGold
import com.example.ui.theme.RoyalAmethyst
import com.example.viewmodel.RewardBannerEvent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

private data class SplashEffect(
    val center: Vec2,
    val maxRadius: Float,
    val accentColor: Color
)

private class CanvasVectorCache(
    val regionPaths: Array<android.graphics.Path>,
    val colorRegionIds: Array<IntArray>,          // indexed by colorNumber -> precomputed region IDs
    val colorArgbByNumber: IntArray,              // indexed by colorNumber -> EXACT swatch ARGB color
    val regionColorNumbers: IntArray,
    val regionMinX: FloatArray,
    val regionMaxX: FloatArray,
    val regionMinY: FloatArray,
    val regionMaxY: FloatArray,
    val colorLabels: Array<String>,
    val labelX: FloatArray,
    val labelY: FloatArray,
    val labelR: FloatArray,
    val totalByColor: IntArray
)

private class HdShadingOverlayState(
    val overlayBitmap: Bitmap,
    val overlayPaint: Paint,
    val inkBitmap: Bitmap,
    val inkPaint: Paint
)

/**
 * Appends a corner-preserving smooth Quadratic Bézier closed loop to [path].
 * True geometric corners and long straight strokes stay razor-sharp (`lineTo`),
 * while curved contours flow smoothly (`quadTo`) with zero polygonal faceting at 10x zoom.
 */
private fun appendSmoothVectorLoop(path: android.graphics.Path, coords: FloatArray) {
    val n = coords.size / 2
    if (n < 3) return
    val sharp = BooleanArray(n)
    for (i in 0 until n) {
        val p = (i - 1 + n) % n
        val q = (i + 1) % n
        val ix = coords[i * 2]
        val iy = coords[i * 2 + 1]
        val ax = ix - coords[p * 2]
        val ay = iy - coords[p * 2 + 1]
        val bx = coords[q * 2] - ix
        val by = coords[q * 2 + 1] - iy
        val la = hypot(ax, ay)
        val lb = hypot(bx, by)
        sharp[i] = if (la < 1e-4f || lb < 1e-4f) {
            true
        } else {
            val cosAngle = (ax * bx + ay * by) / (la * lb)
            (cosAngle < 0.80f) || (la > 26f) || (lb > 26f)
        }
    }
    val x0 = coords[0]
    val y0 = coords[1]
    val xLast = coords[(n - 1) * 2]
    val yLast = coords[(n - 1) * 2 + 1]
    val startX = if (sharp[0]) x0 else (xLast + x0) * 0.5f
    val startY = if (sharp[0]) y0 else (yLast + y0) * 0.5f
    path.moveTo(startX, startY)
    for (i in 0 until n) {
        val next = (i + 1) % n
        val ix = coords[i * 2]
        val iy = coords[i * 2 + 1]
        val nx = coords[next * 2]
        val ny = coords[next * 2 + 1]
        if (sharp[i]) {
            if (i > 0) path.lineTo(ix, iy)
            if (!sharp[next]) {
                path.lineTo((ix + nx) * 0.5f, (iy + ny) * 0.5f)
            }
        } else {
            val endX = if (sharp[next]) nx else (ix + nx) * 0.5f
            val endY = if (sharp[next]) ny else (iy + ny) * 0.5f
            path.quadTo(ix, iy, endX, endY)
        }
    }
    path.close()
}

/**
 * Extracts crisp, hand-drawn coloring-book dark ink linework from the Full-HD artwork
 * via a fast separable 9x9 Black-Hat detector + 1px SDF anti-alias smoothstep pass.
 * Preserves fine details (eyes, petals, car number, palm fronds) while ignoring large dark fills.
 */
private fun buildInkLineworkBitmap(sourceFullHd: Bitmap): Bitmap {
    val w = sourceFullHd.width
    val h = sourceFullHd.height
    val total = w * h
    val pixels = IntArray(total)
    sourceFullHd.getPixels(pixels, 0, w, 0, 0, w, h)

    val luma = IntArray(total)
    for (i in 0 until total) {
        val c = pixels[i]
        val r = (c ushr 16) and 0xFF
        val g = (c ushr 8) and 0xFF
        val b = c and 0xFF
        luma[i] = (77 * r + 150 * g + 29 * b) ushr 8
    }

    // Separable 9x9 morphological dilation (local bright neighborhood)
    val rad = 4
    val hMax = IntArray(total)
    for (y in 0 until h) {
        val row = y * w
        for (x in 0 until w) {
            var mx = 0
            val x0 = (x - rad).coerceAtLeast(0)
            val x1 = (x + rad).coerceAtMost(w - 1)
            for (k in x0..x1) {
                val v = luma[row + k]
                if (v > mx) mx = v
            }
            hMax[row + x] = mx
        }
    }
    val rawAlpha = FloatArray(total)
    for (y in 0 until h) {
        val y0 = (y - rad).coerceAtLeast(0)
        val y1 = (y + rad).coerceAtMost(h - 1)
        val row = y * w
        for (x in 0 until w) {
            val l = luma[row + x]
            if (l >= 116) continue
            var mx = 0
            for (yy in y0..y1) {
                val v = hMax[yy * w + x]
                if (v > mx) mx = v
            }
            val valley = mx - l
            if (valley > 28) {
                val darkFactor = ((116 - l) / 58f).coerceIn(0f, 1f)
                val valleyFactor = ((valley - 28) / 48f).coerceIn(0f, 1f)
                rawAlpha[row + x] = darkFactor * valleyFactor
            }
        }
    }

    // Gentle 1px separable [1, 2, 1] anti-alias filter + crisp smoothstep curve for silky 1x..10x zoom
    val tempA = FloatArray(total)
    for (y in 0 until h) {
        val row = y * w
        for (x in 0 until w) {
            val lVal = if (x > 0) rawAlpha[row + x - 1] else rawAlpha[row + x]
            val cVal = rawAlpha[row + x]
            val rVal = if (x < w - 1) rawAlpha[row + x + 1] else rawAlpha[row + x]
            tempA[row + x] = (lVal + cVal * 2f + rVal) * 0.25f
        }
    }
    val outPx = IntArray(total)
    val inkRgb = 0x001E1928
    for (y in 0 until h) {
        val row = y * w
        val rowUp = if (y > 0) (y - 1) * w else row
        val rowDn = if (y < h - 1) (y + 1) * w else row
        for (x in 0 until w) {
            val s = (tempA[rowUp + x] + tempA[row + x] * 2f + tempA[rowDn + x]) * 0.25f
            if (s <= 0.14f) continue
            val t = ((s - 0.14f) / 0.56f).coerceIn(0f, 1f)
            val smooth = t * t * (3f - 2f * t)
            val a = (smooth * 226f).toInt().coerceIn(0, 226)
            if (a > 0) {
                outPx[row + x] = (a shl 24) or inkRgb
            }
        }
    }
    return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
        setPixels(outPx, 0, w, 0, 0, w, h)
    }
}

/**
 * Builds a silky, zero-pixelation interior Light & Shadow Fade overlay (`256x256` masked Gaussian fade
 * bilinearly filtered inside crisp vector paths):
 * - Completely excludes WebP block noise and dark ink/edge-outline pixels near region borders.
 * - Uses masked normalized Gaussian blur STRICTLY within each region (`idPx == rid`) so neighbor
 *   colors or outlines NEVER bleed across borders.
 * - Smoothly fades out at boundaries and dissolves subtle shading across painted areas without any
 *   pixelated squares or jagged halos even at 10x zoom.
 */
private fun buildHdShadingOverlayBitmap(
    vc: CanvasVectorCache,
    sourceFullHd: Bitmap
): Bitmap {
    val size = 256
    val totalPixels = size * size

    // 1. Rasterize exact region IDs (1-based) on 256x256 fade grid with pure FILL
    val idBmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val idCanvas = android.graphics.Canvas(idBmp).apply {
        scale(size / 1000f, size / 1000f)
    }
    val idPaint = Paint(0).apply {
        isAntiAlias = false
        style = Paint.Style.FILL
    }
    for (id in vc.regionPaths.indices) {
        idPaint.color = (0xFF shl 24) or ((id + 1) and 0x00FFFFFF)
        idCanvas.drawPath(vc.regionPaths[id], idPaint)
    }
    val idPx = IntArray(totalPixels)
    idBmp.getPixels(idPx, 0, size, 0, 0, size, size)
    idBmp.recycle()

    // 2. Identify border pixels so boundary ink/compression never leaks into the smooth interior fade
    val isBorder = BooleanArray(totalPixels)
    for (y in 0 until size) {
        val row = y * size
        for (x in 0 until size) {
            val i = row + x
            val rid = idPx[i]
            if (rid == 0 ||
                (x > 0 && idPx[i - 1] != rid) ||
                (x < size - 1 && idPx[i + 1] != rid) ||
                (y > 0 && idPx[i - size] != rid) ||
                (y < size - 1 && idPx[i + size] != rid)
            ) {
                isBorder[i] = true
            }
        }
    }

    // 3. Downsample original Full-HD artwork cleanly to 256x256 for low-frequency lighting capture
    val downBmp = Bitmap.createScaledBitmap(sourceFullHd, size, size, true)
    val origPx = IntArray(totalPixels)
    downBmp.getPixels(origPx, 0, size, 0, 0, size, size)
    if (downBmp !== sourceFullHd) {
        downBmp.recycle()
    }

    // 4. Compute raw signed delta luminance relative to swatch luminance strictly on non-ink interior pixels
    val rawDelta = FloatArray(totalPixels)
    val isExcluded = BooleanArray(totalPixels)
    val regionCount = vc.regionColorNumbers.size
    val colorArgbByNumber = vc.colorArgbByNumber
    val regionColorNumbers = vc.regionColorNumbers

    for (i in 0 until totalPixels) {
        if (isBorder[i]) {
            isExcluded[i] = true
            continue
        }
        val encoded = idPx[i] and 0x00FFFFFF
        if (encoded <= 0 || encoded > regionCount) {
            isExcluded[i] = true
            continue
        }
        val colorNum = regionColorNumbers[encoded - 1]
        val swatchArgb = if (colorNum in colorArgbByNumber.indices) colorArgbByNumber[colorNum] else continue

        val sR = (swatchArgb ushr 16) and 0xFF
        val sG = (swatchArgb ushr 8) and 0xFF
        val sB = swatchArgb and 0xFF
        val op = origPx[i]
        val oR = (op ushr 16) and 0xFF
        val oG = (op ushr 8) and 0xFF
        val oB = op and 0xFF

        val ySwatch = (77 * sR + 150 * sG + 29 * sB) / 256f
        val yOrig = (77 * oR + 150 * oG + 29 * oB) / 256f
        // Exclude dark internal ink line pixels so they never smudge light painted regions
        if (yOrig < 92f && (ySwatch - yOrig) > 35f) {
            isExcluded[i] = true
            continue
        }
        rawDelta[i] = (yOrig - ySwatch).coerceIn(-56f, 56f)
    }

    // 5. Masked Normalized Separable Gaussian Blur (radius = 4 on 256px = ~16px silky airbrush fade on 1024px)
    //    Strictly averages pixels belonging to the EXACT same regionId (0% cross-border bleed!)
    val weights = floatArrayOf(0.16f, 0.44f, 0.78f, 0.96f, 1.0f, 0.96f, 0.78f, 0.44f, 0.16f)
    val tempDelta = FloatArray(totalPixels)
    for (y in 0 until size) {
        val row = y * size
        for (x in 0 until size) {
            val i = row + x
            val rid = idPx[i]
            if (rid == 0) continue
            var sum = 0f
            var wSum = 0f
            for (k in -4..4) {
                val nx = x + k
                if (nx < 0 || nx >= size) continue
                val ni = row + nx
                if (idPx[ni] == rid && !isExcluded[ni]) {
                    val w = weights[k + 4]
                    sum += rawDelta[ni] * w
                    wSum += w
                }
            }
            tempDelta[i] = if (wSum > 0.01f) sum / wSum else 0f
        }
    }

    val smoothDelta = FloatArray(totalPixels)
    for (y in 0 until size) {
        val row = y * size
        for (x in 0 until size) {
            val i = row + x
            val rid = idPx[i]
            if (rid == 0 || isBorder[i]) continue // Keep borders 100% transparent so no halo appears!
            var sum = 0f
            var wSum = 0f
            for (k in -4..4) {
                val ny = y + k
                if (ny < 0 || ny >= size) continue
                val ni = ny * size + x
                if (idPx[ni] == rid && !isBorder[ni]) {
                    val w = weights[k + 4]
                    sum += tempDelta[ni] * w
                    wSum += w
                }
            }
            smoothDelta[i] = if (wSum > 0.01f) sum / wSum else 0f
        }
    }

    // 6. Convert smooth gradient delta into a refined, clean velvet highlight/shadow fade
    val outPx = IntArray(totalPixels)
    for (i in 0 until totalPixels) {
        if (isBorder[i]) continue
        val d = smoothDelta[i]
        if (d > -7f && d < 7f) continue // Subtle noise dissolves cleanly into pure vector paint!

        val encoded = idPx[i] and 0x00FFFFFF
        if (encoded <= 0 || encoded > regionCount) continue
        val colorNum = regionColorNumbers[encoded - 1]
        val swatchArgb = if (colorNum in colorArgbByNumber.indices) colorArgbByNumber[colorNum] else continue
        val sR = (swatchArgb ushr 16) and 0xFF
        val sG = (swatchArgb ushr 8) and 0xFF
        val sB = swatchArgb and 0xFF

        if (d >= 7f) {
            val strength = ((d - 7f) / 57f).coerceIn(0f, 1f)
            val alpha = (strength * 88f).toInt().coerceIn(0, 88)
            val hR = (212 + (sR * 43) / 255).coerceIn(0, 255)
            val hG = (212 + (sG * 43) / 255).coerceIn(0, 255)
            val hB = (212 + (sB * 43) / 255).coerceIn(0, 255)
            outPx[i] = (alpha shl 24) or (hR shl 16) or (hG shl 8) or hB
        } else {
            val strength = ((-d - 7f) / 57f).coerceIn(0f, 1f)
            val alpha = (strength * 96f).toInt().coerceIn(0, 96)
            val shR = sR / 4
            val shG = sG / 4
            val shB = sB / 4
            outPx[i] = (alpha shl 24) or (shR shl 16) or (shG shl 8) or shB
        }
    }

    return Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
        setPixels(outPx, 0, size, 0, 0, size, size)
    }
}

@Composable
fun ColoringScreen(
    artwork: Artwork,
    filledRegions: Set<Int>,
    hintsAvailable: Int,
    completionEvent: RewardBannerEvent?,
    onPaintRegion: (Int) -> Unit,
    onConsumeHint: (onGranted: () -> Unit) -> Unit,
    onResetArtwork: () -> Unit,
    onDismissCompletionEvent: () -> Unit,
    onNavigateBack: () -> Unit,
    initialResumeState: CanvasResumeState = CanvasResumeState(),
    onSaveResumeState: (CanvasResumeState) -> Unit = {},
    hasExternalTopBanner: Boolean = false,
    isDarkTheme: Boolean = false,
    onToggleTheme: () -> Unit = {}
) {
    BackHandler { onNavigateBack() }

    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val extraColors = LocalAtelierColors.current

    // Load smooth vector paint map + Full-HD 1024x1024 illustration asynchronously with safe recovery
    var geometry by remember(artwork.id) {
        mutableStateOf(PbnAssetLoader.getCachedGeometry(artwork.id))
    }
    var fullHdBitmap by remember(artwork.drawableResId) {
        mutableStateOf(PbnAssetLoader.getCachedFullHdBitmap(artwork.drawableResId))
    }
    var loadError by remember(artwork.id) { mutableStateOf<String?>(null) }
    var reloadTrigger by remember(artwork.id) { mutableIntStateOf(0) }

    LaunchedEffect(artwork.id, artwork.drawableResId, reloadTrigger) {
        loadError = null
        try {
            val geomJob = if (geometry == null) async { PbnAssetLoader.loadGeometry(context, artwork.id) } else null
            val bmpJob = if (fullHdBitmap == null) async { PbnAssetLoader.loadFullHdBitmap(context, artwork.drawableResId, artwork.id) } else null
            if (geomJob != null) geometry = geomJob.await()
            if (bmpJob != null) fullHdBitmap = bmpJob.await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("ColoringScreen", "Erro ao carregar tela ${artwork.id}", e)
            loadError = "Não foi possível abrir esta pintura agora."
        }
    }

    val loadedGeometry = geometry
    val loadedBitmap = fullHdBitmap

    val totalRegions = loadedGeometry?.regions?.size ?: artwork.totalRegions
    val safeFilledRegions = remember(filledRegions, totalRegions) {
        if (filledRegions.all { it in 0 until totalRegions }) {
            filledRegions
        } else {
            filledRegions.filterTo(HashSet(filledRegions.size)) { it in 0 until totalRegions }
        }
    }

    val regionsByColor = remember(loadedGeometry) {
        loadedGeometry?.regions?.groupBy { it.colorNumber }.orEmpty()
    }

    // Active selected color number (restore saved color if still unfinished, otherwise pick first unfinished)
    var selectedColorNumber by remember(artwork.id) {
        mutableIntStateOf(initialResumeState.selectedColorNumber.coerceAtLeast(1))
    }

    // Zoom & pan state (up to 10x smooth vector + Full-HD zoom, restored to exact last position!)
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var scale by remember(artwork.id) {
        mutableFloatStateOf(initialResumeState.scale.coerceIn(1f, 10f))
    }
    var panOffset by remember(artwork.id) { mutableStateOf(Offset.Zero) }
    var restoredPan by remember(artwork.id) { mutableStateOf(false) }

    // Hint / locate spotlight state
    var hintedRegionId by remember(artwork.id) { mutableStateOf<Int?>(null) }

    // Paint splash animation state (rendered in isolated overlay Canvas)
    var activeSplash by remember { mutableStateOf<SplashEffect?>(null) }
    val splashProgress = remember { Animatable(1f) }

    // Wrong color gentle guidance pill with 1-tap switch
    var guidanceText by remember { mutableStateOf<String?>(null) }
    var guidanceColorNumber by remember { mutableStateOf<Int?>(null) }

    // Reset dialog & Timelapse replay state
    var showResetDialog by remember { mutableStateOf(false) }
    var isTimelapsePlaying by remember { mutableStateOf(false) }
    var timelapseCount by remember { mutableIntStateOf(0) }

    // Local immediate fill tracking (updates synchronously on finger tap — ZERO round-trip delay!)
    var localFillTick by remember(artwork.id) { mutableIntStateOf(0) }
    var localFilledTotal by remember(artwork.id, totalRegions) {
        mutableIntStateOf(safeFilledRegions.size)
    }
    val effectiveFilledCount = maxOf(safeFilledRegions.size, localFilledTotal).coerceAtMost(totalRegions)
    val isArtworkComplete = effectiveFilledCount >= totalRegions && totalRegions > 0
    val completionFraction = (effectiveFilledCount.toFloat() / totalRegions.coerceAtLeast(1)).coerceIn(0f, 1f)
    val paletteListState = rememberLazyListState()
    val paletteGridState = rememberLazyGridState()

    // Hint pulse animates ONLY while a hint is actively spotlighted (0 ticks during normal painting!)
    val hintPulseAnim = remember { Animatable(0.75f) }
    LaunchedEffect(hintedRegionId) {
        if (hintedRegionId != null) {
            hintPulseAnim.snapTo(0.72f)
            hintPulseAnim.animateTo(
                targetValue = 1.24f,
                animationSpec = infiniteRepeatable(
                    animation = tween(680, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                )
            )
        }
    }

    // Hide completed swatches by default (like Happy Color) so 100+ color palettes stay effortless
    var hideCompletedColors by remember(artwork.id) {
        mutableStateOf(initialResumeState.hideCompletedColors)
    }

    // Build native Android Paths + primitive label/color tables ONCE off UI thread
    var vectorCache by remember(artwork.id) { mutableStateOf<CanvasVectorCache?>(null) }
    LaunchedEffect(loadedGeometry) {
        val geom = loadedGeometry ?: return@LaunchedEffect
        vectorCache = withContext(Dispatchers.Default) {
            val count = geom.regions.size
            val rPaths = Array(count) { android.graphics.Path() }
            val rColors = IntArray(count)
            val rMinX = FloatArray(count)
            val rMaxX = FloatArray(count)
            val rMinY = FloatArray(count)
            val rMaxY = FloatArray(count)
            val cLabels = Array(count) { "" }
            val lx = FloatArray(count)
            val ly = FloatArray(count)
            val lr = FloatArray(count)
            val maxColor = (geom.palette.maxOfOrNull { it.number } ?: 1).coerceAtLeast(1)
            val totalByColor = IntArray(maxColor + 1)
            val colorArgbByNumber = IntArray(maxColor + 1) { android.graphics.Color.LTGRAY }
            for (swatch in geom.palette) {
                if (swatch.number in colorArgbByNumber.indices) {
                    colorArgbByNumber[swatch.number] = swatch.color.toArgb()
                }
            }
            val colorBuckets = Array(maxColor + 1) { ArrayList<Int>(8) }

            for (region in geom.regions) {
                val id = region.id
                val p = rPaths[id]
                p.fillType = android.graphics.Path.FillType.EVEN_ODD
                for (coords in region.loops) {
                    appendSmoothVectorLoop(p, coords)
                }
                rColors[id] = region.colorNumber
                rMinX[id] = region.minX
                rMaxX[id] = region.maxX
                rMinY[id] = region.minY
                rMaxY[id] = region.maxY
                cLabels[id] = region.colorNumber.toString()
                lx[id] = region.labelPos.x
                ly[id] = region.labelPos.y
                lr[id] = region.labelRadius
                if (region.colorNumber in totalByColor.indices) {
                    totalByColor[region.colorNumber]++
                    colorBuckets[region.colorNumber].add(id)
                }
            }
            val colorRegionIds = Array(maxColor + 1) { c -> colorBuckets[c].toIntArray() }
            CanvasVectorCache(
                regionPaths = rPaths,
                colorRegionIds = colorRegionIds,
                colorArgbByNumber = colorArgbByNumber,
                regionColorNumbers = rColors,
                regionMinX = rMinX,
                regionMaxX = rMaxX,
                regionMinY = rMinY,
                regionMaxY = rMaxY,
                colorLabels = cLabels,
                labelX = lx,
                labelY = ly,
                labelR = lr,
                totalByColor = totalByColor
            )
        }
    }

    // Primitive instant-access mask & color counters (mutated synchronously on tap for zero-lag response)
    val localFilledMask = remember(artwork.id, vectorCache) {
        BooleanArray(vectorCache?.regionPaths?.size ?: 0)
    }
    val localDoneByColor = remember(artwork.id, vectorCache) {
        IntArray(vectorCache?.totalByColor?.size ?: 0)
    }

    // Sync primitive mask from incoming ViewModel state (handles initial open, remote updates & reset)
    LaunchedEffect(vectorCache, safeFilledRegions) {
        val vc = vectorCache ?: return@LaunchedEffect
        if (safeFilledRegions.isEmpty()) {
            var hadAny = false
            for (i in localFilledMask.indices) {
                if (localFilledMask[i]) {
                    localFilledMask[i] = false
                    hadAny = true
                }
            }
            if (hadAny) {
                java.util.Arrays.fill(localDoneByColor, 0)
                localFilledTotal = 0
                localFillTick++
            }
        } else {
            var changed = false
            for (id in safeFilledRegions) {
                if (id in localFilledMask.indices && !localFilledMask[id]) {
                    localFilledMask[id] = true
                    val cNum = vc.regionColorNumbers[id]
                    if (cNum in localDoneByColor.indices) localDoneByColor[cNum]++
                    changed = true
                }
            }
            if (changed) {
                var count = 0
                for (b in localFilledMask) if (b) count++
                localFilledTotal = count
                localFillTick++
            }
        }
    }

    // O(colors) primitive progress calculation triggered instantly on localFillTick!
    val colorProgressMap = remember(loadedGeometry, vectorCache, localFillTick) {
        val all = loadedGeometry?.palette.orEmpty()
        val vc = vectorCache
        if (all.isEmpty() || vc == null) {
            emptyMap()
        } else {
            HashMap<Int, Pair<Int, Int>>(all.size * 2).apply {
                for (swatch in all) {
                    val n = swatch.number
                    val done = if (n in localDoneByColor.indices) localDoneByColor[n] else 0
                    val total = if (n in vc.totalByColor.indices) vc.totalByColor[n] else 0
                    put(n, done to total)
                }
            }
        }
    }

    val remainingColorsCount = remember(colorProgressMap) {
        colorProgressMap.values.count { (done, total) -> total > 0 && done < total }
    }

    val visiblePalette = remember(loadedGeometry, colorProgressMap, hideCompletedColors) {
        val all = loadedGeometry?.palette.orEmpty()
        if (!hideCompletedColors) {
            all
        } else {
            val remaining = all.filter { swatch ->
                val (done, total) = colorProgressMap[swatch.number] ?: (0 to 0)
                total > 0 && done < total
            }
            remaining.ifEmpty { all }
        }
    }

    // Auto-advance immediately to next unfinished color swatch as soon as active color reaches 100%
    LaunchedEffect(localFillTick, loadedGeometry, hideCompletedColors) {
        val geom = loadedGeometry ?: return@LaunchedEffect
        val curHintId = hintedRegionId
        if (curHintId != null && curHintId in localFilledMask.indices && localFilledMask[curHintId]) {
            hintedRegionId = null
        }
        val (curDone, curTotal) = colorProgressMap[selectedColorNumber] ?: (0 to 0)
        if (curTotal > 0 && curDone >= curTotal) {
            val nextSwatch = geom.palette.firstOrNull { swatch ->
                val (d, t) = colorProgressMap[swatch.number] ?: (0 to 0)
                swatch.number > selectedColorNumber && t > 0 && d < t
            } ?: geom.palette.firstOrNull { swatch ->
                val (d, t) = colorProgressMap[swatch.number] ?: (0 to 0)
                t > 0 && d < t
            }
            if (nextSwatch != null && nextSwatch.number != selectedColorNumber) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                selectedColorNumber = nextSwatch.number
                val targetIndex = visiblePalette.indexOfFirst { it.number == nextSwatch.number }
                if (targetIndex in visiblePalette.indices) {
                    runCatching { paletteListState.animateScrollToItem(targetIndex) }
                    runCatching { paletteGridState.animateScrollToItem(targetIndex) }
                }
            }
        }
    }

    LaunchedEffect(guidanceText) {
        if (guidanceText != null) {
            delay(2200L)
            guidanceText = null
            guidanceColorNumber = null
        }
    }

    LaunchedEffect(isTimelapsePlaying) {
        val geom = loadedGeometry
        if (isTimelapsePlaying && geom != null) {
            scale = 1f
            panOffset = Offset.Zero
            val total = geom.regions.size
            val stepDelay = (2400L / total.coerceAtLeast(1)).coerceIn(6L, 40L)
            for (i in 0..total) {
                timelapseCount = i
                delay(stepDelay)
            }
            delay(650L)
            isTimelapsePlaying = false
        }
    }

    fun triggerSplash(region: PaintRegion, tapCenter: Vec2) {
        val maxR = hypot(region.maxX - region.minX, region.maxY - region.minY).coerceIn(36f, 140f)
        val swatchColor = loadedGeometry?.palette?.getOrNull(region.colorNumber - 1)?.color ?: CoralRose
        activeSplash = SplashEffect(tapCenter, maxR, swatchColor)
        scope.launch {
            splashProgress.snapTo(0f)
            splashProgress.animateTo(1f, animationSpec = tween(210, easing = FastOutSlowInEasing))
            activeSplash = null
        }
    }

    fun clampPan(offset: Offset, currentScale: Float): Offset {
        if (canvasSize.width == 0 || canvasSize.height == 0) return Offset.Zero
        val maxPanX = (canvasSize.width * (currentScale - 1f)) / 2f + canvasSize.width * 0.14f
        val maxPanY = (canvasSize.height * (currentScale - 1f)) / 2f + canvasSize.height * 0.14f
        return Offset(
            x = offset.x.coerceIn(-maxPanX, maxPanX),
            y = offset.y.coerceIn(-maxPanY, maxPanY)
        )
    }

    // Restore exact selected color & scroll palette to it once geometry is ready
    LaunchedEffect(artwork.id, loadedGeometry) {
        val geom = loadedGeometry ?: return@LaunchedEffect
        val savedColor = initialResumeState.selectedColorNumber
        val savedExists = geom.palette.any { it.number == savedColor }
        val savedHasUnfinished = savedExists &&
            geom.regions.any { it.colorNumber == savedColor && it.id !in safeFilledRegions }
        val resolvedColor = when {
            savedHasUnfinished -> savedColor
            else -> geom.palette.firstOrNull { swatch ->
                geom.regions.any { it.colorNumber == swatch.number && it.id !in safeFilledRegions }
            }?.number ?: if (savedExists) savedColor else (geom.palette.firstOrNull()?.number ?: 1)
        }
        selectedColorNumber = resolvedColor
        val targetIdx = visiblePalette.indexOfFirst { it.number == resolvedColor }
        if (targetIdx in visiblePalette.indices) {
            runCatching { paletteListState.scrollToItem(targetIdx) }
            runCatching { paletteGridState.scrollToItem(targetIdx) }
        }
    }

    // Restore exact pan position once the canvas has measured its size
    LaunchedEffect(artwork.id, canvasSize) {
        if (!restoredPan && canvasSize.width > 0 && canvasSize.height > 0) {
            if (scale > 1.01f && (initialResumeState.normalizedPanX != 0f || initialResumeState.normalizedPanY != 0f)) {
                panOffset = clampPan(
                    Offset(
                        x = initialResumeState.normalizedPanX * canvasSize.width,
                        y = initialResumeState.normalizedPanY * canvasSize.height
                    ),
                    scale
                )
            }
            restoredPan = true
        }
    }

    // Continuously persist exact resume state (debounced during smooth 60fps gestures + immediate on pause/dispose)
    val latestSaveResumeState by rememberUpdatedState(onSaveResumeState)
    val latestResumeSnapshot by rememberUpdatedState(
        CanvasResumeState(
            selectedColorNumber = selectedColorNumber,
            scale = scale,
            normalizedPanX = if (canvasSize.width > 0) panOffset.x / canvasSize.width else initialResumeState.normalizedPanX,
            normalizedPanY = if (canvasSize.height > 0) panOffset.y / canvasSize.height else initialResumeState.normalizedPanY,
            hideCompletedColors = hideCompletedColors
        )
    )

    LaunchedEffect(artwork.id, selectedColorNumber, scale, panOffset, hideCompletedColors, canvasSize) {
        delay(240L)
        if (!isTimelapsePlaying) {
            latestSaveResumeState(latestResumeSnapshot)
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(artwork.id, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                latestSaveResumeState(latestResumeSnapshot)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            latestSaveResumeState(latestResumeSnapshot)
        }
    }

    fun focusOnRegion(region: PaintRegion) {
        if (canvasSize.width == 0 || canvasSize.height == 0) return
        val boardSize = min(canvasSize.width, canvasSize.height).toFloat() * 0.94f
        val boardLeft = (canvasSize.width - boardSize) / 2f
        val boardTop = (canvasSize.height - boardSize) / 2f
        val ptX = boardLeft + (region.labelPos.x / 1000f) * boardSize
        val ptY = boardTop + (region.labelPos.y / 1000f) * boardSize
        val targetScale = (76f / region.labelRadius.coerceAtLeast(6f)).coerceIn(2.6f, 8.0f)
        val cx = canvasSize.width / 2f
        val cy = canvasSize.height / 2f
        scale = targetScale
        panOffset = clampPan(
            Offset(
                x = (cx - ptX) * targetScale,
                y = (cy - ptY) * targetScale
            ),
            targetScale
        )
    }

    // Visible set (timelapse vs active progress)
    val visibleSet = remember(loadedGeometry, safeFilledRegions, isTimelapsePlaying, timelapseCount) {
        if (isTimelapsePlaying && loadedGeometry != null) {
            val lim = timelapseCount.coerceIn(0, loadedGeometry.regions.size)
            HashSet<Int>(lim * 2).apply {
                for (i in 0 until lim) add(loadedGeometry.regions[i].id)
            }
        } else {
            safeFilledRegions
        }
    }

    // Pre-build border-clean Full-HD Light & Shadow shader + crisp coloring-book ink linework OFF UI thread
    var hdShadingState by remember(artwork.id) { mutableStateOf<HdShadingOverlayState?>(null) }

    LaunchedEffect(artwork.id, vectorCache, loadedBitmap) {
        val vc = vectorCache ?: return@LaunchedEffect
        val sourceBmp = loadedBitmap?.asAndroidBitmap() ?: return@LaunchedEffect
        if (hdShadingState != null) return@LaunchedEffect
        val built = withContext(Dispatchers.Default) {
            runCatching {
                val overlayBmp = buildHdShadingOverlayBitmap(vc, sourceBmp)
                val inkBmp = buildInkLineworkBitmap(sourceBmp)
                val shaderMatrix = Matrix().apply {
                    setScale(1000f / overlayBmp.width.toFloat(), 1000f / overlayBmp.height.toFloat())
                }
                val bmpShader = BitmapShader(overlayBmp, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
                    setLocalMatrix(shaderMatrix)
                }
                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                    style = Paint.Style.FILL
                    shader = bmpShader
                }
                val inkPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                HdShadingOverlayState(
                    overlayBitmap = overlayBmp,
                    overlayPaint = paint,
                    inkBitmap = inkBmp,
                    inkPaint = inkPaint
                )
            }.getOrNull()
        }
        hdShadingState = built
    }

    // Pre-built seamless repeating diagonal hatch shader + reusable native paints (zero per-frame allocations)
    val hatchShader = remember {
        val tile = 20
        val hb = Bitmap.createBitmap(tile, tile, Bitmap.Config.ARGB_8888)
        val hc = android.graphics.Canvas(hb)
        val lp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color(0xFFCBBEE6).toArgb()
            strokeWidth = 2.0f
            style = Paint.Style.STROKE
        }
        hc.drawLine(0f, tile.toFloat(), tile.toFloat(), 0f, lp)
        hc.drawLine(-tile / 2f, tile / 2f, tile / 2f, -tile / 2f, lp)
        hc.drawLine(tile / 2f, tile * 1.5f, tile * 1.5f, tile / 2f, lp)
        BitmapShader(hb, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
    }
    val hatchMatrix = remember { Matrix() }
    val inkDstRect = remember { android.graphics.RectF(0f, 0f, 1000f, 1000f) }
    val paintedFillPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL_AND_STROKE
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
        }
    }
    val unpaintedMaskPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color(0xFFFFFEFC).toArgb()
        }
    }
    val activeFillPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color(0xFFEDE8F8).toArgb()
        }
    }
    val activeHatchPaint = remember(hatchShader) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            shader = hatchShader
        }
    }
    // Ultra-discreet, firm light-gray zone dividers (Happy Color style — vanish once painted)
    val baseOutlinePaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color(0xFFC9C3D4).toArgb()
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
        }
    }
    val activeOutlinePaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color(0xFF685296).toArgb()
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
        }
    }

    val numberHaloPaint = remember(density) {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            style = Paint.Style.STROKE
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
            color = Color(0xECFFFEFC).toArgb()
        }
    }
    val numberPaint = remember(density) {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }

    val scaffoldInsets = if (hasExternalTopBanner) {
        WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
    } else {
        WindowInsets.safeDrawing
    }

    val latestGeometry by rememberUpdatedState(loadedGeometry)
    val latestVectorCache by rememberUpdatedState(vectorCache)
    val latestRegionsByColor by rememberUpdatedState(regionsByColor)
    val latestSelectedColor by rememberUpdatedState(selectedColorNumber)
    val latestIsTimelapse by rememberUpdatedState(isTimelapsePlaying)
    val latestIsComplete by rememberUpdatedState(isArtworkComplete)
    val latestOnPaintRegion by rememberUpdatedState(onPaintRegion)

    fun handleSwatchTap(num: Int) {
        guidanceText = null
        guidanceColorNumber = null
        if (num == selectedColorNumber) {
            // Happy Color signature: tapping the already-selected color locates & zooms to next unpainted region!
            val nextRegion = regionsByColor[num]?.firstOrNull {
                it.id in localFilledMask.indices && !localFilledMask[it.id]
            }
            if (nextRegion != null) {
                hintedRegionId = nextRegion.id
                focusOnRegion(nextRegion)
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        } else {
            selectedColorNumber = num
            hintedRegionId = null
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isLandscapeTablet = maxWidth >= 840.dp && maxWidth > maxHeight
        val isWidePortrait = maxWidth >= 600.dp && !isLandscapeTablet

        Scaffold(
            contentWindowInsets = scaffoldInsets,
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (!hasExternalTopBanner) Modifier.statusBarsPadding() else Modifier)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onNavigateBack,
                                modifier = Modifier.testTag("canvas_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Voltar à galeria"
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = artwork.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${(completionFraction * 100).toInt()}% • $effectiveFilledCount/$totalRegions áreas",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (scale > 1.05f) {
                                IconButton(
                                    onClick = {
                                        scale = 1f
                                        panOffset = Offset.Zero
                                    },
                                    modifier = Modifier.testTag("canvas_reset_zoom_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CenterFocusStrong,
                                        contentDescription = "Centralizar tela"
                                    )
                                }
                            }

                            IconButton(
                                onClick = onToggleTheme,
                                modifier = Modifier.testTag("canvas_theme_toggle_button")
                            ) {
                                Icon(
                                    imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                    contentDescription = if (isDarkTheme) "Alternar para tema claro" else "Alternar para tema escuro",
                                    tint = if (isDarkTheme) extraColors.coinAccent else MaterialTheme.colorScheme.onSurface
                                )
                            }

                            if (isArtworkComplete) {
                                IconButton(
                                    onClick = { isTimelapsePlaying = true },
                                    modifier = Modifier.testTag("canvas_timelapse_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = "Assistir timelapse",
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                IconButton(
                                    onClick = { showResetDialog = true },
                                    modifier = Modifier.testTag("canvas_repaint_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "Pintar de novo"
                                    )
                                }
                            } else if (loadedGeometry != null) {
                                IconButton(
                                    onClick = {
                                        onConsumeHint {
                                            val targetRegion =
                                                regionsByColor[selectedColorNumber]?.firstOrNull {
                                                    it.id in localFilledMask.indices && !localFilledMask[it.id]
                                                } ?: loadedGeometry.regions.firstOrNull {
                                                    it.id in localFilledMask.indices && !localFilledMask[it.id]
                                                }
                                            if (targetRegion != null) {
                                                selectedColorNumber = targetRegion.colorNumber
                                                hintedRegionId = targetRegion.id
                                                focusOnRegion(targetRegion)
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            }
                                        }
                                    },
                                    modifier = Modifier.testTag("canvas_hint_button")
                                ) {
                                    BadgedBox(
                                        badge = {
                                            Badge(
                                                containerColor = MarigoldGold,
                                                contentColor = Color(0xFF251D2C)
                                            ) {
                                                Text(
                                                    text = hintsAvailable.toString(),
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.TipsAndUpdates,
                                            contentDescription = "Usar dica para encontrar área",
                                            tint = extraColors.coinAccent
                                        )
                                    }
                                }
                            }
                        }
                        LinearProgressIndicator(
                            progress = { completionFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp),
                            color = if (isArtworkComplete) extraColors.successAccent else MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                }
            },
            bottomBar = {
                if (!isLandscapeTablet && loadedGeometry != null) {
                    if (!isArtworkComplete) {
                        ColorPaletteDock(
                            allPalette = loadedGeometry.palette,
                            visiblePalette = visiblePalette,
                            colorProgressMap = colorProgressMap,
                            remainingColorsCount = remainingColorsCount,
                            selectedColorNumber = selectedColorNumber,
                            hideCompletedColors = hideCompletedColors,
                            onToggleHideCompleted = { hideCompletedColors = !hideCompletedColors },
                            listState = paletteListState,
                            constrainWidth = isWidePortrait,
                            onSelectColor = ::handleSwatchTap
                        )
                    } else {
                        CompletedActionBar(
                            isTimelapsePlaying = isTimelapsePlaying,
                            constrainWidth = isWidePortrait,
                            onPlayTimelapse = { isTimelapsePlaying = true },
                            onRepaint = { showResetDialog = true },
                            onBackToGallery = onNavigateBack
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(extraColors.canvasStageBg)
                        .onSizeChanged { canvasSize = it }
                .pointerInput(artwork.id) {
                    awaitEachGesture {
                        val firstDown = awaitFirstDown(requireUnconsumed = false)
                        var totalPanDistance = 0f
                        var isMultiTouch = false
                        val downPos = firstDown.position

                        do {
                            val event = awaitPointerEvent()
                            val pressedCount = event.changes.count { it.pressed }
                            if (pressedCount > 1) isMultiTouch = true

                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()
                            if (zoomChange != 1f || panChange != Offset.Zero) {
                                totalPanDistance += panChange.getDistance()
                                if (isMultiTouch || scale > 1.02f || zoomChange != 1f) {
                                    val newScale = (scale * zoomChange).coerceIn(1f, 10.0f)
                                    val centroid = event.calculateCentroid(useCurrent = false)
                                    val cx = canvasSize.width / 2f
                                    val cy = canvasSize.height / 2f
                                    val scaleRatio = newScale / scale
                                    val adjustedPan = Offset(
                                        x = (panOffset.x + cx - centroid.x) * scaleRatio - (cx - centroid.x) + panChange.x,
                                        y = (panOffset.y + cy - centroid.y) * scaleRatio - (cy - centroid.y) + panChange.y
                                    )
                                    scale = newScale
                                    panOffset = if (newScale <= 1.01f) Offset.Zero else clampPan(adjustedPan, newScale)
                                }
                            }
                            event.changes.forEach { if (it.pressed) it.consume() }
                        } while (event.changes.any { it.pressed })

                        val geom = latestGeometry
                        if (geom != null && !isMultiTouch && totalPanDistance < 28f && !latestIsTimelapse && !latestIsComplete) {
                            val w = canvasSize.width.toFloat()
                            val h = canvasSize.height.toFloat()
                            if (w > 0f && h > 0f) {
                                val boardSize = min(w, h) * 0.94f
                                val boardLeft = (w - boardSize) / 2f
                                val boardTop = (h - boardSize) / 2f
                                val cx = w / 2f
                                val cy = h / 2f

                                val unzoomedX = (downPos.x - cx - panOffset.x) / scale + cx
                                val unzoomedY = (downPos.y - cy - panOffset.y) / scale + cy
                                val artX = ((unzoomedX - boardLeft) / boardSize) * 1000f
                                val artY = ((unzoomedY - boardTop) / boardSize) * 1000f
                                val tapPt = Vec2(artX, artY)

                                if (artX in -18f..1018f && artY in -18f..1018f) {
                                    val curColor = latestSelectedColor
                                    // O(1) 8x8 spatial bucket lookup instead of linear scan across 1,100 regions!
                                    val candidates = geom.spatialGrid.candidateIndicesAt(artX, artY)
                                    var hitRegion: PaintRegion? = null
                                    var fallbackOther: PaintRegion? = null
                                    for (idx in candidates) {
                                        val r = geom.regions[idx]
                                        val unfilled = r.id in localFilledMask.indices && !localFilledMask[r.id]
                                        if (RegionGeometry.pointInRegion(tapPt, r)) {
                                            if (r.colorNumber == curColor && unfilled) {
                                                hitRegion = r
                                                break
                                            } else if (fallbackOther == null && unfilled) {
                                                fallbackOther = r
                                            }
                                        }
                                    }
                                    if (hitRegion == null) hitRegion = fallbackOther

                                    // Tight forgiving snap ONLY for genuinely small/narrow areas of the active color
                                    // Never hijacks a deliberate tap inside a different color's large region!
                                    if (hitRegion == null || hitRegion.colorNumber != curColor || localFilledMask[hitRegion.id]) {
                                        val snapRadius = (18f / scale).coerceIn(6f, 20f)
                                        var bestTiny: PaintRegion? = null
                                        var bestDist = Float.MAX_VALUE
                                        val matchingList = latestRegionsByColor[curColor]
                                        if (matchingList != null) {
                                            for (region in matchingList) {
                                                if (region.id !in localFilledMask.indices || localFilledMask[region.id]) continue
                                                if (region.labelRadius > 18f) continue
                                                val d = hypot(region.labelPos.x - tapPt.x, region.labelPos.y - tapPt.y)
                                                if (d <= (region.labelRadius + snapRadius) && d < bestDist) {
                                                    bestDist = d
                                                    bestTiny = region
                                                }
                                            }
                                        }
                                        if (bestTiny != null) {
                                            hitRegion = bestTiny
                                        }
                                    }

                                    if (hitRegion != null && hitRegion.id in localFilledMask.indices && !localFilledMask[hitRegion.id]) {
                                        if (hitRegion.colorNumber == curColor) {
                                            if (latestVectorCache != null) {
                                                // SYNCHRONOUS 0-ms vector fill — renders razor-sharp on the very next frame!
                                                localFilledMask[hitRegion.id] = true
                                                if (curColor in localDoneByColor.indices) localDoneByColor[curColor]++
                                                localFilledTotal++
                                                localFillTick++
                                                guidanceText = null
                                                guidanceColorNumber = null
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                triggerSplash(hitRegion, tapPt)
                                                latestOnPaintRegion(hitRegion.id)
                                            }
                                        } else {
                                            guidanceColorNumber = hitRegion.colorNumber
                                            guidanceText = "Cor #${hitRegion.colorNumber} • Toque aqui p/ trocar"
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
        ) {
            if (loadError != null) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = loadError.orEmpty(),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = { reloadTrigger++ },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Text("Tentar novamente")
                    }
                }
            } else if (loadedGeometry == null || vectorCache == null) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Preparando tela Full HD...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                val vc = vectorCache!!
                val shadingState = hdShadingState
                val hdOverlayPaint = shadingState?.overlayPaint
                // Silky 60-120fps Happy Color Vector Canvas:
                // 1) Smooth corner-aware Bézier vector fills + silky interior lighting
                // 2) Ultra-discreet unpainted color-zone borders
                // 3) Crisp hand-drawn black-ink linework overlay across unpainted & painted areas
                // 4) Crisp haloed screen-space numbers
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("coloring_canvas")
                ) {
                    // Observe immediate local fill tick, timelapse updates & HD shading readiness
                    val tick = localFillTick
                    val w = size.width
                    val h = size.height
                    val boardSize = min(w, h) * 0.94f
                    val boardLeft = (w - boardSize) / 2f
                    val boardTop = (h - boardSize) / 2f
                    val cx = w / 2f
                    val cy = h / 2f
                    val unitScale = (boardSize / 1000f) * scale
                    val originX = (boardLeft - cx) * scale + cx + panOffset.x
                    val originY = (boardTop - cy) * scale + cy + panOffset.y
                    val paperDim = boardSize * scale

                    // Paper drop shadow & crisp white paper canvas
                    drawRect(
                        color = Color.Black.copy(alpha = 0.10f),
                        topLeft = Offset(originX + 6f, originY + 10f),
                        size = Size(paperDim, paperDim)
                    )
                    drawRect(
                        color = Color(0xFFFFFEFC),
                        topLeft = Offset(originX, originY),
                        size = Size(paperDim, paperDim)
                    )

                    // Viewport bounds in normalized 0..1000 canvas space for tight O(1) culling
                    val visMinX = ((-originX) / unitScale - 8f).coerceIn(0f, 1000f)
                    val visMaxX = ((w - originX) / unitScale + 8f).coerceIn(0f, 1000f)
                    val visMinY = ((-originY) / unitScale - 8f).coerceIn(0f, 1000f)
                    val visMaxY = ((h - originY) / unitScale + 8f).coerceIn(0f, 1000f)

                    val showAllComplete = isArtworkComplete && !isTimelapsePlaying
                    val activeIds = if (!showAllComplete && !isTimelapsePlaying && selectedColorNumber in vc.colorRegionIds.indices) {
                        vc.colorRegionIds[selectedColorNumber]
                    } else {
                        null
                    }

                    val totalCount = vc.regionPaths.size
                    val rPaths = vc.regionPaths
                    val rMinX = vc.regionMinX
                    val rMaxX = vc.regionMaxX
                    val rMinY = vc.regionMinY
                    val rMaxY = vc.regionMaxY
                    val cNumArr = vc.regionColorNumbers
                    val colorArgbArr = vc.colorArgbByNumber
                    val hasAnyPainted = showAllComplete ||
                        (if (isTimelapsePlaying) visibleSet.isNotEmpty() else effectiveFilledCount > 0)

                    withTransform({
                        translate(left = originX, top = originY)
                        scale(scaleX = unitScale, scaleY = unitScale, pivot = Offset.Zero)
                    }) {
                        val nc = drawContext.canvas.nativeCanvas

                        // 1. Visible PAINTED regions: exact swatch smooth Bézier vectors + silky interior light/shadow
                        if (hasAnyPainted && tick >= 0) {
                            paintedFillPaint.strokeWidth = (0.75f / unitScale).coerceIn(0.05f, 1.0f)
                            for (id in 0 until totalCount) {
                                val painted = showAllComplete ||
                                    if (isTimelapsePlaying) (id in visibleSet) else localFilledMask[id]
                                if (!painted) continue
                                if (rMaxX[id] < visMinX || rMinX[id] > visMaxX ||
                                    rMaxY[id] < visMinY || rMinY[id] > visMaxY
                                ) continue

                                val rPath = rPaths[id]
                                val cNum = cNumArr[id]
                                paintedFillPaint.color = if (cNum in colorArgbArr.indices) {
                                    colorArgbArr[cNum]
                                } else {
                                    android.graphics.Color.LTGRAY
                                }
                                nc.drawPath(rPath, paintedFillPaint)
                                if (hdOverlayPaint != null) {
                                    nc.drawPath(rPath, hdOverlayPaint)
                                }
                            }
                        }

                        // 2. Visible UNPAINTED regions: exact border trim + active tint + discreet light-gray zone lines
                        val baseStroke = (0.90f / unitScale).coerceIn(0.06f, 1.15f)
                        if (!showAllComplete) {
                            baseOutlinePaint.strokeWidth = baseStroke
                            val hasActive = activeIds != null && activeIds.isNotEmpty()
                            if (hasActive) {
                                val hs = 1f / scale.coerceIn(1f, 3.5f)
                                hatchMatrix.setScale(hs, hs)
                                hatchShader.setLocalMatrix(hatchMatrix)
                            }
                            for (id in 0 until totalCount) {
                                val painted = if (isTimelapsePlaying) (id in visibleSet) else localFilledMask[id]
                                if (painted) continue
                                if (rMaxX[id] < visMinX || rMinX[id] > visMaxX ||
                                    rMaxY[id] < visMinY || rMinY[id] > visMaxY
                                ) continue

                                val rPath = rPaths[id]
                                if (hasAnyPainted) {
                                    nc.drawPath(rPath, unpaintedMaskPaint)
                                }
                                if (hasActive && cNumArr[id] == selectedColorNumber) {
                                    nc.drawPath(rPath, activeFillPaint)
                                    nc.drawPath(rPath, activeHatchPaint)
                                }
                                nc.drawPath(rPath, baseOutlinePaint)
                            }
                        }

                        // 3. Crisp hand-drawn black-ink coloring-book linework overlay ON TOP of both unpainted & painted!
                        if (shadingState != null) {
                            nc.drawBitmap(shadingState.inkBitmap, null, inkDstRect, shadingState.inkPaint)
                        }

                        // 4. Firm purple outline highlight on active unfilled shapes (clearly visible above ink lines)
                        if (!showAllComplete && activeIds != null && activeIds.isNotEmpty()) {
                            activeOutlinePaint.strokeWidth = (1.35f / unitScale).coerceIn(0.12f, 1.85f)
                            for (rid in activeIds) {
                                val painted = if (isTimelapsePlaying) (rid in visibleSet) else localFilledMask[rid]
                                if (painted) continue
                                if (rMaxX[rid] < visMinX || rMinX[rid] > visMaxX ||
                                    rMaxY[rid] < visMinY || rMinY[rid] > visMaxY
                                ) continue
                                nc.drawPath(rPaths[rid], activeOutlinePaint)
                            }
                        }
                    }

                    // 5. Viewport-culled crisp screen-space numbers with clean paper halo (zero per-frame allocations!)
                    if (!isArtworkComplete && !isTimelapsePlaying && tick >= 0) {
                        val nativeCanvas = drawContext.canvas.nativeCanvas
                        val selectedClrArgb = Color(0xFF1F172C).toArgb()
                        val defaultClrArgb = Color(0xFF4F465E).toArgb()
                        val totalCount = vc.regionPaths.size
                        val lxArr = vc.labelX
                        val lyArr = vc.labelY
                        val lrArr = vc.labelR
                        val cNumArr = vc.regionColorNumbers
                        val lblArr = vc.colorLabels

                        for (id in 0 until totalCount) {
                            val rx = lxArr[id]
                            if (rx < visMinX || rx > visMaxX) continue
                            val ry = lyArr[id]
                            if (ry < visMinY || ry > visMaxY) continue
                            if (localFilledMask[id]) continue

                            val cNum = cNumArr[id]
                            val isSelected = cNum == selectedColorNumber
                            val screenRadius = lrArr[id] * unitScale
                            val lx = originX + rx * unitScale
                            val ly = originY + ry * unitScale

                            if (screenRadius >= 7.2f || (isSelected && screenRadius >= 3.8f)) {
                                val digitScale = if (cNum >= 100) 0.72f else 0.88f
                                val fontSizePx = (screenRadius * digitScale).coerceIn(11f, 34f)
                                val baselineY = ly + fontSizePx * 0.35f
                                numberHaloPaint.textSize = fontSizePx
                                numberHaloPaint.strokeWidth = (fontSizePx * 0.22f).coerceIn(2.2f, 5.5f)
                                nativeCanvas.drawText(lblArr[id], lx, baselineY, numberHaloPaint)
                                numberPaint.textSize = fontSizePx
                                numberPaint.color = if (isSelected) selectedClrArgb else defaultClrArgb
                                nativeCanvas.drawText(lblArr[id], lx, baselineY, numberPaint)
                            }
                        }
                    }
                }

                // Isolated lightweight 60-120fps overlay Canvas for splash ripple & hint spotlight!
                // Never forces the heavy 1,100-region main canvas to re-draw during animations.
                if (activeSplash != null || hintedRegionId != null) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val boardSize = min(w, h) * 0.94f
                        val boardLeft = (w - boardSize) / 2f
                        val boardTop = (h - boardSize) / 2f
                        val cx = w / 2f
                        val cy = h / 2f
                        val unitScale = (boardSize / 1000f) * scale
                        val originX = (boardLeft - cx) * scale + cx + panOffset.x
                        val originY = (boardTop - cy) * scale + cy + panOffset.y

                        val splash = activeSplash
                        if (splash != null && splashProgress.value < 1f) {
                            val p = splashProgress.value
                            val alpha = (1f - p) * 0.55f
                            val sx = originX + splash.center.x * unitScale
                            val sy = originY + splash.center.y * unitScale
                            drawCircle(
                                color = splash.accentColor.copy(alpha = alpha),
                                radius = ((splash.maxRadius * (0.25f + 0.75f * p)) * unitScale).coerceAtLeast(8f),
                                center = Offset(sx, sy),
                                style = Stroke(width = 5f)
                            )
                        }

                        val activeHintId = hintedRegionId
                        if (activeHintId != null && activeHintId in vc.labelX.indices) {
                            val lx = originX + vc.labelX[activeHintId] * unitScale
                            val ly = originY + vc.labelY[activeHintId] * unitScale
                            val screenRadius = vc.labelR[activeHintId] * unitScale
                            val currentHintPulse = hintPulseAnim.value
                            val baseR = screenRadius.coerceIn(22f, 64f)
                            drawCircle(
                                color = MarigoldGold.copy(alpha = 0.28f),
                                radius = baseR * currentHintPulse * 1.38f,
                                center = Offset(lx, ly)
                            )
                            drawCircle(
                                color = MarigoldGold,
                                radius = baseR * currentHintPulse,
                                center = Offset(lx, ly),
                                style = Stroke(width = 5f)
                            )
                        }
                    }
                }
            }

            // Floating gentle guidance pill (clickable to jump straight to tapped color!)
            androidx.compose.animation.AnimatedVisibility(
                visible = guidanceText != null,
                enter = fadeIn() + slideInVertically { -it },
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.inverseSurface,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable {
                            guidanceColorNumber?.let { targetColor ->
                                selectedColorNumber = targetColor
                                hintedRegionId = null
                                guidanceText = null
                                guidanceColorNumber = null
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                        .testTag("guidance_switch_color_pill")
                ) {
                    Text(
                        text = guidanceText.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.inverseOnSurface,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }

            // Zoom tip pill when at 1x on detailed artworks
            if (!isArtworkComplete && scale <= 1.02f && totalRegions >= 90 && guidanceText == null && loadedGeometry != null) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 10.dp)
                ) {
                    Text(
                        text = "Use dois dedos para dar zoom nos detalhes",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }

            // Celebration overlay when artwork finishes
            androidx.compose.animation.AnimatedVisibility(
                visible = completionEvent != null,
                enter = fadeIn() + scaleIn(initialScale = 0.9f),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.Center)
            ) {
                completionEvent?.let { event ->
                    CompletionCelebrationOverlay(
                        event = event,
                        onWatchTimelapse = {
                            onDismissCompletionEvent()
                            isTimelapsePlaying = true
                        },
                        onContinue = onDismissCompletionEvent
                    )
                }
            }
        }

                if (isLandscapeTablet && loadedGeometry != null) {
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    if (!isArtworkComplete) {
                        TabletPaletteSidePanel(
                            allPalette = loadedGeometry.palette,
                            visiblePalette = visiblePalette,
                            colorProgressMap = colorProgressMap,
                            remainingColorsCount = remainingColorsCount,
                            selectedColorNumber = selectedColorNumber,
                            hideCompletedColors = hideCompletedColors,
                            onToggleHideCompleted = { hideCompletedColors = !hideCompletedColors },
                            gridState = paletteGridState,
                            onSelectColor = ::handleSwatchTap
                        )
                    } else {
                        CompletedActionSidePanel(
                            isTimelapsePlaying = isTimelapsePlaying,
                            onPlayTimelapse = { isTimelapsePlaying = true },
                            onRepaint = { showResetDialog = true },
                            onBackToGallery = onNavigateBack
                        )
                    }
                }
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Pintar novamente?") },
            text = {
                Text("Isso vai limpar todas as cores desta tela para você começar do zero. Suas moedas e conquistas permanecem salvas.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetDialog = false
                        onResetArtwork()
                    }
                ) {
                    Text("Limpar tela")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun ColorPaletteDock(
    allPalette: List<PaletteColor>,
    visiblePalette: List<PaletteColor>,
    colorProgressMap: Map<Int, Pair<Int, Int>>,
    remainingColorsCount: Int,
    selectedColorNumber: Int,
    hideCompletedColors: Boolean,
    onToggleHideCompleted: () -> Unit,
    listState: androidx.compose.foundation.lazy.LazyListState,
    constrainWidth: Boolean,
    onSelectColor: (Int) -> Unit
) {
    val activeSwatch = allPalette.firstOrNull { it.number == selectedColorNumber }
    val (activeDone, activeTotal) = colorProgressMap[selectedColorNumber] ?: (0 to 0)

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .then(if (constrainWidth) Modifier.widthIn(max = 760.dp) else Modifier)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(top = 6.dp, bottom = 12.dp)
            ) {
                if (activeSwatch != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(13.dp)
                                    .clip(CircleShape)
                                    .background(activeSwatch.color)
                                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Cor #${activeSwatch.number} • ${activeSwatch.name}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Áreas: $activeDone/$activeTotal • Faltam $remainingColorsCount/${allPalette.size} cores",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        TextButton(
                            onClick = onToggleHideCompleted,
                            modifier = Modifier.testTag("palette_toggle_completed_button")
                        ) {
                            Text(
                                text = if (hideCompletedColors) "Ver todas" else "Só faltando",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))

                LazyRow(
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(
                        items = visiblePalette,
                        key = { it.number },
                        contentType = { "palette_swatch" }
                    ) { swatch ->
                        val (doneCount, totalCount) = colorProgressMap[swatch.number] ?: (0 to 0)
                        val progress = if (totalCount == 0) 1f else doneCount.toFloat() / totalCount
                        val isComplete = totalCount > 0 && doneCount >= totalCount
                        val isSelected = swatch.number == selectedColorNumber

                        ColorSwatchItem(
                            swatch = swatch,
                            progress = progress,
                            isComplete = isComplete,
                            isSelected = isSelected,
                            onClick = { onSelectColor(swatch.number) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TabletPaletteSidePanel(
    allPalette: List<PaletteColor>,
    visiblePalette: List<PaletteColor>,
    colorProgressMap: Map<Int, Pair<Int, Int>>,
    remainingColorsCount: Int,
    selectedColorNumber: Int,
    hideCompletedColors: Boolean,
    onToggleHideCompleted: () -> Unit,
    gridState: LazyGridState,
    onSelectColor: (Int) -> Unit
) {
    val activeSwatch = allPalette.firstOrNull { it.number == selectedColorNumber }
    val (activeDone, activeTotal) = colorProgressMap[selectedColorNumber] ?: (0 to 0)

    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .width(276.dp)
            .fillMaxHeight()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (activeSwatch != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(activeSwatch.color)
                                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Cor #${activeSwatch.number}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = activeSwatch.name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Áreas: $activeDone/$activeTotal • Restam $remainingColorsCount/${allPalette.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    TextButton(
                        onClick = onToggleHideCompleted,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("palette_toggle_completed_button")
                    ) {
                        Text(
                            text = if (hideCompletedColors) "Ver todas as cores" else "Mostrar só pendentes",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }

            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                gridItems(
                    items = visiblePalette,
                    key = { it.number },
                    contentType = { "palette_swatch" }
                ) { swatch ->
                    val (doneCount, totalCount) = colorProgressMap[swatch.number] ?: (0 to 0)
                    val progress = if (totalCount == 0) 1f else doneCount.toFloat() / totalCount
                    val isComplete = totalCount > 0 && doneCount >= totalCount
                    val isSelected = swatch.number == selectedColorNumber

                    Box(contentAlignment = Alignment.Center) {
                        ColorSwatchItem(
                            swatch = swatch,
                            progress = progress,
                            isComplete = isComplete,
                            isSelected = isSelected,
                            onClick = { onSelectColor(swatch.number) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorSwatchItem(
    swatch: PaletteColor,
    progress: Float,
    isComplete: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val extraColors = LocalAtelierColors.current
    val contentColor = if (swatch.color.luminance() > 0.55f) Color(0xFF251D2C) else Color.White
    val ringColor = if (isComplete) extraColors.successAccent else MaterialTheme.colorScheme.primary
    val numberFontSize = when {
        swatch.number >= 100 -> 13.sp
        swatch.number >= 10 -> 15.5.sp
        else -> 17.sp
    }

    Box(
        modifier = Modifier
            .size(58.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("palette_color_${swatch.number}"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = if (isSelected) 4.dp.toPx() else 2.8.dp.toPx()
            val inset = strokePx / 2f + 1.dp.toPx()
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            drawArc(
                color = if (isSelected) ringColor.copy(alpha = 0.30f) else Color.Gray.copy(alpha = 0.24f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            if (progress > 0f) {
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }

        Box(
            modifier = Modifier
                .size(if (isSelected) 46.dp else 42.dp)
                .clip(CircleShape)
                .background(swatch.color.copy(alpha = if (isComplete) 0.55f else 1f))
                .border(
                    width = if (isSelected) 2.5.dp else 1.dp,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.surface
                    } else {
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                    },
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isComplete) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Cor ${swatch.number} concluída",
                    tint = contentColor,
                    modifier = Modifier.size(20.dp)
                )
            } else {
                Text(
                    text = swatch.number.toString(),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = numberFontSize
                    ),
                    maxLines = 1,
                    color = contentColor
                )
            }
        }
    }
}

@Composable
private fun CompletedActionBar(
    isTimelapsePlaying: Boolean,
    constrainWidth: Boolean,
    onPlayTimelapse: () -> Unit,
    onRepaint: () -> Unit,
    onBackToGallery: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .then(if (constrainWidth) Modifier.widthIn(max = 680.dp) else Modifier)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = onPlayTimelapse,
                    enabled = !isTimelapsePlaying,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1.1f)
                        .height(48.dp)
                        .testTag("completed_timelapse_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Timelapse",
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = onRepaint,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("completed_repaint_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Refazer",
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Button(
                    onClick = onBackToGallery,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("completed_gallery_button")
                ) {
                    Text(
                        text = "Galeria",
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun CompletedActionSidePanel(
    isTimelapsePlaying: Boolean,
    onPlayTimelapse: () -> Unit,
    onRepaint: () -> Unit,
    onBackToGallery: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .width(260.dp)
            .fillMaxHeight()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Obra Concluída!",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Assista ao timelapse ou volte para a galeria.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(20.dp))
            FilledTonalButton(
                onClick = onPlayTimelapse,
                enabled = !isTimelapsePlaying,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("completed_timelapse_button")
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text("Assistir Timelapse")
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onRepaint,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("completed_repaint_button")
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Refazer pintura")
            }
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = onBackToGallery,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("completed_gallery_button")
            ) {
                Text("Voltar à Galeria")
            }
        }
    }
}

@Composable
private fun CompletionCelebrationOverlay(
    event: RewardBannerEvent,
    onWatchTimelapse: () -> Unit,
    onContinue: () -> Unit
) {
    val extraColors = LocalAtelierColors.current
    val confettiAnim = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        confettiAnim.animateTo(1f, animationSpec = tween(1400, easing = FastOutSlowInEasing))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val colors = listOf(CoralRose, MarigoldGold, RoyalAmethyst, EmeraldMint, Color(0xFF00B4D8))
            val cx = size.width / 2f
            val cy = size.height / 2f
            val p = confettiAnim.value
            for (i in 0 until 28) {
                val angle = (2.0 * PI * i) / 28.0
                val dist = (90f + (i % 4) * 55f) * p
                val x = cx + (dist * cos(angle)).toFloat()
                val y = cy + (dist * sin(angle)).toFloat() + p * p * 120f
                drawCircle(
                    color = colors[i % colors.size].copy(alpha = (1f - p * 0.65f).coerceAtLeast(0f)),
                    radius = (6f + (i % 3) * 3f),
                    center = Offset(x, y)
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 12.dp,
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = extraColors.coinChipBg,
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = extraColors.coinAccent,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = event.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (event.coinsEarned > 0 || event.hintsEarned > 0) {
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (event.coinsEarned > 0) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = extraColors.coinChipBg
                            ) {
                                Text(
                                    text = "+${event.coinsEarned} moedas",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = extraColors.coinChipText,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                        if (event.hintsEarned > 0) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = "+${event.hintsEarned} dicas",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = onWatchTimelapse,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("celebration_timelapse_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Assistir Timelapse")
                }
                Spacer(Modifier.height(8.dp))
                TextButton(
                    onClick = onContinue,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("celebration_continue_button")
                ) {
                    Text("Admirar pintura")
                }
            }
        }
    }
}
