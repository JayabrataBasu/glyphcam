package dev.glyphcam

import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.glyphcam.photo.CropBox
import dev.glyphcam.photo.applyCrop
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ApplyCropTest {
    /** Every pixel has a different colour. */
    private val source = Bitmap.createBitmap(7, 5, Bitmap.Config.ARGB_8888).apply {
        for (y in 0 until 5) for (x in 0 until 7) setPixel(x, y, 0xFF000000.toInt() or (x * 30 shl 16) or (y * 40))
    }

    @Test fun cropMatchesTurningThenCutting() {
        for (turns in 0..3) {
            val turned = Bitmap.createBitmap(source, 0, 0, 7, 5, Matrix().apply { setRotate(90f * turns) }, false)
            val expected = Bitmap.createBitmap(turned, 1, 2, 3, 2)
            val actual = applyCrop(source, CropBox(1, 2, 3, 2, turns))
            assertEquals("turns $turns", 3 to 2, actual.width to actual.height)
            assertTrue("turns $turns", expected.sameAs(actual))
        }
    }
}
