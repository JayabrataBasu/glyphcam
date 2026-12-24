package dev.glyphcam.video

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.SurfaceTexture
import android.opengl.GLES11Ext
import android.opengl.GLES31.*
import android.os.Handler
import android.os.HandlerThread
import android.view.Surface
import dev.glyphcam.render.Program
import dev.glyphcam.render.RenderThread
import dev.glyphcam.render.Target
import dev.glyphcam.render.checkGl
import dev.glyphcam.render.deleteTexture
import dev.glyphcam.render.newTexture
import java.io.Closeable
import java.io.IOException
import java.nio.ByteBuffer
import java.util.concurrent.Semaphore
import java.util.concurrent.TimeUnit

/** Takes the pictures a decoder draws on [surface]. Many decoders keep them in a form that only the graphics chip can read. */
class PictureCatcher(assets: AssetManager) : Closeable {
    private val gl = RenderThread()
    private val waiter = HandlerThread("video pictures").apply { start() }
    private val arrived = Semaphore(0)
    private val vertex = assets.open("shaders/fullscreen.vert").bufferedReader().use { it.readText() }
    private val fragment = assets.open("shaders/video.frag").bufferedReader().use { it.readText() }
    private lateinit var program: Program
    private lateinit var texture: SurfaceTexture
    private var id = 0
    private var target: Target? = null
    private val place = FloatArray(16)
    val surface: Surface

    init {
        try {
            gl.run {
                val array = IntArray(1)
                glGenVertexArrays(1, array, 0)
                glBindVertexArray(array[0])
                program = Program(vertex, fragment)
                id = newTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GL_LINEAR, GL_LINEAR)
                texture = SurfaceTexture(id)
                texture.setOnFrameAvailableListener({ arrived.release() }, Handler(waiter.looper))
            }
        } catch (e: Throwable) {
            waiter.quit()
            gl.close {}
            throw e
        }
        surface = Surface(texture)
    }

    /** The picture the decoder has just been told to draw, [w] x [h]. */
    fun take(w: Int, h: Int): Bitmap {
        if (!arrived.tryAcquire(5, TimeUnit.SECONDS)) throw IOException("A picture of the video was lost")
        return gl.run {
            // Before the texture is replaced, or it would be bound where another belongs.
            program.use()
            glActiveTexture(GL_TEXTURE0)
            texture.updateTexImage()
            texture.getTransformMatrix(place)
            val to = target?.takeIf { it.width == w && it.height == h } ?: run { target?.delete(); Target(w, h).also { target = it } }
            program.texture("uVideo", 0, id, GLES11Ext.GL_TEXTURE_EXTERNAL_OES)
            program.set("uTargetSize", w.toFloat(), h.toFloat())
            program.set("uPlace", place)
            to.draw()
            val bytes = ByteBuffer.allocateDirect(w * h * 4)
            glReadPixels(0, 0, w, h, GL_RGBA, GL_UNSIGNED_BYTE, bytes)
            checkGl("read a picture of the video")
            Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply { copyPixelsFromBuffer(bytes) }
        }
    }

    override fun close() {
        surface.release()
        gl.close {
            texture.release()
            deleteTexture(id)
            target?.delete()
        }
        waiter.quit()
    }
}
