package com.superpowercalculator.math.parser

import com.superpowercalculator.math.contracts.BindingSlot
import com.superpowercalculator.math.contracts.Budget
import com.superpowercalculator.math.contracts.CancellationToken
import com.superpowercalculator.math.contracts.DiagnosticCode
import com.superpowercalculator.math.contracts.ExactRequestProfile
import com.superpowercalculator.math.contracts.InvocationContext
import com.superpowercalculator.math.contracts.LimitKind
import com.superpowercalculator.math.contracts.MonotonicClock
import com.superpowercalculator.math.contracts.SourceSpan
import com.superpowercalculator.math.contracts.StopReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BoundParserTest {
    private fun bound(source: String, budget: Budget = Budget()): ParseOutcome =
        ExpressionParser().parse(source, "bound", InvocationContext(budget, CancellationToken.NEVER, MonotonicClock.SYSTEM),
            ExactRequestProfile.BOUND)

    private fun tree(source: String): Expr = (bound(source) as ParseOutcome.Parsed).root
    private fun rejected(source: String) = (bound(source) as ParseOutcome.Rejected).diagnostic

    @Test
    fun referenceIsAnAtomAndSignDoesNotBindTighterThanPower() {
        assertEquals("(neg (^ Ans 2))", shape(tree("-Ans^2")))
        assertEquals("(^ (neg Ans) 2)", shape(tree("(-Ans)^2")))
        assertEquals("(^ Ans (^ Mem A))", shape(tree("Ans^Mem^A")))
        assertEquals("(- (- A B) Z)", shape(tree("A-B-Z")))
    }

    @Test
    fun allNamesHaveExactRawSpansAndTypedSlots() {
        for (slot in BindingSlot.entries) {
            val name = slot.spelling
            val reference = tree(" \r\n($name)") as Expr.BindingReference
            assertEquals(slot, reference.slot)
            assertEquals(name, reference.raw)
            assertEquals(SourceSpan(4, 4 + name.length, 2, 2, "bound"), reference.span)
            assertEquals(SourceSpan(3, 5 + name.length, 2, 1, "bound"), reference.extent)
        }
    }

    @Test
    fun unknownNamesAreRejectedAsWholeMaximalTokens() {
        for (name in listOf("Ans2", "AA", "Mem_1", "ans", "ANSWER", "_A", "a".repeat(100))) {
            val reason = rejected("1+$name")
            assertEquals(name, DiagnosticCode.SEM_UNKNOWN_NAME, reason.code)
            assertEquals(SourceSpan(2, 2 + name.length, 1, 3, "bound"), reason.span)
        }
    }

    @Test
    fun adjacentAtomsCallsAssignmentsAndConfusablesNeverBecomeImplicitOperations() {
        for (text in listOf("2Ans", "Ans(2)", "Ans Mem", "A=2", "Ａ", "Ans\u202e", "Anѕ", "Ans٢")) {
            assertTrue(text, bound(text) is ParseOutcome.Rejected)
        }
    }

    @Test
    fun literalProfileStillRejectsNamesWithItsOriginalDiagnostics() {
        assertEquals(DiagnosticCode.LEX_UNEXPECTED_CHAR, rejection("Ans").code)
        assertEquals(DiagnosticCode.SEM_UNKNOWN_FUNCTION, rejection("Ans(2)").code)
        assertEquals("1", shape(parsed("1").root))
    }

    @Test
    fun namedAtomsStillConsumeTokenNodeAndDepthBudgets() {
        val cases = listOf(
            Triple("Ans+Mem", Budget(maxTokens = 2), LimitKind.TOKENS),
            Triple("Ans+Mem", Budget(maxAstNodes = 2), LimitKind.AST_NODES),
            Triple("-Ans", Budget(maxAstDepth = 1), LimitKind.AST_DEPTH),
        )
        for ((text, budget, expected) in cases) {
            val stop = (bound(text, budget) as ParseOutcome.Stopped).reason as StopReason.LimitReached
            assertEquals(expected, stop.breach.kind)
        }
    }
}
