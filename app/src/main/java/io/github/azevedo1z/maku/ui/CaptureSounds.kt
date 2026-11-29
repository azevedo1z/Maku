package io.github.azevedo1z.maku.ui

import android.media.MediaActionSound

/** Standard system camera sounds (mandatory in some countries, and free in APK size). */
class CaptureSounds {

    private val sound = MediaActionSound().apply {
        load(MediaActionSound.SHUTTER_CLICK)
        load(MediaActionSound.START_VIDEO_RECORDING)
        load(MediaActionSound.STOP_VIDEO_RECORDING)
    }

    fun playShutter() = sound.play(MediaActionSound.SHUTTER_CLICK)

    fun playRecordingStart() = sound.play(MediaActionSound.START_VIDEO_RECORDING)

    fun playRecordingStop() = sound.play(MediaActionSound.STOP_VIDEO_RECORDING)

    fun release() = sound.release()
}
