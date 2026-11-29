package io.github.azevedo1z.maku.camera

import android.annotation.SuppressLint
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CameraMetadata
import android.hardware.camera2.CaptureRequest
import android.os.Handler
import android.os.HandlerThread
import android.util.Range
import android.view.Surface
import io.github.azevedo1z.maku.runBlocking

/**
 * Opens the back camera and keeps a continuous preview on a single surface (the filter texture).
 * All state lives on the camera thread; [generation] discards callbacks from cancelled opens.
 */
class CameraController(private val manager: CameraManager, private val listener: Listener) {

    interface Listener {
        /** Called on the camera thread. */
        fun onCameraFailed()
    }

    class PreviewConfig(val spec: CameraSpec, val target: Surface, val fpsRange: FpsRange?)

    private val thread = HandlerThread("MakuCamera").apply { start() }
    private val handler = Handler(thread.looper)
    private var generation = 0
    private var config: PreviewConfig? = null
    private var device: CameraDevice? = null
    private var session: CameraCaptureSession? = null
    private var torchOn = false

    /** The caller guarantees the CAMERA permission. */
    @SuppressLint("MissingPermission")
    fun open(previewConfig: PreviewConfig) {
        handler.post {
            closeDevice()
            config = previewConfig
            val current = generation
            try {
                manager.openCamera(previewConfig.spec.id, DeviceCallback(current), handler)
            } catch (error: CameraAccessException) {
                listener.onCameraFailed()
            } catch (error: SecurityException) {
                listener.onCameraFailed()
            }
        }
    }

    fun setTorch(on: Boolean) {
        handler.post {
            torchOn = on
            session?.let(::startPreview)
        }
    }

    /**
     * Blocks until CameraDevice.close() has returned on the camera thread. By then the camera no
     * longer accepts requests, so the preview texture can be released right after.
     */
    fun close() = handler.runBlocking(::closeDevice)

    fun release() {
        close()
        thread.quitSafely()
    }

    private fun closeDevice() {
        generation++
        session?.close()
        device?.close()
        session = null
        device = null
    }

    /** The device died on its own (disconnect or error): drop it and tell the screen. */
    private fun failCurrentDevice() {
        closeDevice()
        listener.onCameraFailed()
    }

    private fun startPreview(activeSession: CameraCaptureSession) {
        val previewConfig = config ?: return
        try {
            val request = activeSession.device.createCaptureRequest(CameraDevice.TEMPLATE_RECORD).apply {
                addTarget(previewConfig.target)
                set(CaptureRequest.CONTROL_MODE, CameraMetadata.CONTROL_MODE_AUTO)
                set(CaptureRequest.CONTROL_AE_MODE, CameraMetadata.CONTROL_AE_MODE_ON)
                if (previewConfig.spec.supportsContinuousVideoFocus) {
                    set(CaptureRequest.CONTROL_AF_MODE, CameraMetadata.CONTROL_AF_MODE_CONTINUOUS_VIDEO)
                }
                previewConfig.fpsRange?.let {
                    set(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, Range(it.lower, it.upper))
                }
                val flashMode = if (torchOn) CameraMetadata.FLASH_MODE_TORCH else CameraMetadata.FLASH_MODE_OFF
                set(CaptureRequest.FLASH_MODE, flashMode)
            }.build()
            activeSession.setRepeatingRequest(request, null, handler)
        } catch (error: CameraAccessException) {
            failCurrentDevice()
        } catch (error: IllegalStateException) {
            // The device or session was closed under us (e.g. another app took the camera).
            failCurrentDevice()
        }
    }

    private inner class DeviceCallback(private val openGeneration: Int) : CameraDevice.StateCallback() {

        private val isCurrent get() = openGeneration == generation

        override fun onOpened(camera: CameraDevice) {
            val previewConfig = config
            if (!isCurrent || previewConfig == null) {
                camera.close()
                return
            }
            device = camera
            try {
                // createCaptureSession(List) was deprecated in API 30, but it is the only path on
                // API 24 and still works; a second path just for newer APIs would add nothing.
                @Suppress("DEPRECATION")
                camera.createCaptureSession(listOf(previewConfig.target), SessionCallback(openGeneration), handler)
            } catch (error: CameraAccessException) {
                failCurrentDevice()
            }
        }

        override fun onDisconnected(camera: CameraDevice) {
            camera.close()
            if (isCurrent) failCurrentDevice()
        }

        override fun onError(camera: CameraDevice, error: Int) {
            camera.close()
            if (isCurrent) failCurrentDevice()
        }
    }

    private inner class SessionCallback(private val openGeneration: Int) : CameraCaptureSession.StateCallback() {

        override fun onConfigured(configured: CameraCaptureSession) {
            if (openGeneration != generation) {
                configured.close()
                return
            }
            session = configured
            startPreview(configured)
        }

        override fun onConfigureFailed(failed: CameraCaptureSession) {
            if (openGeneration == generation) failCurrentDevice()
        }
    }
}
