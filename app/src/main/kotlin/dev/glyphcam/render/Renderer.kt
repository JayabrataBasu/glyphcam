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
import dev.glyphcam.cells.Marks
import dev.glyphcam.cells.RectLayout
import dev.glyphcam.cells.gridSpec
import dev.glyphcam.cells.sampleGrid
import dev.glyphcam.depth.shrinkFar
import dev.glyphcam.effects.CellStyle
import dev.glyphcam.export.CLIP_EDGE
import dev.glyphcam.effects.FrameStyle
import dev.glyphcam.effects.Picture
import dev.glyphcam.effects.Style
import dev.glyphcam.effects.Values
import dev.glyphcam.motion.Motion
import dev.glyphcam.motion.animate
import java.nio.ByteBuffer
import kotlin.math.roundToInt

private const val SAMPLE_EDGE = 1440
private const val MAX_TILE = 4096

/** Styles worked out in plain Kotlin are worked out no larger than this. */
private const val MADE_EDGE = 2048

/** Turns a photo, a style and its settings into a picture. Used for both the preview and the export. */
class Renderer(private val assets: AssetManager) {
    private val thread = RenderThread()
    private var tools: Tools? = null
    private var photo: LoadedPhoto? = null
    private var target: Target? = null
    private var other: Target? = null
    private var madeTexture = 0
    private var madeFor: List<Any>? = null
    private var readBack: ByteBuffer = ByteBuffer.allocateDirect(0)

    private class Tools(val masks: MaskRenderer, val depths: DepthRenderer, val marks: MarkRenderer, val frames: FrameRenderer, val backdrop: Backdrop, val largestTexture: Int)

    /** The current photo on the GPU, and a small copy for measuring cells. */
    private class LoadedPhoto(val source: Bitmap, val texture: PhotoTexture, val small: IntArray, val smallW: Int, val smallH: Int) {
        private var grid: CellGrid? = null
        private var gridFor: GridSpec? = null

        /** The marks of a look in motion, before they are moved. */
        var plan: Pair<GridSpec, Marks>? = null
        var planFor: List<Any>? = null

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
     * [magnify] enlarges the marks of a [FrameStyle], for pictures too small to show them.
     * [mask] limits the style to a part of the picture, [depth] changes it with distance. [passes] are effects over the finished picture.
     * [motion] moves the marks of a [CellStyle]; other styles have no marks to move. The others look at the whole of it, so with them it is never drawn in tiles.
     */
    fun render(
        photo: Bitmap, style: Style, values: Values, outW: Int, outH: Int, seed: Int = 1, maxTile: Int = MAX_TILE,
        magnify: Float = 1f, passes: List<Pair<FrameStyle, Values>> = emptyList(), mask: Mask? = null, depth: DepthLook? = null, motion: Motion? = null,
    ): Bitmap = thread.run {
        val tools = tools ?: makeTools().also { tools = it }
        val loaded = load(photo)
        val draw: (Target, Int, Int) -> Unit = when (style) {
            is CellStyle -> {
                val (spec, marks) = if (motion == null) plan(loaded, style, values, outW, outH, seed) else {
                    // Only the motion changes from one moment to the next.
                    val wanted = listOf(style, values, outW, outH, seed)
                    val plan = loaded.plan?.takeIf { loaded.planFor == wanted } ?: plan(loaded, style, values, outW, outH, seed).also { loaded.plan = it; loaded.planFor = wanted }
                    plan.first to plan.second.toMove()
                }
                if (depth != null) shrinkFar(marks, depth.depth, depth.falloff)
                if (motion != null) animate(marks, motion, outH.toFloat() / outW, seed)
                tools.marks.load(marks, spec, tools.backdrop.prepare(loaded.texture, values, outW), values, outW, outH)
                tools.marks::draw
            }
            is FrameStyle -> {
                val made = if (style.make == null) 0 else made(loaded, style, values, seed, outW, outH)
                tools.frames.load(style, loaded.texture, values, outW, outH, outW / 1080f * magnify, seed, made = made)
                tools.frames::draw
            }
        }
        if (passes.isNotEmpty() || mask != null || depth != null) return@run withEffects(tools, draw, passes, mask, depth, style is FrameStyle, loaded.texture, outW, outH, seed)
        val limit = minOf(maxTile, tools.largestTexture)
        if (outW <= limit && outH <= limit) {
            val target = targetOf(outW, outH)
            draw(target, 0, 0)
            read(target)
        } else drawTiles(outW, outH, limit, draw)
    }

    private fun plan(loaded: LoadedPhoto, style: CellStyle, values: Values, outW: Int, outH: Int, seed: Int): Pair<GridSpec, Marks> {
        val spec = gridSpec(outW, outH, values.int("size"), style.layout(values))
        return spec to style.plan(loaded.cells(spec, style.samplesX, style.samplesY, outW, outH), values, seed)
    }

    /** Only the marks of a style, not drawn. Blocks like [render]. */
    fun marks(photo: Bitmap, style: CellStyle, values: Values, outW: Int, outH: Int, seed: Int): Marks = thread.run {
        if (tools == null) tools = makeTools()
        plan(load(photo), style, values, outW, outH, seed).second
    }

