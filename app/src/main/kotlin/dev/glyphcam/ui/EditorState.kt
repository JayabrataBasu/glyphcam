package dev.glyphcam.ui

import dev.glyphcam.effects.Style
import dev.glyphcam.effects.Values
import org.json.JSONException
import org.json.JSONObject

/** Everything that decides how the photo looks. */
data class EditorState(val styleId: String, val values: Values, val seed: Int)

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

/** The style and its changed settings as JSON. */
fun encodeState(s: EditorState): String = JSONObject()
    .put("version", 1)
    .put("style", s.styleId)
    .put("seed", s.seed)
    .put("settings", JSONObject().apply { s.values.changes().forEach { (id, value) -> put(id, value) } })
    .toString()

/** Null if the text is broken or the style is unknown. Settings this version does not know are ignored. */
fun decodeState(json: String, registry: List<Style>): EditorState? = try {
    val root = JSONObject(json)
    val id = root.getString("style")
    val settings = root.getJSONObject("settings")
    registry.firstOrNull { it.descriptor.id == id }?.let { style ->
        val values = style.descriptor.settings.fold(style.descriptor.defaults()) { values, setting ->
            settings.opt(setting.id)?.let { values.with(setting.id, it) } ?: values
        }
        EditorState(id, values, root.getInt("seed"))
    }
} catch (e: JSONException) {
    null
}
