package dev.glyphcam.effects.print

import dev.glyphcam.effects.Choice
import dev.glyphcam.effects.ColorPick
import dev.glyphcam.effects.FrameStyle
import dev.glyphcam.effects.Setting
import dev.glyphcam.effects.Slider
import dev.glyphcam.effects.Toggle
import dev.glyphcam.effects.Values
import dev.glyphcam.effects.frameSettings

private const val PRINT = "Print"
private const val INK = 0xFF17150F.toInt()
private const val CREAM = 0xFFF1E9D6.toInt()

private fun print(id: String, name: String, shader: String, vararg own: Setting) =
    FrameStyle(id, name, "Print & Paper", shader, own.toList() + frameSettings())

private fun amount(id: String, label: String, min: Int, max: Int, default: Int, visible: (Values) -> Boolean = { true }) =
    Slider(id, label, PRINT, min, max, default, visible)

private fun pick(id: String, label: String, vararg options: String) = Choice(id, label, PRINT, options.toList(), options[0])
private fun color(id: String, label: String, default: Int, visible: (Values) -> Boolean = { true }) =
    ColorPick(id, label, PRINT, default, visible)

/** Another arrangement of the same random marks. */
private fun variation() = amount("seed", "Variation", 1, 50, 1)

val Halftone = print(
    "halftone", "Halftone", "halftone",
    amount("size", "Size", 3, 60, 42), amount("angle", "Angle", 0, 180, 15),
    pick("shape", "Shape", "Square", "Dot", "Line"),
    color("ink", "Ink", INK), color("paper", "Paper", 0xFFF4F1EA.toInt()),
)

val Risograph = print(
    "risograph", "Risograph", "risograph",
    pick("inks", "Inks", "Three", "Two"),
    color("ink1", "Ink 1", 0xFF00A6F2.toInt()), color("ink2", "Ink 2", 0xFFFF2068.toInt()),
    color("ink3", "Ink 3", 0xFFFFF01A.toInt()) { it.string("inks") == "Three" },
    amount("size", "Dot Size", 3, 30, 14), amount("misregister", "Misregister", 0, 20, 4), amount("grain", "Grain", 0, 100, 8),
    color("paper", "Paper", 0xFFFBF8F0.toInt()),
)

val CmykDrops = print(
    "halftonecmyk", "CMYK Drops", "cmyk",
    pick("dot", "Dot", "Ink", "Dots", "Sharp"),
    amount("size", "Size", 3, 40, 31), amount("gridNoise", "Grid Noise", 0, 100, 40),
    amount("softness", "Softness", 0, 100, 10) { it.string("dot") != "Sharp" }, amount("minDot", "Smallest Dot", 0, 100, 10),
    amount("gainC", "Cyan Amount", 0, 200, 100), amount("gainM", "Red Amount", 0, 200, 100),
    amount("gainY", "Yellow Amount", 0, 200, 15), amount("gainK", "Black Amount", 0, 200, 100),
    color("cyan", "Cyan", 0xFF0FA3EE.toInt()), color("magenta", "Red", 0xFFF0484C.toInt()),
    color("yellow", "Yellow", 0xFFFFD21F.toInt()), color("black", "Black", INK), color("paper", "Paper", 0xFFEDEBDB.toInt()),
)

val Stippling = print(
    "stippling", "Stippling", "stippling",
    amount("points", "Points (thousand)", 1, 60, 2), amount("size", "Dot Size", 1, 20, 19), amount("byTone", "Size by Tone", 0, 100, 50),
    pick("from", "Colour", "Photo", "Ink"), color("ink", "Ink", CREAM) { it.string("from") == "Ink" },
    color("paper", "Background", 0xFF14110C.toInt()), variation(),
)

val Pointillize = print(
    "pointillize", "Pointillize", "pointillize",
    amount("size", "Dot Size", 2, 40, 29), amount("jitter", "Jitter", 0, 100, 85), amount("boost", "Colour Boost", 0, 200, 120),
    color("paper", "Background", 0xFF000000.toInt()), variation(),
)

val Engraving = print(
    "engraving", "Engraving", "engraving",
    amount("size", "Spacing", 4, 40, 38), amount("depth", "Depth", 0, 100, 100), amount("angle", "Angle", 0, 180, 0),
    amount("wave", "Wave", 0, 100, 85), amount("waveLength", "Wave Length", 20, 300, 115) { it.int("wave") > 0 },
    color("ink", "Ink", INK), color("paper", "Paper", 0xFFEFE6D0.toInt()),
)

