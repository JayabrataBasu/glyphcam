package dev.glyphcam.effects.signal

import dev.glyphcam.effects.Picture
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class PixelSortTest {
    private fun grey(v: Int) = 0xFF000000.toInt() or v * 0x010101
    private fun greys(p: Picture) = p.pixels.map { it and 0xFF }.toIntArray()
    private val v = PixelSort.descriptor.defaults().with("low", 20).with("high", 80).with("run", 2000)

    private fun row(vararg greys: Int) = Picture(greys.map(::grey).toIntArray(), greys.size, 1)

    @Test fun sortsOnlyBetweenTheLimits() {
        val v = v.with("run", 2000)
        val wide = IntArray(1080) { 0 }.also { intArrayOf(100, 90, 150, 60, 255, 120, 70).copyInto(it, 1) }
        val out = greys(pixelSort(row(*wide), v, 1))
        assertArrayEquals(intArrayOf(0, 60, 90, 100, 150, 255, 70, 120, 0), out.copyOf(9))
    }

    @Test fun reverseGoesFromLightToDark() {
        val wide = IntArray(1080) { 0 }.also { intArrayOf(100, 90, 150).copyInto(it, 1) }
        assertArrayEquals(intArrayOf(0, 150, 100, 90, 0), greys(pixelSort(row(*wide), v.with("reverse", true), 1)).copyOf(5))
    }

    @Test fun columnsAreSortedDownwards() {
        val out = pixelSort(Picture(intArrayOf(120, 0, 60, 0, 90, 0).map(::grey).toIntArray(), 2, 3), v.with("direction", "Vertical"), 1)
        assertArrayEquals(intArrayOf(60, 0, 90, 0, 120, 0), greys(out))
    }

    @Test fun longRunsAreCut() {
        val wide = IntArray(1080) { 200 - it % 100 }
        val out = greys(pixelSort(row(*wide), v.with("run", 10), 1))
        assertArrayEquals(IntArray(10) { 191 + it }, out.copyOf(10))
        assertArrayEquals(IntArray(10) { 181 + it }, out.copyOfRange(10, 20))
    }

    @Test fun keys() {
        assertEquals(0, sortKey(0xFFFF0000.toInt(), "Hue"))
        assertEquals(85, sortKey(0xFF00FF00.toInt(), "Hue"))
        assertEquals(170, sortKey(0xFF0000FF.toInt(), "Hue"))
        assertEquals(255, sortKey(0xFFFF0000.toInt(), "Saturation"))
        assertEquals(255, sortKey(0xFFFFFFFF.toInt(), "Brightness"))
    }
}
