package dev.glyphcam.effects.glass

import dev.glyphcam.effects.FrameStyle
import dev.glyphcam.effects.Setting
import dev.glyphcam.effects.Tab
import dev.glyphcam.effects.frameSettings

private fun glass(id: String, name: String, own: Tab.() -> List<Setting>) =
    FrameStyle(id, name, "Glass", id, Tab("Glass").own() + frameSettings())

val FrostedGlass = glass("frostedglass", "Frosted Glass") {
    listOf(amount("scatter", "Scatter", 0, 60, 12), amount("size", "Grain Size", 1, 20, 3), amount("softness", "Softness", 0, 30, 6))
}

/** The site's id is `stainedglass`. */
val TintedGlass = glass("stainedglass", "Tinted Glass") {
    listOf(
        amount("size", "Pane Size", 10, 200, 62), amount("lead", "Lead", 0, 20, 9), amount("tint", "Tint", 0, 100, 50),
        amount("light", "Light", 0, 100, 30), variation(),
    )
}
val Shatter = glass("shatter", "Shatter") {
    listOf(
        amount("shards", "Shards", 5, 300, 90), amount("displacement", "Displacement", 0, 100, 25), amount("edge", "Edge", 0, 8, 2),
        amount("cracks", "Cracks", 0, 100, 50), *centre(), variation(),
    )
}
val Vitrine = glass("vitrine", "Vitrine") {
    listOf(
        amount("size", "Pane Size", 20, 300, 135), amount("bevel", "Bevel", 0, 100, 40), amount("refraction", "Refraction", 0, 100, 40),
        amount("line", "Line", 0, 16, 5), amount("shine", "Shine", 0, 100, 50),
    )
}
val GlassOrb = glass("glassorb", "Glass Orb") {
    listOf(
        amount("radius", "Radius", 10, 100, 42), amount("refraction", "Refraction", 0, 100, 60), amount("rim", "Rim Light", 0, 100, 60),
        amount("dispersion", "Dispersion", 0, 100, 30), amount("background", "Blur Behind", 0, 100, 0), *centre(),
    )
}


/** Hammered, Ice Crackle and Seedy Bubbles. */
private val IRREGULAR = setOf(2, 6, 8)

/** Glass with a moulded surface. [kind] is its place in `thickness` of `relief.frag`. */
private fun relief(id: String, name: String, kind: Int, scale: Int, refraction: Int, dispersion: Int = 30, frost: Int = 0, highlight: Int = 40) =
    FrameStyle(id, name, "Glass", "relief", with(Tab("Glass")) {
        listOfNotNull(
            amount("scale", "Size", 5, 200, scale), amount("refraction", "Refraction", 0, 100, refraction), amount("dispersion", "Dispersion", 0, 100, dispersion),
            amount("frost", "Frost", 0, 100, frost), amount("highlight", "Highlight", 0, 100, highlight), amount("angle", "Angle", 0, 360, 0),
            // The others are regular: there is nothing to vary.
            variation().takeIf { kind in IRREGULAR },
        )
    } + frameSettings(), kind = kind)

val FlutedGlass = relief("flutedglass", "Fluted Glass", 0, scale = 30, refraction = 60, dispersion = 10)

val GLASSES: List<FrameStyle> = listOf(FrostedGlass, TintedGlass, Shatter, Vitrine, GlassOrb, FlutedGlass)

/** Moulded glass: one shader, told apart by a number. The site gives them all the id `liquidglass`. */
val MOULDED_GLASSES: List<FrameStyle> = listOf(
    relief("crossreeded", "Cross Reeded", 1, scale = 32, refraction = 60, dispersion = 50),
    relief("hammered", "Hammered", 2, scale = 30, refraction = 50),
    relief("diamondglass", "Diamond Glass", 3, scale = 44, refraction = 70, dispersion = 80, highlight = 18),
    relief("hexagonglass", "Hexagon", 4, scale = 36, refraction = 50, dispersion = 50),
    relief("rippleglass", "Ripple", 5, scale = 56, refraction = 55, dispersion = 40),
    relief("icecrackle", "Ice Crackle", 6, scale = 62, refraction = 50, dispersion = 60),
    relief("chevronprism", "Chevron Prism", 7, scale = 60, refraction = 50, dispersion = 40, highlight = 20),
    relief("seedybubbles", "Seedy Bubbles", 8, scale = 46, refraction = 60),
    relief("glasspixel", "Glass Pixel", 9, scale = 44, refraction = 50),
    relief("jello", "Jello", 10, scale = 42, refraction = 70, dispersion = 90),
)
