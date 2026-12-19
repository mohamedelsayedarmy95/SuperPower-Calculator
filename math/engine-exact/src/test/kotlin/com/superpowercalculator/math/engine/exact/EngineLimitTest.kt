package com.superpowercalculator.math.engine.exact

import com.superpowercalculator.math.contracts.Budget
import com.superpowercalculator.math.contracts.ExactRepresentation
import com.superpowercalculator.math.contracts.LimitKind
import com.superpowercalculator.math.contracts.Measurement
import com.superpowercalculator.math.contracts.MonotonicClock
import com.superpowercalculator.math.contracts.Stage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

/** Engine-stage limits, with an injected clock for the deadline. */
class EngineLimitTest {
    /** Advances by [stepNanos] on every reading, starting at [start]. */
    private class SteppingClock(private var now: Long, private val stepNanos: Long) : MonotonicClock {
        override fun nanoTime(): Long = now.also { now += stepNanos }
    }

    private val millisecond = 1_000_000L

    @Test
    fun exponentOneAboveTheCapReportsWhatWasAsked() {
        val breach = limitOf(evaluate("2^1001"))

        assertEquals(LimitKind.EXPONENT, breach.kind)
        assertEquals(1000L, breach.limit)
        assertEquals(1001L, breach.observed)
        assertEquals(Stage.EVALUATION, breach.stage)
    }

    @Test
    fun hugeNegativeExponentIsRejectedWithoutBeingComputed() {
        val breach = limitOf(evaluate("2^-(10^1000)"))

        assertEquals(LimitKind.EXPONENT, breach.kind)
        assertEquals(Long.MAX_VALUE, breach.observed)
    }

    @Test
    fun denominatorBitLengthIsPredictedBeforeAllocation() {
        val breach = limitOf(evaluate("(1/512)^911"))

        assertEquals(LimitKind.BIT_LENGTH, breach.kind)
        assertEquals(8192L, breach.limit)
        assertEquals(8200L, breach.observed)
        assertEquals(Measurement.PREDICTED, breach.measurement)
    }

    @Test
    fun aHopelessPowerIsRefusedBeforeItsFirstMultiplication() {
        // Two operations cover the division and the power node; a multiplication step would be a third.
        val breach = limitOf(evaluate("(1/512)^911", Budget(maxOperations = 2)))

        assertEquals(LimitKind.BIT_LENGTH, breach.kind)
        assertEquals(Measurement.PREDICTED, breach.measurement)
    }

    @Test
    fun productBitLengthIsCheckedForBothComponents() {
        val budget = Budget(maxBitLength = 16)

        assertExact("255*255", "65025")
        assertEquals("255", exact(evaluate("255*1", budget)).value.text)
        assertEquals(LimitKind.BIT_LENGTH, limitOf(evaluate("256*256", budget)).kind)
        assertEquals(LimitKind.BIT_LENGTH, limitOf(evaluate("(1/256)*(1/256)", budget)).kind)
    }

    @Test
    fun sumBitLengthIsCheckedAfterAddition() {
        val budget = Budget(maxBitLength = 8)

        assertEquals("255", exact(evaluate("254+1", budget)).value.text)
        val breach = limitOf(evaluate("255+1", budget))
        assertEquals(LimitKind.BIT_LENGTH, breach.kind)
        assertEquals(9L, breach.observed)
    }

    @Test
    fun oversizedLiteralIsRejectedUnderALoweredBitBudget() {
        val breach = limitOf(evaluate("256", Budget(maxBitLength = 8)))
        assertEquals(LimitKind.BIT_LENGTH, breach.kind)
        assertEquals(Stage.PARSING, breach.stage)
        assertEquals(Measurement.PREDICTED, breach.measurement)
        assertEquals(9L, breach.observed)
    }

    /** PA-03: reduced decimal admission reaches the same bounds through the engine. */
    @Test
    fun decimalBitLimitIsMeasuredAfterReduction() {
        val budget = Budget(maxBitLength = 2)
        assertEquals("1/2", exact(evaluate("00.5000", budget)).value.text)
        val breach = limitOf(evaluate("0.25", budget))
        assertEquals(LimitKind.BIT_LENGTH, breach.kind)
        assertEquals(Stage.PARSING, breach.stage)
        assertEquals(Measurement.OBSERVED, breach.measurement)
        assertEquals(3L, breach.observed)
    }

    /** PA-06: exact display can exceed either of the separate input limits. */
    @Test
    fun renderedFractionTextIsNotAlwaysAdmissibleAsInput() {
        val within = exact(evaluate("10^1000*10^23")).value
        assertEquals("1" + "0".repeat(1023), within.text)
        assertEquals(within.rational, exact(evaluate(within.text)).value.rational)

        val aboveDigits = exact(evaluate("10^1000*10^24")).value.text
        assertEquals("1" + "0".repeat(1024), aboveDigits)
        assertEquals(LimitKind.DIGITS, limitOf(evaluate(aboveDigits)).kind)

        // Consecutive bases are coprime, so reducing their powers leaves both components intact.
        val fraction = exact(evaluate("-(512^910)/(511^910)")).value.text
        assertEquals(2, fraction.split('/').size)
        assertEquals(true, fraction.length > Budget.MAX_INPUT_UNITS)
        assertEquals(LimitKind.INPUT_LENGTH, limitOf(evaluate(fraction)).kind)
    }

