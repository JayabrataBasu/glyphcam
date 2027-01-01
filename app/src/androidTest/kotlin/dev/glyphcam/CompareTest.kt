package dev.glyphcam

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.glyphcam.effects.Registry
import dev.glyphcam.effects.readVariant
import dev.glyphcam.mockup.MOCKUPS
import dev.glyphcam.render.Renderer
import dev.glyphcam.render.drawMockup
import java.io.File
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Not a check: draws every picture put in files/compare as `<style id>.png` with that style, into files/compared.
 * Used to put our styles next to the previews of tools/reference/capture.mjs, which are never part of the app or the project.
 */
@RunWith(AndroidJUnit4::class)
class CompareTest {
    @Test fun drawThePicturesToCompare() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val out = File(context.filesDir, "compared").apply { mkdirs() }
        val renderer = Renderer(context.assets)
        // Lines such as "halftone: size=20, angle=30" try other settings than the defaults.
        val tries = File(context.filesDir, "compare/settings.txt").takeIf { it.exists() }?.readLines().orEmpty().filter { ":" in it }
            .associate { it.substringBefore(":").trim() to it.substringAfter(":") }
        for (file in File(context.filesDir, "compare").listFiles().orEmpty()) {
            val style = Registry.styles.firstOrNull { it.descriptor.id == file.nameWithoutExtension } ?: continue
            val photo = BitmapFactory.decodeFile(file.path)
            val values = tries[file.nameWithoutExtension]?.let { readVariant(style, "Try | $it").values } ?: style.descriptor.defaults()
            val start = System.nanoTime()
            val drawn = renderer.render(photo, style, values, photo.width, photo.height)
            Log.i("compare", "${file.nameWithoutExtension} ${(System.nanoTime() - start) / 1_000_000} ms")
            File(out, file.name).outputStream().use { drawn.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        renderer.close()
    }

    /** The same for the mock-ups: files/compare/mockup.png in every one of them. */
    @Test fun drawTheMockups() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val picture = BitmapFactory.decodeFile(File(context.filesDir, "compare/mockup.png").path) ?: return
        val out = File(context.filesDir, "compared").apply { mkdirs() }
        MOCKUPS.forEachIndexed { i, mockup ->
            File(out, "mockup-%02d-%s.png".format(i, mockup.id)).outputStream().use { drawMockup(context.assets, mockup, picture, 480).compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
}
