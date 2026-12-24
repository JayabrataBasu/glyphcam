package dev.glyphcam.video

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import dev.glyphcam.photo.CropBox
import dev.glyphcam.photo.applyCrop
import dev.glyphcam.photo.turnedSize
import java.io.Closeable
import java.io.File
import java.io.IOException

/** A picture of a video and when it is shown, in millionths of a second from the start. */
class Frame(val picture: Bitmap, val time: Long)

private const val WAIT = 10_000L

/** Reads a video picture by picture, upright. Pictures larger than [longEdge] are read at a half, a third and so on. Not for the UI thread. */
class VideoReader(assets: AssetManager, file: File, private val longEdge: Int = 1920) : Closeable {
    private val extractor = MediaExtractor()
    private val codec: MediaCodec
    private val catcher: PictureCatcher
    private val turns: Int
    private var allRead = false
    private var allShown = false
    private var first = -1L

    /** Length in millionths of a second. */
    val length: Long

    init {
        try {
            extractor.setDataSource(file.path)
            val track = (0 until extractor.trackCount).firstOrNull { extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME).orEmpty().startsWith("video/") }
                ?: throw IOException("There are no moving pictures in this file")
            extractor.selectTrack(track)
            val format = extractor.getTrackFormat(track)
            turns = (if (format.containsKey(MediaFormat.KEY_ROTATION)) format.getInteger(MediaFormat.KEY_ROTATION) else 0) / 90 and 3
            length = if (format.containsKey(MediaFormat.KEY_DURATION)) format.getLong(MediaFormat.KEY_DURATION) else 0
            // Never set KEY_COLOR_TRANSFER_REQUEST: with it the Galaxy A17 gives black pictures, not always but often.
            // Turning is done here, the same way on every phone.
            format.setInteger(MediaFormat.KEY_ROTATION, 0)
            catcher = PictureCatcher(assets)
            var made: MediaCodec? = null
            try {
                made = MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME)!!)
                made.configure(format, catcher.surface, null, 0)
                made.start()
            } catch (e: Exception) {
                made?.release()
                catcher.close()
                throw e
            }
            codec = made
        } catch (e: RuntimeException) {
            extractor.release()
            throw IOException("This kind of video cannot be read on this phone", e)
        } catch (e: IOException) {
            extractor.release()
            throw e
        }
    }

    /** The next picture shown at or after [from]; earlier ones are passed over. Null at the end. */
    fun next(from: Long = 0): Frame? {
        val info = MediaCodec.BufferInfo()
        try {
            while (!allShown) {
                feed()
                val index = codec.dequeueOutputBuffer(info, WAIT)
                if (index < 0) continue
                if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) allShown = true
                if (first < 0 && info.size > 0) first = info.presentationTimeUs
                val time = info.presentationTimeUs - first.coerceAtLeast(0)
                val wanted = info.size > 0 && time >= from
                codec.releaseOutputBuffer(index, wanted)
                if (wanted) return Frame(drawnPicture(), time)
            }
        } catch (e: IllegalStateException) {
            throw IOException("The video could not be read any further", e)
        }
        return null
    }

    private fun feed() {
        while (!allRead) {
            val index = codec.dequeueInputBuffer(0)
            if (index < 0) return
            val size = extractor.readSampleData(codec.getInputBuffer(index)!!, 0)
            if (size < 0) {
                allRead = true
                codec.queueInputBuffer(index, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
            } else {
                codec.queueInputBuffer(index, 0, size, extractor.sampleTime, 0)
                extractor.advance()
            }
        }
    }

    /** Goes to a moment; the next picture is the one shown then, not only the nearest one that is stored whole. */
    fun at(time: Long): Frame? {
        if (first < 0) next()
        extractor.seekTo(time + first.coerceAtLeast(0), MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
        codec.flush()
        allRead = false
        allShown = false
        return next(time)
    }

    /** The picture just drawn by the decoder, upright. */
    private fun drawnPicture(): Bitmap {
        val format = codec.outputFormat
        fun number(key: String, other: Int) = if (format.containsKey(key)) format.getInteger(key) else other
        val storedW = format.getInteger(MediaFormat.KEY_WIDTH)
        val storedH = format.getInteger(MediaFormat.KEY_HEIGHT)
        val wide = number(MediaFormat.KEY_CROP_RIGHT, storedW - 1) - number(MediaFormat.KEY_CROP_LEFT, 0) + 1
        val high = number(MediaFormat.KEY_CROP_BOTTOM, storedH - 1) - number(MediaFormat.KEY_CROP_TOP, 0) + 1
        val step = (maxOf(wide, high) + longEdge - 1) / longEdge
        val w = (wide / step).coerceAtLeast(1)
        val h = (high / step).coerceAtLeast(1)
        val picture = catcher.take(w, h)
        if (turns == 0) return picture
        val (tw, th) = turnedSize(w, h, turns)
        return applyCrop(picture, CropBox(0, 0, tw, th, turns)).also { if (it !== picture) picture.recycle() }
    }

    override fun close() {
        try { codec.stop() } catch (e: IllegalStateException) { /* It had already failed. */ }
        codec.release()
        catcher.close()
        extractor.release()
    }
}
