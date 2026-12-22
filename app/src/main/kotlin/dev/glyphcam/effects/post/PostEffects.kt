package dev.glyphcam.effects.post

import dev.glyphcam.effects.Choice
import dev.glyphcam.effects.ColorPick
import dev.glyphcam.effects.FrameStyle
import dev.glyphcam.effects.Setting
import dev.glyphcam.effects.Slider
import dev.glyphcam.effects.Values

private const val GROUP = "Effect"

private fun effect(id: String, name: String, vararg settings: Setting) = FrameStyle(id, name, "Effects", "fx_$id", settings.toList())
private fun amount(id: String, label: String, min: Int, max: Int, default: Int, visible: (Values) -> Boolean = { true }) =
    Slider(id, label, GROUP, min, max, default, visible)

private fun pick(id: String, label: String, vararg options: String, default: String = options[0]) =
    Choice(id, label, GROUP, options.toList(), default)

private fun color(id: String, label: String, default: Int) = ColorPick(id, label, GROUP, default)
private fun x(visible: (Values) -> Boolean = { true }) = amount("x", "Centre X", 0, 100, 50, visible)
private fun y(visible: (Values) -> Boolean = { true }) = amount("y", "Centre Y", 0, 100, 50, visible)

private const val WHITE = 0xFFFFFFFF.toInt()
private const val BLACK = 0xFF000000.toInt()
private val CHANNELS = listOf("All" to "", "Red" to "R", "Green" to "G", "Blue" to "B")

