package com.superpowercalculator.math.numeric

import com.superpowercalculator.math.contracts.CancellationToken
import com.superpowercalculator.math.contracts.MonotonicClock
import com.superpowercalculator.math.contracts.Rational
import org.junit.Assert.*
import org.junit.Test
import java.math.BigInteger

/**
 * Findings A01 to A11 are listed in docs/reports/CAL-P05-B1-SOURCE-CORRECTION-01.md, findings
 * N01 to N10 in docs/reports/CAL-P05-B1-SOURCE-CORRECTION-01-INDEPENDENT-REVIEW.md.
 */
class ScientificFoundationTest {
    private val stoppedClock = MonotonicClock { 0L }

    private fun run(
        budget: ScientificBudget = ScientificBudget(),
        block: (NumericArena) -> Unit,
    ) {
        val ledger = NumericLedger(budget, clock = stoppedClock)
        val arena = NumericArena(ledger, NumericLane.EVALUATOR)
        try {
            block(arena)
        } finally {
            arena.close()
            assertEquals(0L, ledger.heldUnits)
        }
    }

    private inline fun <reified T : Throwable> expect(block: () -> Unit): T {
        try {
            block()
        } catch (failure: Throwable) {
            if (failure is T) return failure
            throw failure
        }
        throw AssertionError("expected " + T::class.java.name)
    }

    @Test fun budgetRejectsRaisedCaps() {
        expect<IllegalArgumentException> { ScientificBudget(temporaryBits = 32769) }
        expect<IllegalArgumentException> { ScientificBudget(workingDigits = 257) }
        expect<IllegalArgumentException> { ScientificBudget(workspaceUnits = -1) }
    }

    @Test fun exactOperationsPreserveCanonicalSignsAndReduction() = run { arena ->
        val exact = ScientificExact(arena)
        val a = Rational.of(-2, 3)
        val b = Rational.of(5, 7)
        assertEquals(Rational.of(1, 21), exact.add(a, b))
        assertEquals(Rational.of(-29, 21), exact.subtract(a, b))
        assertEquals(Rational.of(-10, 21), exact.multiply(a, b))
        assertEquals(Rational.of(-14, 15), exact.divide(a, b))
        assertEquals(Rational.of(2, 3), exact.negate(a))
        assertEquals(Rational.ZERO, exact.subtract(a, a))
    }

    @Test fun reductionPrecedesActualComponentAdmission() = run(ScientificBudget(componentBits = 4)) { arena ->
        val exact = ScientificExact(arena)
        assertEquals(Rational.ONE, exact.canonical(BigInteger.valueOf(256), BigInteger.valueOf(256)))
        val failure = expect<NumericLimitReached> { exact.canonical(BigInteger.valueOf(16), BigInteger.ONE) }
        assertEquals(NumericLimit.COMPONENT_BITS, failure.limit)
        assertFalse(failure.predicted)
        assertEquals(5L, failure.measured)
    }

    @Test fun integerComponentBoundaryAcceptedAfterReduction() = run { arena ->
        val exact = ScientificExact(arena)
        val a = exact.power(Rational.of(10), 1000)
        val b = exact.multiply(a, a)
        val value = exact.multiply(b, exact.power(Rational.of(10), 466))
        assertEquals(8192, value.numerator.bitLength())
        assertEquals(BigInteger.TEN.pow(2466), value.numerator)
    }

    @Test fun integerComponentBoundaryRejectedAfterReduction() = run { arena ->
        val exact = ScientificExact(arena)
        val a = exact.power(Rational.of(10), 1000)
        val b = exact.multiply(a, a)
        val failure = expect<NumericLimitReached> {
            exact.multiply(b, exact.power(Rational.of(10), 467))
        }
        assertEquals(NumericLimit.COMPONENT_BITS, failure.limit)
        assertEquals(8196L, failure.measured)
        assertFalse(failure.predicted)
    }

    @Test fun powerDoesNotDowngradeOversizedExactResults() = run { arena ->
        val failure = expect<NumericLimitReached> {
            ScientificExact(arena).power(Rational.of(10041667, 10000000), 360)
        }
        assertEquals(NumericLimit.COMPONENT_BITS, failure.limit)
    }

    @Test fun integerPowersAndZeroDomains() = run { arena ->
        val exact = ScientificExact(arena)
        assertEquals(Rational.of(-8, 27), exact.power(Rational.of(-2, 3), 3))
        assertEquals(Rational.of(27, 8), exact.power(Rational.of(2, 3), -3))
        assertEquals(Rational.ONE, exact.power(Rational.of(2), 0))
        assertEquals(Rational.ZERO, exact.power(Rational.ZERO, 2))
        expect<UndefinedArithmetic> { exact.power(Rational.ZERO, 0) }
        expect<UndefinedArithmetic> { exact.power(Rational.ZERO, -1) }
        expect<UndefinedArithmetic> { exact.divide(Rational.ONE, Rational.ZERO) }
    }

    @Test fun exponentMagnitudeCheckedWithoutIntOverflow() = run { arena ->
        val failure = expect<NumericLimitReached> { ScientificExact(arena).power(Rational.ONE, Int.MIN_VALUE) }
        assertEquals(NumericLimit.EXPONENT, failure.limit)
        assertEquals(2147483648L, failure.measured)
    }

