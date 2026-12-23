package dev.glyphcam.render

import android.opengl.GLES31.*
import dev.glyphcam.cells.GridSpec
import dev.glyphcam.cells.HexLayout
import dev.glyphcam.cells.Marks
import dev.glyphcam.cells.Shape
import dev.glyphcam.effects.Values
import dev.glyphcam.effects.character.photoBehind
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Draws a plan of marks over a backdrop. [load] once per picture, then [draw] the whole or each tile. */
class MarkRenderer(private val program: Program) {
    private val atlas = GlyphAtlas()
    private val info = newTexture(GL_TEXTURE_2D, GL_NEAREST, GL_NEAREST)
    private val color = newTexture(GL_TEXTURE_2D, GL_NEAREST, GL_NEAREST)
    private val ink = newTexture(GL_TEXTURE_2D, GL_NEAREST, GL_NEAREST)

    fun load(marks: Marks, spec: GridSpec, backdrop: BackdropImage, values: Values, outW: Int, outH: Int) {
        val used = HashSet<Int>()
        var last = -1
        for (glyph in marks.glyph) if (glyph != last) {
            last = glyph
            if (glyph != 0) used += glyph
        }
        val layers = atlas.prepare(used, outW.toFloat() / marks.cols, outH.toFloat() / marks.rows)

        // Packed into whole numbers and copied in one go: a small cell size means hundreds of thousands of cells.
        val infoWords = IntArray(marks.shape.size)
        val colorWords = IntArray(marks.shape.size)
        val inkWords = IntArray(marks.shape.size)
        last = -1
        var layer = 0
        for (i in infoWords.indices) {
            val shape = marks.shape[i]
            if (shape == Shape.NONE) continue
            val glyph = marks.glyph[i]
            if (glyph != 0 && glyph != last) {
                last = glyph
                layer = layers.getValue(glyph)
            }
            infoWords[i] = rgba(shape.ordinal, (marks.scale[i].coerceIn(0f, 1f) * 255 + 0.5f).toInt(), layer, if (glyph != 0) 1 else 0)
            colorWords[i] = rgba(marks.color[i])
            inkWords[i] = rgba(marks.ink[i])
        }
        val infoBytes = bufferOf(infoWords)
        glBindTexture(GL_TEXTURE_2D, info)
        glTexImage2D(
            GL_TEXTURE_2D, 0, GL_RGBA8UI, marks.cols, marks.rows, 0, GL_RGBA_INTEGER, GL_UNSIGNED_BYTE, infoBytes,
        )
        for ((texture, words) in listOf(color to colorWords, ink to inkWords)) {
            glBindTexture(GL_TEXTURE_2D, texture)
            glTexImage2D(
                GL_TEXTURE_2D, 0, GL_RGBA8, marks.cols, marks.rows, 0, GL_RGBA, GL_UNSIGNED_BYTE, bufferOf(words),
            )
        }

        program.use()
        program.texture("uBackdrop", 0, backdrop.texture)
        program.texture("uInfo", 1, info)
        program.texture("uColor", 2, color)
        program.texture("uGlyphs", 3, atlas.texture, GL_TEXTURE_2D_ARRAY)
        program.texture("uInk", 4, ink)
        val b = marks.background
        program.set("uBackground", (b shr 16 and 0xFF) / 255f, (b shr 8 and 0xFF) / 255f, (b and 0xFF) / 255f)
        program.set("uGridLines", if (marks.gridLines) 1 else 0)
        program.set("uKeyGap", marks.keyGap)
        program.set("uBevel", marks.bevel)
        program.set("uOutSize", outW.toFloat(), outH.toFloat())
        program.set("uGrid", marks.cols, marks.rows)
        val layout = spec.layout
        program.set("uLayout", if (layout !is HexLayout) 0 else if (layout.flatTop) 2 else 1)
        program.set("uPitch", spec.pitch, spec.rowPitch)
        program.set("uAcross", spec.across)
        program.set("uReach", if (marks.led != null) 1 else if (marks.cube != null) 2 else 0)
        marks.led?.let {
            program.set("uLamp", it.lamp)
            program.set("uGlow", it.glow)
            program.set("uUnlit", it.unlit)
        }
        marks.cube?.let {
            program.set("uFaces", it.top, it.left, it.right)
            program.set("uOutline", it.outline)
        }
        program.set("uBackdropKind", backdrop.kind)
        program.set("uBackdropLod", backdrop.lod)
        program.set("uBackdropOpacity", values.int("backdropOpacity") / 100f)
        program.set("uBlend", blendNumber(if (values.has("blend") && photoBehind(values)) values.string("blend") else "Normal"))
        program.set("uOpacity", values.int("opacity") / 100f)
        program.set("uDotGrid", if (values.has("dotGrid") && values.bool("dotGrid")) 1 else 0)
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
        deleteTexture(ink)
    }
}

/** Four bytes in the order OpenGL reads them; the phone is little-endian. */
private fun rgba(r: Int, g: Int, b: Int, a: Int) = r or (g shl 8) or (b shl 16) or (a shl 24)

private fun rgba(argb: Int) = rgba(argb shr 16 and 0xFF, argb shr 8 and 0xFF, argb and 0xFF, 0xFF)

private fun bufferOf(words: IntArray): ByteBuffer =
    ByteBuffer.allocateDirect(words.size * 4).order(ByteOrder.LITTLE_ENDIAN).apply { asIntBuffer().put(words) }
