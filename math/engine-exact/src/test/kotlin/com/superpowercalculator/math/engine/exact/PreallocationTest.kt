package com.superpowercalculator.math.engine.exact

import com.superpowercalculator.math.contracts.Budget
import com.superpowercalculator.math.contracts.CancellationToken
import com.superpowercalculator.math.contracts.ExactRepresentation
import com.superpowercalculator.math.contracts.InvocationContext
import com.superpowercalculator.math.contracts.InvocationStopped
import com.superpowercalculator.math.contracts.LimitKind
import com.superpowercalculator.math.contracts.Measurement
import com.superpowercalculator.math.contracts.MonotonicClock
import com.superpowercalculator.math.contracts.Rational
import com.superpowercalculator.math.contracts.StopReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

/** Sizes are settled before the value or text they describe is built. */
class PreallocationTest {
    @Test
    fun denominatorFeasibilityIsSettledBeforeTheNumeratorIsRaised() {
        // Two operations cover the division and the power node; any multiplication would be a third.
        val breach = limitOf(evaluate("(3/512)^911", Budget(maxOperations = 2)))

        assertEquals(LimitKind.BIT_LENGTH, breach.kind)
        assertEquals(Measurement.PREDICTED, breach.measurement)
    }

    @Test
    fun aDenominatorFoundTooLargeMidChainCostsNoNumeratorWork() {
        // 511^1000 passes the quick bound and fails at its last squaring, the fourteenth step.
        val breach = limitOf(evaluate("(2/511)^1000", Budget(maxOperations = 16)))

        assertEquals(LimitKind.BIT_LENGTH, breach.kind)
        assertEquals(Measurement.PREDICTED, breach.measurement)
    }

    @Test
    fun theOneBitAmbiguityOfAProductIsDecidedExactly() {
        val budget = Budget(maxBitLength = 8)

        assertEquals("255", exact(evaluate("15*17", budget)).value.text)
        val breach = limitOf(evaluate("19*14", budget))
        assertEquals(LimitKind.BIT_LENGTH, breach.kind)
        assertEquals(9L, breach.observed)
        assertEquals(Measurement.PREDICTED, breach.measurement)
    }

    @Test
    fun aSumOfOversizedCrossProductsIsRefusedBeforeItIsBuilt() {
        val context = InvocationContext(Budget(maxBitLength = 8), CancellationToken.NEVER, MonotonicClock.SYSTEM)
        val arithmetic = ExactArithmetic(context)

        val stopped = assertThrows(InvocationStopped::class.java) {
            arithmetic.add(Rational.of(1L shl 20, 1), Rational.of(1L shl 20, 3))
        }

        val breach = (stopped.reason as StopReason.LimitReached).breach
        assertEquals(LimitKind.BIT_LENGTH, breach.kind)
        assertEquals(Measurement.PREDICTED, breach.measurement)
    }

    @Test
    fun cancellingSumsStillReachZero() {
        assertExact("(2^1000)^8-(2^1000)^8", "0")
        assertEquals("0", exact(evaluate("200/3-200/3", Budget(maxBitLength = 8))).value.text)
    }

    private fun resultSize(expression: String, maxUnits: Int, representation: ExactRepresentation) =
        limitOf(evaluate(expression, Budget(maxResultUnits = maxUnits), representation = representation))

    @Test
    fun fractionLengthIncludingTheSignIsPredicted() {
        val positive = resultSize("1/10", 3, ExactRepresentation.FRACTION)
        val negative = resultSize("-1/10", 3, ExactRepresentation.FRACTION)

        assertEquals(4L to Measurement.PREDICTED, positive.observed to positive.measurement)
        assertEquals(5L to Measurement.PREDICTED, negative.observed to negative.measurement)
    }

    @Test
    fun decimalLengthIncludingWholeDigitsIsPredicted() {
        val breach = resultSize("12345.5", 6, ExactRepresentation.DECIMAL)

        assertEquals(LimitKind.RESULT_SIZE, breach.kind)
        assertEquals(7L to Measurement.PREDICTED, breach.observed to breach.measurement)
        val fits = evaluate("12345.5", Budget(maxResultUnits = 7), representation = ExactRepresentation.DECIMAL)
        assertEquals("12345.5", exact(fits).value.text)
    }

    @Test
    fun digitCountsAreExactAroundPowersOfTen() {
        val values = listOf(
            "9", "10", "99", "100", "999999999999999999", "1000000000000000000",
            "18446744073709551616", "1" + "0".repeat(500), "9".repeat(500),
        )

        for (value in values) {
            val fits = exact(evaluate(value, Budget(maxResultUnits = value.length)))
            assertEquals(value, fits.value.text)
            val breach = resultSize(value, value.length - 1, ExactRepresentation.FRACTION)
            assertEquals(value, value.length.toLong(), breach.observed)
        }
    }
}
