package dev.glyphcam.effects.character

import dev.glyphcam.cells.CellGrid
import dev.glyphcam.cells.Marks
import dev.glyphcam.cells.Shape
import dev.glyphcam.cells.cellRandom
import dev.glyphcam.cells.planGlyphs
import dev.glyphcam.cells.rampCodePoints
import dev.glyphcam.cells.tone
import dev.glyphcam.effects.EffectDescriptor
import dev.glyphcam.effects.CellStyle
import dev.glyphcam.effects.Values
import kotlin.math.sqrt

private const val TEXT = "ASCII & Text"
private const val GEOMETRIC = "Geometric"

/** Marks smaller than this share of a cell are left out. */
private const val SMALLEST = 1 / 255f

/** Solid and shaded blocks. */
object Block : CellStyle {
    private val ramp = rampCodePoints(RAMPS.getValue("Blocks"))
    override val cellAspect = 1f
    override val descriptor = EffectDescriptor("block-chars", "Block", TEXT, cellSettings(sizeLabel = "Block Size"))

    override fun plan(grid: CellGrid, values: Values, seed: Int): Marks {
        val marks = Marks(grid.cols, grid.rows)
        planGlyphs(marks, tone(grid, values), ramp, values.bool("randomize"), seed)
        return marks
    }
}

/** One geometric shape per cell, larger where the photo is brighter. */
abstract class ShapeStyle(id: String, name: String, category: String, sizeLabel: String, hideShadows: Int, randomize: Boolean) : CellStyle {
    private val canRandomize = randomize
    override val cellAspect = 1f
    override val descriptor =
        EffectDescriptor(id, name, category, cellSettings(sizeLabel, randomize = randomize, hideShadows = hideShadows))

    /** The shape for a density of 0..1. [random] is 0..1, or negative when the style is not randomized. */
    protected abstract fun shape(density: Float, random: Float): Shape
    protected open fun size(density: Float) = density

    override fun plan(grid: CellGrid, values: Values, seed: Int): Marks {
        val tones = tone(grid, values)
        val random = canRandomize && values.bool("randomize")
        val marks = Marks(grid.cols, grid.rows)
        for (i in tones.density.indices) {
            if (!tones.visible[i]) continue
            var size = size(tones.density[i])
            if (random) size *= 0.5f + 0.5f * cellRandom(seed, i)
            if (size < SMALLEST) continue
            marks.shape[i] = shape(tones.density[i], if (random) cellRandom(seed, i, stream = 1) else -1f)
            marks.scale[i] = size
            marks.color[i] = tones.color[i]
        }
        return marks
    }
}

object Dots : ShapeStyle("dots", "Dots", TEXT, "Dot Size", 42, randomize = false) {
    override fun shape(density: Float, random: Float) = Shape.DOT

    /** So that the area of the dot, not its width, follows the brightness. */
    override fun size(density: Float) = sqrt(density)
}

object Mixed : ShapeStyle("mixed", "Mixed", TEXT, "Font Size", 21, randomize = true) {
    private val shapes = listOf(Shape.DOT, Shape.CROSS, Shape.DIAMOND, Shape.SQUARE)

    override fun shape(density: Float, random: Float): Shape {
        val pick = if (random >= 0) random else density
        return shapes[(pick * shapes.size).toInt().coerceAtMost(shapes.size - 1)]
    }
}

object Cross : ShapeStyle("cross", "Cross", GEOMETRIC, "Font Size", 42, randomize = true) {
    override fun shape(density: Float, random: Float) = Shape.CROSS
}

object Diamond : ShapeStyle("diamond", "Diamond", GEOMETRIC, "Font Size", 42, randomize = true) {
    override fun shape(density: Float, random: Float) = Shape.DIAMOND
}

object Lines : ShapeStyle("lines", "Lines", GEOMETRIC, "Font Size", 21, randomize = true) {
    override fun shape(density: Float, random: Float) = Shape.HLINE
}

object Diagonal : ShapeStyle("diagonal", "Diagonal", GEOMETRIC, "Font Size", 21, randomize = true) {
    override fun shape(density: Float, random: Float) = Shape.DIAGONAL
}
