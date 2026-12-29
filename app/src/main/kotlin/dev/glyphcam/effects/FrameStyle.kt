package dev.glyphcam.effects

/** Opaque pixels, row by row. */
class Picture(val pixels: IntArray, val width: Int, val height: Int)

/**
 * A style that works on the whole picture in one shader, `shaders/styles/<shader>.frag`.
 * Each setting reaches it as the uniform `u_<id>`: a slider as float, a choice (its position) or switch as int, a colour as vec3.
 * A style that cannot be drawn pixel by pixel has [make]: it works out a picture in plain Kotlin, which the shader reads as `uMade`.
 */
class FrameStyle(
    id: String, name: String, category: String, val shader: String, settings: List<Setting>,
    /** Tells styles apart that share a shader; the shader reads it as `uKind`. */
    val kind: Int = 0,
    /** What [make] gives never changes, whatever the values. */
    private val steady: Boolean = false,
    val make: ((photo: Picture, values: Values, seed: Int) -> Picture)? = null,
) : Style {
    override val descriptor = EffectDescriptor(id, name, category, settings)

    /** The values [make] depends on; the shader takes care of the rest. */
    fun madeFrom(values: Values): List<Any> = if (steady) emptyList() else descriptor.settings.filter { it.group != "Blend" && it.group != "Intensity" }.map { values.get(it.id) }
}

/** The order is the number `shaders/frame.glsl` sees. */
val FRAME_BLENDS = listOf(
    "Normal", "Multiply", "Screen", "Overlay", "Soft Light", "Hard Light", "Darken", "Lighten",
    "Color Dodge", "Color Burn", "Difference", "Exclusion", "Color", "Luminosity",
)

/** The settings every whole-picture style has after its own. */
/** The site lifts the contrast of all these styles a little; measured on its previews. */
fun frameSettings(contrast: Int = 13): List<Setting> = listOf(
    Slider("strength", "Strength", "Blend", 0, 100, 100),
    Choice("frameBlend", "Blend Mode", "Blend", FRAME_BLENDS, "Normal"),
    Slider("brightness", "Brightness", "Intensity", -100, 100, 0),
    Slider("contrast", "Contrast", "Intensity", -100, 100, contrast),
)
