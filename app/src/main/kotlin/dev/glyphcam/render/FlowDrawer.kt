package dev.glyphcam.render

import android.content.res.AssetManager
import android.graphics.Bitmap
import dev.glyphcam.effects.FrameStyle
import dev.glyphcam.effects.Picture
import dev.glyphcam.effects.Values
import dev.glyphcam.effects.frameSettings
import dev.glyphcam.effects.post.TEXT
import dev.glyphcam.effects.post.passesOf
import dev.glyphcam.flow.BLEND
import dev.glyphcam.flow.Flow
import dev.glyphcam.flow.Node
import dev.glyphcam.ui.styleOf

/** The photo itself; effects are drawn over it. */
private val PLAIN = FrameStyle("plain", "Photo", "Flow", "plain", frameSettings(contrast = 0))

/** Draws flows box by box. Keeps the preview's boxes, so that changing one setting draws only what depends on it. */
class FlowDrawer(private val renderer: Renderer, private val assets: AssetManager) {
    /** Everything a box's picture depends on. */
    private data class Recipe(val type: String, val values: Values, val seed: Int, val from: Recipe?, val over: Recipe?)
    private class Drawn(val recipe: Recipe?, val picture: Bitmap)

    private var kept = HashMap<Recipe, Bitmap>()
    private var keptPhoto: Bitmap? = null
    private var keptSize = 0 to 0

    @Synchronized fun draw(photo: Bitmap, flow: Flow, width: Int, height: Int): Bitmap {
        val keep = maxOf(width, height) == PREVIEW_EDGE
        if (keep && (keptPhoto !== photo || keptSize != width to height)) {
            kept = HashMap()
            keptPhoto = photo
            keptSize = width to height
        }
        val used = HashMap<Recipe, Bitmap>()
        val result = flow.run(Drawn(null, photo), release = { if (!keep) it.picture.recycle() }) { node, from, over ->
            val recipe = Recipe(node.type, node.values, node.seed, from.recipe, over?.recipe)
            val picture = (if (keep) kept[recipe] else null) ?: box(node, from.picture, over?.picture, width, height)
            used[recipe] = picture
            Drawn(recipe, picture)
        }
        if (keep) kept = used
        return if (result.recipe == null) renderer.render(photo, PLAIN, PLAIN.descriptor.defaults(), width, height) else result.picture
    }

    private fun box(node: Node, from: Bitmap, over: Bitmap?, w: Int, h: Int): Bitmap {
        node.styleId?.let { return renderer.render(from, styleOf(it), node.values, w, h, node.seed) }
        val plain = PLAIN.descriptor.defaults()
        if (node.type == BLEND) {
            val top = checkNotNull(over)
            // The upper picture takes the place of a picture worked out beforehand.
            val lay = FrameStyle(BLEND, "Blend", "Flow", "made", frameSettings(contrast = 0)) { _, _, _ -> pixels(top) }
            return renderer.render(from, lay, plain.with("strength", node.values.get("strength")).with("frameBlend", node.values.get("frameBlend")), w, h, node.seed)
        }
        val id = checkNotNull(node.effectId)
        val picture = renderer.render(from, PLAIN, plain, w, h, node.seed, passes = passesOf(mapOf(id to node.values)))
        if (id == TEXT.id) drawText(assets, picture, node.values)
        return picture
    }

    private fun pixels(b: Bitmap) = Picture(IntArray(b.width * b.height).also { b.getPixels(it, 0, b.width, 0, 0, b.width, b.height) }, b.width, b.height)
}
