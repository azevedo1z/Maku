package io.github.azevedo1z.maku.capture

import android.media.MediaCodec
import android.media.MediaFormat
import android.media.MediaMuxer
import java.nio.ByteBuffer

/**
 * MediaMuxer shared by the audio and video encoders (each on its own thread, hence synchronized).
 * It only starts once every track has arrived; earlier samples are dropped.
 */
internal class MuxerSink(
    private val muxer: MediaMuxer,
    private val expectedTracks: Int,
    private val onStarted: () -> Unit,
) {
    private var addedTracks = 0
    private var started = false
    private var samplesWritten = 0

    @Synchronized
    fun addTrack(format: MediaFormat): Int {
        val track = muxer.addTrack(format)
        addedTracks++
        if (addedTracks == expectedTracks) {
            muxer.start()
            started = true
            onStarted()
        }
        return track
    }

    /** Returns false if the sample was dropped because the muxer has not started yet. */
    @Synchronized
    fun write(track: Int, buffer: ByteBuffer, info: MediaCodec.BufferInfo): Boolean {
        if (!started) return false
        muxer.writeSampleData(track, buffer, info)
        samplesWritten++
        return true
    }

    /** Closes the file. Returns true if it is valid (the muxer started and received samples). */
    @Synchronized
    fun finish(): Boolean {
        var valid = started && samplesWritten > 0
        try {
            if (started) muxer.stop()
        } catch (error: IllegalStateException) {
            valid = false
        } finally {
            muxer.release()
        }
        return valid
    }
}
