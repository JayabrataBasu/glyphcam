package dev.glyphcam.effects.print

import dev.glyphcam.cells.CellGrid
import dev.glyphcam.cells.Marks
import dev.glyphcam.cells.Shape
import dev.glyphcam.cells.cellRandom
import dev.glyphcam.effects.Choice
import dev.glyphcam.effects.ColorPick
import dev.glyphcam.effects.EffectDescriptor
import dev.glyphcam.effects.Slider
import dev.glyphcam.effects.CellStyle
import dev.glyphcam.effects.Values
import dev.glyphcam.effects.character.ORIGINAL
import dev.glyphcam.effects.character.backdropSettings
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.roundToInt

private const val ENGINE = "Dither"
private const val LUMINANCE = "Luminance only"
private const val PER_CHANNEL = "Per-channel R/G/B"
private const val MOST_COLOURS = 8

/** A threshold strictly between 0 and 1 for each pixel. Over any area all thresholds are about equally common. */
private typealias Pattern = (x: Int, y: Int) -> Float

/** Where a pixel's rounding error goes: steps right and down, and the share. */
private class Spread(val dx: IntArray, val dy: IntArray, val share: FloatArray)

private fun spread(divisor: Float, vararg parts: Triple<Int, Int, Int>) = Spread(
    IntArray(parts.size) { parts[it].first }, IntArray(parts.size) { parts[it].second },
    FloatArray(parts.size) { parts[it].third / divisor },
)

private val DIFFUSIONS = linkedMapOf(
    "Floyd–Steinberg" to spread(16f, Triple(1, 0, 7), Triple(-1, 1, 3), Triple(0, 1, 5), Triple(1, 1, 1)),
    "Atkinson" to spread(8f, Triple(1, 0, 1), Triple(2, 0, 1), Triple(-1, 1, 1), Triple(0, 1, 1), Triple(1, 1, 1), Triple(0, 2, 1)),
    "Stucki" to spread(
        42f, Triple(1, 0, 8), Triple(2, 0, 4),
        Triple(-2, 1, 2), Triple(-1, 1, 4), Triple(0, 1, 8), Triple(1, 1, 4), Triple(2, 1, 2),
        Triple(-2, 2, 1), Triple(-1, 2, 2), Triple(0, 2, 4), Triple(1, 2, 2), Triple(2, 2, 1),
    ),
    "Sierra Lite" to spread(4f, Triple(1, 0, 2), Triple(-1, 1, 1), Triple(0, 1, 1)),
)

private val PATTERNS = listOf(
    "Bayer 2×2", "Bayer 4×4", "Bayer 8×8", "Bayer 16×16", "Halftone", "Radial",
    "Horizontal Lines", "Vertical Lines", "Diagonal Lines", "White Noise", "Blue Noise",
)

/** The photo in a few colours, mixed by eye from fine dots. */
object Dither : CellStyle {
    override val cellAspect = 1f
    override val descriptor = EffectDescriptor(
        "dither", "Dither", "Print & Paper",
        // The photo itself is behind, so that turning the strength down fades back to it.
        backdropSettings(ORIGINAL) + listOf(
            Choice("algorithm", "Algorithm", ENGINE, PATTERNS + DIFFUSIONS.keys, "Floyd–Steinberg"),
            Choice("palette", "Palette", ENGINE, DITHER_PALETTES.keys.toList() + ORIGINAL_COLOURS + CUSTOM, "Mono 1-bit"),
            Slider("colours", "Colours", ENGINE, 2, MOST_COLOURS, 2) { it.string("palette") == CUSTOM },
        ) + List(MOST_COLOURS) { i ->
            ColorPick("colour${i + 1}", "Colour ${i + 1}", ENGINE, STARTERS[i]) { it.string("palette") == CUSTOM && it.int("colours") > i }
        } + listOf(
            Choice("chroma", "Chroma", ENGINE, listOf("Standard", LUMINANCE, PER_CHANNEL), "Standard") { it.string("palette") != ORIGINAL_COLOURS },
            Slider("size", "Pixel Size", ENGINE, 1, 12, 2),
            Slider("opacity", "Effect Strength", ENGINE, 0, 100, 100),
            Slider("contrast", "Contrast", ENGINE, 0, 200, 110),
            Slider("threshold", "Threshold", ENGINE, 0, 100, 50),
        ),
    )