/** Every effect in the order it is applied, whatever the order it was switched on in. */
val POST_EFFECTS: List<FrameStyle> = listOf(
    effect(
        "blur", "Blur", pick("type", "Type", "Gaussian", "Zoom", "Progressive"), amount("amount", "Amount", 0, 100, 35),
        amount("focus", "Focus", 0, 100, 50) { it.string("type") == "Zoom" },
        amount("near", "Near", 0, 100, 0) { it.string("type") == "Progressive" },
        amount("far", "Far", 0, 100, 60) { it.string("type") == "Progressive" },
        amount("angle", "Angle", 0, 360, 0) { it.string("type") == "Progressive" },
    ),
    effect(
        "vignette", "Vignette", amount("amount", "Amount", 0, 100, 50), amount("size", "Size", 0, 100, 50), amount("feather", "Feather", 0, 100, 50),
        amount("roundness", "Roundness", 0, 100, 50), pick("shape", "Shape", "Round", "Rectangular"), color("colour", "Colour", BLACK), x(), y(),
    ),
    effect(
        "scanlines", "Scan Lines", amount("intensity", "Intensity", 0, 100, 40), amount("spacing", "Spacing", 1, 10, 3),
        amount("thickness", "Thickness", 1, 6, 1), color("colour", "Colour", BLACK),
    ),
    effect(
        "bloom", "Bloom", amount("threshold", "Threshold", 0, 100, 60), amount("intensity", "Intensity", 0, 100, 40), amount("softness", "Softness", 0, 100, 50),
        amount("spread", "Spread", 0, 100, 30), amount("glow", "Glow", 0, 100, 0), color("tint", "Tint", WHITE), amount("tintAmount", "Tint Amount", 0, 100, 0),
        amount("spot", "Spotlight Radius", 0, 100, 100), x { it.int("spot") < 100 }, y { it.int("spot") < 100 },
        amount("vignette", "Vignette", 0, 100, 0), amount("vignetteSoft", "Vignette Softness", 0, 100, 50) { it.int("vignette") > 0 },
    ),
    effect("charbloom", "Character Bloom", amount("intensity", "Intensity", 0, 100, 60)),
    effect("charchromatic", "Character Chromatic", amount("offset", "Offset", 1, 20, 3)),
    effect(
        "chromatic", "Chromatic", amount("offset", "Offset", 1, 40, 3), amount("angle", "Angle", 0, 360, 0), amount("radial", "Radial", 0, 100, 0),
        x { it.int("radial") > 0 }, y { it.int("radial") > 0 },
    ),
    effect("rgbsplit", "RGB Split", amount("offset", "Offset", 1, 20, 2)),
    effect("crt", "CRT Curvature", amount("curvature", "Curvature", 0, 100, 30)),
    effect("glitch", "Glitch", amount("intensity", "Intensity", 0, 100, 20), amount("slice", "Slice Size", 2, 80, 20), amount("split", "RGB Split", 0, 100, 0)),
    effect("grain", "Film Grain", amount("intensity", "Intensity", 0, 100, 30), amount("colour", "Colour", 0, 100, 0)),
    effect("pixelate", "Pixelate", amount("size", "Size", 2, 30, 4)),
    effect("halftone", "Halftone", amount("size", "Size", 2, 20, 4), pick("shape", "Shape", "Dots", "Lines", "Squares"), pick("colour", "Colour", "From image", "Mono")),
    effect("pinch", "Pinch", amount("amount", "Amount", -150, 150, 50), amount("radius", "Radius", 10, 150, 70), x(), y()),
    effect("spherize", "Spherize", amount("amount", "Amount", -150, 150, 50), amount("radius", "Radius", 10, 150, 70), x(), y()),
    effect("twirl", "Twirl", amount("amount", "Angle", -300, 300, 90), amount("radius", "Radius", 10, 150, 70), x(), y()),
    effect("zigzag", "ZigZag", amount("amount", "Amount", 0, 100, 30), amount("wavelength", "Wavelength", 5, 100, 30)),
    effect("ripple", "Ripple", amount("amount", "Amount", 0, 100, 30), amount("ridges", "Ridges", 1, 20, 5), amount("radius", "Radius", 10, 150, 100), x(), y()),
    effect("polar", "Polar", pick("mode", "Mode", "To Polar", "From Polar"), amount("rotation", "Rotation", 0, 100, 0)),
    effect("shear", "Shear", amount("amount", "Amount", -100, 100, 30), amount("period", "Period", 25, 300, 120)),
    effect("denoise", "Reduce Noise", amount("amount", "Amount", 0, 100, 50), amount("radius", "Radius", 1, 3, 1)),
    effect("diffuse", "Diffuse", amount("amount", "Amount", 0, 100, 20), pick("mode", "Mode", "Normal", "Darken", "Lighten")),
    effect("threshold", "Threshold", amount("cutoff", "Cutoff", 0, 100, 50), amount("smoothness", "Smoothness", 0, 100, 5)),
    effect("fragment", "Fragment", amount("offset", "Offset", 1, 40, 10), amount("copies", "Copies", 2, 8, 4)),
    effect(
        "ascii", "ASCII", pick("ramp", "Characters", "Classic", "Digits", "Simple"), amount("size", "Size", 4, 64, 10),
        pick("colour", "Colour", "From image", "Mono"), pick("invert", "Invert", "Off", "On"),
    ),
    effect("dust", "Film Dust", amount("density", "Density", 0, 100, 20)),
    effect("sharpen", "Sharpen", amount("amount", "Amount", 0, 100, 40)),
    effect("noise", "Noise", amount("amount", "Amount", 0, 100, 40), amount("size", "Size", 1, 10, 2), amount("colour", "Colour", 0, 100, 0)),
    // One tab per channel. Gamma is in hundredths: 100 changes nothing.
    FrameStyle("levels", "Levels", "Effects", "fx_levels", CHANNELS.flatMap { (tab, c) ->
        listOf(
            Slider("inBlack$c", "Input Black", tab, 0, 253, 0), Slider("gamma$c", "Gamma", tab, 10, 990, 100), Slider("inWhite$c", "Input White", tab, 2, 255, 255),
            Slider("outBlack$c", "Output Black", tab, 0, 255, 0), Slider("outWhite$c", "Output White", tab, 0, 255, 255),
        )
    }),
    // Five fixed points a quarter apart, joined by a smooth line.
    FrameStyle("curves", "Curves", "Effects", "fx_curves", CHANNELS.flatMap { (tab, c) ->
        listOf("Blacks" to 0, "Shadows" to 25, "Middle" to 50, "Lights" to 75, "Whites" to 100).map { (label, at) -> Slider("p$at$c", label, tab, 0, 100, at) }
    }),
)

/** The effects that are switched on, as passes over the finished picture in their fixed order. */
fun passesOf(effects: Map<String, Values>): List<Pair<FrameStyle, Values>> = buildList {
    effects[STYLE_BLUR.descriptor.id]?.let { if (it.string("type") != "Off" && it.int("amount") > 0) add(STYLE_BLUR to it) }
    effects[LIGHTS.descriptor.id]?.let { if (it.lightsOn().isNotEmpty()) add(LIGHTS to it) }
    val color = effects[COLOR]
    val tints = color != null &&
        (COLOR_FIRST.any { color.int(it) > 0 } || COLOR_CHOICES.any { color.string(it) != NONE } || color.bool("invert"))
    if (tints) add(COLOR_TINT to color)
    val last = setOf("levels", "curves")
    fun put(all: List<FrameStyle>) = all.forEach { e -> effects[e.descriptor.id]?.let { add(e to it) } }
    put(POST_EFFECTS.filter { it.descriptor.id !in last })
    if (color != null && COLOR_LAST.any { (id, neutral) -> color.int(id) != neutral }) add(COLOR_SHIFT to color)
    put(POST_EFFECTS.filter { it.descriptor.id in last })
}
