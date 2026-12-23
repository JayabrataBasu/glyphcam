package dev.glyphcam.effects

import org.junit.Assert.assertEquals
import org.junit.Test

class RegistryTest {
    @Test fun holdsExactlyTheseStyles() = assertEquals(
        setOf(
            "characters", "asciiStudio", "keycap", "block-chars", "dots", "mixed", "braille",
            "cross", "diamond", "lines", "diagonal",
            "pixel", "mosaic", "lego", "3d", "hexmosaic", "ledmatrix", "disco", "hexhalftone",
            "dither",
            "halftone", "risograph", "halftonecmyk", "stippling", "pointillize", "engraving", "crosshatch", "mezzotint",
            "sketch", "comic", "posterize", "ukiyoe", "warhol", "blueprint", "cyanotype", "paperstock",
        ),
        Registry.styles.map { it.descriptor.id }.toSet(),
    )

    @Test fun idsAreUnique() = assertEquals(36, Registry.styles.size)
}
