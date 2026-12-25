package com.superpowercalculator.math.numeric

import com.superpowercalculator.math.contracts.CancellationToken
import com.superpowercalculator.math.contracts.MonotonicClock
import com.superpowercalculator.math.contracts.Rational
import org.junit.Assert.*
import org.junit.Test
import java.math.BigInteger

/**
 * Findings A01 to A11 are listed in docs/reports/CAL-P05-B1-SOURCE-CORRECTION-01.md, findings
 * N01 to N10 in docs/reports/CAL-P05-B1-SOURCE-CORRECTION-01-INDEPENDENT-REVIEW.md, and
 * finding N12 in docs/reports/CAL-P05-B1-SOVEREIGN-AUTONOMOUS-CLOSURE-02.md.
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

    // Finding N12: fourteen of the eighteen ratified ceilings could change without failing a test.
    @Test fun budgetRejectsRaisedCaps() {
        val ratified = ScientificBudget(inputUnits = 4096, literalDigits = 1024, exponentMagnitude = 1000,
            tokens = 2048, groupingDepth = 64, astDepth = 4096, astNodes = 4096, componentBits = 8192,
            temporaryBits = 32768, workingDigits = 256, evaluatorOperations = 10000, evaluatorIterations = 100000,
            verifierOperations = 10000, verifierIterations = 100000, verifierBits = 32768,
            workspaceUnits = 16777216L, deadlineMillis = 5000L, outputUnits = 8192)
        assertEquals(ratified, ScientificBudget())
        val raises = listOf<(ScientificBudget) -> ScientificBudget>(
            { it.copy(inputUnits = it.inputUnits + 1) },
            { it.copy(literalDigits = it.literalDigits + 1) },
            { it.copy(exponentMagnitude = it.exponentMagnitude + 1) },
            { it.copy(tokens = it.tokens + 1) },
            { it.copy(groupingDepth = it.groupingDepth + 1) },
            { it.copy(astDepth = it.astDepth + 1) },
            { it.copy(astNodes = it.astNodes + 1) },
            { it.copy(componentBits = it.componentBits + 1) },
            { it.copy(temporaryBits = it.temporaryBits + 1) },
            { it.copy(workingDigits = it.workingDigits + 1) },
            { it.copy(evaluatorOperations = it.evaluatorOperations + 1) },
            { it.copy(evaluatorIterations = it.evaluatorIterations + 1) },
            { it.copy(verifierOperations = it.verifierOperations + 1) },
            { it.copy(verifierIterations = it.verifierIterations + 1) },
            { it.copy(verifierBits = it.verifierBits + 1) },
            { it.copy(workspaceUnits = it.workspaceUnits + 1) },
            { it.copy(deadlineMillis = it.deadlineMillis + 1) },
            { it.copy(outputUnits = it.outputUnits + 1) },
        )
        for (raise in raises) expect<IllegalArgumentException> { raise(ratified) }
        expect<IllegalArgumentException> { ScientificBudget(workspaceUnits = -1) }
    }

    /** The limit that the block reaches on a new ledger, or null. */
    private fun limitReached(budget: ScientificBudget, block: (NumericLedger) -> Unit): String? {
        try {
            block(NumericLedger(budget, clock = stoppedClock))
        } catch (e: NumericLimitReached) {
            return "${e.limit} ${e.measured} over ${e.ceiling}"
        } catch (e: CheckUnavailable) {
            return "checker ${e.limit} ${e.measured} over ${e.ceiling}"
        }
        return null
    }

    // Finding N12, continued: a quota may be used up exactly, by either lane.
    @Test fun ledgerQuotasAdmitTheirCeilingAndRejectOneMore() {
        val evaluator = NumericLane.EVALUATOR
        val verifier = NumericLane.VERIFIER
        val budget = ScientificBudget(evaluatorOperations = 2, evaluatorIterations = 3, verifierOperations = 4,
            verifierIterations = 5, temporaryBits = 9, verifierBits = 8, workspaceUnits = 10)
        fun assertQuota(ceiling: Int, reached: String, use: (NumericLedger, Int) -> Unit) {
            assertNull(limitReached(budget) { use(it, ceiling) })
            assertEquals(reached, limitReached(budget) { use(it, ceiling + 1) })
        }
        assertQuota(2, "OPERATIONS 3 over 2") { ledger, n -> ledger.charge(evaluator, n) }
        assertQuota(3, "ITERATIONS 4 over 3") { ledger, n -> repeat(n) { ledger.iterate(evaluator) } }
        assertQuota(9, "TEMPORARY_BITS 10 over 9") { ledger, n -> ledger.temporaryBits(evaluator, n.toLong()) }
        assertQuota(10, "WORKSPACE 11 over 10") { ledger, n -> repeat(n) { ledger.retain(1) } }
        assertQuota(4, "checker OPERATIONS 5 over 4") { ledger, n -> ledger.charge(verifier, n) }
        assertQuota(5, "checker ITERATIONS 6 over 5") { ledger, n -> repeat(n) { ledger.iterate(verifier) } }
        assertQuota(8, "checker TEMPORARY_BITS 9 over 8") { ledger, n -> ledger.temporaryBits(verifier, n.toLong()) }
        // The checker is also bound by the shared temporary ceiling when that is the lower one.
        assertEquals("checker TEMPORARY_BITS 8 over 7",
            limitReached(budget.copy(temporaryBits = 7)) { it.temporaryBits(verifier, 8) })
    }

    // Finding N12, continued: a monotonic clock may start anywhere and may wrap around.
    @Test fun deadlineCountsTheTimeSinceTheStart() {
        for (origin in listOf(0L, 7_000_000L, -7_000_000L, Long.MAX_VALUE)) {
            var now = origin
            val ledger = NumericLedger(ScientificBudget(deadlineMillis = 2), clock = MonotonicClock { now })
            now = origin + 1_999_999L
            ledger.checkpoint()
            now = origin + 2_000_000L
            val failure = expect<NumericLimitReached> { ledger.checkpoint() }
            assertEquals(NumericLimit.DEADLINE, failure.limit)
            assertEquals(2L, failure.measured)
        }
    }

    // Finding N12, continued: nothing lowers the recorded use except releasing what is held.
    @Test fun negativeAmountsAndClosedArenasAreRejected() {
        val ledger = NumericLedger(ScientificBudget(), clock = stoppedClock)
        val arena = NumericArena(ledger, NumericLane.EVALUATOR)
        arena.retain(5)
        expect<IllegalArgumentException> { ledger.charge(NumericLane.EVALUATOR, -1) }
        expect<IllegalArgumentException> { ledger.temporaryBits(NumericLane.EVALUATOR, -1) }
        expect<IllegalArgumentException> { ledger.retain(-1) }
        expect<IllegalArgumentException> { ledger.release(-1) }
        expect<IllegalArgumentException> { ledger.release(6) }
        assertEquals(5L, ledger.heldUnits)
        arena.close()
        arena.close()
        assertEquals(0L, ledger.heldUnits)
        expect<IllegalArgumentException> { arena.retain(1) }
        expect<IllegalArgumentException> { arena.primitive(1) { BigInteger.ONE } }
    }

    // Finding N12, continued: the amendment sets I(b) = 48 + ceil(b/8) for an integer, T(n) = 48 + 2n for
    // text, 48 for a record, 8 for a reference and a reserve of 24 I(b) while a primitive runs.
    @Test fun workspaceUnitsFollowTheRatifiedModel() = run { arena ->
        assertEquals(listOf(48L, 49L, 49L, 50L, 4144L), listOf(0L, 1L, 8L, 9L, 32768L).map { NumericUnits.integer(it) })
        assertEquals(58L, NumericUnits.text(5))
        val ledger = arena.ledger
        fun held(action: () -> Unit): Long {
            val before = ledger.heldUnits
            action()
            return ledger.heldUnits - before
        }
        var reserved = 0L
        assertEquals(0L, held { arena.primitive(8) { reserved = ledger.heldUnits } })
        assertEquals(24L * 49L, reserved)
        // An integer predicted at two bits, with its reference.
        assertEquals(49L + 8L, held { BoundedIntegers(arena).add(BigInteger.ONE, BigInteger.ONE) })
        // One divisor and two quotients of one bit, then the pair: a record, a reference and two integers.
        // Credits: three primitives and the ten that cover the factory's own reduction.
        val before = ledger.operations(NumericLane.EVALUATOR)
        assertEquals(3L * 57L + 48L + 8L + 2L * 49L,
            held { ScientificExact(arena).canonical(BigInteger.ONE, BigInteger.ONE) })
        assertEquals(13, ledger.operations(NumericLane.EVALUATOR) - before)
        // Two records, a reference and an integer of eight bits; then a record and two references.
        val intervals = ScientificIntervals(arena, 32)
        val decimal = intervals.decimals.decimal(BigInteger.valueOf(255), 0)
        assertEquals(2L * 48L + 8L + 49L, held { intervals.decimals.decimal(BigInteger.valueOf(255), 0) })
        assertEquals(48L + 2L * 8L, held { intervals.interval(decimal, decimal) })
    }

    @Test fun exactOperationsPreserveCanonicalSignsAndReduction() = run { arena ->
        val exact = ScientificExact(arena)
        val a = Rational.of(-2, 3)
        val b = Rational.of(5, 7)
        assertEquals(Rational.of(1, 21), exact.add(a, b))
        assertEquals(Rational.of(-29, 21), exact.subtract(a, b))
        assertEquals(Rational.of(-10, 21), exact.multiply(a, b))
        assertEquals(Rational.of(-14, 15), exact.divide(a, b))
        assertEquals(Rational.of(2, 3), exact.divide(a, Rational.of(-1)))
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
        assertEquals(Rational.of(3, 2), exact.power(Rational.of(2, 3), -1))
        assertEquals(Rational.ONE, exact.power(Rational.of(2), 0))
        assertEquals(Rational.ZERO, exact.power(Rational.ZERO, 2))
        expect<UndefinedArithmetic> { exact.power(Rational.ZERO, 0) }
        expect<UndefinedArithmetic> { exact.power(Rational.ZERO, -1) }
        expect<UndefinedArithmetic> { exact.divide(Rational.ONE, Rational.ZERO) }
        expect<UndefinedArithmetic> { exact.canonical(BigInteger.ONE, BigInteger.ZERO) }
        expect<UndefinedArithmetic> { BoundedIntegers(arena).divide(BigInteger.ONE, BigInteger.ZERO) }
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

    // Finding N12, continued: the amendment's bounds, with one more bit for a negative operand.
    @Test fun integerPredictionsFollowTheRatifiedBounds() {
        fun assertPredicted(bits: Int, action: (BoundedIntegers) -> Unit) {
            assertNull(limitReached(ScientificBudget(temporaryBits = bits)) {
                action(BoundedIntegers(NumericArena(it, NumericLane.EVALUATOR)))
            })
            run(ScientificBudget(temporaryBits = bits - 1)) { arena ->
                val failure = expect<NumericLimitReached> { action(BoundedIntegers(arena)) }
                assertEquals(NumericLimit.TEMPORARY_BITS, failure.limit)
                assertEquals(bits.toLong(), failure.measured)
                assertTrue(failure.predicted)
            }
        }
        val a = BigInteger.valueOf(200)
        val b = BigInteger.valueOf(15)
        assertPredicted(9) { it.add(a, b) }
        assertPredicted(9) { it.subtract(a, b) }
        assertPredicted(12) { it.multiply(a, b) }
        assertPredicted(8) { it.divide(a, b) }
        assertPredicted(8) { it.gcd(a, b) }
        assertPredicted(8) { it.compare(a, b) }
        assertPredicted(13) { it.shiftLeft(a, 5) }
        assertPredicted(8) { it.shiftRight(a, 5) }
        assertPredicted(9) { it.negate(a.negate()) }
        assertPredicted(10) { it.add(a.negate(), b) }
        assertPredicted(1) { it.add(BigInteger.ZERO, BigInteger.ZERO) }
        assertPredicted(3323) { it.powerOfTen(1000) }
    }

    // Finding N12, continued: the absolute value that measures a negative result is charged as well.
    @Test fun eachIntegerPrimitiveCostsOneCredit() = run { arena ->
        val ints = BoundedIntegers(arena)
        fun assertCredits(expected: Int, action: () -> Unit) {
            val before = arena.ledger.operations(NumericLane.EVALUATOR)
            action()
            assertEquals(expected, arena.ledger.operations(NumericLane.EVALUATOR) - before)
        }
        assertCredits(1) { ints.subtract(BigInteger.TEN, BigInteger.ONE) }
        assertCredits(2) { ints.subtract(BigInteger.ONE, BigInteger.TEN) }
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
