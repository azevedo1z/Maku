package io.github.azevedo1z.maku.render

import android.opengl.GLES20

/** Separable 5-tap blur; the same code drives the highlight extraction (bloom_extract.frag). */
internal class BlurPass(private val program: GlProgram, private val quad: FullScreenQuad) {

    private val stepLocation = program.uniform("uStep")
    private val textureLocation = program.uniform("uTexture")

    fun draw(source: Int, stepX: Float, stepY: Float, target: OffscreenTarget) {
        target.bind()
        program.use()
        bindTexture(0, GLES20.GL_TEXTURE_2D, source, textureLocation)
        GLES20.glUniform2f(stepLocation, stepX, stepY)
        quad.draw()
    }
}
