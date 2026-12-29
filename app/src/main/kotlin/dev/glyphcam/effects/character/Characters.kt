package dev.glyphcam.effects.character

import dev.glyphcam.cells.CellGrid
import dev.glyphcam.cells.Marks
import dev.glyphcam.cells.planGlyphs
import dev.glyphcam.cells.rampCodePoints
import dev.glyphcam.cells.tone
import dev.glyphcam.effects.EffectDescriptor
import dev.glyphcam.effects.CellStyle
import dev.glyphcam.effects.Values

/** The photo drawn with text characters, denser where it is brighter. */
object Characters : CellStyle {
    override val cellAspect = 0.6f

    override val descriptor = EffectDescriptor(
        "characters", "Characters", "ASCII & Text",
        cellSettings(marks = rampSettings("Standard"), backdrop = BLURRED),
    )

    override fun plan(grid: CellGrid, values: Values, seed: Int): Marks {
        val marks = Marks(grid.cols, grid.rows)
        planGlyphs(marks, tone(grid, values), rampCodePoints(values.string("chars")), values.bool("randomize"), seed)
        return marks
    }
}
