package dev.glyphcam.effects.post

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.hypot

/**
 * One painted shape. [points] are x, y, x, y… as fractions of the picture's width and height: the path of a brush,
 * or two opposite corners of a rectangle or ellipse. [brush] is the width of the brush in units of a picture 1080 wide.
 */
data class MaskShape(val kind: String, val brush: Int, val points: List<Float>) {
    /** With one more place touched. Places closer than the eye can tell are left out, to keep saved looks small. */
    fun to(x: Float, y: Float): MaskShape {
        if (kind != "Freehand") return copy(points = points.take(2) + listOf(x, y))
        val n = points.size
        return if (hypot(points[n - 2] - x, points[n - 1] - y) < 0.004f) this else copy(points = points + listOf(x, y))
    }
}

fun startShape(kind: String, brushSetting: Int, x: Float, y: Float) =
    MaskShape(kind, brushSetting * 3, if (kind == "Freehand") listOf(x, y) else listOf(x, y, x, y))

fun encodeShapes(shapes: List<MaskShape>): JSONArray = JSONArray().apply {
    for (s in shapes) put(JSONObject().put("kind", s.kind).put("brush", s.brush).put("points", JSONArray(s.points.map { Math.round(it * 10000) })))
}

/** Shapes that make no sense are left out. */
fun decodeShapes(saved: JSONArray): List<MaskShape> = (0 until saved.length()).mapNotNull { i ->
    val s = saved.optJSONObject(i) ?: return@mapNotNull null
    val points = s.optJSONArray("points") ?: return@mapNotNull null
    val read = (0 until points.length()).map { points.optInt(it) / 10000f }
    val kind = s.optString("kind")
    MaskShape(kind, s.optInt("brush", 90).coerceIn(1, 1000), read)
        .takeIf { read.size >= 2 && read.size % 2 == 0 && (kind == "Freehand" || (kind == "Rectangle" || kind == "Ellipse") && read.size == 4) }
}
