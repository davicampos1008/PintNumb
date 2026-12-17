package com.example.model

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType

enum class ArtworkCategory(val displayName: String) {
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
    EASY("Fácil", 50, 2, "18–28 cores • Espaços amplos"),
    MEDIUM("Médio", 100, 3, "50–80 cores • Sombras e detalhes"),
    HARD("Difícil", 180, 5, "100–165 cores • Máximo detalhe")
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
        val path = Path().apply { fillType = PathFillType.NonZero }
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
 * Loaded vector geometry + palette for an artwork (parsed from assets/pbn/<id>.pbn).
 */
data class ArtworkGeometry(
    val artworkId: String,
    val palette: List<PaletteColor>,
    val regions: List<PaintRegion>
)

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
