package dev.glyphcam.depth

import dev.glyphcam.cells.Marks
import dev.glyphcam.cells.Shape
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DepthTest {
    @Test fun theLargestAnswerIsNearest() {
        val far = farness(FloatArray(1000) { it.toFloat() })
        assertEquals(1f, far.first(), 0f)
        assertEquals(0f, far.last(), 0f)
        assertEquals(0.5f, far[500], 0.01f)
    }

    /** A few odd places must not squeeze all the others together. */
    @Test fun oddPlacesDoNotCount() {
        val raw = FloatArray(1000) { it.toFloat() }.also { it[3] = 1e6f }
        assertEquals(0.5f, farness(raw)[500], 0.01f)
    }

    @Test fun aFlatWallIsNearEverywhere() = assertTrue(farness(FloatArray(50) { 2f }).all { it == 0f })

    @Test fun coloursArePreparedAsTheModelExpects() {
        val out = FloatArray(6)
        modelInput(intArrayOf(0xFFFF0000.toInt(), 0xFF000000.toInt())) { i, v -> out[i] = v }
        // All reds, then all greens, then all blues.
        assertArrayEquals(floatArrayOf(2.2489f, -2.1179f, -2.0357f, -2.0357f, -1.8044f, -1.8044f), out, 1e-3f)
    }

    @Test fun farMarksShrinkAndNearOnesStay() {
        val marks = Marks(2, 1).apply { shape.fill(Shape.DOT) }
        val depth = Depth(floatArrayOf(0f, 1f), 2, 1)
        shrinkFar(marks, depth, 50)
        assertArrayEquals(floatArrayOf(1f, 0.5f), marks.scale, 1e-6f)
        shrinkFar(marks, depth, 100)
        assertEquals("nothing is left of the farthest", Shape.NONE, marks.shape[1])
    }
}
