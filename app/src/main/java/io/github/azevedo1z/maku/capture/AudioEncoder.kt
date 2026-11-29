package io.github.azevedo1z.maku.capture

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaRecorder
import android.os.Handler
import android.os.HandlerThread
import io.github.azevedo1z.maku.OutputFormat
import java.nio.ByteOrder

/**
 * Microphone (CAMCORDER source) to AAC. Each free encoder input buffer is filled with one filtered
 * AudioRecord read; timestamps come from the sample count, so they have no jitter.
 */
internal class AudioEncoder(sink: MuxerSink, listener: EncoderListener) {

    private val thread = HandlerThread("MakuAudioEncoder").apply { start() }
    private val codec: MediaCodec
    private val record: AudioRecord
    private val chunk = ShortArray(CHUNK_SAMPLES)
    private val filter = LoFiAudioFilter(OutputFormat.AUDIO_SAMPLE_RATE)
    private var startTimeMicros = 0L
    private var samplesQueued = 0L

    @Volatile
    private var endRequested = false

    init {
        val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, OutputFormat.AUDIO_SAMPLE_RATE, MONO).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, OutputFormat.AUDIO_BIT_RATE)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, CHUNK_BYTES)
        }
        var createdCodec: MediaCodec? = null
        try {
            createdCodec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
            createdCodec.setCallback(Callback(sink, listener), Handler(thread.looper))
            createdCodec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            record = createAudioRecord()
            codec = createdCodec
        } catch (error: Throwable) {
            // Cleanup boundary: releases what was already created and rethrows the original error.
            createdCodec?.release()
            thread.quitSafely()
            throw error
        }
    }

    fun start() {
        startTimeMicros = System.nanoTime() / NANOS_PER_MICRO
        record.startRecording()
        codec.start()
    }

    fun signalEndOfStream() {
        endRequested = true
    }

    fun release() {
        record.stop()
        record.release()
        codec.release()
        thread.quitSafely()
    }

    private fun presentationTimeMicros() =
        startTimeMicros + samplesQueued * MICROS_PER_SECOND / OutputFormat.AUDIO_SAMPLE_RATE

    private inner class Callback(sink: MuxerSink, listener: EncoderListener) : EncoderOutputCallback(sink, listener) {

        override fun onInputBufferAvailable(codec: MediaCodec, index: Int) {
            val buffer = codec.getInputBuffer(index) ?: return
            val read = if (endRequested) END_OF_INPUT else record.read(chunk, 0, minOf(chunk.size, buffer.capacity() / Short.SIZE_BYTES))
            // A negative read is a microphone error: end the track so the video can still be saved.
            if (read < 0) {
                endRequested = true
                codec.queueInputBuffer(index, 0, 0, presentationTimeMicros(), MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                return
            }
            filter.process(chunk, read)
            buffer.clear()
            buffer.order(ByteOrder.nativeOrder()).asShortBuffer().put(chunk, 0, read)
            codec.queueInputBuffer(index, 0, read * Short.SIZE_BYTES, presentationTimeMicros(), 0)
            samplesQueued += read
        }
    }

    private companion object {
        const val MONO = 1
        const val CHUNK_SAMPLES = 2048
        const val CHUNK_BYTES = CHUNK_SAMPLES * Short.SIZE_BYTES
        const val END_OF_INPUT = -1
        const val NANOS_PER_MICRO = 1_000L
        const val MICROS_PER_SECOND = 1_000_000L

        /** Room for two chunks (or two minimum buffers) so the mic never overruns between reads. */
        const val RECORD_BUFFER_CHUNKS = 2

        /** The caller that creates the recording guarantees the RECORD_AUDIO permission. */
        @SuppressLint("MissingPermission")
        fun createAudioRecord(): AudioRecord {
            val minimum = AudioRecord.getMinBufferSize(
                OutputFormat.AUDIO_SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT,
            )
            check(minimum > 0) { "Unsupported audio format" }
            val record = AudioRecord(
                MediaRecorder.AudioSource.CAMCORDER,
                OutputFormat.AUDIO_SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                maxOf(minimum, CHUNK_BYTES) * RECORD_BUFFER_CHUNKS,
            )
            if (record.state != AudioRecord.STATE_INITIALIZED) {
                record.release()
                throw IllegalStateException("Microphone unavailable")
            }
            return record
        }
    }
}
