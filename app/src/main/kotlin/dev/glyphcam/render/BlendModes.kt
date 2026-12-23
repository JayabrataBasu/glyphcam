package dev.glyphcam.render

import dev.glyphcam.effects.character.BLENDS

/** The number the shader uses for a blend mode: its position in the list of options. */
fun blendNumber(name: String): Int = BLENDS.indexOf(name).also { require(it >= 0) { "No blend mode $name" } }
