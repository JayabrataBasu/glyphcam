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
        ),
        Registry.styles.map { it.descriptor.id }.toSet(),
    )

    @Test fun idsAreUnique() = assertEquals(20, Registry.styles.size)
}
