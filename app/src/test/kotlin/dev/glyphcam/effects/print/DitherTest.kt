package dev.glyphcam.effects.print

import dev.glyphcam.cells.CellGrid
import dev.glyphcam.effects.Choice
import dev.glyphcam.effects.Slider
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DitherTest {
    private val black = 0xFF000000.toInt()
    private val white = 0xFFFFFFFF.toInt()
    private val algorithms = (Dither.descriptor.settings.first { it.id == "algorithm" } as Choice).options
    private val palettes = (Dither.descriptor.settings.first { it.id == "palette" } as Choice).options
    private val chromas = (Dither.descriptor.settings.first { it.id == "chroma" } as Choice).options

    private fun grid(cols: Int, rows: Int, color: (Int, Int) -> Int): CellGrid {
        val c = IntArray(cols * rows) { color(it % cols, it / cols) }
        val lum = FloatArray(c.size) { (0.2126f * (c[it] shr 16 and 255) + 0.7152f * (c[it] shr 8 and 255) + 0.0722f * (c[it] and 255)) / 255 }
        return CellGrid(cols, rows, lum, c)
    }

    private fun gray(level: Float) = (level * 255).toInt().let { (0xFF shl 24) or (it shl 16) or (it shl 8) or it }
    private val rainbow = grid(64, 48) { x, y -> (0xFF shl 24) or (x * 4 shl 16) or (y * 5 shl 8) or ((x + y) * 2) }

    private fun draw(grid: CellGrid, vararg changes: Pair<String, Any>, seed: Int = 1) =
        Dither.plan(grid, changes.fold(Dither.descriptor.defaults().with("contrast", 100)) { v, (id, x) -> v.with(id, x) }, seed).color

    @Test fun settingsMatchTheRecord() {
        fun range(id: String) = (Dither.descriptor.settings.first { it.id == id } as Slider).run { Triple(min, max, default) }
        assertEquals(15, algorithms.size)
        assertEquals(16, palettes.size)
        assertEquals("Floyd–Steinberg" to "Mono 1-bit", Dither.descriptor.defaults().run { string("algorithm") to string("palette") })
        assertEquals(Triple(1, 12, 2), range("size"))
        assertEquals(Triple(0, 100, 100), range("opacity"))
        assertEquals(Triple(0, 200, 110), range("contrast"))
        assertEquals(Triple(0, 100, 50), range("threshold"))
    }

    @Test fun everyAlgorithmKeepsTheBrightness() {
        for (algorithm in algorithms) for (level in listOf(0.25f, 0.5f, 0.75f)) {
            val out = draw(grid(96, 96) { _, _ -> gray(level) }, "algorithm" to algorithm)
            val share = out.count { it == white } / out.size.toFloat()
            // Atkinson drops a quarter of the error on purpose, so its contrast is higher.
            assertEquals("$algorithm at $level", level, share, if (algorithm == "Atkinson") 0.15f else 0.04f)
        }
    }

    @Test fun blackAndWhiteStayClean() {
        for (algorithm in algorithms) for (color in listOf(black, white))
            assertEquals(algorithm, setOf(color), draw(grid(40, 40) { _, _ -> color }, "algorithm" to algorithm).toSet())
    }

    @Test fun onlyPaletteColoursComeOut() {
        for (palette in palettes - ORIGINAL_COLOURS - CUSTOM) for (chroma in chromas - "Per-channel R/G/B") for (algorithm in listOf("Bayer 4×4", "Stucki")) {
            val allowed = DITHER_PALETTES.getValue(palette).toSet()
            val out = draw(rainbow, "palette" to palette, "chroma" to chroma, "algorithm" to algorithm).toSet()
            assertTrue("$palette $chroma $algorithm", allowed.containsAll(out))
            assertTrue("$palette $chroma $algorithm uses ${out.size}", out.size > 1)
        }
    }

    @Test fun perChannelMixesColoursFromAMonoPalette() =
        assertTrue(draw(rainbow, "chroma" to "Per-channel R/G/B").toSet().size > 4)

    @Test fun originalColoursAreKeptOrBlack() {
        val out = draw(rainbow, "palette" to ORIGINAL_COLOURS)
        assertTrue(out.indices.all { out[it] == rainbow.color[it] || out[it] == black })
        assertTrue(out.any { it != black })
    }

    @Test fun customPalette() {
        val red = 0xFFFF0000.toInt()
        val out = draw(rainbow, "palette" to CUSTOM, "colours" to 3, "colour1" to black, "colour2" to white, "colour3" to red).toSet()
        assertEquals(setOf(black, white, red), out)
    }

    @Test fun thresholdDarkens() {
        fun lit(t: Int) = draw(grid(40, 40) { _, _ -> gray(0.5f) }, "threshold" to t).count { it == white }
        assertTrue(lit(20) > lit(50) && lit(50) > lit(80))
    }

    @Test fun noiseIsRepeatable() {
        val g = grid(40, 40) { _, _ -> gray(0.5f) }
        assertArrayEquals(draw(g, "algorithm" to "White Noise"), draw(g, "algorithm" to "White Noise"))
        assertFalse(draw(g, "algorithm" to "White Noise").contentEquals(draw(g, "algorithm" to "White Noise", seed = 2)))
    }

    @Test fun blueNoiseIsMoreEvenThanWhiteNoise() {
        fun clumping(algorithm: String): Double {
            val out = draw(grid(128, 128) { _, _ -> gray(0.5f) }, "algorithm" to algorithm)
            val blocks = (0 until 256).map { b -> (0 until 64).count { out[(b / 16 * 8 + it / 8) * 128 + b % 16 * 8 + it % 8] == white } }
            val mean = blocks.average()
            return blocks.sumOf { (it - mean) * (it - mean) }
        }
        assertTrue(clumping("Blue Noise") < clumping("White Noise") / 4)
    }

    @Test fun oneCellDoesNotCrash() {
        for (algorithm in algorithms) assertEquals(1, draw(grid(1, 1) { _, _ -> white }, "algorithm" to algorithm).size)
    }
}
