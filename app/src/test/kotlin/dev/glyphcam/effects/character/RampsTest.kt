package dev.glyphcam.effects.character

import dev.glyphcam.effects.Choice
import dev.glyphcam.effects.Registry
import dev.glyphcam.ui.EditorState
import dev.glyphcam.ui.decodeState
import dev.glyphcam.ui.encodeState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RampsTest {
    @Test fun seventeenInTheAgreedOrder() = assertEquals(
        listOf(
            "Standard", "Classic ASCII", "Ink", "Minimal", "Forensic", "Blocks", "Bars", "Quadrants", "Braille",
            "Numeric", "Binary", "Hacker", "Alpha", "Dots", "Geometric", "Math", "Katakana",
        ),
        RAMPS.keys.toList(),
    )

    @Test fun everyRampEndsEmptyAndHasThreeLevels() {
        for ((name, ramp) in RAMPS) {
            assertTrue(name, ramp.endsWith(" "))
            assertTrue(name, ramp.codePointCount(0, ramp.length) >= 3)
            assertEquals("$name repeats a character", ramp.length, ramp.toSet().size)
        }
    }

    @Test fun theSettingOffersEveryRamp() {
        val setting = Characters.descriptor.settings.first { it.id == "ramp" } as Choice
        assertEquals(RAMPS.keys.toList(), setting.options)
    }

    @Test fun choosingARampSetsTheCharacters() {
        val v = Characters.descriptor.defaults()
        for ((name, ramp) in RAMPS) assertEquals(ramp, v.choose("ramp", name).string("chars"))
        assertEquals("mine", v.choose("chars", "mine").choose("size", 20).string("chars"))
    }

    @Test fun aRampWithItsCharactersPutBackSurvivesSaving() {
        val v = Characters.descriptor.defaults().choose("ramp", "Blocks").choose("chars", STANDARD_RAMP)
        val state = EditorState("characters", v, 1)
        assertEquals(state, decodeState(encodeState(state), Registry.styles))
    }
}
