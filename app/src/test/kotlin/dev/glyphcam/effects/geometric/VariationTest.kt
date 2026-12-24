package dev.glyphcam.effects.geometric

import dev.glyphcam.effects.FrameStyle
import dev.glyphcam.effects.Picture
import dev.glyphcam.effects.Registry
import org.junit.Assert.assertFalse
import org.junit.Test

class VariationTest {
    /** Styles worked out in Kotlin must read their Variation setting themselves. */
    @Test fun variationChangesTheWorkedOutPicture() {
        val photo = Picture(IntArray(120 * 160) { (0xFF shl 24) or (it % 120 * 2 shl 16) or (it / 160 shl 8) or (it * 7 and 0xFF) }, 120, 160)
        for (style in Registry.styles.filterIsInstance<FrameStyle>()) {
            val make = style.make ?: continue
            val v = style.descriptor.defaults()
            if (!v.has("seed")) continue
            assertFalse(style.descriptor.id, make(photo, v, 1).pixels.contentEquals(make(photo, v.with("seed", 50), 1).pixels))
        }
    }
}
