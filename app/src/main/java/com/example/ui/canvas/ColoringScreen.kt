package com.example.ui.canvas

import android.graphics.Paint
import android.graphics.Typeface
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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Check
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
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
import com.example.data.CanvasResumeState
import com.example.data.artworks.PbnAssetLoader
import com.example.model.Artwork
import com.example.model.ArtworkGeometry
import com.example.model.PaintRegion
import com.example.model.PaletteColor
import com.example.model.RegionGeometry
import com.example.model.Vec2
import com.example.ui.theme.CoralRose
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.MarigoldGold
import com.example.ui.theme.RoyalAmethyst
import com.example.viewmodel.RewardBannerEvent
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

private data class SplashEffect(
    val regionId: Int,
    val center: Vec2,
    val regionPath: Path,
    val maxRadius: Float
)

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
    hasExternalTopBanner: Boolean = false
) {
    BackHandler { onNavigateBack() }

    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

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
            val bmpJob = if (fullHdBitmap == null) async { PbnAssetLoader.loadFullHdBitmap(context, artwork.drawableResId) } else null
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

    // Hint spotlight state
    var hintedRegionId by remember(artwork.id) { mutableStateOf<Int?>(null) }

    // Paint splash animation state
    var activeSplash by remember { mutableStateOf<SplashEffect?>(null) }
    val splashProgress = remember { Animatable(1f) }

    // Wrong color gentle guidance banner
    var guidanceText by remember { mutableStateOf<String?>(null) }

    // Reset dialog & Timelapse replay state
    var showResetDialog by remember { mutableStateOf(false) }
    var isTimelapsePlaying by remember { mutableStateOf(false) }
    var timelapseCount by remember { mutableIntStateOf(0) }

    val isArtworkComplete = safeFilledRegions.size >= totalRegions && totalRegions > 0
    val completionFraction = (safeFilledRegions.size.toFloat() / totalRegions.coerceAtLeast(1)).coerceIn(0f, 1f)
    val paletteListState = rememberLazyListState()

    val infiniteTransition = rememberInfiniteTransition(label = "hintPulse")
    val hintPulse by infiniteTransition.animateFloat(
        initialValue = 0.68f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hintPulseVal"
    )

    // Hide completed swatches by default (like Happy Color) so 100+ color palettes stay effortless
    var hideCompletedColors by remember(artwork.id) {
        mutableStateOf(initialResumeState.hideCompletedColors)
    }

    // Precompute done/total per color ONCE per progress change instead of per LazyRow item
    val colorProgressMap = remember(loadedGeometry, safeFilledRegions, regionsByColor) {
        val all = loadedGeometry?.palette.orEmpty()
        HashMap<Int, Pair<Int, Int>>(all.size * 2).apply {
            for (swatch in all) {
                val regs = regionsByColor[swatch.number].orEmpty()
                val done = regs.count { it.id in safeFilledRegions }
                put(swatch.number, done to regs.size)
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

    // Auto-advance to next unfinished color swatch when active color reaches 100%
    LaunchedEffect(safeFilledRegions, loadedGeometry, hideCompletedColors) {
        val geom = loadedGeometry ?: return@LaunchedEffect
        if (hintedRegionId != null && hintedRegionId in safeFilledRegions) {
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
                    paletteListState.animateScrollToItem(targetIndex)
                }
            }
        }
    }

    LaunchedEffect(guidanceText) {
        if (guidanceText != null) {
            delay(2000L)
            guidanceText = null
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
        val rPath = region.buildPath()
        val maxR = hypot(region.maxX - region.minX, region.maxY - region.minY).coerceAtLeast(90f)
        activeSplash = SplashEffect(region.id, tapCenter, rPath, maxR)
        scope.launch {
            splashProgress.snapTo(0f)
            splashProgress.animateTo(1f, animationSpec = tween(260, easing = FastOutSlowInEasing))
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
            paletteListState.scrollToItem(targetIdx)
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
            loadedGeometry.regions.take(timelapseCount).map { it.id }.toSet()
        } else {
            safeFilledRegions
        }
    }

    // Pre-built GPU vector Paths (0..1000 space) — ZERO per-frame allocations while zooming/panning!
    val filledUnionPath = remember(loadedGeometry, visibleSet, activeSplash) {
        val geom = loadedGeometry ?: return@remember null
        val splashId = activeSplash?.regionId
        Path().apply {
            fillType = PathFillType.NonZero
            for (region in geom.regions) {
                if (region.id in visibleSet && region.id != splashId) {
                    region.appendTo(this)
                }
            }
        }
    }

    val activeUnfilledPath = remember(loadedGeometry, visibleSet, selectedColorNumber, isArtworkComplete, isTimelapsePlaying) {
        val geom = loadedGeometry ?: return@remember null
        if (isArtworkComplete || isTimelapsePlaying) return@remember null
        Path().apply {
            fillType = PathFillType.NonZero
            for (region in geom.regions) {
                if (region.id !in visibleSet && region.colorNumber == selectedColorNumber) {
                    region.appendTo(this)
                }
            }
        }
    }

    val otherUnfilledOutlinePath = remember(loadedGeometry, visibleSet, selectedColorNumber, isArtworkComplete, isTimelapsePlaying) {
        val geom = loadedGeometry ?: return@remember null
        if (isArtworkComplete && !isTimelapsePlaying) return@remember null
        Path().apply {
            fillType = PathFillType.NonZero
            for (region in geom.regions) {
                if (region.id !in visibleSet && (isTimelapsePlaying || region.colorNumber != selectedColorNumber)) {
                    region.appendTo(this)
                }
            }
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

    Scaffold(
        contentWindowInsets = scaffoldInsets,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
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
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${(completionFraction * 100).toInt()}% • ${safeFilledRegions.size}/$totalRegions áreas • Full HD",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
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

                        if (isArtworkComplete) {
                            IconButton(
                                onClick = { isTimelapsePlaying = true },
                                modifier = Modifier.testTag("canvas_timelapse_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Assistir timelapse",
                                    tint = RoyalAmethyst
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
                                            regionsByColor[selectedColorNumber]?.firstOrNull { it.id !in safeFilledRegions }
                                                ?: loadedGeometry.regions.firstOrNull { it.id !in safeFilledRegions }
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
                                        tint = MarigoldGold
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
                        color = if (isArtworkComplete) EmeraldMint else CoralRose,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            }
        },
        bottomBar = {
            if (loadedGeometry != null) {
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
                        onSelectColor = { num ->
                            selectedColorNumber = num
                            hintedRegionId = null
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    )
                } else {
                    CompletedActionBar(
                        isTimelapsePlaying = isTimelapsePlaying,
                        onPlayTimelapse = { isTimelapsePlaying = true },
                        onRepaint = { showResetDialog = true },
                        onBackToGallery = onNavigateBack
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .onSizeChanged { canvasSize = it }
                .pointerInput(artwork.id, loadedGeometry, selectedColorNumber, filledRegions, isTimelapsePlaying) {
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

                        val geom = loadedGeometry
                        if (geom != null && !isMultiTouch && totalPanDistance < 24f && !isTimelapsePlaying && !isArtworkComplete) {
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

                                if (artX in -15f..1015f && artY in -15f..1015f) {
                                    // Prioritize an unfilled region matching the selected color first
                                    var hitRegion = regionsByColor[selectedColorNumber]?.firstOrNull { region ->
                                        region.id !in safeFilledRegions && RegionGeometry.pointInRegion(tapPt, region)
                                    } ?: geom.regions.firstOrNull { region ->
                                        RegionGeometry.pointInRegion(tapPt, region)
                                    }

                                    // Forgiving snap for small matching areas
                                    if (hitRegion == null || hitRegion.colorNumber != selectedColorNumber || hitRegion.id in safeFilledRegions) {
                                        val forgiveness = (30f / scale).coerceAtLeast(10f)
                                        val nearbyMatch = regionsByColor[selectedColorNumber]?.firstOrNull { region ->
                                            region.id !in safeFilledRegions &&
                                                hypot(region.labelPos.x - tapPt.x, region.labelPos.y - tapPt.y) <=
                                                (region.labelRadius + forgiveness)
                                        }
                                        if (nearbyMatch != null) {
                                            hitRegion = nearbyMatch
                                        }
                                    }

                                    if (hitRegion != null && hitRegion.id !in safeFilledRegions) {
                                        if (hitRegion.colorNumber == selectedColorNumber) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            triggerSplash(hitRegion, tapPt)
                                            onPaintRegion(hitRegion.id)
                                        } else {
                                            guidanceText = "Esta área é a cor #${hitRegion.colorNumber}"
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
                        colors = ButtonDefaults.buttonColors(containerColor = CoralRose)
                    ) {
                        Text("Tentar novamente")
                    }
                }
            } else if (loadedGeometry == null || loadedBitmap == null) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = CoralRose)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Preparando tela Full HD...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                // Full-HD Seamless Vector-Clipped Paint-By-Number Canvas
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("coloring_canvas")
                ) {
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

                    withTransform({
                        translate(left = originX, top = originY)
                        scale(scaleX = unitScale, scaleY = unitScale, pivot = Offset.Zero)
                    }) {
                        if (isArtworkComplete && !isTimelapsePlaying) {
                            // Pure seamless 1024x1024 Full-HD Masterpiece!
                            drawImage(
                                image = loadedBitmap,
                                dstOffset = IntOffset.Zero,
                                dstSize = IntSize(1000, 1000),
                                filterQuality = FilterQuality.High
                            )
                        } else {
                            // 1. All filled regions revealed seamlessly in Full HD in ONE GPU pass!
                            if (filledUnionPath != null && visibleSet.isNotEmpty()) {
                                clipPath(filledUnionPath) {
                                    drawImage(
                                        image = loadedBitmap,
                                        dstOffset = IntOffset.Zero,
                                        dstSize = IntSize(1000, 1000),
                                        filterQuality = FilterQuality.High
                                    )
                                }
                            }

                            // 2. Active splash reveal animation unveiling Full-HD art inside the organic shape!
                            val splash = activeSplash
                            if (splash != null && splashProgress.value < 1f) {
                                clipPath(splash.regionPath) {
                                    drawRect(
                                        color = Color(0xFFEDE8F5),
                                        topLeft = Offset.Zero,
                                        size = Size(1000f, 1000f)
                                    )
                                    val circleClip = Path().apply {
                                        addOval(
                                            androidx.compose.ui.geometry.Rect(
                                                center = Offset(splash.center.x, splash.center.y),
                                                radius = (splash.maxRadius * splashProgress.value).coerceAtLeast(1f)
                                            )
                                        )
                                    }
                                    clipPath(circleClip) {
                                        drawImage(
                                            image = loadedBitmap,
                                            dstOffset = IntOffset.Zero,
                                            dstSize = IntSize(1000, 1000),
                                            filterQuality = FilterQuality.High
                                        )
                                    }
                                }
                            }

                            // 3. Active selected color highlight (Happy Color signature diagonal lavender hatch!)
                            if (activeUnfilledPath != null) {
                                drawPath(
                                    path = activeUnfilledPath,
                                    color = Color(0xFFEAE4F6)
                                )
                                clipPath(activeUnfilledPath) {
                                    val stripeStep = (16f / scale.coerceAtMost(2.5f)).coerceIn(6f, 16f)
                                    val stripeWidth = (2.1f / scale.coerceAtMost(3.5f)).coerceIn(0.75f, 2.2f)
                                    var x = -1000f
                                    while (x < 2000f) {
                                        drawLine(
                                            color = Color(0xFFC7BDDD),
                                            start = Offset(x, 0f),
                                            end = Offset(x + 1000f, 1000f),
                                            strokeWidth = stripeWidth
                                        )
                                        x += stripeStep
                                    }
                                }
                            }

                            // 4. Silky-smooth anti-aliased vector borders (thin & crisp even at 10x zoom!)
                            val baseStroke = (1.25f / scale).coerceIn(0.22f, 1.35f)
                            if (otherUnfilledOutlinePath != null) {
                                drawPath(
                                    path = otherUnfilledOutlinePath,
                                    color = Color(0xFFA9A0B6),
                                    style = Stroke(
                                        width = baseStroke,
                                        join = StrokeJoin.Round,
                                        cap = StrokeCap.Round
                                    )
                                )
                            }
                            if (activeUnfilledPath != null) {
                                drawPath(
                                    path = activeUnfilledPath,
                                    color = Color(0xFF5D4B82),
                                    style = Stroke(
                                        width = (baseStroke * 1.45f).coerceIn(0.42f, 2.0f),
                                        join = StrokeJoin.Round,
                                        cap = StrokeCap.Round
                                    )
                                )
                            }
                        }
                    }

                    // 5. Crisp screen-space numbers & hint halo drawn on top
                    if (!isArtworkComplete && !isTimelapsePlaying) {
                        for (region in loadedGeometry.regions) {
                            if (region.id in visibleSet) continue
                            val isSelected = region.colorNumber == selectedColorNumber
                            val screenRadius = region.labelRadius * unitScale
                            val lx = originX + region.labelPos.x * unitScale
                            val ly = originY + region.labelPos.y * unitScale

                            // Cull numbers outside visible viewport for blazing speed at high zoom
                            if (lx < -60f || lx > w + 60f || ly < -60f || ly > h + 60f) continue

                            if (screenRadius >= 8.0f || (isSelected && screenRadius >= 4.2f)) {
                                val digitScale = if (region.colorNumber >= 100) 0.72f else 0.90f
                                val fontSizePx = (screenRadius * digitScale).coerceIn(11f, 36f)
                                numberPaint.textSize = fontSizePx
                                numberPaint.color = if (isSelected) {
                                    Color(0xFF231A30).toArgb()
                                } else {
                                    Color(0xFF837992).toArgb()
                                }
                                drawContext.canvas.nativeCanvas.drawText(
                                    region.colorNumber.toString(),
                                    lx,
                                    ly + fontSizePx * 0.35f,
                                    numberPaint
                                )
                            }

                            if (hintedRegionId == region.id) {
                                val baseR = screenRadius.coerceIn(22f, 64f)
                                drawCircle(
                                    color = MarigoldGold.copy(alpha = 0.28f),
                                    radius = baseR * hintPulse * 1.38f,
                                    center = Offset(lx, ly)
                                )
                                drawCircle(
                                    color = MarigoldGold,
                                    radius = baseR * hintPulse,
                                    center = Offset(lx, ly),
                                    style = Stroke(width = 5f)
                                )
                            }
                        }
                    }
                }
            }

            // Floating gentle guidance pill
            AnimatedVisibility(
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
                    shadowElevation = 4.dp
                ) {
                    Text(
                        text = guidanceText.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.inverseOnSurface,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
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
            AnimatedVisibility(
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
    onSelectColor: (Int) -> Unit
) {
    val activeSwatch = allPalette.firstOrNull { it.number == selectedColorNumber }
    val (activeDone, activeTotal) = colorProgressMap[selectedColorNumber] ?: (0 to 0)

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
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
                            color = RoyalAmethyst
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
                items(visiblePalette, key = { it.number }) { swatch ->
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

@Composable
private fun ColorSwatchItem(
    swatch: PaletteColor,
    progress: Float,
    isComplete: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val contentColor = if (swatch.color.luminance() > 0.55f) Color(0xFF251D2C) else Color.White
    val ringColor = if (isComplete) EmeraldMint else CoralRose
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
                color = if (isSelected) ringColor.copy(alpha = 0.25f) else Color.Gray.copy(alpha = 0.16f),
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
                    color = if (isSelected) Color.White else Color.Black.copy(alpha = 0.12f),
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
    onPlayTimelapse: () -> Unit,
    onRepaint: () -> Unit,
    onBackToGallery: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalButton(
                onClick = onPlayTimelapse,
                enabled = !isTimelapsePlaying,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("completed_timelapse_button")
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text("Timelapse")
            }
            OutlinedButton(
                onClick = onRepaint,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("completed_repaint_button")
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Refazer")
            }
            Button(
                onClick = onBackToGallery,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("completed_gallery_button")
            ) {
                Text("Galeria")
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
    val confettiAnim = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        confettiAnim.animateTo(1f, animationSpec = tween(1400, easing = FastOutSlowInEasing))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.42f))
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
            shadowElevation = 12.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = MarigoldGold.copy(alpha = 0.2f),
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MarigoldGold,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.headlineSmall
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
                                color = MarigoldGold.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = "+${event.coinsEarned} moedas",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color(0xFF8A5A00),
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                        if (event.hintsEarned > 0) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = RoyalAmethyst.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "+${event.hintsEarned} dicas",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = RoyalAmethyst,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = onWatchTimelapse,
                    colors = ButtonDefaults.buttonColors(containerColor = CoralRose),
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
