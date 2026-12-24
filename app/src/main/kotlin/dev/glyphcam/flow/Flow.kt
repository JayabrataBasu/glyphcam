package dev.glyphcam.flow

import dev.glyphcam.effects.EffectDescriptor
import dev.glyphcam.effects.Registry
import dev.glyphcam.effects.Values
import dev.glyphcam.effects.frameSettings
import dev.glyphcam.effects.post.ADDITIONS
import dev.glyphcam.effects.post.ANIMATION
import dev.glyphcam.effects.post.COLOR_SETTINGS
import dev.glyphcam.effects.post.DEPTH
import dev.glyphcam.effects.post.LIGHTS
import dev.glyphcam.effects.post.MASK
import dev.glyphcam.effects.post.POST_EFFECTS
import dev.glyphcam.effects.post.STYLE_BLUR
import dev.glyphcam.effects.post.TEXT
import dev.glyphcam.effects.post.passesOf
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** The photo a flow starts from, and its finished picture. All other boxes have numbers from 1. */
const val SOURCE = 0
const val OUTPUT = -1

const val BLEND = "blend"
private const val STYLE = "style:"
private const val EFFECT = "effect:"
const val MOST_BOXES = 24

/** Lays one picture over another. */
val BLEND_SETTINGS = EffectDescriptor("blend", "Blend", "Flow", frameSettings().filter { it.id == "strength" || it.id == "frameBlend" })

fun styleBox(id: String) = STYLE + id
fun effectBox(id: String) = EFFECT + id

/** The name and settings of a kind of box, or null if this version does not have it. */
fun descriptorOf(type: String): EffectDescriptor? = when {
    type == BLEND -> BLEND_SETTINGS
    type.startsWith(STYLE) -> Registry.styles.firstOrNull { it.descriptor.id == type.removePrefix(STYLE) }?.descriptor
    type.startsWith(EFFECT) -> FLOW_EFFECTS.firstOrNull { it.id == type.removePrefix(EFFECT) }
    else -> null
}

private val FLOW_EFFECTS = ADDITIONS - MASK - DEPTH - ANIMATION

/** What can be added besides styles. Lights are placed on the picture, so they only come along from a look. */
val ADDABLE_EFFECTS: List<EffectDescriptor> = listOf(COLOR_SETTINGS, STYLE_BLUR.descriptor, TEXT) + POST_EFFECTS.map { it.descriptor }

/** One box. [from] is the box it works on; a blend also has [over], which it lays on top. */
data class Node(val id: Int, val type: String, val values: Values, val seed: Int = 1, val from: Int, val over: Int? = null) {
    val inputs get() = listOfNotNull(from, over)
    val name get() = descriptorOf(type)?.name ?: type
    val styleId get() = type.takeIf { it.startsWith(STYLE) }?.removePrefix(STYLE)
    val effectId get() = type.takeIf { it.startsWith(EFFECT) }?.removePrefix(EFFECT)
}

/** The connection that ends in box [to]; [over] for the upper input of a blend. */
data class Wire(val to: Int, val over: Boolean = false)

/** Column and row of a box in the drawing. */
data class Place(val column: Int, val row: Int)

/** Boxes joined into a net without circles. [last] is the box whose picture is the result. */
data class Flow(val nodes: List<Node> = emptyList(), val last: Int = SOURCE) {
    fun node(id: Int): Node? = nodes.firstOrNull { it.id == id }

    fun start(wire: Wire): Int = if (wire.to == OUTPUT) last else node(wire.to)!!.let { if (wire.over) it.over!! else it.from }

    fun wires(): List<Wire> = nodes.flatMap { n -> listOfNotNull(Wire(n.id), Wire(n.id, over = true).takeIf { n.over != null }) } + Wire(OUTPUT)

    /** Whether the picture of [id] depends on [other], or is it. */
    fun needs(id: Int, other: Int): Boolean = id == other || node(id)?.inputs.orEmpty().any { needs(it, other) }

    /** Boxes that [wire] could start from without making a circle. */
    fun startsFor(wire: Wire): List<Int> = listOf(SOURCE) + nodes.map { it.id }.filter { wire.to == OUTPUT || !needs(it, wire.to) }

    /** Lets [wire] start at another box; unchanged if that would make a circle. */
    fun connect(wire: Wire, start: Int): Flow = when {
        start !in startsFor(wire) -> this
        wire.to == OUTPUT -> copy(last = start)
        else -> copy(nodes = nodes.map { if (it.id != wire.to) it else if (wire.over) it.copy(over = start) else it.copy(from = start) })
    }

    /** Puts a new box into [wire]. A blend lays what came through the wire over the photo. Returns the flow and the new box's number. */
    fun insert(wire: Wire, type: String, seed: Int = 1): Pair<Flow, Int>? {
        val settings = descriptorOf(type) ?: return null
        if (nodes.size >= MOST_BOXES) return null
        val id = (nodes.maxOfOrNull { it.id } ?: 0) + 1
        val before = start(wire)
        val node = if (type == BLEND) Node(id, type, settings.defaults(), seed, SOURCE, before) else Node(id, type, settings.defaults(), seed, before)
        return copy(nodes = nodes + node).connect(wire, id) to id
    }

