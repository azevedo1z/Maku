package io.github.azevedo1z.maku.ui

import android.content.Context
import android.graphics.SurfaceTexture
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Display
import android.view.Surface
import android.view.SurfaceHolder
import io.github.azevedo1z.maku.LOG_TAG
import io.github.azevedo1z.maku.OutputFormat
import io.github.azevedo1z.maku.R
import io.github.azevedo1z.maku.camera.CameraCatalog
import io.github.azevedo1z.maku.camera.CameraController
import io.github.azevedo1z.maku.camera.CameraOrientation
import io.github.azevedo1z.maku.camera.CameraSpec
import io.github.azevedo1z.maku.camera.FpsRangeSelector
import io.github.azevedo1z.maku.camera.PreviewSizeSelector
import io.github.azevedo1z.maku.capture.PhotoSaver
import io.github.azevedo1z.maku.capture.SavedCapture
import io.github.azevedo1z.maku.capture.VideoRecorder
import io.github.azevedo1z.maku.geometry.Resolution
import io.github.azevedo1z.maku.render.LookParameters
import io.github.azevedo1z.maku.render.ViewfinderRenderer

/**
 * Orchestrates the screen on the main thread: renderer, camera, photo and recording, following the
 * Activity and SurfaceView lifecycles. The camera opens only with permission, an active screen and
 * a ready texture; captures requested before the camera streams are queued until it does.
 */
