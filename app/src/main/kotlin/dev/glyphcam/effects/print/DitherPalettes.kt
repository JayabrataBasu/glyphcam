package dev.glyphcam.effects.print

const val ORIGINAL_COLOURS = "Original colours"
const val CUSTOM = "Custom palette"

private fun colours(vararg rgb: Int) = IntArray(rgb.size) { (0xFF shl 24) or rgb[it] }
private fun grays(levels: Int) = IntArray(levels) { (it * 255 / (levels - 1)).let { g -> (0xFF shl 24) or (g shl 16) or (g shl 8) or g } }

/** The machines' own published colours where there is a machine; the rest are ours. */
val DITHER_PALETTES: Map<String, IntArray> = linkedMapOf(
    "Mono 1-bit" to grays(2),
    "Grey 2-bit" to grays(4),
    "Grey 3-bit" to grays(8),
    "Game Boy" to colours(0x0F380F, 0x306230, 0x8BAC0F, 0x9BBC0F),
    "CGA Palette 0" to colours(0x000000, 0x55FF55, 0xFF5555, 0xFFFF55),
    "CGA Palette 1" to colours(0x000000, 0x55FFFF, 0xFF55FF, 0xFFFFFF),
    "Pico-8" to colours(
        0x000000, 0x1D2B53, 0x7E2553, 0x008751, 0xAB5236, 0x5F574F, 0xC2C3C7, 0xFFF1E8,
        0xFF004D, 0xFFA300, 0xFFEC27, 0x00E436, 0x29ADFF, 0x83769C, 0xFF77A8, 0xFFCCAA,
    ),
    // The "Pepto" measurement of the C64's colours.
    "C64" to colours(
        0x000000, 0xFFFFFF, 0x68372B, 0x70A4B2, 0x6F3D86, 0x588D43, 0x352879, 0xB8C76F,
        0x6F4F25, 0x433900, 0x9A6759, 0x444444, 0x6C6C6C, 0x9AD284, 0x6C5EB5, 0x959595,
    ),
    // Sixteen of the console's 54 colours.
    "NES" to colours(
        0x000000, 0x7C7C7C, 0xBCBCBC, 0xFCFCFC, 0x0000FC, 0x0078F8, 0x3CBCFC, 0x6844FC,
        0xD800CC, 0xF83800, 0xA81000, 0xFCA044, 0xF8B800, 0x00A800, 0x58D854, 0x503000,
    ),
    "RGB 3-bit" to colours(0x000000, 0x0000FF, 0x00FF00, 0x00FFFF, 0xFF0000, 0xFF00FF, 0xFFFF00, 0xFFFFFF),
    "Cyberpunk" to colours(0x0B0620, 0x3A0CA3, 0xF72585, 0x4CC9F0, 0xFDF500, 0xFFFFFF),
    "Pastel" to colours(0x4A4458, 0xF7B7C5, 0xFBD9A5, 0xBFE3C0, 0xA9CDEB, 0xCDB8E8, 0xFFF9F0),
    "Risograph" to colours(0x23211F, 0xFF5A4F, 0x1E6FB8, 0xFFC93C, 0xF5EFE0),
    "Sepia" to colours(0x23150C, 0x5B3A21, 0x9A6B3F, 0xCFA873, 0xF3E3C3),
)
