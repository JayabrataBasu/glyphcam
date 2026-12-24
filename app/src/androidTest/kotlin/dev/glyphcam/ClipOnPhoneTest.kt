package dev.glyphcam

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.glyphcam.depth.Depth
import dev.glyphcam.depth.DepthSource
import dev.glyphcam.effects.Choice
import dev.glyphcam.effects.Registry
import dev.glyphcam.effects.post.ANIMATION
import dev.glyphcam.effects.post.DEPTH
import dev.glyphcam.export.ClipKind
import dev.glyphcam.export.LoopSource
import dev.glyphcam.export.VideoSource
import dev.glyphcam.export.exportClip
import dev.glyphcam.flow.Flow
import dev.glyphcam.flow.OUTPUT
import dev.glyphcam.flow.Wire
import dev.glyphcam.flow.styleBox
import dev.glyphcam.motion.Loop
import dev.glyphcam.photo.CropBox
import dev.glyphcam.render.FlowDrawer
import dev.glyphcam.render.MovingDrawer
import dev.glyphcam.render.Renderer
import dev.glyphcam.render.drawLook
import dev.glyphcam.ui.EditorState
import dev.glyphcam.ui.EditorViewModel
import dev.glyphcam.ui.ExportState
import dev.glyphcam.ui.Screen
import dev.glyphcam.video.Mp4Writer
import dev.glyphcam.video.VideoReader
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.sin
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Moving looks, and videos written and read by the phone's own chips. */
@RunWith(AndroidJUnit4::class)
class ClipOnPhoneTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val renderer = Renderer(context.assets)
    private val moving = MovingDrawer(renderer, context.assets, FlowDrawer(renderer, context.assets))
    private val scene = testScene(300, 400)
    private val files = ArrayList<File>()

    // Near on the left, far on the right.
    private val slope = DepthSource { Depth(FloatArray(40 * 30) { it % 40 / 39f }, 40, 30) }

    @After fun close() { renderer.close(); files.forEach { it.delete() } }

    private fun file(name: String) = File(context.cacheDir, name).also { it.delete(); files += it }
    private fun look(id: String) = Registry.styles.first { it.descriptor.id == id }.descriptor.let { EditorState(it.id, it.defaults(), 1) }
    private fun draw(state: EditorState, phase: Float) = moving.draw(scene, state, 540, 720, phase, slope)
    private fun difference(a: Bitmap, b: Bitmap): Double {
        fun pixels(p: Bitmap) = IntArray(p.width * p.height).also { p.getPixels(it, 0, p.width, 0, 0, p.width, p.height) }
        val x = pixels(a); val y = pixels(b)
        return x.indices.sumOf { i -> listOf(16, 8, 0).sumOf { abs((x[i] shr it and 0xFF) - (y[i] shr it and 0xFF)) } } / (3.0 * x.size)
    }

    @Test fun everyMotionMovesAndHasNoSeam() {
        val settings = (ANIMATION.settings.first { it.id == "preset" } as Choice).options.map { ANIMATION.defaults().with("preset", it) } +
            (ANIMATION.settings.first { it.id == "direction" } as Choice).options.map { ANIMATION.defaults().with("type", "Shimmer").with("direction", it) }
        val wrong = ArrayList<String>()
        for (id in listOf("ascii", "halftone").map { w -> Registry.styles.firstOrNull { it.descriptor.id == w }?.descriptor?.id ?: Registry.styles.first().descriptor.id }) for (v in settings) {
            val state = look(id).copy(effects = mapOf(ANIMATION.id to v))
            val start = draw(state, 0f)
            val seam = difference(start, draw(state, 1f))
            val most = listOf(0.3f, 0.5f, 0.7f).maxOf { difference(start, draw(state, it)) }
            if (seam > 0.01) wrong += "$id $v: seam $seam"
            if (most < 0.3) wrong += "$id $v: moves only $most"
        }
        assertEquals(emptyList<String>(), wrong)
    }

    @Test fun motionWithoutStrengthIsTheLookItself() {
        for (style in listOf(Registry.styles.first().descriptor.id, "halftone")) {
            val still = drawLook(renderer, context.assets, scene, look(style), 540, 720)
            val state = look(style).copy(effects = mapOf(ANIMATION.id to ANIMATION.defaults().with("intensity", 0)))
            assertTrue(style, difference(still, draw(state, 0.4f)) < 0.6)
        }
    }

    @Test fun aFlowMovesToo() {
        val flow = Flow().insert(Wire(OUTPUT), styleBox("halftone"))!!.first
        val state = look("comic").copy(flow = flow, effects = mapOf(ANIMATION.id to ANIMATION.defaults()))
        assertTrue(difference(draw(state, 0f), draw(state, 0.5f)) > 0.3)
    }

    @Test fun parallaxMovesNearAndFarApart() {
        val state = look("posterize").copy(effects = mapOf(DEPTH.id to DEPTH.defaults().with("parallax", 100)))
        val left = draw(state, 0.25f)
        val right = draw(state, 0.75f)
        assertTrue(difference(left, right) > 1)
        assertTrue(difference(draw(state, 0f), draw(state, 1f)) < 0.5)
    }

    /** Red, then green, then blue, [each] pictures long; the upper left quarter is white. */
    private fun colour(i: Int, each: Int) = listOf(Color.RED, Color.GREEN, Color.BLUE)[(i / each).coerceAtMost(2)]
    private fun picture(w: Int, h: Int, colour: Int) = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
        eraseColor(colour)
        Canvas(this).drawRect(0f, 0f, w / 2f, h / 2f, Paint().apply { color = Color.WHITE })
    }

    private fun video(name: String, w: Int = 320, h: Int = 240, sound: File? = null): File = file(name).also { f ->
        RandomAccessFile(f, "rw").use { out ->
            Mp4Writer(out.fd, w, h, 30, sound).use { m ->
                for (i in 0 until 60) m.write(picture(w, h, colour(i, 20)), i * 1_000_000L / 30)
                m.finish()
                assertFalse(m.soundLost)
            }
        }
    }

    private fun assertColour(what: String, wanted: Int, got: Int) =
        assertTrue("$what: ${Integer.toHexString(got)} instead of ${Integer.toHexString(wanted)}", listOf(16, 8, 0).all { abs((wanted shr it and 0xFF) - (got shr it and 0xFF)) < 24 })

    @Test fun aVideoComesBackAsItWasWritten() {
        VideoReader(context.assets, video("a.mp4")).use { reader ->
            assertEquals(2_000_000.0, reader.length.toDouble(), 70_000.0)
            var count = 0
            while (true) {
                val f = reader.next() ?: break
                assertEquals(320 to 240, f.picture.width to f.picture.height)
                assertEquals(count * 1_000_000.0 / 30, f.time.toDouble(), 1_000.0)
                assertColour("picture $count", colour(count, 20), f.picture.getPixel(240, 180))
                assertColour("corner of $count", Color.WHITE, f.picture.getPixel(60, 60))
                count++
            }
            assertEquals(60, count)
            // Jumping, also after the end and backwards.
            for ((time, wanted) in listOf(1_000_000L to Color.GREEN, 1_700_000L to Color.BLUE, 100_000L to Color.RED)) {
                val f = reader.at(time)!!
                assertEquals(time.toDouble(), f.time.toDouble(), 34_000.0)
                assertColour("at $time", wanted, f.picture.getPixel(240, 180))
            }
        }
    }

    @Test fun openingAgainAndAgainNeverGivesBlack() {
        val file = video("again.mp4", 640, 480)
        repeat(12) { VideoReader(context.assets, file).use { r -> assertColour("opening $it", Color.RED, r.next()!!.picture.getPixel(480, 360)) } }
    }

    /** The pieces of [from] in a new file, turned by [degrees]. */
    private fun turned(from: File, degrees: Int): File = file("turned.mp4").also { to ->
        val extractor = MediaExtractor().apply { setDataSource(from.path); selectTrack(0) }
        val muxer = MediaMuxer(to.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4).apply { setOrientationHint(degrees) }
        val track = muxer.addTrack(extractor.getTrackFormat(0))
        muxer.start()
        val buffer = ByteBuffer.allocate(1 shl 20)
        while (true) {
            val size = extractor.readSampleData(buffer, 0)
            if (size < 0) break
            muxer.writeSampleData(track, buffer, MediaCodec.BufferInfo().apply { set(0, size, extractor.sampleTime, if (extractor.sampleFlags and 1 != 0) 1 else 0) })
            extractor.advance()
        }
        muxer.stop(); muxer.release(); extractor.release()
    }

    @Test fun videosFilmedUprightAreShownUpright() {
        val from = video("b.mp4")
        VideoReader(context.assets, turned(from, 90)).use {
            val p = it.next()!!.picture
            assertEquals(240 to 320, p.width to p.height)
            assertColour("a quarter to the right brings the upper left to the upper right", Color.WHITE, p.getPixel(180, 60))
            assertColour("upper left", Color.RED, p.getPixel(60, 60))
        }
    }

    /** Two seconds of a tone. */
    private fun tone(): File = file("tone.m4a").also { f ->
        val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, 44_100, 1).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, 96_000)
        }
        val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC).apply { configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE); start() }
        val muxer = MediaMuxer(f.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        val info = MediaCodec.BufferInfo()
        var sample = 0
        var track = -1
        var fed = false
        while (true) {
            val i = if (fed) -1 else codec.dequeueInputBuffer(10_000)
            if (i >= 0) {
                val buffer = codec.getInputBuffer(i)!!.order(java.nio.ByteOrder.LITTLE_ENDIAN)
                val n = minOf(buffer.remaining() / 2, 88_200 - sample)
                val time = sample * 1_000_000L / 44_100
                repeat(n) { buffer.putShort((8000 * sin(sample++ * 0.06)).toInt().toShort()) }
                fed = sample >= 88_200
                codec.queueInputBuffer(i, 0, n * 2, time, if (fed) MediaCodec.BUFFER_FLAG_END_OF_STREAM else 0)
            }
            val o = codec.dequeueOutputBuffer(info, 10_000)
            if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) { track = muxer.addTrack(codec.outputFormat); muxer.start() }
            if (o < 0) continue
            if (info.size > 0 && info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) muxer.writeSampleData(track, codec.getOutputBuffer(o)!!, info)
            codec.releaseOutputBuffer(o, false)
            if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
        }
        codec.stop(); codec.release(); muxer.stop(); muxer.release()
    }

    private fun soundLength(f: File): Long {
        val e = MediaExtractor().apply { setDataSource(f.path) }
        val i = (0 until e.trackCount).firstOrNull { e.getTrackFormat(it).getString(MediaFormat.KEY_MIME)!!.startsWith("audio/") } ?: return -1
        e.selectTrack(i)
        var last = 0L
        while (e.sampleTime >= 0) { last = e.sampleTime; e.advance() }
        return last.also { e.release() }
    }

    private fun copyOf(uri: Uri, name: String) = file(name).also { f -> context.contentResolver.openInputStream(uri)!!.use { i -> f.outputStream().use { i.copyTo(it) } } }

    /** The file saved last in the gallery, copied; the gallery's own is removed again. */
    private fun taken(kind: ClipKind): File {
        val table = if (kind == ClipKind.GIF) android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI else android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        val id = context.contentResolver.query(table, arrayOf("_id"), "owner_package_name = ?", arrayOf(context.packageName), "_id DESC")!!.use { it.moveToFirst(); it.getLong(0) }
        val uri = android.content.ContentUris.withAppendedId(table, id)
        return copyOf(uri, "taken.${kind.extension}").also { context.contentResolver.delete(uri, null, null) }
    }

    @Test fun aVideoIsConvertedWithItsSound() = runBlocking {
        val from = video("c.mp4", sound = tone())
        assertTrue("the test's own video has sound", soundLength(from) > 1_800_000)
        val parts = ArrayList<Float>()
        val lost = exportClip(context, ClipKind.MP4, { parts += it }) {
            // Only the lower right quarter, with red and blue changed over.
            VideoSource(context.assets, from, CropBox(160, 120, 160, 120, 0)) { frame, _, w, h ->
                val p = frame.getPixel(80, 60)
                Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.rgb(Color.blue(p), Color.green(p), Color.red(p))) }
            }
        }.getOrThrow()
        assertFalse(lost)
        val made = taken(ClipKind.MP4)
        assertTrue("${soundLength(made)}", abs(soundLength(made) - soundLength(from)) < 120_000)
        assertTrue(parts.size == 60 && parts.last() > 0.9f)
        VideoReader(context.assets, made).use { r ->
            assertColour("first", Color.BLUE, r.next()!!.picture.getPixel(80, 60))
            assertColour("last", Color.RED, r.at(1_900_000)!!.picture.getPixel(80, 60))
        }
    }

    @Test fun loopsAreSavedAsVideoAndGif() = runBlocking {
        val loop = Loop(1f, 1, 0)
        val draw = { phase: Float, w: Int, h: Int -> picture(w, h, colour((phase * 30).toInt(), 10)) }
        exportClip(context, ClipKind.MP4, {}) { LoopSource(scene, loop, 3, draw) }.onFailure { throw it }
        VideoReader(context.assets, taken(ClipKind.MP4)).use { r ->
            var count = 0
            while (r.next() != null) count++
            assertEquals(90, count)
        }
        exportClip(context, ClipKind.GIF, {}) { LoopSource(scene, loop, 1, draw) }.onFailure { throw it }
        val gif = taken(ClipKind.GIF)
        val movie = android.graphics.ImageDecoder.decodeDrawable(android.graphics.ImageDecoder.createSource(gif))
        assertTrue("the phone sees a moving picture", movie is android.graphics.drawable.AnimatedImageDrawable)
        assertEquals(300 to 400, movie.intrinsicWidth to movie.intrinsicHeight)
    }

    private fun until(what: String, seconds: Int = 30, done: () -> Boolean) {
        val end = System.nanoTime() + seconds * 1_000_000_000L
        while (System.nanoTime() < end) {
            var ok = false
            instrumentation.runOnMainSync { ok = done() }
            if (ok) return
            Thread.sleep(50)
        }
        throw AssertionError("waited in vain: $what")
    }

    @Test fun aVideoIsOpenedPlayedAndSavedByTheEditor() {
        val from = video("d.mp4")
        lateinit var vm: EditorViewModel
        val on = { block: () -> Unit -> instrumentation.runOnMainSync(block) }
        on { vm = EditorViewModel(context.applicationContext as Application, SavedStateHandle()) }
        // As from the gallery: a file whose kind the phone knows.
        val uri = context.contentResolver.insert(android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI, android.content.ContentValues().apply {
            put("_display_name", "glyphcam_test.mp4"); put("mime_type", "video/mp4")
        })!!
        try {
            context.contentResolver.openOutputStream(uri)!!.use { o -> from.inputStream().use { it.copyTo(o) } }
            on { vm.open(uri) }
            until("the crop screen") { vm.screen == Screen.CROP }
            on { assertNotNull(vm.clip); vm.crop(vm.cropDraft!!.box) }
            until("the first picture") { vm.preview != null }
            on { assertFalse("videos wait to be started", vm.playing); vm.playOrPause() }
            until("the video moves on") { vm.position > 0.5f }
            on { vm.playOrPause(); vm.seek(1f) }
            until("the jump") { abs(vm.position - 1f) < 0.05f }
            on { assertColour("at one second", Color.GREEN, vm.source!!.getPixel(240, 180)); vm.exportClip(ClipKind.MP4) }
            until("the saved video", 120) { !vm.exportState.let { it is ExportState.Converting } }
            on { assertTrue("${vm.exportState}", vm.exportState is ExportState.Saved) }
            VideoReader(context.assets, taken(ClipKind.MP4)).use { assertNotNull(it.next()) }
        } finally {
            context.contentResolver.delete(uri, null, null)
            on { while (vm.screen != Screen.START) vm.back() }
        }
    }
}