    override fun plan(grid: CellGrid, values: Values, seed: Int): Marks {
        val marks = Marks(grid.cols, grid.rows)
        marks.shape.fill(Shape.SQUARE)
        val palette = when (val name = values.string("palette")) {
            CUSTOM -> IntArray(values.int("colours")) { values.color("colour${it + 1}") }
            ORIGINAL_COLOURS -> null
            else -> DITHER_PALETTES.getValue(name)
        }
        val chooser: Chooser = when {
            palette == null -> Ramp(intArrayOf(BLACK_INK, WHITE_INK))
            values.string("chroma") == LUMINANCE -> Ramp(palette)
            values.string("chroma") == PER_CHANNEL -> Channels(palette)
            // Among greys the nearest colour depends on brightness alone, which is three times less work.
            palette.all { (it and 0xFF) == (it shr 8 and 0xFF) && (it and 0xFF) == (it shr 16 and 0xFF) } -> Ramp(palette, EYE)
            else -> Nearest(palette)
        }
        val gain = values.int("contrast") / 100f
        val shift = 0.5f + (50 - values.int("threshold")) / 100f
        val tones = FloatArray(256) { ((it / 255f - 0.5f) * gain + shift).coerceIn(0f, 1f) }
        val algorithm = values.string("algorithm")
        val diffusion = DIFFUSIONS[algorithm]
        if (diffusion != null) diffuse(grid, tones, chooser, diffusion, marks.color)
        else order(grid, tones, chooser, pattern(algorithm, grid, seed), marks.color)
        if (palette == null) for (i in marks.color.indices) if (marks.color[i] == WHITE_INK) marks.color[i] = grid.color[i]
        return marks
    }
}

private const val BLACK_INK = 0xFF shl 24
private const val WHITE_INK = -1
private val STARTERS = intArrayOf(
    0xFF1B1A17.toInt(), 0xFFF4EDDC.toInt(), 0xFFFF5A4F.toInt(), 0xFF1E6FB8.toInt(),
    0xFFFFC93C.toInt(), 0xFF2E8B57.toInt(), 0xFF6F3D86.toInt(), 0xFFFFFFFF.toInt(),
)

/** Finds the ink for a colour of [channels] numbers. */
private abstract class Chooser(
    val channels: Int,
    /** Distance between neighbouring inks. */
    val step: Float,
    /** How much red, green and blue count towards brightness, for a chooser with one channel. */
    val weights: FloatArray = LUMA,
) {
    /** The ink nearest to [want]; writes the value it stands for into [got]. */
    abstract fun choose(want: FloatArray, got: FloatArray): Int
}

private val LUMA = floatArrayOf(0.2126f, 0.7152f, 0.0722f)
private val EYE = floatArrayOf(0.3f, 0.59f, 0.11f)

private fun part(color: Int, channel: Int) = (color shr (16 - 8 * channel) and 0xFF) / 255f
private fun luminance(r: Float, g: Float, b: Float) = 0.2126f * r + 0.7152f * g + 0.0722f * b
private fun luminance(color: Int) = luminance(part(color, 0), part(color, 1), part(color, 2))

/** Average gap between sorted levels. */
private fun gap(levels: FloatArray) = if (levels.size < 2) 0f else (levels.last() - levels.first()) / (levels.size - 1)

private fun nearestLevel(levels: FloatArray, v: Float): Int {
    var i = 0
    while (i < levels.size - 1 && v > (levels[i] + levels[i + 1]) / 2) i++
    return i
}

/** The palette's nearest colour, with green counting most, as it does for the eye. */
private class Nearest(private val palette: IntArray) : Chooser(3, stepOf(palette)) {
    private val r = FloatArray(palette.size) { part(palette[it], 0) }
    private val g = FloatArray(palette.size) { part(palette[it], 1) }
    private val b = FloatArray(palette.size) { part(palette[it], 2) }

