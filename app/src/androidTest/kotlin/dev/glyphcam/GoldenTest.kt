package dev.glyphcam

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.glyphcam.effects.Registry
import dev.glyphcam.render.Renderer
import dev.glyphcam.render.fitWithin
import java.io.File
import java.io.FileNotFoundException
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

private const val MIDDLE = 300

/**
 * Only the middle of each picture is kept: enough to notice a changed look, and a quarter of the size.
 * Compares every style's default look on three test pictures with the saved reference in the test assets.
 * New renders are left in files/golden; copy them to app/src/androidTest/assets/golden once approved.
 */
@RunWith(AndroidJUnit4::class)
class GoldenTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val references = instrumentation.context.assets
    private val folder = File(instrumentation.targetContext.filesDir, "golden").apply { mkdirs() }

    private fun differs(a: Int, b: Int) = abs(Color.red(a) - Color.red(b)) > 8 ||
        abs(Color.green(a) - Color.green(b)) > 8 || abs(Color.blue(a) - Color.blue(b)) > 8

    /** Share of pixels that are visibly different. */
    private fun difference(a: Bitmap, b: Bitmap): Float {
        if (a.width != b.width || a.height != b.height) return 1f
        val p = IntArray(a.width * a.height).also { a.getPixels(it, 0, a.width, 0, 0, a.width, a.height) }
        val q = IntArray(p.size).also { b.getPixels(it, 0, a.width, 0, 0, a.width, a.height) }
        return p.indices.count { differs(p[it], q[it]) } / p.size.toFloat()
    }

    @Test fun looksHaveNotChanged() {
        val renderer = Renderer(instrumentation.targetContext.assets)
        val problems = ArrayList<String>()
        for (scene in listOf("sunset", "portrait", "detail")) {
            val photo = references.open("scenes/$scene.png").use { BitmapFactory.decodeStream(it) }
            val (w, h) = fitWithin(photo.width, photo.height, 720)
            for (style in Registry.styles) {
                val name = "${style.descriptor.id}-$scene.png"
                val whole = renderer.render(photo, style, style.descriptor.defaults(), w, h)
                val now = Bitmap.createBitmap(whole, (w - MIDDLE) / 2, (h - MIDDLE) / 2, MIDDLE, MIDDLE)
                File(folder, name).outputStream().use { now.compress(Bitmap.CompressFormat.PNG, 100, it) }
                val reference = try {
                    references.open("golden/$name").use { BitmapFactory.decodeStream(it) }
                } catch (e: FileNotFoundException) {
                    problems += "$name has no reference"
                    continue
                }
                val changed = difference(reference, now)
                if (changed > 0.005f) problems += "$name differs in %.1f %% of pixels".format(changed * 100)
            }
        }
        renderer.close()
        assertEquals(emptyList<String>(), problems)
    }
}
