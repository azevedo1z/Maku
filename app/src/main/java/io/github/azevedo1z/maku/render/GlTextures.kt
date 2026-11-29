package io.github.azevedo1z.maku.render

import android.opengl.GLES20
import io.github.azevedo1z.maku.geometry.Resolution

/** Binds [texture] to texture unit [unit] and points the sampler at [samplerLocation] to it. */
internal fun bindTexture(unit: Int, target: Int, texture: Int, samplerLocation: Int) {
    GLES20.glActiveTexture(GLES20.GL_TEXTURE0 + unit)
    GLES20.glBindTexture(target, texture)
    GLES20.glUniform1i(samplerLocation, unit)
}

/** Draws into the current EGL surface (screen or encoder) over its whole [size]. */
internal fun bindSurfaceFramebuffer(size: Resolution) {
    GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
    GLES20.glViewport(0, 0, size.width, size.height)
}

/** Sets a uniform that never changes; uniform values persist per program. */
internal fun setConstantUniform(program: GlProgram, name: String, value: Float) {
    program.use()
    GLES20.glUniform1f(program.uniform(name), value)
}
