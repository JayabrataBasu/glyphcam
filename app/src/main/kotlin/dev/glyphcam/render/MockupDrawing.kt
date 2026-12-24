package dev.glyphcam.render

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import dev.glyphcam.mockup.Align
import dev.glyphcam.mockup.Box
import dev.glyphcam.mockup.Mockup
import dev.glyphcam.mockup.Shade
import dev.glyphcam.mockup.Shape
import dev.glyphcam.mockup.Slot
import dev.glyphcam.mockup.Words
import dev.glyphcam.mockup.cutFor
import kotlin.math.roundToInt

/** [picture] in its mock-up, [width] pixels wide. */
fun drawMockup(assets: AssetManager, mockup: Mockup, picture: Bitmap, width: Int): Bitmap {
    val unit = width / 1000f
    val out = Bitmap.createBitmap(width, (mockup.height * unit).roundToInt(), Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out).apply { scale(unit, unit) }
    for (part in mockup.parts) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
        fun rectangle(x: Float, y: Float, w: Float, h: Float, round: Float) =
            if (round > 0) canvas.drawRoundRect(RectF(x, y, x + w, y + h), minOf(round, w / 2), minOf(round, h / 2), paint) else canvas.drawRect(x, y, x + w, y + h, paint)
        when (part) {
            is Box -> {
                paint.color = part.color.toInt()
                if (part.to != part.color) {
                    paint.color = 0xFF shl 24
                    paint.shader = LinearGradient(0f, part.y, 0f, part.y + part.h, part.color.toInt(), part.to.toInt(), Shader.TileMode.CLAMP)
                }
                rectangle(part.x, part.y, part.w, part.h, part.round)
            }
            is Shade -> {
                paint.color = (255 * part.strength).roundToInt() shl 24
                // In layout units: the canvas scales it with everything else.
                paint.maskFilter = BlurMaskFilter(part.blur, BlurMaskFilter.Blur.NORMAL)
                rectangle(part.x, part.y, part.w, part.h, part.round)
            }
            is Shape -> {
                paint.color = part.color.toInt()
                canvas.drawPath(outline(part.points), paint)
            }
            is Slot -> {
                val c = part.corners
                val (left, top, right, bottom) = cutFor(picture.width, picture.height, c).map { it.toFloat() }
                val matrix = Matrix().apply { setPolyToPoly(floatArrayOf(left, top, right, top, right, bottom, left, bottom), 0, c, 0, 4) }
                // Behind see-through pictures there is white paper.
                paint.color = 0xFFFFFFFF.toInt()
                val shapes = { if (part.round > 0) rectangle(c[0], c[1], c[2] - c[0], c[5] - c[1], part.round) else canvas.drawPath(outline(c), paint) }
                if (picture.hasAlpha()) shapes()
                paint.shader = BitmapShader(picture, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
                    filterMode = BitmapShader.FILTER_MODE_LINEAR
                    setLocalMatrix(matrix)
                }
                shapes()
            }
            is Words -> {
                paint.typeface = typefaceOf(assets, part.font, part.weight)
                paint.textSize = part.size
                paint.color = part.color.toInt()
                paint.textAlign = when (part.align) { Align.LEFT -> Paint.Align.LEFT; Align.CENTER -> Paint.Align.CENTER; Align.RIGHT -> Paint.Align.RIGHT }
                canvas.drawText(part.text, part.x, part.y, paint)
            }
        }
    }
    return out
}

private fun outline(points: FloatArray) = Path().apply {
    moveTo(points[0], points[1])
    for (i in 2 until points.size step 2) lineTo(points[i], points[i + 1])
    close()
}