    @Test
    fun finiteDecimalOutputCanCrossTheLiteralDigitLimit() {
        val within = exact(evaluate(powerOfTwoQuotient("1", 1023), representation = ExactRepresentation.DECIMAL)).value
        assertEquals(1025, within.text.length)
        assertEquals(within.rational, exact(evaluate(within.text)).value.rational)

        val above = exact(evaluate(powerOfTwoQuotient("1", 1024), representation = ExactRepresentation.DECIMAL)).value
        assertEquals(1026, above.text.length)
        assertEquals(LimitKind.DIGITS, limitOf(evaluate(above.text)).kind)
    }

    @Test
    fun operationCapCountsEveryArithmeticStep() {
        val budget = Budget(maxOperations = 3)

        assertEquals("4", exact(evaluate("1+1+1+1", budget)).value.text)
        val breach = limitOf(evaluate("1+1+1+1+1", budget))
        assertEquals(LimitKind.OPERATIONS, breach.kind)
        assertEquals(4L, breach.observed)
    }

    @Test
    fun squareAndMultiplyStepsCountAsOperations() {
        // 3^7 is one node plus two squarings and two multiplications.
        assertEquals("2187", exact(evaluate("3^7", Budget(maxOperations = 5))).value.text)
        assertEquals(LimitKind.OPERATIONS, limitOf(evaluate("3^7", Budget(maxOperations = 4))).kind)
    }

    @Test
    fun canonicalTextHasItsOwnSizeCap() {
        val budget = Budget(maxResultUnits = 3)

        assertEquals("1/3", exact(evaluate("1/3", budget)).value.text)
        val breach = limitOf(evaluate("1/10", budget))
        assertEquals(LimitKind.RESULT_SIZE, breach.kind)
        assertEquals(4L, breach.observed)
        assertEquals(Stage.FORMATTING, breach.stage)
    }

    @Test
    fun longestDecimalThatFitsIsProduced() {
        val result = evaluate(powerOfTwoQuotient("1", 8190), representation = ExactRepresentation.DECIMAL)

        assertEquals(8192, exact(result).value.text.length)
    }

    @Test
    fun decimalTooLongIsRejectedWhileTheFractionStaysExact() {
        val expression = powerOfTwoQuotient("1", 8191)

        val breach = limitOf(evaluate(expression, representation = ExactRepresentation.DECIMAL))

        assertEquals(LimitKind.RESULT_SIZE, breach.kind)
        assertEquals(8193L, breach.observed)
        assertEquals(8192, exact(evaluate(expression)).value.rational.denominator.bitLength())
    }

    @Test
    fun minusSignCountsTowardsTheDecimalSize() {
        val breach = limitOf(
            evaluate(powerOfTwoQuotient("-1", 8190), representation = ExactRepresentation.DECIMAL),
        )

        assertEquals(8193L, breach.observed)
        assertEquals(Measurement.PREDICTED, breach.measurement)
    }

    @Test
    fun deadlineExpiringDuringEvaluationYieldsNoValue() {
        val clock = SteppingClock(0, 100 * millisecond)

        val breach = limitOf(evaluate("1+2+3+4+5+6+7+8+9", engine = ExactEngine(clock)))

        assertEquals(LimitKind.DEADLINE, breach.kind)
        assertEquals(5000L, breach.limit)
    }

    @Test
    fun clockWrappingAroundDoesNotExpireTheDeadline() {
        val clock = SteppingClock(Long.MAX_VALUE - millisecond, millisecond / 1000)

        assertEquals("45", exact(evaluate("1+2+3+4+5+6+7+8+9", engine = ExactEngine(clock))).value.text)
    }

    @Test
    fun deadlineStillExpiresAcrossAClockWrap() {
        val clock = SteppingClock(Long.MAX_VALUE - millisecond, 1000 * millisecond)

        assertEquals(LimitKind.DEADLINE, limitOf(evaluate("1+2+3+4+5+6", engine = ExactEngine(clock))).kind)
    }

    @Test
    fun budgetsCannotBeRaisedAboveProductionMaxima() {
        assertThrows(IllegalArgumentException::class.java) { Budget(maxAbsExponent = 1001) }
        assertThrows(IllegalArgumentException::class.java) { Budget(maxBitLength = 8193) }
        assertThrows(IllegalArgumentException::class.java) { Budget(deadlineMillis = 5001) }
        assertThrows(IllegalArgumentException::class.java) { Budget(maxTokens = -1) }
    }

    @Test
    fun productionDefaultsAreTheDocumentedOnes() {
        val budget = Budget()

        assertEquals(
            listOf(4096, 1024, 1000, 2048, 64, 4096, 4096, 8192, 10000, 100000, 8192, 1024, 65536, 10000),
            listOf(
                budget.maxInputUnits, budget.maxDigitsPerLiteral, budget.maxAbsExponent, budget.maxTokens,
                budget.maxParenDepth, budget.maxAstDepth, budget.maxAstNodes, budget.maxBitLength,
                budget.maxOperations, budget.maxIterations, budget.maxResultUnits, budget.maxTraceSteps,
                budget.maxTracePayloadUnits, budget.maxVerificationOperations,
            ),
        )
        assertEquals(5000L, budget.deadlineMillis)
    }
}
