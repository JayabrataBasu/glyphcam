package dev.glyphcam.effects.glass

import dev.glyphcam.effects.FrameStyle
import dev.glyphcam.effects.Setting
import dev.glyphcam.effects.Tab
import dev.glyphcam.effects.frameSettings

private fun glass(id: String, name: String, contrast: Int = 13, own: Tab.() -> List<Setting>) =
    FrameStyle(id, name, "Glass", id, Tab("Glass").own() + frameSettings(contrast))

val FrostedGlass = glass("frostedglass", "Frosted Glass") {
    listOf(amount("scatter", "Scatter", 0, 60, 9), amount("size", "Grain Size", 1, 20, 2), amount("softness", "Softness", 0, 30, 14))
}

/** The site's id is `stainedglass`. */
val TintedGlass = glass("stainedglass", "Tinted Glass", contrast = 28) {
    listOf(
        amount("size", "Pane Size", 10, 200, 62), amount("lead", "Lead", 0, 20, 9), amount("tint", "Tint", 0, 100, 50),
        amount("light", "Light", 0, 100, 5), variation(),
    )
}
val Shatter = glass("shatter", "Shatter") {
    listOf(
        amount("shards", "Shards", 5, 300, 200), amount("displacement", "Displacement", 0, 100, 40), amount("edge", "Edge", 0, 8, 2),
        amount("cracks", "Cracks", 0, 100, 90), *centre(), variation(),
    )
}
val Vitrine = glass("vitrine", "Vitrine") {
    listOf(
        amount("size", "Pane Size", 20, 300, 90), amount("bevel", "Bevel", 0, 100, 40), amount("refraction", "Refraction", 0, 100, 40),
        amount("line", "Line", 0, 16, 3), amount("shine", "Shine", 0, 100, 70),
    )
}
val GlassOrb = glass("glassorb", "Glass Orb") {
    listOf(
        amount("radius", "Radius", 10, 100, 42), amount("refraction", "Refraction", 0, 100, 100), amount("rim", "Rim Light", 0, 100, 60),
        amount("dispersion", "Dispersion", 0, 100, 80), amount("background", "Blur Behind", 0, 100, 0), *centre(),
    )
}


/** Hammered, Ice Crackle and Seedy Bubbles. */
private val IRREGULAR = setOf(2, 6, 8)

/** Glass with a moulded surface. [kind] is its place in `thickness` of `relief.frag`. */
private fun relief(id: String, name: String, kind: Int, scale: Int, refraction: Int, dispersion: Int = 90, frost: Int = 0, highlight: Int = 12, texture: Int = 30, angle: Int = 0) =
    FrameStyle(id, name, "Glass", "relief", with(Tab("Glass")) {
        listOfNotNull(
            amount("scale", "Size", 5, 200, scale), amount("refraction", "Refraction", 0, 100, refraction), amount("dispersion", "Dispersion", 0, 100, dispersion),
            amount("frost", "Frost", 0, 100, frost), amount("highlight", "Highlight", 0, 100, highlight), amount("texture", "Uneven Surface", 0, 100, texture), amount("angle", "Angle", 0, 360, angle),
            // The others are regular: there is nothing to vary.
            variation().takeIf { kind in IRREGULAR },
        )
    } + frameSettings(), kind = kind)

val FlutedGlass = relief("flutedglass", "Fluted Glass", 0, scale = 16, refraction = 60, dispersion = 10, highlight = 15, texture = 5)

val GLASSES: List<FrameStyle> = listOf(FrostedGlass, TintedGlass, Shatter, Vitrine, GlassOrb, FlutedGlass)

/** Moulded glass: one shader, told apart by a number. The site gives them all the id `liquidglass`. */
val MOULDED_GLASSES: List<FrameStyle> = listOf(
    relief("crossreeded", "Cross Reeded", 1, scale = 22, refraction = 48),
    relief("hammered", "Hammered", 2, scale = 34, refraction = 60),
    relief("diamondglass", "Diamond Glass", 3, scale = 32, refraction = 70, dispersion = 100, highlight = 8),
    relief("hexagonglass", "Hexagon", 4, scale = 27, refraction = 75, dispersion = 100, texture = 10),
    relief("rippleglass", "Ripple", 5, scale = 31, refraction = 85, dispersion = 100, highlight = 15),
    relief("icecrackle", "Ice Crackle", 6, scale = 32, refraction = 85, dispersion = 100, highlight = 15),
    relief("chevronprism", "Chevron Prism", 7, scale = 50, refraction = 70, dispersion = 100, highlight = 2, texture = 0, angle = 90),
    relief("seedybubbles", "Seedy Bubbles", 8, scale = 24, refraction = 60, dispersion = 40, highlight = 85, texture = 45),
    relief("glasspixel", "Glass Pixel", 9, scale = 32, refraction = 40, dispersion = 40, highlight = 15, texture = 0),
    relief("jello", "Jello", 10, scale = 27, refraction = 90, dispersion = 100, highlight = 15),
)
