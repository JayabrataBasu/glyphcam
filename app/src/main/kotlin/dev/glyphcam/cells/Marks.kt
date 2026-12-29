package dev.glyphcam.cells

/** What is drawn in a cell. The order is the number the shader sees. */
enum class Shape { NONE, GLYPH, SQUARE, DOT, CROSS, DIAMOND, HLINE, DIAGONAL, CHECKER, KEY, TILE, STUD, MIRROR, HEX, HEXDOT, LED, CUBE, VLINE, CROSSED }

/** A board of lamps: kind of lamp (the shader's number), glow and brightness of dark lamps, 0..1. */
class Led(val lamp: Int, val glow: Float, val unlit: Float)

/** How bright the faces of the cubes are (1 is the cell's own colour) and how strong their outline is. */
class Cube(val top: Float, val left: Float, val right: Float, val outline: Float)

/** The plan for one picture: a mark per cell, row by row. */
class Marks private constructor(
    val cols: Int, val rows: Int, val shape: Array<Shape>,

    /** Unicode code point, used by GLYPH and KEY. */
    val glyph: IntArray,

    /** 0..1 of the cell. */
    val scale: FloatArray, val color: IntArray,

    /** Second colour: character on a KEY, grout of a HEX, paper of a HEXDOT; for a MIRROR, how it leans. */
    val ink: IntArray,
) {
    constructor(cols: Int, rows: Int) :
        this(cols, rows, Array(cols * rows) { Shape.NONE }, IntArray(cols * rows), FloatArray(cols * rows) { 1f }, IntArray(cols * rows), IntArray(cols * rows))

    /** Colour of the plain backdrop. */
    var background: Int = 0xFF shl 24

    /** Faint lines between the cells of the backdrop. */
    var gridLines: Boolean = false

    /** Space between KEYs, as a share of the cell, and how raised they look; both 0..1. */
    var keyGap: Float = 0f
    var bevel: Float = 0f

    /** Set when every mark is an LED or a CUBE: these reach into neighbouring cells. */
    var led: Led? = null
    var cube: Cube? = null

    /** A copy whose shapes, sizes and colours can be changed; the rest is shared. */
    fun toMove() = Marks(cols, rows, shape.copyOf(), glyph, scale.copyOf(), color.copyOf(), ink).also {
        it.background = background
        it.gridLines = gridLines
        it.keyGap = keyGap
        it.bevel = bevel
        it.led = led
        it.cube = cube
    }
}
