package dev.glyphcam.effects.signal

import dev.glyphcam.effects.Picture
import dev.glyphcam.effects.Values
import kotlin.math.max
import kotlin.math.min

/** 0 to 255: how bright, which hue or how strong the colour is. */
internal fun sortKey(color: Int, key: String): Int {
    val r = color shr 16 and 0xFF
    val g = color shr 8 and 0xFF
    val b = color and 0xFF
    if (key == "Brightness") return (r * 54 + g * 183 + b * 19) shr 8
    val high = max(r, max(g, b))
    val wide = high - min(r, min(g, b))
    if (key == "Saturation") return if (high == 0) 0 else wide * 255 / high
    if (wide == 0) return 0
    val sixth = when (high) {
        r -> (g - b).toFloat() / wide + if (g < b) 6 else 0
        g -> (b - r).toFloat() / wide + 2
        else -> (r - g).toFloat() / wide + 4
    }
    return (sixth * 255 / 6).toInt().coerceIn(0, 255)
}

/** Puts the pixels of every stretch between From and To in order, along rows or columns. */
fun pixelSort(photo: Picture, values: Values, seed: Int): Picture {
    val across = values.string("direction") == "Horizontal"
    val key = values.string("key")
    val low = values.int("low") * 255 / 100
    val high = values.int("high") * 255 / 100
    val longest = (values.int("run") * photo.width / 1080f).toInt().coerceAtLeast(2)
    val reverse = values.bool("reverse")
    val out = photo.pixels.copyOf()
    val lines = if (across) photo.height else photo.width
    val length = if (across) photo.width else photo.height
    val step = if (across) 1 else photo.width
    val keys = IntArray(length)
    val copy = IntArray(length)
    val counts = IntArray(257)

    /** A counting sort: pixels with the same key stay in the order they were. */
    fun sort(first: Int, from: Int, until: Int) {
        counts.fill(0)
        for (i in from until until) {
            if (reverse) keys[i] = 255 - keys[i]
            counts[keys[i] + 1]++
            copy[i] = out[first + i * step]
        }
        for (k in 1..256) counts[k] += counts[k - 1]
        for (i in from until until) out[first + (from + counts[keys[i]]++) * step] = copy[i]
    }

    for (line in 0 until lines) {
        val first = if (across) line * photo.width else line
        for (i in 0 until length) keys[i] = sortKey(out[first + i * step], key)
        var start = 0
        while (start < length) {
            if (keys[start] !in low..high) { start++; continue }
            var end = start + 1
            while (end < length && end - start < longest && keys[end] in low..high) end++
            if (end - start > 1) sort(first, start, end)
            start = end
        }
    }
    return Picture(out, photo.width, photo.height)
}
