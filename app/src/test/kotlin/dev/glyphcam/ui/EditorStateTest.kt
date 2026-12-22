package dev.glyphcam.ui

import dev.glyphcam.effects.Registry
import dev.glyphcam.effects.character.Characters
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorStateTest {
    private fun state(size: Int) =
        EditorState("characters", Characters.descriptor.defaults().with("size", size), seed = 1)

    @Test fun undoThenRedoReturnsTheSameState() {
        val history = History(state(10))
        history.push(state(20))
        assertEquals(state(10), history.undo())
        assertEquals(state(20), history.redo())
    }

    @Test fun undoAndRedoStopAtTheEnds() {
        val history = History(state(10))
        assertFalse(history.canUndo)
        assertFalse(history.canRedo)
        assertEquals(state(10), history.undo())
        assertEquals(state(10), history.redo())
    }

    @Test fun pushAfterUndoDropsTheRedoBranch() {
        val history = History(state(10))
        history.push(state(20))
        history.undo()
        history.push(state(30))
        assertFalse(history.canRedo)
        assertEquals(state(30), history.redo())
        assertEquals(state(10), history.undo())
    }

    @Test fun pushingTheSameStateAddsNothing() {
        val history = History(state(10))
        history.push(state(10))
        assertFalse(history.canUndo)
    }

    @Test fun historyKeepsFifty() {
        val history = History(state(3))
        for (size in 4..80) history.push(state(size))
        var steps = 0
        while (history.canUndo) { history.undo(); steps++ }
        assertEquals(49, steps)
        assertEquals(state(31), history.undo())
    }

    @Test fun savedStateComesBack() {
        val changed = Characters.descriptor.defaults()
            .with("size", 33).with("invert", true).with("backdrop", "Solid Black").with("chars", "🙂\"\\ \n")
        val s = EditorState("characters", changed, seed = 77)
        assertEquals(s, decodeState(encodeState(s), Registry.styles))
    }

    @Test fun badInputGivesNull() {
        assertNull(decodeState("""{"version":1,"style":"nope","seed":1,"settings":{}}""", Registry.styles))
        for (broken in listOf("", "{", "[]", "null", "{}")) assertNull(broken, decodeState(broken, Registry.styles))
    }

    @Test fun unknownAndUnusableSettingsAreIgnored() {
        val s = decodeState(
            """{"version":1,"style":"characters","seed":5,"settings":{"size":500,"future":3,"invert":"yes","blend":"Bogus"}}""",
            Registry.styles,
        )!!
        assertEquals(EditorState("characters", Characters.descriptor.defaults().with("size", 80), 5), s)
    }

    /** So that a look stays the same when a later version changes a default. */
    @Test fun everySettingIsSaved() {
        val json = JSONObject(encodeState(state(20))).getJSONObject("settings")
        assertEquals(20, json.getInt("size"))
        assertEquals(Characters.descriptor.settings.map { it.id }.toSet(), json.keys().asSequence().toSet())
    }
}
