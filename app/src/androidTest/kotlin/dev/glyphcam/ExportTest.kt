package dev.glyphcam

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.provider.MediaStore
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.glyphcam.effects.Registry
import dev.glyphcam.effects.tiles.HexMosaic
import dev.glyphcam.effects.tiles.Honeycomb
import dev.glyphcam.effects.tiles.LedMatrix
import dev.glyphcam.effects.tiles.Voxel
import dev.glyphcam.effects.character.Characters
import dev.glyphcam.export.Format
import dev.glyphcam.export.export
import dev.glyphcam.export.exportSize
import dev.glyphcam.render.Renderer
import dev.glyphcam.ui.EditorState
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExportTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val renderer = Renderer(context.assets)
    private val saved = ArrayList<Uri>()
    private val state = EditorState("characters", Characters.descriptor.defaults(), 1)

    @After fun cleanUp() {
        saved.forEach { context.contentResolver.delete(it, null, null) }
        renderer.close()
    }

    private fun entries(): Int = context.contentResolver.query(
        MediaStore.Images.Media.EXTERNAL_CONTENT_URI, arrayOf(MediaStore.Images.Media._ID),
        "${MediaStore.Images.Media.RELATIVE_PATH} = ?", arrayOf("Pictures/glyphcam/"), null,
    )!!.use { it.count }

    @Test fun exportSizes() {
        assertEquals(2048 to 1536, exportSize(4000, 3000, 1))
        assertEquals(8192 to 6144, exportSize(4000, 3000, 4))
        assertEquals(1600 to 1200, exportSize(800, 600, 2))
        assertEquals(4 to 4, exportSize(1, 1, 4))
    }

    @Test fun tilesEqualOnePass() {
        val scene = testScene(600, 450)
        for (backdrop in listOf("Blurred Image", "None (Transparent)")) {
            val values = Characters.descriptor.defaults().with("softness", 30).with("backdrop", backdrop).with("dotGrid", true)
            val whole = renderer.render(scene, Characters, values, 1500, 1125)
            val tiled = renderer.render(scene, Characters, values, 1500, 1125, maxTile = 512)
            assertTrue(backdrop, whole.sameAs(tiled))
        }
    }

    @Test fun everyStyleTilesExactly() {
        val scene = testScene(600, 450)
        for (style in Registry.styles) {
            val values = style.descriptor.defaults()
            val whole = renderer.render(scene, style, values, 900, 675)
            assertTrue(style.descriptor.id, whole.sameAs(renderer.render(scene, style, values, 900, 675, maxTile = 512)))
        }
    }

    @Test fun tilesMatchWithUnusualSettingsToo() {
        val scene = testScene(600, 450)
        val looks = listOf(
            HexMosaic to mapOf("orientation" to "Flat", "grout" to 6, "dotGrid" to true, "size" to 31),
            Honeycomb to mapOf("inkFrom" to "Photo", "size" to 27),
            Voxel to mapOf("spacingX" to 60, "spacingY" to 70, "outline" to 30, "size" to 47),
            LedMatrix to mapOf("lamp" to "Marquee", "glow" to 100, "size" to 37),
            LedMatrix to mapOf("lamp" to "RGB Stripe", "ledColour" to "Photo", "size" to 23),
        )
        for ((style, changes) in looks) {
            val values = changes.entries.fold(style.descriptor.defaults()) { v, (id, x) -> v.with(id, x) }
            val whole = renderer.render(scene, style, values, 900, 675)
            assertTrue("${style.descriptor.id} $changes", whole.sameAs(renderer.render(scene, style, values, 900, 675, maxTile = 512)))
        }
    }

    @Test fun theFirstPictureOfAStyleEqualsTheSecond() {
        val scene = testScene(600, 450)
        for (style in Registry.styles) {
            val fresh = Renderer(context.assets)
            val first = fresh.render(scene, style, style.descriptor.defaults(), 900, 675)
            val second = fresh.render(scene, style, style.descriptor.defaults(), 900, 675)
            fresh.close()
            assertTrue(style.descriptor.id, first.sameAs(second))
        }
    }

    @Test fun pngAppearsInTheGallery() {
        val uri = runBlocking {
            export(context, testScene(300, 400), state, 2, Format.PNG) { photo, s, w, h ->
                renderer.render(photo, Characters, s.values, w, h, s.seed)
            }
        }.getOrThrow().also { saved += it }
        context.contentResolver.query(
            uri, arrayOf(MediaStore.Images.Media.RELATIVE_PATH, MediaStore.Images.Media.IS_PENDING, MediaStore.Images.Media.MIME_TYPE),
            null, null, null,
        )!!.use {
            assertTrue(it.moveToFirst())
            assertEquals("Pictures/glyphcam/", it.getString(0))
            assertEquals(0, it.getInt(1))
            assertEquals("image/png", it.getString(2))
        }
        val back = context.contentResolver.openInputStream(uri).use { BitmapFactory.decodeStream(it) }
        assertEquals(600 to 800, back.width to back.height)
    }

    @Test fun jpgPutsTransparentPartsOnBlack() {
        val half = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        for (y in 0 until 64) for (x in 0 until 64) half.setPixel(x, y, if (x < 32) Color.TRANSPARENT else Color.argb(128, 255, 255, 255))
        val uri = runBlocking { export(context, half, state, 1, Format.JPG) { _, _, _, _ -> half } }.getOrThrow().also { saved += it }
        val back = context.contentResolver.openInputStream(uri).use { BitmapFactory.decodeStream(it) }
        assertEquals(0f, Color.green(back.getPixel(8, 32)).toFloat(), 4f)
        assertEquals(128f, Color.green(back.getPixel(56, 32)).toFloat(), 4f)
    }

    @Test fun runningOutOfMemoryIsAFailureNotACrash() {
        val before = entries()
        val result = runBlocking { export(context, testScene(300, 400), state, 4, Format.PNG) { _, _, _, _ -> throw OutOfMemoryError("test") } }
        assertTrue(result.exceptionOrNull() is OutOfMemoryError)
        assertEquals(before, entries())
    }
}
