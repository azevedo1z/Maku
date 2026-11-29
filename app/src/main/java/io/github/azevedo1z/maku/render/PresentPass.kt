package io.github.azevedo1z.maku.render

import android.opengl.GLES20
import io.github.azevedo1z.maku.geometry.Resolution
import io.github.azevedo1z.maku.geometry.ViewportRect

/** Viewfinder pass: the final image inside the gray surround, in one full-screen pass. */
internal class PresentPass(shaders: ShaderLibrary, private val quad: FullScreenQuad) {

    private val program = shaders.program("quad.vert", "present.frag")
    private val imageLocation = program.uniform("uImage")
    private val viewportLocation = program.uniform("uViewport")
    private val seedLocation = program.uniform("uSeed")

    init {
        useProgramAndSetConstant(program, "uFlipY", 1f)
    }

    fun draw(image: Int, surfaceSize: Resolution, viewport: ViewportRect, seed: Float) {
        bindSurfaceFramebuffer(surfaceSize)
        program.use()
        bindTexture(0, GLES20.GL_TEXTURE_2D, image, imageLocation)
        GLES20.glUniform4f(
            viewportLocation,
            viewport.x.toFloat(), viewport.y.toFloat(), viewport.width.toFloat(), viewport.height.toFloat(),
        )
        GLES20.glUniform1f(seedLocation, seed)
        quad.draw()
    }

    fun release() = program.release()
}
