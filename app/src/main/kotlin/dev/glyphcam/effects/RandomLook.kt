package dev.glyphcam.effects

import kotlin.math.roundToInt
import kotlin.random.Random

/** Left alone in random looks: they would only hide the style, or need the user's own choice. */
private val KEPT = setOf(
    "strength", "frameBlend", "opacity", "blend", "coverage", "backdrop", "backdropOpacity", "softness", "brightness", "x", "y",
    "chars", "invert", "dotGrid", "hideShadows",
)

/** A colour that is neither muddy nor grey: any hue, mostly strong, light or dark. */
private fun Random.color(): Int {
    val hue = nextFloat() * 6
    val strong = 0.45f + 0.5f * nextFloat()
    val light = if (nextInt(3) == 0) 0.15f + 0.2f * nextFloat() else 0.65f + 0.35f * nextFloat()
    fun part(n: Int): Int {
        val k = (n + hue) % 6
        return ((light - light * strong * maxOf(0f, minOf(k, 4 - k, 1f))) * 255).roundToInt().coerceIn(0, 255)
    }
    return (0xFF shl 24) or (part(5) shl 16) or (part(3) shl 8) or part(1)
}

/** Settings for [style] that differ from its own in about half the places, mostly not far from them. */
fun randomValues(style: Style, random: Random): Values = style.descriptor.settings.fold(style.descriptor.defaults()) { v, s ->
    if (s.id in KEPT || !s.visibleWhen(v)) return@fold v
    val change = random.nextInt(2) == 0
    when {
        s.id == "seed" -> v.with(s.id, random.nextInt((s as Slider).min, s.max + 1))
        !change -> v
        s is Slider -> {
            // The sum of two dice stays near the middle: far from the default is possible but rare.
            val reach = (random.nextFloat() + random.nextFloat() - 1) * 0.6f
            val toEnd = if (reach < 0) s.default - s.min else s.max - s.default
            v.with(s.id, (s.default + reach * toEnd).roundToInt())
        }
        s is Choice -> v.choose(s.id, s.options[random.nextInt(s.options.size)])
        s is Toggle -> v.with(s.id, random.nextBoolean())
        s is ColorPick -> v.with(s.id, random.color())
        else -> v
    }
}
