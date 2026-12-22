package dev.glyphcam.render

import android.content.res.AssetManager
import dev.glyphcam.effects.Choice
import dev.glyphcam.effects.ColorPick
import dev.glyphcam.effects.FrameStyle
import dev.glyphcam.effects.Slider
import dev.glyphcam.effects.TextInput
import dev.glyphcam.effects.Toggle
import dev.glyphcam.effects.Values

/** Draws whole-picture styles. A style's program is made the first time it is used and then kept. */
class FrameRenderer(assets: AssetManager, private val vertex: String) {
    private val read = { name: String -> assets.open("shaders/$name").bufferedReader().use { it.readText() } }
    private val shared by lazy { read("frame.glsl") }
    private val programs = HashMap<String, Program>()
    private lateinit var current: Program

    /** [unit] is how many output pixels one step of a size setting is; [keepAlpha] for pictures that may be see-through; [made] the picture a style with a `make` step worked out. */
    fun load(style: FrameStyle, photo: PhotoTexture, values: Values, outW: Int, outH: Int, unit: Float, seed: Int, keepAlpha: Boolean = false, made: Int = 0) {
        val program = programs.getOrPut(style.shader) { Program(vertex, shared + read("styles/${style.shader}.frag")) }
        current = program
        program.use()
        program.texture("uPhoto", 0, photo.texture)
        if (style.make != null) program.texture("uMade", 1, made)
        program.set("uUnit", unit)
        program.set("uSize", outW / unit, outH / unit)
        program.set("uTexels", photo.width / (outW / unit))
        program.set("uSeed", seed)
        program.set("uKind", style.kind)
        program.set("uKeepAlpha", if (keepAlpha) 1 else 0)
        // What an effect has no setting for; the program may have been used by a style that does.
        program.set("u_strength", 100f)
        program.set("u_frameBlend", 0)
        program.set("u_brightness", 0f)
        program.set("u_contrast", 0f)
        for (setting in style.descriptor.settings) {
            val name = "u_${setting.id}"
            when (setting) {
                is Slider -> program.set(name, values.int(setting.id).toFloat())
                is Choice -> program.set(name, setting.options.indexOf(values.string(setting.id)))
                is Toggle -> program.set(name, if (values.bool(setting.id)) 1 else 0)
                is ColorPick -> values.color(setting.id).let {
                    program.set(name, (it shr 16 and 0xFF) / 255f, (it shr 8 and 0xFF) / 255f, (it and 0xFF) / 255f)
                }
                is TextInput -> error("$name: a shader cannot take text")
            }
        }
        checkGl("set up ${style.descriptor.id}")
    }

    fun draw(target: Target, left: Int, top: Int) {
        current.set("uOffset", left.toFloat(), top.toFloat())
        target.draw()
    }
}
