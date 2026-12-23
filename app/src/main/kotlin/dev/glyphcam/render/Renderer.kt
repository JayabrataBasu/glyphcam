package dev.glyphcam.render

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BlendMode
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.opengl.GLES31.*
import android.opengl.GLUtils
import dev.glyphcam.cells.CellGrid
import dev.glyphcam.cells.GridSpec
import dev.glyphcam.cells.RectLayout
import dev.glyphcam.cells.gridSpec
import dev.glyphcam.cells.sampleGrid
import dev.glyphcam.effects.Style
import dev.glyphcam.effects.Values
import java.nio.ByteBuffer
import kotlin.math.roundToInt

private const val SAMPLE_EDGE = 1440
private const val MAX_TILE = 4096

/** Turns a photo, a style and its settings into a picture. Used for both the preview and the export. */
class Renderer(private val assets: AssetManager) {
    private val thread = RenderThread()
    private var tools: Tools? = null
    private var photo: LoadedPhoto? = null
    private var target: Target? = null
    private var readBack: ByteBuffer = ByteBuffer.allocateDirect(0)

    private class Tools(val marks: MarkRenderer, val backdrop: Backdrop, val largestTexture: Int)

    /** The current photo on the GPU, and a small copy for measuring cells. */
    private class LoadedPhoto(val source: Bitmap, val texture: PhotoTexture, val small: IntArray, val smallW: Int, val smallH: Int) {
        private var grid: CellGrid? = null
        private var gridFor: GridSpec? = null

        /** [spec] was made for [outW] x [outH]. Rectangles can be measured several times finer than the marks. */
        fun cells(spec: GridSpec, finerX: Int, finerY: Int, outW: Int, outH: Int): CellGrid {
            val wanted = if (spec.layout is RectLayout) spec.copy(cols = spec.cols * finerX, rows = spec.rows * finerY) else spec
            grid?.let { if (gridFor == wanted) return it }
            return sampleGrid(small, smallW, smallH, wanted, outW, outH).also { grid = it; gridFor = wanted }
        }
    }

    /**
     * Blocks until the picture is ready; do not call on the UI thread. [photo] must not change afterwards.
     * A picture with a side longer than [maxTile] is drawn in tiles and put together.
     */
    fun render(
        photo: Bitmap, style: Style, values: Values, outW: Int, outH: Int, seed: Int = 1, maxTile: Int = MAX_TILE,
    ): Bitmap = thread.run {
        val tools = tools ?: makeTools().also { tools = it }
        val loaded = load(photo)
        val spec = gridSpec(outW, outH, values.int("size"), style.layout(values))
        val marks = style.plan(loaded.cells(spec, style.samplesX, style.samplesY, outW, outH), values, seed)
        val backdrop = tools.backdrop.prepare(loaded.texture, values, outW)
        tools.marks.load(marks, spec, backdrop, values, outW, outH)
        val limit = minOf(maxTile, tools.largestTexture)
        if (outW <= limit && outH <= limit) {
            val target = targetOf(outW, outH)
            tools.marks.draw(target, 0, 0)
            read(target)
        } else drawTiles(tools.marks, outW, outH, limit)
    }

    private fun drawTiles(marks: MarkRenderer, outW: Int, outH: Int, limit: Int): Bitmap {
        val whole = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(whole)
        val replace = Paint().apply { blendMode = BlendMode.SRC }
        val target = Target(minOf(limit, outW), minOf(limit, outH))
        try {
            for (top in 0 until outH step target.height) for (left in 0 until outW step target.width) {
                marks.draw(target, left, top)
                val tile = read(target)
                // What sticks out past the right and bottom edges is cut off here.
                canvas.drawBitmap(tile, left.toFloat(), top.toFloat(), replace)
                tile.recycle()
            }
        } finally {
            target.delete()
            readBack = ByteBuffer.allocateDirect(0)
        }
        return whole
    }

    fun close() = thread.close {
        target?.delete()
        photo?.let { deleteTexture(it.texture.texture) }
        tools?.run { marks.delete(); backdrop.delete() }
    }

    private fun makeTools(): Tools {
        fun text(name: String) = assets.open("shaders/$name").bufferedReader().use { it.readText() }
        val vertex = text("fullscreen.vert")
        val array = IntArray(1)
        glGenVertexArrays(1, array, 0)
        glBindVertexArray(array[0])
        glDisable(GL_BLEND)
        glDisable(GL_DITHER)
        return Tools(
            MarkRenderer(Program(vertex, text("marks.frag"))),
            Backdrop(Program(vertex, text("blur.frag"))),
            IntArray(1).also { glGetIntegerv(GL_MAX_TEXTURE_SIZE, it, 0) }[0],
        )
    }

    private fun load(source: Bitmap): LoadedPhoto {
        photo?.let {
            if (it.source === source) return it
            deleteTexture(it.texture.texture)
            tools?.backdrop?.delete()
            photo = null
        }
        val texture = newTexture(GL_TEXTURE_2D, GL_LINEAR_MIPMAP_LINEAR, GL_LINEAR)
        GLUtils.texImage2D(GL_TEXTURE_2D, 0, source, 0)
        glGenerateMipmap(GL_TEXTURE_2D)
        checkGl("load the photo")
        val scale = minOf(1f, SAMPLE_EDGE.toFloat() / maxOf(source.width, source.height))
        val w = (source.width * scale).roundToInt().coerceAtLeast(1)
        val h = (source.height * scale).roundToInt().coerceAtLeast(1)
        // Drawn on black, so see-through parts of a PNG count as black here just as they do on the GPU.
        val small = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        Canvas(small).apply {
            drawColor(Color.BLACK)
            scale(w.toFloat() / source.width, h.toFloat() / source.height)
            drawBitmap(source, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG))
        }
        val pixels = IntArray(w * h)
        small.getPixels(pixels, 0, w, 0, 0, w, h)
        small.recycle()
        return LoadedPhoto(source, PhotoTexture(texture, source.width, source.height), pixels, w, h).also { photo = it }
    }

    private fun targetOf(w: Int, h: Int): Target {
        target?.let {
            if (it.width == w && it.height == h) return it
            it.delete()
            target = null
        }
        return Target(w, h).also { target = it }
    }

    private fun read(from: Target): Bitmap {
        val size = from.width * from.height * 4
        if (readBack.capacity() != size) readBack = ByteBuffer.allocateDirect(size)
        readBack.rewind()
        glReadPixels(0, 0, from.width, from.height, GL_RGBA, GL_UNSIGNED_BYTE, readBack)
        checkGl("read a ${from.width} x ${from.height} picture back")
        readBack.rewind()
        return Bitmap.createBitmap(from.width, from.height, Bitmap.Config.ARGB_8888).apply { copyPixelsFromBuffer(readBack) }
    }
}
