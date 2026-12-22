package dev.glyphcam.render

import android.content.res.AssetManager
import android.graphics.Bitmap
import dev.glyphcam.effects.post.MASK
import dev.glyphcam.effects.post.TEXT
import dev.glyphcam.effects.post.passesOf
import dev.glyphcam.ui.EditorState
import dev.glyphcam.ui.styleOf

/** The whole pipeline: style, mask, blur, lights, colour, effects and, last, the text. */
fun drawLook(renderer: Renderer, assets: AssetManager, photo: Bitmap, state: EditorState, width: Int, height: Int, magnify: Float = 1f): Bitmap {
    // Nothing painted yet: the style stays everywhere, or it would seem to have vanished.
    val mask = state.effects[MASK.id]?.takeIf { state.mask.isNotEmpty() }?.let { Mask(state.mask, it.bool("invert")) }
    val picture = renderer.render(photo, styleOf(state.styleId), state.values, width, height, state.seed, magnify = magnify, passes = passesOf(state.effects), mask = mask)
    state.effects[TEXT.id]?.let { drawText(assets, picture, it) }
    return picture
}
