package dev.glyphcam.video

import dev.glyphcam.cells.bayer
import java.io.OutputStream

private fun bin(argb: Int) = (argb shr 9 and 0x7C00) or (argb shr 6 and 0x3E0) or (argb shr 3 and 0x1F)
private fun red(bin: Int) = bin shr 10
private fun green(bin: Int) = bin shr 5 and 31
private fun blue(bin: Int) = bin and 31

/** Up to 256 colours that suit all of [frames]: the box of colours with the widest spread is split again and again. */
fun palette(frames: List<IntArray>): IntArray {
    val count = IntArray(1 shl 15)
    for (frame in frames) for (p in frame) count[bin(p)]++
    class Colours(val bins: List<Int>) {
        val parts = listOf<(Int) -> Int>(::red, ::green, ::blue)
        val widest = parts.maxBy { part -> bins.maxOf(part) - bins.minOf(part) }
        val spread = bins.maxOf(widest) - bins.minOf(widest)
        val size = bins.sumOf { count[it].toLong() }
        // Both wide and common boxes deserve a split.
        val need = spread * Math.sqrt(size.toDouble())
        fun mean(part: (Int) -> Int) = (bins.sumOf { part(it) * count[it].toLong() } * 255.0 / 31 / size).toInt().coerceIn(0, 255)
    }
    val boxes = arrayListOf(Colours(count.indices.filter { count[it] > 0 }))
    while (boxes.size < 256) {
        val box = boxes.maxBy { it.need }
        if (box.spread == 0) break
        val sorted = box.bins.sortedBy(box.widest)
        var seen = 0L
        val half = sorted.indexOfFirst { seen += count[it]; seen * 2 >= box.size }.coerceIn(0, sorted.size - 2) + 1
        boxes -= box
        boxes += Colours(sorted.subList(0, half))
        boxes += Colours(sorted.subList(half, sorted.size))
    }
    return IntArray(boxes.size) { i -> boxes[i].run { (0xFF shl 24) or (mean(::red) shl 16) or (mean(::green) shl 8) or mean(::blue) } }
}

/** Writes a GIF that repeats for ever. Every frame uses the same [colours], so nothing flickers. */
class GifWriter(private val out: OutputStream, private val width: Int, private val height: Int, private val colours: IntArray) {
    private val nearest = IntArray(1 shl 15) { -1 }

    init {
        out.write("GIF89a".toByteArray())
        short(width); short(height)
        out.write(0xF7); out.write(0); out.write(0)
        for (i in 0 until 256) colours.getOrElse(i) { 0 }.let { out.write(it shr 16 and 0xFF); out.write(it shr 8 and 0xFF); out.write(it and 0xFF) }
        out.write(0x21); out.write(0xFF); out.write(11)
        out.write("NETSCAPE2.0".toByteArray())
        out.write(3); out.write(1); short(0); out.write(0)
    }

    /** [hundredths] of a second is how long the picture stays. */
    fun write(argb: IntArray, hundredths: Int) {
        out.write(0x21); out.write(0xF9); out.write(4); out.write(4); short(hundredths); out.write(0); out.write(0)
        out.write(0x2C); short(0); short(0); short(width); short(height); out.write(0)
        val indices = ByteArray(argb.size) { i ->
            // A fine fixed pattern hides the steps between the few colours.
            val shift = ((bayer(i % width, i / width) - 0.5f) * 12).toInt()
            val p = argb[i]
            fun part(s: Int) = ((p shr s and 0xFF) + shift).coerceIn(0, 255) shl s
            closest(bin(part(16) or part(8) or part(0))).toByte()
        }
        compress(indices)
    }

    fun finish() { out.write(0x3B); out.flush() }

    private fun short(v: Int) { out.write(v and 0xFF); out.write(v shr 8 and 0xFF) }

    private fun closest(bin: Int): Int {
        if (nearest[bin] >= 0) return nearest[bin]
        val r = red(bin) * 255 / 31
        val g = green(bin) * 255 / 31
        val b = blue(bin) * 255 / 31
        return colours.indices.minBy { i ->
            val dr = r - (colours[i] shr 16 and 0xFF)
            val dg = g - (colours[i] shr 8 and 0xFF)
            val db = b - (colours[i] and 0xFF)
            2 * dr * dr + 4 * dg * dg + 3 * db * db
        }.also { nearest[bin] = it }
    }

    /** The GIF's own compression: repeated runs of pixels become numbers of 9 to 12 bits. */
    private fun compress(pixels: ByteArray) {
        out.write(8)
        val block = ByteArray(255)
        var filled = 0
        var bits = 0
        var held = 0
        fun byte(b: Int) {
            block[filled++] = b.toByte()
            if (filled == 255) { out.write(255); out.write(block); filled = 0 }
        }
        fun code(c: Int, size: Int) {
            bits = bits or (c shl held)
            held += size
            while (held >= 8) { byte(bits and 0xFF); bits = bits ushr 8; held -= 8 }
        }
        val clear = 256
        // Known runs: (number of the shorter run, next pixel) to the longer run's number.
        val next = ShortArray(4096 * 256)
        var free = 258
        var size = 9
        code(clear, size)
        var run = pixels[0].toInt() and 0xFF
        for (i in 1 until pixels.size) {
            val p = pixels[i].toInt() and 0xFF
            val longer = next[run * 256 + p].toInt()
            if (longer != 0) { run = longer; continue }
            code(run, size)
            if (free < 4096) {
                next[run * 256 + p] = free.toShort()
                if (free == 1 shl size) size++
                free++
            } else {
                code(clear, size)
                next.fill(0)
                free = 258
                size = 9
            }
            run = p
        }
        code(run, size)
        code(257, size)
        if (held > 0) byte(bits and 0xFF)
        if (filled > 0) { out.write(filled); out.write(block, 0, filled) }
        out.write(0)
    }
}