    // Finding A05: an irrational root carries the witness that the checker needs.
    @Test fun rootExactnessAndNegativeDomain() = run { arena ->
        val exact = ScientificExact(arena)
        assertEquals(Rational.of(9, 4), (exact.exactRoot(Rational.of(81, 16)) as ExactRoot.Square).value)
        assertEquals(Rational.ZERO, (exact.exactRoot(Rational.ZERO) as ExactRoot.Square).value)
        val witness = (exact.exactRoot(Rational.of(2)) as ExactRoot.Nonsquare).witness
        assertEquals(RootComponent.NUMERATOR, witness.component)
        assertEquals(BigInteger.ONE, witness.floor)
        expect<UndefinedArithmetic> { exact.exactRoot(Rational.of(-2)) }
    }

    @Test fun integerNewtonMatchesSmallIndependentBrackets() = run { arena ->
        val ints = BoundedIntegers(arena)
        for (n in 0..120) {
            var expected = 0L
            while ((expected + 1) * (expected + 1) <= n) expected++
            assertEquals(BigInteger.valueOf(expected), ints.floorRoot(BigInteger.valueOf(n.toLong())))
        }
    }

    @Test fun integerNewtonHandlesLargeSquareAndNeighbours() = run { arena ->
        val ints = BoundedIntegers(arena)
        val root = BigInteger.ONE.shiftLeft(2048).add(BigInteger.valueOf(7))
        val square = root.multiply(root)
        assertEquals(root, ints.floorRoot(square))
        assertEquals(root.subtract(BigInteger.ONE), ints.floorRoot(square.subtract(BigInteger.ONE)))
        assertEquals(root, ints.floorRoot(square.add(BigInteger.ONE)))
    }

    @Test fun predictedTemporaryLimitPrecedesAllocation() = run(ScientificBudget(temporaryBits = 8)) { arena ->
        val failure = expect<NumericLimitReached> {
            BoundedIntegers(arena).multiply(BigInteger.valueOf(128), BigInteger.valueOf(128))
        }
        assertEquals(NumericLimit.TEMPORARY_BITS, failure.limit)
        assertTrue(failure.predicted)
        assertEquals(0, arena.ledger.operations(NumericLane.EVALUATOR))
    }

    @Test fun verifierQuotaDoesNotPoisonEvaluator() {
        val ledger = NumericLedger(ScientificBudget(verifierOperations = 0), clock = stoppedClock)
        expect<CheckUnavailable> { ledger.charge(NumericLane.VERIFIER) }
        ledger.charge(NumericLane.EVALUATOR)
        assertEquals(1, ledger.operations(NumericLane.EVALUATOR))
    }

    @Test fun verifierBitLimitIsCheckUnavailable() {
        val ledger = NumericLedger(ScientificBudget(verifierBits = 8), clock = stoppedClock)
        expect<CheckUnavailable> { ledger.temporaryBits(NumericLane.VERIFIER, 9) }
        ledger.checkpoint()
    }

    @Test fun sharedWorkspaceFailureIsTerminalForVerifier() {
        val ledger = NumericLedger(ScientificBudget(workspaceUnits = 1), clock = stoppedClock)
        val arena = NumericArena(ledger, NumericLane.VERIFIER)
        val failure = expect<NumericLimitReached> { arena.retain(2) }
        assertEquals(NumericLimit.WORKSPACE, failure.limit)
        assertSame(failure, expect<NumericLimitReached> { ledger.checkpoint() })
        arena.close()
    }

    @Test fun countersSurviveArenaReplacement() {
        val ledger = NumericLedger(ScientificBudget(evaluatorOperations = 1), clock = stoppedClock)
        val first = NumericArena(ledger, NumericLane.EVALUATOR)
        BoundedIntegers(first).add(BigInteger.ONE, BigInteger.ONE)
        first.close()
        val second = NumericArena(ledger, NumericLane.EVALUATOR)
        expect<NumericLimitReached> { BoundedIntegers(second).add(BigInteger.ONE, BigInteger.ONE) }
        second.close()
        assertEquals(1, ledger.operations(NumericLane.EVALUATOR))
        assertEquals(0L, ledger.heldUnits)
    }

    @Test fun cancellationOverridesPreviouslyObservedHardFailure() {
        var cancelled = false
        val ledger = NumericLedger(ScientificBudget(evaluatorOperations = 0),
            CancellationToken { cancelled }, stoppedClock)
        expect<NumericLimitReached> { ledger.charge(NumericLane.EVALUATOR) }
        cancelled = true
        expect<NumericCancelled> { ledger.checkpoint() }
    }

    @Test fun firstHardLimitSurvivesLaterDeadline() {
        var now = 0L
        val ledger = NumericLedger(ScientificBudget(evaluatorOperations = 0, deadlineMillis = 1),
            clock = MonotonicClock { now })
        val failure = expect<NumericLimitReached> { ledger.charge(NumericLane.EVALUATOR) }
        now = 2_000_000L
        assertSame(failure, expect<NumericLimitReached> { ledger.checkpoint() })
    }

    @Test fun deadlineAfterPrimitiveDiscardsResultAndReleasesReservation() {
        var now = 0L
        val ledger = NumericLedger(ScientificBudget(deadlineMillis = 1), clock = MonotonicClock { now })
        val arena = NumericArena(ledger, NumericLane.EVALUATOR)
        expect<NumericLimitReached> {
            arena.primitive(8) { now = 1_000_000L; BigInteger.ONE }
        }
        assertEquals(0L, ledger.heldUnits)
        arena.close()
    }
}
