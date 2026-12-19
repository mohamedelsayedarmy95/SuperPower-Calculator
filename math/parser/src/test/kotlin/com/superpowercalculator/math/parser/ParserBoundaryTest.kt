package com.superpowercalculator.math.parser

import com.superpowercalculator.math.contracts.Budget
import com.superpowercalculator.math.contracts.CancellationToken
import com.superpowercalculator.math.contracts.ComputationRequest
import com.superpowercalculator.math.contracts.InvocationContext
import com.superpowercalculator.math.contracts.LimitKind
import com.superpowercalculator.math.contracts.MonotonicClock
import com.superpowercalculator.math.contracts.Stage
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
}
