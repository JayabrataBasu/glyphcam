package dev.glyphcam.effects

import dev.glyphcam.cells.CellGrid
import dev.glyphcam.cells.Marks

/** A character style: its settings, and how it turns cells into marks. */
interface Style {
    val descriptor: EffectDescriptor

    /** Cell width divided by cell height. */
    val cellAspect: Float

    fun plan(grid: CellGrid, values: Values, seed: Int): Marks
}
