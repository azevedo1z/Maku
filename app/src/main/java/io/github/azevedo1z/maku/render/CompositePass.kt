package io.github.azevedo1z.maku.render

import android.opengl.GLES20

/** Pass 6: image plus bloom, grain, scanlines, vignette and glitch. */
internal class CompositePass(shaders: ShaderLibrary, private val quad: FullScreenQuad) {

    private val program = shaders.program("quad.vert", "composite.frag")
    private val imageLocation = program.uniform("uImage")
    private val bloomLocation = program.uniform("uBloom")
    private val seedLocation = program.uniform("uSeed")
    private val glitchLocation = program.uniform("uGlitch")
    private val glitchSeedLocation = program.uniform("uGlitchSeed")
    private val flipLocation = program.uniform("uFlipY")

    fun draw(image: Int, bloom: Int, effects: FrameEffects, rowOrder: RowOrder, target: OffscreenTarget) {
        target.bind()
        program.use()
        bindTexture(0, GLES20.GL_TEXTURE_2D, image, imageLocation)
        bindTexture(1, GLES20.GL_TEXTURE_2D, bloom, bloomLocation)
        GLES20.glUniform1f(seedLocation, effects.seed)
        GLES20.glUniform1f(glitchLocation, effects.glitch)
        GLES20.glUniform1f(glitchSeedLocation, effects.glitchSeed)
        GLES20.glUniform1f(flipLocation, rowOrder.flipY)
        quad.draw()
    }

    fun release() = program.release()
}
