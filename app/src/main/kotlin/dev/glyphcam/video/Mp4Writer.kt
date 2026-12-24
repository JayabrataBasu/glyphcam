package dev.glyphcam.video

import android.graphics.Bitmap
import android.media.Image
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import dev.glyphcam.render.fitWithin
import java.io.Closeable
import java.io.File
import java.io.FileDescriptor
import java.io.IOException
import java.nio.ByteBuffer
import kotlin.math.roundToInt

private const val MIME = MediaFormat.MIMETYPE_VIDEO_AVC
private const val WAIT = 10_000L

/** The largest size like [w] x [h] that a video can have: even sides, at most [longEdge], and [works] for the phone. Null if there is none. */
fun videoSize(w: Int, h: Int, longEdge: Int, works: (Int, Int) -> Boolean): Pair<Int, Int>? {
    for (edge in listOf(longEdge, longEdge * 2 / 3, longEdge / 2)) for (step in listOf(2, 16)) {
        val (fw, fh) = fitWithin(w, h, edge)
        val size = (fw.toFloat() / step).roundToInt().coerceAtLeast(1) * step to (fh.toFloat() / step).roundToInt().coerceAtLeast(1) * step
        if (works(size.first, size.second)) return size
    }
    return null
}

/** As [videoSize], for this phone's own encoder. */
fun phoneVideoSize(w: Int, h: Int, longEdge: Int = 1920): Pair<Int, Int> {
    val encoders = MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos.filter { it.isEncoder && MIME in it.supportedTypes }.map { it.getCapabilitiesForType(MIME).videoCapabilities }
    return videoSize(w, h, longEdge) { a, b -> encoders.any { it != null && it.isSizeSupported(a, b) } } ?: throw IOException("This phone cannot write a video of this shape")
}

/** Writes an MP4 picture by picture, with the sound of the video [soundOf] if it has any that fits. Not for the UI thread. */
class Mp4Writer(to: FileDescriptor, private val width: Int, private val height: Int, fps: Int, soundOf: File? = null) : Closeable {
    private val muxer = MediaMuxer(to, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
    private val format = MediaFormat.createVideoFormat(MIME, width, height).apply {
        setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
        // Marks have many sharp edges, so more than a film would need.
        setInteger(MediaFormat.KEY_BIT_RATE, (width.toLong() * height * fps / 4).coerceIn(1_000_000, 24_000_000).toInt())
        setInteger(MediaFormat.KEY_FRAME_RATE, fps)
        setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        setInteger(MediaFormat.KEY_COLOR_STANDARD, MediaFormat.COLOR_STANDARD_BT709)
        setInteger(MediaFormat.KEY_COLOR_RANGE, MediaFormat.COLOR_RANGE_LIMITED)
        setInteger(MediaFormat.KEY_COLOR_TRANSFER, MediaFormat.COLOR_TRANSFER_SDR_VIDEO)
    }
    private val codec: MediaCodec
    private var sound: Sound? = null
    private var track = -1
    private val info = MediaCodec.BufferInfo()
    private val pixels = IntArray(width * height)

    /** Whether the video had sound that could not be taken along. */
    var soundLost = false
        private set

    /** The sound track of a video, copied as it is. */
    private class Sound(val extractor: MediaExtractor, val format: MediaFormat) {
        var track = -1
        val buffer: ByteBuffer = ByteBuffer.allocate(if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) maxOf(format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE), 1 shl 16) else 1 shl 18)
    }

    init {
        val name = MediaCodecList(MediaCodecList.REGULAR_CODECS).findEncoderForFormat(MediaFormat.createVideoFormat(MIME, width, height))
        codec = if (name != null) MediaCodec.createByCodecName(name) else MediaCodec.createEncoderByType(MIME)
        try {
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()
            sound = soundOf?.let(::soundIn)
        } catch (e: RuntimeException) {
            codec.release()
            muxer.release()
            throw IOException("This phone could not start writing a video", e)
        }
    }

    private fun soundIn(file: File): Sound? {
        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(file.path)
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                if (!f.getString(MediaFormat.KEY_MIME).orEmpty().startsWith("audio/")) continue
                extractor.selectTrack(i)
                return Sound(extractor, f)
            }
        } catch (e: IOException) {
            soundLost = true
        }
        extractor.release()
        return null
    }

    /** [picture] must have the size of the video; [time] is in millionths of a second. */
    fun write(picture: Bitmap, time: Long) {
        picture.getPixels(pixels, 0, width, 0, 0, width, height)
        var index = codec.dequeueInputBuffer(0)
        while (index < 0) {
            drain(false)
            index = codec.dequeueInputBuffer(WAIT)
        }
        val image = codec.getInputImage(index) ?: throw IOException("This phone could not take a picture for the video")
        fill(image)
        codec.queueInputBuffer(index, 0, width * height * 3 / 2, time, 0)
        drain(false)
    }

    private fun fill(image: Image) {
        val planes = image.planes
        val copies = planes.map { Plane(ByteArray(it.buffer.remaining()), it.rowStride, it.pixelStride) }
        fromArgb(pixels, width, height, copies[0], copies[1], copies[2])
        planes[0].buffer.put(copies[0].bytes)
        for (p in 1..2) if (planes[p].pixelStride == 1) planes[p].buffer.put(copies[p].bytes) else {
            // The two colours lie between each other in the same memory: touch only one's own bytes.
            val to = planes[p].buffer
            val from = copies[p]
            for (row in 0 until height / 2) for (col in 0 until width / 2) (row * from.rowStride + col * from.pixelStride).let { to.put(it, from.bytes[it]) }
        }
    }

    /** Moves finished pieces into the file; with [all] until the encoder says that was the last. */
    private fun drain(all: Boolean) {
        while (true) {
            val index = codec.dequeueOutputBuffer(info, if (all) WAIT else 0)
            if (index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                track = muxer.addTrack(codec.outputFormat)
                sound?.let {
                    try { it.track = muxer.addTrack(it.format) } catch (e: RuntimeException) {
                        // A kind of sound that MP4 files cannot hold.
                        soundLost = true
                        it.extractor.release()
                        sound = null
                    }
                }
                muxer.start()
            } else if (index < 0) {
                if (!all) return
            } else {
                val end = info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
                if (info.size > 0 && info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) {
                    muxer.writeSampleData(track, codec.getOutputBuffer(index)!!, info)
                    copySound(info.presentationTimeUs)
                }
                codec.releaseOutputBuffer(index, false)
                if (end) return
            }
        }
    }

    /** Copies the sound up to [until], so that picture and sound lie side by side in the file. */
    private fun copySound(until: Long) {
        val s = sound ?: return
        val piece = MediaCodec.BufferInfo()
        while (s.extractor.sampleTime in 0..until) {
            val size = s.extractor.readSampleData(s.buffer, 0)
            if (size < 0) return
            piece.set(0, size, s.extractor.sampleTime, MediaCodec.BUFFER_FLAG_KEY_FRAME)
            muxer.writeSampleData(s.track, s.buffer, piece)
            s.extractor.advance()
        }
    }

    /** Call after the last picture; without it the file is of no use. */
    fun finish() {
        var index = codec.dequeueInputBuffer(WAIT)
        while (index < 0) {
            drain(false)
            index = codec.dequeueInputBuffer(WAIT)
        }
        codec.queueInputBuffer(index, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
        drain(true)
        muxer.stop()
    }

    override fun close() {
        try { codec.stop() } catch (e: IllegalStateException) { /* It had already failed. */ }
        codec.release()
        sound?.extractor?.release()
        try { muxer.release() } catch (e: IllegalStateException) { /* Nothing was written. */ }
    }
}
