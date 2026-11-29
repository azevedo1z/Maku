package io.github.azevedo1z.maku.render

import android.opengl.GLES20

/**
 * Separable 5-tap blur. [fragmentName] picks the per-tap work: plain blur, or highlight
 * extraction for the first bloom pass.
 */
internal class BlurPass(shaders: ShaderLibrary, fragmentName: String, private val quad: FullScreenQuad) {

    private val program = shaders.program("blur.vert", fragmentName)
    private val stepLocation = program.uniform("uStep")
    private val textureLocation = program.uniform("uTexture")

    fun draw(source: Int, stepX: Float, stepY: Float, target: OffscreenTarget) {
        target.bind()
        program.use()
        bindTexture(0, GLES20.GL_TEXTURE_2D, source, textureLocation)
        GLES20.glUniform2f(stepLocation, stepX, stepY)
        quad.draw()
    }

    fun release() = program.release()
}
