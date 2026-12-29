package dev.glyphcam.effects.warp

import dev.glyphcam.effects.Choice
import dev.glyphcam.effects.ColorPick
import dev.glyphcam.effects.FrameStyle
import dev.glyphcam.effects.Setting
import dev.glyphcam.effects.Slider
import dev.glyphcam.effects.Values
import dev.glyphcam.effects.frameSettings

private const val WHITE = 0xFFFFFFFF.toInt()

/** Settings of one style, all in one tab named [tab]. */
private class Tab(private val tab: String) {
    fun amount(id: String, label: String, min: Int, max: Int, default: Int, visible: (Values) -> Boolean = { true }) =
        Slider(id, label, tab, min, max, default, visible)
    fun pick(id: String, label: String, vararg options: String, sets: (String) -> Map<String, Any> = { emptyMap() }) =
        Choice(id, label, tab, options.toList(), options[0], sets)
    fun color(id: String, label: String, default: Int, visible: (Values) -> Boolean = { true }) = ColorPick(id, label, tab, default, visible)
    fun centre() = arrayOf<Setting>(amount("x", "Centre X", 0, 100, 50), amount("y", "Centre Y", 0, 100, 50))
    fun variation() = amount("seed", "Variation", 1, 50, 1)
}

/** A moved photo is not mixed with the unmoved one, so these have no Strength. */
private fun distort(id: String, name: String, shader: String, own: Tab.() -> List<Setting>) =
    FrameStyle(id, name, "Distort", shader, Tab("Shape").own() + frameSettings().filter { it.group == "Intensity" })

private fun blur(id: String, name: String, own: Tab.() -> List<Setting>) =
    FrameStyle(id, name, "Blur & Focus", id, Tab("Focus").own() + frameSettings())

private fun light(id: String, name: String, contrast: Int = 13, own: Tab.() -> List<Setting>) =
    FrameStyle(id, name, "Light & Colour", id, Tab("Light").own() + frameSettings(contrast))

// The first four share their shaders with the effects of the same name.
val Pinch = distort("pinch", "Pinch", "fx_pinch") {
    listOf(amount("amount", "Amount", -150, 150, -70), amount("radius", "Radius", 10, 150, 130), *centre())
}
val Spherize = distort("spherize", "Spherize", "fx_spherize") {
    listOf(amount("amount", "Amount", -150, 150, -90), amount("radius", "Radius", 10, 150, 110), *centre())
}
val Twirl = distort("twirl", "Twirl", "fx_twirl") {
    listOf(amount("amount", "Angle", -300, 300, 170), amount("radius", "Radius", 10, 150, 150), *centre())
}

/** The site's id is `zigzag`; it swapped the two names. */
val Ripple = distort("zigzag", "Ripple", "fx_ripple") {
    listOf(amount("amount", "Amount", 0, 100, 100), amount("ridges", "Ridges", 1, 20, 12), amount("radius", "Radius", 10, 150, 150), *centre())
}

/** The site's id is `ripple`. */
val ZigZag = distort("ripple", "ZigZag", "fx_zigzag") {
    listOf(amount("amount", "Amount", 0, 100, 65), amount("wavelength", "Wavelength", 5, 100, 48))
}
val Polar = distort("polar", "Polar", "fx_polar") {
    listOf(pick("mode", "Mode", "To Polar", "From Polar"), amount("rotation", "Rotation", 0, 100, 0))
}
val Shear = distort("shear", "Shear", "shear") {
    listOf(amount("amount", "Amount", -100, 100, 12), amount("period", "Period", 25, 300, 120), pick("axis", "Direction", "Horizontal", "Vertical"))
}

val MotionBlur = blur("motionblur", "Motion Blur") { listOf(amount("distance", "Distance", 0, 100, 30), amount("angle", "Angle", 0, 360, 0)) }
val TiltShift = blur("tiltshift", "Tilt-Shift") {
    listOf(
        amount("blur", "Blur", 0, 100, 8), amount("position", "Band Position", 0, 100, 50), amount("width", "Band Width", 0, 100, 25),
        amount("angle", "Angle", 0, 360, 0), amount("saturation", "Saturation", 100, 150, 115),
    )
}
val GaussianBlur = blur("gaussianblur", "Gaussian Blur") { listOf(amount("radius", "Radius", 0, 100, 20)) }
val RadialBlur = blur("radialblur", "Radial Blur") {
    listOf(pick("type", "Type", "Zoom", "Spin"), amount("amount", "Amount", 0, 100, 30), *centre())
}

val Anaglyph = light("anaglyph", "Anaglyph 3D") {
    listOf(amount("offset", "Offset", 0, 60, 12), amount("angle", "Angle", 0, 360, 0), pick("mode", "Glasses", "Red / Cyan", "Green / Magenta"))
}

