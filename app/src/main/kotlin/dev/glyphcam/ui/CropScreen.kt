package dev.glyphcam.ui

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import dev.glyphcam.photo.Corner
import dev.glyphcam.photo.CropBox
import dev.glyphcam.photo.Ratio
import dev.glyphcam.photo.centeredCrop
import dev.glyphcam.photo.moveCrop
import dev.glyphcam.photo.resizeCrop
import dev.glyphcam.photo.turnedSize
import kotlin.math.roundToInt

/** Where the turned photo sits on the canvas, and how many canvas pixels one photo pixel takes. */
private class Fit(canvas: Size, val photoW: Int, val photoH: Int) {
    val scale = minOf(canvas.width / photoW, canvas.height / photoH)
    val left = (canvas.width - photoW * scale) / 2
    val top = (canvas.height - photoH * scale) / 2

    fun toCanvas(box: CropBox) = Rect(
        Offset(left + box.left * scale, top + box.top * scale),
        Size(box.width * scale, box.height * scale),
    )
}

private fun corners(r: Rect) = mapOf(
    Corner.TOP_LEFT to r.topLeft, Corner.TOP_RIGHT to r.topRight,
    Corner.BOTTOM_LEFT to r.bottomLeft, Corner.BOTTOM_RIGHT to r.bottomRight,
)

@Composable
fun CropScreen(photo: Bitmap, initial: CropBox?, onDone: (CropBox) -> Unit, onCancel: () -> Unit) {
    var ratio by rememberSaveable { mutableStateOf(Ratio.FREE) }
    var turns by rememberSaveable { mutableIntStateOf(initial?.quarterTurns ?: 0) }
    var box by remember(photo) { mutableStateOf(initial ?: centeredCrop(photo.width, photo.height, ratio, turns)) }
    val image = remember(photo) { photo.asImageBitmap() }
    val (turnedW, turnedH) = turnedSize(photo.width, photo.height, turns)
    BackHandler(onBack = onCancel)

    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Canvas(
            Modifier.weight(1f).fillMaxWidth().padding(24.dp).pointerInput(photo, turnedW, turnedH, ratio) {
                var start = box
                var dragged = Offset.Zero
                var corner: Corner? = null
                var active = false
                val reach = 36.dp.toPx()
                detectDragGestures(
                    onDragStart = { at ->
                        val frame = Fit(Size(size.width.toFloat(), size.height.toFloat()), turnedW, turnedH).toCanvas(box)
                        val nearest = corners(frame).minBy { (it.value - at).getDistance() }
                        corner = nearest.key.takeIf { (nearest.value - at).getDistance() <= reach }
                        active = corner != null || frame.contains(at)
                        start = box
                        dragged = Offset.Zero
                    },
                    onDrag = { change, amount ->
                        if (active) {
                            change.consume()
                            dragged += amount
                            val scale = Fit(Size(size.width.toFloat(), size.height.toFloat()), turnedW, turnedH).scale
                            val dx = (dragged.x / scale).roundToInt()
                            val dy = (dragged.y / scale).roundToInt()
                            val held = corner
                            box = if (held == null) moveCrop(start, dx, dy, turnedW, turnedH)
                            else resizeCrop(start, held, dx, dy, turnedW, turnedH, ratio)
                        }
                    },
                )
            },
        ) {
            val fit = Fit(size, turnedW, turnedH)
            val drawnW = (photo.width * fit.scale).roundToInt().coerceAtLeast(1)
            val drawnH = (photo.height * fit.scale).roundToInt().coerceAtLeast(1)
            rotate(90f * turns) {
                drawImage(
                    image,
                    dstOffset = IntOffset(((size.width - drawnW) / 2).roundToInt(), ((size.height - drawnH) / 2).roundToInt()),
                    dstSize = IntSize(drawnW, drawnH),
                    filterQuality = FilterQuality.Medium,
                )
            }
            drawFrame(fit, fit.toCanvas(box))
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (option in Ratio.entries) FilterChip(
                selected = option == ratio,
                onClick = { ratio = option; box = centeredCrop(photo.width, photo.height, option, turns) },
                label = { Text(option.label) },
            )
        }
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = onCancel) { Text("Back") }
            TextButton(onClick = {
                turns = (turns + 1) % 4
                box = centeredCrop(photo.width, photo.height, ratio, turns)
            }) { Text("Rotate") }
            Button(onClick = { onDone(box) }) { Text("Next") }
        }
    }
}

/** Darkens everything outside the crop and draws its border, thirds and corner handles. */
private fun DrawScope.drawFrame(fit: Fit, r: Rect) {
    val shade = Color.Black.copy(alpha = 0.6f)
    val photoRight = fit.left + fit.photoW * fit.scale
    val photoBottom = fit.top + fit.photoH * fit.scale
    drawRect(shade, Offset(fit.left, fit.top), Size(photoRight - fit.left, r.top - fit.top))
    drawRect(shade, Offset(fit.left, r.bottom), Size(photoRight - fit.left, photoBottom - r.bottom))
    drawRect(shade, Offset(fit.left, r.top), Size(r.left - fit.left, r.height))
    drawRect(shade, Offset(r.right, r.top), Size(photoRight - r.right, r.height))
    val thin = Color.White.copy(alpha = 0.4f)
    for (i in 1..2) {
        drawLine(thin, Offset(r.left + r.width * i / 3, r.top), Offset(r.left + r.width * i / 3, r.bottom))
        drawLine(thin, Offset(r.left, r.top + r.height * i / 3), Offset(r.right, r.top + r.height * i / 3))
    }
    drawRect(Color.White, r.topLeft, r.size, style = Stroke(1.5.dp.toPx()))
    for (point in corners(r).values) drawCircle(Color.White, 7.dp.toPx(), point)
}
