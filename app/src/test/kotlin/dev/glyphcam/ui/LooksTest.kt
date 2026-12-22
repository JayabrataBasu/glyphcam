package dev.glyphcam.ui

import dev.glyphcam.effects.Choice
import dev.glyphcam.effects.Registry
import dev.glyphcam.effects.Slider
import dev.glyphcam.effects.randomValues
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LooksTest {
    private val styles = Registry.styles
    private fun look(id: Long, style: Int) = styles[style].descriptor.let { SavedLook(id, "Look \"$id\" 🙂", EditorState(it.id, it.defaults(), 3)) }

    @Test fun keptThingsComeBack() {
        val kept = Kept(listOf(look(2, 4), look(1, 30)), setOf("dither", "crt"))
        assertEquals(kept, decodeKept(encodeKept(kept), styles))
    }

    @Test fun aLookWithAnUnknownStyleIsLeftOut() {
        val kept = Kept(listOf(look(2, 4), look(1, 30)))
        assertEquals(listOf(1L), decodeKept(encodeKept(kept), styles - styles[4])!!.looks.map { it.id })
    }

    @Test fun brokenFilesGiveNull() {
        for (broken in listOf("", "{", "[]", "{}")) assertNull(decodeKept(broken, styles))
    }

    @Test fun searchLooksAtNamesAndCategories() {
        fun names(search: String, category: String? = null) = findStyles(styles, search, category).map { it.descriptor.name }
        assertEquals(styles.size, names("  ").size)
        assertTrue("Frosted Glass" in names("frost"))
        assertTrue("Vitrine" in names("GLASS"))
        assertEquals(listOf("Pinch"), names("pinch distort"))
        assertEquals(emptyList<String>(), names("pinch", "Glass"))
    }

    @Test fun randomLooksAreAllowedAndRepeatable() {
        for (style in styles) repeat(20) { seed ->
            val v = randomValues(style, Random(seed))
            assertEquals(v, randomValues(style, Random(seed)))
            for (s in style.descriptor.settings) {
                if (s is Slider) assertTrue(s.id, v.int(s.id) in s.min..s.max)
                if (s is Choice) assertTrue(s.id, v.string(s.id) in s.options)
            }
        }
    }

    @Test fun randomLooksDiffer() {
        for (style in styles) assertNotEquals(style.descriptor.id, 1, (0 until 12).map { randomValues(style, Random(it)) }.toSet().size)
    }
}
