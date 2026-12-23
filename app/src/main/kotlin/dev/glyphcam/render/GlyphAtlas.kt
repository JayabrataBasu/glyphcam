package dev.glyphcam.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.opengl.GLES31.*
import java.nio.ByteBuffer

private const val MAX_GLYPH = 512

/** Pictures of the characters in use, one texture layer each, stretched to the size of a cell. */
class GlyphAtlas {
    var texture = 0
        private set
    private var layers = emptyMap<Int, Int>()
    private var tileW = 0
    private var tileH = 0

    /** Makes sure [codePoints] (at most 256) are ready for cells of this size; returns each one's layer. */
    fun prepare(codePoints: Set<Int>, cellW: Float, cellH: Float): Map<Int, Int> {
        val shrink = minOf(1f, MAX_GLYPH / maxOf(cellW, cellH))
        val w = Math.ceil((cellW * shrink).toDouble()).toInt().coerceAtLeast(1)
        val h = Math.ceil((cellH * shrink).toDouble()).toInt().coerceAtLeast(1)
        if (texture != 0 && w == tileW && h == tileH && layers.keys.containsAll(codePoints)) return layers

        delete()
        val order = codePoints.sorted()
        val coverage = ByteBuffer.allocateDirect(w * h * order.size.coerceAtLeast(1))
        val tile = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(w * h)
        for (codePoint in order) {
            drawGlyph(tile, codePoint)
            tile.getPixels(pixels, 0, w, 0, 0, w, h)
            // The background is black, so brightness is coverage; it also keeps the features of an emoji.
            for (p in pixels) coverage.put(
                ((Color.red(p) * 54 + Color.green(p) * 183 + Color.blue(p) * 19) shr 8).toByte(),
            )
        }
        tile.recycle()
        coverage.rewind()
        texture = newTexture(GL_TEXTURE_2D_ARRAY, GL_LINEAR, GL_LINEAR)
        glPixelStorei(GL_UNPACK_ALIGNMENT, 1)
        glTexImage3D(
            GL_TEXTURE_2D_ARRAY, 0, GL_R8, w, h, order.size.coerceAtLeast(1), 0, GL_RED, GL_UNSIGNED_BYTE, coverage,
        )
        checkGl("load ${order.size} characters")
        layers = order.withIndex().associate { (layer, codePoint) -> codePoint to layer }
        tileW = w
        tileH = h
        return layers
    }

    fun delete() {
        if (texture != 0) deleteTexture(texture)
        texture = 0
        layers = emptyMap()
    }
}

private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color = Color.WHITE
    typeface = Typeface.MONOSPACE
    textAlign = Paint.Align.CENTER
}
private val fill = Paint().apply { color = Color.WHITE }
private val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }

/** Draws one character in white on black, centred and no larger than the tile. */
private fun drawGlyph(tile: Bitmap, codePoint: Int) {
    val canvas = Canvas(tile)
    canvas.drawColor(Color.BLACK)
    val w = tile.width.toFloat()
    val h = tile.height.toFloat()
    if (drawBlock(canvas, codePoint, w, h) || drawBraille(canvas, codePoint, w, h)) return
    val text = String(Character.toChars(codePoint))
    textPaint.textSize = h
    val textWidth = textPaint.measureText(text)
    if (textWidth > w) textPaint.textSize = h * w / textWidth
    val metrics = textPaint.fontMetrics
    canvas.drawText(text, w / 2, h / 2 - (metrics.ascent + metrics.descent) / 2, textPaint)
}

/** Block elements (U+2580 to U+259F) must fill the cell exactly, which fonts do not promise. */
private fun drawBlock(canvas: Canvas, codePoint: Int, w: Float, h: Float): Boolean {
    fun rect(l: Float, t: Float, r: Float, b: Float) = canvas.drawRect(l * w, t * h, r * w, b * h, fill)
    fun shade(level: Int) = canvas.drawColor(Color.rgb(level, level, level))
    fun quarters(topLeft: Boolean, topRight: Boolean, bottomLeft: Boolean, bottomRight: Boolean) {
        if (topLeft) rect(0f, 0f, .5f, .5f)
        if (topRight) rect(.5f, 0f, 1f, .5f)
        if (bottomLeft) rect(0f, .5f, .5f, 1f)
        if (bottomRight) rect(.5f, .5f, 1f, 1f)
    }
    when (codePoint) {
        0x2580 -> rect(0f, 0f, 1f, .5f)
        in 0x2581..0x2588 -> rect(0f, 1 - (codePoint - 0x2580) / 8f, 1f, 1f)
        in 0x2589..0x258F -> rect(0f, 0f, (0x2590 - codePoint) / 8f, 1f)
        0x2590 -> rect(.5f, 0f, 1f, 1f)
        0x2591 -> shade(64)
        0x2592 -> shade(128)
        0x2593 -> shade(191)
        0x2594 -> rect(0f, 0f, 1f, 1 / 8f)
        0x2595 -> rect(7 / 8f, 0f, 1f, 1f)
        0x2596 -> quarters(false, false, true, false)
        0x2597 -> quarters(false, false, false, true)
        0x2598 -> quarters(true, false, false, false)
        0x2599 -> quarters(true, false, true, true)
        0x259A -> quarters(true, false, false, true)
        0x259B -> quarters(true, true, true, false)
        0x259C -> quarters(true, true, false, true)
        0x259D -> quarters(false, true, false, false)
        0x259E -> quarters(false, true, true, false)
        0x259F -> quarters(false, true, true, true)
        else -> return false
    }
    return true
}

/** Braille dots evenly spread over the cell, so they also line up between cells. */
private fun drawBraille(canvas: Canvas, codePoint: Int, w: Float, h: Float): Boolean {
    if (codePoint !in 0x2800..0x28FF) return false
    val bits = intArrayOf(0x01, 0x08, 0x02, 0x10, 0x04, 0x20, 0x40, 0x80)
    val radius = 0.8f * minOf(w / 4, h / 8)
    for (i in 0 until 8) if (codePoint and bits[i] != 0)
        canvas.drawCircle(w * (0.25f + 0.5f * (i % 2)), h * (0.125f + 0.25f * (i / 2)), radius, dot)
    return true
}
