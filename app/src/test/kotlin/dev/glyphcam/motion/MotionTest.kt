package dev.glyphcam.motion

import dev.glyphcam.cells.Marks
import dev.glyphcam.cells.Shape
import dev.glyphcam.effects.Choice
import dev.glyphcam.effects.Registry
import dev.glyphcam.effects.Values
import dev.glyphcam.effects.post.ANIMATION
import dev.glyphcam.effects.post.DEPTH
import dev.glyphcam.ui.EditorState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionTest {
    private val signature = ANIMATION.defaults()
    private val shimmer = signature.with("type", "Shimmer")
    private fun options(id: String) = (ANIMATION.settings.first { it.id == id } as Choice).options
    private val all = options("preset").map { signature.with("preset", it) } + options("direction").map { shimmer.with("direction", it) }
    private val places = (0..200).map { Triple((it * 37 % 101) / 100f, (it * 53 % 97) / 96f, (it * 71 % 89) / 89f) }

    @Test fun everyAnimationEndsWhereItBegan() {
        for (v in all) for ((x, y, r) in places) {
            val a = Motion(v, 0f).at(x, y, 1.33f, r)
            val b = Motion(v, 1f).at(x, y, 1.33f, r)
            assertEquals("$v", a.level, b.level, 1e-3f)
            assertEquals("$v", a.glint, b.glint, 1e-3f)
        }
    }

    @Test fun everyAnimationMovesAndStaysInRange() {
        for (v in all) {
            val seen = (0..20).map { t -> places.map { (x, y, r) -> Motion(v, t / 20f).at(x, y, 1.33f, r).let { it.level to it.glint } } }
            assertTrue("$v", seen.flatten().all { (l, g) -> l in 0f..1f && g in 0f..1f })
            assertTrue("$v stands still", places.indices.count { i -> seen.maxOf { it[i].first } - seen.minOf { it[i].first } > 0.3f || seen.maxOf { it[i].second } > 0.3f } > places.size * 0.9)
        }
    }

    @Test fun withoutStrengthNothingChanges() {
        for (v in all) for ((x, y, r) in places) {
            val still = Motion(v.with("intensity", 0).with("glint", 0), 0.3f).at(x, y, 1f, r)
            assertEquals(1f, still.level, 0f)
            assertEquals(0f, still.glint, 0f)
        }
    }

    @Test fun cascadesGoTheWayTheirNamesSay() {
        // A quarter of the way in, the side a cascade comes from is there and the other is not.
        fun level(name: String, x: Float, y: Float) = Motion(signature.with("preset", name).with("intensity", 100).with("randomness", 0), 0.22f).at(x, y, 1f, 0.5f).level
        for ((name, from) in mapOf("Cascade Right" to (0f to 0.5f), "Cascade Left" to (1f to 0.5f), "Cascade Down" to (0.5f to 0f), "Cascade Up" to (0.5f to 1f), "Diagonal Down" to (0f to 0f), "Diagonal Up" to (0f to 1f))) {
            assertEquals(name, 1f, level(name, from.first, from.second), 0f)
            assertEquals(name, 0f, level(name, 1 - from.first, 1 - from.second), 0f)
        }
    }

    @Test fun marksShrinkAndVanish() {
        val marks = Marks(2, 1).apply { shape.fill(Shape.DOT); color.fill(0xFF808080.toInt()) }
        animate(marks, Motion(signature.with("preset", "Cascade Right").with("intensity", 100).with("randomness", 0), 0.22f), 1f, 1)
        assertEquals(Shape.DOT, marks.shape[0])
        assertEquals(1f, marks.scale[0], 0f)
        assertEquals(0xFF808080.toInt(), marks.color[0])
        assertEquals(Shape.NONE, marks.shape[1])
    }

    private fun state(vararg effects: Pair<String, Values>) = Registry.styles.first().descriptor.let { EditorState(it.id, it.defaults(), 1, mapOf(*effects)) }

    @Test fun loopsHoldWholeRounds() {
        assertNull(loopOf(state()))
        assertNull(loopOf(state("depth" to DEPTH.defaults().with("parallax", 0))))
        assertEquals(Loop(3f, 1, 0), loopOf(state("animation" to signature)))
        assertEquals(Loop(5f, 0, 1), loopOf(state("depth" to DEPTH.defaults())))
        assertEquals("three rounds of 1.5 s fit best into 5 s", Loop(5f, 3, 1), loopOf(state("animation" to signature.with("speed", 5), "depth" to DEPTH.defaults())))
        for (speed in 0..7) assertTrue(loopOf(state("animation" to signature.with("speed", speed), "depth" to DEPTH.defaults()))!!.let { it.rounds >= 1 && it.sways >= 1 })
    }
}
