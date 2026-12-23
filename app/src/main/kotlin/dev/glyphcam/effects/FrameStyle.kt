package dev.glyphcam.effects

/**
 * A style that works on the whole picture in one shader, `shaders/styles/<shader>.frag`.
 * Each setting reaches it as the uniform `u_<id>`: a slider as float, a choice (its position) or switch as int, a colour as vec3.
 */
class FrameStyle(id: String, name: String, category: String, val shader: String, settings: List<Setting>) : Style {
    override val descriptor = EffectDescriptor(id, name, category, settings)
}

/** The order is the number `shaders/frame.glsl` sees. */
val FRAME_BLENDS = listOf(
    "Normal", "Multiply", "Screen", "Overlay", "Soft Light", "Hard Light", "Darken", "Lighten",
    "Color Dodge", "Color Burn", "Difference", "Exclusion", "Color", "Luminosity",
)

/** The settings every whole-picture style has after its own. */
fun frameSettings(): List<Setting> = listOf(
    Slider("strength", "Strength", "Blend", 0, 100, 100),
    Choice("frameBlend", "Blend Mode", "Blend", FRAME_BLENDS, "Normal"),
    Slider("brightness", "Brightness", "Intensity", -100, 100, 0),
    Slider("contrast", "Contrast", "Intensity", -100, 100, 0),
)