val Crosshatch = print(
    "crosshatch", "Crosshatch", "crosshatch",
    amount("size", "Spacing", 3, 24, 10), amount("layers", "Layers", 1, 4, 3), amount("width", "Width", 1, 6, 3),
    amount("angle", "Angle", 0, 180, 45), color("ink", "Ink", 0xFF4A5578.toInt()), color("paper", "Paper", 0xFFF4F2EE.toInt()),
)

val Mezzotint = print(
    "mezzotint", "Mezzotint", "mezzotint",
    amount("size", "Grain", 1, 6, 3), amount("dash", "Dash", 1, 20, 6), amount("density", "Density", 0, 100, 50),
    pick("from", "Colour", "Photo", "Paper"), color("ink", "Ink", 0xFF0A0908.toInt()),
    color("paper", "Paper", CREAM) { it.string("from") == "Paper" }, variation(),
)

val Sketch = print(
    "sketch", "Sketch", "sketch",
    amount("stroke", "Stroke", 2, 40, 24), amount("density", "Texture", 0, 100, 35), amount("edge", "Edge Weight", 0, 100, 100),
    color("pencil", "Pencil", 0xFF101010.toInt()), color("paper", "Paper", 0xFFF2F2F2.toInt()),
)

val Comic = print(
    "comic", "Comic", "comic",
    amount("levels", "Levels", 2, 8, 5), amount("outline", "Outline", 0, 10, 4), amount("threshold", "Edge Threshold", 0, 100, 22) { it.int("outline") > 0 },
    amount("dots", "Dot Shading", 0, 100, 0), amount("size", "Dot Size", 3, 16, 6) { it.int("dots") > 0 },
)

val Posterize = print(
    "posterize", "Posterize", "posterize",
    amount("levels", "Levels", 2, 12, 7), amount("smoothing", "Smoothing", 0, 100, 55), pick("mode", "Mode", "Per Channel", "Luminance"),
)

val Woodblock = print(
    "ukiyoe", "Woodblock", "woodblock",
    amount("levels", "Colours", 3, 12, 5), pick("palette", "Palette", "Warm", "Sea", "Photo"),
    amount("outline", "Outline", 0, 8, 3), amount("grain", "Wood Grain", 0, 100, 30), color("paper", "Paper", 0xFFF3E6C8.toInt()),
)

val Warhol = print(
    "warhol", "Warhol", "warhol",
    pick("grid", "Grid", "3 x 3", "2 x 2", "1 x 2"), amount("set", "Palette Set", 1, 8, 1), amount("tones", "Tones", 2, 4, 4),
    amount("gap", "Gap", 0, 20, 6), color("gapColour", "Gap Colour", 0xFFFFFFFF.toInt()) { it.int("gap") > 0 }, variation(),
)

val Blueprint = print(
    "blueprint", "Blueprint", "blueprint",
    pick("theme", "Theme", "Draft", "Line Drawing"), amount("line", "Line", 0, 100, 100), amount("grain", "Grain", 0, 100, 60),
    Toggle("grid", "Grid", PRINT, false), color("paper", "Blue", 0xFF0A1C78.toInt()),
)

val Cyanotype = print(
    "cyanotype", "Cyanotype", "cyanotype",
    amount("sun", "Sun Time", 0, 100, 50), amount("yellowing", "Yellowing", 0, 100, 25), amount("streaks", "Rinse Streaks", 0, 100, 0),
    amount("ragged", "Ragged Coat", 0, 100, 0), variation(),
)

val CrumpledPrint = print(
    "paperstock", "Crumpled Print", "crumpled",
    amount("crease", "Crease", 0, 100, 4), amount("light", "Light Angle", 0, 360, 135), amount("grain", "Grain", 0, 100, 50),
    amount("sink", "Ink Sink", 0, 100, 30), Toggle("torn", "Torn Edge", PRINT, false), variation(),
)

val PRINTS = listOf(
    Halftone, Risograph, CmykDrops, Stippling, Pointillize, Engraving, Crosshatch, Mezzotint,
    Sketch, Comic, Posterize, Woodblock, Warhol, Blueprint, Cyanotype, CrumpledPrint,
)
