package dev.glyphcam.render

import android.opengl.GLES31.*
import java.nio.Buffer

/** A linked shader program with its uniform locations looked up once. */
class Program(vertex: String, fragment: String) {
    private val id = glCreateProgram()
    private val locations = HashMap<String, Int>()

    init {
        val shaders = listOf(GL_VERTEX_SHADER to vertex, GL_FRAGMENT_SHADER to fragment).map { (type, source) ->
            glCreateShader(type).also {
                glShaderSource(it, source)
                glCompileShader(it)
                val ok = IntArray(1)
                glGetShaderiv(it, GL_COMPILE_STATUS, ok, 0)
                if (ok[0] == 0) throw RenderException("Shader: ${glGetShaderInfoLog(it)}")
                glAttachShader(id, it)
            }
        }
        glLinkProgram(id)
        val ok = IntArray(1)
        glGetProgramiv(id, GL_LINK_STATUS, ok, 0)
        if (ok[0] == 0) throw RenderException("Shader link: ${glGetProgramInfoLog(id)}")
        shaders.forEach(::glDeleteShader)
    }

    fun use() = glUseProgram(id)
    fun set(name: String, value: Int) = glUniform1i(at(name), value)
    fun set(name: String, value: Float) = glUniform1f(at(name), value)
    fun set(name: String, x: Float, y: Float) = glUniform2f(at(name), x, y)
    fun set(name: String, x: Float, y: Float, z: Float) = glUniform3f(at(name), x, y, z)
    fun set(name: String, x: Int, y: Int) = glUniform2i(at(name), x, y)

    fun set(name: String, matrix: FloatArray) = glUniformMatrix4fv(at(name), 1, false, matrix, 0)

    fun texture(name: String, unit: Int, texture: Int, target: Int = GL_TEXTURE_2D) {
        glActiveTexture(GL_TEXTURE0 + unit)
        glBindTexture(target, texture)
        set(name, unit)
    }

    private fun at(name: String) = locations.getOrPut(name) { glGetUniformLocation(id, name) }
}

/** A texture unit no shader reads from, so that making a texture never replaces one a shader is about to use. */
private const val SPARE_UNIT = 7

fun newTexture(target: Int, minFilter: Int, magFilter: Int): Int {
    glActiveTexture(GL_TEXTURE0 + SPARE_UNIT)
    val id = IntArray(1)
    glGenTextures(1, id, 0)
    glBindTexture(target, id[0])
    glTexParameteri(target, GL_TEXTURE_MIN_FILTER, minFilter)
    glTexParameteri(target, GL_TEXTURE_MAG_FILTER, magFilter)
    glTexParameteri(target, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE)
    glTexParameteri(target, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE)
    return id[0]
}

fun deleteTexture(id: Int) = glDeleteTextures(1, intArrayOf(id), 0)

/** An RGBA picture that can be drawn into. */
class Target(val width: Int, val height: Int, pixels: Buffer? = null) {
    val texture = newTexture(GL_TEXTURE_2D, GL_LINEAR, GL_LINEAR)
    private val frame = IntArray(1)

    init {
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, width, height, 0, GL_RGBA, GL_UNSIGNED_BYTE, pixels)
        glGenFramebuffers(1, frame, 0)
        glBindFramebuffer(GL_FRAMEBUFFER, frame[0])
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, texture, 0)
        try {
            checkGl("make a $width x $height picture")
            if (glCheckFramebufferStatus(GL_FRAMEBUFFER) != GL_FRAMEBUFFER_COMPLETE)
                throw RenderException("OpenGL cannot draw into a $width x $height picture")
        } catch (e: Throwable) {
            delete()
            throw e
        }
    }

    fun draw() {
        glBindFramebuffer(GL_FRAMEBUFFER, frame[0])
        glViewport(0, 0, width, height)
        glDrawArrays(GL_TRIANGLES, 0, 3)
    }

    /** Makes the smaller copies that shaders average with. Call after drawing and before reading it as a photo. */
    fun makeSmallerCopies() {
        glActiveTexture(GL_TEXTURE0 + SPARE_UNIT)
        glBindTexture(GL_TEXTURE_2D, texture)
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR_MIPMAP_LINEAR)
        glGenerateMipmap(GL_TEXTURE_2D)
    }

    fun delete() {
        glDeleteFramebuffers(1, frame, 0)
        deleteTexture(texture)
    }
}

/** Turns a pending GL error into an exception; running out of GPU memory is an [OutOfMemoryError]. */
fun checkGl(step: String) {
    val error = glGetError()
    if (error == GL_NO_ERROR) return
    do { val more = glGetError() } while (more != GL_NO_ERROR)
    if (error == GL_OUT_OF_MEMORY) throw OutOfMemoryError("GPU memory ran out trying to $step")
    throw RenderException("OpenGL error 0x${Integer.toHexString(error)} trying to $step")
}
