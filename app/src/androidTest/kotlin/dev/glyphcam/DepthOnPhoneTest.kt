package dev.glyphcam

import android.graphics.BitmapFactory
import androidx.test.platform.app.InstrumentationRegistry
import dev.glyphcam.depth.DepthFinder
import org.junit.Assert.assertTrue
import org.junit.Test

class DepthOnPhoneTest {
    /** On the computer the model put the body in front of the head and the head in front of the wall. */
    @Test fun theBodyIsNearerThanTheWall() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val photo = instrumentation.context.assets.open("scenes/portrait.png").use(BitmapFactory::decodeStream)
        val started = System.nanoTime()
        val depth = DepthFinder(instrumentation.targetContext.assets).of(photo)
        println("depth took ${(System.nanoTime() - started) / 1_000_000} ms")
        fun far(x: Float, y: Float) = depth.far[(y * depth.height).toInt() * depth.width + (x * depth.width).toInt()]
        val body = far(0.5f, 0.95f); val head = far(0.5f, 0.4f); val wall = far(0.05f, 0.3f)
        assertTrue("$body < $head < $wall", body < head && head < wall)
    }
}
