package com.superpowercalculator.app.calculator

import android.content.Context
import android.os.Handler
import android.os.Looper
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit

/**
 * Process-lifetime private-history owner, not a global calculator session. Activity
 * recreation/relaunch never creates a second file writer. No Activity is retained.
 * Main-thread access only; Android file construction and every disk call are lazy IO.
 */
internal object AndroidHistoryOwner {
    private var controller: HistoryPersistenceController? = null

    fun get(context: Context): HistoryPersistenceController {
        check(Looper.myLooper() == Looper.getMainLooper())
        controller?.let { return it }
        val app = context.applicationContext
        val handler = Handler(Looper.getMainLooper())
        val result = HistoryPersistenceController(
            storeFactory = { HistoryStore(AndroidHistoryFile(app)) },
            dispatcher = SingleHistoryIoExecutor(),
            delivery = object : HistoryCompletionDelivery {
                override fun post(action: Runnable): Boolean = handler.post(action)
                override fun schedule(action: Runnable): Boolean = handler.postDelayed(action, 32L)
                override fun cancel(action: Runnable) = handler.removeCallbacks(action)
            },
        )
        controller = result
        result.start()
        return result
    }
}

/** One worker and one handoff slot; never executes disk work on the submitting thread. */
private class SingleHistoryIoExecutor : CalculationDispatcher {
    private val executor = ThreadPoolExecutor(
        1, 1, 30L, TimeUnit.SECONDS, ArrayBlockingQueue(1),
        { runnable -> Thread(runnable, "superpower-history-io").apply { isDaemon = true } },
        ThreadPoolExecutor.AbortPolicy(),
    ).apply { allowCoreThreadTimeOut(true) }

    override fun submit(task: Runnable): Boolean = try {
        executor.execute(task)
        true
    } catch (_: RejectedExecutionException) {
        false
    }

    override fun shutdown() { executor.shutdown() }
}
