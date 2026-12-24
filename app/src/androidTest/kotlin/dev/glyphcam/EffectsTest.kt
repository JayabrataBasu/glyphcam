package dev.glyphcam

import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.glyphcam.effects.Choice
import dev.glyphcam.effects.ColorPick
import dev.glyphcam.effects.EffectDescriptor
import dev.glyphcam.effects.Registry
import dev.glyphcam.effects.Slider
import dev.glyphcam.effects.Toggle
import dev.glyphcam.effects.Values
import dev.glyphcam.effects.character.Characters
import dev.glyphcam.effects.post.COLOR_SETTINGS
import dev.glyphcam.effects.post.FONTS
import dev.glyphcam.effects.post.LIGHTS
import dev.glyphcam.effects.post.MASK
import dev.glyphcam.effects.post.MaskShape
import dev.glyphcam.effects.post.POST_EFFECTS
import dev.glyphcam.effects.post.STYLE_BLUR
import dev.glyphcam.effects.post.TEXT
import dev.glyphcam.effects.post.withLight
import dev.glyphcam.render.Renderer
import dev.glyphcam.render.drawLook
import dev.glyphcam.render.typefaceOf
import dev.glyphcam.ui.EditorState
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Effects, Color, Blur, Lights, Mask and Text on the phone's own graphics chip. */
@RunWith(AndroidJUnit4::class)
class EffectsTest {
    private val assets = InstrumentationRegistry.getInstrumentation().targetContext.assets
    private val renderer = Renderer(assets)
    private val scene = testScene(300, 400)

    // The untouched photo: a print style at strength 0.
    private val print = Registry.styles.first { it.descriptor.id == "posterize" }.descriptor
    private val plain = EditorState(print.id, print.defaults().with("strength", 0), 1)

    @After fun close() = renderer.close()

    private fun draw(state: EditorState, w: Int = 540, h: Int = 720): Bitmap = drawLook(renderer, assets, scene, state, w, h)
    private fun with(d: EffectDescriptor, v: Values) = plain.copy(effects = mapOf(d.id to v))

    @Test fun everyEffectSettingChangesThePicture() {
        val dead = ArrayList<String>()
        for (d in POST_EFFECTS.map { it.descriptor } + COLOR_SETTINGS + STYLE_BLUR.descriptor) for (setting in d.settings) {
            val others: (dev.glyphcam.effects.Setting) -> List<Any> = { s ->
                when (s) {
                    is Slider -> listOf(s.min, s.max) - s.default
                    is Choice -> s.options - s.default
                    is Toggle -> listOf(!s.default)
                    is ColorPick -> listOf(0xFF3366CC.toInt())
                    else -> emptyList()
                }
            }
            var base = (listOf(d.defaults()) + d.settings.flatMap { s -> others(s).map { d.defaults().with(s.id, it) } }).first(setting.visibleWhen)
            // These act only once another setting is above nothing.
            if ((setting.id == "tint" || setting.id == "tintBlend") && base.has("tintOpacity")) base = base.with("tintOpacity", 60)
            if (setting.id == "tint" && d.id == "bloom") base = base.with("tintAmount", 60)
            val before = draw(with(d, base))
            // Turning a whole circle, or once around in polar, comes back to the same picture.
            val whole = setOf("angle", "rotation")
            for (value in others(setting)) {
                val used = if (setting.id in whole && value == (setting as Slider).max) setting.max / 4 else value
                if (draw(with(d, base.choose(setting.id, used))).sameAs(before)) dead += "${d.id}.${setting.id}=$used"
            }
        }
        assertEquals(emptyList<String>(), dead)
    }

