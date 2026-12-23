package dev.glyphcam.effects

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingTest {
    private val size = Slider("size", "Size", "Main", min = 3, max = 80, default = 11)
    private val mode = Choice("mode", "Mode", "Main", options = listOf("Blur", "None"), default = "Blur")
    private val softness = Slider("softness", "Softness", "Main", min = 0, max = 100, default = 30,
        visibleWhen = { it.string("mode") == "Blur" })
    private val invert = Toggle("invert", "Invert", "Main", default = false)
    private val chars = TextInput("chars", "Characters", "Main", default = "@. ")
    private val accent = ColorPick("accent", "Accent", "Main", default = 0xFF112233.toInt())
    private val descriptor = descriptorOf(size, mode, softness, invert, chars, accent)

    private fun descriptorOf(vararg settings: Setting) = EffectDescriptor("t", "T", "c", settings.toList())

    @Test fun defaultsAreReadable() {
        val v = descriptor.defaults()
        assertEquals(11, v.int("size"))
        assertEquals("Blur", v.string("mode"))
        assertFalse(v.bool("invert"))
        assertEquals("@. ", v.string("chars"))
        assertEquals(0xFF112233.toInt(), v.color("accent"))
    }

    @Test fun sliderClampsToRange() {
        assertEquals(80, descriptor.defaults().with("size", 500).int("size"))
        assertEquals(3, descriptor.defaults().with("size", -1).int("size"))
    }

    @Test fun withLeavesTheOriginalAlone() {
        val before = descriptor.defaults()
        val after = before.with("invert", true)
        assertFalse(before.bool("invert"))
        assertTrue(after.bool("invert"))
    }

    @Test fun unknownIdFails() {
        assertThrows(IllegalArgumentException::class.java) { descriptorOf().defaults().int("nope") }
        assertThrows(IllegalArgumentException::class.java) { descriptorOf().defaults().with("nope", 1) }
    }

    @Test fun choiceRejectsUnknownOption() {
        val v = descriptor.defaults().with("mode", "None")
        assertEquals("None", v.with("mode", "Bogus").string("mode"))
    }

    @Test fun valueOfTheWrongTypeKeepsThePreviousValue() {
        val v = descriptor.defaults().with("size", 20)
        assertEquals(20, v.with("size", "big").int("size"))
        assertFalse(v.with("invert", 1).bool("invert"))
    }

    @Test fun defaultOutsideRangeIsRejected() {
        assertThrows(IllegalArgumentException::class.java) { Slider("s", "S", "g", min = 0, max = 10, default = 11) }
        assertThrows(IllegalArgumentException::class.java) { Choice("c", "C", "g", options = listOf("A"), default = "B") }
    }

    @Test fun duplicateIdsAreRejected() {
        assertThrows(IllegalArgumentException::class.java) { descriptorOf(size, size) }
    }

    @Test fun visibilityFollowsOtherValues() {
        val v = descriptor.defaults()
        assertTrue(softness.visibleWhen(v))
        assertFalse(softness.visibleWhen(v.with("mode", "None")))
    }

    @Test fun equalityIsByValue() {
        assertEquals(descriptor.defaults(), descriptor.defaults().with("size", 20).with("size", 11))
        assertNotEquals(descriptor.defaults(), descriptor.defaults().with("size", 20))
    }
}