/** Our own gradients, from dark to light. */
private val GRADIENTS = linkedMapOf(
    "Ember" to listOf(0xFF0A0414, 0xFF4B0F5E, 0xFFC23A3A, 0xFFF9962B, 0xFFFFF9B0),
    "Ocean" to listOf(0xFF03071E, 0xFF0B3C5D, 0xFF1F8A8C, 0xFF8FE0C8, 0xFFF6FFF4),
    "Dusk" to listOf(0xFF150A35, 0xFF5B2A86, 0xFFE0527A, 0xFFFFA45C, 0xFFFFE9B8),
    "Forest" to listOf(0xFF07130B, 0xFF1E4A2B, 0xFF6B8F3A, 0xFFD6C45A, 0xFFFFF8DC),
    "Neon" to listOf(0xFF090014, 0xFF3A0CA3, 0xFFF72585, 0xFF4CC9F0, 0xFFF4FFFD),
    "Copper" to listOf(0xFF0D0B0A, 0xFF4A2516, 0xFFB5622F, 0xFFE9B384, 0xFFFFF6EA),
    "Mono" to listOf(0xFF000000, 0xFF404040, 0xFF808080, 0xFFC0C0C0, 0xFFFFFFFF),
).mapValues { (_, colors) -> colors.map { it.toInt() } }

val GradientMap = light("gradientmap", "Gradient Map", contrast = 80) {
    listOf(
        pick("gradient", "Gradient", *GRADIENTS.keys.toTypedArray(), sets = { name ->
            GRADIENTS.getValue(name).withIndex().associate { (i, c) -> "stop${i + 1}" to c } + ("stops" to 5)
        }),
        amount("shift", "Shift", -100, 100, 0), amount("stops", "Colours", 2, 6, 5),
    ) + (1..6).map { i -> color("stop$i", "Colour $i", GRADIENTS.getValue("Ember").getOrElse(i - 1) { WHITE }) { it.int("stops") >= i } }
}
val Prism = light("prism", "Prism") {
    listOf(
        amount("size", "Shard Size", 60, 600, 340), amount("dispersion", "Dispersion", 0, 100, 22), amount("angle", "Angle", 0, 360, 0),
        amount("refraction", "Refraction", 0, 100, 30), amount("joint", "Joint", 0, 20, 8), variation(),
    )
}
val Dreamdust = light("dreamdust", "Dreamdust") {
    listOf(
        amount("amount", "Particles", 0, 100, 80), amount("size", "Size", 1, 20, 6), amount("glow", "Glow", 0, 100, 80),
        amount("drift", "Drift", 0, 100, 30), amount("angle", "Drift Angle", 0, 360, 315),
        pick("from", "Colour", "Tint", "Photo"), color("tint", "Tint", 0xFFFFA92E.toInt()) { it.string("from") == "Tint" },
        amount("photo", "Photo Behind", 0, 100, 3), variation(),
    )
}
val LightWind = light("lightwind", "Light Wind") {
    listOf(
        amount("threshold", "Threshold", 0, 100, 15), amount("length", "Length", 0, 100, 100), amount("angle", "Angle", 0, 360, 0),
        amount("intensity", "Intensity", 0, 100, 100), amount("strands", "Strands", 0, 100, 60), variation(),
    )
}
val Kaleidoscope = light("starburst", "Kaleidoscope") {
    listOf(pick("pattern", "Pattern", "Petals", "Mirrors"), amount("segments", "Segments", 3, 24, 8), amount("rotation", "Rotation", 0, 360, 0), amount("zoom", "Zoom", 50, 300, 100), *centre())
}
val Warpbloom = light("warpbloom", "Warpbloom") {
    listOf(
        amount("threshold", "Threshold", 0, 100, 45), amount("bloom", "Bloom", 0, 100, 60), amount("streak", "Streaks", 0, 100, 60),
        amount("warp", "Warp", 0, 100, 40), amount("scale", "Warp Size", 1, 100, 40), *centre(), variation(),
    )
}
val Duotone = light("duotone", "Duotone") {
    listOf(color("shadow", "Shadows", 0xFF1B1440.toInt()), color("highlight", "Highlights", 0xFFD9B93F.toInt()), amount("balance", "Balance", -100, 100, 0))
}
val EdgeGlow = light("edgeglow", "Edge Glow") {
    listOf(
        amount("threshold", "Threshold", 0, 100, 30), amount("thickness", "Thickness", 1, 8, 2), amount("glow", "Glow", 0, 100, 15),
        pick("from", "Colour", "One Colour", "Photo"), color("colour", "Line Colour", WHITE) { it.string("from") == "One Colour" },
        amount("dim", "Darken Photo", 0, 100, 90),
    )
}

/** The site's id is `lens`. */
val Aberration = light("lens", "Aberration") {
    listOf(amount("amount", "Amount", 0, 100, 14), amount("smear", "Smear", 0, 100, 12), amount("bulge", "Lens Bulge", -100, 100, 0), *centre())
}

val WARPS: List<FrameStyle> = listOf(
    Pinch, Spherize, Twirl, ZigZag, Ripple, Polar, Shear, MotionBlur, TiltShift, GaussianBlur, RadialBlur,
    Anaglyph, GradientMap, Prism, Dreamdust, LightWind, Kaleidoscope, Warpbloom, Duotone, EdgeGlow, Aberration,
)

val Smudge = distort("smudge", "Smudge", "smudge") {
    listOf(amount("amount", "Amount", 0, 100, 12), amount("length", "Length", 1, 100, 30), amount("angle", "Angle", 0, 360, 90), variation())
}
