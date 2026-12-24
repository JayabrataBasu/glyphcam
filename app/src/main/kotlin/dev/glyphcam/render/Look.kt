package dev.glyphcam.render

import android.content.res.AssetManager
import android.graphics.Bitmap
import dev.glyphcam.depth.DepthSource
import dev.glyphcam.effects.CellStyle
import dev.glyphcam.effects.FrameStyle
import dev.glyphcam.effects.Picture
import dev.glyphcam.effects.Style
import dev.glyphcam.effects.Values
import dev.glyphcam.effects.post.ANIMATION
import dev.glyphcam.effects.post.DEPTH
import dev.glyphcam.effects.post.MASK
import dev.glyphcam.effects.post.TEXT
import dev.glyphcam.effects.post.passesOf
import dev.glyphcam.motion.Motion
import dev.glyphcam.motion.loopOf
import dev.glyphcam.motion.movedStyle
import dev.glyphcam.motion.movedValues
import dev.glyphcam.motion.sway
import dev.glyphcam.ui.EditorState
import dev.glyphcam.ui.styleOf

/** The whole picture, standing still: the look's flow, or else the pipeline of style, mask, depth, blur, lights, colour, effects and, last, the text. */
fun drawLook(renderer: Renderer, assets: AssetManager, photo: Bitmap, state: EditorState, width: Int, height: Int, magnify: Float = 1f, finder: DepthSource? = null, flows: FlowDrawer? = null): Bitmap =
    state.flow?.let { (flows ?: FlowDrawer(renderer, assets)).draw(photo, it, width, height) }
        ?: pipeline(renderer, assets, photo, styleOf(state.styleId), state.values, state, width, height, magnify, finder)

private fun pipeline(
    renderer: Renderer, assets: AssetManager, photo: Bitmap, style: Style, values: Values, state: EditorState, width: Int, height: Int,
    magnify: Float = 1f, finder: DepthSource?, motion: Motion? = null, sway: Pair<Float, Float>? = null,
): Bitmap {
    val depth = state.effects[DEPTH.id]?.takeIf { it.int("fog") > 0 || it.int("falloff") > 0 || (sway != null && it.int("parallax") > 0) }?.let { v ->
        finder?.let { DepthLook(it.of(photo), v.int("fog"), v.color("fogColor"), v.int("falloff"), if (sway == null) 0 else v.int("parallax"), sway ?: (0f to 0f)) }
    }
    // Nothing painted yet: the style stays everywhere, or it would seem to have vanished.
    val mask = state.effects[MASK.id]?.takeIf { state.mask.isNotEmpty() }?.let { Mask(state.mask, it.bool("invert")) }
    val picture = renderer.render(photo, style, values, width, height, state.seed, magnify = magnify, passes = passesOf(state.effects), mask = mask, depth = depth, motion = motion)
    state.effects[TEXT.id]?.let { drawText(assets, picture, it) }
    return picture
}

/** Draws looks that move, moment by moment. Styles without marks are drawn once and then only moved. */
class MovingDrawer(private val renderer: Renderer, private val assets: AssetManager, private val flows: FlowDrawer) {
    private var keptPhoto: Bitmap? = null
    private var keptFor: List<Any?> = emptyList()
    private var kept: FrameStyle? = null

    /** [phase] is how much of the look's loop has passed, 0..1. */
    @Synchronized fun draw(photo: Bitmap, state: EditorState, width: Int, height: Int, phase: Float, finder: DepthSource?): Bitmap {
        val loop = loopOf(state) ?: return drawLook(renderer, assets, photo, state, width, height, finder = finder, flows = flows)
        val sway = if (loop.sways > 0) sway(phase * loop.sways % 1f) else null
        val style = styleOf(state.styleId)
        val animation = state.effects[ANIMATION.id]
            ?: return pipeline(renderer, assets, photo, style, state.values, state, width, height, finder = finder, sway = sway)
        val turn = phase * loop.rounds % 1f
        if (state.flow == null && style is CellStyle)
            return pipeline(renderer, assets, photo, style, state.values, state, width, height, finder = finder, motion = Motion(animation, turn), sway = sway)
        val moved = moved(photo, style, state, width, height)
        val values = movedValues(moved, animation, turn)
        return if (state.flow != null) renderer.render(photo, moved, values, width, height, state.seed)
        else pipeline(renderer, assets, photo, moved, values, state, width, height, finder = finder, sway = sway)
    }

    private fun moved(photo: Bitmap, style: Style, state: EditorState, width: Int, height: Int): FrameStyle {
        val wanted = listOf(state.styleId, state.values, state.seed, state.flow, width, height)
        kept?.let { if (keptPhoto === photo && keptFor == wanted) return it }
        val picture = state.flow?.let { flows.draw(photo, it, width, height) } ?: renderer.render(photo, style, state.values, width, height, state.seed)
        val pixels = IntArray(width * height).also { picture.getPixels(it, 0, width, 0, 0, width, height) }
        return movedStyle(Picture(pixels, width, height)).also { kept = it; keptFor = wanted; keptPhoto = photo }
    }
}
