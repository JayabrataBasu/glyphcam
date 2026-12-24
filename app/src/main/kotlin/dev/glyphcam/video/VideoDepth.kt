package dev.glyphcam.video

import android.graphics.Bitmap
import dev.glyphcam.depth.Depth
import dev.glyphcam.depth.DepthSource

private const val EVERY = 500_000L

/** Depth for a video: worked out twice a second, as it takes long, and eased from one to the next so that nothing jumps. */
class VideoDepth(private val finder: DepthSource) : DepthSource {
    /** Of the picture asked for next, in millionths of a second. */
    var time = 0L
    private var before: Depth? = null
    private var now: Depth? = null
    private var foundAt = 0L

    override fun of(photo: Bitmap): Depth = depth { finder.of(photo) }

    internal fun depth(find: () -> Depth): Depth {
        val passed = time - foundAt
        if (now == null || passed < 0 || passed >= EVERY) {
            // After a jump to another moment there is nothing to ease from.
            before = now.takeIf { passed in 0..2 * EVERY }
            now = find()
            foundAt = time
        }
        return eased(before, now!!, (time - foundAt).toFloat() / EVERY)
    }
}

internal fun eased(from: Depth?, to: Depth, part: Float): Depth =
    if (from == null || from.far.size != to.far.size) to else Depth(FloatArray(to.far.size) { from.far[it] + (to.far[it] - from.far[it]) * part }, to.width, to.height)
