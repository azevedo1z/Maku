package io.github.azevedo1z.maku.capture

import android.media.MediaCodec
import android.media.MediaFormat
import java.nio.ByteBuffer

/**
 * Callback shared by both encoders (async mode): registers the track and feeds samples to the muxer.
 * Every callback runs under one lock, and [retire] takes the same lock, so releasing the codec never
 * races a callback that is still using it; callbacks that arrive after [retire] are ignored.
 */
internal abstract class EncoderOutputCallback(
    private val sink: MuxerSink,
    private val listener: EncoderListener,
) : MediaCodec.Callback() {

    private val lock = Any()
    private var retired = false
    private var track = NO_TRACK

    /** Waits for any running callback, runs [release] and ignores every later callback. */
    fun retire(release: () -> Unit) = synchronized(lock) {
        retired = true
        release()
    }

    final override fun onInputBufferAvailable(codec: MediaCodec, index: Int) = whileActive {
        onInputBuffer(codec, index)
    }

    final override fun onOutputFormatChanged(codec: MediaCodec, format: MediaFormat) = whileActive {
        track = sink.addTrack(format)
    }

    final override fun onOutputBufferAvailable(
        codec: MediaCodec,
        index: Int,
        info: MediaCodec.BufferInfo,
    ) = whileActive {
        val isConfig = info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0
        if (!isConfig && info.size > 0 && track != NO_TRACK) {
            codec.getOutputBuffer(index)?.let { buffer ->
                buffer.position(info.offset)
                buffer.limit(info.offset + info.size)
                writeSample(track, buffer, info)
            }
        }
        codec.releaseOutputBuffer(index, false)
        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) listener.onEncoderFinished()
    }

    final override fun onError(codec: MediaCodec, error: MediaCodec.CodecException) = whileActive {
        listener.onEncoderFailed()
    }

    /** Fills an input buffer; only the audio encoder has byte-buffer input. */
    protected open fun onInputBuffer(codec: MediaCodec, index: Int) = Unit

    /** Returns false if the muxer dropped the sample. */
    protected open fun writeSample(track: Int, buffer: ByteBuffer, info: MediaCodec.BufferInfo): Boolean =
        sink.write(track, buffer, info)

    private inline fun whileActive(block: () -> Unit) {
        synchronized(lock) {
            if (!retired) block()
        }
    }

    private companion object {
        const val NO_TRACK = -1
    }
}
