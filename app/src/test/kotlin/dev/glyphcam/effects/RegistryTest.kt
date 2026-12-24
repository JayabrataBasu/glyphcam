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
            "pinch", "spherize", "twirl", "ripple", "zigzag", "polar", "shear", "motionblur", "tiltshift", "gaussianblur", "radialblur",
            "anaglyph", "gradientmap", "prism", "dreamdust", "lightwind", "starburst", "warpbloom", "duotone", "edgeglow",
            "crt", "pixelsort", "glitch", "datamosh", "lofi", "rgbsplit", "scanline", "thermal",
            "lens", "frostedglass", "stainedglass", "shatter", "vitrine", "glassorb", "flutedglass",
            "waves", "oilpaint", "watercolor", "chrome", "thinfilm", "marble", "molten", "crystallize", "emboss", "oilpool", "anodized",
            "lowpoly", "droste", "truchet", "isoextrude", "flowfield", "topography", "neongrid",
            "smudge", "forensics", "beacon", "lattice", "forms", "specimen", "schematic",
            "crossreeded", "hammered", "diamondglass", "hexagonglass", "rippleglass", "icecrackle", "chevronprism", "seedybubbles", "glasspixel", "jello",
        ),
        Registry.styles.map { it.descriptor.id }.toSet(),
    )

    @Test fun idsAreUnique() = assertEquals(106, Registry.styles.size)
}
