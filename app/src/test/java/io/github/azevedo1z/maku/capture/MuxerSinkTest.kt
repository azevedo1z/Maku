package io.github.azevedo1z.maku.capture

import android.media.MediaCodec
import android.media.MediaFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer

/** Android classes here come from the mockable android.jar (unitTests.isReturnDefaultValues). */
class MuxerSinkTest {

    private class FakeMuxer(private val failOnStop: Boolean = false) : SampleMuxer {
        var tracks = 0
        var started = false
        var samples = 0
        var released = false

        override fun addTrack(format: MediaFormat) = tracks++
        override fun start() {
            started = true
        }
        override fun writeSampleData(track: Int, buffer: ByteBuffer, info: MediaCodec.BufferInfo) {
            samples++
        }
        override fun stop() {
            if (failOnStop) throw IllegalStateException("stop failed")
        }
        override fun release() {
            released = true
        }
    }

    private val format = MediaFormat()
    private val buffer = ByteBuffer.allocate(1)
    private val info = MediaCodec.BufferInfo()
    private var startedCallbacks = 0

    private fun sink(muxer: FakeMuxer) = MuxerSink(muxer, expectedTracks = 2, onStarted = { startedCallbacks++ })

    @Test
    fun `drops samples until every track arrived`() {
        val muxer = FakeMuxer()
        val sink = sink(muxer)
        sink.addTrack(format)

        val written = sink.write(0, buffer, info)

        assertFalse(written)
        assertFalse(muxer.started)
        assertEquals(0, muxer.samples)
    }

    @Test
    fun `starts once with the last track and then writes`() {
        val muxer = FakeMuxer()
        val sink = sink(muxer)
        sink.addTrack(format)
        sink.addTrack(format)

        val written = sink.write(1, buffer, info)

        assertTrue(muxer.started)
        assertEquals(1, startedCallbacks)
        assertTrue(written)
        assertEquals(1, muxer.samples)
    }

    @Test
    fun `file with samples is valid`() {
        val muxer = FakeMuxer()
        val sink = sink(muxer)
        sink.addTrack(format)
        sink.addTrack(format)
        sink.write(0, buffer, info)

        assertTrue(sink.finish())
        assertTrue(muxer.released)
    }

    @Test
    fun `file without samples is invalid`() {
        val muxer = FakeMuxer()
        val sink = sink(muxer)
        sink.addTrack(format)
        sink.addTrack(format)

        assertFalse(sink.finish())
    }

    @Test
    fun `never started file is invalid and still released`() {
        val muxer = FakeMuxer()

        assertFalse(sink(muxer).finish())
        assertTrue(muxer.released)
    }

    @Test
    fun `failed stop makes the file invalid and still releases`() {
        val muxer = FakeMuxer(failOnStop = true)
        val sink = sink(muxer)
        sink.addTrack(format)
        sink.addTrack(format)
        sink.write(0, buffer, info)

        assertFalse(sink.finish())
        assertTrue(muxer.released)
    }
}
