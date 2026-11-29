package io.github.azevedo1z.maku.capture

import java.util.concurrent.Executor
import java.util.concurrent.Executors

/**
 * Single I/O thread for captures, living as long as the process: a recording that ends after the
 * screen closes can still be finalized. It also keeps photos and videos saved in order.
 */
object CaptureExecutor : Executor {

    private val worker = Executors.newSingleThreadExecutor { task -> Thread(task, "MakuIo") }

    override fun execute(command: Runnable) = worker.execute(command)
}
