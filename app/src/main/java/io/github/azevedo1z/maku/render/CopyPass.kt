package io.github.azevedo1z.maku.render

import android.opengl.GLES20
import io.github.azevedo1z.maku.geometry.Resolution

/** Copies the final frame into the current surface (the video encoder's). */
internal class CopyPass(shaders: ShaderLibrary, private val quad: FullScreenQuad) {

    private val program = shaders.program("quad.vert", "copy.frag")
    private val imageLocation = program.uniform("uImage")

    init {
        useProgramAndSetConstant(program, "uFlipY", 1f)
    }

    fun draw(image: Int, size: Resolution) {
        bindSurfaceFramebuffer(size)
        program.use()
        bindTexture(0, GLES20.GL_TEXTURE_2D, image, imageLocation)
        quad.draw()
    }

    fun release() = program.release()
}
