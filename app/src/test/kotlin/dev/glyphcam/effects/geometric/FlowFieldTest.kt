package dev.glyphcam.effects.geometric

import dev.glyphcam.effects.Picture
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FlowFieldTest {
    private val v = FlowField.descriptor.defaults().with("bristles", 0).with("relief", 0)

    @Test fun aPlainPhotoStaysPlain() {
        val grey = Picture(IntArray(120 * 90) { 0xFF406080.toInt() }, 120, 90)
        assertArrayEquals(grey.pixels, flowField(grey, v, 1).pixels)
    }

    @Test fun sameSeedSamePicture() {
        val photo = Picture(IntArray(100 * 100) { 0xFF000000.toInt() or (it * 7919 and 0xFFFFFF) }, 100, 100)
        assertArrayEquals(flowField(photo, v, 3).pixels, flowField(photo, v, 3).pixels)
    }

    /** Strokes that run along an outline do not carry colour across it. */
    @Test fun strokesFollowOutlines() {
        val half = Picture(IntArray(400 * 300) { if (it / 400 < 150) 0xFF000000.toInt() else 0xFFFFFFFF.toInt() }, 400, 300)
        val out = flowField(half, v.with("angle", 90).with("turbulence", 0), 1)
        val far = (0 until 400 * 300).count { val y = it / 400; (y < 130 || y > 170) && out.pixels[it] != half.pixels[it] }
        assertTrue("$far pixels far from the outline changed", far < 1200)
    }
}
