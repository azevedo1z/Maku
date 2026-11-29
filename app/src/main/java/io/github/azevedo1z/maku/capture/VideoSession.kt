package io.github.azevedo1z.maku.capture

import android.content.Context
import android.view.Surface
import io.github.azevedo1z.maku.storage.MediaKind
import io.github.azevedo1z.maku.storage.MediaOutput
import java.util.concurrent.Executor

/**
 * One recording: video and audio encoders feeding an MP4 muxer.
 *
 * Normal end: [stop] signals end of stream and the file is finalized once both encoders deliver it.
 * Failure: [onInterrupted] tells the caller, which must stop drawing into [inputSurface] and then call
 * [stop]; only then are the codecs released, so the render thread never draws into a dead codec.
 * Finalization runs on [finisher], because MediaCodec must not be released inside its own callback.
 */
class VideoSession private constructor(
    private val context: Context,
    private val output: MediaOutput,
    private val finisher: Executor,
    private val onInterrupted: () -> Unit,
    private val onDone: (SavedCapture?) -> Unit,
) : EncoderListener {

    private lateinit var sink: MuxerSink
    private lateinit var video: VideoEncoder
    private lateinit var audio: AudioEncoder
    private var finishedEncoders = 0
    private var failed = false
    private var stopRequested = false
    private var finalizing = false

    /** Surface the render thread draws frames into. */
    val inputSurface: Surface get() = video.inputSurface

    /** Call only after the render thread stopped drawing into [inputSurface]. Safe to call twice. */
    fun stop() = synchronized(this) {
        if (stopRequested) return@synchronized
        stopRequested = true
        if (failed) {
            scheduleFinalize()
        } else {
            video.signalEndOfStream()
            audio.signalEndOfStream()
        }
    }

    override fun onEncoderFinished() = synchronized(this) {
        finishedEncoders++
        if (finishedEncoders == ENCODER_COUNT) scheduleFinalize()
    }

    override fun onEncoderFailed() {
        val notifyCaller = synchronized(this) {
            if (failed) return
            failed = true
            if (stopRequested) scheduleFinalize()
            !stopRequested
        }
        if (notifyCaller) onInterrupted()
    }

    private fun scheduleFinalize() {
        if (finalizing) return
        finalizing = true
        finisher.execute(::finalizeRecording)
    }

    private fun finalizeRecording() {
        video.release()
        audio.release()
        val valid = sink.finish() && !synchronized(this) { failed }
        if (!valid) {
            output.discard()
            onDone(null)
            return
        }
        val uri = output.publish()
        onDone(SavedCapture(uri, MediaKind.VIDEO, uri?.let { VideoThumbnails.firstFrame(context, it) }))
    }

    private fun open() {
        val muxer = output.createMuxer()
        var audioEncoder: AudioEncoder? = null
        var videoEncoder: VideoEncoder? = null
        try {
            sink = MuxerSink(muxer, ENCODER_COUNT, onStarted = { video.requestKeyFrame() })
            audioEncoder = AudioEncoder(sink, this).also { audio = it }
            videoEncoder = VideoEncoder(sink, this).also { video = it }
            audioEncoder.start()
            videoEncoder.start()
        } catch (error: Throwable) {
            // Cleanup boundary: frees the microphone and codecs before rethrowing the original error.
            videoEncoder?.release()
            audioEncoder?.release()
            muxer.release()
            throw error
        }
    }

    companion object {
        private const val ENCODER_COUNT = 2

        /**
         * Creates and starts a recording. Blocking; the caller guarantees the RECORD_AUDIO permission.
         * [onInterrupted] runs on an encoder thread if an encoder fails mid-recording. [onDone] runs on
         * [finisher] with the saved capture, or null if the recording failed.
         * @throws java.io.IOException or IllegalStateException if the file, microphone or encoders fail.
         */
        fun start(
            context: Context,
            takenAtMillis: Long,
            finisher: Executor,
            onInterrupted: () -> Unit,
            onDone: (SavedCapture?) -> Unit,
        ): VideoSession {
            val output = MediaOutput.create(context, MediaKind.VIDEO, takenAtMillis)
            val session = VideoSession(context.applicationContext, output, finisher, onInterrupted, onDone)
            try {
                session.open()
            } catch (error: Throwable) {
                // Cleanup boundary: removes the empty gallery entry and rethrows the original error.
                output.discard()
                throw error
            }
            return session
        }
    }
}
