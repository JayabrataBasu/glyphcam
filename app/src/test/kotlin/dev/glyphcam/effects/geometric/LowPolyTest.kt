package dev.glyphcam.effects.geometric

import dev.glyphcam.effects.Picture
import kotlin.math.abs
import kotlin.random.Random
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LowPolyTest {
    private fun area(p: DoubleArray, a: Int, b: Int, c: Int) =
        0.5 * ((p[2 * b] - p[2 * a]) * (p[2 * c + 1] - p[2 * a + 1]) - (p[2 * b + 1] - p[2 * a + 1]) * (p[2 * c] - p[2 * a]))

    /** The four corners of a 100 x 100 square with [more] points inside. */
    private fun square(more: Int): DoubleArray {
        val r = Random(4)
        return doubleArrayOf(0.0, 0.0, 100.0, 0.0, 100.0, 100.0, 0.0, 100.0) + DoubleArray(2 * more) { 1 + 98 * r.nextDouble() }
    }

    @Test fun trianglesCoverTheSquareOnce() {
        val p = square(200)
        val t = triangles(p).toList().chunked(3).filter { tri -> tri.all { it < p.size / 2 } }
        assertTrue("all turn the same way", t.all { (a, b, c) -> area(p, a, b, c) > 0 })
        assertEquals(10000.0, t.sumOf { (a, b, c) -> area(p, a, b, c) }, 1e-6)
        assertEquals(2 * 200 + 2, t.size)
    }

    @Test fun noPointLiesInAnotherTrianglesCircle() {
        val p = square(80)
        val n = p.size / 2
        for ((a, b, c) in triangles(p).toList().chunked(3)) {
            if (maxOf(a, b, c) >= n) continue
            val bx = p[2 * b] - p[2 * a]; val by = p[2 * b + 1] - p[2 * a + 1]
            val cx = p[2 * c] - p[2 * a]; val cy = p[2 * c + 1] - p[2 * a + 1]
            val d = 2 * (bx * cy - by * cx)
            val x = (cy * (bx * bx + by * by) - by * (cx * cx + cy * cy)) / d
            val y = (bx * (cx * cx + cy * cy) - cx * (bx * bx + by * by)) / d
            for (q in 0 until n) {
                val far = Math.hypot(p[2 * q] - p[2 * a] - x, p[2 * q + 1] - p[2 * a + 1] - y)
                assertTrue("point $q in the circle of $a $b $c", far >= Math.hypot(x, y) - 1e-6)
            }
        }
    }

    @Test fun pointsOnARegularGridWork() {
        val p = DoubleArray(2 * 121) { if (it % 2 == 0) (it / 2 % 11) * 10.0 else (it / 2 / 11) * 10.0 }
        val t = triangles(p).toList().chunked(3).filter { tri -> tri.all { it < 121 } }
        assertEquals(10000.0, t.sumOf { (a, b, c) -> area(p, a, b, c) }, 1e-6)
    }

    private val v = LowPoly.descriptor.defaults().with("wire", 0)

    @Test fun aPlainPhotoStaysPlain() {
        val grey = Picture(IntArray(120 * 90) { 0xFF406080.toInt() }, 120, 90)
        assertArrayEquals(grey.pixels, lowPoly(grey, v, 1).pixels)
    }

    @Test fun edgesStayWhereTheyAre() {
        val half = Picture(IntArray(400 * 300) { if (it % 400 < 200) 0xFF000000.toInt() else 0xFFFFFFFF.toInt() }, 400, 300)
        val out = lowPoly(half, v.with("bias", 100), 1)
        val wrong = out.pixels.indices.count { abs((out.pixels[it] and 0xFF) - (half.pixels[it] and 0xFF)) > 60 }
        assertTrue("$wrong pixels differ", wrong < 400 * 300 / 25)
    }

    @Test fun sameSeedSamePicture() {
        val photo = Picture(IntArray(100 * 100) { 0xFF000000.toInt() or (it * 7919 and 0xFFFFFF) }, 100, 100)
        assertArrayEquals(lowPoly(photo, v, 3).pixels, lowPoly(photo, v, 3).pixels)
    }
}
