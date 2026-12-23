package dev.glyphcam

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.glyphcam.effects.Choice
import dev.glyphcam.effects.print.Dither
import dev.glyphcam.render.Renderer
import java.io.File
import org.junit.Test
import org.junit.runner.RunWith

/** Leaves a picture of every algorithm and palette in files/looks, to be judged by eye. */
@RunWith(AndroidJUnit4::class)
class DitherLooksTest {
    @Test fun draw() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val folder = File(instrumentation.targetContext.filesDir, "looks").apply { mkdirs() }
        val renderer = Renderer(instrumentation.targetContext.assets)
        val photo = instrumentation.context.assets.open("scenes/portrait.png").use { BitmapFactory.decodeStream(it) }
        for (id in listOf("algorithm", "palette")) {
            val setting = Dither.descriptor.settings.first { it.id == id } as Choice
            for ((i, option) in setting.options.withIndex()) {
                val values = Dither.descriptor.defaults().with("size", 6).with(id, option)
                val out = renderer.render(photo, Dither, values, 540, 720)
                File(folder, "dither-$id-%02d.png".format(i)).outputStream().use { out.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
        }
        renderer.close()
    }
}