    /** Takes a box out and joins its ends; whatever then leads nowhere goes too. */
    fun remove(id: Int): Flow {
        val gone = node(id) ?: return this
        val before = gone.over ?: gone.from
        fun swap(at: Int) = if (at == id) before else at
        val left = Flow(nodes.filter { it.id != id }.map { it.copy(from = swap(it.from), over = it.over?.let(::swap)) }, swap(last))
        // Boxes that were loose before stay.
        return left.copy(nodes = left.nodes.filter { left.needs(left.last, it.id) || !needs(last, it.id) })
    }

    fun change(id: Int, values: Values): Flow = copy(nodes = nodes.map { if (it.id == id) it.copy(values = values) else it })

    /**
     * Works out the result: [draw] is called once for every box that counts, after the boxes it needs.
     * [release] gets each picture as soon as no box needs it any more, but never the photo or the result.
     */
    fun <T> run(photo: T, release: (T) -> Unit = {}, draw: (Node, from: T, over: T?) -> T): T {
        val waiting = HashMap<Int, Int>()
        for (n in nodes) if (needs(last, n.id)) for (input in n.inputs) waiting.merge(input, 1, Int::plus)
        val done = HashMap<Int, T>()
        done[SOURCE] = photo
        fun of(id: Int): T {
            if (id !in done) {
                val n = node(id)!!
                val from = of(n.from)
                val over = n.over?.let { of(it) }
                done[id] = draw(n, from, over)
                for (input in n.inputs) if (waiting.merge(input, -1, Int::plus) == 0 && input != SOURCE) release(done.getValue(input))
            }
            return done.getValue(id)
        }
        return of(last)
    }

    /** Columns by the longest way from the photo; the way through the upper inputs stays in the top row, every branch gets a row of its own. */
    fun places(): Map<Int, Place> {
        val columns = HashMap<Int, Int>()
        columns[SOURCE] = 0
        fun column(id: Int): Int = columns.getOrPut(id) { 1 + node(id)!!.inputs.maxOf(::column) }
        val rows = linkedMapOf(SOURCE to 0)
        var lowest = 0
        fun place(id: Int, row: Int) {
            if (id in rows) return
            rows[id] = row
            val n = node(id)!!
            place(n.over ?: n.from, row)
            if (n.over != null && n.from !in rows) place(n.from, ++lowest)
        }
        place(last, 0)
        for (n in nodes.sortedByDescending { column(it.id) }) if (n.id !in rows) place(n.id, ++lowest)
        val end = (nodes.maxOfOrNull { column(it.id) } ?: 0) + 1
        return rows.mapValues { (id, row) -> Place(column(id), row) } + (OUTPUT to Place(end, 0))
    }
}

/** The style and everything switched on beside it as a chain, in the order they are drawn. Mask and Depth cannot be boxes. */
fun flowOf(styleId: String, values: Values, seed: Int, effects: Map<String, Values>): Flow {
    val order = passesOf(effects).map { it.first.descriptor.id }.distinct() + listOf(TEXT.id).filter { it in effects }
    val nodes = arrayListOf(Node(1, styleBox(styleId), values, seed, SOURCE))
    for (id in order) nodes += Node(nodes.size + 1, effectBox(id), effects.getValue(id), 1, nodes.size)
    return Flow(nodes.take(MOST_BOXES), minOf(nodes.size, MOST_BOXES))
}

fun encodeFlow(flow: Flow): JSONObject = JSONObject().put("last", flow.last).put("boxes", JSONArray().apply {
    for (n in flow.nodes) put(
        JSONObject().put("id", n.id).put("type", n.type).put("seed", n.seed).put("from", n.from).putOpt("over", n.over)
            .put("settings", JSONObject().apply { n.values.all().forEach { (id, value) -> put(id, value) } }),
    )
})

/** Null if it is broken: a box of an unknown kind, a connection to nowhere, or a circle. */
fun decodeFlow(saved: JSONObject): Flow? = try {
    val boxes = saved.getJSONArray("boxes")
    val nodes = (0 until boxes.length()).map { i ->
        val box = boxes.getJSONObject(i)
        val type = box.getString("type")
        val settings = descriptorOf(type) ?: throw JSONException("unknown box $type")
        val written = box.getJSONObject("settings")
        val values = settings.settings.fold(settings.defaults()) { v, s -> written.opt(s.id)?.let { v.with(s.id, it) } ?: v }
        Node(box.getInt("id"), type, values, box.getInt("seed"), box.getInt("from"), if (type == BLEND) box.getInt("over") else null)
    }
    Flow(nodes, saved.getInt("last")).takeIf { it.isSound() }
} catch (e: JSONException) {
    null
}

private fun Flow.isSound(): Boolean {
    val ids = nodes.map { it.id }
    if (ids.any { it < 1 } || ids.toSet().size != ids.size || ids.size > MOST_BOXES) return false
    if ((nodes.flatMap { it.inputs } + last).any { it != SOURCE && it !in ids }) return false
    // Take away boxes that need nothing but what is already there; a circle never gets its turn.
    val ready = hashSetOf(SOURCE)
    while (nodes.any { it.id !in ready && ready.containsAll(it.inputs) && ready.add(it.id) }) { }
    return ready.containsAll(ids)
}
