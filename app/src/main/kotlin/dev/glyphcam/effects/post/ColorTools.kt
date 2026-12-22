package dev.glyphcam.effects.post

import dev.glyphcam.effects.Choice
import dev.glyphcam.effects.ColorPick
import dev.glyphcam.effects.FrameStyle
import dev.glyphcam.effects.Setting
import dev.glyphcam.effects.Slider
import dev.glyphcam.effects.Toggle

/** Where the Color settings are kept among a look's effects. */
const val COLOR = "color"
internal const val NONE = "None"

private class Look(val tint: Int, val opacity: Int, val blend: String, val grayscale: Int)

/** Opacity, blend and greyscale as recorded; the tint colours are ours. */
private val LOOKS = linkedMapOf(
    NONE to Look(0xFFFF9A3C.toInt(), 0, "Multiply", 0),
    "B&W" to Look(0xFFFF9A3C.toInt(), 0, "Color", 100),
    "Sepia" to Look(0xFFC89A5B.toInt(), 58, "Multiply", 100),
    "Warm" to Look(0xFFFF9A3C.toInt(), 32, "Soft Light", 0),
    "Cool" to Look(0xFF3C8CFF.toInt(), 32, "Soft Light", 0),
    "Vintage" to Look(0xFFD9A25F.toInt(), 38, "Soft Light", 28),
    "Fade" to Look(0xFF8C7F96.toInt(), 22, "Screen", 12),
    "Cyber" to Look(0xFFE03CFF.toInt(), 40, "Overlay", 0),
)

private val settings: List<Setting> = listOf(
    Choice("look", "Quick Look", "Looks", LOOKS.keys.toList(), NONE, sets = { name ->
        LOOKS.getValue(name).let { mapOf("tint" to it.tint, "tintOpacity" to it.opacity, "tintBlend" to it.blend, "grayscale" to it.grayscale, "saturation" to 100) }
    }),
    Choice(
        "filter", "Photo Filter", "Looks",
        listOf(
            NONE, "Warming (85)", "Warming (81)", "Cooling (80)", "Cooling (82)", "Red", "Orange", "Yellow", "Green", "Cyan", "Blue",
            "Violet", "Magenta", "Sepia", "Deep Red", "Deep Blue", "Deep Emerald", "Deep Yellow", "Underwater",
        ), NONE,
    ),
    Choice("gradient", "Gradient Map", "Looks", listOf(NONE, "Mono", "Fire", "Ice", "Sepia", "Viridis", "Magma", "Sunset"), NONE),
    Slider("saturation", "Saturation", "Adjust", 0, 200, 100),
    Slider("vibrance", "Vibrance", "Adjust", -100, 100, 0),
    Slider("hue", "Hue", "Adjust", -180, 180, 0),
    Slider("grayscale", "Grayscale", "Adjust", 0, 100, 0),
    Toggle("invert", "Invert Image", "Adjust", false),
    Slider("tintOpacity", "Tint Opacity", "Tint", 0, 100, 0),
    ColorPick("tint", "Tint", "Tint", 0xFFFF9A3C.toInt()),
    Choice(
        "tintBlend", "Blend", "Tint",
        listOf("Multiply", "Overlay", "Screen", "Color", "Hue", "Saturation", "Luminosity", "Soft Light", "Hard Light", "Color Burn", "Color Dodge"), "Multiply",
    ),
)

/** Tint, filter, gradient and greyscale come before the other effects; saturation, vibrance and hue near the end. */
val COLOR_TINT = FrameStyle(COLOR, "Color", "Color", "color_tint", settings)
val COLOR_SHIFT = FrameStyle(COLOR, "Color", "Color", "color_shift", settings)
val COLOR_SETTINGS get() = COLOR_TINT.descriptor

internal val COLOR_FIRST = listOf("tintOpacity", "grayscale")
internal val COLOR_CHOICES = listOf("filter", "gradient")
internal val COLOR_LAST = mapOf("saturation" to 100, "vibrance" to 0, "hue" to 0)
