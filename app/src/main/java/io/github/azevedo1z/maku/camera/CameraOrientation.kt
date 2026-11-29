package io.github.azevedo1z.maku.camera

import io.github.azevedo1z.maku.geometry.Resolution

/**
 * With Camera2, the SurfaceTexture matrix already rotates each frame by the sensor orientation,
 * leaving it upright in the device's natural orientation (portrait on phones). Only the display
 * rotation is left to undo.
 */
object CameraOrientation {

    /** Extra rotation, in degrees, that keeps the frame upright on the current display. */
    fun previewRotation(displayRotationDegrees: Int): Int =
        (FULL_TURN - displayRotationDegrees) % FULL_TURN

    /** Aspect of the content on screen after both rotations (sensor and display). */
    fun uprightSize(buffer: Resolution, sensorOrientationDegrees: Int, previewRotationDegrees: Int): Resolution =
        if ((sensorOrientationDegrees + previewRotationDegrees) % HALF_TURN == 0) buffer else buffer.transposed()

    private const val FULL_TURN = 360
    private const val HALF_TURN = 180
}
