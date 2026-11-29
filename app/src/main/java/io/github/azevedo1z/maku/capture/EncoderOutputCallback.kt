package io.github.azevedo1z.maku.capture

import android.media.MediaCodec
import android.media.MediaFormat
import java.nio.ByteBuffer

/** Output side shared by both encoders (async mode): registers the track and feeds samples to the muxer. */
internal abstract class EncoderOutputCallback(
    private val sink: MuxerSink,
    private val listener: EncoderListener,
) : MediaCodec.Callback() {

    private var track = NO_TRACK

    override fun onOutputFormatChanged(codec: MediaCodec, format: MediaFormat) {
        track = sink.addTrack(format)
    }

    override fun onOutputBufferAvailable(codec: MediaCodec, index: Int, info: MediaCodec.BufferInfo) {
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

    override fun onError(codec: MediaCodec, error: MediaCodec.CodecException) {
        listener.onEncoderFailed()
    }

    /** Returns false if the muxer dropped the sample. */
    protected open fun writeSample(track: Int, buffer: ByteBuffer, info: MediaCodec.BufferInfo): Boolean =
        sink.write(track, buffer, info)

    private companion object {
        const val NO_TRACK = -1
    }
}
