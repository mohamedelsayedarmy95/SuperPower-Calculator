package com.superpowercalculator.math.numeric

import com.superpowercalculator.math.contracts.MonotonicClock
import com.superpowercalculator.math.contracts.Rational
import org.junit.Assert.*
import org.junit.Test
import java.math.BigDecimal
import java.math.BigInteger

/**
 * Findings A01 to A11 are listed in docs/reports/CAL-P05-B1-SOURCE-CORRECTION-01.md, findings
 * N01 to N10 in docs/reports/CAL-P05-B1-SOURCE-CORRECTION-01-INDEPENDENT-REVIEW.md.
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
    }

    @Test fun multiplicationChoosesAllFourCornersWithOutwardRounding() = run(working = 3) { m, _ ->
        bounds("-8.88", "6.66", m.multiply(m.i("-2.22", "1.11"), m.i("-3", "4")))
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
            bounds("-0.667", "1.67", m.divide(a, b))
            assertEquals(20, ledger.operations(NumericLane.EVALUATOR) - before)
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
    }

    // Finding A10: both endpoints share one decimal grid and one integer root.
    @Test fun rootGridMatchesHandSpecifiedSqrtTwoBounds() = run { m, ledger ->
        val before = ledger.operations(NumericLane.EVALUATOR)
        val result = m.rootOfExact(Rational.of(2))
        // Derived: exponent comparison 1, scaling 11, quotient 1,
        // Newton 35 (7 iterations plus setup/certificate), lower round 1,
        // upper bracket 4 and upper round 1 = 54. Not a measured run.
        assertEquals(54, ledger.operations(NumericLane.EVALUATOR) - before)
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

}
