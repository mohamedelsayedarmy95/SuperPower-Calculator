package com.superpowercalculator.math.parser

import com.superpowercalculator.math.contracts.Budget
import com.superpowercalculator.math.contracts.CancellationToken
import com.superpowercalculator.math.contracts.ComputationRequest
import com.superpowercalculator.math.contracts.InvocationContext
import com.superpowercalculator.math.contracts.LimitKind
import com.superpowercalculator.math.contracts.Measurement
import com.superpowercalculator.math.contracts.MonotonicClock
import com.superpowercalculator.math.contracts.Rational
import com.superpowercalculator.math.contracts.Stage
import java.math.BigInteger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** The parser is a public entry point, so it enforces its own bounds. */
class ParserBoundaryTest {
    @Test
    fun whitespaceScannedAfterANameIsCharged() {
        val breach = breach("a" + " ".repeat(50) + "(", Budget(maxIterations = 10))

        assertEquals(LimitKind.ITERATIONS, breach.kind)
        assertEquals(Stage.LEXING, breach.stage)
    }

    @Test
    fun sourceIdentifiersAreBoundedBeforeAnySpanStoresThem() {
        val context = InvocationContext(Budget(), CancellationToken.NEVER, MonotonicClock.SYSTEM)
        val longest = "s".repeat(ComputationRequest.MAX_SOURCE_ID_LENGTH)

        assertTrue(ExpressionParser().parse("1", longest, context) is ParseOutcome.Parsed)
        for (sourceId in listOf("", longest + "s")) {
            assertThrows(IllegalArgumentException::class.java) { ExpressionParser().parse("1", sourceId, context) }
        }
    }

    @Test
    fun theParserChargesItsWorkspaceWhenCalledDirectly() {
        val input = breach("1+1", Budget(maxWorkspaceUnits = 1))
        assertEquals(LimitKind.MEMORY, input.kind)
        assertEquals(Stage.INPUT, input.stage)

        val tokens = breach(List(200) { "1" }.joinToString("+"), Budget(maxWorkspaceUnits = 2_000))
        assertEquals(LimitKind.MEMORY, tokens.kind)
        assertEquals(Stage.LEXING, tokens.stage)
    }

    /** Converting a decimal holds an envelope that keeping an integer literal does not need. */
    @Test
    fun aDecimalIsNotConvertedWithoutItsEnvelope() {
        val budget = Budget(maxWorkspaceUnits = 1_000)

        val conversion = breach("1.5", budget)
        assertEquals(LimitKind.MEMORY, conversion.kind)
        assertEquals(Stage.PARSING, conversion.stage)

        val context = InvocationContext(budget, CancellationToken.NEVER, MonotonicClock.SYSTEM)
        assertTrue(ExpressionParser().parse("123", "expression", context) is ParseOutcome.Parsed)
    }

    /** PA-03: the canonical denominator of an integer, even zero, has one bit. */
    @Test
    fun aZeroBitBudgetCannotAdmitZero() {
        for (source in listOf("0", "0.000")) {
            assertLiteralLimit(source, 0, 1, Measurement.PREDICTED)
        }
    }

    @Test
    fun integerThresholdIgnoresLeadingZerosAndRejectsBeforeConversion() {
        val ones = Budget(maxBitLength = 1)
        assertEquals(BigInteger.ZERO, (parsed("0000", ones).root as Expr.IntegerLiteral).value)
        assertEquals(BigInteger.ONE, (parsed("0001", ones).root as Expr.IntegerLiteral).value)
        assertLiteralLimit("0002", 1, 2, Measurement.PREDICTED)

        val bytes = Budget(maxBitLength = 8)
        val raw = "0".repeat(1021) + "255"
        val accepted = parsed(raw, bytes).root as Expr.IntegerLiteral
        assertEquals(raw, accepted.raw)
        assertEquals(BigInteger.valueOf(255), accepted.value)
        assertLiteralLimit("0".repeat(1021) + "256", 8, 9, Measurement.PREDICTED)
        assertLiteralLimit("9".repeat(1024), 8, 9, Measurement.PREDICTED)
    }

    @Test
    fun decimalAdmissionUsesBothReducedComponents() {
        val halves = Budget(maxBitLength = 2)
        val raw = "0000.5" + "0".repeat(1019)
        val half = parsed(raw, halves).root as Expr.DecimalLiteral
        assertEquals(raw, half.raw)
        assertEquals(Rational.of(1, 2), half.exact)
        assertEquals(Rational.ZERO, (parsed("000.000", Budget(maxBitLength = 1)).root as Expr.DecimalLiteral).exact)
        assertLiteralLimit("0.5000", 1, 2, Measurement.OBSERVED)
        assertLiteralLimit("0.25", 2, 3, Measurement.OBSERVED)
        assertLiteralLimit("4.0", 2, 3, Measurement.OBSERVED)
    }

    @Test
    fun literalThresholdScanParticipatesInTheParsingIterationBudget() {
        val result = breach("0001", Budget(maxBitLength = 1, maxIterations = 5))
        assertEquals(LimitKind.ITERATIONS, result.kind)
        assertEquals(Stage.PARSING, result.stage)
    }

    /** PA-01: keeping the snapshot and its temporary append list takes workspace. */
    @Test
    fun groupingSnapshotIsChargedWhileTheAppendListIsLive() {
        val result = breach("(1)", Budget(maxWorkspaceUnits = 1_000))
        assertEquals(LimitKind.MEMORY, result.kind)
        assertEquals(Stage.PARSING, result.stage)
        assertEquals(0, parsed("(1)", Budget(maxWorkspaceUnits = 1_100)).root.extent.start)
    }

    private fun assertLiteralLimit(source: String, cap: Int, observed: Long, measurement: Measurement) {
        val result = breach(source, Budget(maxBitLength = cap))
        assertEquals(LimitKind.BIT_LENGTH, result.kind)
        assertEquals(Stage.PARSING, result.stage)
        assertEquals(cap.toLong(), result.limit)
        assertEquals(observed, result.observed)
        assertEquals(measurement, result.measurement)
    }
}
