package io.github.azevedo1z.maku.ui

import io.github.azevedo1z.maku.capture.SavedCapture

/** What the controller asks the screen to show. Main thread only. */
interface CameraScreenView {
    fun showMessage(messageRes: Int)
    fun hideMessage()
    fun showCapture(capture: SavedCapture)
    fun showRecording(recording: Boolean)
    fun showRecordingTime(elapsedSeconds: Long)
    fun showTorch(available: Boolean, on: Boolean)
}
