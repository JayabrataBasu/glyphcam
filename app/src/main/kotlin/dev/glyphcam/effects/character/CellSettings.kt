package dev.glyphcam.effects.character

import dev.glyphcam.effects.Choice
import dev.glyphcam.effects.Setting
import dev.glyphcam.effects.Slider
import dev.glyphcam.effects.TextInput
import dev.glyphcam.effects.Toggle
import dev.glyphcam.effects.Values

const val BLURRED = "Blurred Image"
const val BLACK = "Solid Black"
const val ORIGINAL = "Original Image"
const val NO_BACKDROP = "None (Transparent)"

val BLENDS = listOf("Normal", "Overlay", "Color Dodge", "Screen", "Lighter")

/** Blending needs a photo to blend with: on black it would change nothing, or make the marks vanish. */
fun photoBehind(values: Values): Boolean = values.string("backdrop") == BLURRED || values.string("backdrop") == ORIGINAL

/** What is drawn behind the marks. */
fun backdropSettings(backdrop: String, softness: Int = 0, opacity: Int = 100): List<Setting> = listOf(
    Choice("backdrop", "Mode", "Backdrop", listOf(BLURRED, BLACK, ORIGINAL, NO_BACKDROP), backdrop),
    Slider("softness", "Softness", "Backdrop", 0, 60, softness) { it.string("backdrop") == BLURRED },
    Slider("backdropOpacity", "Opacity", "Backdrop", 0, 100, opacity, ::photoBehind),
)

/** The settings every character and tile style has. [marks] are the style's own, shown right after the size. */
fun cellSettings(
    sizeLabel: String = "Font Size",
    marks: List<Setting> = emptyList(),
    randomize: Boolean = true,
    hideShadows: Int? = 42,
    softness: Int = 0,
    backdropOpacity: Int = 100,
    size: Int = 11,
    backdrop: String = BLACK,
    sizes: IntRange = 3..80,
    blend: String = "Normal",
    group: String = "Characters",
    contrast: Int = 70,
): List<Setting> = buildList {
    addAll(backdropSettings(backdrop, softness, backdropOpacity))
    add(Slider("size", sizeLabel, group, sizes.first, sizes.last, size))
    addAll(marks)
    add(Choice("blend", "Blend Mode", group, BLENDS, blend, visibleWhen = ::photoBehind))
    add(Slider("opacity", "Opacity", group, 0, 100, 100))
    add(Toggle("invert", "Invert Mapping", group, false))
    add(Toggle("dotGrid", "Dot Grid Overlay", group, false))
    if (randomize) add(Toggle("randomize", "Randomize", "Characters", false))
    add(Slider("coverage", "Coverage", "Intensity", 0, 100, 100))
    if (hideShadows != null) add(Slider("hideShadows", "Hide shadows", "Intensity", 0, 60, hideShadows))
    add(Slider("brightness", "Brightness", "Intensity", -100, 100, 0))
    add(Slider("contrast", "Contrast", "Intensity", -100, 100, contrast))
}

/** The choice of character set and the characters themselves. */
fun rampSettings(ramp: String, visibleWhen: (Values) -> Boolean = { true }): List<Setting> = listOf(
    Choice("ramp", "Character Set", "Characters", RAMPS.keys.toList(), ramp,
        sets = { mapOf("chars" to RAMPS.getValue(it)) }, visibleWhen = visibleWhen),
    TextInput("chars", "Characters", "Characters", RAMPS.getValue(ramp), visibleWhen),
)
