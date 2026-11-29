package io.github.azevedo1z.maku.camera

import io.github.azevedo1z.maku.geometry.Resolution
import org.junit.Assert.assertEquals
import org.junit.Test

class CameraOrientationTest {

    private val buffer = Resolution(1280, 960)

    @Test
    fun `natural orientation needs no rotation`() {
        assertEquals(0, CameraOrientation.previewRotation(displayRotationDegrees = 0))
    }

    @Test
    fun `landscape undoes the display rotation`() {
        assertEquals(270, CameraOrientation.previewRotation(displayRotationDegrees = 90))
    }

    @Test
    fun `reverse landscape undoes the display rotation`() {
        assertEquals(90, CameraOrientation.previewRotation(displayRotationDegrees = 270))
    }

    @Test
    fun `upside down natural orientation turns half a circle`() {
        assertEquals(180, CameraOrientation.previewRotation(displayRotationDegrees = 180))
    }

    @Test
    fun `90 degree sensor in landscape keeps the buffer aspect`() {
        val upright = CameraOrientation.uprightSize(buffer, sensorOrientationDegrees = 90, previewRotationDegrees = 270)

        assertEquals(buffer, upright)
    }

    @Test
    fun `90 degree sensor in portrait stands the content up`() {
        val upright = CameraOrientation.uprightSize(buffer, sensorOrientationDegrees = 90, previewRotationDegrees = 0)

        assertEquals(Resolution(960, 1280), upright)
    }

    @Test
    fun `landscape-native tablet with a 0 degree sensor keeps the buffer aspect`() {
        val upright = CameraOrientation.uprightSize(buffer, sensorOrientationDegrees = 0, previewRotationDegrees = 0)

        assertEquals(buffer, upright)
    }
}
