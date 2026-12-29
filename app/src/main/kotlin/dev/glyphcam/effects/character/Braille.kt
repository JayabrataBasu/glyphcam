package dev.glyphcam.effects.character

import dev.glyphcam.cells.CellGrid
import dev.glyphcam.cells.Marks
import dev.glyphcam.cells.Shape
import dev.glyphcam.cells.bayer
import dev.glyphcam.cells.tone
import dev.glyphcam.cells.whitePoint
import dev.glyphcam.effects.EffectDescriptor
import dev.glyphcam.effects.CellStyle
import dev.glyphcam.effects.Values

private val DOT_BITS = intArrayOf(0x01, 0x08, 0x02, 0x10, 0x04, 0x20, 0x40, 0x80)

/** The braille character for eight dots given row by row, two per row. */
fun brailleCodePoint(dots: BooleanArray): Int {
    var bits = 0
    for (i in 0 until 8) if (dots[i]) bits = bits or DOT_BITS[i]
    return 0x2800 + bits
}

/** Eight dithered dots per cell, so it shows more detail than one character could. */
object Braille : CellStyle {
    override val cellAspect = 0.6f
    override val samplesX = 2
    override val samplesY = 4
    override val descriptor =
        EffectDescriptor("braille", "Braille", "ASCII & Text", cellSettings(randomize = false, hideShadows = 21, backdrop = BLURRED))

    override fun plan(grid: CellGrid, values: Values, seed: Int): Marks {
        val cells = merge(grid)
        val tones = tone(cells, values)
        val white = whitePoint(cells.lum)
        val invert = values.bool("invert")
        val marks = Marks(cells.cols, cells.rows)
        val dots = BooleanArray(8)
        for (i in tones.visible.indices) {
            if (!tones.visible[i]) continue
            val x0 = i % cells.cols * 2
            val y0 = i / cells.cols * 4
            for (d in 0 until 8) {
                val x = x0 + d % 2
                val y = y0 + d / 2
                val light = minOf(1f, grid.lum[y * grid.cols + x] / white)
                dots[d] = (if (invert) 1 - light else light) > bayer(x, y)
            }
            val glyph = brailleCodePoint(dots)
            if (glyph == 0x2800) continue
            marks.shape[i] = Shape.GLYPH
            marks.glyph[i] = glyph
            marks.color[i] = tones.color[i]
        }
        return marks
    }

    /** Averages each 2 x 4 group of samples into one cell. */
    private fun merge(fine: CellGrid): CellGrid {
        val cols = fine.cols / 2
        val rows = fine.rows / 4
        val lum = FloatArray(cols * rows)
        val color = IntArray(cols * rows)
        for (row in 0 until rows) for (col in 0 until cols) {
            var l = 0f
            var r = 0
            var g = 0
            var b = 0
            for (y in row * 4 until row * 4 + 4) for (x in col * 2 until col * 2 + 2) {
                val i = y * fine.cols + x
                val c = fine.color[i]
                l += fine.lum[i]
                r += c shr 16 and 0xFF
                g += c shr 8 and 0xFF
                b += c and 0xFF
            }
            lum[row * cols + col] = l / 8
            color[row * cols + col] = (0xFF shl 24) or ((r + 4) / 8 shl 16) or ((g + 4) / 8 shl 8) or (b + 4) / 8
        }
        return CellGrid(cols, rows, lum, color)
    }
}
