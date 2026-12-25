package com.superpowercalculator.math.numeric

import com.superpowercalculator.math.contracts.MonotonicClock
import com.superpowercalculator.math.contracts.Rational
import org.junit.Assert.*
import org.junit.Test
import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode

/**
 * Findings A01 to A11 are listed in docs/reports/CAL-P05-B1-SOURCE-CORRECTION-01.md, findings
 * N01 to N10 in docs/reports/CAL-P05-B1-SOURCE-CORRECTION-01-INDEPENDENT-REVIEW.md, and
 * finding N12 in docs/reports/CAL-P05-B1-SOVEREIGN-AUTONOMOUS-CLOSURE-02.md.
 */
class ScientificIntervalsTest {
    private val clock = MonotonicClock { 0L }

    private fun run(
        working: Int = 32, budget: ScientificBudget = ScientificBudget(),
        lane: NumericLane = NumericLane.EVALUATOR,
        block: (ScientificIntervals, NumericLedger) -> Unit,
    ) {
        val ledger = NumericLedger(budget, clock = clock)
        val arena = NumericArena(ledger, lane)
        try {
            block(ScientificIntervals(arena, working), ledger)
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

    private fun ScientificIntervals.d(text: String): DirectedDecimals.Decimal {
        val raw = BigDecimal(text)
        return decimals.decimal(raw.unscaledValue(), raw.scale())
    }

    private fun ScientificIntervals.i(lo: String, hi: String) = interval(d(lo), d(hi))

    private fun equal(expected: String, actual: DirectedDecimals.Decimal) {
        assertEquals("expected " + expected + " but was " + actual.value,
            0, BigDecimal(expected).compareTo(actual.value))
    }

    private fun bounds(lo: String, hi: String, actual: ScientificIntervals.Interval) {
        equal(lo, actual.lower)
        equal(hi, actual.upper)
    }

    @Test fun directedExactPromotionDoesNotRoundBothEndpointsNearest() = run(working = 3) { m, _ ->
        bounds("0.333", "0.334", m.fromExact(Rational.of(1, 3)))
        bounds("-0.334", "-0.333", m.fromExact(Rational.of(-1, 3)))
    }

    @Test fun intervalAdditionSubtractionUseCorrectCorners() = run(working = 3) { m, _ ->
        val a = m.i("1.23", "1.24")
        val b = m.i("-0.456", "-0.455")
        bounds("0.774", "0.785", m.add(a, b))
        bounds("1.68", "1.70", m.subtract(a, b))
    }

    @Test fun negativeMagnitudeMetadataDoesNotRejectNonPowerOfTwoNegation() = run { m, _ ->
        equal("-3", m.decimals.negate(m.d("3")))
        equal("-4", m.decimals.negate(m.d("4")))
        assertEquals(2L, m.d("-3").bits)
        assertEquals(3L, m.d("-4").bits)
    }

    @Test fun unaryNegationReversesEndpointOrder() = run { m, _ ->
        bounds("-5", "2", m.negate(m.i("-2", "5")))
        expect<IllegalArgumentException> { m.i("5", "-2") }
    }

    @Test fun multiplicationChoosesAllFourCornersWithOutwardRounding() = run(working = 3) { m, ledger ->
        val a = m.i("-2.22", "1.11")
        val b = m.i("-3", "4")
        val before = ledger.iterations(NumericLane.EVALUATOR)
        bounds("-8.88", "6.66", m.multiply(a, b))
        assertEquals(3, ledger.iterations(NumericLane.EVALUATOR) - before)
    }

    @Test fun tightSquareIncludesZeroAndDoesNotInventNegativeLowerBound() = run { m, _ ->
        bounds("0", "9", m.square(m.i("-3", "2")))
        bounds("4", "9", m.square(m.i("-3", "-2")))
        bounds("4", "9", m.square(m.i("2", "3")))
    }

    @Test fun positiveDenominatorDivisionSelectsRatiosBeforeRoundingAndCostsTwentyCredits() =
        run(working = 3) { m, ledger ->
            val a = m.i("-2", "5")
            val b = m.i("3", "7")
            val before = ledger.operations(NumericLane.EVALUATOR)
            val loops = ledger.iterations(NumericLane.EVALUATOR)
            bounds("-0.667", "1.67", m.divide(a, b))
            assertEquals(20, ledger.operations(NumericLane.EVALUATOR) - before)
            assertEquals(3, ledger.iterations(NumericLane.EVALUATOR) - loops)
        }

    @Test fun negativeDenominatorDivisionNormalizesBothSigns() = run(working = 3) { m, ledger ->
        val a = m.i("-2", "5")
        val b = m.i("-7", "-3")
        val before = ledger.operations(NumericLane.EVALUATOR)
        bounds("-1.67", "0.667", m.divide(a, b))
        assertEquals(24, ledger.operations(NumericLane.EVALUATOR) - before)
    }

    @Test fun singletonZeroAndUncertainZeroDenominatorAreDifferent() = run { m, _ ->
        val a = m.i("1", "1")
        expect<UndefinedArithmetic> { m.divide(a, m.i("0", "0")) }
        expect<ScientificIntervals.Unresolved> { m.divide(a, m.i("0", "1")) }
        expect<ScientificIntervals.Unresolved> { m.divide(a, m.i("-1", "0")) }
        expect<ScientificIntervals.Unresolved> { m.divide(a, m.i("-1", "1")) }
        expect<UndefinedArithmetic> { m.decimals.quotient(m.d("1"), m.decimals.zero(), RoundingMode.FLOOR) }
    }

    // Finding A10: both endpoints share one decimal grid and one integer root.
    @Test fun rootGridMatchesHandSpecifiedSqrtTwoBounds() = run { m, ledger ->
        val before = ledger.operations(NumericLane.EVALUATOR)
        val loops = ledger.iterations(NumericLane.EVALUATOR)
        val result = m.rootOfExact(Rational.of(2))
        // Derived: exponent comparison 1, scaling 11, quotient 1,
        // Newton 35 (7 iterations plus setup/certificate), lower round 1,
        // upper bracket 4 and upper round 1 = 54. Not a measured run.
        assertEquals(54, ledger.operations(NumericLane.EVALUATOR) - before)
        // Scaling 1, the six bits of the exponent 62 of ten, and the 7 Newton iterations.
        assertEquals(14, ledger.iterations(NumericLane.EVALUATOR) - loops)
        bounds("1.4142135623730950488016887242096", "1.4142135623730950488016887242097", result)
        assertTrue(result.lower.value.multiply(result.lower.value).compareTo(BigDecimal("2")) < 0)
        assertTrue(result.upper.value.multiply(result.upper.value).compareTo(BigDecimal("2")) > 0)
        equal("1.414213562373095", m.rounded(result, 16).value)
    }

    @Test fun rootOfRationalHandlesNegativeDecimalExponentAndExactGridPoint() = run(working = 3) { m, _ ->
        bounds("0.5", "0.5", m.rootOfExact(Rational.of(1, 4)))
        bounds("0.0316", "0.0317", m.rootOfExact(Rational.of(1, 1000)))
    }

    @Test fun rootGridOutwardCarryAndMonotonicEndpoints() = run(working = 1) { m, _ ->
        bounds("9", "10", m.rootOfExact(Rational.of(99)))
        bounds("0", "2", m.root(m.i("0", "4")))
    }

    @Test fun rootDomainDoesNotClampNegativeLowerEndpoint() = run { m, _ ->
        expect<UndefinedArithmetic> { m.root(m.i("-4", "-1")) }
        expect<ScientificIntervals.Unresolved> { m.root(m.i("-1", "0")) }
        bounds("0", "0", m.root(m.i("0", "0")))
    }

    @Test fun smallScaleRootAvoidsBuildingUncancelledFullDenominator() = run(working = 3) { m, _ ->
        bounds("1.41E-2000", "1.42E-2000", m.root(m.i("2E-4000", "2E-4000")))
    }

    @Test fun endpointAgreementRejectsHalfEvenTieCrossing() = run { m, _ ->
        expect<ScientificIntervals.Unresolved> { m.rounded(m.i("2.5", "2.51"), 1) }
        equal("2", m.rounded(m.i("2.49", "2.5"), 1).value)
    }

    @Test fun absoluteErrorUsesBothEndpointsEvenWhenRoundedValueIsOutsideInterval() = run { m, _ ->
        val result = m.rounded(m.i("1.2341", "1.2342"), 3)
        equal("1.23", result.value)
        equal("0.0042", result.absoluteError)
    }

    @Test fun rawOverscaleZeroCannotHideInvalidRepresentation() = run { m, _ ->
        val failure = expect<NumericLimitReached> { m.decimals.decimal(BigInteger.ZERO, 4352) }
        assertEquals(NumericLimit.DECIMAL_SCALE, failure.limit)
    }

    @Test fun retainedScaleAndExponentAreSeparateChecks() = run(working = 256) { m, _ ->
        val coefficient = BigInteger.TEN.pow(255).add(BigInteger.ONE)
        val valid = m.decimals.endpoint(m.decimals.decimal(coefficient, 4351))
        assertEquals(-4096L, valid.adjusted)
        val failure = expect<NumericLimitReached> { m.decimals.endpoint(m.d("1E-4097")) }
        assertEquals(NumericLimit.DECIMAL_EXPONENT, failure.limit)
    }

    @Test fun temporaryScaleRejectedBeforeDecimalArithmetic() = run { m, _ ->
        val failure = expect<NumericLimitReached> { m.decimals.decimal(BigInteger.ONE, 8703) }
        assertEquals(NumericLimit.DECIMAL_SCALE, failure.limit)
    }

    @Test fun verifierOwnDecimalSizeDoesNotPoisonSharedLedger() =
        run(lane = NumericLane.VERIFIER) { m, ledger ->
            expect<CheckUnavailable> { m.decimals.endpoint(m.d("1E-4097")) }
            ledger.checkpoint()
            ledger.charge(NumericLane.EVALUATOR)
        }

    @Test fun verifierOwnReducedComponentSizeDoesNotPoisonSharedLedger() {
        val ledger = NumericLedger(ScientificBudget(componentBits = 3), clock = clock)
        val arena = NumericArena(ledger, NumericLane.VERIFIER)
        try {
            expect<CheckUnavailable> {
                ScientificExact(arena).canonical(BigInteger.valueOf(8), BigInteger.ONE)
            }
            ledger.checkpoint()
            ledger.charge(NumericLane.EVALUATOR)
        } finally {
            arena.close()
        }
        assertEquals(0L, ledger.heldUnits)
    }

    // Finding A10: the shared root keeps the zero and the negative domain rules.
    @Test fun sharedExactRootEndpointsPreserveZeroAndNegativeDomain() = run { m, _ ->
        bounds("0", "0", m.rootOfExact(Rational.ZERO))
        expect<UndefinedArithmetic> { m.rootOfExact(Rational.of(-2)) }
    }

    /** The exact extremes are given in sixths and rounded outward to two digits. */
    private fun assertTight(label: String, sixths: List<Int>, actual: ScientificIntervals.Interval) {
        fun outward(value: Int, direction: RoundingMode) =
            BigDecimal(value).divide(BigDecimal(6), MathContext(2, direction))
        assertEquals(label, 0, outward(sixths.minOf { it }, RoundingMode.FLOOR).compareTo(actual.lower.value))
        assertEquals(label, 0, outward(sixths.maxOf { it }, RoundingMode.CEILING).compareTo(actual.upper.value))
    }

    // Finding N12, continued: every pair of intervals with whole ends from -3 to 3. No square with the
    // longer side above zero had been tested. All corners are whole sixths, so they need no rounding.
    @Test fun smallIntervalOperationsAreTight() {
        val intervals = (-3..3).flatMap { low -> (low..3).map { high -> low to high } }
        for ((a, b) in intervals) {
            run(working = 2) { m, _ ->
                val squares = listOf(6 * a * a, 6 * b * b)
                assertTight("[$a, $b]^2", if (a <= 0 && b >= 0) squares + 0 else squares, m.square(m.i("$a", "$b")))
            }
            for ((c, d) in intervals) run(working = 2) { m, _ ->
                val x = m.i("$a", "$b")
                val y = m.i("$c", "$d")
                val label = "[$a, $b] and [$c, $d]"
                assertTight(label, listOf(6 * (a + c), 6 * (b + d)), m.add(x, y))
                assertTight(label, listOf(6 * (a - d), 6 * (b - c)), m.subtract(x, y))
                assertTight(label, listOf(6 * a * c, 6 * a * d, 6 * b * c, 6 * b * d), m.multiply(x, y))
                if (c > 0 || d < 0)
                    assertTight(label, listOf(6 * a / c, 6 * a / d, 6 * b / c, 6 * b / d), m.divide(x, y))
            }
        }
    }

    /** Compares squares: the three-digit ends are one last place apart, or equal for an exact root. */
    private fun assertRootIsTight(n: BigDecimal, d: BigDecimal, root: ScientificIntervals.Interval) {
        val label = "$n / $d"
        val low = root.lower.value
        val high = root.upper.value
        val order = low.multiply(low).multiply(d).compareTo(n)
        assertTrue(label, order <= 0 && high.multiply(high).multiply(d).compareTo(n) >= 0)
        val lastPlace = BigDecimal.ONE.scaleByPowerOfTen(root.lower.adjusted.toInt() - 2)
        assertEquals(label, 0, high.subtract(low).compareTo(if (order == 0) BigDecimal.ZERO else lastPlace))
    }

    // Finding N12, continued: no tested fraction above one needed its first exponent estimate corrected.
    @Test fun smallRootsAreTight() {
        for (n in 1..30) for (scale in -2..3) run(working = 3) { m, _ ->
            val value = BigDecimal(BigInteger.valueOf(n.toLong()), scale)
            val point = m.d(value.toString())
            assertRootIsTight(value, BigDecimal.ONE, m.root(m.interval(point, point)))
        }
        for (n in 1..120) for (d in listOf(1, 3, 7, 99, 101, 1000)) run(working = 3) { m, _ ->
            assertRootIsTight(BigDecimal(n), BigDecimal(d), m.rootOfExact(Rational.of(n.toLong(), d.toLong())))
        }
    }

    // Finding N12, continued: the last admitted and the first rejected value of each decimal limit.
    @Test fun decimalLimitsHoldAtTheirBoundaries() {
        val ten = BigInteger.TEN
        run(working = 3) { m, _ ->
            // The adjusted exponent of the first is 509 - 8702 = -8193.
            m.decimals.decimal(ten.pow(509), 8702)
            m.decimals.decimal(BigInteger.ONE, -8193)
            m.decimals.endpoint(m.d("1E+4096"))
            m.decimals.endpoint(m.d("1E-4096"))
            m.decimals.endpoint(m.d("123"))
        }
        // The largest retained scale belongs to 256 digits with the adjusted exponent -4096.
        run(working = 256) { m, _ ->
            m.decimals.endpoint(m.decimals.decimal(ten.pow(255).add(BigInteger.ONE), 4351))
        }
        fun assertLimited(limit: NumericLimit, ceiling: Long, action: (ScientificIntervals) -> Unit) =
            run(working = 3) { m, _ ->
                val failure = expect<NumericLimitReached> { action(m) }
                assertEquals(limit, failure.limit)
                assertEquals(ceiling, failure.ceiling)
                assertEquals(ceiling + 1, failure.measured)
            }
        assertLimited(NumericLimit.DECIMAL_SCALE, 8702) { it.decimals.decimal(ten.pow(509), 8703) }
        assertLimited(NumericLimit.DECIMAL_SCALE, 8702) { it.decimals.decimal(BigInteger.ONE, -8703) }
        assertLimited(NumericLimit.DECIMAL_EXPONENT, 8193) { it.decimals.decimal(ten.pow(508), 8702) }
        assertLimited(NumericLimit.DECIMAL_EXPONENT, 8193) { it.decimals.decimal(BigInteger.ONE, -8194) }
        assertLimited(NumericLimit.DECIMAL_SCALE, 4096) { it.decimals.endpoint(it.d("1E+4097")) }
        assertLimited(NumericLimit.DECIMAL_SCALE, 4351) { it.decimals.endpoint(it.d("1E-4352")) }
        assertLimited(NumericLimit.DECIMAL_EXPONENT, 4096) { it.decimals.endpoint(it.d("10E+4096")) }
        assertLimited(NumericLimit.DECIMAL_EXPONENT, 4096) { it.decimals.endpoint(it.d("1E-4097")) }
        assertLimited(NumericLimit.WORKING_DIGITS, 3) { it.decimals.endpoint(it.d("1234")) }
    }

    // Finding N12, continued: P(k) = ceil(3322k / 1000) + 1 bounds the bits of 10^k, so P(1000) = 3323 and
    // P(8192) = 27215. Bringing 1E+1000 to scale 0 is predicted at 1 + 3323 bits, and a sum at one more.
    @Test fun predictionsCoverTheAlignedOperands() {
        fun assertPredicted(bits: Int, action: (ScientificIntervals) -> Unit) {
            run(working = 3, budget = ScientificBudget(temporaryBits = bits)) { m, _ -> action(m) }
            run(working = 3, budget = ScientificBudget(temporaryBits = bits - 1)) { m, _ ->
                val failure = expect<NumericLimitReached> { action(m) }
                assertEquals(NumericLimit.TEMPORARY_BITS, failure.limit)
                assertEquals(bits.toLong(), failure.measured)
                assertTrue(failure.predicted)
            }
        }
        val down = RoundingMode.FLOOR
        assertPredicted(9) { it.decimals.add(it.d("200"), it.d("15"), down) }
        assertPredicted(3325) { it.decimals.add(it.d("1E+1000"), it.d("1"), down) }
        assertPredicted(3325) { it.decimals.subtract(it.d("1E+1000"), it.d("1"), down) }
        assertPredicted(3325) { it.decimals.exactSubtract(it.d("1E+1000"), it.d("1")) }
        assertPredicted(27217) { it.decimals.add(it.d("1E+4096"), it.d("1E-4096"), down) }
        assertPredicted(3324) { it.decimals.compare(it.d("1E+1000"), it.d("1" + "0".repeat(1000))) }
        // Different signs or magnitudes are ordered without aligning the coefficients.
        run(budget = ScientificBudget(temporaryBits = 7)) { m, _ ->
            assertTrue(m.decimals.compare(m.d("1E+1000"), m.d("1")) > 0)
            assertTrue(m.decimals.compare(m.d("-1E+2"), m.d("100")) < 0)
        }
        assertPredicted(12) { it.decimals.exactMultiply(it.d("255"), it.d("15")) }
        assertPredicted(12) { it.decimals.round(it.d("1234"), 3, down) }
        // The numerator is scaled by 10^5 here, so 1 + P(5); the denominator by 10^19 below, so 4 + P(19).
        assertPredicted(19) { it.decimals.quotient(it.d("1"), it.d("3"), down) }
        assertPredicted(69) { it.decimals.quotient(it.d("1" + "0".repeat(20)), it.d("9"), down) }
    }
}
