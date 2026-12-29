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
import dev.glyphcam.effects.ColorPick
import dev.glyphcam.effects.EffectDescriptor
import dev.glyphcam.effects.Slider
import dev.glyphcam.effects.CellStyle
import dev.glyphcam.effects.Toggle
import dev.glyphcam.effects.Values

private const val DARK_BACKGROUND = 0xFF0A1012.toInt()
private const val LIGHT_BACKGROUND = 0xFFE9ECEA.toInt()
private const val ACCENT_FROM = 0.9f

/** Keyboard keys lit by the photo, each with a character on it. */
object Keycap : CellStyle {
    override val cellAspect = 1f

    override val descriptor = EffectDescriptor(
        "keycap", "Keycap ASCII", "ASCII & Text",
        cellSettings(
            marks = rampSettings("Standard") + listOf(
                Choice("palette", "Palette", "Characters", PALETTES, "Teal"),
                Toggle("accentOn", "Accent on the brightest keys", "Characters", false),
                ColorPick("accent", "Accent colour", "Characters", 0xFFFF6B4A.toInt()) { it.bool("accentOn") },
                Slider("keyGap", "Key gap", "Characters", 0, 50, 10),
                Slider("bevel", "Bevel", "Characters", 0, 100, 50),
                Choice("background", "Background", "Backdrop", listOf("Dark", "Light"), "Dark") {
                    it.string("backdrop") == BLACK
                },
                Toggle("grid", "Grid lines", "Backdrop", true) { it.string("backdrop") != NO_BACKDROP },
            ),
            size = 28,
            hideShadows = 8,
            contrast = 13,
            backdrop = BLACK,
        ),
    )

    override fun plan(grid: CellGrid, values: Values, seed: Int): Marks {
        val tones = tone(grid, values)
        val ramp = rampCodePoints(values.string("chars"))
        val palette = values.string("palette")
        val accent = values.color("accent")
        val accentOn = values.bool("accentOn")
        val random = values.bool("randomize")
        val marks = Marks(grid.cols, grid.rows)
        marks.background = if (values.string("background") == "Dark") DARK_BACKGROUND else LIGHT_BACKGROUND
        marks.gridLines = values.bool("grid")
        marks.keyGap = values.int("keyGap") / 100f
        marks.bevel = values.int("bevel") / 100f
        for (i in tones.light.indices) {
            if (!tones.visible[i]) continue
            val light = tones.adjust(tones.light[i])
            val key = if (accentOn && tones.light[i] >= ACCENT_FROM) accent
            else paletteColor(palette, light * light, tones.color[i], 0)
            val glyph = pickGlyph(ramp, tones.density[i], if (random) cellRandom(seed, i) else -1f)
            marks.shape[i] = Shape.KEY
            marks.glyph[i] = if (isBlank(glyph)) 0 else glyph
            marks.color[i] = key
            marks.ink[i] = inkOn(key)
        }
        return marks
    }

    /** A darker shade of a light key, or a lighter shade of a dark one, so the character can be read. */
    private fun inkOn(key: Int): Int {
        val l = (0.2126f * (key shr 16 and 0xFF) + 0.7152f * (key shr 8 and 0xFF) + 0.0722f * (key and 0xFF)) / 255f
        return if (l > 0.45f) mix(key, 0x000000, 0.75f) else mix(key, 0xFFFFFF, 0.75f)
    }
}
