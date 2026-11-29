package io.github.azevedo1z.maku.capture

import android.content.Context
import android.os.Handler
import android.os.Looper
import java.io.IOException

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
            } catch (error: IOException) {
                mainHandler.post { listener.onRecordingFailed() }
                return@execute
            } catch (error: IllegalStateException) {
                // Includes MediaCodec.CodecException and an unavailable microphone.
                mainHandler.post { listener.onRecordingFailed() }
                return@execute
            }
            mainHandler.post { listener.onRecordingStarted(session) }
        }
    }

    private fun deliver(capture: SavedCapture?, listener: Listener) {
        mainHandler.post {
            if (capture != null) listener.onRecordingSaved(capture) else listener.onRecordingFailed()
        }
    }
}