    @Test fun effectsLookTheSameInTheExport() {
        for (e in POST_EFFECTS) {
            // Random dots of one pixel are finer in a larger picture, as they should be.
            if (e.descriptor.id in setOf("grain", "noise", "diffuse", "ascii", "halftone")) continue
            val s = with(e.descriptor, e.descriptor.defaults())
            val small = Bitmap.createScaledBitmap(draw(s), 27, 36, true)
            val large = Bitmap.createScaledBitmap(Bitmap.createScaledBitmap(draw(s, 1080, 1440), 540, 720, true), 27, 36, true)
            var sum = 0L
            for (y in 0 until 36) for (x in 0 until 27) {
                val a = small.getPixel(x, y)
                val b = large.getPixel(x, y)
                sum += kotlin.math.abs(Color.red(a) - Color.red(b)) + kotlin.math.abs(Color.green(a) - Color.green(b)) + kotlin.math.abs(Color.blue(a) - Color.blue(b))
            }
            assertTrue("${e.descriptor.id}: ${sum / (27.0 * 36 * 3)}", sum / (27.0 * 36 * 3) < 6)
        }
    }

    @Test fun seeThroughPicturesStaySeeThroughAndValid() {
        val clear = EditorState("characters", Characters.descriptor.defaults().with("backdrop", "None (Transparent)").with("size", 60), 1)
        for (e in POST_EFFECTS) {
            val out = draw(clear.copy(effects = mapOf(e.descriptor.id to e.descriptor.defaults())))
            assertTrue(e.descriptor.id, (0 until out.width step 3).any { x -> (0 until out.height step 3).any { y -> Color.alpha(out.getPixel(x, y)) == 0 } })
        }
    }

    @Test fun theMaskLimitsTheStyle() {
        val styled = EditorState(print.id, print.defaults(), 1)
        val left = listOf(MaskShape("Rectangle", 90, listOf(0f, 0f, 0.5f, 1f)))
        val masked = draw(styled.copy(effects = mapOf(MASK.id to MASK.defaults()), mask = left))
        val inverted = draw(styled.copy(effects = mapOf(MASK.id to MASK.defaults().with("invert", true)), mask = left))
        val all = draw(styled)
        val none = draw(plain)
        fun same(a: Bitmap, b: Bitmap, x: Int) = (0 until 720 step 7).all { a.getPixel(x, it) == b.getPixel(x, it) }
        assertTrue(same(masked, all, 100) && same(masked, none, 440))
        assertTrue(same(inverted, none, 100) && same(inverted, all, 440))
        assertTrue(!all.sameAs(none))
    }

    @Test fun anEmptyMaskLeavesTheStyle() {
        val styled = EditorState(print.id, print.defaults(), 1)
        assertTrue(draw(styled.copy(effects = mapOf(MASK.id to MASK.defaults()))).sameAs(draw(styled)))
    }

    @Test fun aLightBrightensWhereItIs() {
        val lit = draw(with(LIGHTS.descriptor, LIGHTS.descriptor.defaults().withLight(250, 250)!!))
        val dark = draw(plain)
        assertNotEquals(dark.getPixel(135, 180), lit.getPixel(135, 180))
        assertEquals(dark.getPixel(520, 700), lit.getPixel(520, 700))
    }

    @Test fun wordsAreDrawnWhereTheyArePut() {
        val v = TEXT.defaults().with("text", "HI").with("size", 20).with("y", 200).with("colour", 0xFFFF00FF.toInt())
        val out = draw(with(TEXT, v))
        val before = draw(plain)
        fun changed(rows: IntRange) = rows.any { y -> (0 until 540).any { x -> out.getPixel(x, y) != before.getPixel(x, y) } }
        assertTrue(changed(100..190))
        assertTrue(!changed(400..719))
    }

    @Test fun everyFontLoads() {
        for (font in FONTS.keys) for (weight in listOf(400, 600, 800))
            assertNotEquals("$font $weight", android.graphics.Typeface.DEFAULT, typefaceOf(assets, font, weight))
    }

    @Test fun largeExportWithEffects() {
        val e = POST_EFFECTS.first { it.descriptor.id == "bloom" }.descriptor
        val out = draw(with(e, e.defaults()), 3072, 4096)
        assertEquals(3072 to 4096, out.width to out.height)
    }
}
