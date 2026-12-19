package com.superpowercalculator.math.contracts

/** Nanosecond clock that only moves forward; System.nanoTime in production. */
fun interface MonotonicClock {
    fun nanoTime(): Long

    companion object {
        val SYSTEM = MonotonicClock { System.nanoTime() }
    }
}

/** Cooperative cancellation signal, polled at safe points. */
fun interface CancellationToken {
    fun isCancelled(): Boolean

    /** Who asked for cancellation. */
    val source: String get() = "caller"

    /** When cancellation was requested, if the token records it. */
    val requestedAtEpochMillis: Long? get() = null

    companion object {
        val NEVER = CancellationToken { false }
    }
}

/** Why an invocation stopped before producing an answer. */
sealed class StopReason {
    data class LimitReached(val breach: LimitBreach) : StopReason()

    data class CancellationRequested(
        val stage: Stage,
        val source: String,
        val requestedAtEpochMillis: Long?,
    ) : StopReason()
}

/** Unwinds the pipeline on a cooperative stop. Public entry points catch it. */
class InvocationStopped(val reason: StopReason) : RuntimeException(null, null, false, false)

/**
 * Deadline, cancellation, counters and working space for exactly one request, shared by every
 * stage so that no stage starts with a fresh allowance. Never reuse an instance or share it
 * between threads.
 */
class InvocationContext(
    val budget: Budget,
    private val cancellation: CancellationToken,
    private val clock: MonotonicClock,
) {
    private val startNanos = clock.nanoTime()
    private val deadlineNanos = budget.deadlineMillis * NANOS_PER_MILLI
    private var iterations = 0
    private var operations = 0
    private var keptUnits = 0L
    private var temporaryUnits = 0L

    /** Cancellation is tested before the deadline, so a simultaneous pair reports CANCELLED. */
    fun checkpoint(stage: Stage) {
        cancellationAt(stage)?.let { throw InvocationStopped(it) }
        deadlineBreachAt(stage)?.let { throw InvocationStopped(StopReason.LimitReached(it)) }
    }

    fun cancellationAt(stage: Stage): StopReason.CancellationRequested? =
        if (cancellation.isCancelled()) {
            StopReason.CancellationRequested(stage, cancellation.source, cancellation.requestedAtEpochMillis)
        } else {
            null
        }

    fun deadlineBreachAt(stage: Stage): LimitBreach? {
        // Subtracting two readings stays correct when nanoTime wraps around.
        val elapsed = clock.nanoTime() - startNanos
        if (elapsed < deadlineNanos) return null
        return LimitBreach(
            LimitKind.DEADLINE,
            budget.deadlineMillis,
            elapsed / NANOS_PER_MILLI,
            Measurement.OBSERVED,
            stage,
        )
    }

    /**
     * Charges working space that stays charged until the invocation ends, before it is
     * allocated. Units are those of [WorkspaceUnits].
     */
    fun retain(stage: Stage, units: Long) {
        requireWorkspace(stage, units)
        keptUnits += units
    }

    /** Holds working space for temporaries while [work] runs, on top of what is kept. */
    fun <T> reserve(stage: Stage, units: Long, work: () -> T): T {
        requireWorkspace(stage, units)
        temporaryUnits += units
        try {
            return work()
        } finally {
            temporaryUnits -= units
        }
    }

    private fun requireWorkspace(stage: Stage, units: Long) {
        require(units >= 0) { "a workspace charge cannot be negative" }
        val held = keptUnits + temporaryUnits
        // Both parts are within the budget, so only adding the new charge can overflow.
        val total = if (units > Long.MAX_VALUE - held) Long.MAX_VALUE else held + units
        if (total > budget.maxWorkspaceUnits) {
            stop(LimitKind.MEMORY, budget.maxWorkspaceUnits.toLong(), total, Measurement.PREDICTED, stage)
        }
    }

    /** Charges one pass of an engine-owned loop. */
    fun iterate(stage: Stage) {
        checkpoint(stage)
        iterations++
        if (iterations > budget.maxIterations) {
            stop(LimitKind.ITERATIONS, budget.maxIterations.toLong(), iterations.toLong(), Measurement.OBSERVED, stage)
        }
    }

    /** Charges one arithmetic operation before it runs. */
    fun chargeOperation(stage: Stage) {
        checkpoint(stage)
        operations++
        if (operations > budget.maxOperations) {
            stop(LimitKind.OPERATIONS, budget.maxOperations.toLong(), operations.toLong(), Measurement.OBSERVED, stage)
        }
    }

    /** Reports a breached limit, unless cancellation was requested in the meantime. */
    fun stop(kind: LimitKind, limit: Long, observed: Long, measurement: Measurement, stage: Stage): Nothing {
        cancellationAt(stage)?.let { throw InvocationStopped(it) }
        throw InvocationStopped(StopReason.LimitReached(LimitBreach(kind, limit, observed, measurement, stage)))
    }

    private companion object {
        const val NANOS_PER_MILLI = 1_000_000L
    }
}
