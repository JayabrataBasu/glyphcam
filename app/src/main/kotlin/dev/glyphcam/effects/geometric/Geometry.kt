package dev.glyphcam.effects.geometric

import dev.glyphcam.effects.FrameStyle
import dev.glyphcam.effects.Picture
import dev.glyphcam.effects.Setting
import dev.glyphcam.effects.Tab
import dev.glyphcam.effects.Values
import dev.glyphcam.effects.frameSettings

private fun geometric(id: String, name: String, shader: String = "geo_$id", make: ((Picture, Values, Int) -> Picture)? = null, contrast: Int = 13, own: Tab.() -> List<Setting>) =
    FrameStyle(id, name, "Geometric", shader, Tab("Geometry").own() + frameSettings(contrast), make = make)

val LowPoly = geometric("lowpoly", "Low Poly", "made", ::lowPoly, contrast = 35) {
    listOf(
        amount("points", "Points", 100, 5000, 1300), amount("bias", "Follow Outlines", 0, 100, 45), amount("wire", "Line Width", 0, 5, 1),
        amount("wireStrength", "Line Strength", 0, 100, 18), color("wireColor", "Line Color", 0xFFFFFFFF), variation(),
    )
}

val Droste = geometric("droste", "Droste") {
    listOf(
        *centre(), pick("way", "Nesting", "Rings", "Spiral"), amount("radius", "First Ring", 5, 100, 49), amount("zoom", "Shrink", 2, 10, 3),
        amount("twist", "Turn per Ring", -180, 180, 0), amount("swirl", "Swirl", -180, 180, 40),
    )
}
val Truchet = geometric("truchet", "Truchet") {
    listOf(
        amount("tile", "Tile", 10, 160, 31), amount("width", "Line Width", 5, 100, 20), amount("byTone", "Width by Tone", 0, 100, 20),
        pick("ink", "Ink", "Photo", "One Color"), color("inkColor", "Ink Color", 0xFFF2EFE6) { it.string("ink") == "One Color" },
        color("paper", "Background", 0xFF05070C), amount("photo", "Photo Behind", 0, 100, 15), variation(),
    )
}
val IsoExtrude = geometric("isoextrude", "Iso Extrude") {
    listOf(
        amount("cell", "Cell Size", 8, 120, 26), amount("height", "Height", 0, 100, 30), amount("base", "Board Thickness", 0, 200, 6),
        pick("up", "Raise", "Bright Parts", "Dark Parts"), amount("angle", "View Angle", 0, 360, 315), amount("tilt", "Tilt", 15, 85, 35),
        amount("zoom", "Zoom", 30, 200, 75), amount("shade", "Side Shade", 0, 100, 60), amount("gap", "Grid Lines", 0, 10, 2),
        color("paper", "Background", 0xFF0D0E14),
    )
}
val FlowField = geometric("flowfield", "Flow Field", "made", ::flowField) {
    listOf(
        amount("lines", "Strokes", 500, 20000, 1800), amount("length", "Length", 5, 100, 60), amount("width", "Width", 2, 60, 24),
        amount("follow", "Follow Outlines", 0, 100, 70), amount("angle", "Angle", 0, 180, 90), amount("turbulence", "Turbulence", 0, 100, 30),
        amount("bristles", "Bristles", 0, 100, 70), amount("relief", "Relief", 0, 100, 25), variation(),
    )
}
val Topography = geometric("topography", "Topography") {
    listOf(
        amount("levels", "Levels", 3, 40, 12), amount("smooth", "Smoothing", 0, 100, 8), amount("width", "Line Width", 1, 8, 2),
        amount("fifth", "Bold Every", 0, 10, 0), pick("ink", "Ink", "One Color", "Photo"),
        color("inkColor", "Ink Color", 0xFFFFDC3C) { it.string("ink") == "One Color" }, color("paper", "Background", 0xFF0A0906),
        amount("photo", "Photo Behind", 0, 100, 0), amount("glow", "Glow", 0, 100, 0),
    )
}
val NeonGrid = geometric("neongrid", "Neon Grid") {
    listOf(
        amount("spacing", "Spacing", 12, 120, 40), amount("move", "Displacement", 0, 100, 50), amount("gap", "Gap", 0, 70, 28),
        amount("glow", "Glow", 0, 100, 60), amount("from", "Light From", 0, 100, 25), pick("ink", "Light", "One Color", "Photo"),
        color("inkColor", "Light Color", 0xFF19D3DA) { it.string("ink") == "One Color" }, color("paper", "Background", 0xFF020508),
    )
}

val Forms = geometric("forms", "Forms") {
    listOf(
        amount("cell", "Cell Size", 12, 150, 41), pick("form", "Form", "Star", "Flower", "Ring", "Triangle", "Square", "Cross", "Mixed"),
        amount("size", "Form Size", 20, 200, 100), amount("byTone", "Size by Tone", 0, 100, 100), amount("turn", "Random Turn", 0, 100, 0),
        color("paper", "Background", 0xFF050606), amount("photo", "Photo Behind", 0, 100, 0),
        variation { it.string("form") == "Mixed" || it.int("turn") > 0 },
    )
}
val Specimen = geometric("specimen", "Specimen") {
    listOf(
        amount("boxes", "Boxes", 1, 24, 7), amount("size", "Box Size", 5, 40, 15), amount("width", "Line Width", 1, 20, 9), amount("round", "Roundness", 0, 100, 25),
        switch("labels", "Labels", true), switch("joined", "Joined", false), color("inkColor", "Line Color", 0xFFA8E063), amount("warm", "Warmth", 0, 100, 30), variation(),
    )
}
val Lattice = geometric("lattice", "Lattice") {
    listOf(
        amount("spacing", "Spacing", 16, 160, 60), amount("from", "Light From", 0, 100, 63), amount("width", "Line Width", 1, 10, 2),
        amount("glow", "Glow", 0, 100, 35), amount("dim", "Dim Photo", 0, 100, 10), amount("smear", "Smear", 0, 100, 0),
        color("inkColor", "Line Color", 0xFFFFFFFF), amount("ownColor", "Colour from Photo", 0, 100, 30),
    )
}
val Schematic = geometric("schematic", "Schematic") {
    listOf(
        amount("cell", "Distance", 40, 300, 62), amount("node", "Part Size", 2, 30, 3), pick("lines", "Lines", "Web", "Wiring"), amount("soft", "Soften Photo", 0, 100, 30), amount("links", "Connections", 0, 100, 60), amount("width", "Line Width", 1, 8, 1),
        switch("labels", "Labels", false) { it.string("lines") == "Wiring" }, amount("ownColor", "Colour from Photo", 0, 100, 75), color("inkColor", "Line Color", 0xFFFFFFFF), amount("dim", "Dim Photo", 0, 100, 0), variation(),
    )
}

val GEOMETRY: List<FrameStyle> = listOf(LowPoly, Droste, Truchet, IsoExtrude, FlowField, Topography, NeonGrid, Lattice, Forms, Specimen, Schematic)
