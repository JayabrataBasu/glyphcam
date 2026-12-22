package dev.glyphcam.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.opengl.GLES31.*
import android.opengl.GLUtils
import dev.glyphcam.effects.post.MaskShape
import kotlin.math.log2

/** Painted shapes; with [invert] the style shows everywhere but there. */
class Mask(val shapes: List<MaskShape>, val invert: Boolean)

private const val MASK_EDGE = 1280

/** White where [shapes] are, on black, for a picture of [width] x [height]. */
fun maskBitmap(shapes: List<MaskShape>, width: Int, height: Int): Bitmap {
    val scale = minOf(1f, MASK_EDGE.toFloat() / maxOf(width, height))
    val w = (width * scale).toInt().coerceAtLeast(1)
    val h = (height * scale).toInt().coerceAtLeast(1)
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap).apply { drawColor(Color.BLACK) }
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    for (shape in shapes) {
        val p = shape.points
        if (shape.kind == "Freehand") {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = shape.brush * w / 1080f
            val path = Path().apply {
                moveTo(p[0] * w, p[1] * h)
                if (p.size == 2) lineTo(p[0] * w + 0.1f, p[1] * h)
                for (i in 2 until p.size step 2) lineTo(p[i] * w, p[i + 1] * h)
            }
            canvas.drawPath(path, paint)
        } else {
            paint.style = Paint.Style.FILL
            val left = minOf(p[0], p[2]) * w
            val top = minOf(p[1], p[3]) * h
            val right = maxOf(p[0], p[2]) * w
            val bottom = maxOf(p[1], p[3]) * h
            if (shape.kind == "Rectangle") canvas.drawRect(left, top, right, bottom, paint) else canvas.drawOval(left, top, right, bottom, paint)
        }
    }
    return bitmap
}

class MaskRenderer(private val program: Program) {
    fun draw(styled: Target, photo: PhotoTexture, mask: Mask, to: Target) {
        val bitmap = maskBitmap(mask.shapes, to.width, to.height)
        val texture = newTexture(GL_TEXTURE_2D, GL_LINEAR, GL_LINEAR)
        try {
            GLUtils.texImage2D(GL_TEXTURE_2D, 0, bitmap, 0)
            checkGl("load the mask")
            program.use()
            program.texture("uStyled", 0, styled.texture)
            program.texture("uPhoto", 1, photo.texture)
            program.texture("uMask", 2, texture)
            program.set("uTargetSize", to.width.toFloat(), to.height.toFloat())
            program.set("uPhotoLod", maxOf(0f, log2(photo.width.toFloat() / to.width)))
            program.set("uInvert", if (mask.invert) 1 else 0)
            to.draw()
            checkGl("draw the mask")
        } finally {
            deleteTexture(texture)
            bitmap.recycle()
        }
    }
}
