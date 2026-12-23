package dev.glyphcam

import android.os.Debug
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.glyphcam.effects.Registry
import dev.glyphcam.effects.Style
import dev.glyphcam.effects.Values
import dev.glyphcam.export.exportSize
import dev.glyphcam.render.PREVIEW_EDGE
import dev.glyphcam.render.Renderer
import dev.glyphcam.render.fitWithin
import org.junit.Test
import org.junit.runner.RunWith

/** Measures render time on the phone. Results go to the log under the tag "speed"; nothing can fail here. */
@RunWith(AndroidJUnit4::class)
class SpeedTest {
    private val photo = testScene(4096, 3072)

    private fun measure(name: String, runs: Int, block: (Int) -> Unit) {
        block(-1) // warm up
        val times = (0 until runs).map {
            val start = System.nanoTime()
            block(it)
            (System.nanoTime() - start) / 1e6
        }.sorted()
        val memory = Debug.getPss() / 1024 // slow to read, so once, after the last run
        Log.i("speed", "%-34s median %6.1f ms  worst %6.1f ms  memory %4d MB".format(name, times[runs / 2], times.last(), memory))
    }

    private fun Renderer.draw(style: Style, values: Values, size: Pair<Int, Int>) =
        render(photo, style, values, size.first, size.second).recycle()

    @Test fun everyStyle() {
        val renderer = Renderer(InstrumentationRegistry.getInstrumentation().targetContext.assets)
        val preview = fitWithin(photo.width, photo.height, PREVIEW_EDGE)
        for (style in Registry.styles) {
            val name = style.descriptor.id
            val v = style.descriptor.defaults()
            measure("$name contrast slider", 10) { renderer.draw(style, v.with("contrast", 40 + it), preview) }
            if (!v.has("size")) continue
            measure("$name size slider", 10) { renderer.draw(style, v.with("size", 11 + it), preview) }
            measure("$name smallest size", 5) { renderer.draw(style, v.with("size", 3).with("contrast", 40 + it), preview) }
        }
        val first = Registry.styles.first()
        val v = first.descriptor.defaults()
        measure("softness slider", 10) { renderer.draw(first, v.with("softness", 20 + it), preview) }
        measure("export 1x", 10) { renderer.draw(first, v, exportSize(photo.width, photo.height, 1)) }
        measure("export 4x", 10) { renderer.draw(first, v, exportSize(photo.width, photo.height, 4)) }
        renderer.close()
    }
}
