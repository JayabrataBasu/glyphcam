package dev.glyphcam.motion

import dev.glyphcam.cells.Marks
import dev.glyphcam.cells.Shape
import dev.glyphcam.cells.cellRandom
import dev.glyphcam.effects.Choice
import dev.glyphcam.effects.EffectDescriptor
import dev.glyphcam.effects.FrameStyle
import dev.glyphcam.effects.Picture
import dev.glyphcam.effects.Slider
import dev.glyphcam.effects.Values
import dev.glyphcam.effects.frameSettings
import dev.glyphcam.effects.post.ANIMATION
import dev.glyphcam.effects.post.DEPTH
import dev.glyphcam.ui.EditorState
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/** Times the usual speed, by the Speed setting. */
val SPEEDS = listOf(0.25f, 0.5f, 0.75f, 1f, 1.5f, 2f, 3f, 4f)

/** One round of an animation at the usual speed, in seconds. */
private const val ROUND = 3f

/** A look's movement, over and over: [rounds] of the animation and [sways] of the parallax fit into it exactly, so it has no seam. */
data class Loop(val seconds: Float, val rounds: Int, val sways: Int)

/** Null if nothing in the look moves. */
fun loopOf(state: EditorState): Loop? {
    val round = state.effects[ANIMATION.id]?.let { ROUND / SPEEDS[it.int("speed")] }
    val sway = state.effects[DEPTH.id]?.takeIf { state.flow == null && it.int("parallax") > 0 }?.let { 8f - 0.06f * it.int("parallaxSpeed") }
    val seconds = maxOf(round ?: 0f, sway ?: 0f)
    if (seconds == 0f) return null
    return Loop(seconds, round?.let { (seconds / it).roundToInt() } ?: 0, sway?.let { (seconds / it).roundToInt() } ?: 0)
}

/** How far a mark is there, 0..1, and how much light runs over it, 0..1. */
class Moved(val level: Float, val glint: Float)

/** An animation at one moment. The same sums are in `shaders/styles/motion.frag`. */
class Motion(values: Values, private val phase: Float) {
    private val shimmer = values.string("type") == "Shimmer"
    private val way = if (shimmer) ANIMATION.optionOf("direction", values) else ANIMATION.optionOf("preset", values)
    private val random = values.int("randomness") / 100f
    private val strength = values.int(if (shimmer) "glint" else "intensity") / 100f

    /** [x] and [y] are 0..1 across the picture, which is [tall] times as high as it is wide; [r] is the mark's own random number. */
    fun at(x: Float, y: Float, tall: Float, r: Float): Moved {
        val off = (r - 0.5f) * random
        if (shimmer) {
            val light = if (way == SCATTER) wave(phase + r * random).coerceAtLeast(0f).pow(24) else {
                val front = phase * (1 + 2 * ROOM) - ROOM
                (1 - abs(along(way, x, y) + 0.3f * off - front) / BAND).coerceAtLeast(0f).pow(2)
            }
            return Moved(1f, strength * light)
        }
        val there = when (way) {
            0 -> 0.5f + 0.5f * wave(phase - 1.2f * x - 0.6f * y + 0.5f * off)
            1 -> 0.5f + 0.5f * wave(phase + 2 * hypot(x - 0.5f, (y - 0.5f) * tall) / hypot(0.5f, 0.5f * tall) + 0.5f * off)
            2 -> 0.5f + 0.5f * wave(phase + 0.5f * off)
            else -> {
                // A front brings the marks, a second one takes them away.
                val place = (along(CASCADES[way - 3], x, y) + 0.35f * random * r) / (1 + 0.35f * random)
                passed(phase / 0.45f, place) * (1 - passed((phase - 0.55f) / 0.45f, place))
            }
        }
        return Moved(1 - strength * (1 - there), 0f)
    }

    private fun wave(turns: Float) = cos(2 * PI.toFloat() * turns)

    private fun passed(front: Float, place: Float): Float {
        val s = ((front * (1 + SOFT) - place) / SOFT).coerceIn(0f, 1f)
        return s * s * (3 - 2 * s)
    }

    private companion object {
        const val SCATTER = 8
        const val BAND = 0.18f
        const val ROOM = BAND + 0.15f
        const val SOFT = 0.08f

        /** The direction of each cascade, as its place in the list of shimmer directions. */
        val CASCADES = intArrayOf(0, 1, 2, 3, 4, 6)
    }
}

private fun EffectDescriptor.optionOf(id: String, values: Values) = (settings.first { it.id == id } as Choice).options.indexOf(values.string(id))

/** How far along a direction a place is, 0..1: right, left, down, up, down right, down left, up right, up left. */
internal fun along(way: Int, x: Float, y: Float): Float = when (way) {
    0 -> x
    1 -> 1 - x
    2 -> y
    3 -> 1 - y
    4 -> (x + y) / 2
    5 -> (1 - x + y) / 2
    6 -> (x + 1 - y) / 2
    else -> (2 - x - y) / 2
}

/** Moves the marks of a character or tile style. */
fun animate(marks: Marks, motion: Motion, tall: Float, seed: Int) {
    for (i in marks.shape.indices) {
        if (marks.shape[i] == Shape.NONE) continue
        val moved = motion.at((i % marks.cols + 0.5f) / marks.cols, (i / marks.cols + 0.5f) / marks.rows, tall, cellRandom(seed, i, 90))
        if (moved.level < 0.02f) {
            marks.shape[i] = Shape.NONE
            continue
        }
        marks.scale[i] *= moved.level * (1 + 0.25f * moved.glint)
        marks.color[i] = shaded(marks.color[i], 0.5f + 0.5f * moved.level, 0.85f * moved.glint)
    }
}

private fun shaded(argb: Int, light: Float, white: Float): Int {
    fun part(shift: Int): Int {
        val c = (argb shr shift and 0xFF) * light
        return (c + (255 - c) * white).roundToInt().coerceIn(0, 255) shl shift
    }
    return (argb and (0xFF shl 24)) or part(16) or part(8) or part(0)
}

/** Where the viewer has moved to at [turn] (0..1) of a parallax round: sideways and a little up and down, each -1..1. */
fun sway(turn: Float): Pair<Float, Float> = (2 * PI.toFloat() * turn).let { sin(it) to 0.4f * cos(it) }

private const val STEPS = 10_000

/** Lays a finished style over the photo and moves it: where the style is not there, the photo shows. */
fun movedStyle(styled: Picture) = FrameStyle(
    "motion", "Motion", "Motion", "motion", ANIMATION.settings + Slider("phase", "Phase", "Motion", 0, STEPS, 0) + frameSettings(), steady = true,
) { _, _, _ -> styled }

fun movedValues(style: FrameStyle, animation: Values, phase: Float): Values =
    ANIMATION.settings.fold(style.descriptor.defaults()) { v, s -> v.with(s.id, animation.get(s.id)) }.with("phase", (phase * STEPS).roundToInt().coerceIn(0, STEPS))
