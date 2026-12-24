package dev.glyphcam.effects.geometric

import dev.glyphcam.effects.Picture
import dev.glyphcam.effects.Values
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Joins points (x, y, x, y, ...) into triangles that are as little pointed as possible (Delaunay).
 * Returns three point numbers per triangle. Three helper points far outside follow the given ones; triangles that use them surround the rest.
 */
fun triangles(points: DoubleArray): IntArray {
    val n = points.size / 2
    val far = 1e4 * (points.maxOf { abs(it) } + 1)
    val p = points + doubleArrayOf(-far, -far, far, -far, 0.0, far)
    // Side e runs from corner[e] to corner[next(e)]; twin[e] is the same side in the neighbouring triangle.
    val corner = IntArray(3 * (2 * n + 1))
    val twin = IntArray(corner.size) { -1 }
    var count = 1
    corner[0] = n; corner[1] = n + 1; corner[2] = n + 2
    fun next(e: Int) = if (e % 3 == 2) e - 2 else e + 1
    fun prev(e: Int) = if (e % 3 == 0) e + 2 else e - 1
    fun link(a: Int, b: Int) { twin[a] = b; if (b >= 0) twin[b] = a }
    fun side(a: Int, b: Int, x: Double, y: Double) = (p[2 * b] - p[2 * a]) * (y - p[2 * a + 1]) - (p[2 * b + 1] - p[2 * a + 1]) * (x - p[2 * a])
    fun inCircle(a: Int, b: Int, c: Int, q: Int): Boolean {
        val ax = p[2 * a] - p[2 * q]; val ay = p[2 * a + 1] - p[2 * q + 1]
        val bx = p[2 * b] - p[2 * q]; val by = p[2 * b + 1] - p[2 * q + 1]
        val cx = p[2 * c] - p[2 * q]; val cy = p[2 * c + 1] - p[2 * q + 1]
        val aa = ax * ax + ay * ay; val bb = bx * bx + by * by; val cc = cx * cx + cy * cy
        val det = ax * (by * cc - bb * cy) - ay * (bx * cc - bb * cx) + aa * (bx * cy - by * cx)
        return det > 1e-9 * max(aa, max(bb, cc))
    }
    val open = ArrayDeque<Int>()
    var at = 0
    for (i in 0 until n) {
        val x = p[2 * i]; val y = p[2 * i + 1]
        // Walk towards the point.
        var steps = 0
        while (steps++ < 3 * count + 3) {
            val e = (3 * at..3 * at + 2).firstOrNull { twin[it] >= 0 && side(corner[it], corner[next(it)], x, y) < 0 } ?: break
            at = twin[e] / 3
        }
        val t = 3 * at; val u = 3 * count++; val w = 3 * count++
        val b = corner[t + 1]; val c = corner[t + 2]; val a = corner[t]
        val tb = twin[t + 1]; val tc = twin[t + 2]
        corner[t + 2] = i
        corner[u] = b; corner[u + 1] = c; corner[u + 2] = i
        corner[w] = c; corner[w + 1] = a; corner[w + 2] = i
        link(u, tb); link(w, tc)
        link(t + 1, u + 2); link(u + 1, w + 2); link(w + 1, t + 2)
        open.addLast(t); open.addLast(u); open.addLast(w)
        // Turn the shared side of two triangles wherever that makes them less pointed.
        while (open.isNotEmpty()) {
            val e = open.removeLast()
            val o = twin[e]
            if (o < 0) continue
            val q = corner[prev(o)]
            if (!inCircle(corner[e], corner[next(e)], corner[prev(e)], q)) continue
            val afterE = twin[prev(e)]; val afterO = twin[prev(o)]
            corner[e] = q; corner[o] = i
            link(e, afterO); link(o, afterE); link(prev(e), prev(o))
            open.addLast(e); open.addLast(next(o))
        }
    }
    return corner.copyOf(3 * count)
}

private fun light(c: Int) = ((c shr 16 and 0xFF) * 54 + (c shr 8 and 0xFF) * 183 + (c and 0xFF) * 19) shr 8

