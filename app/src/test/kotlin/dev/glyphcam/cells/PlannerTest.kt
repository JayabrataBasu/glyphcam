package dev.glyphcam.cells

import dev.glyphcam.effects.Values
import dev.glyphcam.effects.character.Characters
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlannerTest {
    private fun gray(l: Float): Int { val v = Math.round(l * 255); return (0xFF shl 24) or (v shl 16) or (v shl 8) or v }

    private fun grid(cols: Int, rows: Int, l: (Int) -> Float): CellGrid {
        val lum = FloatArray(cols * rows) { l(it) }
        return CellGrid(cols, rows, lum, IntArray(cols * rows) { gray(lum[it]) })
    }

    /** Cell 0 has luminance [l]; the rest are white, so l' equals l. */
    private fun oneAt(l: Float) = grid(10, 10) { if (it == 0) l else 1f }

    private fun values(vararg changes: Pair<String, Any>): Values =
        changes.fold(Characters.descriptor.defaults()) { v, (id, value) -> v.with(id, value) }

    private fun plan(grid: CellGrid, vararg changes: Pair<String, Any>, seed: Int = 1) =
        Characters.plan(grid, values(*changes), seed)

    @Test fun gridNeverEmpty() { assertEquals(1 to 1, gridSize(1, 1, 80, 0.6f)) }

    @Test fun gridAt1080() { assertEquals(163 to 98, gridSize(1080, 1080, 11, 0.6f)) }

    @Test fun gridIsTheSameAtEveryExportScale() {
        for (size in 3..80) {
            val once = gridSize(2048, 1536, size, 0.6f)
            assertEquals(once, gridSize(4096, 3072, size, 0.6f))
            assertEquals(once, gridSize(8192, 6144, size, 0.6f))
        }
    }

    @Test fun extremeShapesHaveCells() {
        for ((w, h) in listOf(8000 to 100, 100 to 8000, 8000 to 1, 1 to 8000)) for (size in listOf(3, 80)) {
            val (cols, rows) = gridSize(w, h, size, 0.6f)
            assertTrue("$w x $h at $size", cols >= 1 && rows >= 1)
        }
    }

    @Test fun samplingAveragesEachCell() {
        val black = gray(0f); val white = gray(1f)
        val cells = sampleCells(intArrayOf(black, white, white, white, black, white, white, white), 4, 2, 2, 1)
        assertArrayEquals(floatArrayOf(0.5f, 1f), cells.lum, 0.01f)
        assertEquals(white, cells.color[1])
    }

    @Test fun samplingUsesPerceivedBrightness() {
        val cells = sampleCells(intArrayOf(0xFFFF0000.toInt(), 0xFF00FF00.toInt(), 0xFF0000FF.toInt()), 3, 1, 3, 1)
        assertArrayEquals(floatArrayOf(0.2126f, 0.7152f, 0.0722f), cells.lum, 0.001f)
    }

    @Test fun samplingCopesWithFewerPixelsThanCells() {
        val cells = sampleCells(intArrayOf(gray(1f)), 1, 1, 5, 3)
        assertEquals(15, cells.lum.size)
        assertTrue(cells.lum.all { it > 0.99f })
    }

    @Test fun brightCellGetsDensestChar() {
        assertEquals('@'.code, plan(oneAt(1f), "chars" to "@. ").glyph[0])
        assertEquals('.'.code, plan(oneAt(0.5f), "chars" to "@. ", "hideShadows" to 0).glyph[0])
        assertEquals(Shape.NONE, plan(oneAt(0f), "chars" to "@. ", "hideShadows" to 0).shape[0])
    }

    @Test fun invertFlipsRamp() {
        val inverted = arrayOf<Pair<String, Any>>("chars" to "@. ", "invert" to true, "hideShadows" to 0)
        assertEquals(Shape.NONE, plan(oneAt(1f), *inverted).shape[0])
        assertEquals('@'.code, plan(oneAt(0f), *inverted).glyph[0])
    }

    @Test fun hideShadowsEmptiesDarkCells() {
        assertEquals(Shape.NONE, plan(oneAt(0.3f), "hideShadows" to 42).shape[0])
        assertEquals(Shape.GLYPH, plan(oneAt(0.3f), "hideShadows" to 0).shape[0])
    }

    @Test fun halfCoverageKeepsHalf() {
        assertEquals(8, plan(grid(4, 4) { 1f }, "coverage" to 50).shape.count { it != Shape.NONE })
        assertEquals(16, plan(grid(4, 4) { 1f }, "coverage" to 100).shape.count { it != Shape.NONE })
        assertEquals(0, plan(grid(4, 4) { 1f }, "coverage" to 0).shape.count { it != Shape.NONE })
    }

    @Test fun brightnessChangesColourNotGlyph() {
        val normal = plan(oneAt(0.6f), "brightness" to 0)
        val brighter = plan(oneAt(0.6f), "brightness" to 50)
        assertArrayEquals(normal.glyph, brighter.glyph)
        assertNotEquals(normal.color[0], brighter.color[0])
    }

    @Test fun highlightDoesNotCrushTheRest() {
        val marks = plan(grid(10, 10) { if (it == 0) 1f else 0.3f }, "hideShadows" to 42)
        assertEquals(100, marks.shape.count { it == Shape.GLYPH })
    }

    @Test fun nearlyBlackPhotoIsNotBlownUp() {
        // The 0.25 floor keeps a dark photo dark: 0.05 / 0.25 = 0.2, below hide shadows.
        assertTrue(plan(grid(10, 10) { 0.05f }).shape.all { it == Shape.NONE })
    }

    @Test fun oddCustomCharactersDoNotCrash() {
        for (chars in listOf("", " ", "    ")) {
            assertTrue(plan(oneAt(1f), "chars" to chars).shape.all { it == Shape.NONE })
            assertTrue(plan(oneAt(1f), "chars" to chars, "randomize" to true).shape.all { it == Shape.NONE })
        }
        val emoji = plan(oneAt(1f), "chars" to "🙂")
        assertTrue(emoji.shape.all { it == Shape.GLYPH })
        assertTrue(emoji.glyph.all { it == 0x1F642 })
    }

    @Test fun joinersAreNotMarks() {
        assertArrayEquals(intArrayOf(0x2764, ' '.code), rampCodePoints("\u2764\uFE0F "))
    }

    @Test fun veryLongRampsAreThinnedTo256() {
        val long = String(CharArray(1000) { (0x4E00 + it).toChar() })
        val ramp = rampCodePoints(long)
        assertEquals(256, ramp.size)
        assertEquals(0x4E00, ramp.first())
        assertEquals(0x4E00 + 999, ramp.last())
    }

    @Test fun randomizeUsesTheSetAndTheSeed() {
        val white = grid(20, 20) { 1f }
        val a = plan(white, "chars" to "@#. ", "randomize" to true, seed = 1)
        assertArrayEquals(a.glyph, plan(white, "chars" to "@#. ", "randomize" to true, seed = 1).glyph)
        assertFalse(a.glyph.contentEquals(plan(white, "chars" to "@#. ", "randomize" to true, seed = 2).glyph))
        assertEquals(setOf('@'.code, '#'.code, '.'.code), a.glyph.toSet())
    }
}
