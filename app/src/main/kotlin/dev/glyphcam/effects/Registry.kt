package dev.glyphcam.effects

import dev.glyphcam.effects.character.AsciiStudio
import dev.glyphcam.effects.character.Block
import dev.glyphcam.effects.character.Braille
import dev.glyphcam.effects.character.Characters
import dev.glyphcam.effects.character.Cross
import dev.glyphcam.effects.character.Diagonal
import dev.glyphcam.effects.character.Diamond
import dev.glyphcam.effects.character.Dots
import dev.glyphcam.effects.character.Keycap
import dev.glyphcam.effects.character.Lines
import dev.glyphcam.effects.character.Mixed

/** Every style in the app, in the order they are shown. */
object Registry {
    val styles: List<Style> = listOf(
        Characters, AsciiStudio, Keycap, Block, Dots, Mixed, Braille, Cross, Diamond, Lines, Diagonal,
    )
}
