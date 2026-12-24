package dev.glyphcam

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.glyphcam.effects.Registry
import dev.glyphcam.effects.post.POST_EFFECTS
import dev.glyphcam.flow.BLEND
import dev.glyphcam.flow.Flow
import dev.glyphcam.flow.OUTPUT
import dev.glyphcam.flow.Wire
import dev.glyphcam.flow.flowOf
import dev.glyphcam.flow.styleBox
import dev.glyphcam.render.FlowDrawer
import dev.glyphcam.render.Renderer
import dev.glyphcam.render.drawLook
import dev.glyphcam.ui.EditorState
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Flows drawn by the phone's own graphics chip. */
@RunWith(AndroidJUnit4::class)
class FlowOnPhoneTest {
    private val assets = InstrumentationRegistry.getInstrumentation().targetContext.assets
    private val renderer = Renderer(assets)
    private val drawer = FlowDrawer(renderer, assets)
    private val scene = testScene(300, 400)

    @After fun close() = renderer.close()

    private fun Flow.with(type: String) = insert(Wire(OUTPUT), type)!!.first
    private fun draw(flow: Flow, w: Int = 540, h: Int = 720) = drawer.draw(scene, flow, w, h)

    @Test fun aLookLooksTheSameAsAFlow() {
        val style = Registry.styles.first { it.descriptor.id == "halftone" }.descriptor
        val noise = POST_EFFECTS.first { it.descriptor.id == "noise" }.descriptor
        val state = EditorState(style.id, style.defaults(), 1, mapOf(noise.id to noise.defaults()))
        val flow = flowOf(state.styleId, state.values, state.seed, state.effects)
        assertTrue(drawLook(renderer, assets, scene, state, 540, 720).sameAs(draw(flow)))
    }

    @Test fun aBlendUsesBothItsPictures() {
        val one = Flow().with(styleBox("halftone"))
        val blend = one.with(BLEND)
        val half = blend.change(2, blend.node(2)!!.values.with("strength", 50))
        val none = blend.change(2, blend.node(2)!!.values.with("strength", 0))
        assertTrue("at full strength only the upper picture shows", draw(blend).sameAs(draw(one)))
        assertTrue("at none only the photo shows", draw(none).sameAs(draw(Flow())))
        assertFalse(draw(half).sameAs(draw(one)))
    }

    @Test fun aBlendNeverShowsAnOlderPicture() {
        val a = Flow().with(styleBox("halftone")).with(BLEND)
        val b = Flow().with(styleBox("posterize")).with(BLEND)
        draw(a)
        assertTrue(draw(b).sameAs(draw(Flow().with(styleBox("posterize")))))
    }

    @Test fun thePreviewKeepsWhatHasNotChanged() {
        val flow = Flow().with(styleBox("halftone")).with(styleBox("posterize"))
        val first = draw(flow, 1080, 1440)
        assertTrue(first === draw(flow, 1080, 1440))
        assertFalse(first.sameAs(draw(flow.change(1, flow.node(1)!!.values.with("contrast", 60)), 1080, 1440)))
    }
}
