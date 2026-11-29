package io.github.azevedo1z.maku.render

import android.opengl.GLES20

/**
 * Compiled GLSL program. Every program binds aPosition and aTexCoord to the same fixed attribute
 * slots, so the full-screen quad can set its vertex arrays up once for all of them.
 */
internal class GlProgram(vertexSource: String, fragmentSource: String) {

    private val handle: Int = link(
        compile(GLES20.GL_VERTEX_SHADER, vertexSource),
        compile(GLES20.GL_FRAGMENT_SHADER, fragmentSource),
    )

    fun uniform(name: String): Int = GLES20.glGetUniformLocation(handle, name)

    fun use() = GLES20.glUseProgram(handle)

    fun release() = GLES20.glDeleteProgram(handle)

    companion object {
        const val POSITION_ATTRIBUTE = 0
        const val TEX_COORD_ATTRIBUTE = 1

        private fun compile(type: Int, source: String): Int {
            val shader = GLES20.glCreateShader(type)
            GLES20.glShaderSource(shader, source)
            GLES20.glCompileShader(shader)
            val status = IntArray(1)
            GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
            if (status[0] == 0) {
                val log = GLES20.glGetShaderInfoLog(shader)
                GLES20.glDeleteShader(shader)
                throw IllegalStateException("Shader did not compile: $log")
            }
            return shader
        }

        private fun link(vertexShader: Int, fragmentShader: Int): Int {
            val program = GLES20.glCreateProgram()
            GLES20.glAttachShader(program, vertexShader)
            GLES20.glAttachShader(program, fragmentShader)
            GLES20.glBindAttribLocation(program, POSITION_ATTRIBUTE, "aPosition")
            GLES20.glBindAttribLocation(program, TEX_COORD_ATTRIBUTE, "aTexCoord")
            GLES20.glLinkProgram(program)
            GLES20.glDeleteShader(vertexShader)
            GLES20.glDeleteShader(fragmentShader)
            val status = IntArray(1)
            GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, status, 0)
            if (status[0] == 0) {
                val log = GLES20.glGetProgramInfoLog(program)
                GLES20.glDeleteProgram(program)
                throw IllegalStateException("Program did not link: $log")
            }
            return program
        }
    }
}
