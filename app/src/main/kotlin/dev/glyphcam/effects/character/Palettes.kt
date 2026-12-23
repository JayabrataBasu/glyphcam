package dev.glyphcam.effects.character

import kotlin.math.roundToInt

/** Colours the marks with the photo itself. */
const val SOURCE = "Source"

/** Our own palettes, dark to light. */
private val STOPS: Map<String, IntArray> = linkedMapOf(
    "Ocean" to intArrayOf(0x06283D, 0x1363DF, 0x47B5FF, 0xDFF6FF),
    "Ember" to intArrayOf(0x2B0A06, 0x9C2A0C, 0xF26B1D, 0xFFD38A),
    "Teal" to intArrayOf(0x0B1F1E, 0x1E5B57, 0x4FA39A, 0xD7F2EE),
    "Amber" to intArrayOf(0x201200, 0x7A4A00, 0xFFB000, 0xFFE7B0),
    "Matrix" to intArrayOf(0x001B06, 0x006B1F, 0x00C83C, 0xC9FFD6),
    "Mono" to intArrayOf(0x111111, 0x555555, 0xAAAAAA, 0xF5F5F5),
)

val PALETTES: List<String> = listOf(SOURCE) + STOPS.keys

/** The palette's colour for brightness [l] in 0..1, or [source] for "Source", with its hue turned. */
fun paletteColor(name: String, l: Float, source: Int, hueDegrees: Int): Int {
    val stops = STOPS[name] ?: return turnHue(source or OPAQUE, hueDegrees)
    val at = l.coerceIn(0f, 1f) * (stops.size - 1)
    val i = at.toInt().coerceAtMost(stops.size - 2)
    return turnHue(mix(stops[i], stops[i + 1], at - i), hueDegrees)
}

private const val OPAQUE = 0xFF shl 24

/** Blends two colours; [t] is the share of [b]. */
fun mix(a: Int, b: Int, t: Float): Int {
    fun channel(shift: Int): Int {
        val from = a shr shift and 0xFF
        return (from + ((b shr shift and 0xFF) - from) * t).roundToInt() shl shift
    }
    return OPAQUE or channel(16) or channel(8) or channel(0)
}

/** Turns the hue and keeps how light and how strong the colour is (HSV). */
private fun turnHue(color: Int, degrees: Int): Int {
    if (degrees == 0) return color
    val r = color shr 16 and 0xFF
    val g = color shr 8 and 0xFF
    val b = color and 0xFF
    val high = maxOf(r, g, b)
    val spread = high - minOf(r, g, b)
    if (spread == 0) return color
    val sector = when (high) {
        r -> (g - b).toFloat() / spread
        g -> (b - r).toFloat() / spread + 2
        else -> (r - g).toFloat() / spread + 4
    }
    val hue = (sector + degrees / 60f).mod(6f)
    fun channel(offset: Int): Int {
        val k = (offset + hue).mod(6f)
        return (high - spread * minOf(k, 4 - k, 1f).coerceAtLeast(0f)).roundToInt()
    }
    return OPAQUE or (channel(5) shl 16) or (channel(3) shl 8) or channel(1)
}
