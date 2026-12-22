package dev.glyphcam.ui

import android.util.AtomicFile
import dev.glyphcam.effects.Style
import java.io.File
import java.io.IOException
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

data class SavedLook(val id: Long, val name: String, val state: EditorState)

/** What the user keeps: looks, newest first, and favourite styles. */
data class Kept(val looks: List<SavedLook> = emptyList(), val favourites: Set<String> = emptySet())

fun encodeKept(kept: Kept): String = JSONObject()
    .put("version", 1)
    .put("looks", JSONArray().apply {
        for (look in kept.looks) put(JSONObject().put("id", look.id).put("name", look.name).put("look", JSONObject(encodeState(look.state))))
    })
    .put("favourites", JSONArray(kept.favourites.toList()))
    .toString()

/** Null if the text is broken. A look whose style this version does not have is left out. */
fun decodeKept(json: String, registry: List<Style>): Kept? = try {
    val root = JSONObject(json)
    val looks = root.getJSONArray("looks")
    val favourites = root.getJSONArray("favourites")
    Kept(
        (0 until looks.length()).mapNotNull { i ->
            val look = looks.getJSONObject(i)
            decodeState(look.getJSONObject("look").toString(), registry)?.let { SavedLook(look.getLong("id"), look.getString("name"), it) }
        },
        (0 until favourites.length()).map { favourites.getString(it) }.toSet(),
    )
} catch (e: JSONException) {
    null
}

/** Keeps [Kept] in one file that is replaced as a whole, so that it is never left half-written. */
class LooksStore(file: File, private val registry: List<Style>) {
    private val file = AtomicFile(file)

    fun load(): Kept = try {
        decodeKept(file.readFully().decodeToString(), registry) ?: Kept()
    } catch (e: IOException) {
        Kept()
    }

    fun save(kept: Kept) {
        val stream = file.startWrite()
        try {
            stream.write(encodeKept(kept).toByteArray())
            file.finishWrite(stream)
        } catch (e: IOException) {
            file.failWrite(stream)
            throw e
        }
    }
}

/** Styles whose name or category contains every word of [search], in one [category] or, if null, in all. */
fun findStyles(styles: List<Style>, search: String, category: String?): List<Style> {
    val words = search.trim().lowercase().split(' ').filter { it.isNotEmpty() }
    return styles.filter { style ->
        val d = style.descriptor
        (category == null || d.category == category) && words.all { it in "${d.name} ${d.category}".lowercase() }
    }
}
