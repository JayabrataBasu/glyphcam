package dev.glyphcam.effects.character

import dev.glyphcam.effects.Choice
import dev.glyphcam.effects.Setting
import dev.glyphcam.effects.Slider
import dev.glyphcam.effects.Toggle

const val BLURRED = "Blurred Image"
const val BLACK = "Solid Black"
const val ORIGINAL = "Original Image"
const val NO_BACKDROP = "None (Transparent)"

val BLENDS = listOf("Normal", "Overlay", "Color Dodge", "Screen", "Lighter")

/** The settings every character style has. [marks] are the style's own, shown right after the size. */
fun cellSettings(
    sizeLabel: String = "Font Size",
    marks: List<Setting> = emptyList(),
    randomize: Boolean = true,
    hideShadows: Int = 42,
    softness: Int = 0,
    backdropOpacity: Int = 100,
): List<Setting> = buildList {
    add(Choice("backdrop", "Mode", "Backdrop", listOf(BLURRED, BLACK, ORIGINAL, NO_BACKDROP), BLURRED))
    add(Slider("softness", "Softness", "Backdrop", 0, 60, softness) { it.string("backdrop") == BLURRED })
    add(Slider("backdropOpacity", "Opacity", "Backdrop", 0, 100, backdropOpacity) {
        it.string("backdrop") == BLURRED || it.string("backdrop") == ORIGINAL
    })
    add(Slider("size", sizeLabel, "Characters", 3, 80, 11))
    addAll(marks)
    add(Choice("blend", "Blend Mode", "Characters", BLENDS, "Normal"))
    add(Slider("opacity", "Opacity", "Characters", 0, 100, 100))
    add(Toggle("invert", "Invert Mapping", "Characters", false))
    add(Toggle("dotGrid", "Dot Grid Overlay", "Characters", false))
    if (randomize) add(Toggle("randomize", "Randomize", "Characters", false))
    add(Slider("coverage", "Coverage", "Intensity", 0, 100, 100))
    add(Slider("hideShadows", "Hide shadows", "Intensity", 0, 60, hideShadows))
    add(Slider("brightness", "Brightness", "Intensity", -100, 100, 0))
    add(Slider("contrast", "Contrast", "Intensity", -100, 100, 70))
}
