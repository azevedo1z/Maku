package io.github.azevedo1z.maku.capture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordingLifecycleTest {

    /** Counts what the lifecycle asked for, so each test reads as "given events, expect calls". */
    private class Calls {
        var endOfStream = 0
        var finalized = 0
        var interrupted = 0
    }

    private val calls = Calls()
    private val lifecycle = RecordingLifecycle(
        encoderCount = 2,
        signalEndOfStream = { calls.endOfStream++ },
        finalize = { calls.finalized++ },
        interrupt = { calls.interrupted++ },
    )

    @Test
    fun `normal stop signals end of stream and finalizes after both encoders finish`() {
        lifecycle.stop()
        lifecycle.encoderFinished()
        assertEquals(0, calls.finalized)

        lifecycle.encoderFinished()

        assertEquals(1, calls.endOfStream)
        assertEquals(1, calls.finalized)
        assertFalse(lifecycle.hasFailed)
    }

    @Test
    fun `stopping twice signals end of stream once`() {
        lifecycle.stop()
        lifecycle.stop()

        assertEquals(1, calls.endOfStream)
    }

    @Test
    fun `failure while recording interrupts and waits for stop before finalizing`() {
        lifecycle.encoderFailed()
        assertEquals(1, calls.interrupted)
        assertEquals(0, calls.finalized)

        lifecycle.stop()

        assertEquals(1, calls.finalized)
        assertEquals("failed codecs get no end of stream", 0, calls.endOfStream)
        assertTrue(lifecycle.hasFailed)
    }

    @Test
    fun `failure after stop finalizes without interrupting`() {
        lifecycle.stop()

        lifecycle.encoderFailed()

        assertEquals(0, calls.interrupted)
        assertEquals(1, calls.finalized)
    }

    @Test
    fun `both encoders failing interrupts once`() {
        lifecycle.encoderFailed()
        lifecycle.encoderFailed()

        assertEquals(1, calls.interrupted)
    }

    @Test
    fun `finalizes only once even if encoders finish after a failure`() {
        lifecycle.stop()
        lifecycle.encoderFailed()
        lifecycle.encoderFinished()
        lifecycle.encoderFinished()

        assertEquals(1, calls.finalized)
    }
}
