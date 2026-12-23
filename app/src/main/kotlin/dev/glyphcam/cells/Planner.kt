package dev.glyphcam.cells

import dev.glyphcam.effects.Values
import kotlin.math.roundToInt

/** Tone of each cell after the Intensity settings. */
class CellTones(
    /** Brightness 0..1 after stretching the photo's highlights to white. */
    val light: FloatArray,
    /** How dense the mark should be, 0..1: [light], or its opposite when the mapping is inverted. */
    val density: FloatArray,
    val visible: BooleanArray,
    /** Mark colour after brightness and contrast. */
    val color: IntArray,
    private val curve: IntArray,
) {
    /** Applies brightness and contrast to a brightness of 0..1. */
    fun adjust(l: Float): Float = curve[(l * 255).roundToInt()] / 255f
}

private const val PERCENTILE = 0.95f
private const val DARKEST_WHITE = 0.25f
private const val BINS = 1024

private val BAYER = intArrayOf(0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5)

/** Ordered threshold in 0..1 for a cell, from the 4 x 4 Bayer matrix. */
fun bayer(x: Int, y: Int): Float = (BAYER[(y and 3) * 4 + (x and 3)] + 0.5f) / 16f

/** The brightness treated as white: the 95th percentile, but never so low that a dark photo is blown up. */
fun whitePoint(lum: FloatArray): Float {
    val histogram = IntArray(BINS)
    for (l in lum) histogram[(l * (BINS - 1)).roundToInt().coerceIn(0, BINS - 1)]++
    val target = (PERCENTILE * lum.size).toInt().coerceAtMost(lum.size - 1)
    var seen = 0
    for (bin in 0 until BINS) {
        seen += histogram[bin]
        if (seen > target) return maxOf(bin / (BINS - 1f), DARKEST_WHITE)
    }
    return 1f
}

/** Cells darker than [hide] are left out. */
fun tone(grid: CellGrid, values: Values, hide: Float = values.int("hideShadows") / 100f): CellTones {
    val white = whitePoint(grid.lum)
    val coverage = values.int("coverage") / 100f
    val invert = values.bool("invert")
    val adjust = colorCurve(values.int("brightness"), values.int("contrast"))
    val n = grid.lum.size
    val light = FloatArray(n) { minOf(1f, grid.lum[it] / white) }
    return CellTones(
        light = light,
        density = if (invert) FloatArray(n) { 1f - light[it] } else light,
        visible = BooleanArray(n) { light[it] >= hide && bayer(it % grid.cols, it / grid.cols) <= coverage },
        color = IntArray(n) {
            val c = grid.color[it]
            (0xFF shl 24) or (adjust[c shr 16 and 0xFF] shl 16) or (adjust[c shr 8 and 0xFF] shl 8) or adjust[c and 0xFF]
        },
        curve = adjust,
    )
}

/** Brightness and contrast as a table from input to output level. */
private fun colorCurve(brightness: Int, contrast: Int) = IntArray(256) {
    val v = (it / 255f - 0.5f) * (1 + contrast / 100f) + 0.5f + brightness / 200f
    (v.coerceIn(0f, 1f) * 255).roundToInt()
}

private const val MAX_RAMP = 256

/**
 * The characters of a ramp, dense to empty, as code points so that an emoji is one mark.
 * Invisible joiners are dropped, and a ramp longer than the 256 brightness levels is thinned evenly.
 */
fun rampCodePoints(ramp: String): IntArray {
    val all = ramp.codePoints().filter { it != 0x200D && it !in 0xFE00..0xFE0F }.toArray()
    if (all.size <= MAX_RAMP) return all
    return IntArray(MAX_RAMP) { all[(it * (all.size - 1f) / (MAX_RAMP - 1)).roundToInt()] }
}

fun isBlank(codePoint: Int): Boolean =
    Character.isWhitespace(codePoint) || Character.isSpaceChar(codePoint) || codePoint == 0x2800

/** Position in a dense-to-empty ramp of [size] characters. */
fun rampIndex(density: Float, size: Int): Int = ((1 - density) * (size - 1)).roundToInt().coerceIn(0, size - 1)

/** A repeatable random number in 0..1 (1 excluded) for a cell. [stream] separates different uses. */
fun cellRandom(seed: Int, cell: Int, stream: Int = 0): Float {
    var h = seed * -0x61c88647 + cell * 0x5bd1e995 + stream * 0x1b873593
    h = (h xor (h ushr 16)) * -0x7a143589
    h = (h xor (h ushr 13)) * -0x3d4d51c3
    h = h xor (h ushr 16)
    return (h ushr 8) / 16777216f
}

/**
 * The character for a density, or a random one that is not empty if [random] is 0..1 instead of negative.
 * A space if there is none.
 */
fun pickGlyph(ramp: IntArray, density: Float, random: Float): Int {
    if (ramp.isEmpty()) return ' '.code
    if (random < 0) return ramp[rampIndex(density, ramp.size)]
    val inked = ramp.count { !isBlank(it) }
    var skip = (random * inked).toInt()
    for (c in ramp) if (!isBlank(c) && skip-- == 0) return c
    return ' '.code
}

/** Fills [marks] with characters from [ramp] by density, or at random from it. */
fun planGlyphs(marks: Marks, tones: CellTones, ramp: IntArray, randomize: Boolean, seed: Int) {
    for (i in tones.density.indices) {
        if (!tones.visible[i]) continue
        val glyph = pickGlyph(ramp, tones.density[i], if (randomize) cellRandom(seed, i) else -1f)
        if (isBlank(glyph)) continue
        marks.shape[i] = Shape.GLYPH
        marks.glyph[i] = glyph
        marks.color[i] = tones.color[i]
    }
}
