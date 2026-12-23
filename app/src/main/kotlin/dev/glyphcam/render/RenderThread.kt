package dev.glyphcam.render

import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLExt
import android.opengl.EGLSurface
import java.util.concurrent.Callable
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executors

class RenderException(message: String) : RuntimeException(message)

/** One thread that owns an off-screen OpenGL ES 3.1 context. All GL calls happen in [run]. */
class RenderThread {
    private val executor = Executors.newSingleThreadExecutor { Thread(it, "render").apply { isDaemon = true } }
    private var display: EGLDisplay = EGL14.EGL_NO_DISPLAY
    private var context: EGLContext = EGL14.EGL_NO_CONTEXT
    private var surface: EGLSurface = EGL14.EGL_NO_SURFACE

    /** Runs [block] on the render thread, waits for it, and passes on its result or its exception. */
    fun <T> run(block: () -> T): T {
        val task = executor.submit(Callable {
            if (context == EGL14.EGL_NO_CONTEXT) start()
            block()
        })
        try {
            return task.get()
        } catch (e: ExecutionException) {
            throw e.cause ?: e
        }
    }

    /** Runs [cleanUp] with the context still alive, then ends the thread. */
    fun close(cleanUp: () -> Unit) {
        executor.submit {
            if (context != EGL14.EGL_NO_CONTEXT) {
                cleanUp()
                EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
                EGL14.eglDestroySurface(display, surface)
                EGL14.eglDestroyContext(display, context)
                EGL14.eglReleaseThread()
            }
        }
        executor.shutdown()
    }

    private fun start() {
        display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        val version = IntArray(2)
        check(EGL14.eglInitialize(display, version, 0, version, 1), "initialise")
        val configs = arrayOfNulls<EGLConfig>(1)
        val count = IntArray(1)
        val wanted = intArrayOf(
            EGL14.EGL_RENDERABLE_TYPE, EGLExt.EGL_OPENGL_ES3_BIT_KHR,
            EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT, EGL14.EGL_NONE,
        )
        check(EGL14.eglChooseConfig(display, wanted, 0, configs, 0, 1, count, 0) && count[0] > 0, "choose a format")
        val created = EGL14.eglCreateContext(
            display, configs[0], EGL14.EGL_NO_CONTEXT,
            intArrayOf(EGLExt.EGL_CONTEXT_MAJOR_VERSION_KHR, 3, EGLExt.EGL_CONTEXT_MINOR_VERSION_KHR, 1, EGL14.EGL_NONE), 0,
        )
        check(created != EGL14.EGL_NO_CONTEXT, "create a context")
        surface = EGL14.eglCreatePbufferSurface(
            display, configs[0], intArrayOf(EGL14.EGL_WIDTH, 1, EGL14.EGL_HEIGHT, 1, EGL14.EGL_NONE), 0,
        )
        check(EGL14.eglMakeCurrent(display, surface, surface, created), "use the context")
        context = created
    }

    private fun check(ok: Boolean, step: String) {
        if (!ok) throw RenderException("OpenGL could not $step (0x${Integer.toHexString(EGL14.eglGetError())})")
    }
}
