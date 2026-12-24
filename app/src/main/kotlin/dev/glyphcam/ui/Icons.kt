package dev.glyphcam.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Our own line icons on a 24 x 24 grid. */
object Icons {
    val Back = icon("M15 5 L8 12 L15 19")
    val Undo = icon("M9 5 L4.5 9.5 L9 14 M4.5 9.5 H14 A5 5 0 0 1 14 19.5 H9")
    val Redo = icon("M15 5 L19.5 9.5 L15 14 M19.5 9.5 H10 A5 5 0 0 0 10 19.5 H15")
    val Compare = icon("M12 3 V21 M9 6 H4 V18 H9 M15 6 H20 V18 H15")
    val Camera = icon("M4 8 H8 L9.5 5.5 H14.5 L16 8 H20 V19 H4 Z M15.5 13.2 A3.5 3.5 0 1 1 8.5 13.2 A3.5 3.5 0 1 1 15.5 13.2")
    val Gallery = icon("M4 5 H20 V19 H4 Z M4 16 L9 11 L13 15 L15.5 12.5 L20 17 M16.5 8.8 V8.81")
    val Rotate = icon("M19 12 A7 7 0 1 1 16.5 6.6 M17 3 V7 H13")
    val Flip = icon("M4 9 H18 L14.5 5.5 M20 15 H6 L9.5 18.5")
    val Frame = icon("M4 4 H20 V20 H4 Z M8 8 H16 V16 H8 Z")
    val Play = icon("M8 5.5 L18.5 12 L8 18.5 Z", filled = true)
    val Pause = icon("M9 6 V18 M15 6 V18")
    val Plus = icon("M12 6 V18 M6 12 H18")
    val Flow = icon("M3 9 H9 V15 H3 Z M15 4 H21 V10 H15 Z M15 14 H21 V20 H15 Z M9 12 H12 V7 H15 M12 12 V17 H15")
    val Save = icon("M12 4 V15 M7.5 10.5 L12 15 L16.5 10.5 M5 19.5 H19")

    private const val STAR = "M12 3.8 L14.5 9.2 L20.4 9.9 L16 13.9 L17.2 19.8 L12 16.8 L6.8 19.8 L8 13.9 L3.6 9.9 L9.5 9.2 Z"
    val Star = icon(STAR)
    val StarFilled = icon(STAR, filled = true)
    val Grid = icon("M5 5 H10 V10 H5 Z M14 5 H19 V10 H14 Z M5 14 H10 V19 H5 Z M14 14 H19 V19 H14 Z")

    private fun icon(path: String, filled: Boolean = false) = ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .addPath(
            addPathNodes(path), fill = if (filled) SolidColor(Color.White) else null, stroke = SolidColor(Color.White), strokeLineWidth = 1.7f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        ).build()
}
