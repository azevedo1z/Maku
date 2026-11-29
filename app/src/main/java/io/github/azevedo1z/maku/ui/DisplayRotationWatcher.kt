package io.github.azevedo1z.maku.ui

import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.Looper
import android.view.Display
import android.view.Surface

/**
 * Reports 180° turns of the screen (landscape to reverse landscape). That turn causes no
 * configuration change, so only DisplayManager notices it. Read the new value from [degrees].
 */
class DisplayRotationWatcher(
    context: Context,
    private val display: Display,
    private val onChanged: () -> Unit,
) : DisplayManager.DisplayListener {

    private val displayManager = context.getSystemService(DisplayManager::class.java)
    private val mainHandler = Handler(Looper.getMainLooper())

    var degrees = currentDegrees()
        private set

    fun start() {
        degrees = currentDegrees()
        displayManager.registerDisplayListener(this, mainHandler)
    }

    fun stop() = displayManager.unregisterDisplayListener(this)

    override fun onDisplayChanged(displayId: Int) {
        if (displayId != display.displayId) return
        val current = currentDegrees()
        if (current == degrees) return
        degrees = current
        onChanged()
    }

    override fun onDisplayAdded(displayId: Int) = Unit

    override fun onDisplayRemoved(displayId: Int) = Unit

    private fun currentDegrees() = when (display.rotation) {
        Surface.ROTATION_90 -> 90
        Surface.ROTATION_180 -> 180
        Surface.ROTATION_270 -> 270
        else -> 0
    }
}
