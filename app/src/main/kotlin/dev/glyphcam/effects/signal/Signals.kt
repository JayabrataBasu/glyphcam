package dev.glyphcam.effects.signal

import dev.glyphcam.effects.Choice
import dev.glyphcam.effects.ColorPick
import dev.glyphcam.effects.FrameStyle
import dev.glyphcam.effects.Setting
import dev.glyphcam.effects.Slider
import dev.glyphcam.effects.Toggle
import dev.glyphcam.effects.Values
import dev.glyphcam.effects.frameSettings

private const val SIGNAL = "Signal"

private fun signal(id: String, name: String, vararg own: Setting) =
    FrameStyle(id, name, "Glitch & Signal", "sig_$id", own.toList() + frameSettings())

private fun amount(id: String, label: String, min: Int, max: Int, default: Int, visible: (Values) -> Boolean = { true }) =
    Slider(id, label, SIGNAL, min, max, default, visible)

private fun pick(id: String, label: String, vararg options: String) = Choice(id, label, SIGNAL, options.toList(), options[0])
private fun variation() = amount("seed", "Variation", 1, 50, 1)

val CrtScreen = signal(
    "crt", "CRT Screen",
    pick("mask", "Phosphors", "Dots", "Stripes", "Shadow Mask", "None"),
    amount("size", "Phosphor Size", 3, 40, 17) { it.string("mask") != "None" },
    amount("curvature", "Curvature", 0, 100, 0), amount("scanline", "Scan Lines", 0, 100, 20), amount("glow", "Glow", 0, 100, 40),
    amount("vignette", "Vignette", 0, 100, 10),
)
val PixelSort = FrameStyle(
    "pixelsort", "Pixel Sort", "Glitch & Signal", "made",
    listOf(
        pick("direction", "Direction", "Horizontal", "Vertical"), pick("key", "Sort by", "Brightness", "Hue", "Saturation"),
        amount("low", "From", 0, 100, 25), amount("high", "To", 0, 100, 80), amount("run", "Longest Run", 10, 2000, 400),
        Toggle("reverse", "Reverse", SIGNAL, false),
    ) + frameSettings(),
    make = ::pixelSort,
)
val DigitalDistortion = signal(
    "glitch", "Digital Distortion",
    amount("slices", "Slices", 0, 100, 40), amount("size", "Slice Size", 2, 80, 20), amount("split", "RGB Split", 0, 40, 8),
    amount("bands", "Rainbow Bands", 0, 100, 70), amount("blocks", "Blocks", 0, 100, 30), amount("washed", "Washed Out", 0, 100, 50), amount("noise", "Noise", 0, 100, 20),
    amount("scanlines", "Scan Lines", 0, 100, 20), variation(),
)
val Datamosh = signal(
    "datamosh", "Datamosh",
    pick("colours", "Colours", "Heat", "Photo"),
    amount("size", "Block Size", 8, 160, 54), amount("affected", "Affected", 0, 100, 40), amount("smear", "Smear", 0, 100, 50),
    amount("direction", "Direction", 0, 360, 90), Toggle("flat", "Flat Blocks", SIGNAL, true), amount("grain", "Grain", 0, 100, 25), variation(),
)
val Lofi = signal(
    "lofi", "Lofi",
    amount("saturation", "Saturation", 0, 200, 125), amount("grain", "Grain", 0, 100, 40), amount("glow", "Glow", 0, 100, 80),
    amount("wobble", "Wobble", 0, 100, 10), amount("bleed", "Colour Bleed", 0, 20, 12), amount("faded", "Faded Blacks", 0, 100, 0),
)
val RgbSplit = signal("rgbsplit", "RGB Split", amount("offset", "Offset", 0, 60, 10), amount("angle", "Angle", 0, 360, 0), amount("lines", "Fine Lines", 0, 100, 25))
val Scanline = signal(
    "scanline", "Scanline",
    amount("spacing", "Spacing", 2, 40, 12), amount("darkness", "Darkness", 0, 100, 50), amount("shift", "Row Shift", 0, 20, 2),
    amount("glow", "Glow", 0, 100, 30),
)
val Thermal = signal(
    "thermal", "Thermal",
    pick("palette", "Palette", "Rainbow", "Ironbow", "White Hot", "Black Hot"), amount("low", "Low", 0, 100, 0), amount("high", "High", 0, 100, 100),
    amount("smoothing", "Smoothing", 0, 30, 4), amount("grain", "Grain", 0, 100, 15),
)

val SIGNALS: List<FrameStyle> = listOf(CrtScreen, PixelSort, DigitalDistortion, Datamosh, Lofi, RgbSplit, Scanline, Thermal)

val Forensics = FrameStyle(
    "forensics", "Forensics", "Glitch & Signal", "forensics",
    listOf(
        amount("hard", "Hardness", 0, 100, 60), amount("strips", "Strips", 0, 6, 2), amount("width", "Strip Width", 5, 60, 22),
        ColorPick("colour", "Strip Colour", SIGNAL, 0xFFFF5A1F.toInt()), amount("grain", "Grain", 0, 100, 40),
        Toggle("marks", "Marks", SIGNAL, true), variation(),
    ) + frameSettings(),
)
