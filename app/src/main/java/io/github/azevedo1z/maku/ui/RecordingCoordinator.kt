package io.github.azevedo1z.maku.ui

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import io.github.azevedo1z.maku.R
import io.github.azevedo1z.maku.capture.SavedCapture
import io.github.azevedo1z.maku.capture.VideoRecorder
import io.github.azevedo1z.maku.capture.VideoSession
import io.github.azevedo1z.maku.render.ViewfinderRenderer

/**
 * Recording state on the main thread: starts, hooks the encoder up to the renderer, shows the timer
 * and stops. Each attempt has its own [Attempt], so late callbacks from a cancelled recording never
 * touch the current one.
 */
class RecordingCoordinator(
    private val recorder: VideoRecorder,
    private val sounds: CaptureSounds,
    private val view: CameraScreenView,
) {
    private val handler = Handler(Looper.getMainLooper())
    private var renderer: ViewfinderRenderer? = null
    private var attempt: Attempt? = null
    private var session: VideoSession? = null
    private var startedAtMillis = 0L

    private val tick = object : Runnable {
        override fun run() {
            view.showRecordingTime((SystemClock.elapsedRealtime() - startedAtMillis) / MILLIS_PER_SECOND)
            handler.postDelayed(this, MILLIS_PER_SECOND)
        }
    }

    val isActive: Boolean get() = attempt != null

    fun attach(renderer: ViewfinderRenderer?) {
        this.renderer = renderer
    }

    fun toggle() {
        if (isActive) stop() else start()
    }

    /** Stops the current recording (or cancels one still opening). Safe to call with no recording. */
    fun stop() {
        val current = attempt ?: return
        attempt = null
        val active = session ?: run {
            current.cancelled = true
            return
        }
        session = null
        renderer?.detachEncoder()
        active.stop()
        sounds.playRecordingStop()
        endRecordingUi()
    }

    private fun start() {
        val next = Attempt()
        attempt = next
        sounds.playRecordingStart()
        recorder.start(next)
    }

    private fun endRecordingUi() {
        handler.removeCallbacks(tick)
        view.showRecordingStopped()
    }

    private inner class Attempt : VideoRecorder.Listener {

        var cancelled = false

        private val isCurrent get() = attempt === this

        override fun onRecordingStarted(session: VideoSession) {
            val target = renderer
            if (cancelled || !isCurrent || target == null) {
                cancelled = true
                session.stop()
                return
            }
            this@RecordingCoordinator.session = session
            target.attachEncoder(session.inputSurface)
            startedAtMillis = SystemClock.elapsedRealtime()
            view.showRecordingStarted()
            handler.post(tick)
        }

        override fun onRecordingInterrupted() {
            // Same path as a user stop: detach the encoder first, then let the session finalize.
            if (isCurrent) stop()
        }

        override fun onRecordingSaved(capture: SavedCapture) = view.showCapture(capture)

        override fun onRecordingFailed() {
            if (!cancelled) view.showMessage(R.string.error_video)
            // Failed while opening: nothing was attached yet, just go back to idle.
            if (isCurrent && session == null) attempt = null
        }
    }

    private companion object {
        const val MILLIS_PER_SECOND = 1_000L
    }
}
