package dev.glyphcam.cells

/** What is drawn in a cell. The order is the number the shader sees. */
enum class Shape { NONE, GLYPH, SQUARE, DOT, CROSS, DIAMOND, HLINE, DIAGONAL, CHECKER, KEY }

/** The plan for one picture: a mark per cell, row by row. */
class Marks(val cols: Int, val rows: Int) {
    val shape: Array<Shape> = Array(cols * rows) { Shape.NONE }

    /** Unicode code point, used by GLYPH and KEY. */
    val glyph: IntArray = IntArray(cols * rows)

    /** 0..1 of the cell. */
    val scale: FloatArray = FloatArray(cols * rows) { 1f }
    val color: IntArray = IntArray(cols * rows)
}
