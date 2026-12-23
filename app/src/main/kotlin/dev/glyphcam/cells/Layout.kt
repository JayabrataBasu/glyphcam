package dev.glyphcam.cells

import dev.glyphcam.render.PREVIEW_EDGE
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

/** How a style's cells are arranged. */
sealed interface Layout

/** Touching rectangles, [aspect] times as wide as they are high. */
data class RectLayout(val aspect: Float) : Layout

/**
 * Staggered rows, as in a honeycomb. With [flatTop] the whole pattern is turned a quarter.
 * The spacings push the cells apart (above 1) or together (below 1) without changing their size.
 */
data class HexLayout(val flatTop: Boolean, val spacingX: Float = 1f, val spacingY: Float = 1f) : Layout

/** Row distance in a honeycomb, as a share of the cell's width across its flat sides. */
const val HEX_ROW = 0.8660254f

/** Two pixels of the preview. Tall pictures have a narrow preview, so their smallest hexagon is larger. */
private fun smallestHex(outW: Int, outH: Int) = 2 * 1080f / PREVIEW_EDGE * maxOf(1f, outH.toFloat() / outW)

/** A layout worked out for one output size. */
data class GridSpec(
    val layout: Layout, val cols: Int, val rows: Int,
    /** Width of a cell in output pixels; for a hexagon, across its flat sides. */
    val across: Float,
    /** Distance between neighbours in a row, and between rows, in output pixels; before the quarter turn. */
    val pitch: Float, val rowPitch: Float,
) {
    /** Middle of a cell in output pixels. */
    fun centre(col: Int, row: Int): Pair<Float, Float> = when (layout) {
        is RectLayout -> (col + 0.5f) * pitch to (row + 0.5f) * rowPitch
        is HexLayout -> if (layout.flatTop) staggered(row, col).let { (along, down) -> down to along } else staggered(col, row)
    }

    private fun staggered(place: Int, line: Int) = (place + 0.5f * (line and 1)) * pitch to line * rowPitch
}

/** [cellSize] is in pixels of a 1080-wide output, so the grid is the same at every export scale. */
fun gridSpec(outW: Int, outH: Int, cellSize: Int, layout: Layout): GridSpec = when (layout) {
    is RectLayout -> {
        val (cols, rows) = gridSize(outW, outH, cellSize, layout.aspect)
        GridSpec(layout, cols, rows, outW.toFloat() / cols, outW.toFloat() / cols, outH.toFloat() / rows)
    }
    is HexLayout -> {
        val across = maxOf(cellSize.toFloat(), smallestHex(outW, outH)) * outW / 1080f
        val pitch = across * layout.spacingX
        val rowPitch = across * HEX_ROW * layout.spacingY
        // The first middles lie on the edge and the last ones on or past it, so the picture is always covered.
        val (along, down) = if (layout.flatTop) outH to outW else outW to outH
        val places = ceil(along / pitch).toInt() + 1
        val lines = ceil(down / rowPitch).toInt() + 1
        GridSpec(layout, if (layout.flatTop) lines else places, if (layout.flatTop) places else lines, across, pitch, rowPitch)
    }
}

/** Averages the photo [argb] ([w] x [h]) into the cells of [spec], which was made for [outW] x [outH]. */
fun sampleGrid(argb: IntArray, w: Int, h: Int, spec: GridSpec, outW: Int, outH: Int): CellGrid {
    val layout = spec.layout as? HexLayout ?: return sampleCells(argb, w, h, spec.cols, spec.rows)
    val grid = CellGrid(spec.cols, spec.rows, FloatArray(spec.cols * spec.rows), IntArray(spec.cols * spec.rows))
    val sx = w.toFloat() / outW
    val sy = h.toFloat() / outH
    // A box around each middle; together the boxes cover the photo once, like bricks.
    val halfW = (if (layout.flatTop) spec.rowPitch else spec.pitch) / 2
    val halfH = (if (layout.flatTop) spec.pitch else spec.rowPitch) / 2
    for (row in 0 until spec.rows) for (col in 0 until spec.cols) {
        val (x, y) = spec.centre(col, row)
        val x0 = floor((x - halfW) * sx).toInt().coerceIn(0, w - 1)
        val y0 = floor((y - halfH) * sy).toInt().coerceIn(0, h - 1)
        val x1 = ((x + halfW) * sx).roundToInt().coerceIn(x0 + 1, w)
        val y1 = ((y + halfH) * sy).roundToInt().coerceIn(y0 + 1, h)
        grid.average(row * spec.cols + col, argb, w, x0, y0, x1, y1)
    }
    return grid
}
