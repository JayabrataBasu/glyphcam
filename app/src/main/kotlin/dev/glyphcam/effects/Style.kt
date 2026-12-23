package dev.glyphcam.effects

import dev.glyphcam.cells.CellGrid
import dev.glyphcam.cells.Marks

/** A character style: its settings, and how it turns cells into marks. */
interface Style {
    val descriptor: EffectDescriptor

    /** Cell width divided by cell height. */
    val cellAspect: Float

    /** The same, for a style whose settings change it. */
    fun aspect(values: Values): Float = cellAspect

    /** Brightness samples per cell across and down; [plan] gets a grid this many times finer than its marks. */
    val samplesX: Int get() = 1
    val samplesY: Int get() = 1

    fun plan(grid: CellGrid, values: Values, seed: Int): Marks
}
