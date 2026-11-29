package io.github.azevedo1z.maku

import android.os.ConditionVariable
import android.os.Handler

/** Tag for every log line of the app. */
internal const val LOG_TAG = "Maku"

/**
 * Runs [block] on this handler's thread and waits for it to finish. Returns at once if the thread
 * already quit (post fails), and always wakes the caller, even when [block] throws.
 */
internal fun Handler.runBlocking(block: () -> Unit) {
    val done = ConditionVariable()
    val posted = post {
        try {
            block()
        } finally {
            done.open()
        }
    }
    if (posted) done.block()
}

/** Cleanup boundary: runs [block]; if it throws, runs [cleanup] and rethrows the original error. */
internal inline fun <T> cleanupOnFailure(cleanup: () -> Unit, block: () -> T): T =
    try {
        block()
    } catch (error: Throwable) {
        cleanup()
        throw error
    }
