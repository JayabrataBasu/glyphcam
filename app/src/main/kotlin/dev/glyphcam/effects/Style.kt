package dev.glyphcam.effects

import dev.glyphcam.cells.CellGrid
import dev.glyphcam.cells.Layout
import dev.glyphcam.cells.Marks
import dev.glyphcam.cells.RectLayout

/** Anything in the row of styles. */
sealed interface Style {
    val descriptor: EffectDescriptor
}

/** A character or tile style: how it turns cells into marks. */
interface CellStyle : Style {
    /** Cell width divided by cell height. */
    val cellAspect: Float

    /** The same, for a style whose settings change it. */
    fun aspect(values: Values): Float = cellAspect

    fun layout(values: Values): Layout = RectLayout(aspect(values))

    /** Brightness samples per cell across and down; [plan] gets a grid this many times finer than its marks. */
    val samplesX: Int get() = 1
    val samplesY: Int get() = 1

    fun plan(grid: CellGrid, values: Values, seed: Int): Marks
}
