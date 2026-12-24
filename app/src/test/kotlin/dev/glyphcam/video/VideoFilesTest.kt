package dev.glyphcam.video

import dev.glyphcam.depth.Depth
import dev.glyphcam.export.gifDelay
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoFilesTest {
    private fun difference(a: Int, b: Int) = listOf(16, 8, 0).maxOf { abs((a shr it and 0xFF) - (b shr it and 0xFF)) }

    @Test fun knownColoursHaveTheirKnownNumbers() {
        fun numbers(argb: Int): List<Int> {
            val planes = listOf(4, 1, 1).map { Plane(ByteArray(it), 2, 1) }
            fromArgb(IntArray(4) { argb }, 2, 2, planes[0], planes[1], planes[2])
            return planes.map { it.bytes[0].toInt() and 0xFF }
        }
        assertEquals(listOf(235, 128, 128), numbers(-1))
        assertEquals(listOf(16, 128, 128), numbers(0xFF shl 24))
        assertEquals("red in BT.709", listOf(63, 102, 240), numbers(0xFFFF0000.toInt()))
        assertEquals("see-through white is black", listOf(16, 128, 128), numbers(0x00FFFFFF))
    }

    /** Reads a GIF with Java's own reader, which the Android libraries hide from the compiler. */
    private fun read(gif: ByteArray): List<IntArray> {
        val io = Class.forName("javax.imageio.ImageIO")
        val reader = (io.getMethod("getImageReadersByFormatName", String::class.java).invoke(null, "gif") as Iterator<*>).next()!!
        val type = Class.forName("javax.imageio.ImageReader")
        val input = io.getMethod("createImageInputStream", Any::class.java).invoke(null, ByteArrayInputStream(gif))
        type.getMethod("setInput", Any::class.java).invoke(reader, input)
        val int = Int::class.javaPrimitiveType
        return List(type.getMethod("getNumImages", Boolean::class.javaPrimitiveType).invoke(reader, true) as Int) { i ->
            val image = type.getMethod("read", int).invoke(reader, i)!!
            val w = image.javaClass.getMethod("getWidth").invoke(image) as Int
            val h = image.javaClass.getMethod("getHeight").invoke(image) as Int
            image.javaClass.getMethod("getRGB", int, int, int, int, IntArray::class.java, int, int).invoke(image, 0, 0, w, h, null, 0, w) as IntArray
        }
    }

    private fun gif(frames: List<IntArray>, w: Int, h: Int) = ByteArrayOutputStream().also { out ->
        GifWriter(out, w, h, palette(frames)).apply { frames.forEach { write(it, 8) }; finish() }
    }.toByteArray()

    @Test fun gifsShowWhatWasPutIn() {
        // Noise fills the compressor's table several times over; a smooth sweep makes long runs.
        val w = 317; val h = 211
        val random = java.util.Random(4)
        val noise = IntArray(w * h) { if (random.nextBoolean()) 0xFFE0B27A.toInt() else 0xFF16161A.toInt() }
        val sweep = IntArray(w * h) { i -> (0xFF shl 24) or (i % w * 255 / w shl 16) or (i / w * 255 / h shl 8) or 0x40 }
        val read = read(gif(listOf(noise, sweep, noise), w, h))
        assertEquals(3, read.size)
        for ((put, got) in listOf(noise, sweep, noise).zip(read)) {
            assertEquals(put.size, got.size)
            val off = put.indices.map { difference(put[it], got[it]) }
            assertTrue("mean ${off.average()}, worst ${off.max()}", off.average() < 12 && off.max() < 50)
        }
    }

    @Test fun oneColourGifsWork() = assertTrue(read(gif(listOf(IntArray(100) { 0xFF3366CC.toInt() }), 10, 10)).single().all { difference(it, 0xFF3366CC.toInt()) < 9 })

    @Test fun gifsPlayAtTheVideosOwnSpeed() {
        // Every third picture of a video of 30 a second, for ten seconds.
        val times = (0..100).map { it * 100_000L * 999 / 1000 }
        assertEquals(999, times.zipWithNext { a, b -> gifDelay(a, b) }.sum())
    }

    @Test fun depthEasesFromOneAnswerToTheNext() {
        val answers = ArrayDeque(listOf(0f, 1f, 0.5f))
        val depth = VideoDepth { error("not used here") }
        fun at(time: Long): Float { depth.time = time; return depth.depth { Depth(floatArrayOf(answers.removeFirst()), 1, 1) }.far[0] }
        assertEquals(0f, at(0), 0f)
        assertEquals(0f, at(400_000), 0f)
        assertEquals("the second answer starts from the first", 0f, at(500_000), 0f)
        assertEquals(0.5f, at(750_000), 1e-3f)
        assertEquals("a jump back starts afresh", 0.5f, at(100_000), 0f)
    }

    @Test fun videoSizesAreEvenAndFit() {
        assertEquals(1440 to 1920, videoSize(3000, 4000, 1920) { _, _ -> true })
        assertEquals(302 to 402, videoSize(301, 401, 1920) { _, _ -> true })
        assertEquals("a phone that wants whole blocks", 1440 to 1920, videoSize(1441, 1921, 1920) { w, h -> w % 16 == 0 && h % 16 == 0 })
        assertEquals(960 to 1280, videoSize(3000, 4000, 1920) { w, _ -> w <= 1080 })
        assertNull(videoSize(100, 100, 1920) { _, _ -> false })
    }
}
