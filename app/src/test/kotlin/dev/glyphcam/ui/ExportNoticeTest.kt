package dev.glyphcam.ui

import dev.glyphcam.export.FOLDER
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExportNoticeTest {
    private val failed = ExportState.Failed("8192 × 6144 could not be saved: not enough memory", 3)

    @Test fun aFailureIsShownInTheEditorWhenTheSheetIsClosed() = assertEquals(failed.message, exportNotice(failed, sheetOpen = false))
    @Test fun savingAndSavedAreShownToo() {
        assertEquals("Saving…", exportNotice(ExportState.Working, sheetOpen = false))
        assertEquals("Saved to Pictures/glyphcam", exportNotice(ExportState.Saved(FOLDER), sheetOpen = false))
    }
    @Test fun nothingIsSaidTwiceOrWithoutReason() {
        assertNull(exportNotice(failed, sheetOpen = true))
        assertNull(exportNotice(ExportState.Idle, sheetOpen = false))
    }
}
