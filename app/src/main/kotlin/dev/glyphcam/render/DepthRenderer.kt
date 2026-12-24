package dev.glyphcam.render

import android.opengl.GLES31.*
import dev.glyphcam.depth.Depth
import java.nio.FloatBuffer
import kotlin.math.log2

/** What the Depth settings do to a picture. [fog] and [falloff] are 0..100. */
class DepthLook(
    val depth: Depth, val fog: Int, val fogColor: Int, val falloff: Int,
    /** Strength of the parallax, 0..100, and where the viewer has moved to, each -1..1. */
    val parallax: Int = 0, val sway: Pair<Float, Float> = 0f to 0f,
)

/** The farthest that parallax moves things apart, as a share of the picture's width. */
private const val FARTHEST = 0.07f

class DepthRenderer(private val program: Program) {
    /** With [fade] the style gives way to the photo by the falloff; marks have become smaller instead. */
    fun draw(styled: Target, photo: PhotoTexture, look: DepthLook, fade: Boolean, to: Target) {
        val texture = newTexture(GL_TEXTURE_2D, GL_LINEAR, GL_LINEAR)
        try {
            glPixelStorei(GL_UNPACK_ALIGNMENT, 4)
            glTexImage2D(GL_TEXTURE_2D, 0, GL_R16F, look.depth.width, look.depth.height, 0, GL_RED, GL_FLOAT, FloatBuffer.wrap(look.depth.far))
            checkGl("load the depth")
            program.use()
            program.texture("uStyled", 0, styled.texture)
            program.texture("uPhoto", 1, photo.texture)
            program.texture("uDepth", 2, texture)
            program.set("uTargetSize", to.width.toFloat(), to.height.toFloat())
            program.set("uPhotoLod", maxOf(0f, log2(photo.width.toFloat() / to.width)))
            program.set("uFog", look.fog / 100f)
            look.fogColor.let { program.set("uFogColor", (it shr 16 and 0xFF) / 255f, (it shr 8 and 0xFF) / 255f, (it and 0xFF) / 255f) }
            program.set("uFade", if (fade) look.falloff / 100f else 0f)
            val far = look.parallax / 100f * FARTHEST
            program.set("uShift", look.sway.first * far, look.sway.second * far * to.width / to.height)
            // Zoomed in a little, so that nothing from outside the picture is ever needed.
            program.set("uRoom", far / 2)
            to.draw()
            checkGl("draw the depth")
        } finally {
            deleteTexture(texture)
        }
    }
}
