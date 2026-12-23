package dev.glyphcam

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.glyphcam.photo.exifRotate
import dev.glyphcam.photo.loadPhoto
import java.io.File
import java.io.IOException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PhotoLoaderTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    /** Black, with the top-left quarter-height square white. */
    private fun marked(w: Int, h: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.BLACK)
        canvas.drawRect(0f, 0f, h / 2f, h / 2f, Paint().apply { color = Color.WHITE })
        return bitmap
    }

    private fun jpeg(name: String, bitmap: Bitmap, orientation: Int? = null): Uri {
        val file = File(context.cacheDir, name)
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 100, it) }
        if (orientation != null) ExifInterface(file).apply {
            setAttribute(ExifInterface.TAG_ORIENTATION, orientation.toString())
            saveAttributes()
        }
        return Uri.fromFile(file)
    }

    private fun load(uri: Uri) = runBlocking { loadPhoto(context.contentResolver, uri) }

    /** Which corners are bright, in the order top-left, top-right, bottom-left, bottom-right. */
    private fun brightCorners(b: Bitmap) = listOf(
        b.getPixel(0, 0), b.getPixel(b.width - 1, 0),
        b.getPixel(0, b.height - 1), b.getPixel(b.width - 1, b.height - 1),
    ).map { Color.green(it) > 128 }

    @Test fun orientation6IsTurnedUpright() {
        val photo = load(jpeg("o6.jpg", marked(8, 4), 6))
        assertEquals(4 to 8, photo.width to photo.height)
        assertEquals(listOf(false, true, false, false), brightCorners(photo))
    }

    @Test fun orientation8IsTurnedUpright() {
        val photo = load(jpeg("o8.jpg", marked(8, 4), 8))
        assertEquals(4 to 8, photo.width to photo.height)
        assertEquals(listOf(false, false, true, false), brightCorners(photo))
    }

    @Test fun hugePhotoIsReduced() {
        val big = Bitmap.createBitmap(8000, 6000, Bitmap.Config.RGB_565)
        val uri = jpeg("big.jpg", big)
        big.recycle()
        val photo = load(uri)
        assertTrue("${photo.width}x${photo.height}", maxOf(photo.width, photo.height) <= 4096)
        assertEquals(4f / 3f, photo.width.toFloat() / photo.height, 0.01f)
    }

    @Test fun resultIsSoftwareArgb() {
        val photo = load(jpeg("plain.jpg", marked(8, 4)))
        assertEquals(Bitmap.Config.ARGB_8888, photo.config)
    }

    @Test fun nonImageFails() {
        val file = File(context.cacheDir, "text.txt").apply { writeText("not a picture") }
        assertThrows(IOException::class.java) { load(Uri.fromFile(file)) }
    }

    @Test fun missingFileFails() {
        assertThrows(IOException::class.java) { load(Uri.fromFile(File(context.cacheDir, "absent.jpg"))) }
    }

    @Test fun exifRotateMovesTheMarkedCorner() {
        assertEquals(listOf(true, false, false, false), brightCorners(exifRotate(marked(8, 4), 1)))
        assertEquals(listOf(false, true, false, false), brightCorners(exifRotate(marked(8, 4), 2)))
        assertEquals(listOf(false, false, false, true), brightCorners(exifRotate(marked(8, 4), 3)))
        assertEquals(listOf(false, true, false, false), brightCorners(exifRotate(marked(8, 4), 6)))
        assertEquals(listOf(false, false, true, false), brightCorners(exifRotate(marked(8, 4), 8)))
    }
}
