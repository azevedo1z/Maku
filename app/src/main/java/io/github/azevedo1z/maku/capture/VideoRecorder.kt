package io.github.azevedo1z.maku.capture

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import io.github.azevedo1z.maku.LOG_TAG

/** Opens and finalizes recordings on [CaptureExecutor]; callbacks come back on the main thread. */
class VideoRecorder(context: Context) {

    interface Listener {
        fun onRecordingStarted(session: VideoSession)

        /** An encoder failed mid-recording: stop drawing into the session, then call [VideoSession.stop]. */
        fun onRecordingInterrupted()

        fun onRecordingSaved(capture: SavedCapture)
        fun onRecordingFailed()
    }

    private val context = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    fun start(listener: Listener) {
        val takenAtMillis = System.currentTimeMillis()
        CaptureExecutor.execute {
            val session = try {
                VideoSession.start(
                    context,
                    takenAtMillis,
                    CaptureExecutor,
                    onInterrupted = { mainHandler.post { listener.onRecordingInterrupted() } },
                    onDone = { capture -> deliver(capture, listener) },
                )
            } catch (error: Exception) {
                // Thread boundary: file, microphone and codec setup throw a mix of checked and runtime errors.
                Log.w(LOG_TAG, "Could not start recording", error)
                null
            }
            mainHandler.post {
                if (session != null) listener.onRecordingStarted(session) else listener.onRecordingFailed()
            }
        }
    }

    private fun deliver(capture: SavedCapture?, listener: Listener) {
        mainHandler.post {
            if (capture != null) listener.onRecordingSaved(capture) else listener.onRecordingFailed()
        }
    }
}
