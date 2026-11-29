package io.github.azevedo1z.maku.render

import android.content.res.AssetManager
import android.graphics.SurfaceTexture
import android.opengl.EGLSurface
import android.os.Handler
import android.view.Surface
import io.github.azevedo1z.maku.OutputFormat
import io.github.azevedo1z.maku.PhotoFrame
import io.github.azevedo1z.maku.geometry.AspectFit
import io.github.azevedo1z.maku.geometry.Resolution
import io.github.azevedo1z.maku.geometry.ViewportRect
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.random.Random

/**
 * OpenGL state of the viewfinder: each camera frame is filtered once and handed to the screen and,
 * while recording, to the video encoder. Every method runs on the render thread.
 */
internal class ViewfinderPipeline(
    assets: AssetManager,
    look: LookParameters,
    renderHandler: Handler,
    frameListener: SurfaceTexture.OnFrameAvailableListener,
) {
    private class WindowTarget(val surface: EGLSurface, var size: Resolution, var viewport: ViewportRect)

    private val transform = TextureTransform()
    private val random = Random.Default
    private val glitches = GlitchScheduler(
        random, look.glitchesPerMinute, look.glitchMaxFrames, look.glitchMinIntensity, OutputFormat.FRAME_RATE,
    )
    private val previewEffects = FrameEffects()
    private val photoEffects = FrameEffects()
    private var window: WindowTarget? = null
    private var encoderSurface: EGLSurface? = null
    private var photoPipeline: LookPipeline? = null

    /** True once the camera has delivered its first frame. */
    var hasFrame = false
        private set

    private val egl = EglCore()
    private val idleSurface: EGLSurface
    private val quad: FullScreenQuad
    private val lookPasses: LookPasses
    private val presentPass: PresentPass
    private val copyPass: CopyPass
    private val preview: LookPipeline
    private val cameraTexture: CameraTexture

    init {
        try {
            idleSurface = egl.createOffscreenSurface(1, 1)
            egl.makeCurrent(idleSurface)
            quad = FullScreenQuad()
            val shaders = ShaderLibrary(assets, look.toShaderDefines())
            lookPasses = LookPasses(shaders, quad)
            presentPass = PresentPass(shaders, quad)
            copyPass = CopyPass(shaders, quad)
            preview = LookPipeline(OutputFormat.VIDEO, RowOrder.BOTTOM_FIRST, lookPasses)
            cameraTexture = CameraTexture(renderHandler, frameListener)
        } catch (error: Throwable) {
            // Cleanup boundary: destroying the context frees every GL object created so far.
            egl.release()
            throw error
        }
    }

    val surfaceTexture: SurfaceTexture get() = cameraTexture.surfaceTexture

    /** Attaches the screen surface and draws the latest frame on it right away, so it is never blank. */
    fun attachWindow(surface: Surface, size: Resolution) {
        detachWindow()
        val target = WindowTarget(egl.createWindowSurface(surface), size, viewportFor(size))
        window = target
        present(target)
    }

    /** Updates the window size and redraws the latest frame for it. */
    fun resizeWindow(size: Resolution) {
        val target = window ?: return
        target.size = size
        target.viewport = viewportFor(size)
        present(target)
    }

    fun detachWindow() {
        window?.let { releaseEglSurface(it.surface) }
        window = null
    }

    fun attachEncoder(surface: Surface) {
        detachEncoder()
        encoderSurface = egl.createWindowSurface(surface)
    }

    fun detachEncoder() {
        encoderSurface?.let(::releaseEglSurface)
        encoderSurface = null
    }

    fun setSourceGeometry(uprightSize: Resolution, rotationDegrees: Int) {
        transform.setGeometry(uprightSize, rotationDegrees, OutputFormat.ASPECT)
    }

    fun drawFrame() {
        val target = window
        egl.makeCurrent(target?.surface ?: idleSurface)
        cameraTexture.latchFrame(transform)
        hasFrame = true
        previewEffects.next(random, glitches.nextFrame())
        preview.render(cameraTexture.textureId, transform.matrix, previewEffects)
        encoderSurface?.let(::encode)
        if (target != null) present(target)
    }

    /** Filters the latest frame at photo resolution, without glitches. Null before the first camera frame. */
    fun capturePhoto(): PhotoFrame? {
        if (!hasFrame) return null
        egl.makeCurrent(idleSurface)
        val pipeline = photoPipeline
            ?: LookPipeline(OutputFormat.PHOTO, RowOrder.TOP_FIRST, lookPasses).also { photoPipeline = it }
        photoEffects.next(random, glitchIntensity = 0f)
        pipeline.render(cameraTexture.textureId, transform.matrix, photoEffects)
        val size = OutputFormat.PHOTO
        val pixels = ByteBuffer.allocateDirect(size.width * size.height * BYTES_PER_PIXEL)
            .order(ByteOrder.nativeOrder())
        pipeline.output.readPixels(pixels)
        pixels.rewind()
        return PhotoFrame(pixels, size)
    }

    fun release() {
        detachEncoder()
        detachWindow()
        cameraTexture.release()
        preview.release()
        photoPipeline?.release()
        lookPasses.release()
        presentPass.release()
        copyPass.release()
        quad.release()
        egl.makeNothingCurrent()
        egl.releaseSurface(idleSurface)
        egl.release()
    }

    private fun releaseEglSurface(surface: EGLSurface) {
        egl.makeCurrent(idleSurface)
        egl.releaseSurface(surface)
    }

    private fun encode(encoder: EGLSurface) {
        egl.makeCurrent(encoder)
        copyPass.draw(preview.output.texture, OutputFormat.VIDEO)
        // Same clock (System.nanoTime) as the audio track, which keeps both in sync.
        egl.setPresentationTime(encoder, System.nanoTime())
        egl.swapBuffers(encoder)
    }

    /** Draws the latest filtered frame on screen (black until the camera sends its first frame). */
    private fun present(target: WindowTarget) {
        egl.makeCurrent(target.surface)
        presentPass.draw(preview.output.texture, target.size, target.viewport, previewEffects.seed)
        egl.swapBuffers(target.surface)
    }

    private fun viewportFor(size: Resolution) = AspectFit.fitInside(size, OutputFormat.ASPECT)

    private companion object {
        const val BYTES_PER_PIXEL = 4
    }
}