    /** The picture worked out by a style's own `make` step, kept until something it depends on changes. */
    private fun made(loaded: LoadedPhoto, style: FrameStyle, values: Values, seed: Int, outW: Int, outH: Int): Int {
        val (w, h) = fitWithin(outW, outH, MADE_EDGE)
        val wanted = listOf(style, style.madeFrom(values), seed, w, h)
        if (madeFor != wanted) {
            val picture = style.make!!(Picture(pixelsOf(loaded.source, w, h), w, h), values, seed)
            deleteMade()
            val bitmap = Bitmap.createBitmap(picture.pixels, picture.width, picture.height, Bitmap.Config.ARGB_8888)
            madeTexture = newTexture(GL_TEXTURE_2D, GL_LINEAR, GL_LINEAR)
            GLUtils.texImage2D(GL_TEXTURE_2D, 0, bitmap, 0)
            bitmap.recycle()
            checkGl("load the picture of ${style.descriptor.id}")
            madeFor = wanted
        }
        return madeTexture
    }

    private fun deleteMade() {
        if (madeTexture != 0) deleteTexture(madeTexture)
        madeTexture = 0
        madeFor = null
    }

    private fun withEffects(
        tools: Tools, draw: (Target, Int, Int) -> Unit, passes: List<Pair<FrameStyle, Values>>, mask: Mask?,
        depth: DepthLook?, fade: Boolean, photo: PhotoTexture,
        outW: Int, outH: Int, seed: Int,
    ): Bitmap {
        if (maxOf(outW, outH) > tools.largestTexture) throw RenderException("too large to draw with effects")
        var from = targetOf(outW, outH)
        var to = other?.takeIf { it.width == outW && it.height == outH } ?: run {
            other?.delete()
            other = null
            Target(outW, outH).also { other = it }
        }
        try {
            draw(from, 0, 0)
            if (mask != null) {
                tools.masks.draw(from, photo, mask, to)
                from = to.also { to = from }
            }
            if (depth != null) {
                tools.depths.draw(from, photo, depth, fade, to)
                from = to.also { to = from }
            }
            for ((effect, values) in passes) {
                from.makeSmallerCopies()
                tools.frames.load(effect, PhotoTexture(from.texture, outW, outH), values, outW, outH, outW / 1080f, seed, keepAlpha = true)
                tools.frames.draw(to, 0, 0)
                from = to.also { to = from }
            }
            return read(from)
        } finally {
            // Large exports would otherwise hold on to hundreds of megabytes.
            if (maxOf(outW, outH) > CLIP_EDGE) {
                target?.delete()
                target = null
                other?.delete()
                other = null
                readBack = ByteBuffer.allocateDirect(0)
            }
        }
    }

    private fun drawTiles(outW: Int, outH: Int, limit: Int, draw: (Target, Int, Int) -> Unit): Bitmap {
        val whole = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(whole)
        val replace = Paint().apply { blendMode = BlendMode.SRC }
        val target = Target(minOf(limit, outW), minOf(limit, outH))
        try {
            for (top in 0 until outH step target.height) for (left in 0 until outW step target.width) {
                draw(target, left, top)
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
        other?.delete()
        deleteMade()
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
            MaskRenderer(Program(vertex, text("mask.frag"))),
            DepthRenderer(Program(vertex, text("depth.frag"))),
            MarkRenderer(Program(vertex, text("marks.frag"))),
            FrameRenderer(assets, vertex),
            Backdrop(Program(vertex, text("blur.frag"))),
            IntArray(1).also { glGetIntegerv(GL_MAX_TEXTURE_SIZE, it, 0) }[0],
        )
    }

    private fun load(source: Bitmap): LoadedPhoto {
        photo?.let {
            if (it.source === source) return it
            deleteTexture(it.texture.texture)
            tools?.backdrop?.delete()
            deleteMade()
            photo = null
        }
        val texture = newTexture(GL_TEXTURE_2D, GL_LINEAR_MIPMAP_LINEAR, GL_LINEAR)
        GLUtils.texImage2D(GL_TEXTURE_2D, 0, source, 0)
        glGenerateMipmap(GL_TEXTURE_2D)
        checkGl("load the photo")
        val scale = minOf(1f, SAMPLE_EDGE.toFloat() / maxOf(source.width, source.height))
        val w = (source.width * scale).roundToInt().coerceAtLeast(1)
        val h = (source.height * scale).roundToInt().coerceAtLeast(1)
        return LoadedPhoto(source, PhotoTexture(texture, source.width, source.height), pixelsOf(source, w, h), w, h).also { photo = it }
    }

    /** The photo at another size. Drawn on black, so see-through parts of a PNG count as black here just as they do on the GPU. */
    private fun pixelsOf(source: Bitmap, w: Int, h: Int): IntArray {
        val small = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        Canvas(small).apply {
            drawColor(Color.BLACK)
            scale(w.toFloat() / source.width, h.toFloat() / source.height)
            drawBitmap(source, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG))
        }
        return IntArray(w * h).also {
            small.getPixels(it, 0, w, 0, 0, w, h)
            small.recycle()
        }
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
