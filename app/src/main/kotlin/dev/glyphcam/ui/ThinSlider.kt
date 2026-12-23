package dev.glyphcam.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** The whole number at [x] on a track from [start] to [end]. */
fun sliderValue(x: Float, start: Float, end: Float, min: Int, max: Int): Int {
    if (end <= start) return min
    return (min + ((x - start) / (end - start)).coerceIn(0f, 1f) * (max - min)).roundToInt()
}

/**
 * A thin line with a round handle. The filled part starts at zero when the range has negative numbers.
 * [onDone] is called once at the end of each drag or tap.
 */
@Composable
fun ThinSlider(label: String, value: Int, min: Int, max: Int, onChange: (Int) -> Unit, onDone: () -> Unit, modifier: Modifier = Modifier) {
    val change by rememberUpdatedState(onChange)
    val done by rememberUpdatedState(onDone)
    var held by remember { mutableStateOf(false) }
    Canvas(
        modifier.height(44.dp)
            .semantics {
                contentDescription = label
                progressBarRangeInfo = ProgressBarRangeInfo(value.toFloat(), min.toFloat()..max.toFloat(), max - min - 1)
                setProgress { change(it.roundToInt().coerceIn(min, max)); done(); true }
            }
            .pointerInput(min, max) {
                val edge = 10.dp.toPx()
                detectTapGestures { change(sliderValue(it.x, edge, size.width - edge, min, max)); done() }
            }
            .pointerInput(min, max) {
                val edge = 10.dp.toPx()
                detectHorizontalDragGestures(
                    onDragStart = { held = true },
                    onDragEnd = { held = false; done() },
                    onDragCancel = { held = false; done() },
                ) { touch, _ ->
                    touch.consume()
                    change(sliderValue(touch.position.x, edge, size.width - edge, min, max))
                }
            },
    ) {
        val edge = 10.dp.toPx()
        val y = size.height / 2
        fun at(v: Int) = edge + (size.width - 2 * edge) * (v - min) / (max - min).coerceAtLeast(1)
        val zero = at(0.coerceIn(min, max))
        drawLine(Line, Offset(edge, y), Offset(size.width - edge, y), 2.dp.toPx(), StrokeCap.Round)
        drawLine(Amber, Offset(zero, y), Offset(at(value), y), 2.dp.toPx(), StrokeCap.Round)
        drawCircle(Panel, 11.dp.toPx(), Offset(at(value), y))
        drawCircle(Amber, (if (held) 9 else 7).dp.toPx(), Offset(at(value), y))
    }
}
