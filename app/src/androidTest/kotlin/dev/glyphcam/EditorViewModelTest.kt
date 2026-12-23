package dev.glyphcam

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.glyphcam.export.Format
import dev.glyphcam.photo.CropBox
import dev.glyphcam.ui.EditorState
import dev.glyphcam.ui.EditorViewModel
import dev.glyphcam.ui.ExportState
import dev.glyphcam.ui.Screen
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EditorViewModelTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val app = instrumentation.targetContext.applicationContext as Application

    private fun photo(): Uri {
        val file = File(app.cacheDir, "vm.png")
        file.outputStream().use { testScene(400, 300).compress(Bitmap.CompressFormat.PNG, 100, it) }
        return Uri.fromFile(file)
    }

    private fun <T> onMain(block: () -> T): T {
        var result: Result<T>? = null
        instrumentation.runOnMainSync { result = runCatching(block) }
        return result!!.getOrThrow()
    }

    private fun waitFor(what: String, condition: () -> Boolean) {
        val end = System.currentTimeMillis() + 5000
        while (!onMain(condition)) {
            assertTrue("timed out waiting for $what", System.currentTimeMillis() < end)
            Thread.sleep(10)
        }
    }

    private fun openInEditor(vm: EditorViewModel) {
        onMain { vm.open(photo()) }
        waitFor("the crop screen") { vm.screen == Screen.CROP }
        onMain { vm.crop(CropBox(0, 0, 200, 300, 0)) }
        waitFor("a preview") { vm.preview != null }
    }

    @Test fun everythingComesBackAfterAndroidClosesTheApp() {
        val saved = SavedStateHandle()
        val first = onMain { EditorViewModel(app, saved) }
        openInEditor(first)
        onMain { first.edit("size", 40); first.commit() }

        val copy = SavedStateHandle(saved.keys().associateWith { saved.get<Any?>(it) })
        val second = onMain { EditorViewModel(app, copy) }
        waitFor("the restored preview") { second.preview != null }
        assertEquals(Screen.EDIT, second.screen)
        assertEquals(40, second.state.values.int("size"))
        assertEquals(200 to 300, second.preview!!.width to second.preview!!.height)
    }

    @Test fun failedRenderKeepsTheLastPreviewAndSaysSo() {
        var fail = false
        val draw = { photo: Bitmap, _: EditorState, _: Int, _: Int ->
            if (fail) throw OutOfMemoryError("test") else photo.copy(Bitmap.Config.ARGB_8888, false)
        }
        val vm = onMain { EditorViewModel(app, SavedStateHandle(), draw) }
        openInEditor(vm)
        val good = vm.preview
        fail = true
        onMain { vm.edit("size", 50) }
        waitFor("the message") { vm.message != null }
        assertSame(good, vm.preview)
        fail = false
        onMain { vm.edit("size", 51) }
        waitFor("a new preview") { vm.preview !== good }
        assertNull(vm.message)
    }

    @Test fun oneUndoStepPerSliderRelease() {
        val vm = onMain { EditorViewModel(app, SavedStateHandle()) }
        openInEditor(vm)
        onMain {
            for (size in 12..30) vm.edit("size", size)
            vm.commit()
            vm.undo()
        }
        assertEquals(11, vm.state.values.int("size"))
        onMain { vm.redo() }
        assertEquals(30, vm.state.values.int("size"))
    }

    @Test fun failedExportNamesTheSizeAndOffersASmallerOne() {
        val draw = { photo: Bitmap, _: EditorState, w: Int, _: Int ->
            if (w > 300) throw OutOfMemoryError("test") else photo.copy(Bitmap.Config.ARGB_8888, false)
        }
        val vm = onMain { EditorViewModel(app, SavedStateHandle(), draw) }
        openInEditor(vm)
        onMain { vm.export(3, Format.PNG) }
        waitFor("the export to fail") { vm.exportState is ExportState.Failed }
        val failed = vm.exportState as ExportState.Failed
        assertTrue(failed.message, "600 × 900" in failed.message)
        assertEquals(2, failed.smallerScale)
    }

    @Test fun unreadablePhotoReturnsToTheStartWithAMessage() {
        val vm = onMain { EditorViewModel(app, SavedStateHandle()) }
        val text = File(app.cacheDir, "bad.txt").apply { writeText("no") }
        onMain { vm.open(Uri.fromFile(text)) }
        waitFor("the message") { vm.message != null }
        assertEquals(Screen.START, vm.screen)
        assertNotNull(vm.message)
    }
}