/** Points for the corners of the triangles: the border, some spread evenly and the rest, by [bias] 0..1, along the outlines in the photo. */
private fun corners(photo: Picture, count: Int, bias: Double, seed: Int): DoubleArray {
    val w = photo.width; val h = photo.height
    val random = Random(seed)
    val apart = sqrt(w.toDouble() * h / count)
    val found = ArrayList<Double>()
    fun add(x: Double, y: Double) { found += x; found += y }
    val across = max(1, (w / apart).toInt()); val down = max(1, (h / apart).toInt())
    for (i in 0..across) { add(w * i.toDouble() / across, 0.0); add(w * i.toDouble() / across, h.toDouble()) }
    for (i in 1 until down) { add(0.0, h * i.toDouble() / down); add(w.toDouble(), h * i.toDouble() / down) }

    // Points keep a distance, less along outlines; a table of squares finds the near ones quickly.
    val near = 0.45 * apart
    val cols = ceil(w / near).toInt() + 1; val rows = ceil(h / near).toInt() + 1
    val table = arrayOfNulls<ArrayList<Int>>(cols * rows)
    fun put(i: Int) { val k = (found[2 * i + 1] / near).toInt() * cols + (found[2 * i] / near).toInt(); (table[k] ?: ArrayList<Int>().also { table[k] = it }) += i }
    fun free(x: Double, y: Double, distance: Double): Boolean {
        val cx = (x / near).toInt(); val cy = (y / near).toInt()
        for (v in max(0, cy - 1)..min(rows - 1, cy + 1)) for (u in max(0, cx - 1)..min(cols - 1, cx + 1))
            for (i in table[v * cols + u] ?: continue) if (hypot(found[2 * i] - x, found[2 * i + 1] - y) < distance) return false
        return true
    }
    for (i in 0 until found.size / 2) put(i)
    fun tryAt(x: Double, y: Double, distance: Double) {
        if (x < 1 || y < 1 || x > w - 1 || y > h - 1 || !free(x, y, distance)) return
        add(x, y); put(found.size / 2 - 1)
    }

    val step = max(1, w / 400)
    val gw = (w - 2 * step) / step; val gh = (h - 2 * step) / step
    if (gw > 0 && gh > 0) {
        val sums = LongArray(gw * gh)
        var sum = 0L
        for (y in 0 until gh) for (x in 0 until gw) {
            val i = (y + 1) * step * w + (x + 1) * step
            val dx = light(photo.pixels[i + step]) - light(photo.pixels[i - step])
            val dy = light(photo.pixels[i + step * w]) - light(photo.pixels[i - step * w])
            val strength = abs(dx) + abs(dy)
            sum += if (strength < 12) 0 else strength
            sums[y * gw + x] = sum
        }
        if (sum > 0) repeat((count * bias * 2).toInt()) {
            val k = sums.binarySearch(random.nextLong(sum) + 1).let { if (it < 0) -it - 1 else it }
            // The first of equal sums is the place that added to it.
            var first = k
            while (first > 0 && sums[first - 1] == sums[k]) first--
            tryAt((first % gw + 1.5) * step, (first / gw + 1.5) * step, 0.32 * apart)
        }
    }
    repeat(((count - found.size / 2) * 4).coerceAtLeast(count / 2)) {
        if (found.size / 2 < count) tryAt(random.nextDouble() * w, random.nextDouble() * h, near)
    }
    return found.toDoubleArray()
}

/** The photo folded from flat triangles, each in the mean colour of what it covers. */
fun lowPoly(photo: Picture, values: Values, seed: Int): Picture {
    val w = photo.width; val h = photo.height
    val points = corners(photo, values.int("points"), values.int("bias") / 100.0, seed * 1009 + values.int("seed"))
    val t = triangles(points)
    val n = points.size / 2
    val owner = IntArray(w * h) { -1 }
    val wire = values.int("wire") * w / 1080.0 / 2
    val lines = if (wire > 0) FloatArray(w * h) else null
    val sums = LongArray(t.size / 3 * 4)
    for (k in t.indices step 3) {
        if (max(t[k], max(t[k + 1], t[k + 2])) >= n) continue
        val x = DoubleArray(3) { points[2 * t[k + it]] }
        val y = DoubleArray(3) { points[2 * t[k + it] + 1] }
        val top = max(0, ceil(y.min() - 0.5).toInt()); val bottom = min(h - 1, ceil(y.max() - 0.5).toInt())
        for (row in top..bottom) {
            val cy = row + 0.5
            var left = Double.MAX_VALUE; var right = -Double.MAX_VALUE
            for (i in 0..2) {
                val j = (i + 1) % 3
                if (y[i] == y[j] || cy < min(y[i], y[j]) || cy > max(y[i], y[j])) continue
                val cross = x[i] + (x[j] - x[i]) * (cy - y[i]) / (y[j] - y[i])
                left = min(left, cross); right = max(right, cross)
            }
            if (left > right) continue
            for (col in max(0, ceil(left - 0.5).toInt())..min(w - 1, (right - 0.5).toInt())) {
                val at = row * w + col
                if (owner[at] >= 0) continue
                owner[at] = k / 3
                val c = photo.pixels[at]
                val s = k / 3 * 4
                sums[s] += (c shr 16 and 0xFF).toLong(); sums[s + 1] += (c shr 8 and 0xFF).toLong(); sums[s + 2] += (c and 0xFF).toLong(); sums[s + 3]++
                if (lines != null) {
                    var close = Double.MAX_VALUE
                    for (i in 0..2) {
                        val j = (i + 1) % 3
                        val dx = x[j] - x[i]; val dy = y[j] - y[i]
                        close = min(close, abs(dx * (cy - y[i]) - dy * (col + 0.5 - x[i])) / hypot(dx, dy))
                    }
                    lines[at] = (wire + 0.5 - close).coerceIn(0.0, 1.0).toFloat()
                }
            }
        }
    }
    val strength = values.int("wireStrength") / 100f
    val ink = values.color("wireColor")
    val out = IntArray(w * h)
    for (i in out.indices) {
        if (owner[i] < 0) { out[i] = if (i % w > 0) out[i - 1] else photo.pixels[i]; continue }
        val s = owner[i] * 4
        val much = (lines?.get(i) ?: 0f) * strength
        fun channel(k: Int, shift: Int): Int {
            val flat = ((sums[s + k] + sums[s + 3] / 2) / sums[s + 3]).toInt()
            return (flat + ((ink shr shift and 0xFF) - flat) * much).toInt() shl shift
        }
        out[i] = 0xFF000000.toInt() or channel(0, 16) or channel(1, 8) or channel(2, 0)
    }
    return Picture(out, w, h)
}
