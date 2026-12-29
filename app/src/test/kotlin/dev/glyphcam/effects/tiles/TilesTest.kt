package dev.glyphcam.effects.tiles

import dev.glyphcam.cells.CellGrid
import dev.glyphcam.cells.HexLayout
import dev.glyphcam.cells.RectLayout
import dev.glyphcam.cells.Shape
import dev.glyphcam.cells.gridSpec
import dev.glyphcam.cells.sampleGrid
import dev.glyphcam.effects.Choice
import dev.glyphcam.effects.Slider
import dev.glyphcam.effects.CellStyle
import dev.glyphcam.render.fitWithin
import kotlin.math.hypot
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TilesTest {
    private val gray = 0xFF808080.toInt()
    private val flat = CellGrid(10, 10, FloatArray(100) { 0.5f }, IntArray(100) { gray })

    private fun CellStyle.plan(vararg changes: Pair<String, Any>, grid: CellGrid = flat, seed: Int = 1) =
        plan(grid, changes.fold(descriptor.defaults()) { v, (id, x) -> v.with(id, x) }, seed)

    @Test fun hexCellsReachEveryCornerOfThePicture() {
        for (flatTop in listOf(false, true)) for ((w, h) in listOf(1080 to 1440, 1440 to 1080, 100 to 8000, 8000 to 100, 1 to 1)) {
            val spec = gridSpec(w, h, 40, HexLayout(flatTop))
            val reach = spec.across / 1.7320508f + 0.01f
            for ((x, y) in listOf(0f to 0f, w.toFloat() to 0f, 0f to h.toFloat(), w.toFloat() to h.toFloat(), w / 2f to h / 2f)) {
                var nearest = Float.MAX_VALUE
                for (row in 0 until spec.rows) for (col in 0 until spec.cols) {
                    val (cx, cy) = spec.centre(col, row)
                    nearest = minOf(nearest, hypot(cx - x, cy - y))
                }
                assertTrue("$w x $h flat=$flatTop at $x,$y: $nearest > $reach", nearest <= reach)
            }
        }
    }

    @Test fun gridsStaySmallEnoughForTheGpu() {
        for ((w, h) in listOf(1 to 8000, 100 to 8000, 8000 to 100, 8192 to 6144)) for (layout in listOf(HexLayout(false), HexLayout(true), RectLayout(1f)))
            gridSpec(w, h, 3, layout).let { assertTrue("$w x $h $layout ${it.cols} x ${it.rows}", maxOf(it.cols, it.rows) <= 8192) }
    }

    @Test fun hexGridIsTheSameAtEveryScale() {
        for (size in 3..80) {
            val one = gridSpec(2048, 1536, size, HexLayout(false))
            val four = gridSpec(8192, 6144, size, HexLayout(false))
            assertEquals(one.cols to one.rows, four.cols to four.rows)
        }
    }

    @Test fun previewAndExportHaveTheSameColumns() {
        for ((w, h) in listOf(2252 to 4000, 1080 to 2400, 3000 to 4000, 4000 to 3000)) for (size in 1..80)
            for (layout in listOf(RectLayout(1f), RectLayout(0.6f), RectLayout(2f), HexLayout(false), HexLayout(true))) {
                val (pw, ph) = fitWithin(w, h, 1440)
                val (ew, eh) = fitWithin(w, h, 2048)
                val aspect = (layout as? RectLayout)?.aspect ?: 1f
                if (size * aspect * pw < 1080) continue // cells smaller than a preview pixel
                val preview = gridSpec(pw, ph, size, layout)
                // A hexagon row more or less at the far edge changes nothing that is seen; a column in a rectangle grid does.
                val slack = if (layout is HexLayout) 1 else 0
                assertEquals("$w x $h size $size $layout", preview.cols.toFloat(), gridSpec(ew * 4, eh * 4, size, layout).cols.toFloat(), slack.toFloat())
            }
    }

    @Test fun photoLampsAreBrightEvenWhereThePhotoIsBlack() {
        val dark = CellGrid(4, 4, FloatArray(16), IntArray(16) { 0xFF000000.toInt() })
        val lamp = LedMatrix.plan("ledColour" to "Photo", grid = dark)
        assertTrue(lamp.color.all { (it shr 16 and 255) == 255 })
        assertTrue(lamp.scale.all { it == 0f })
    }

    @Test fun hexSamplingOfAFlatPhotoIsFlat() {
        val spec = gridSpec(300, 200, 80, HexLayout(true))
        val grid = sampleGrid(IntArray(300 * 200) { gray }, 300, 200, spec, 300, 200)
        assertEquals(setOf(gray), grid.color.toSet())
    }

    @Test fun hexSamplingFollowsThePhoto() {
        // Left half black, right half white.
        val photo = IntArray(200 * 200) { if (it % 200 < 100) 0xFF000000.toInt() else -1 }
        for (flatTop in listOf(false, true)) {
            val spec = gridSpec(1080, 1080, 60, HexLayout(flatTop))
            val grid = sampleGrid(photo, 200, 200, spec, 1080, 1080)
            for (row in 0 until spec.rows) for (col in 0 until spec.cols) {
                val (x, _) = spec.centre(col, row)
                if (x < 480) assertEquals(0f, grid.lum[row * spec.cols + col], 0.01f)
                if (x > 600) assertEquals(1f, grid.lum[row * spec.cols + col], 0.01f)
            }
        }
    }

    @Test fun invertTurnsColoursOver() {
        val c = { v: Int -> v shr 16 and 0xFF }
        assertTrue(c(PixelArt.plan("brightness" to 50).color[0]) > 128)
        assertTrue(c(PixelArt.plan("brightness" to 50, "invert" to true).color[0]) < 128)
    }

    @Test fun coverageLeavesTilesOut() =
        assertEquals(8 * 100 / 16, PixelArt.plan("coverage" to 50, grid = CellGrid(4, 4, FloatArray(16) { 1f }, IntArray(16) { -1 })).shape.count { it != Shape.NONE } * 100 / 16)

    @Test fun discoUniformity() {
        assertEquals(1, Disco.plan("uniformity" to 100).color.toSet().size)
        assertTrue(Disco.plan("uniformity" to 0).color.toSet().size > 20)
        assertArrayEquals(Disco.plan(seed = 1).color, Disco.plan(seed = 1).color)
        assertFalse(Disco.plan(seed = 1).color.contentEquals(Disco.plan(seed = 2).color))
    }

    @Test fun ledColour() {
        assertTrue(LedMatrix.plan("tint" to 0xFF00FF00.toInt()).color.all { it == 0xFF00FF00.toInt() })
        assertFalse(LedMatrix.plan("ledColour" to "Photo").color.any { it == 0xFFFFB000.toInt() })
    }

    @Test fun mosaicShapes() {
        fun aspect(shape: String) = (Mosaic.layout(Mosaic.descriptor.defaults().with("tileShape", shape)) as RectLayout).aspect
        assertEquals(listOf(0.6f, 1f, 2f, 0.5f), listOf("Narrow", "Square", "Wide", "Tall").map(::aspect))
    }

    @Test fun settingsMatchTheRecord() {
        fun CellStyle.range(id: String) = (descriptor.settings.first { it.id == id } as Slider).run { Triple(min, max, default) }
        assertEquals(Triple(3, 80, 11), PixelArt.range("size"))
        assertEquals(Triple(5, 80, 11), Lego.range("size"))
        assertEquals(Triple(4, 60, 12), Voxel.range("size"))
        assertEquals(Triple(4, 40, 10), LedMatrix.range("size"))
        assertEquals(Triple(3, 40, 29), Honeycomb.range("size"))
        assertEquals(Triple(60, 200, 100), Voxel.range("spacingX"))
        assertEquals(Triple(50, 200, 135), Voxel.range("topShade"))
        assertEquals(Triple(20, 150, 55), Voxel.range("darkSide"))
        assertEquals(Triple(0, 100, 80), Disco.range("uniformity"))
        assertEquals(Triple(0, 10, 0), HexMosaic.range("grout"))
        for (style in listOf(PixelArt, Mosaic, Lego, Voxel, HexMosaic, LedMatrix, Disco, Honeycomb)) {
            assertFalse(style.descriptor.id, style.descriptor.settings.any { it.id == "hideShadows" || it.id == "randomize" })
        }
        for (style in listOf(PixelArt, Lego, Voxel, Disco))
            assertEquals("Color Dodge", (style.descriptor.settings.first { it.id == "blend" } as Choice).default)
    }
}
