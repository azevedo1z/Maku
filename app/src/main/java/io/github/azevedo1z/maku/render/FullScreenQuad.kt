package io.github.azevedo1z.maku.render

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Full-screen quad in a VBO. Every program uses the same attribute slots ([GlProgram]) and this is
 * the only geometry, so the vertex arrays are set up once and each draw is a single call.
 */
internal class FullScreenQuad {

    private val buffer: Int

    init {
        val vertices = floatArrayOf(
            // x, y, u, v
            -1f, -1f, 0f, 0f,
            1f, -1f, 1f, 0f,
            -1f, 1f, 0f, 1f,
            1f, 1f, 1f, 1f,
        )
        val data = ByteBuffer.allocateDirect(vertices.size * Float.SIZE_BYTES)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .put(vertices)
        data.position(0)
        val ids = IntArray(1)
        GLES20.glGenBuffers(1, ids, 0)
        buffer = ids[0]
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, buffer)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, vertices.size * Float.SIZE_BYTES, data, GLES20.GL_STATIC_DRAW)
        enableAttribute(GlProgram.POSITION_ATTRIBUTE, POSITION_OFFSET)
        enableAttribute(GlProgram.TEX_COORD_ATTRIBUTE, TEX_COORD_OFFSET)
    }

    fun draw() {
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, VERTEX_COUNT)
    }

    fun release() {
        GLES20.glDeleteBuffers(1, intArrayOf(buffer), 0)
    }

    private fun enableAttribute(location: Int, offset: Int) {
        GLES20.glEnableVertexAttribArray(location)
        GLES20.glVertexAttribPointer(location, COMPONENTS, GLES20.GL_FLOAT, false, STRIDE, offset)
    }

    private companion object {
        const val COMPONENTS = 2
        const val STRIDE = 4 * Float.SIZE_BYTES
        const val POSITION_OFFSET = 0
        const val TEX_COORD_OFFSET = 2 * Float.SIZE_BYTES
        const val VERTEX_COUNT = 4
    }
}
