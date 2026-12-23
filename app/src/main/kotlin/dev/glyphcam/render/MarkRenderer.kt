package dev.glyphcam.render

import android.opengl.GLES31.*
import dev.glyphcam.cells.Marks
import dev.glyphcam.cells.Shape
import dev.glyphcam.effects.Values
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Draws a plan of marks over a backdrop. [load] once per picture, then [draw] the whole or each tile. */
class MarkRenderer(private val program: Program) {
    private val atlas = GlyphAtlas()
    private val info = newTexture(GL_TEXTURE_2D, GL_NEAREST, GL_NEAREST)
    private val color = newTexture(GL_TEXTURE_2D, GL_NEAREST, GL_NEAREST)

    fun load(marks: Marks, backdrop: BackdropImage, values: Values, outW: Int, outH: Int) {
        val used = HashSet<Int>()
        var last = -1
        for (i in marks.shape.indices) if (marks.shape[i] == Shape.GLYPH && marks.glyph[i] != last) {
            last = marks.glyph[i]
            used += last
        }
        val layers = atlas.prepare(used, outW.toFloat() / marks.cols, outH.toFloat() / marks.rows)

        // Packed into whole numbers and copied in one go: a small cell size means hundreds of thousands of cells.
        val infoWords = IntArray(marks.shape.size)
        val colorWords = IntArray(marks.shape.size)
        last = -1
        var layer = 0
        for (i in infoWords.indices) {
            val shape = marks.shape[i]
            if (shape == Shape.NONE) continue
            if (shape == Shape.GLYPH && marks.glyph[i] != last) {
                last = marks.glyph[i]
                layer = layers.getValue(last)
            }
            infoWords[i] = rgba(shape.ordinal, (marks.scale[i].coerceIn(0f, 1f) * 255 + 0.5f).toInt(), layer, 0)
            val c = marks.color[i]
            colorWords[i] = rgba(c shr 16 and 0xFF, c shr 8 and 0xFF, c and 0xFF, 0xFF)
        }
        val infoBytes = bufferOf(infoWords)
        val colorBytes = bufferOf(colorWords)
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

/** Four bytes in the order OpenGL reads them; the phone is little-endian. */
private fun rgba(r: Int, g: Int, b: Int, a: Int) = r or (g shl 8) or (b shl 16) or (a shl 24)

private fun bufferOf(words: IntArray): ByteBuffer =
    ByteBuffer.allocateDirect(words.size * 4).order(ByteOrder.LITTLE_ENDIAN).apply { asIntBuffer().put(words) }
