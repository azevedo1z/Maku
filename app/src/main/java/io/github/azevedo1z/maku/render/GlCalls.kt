package io.github.azevedo1z.maku.render

import android.opengl.GLES20
import io.github.azevedo1z.maku.geometry.Resolution

/** Binds [texture] to texture unit [unit] and points the sampler at [samplerLocation] to it. */
internal fun bindTexture(unit: Int, target: Int, texture: Int, samplerLocation: Int) {
    GLES20.glActiveTexture(GLES20.GL_TEXTURE0 + unit)
    GLES20.glBindTexture(target, texture)
    GLES20.glUniform1i(samplerLocation, unit)
}

/** Linear filtering, clamped edges: the sampling every texture in the filter uses. */
internal fun setLinearClampParameters(target: Int) {
    GLES20.glTexParameteri(target, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
    GLES20.glTexParameteri(target, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
    GLES20.glTexParameteri(target, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
    GLES20.glTexParameteri(target, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
}

/** Draws into the current EGL surface (screen or encoder) over its whole [size]. */
internal fun bindSurfaceFramebuffer(size: Resolution) {
    GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
    GLES20.glViewport(0, 0, size.width, size.height)
}

/** Makes [program] current and sets a uniform that never changes (uniform values persist per program). */
internal fun useProgramAndSetConstant(program: GlProgram, name: String, value: Float) {
    program.use()
    GLES20.glUniform1f(program.uniform(name), value)
}
