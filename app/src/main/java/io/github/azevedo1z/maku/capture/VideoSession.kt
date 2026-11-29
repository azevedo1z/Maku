package io.github.azevedo1z.maku.capture

import android.content.Context
import android.util.Log
import android.view.Surface
import io.github.azevedo1z.maku.LOG_TAG
import io.github.azevedo1z.maku.cleanupOnFailure
import io.github.azevedo1z.maku.storage.MediaKind
import io.github.azevedo1z.maku.storage.MediaOutput
import java.util.concurrent.Executor

/**
 * One recording: video and audio encoders feeding an MP4 muxer. The stop/finish/failure rules live
 * in [RecordingLifecycle]; this class wires them to the codecs and the gallery file. Finalization
 * runs on [finisher], because MediaCodec must not be released inside its own callback.
 */
class VideoSession private constructor(
    private val context: Context,
    private val output: MediaOutput,
    private val finisher: Executor,
    onInterrupted: () -> Unit,
    private val onDone: (SavedCapture?) -> Unit,
) : EncoderListener {

    private val lifecycle = RecordingLifecycle(
        encoderCount = ENCODER_COUNT,
        signalEndOfStream = {
            video.signalEndOfStream()
            audio.signalEndOfStream()
        },
        finalize = { finisher.execute(::finalizeRecording) },
        interrupt = onInterrupted,
    )
    private lateinit var sink: MuxerSink
    private lateinit var video: VideoEncoder
    private lateinit var audio: AudioEncoder

    /** Surface the render thread draws frames into. */
    val inputSurface: Surface get() = video.inputSurface

    /** Call only after the render thread stopped drawing into [inputSurface]. Safe to call twice. */
    fun stop() = lifecycle.stop()

    override fun onEncoderFinished() = lifecycle.encoderFinished()

    override fun onEncoderFailed() = lifecycle.encoderFailed()

    /** Thread boundary of [finisher]: whatever fails, the file is cleaned up and [onDone] is called. */
    private fun finalizeRecording() {
        val saved = try {
            video.release()
            audio.release()
            publishIfValid()
        } catch (error: Exception) {
            Log.w(LOG_TAG, "Could not finalize the recording", error)
            runCatching { output.discard() }
            null
        }
        onDone(saved)
    }

    private fun publishIfValid(): SavedCapture? {
        val valid = sink.finish() && !lifecycle.hasFailed
        if (!valid) {
            output.discard()
            return null
        }
        val uri = output.publish()
        return SavedCapture(uri, MediaKind.VIDEO, uri?.let { Thumbnails.fromVideo(context, it) })
    }

    private fun open() {
        val muxer = AndroidSampleMuxer(output.createMuxer())
        sink = MuxerSink(muxer, ENCODER_COUNT, onStarted = { video.requestKeyFrame() })
        audio = cleanupOnFailure(muxer::release) { AudioEncoder(sink, this) }
        video = cleanupOnFailure({ audio.release(); muxer.release() }) { VideoEncoder(sink, this) }
        cleanupOnFailure({ video.release(); audio.release(); muxer.release() }) {
            audio.start()
            video.start()
        }
    }

    companion object {
        private const val ENCODER_COUNT = 2

        /**
         * Creates and starts a recording. Blocking; the caller guarantees the RECORD_AUDIO permission.
         * [onInterrupted] runs on an encoder thread if an encoder fails mid-recording: stop drawing into
         * the session, then call [stop]. [onDone] runs on [finisher] with the saved capture, or null.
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
            cleanupOnFailure(output::discard) { session.open() }
            return session
        }
    }
}
