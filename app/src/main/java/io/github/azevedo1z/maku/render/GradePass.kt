package io.github.azevedo1z.maku.render

import android.opengl.GLES11Ext
import android.opengl.GLES20

/** Pass 1: camera frame (OES) into the graded texture, with chroma bleed. */
internal class GradePass(shaders: ShaderLibrary, private val quad: FullScreenQuad) {

    private val program = shaders.program("grade.vert", "grade.frag")
    private val texMatrixLocation = program.uniform("uTexMatrix")
    private val textureLocation = program.uniform("uTexture")

    fun draw(cameraTexture: Int, texMatrix: FloatArray, target: OffscreenTarget) {
        target.bind()
        program.use()
        bindTexture(0, GLES11Ext.GL_TEXTURE_EXTERNAL_OES, cameraTexture, textureLocation)
        GLES20.glUniformMatrix4fv(texMatrixLocation, 1, false, texMatrix, 0)
        quad.draw()
    }

    fun release() = program.release()
}
