package dev.glyphcam.effects.character

import dev.glyphcam.cells.CellGrid
import dev.glyphcam.cells.Marks
import dev.glyphcam.cells.Shape
import dev.glyphcam.effects.Slider
import dev.glyphcam.effects.CellStyle
import kotlin.math.sqrt
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShapeStylesTest {
    /** Cell 0 has brightness [l] and the other 99 are white, so its l' is [l]. */
    private fun oneAt(l: Float): CellGrid {
        val lum = FloatArray(100) { if (it == 0) l else 1f }
        return CellGrid(10, 10, lum, IntArray(100) { -1 })
    }

    private fun CellStyle.at(l: Float, vararg changes: Pair<String, Any>, seed: Int = 1): Marks =
        plan(oneAt(l), changes.fold(descriptor.defaults().with("hideShadows", 0)) { v, (id, x) -> v.with(id, x) }, seed)

    private val single = mapOf(Dots to Shape.DOT, Cross to Shape.CROSS, Diamond to Shape.DIAMOND, Lines to Shape.VLINE, Diagonal to Shape.CROSSED)

    @Test fun brightCellsAreFullSize() {
        for ((style, shape) in single) {
            val marks = style.at(1f)
            assertEquals(style.descriptor.id, shape, marks.shape[0])
            assertEquals(style.descriptor.id, if (style === Diamond) 0.8f else 1f, marks.scale[0], 0f)
        }
    }

    @Test fun halfBrightCellsAreSmaller() {
        for ((style, shape) in single) {
            val marks = style.at(0.5f)
            assertEquals(style.descriptor.id, shape, marks.shape[0])
            assertEquals(style.descriptor.id, if (style === Dots) sqrt(0.5f) else if (style === Diamond) 0.4f else 0.5f, marks.scale[0], 0.001f)
        }
    }

    @Test fun blackCellsAreEmpty() {
        for (style in single.keys + Mixed + Block) assertEquals(style.descriptor.id, Shape.NONE, style.at(0f).shape[0])
    }

    @Test fun invertSwapsLargeAndSmall() {
        assertEquals(Shape.NONE, Cross.at(1f, "invert" to true).shape[0])
        assertEquals(1f, Cross.at(0f, "invert" to true).scale[0], 0f)
    }

    @Test fun blockUsesBlockCharacters() {
        val seen = listOf(1f, 0.75f, 0.5f, 0.25f).map { Block.at(it).glyph[0] }
        assertEquals("█▓▒░".map { it.code }, seen)
    }

    @Test fun diagonalGetsASecondStrokeInBrightCells() {
        assertEquals(listOf(Shape.DIAGONAL, Shape.CROSSED), listOf(0.3f, 0.7f).map { Diagonal.at(it).shape[0] })
    }

    @Test fun mixedIsAJumbleThatStaysTheSame() {
        val seen = Mixed.at(1f).shape
        assertEquals(5, seen.toSet().size)
        assertArrayEquals(seen, Mixed.at(1f).shape)
    }

    @Test fun randomizeVariesSizeWithinHalf() {
        for (style in listOf(Cross, Diamond, Lines, Diagonal, Mixed)) {
            val a = style.at(1f, "randomize" to true, seed = 1)
            assertTrue(a.scale.all { it in 0.4f..1f })
            assertTrue(a.scale.toSet().size > 50)
            assertArrayEquals(a.scale, style.at(1f, "randomize" to true, seed = 1).scale, 0f)
            assertFalse(a.scale.contentEquals(style.at(1f, "randomize" to true, seed = 2).scale))
        }
        assertEquals(5, Mixed.at(1f, "randomize" to true).shape.toSet().size)
    }

    @Test fun settingsMatchTheInventory() {
        val shadows = mapOf(Block to 42, Dots to 42, Cross to 42, Diamond to 42, Mixed to 21, Lines to 21, Diagonal to 21, Braille to 21)
        val labels = mapOf(Block to "Block Size", Dots to "Dot Size")
        for ((style, hide) in shadows) {
            val d = style.descriptor
            assertEquals(d.id, hide, d.defaults().int("hideShadows"))
            assertEquals(d.id, labels[style] ?: "Font Size", (d.settings.first { it.id == "size" } as Slider).label)
            assertEquals(d.id, style !== Dots && style !== Braille, d.settings.any { it.id == "randomize" })
            assertFalse(d.id, d.settings.any { it.id == "chars" })
        }
    }
}
