package dev.glyphcam.depth

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import dev.glyphcam.cells.Marks
import dev.glyphcam.cells.Shape
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import org.tensorflow.lite.Interpreter

/** How far away each place of a photo is: 0 nearest, 1 farthest, row by row. */
class Depth(val far: FloatArray, val width: Int, val height: Int)

// The size, order and colour scale the model was made for; the photo is stretched to it.
private const val WIDTH = 686
private const val HEIGHT = 518
private val MEAN = floatArrayOf(0.485f, 0.456f, 0.406f)
private val SPREAD = floatArrayOf(0.229f, 0.224f, 0.225f)
private const val MODEL = "depth/depth_anything_v2_small.tflite"

/** Hands over the colours of [pixels] in the order the model reads them. */
internal inline fun modelInput(pixels: IntArray, put: (Int, Float) -> Unit) {
    for (channel in 0..2) for (i in pixels.indices)
        put(channel * pixels.size + i, ((pixels[i] shr (16 - 8 * channel) and 0xFF) / 255f - MEAN[channel]) / SPREAD[channel])
}

/** The model's answer (larger is nearer, no fixed scale) as 0..1; one place in a hundred at either end may lie outside and is cut off. */
internal fun farness(raw: FloatArray): FloatArray {
    val sorted = raw.sortedArray()
    val low = sorted[(raw.size - 1) / 100]
    val high = sorted[(raw.size - 1) * 99 / 100]
    if (high - low < 1e-6f) return FloatArray(raw.size)
    return FloatArray(raw.size) { ((high - raw[it]) / (high - low)).coerceIn(0f, 1f) }
}

/** Makes marks smaller the farther away they are; at a [falloff] of 100 the farthest vanish. */
fun shrinkFar(marks: Marks, depth: Depth, falloff: Int) {
    for (i in marks.shape.indices) {
        if (marks.shape[i] == Shape.NONE) continue
        val x = ((i % marks.cols + 0.5f) / marks.cols * depth.width).toInt()
        val y = ((i / marks.cols + 0.5f) / marks.rows * depth.height).toInt()
        marks.scale[i] *= 1 - falloff / 100f * depth.far[y * depth.width + x]
        if (marks.scale[i] < 0.02f) marks.shape[i] = Shape.NONE
    }
}

fun interface DepthSource {
    /** May take a moment; do not call on the UI thread. */
    fun of(photo: Bitmap): Depth
}

/** Works out the depth of a photo with Depth Anything V2 Small, on the phone. Keeps the answer for the last photo. */
class DepthFinder(private val assets: AssetManager) : DepthSource {
    private var photo: Bitmap? = null
    private var depth: Depth? = null

    @Synchronized override fun of(photo: Bitmap): Depth {
        depth?.let { if (this.photo === photo) return it }
        return find(photo).also { depth = it; this.photo = photo }
    }

    private fun find(photo: Bitmap): Depth {
        val small = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        // First halved step by step, or most of a large photo would be skipped over.
        var from = photo
        while (from.width >= 2 * WIDTH && from.height >= 2 * HEIGHT) {
            val half = Bitmap.createScaledBitmap(from, from.width / 2, from.height / 2, true)
            if (from !== photo) from.recycle()
            from = half
        }
        Canvas(small).apply {
            drawColor(Color.BLACK)
            scale(WIDTH / from.width.toFloat(), HEIGHT / from.height.toFloat())
            drawBitmap(from, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG))
        }
        if (from !== photo) from.recycle()
        val pixels = IntArray(WIDTH * HEIGHT).also { small.getPixels(it, 0, WIDTH, 0, 0, WIDTH, HEIGHT) }
        small.recycle()

        fun buffer(floats: Int) = ByteBuffer.allocateDirect(4 * floats).order(ByteOrder.nativeOrder())
        val input = buffer(3 * WIDTH * HEIGHT)
        val output = buffer(WIDTH * HEIGHT)
        modelInput(pixels) { i, v -> input.putFloat(4 * i, v) }
        val model = assets.openFd(MODEL).use { file ->
            file.createInputStream().channel.use { it.map(FileChannel.MapMode.READ_ONLY, file.startOffset, file.declaredLength) }
        }
        // The model needs far more memory than its answer, so it does not stay open.
        Interpreter(model, Interpreter.Options().setNumThreads(4)).use { it.run(input, output) }
        val raw = FloatArray(WIDTH * HEIGHT).also { output.rewind(); output.asFloatBuffer().get(it) }
        return Depth(farness(raw), WIDTH, HEIGHT)
    }
}
