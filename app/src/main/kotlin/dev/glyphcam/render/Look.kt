package dev.glyphcam.render

import android.content.res.AssetManager
import android.graphics.Bitmap
import dev.glyphcam.depth.DepthFinder
import dev.glyphcam.effects.post.DEPTH
import dev.glyphcam.effects.post.MASK
import dev.glyphcam.effects.post.TEXT
import dev.glyphcam.effects.post.passesOf
import dev.glyphcam.ui.EditorState
import dev.glyphcam.ui.styleOf

/** The whole picture: the look's flow, or else the pipeline of style, mask, depth, blur, lights, colour, effects and, last, the text. */
fun drawLook(renderer: Renderer, assets: AssetManager, photo: Bitmap, state: EditorState, width: Int, height: Int, magnify: Float = 1f, finder: DepthFinder? = null, flows: FlowDrawer? = null): Bitmap {
    state.flow?.let { return (flows ?: FlowDrawer(renderer, assets)).draw(photo, it, width, height) }
    val depth = state.effects[DEPTH.id]?.takeIf { it.int("fog") > 0 || it.int("falloff") > 0 }
        ?.let { v -> finder?.let { DepthLook(it.of(photo), v.int("fog"), v.color("fogColor"), v.int("falloff")) } }
    // Nothing painted yet: the style stays everywhere, or it would seem to have vanished.
    val mask = state.effects[MASK.id]?.takeIf { state.mask.isNotEmpty() }?.let { Mask(state.mask, it.bool("invert")) }
    val picture = renderer.render(photo, styleOf(state.styleId), state.values, width, height, state.seed, magnify = magnify, passes = passesOf(state.effects), mask = mask, depth = depth)
    state.effects[TEXT.id]?.let { drawText(assets, picture, it) }
    return picture
}
