package io.github.azevedo1z.maku.capture

import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.view.Surface
import io.github.azevedo1z.maku.OutputFormat
import java.nio.ByteBuffer

/** Hardware H.264. Its input is a Surface the render thread draws the filtered frame into. */
internal class VideoEncoder(sink: MuxerSink, listener: EncoderListener) {

    private val thread = HandlerThread("MakuVideoEncoder").apply { start() }
    private val codec: MediaCodec
    val inputSurface: Surface

    /** Only touched on the encoder callback thread. */
    private var waitingForKeyFrame = true

    init {
        val size = OutputFormat.VIDEO
        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, size.width, size.height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, OutputFormat.VIDEO_BIT_RATE)
            setInteger(MediaFormat.KEY_FRAME_RATE, OutputFormat.FRAME_RATE)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, OutputFormat.KEY_FRAME_INTERVAL_SECONDS)
        }
        var created: MediaCodec? = null
        try {
            created = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            created.setCallback(Callback(sink, listener), Handler(thread.looper))
            created.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            inputSurface = created.createInputSurface()
            codec = created
        } catch (error: Throwable) {
            // Cleanup boundary: releases what was already created and rethrows the original error.
            created?.release()
            thread.quitSafely()
            throw error
        }
    }

    fun start() = codec.start()

    /** The muxer starts after the first samples; asking for a key frame keeps the video from starting gray. */
    fun requestKeyFrame() {
        codec.setParameters(Bundle().apply { putInt(MediaCodec.PARAMETER_KEY_REQUEST_SYNC_FRAME, 0) })
    }

    fun signalEndOfStream() = codec.signalEndOfInputStream()

    fun release() {
        codec.release()
        inputSurface.release()
        thread.quitSafely()
    }

    private inner class Callback(sink: MuxerSink, listener: EncoderListener) : EncoderOutputCallback(sink, listener) {

        override fun onInputBufferAvailable(codec: MediaCodec, index: Int) = Unit

        override fun writeSample(track: Int, buffer: ByteBuffer, info: MediaCodec.BufferInfo): Boolean {
            val isKeyFrame = info.flags and MediaCodec.BUFFER_FLAG_KEY_FRAME != 0
            if (waitingForKeyFrame && !isKeyFrame) return false
            val written = super.writeSample(track, buffer, info)
            if (written) waitingForKeyFrame = false
            return written
        }
    }
}
