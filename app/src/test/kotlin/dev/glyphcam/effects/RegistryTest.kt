package dev.glyphcam.effects

import org.junit.Assert.assertEquals
import org.junit.Test

class RegistryTest {
    @Test fun holdsExactlyTheElevenStyles() = assertEquals(
        setOf(
            "characters", "asciiStudio", "keycap", "block-chars", "dots", "mixed", "braille",
            "cross", "diamond", "lines", "diagonal",
        ),
        Registry.styles.map { it.descriptor.id }.toSet(),
    )

    @Test fun idsAreUnique() = assertEquals(11, Registry.styles.size)
}
