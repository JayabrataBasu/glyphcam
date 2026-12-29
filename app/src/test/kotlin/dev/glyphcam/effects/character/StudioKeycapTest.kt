package dev.glyphcam.effects.character

import dev.glyphcam.cells.CellGrid
import dev.glyphcam.cells.Marks
import dev.glyphcam.cells.Shape
import dev.glyphcam.effects.CellStyle
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StudioKeycapTest {
    private val gray = 0xFF808080.toInt()

    /** Brightness rises evenly from black to white over 100 cells. */
    private val ramp = CellGrid(10, 10, FloatArray(100) { it / 99f }, IntArray(100) { gray })

    private fun CellStyle.with(vararg changes: Pair<String, Any>, grid: CellGrid = ramp, seed: Int = 1): Marks =
        plan(grid, changes.fold(descriptor.defaults()) { v, (id, x) -> v.with(id, x) }, seed)

    @Test fun paletteEndsAndMiddle() {
        assertEquals(0xFF111111.toInt(), paletteColor("Mono", 0f, gray, 0))
        assertEquals(0xFFF5F5F5.toInt(), paletteColor("Mono", 1f, gray, 0))
        assertEquals(0xFF555555.toInt(), paletteColor("Mono", 1 / 3f, gray, 0))
        assertEquals(gray, paletteColor("Source", 0.2f, gray, 0))
    }

    @Test fun hueTurnsColours() {
        assertEquals(0xFF00FF00.toInt(), paletteColor("Source", 0f, 0xFFFF0000.toInt(), 120))
        assertEquals(0xFF0000FF.toInt(), paletteColor("Source", 0f, 0xFFFF0000.toInt(), -120))
        assertEquals(gray, paletteColor("Source", 0f, gray, 90))
    }

    @Test fun studioIsRepeatablePerSeed() {
        val a = AsciiStudio.with()
        assertArrayEquals(a.shape, AsciiStudio.with().shape)
        assertFalse(a.shape.contentEquals(AsciiStudio.with("seed" to 2).shape))
        assertEquals(setOf(Shape.NONE, Shape.DOT, Shape.GLYPH), a.shape.toSet())
    }

    @Test fun studioCanDrawCharacters() {
        val marks = AsciiStudio.with("marks" to "Chars", "chars" to "@. ")
        assertEquals(setOf(Shape.NONE, Shape.GLYPH), marks.shape.toSet())
        assertEquals('@'.code, marks.glyph[99])
    }

    @Test fun levelsStretchTheTones() {
        val marks = AsciiStudio.with("black" to 100, "white" to 200, "hideShadows" to 0)
        val l = { i: Int -> minOf(1f, ramp.lum[i] / (95 / 99f)) }
        for (i in 0 until 100) {
            if (l(i) < 0.38f) assertEquals("cell $i", Shape.NONE, marks.shape[i])
            if (l(i) > 0.8f) assertEquals("cell $i", 0.9f, marks.scale[i], 1e-6f)
        }
    }

    @Test fun blackEqualToWhiteIsAllOrNothing() {
        for ((black, white) in listOf(128 to 128, 200 to 100, 255 to 0)) {
            val marks = AsciiStudio.with("black" to black, "white" to white, "hideShadows" to 0)
            for (i in 0 until 100) if (marks.shape[i] != Shape.NONE) assertEquals(0.9f, marks.scale[i], 1e-6f)
        }
    }

    @Test fun studioDefaultsMatchThePreview() {
        val v = AsciiStudio.descriptor.defaults()
        assertEquals("Blurred Image", v.string("backdrop"))
        assertEquals(10, v.int("softness"))
        assertEquals(100, v.int("backdropOpacity"))
    }

    @Test fun keycapLeavesDarkCellsEmpty() {
        val marks = Keycap.with()
        assertEquals(Shape.NONE, marks.shape[0])
        assertEquals(Shape.KEY, marks.shape[99])
        assertTrue(marks.glyph[99] != 0)
        assertNotEquals(marks.color[99], marks.ink[99])
    }

    @Test fun accentColoursOnlyTheBrightestAndOnlyWhenOn() {
        val accent = 0xFF123456.toInt()
        val off = Keycap.with("accent" to accent)
        assertTrue(off.color.none { it == accent } && off.ink.none { it == accent })
        val on = Keycap.with("accent" to accent, "accentOn" to true)
        assertEquals(accent, on.color[99])
        assertNotEquals(accent, on.color[60])
    }

    @Test fun keycapBackgrounds() {
        assertEquals(0xFF0A1012.toInt(), Keycap.with().background)
        assertEquals(0xFFE9ECEA.toInt(), Keycap.with("background" to "Light").background)
    }

    @Test fun keycapDrawsAKeyEvenWithoutCharacters() {
        val marks = Keycap.with("chars" to "")
        assertEquals(Shape.KEY, marks.shape[99])
    }
}
