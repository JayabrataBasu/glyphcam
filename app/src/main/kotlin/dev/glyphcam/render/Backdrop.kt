package dev.glyphcam.render

import android.opengl.GLES31.*
import dev.glyphcam.effects.Values
import dev.glyphcam.effects.character.BLACK
import dev.glyphcam.effects.character.BLURRED
import dev.glyphcam.effects.character.NO_BACKDROP
import kotlin.math.log2
import kotlin.math.roundToInt

/** The photo on the GPU, with smaller copies for shrinking it cleanly. */
class PhotoTexture(val texture: Int, val width: Int, val height: Int)

/** What the marks are drawn on. [kind] is the shader's number: 0 image, 1 black, 2 none. */
class BackdropImage(val kind: Int, val texture: Int, val lod: Float)

private const val SHARPEST_SIGMA = 4f

/**
 * Prepares the backdrop. The blur is made once at a small fixed size that does not depend on the output,
 * so preview, export and every export tile read the same picture.
 */
class Backdrop(private val blur: Program) {
    private var blurred: Target? = null
    private var blurredFrom = 0
    private var blurredSoftness = 0

    fun prepare(photo: PhotoTexture, values: Values, outW: Int): BackdropImage {
        val mode = values.string("backdrop")
        if (mode == BLACK) return BackdropImage(1, photo.texture, 0f)
        if (mode == NO_BACKDROP) return BackdropImage(2, photo.texture, 0f)
        val softness = if (mode == BLURRED) values.int("softness") else 0
        if (softness == 0) return BackdropImage(0, photo.texture, shrinkLod(photo.width, outW))
        return BackdropImage(0, blurredPhoto(photo, softness).texture, 0f)
    }

    private fun blurredPhoto(photo: PhotoTexture, softness: Int): Target {
        blurred?.let {
            if (blurredFrom == photo.texture && blurredSoftness == softness) return it
        }
        delete()
        // Softness is in pixels of a 1080-wide picture. Work at the size where that is a few pixels.
        val width = minOf(1080f * SHARPEST_SIGMA / maxOf(softness.toFloat(), SHARPEST_SIGMA), photo.width.toFloat())
            .roundToInt().coerceAtLeast(1)
        val height = (width.toFloat() * photo.height / photo.width).roundToInt().coerceAtLeast(1)
        val sigma = maxOf(softness * width / 1080f, 0.1f)
        val across = Target(width, height)
        try {
            val both = Target(width, height)
            blur.use()
            blur.set("uTargetSize", width.toFloat(), height.toFloat())
            blur.set("uSigma", sigma)
            blur.texture("uImage", 0, photo.texture)
            blur.set("uLod", shrinkLod(photo.width, width))
            blur.set("uStep", 1f / width, 0f)
            across.draw()
            blur.texture("uImage", 0, across.texture)
            blur.set("uLod", 0f)
            blur.set("uStep", 0f, 1f / height)
            both.draw()
            blurred = both
            blurredFrom = photo.texture
            blurredSoftness = softness
            checkGl("blur the backdrop")
            return both
        } finally {
            across.delete()
        }
    }

    fun delete() {
        blurred?.delete()
        blurred = null
    }

    private fun shrinkLod(from: Int, to: Int) = maxOf(0f, log2(from.toFloat() / to))
}