    override fun choose(want: FloatArray, got: FloatArray): Int {
        var best = 0
        var least = Float.MAX_VALUE
        for (i in palette.indices) {
            val dr = want[0] - r[i]
            val dg = want[1] - g[i]
            val db = want[2] - b[i]
            val d = EYE[0] * dr * dr + EYE[1] * dg * dg + EYE[2] * db * db
            if (d < least) {
                least = d
                best = i
            }
        }
        got[0] = r[best]
        got[1] = g[best]
        got[2] = b[best]
        return palette[best]
    }
}

/** How far apart a palette's colours are, on average, in the channel where they differ most. */
private fun stepOf(palette: IntArray) = palette.indices.map { i ->
    palette.indices.filter { it != i }.minOfOrNull { j -> (0..2).maxOf { abs(part(palette[i], it) - part(palette[j], it)) } } ?: 0f
}.average().toFloat()

/** Only brightness counts; the palette is used as a ramp from its darkest to its lightest colour. */
private class Ramp(palette: IntArray, weights: FloatArray = LUMA) :
    Chooser(1, gap(palette.map(::luminance).sorted().toFloatArray()), weights) {
    private val sorted = palette.sortedBy(::luminance).toIntArray()
    private val levels = FloatArray(sorted.size) { luminance(sorted[it]) }

    override fun choose(want: FloatArray, got: FloatArray): Int {
        val i = nearestLevel(levels, want[0])
        got[0] = levels[i]
        return sorted[i]
    }
}

/** Red, green and blue each go to a level the palette has, so new mixtures appear. */
private class Channels(palette: IntArray) : Chooser(3, channelLevels(palette).map(::gap).average().toFloat()) {
    private val levels = channelLevels(palette)

    override fun choose(want: FloatArray, got: FloatArray): Int {
        var color = 0xFF
        for (c in 0..2) {
            got[c] = levels[c][nearestLevel(levels[c], want[c])]
            color = (color shl 8) or (got[c] * 255).roundToInt()
        }
        return color
    }
}

private fun channelLevels(palette: IntArray) = List(3) { c -> palette.map { part(it, c) }.distinct().sorted().toFloatArray() }

/** Reads a cell's tone into [want]: three channels, or its brightness alone. */
private fun CellGrid.read(i: Int, tones: FloatArray, weights: FloatArray, want: FloatArray) {
    val c = color[i]
    val r = tones[c shr 16 and 0xFF]
    val g = tones[c shr 8 and 0xFF]
    val b = tones[c and 0xFF]
    if (want.size == 1) want[0] = weights[0] * r + weights[1] * g + weights[2] * b
    else {
        want[0] = r
        want[1] = g
        want[2] = b
    }
}

private fun order(grid: CellGrid, tones: FloatArray, chooser: Chooser, pattern: Pattern, out: IntArray) {
    val want = FloatArray(chooser.channels)
    val got = FloatArray(chooser.channels)
    for (y in 0 until grid.rows) for (x in 0 until grid.cols) {
        val i = y * grid.cols + x
        grid.read(i, tones, chooser.weights, want)
        val push = (pattern(x, y) - 0.5f) * chooser.step
        for (c in want.indices) want[c] += push
        out[i] = chooser.choose(want, got)
    }
}

private fun diffuse(grid: CellGrid, tones: FloatArray, chooser: Chooser, spread: Spread, out: IntArray) {
    val n = chooser.channels
    val margin = 2
    // Errors carried to this row and the two below, with room for steps past the sides.
    val rows = Array(3) { FloatArray((grid.cols + 2 * margin) * n) }
    val want = FloatArray(n)
    val got = FloatArray(n)
    for (y in 0 until grid.rows) {
        for (x in 0 until grid.cols) {
            val i = y * grid.cols + x
            grid.read(i, tones, chooser.weights, want)
            // Kept near the real range, or colours the palette cannot reach would pile up error without end.
            for (c in 0 until n) want[c] = (want[c] + rows[0][(x + margin) * n + c]).coerceIn(-0.5f, 1.5f)
            out[i] = chooser.choose(want, got)
            for (c in 0 until n) {
                val error = want[c] - got[c]
                if (error == 0f) continue
                for (k in spread.share.indices)
                    rows[spread.dy[k]][(x + margin + spread.dx[k]) * n + c] += error * spread.share[k]
            }
        }
        val done = rows[0]
        rows[0] = rows[1]
        rows[1] = rows[2]
        rows[2] = done.apply { fill(0f) }
    }
}

