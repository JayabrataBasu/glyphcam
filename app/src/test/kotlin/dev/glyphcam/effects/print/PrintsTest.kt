package dev.glyphcam.effects.print

import dev.glyphcam.effects.Choice
import dev.glyphcam.effects.ColorPick
import dev.glyphcam.effects.FrameStyle
import dev.glyphcam.effects.Registry
import dev.glyphcam.effects.Slider
import dev.glyphcam.effects.Toggle
import dev.glyphcam.effects.post.COLOR_SETTINGS
import dev.glyphcam.effects.post.LIGHTS
import dev.glyphcam.effects.post.POST_EFFECTS
import dev.glyphcam.effects.post.STYLE_BLUR
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PrintsTest {
    private val frames = Registry.styles.filterIsInstance<FrameStyle>()
    private fun shader(name: String) = File("src/main/assets/shaders/$name").readText()

    @Test fun allSixteenAreHere() = assertEquals(16, frames.count { it.descriptor.category == "Print & Paper" })

    /** Color is one set of settings read by two shaders. */
    @Test fun everyColorSettingReachesOneOfItsShaders() {
        val text = shader("styles/color_tint.frag") + shader("styles/color_shift.frag")
        for (setting in COLOR_SETTINGS.settings) if (setting.id != "look") assertTrue(setting.id, " u_${setting.id};" in text)
    }

    /** Only `active`, the light being edited, is of no use to the shader. */
    @Test fun everyLightReachesItsShader() {
        val text = shader("styles/lights.frag")
        for (setting in LIGHTS.descriptor.settings) if (setting.id != "active") assertTrue(setting.id, " u_${setting.id};" in text)
    }

    /** A uniform with a wrong name or type is ignored by OpenGL without a word. */
    @Test fun everySettingReachesItsShader() {
        for (style in Registry.styles.filterIsInstance<FrameStyle>() + POST_EFFECTS + STYLE_BLUR) {
            val text = shader("frame.glsl") + shader("styles/${style.shader}.frag")
            for (setting in style.descriptor.settings) {
                // Used by the style's own `make` step instead.
                if (style.make != null && setting.group != "Blend" && setting.group != "Intensity") continue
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
