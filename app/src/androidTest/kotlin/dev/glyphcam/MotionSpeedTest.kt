package dev.glyphcam

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.glyphcam.depth.Depth
import dev.glyphcam.depth.DepthSource
import dev.glyphcam.effects.Registry
import dev.glyphcam.effects.post.ANIMATION
import dev.glyphcam.effects.post.DEPTH
import dev.glyphcam.render.FlowDrawer
import dev.glyphcam.render.MovingDrawer
import dev.glyphcam.render.Renderer
import dev.glyphcam.ui.EditorState
import java.io.File
import org.junit.Test
import org.junit.runner.RunWith

/** Not a check: prints how long moving pictures take, and saves some to look at. Read them with `adb logcat -s System.out`. */
@RunWith(AndroidJUnit4::class)
class MotionSpeedTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val folder = File(context.filesDir, "looks").apply { mkdirs() }

    @Test fun motionAndVideo() {
        val renderer = Renderer(context.assets)
        val drawer = MovingDrawer(renderer, context.assets, FlowDrawer(renderer, context.assets))
        val scene = testScene(1080, 1440)
        val depth = DepthSource { Depth(FloatArray(686 * 518) { it % 686 / 685f }, 686, 518) }
        for (style in Registry.styles) {
            val d = style.descriptor
            val state = EditorState(d.id, d.defaults(), 1, mapOf(ANIMATION.id to ANIMATION.defaults()))
            drawer.draw(scene, state, 720, 960, 0f, depth)
            var start = System.nanoTime()
            repeat(3) { drawer.draw(scene, state, 720, 960, it / 3f, depth) }
            val moving = (System.nanoTime() - start) / 3_000_000
            // A video brings a new picture every time, so nothing can be kept.
            val still = state.copy(effects = emptyMap())
            val pictures = List(2) { scene.copy(Bitmap.Config.ARGB_8888, false) }
            start = System.nanoTime()
            for (p in pictures) drawer.draw(p, still, 1080, 1440, 0f, depth)
            println("MOTION ${d.id} moving $moving ms, video ${(System.nanoTime() - start) / 2_000_000} ms")
        }
        val looks = listOf("ascii-studio" to "Wave", "lego" to "Cascade Right", "halftone" to "Diagonal Up", "stainedglass" to "Ripple In", "comic" to "Shimmer", "hammered" to "Parallax")
        for ((id, name) in looks) {
            val d = (Registry.styles.firstOrNull { it.descriptor.id == id } ?: Registry.styles.first()).descriptor
            val effects = when (name) {
                "Parallax" -> mapOf(DEPTH.id to DEPTH.defaults().with("parallax", 100))
                "Shimmer" -> mapOf(ANIMATION.id to ANIMATION.defaults().with("type", "Shimmer").with("direction", "Down Right"))
                else -> mapOf(ANIMATION.id to ANIMATION.defaults().with("preset", name).with("intensity", 90))
            }
            val sheet = Bitmap.createBitmap(6 * 360, 480, Bitmap.Config.ARGB_8888)
            for (i in 0 until 6) Canvas(sheet).drawBitmap(drawer.draw(scene, EditorState(d.id, d.defaults(), 1, effects), 360, 480, i / 6f, depth), i * 360f, 0f, null)
            File(folder, "motion-$id.png").outputStream().use { sheet.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        renderer.close()
    }
}
