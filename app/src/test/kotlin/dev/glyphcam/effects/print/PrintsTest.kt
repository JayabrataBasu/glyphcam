package dev.glyphcam.effects.print

import dev.glyphcam.effects.Choice
import dev.glyphcam.effects.ColorPick
import dev.glyphcam.effects.FrameStyle
import dev.glyphcam.effects.Registry
import dev.glyphcam.effects.Slider
import dev.glyphcam.effects.Toggle
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PrintsTest {
    private val frames = Registry.styles.filterIsInstance<FrameStyle>()
    private fun shader(name: String) = File("src/main/assets/shaders/$name").readText()

    @Test fun allSixteenAreHere() = assertEquals(16, frames.count { it.descriptor.category == "Print & Paper" })

    /** A uniform with a wrong name or type is ignored by OpenGL without a word. */
    @Test fun everySettingReachesItsShader() {
        for (style in frames) {
            val text = shader("frame.glsl") + shader("styles/${style.shader}.frag")
            for (setting in style.descriptor.settings) {
                val type = when (setting) {
                    is Slider -> "float"
                    is Choice, is Toggle -> "int"
                    is ColorPick -> "vec3"
                    else -> error("${setting.id} cannot be sent to a shader")
                }
                assertTrue("${style.descriptor.id}: uniform $type u_${setting.id}", Regex("""uniform\s+$type\s+u_${setting.id}\s*;""").containsMatchIn(text))
            }
        }
    }
}
