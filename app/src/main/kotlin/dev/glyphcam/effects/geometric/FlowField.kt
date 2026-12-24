package dev.glyphcam.effects.geometric

import dev.glyphcam.effects.Picture
import dev.glyphcam.effects.Values
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/** The direction of the outlines at any place, from a small copy of the photo. Directions have no front or back, so they are averaged as double angles. */
private class Outlines(photo: Picture) {
    val step = max(1, photo.width / 160)
    val cols = (photo.width + step - 1) / step
    val rows = (photo.height + step - 1) / step
    val c = FloatArray(cols * rows)
    val s = FloatArray(cols * rows)

    init {
        val grey = FloatArray(cols * rows)
        val much = IntArray(cols * rows)
        for (y in 0 until photo.height) for (x in 0 until photo.width) {
            val p = photo.pixels[y * photo.width + x]
            val i = y / step * cols + x / step
            grey[i] += ((p shr 16 and 0xFF) * 54 + (p shr 8 and 0xFF) * 183 + (p and 0xFF) * 19) / 65280f
            much[i]++
        }
        for (i in grey.indices) grey[i] /= much[i]
        fun at(x: Int, y: Int) = grey[y.coerceIn(0, rows - 1) * cols + x.coerceIn(0, cols - 1)]
        for (y in 0 until rows) for (x in 0 until cols) {
            val gx = at(x + 1, y) - at(x - 1, y)
            val gy = at(x, y + 1) - at(x, y - 1)
            // The outline runs across the slope: its double angle is the slope's, turned half round.
            c[y * cols + x] = gy * gy - gx * gx
            s[y * cols + x] = -2 * gx * gy
        }
        repeat(3) { smooth(c); smooth(s) }
    }

    private fun smooth(v: FloatArray) {
        val r = 2
        val copy = v.copyOf()
        for (y in 0 until rows) for (x in 0 until cols) {
            var sum = 0f
            for (k in -r..r) sum += copy[y * cols + (x + k).coerceIn(0, cols - 1)]
            v[y * cols + x] = sum / (2 * r + 1)
        }
        v.copyInto(copy)
        for (y in 0 until rows) for (x in 0 until cols) {
            var sum = 0f
            for (k in -r..r) sum += copy[(y + k).coerceIn(0, rows - 1) * cols + x]
            v[y * cols + x] = sum / (2 * r + 1)
        }
    }
}

/** Slow random hills, -1..1. */
private class Hills(seed: Int) {
    private val table = Random(seed).let { r -> FloatArray(256) { r.nextFloat() * 2 - 1 } }
    fun at(x: Float, y: Float): Float {
        val ix = kotlin.math.floor(x).toInt(); val iy = kotlin.math.floor(y).toInt()
        fun h(a: Int, b: Int) = table[(a * 73 + b * 151) and 255]
        fun soft(t: Float) = t * t * (3 - 2 * t)
        val fx = soft(x - ix); val fy = soft(y - iy)
        val top = h(ix, iy) + (h(ix + 1, iy) - h(ix, iy)) * fx
        val low = h(ix, iy + 1) + (h(ix + 1, iy + 1) - h(ix, iy + 1)) * fx
        return top + (low - top) * fy
    }
}

/** The photo painted over with long brush strokes that follow its outlines; where there are none they follow the set angle. */
fun flowField(photo: Picture, values: Values, look: Int): Picture {
    val seed = look * 1009 + values.int("seed")
    val w = photo.width; val h = photo.height
    val unit = w / 1080f
    val random = Random(seed)
    val outlines = Outlines(photo)
    val hills = Hills(seed)
    val follow = values.int("follow") / 100f
    val base = (values.int("angle") - 90) * PI.toFloat() / 180
    val turbulence = values.int("turbulence") / 100f
    val bristles = values.int("bristles") / 100f
    val relief = values.int("relief") / 100f
    val out = photo.pixels.copyOf()

    fun direction(x: Float, y: Float): Float {
        val i = (y / outlines.step).toInt().coerceIn(0, outlines.rows - 1) * outlines.cols + (x / outlines.step).toInt().coerceIn(0, outlines.cols - 1)
        val pull = 0.0006f
        val c = outlines.c[i] * follow + pull * cos(2 * base)
        val s = outlines.s[i] * follow + pull * sin(2 * base)
        return atan2(s, c) / 2 + turbulence * 1.4f * hills.at(x / (170 * unit), y / (170 * unit))
    }

    fun stroke(length: Float, width: Float) {
        var x = random.nextFloat() * w; var y = random.nextFloat() * h
        val color = photo.pixels[y.toInt().coerceAtMost(h - 1) * w + x.toInt().coerceAtMost(w - 1)]
        val r = color shr 16 and 0xFF; val g = color shr 8 and 0xFF; val b = color and 0xFF
        val hairs = FloatArray(9) { random.nextFloat() - 0.5f }
        val step = max(1f, width / 5)
        var angle = direction(x, y)
        val steps = (length * (0.6f + 0.8f * random.nextFloat()) / step).toInt().coerceAtLeast(1)
        for (n in 0..steps) {
            // Go on in the direction that is closest to the one before.
            var turn = direction(x, y) - angle
            turn -= PI.toFloat() * Math.round(turn / PI.toFloat())
            angle += turn.coerceIn(-0.35f, 0.35f)
            val dx = cos(angle); val dy = sin(angle)
            x += dx * step; y += dy * step
            // The stroke ends where the photo has become another colour.
            val here = photo.pixels[y.toInt().coerceIn(0, h - 1) * w + x.toInt().coerceIn(0, w - 1)]
            if (n > 2 && abs((here shr 16 and 0xFF) - r) + abs((here shr 8 and 0xFF) - g) + abs((here and 0xFF) - b) > 170) break
            val t = n / steps.toFloat()
            val half = width / 2 * min(1f, 0.45f + 3 * t) * min(1f, 0.25f + 2.5f * (1 - t))
            // One slice across the brush, as thick as a step.
            for (py in max(0, (y - half - step).toInt())..min(h - 1, (y + half + step).toInt())) for (px in max(0, (x - half - step).toInt())..min(w - 1, (x + half + step).toInt())) {
                val ox = px + 0.5f - x; val oy = py + 0.5f - y
                if (abs(ox * dx + oy * dy) > step * 0.75f) continue
                val side = (oy * dx - ox * dy) / half
                if (abs(side) > 1) continue
                val place = (side + 1) * 4
                val k = place.toInt().coerceAtMost(7)
                val hair = hairs[k] + (hairs[k + 1] - hairs[k]) * (place - k)
                // Dry hairs leave gaps towards the end of the stroke.
                if (bristles > 0 && t > 0.55f && hair + 0.5f < bristles * (t - 0.55f) * 1.6f) continue
                val shade = 1 + bristles * 0.45f * hair - relief * 0.35f * side * abs(side)
                fun channel(v: Int) = (v * shade).toInt().coerceIn(0, 255)
                out[py * w + px] = if (shade == 1f) color else 0xFF000000.toInt() or (channel(r) shl 16) or (channel(g) shl 8) or channel(b)
            }
        }
    }

    val count = values.int("lines")
    val length = values.int("length") * 3f * unit
    val width = values.int("width") * unit
    // Large strokes first, finer ones over them.
    repeat(count * 2 / 5) { stroke(length * 1.3f, max(1.5f, width * 1.5f)) }
    repeat(count * 3 / 5) { stroke(length, max(1.5f, width)) }
    return Picture(out, w, h)
}
