package dev.glyphcam.export

import android.content.Context
import android.content.res.AssetManager
import android.graphics.Bitmap
import android.net.Uri
import android.provider.MediaStore
import dev.glyphcam.motion.Loop
import dev.glyphcam.photo.CropBox
import dev.glyphcam.photo.applyCrop
import dev.glyphcam.render.fitWithin
import dev.glyphcam.video.GifWriter
import dev.glyphcam.video.Mp4Writer
import dev.glyphcam.video.VideoReader
import dev.glyphcam.video.palette
import dev.glyphcam.video.phoneVideoSize
import java.io.Closeable
import java.io.File
import java.io.IOException
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

enum class ClipKind(val extension: String, val mime: String, val folder: String) {
    MP4("mp4", "video/mp4", "Movies/glyphcam"), GIF("gif", "image/gif", FOLDER)
}

const val CLIP_EDGE = 1920
private const val GIF_EDGE = 640
private const val FPS = 30

/** GIFs count in hundredths of a second. */
private const val GIF_STEP = 8

/** Longer videos would make GIFs of hundreds of megabytes. */
const val LONGEST_GIF = 15f

/** A short loop is written several times over, as many apps refuse shorter clips. */
private const val SHORTEST_CLIP = 3f

/** A finished picture of a clip; [time] in millionths of a second. */
class ClipPicture(val picture: Bitmap, val time: Long)

/** Where a clip's pictures come from. They are asked for in order; [close] when done. */
interface ClipSource : Closeable {
    /** Size of the pictures before they are fitted into the clip. */
    val width: Int
    val height: Int

    /** In millionths of a second. */
    val length: Long
    val sound: File?

    /** The next picture that is due [step] after the last; null at the end. */
    fun next(step: Long, w: Int, h: Int): ClipPicture?

    /** One picture from anywhere, before [next] is first called. */
    fun sample(part: Float, w: Int, h: Int): Bitmap
}

/** A photo whose look moves. [draw] gets the part of the loop that has passed. */
class LoopSource(photo: Bitmap, loop: Loop, private val times: Int, private val draw: (Float, Int, Int) -> Bitmap) : ClipSource {
    override val width = photo.width
    override val height = photo.height
    private val once = loop.seconds
    override val length = (once * times * 1_000_000).toLong()
    override val sound: File? = null
    private var count = 0

    override fun next(step: Long, w: Int, h: Int): ClipPicture? {
        // A whole number of pictures in every round, so the last leads into the first.
        val inRound = (once * 1_000_000 / step).roundToInt().coerceAtLeast(2)
        if (count >= inRound * times) return null
        return ClipPicture(draw(count % inRound / inRound.toFloat(), w, h), count++ * step)
    }

    override fun sample(part: Float, w: Int, h: Int) = draw(part, w, h)
    override fun close() = Unit
}

/** A video, every picture cropped and drawn. [draw] gets the picture and its time. */
class VideoSource(assets: AssetManager, private val file: File, private val box: CropBox, private val draw: (Bitmap, Long, Int, Int) -> Bitmap) : ClipSource {
    private val reader = VideoReader(assets, file)
    override val width = box.width
    override val height = box.height
    override val length = reader.length
    override val sound = file
    private var due = 0L
    private var sampled = false

    override fun next(step: Long, w: Int, h: Int): ClipPicture? {
        val frame = (if (sampled) reader.at(0) else reader.next(due)) ?: return null
        sampled = false
        // A little early is fine, or a video of just this many pictures a second would lose every other one.
        due = frame.time + step * 9 / 10
        return ClipPicture(drawn(frame.picture, frame.time, w, h), frame.time)
    }

    override fun sample(part: Float, w: Int, h: Int): Bitmap {
        sampled = true
        val time = (length * part).toLong()
        val frame = reader.at(time) ?: reader.at(0) ?: throw IOException("The video is empty")
        return drawn(frame.picture, frame.time, w, h)
    }

    private fun drawn(picture: Bitmap, time: Long, w: Int, h: Int) = draw(applyCrop(picture, box), time, w, h)
    override fun close() = reader.close()
}

/** How often a loop is written. */
fun timesFor(loop: Loop, kind: ClipKind): Int = if (kind == ClipKind.GIF) 1 else ceil(SHORTEST_CLIP / loop.seconds - 0.01f).toInt().coerceAtLeast(1)

/** Draws and saves a clip; [onPart] hears how far it is, 0..1. Gives true if a video's sound had to be left out. Nothing is left behind if it fails or is stopped. */
suspend fun exportClip(context: Context, kind: ClipKind, onPart: (Float) -> Unit, open: () -> ClipSource): Result<Boolean> = withContext(Dispatchers.Default) {
    try {
        var soundLost = false
        val collection = if (kind == ClipKind.GIF) MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY) else MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        open().use { source ->
            val told = { p: ClipPicture ->
                ensureActive()
                if (source.length > 0) onPart((p.time.toFloat() / source.length).coerceIn(0f, 1f))
            }
            saveTo(context, collection, kind.folder, kind.extension, kind.mime) { uri: Uri ->
                if (kind == ClipKind.MP4) soundLost = writeMp4(context, uri, source, told) else writeGif(context, uri, source, told)
            }
        }
        Result.success(soundLost)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    } catch (e: OutOfMemoryError) {
        Result.failure(e)
    }
}

private fun writeMp4(context: Context, uri: Uri, source: ClipSource, told: (ClipPicture) -> Unit): Boolean {
    val (w, h) = phoneVideoSize(source.width, source.height, CLIP_EDGE)
    return (context.contentResolver.openFileDescriptor(uri, "rw") ?: throw IOException("The new file could not be opened")).use { file ->
        Mp4Writer(file.fileDescriptor, w, h, FPS, source.sound).use { writer ->
            var any = false
            while (true) {
                val p = source.next(1_000_000L / FPS, w, h) ?: break
                told(p)
                writer.write(p.picture, p.time)
                p.picture.recycle()
                any = true
            }
            if (!any) throw IOException("The video is empty")
            writer.finish()
            writer.soundLost
        }
    }
}

/** How long a picture stays, in hundredths of a second. Counted from the start, so that rounding never adds up. */
internal fun gifDelay(time: Long, next: Long): Int = ((next + 5_000) / 10_000 - (time + 5_000) / 10_000).toInt().coerceAtLeast(2)

private fun writeGif(context: Context, uri: Uri, source: ClipSource, told: (ClipPicture) -> Unit) {
    val (w, h) = fitWithin(source.width, source.height, GIF_EDGE)
    fun pixels(b: Bitmap) = IntArray(w * h).also { b.getPixels(it, 0, w, 0, 0, w, h); b.recycle() }
    val colours = palette(List(6) { pixels(source.sample(it / 6f, w, h)) })
    (context.contentResolver.openOutputStream(uri) ?: throw IOException("The new file could not be opened")).buffered().use { out ->
        val writer = GifWriter(out, w, h, colours)
        var p = source.next(GIF_STEP * 10_000L, w, h) ?: throw IOException("The video is empty")
        while (true) {
            told(p)
            val now = pixels(p.picture)
            val after = source.next(GIF_STEP * 10_000L, w, h)
            writer.write(now, if (after == null) GIF_STEP else gifDelay(p.time, after.time))
            p = after ?: break
        }
        writer.finish()
    }
}
