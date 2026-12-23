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

    /** Colour of the character on a KEY. */
    val ink: IntArray = IntArray(cols * rows)

    /** Colour of the plain backdrop. */
    var background: Int = 0xFF shl 24

    /** Faint lines between the cells of the backdrop. */
    var gridLines: Boolean = false

    /** Space between KEYs, as a share of the cell, and how raised they look; both 0..1. */
    var keyGap: Float = 0f
    var bevel: Float = 0f
}
