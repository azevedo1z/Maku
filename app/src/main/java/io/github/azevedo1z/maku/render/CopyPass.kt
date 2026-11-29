package io.github.azevedo1z.maku.render

import android.opengl.GLES20
import io.github.azevedo1z.maku.geometry.Resolution

/** Copies the final frame into the current surface (the video encoder's). */
internal class CopyPass(private val program: GlProgram, private val quad: FullScreenQuad) {

    private val imageLocation = program.uniform("uImage")

    init {
        setConstantUniform(program, "uFlipY", 1f)
    }

    fun draw(image: Int, size: Resolution) {
        bindSurfaceFramebuffer(size)
        program.use()
        bindTexture(0, GLES20.GL_TEXTURE_2D, image, imageLocation)
        quad.draw()
    }
}
