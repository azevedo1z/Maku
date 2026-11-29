package io.github.azevedo1z.maku.capture

import android.media.MediaCodec
import android.media.MediaFormat
import android.media.MediaMuxer
import java.nio.ByteBuffer

/** The part of MediaMuxer that [MuxerSink] uses, so its gating rules can be unit-tested with a fake. */
internal interface SampleMuxer {
    fun addTrack(format: MediaFormat): Int
    fun start()
    fun writeSampleData(track: Int, buffer: ByteBuffer, info: MediaCodec.BufferInfo)
    fun stop()
    fun release()
}

internal class AndroidSampleMuxer(private val muxer: MediaMuxer) : SampleMuxer {
    override fun addTrack(format: MediaFormat) = muxer.addTrack(format)
    override fun start() = muxer.start()
    override fun writeSampleData(track: Int, buffer: ByteBuffer, info: MediaCodec.BufferInfo) =
        muxer.writeSampleData(track, buffer, info)
    override fun stop() = muxer.stop()
    override fun release() = muxer.release()
}
