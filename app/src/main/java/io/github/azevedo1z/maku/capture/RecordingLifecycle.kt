package io.github.azevedo1z.maku.capture

/**
 * Stop, finish and failure rules of one recording, free of Android so they can be unit-tested.
 *
 * - [stop] signals end of stream; the recording is finalized once every encoder has finished.
 * - An encoder failure before [stop] calls [interrupt]; the owner stops drawing and then calls
 *   [stop], which finalizes right away (nothing is signaled to the failed codecs).
 * - A failure after [stop] finalizes right away.
 * [finalize] runs at most once and must only schedule work: it is called while holding the lock.
 */
internal class RecordingLifecycle(
    private val encoderCount: Int,
    private val signalEndOfStream: () -> Unit,
    private val finalize: () -> Unit,
    private val interrupt: () -> Unit,
) {
    private var finishedEncoders = 0
    private var stopRequested = false
    private var finalizing = false
    private var failed = false

    val hasFailed: Boolean @Synchronized get() = failed

    @Synchronized
    fun stop() {
        if (stopRequested) return
        stopRequested = true
        if (failed) scheduleFinalize() else signalEndOfStream()
    }

    @Synchronized
    fun encoderFinished() {
        finishedEncoders++
        if (finishedEncoders == encoderCount) scheduleFinalize()
    }

    fun encoderFailed() {
        val shouldInterrupt = synchronized(this) {
            if (failed) return
            failed = true
            if (stopRequested) scheduleFinalize()
            !stopRequested
        }
        if (shouldInterrupt) interrupt()
    }

    private fun scheduleFinalize() {
        if (finalizing) return
        finalizing = true
        finalize()
    }
}
