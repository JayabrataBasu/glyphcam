package dev.glyphcam.effects

import dev.glyphcam.effects.character.AsciiStudio
import dev.glyphcam.effects.character.Beacon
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
import dev.glyphcam.effects.glass.GLASSES
import dev.glyphcam.effects.glass.MOULDED_GLASSES
import dev.glyphcam.effects.geometric.GEOMETRY
import dev.glyphcam.effects.material.MATERIALS
import dev.glyphcam.effects.print.Dither
import dev.glyphcam.effects.print.PRINTS
import dev.glyphcam.effects.signal.Forensics
import dev.glyphcam.effects.signal.SIGNALS
import dev.glyphcam.effects.tiles.Disco
import dev.glyphcam.effects.tiles.HexMosaic
import dev.glyphcam.effects.tiles.Honeycomb
import dev.glyphcam.effects.tiles.LedMatrix
import dev.glyphcam.effects.tiles.Lego
import dev.glyphcam.effects.tiles.Mosaic
import dev.glyphcam.effects.tiles.PixelArt
import dev.glyphcam.effects.tiles.Voxel
import dev.glyphcam.effects.warp.Smudge
import dev.glyphcam.effects.warp.WARPS

/** Every style in the app, in the order they are shown. */
object Registry {
    val styles: List<Style> = listOf(
        Characters, AsciiStudio, Keycap, Block, Dots, Mixed, Braille, Cross, Diamond, Lines, Diagonal,
        PixelArt, Mosaic, Lego, Voxel, HexMosaic, LedMatrix, Disco, Honeycomb,
        Dither,
    ) + PRINTS + WARPS + Smudge + SIGNALS + Forensics + Beacon + GLASSES + MOULDED_GLASSES + MATERIALS + GEOMETRY
}
