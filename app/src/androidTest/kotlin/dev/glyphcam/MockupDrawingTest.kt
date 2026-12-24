package dev.glyphcam

import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.platform.app.InstrumentationRegistry
import dev.glyphcam.mockup.MOCKUPS
import dev.glyphcam.render.drawMockup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MockupDrawingTest {
    /** Every mock-up draws, and the picture can be seen in it. */
    @Test fun thePictureIsInEveryMockup() {
        val assets = InstrumentationRegistry.getInstrumentation().targetContext.assets
        val picture = Bitmap.createBitmap(300, 400, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.MAGENTA) }
        for (mockup in MOCKUPS) {
            val out = drawMockup(assets, mockup, picture, 300)
            assertEquals(mockup.id, 300, out.width)
            val pixels = IntArray(out.width * out.height).also { out.getPixels(it, 0, out.width, 0, 0, out.width, out.height) }
            // Some layouts lay a shade over the picture, so the colour may be darker.
            val seen = pixels.count { Color.red(it) > 60 && Color.green(it) < Color.red(it) / 4 && Color.blue(it) > Color.red(it) * 3 / 4 }
            assertTrue(mockup.id, seen > pixels.size / 50)
        }
    }
}
