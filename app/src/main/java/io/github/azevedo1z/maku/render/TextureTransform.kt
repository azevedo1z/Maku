package io.github.azevedo1z.maku.render

import android.graphics.SurfaceTexture
import android.opengl.Matrix
import io.github.azevedo1z.maku.geometry.AspectFit
import io.github.azevedo1z.maku.geometry.Resolution

/**
 * Texture-coordinate matrix for the camera frame: center crop to 4:3, display rotation, then the
 * SurfaceTexture's own matrix (which already includes the sensor orientation). The arrays are
 * reused on every frame.
 */
internal class TextureTransform {

    private val geometry = FloatArray(MATRIX_SIZE).also { Matrix.setIdentityM(it, 0) }
    private val surfaceMatrix = FloatArray(MATRIX_SIZE)
    val matrix = FloatArray(MATRIX_SIZE).also { Matrix.setIdentityM(it, 0) }

    /** [uprightSize] is the aspect of the content once upright on screen, used for the center crop. */
    fun setGeometry(uprightSize: Resolution, rotationDegrees: Int, target: Resolution) {
        val crop = AspectFit.centerCropScale(uprightSize, target)
        Matrix.setIdentityM(geometry, 0)
        Matrix.translateM(geometry, 0, CENTER, CENTER, 0f)
        Matrix.rotateM(geometry, 0, rotationDegrees.toFloat(), 0f, 0f, 1f)
        Matrix.scaleM(geometry, 0, crop.x, crop.y, 1f)
        Matrix.translateM(geometry, 0, -CENTER, -CENTER, 0f)
    }

    fun update(surfaceTexture: SurfaceTexture) {
        surfaceTexture.getTransformMatrix(surfaceMatrix)
        Matrix.multiplyMM(matrix, 0, surfaceMatrix, 0, geometry, 0)
    }

    private companion object {
        const val MATRIX_SIZE = 16
        const val CENTER = 0.5f
    }
}
