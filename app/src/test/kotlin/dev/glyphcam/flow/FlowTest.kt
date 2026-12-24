package dev.glyphcam.flow

import dev.glyphcam.effects.Registry
import dev.glyphcam.effects.post.ADDITIONS
import dev.glyphcam.effects.post.MASK
import dev.glyphcam.ui.EditorState
import dev.glyphcam.ui.decodeState
import dev.glyphcam.ui.encodeState
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class FlowTest {
    @Test fun `no two effects that can be added have the same name`() =
        assertEquals(emptyList<String>(), ADDABLE_EFFECTS.groupBy { it.name }.filterValues { it.size > 1 }.keys.toList())

    private fun Flow.with(wire: Wire, type: String) = insert(wire, type)!!.first
    private fun Flow.words() = run("photo") { n, from, over -> if (over == null) "${n.name}($from)" else "${n.name}($from, $over)" }

    private val halftone = styleBox("halftone")
    private val chain = Flow().with(Wire(OUTPUT), halftone).with(Wire(OUTPUT), effectBox("noise"))

    @Test fun anEmptyFlowIsThePhoto() = assertEquals("photo", Flow().words())

    @Test fun newBoxesGoIntoTheWire() {
        assertEquals("Noise(Halftone(photo))", chain.words().replace("Add ", ""))
        val between = chain.with(Wire(2), styleBox("comic"))
        assertEquals("Noise(Comic(Halftone(photo)))", between.words().replace("Add ", ""))
    }

    @Test fun aBlendLaysTheChainOverThePhotoAndEachSideCanGrow() {
        val blend = Flow().with(Wire(OUTPUT), halftone).with(Wire(OUTPUT), BLEND)
        assertEquals("Blend(photo, Halftone(photo))", blend.words())
        assertEquals("Blend(Comic(photo), Halftone(photo))", blend.with(Wire(2), styleBox("comic")).words())
        assertEquals("Blend(photo, Comic(Halftone(photo)))", blend.with(Wire(2, over = true), styleBox("comic")).words())
    }

    @Test fun circlesAreRefused() {
        assertSame(chain, chain.connect(Wire(1), 2))
        assertSame(chain, chain.connect(Wire(1), 1))
        assertEquals(listOf(SOURCE), chain.startsFor(Wire(1)))
        assertEquals(listOf(SOURCE, 1, 2), chain.startsFor(Wire(OUTPUT)))
    }

    @Test fun removingJoinsTheEnds() {
        assertEquals("Halftone(photo)", chain.remove(2).words())
        assertEquals("photo", chain.remove(2).remove(1).words())
        val blend = Flow().with(Wire(OUTPUT), halftone).with(Wire(OUTPUT), BLEND).with(Wire(2), styleBox("comic"))
        assertEquals("the lower branch goes with the blend", 1, blend.remove(2).nodes.size)
    }

    @Test fun aBoxUsedTwiceIsDrawnOnce() {
        val twice = chain.with(Wire(OUTPUT), BLEND).connect(Wire(3), 1)
        var drawn = 0
        twice.run(0) { _, _, _ -> ++drawn }
        assertEquals(3, drawn)
    }

    @Test fun picturesAreLetGoOnceNothingNeedsThem() {
        // Halftone (1) goes into both Noise (2) and the blend (3), so it must outlive Noise.
        val flow = chain.with(Wire(OUTPUT), BLEND).connect(Wire(3), 1)
        val log = ArrayList<String>()
        val result = flow.run("photo", release = { log += "-$it" }) { n, _, _ -> "${n.id}".also { log += it } }
        assertEquals("3", result)
        assertEquals(listOf("1", "2", "3"), log.filter { !it.startsWith("-") })
        assertEquals(setOf("-1", "-2"), log.takeLast(2).toSet())
    }

    @Test fun boxesNeverLieOnEachOther() {
        var flow = Flow().with(Wire(OUTPUT), halftone)
        for (i in 1..4) flow = flow.with(Wire(OUTPUT), BLEND).let { it.with(Wire(it.last), styleBox("comic")) }
        flow = flow.connect(Wire(OUTPUT), 1)
        val places = flow.places()
        assertEquals(flow.nodes.size + 2, places.size)
        assertEquals(places.size, places.values.toSet().size)
        for (w in flow.wires()) assertTrue("$w runs forwards", places.getValue(flow.start(w)).column < places.getValue(w.to).column)
    }

    @Test fun aLookBecomesAChainInDrawingOrder() {
        fun on(id: String) = id to ADDITIONS.first { it.id == id }.defaults()
        val style = Registry.styles.first { it.descriptor.id == "halftone" }
        val flow = flowOf("halftone", style.descriptor.defaults(), 7, mapOf(on("text"), on("noise"), on("mask")))
        assertEquals(listOf(halftone, effectBox("noise"), effectBox("text")), flow.nodes.map { it.type })
        assertEquals(7, flow.nodes[0].seed)
    }

    @Test fun flowsAreSavedWithLooks() {
        val d = Registry.styles.first().descriptor
        val flow = chain.with(Wire(OUTPUT), BLEND).let { it.change(1, it.node(1)!!.values.with("size", 33)) }
        val state = EditorState(d.id, d.defaults(), 1, mapOf("mask" to MASK.defaults()), flow = flow)
        assertEquals(state, decodeState(encodeState(state), Registry.styles))
    }

    @Test fun brokenFlowsAreRefused() {
        val good = encodeFlow(chain).toString()
        assertEquals(chain, decodeFlow(JSONObject(good)))
        assertNull(decodeFlow(JSONObject(good.replace("\"from\":0", "\"from\":2"))))
        assertNull(decodeFlow(JSONObject(good.replace("\"last\":2", "\"last\":9"))))
        assertNull(decodeFlow(JSONObject(good.replace("style:halftone", "style:nothing"))))
    }
}