private val LINE_ORDER = intArrayOf(0, 2, 4, 6, 7, 5, 3, 1)
private fun line(at: Int) = (LINE_ORDER[at and 7] + 0.5f) / 8f

private fun pattern(name: String, grid: CellGrid, seed: Int): Pattern = when (name) {
    "Bayer 2×2" -> bayerPattern(1)
    "Bayer 4×4" -> bayerPattern(2)
    "Bayer 8×8" -> bayerPattern(3)
    "Bayer 16×16" -> bayerPattern(4)
    "Halftone" -> { x, y -> CLUSTERED[(y and 7) * 8 + (x and 7)] }
    "Radial" -> {
        val cx = (grid.cols - 1) / 2f
        val cy = (grid.rows - 1) / 2f
        // Rings eight pixels apart: up and down again, so that a ring grows evenly on both sides.
        val rings: Pattern = { x, y ->
            val turn = hypot(x - cx, y - cy) / 8f
            (abs(2 * (turn - turn.toInt()) - 1)).coerceIn(0.01f, 0.99f)
        }
        rings
    }
    "Horizontal Lines" -> { _, y -> line(y) }
    "Vertical Lines" -> { x, _ -> line(x) }
    "Diagonal Lines" -> { x, y -> line(x + y) }
    "White Noise" -> { x, y -> cellRandom(seed, y * grid.cols + x).coerceAtLeast(0.001f) }
    else -> { x, y -> BLUE_NOISE[(y and (BLUE - 1)) * BLUE + (x and (BLUE - 1))] }
}

private fun bayerPattern(bits: Int): Pattern {
    val size = 1 shl bits
    val table = FloatArray(size * size) {
        val x = it % size
        val y = it / size
        var v = 0
        for (bit in 0 until bits) {
            val bx = x shr bit and 1
            val by = y shr bit and 1
            v = v or (((bx xor by) shl 1 or by) shl (2 * (bits - 1 - bit)))
        }
        (v + 0.5f) / (size * size)
    }
    return { x, y -> table[(y and (size - 1)) * size + (x and (size - 1))] }
}

/** Turns an order of filling into thresholds. */
private fun ranks(order: List<Int>) = FloatArray(order.size).also { for ((rank, at) in order.withIndex()) it[at] = (rank + 0.5f) / order.size }

/** Round dots at 45 degrees that grow from their middle. */
private val CLUSTERED: FloatArray by lazy {
    fun height(i: Int): Double {
        val x = i % 8 + 0.5
        val y = i / 8 + 0.5
        return cos(2 * PI * (x + y) / 8) + cos(2 * PI * (x - y) / 8)
    }
    ranks((0 until 64).sortedBy { height(it) })
}

private const val BLUE = 64

/**
 * Thresholds without clumps or repeats that the eye would catch (Ulichney's void and cluster, filled from empty):
 * each next pixel goes where the ones before are farthest away.
 */
private val BLUE_NOISE: FloatArray by lazy {
    val n = BLUE * BLUE
    val pull = FloatArray(n) {
        val x = minOf(it % BLUE, BLUE - it % BLUE)
        val y = minOf(it / BLUE, BLUE - it / BLUE)
        exp(-(x * x + y * y) / (2 * 1.9f * 1.9f))
    }
    // A trace of chance, or the first pixels would fall into a grid.
    val crowd = FloatArray(n) { 1e-3f * cellRandom(7, it) }
    val order = ArrayList<Int>(n)
    repeat(n) {
        var at = 0
        for (i in 1 until n) if (crowd[i] < crowd[at]) at = i
        order += at
        val ax = at % BLUE
        val ay = at / BLUE
        for (y in 0 until BLUE) for (x in 0 until BLUE)
            crowd[y * BLUE + x] += pull[((y - ay) and (BLUE - 1)) * BLUE + ((x - ax) and (BLUE - 1))]
        crowd[at] = Float.MAX_VALUE
    }
    ranks(order)
}
