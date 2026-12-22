package dev.glyphcam.effects.post

import dev.glyphcam.effects.Choice
import dev.glyphcam.effects.Registry
import dev.glyphcam.effects.Slider
import dev.glyphcam.ui.EditorState
import dev.glyphcam.ui.decodeState
import dev.glyphcam.ui.encodeState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PostEffectsTest {
    private fun defaults(id: String) = POST_EFFECTS.first { it.descriptor.id == id }.descriptor.defaults()
    private val plain = Registry.styles.first().descriptor.let { EditorState(it.id, it.defaults(), 1) }

    @Test fun thirtyEffectsWithDifferentIds() {
        assertEquals(30, POST_EFFECTS.size)
        assertEquals(30, POST_EFFECTS.map { it.descriptor.id }.toSet().size)
    }

    @Test fun passesFollowTheFixedOrderNotTheOrderOfSwitchingOn() {
        val passes = passesOf(mapOf("noise" to defaults("noise"), "blur" to defaults("blur"), "vignette" to defaults("vignette")))
        assertEquals(listOf("blur", "vignette", "noise"), passes.map { it.first.descriptor.id })
    }

    @Test fun untouchedColorCostsNothing() {
        assertEquals(0, passesOf(mapOf(COLOR to COLOR_SETTINGS.defaults())).size)
        assertEquals(1, passesOf(mapOf(COLOR to COLOR_SETTINGS.defaults().with("saturation", 50))).size)
        assertEquals(1, passesOf(mapOf(COLOR to COLOR_SETTINGS.defaults().with("grayscale", 50))).size)
        assertEquals(2, passesOf(mapOf(COLOR to COLOR_SETTINGS.defaults().with("grayscale", 50).with("hue", 9))).size)
    }

    @Test fun quickLooksFillInTheirSettings() {
        val sepia = COLOR_SETTINGS.defaults().choose("look", "Sepia")
        assertEquals(listOf(58, 100, 100), listOf("tintOpacity", "saturation", "grayscale").map(sepia::int))
        assertEquals("Multiply", sepia.string("tintBlend"))
        assertEquals(COLOR_SETTINGS.defaults(), sepia.choose("look", "None"))
    }

    @Test fun effectsAreSavedAndComeBack() {
        val s = plain.copy(effects = mapOf("vignette" to defaults("vignette").with("amount", 80), "grain" to defaults("grain"), COLOR to COLOR_SETTINGS.defaults().with("hue", -40)))
        assertEquals(s, decodeState(encodeState(s), Registry.styles))
    }

    @Test fun looksFromBeforeEffectsStillOpen() =
        assertEquals(plain, decodeState("""{"version":1,"style":"characters","seed":1,"settings":{}}""", Registry.styles))

    @Test fun unknownEffectsAreIgnored() =
        assertEquals(plain, decodeState("""{"version":1,"style":"characters","seed":1,"settings":{},"effects":{"later":{"x":1}}}""", Registry.styles))

    @Test fun freeEffectsMatchTheRecord() {
        fun check(id: String, setting: String, min: Int, max: Int, default: Int) {
            val s = POST_EFFECTS.first { it.descriptor.id == id }.descriptor.settings.first { it.id == setting } as Slider
            assertEquals("$id.$setting", Triple(min, max, default), Triple(s.min, s.max, s.default))
        }
        check("vignette", "amount", 0, 100, 50); check("scanlines", "spacing", 1, 10, 3); check("scanlines", "thickness", 1, 6, 1)
        check("crt", "curvature", 0, 100, 30); check("chromatic", "offset", 1, 40, 3); check("bloom", "threshold", 0, 100, 60)
        check("bloom", "intensity", 0, 100, 40); check("charbloom", "intensity", 0, 100, 60); check("charchromatic", "offset", 1, 20, 3)
        check("grain", "intensity", 0, 100, 30); check("glitch", "slice", 2, 80, 20); check("rgbsplit", "offset", 1, 20, 2)
        check("pixelate", "size", 2, 30, 4); check("halftone", "size", 2, 20, 4); check("dust", "density", 0, 100, 20)
        check("noise", "size", 1, 10, 2); check("sharpen", "amount", 0, 100, 40); check("blur", "far", 0, 100, 60)
        val color = COLOR_SETTINGS.settings.associateBy { it.id }
        assertEquals(18 + 1, (color.getValue("filter") as Choice).options.size)
        assertEquals(11, (color.getValue("tintBlend") as Choice).options.size)
        assertEquals(8, (color.getValue("gradient") as Choice).options.size)
        assertTrue((color.getValue("hue") as Slider).run { min == -180 && max == 180 })
    }
}
