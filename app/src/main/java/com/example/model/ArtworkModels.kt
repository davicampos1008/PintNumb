package com.example.model

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType

enum class ArtworkCategory(val displayName: String) {
    CARS("Carros"),
    ANIMALS("Animais"),
    MANDALAS("Mandalas"),
    LANDSCAPES("Paisagens"),
    CINEMA("Cinema & Séries")
}

enum class Difficulty(
    val displayName: String,
    val rewardCoins: Int,
    val rewardHints: Int,
    val subtitle: String
) {
    EASY("Fácil", 50, 2, "18–26 cores • Áreas puras e amplas"),
    MEDIUM("Médio", 100, 3, "30–40 cores • Detalhes nítidos por cor"),
    HARD("Difícil", 180, 5, "44–56 cores • Máximo detalhe tonal")
}

data class Vec2(val x: Float, val y: Float)

data class PaletteColor(
    val number: Int,
    val name: String,
    val color: Color
)

/**
 * Smooth vector paint-by-number region in normalized 0..1000 coordinates.
 * Supports arbitrary outer contours + inner holes with watertight shared borders.
 */
data class PaintRegion(
    val id: Int,
    val colorNumber: Int,
    val loops: List<FloatArray>,
    val labelPos: Vec2,
    val labelRadius: Float,
    val minX: Float,
    val maxX: Float,
    val minY: Float,
    val maxY: Float
) {
    fun buildPath(): Path {
        val path = Path().apply { fillType = PathFillType.EvenOdd }
        appendTo(path)
        return path
    }

    fun appendTo(path: Path) {
        for (coords in loops) {
            val count = coords.size / 2
            if (count < 3) continue
            path.moveTo(coords[0], coords[1])
            for (i in 1 until count) {
                path.lineTo(coords[i * 2], coords[i * 2 + 1])
            }
            path.close()
        }
    }
}

/**
 * Pure-Kotlin 8x8 spatial bucket index for O(1) hit-testing and viewport label culling
 * across 1,000+ region Hard artworks.
 */
class SpatialRegionGrid(private val regions: List<PaintRegion>) {
    private val gridDim = 8
    private val cellSize = 1000f / gridDim
    private val buckets: Array<IntArray>

    init {
        val tmp = Array(gridDim * gridDim) { ArrayList<Int>(16) }
        for (idx in regions.indices) {
            val r = regions[idx]
            val x0 = (r.minX / cellSize).toInt().coerceIn(0, gridDim - 1)
            val x1 = (r.maxX / cellSize).toInt().coerceIn(0, gridDim - 1)
            val y0 = (r.minY / cellSize).toInt().coerceIn(0, gridDim - 1)
            val y1 = (r.maxY / cellSize).toInt().coerceIn(0, gridDim - 1)
            for (cy in y0..y1) {
                val rowBase = cy * gridDim
                for (cx in x0..x1) {
                    tmp[rowBase + cx].add(idx)
                }
            }
        }
        buckets = Array(gridDim * gridDim) { i -> tmp[i].toIntArray() }
    }

    fun candidateIndicesAt(x: Float, y: Float): IntArray {
        val cx = (x / cellSize).toInt().coerceIn(0, gridDim - 1)
        val cy = (y / cellSize).toInt().coerceIn(0, gridDim - 1)
        return buckets[cy * gridDim + cx]
    }
}

/**
 * Loaded vector geometry + palette for an artwork (parsed from assets/pbn/<id>.pbn).
 */
data class ArtworkGeometry(
    val artworkId: String,
    val palette: List<PaletteColor>,
    val regions: List<PaintRegion>
) {
    val spatialGrid: SpatialRegionGrid by lazy(LazyThreadSafetyMode.PUBLICATION) {
        SpatialRegionGrid(regions)
    }
}

/**
 * Lightweight catalog descriptor for a Full-HD illustrated paint-by-number artwork.
 */
data class Artwork(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: ArtworkCategory,
    val difficulty: Difficulty,
    val unlockCost: Int, // 0 = grátis desde o início
    @DrawableRes val drawableResId: Int,
    val colorCount: Int,
    val totalRegions: Int,
    val inspirationTag: String? = null
) {
    val rewardCoins: Int get() = difficulty.rewardCoins
    val rewardHints: Int get() = difficulty.rewardHints
}

/**
 * Exact point-in-region hit testing supporting concave contours and inner holes.
 */
object RegionGeometry {

    fun pointInRegion(point: Vec2, region: PaintRegion): Boolean {
        if (point.x < region.minX || point.x > region.maxX ||
            point.y < region.minY || point.y > region.maxY
        ) {
            return false
        }
        var inside = false
        for (coords in region.loops) {
            val count = coords.size / 2
            if (count < 3) continue
            var j = count - 1
            for (i in 0 until count) {
                val xi = coords[i * 2]
                val yi = coords[i * 2 + 1]
                val xj = coords[j * 2]
                val yj = coords[j * 2 + 1]
                val intersect = ((yi > point.y) != (yj > point.y)) &&
                    (point.x < (xj - xi) * (point.y - yi) / ((yj - yi) + 1e-6f) + xi)
                if (intersect) inside = !inside
                j = i
            }
        }
        return inside
    }
}
