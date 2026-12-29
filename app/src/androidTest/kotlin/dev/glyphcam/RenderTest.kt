package dev.glyphcam

import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.glyphcam.effects.Style
import dev.glyphcam.effects.Values
import dev.glyphcam.effects.character.AsciiStudio
import dev.glyphcam.effects.character.Block
import dev.glyphcam.effects.character.Braille
import dev.glyphcam.effects.character.Characters
import dev.glyphcam.effects.character.Cross
import dev.glyphcam.effects.character.Diagonal
import dev.glyphcam.effects.character.Diamond
import dev.glyphcam.effects.character.Dots
import dev.glyphcam.effects.character.Keycap
import dev.glyphcam.effects.character.Lines
import dev.glyphcam.effects.character.Mixed
import dev.glyphcam.effects.print.PRINTS
import dev.glyphcam.effects.print.Warhol
import dev.glyphcam.effects.tiles.HexMosaic
import dev.glyphcam.effects.tiles.Honeycomb
import dev.glyphcam.effects.tiles.LedMatrix
import dev.glyphcam.effects.tiles.PixelArt
import dev.glyphcam.effects.tiles.Voxel
import dev.glyphcam.render.Renderer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RenderTest {
    private val renderer = Renderer(InstrumentationRegistry.getInstrumentation().targetContext.assets)

    @After fun close() = renderer.close()

    private fun flat(color: Int, w: Int = 100, h: Int = 100) =
        Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply { eraseColor(color) }

    private fun values(style: Style, vararg changes: Pair<String, Any>): Values =
        changes.fold(style.descriptor.defaults()) { v, (id, value) -> v.with(id, value) }

    private fun render(photo: Bitmap, vararg changes: Pair<String, Any>, w: Int = photo.width, h: Int = photo.height, seed: Int = 1) =
        renderer.render(photo, Characters, values(Characters, *changes), w, h, seed)

    private fun pixels(b: Bitmap) = IntArray(b.width * b.height).also { b.getPixels(it, 0, b.width, 0, 0, b.width, b.height) }

    @Test fun whiteOnBlackHasBoth() {
        val out = render(flat(Color.WHITE), "backdrop" to "Solid Black", "size" to 80)
        assertEquals(100 to 100, out.width to out.height)
        val p = pixels(out)
        assertTrue(p.any { it == Color.BLACK })
        assertTrue(p.any { it != Color.BLACK })
    }

    @Test fun zeroOpacityIsAllBackdrop() =
        assertTrue(pixels(render(flat(Color.WHITE), "backdrop" to "Solid Black", "opacity" to 0)).all { it == Color.BLACK })

    @Test fun noBackdropIsTransparentBetweenMarks() {
        val p = pixels(render(flat(Color.WHITE), "backdrop" to "None (Transparent)", "size" to 80, w = 1080, h = 1080))
        assertTrue(p.any { Color.alpha(it) == 0 })
        assertTrue(p.any { Color.alpha(it) == 255 })
    }

    @Test fun sameSeedSamePixels() {
        val a = render(flat(Color.WHITE), "randomize" to true, "backdrop" to "Solid Black", seed = 1)
        assertTrue(a.sameAs(render(flat(Color.WHITE), "randomize" to true, "backdrop" to "Solid Black", seed = 1)))
        assertFalse(a.sameAs(render(flat(Color.WHITE), "randomize" to true, "backdrop" to "Solid Black", seed = 2)))
    }

    @Test fun originalBackdropKeepsThePhotoTheRightWayUp() {
        val photo = flat(Color.BLACK).apply { for (y in 0 until 50) for (x in 0 until 50) setPixel(x, y, Color.RED) }
        val out = render(photo, "backdrop" to "Original Image", "opacity" to 0)
        assertEquals(Color.RED, out.getPixel(10, 10))
        assertEquals(Color.BLACK, out.getPixel(90, 10))
        assertEquals(Color.BLACK, out.getPixel(10, 90))
    }

    @Test fun softnessBlursAndBackdropOpacityDims() {
        val photo = flat(Color.BLACK).apply { for (y in 0 until 100) for (x in 0 until 50) setPixel(x, y, Color.WHITE) }
        fun edge(vararg c: Pair<String, Any>) =
            render(photo, "backdrop" to "Blurred Image", "opacity" to 0, *c, w = 1080, h = 1080)
        assertTrue(Color.green(edge("softness" to 0).getPixel(500, 540)) > 250)
        val soft = edge("softness" to 60)
        // A 60 px Gaussian, 40 px inside the bright side of the edge: about 75 % bright.
        assertEquals(0.75f, Color.green(soft.getPixel(500, 540)) / 255f, 0.06f)
        assertTrue(Color.green(soft.getPixel(5, 540)) > 245)
        assertEquals(128f, Color.green(edge("backdropOpacity" to 50).getPixel(100, 540)).toFloat(), 2f)
    }

    @Test fun blendModesDiffer() {
        val photo = flat(Color.rgb(200, 120, 60))
        val results = listOf("Normal", "Overlay", "Color Dodge", "Screen", "Lighter").map {
            pixels(render(photo, "backdrop" to "Original Image", "blend" to it, "chars" to "█", "contrast" to 0))[5050]
        }
        assertEquals(results.toString(), 5, results.toSet().size)
    }

    @Test fun aHiddenBlendModeIsIgnored() {
        val dodge = render(flat(Color.WHITE), "backdrop" to "Solid Black", "blend" to "Color Dodge")
        assertTrue(dodge.sameAs(render(flat(Color.WHITE), "backdrop" to "Solid Black")))
    }

    @Test fun dotGridAddsMarks() {
        val plain = render(flat(Color.WHITE), "backdrop" to "Solid Black", "opacity" to 0)
        val dots = render(flat(Color.WHITE), "backdrop" to "Solid Black", "opacity" to 0, "dotGrid" to true)
        assertFalse(plain.sameAs(dots))
    }

    @Test fun fullBlocksLeaveNoSeams() {
        val out = render(flat(Color.WHITE), "backdrop" to "Solid Black", "chars" to "█", "size" to 11, w = 1080, h = 1080)
        assertTrue(pixels(out).all { it == Color.WHITE })
    }

    @Test fun oddCharactersAndShapesRender() {
        for (chars in listOf("", "   ", "🙂", "ﾎﾈ⣿é漢")) render(flat(Color.WHITE), "chars" to chars)
        render(flat(Color.WHITE, 1, 1))
        render(flat(Color.WHITE, 4000, 50))
        render(flat(Color.WHITE, 50, 4000))
    }

    /** Share of the picture covered by one style's marks on a flat white photo. */
    private fun coverage(style: Style, vararg changes: Pair<String, Any>): Float {
        val out = renderer.render(
            flat(Color.WHITE), style, values(style, "backdrop" to "Solid Black", "size" to 80, *changes), 1080, 1080, 1,
        )
        return pixels(out).sumOf { Color.green(it) } / (255f * 1080 * 1080)
    }

    @Test fun shapesCoverWhatTheirGeometrySays() {
        // Size 80 gives 22 x 13 cells here, each 0.591 as wide as it is high.
        val narrow = 13f / 22f
        assertEquals(1f, coverage(Block), 0f)
        assertEquals(0.785f * narrow, coverage(Dots), 0.01f)       // a circle as wide as the cell: pi / 4 of a square
        assertEquals(0.32f * narrow, coverage(Diamond), 0.01f)     // 0.8 as wide as the cell: 0.8 * 0.8 / 2 of a square
        assertEquals(0.2f + 0.16f * narrow, coverage(Cross), 0.01f) // two bars, 0.2 of the width thick, less where they cross
        assertEquals(0.6f, coverage(Lines), 0.01f)
        assertEquals(0.486f * narrow, coverage(Diagonal), 0.01f)   // two bands of 0.263 of a square, less where they cross
        assertTrue(coverage(Mixed) in 0.15f..0.6f)
    }

    @Test fun brailleRendersItsDots() {
        val full = coverage(Braille)
        assertTrue("$full", full in 0.3f..0.7f)
    }

    /** Share of pixels that differ from the plain background. */
    private fun keyArea(vararg changes: Pair<String, Any>): Float {
        val all = arrayOf<Pair<String, Any>>("size" to 80, "grid" to false) + changes
        val p = pixels(renderer.render(flat(Color.WHITE), Keycap, values(Keycap, *all), 1080, 1080, 1))
        return p.count { it != 0xFF0A1012.toInt() } / p.size.toFloat()
    }

    private fun tile(style: Style, photo: Int, vararg c: Pair<String, Any>) =
        pixels(renderer.render(flat(photo), style, values(style, *c), 700, 500, 1))

    @Test fun touchingTilesLeaveNoSeams() {
        for (style in listOf(PixelArt, HexMosaic)) assertEquals(style.descriptor.id, setOf(Color.WHITE), tile(style, Color.WHITE).toSet())
        for (orientation in listOf("Pointy", "Flat"))
            assertEquals(setOf(Color.WHITE), tile(HexMosaic, Color.WHITE, "orientation" to orientation, "size" to 43).toSet())
        // Every pixel belongs to a face; the darkest face is 0.55 of white.
        assertTrue(tile(Voxel, Color.WHITE, "size" to 43, "backdrop" to "Solid Black").all { Color.green(it) >= 138 })
    }

    @Test fun noStrengthLeavesThePhoto() {
        for (style in PRINTS) for (color in listOf(Color.RED, Color.WHITE, 0xFF336699.toInt()))
            assertEquals(style.descriptor.id, setOf(color), tile(style, color, "strength" to 0).toSet())
    }

    /** Average green of each square block of [size] pixels. */
    private fun blocks(b: Bitmap, size: Int): List<Double> {
        val all = pixels(b)
        val across = b.width / size
        val sums = LongArray(across * (b.height / size))
        for (i in all.indices) sums[i / b.width / size * across + i % b.width / size] += Color.green(all[i]).toLong()
        return sums.map { it / (size * size).toDouble() }
    }

    @Test fun warholCopiesAllDiffer() {
        val scene = testScene(600, 800)
        for (set in 1..8) {
            val out = renderer.render(scene, Warhol, values(Warhol, "set" to set), 540, 720)
            val copies = (0..8).map { Bitmap.createBitmap(out, it % 3 * 180 + 10, it / 3 * 240 + 10, 160, 220) }
            for (i in 0..8) for (j in 0 until i) assertTrue("set $set: $i and $j", !copies[i].sameAs(copies[j]))
        }
    }

    @Test fun printsLookTheSameInTheExport() {
        val scene = testScene(600, 800)
        for (style in PRINTS) {
            val v = values(style)
            val p = blocks(renderer.render(scene, style, v, 1080, 1440), 40)
            val q = blocks(renderer.render(scene, style, v, 2160, 2880), 80)
            val off = p.indices.sumOf { kotlin.math.abs(p[it] - q[it]) } / p.size
            assertTrue("${style.descriptor.id} differs by $off", off < 5)
        }
    }

    @Test fun voxelOutlineGrowsFromTheStart() {
        fun light(outline: Int) = tile(Voxel, Color.WHITE, "size" to 12, "outline" to outline, "backdrop" to "Solid Black").sumOf { Color.green(it).toLong() }
        val steps = listOf(0, 5, 10, 20, 40).map(::light)
        for ((a, b) in steps.zipWithNext()) assertTrue("$steps", b < a * 0.995)
    }

    @Test fun brightAmberLampsStayAmber() {
        val brightest = tile(LedMatrix, Color.WHITE, "size" to 40, "glow" to 100).maxOf { Color.green(it) }
        assertTrue("green $brightest", brightest < 215) // amber has 176; yellow has 255
    }

    @Test fun honeycombIsAllInkOnBlackAndAllPaperOnWhite() {
        assertEquals(setOf(0xFF1B1A17.toInt()), tile(Honeycomb, Color.BLACK, "size" to 40).toSet())
        assertEquals(setOf(0xFFCDC4B2.toInt()), tile(Honeycomb, Color.WHITE, "size" to 40).toSet())
    }

    @Test fun ledsAreFaintWhenUnlitAndGlowWhenLit() {
        val unlit = tile(LedMatrix, Color.BLACK, "size" to 40)
        assertTrue(unlit.maxOf { Color.red(it) } in 10..40)
        val lit = { glow: Int -> tile(LedMatrix, Color.WHITE, "size" to 40, "glow" to glow).sumOf { Color.red(it).toLong() } }
        assertTrue(lit(100) > lit(0) * 1.05)
    }

    @Test fun keyGapShrinksTheKeys() {
        assertTrue(keyArea("keyGap" to 50) < 0.5f)
        assertTrue(keyArea("keyGap" to 0) > 0.9f)
    }

    @Test fun keycapLookSettingsChangeThePicture() {
        fun draw(vararg c: Pair<String, Any>) =
            renderer.render(testScene(400, 400), Keycap, values(Keycap, "size" to 40, *c), 1080, 1080, 1)
        val plain = draw()
        for (change in listOf("bevel" to 0, "grid" to false, "background" to "Light", "chars" to "X", "keyGap" to 30))
            assertFalse(change.toString(), plain.sameAs(draw(change)))
    }
}
