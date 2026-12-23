package dev.glyphcam.render

import android.opengl.GLES31.*
import dev.glyphcam.cells.Marks
import dev.glyphcam.cells.Shape
import dev.glyphcam.effects.Values
import java.nio.ByteBuffer
import kotlin.math.roundToInt

/** Draws a plan of marks over a backdrop. [load] once per picture, then [draw] the whole or each tile. */
class MarkRenderer(private val program: Program) {
    private val atlas = GlyphAtlas()
    private val info = newTexture(GL_TEXTURE_2D, GL_NEAREST, GL_NEAREST)
    private val color = newTexture(GL_TEXTURE_2D, GL_NEAREST, GL_NEAREST)

    fun load(marks: Marks, backdrop: BackdropImage, values: Values, outW: Int, outH: Int) {
        val used = HashSet<Int>()
        for (i in marks.shape.indices) if (marks.shape[i] == Shape.GLYPH) used += marks.glyph[i]
        val layers = atlas.prepare(used, outW.toFloat() / marks.cols, outH.toFloat() / marks.rows)

        val infoBytes = ByteBuffer.allocateDirect(marks.shape.size * 4)
        val colorBytes = ByteBuffer.allocateDirect(marks.shape.size * 4)
        for (i in marks.shape.indices) {
            infoBytes.put(marks.shape[i].ordinal.toByte())
            infoBytes.put((marks.scale[i].coerceIn(0f, 1f) * 255).roundToInt().toByte())
            infoBytes.put((layers[marks.glyph[i]] ?: 0).toByte())
            infoBytes.put(0)
            colorBytes.putRgb(marks.color[i])
        }
        infoBytes.rewind()
        colorBytes.rewind()
        glBindTexture(GL_TEXTURE_2D, info)
        glTexImage2D(
            GL_TEXTURE_2D, 0, GL_RGBA8UI, marks.cols, marks.rows, 0, GL_RGBA_INTEGER, GL_UNSIGNED_BYTE, infoBytes,
        )
        glBindTexture(GL_TEXTURE_2D, color)
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, marks.cols, marks.rows, 0, GL_RGBA, GL_UNSIGNED_BYTE, colorBytes)

        program.use()
        program.texture("uBackdrop", 0, backdrop.texture)
        program.texture("uInfo", 1, info)
        program.texture("uColor", 2, color)
        program.texture("uGlyphs", 3, atlas.texture, GL_TEXTURE_2D_ARRAY)
        program.set("uOutSize", outW.toFloat(), outH.toFloat())
        program.set("uGrid", marks.cols, marks.rows)
        program.set("uBackdropKind", backdrop.kind)
        program.set("uBackdropLod", backdrop.lod)
        program.set("uBackdropOpacity", values.int("backdropOpacity") / 100f)
        program.set("uBlend", blendNumber(values.string("blend")))
        program.set("uOpacity", values.int("opacity") / 100f)
        program.set("uDotGrid", if (values.bool("dotGrid")) 1 else 0)
        checkGl("load the marks")
    }

    /** Draws the part of the picture that starts at [left], [top] and is as large as [target]. */
    fun draw(target: Target, left: Int, top: Int) {
        program.set("uOffset", left.toFloat(), top.toFloat())
        target.draw()
    }

    fun delete() {
        atlas.delete()
        deleteTexture(info)
        deleteTexture(color)
    }
}

private fun ByteBuffer.putRgb(argb: Int) {
    put((argb shr 16).toByte())
    put((argb shr 8).toByte())
    put(argb.toByte())
    put(-1)
}
