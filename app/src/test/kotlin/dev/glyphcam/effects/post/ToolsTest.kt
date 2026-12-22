package dev.glyphcam.effects.post

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import dev.glyphcam.effects.Registry
import dev.glyphcam.ui.EditorState
import dev.glyphcam.ui.decodeState
import dev.glyphcam.ui.encodeState
import dev.glyphcam.ui.fittedRect
import dev.glyphcam.ui.nearest
import dev.glyphcam.ui.placeIn
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ToolsTest {
    private val lights = LIGHTS.descriptor.defaults()

    @Test fun blurAndLightsCostNothingUntilUsed() {
        assertEquals(0, passesOf(mapOf("styleblur" to STYLE_BLUR.descriptor.defaults(), "lights" to lights)).size)
        val used = mapOf("noise" to POST_EFFECTS.first { it.descriptor.id == "noise" }.descriptor.defaults(),
            "lights" to lights.withLight(1, 2)!!, "styleblur" to STYLE_BLUR.descriptor.defaults().with("type", "Lens"))
        assertEquals(listOf("styleblur", "lights", "noise"), passesOf(used).map { it.first.descriptor.id })
    }

    @Test fun atMostFourLightsAndADeletedPlaceIsUsedAgain() {
        var v = lights
        for (i in 1..4) v = v.withLight(100 * i, 0)!!
        assertEquals(4, v.int("active"))
        assertNull(v.withLight(0, 0))
        v = v.withoutLight(2)
        assertEquals(listOf(1, 3, 4), v.lightsOn())
        assertEquals(1, v.int("active"))
        v = v.withLight(900, 5)!!
        assertEquals(listOf(2, 900), listOf(v.int("active"), v.int("x2")))
    }

    @Test fun paintedShapesAreSavedAndComeBack() {
        val shapes = listOf(startShape("Freehand", 30, 0.1f, 0.2f).to(0.5f, 0.25f), startShape("Ellipse", 30, 0.1f, 0.2f).to(0.5f, 0.6f).to(0.7f, 0.8f))
        assertEquals(listOf(0.1f, 0.2f, 0.7f, 0.8f), shapes[1].points)
        val d = Registry.styles.first().descriptor
        val s = EditorState(d.id, d.defaults(), 1, mapOf("mask" to MASK.defaults().with("invert", true)), shapes)
        assertEquals(s, decodeState(encodeState(s), Registry.styles))
    }

    @Test fun brokenShapesAreLeftOut() {
        val saved = """[1,{"kind":"Star","points":[1,2]},{"kind":"Ellipse","points":[1,2]},{"kind":"Freehand","points":[1,2,3]},{"kind":"Freehand","points":[]},{"kind":"Freehand","points":[5000,0]}]"""
        assertEquals(listOf(MaskShape("Freehand", 90, listOf(0.5f, 0f))), decodeShapes(JSONArray(saved)))
    }

    @Test fun aRestingFingerAddsNoPoints() {
        val s = startShape("Freehand", 30, 0.5f, 0.5f)
        assertEquals(s, s.to(0.501f, 0.501f))
    }

    @Test fun placesFollowTheFittedPicture() {
        val r = fittedRect(Size(100f, 200f), 50, 50)
        assertEquals(Rect(0f, 50f, 100f, 150f), r)
        assertEquals(Offset(0.5f, 1f), placeIn(r, Offset(50f, 190f)))
        val points = mapOf(1 to Offset(0.1f, 0.1f), 3 to Offset(0.9f, 0.9f))
        assertEquals(3, nearest(points, r, Offset(85f, 141f), 10f))
        assertNull(nearest(points, r, Offset(50f, 100f), 10f))
    }

    @Test fun everyFontIsBundledWithItsLicence() {
        assertEquals(27, FONTS.size)
        for (file in FONTS.values) {
            assertTrue(file, File("src/main/assets/fonts/$file.ttf").length() > 10_000)
            assertTrue(file, File("src/main/assets/fonts/licences/$file.txt").length() > 1_000)
        }
        assertTrue(FONTS.keys.containsAll(ONE_WEIGHT))
    }
}
