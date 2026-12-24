package dev.glyphcam.effects.post

import dev.glyphcam.effects.Choice
import dev.glyphcam.effects.ColorPick
import dev.glyphcam.effects.EffectDescriptor
import dev.glyphcam.effects.FrameStyle
import dev.glyphcam.effects.Slider
import dev.glyphcam.effects.TextInput
import dev.glyphcam.effects.Toggle
import dev.glyphcam.effects.Values

private const val OFF = "Off"

private fun Values.blurIs(vararg types: String) = string("type") in types

/** Blurs the styled picture before lights, colour and effects. */
val STYLE_BLUR = FrameStyle("styleblur", "Style Blur", "Blur", "style_blur", listOf(
    Choice("type", "Type", "Blur", listOf(OFF, "Gaussian", "Lens", "Tilt-Shift", "Directional", "Radial", "Zoom", "Glassy", "Perspective", "Progressive"), OFF),
    Slider("amount", "Amount", "Blur", 0, 100, 35) { !it.blurIs(OFF) },
    Slider("angle", "Angle", "Blur", 0, 360, 0) { it.blurIs("Directional", "Tilt-Shift", "Perspective", "Progressive") },
    Slider("focus", "Focus", "Blur", 0, 100, 50) { it.blurIs("Lens", "Radial", "Zoom", "Tilt-Shift", "Perspective") },
    Slider("near", "Near Side", "Blur", 0, 100, 0) { it.blurIs("Progressive") },
    Slider("far", "Far Side", "Blur", 0, 100, 60) { it.blurIs("Progressive") },
))

const val MOST_LIGHTS = 4
private val hidden: (Values) -> Boolean = { false }

/** Up to four lights. Positions are in thousandths of the picture; `active` is the one whose sliders are shown. */
val LIGHTS = FrameStyle("lights", "Lights", "Lights", "lights", buildList {
    add(Slider("active", "Light", "Lights", 1, MOST_LIGHTS, 1, hidden))
    for (i in 1..MOST_LIGHTS) {
        add(Toggle("on$i", "Light $i", "Lights", false, hidden))
        add(Slider("x$i", "X", "Lights", 0, 1000, 500, hidden))
        add(Slider("y$i", "Y", "Lights", 0, 1000, 500, hidden))
        val shown = { v: Values -> v.bool("on$i") && v.int("active") == i }
        add(Slider("radius$i", "Radius", "Lights", 5, 100, 30, shown))
        add(Slider("intensity$i", "Intensity", "Lights", 0, 100, 80, shown))
    }
})

fun Values.lightsOn(): List<Int> = (1..MOST_LIGHTS).filter { bool("on$it") }

/** The values with one more light, or null when there are already four. */
fun Values.withLight(x: Int, y: Int): Values? = (1..MOST_LIGHTS).firstOrNull { !bool("on$it") }?.let { i ->
    with("on$i", true).with("x$i", x).with("y$i", y).with("radius$i", 30).with("intensity$i", 80).with("active", i)
}

fun Values.withoutLight(i: Int): Values = with("on$i", false).let { v -> v.with("active", v.lightsOn().firstOrNull() ?: 1) }

/** Limits the style to what is painted. The shapes themselves are kept beside these settings. */
val MASK = EffectDescriptor("mask", "Mask", "Mask", listOf(
    Choice("tool", "Tool", "Mask", listOf("Freehand", "Rectangle", "Ellipse"), "Freehand"),
    Slider("brush", "Brush Size", "Mask", 5, 100, 30) { it.string("tool") == "Freehand" },
    Toggle("overlay", "Show Overlay", "Mask", true),
    Toggle("invert", "Invert Mask", "Mask", false),
))

/** Uses how far away things are. Falloff shrinks the marks of character and tile styles; other styles give way to the photo. */
val DEPTH = EffectDescriptor("depth", "Depth", "Depth", listOf(
    Slider("fog", "Fog", "Depth", 0, 100, 0),
    ColorPick("fogColor", "Fog Color", "Depth", 0xFF000000.toInt()) { it.int("fog") > 0 },
    Slider("falloff", "Falloff", "Depth", 0, 100, 0),
    Slider("parallax", "Parallax", "Motion", 0, 100, 40),
    Slider("parallaxSpeed", "Speed", "Motion", 0, 100, 50) { it.int("parallax") > 0 },
))

private val Values.shimmers get() = string("type") == "Shimmer"

