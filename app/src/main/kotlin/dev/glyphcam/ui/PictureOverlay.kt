package dev.glyphcam.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import dev.glyphcam.effects.post.MaskShape

/** Where a [width] x [height] picture is when it is fitted into the middle of [box]. */
fun fittedRect(box: Size, width: Int, height: Int): Rect {
    val scale = minOf(box.width / width, box.height / height)
    val size = Size(width * scale, height * scale)
    return Rect(Offset((box.width - size.width) / 2, (box.height - size.height) / 2), size)
}

/** The place in the picture, 0 to 1 each way; places outside count as its edge. */
fun placeIn(picture: Rect, at: Offset) = Offset(
    ((at.x - picture.left) / picture.width).coerceIn(0f, 1f),
    ((at.y - picture.top) / picture.height).coerceIn(0f, 1f),
)

/** The nearest of [points] to [at] within [reach], or null. */
fun nearest(points: Map<Int, Offset>, picture: Rect, at: Offset, reach: Float): Int? = points
    .mapValues { (_, p) -> (Offset(picture.left + p.x * picture.width, picture.top + p.y * picture.height) - at).getDistance() }
    .filterValues { it <= reach }.minByOrNull { it.value }?.key

/** Points on the picture that can be dragged, by number. [onTap] is a tap away from all of them. */
@Composable
fun PointsOverlay(
    width: Int, height: Int, points: Map<Int, Offset>, active: Int,
    onPick: (Int) -> Unit, onMove: (Int, Offset) -> Unit, onDone: () -> Unit, onTap: (Offset) -> Unit,
) {
    val now by rememberUpdatedState(points)
    val pick by rememberUpdatedState(onPick)
    val move by rememberUpdatedState(onMove)
    val done by rememberUpdatedState(onDone)
    val tap by rememberUpdatedState(onTap)
    Canvas(
        Modifier.fillMaxSize()
            .pointerInput(width, height) {
                detectTapGestures { at ->
                    val picture = fittedRect(Size(size.width.toFloat(), size.height.toFloat()), width, height)
                    val hit = nearest(now, picture, at, 32.dp.toPx())
                    if (hit != null) pick(hit) else if (picture.contains(at)) tap(placeIn(picture, at))
                }
            }
            .pointerInput(width, height) {
                var held: Int? = null
                var off = Offset.Zero
                detectDragGestures(
                    onDragStart = { at ->
                        val picture = fittedRect(Size(size.width.toFloat(), size.height.toFloat()), width, height)
                        // A single point can be dragged from anywhere, so the finger need not cover it.
                        held = nearest(now, picture, at, 48.dp.toPx()) ?: now.keys.singleOrNull()
                        held?.let { i ->
                            val p = now.getValue(i)
                            off = Offset(picture.left + p.x * picture.width, picture.top + p.y * picture.height) - at
                            pick(i)
                        }
                    },
                    onDragEnd = { if (held != null) done() },
                    onDragCancel = { if (held != null) done() },
                ) { change, _ ->
                    val picture = fittedRect(Size(size.width.toFloat(), size.height.toFloat()), width, height)
                    held?.let { move(it, placeIn(picture, change.position + off)) }
                    change.consume()
                }
            },
    ) {
        val picture = fittedRect(size, width, height)
        for ((i, p) in points) {
            val at = Offset(picture.left + p.x * picture.width, picture.top + p.y * picture.height)
            drawCircle(Color.Black.copy(alpha = 0.45f), 13.dp.toPx(), at, style = Stroke(4.dp.toPx()))
            drawCircle(if (i == active) Amber else Paper, 13.dp.toPx(), at, style = Stroke(2.dp.toPx()))
            drawCircle(if (i == active) Amber else Paper, 3.dp.toPx(), at)
        }
    }
}

/** Painting the mask with a finger. [show] tints what is painted. */
@Composable
fun MaskOverlay(
    width: Int, height: Int, shapes: List<MaskShape>, show: Boolean,
    onStart: (Offset) -> Unit, onMove: (Offset) -> Unit, onDone: () -> Unit,
) {
    val start by rememberUpdatedState(onStart)
    val move by rememberUpdatedState(onMove)
    val done by rememberUpdatedState(onDone)
    // Drawn as one layer, so that overlapping strokes do not get darker.
    Canvas(
        Modifier.fillMaxSize().graphicsLayer { alpha = 0.4f; compositingStrategy = CompositingStrategy.Offscreen; clip = true }
            .pointerInput(width, height) {
                fun place(at: Offset) = placeIn(fittedRect(Size(size.width.toFloat(), size.height.toFloat()), width, height), at)
                detectDragGestures(onDragStart = { start(place(it)) }, onDragEnd = { done() }, onDragCancel = { done() }) { change, _ ->
                    move(place(change.position))
                    change.consume()
                }
            },
    ) {
        if (!show) return@Canvas
        val picture = fittedRect(size, width, height)
        fun at(p: List<Float>, i: Int) = Offset(picture.left + p[i] * picture.width, picture.top + p[i + 1] * picture.height)
        for (shape in shapes) {
            val p = shape.points
            if (shape.kind == "Freehand") {
                val path = Path().apply {
                    at(p, 0).let { moveTo(it.x, it.y); lineTo(it.x + 0.1f, it.y) }
                    for (i in 2 until p.size step 2) at(p, i).let { lineTo(it.x, it.y) }
                }
                drawPath(path, Amber, style = Stroke(shape.brush * picture.width / 1080f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            } else {
                val a = at(p, 0)
                val b = at(p, 2)
                val corner = Offset(minOf(a.x, b.x), minOf(a.y, b.y))
                val area = Size(maxOf(a.x, b.x) - corner.x, maxOf(a.y, b.y) - corner.y)
                if (shape.kind == "Rectangle") drawRect(Amber, corner, area) else drawOval(Amber, corner, area)
            }
        }
    }
}
