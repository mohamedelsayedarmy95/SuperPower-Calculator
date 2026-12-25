package com.superpowercalculator.math.numeric

import com.superpowercalculator.math.contracts.CancellationToken
import com.superpowercalculator.math.contracts.MonotonicClock

/** Request-local, single-thread-confined accounting. No counter is reset by a new arena. */
internal class NumericLedger(
    val budget: ScientificBudget,
    private val cancellation: CancellationToken = CancellationToken.NEVER,
    private val clock: MonotonicClock = MonotonicClock.SYSTEM,
) {
    private val started = clock.nanoTime()
    private var hardFailure: NumericLimitReached? = null
    private var evalOperations = 0
    private var evalIterations = 0
    private var checkOperations = 0
    private var checkIterations = 0
    private var held = 0L
    var peakUnits = 0L
        private set

    val heldUnits: Long get() = held

    fun operations(lane: NumericLane): Int =
        if (lane == NumericLane.EVALUATOR) evalOperations else checkOperations

    fun iterations(lane: NumericLane): Int =
        if (lane == NumericLane.EVALUATOR) evalIterations else checkIterations

    fun checkpoint() {
        if (cancellation.isCancelled()) throw NumericCancelled()
        hardFailure?.let { throw it }
        val elapsed = clock.nanoTime() - started
        if (elapsed >= budget.deadlineMillis * 1_000_000L) {
            hard(NumericLimit.DEADLINE, budget.deadlineMillis, elapsed / 1_000_000L, false)
        }
    }

    fun hard(kind: NumericLimit, cap: Long, measured: Long, predicted: Boolean): Nothing {
        if (cancellation.isCancelled()) throw NumericCancelled()
        val failure = hardFailure ?: NumericLimitReached(kind, cap, measured, predicted)
        hardFailure = failure
        throw failure
    }

    fun checkLimit(kind: NumericLimit, cap: Int, measured: Int) {
        checkpoint()
        if (measured > cap) hard(kind, cap.toLong(), measured.toLong(), false)
    }

    private fun laneLimit(
        lane: NumericLane, kind: NumericLimit, cap: Int, measured: Long, predicted: Boolean,
    ): Nothing {
        checkpoint()
        if (lane == NumericLane.VERIFIER) {
            throw CheckUnavailable(kind, cap.toLong(), measured, predicted)
        }
        hard(kind, cap.toLong(), measured, predicted)
    }

    /** Size consumed solely by a verifier is unavailable, not a shared failure (R-04). */
    fun sizeLimit(lane: NumericLane, kind: NumericLimit, cap: Int, measured: Long, predicted: Boolean = false) {
        checkpoint()
        if (measured > cap) laneLimit(lane, kind, cap, measured, predicted)
    }

    fun charge(lane: NumericLane, count: Int = 1) {
        require(count >= 0)
        checkpoint()
        val cap = if (lane == NumericLane.EVALUATOR) budget.evaluatorOperations else budget.verifierOperations
        val next = operations(lane).toLong() + count
        if (next > cap) laneLimit(lane, NumericLimit.OPERATIONS, cap, next, false)
        if (lane == NumericLane.EVALUATOR) evalOperations = next.toInt() else checkOperations = next.toInt()
    }

    fun iterate(lane: NumericLane) {
        checkpoint()
        val cap = if (lane == NumericLane.EVALUATOR) budget.evaluatorIterations else budget.verifierIterations
        val next = iterations(lane).toLong() + 1L
        if (next > cap) laneLimit(lane, NumericLimit.ITERATIONS, cap, next, false)
        if (lane == NumericLane.EVALUATOR) evalIterations = next.toInt() else checkIterations = next.toInt()
    }

    fun temporaryBits(lane: NumericLane, bits: Long, predicted: Boolean = true) {
        require(bits >= 0)
        checkpoint()
        val cap = if (lane == NumericLane.EVALUATOR) budget.temporaryBits else
            minOf(budget.temporaryBits, budget.verifierBits)
        if (bits > cap) laneLimit(lane, NumericLimit.TEMPORARY_BITS, cap, bits, predicted)
    }

    fun retain(units: Long) {
        require(units >= 0)
        checkpoint()
        if (units > budget.workspaceUnits - held) {
            val measured = if (units > Long.MAX_VALUE - held) Long.MAX_VALUE else held + units
            hard(NumericLimit.WORKSPACE, budget.workspaceUnits, measured, true)
        }
        held += units
        peakUnits = maxOf(peakUnits, held)
    }

    /** Cleanup must work after cancellation or a hard breach. */
    fun release(units: Long) {
        require(units in 0..held)
        held -= units
    }

    fun <T> reserve(units: Long, action: () -> T): T {
        retain(units)
        try {
            return action()
        } finally {
            release(units)
        }
    }
}

internal object NumericUnits {
    const val RECORD = 48L
    const val REFERENCE = 8L

    fun integer(bits: Long): Long {
        require(bits in 0L..32768L)
        return RECORD + (bits + 7L) / 8L
    }

    fun envelope(bits: Long): Long = 24L * integer(bits)

    fun text(units: Int): Long {
        require(units >= 0)
        return RECORD + 2L * units
    }
}

/**
 * Conservative scoped ownership: all returned numeric intermediates are charged until the
 * owner drops every reference and closes the arena. No early release on guessed liveness.
 * The future request coordinator must keep this arena live for all values that it retains.
 */
internal class NumericArena(val ledger: NumericLedger, val lane: NumericLane) {
    private var owned = 0L
    private var closed = false

    fun retain(units: Long) {
        require(!closed)
        ledger.retain(units)
        owned += units
    }

    fun <T> primitive(bits: Long, credits: Int = 1, action: () -> T): T {
        require(!closed)
        ledger.temporaryBits(lane, bits)
        ledger.charge(lane, credits)
        return ledger.reserve(NumericUnits.envelope(bits)) {
            val result = action()
            ledger.checkpoint()
            result
        }
    }

    /** Called inside the primitive reservation, before the result can outlive it. */
    fun retainInteger(bits: Long) = retain(NumericUnits.integer(bits) + NumericUnits.REFERENCE)

    fun close() {
        if (!closed) {
            closed = true
            ledger.release(owned)
            owned = 0L
        }
    }
}
