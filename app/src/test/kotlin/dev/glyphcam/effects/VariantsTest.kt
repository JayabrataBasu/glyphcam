package dev.glyphcam.effects

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VariantsTest {
    @Test fun everyStyleHasAtLeastThree() {
        assertEquals(Registry.styles.map { it.descriptor.id }.toSet(), VARIANT_TEXTS.keys)
        for (s in Registry.styles) assertTrue(s.descriptor.id, variantsOf(s).size >= 3)
    }

    /** A value outside its range or an unknown option would silently become something else. */
    @Test fun everyWrittenValueIsTakenAsItIs() {
        val wrong = ArrayList<String>()
        for (s in Registry.styles) for (text in VARIANT_TEXTS.getValue(s.descriptor.id)) {
            val v = readVariant(s, text).values
            for (change in text.substringAfter("|").split(",")) {
                val (id, value) = change.split("=").map { it.trim() }
                val got = v.get(id)
                val shown = if (value.startsWith("#")) "#%06x".format((got as Int) and 0xFFFFFF) else got.toString()
                if (value != shown) wrong += "${s.descriptor.id} $text: $id became $shown"
                if (!s.descriptor.settings.first { it.id == id }.visibleWhen(v)) wrong += "${s.descriptor.id} $text: $id is hidden"
            }
        }
        assertEquals(emptyList<String>(), wrong)
    }

    @Test fun variantsDiffer() {
        for (s in Registry.styles) {
            val all = variantsOf(s)
            assertEquals(s.descriptor.id, all.size + 1, (all.map { it.values } + s.descriptor.defaults()).toSet().size)
            assertEquals(s.descriptor.id, all.size, all.map { it.name }.toSet().size)
        }
    }

    @Test fun restyleGoesRound() {
        val s = Registry.styles.first()
        var v = s.descriptor.defaults()
        repeat(variantsOf(s).size + 1) { v = nextVariant(s, v) }
        assertEquals(s.descriptor.defaults(), v)
        assertEquals("changed by hand", s.descriptor.defaults(), nextVariant(s, v.with("size", 77)))
    }
}
