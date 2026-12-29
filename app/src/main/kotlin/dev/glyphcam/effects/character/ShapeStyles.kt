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

/** Cells are as wide as a letter, as in the site's versions of these styles. */
const val NARROW = 0.6f

/** Marks smaller than this share of a cell are left out. */
private const val SMALLEST = 1 / 255f

/** Solid and shaded blocks. */
object Block : CellStyle {
    private val ramp = rampCodePoints(RAMPS.getValue("Blocks"))
    override val cellAspect = NARROW
    override val descriptor = EffectDescriptor("block-chars", "Block", TEXT, cellSettings(sizeLabel = "Block Size", backdrop = BLURRED))

    override fun plan(grid: CellGrid, values: Values, seed: Int): Marks {
        val marks = Marks(grid.cols, grid.rows)
        planGlyphs(marks, tone(grid, values), ramp, values.bool("randomize"), seed)
        return marks
    }
}

/** One geometric shape per cell, larger where the photo is brighter. */
abstract class ShapeStyle(id: String, name: String, category: String, sizeLabel: String, hideShadows: Int, randomize: Boolean) : CellStyle {
    private val canRandomize = randomize
    override val cellAspect = NARROW
    override val descriptor =
        EffectDescriptor(id, name, category, cellSettings(sizeLabel, randomize = randomize, hideShadows = hideShadows, backdrop = BLURRED))

    /** Whether the shape is drawn by lot even when the style is not randomized. */
    protected open val jumbled get() = false

    /** The shape for a density of 0..1. [random] is 0..1, or negative when nothing is drawn by lot. */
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
            marks.shape[i] = shape(tones.density[i], if (random || jumbled) cellRandom(seed, i, stream = 1) else -1f)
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
    private val shapes = listOf(Shape.DOT, Shape.CROSS, Shape.CROSSED, Shape.VLINE, Shape.DIAMOND)

    /** Every cell draws its own sign, whatever its brightness. */
    override val jumbled get() = true
    override fun shape(density: Float, random: Float) = shapes[(random * shapes.size).toInt().coerceAtMost(shapes.size - 1)]
    override fun size(density: Float) = if (density < SMALLEST) 0f else 0.5f + 0.5f * density
}

object Cross : ShapeStyle("cross", "Cross", GEOMETRIC, "Font Size", 42, randomize = true) {
    override fun shape(density: Float, random: Float) = Shape.CROSS
}

object Diamond : ShapeStyle("diamond", "Diamond", GEOMETRIC, "Font Size", 42, randomize = true) {
    override fun shape(density: Float, random: Float) = Shape.DIAMOND
    override fun size(density: Float) = 0.8f * density
}

object Lines : ShapeStyle("lines", "Lines", GEOMETRIC, "Font Size", 21, randomize = true) {
    override fun shape(density: Float, random: Float) = Shape.VLINE
}

object Diagonal : ShapeStyle("diagonal", "Diagonal", GEOMETRIC, "Font Size", 21, randomize = true) {
    /** One stroke, and a second across it where the photo is bright. */
    override fun shape(density: Float, random: Float) = if (density < 0.5f) Shape.DIAGONAL else Shape.CROSSED
}
