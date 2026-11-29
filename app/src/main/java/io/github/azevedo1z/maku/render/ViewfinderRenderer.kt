package io.github.azevedo1z.maku.render

import android.content.res.AssetManager
import android.graphics.SurfaceTexture
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.os.Process
import android.view.Surface
import io.github.azevedo1z.maku.PhotoFrame
import io.github.azevedo1z.maku.geometry.Resolution
import io.github.azevedo1z.maku.runBlocking

/**
 * Facade over the render thread. Public methods are called on the main thread and forwarded to the
 * render thread, which is the only one that touches the [ViewfinderPipeline].
 */
class ViewfinderRenderer(
    assets: AssetManager,
    look: LookParameters,
    private val listener: Listener,
) : SurfaceTexture.OnFrameAvailableListener {

    interface Listener {
        /** Main thread: the texture exists and the camera can be opened on it. */
        fun onCameraTextureReady(surfaceTexture: SurfaceTexture)

        /** Main thread: the first camera frame was drawn, so captures can run now. */
        fun onCameraStreaming()

        /** Main thread: an OpenGL/EGL error stopped the viewfinder. */
        fun onRendererFailed(error: RuntimeException)
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val thread = HandlerThread("MakuRender", Process.THREAD_PRIORITY_DISPLAY).apply { start() }
    private val handler = Handler(thread.looper)
    private val notifyStreaming = Runnable { listener.onCameraStreaming() }
    private var pipeline: ViewfinderPipeline? = null

    init {
        post {
            val created = ViewfinderPipeline(assets, look, handler, this)
            pipeline = created
            mainHandler.post { listener.onCameraTextureReady(created.surfaceTexture) }
        }
    }

    override fun onFrameAvailable(surfaceTexture: SurfaceTexture) {
        guarded {
            val current = pipeline ?: return@guarded
            val firstFrame = !current.hasFrame
            current.drawFrame()
            if (firstFrame) mainHandler.post(notifyStreaming)
        }
    }

    fun attachWindow(surface: Surface, size: Resolution) = post { pipeline?.attachWindow(surface, size) }

    fun resizeWindow(size: Resolution) = post { pipeline?.resizeWindow(size) }

    /** Blocks until the window is released: SurfaceView requires that before destroying its surface. */
    fun detachWindow() = handler.runBlocking { guarded { pipeline?.detachWindow() } }

    fun setSourceGeometry(uprightSize: Resolution, rotationDegrees: Int) =
        post { pipeline?.setSourceGeometry(uprightSize, rotationDegrees) }

    fun attachEncoder(surface: Surface) = post { pipeline?.attachEncoder(surface) }

    /** Blocks until drawing into the encoder stops, so the end of the video can be signaled. */
    fun detachEncoder() = handler.runBlocking { guarded { pipeline?.detachEncoder() } }

    /** [onCaptured] runs on the render thread; the caller decides where to take the frame. */
    fun capturePhoto(onCaptured: (PhotoFrame?) -> Unit) = post { onCaptured(pipeline?.capturePhoto()) }

    fun release() {
        handler.runBlocking {
            guarded {
                pipeline?.release()
                pipeline = null
            }
        }
        thread.quitSafely()
    }

    private fun post(block: () -> Unit) {
        handler.post { guarded(block) }
    }

    /** Error boundary of the render thread: GL/EGL failures surface as IllegalStateException (check). */
    private inline fun guarded(block: () -> Unit) {
        try {
            block()
        } catch (error: RuntimeException) {
            val failed = pipeline
            pipeline = null
            // Best effort: the GL state is already broken, so a second failure here is expected and ignored.
            runCatching { failed?.release() }
            mainHandler.post { listener.onRendererFailed(error) }
        }
    }
}
