package com.superpowercalculator.math.parser

import com.superpowercalculator.math.contracts.Budget
import com.superpowercalculator.math.contracts.LimitKind
import com.superpowercalculator.math.contracts.Measurement
import com.superpowercalculator.math.contracts.Stage
import org.junit.Assert.assertEquals
import org.junit.Test

/** Each stage cap is tried just below, at and above its value, naming the exact breach. */
class ParserLimitTest {
    private fun chain(terms: Int, operator: String = "+") = List(terms) { "1" }.joinToString(operator)

    private fun nested(levels: Int) = "(".repeat(levels) + "1" + ")".repeat(levels)

    @Test
    fun inputOfExactly4096UnitsIsAccepted() {
        parsed("1" + " ".repeat(4095))
    }

    @Test
    fun inputOf4097UnitsIsRejectedBeforeLexing() {
        val result = breach("1".repeat(4097))

        assertEquals(LimitKind.INPUT_LENGTH, result.kind)
        assertEquals(4097L, result.observed)
        assertEquals(Stage.INPUT, result.stage)
    }

    @Test
    fun literalOf1024DigitsIsAccepted() {
        parsed("9".repeat(1024))
    }

    @Test
    fun literalOf1025DigitsIsRejected() {
        val result = breach("9".repeat(1025))

        assertEquals(LimitKind.DIGITS, result.kind)
        assertEquals(1025L, result.observed)
    }

    @Test
    fun integerAndFractionDigitsShareTheDigitCap() {
        parsed("1".repeat(512) + "." + "1".repeat(512))

        assertEquals(LimitKind.DIGITS, breach("1".repeat(512) + "." + "1".repeat(513)).kind)
    }

    @Test
    fun inputLengthTakesPrecedenceOverDigitCount() {
        assertEquals(LimitKind.INPUT_LENGTH, breach("9".repeat(5000)).kind)
    }

    @Test
    fun sixtyFourParenthesesAreAccepted() {
        parsed(nested(64))
    }

    @Test
    fun sixtyFiveParenthesesBreachNesting() {
        val result = breach(nested(65))

        assertEquals(LimitKind.NESTING, result.kind)
        assertEquals(65L, result.observed)
    }

    @Test
    fun aHundredOpenParenthesesBreachNesting() {
        assertEquals(LimitKind.NESTING, breach("(".repeat(100)).kind)
    }

    @Test
    fun tokenCapAdmits2048AndRejects2049() {
        // A sign plus 1024 ones joined by 1023 operators is exactly 2048 tokens.
        parsed("-" + chain(1024))

        val result = breach(chain(1025))

        assertEquals(LimitKind.TOKENS, result.kind)
        assertEquals(2049L, result.observed)
    }

    @Test
    fun denseInputReachesTheTokenCapBeforeAnySyntaxCheck() {
        assertEquals(LimitKind.TOKENS, breach("+".repeat(4096)).kind)
    }

    @Test
    fun nodeCapIsEnforcedUnderALoweredBudget() {
        val budget = Budget(maxAstNodes = 5)

        parsed("1+1+1", budget)

        val result = breach("1+1+1+1", budget)
        assertEquals(LimitKind.AST_NODES, result.kind)
        assertEquals(6L, result.observed)
    }

    @Test
    fun depthCapIsEnforcedUnderALoweredBudget() {
        val budget = Budget(maxAstDepth = 3)

        parsed("1+1+1", budget)

        val result = breach("1+1+1+1", budget)
        assertEquals(LimitKind.AST_DEPTH, result.kind)
        assertEquals(4L, result.observed)
        assertEquals(Measurement.OBSERVED, result.measurement)
    }

    @Test
    fun depthCapAppliesToALoneLiteralToo() {
        assertEquals(LimitKind.AST_DEPTH, breach("1", Budget(maxAstDepth = 0)).kind)
    }

    @Test
    fun iterationCapIsEnforcedUnderALoweredBudget() {
        val result = breach("1+1", Budget(maxIterations = 2))

        assertEquals(LimitKind.ITERATIONS, result.kind)
        assertEquals(Stage.LEXING, result.stage)
    }

    @Test
    fun expiredDeadlineStopsBeforeAnyWork() {
        assertEquals(LimitKind.DEADLINE, breach("1", Budget(deadlineMillis = 0)).kind)
    }
}
