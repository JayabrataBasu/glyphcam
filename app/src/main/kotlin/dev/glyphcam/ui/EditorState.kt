package dev.glyphcam.ui

import dev.glyphcam.effects.EffectDescriptor
import dev.glyphcam.effects.Style
import dev.glyphcam.effects.Values
import dev.glyphcam.effects.post.ADDITIONS
import dev.glyphcam.effects.post.MaskShape
import dev.glyphcam.effects.post.decodeShapes
import dev.glyphcam.effects.post.encodeShapes
import dev.glyphcam.flow.Flow
import dev.glyphcam.flow.decodeFlow
import dev.glyphcam.flow.encodeFlow
import org.json.JSONException
import org.json.JSONObject

/** Everything that decides how the photo looks. */
data class EditorState(
    val styleId: String, val values: Values, val seed: Int,
    /** Settings of everything switched on beside the style, by id: effects, Color, Blur, Lights, Mask and Text. */
    val effects: Map<String, Values> = emptyMap(),
    val mask: List<MaskShape> = emptyList(),
    /** Boxes joined together; while there is one, it is drawn instead of everything above. */
    val flow: Flow? = null,
)

private const val HISTORY_LIMIT = 50

/** Undo and redo: the last 50 states. */
class History(initial: EditorState) {
    private val states = ArrayList<EditorState>().apply { add(initial) }
    private var current = 0

    val shown: EditorState get() = states[current]
    val canUndo get() = current > 0
    val canRedo get() = current < states.size - 1

    fun push(s: EditorState) {
        if (s == states[current]) return
        while (states.size > current + 1) states.removeAt(states.size - 1)
        states += s
        if (states.size > HISTORY_LIMIT) states.removeAt(0)
        current = states.size - 1
    }

    fun undo(): EditorState {
        if (canUndo) current--
        return states[current]
    }

    fun redo(): EditorState {
        if (canRedo) current++
        return states[current]
    }
}

/** The look as JSON. Every setting is written down, so that it stays the same when a later version changes a default. */
fun encodeState(s: EditorState): String = JSONObject()
    .put("version", 1)
    .put("style", s.styleId)
    .put("seed", s.seed)
    .put("settings", JSONObject().apply { s.values.all().forEach { (id, value) -> put(id, value) } })
    .put("effects", JSONObject().apply {
        for ((id, values) in s.effects) put(id, JSONObject().apply { values.all().forEach { (key, value) -> put(key, value) } })
    })
    .put("mask", encodeShapes(s.mask))
    .putOpt("flow", s.flow?.let(::encodeFlow))
    .toString()

private fun EffectDescriptor.read(saved: JSONObject): Values = settings.fold(defaults()) { values, setting ->
    saved.opt(setting.id)?.let { values.with(setting.id, it) } ?: values
}

/** Null if the text is broken or the style is unknown. Settings this version does not know are ignored. */
fun decodeState(json: String, registry: List<Style>): EditorState? = try {
    val root = JSONObject(json)
    val id = root.getString("style")
    val settings = root.getJSONObject("settings")
    registry.firstOrNull { it.descriptor.id == id }?.let { style ->
        val effects = root.optJSONObject("effects") ?: JSONObject()
        EditorState(
            id, style.descriptor.read(settings), root.getInt("seed"),
            ADDITIONS.mapNotNull { effect -> effects.optJSONObject(effect.id)?.let { effect.id to effect.read(it) } }.toMap(),
            root.optJSONArray("mask")?.let(::decodeShapes) ?: emptyList(),
            root.optJSONObject("flow")?.let(::decodeFlow),
        )
    }
} catch (e: JSONException) {
    null
}
