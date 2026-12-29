package dev.glyphcam.effects.tiles

import dev.glyphcam.cells.CellGrid
import dev.glyphcam.cells.CellTones
import dev.glyphcam.cells.HexLayout
import dev.glyphcam.cells.Led
import dev.glyphcam.cells.Marks
import dev.glyphcam.cells.RectLayout
import dev.glyphcam.cells.Shape
import dev.glyphcam.cells.Cube
import dev.glyphcam.cells.cellRandom
import dev.glyphcam.cells.tone
import dev.glyphcam.effects.Choice
import dev.glyphcam.effects.ColorPick
import dev.glyphcam.effects.EffectDescriptor
import dev.glyphcam.effects.Setting
import dev.glyphcam.effects.Slider
import dev.glyphcam.effects.CellStyle
import dev.glyphcam.effects.Toggle
import dev.glyphcam.effects.Values
import dev.glyphcam.effects.character.BLACK
import dev.glyphcam.effects.character.BLURRED
import dev.glyphcam.effects.character.NARROW
import dev.glyphcam.effects.character.cellSettings
import kotlin.math.roundToInt
import kotlin.math.sqrt

private const val TILES = "Tiles"
private const val DODGE = "Color Dodge"

private fun tileSettings(
    sizeLabel: String, min: Int, max: Int, size: Int, blend: String = "Normal", own: List<Setting> = emptyList(), contrast: Int = 70, backdrop: String = BLACK,
) = cellSettings(sizeLabel, own, randomize = false, hideShadows = null, size = size, sizes = min..max, blend = blend, group = TILES, contrast = contrast, backdrop = backdrop)

/** Tiles have no ramp to turn round, so Invert Mapping turns their colours over. */
private fun CellTones.tileColor(i: Int, values: Values) = if (values.bool("invert")) color[i] xor 0xFFFFFF else color[i]

/** Brightness 0..1 of a cell after every Intensity setting, for styles that draw in one colour. */
private fun CellTones.level(i: Int, values: Values) = adjust(light[i]).let { if (values.bool("invert")) 1 - it else it }

/** One tile per cell. */
abstract class TileStyle(id: String, name: String, settings: List<Setting>, category: String = "Pixel & Blocks") : CellStyle {
    override val cellAspect: Float get() = 1f
    override val descriptor = EffectDescriptor(id, name, category, settings)

    override fun plan(grid: CellGrid, values: Values, seed: Int): Marks {
        val tones = tone(grid, values, hide = 0f)
        val marks = Marks(grid.cols, grid.rows)
        for (i in tones.visible.indices) if (tones.visible[i]) fill(marks, i, tones, values, seed)
        finish(marks, values)
        return marks
    }

    protected abstract fun fill(marks: Marks, i: Int, tones: CellTones, values: Values, seed: Int)
    protected open fun finish(marks: Marks, values: Values) = Unit
}

/** Flat pixels with a hair of the backdrop between them. */
object PixelArt : TileStyle("pixel", "Pixel Art", tileSettings("Pixel Size", 3, 80, 11, DODGE, backdrop = BLURRED)) {
    override val cellAspect get() = NARROW
    override fun fill(marks: Marks, i: Int, tones: CellTones, values: Values, seed: Int) {
        marks.shape[i] = Shape.SQUARE
        marks.scale[i] = 0.93f
        marks.color[i] = tones.tileColor(i, values)
    }
}

/** Glazed tiles with a thin joint. */
object Mosaic : TileStyle(
    "mosaic", "Mosaic",
    tileSettings("Block Size", 3, 80, 11, own = listOf(Choice("tileShape", "Tile Shape", TILES, listOf("Narrow", "Square", "Wide", "Tall"), "Narrow")), backdrop = BLURRED),
) {
    override fun aspect(values: Values) = when (values.string("tileShape")) { "Wide" -> 2f; "Tall" -> 0.5f; "Square" -> 1f; else -> NARROW }

    override fun fill(marks: Marks, i: Int, tones: CellTones, values: Values, seed: Int) {
        marks.shape[i] = Shape.TILE
        marks.color[i] = tones.tileColor(i, values)
    }
}

/** Bricks with one round stud, seen from above. */
object Lego : TileStyle("lego", "LEGO", tileSettings("Block Size", 5, 80, 11, DODGE, backdrop = BLURRED)) {
    override val cellAspect get() = NARROW
    override fun fill(marks: Marks, i: Int, tones: CellTones, values: Values, seed: Int) {
        marks.shape[i] = Shape.STUD
        marks.color[i] = tones.tileColor(i, values)
    }
}

/** The small mirrors of a disco ball. The less uniform, the more each one catches a light of its own. */
object Disco : TileStyle(
    "disco", "Disco",
    tileSettings("Tile Size", 3, 80, 11, DODGE, listOf(Slider("uniformity", "Uniformity", TILES, 0, 100, 80)), backdrop = BLURRED),
    "Light & Colour",
) {
    override val cellAspect get() = NARROW
    override fun fill(marks: Marks, i: Int, tones: CellTones, values: Values, seed: Int) {
        val vary = 1 - values.int("uniformity") / 100f
        val light = 1 + vary * 1.8f * (cellRandom(seed, i) - 0.5f)
        val c = tones.tileColor(i, values)
        fun part(shift: Int) = ((c shr shift and 0xFF) * light).roundToInt().coerceIn(0, 255) shl shift
        marks.shape[i] = Shape.MIRROR
        marks.color[i] = (0xFF shl 24) or part(16) or part(8) or part(0)
        // Which way the mirror leans, as two numbers around 128.
        fun lean(stream: Int) = (128 + 127 * vary * (2 * cellRandom(seed, i, stream) - 1)).roundToInt()
        marks.ink[i] = (0xFF shl 24) or (lean(1) shl 16) or (lean(2) shl 8)
    }
}

