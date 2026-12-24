package dev.glyphcam

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.glyphcam.effects.Registry
import dev.glyphcam.render.Renderer
import java.io.File
import org.junit.Test
import org.junit.runner.RunWith

/** A made-up scene with smooth tones, hard edges and strong colours. */
fun testScene(w: Int = 1200, h: Int = 1600): Bitmap {
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.shader = LinearGradient(0f, 0f, 0f, h * .7f, Color.rgb(20, 30, 80), Color.rgb(250, 170, 90), Shader.TileMode.CLAMP)
    canvas.drawPaint(paint)
    paint.shader = RadialGradient(w * .65f, h * .3f, w * .25f, Color.rgb(255, 250, 220), Color.rgb(240, 90, 60), Shader.TileMode.CLAMP)
    canvas.drawCircle(w * .65f, h * .3f, w * .22f, paint)
    paint.shader = LinearGradient(0f, h * .65f, 0f, h.toFloat(), Color.rgb(30, 110, 90), Color.BLACK, Shader.TileMode.CLAMP)
    canvas.drawRect(0f, h * .65f, w.toFloat(), h.toFloat(), paint)
    paint.shader = null
    paint.color = Color.rgb(235, 235, 240)
    canvas.drawRect(w * .12f, h * .45f, w * .34f, h * .8f, paint)
    paint.color = Color.rgb(40, 60, 160)
    canvas.drawRect(w * .17f, h * .5f, w * .29f, h * .6f, paint)
    return bitmap
}

/** Saves every style's default look, for checking by eye. */
@RunWith(AndroidJUnit4::class)
class PicturesTest {
    @Test fun saveEveryStyle() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val folder = File(context.filesDir, "looks").apply { mkdirs() }
        val renderer = Renderer(context.assets)
        val scene = testScene()
        for (style in Registry.styles) for (backdrop in listOf("Blurred Image", "Solid Black")) {
            val values = style.descriptor.defaults()
            // A style without a backdrop is saved once.
            val chosen = if (values.has("backdrop")) values.with("backdrop", backdrop) else if (backdrop == "Solid Black") values else continue
            val out = renderer.render(scene, style, chosen, 1080, 1440)
            File(folder, "${style.descriptor.id}-${backdrop.first()}.png").outputStream()
                .use { out.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        renderer.close()
    }
}
