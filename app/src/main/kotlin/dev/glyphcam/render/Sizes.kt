package dev.glyphcam.render

import kotlin.math.roundToInt

const val PREVIEW_EDGE = 1440

/** [w] x [h] shrunk, if needed, so that the long side is at most [longEdge]. */
fun fitWithin(w: Int, h: Int, longEdge: Int): Pair<Int, Int> {
    val scale = minOf(1.0, longEdge.toDouble() / maxOf(w, h))
    return (w * scale).roundToInt().coerceAtLeast(1) to (h * scale).roundToInt().coerceAtLeast(1)
}
