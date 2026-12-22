package dev.glyphcam.effects.character

import dev.glyphcam.cells.CellGrid
import dev.glyphcam.cells.Marks
import dev.glyphcam.cells.planGlyphs
import dev.glyphcam.cells.rampCodePoints
import dev.glyphcam.cells.tone
import dev.glyphcam.effects.CellStyle
import dev.glyphcam.effects.EffectDescriptor
import dev.glyphcam.effects.TextInput
import dev.glyphcam.effects.Values

/** Five signs from a dot to a solid square, over the dimmed, blurred photo. Not in the app until the owner has seen it. */
object Beacon : CellStyle {
    override val cellAspect = 1f

    override val descriptor = EffectDescriptor(
        "beacon", "Beacon", "Glitch & Signal",
        cellSettings(
            sizeLabel = "Size", size = 11, backdrop = BLURRED, softness = 14, backdropOpacity = 30, hideShadows = 8,
            marks = listOf(TextInput("chars", "Characters", "Characters", "■8x+· ")),
        ),
    )

    override fun plan(grid: CellGrid, values: Values, seed: Int): Marks {
        val marks = Marks(grid.cols, grid.rows)
        planGlyphs(marks, tone(grid, values), rampCodePoints(values.string("chars")), values.bool("randomize"), seed)
        return marks
    }
}
