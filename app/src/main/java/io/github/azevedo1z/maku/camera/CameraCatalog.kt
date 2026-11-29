package io.github.azevedo1z.maku.camera

import android.graphics.SurfaceTexture
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CameraMetadata
import io.github.azevedo1z.maku.geometry.Resolution

class CameraCatalog(private val manager: CameraManager) {

    /** @throws android.hardware.camera2.CameraAccessException if the camera service fails. */
    fun findBackCamera(): CameraSpec? = manager.cameraIdList.firstNotNullOfOrNull { id ->
        val characteristics = manager.getCameraCharacteristics(id)
        val facing = characteristics.get(CameraCharacteristics.LENS_FACING)
        if (facing == CameraMetadata.LENS_FACING_BACK) toSpec(id, characteristics) else null
    }

    private fun toSpec(id: String, characteristics: CameraCharacteristics): CameraSpec? {
        val streams = characteristics.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP) ?: return null
        val sizes = streams.getOutputSizes(SurfaceTexture::class.java)?.map { Resolution(it.width, it.height) }
        if (sizes.isNullOrEmpty()) return null
        val focusModes = characteristics.get(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES) ?: IntArray(0)
        val fpsRanges = characteristics.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES)
            ?.map { FpsRange(it.lower, it.upper) }
            .orEmpty()
        return CameraSpec(
            id = id,
            sensorOrientation = characteristics.get(CameraCharacteristics.SENSOR_ORIENTATION) ?: 0,
            previewSizes = sizes,
            fpsRanges = fpsRanges,
            hasFlash = characteristics.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true,
            supportsContinuousVideoFocus = CameraMetadata.CONTROL_AF_MODE_CONTINUOUS_VIDEO in focusModes,
        )
    }
}
