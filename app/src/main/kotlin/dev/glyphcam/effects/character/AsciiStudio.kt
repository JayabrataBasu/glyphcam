package dev.glyphcam.effects.character

import dev.glyphcam.cells.CellGrid
import dev.glyphcam.cells.Marks
import dev.glyphcam.cells.Shape
import dev.glyphcam.cells.cellRandom
import dev.glyphcam.cells.isBlank
import dev.glyphcam.cells.pickGlyph
import dev.glyphcam.cells.rampCodePoints
import dev.glyphcam.cells.tone
import dev.glyphcam.effects.Choice
import dev.glyphcam.effects.EffectDescriptor
import dev.glyphcam.effects.Slider
import dev.glyphcam.effects.CellStyle
import dev.glyphcam.effects.Values

private const val SHAPES = "Shapes"

/** Dots and little checkerboards, or characters, over a blurred and dimmed photo. */
object AsciiStudio : CellStyle {
    override val cellAspect = 1f
    override fun aspect(values: Values) = if (values.string("marks") == SHAPES) cellAspect else 0.6f

    override val descriptor = EffectDescriptor(
        "asciiStudio", "ASCII Studio", "ASCII & Text",
        cellSettings(
            marks = listOf(Choice("marks", "Marks", "Characters", listOf(SHAPES, "Chars"), SHAPES)) +
                rampSettings("Standard") { it.string("marks") != SHAPES } + listOf(
                    Choice("palette", "Palette", "Characters", PALETTES, SOURCE),
                    Slider("hue", "Hue", "Characters", -180, 180, 0),
                    Slider("seed", "Seed", "Characters", 1, 100, 1) {
                        it.string("marks") == SHAPES || it.bool("randomize")
                    },
                    Slider("black", "Black level", "Intensity", 0, 255, 0),
                    Slider("white", "White level", "Intensity", 0, 255, 255),
                ),
            softness = 10,
            backdropOpacity = 100,
            contrast = 13,
            backdrop = BLURRED,
        ),
    )

    override fun plan(grid: CellGrid, values: Values, seed: Int): Marks {
        val tones = tone(grid, values)
        val black = values.int("black") / 255f
        val white = values.int("white") / 255f
        val invert = values.bool("invert")
        val random = values.bool("randomize")
        val shapes = values.string("marks") == SHAPES
        val palette = values.string("palette")
        val hue = values.int("hue")
        val ramp = rampCodePoints(values.string("chars"))
        val ownSeed = seed * 1009 + values.int("seed")
        val marks = Marks(grid.cols, grid.rows)
        for (i in tones.light.indices) {
            if (!tones.visible[i]) continue
            val light = if (white > black) ((tones.light[i] - black) / (white - black)).coerceIn(0f, 1f)
            else if (tones.light[i] >= black) 1f else 0f
            val density = if (invert) 1 - light else light
            if (shapes) {
                val size = if (random) density * (0.5f + 0.5f * cellRandom(ownSeed, i)) else density
                if (size < 1 / 255f) continue
                // Half of them dots; the rest small open signs.
                val pick = cellRandom(ownSeed, i, stream = 1)
                marks.shape[i] = if (pick < 0.5f) Shape.DOT else Shape.GLYPH
                if (pick >= 0.5f) marks.glyph[i] = (if (pick < 0.75f) '^' else '□').code
                marks.scale[i] = 0.9f * size
            } else {
                val glyph = pickGlyph(ramp, density, if (random) cellRandom(ownSeed, i) else -1f)
                if (isBlank(glyph)) continue
                marks.shape[i] = Shape.GLYPH
                marks.glyph[i] = glyph
            }
            marks.color[i] = paletteColor(palette, tones.adjust(light), tones.color[i], hue)
        }
        return marks
    }
}
