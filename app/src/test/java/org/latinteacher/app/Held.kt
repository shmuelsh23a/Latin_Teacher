package org.latinteacher.app

import java.util.concurrent.AbstractExecutorService
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.TimeUnit

/** A worker for a test: it keeps the work it is handed until [run] is called, and then does it in order. */
internal class Held : AbstractExecutorService() {
    val waiting = ArrayList<Runnable>()
    private var closed = false
    override fun execute(work: Runnable) {
        if (closed) throw RejectedExecutionException()
        waiting += work
    }
    fun run() {
        while (waiting.isNotEmpty()) waiting.removeAt(0).run()
    }
    override fun shutdown() { closed = true }
    override fun shutdownNow(): List<Runnable> = waiting.toList().also { closed = true }
    override fun isShutdown() = closed
    override fun isTerminated() = closed && waiting.isEmpty()
    override fun awaitTermination(timeout: Long, unit: TimeUnit) = isTerminated
}