class CameraScreenController(
    private val context: Context,
    display: Display,
    private val view: CameraScreenView,
) : SurfaceHolder.Callback, CameraController.Listener, PhotoSaver.Listener {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val cameraManager = context.getSystemService(CameraManager::class.java)
    private val catalog = CameraCatalog(cameraManager)
    private val camera = CameraController(cameraManager, this)
    private val look = LookParameters()
    private val sounds = CaptureSounds()
    private val photoSaver = PhotoSaver(context)
    private val recording = RecordingCoordinator(VideoRecorder(context), sounds, view)
    private val rotation = DisplayRotationWatcher(context, display, ::applySourceGeometry)

    private var resumed = false
    private var cameraPermitted = false
    private var rendererGeneration = 0
    private var renderer: ViewfinderRenderer? = null
    private var cameraTexture: SurfaceTexture? = null
    private var cameraSurface: Surface? = null
    private var cameraSpec: CameraSpec? = null
    private var previewSize: Resolution? = null
    private var windowSurface: Surface? = null
    private var windowSize: Resolution? = null
    private var torchOn = false

    /** True while the current renderer is drawing camera frames. */
    private var streaming = false

    /** A capture asked for while the camera was not streaming (e.g. right after a permission dialog). */
    private var pendingCapture: CaptureAction? = null

    val isRecording: Boolean get() = recording.isActive

    fun resume(cameraPermitted: Boolean) {
        resumed = true
        this.cameraPermitted = cameraPermitted
        rotation.start()
        val created = ViewfinderRenderer(context.assets, look, RendererEvents(++rendererGeneration))
        renderer = created
        recording.attach(created)
        val surface = windowSurface
        val size = windowSize
        if (surface != null && size != null) created.attachWindow(surface, size)
    }

    fun onCameraPermissionGranted() {
        cameraPermitted = true
        startCameraIfReady()
    }

    fun pause() {
        resumed = false
        streaming = false
        recording.stop()
        recording.attach(null)
        camera.close()
        cameraSurface?.release()
        cameraSurface = null
        cameraTexture = null
        renderer?.release()
        renderer = null
        rotation.stop()
    }

    fun destroy() {
        camera.release()
        sounds.release()
    }

    /** Runs [action] now if the camera is streaming (or it stops a recording); otherwise queues it. */
    fun capture(action: CaptureAction) {
        if (streaming || (action == CaptureAction.RECORD && recording.isActive)) {
            perform(action)
        } else {
            pendingCapture = action
        }
    }

    fun toggleTorch() {
        if (cameraSpec?.hasFlash != true) return
        torchOn = !torchOn
        camera.setTorch(torchOn)
        view.showTorch(available = true, on = torchOn)
    }

    override fun onPhotoSaved(capture: SavedCapture) = view.showCapture(capture)

    override fun onPhotoFailed() = view.showMessage(R.string.error_photo)

    override fun surfaceCreated(holder: SurfaceHolder) = Unit

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        val size = Resolution(width, height)
        val alreadyAttached = windowSurface != null
        windowSurface = holder.surface
        windowSize = size
        if (alreadyAttached) renderer?.resizeWindow(size) else renderer?.attachWindow(holder.surface, size)
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        windowSurface = null
        windowSize = null
        renderer?.detachWindow()
    }

    /** Camera thread. */
    override fun onCameraFailed() {
        mainHandler.post { view.showMessage(R.string.error_camera) }
    }

    private fun perform(action: CaptureAction) = when (action) {
        CaptureAction.PHOTO -> takePhoto()
        CaptureAction.RECORD -> recording.toggle()
    }

    private fun takePhoto() {
        val target = renderer ?: return
        sounds.playShutter()
        val takenAtMillis = System.currentTimeMillis()
        target.capturePhoto { frame ->
            if (frame != null) {
                photoSaver.save(frame, takenAtMillis, this)
            } else {
                // The renderer failed after the shutter sounded: say the photo didn't work.
                mainHandler.post(::onPhotoFailed)
            }
        }
    }

    private fun onCameraStreaming() {
        streaming = true
        val queued = pendingCapture ?: return
        pendingCapture = null
        perform(queued)
    }

    private fun startCameraIfReady() {
        val texture = cameraTexture ?: return
        if (!resumed || !cameraPermitted || cameraSurface != null) return
        val spec = cachedBackCamera()
        if (spec == null) {
            view.showMessage(R.string.error_camera)
            return
        }
        val size = PreviewSizeSelector.select(spec.previewSizes, OutputFormat.PHOTO, OutputFormat.ASPECT)
        texture.setDefaultBufferSize(size.width, size.height)
        previewSize = size
        applySourceGeometry()
        val surface = Surface(texture)
        cameraSurface = surface
        val fpsRange = FpsRangeSelector.select(spec.fpsRanges, OutputFormat.FRAME_RATE)
        camera.open(CameraController.PreviewConfig(spec, surface, fpsRange))
        view.hideMessage()
        view.showTorch(spec.hasFlash, torchOn)
    }

    /** The back camera's spec, read from Camera2 once and then cached. */
    private fun cachedBackCamera(): CameraSpec? {
        cameraSpec?.let { return it }
        return try {
            catalog.findBackCamera().also { cameraSpec = it }
        } catch (error: CameraAccessException) {
            Log.w(LOG_TAG, "Camera not accessible", error)
            null
        }
    }

    private fun applySourceGeometry() {
        val size = previewSize ?: return
        val spec = cameraSpec ?: return
        val previewRotation = CameraOrientation.previewRotation(rotation.degrees)
        val uprightSize = CameraOrientation.uprightSize(size, spec.sensorOrientation, previewRotation)
        renderer?.setSourceGeometry(uprightSize, previewRotation)
    }

    /** Callbacks of one specific renderer; those from an already released renderer are ignored. */
    private inner class RendererEvents(private val generation: Int) : ViewfinderRenderer.Listener {

        private val isCurrent get() = generation == rendererGeneration && resumed

        override fun onCameraTextureReady(surfaceTexture: SurfaceTexture) {
            if (!isCurrent) return
            cameraTexture = surfaceTexture
            startCameraIfReady()
        }

        override fun onCameraStreaming() {
            if (isCurrent) this@CameraScreenController.onCameraStreaming()
        }

        override fun onRendererFailed(error: RuntimeException) {
            Log.e(LOG_TAG, "Renderer failed", error)
            if (!isCurrent) return
            streaming = false
            view.showMessage(R.string.error_render)
        }
    }
}