/** Flat hexagons, touching or with grout between them. */
object HexMosaic : TileStyle(
    "hexmosaic", "Hex Mosaic",
    tileSettings(
        "Tile Size", 3, 80, 62, contrast = 13, own = listOf(
            Choice("orientation", "Orientation", TILES, listOf("Pointy", "Flat"), "Pointy"),
            Slider("grout", "Grout", TILES, 0, 10, 0),
            ColorPick("groutColour", "Grout Colour", TILES, 0xFF1B1A17.toInt()) { it.int("grout") > 0 },
        ),
    ),
) {
    override fun layout(values: Values) = HexLayout(values.string("orientation") == "Flat")

    override fun fill(marks: Marks, i: Int, tones: CellTones, values: Values, seed: Int) {
        marks.shape[i] = Shape.HEX
        marks.scale[i] = 1 - 0.04f * values.int("grout")
        marks.color[i] = tones.tileColor(i, values)
        marks.ink[i] = values.color("groutColour")
    }
}

/** Ink dots on paper, set in a honeycomb. They grow with darkness until they fill their hexagon. */
object Honeycomb : TileStyle(
    "hexhalftone", "Honeycomb Screen",
    tileSettings(
        "Scale", 3, 40, 29, contrast = 13, own = listOf(
            Choice("inkFrom", "Colour", TILES, listOf("Ink", "Photo"), "Ink"),
            ColorPick("inkColour", "Ink Colour", TILES, 0xFF1B1A17.toInt()) { it.string("inkFrom") == "Ink" },
            ColorPick("paperColour", "Paper Colour", TILES, 0xFFCDC4B2.toInt()),
        ),
    ),
    "Print & Paper",
) {
    override fun layout(values: Values) = HexLayout(flatTop = false)

    override fun fill(marks: Marks, i: Int, tones: CellTones, values: Values, seed: Int) {
        marks.shape[i] = Shape.HEXDOT
        marks.scale[i] = sqrt(1 - tones.level(i, values))
        marks.color[i] = if (values.string("inkFrom") == "Ink") values.color("inkColour") else tones.tileColor(i, values)
        marks.ink[i] = values.color("paperColour")
    }
}

/** A board of lamps. */
object LedMatrix : TileStyle(
    "ledmatrix", "LED Matrix",
    tileSettings(
        "Scale", 4, 40, 10, contrast = 13, own = listOf(
            Choice("lamp", "Type", TILES, listOf("Round", "SMD", "RGB Stripe", "Marquee"), "Round"),
            Slider("glow", "Glow", TILES, 0, 100, 30),
            Choice("ledColour", "Colour", TILES, listOf("Solid", "Photo"), "Solid"),
            ColorPick("tint", "Tint", TILES, 0xFFFF9430.toInt()) { it.string("ledColour") == "Solid" },
            Slider("unlit", "Unlit LEDs", TILES, 0, 100, 4),
        ),
    ),
) {
    override fun fill(marks: Marks, i: Int, tones: CellTones, values: Values, seed: Int) {
        marks.shape[i] = Shape.LED
        marks.scale[i] = tones.level(i, values)
        marks.color[i] = if (values.string("ledColour") == "Solid") values.color("tint") else glowing(tones.tileColor(i, values))
    }

    /** The colour at full brightness, since how bright a lamp shines is its level. Near black there is no colour left: white. */
    private fun glowing(color: Int): Int {
        val r = color shr 16 and 0xFF
        val g = color shr 8 and 0xFF
        val b = color and 0xFF
        val most = maxOf(r, g, b)
        val tinted = minOf(1f, most / 40f)
        fun part(v: Int) = if (most == 0) 255 else (255 * (1 - tinted + tinted * v / most)).roundToInt()
        return (0xFF shl 24) or (part(r) shl 16) or (part(g) shl 8) or part(b)
    }

    override fun finish(marks: Marks, values: Values) {
        val lamp = (descriptor.settings.first { it.id == "lamp" } as Choice).options.indexOf(values.string("lamp"))
        marks.led = Led(lamp, values.int("glow") / 100f, values.int("unlit") / 100f)
    }
}

/** Cubes seen from a corner. */
object Voxel : TileStyle(
    "3d", "Voxel",
    tileSettings(
        "Cell Size", 4, 60, 12, DODGE, listOf(
            Slider("spacingX", "H. Spacing", TILES, 60, 200, 100),
            Slider("spacingY", "V. Spacing", TILES, 60, 200, 100),
            Slider("topShade", "Top Shade", TILES, 50, 200, 135),
            Slider("lightSide", "Light Side", TILES, 30, 150, 100),
            Slider("darkSide", "Dark Side", TILES, 20, 150, 55),
            Slider("outline", "Outline", TILES, 0, 50, 0),
            Toggle("flipLight", "Flip Light", TILES, false),
        ), backdrop = BLURRED,
    ),
) {
    override fun layout(values: Values) =
        HexLayout(flatTop = false, values.int("spacingX") / 100f, values.int("spacingY") / 100f)

    override fun fill(marks: Marks, i: Int, tones: CellTones, values: Values, seed: Int) {
        marks.shape[i] = Shape.CUBE
        marks.color[i] = tones.tileColor(i, values)
    }

    override fun finish(marks: Marks, values: Values) {
        val light = values.int("lightSide") / 100f
        val dark = values.int("darkSide") / 100f
        val flip = values.bool("flipLight")
        marks.cube = Cube(values.int("topShade") / 100f, if (flip) dark else light, if (flip) light else dark, values.int("outline") / 100f)
    }
}
