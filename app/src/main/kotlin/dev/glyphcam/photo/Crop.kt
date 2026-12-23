package dev.glyphcam.photo

import android.graphics.Bitmap
import android.graphics.Matrix
import kotlin.math.abs
import kotlin.math.roundToInt

enum class Ratio(val w: Int, val h: Int) {
    FREE(0, 0), SQUARE(1, 1), R4_5(4, 5), R3_4(3, 4), R9_16(9, 16), R16_9(16, 9), R4_3(4, 3), R3_2(3, 2);

    val label: String get() = if (this == FREE) "Free" else "$w:$h"
}

enum class Corner { TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT }

/** A crop in pixels of the photo after it has been turned [quarterTurns] times clockwise. */
data class CropBox(val left: Int, val top: Int, val width: Int, val height: Int, val quarterTurns: Int)

/** The crop screen's current choices. */
data class CropDraft(val ratio: Ratio, val box: CropBox)

/** Dragging cannot make a side shorter than this, unless the photo itself is smaller. */
const val MIN_CROP = 32

/** Size of a photo after [quarterTurns] clockwise quarter turns. */
fun turnedSize(imageW: Int, imageH: Int, quarterTurns: Int): Pair<Int, Int> =
    if (quarterTurns % 2 == 0) imageW to imageH else imageH to imageW

/** The largest crop of the given ratio in the middle of the photo. */
fun centeredCrop(imageW: Int, imageH: Int, ratio: Ratio, quarterTurns: Int): CropBox {
    val (w, h) = turnedSize(imageW, imageH, quarterTurns)
    if (ratio == Ratio.FREE) return CropBox(0, 0, w, h, quarterTurns)
    val r = ratio.w.toDouble() / ratio.h
    val cropW = minOf(w.toDouble(), h * r).roundToInt().coerceIn(1, w)
    val cropH = minOf(h.toDouble(), w / r).roundToInt().coerceIn(1, h)
    return CropBox((w - cropW) / 2, (h - cropH) / 2, cropW, cropH, quarterTurns)
}

/** Moves the box, stopping at the edges. [turnedW] and [turnedH] are the photo's size after turning. */
fun moveCrop(box: CropBox, dx: Int, dy: Int, turnedW: Int, turnedH: Int): CropBox = box.copy(
    left = (box.left + dx).coerceIn(0, turnedW - box.width),
    top = (box.top + dy).coerceIn(0, turnedH - box.height),
)

/** Drags one corner by [dx], [dy]; the opposite corner stays where it is. */
fun resizeCrop(box: CropBox, corner: Corner, dx: Int, dy: Int, turnedW: Int, turnedH: Int, ratio: Ratio): CropBox {
    val fromLeft = corner == Corner.TOP_LEFT || corner == Corner.BOTTOM_LEFT
    val fromTop = corner == Corner.TOP_LEFT || corner == Corner.TOP_RIGHT
    val right = box.left + box.width
    val bottom = box.top + box.height
    val spaceW = if (fromLeft) right else turnedW - box.left
    val spaceH = if (fromTop) bottom else turnedH - box.top
    val growW = if (fromLeft) -dx else dx
    val growH = if (fromTop) -dy else dy

    val width: Int
    val height: Int
    if (ratio == Ratio.FREE) {
        width = (box.width + growW).coerceIn(minOf(MIN_CROP, spaceW), spaceW)
        height = (box.height + growH).coerceIn(minOf(MIN_CROP, spaceH), spaceH)
    } else {
        val r = ratio.w.toDouble() / ratio.h
        val maxW = minOf(spaceW.toDouble(), spaceH * r)
        val minW = minOf(MIN_CROP * maxOf(1.0, r), maxW)
        val wanted = if (abs(growW) >= abs(growH) * r) (box.width + growW).toDouble() else (box.height + growH) * r
        val w = wanted.coerceIn(minW, maxW)
        width = w.roundToInt().coerceIn(1, spaceW)
        height = (w / r).roundToInt().coerceIn(1, spaceH)
    }
    return box.copy(
        left = if (fromLeft) right - width else box.left,
        top = if (fromTop) bottom - height else box.top,
        width = width,
        height = height,
    )
}

/** Cuts the box out of [source] and turns it, touching only the pixels that are kept. */
fun applyCrop(source: Bitmap, box: CropBox): Bitmap {
    val w = source.width
    val h = source.height
    val matrix = Matrix().apply { setRotate(90f * box.quarterTurns) }
    return when (box.quarterTurns) {
        0 -> Bitmap.createBitmap(source, box.left, box.top, box.width, box.height)
        1 -> Bitmap.createBitmap(source, box.top, h - box.left - box.width, box.height, box.width, matrix, false)
        2 -> Bitmap.createBitmap(source, w - box.left - box.width, h - box.top - box.height, box.width, box.height, matrix, false)
        3 -> Bitmap.createBitmap(source, w - box.top - box.height, box.left, box.height, box.width, matrix, false)
        else -> throw IllegalArgumentException("quarterTurns must be 0 to 3")
    }
}
