package dev.glyphcam.cells

/** The photo reduced to one average colour and brightness (0..1) per cell, row by row. */
class CellGrid(val cols: Int, val rows: Int, val lum: FloatArray, val color: IntArray)

private const val ROUNDING = 1e-4

/**
 * Columns and rows for an output size. [cellSize] is in pixels of a 1080-wide output, so the grid is the
 * same at every export scale. A cell is never smaller than a pixel. [aspect] is cell width divided by cell height.
 */
fun gridSize(outW: Int, outH: Int, cellSize: Int, aspect: Float): Pair<Int, Int> {
    val cellH = cellSize * outW / 1080.0
    // Without the output size, and with a little added: rounding could otherwise lose a column at some sizes,
    // and random marks would then fall differently in the export than in the preview.
    val cols = (1080.0 / (cellSize * aspect.toDouble()) + ROUNDING).toInt()
    return cols.coerceIn(1, outW) to (outH / cellH + ROUNDING).toInt().coerceIn(1, outH)
}

/** Averages [argb] ([w] x [h], opaque) into cells. Cells smaller than a pixel take the pixel they fall on. */
fun sampleCells(argb: IntArray, w: Int, h: Int, cols: Int, rows: Int): CellGrid {
    val grid = CellGrid(cols, rows, FloatArray(cols * rows), IntArray(cols * rows))
    for (row in 0 until rows) {
        val y0 = (row.toLong() * h / rows).toInt()
        val y1 = ((row + 1L) * h / rows).toInt().coerceAtLeast(y0 + 1)
        for (col in 0 until cols) {
            val x0 = (col.toLong() * w / cols).toInt()
            val x1 = ((col + 1L) * w / cols).toInt().coerceAtLeast(x0 + 1)
            grid.average(row * cols + col, argb, w, x0, y0, x1, y1)
        }
    }
    return grid
}

/** Stores the average of a box of the photo in cell [index]. The right and bottom ends are not included. */
internal fun CellGrid.average(index: Int, argb: IntArray, w: Int, x0: Int, y0: Int, x1: Int, y1: Int) {
    var r = 0L
    var g = 0L
    var b = 0L
    for (y in y0 until y1) {
        val line = y * w
        for (i in line + x0 until line + x1) {
            val p = argb[i]
            r += p shr 16 and 0xFF
            g += p shr 8 and 0xFF
            b += p and 0xFF
        }
    }
    val n = (x1 - x0) * (y1 - y0)
    lum[index] = (0.2126f * r + 0.7152f * g + 0.0722f * b) / (n * 255f)
    val half = n / 2
    color[index] = (0xFF shl 24) or (((r + half) / n).toInt() shl 16) or
        (((g + half) / n).toInt() shl 8) or ((b + half) / n).toInt()
}
