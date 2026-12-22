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

val GLASSES: List<FrameStyle> = listOf(FrostedGlass, TintedGlass, Shatter, Vitrine, GlassOrb)
