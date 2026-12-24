package dev.glyphcam

import android.graphics.Bitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.glyphcam.effects.Choice
import dev.glyphcam.effects.ColorPick
import dev.glyphcam.effects.Registry
import dev.glyphcam.effects.Setting
import dev.glyphcam.effects.Slider
import dev.glyphcam.effects.Style
import dev.glyphcam.effects.TextInput
import dev.glyphcam.effects.Toggle
import dev.glyphcam.effects.Values
import dev.glyphcam.render.Renderer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/** Light Wind only ever makes places lighter, and Beacon's last sign is empty, so hiding the darkest cells hides nothing. */
private val RIGHTLY_THE_SAME = setOf("lightwind.frameBlend=Lighten", "beacon.hideShadows=0")

@RunWith(AndroidJUnit4::class)
class EverySettingTest {
    private val renderer = Renderer(InstrumentationRegistry.getInstrumentation().targetContext.assets)
    private val scene = testScene(300, 400)

    @After fun close() = renderer.close()

    private fun Style.draw(values: Values): Bitmap = 
        // Wide enough for Dither's pixel sizes 1 and 2 to differ.
        if (descriptor.id == "dither") renderer.render(scene, this, values, 1080, 1440) else renderer.render(scene, this, values, 540, 720)

    private fun others(s: Setting): List<Any> = when (s) {
        is Slider -> listOf(s.min, s.max).filter { it != s.default }
        is Choice -> s.options - s.default
        is Toggle -> listOf(!s.default)
        is TextInput -> listOf("Xo ")
        is ColorPick -> listOf(0xFF3366CC.toInt())
    }

    /** Defaults, with at most two other settings changed so that [target] is shown. */
    private fun Style.showing(target: Setting): Values {
        val start = descriptor.defaults()
        val switches = descriptor.settings.filter { it is Choice || it is Toggle || it is Slider }
        val once = listOf(start) + switches.flatMap { s -> others(s).map { start.with(s.id, it) } }
        return once.firstOrNull(target.visibleWhen) ?: once.flatMap { v -> switches.flatMap { s -> others(s).map { v.with(s.id, it) } } }
            .first(target.visibleWhen)
    }

    @Test fun everySettingChangesThePicture() {
        val dead = ArrayList<String>()
        for (style in Registry.styles) for (setting in style.descriptor.settings) {
            // With no softness the blurred photo is the original photo, as on the site; blur it to tell them apart.
            val base = style.showing(setting).let { if (setting.id == "backdrop") it.with("softness", 30) else it }
                // Solid tiles hide what is behind them.
                .let { if (setting.group == "Backdrop" && style.descriptor.settings.none { it.group == "Characters" }) it.with("opacity", 50) else it }
            val before = style.draw(base)
            for (other in others(setting)) {
                // Turned all the way round is where it began.
                val value = if (setting is Slider && setting.id == "angle" && setting.max == 360 && other == 360) 77 else other
                if ("${style.descriptor.id}.${setting.id}=$value" in RIGHTLY_THE_SAME) continue
                if (style.draw(base.choose(setting.id, value)).sameAs(before)) dead += "${style.descriptor.id}.${setting.id}=$value"
            }
        }
        assertEquals("settings that change nothing", emptyList<String>(), dead)
    }

    @Test fun everyStyleSurvivesItsExtremes() {
        for (style in Registry.styles) for (pick in listOf<(Slider) -> Int>({ it.min }, { it.max })) {
            val values = style.descriptor.settings.fold(style.descriptor.defaults()) { v, s ->
                if (s is Slider) v.with(s.id, pick(s)) else v
            }
            val out = style.draw(values)
            assertEquals(if (style.descriptor.id == "dither") 1080 to 1440 else 540 to 720, out.width to out.height)
        }
    }
}
