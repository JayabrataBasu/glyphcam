package dev.glyphcam.mockup

import dev.glyphcam.effects.post.FONTS
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MockupsTest {
    @Test fun idsAreUnique() = assertEquals(MOCKUPS.size, MOCKUPS.map { it.id }.toSet().size)

    @Test fun everyMockupShowsThePictureInsideItsEdges() {
        for (m in MOCKUPS) {
            val slots = m.parts.filterIsInstance<Slot>()
            assertTrue(m.id, slots.isNotEmpty())
            for (s in slots) for (i in 0..3) assertTrue(m.id, s.corners[2 * i] in 0f..1000f && s.corners[2 * i + 1] in 0f..m.height.toFloat())
        }
    }

    @Test fun everyFontIsInTheApp() {
        for (m in MOCKUPS) for (w in m.parts.filterIsInstance<Words>()) assertTrue("${m.id}: ${w.font}", w.font in FONTS)
    }

    /** The middle of the picture is kept and nothing is squashed. */
    @Test fun thePictureIsCutToFillItsPlace() {
        assertArrayEquals(intArrayOf(25, 0, 75, 100), cutFor(100, 100, floatArrayOf(0f, 0f, 50f, 0f, 50f, 100f, 0f, 100f)))
        assertArrayEquals(intArrayOf(0, 25, 100, 75), cutFor(100, 100, floatArrayOf(0f, 0f, 200f, 0f, 200f, 100f, 0f, 100f)))
    }
}