/** Makes the style move. The options' order is the number `shaders/styles/motion.frag` sees. */
val ANIMATION = EffectDescriptor("animation", "Motion", "Motion", listOf(
    Choice("type", "Type", "Motion", listOf("Signature", "Shimmer"), "Signature"),
    Slider("speed", "Speed", "Motion", 0, 7, 3),
    Choice(
        "preset", "Style", "Motion",
        listOf("Wave", "Ripple In", "Pulse", "Cascade Right", "Cascade Left", "Cascade Down", "Cascade Up", "Diagonal Down", "Diagonal Up"), "Wave",
    ) { !it.shimmers },
    Slider("intensity", "Intensity", "Motion", 0, 100, 60) { !it.shimmers },
    Choice(
        "direction", "Direction", "Motion",
        listOf("Right", "Left", "Down", "Up", "Down Right", "Down Left", "Up Right", "Up Left", "Scatter"), "Right",
    ) { it.shimmers },
    Slider("glint", "Glint", "Motion", 0, 100, 60) { it.shimmers },
    Slider("randomness", "Randomness", "Motion", 0, 100, 50),
))

/** Name on screen and file name. Files ending in -600 or -800 hold the heavier weights of fonts that have separate ones. */
val FONTS = linkedMapOf(
    "Inter" to "inter", "Poppins" to "poppins", "Montserrat" to "montserrat", "Work Sans" to "work_sans", "DM Sans" to "dm_sans",
    "Space Grotesk" to "space_grotesk", "Archivo" to "archivo", "Bebas Neue" to "bebas_neue", "Anton" to "anton", "Oswald" to "oswald",
    "Alfa Slab One" to "alfa_slab_one", "Righteous" to "righteous", "Bungee" to "bungee", "Playfair Display" to "playfair_display",
    "Instrument Serif" to "instrument_serif", "DM Serif Display" to "dm_serif_display", "Libre Baskerville" to "libre_baskerville",
    "Cormorant Garamond" to "cormorant_garamond", "JetBrains Mono" to "jetbrains_mono", "IBM Plex Mono" to "ibm_plex_mono",
    "Space Mono" to "space_mono", "Courier Prime" to "courier_prime", "Roboto Mono" to "roboto_mono", "Caveat" to "caveat",
    "Permanent Marker" to "permanent_marker", "Shadows Into Light" to "shadows_into_light", "Pacifico" to "pacifico",
)

/** Fonts that come in one weight only; 800 thickens them, 600 leaves them alone. */
val ONE_WEIGHT = setOf(
    "Bebas Neue", "Anton", "Alfa Slab One", "Righteous", "Bungee", "Instrument Serif", "DM Serif Display",
    "Permanent Marker", "Shadows Into Light", "Pacifico",
)

private val shadowOn = { v: Values -> v.bool("shadow") }

/** Words over the finished picture. Sizes are in units of a picture 1080 wide, positions in thousandths. */
val TEXT = EffectDescriptor("text", "Text", "Text", listOf(
    TextInput("text", "Text", "Words", "", lines = 3),
    Choice("align", "Align", "Words", listOf("Left", "Center", "Right"), "Center"),
    Slider("size", "Size", "Words", 2, 40, 8),
    ColorPick("colour", "Colour", "Words", 0xFFFFFFFF.toInt()),
    Slider("opacity", "Opacity", "Words", 0, 100, 100),
    Choice("font", "Font", "Font", FONTS.keys.toList(), "Inter"),
    Choice("weight", "Weight", "Font", listOf("400", "600", "800"), "600"),
    Toggle("italic", "Italic", "Font", false),
    Slider("tracking", "Tracking", "Font", -5, 40, 0),
    Toggle("shadow", "Shadow", "Shadow", false),
    Choice("shadowType", "Type", "Shadow", listOf("Realistic", "Box"), "Realistic", visibleWhen = shadowOn),
    Slider("shadowX", "X", "Shadow", -40, 40, 0, shadowOn),
    Slider("shadowY", "Y", "Shadow", -40, 40, 8, shadowOn),
    Slider("shadowBlur", "Blur", "Shadow", 0, 60, 16, shadowOn),
    Slider("shadowSpread", "Spread", "Shadow", 0, 30, 0, shadowOn),
    Slider("shadowOpacity", "Opacity", "Shadow", 0, 100, 45, shadowOn),
    Slider("x", "X", "Words", 0, 1000, 500, hidden),
    Slider("y", "Y", "Words", 0, 1000, 500, hidden),
))

/** Everything that can be kept in a look beside its style. */
val ADDITIONS: List<EffectDescriptor> = POST_EFFECTS.map { it.descriptor } + COLOR_SETTINGS + STYLE_BLUR.descriptor + LIGHTS.descriptor + MASK + DEPTH + ANIMATION + TEXT
