package dev.glyphcam.effects.material

import dev.glyphcam.effects.FrameStyle
import dev.glyphcam.effects.Setting
import dev.glyphcam.effects.Tab
import dev.glyphcam.effects.frameSettings

private fun material(id: String, name: String, own: Tab.() -> List<Setting>) =
    FrameStyle(id, name, "Material & Texture", "mat_$id", Tab("Material").own() + frameSettings())

val Waves = material("waves", "Waves") {
    listOf(
        amount("amplitude", "Height", 0, 100, 15), amount("wavelength", "Wavelength", 10, 300, 70), amount("angle", "Angle", 0, 360, 25),
        amount("chop", "Choppiness", 0, 100, 40), amount("highlight", "Highlight", 0, 100, 22), variation(),
    )
}
val Chrome = material("chrome", "Chrome") {
    listOf(
        amount("bands", "Bands", 1, 20, 6), amount("smooth", "Smoothness", 0, 100, 60), amount("shine", "Shine", 0, 100, 20),
        color("dark", "Dark", 0xFF18203A), color("light", "Light", 0xFFC3CEE8), amount("keep", "Keep Colour", 0, 100, 0),
    )
}
val ThinFilm = material("thinfilm", "Thin-Film") {
    listOf(
        amount("thickness", "Thickness", 0, 100, 30), amount("bands", "Bands", 1, 10, 2), amount("flow", "Flow", 0, 100, 60),
        amount("glow", "Brightness of Darks", 0, 100, 35), amount("smooth", "Smoothness", 0, 100, 25), variation(),
    )
}
val Marble = material("marble", "Marble") {
    listOf(
        amount("size", "Swirl Size", 10, 300, 170), amount("turbulence", "Turbulence", 0, 100, 100), amount("vein", "Veins", 0, 100, 18),
        amount("lines", "Vein Lines", 1, 20, 6), color("tint", "Vein Colour", 0xFFFFFFFF), variation(),
    )
}
val MoltenMetal = material("molten", "Molten Metal") {
    listOf(
        pick("alloy", "Metal", "Lava", "Gold", "Copper", "Steel"), amount("heat", "Heat", 0, 100, 50), amount("flow", "Flow", 0, 100, 70),
        amount("size", "Flow Size", 10, 300, 90), amount("glow", "Glow", 0, 100, 40), amount("grain", "Grain", 0, 100, 30), variation(),
    )
}
val Crystallize = material("crystallize", "Crystallize") {
    listOf(amount("size", "Cell Size", 6, 200, 62), amount("jitter", "Jitter", 0, 100, 75), amount("edge", "Edge", 0, 10, 0), amount("facet", "Facets", 0, 100, 15), variation())
}
val Emboss = material("emboss", "Emboss") {
    listOf(
        amount("depth", "Depth", 0, 100, 50), amount("reach", "Width", 1, 12, 2), amount("angle", "Light Angle", 0, 360, 225),
        color("metal", "Metal", 0xFFC2C6D2), amount("keep", "Keep Colour", 0, 100, 0),
    )
}

/** The site's id is `oilpool`. */
val PetrolSheen = material("oilpool", "Petrol Sheen") {
    listOf(
        amount("scale", "Band Size", 0, 100, 50), amount("strength_", "Sheen", 0, 100, 22), amount("flat", "Even Parts", 0, 100, 50),
        amount("bright", "Bright Parts", 0, 100, 50), variation(),
    )
}

/** The site's id is `anodized`. */
val HeatTint = material("anodized", "Heat Tint") {
    listOf(
        pick("colours", "Colours", "Blue", "Temper"), amount("shift", "Shift", -100, 100, 0), amount("brush", "Brushed", 0, 100, 15),
        amount("angle", "Brush Angle", 0, 360, 0), amount("rings", "Torch Rings", 0, 10, 0), variation(),
    )
}
val OilPaint = material("oilpaint", "Oil Paint") {
    listOf(amount("brush", "Brush Size", 2, 20, 8), amount("sharp", "Sharpness", 0, 100, 60), amount("relief", "Relief", 0, 100, 5), amount("colour", "Extra Colour", 0, 100, 15))
}
val Watercolor = material("watercolor", "Watercolor") {
    listOf(
        amount("wash", "Wash", 0, 100, 75), amount("bleed", "Bleed", 0, 100, 20), amount("edge", "Edge Darkening", 0, 100, 15),
        amount("grain", "Paper Grain", 0, 100, 40), amount("paper", "White Paper", 0, 100, 0), variation(),
    )
}

val MATERIALS: List<FrameStyle> = listOf(Waves, OilPaint, Watercolor, Chrome, ThinFilm, Marble, MoltenMetal, Crystallize, Emboss, PetrolSheen, HeatTint)
