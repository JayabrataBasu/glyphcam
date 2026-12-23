package dev.glyphcam.effects.character

import dev.glyphcam.cells.CellGrid
import dev.glyphcam.cells.Shape
import org.junit.Assert.assertEquals
import org.junit.Test

class BrailleTest {
    private fun dots(vararg on: Int) = BooleanArray(8) { it in on }

    /** One braille cell from eight sub-cell brightnesses, row by row. */
    private fun cell(vararg lum: Float) = CellGrid(2, 4, lum, IntArray(8) { -1 })

    @Test fun codePoints() {
        assertEquals(0x2800, brailleCodePoint(dots()))
        assertEquals(0x28FF, brailleCodePoint(BooleanArray(8) { true }))
        assertEquals(0x2808, brailleCodePoint(dots(1)))
        assertEquals(0x2840, brailleCodePoint(dots(6)))
    }

    @Test fun whiteLeftHalfDrawsTheLeftColumn() {
        val marks = Braille.plan(cell(1f, 0f, 1f, 0f, 1f, 0f, 1f, 0f), Braille.descriptor.defaults(), 1)
        assertEquals(1 to 1, marks.cols to marks.rows)
        assertEquals(Shape.GLYPH, marks.shape[0])
        assertEquals('⡇'.code, marks.glyph[0])
    }

    @Test fun invertDrawsTheOtherHalf() {
        val values = Braille.descriptor.defaults().with("invert", true)
        assertEquals('⢸'.code, Braille.plan(cell(1f, 0f, 1f, 0f, 1f, 0f, 1f, 0f), values, 1).glyph[0])
    }

    @Test fun blackIsEmpty() {
        val values = Braille.descriptor.defaults().with("hideShadows", 0)
        assertEquals(Shape.NONE, Braille.plan(cell(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f), values, 1).shape[0])
    }
}
