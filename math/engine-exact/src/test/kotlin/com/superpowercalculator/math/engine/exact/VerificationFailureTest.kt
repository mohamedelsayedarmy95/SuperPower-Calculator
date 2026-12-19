package com.superpowercalculator.math.engine.exact

import com.superpowercalculator.math.contracts.Budget
import com.superpowercalculator.math.contracts.CancellationToken
import com.superpowercalculator.math.contracts.DiagnosticCode
import com.superpowercalculator.math.contracts.InvocationContext
import com.superpowercalculator.math.contracts.MonotonicClock
import com.superpowercalculator.math.contracts.Operation
import com.superpowercalculator.math.contracts.Rational
import com.superpowercalculator.math.contracts.ResultState
import com.superpowercalculator.math.contracts.Trace
import com.superpowercalculator.math.contracts.TraceMode
import com.superpowercalculator.math.contracts.VerificationDisposition
import com.superpowercalculator.math.contracts.VerificationMethod
import com.superpowercalculator.math.contracts.VerificationRequirement
import com.superpowercalculator.math.contracts.VerificationScope
import com.superpowercalculator.math.parser.ExpressionParser
import com.superpowercalculator.math.parser.ParseOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The real verifier is handed hand-derived node values, listed in parse order, with one of them
 * wrong. The engine-level cases use the internal verifier seam.
 */
class VerificationFailureTest {
    private fun context() = InvocationContext(Budget(), CancellationToken.NEVER, MonotonicClock.SYSTEM)

    private fun verify(expression: String, vararg values: String, published: String = values.last()): VerificationOutcome {
        val root = (ExpressionParser().parse(expression, "expression", context()) as ParseOutcome.Parsed).root
        val computed = values.map(::rational).toTypedArray<Rational?>()
        return IndependentVerifier.verify(VerificationInput(expression, root, computed, rational(published)), context())
    }

    private fun rational(text: String): Rational {
        val parts = text.split('/')
        return Rational.of(parts[0].toBigInteger(), parts.getOrElse(1) { "1" }.toBigInteger())
    }

    private fun assertMismatch(operation: Operation, outcome: VerificationOutcome) {
        assertTrue("$outcome", outcome is VerificationOutcome.Mismatch)
        val failed = outcome.checks.single { !it.passed }
        assertEquals(operation, failed.operation)
    }

    @Test
    fun correctValuesPassWithOneCheckPerNodeAndAStructuralCheck() {
        val outcome = verify("2+3*4", "2", "3", "4", "12", "14")

        assertTrue(outcome is VerificationOutcome.Passed)
        assertEquals(7, outcome.checks.size)
        assertEquals(2, outcome.checks.count { it.method == VerificationMethod.STRUCTURAL_CHECK })
        assertTrue(outcome.checks.all { it.passed })
    }

    @Test
    fun wrongSumIsDetected() = assertMismatch(Operation.ADD, verify("1/2+1/3", "1", "2", "1/2", "1", "3", "1/3", "4/5"))

    @Test
    fun wrongDifferenceIsDetected() = assertMismatch(Operation.SUBTRACT, verify("7-9", "7", "9", "2"))

    @Test
    fun wrongProductIsDetected() = assertMismatch(Operation.MULTIPLY, verify("6*7", "6", "7", "41"))

    @Test
    fun invertedQuotientIsDetected() = assertMismatch(Operation.DIVIDE, verify("3/4", "3", "4", "4/3"))

    @Test
    fun wrongPowerIsDetected() = assertMismatch(Operation.POWER, verify("3^4", "3", "4", "64"))

    @Test
    fun wrongSignOfANegativePowerIsDetected() {
        assertMismatch(Operation.POWER, verify("(-2)^-3", "2", "-2", "3", "-3", "1/8"))
    }

    @Test
    fun droppedNegationIsDetected() = assertMismatch(Operation.UNARY_MINUS, verify("-5", "5", "5"))

    @Test
    fun wrongDecimalConversionIsDetected() = assertMismatch(Operation.DECIMAL_LITERAL, verify("0.25", "1/40"))

    @Test
    fun wrongIntegerLiteralIsDetected() = assertMismatch(Operation.INTEGER_LITERAL, verify("12", "21"))

    @Test
    fun publishedValueMustBeTheRootValue() {
        assertMismatch(Operation.CANONICAL_FORM, verify("2+2", "2", "2", "4", published = "5"))
    }

    private fun engineReturning(outcome: VerificationOutcome) =
        ExactEngine({ _, _ -> outcome }, MonotonicClock.SYSTEM)

    @Test
    fun disagreementThroughTheEngineHidesTheCandidate() {
        val corrupting = ExactEngine(
            { input, context ->
                input.values[input.root.index] = Rational.of(15)
                IndependentVerifier.verify(input, context)
            },
            MonotonicClock.SYSTEM,
        )

        for (requirement in VerificationRequirement.entries) {
            val result = evaluate("2+3*4", verification = requirement, trace = TraceMode.REQUIRED, engine = corrupting)

            assertState(ResultState.ERROR, DiagnosticCode.VERIFY_MISMATCH, result)
            assertEquals(VerificationDisposition.FAILED, result.metadata.verification.disposition)
            assertTrue(result.metadata.trace is Trace.Unavailable)
            assertFalse(describe(result), describe(result).contains("14"))
        }
    }

    @Test
    fun unavailableCheckLeavesAnOptionalResultUnbadged() {
        val result = exact(evaluate("2+2", engine = engineReturning(VerificationOutcome.Unavailable(emptyList()))))

        assertEquals("4", result.value.text)
        assertEquals(VerificationDisposition.NOT_CHECKED, result.metadata.verification.disposition)
        assertEquals(VerificationScope.NONE, result.metadata.verification.scope)
        assertEquals(DiagnosticCode.VERIFY_UNAVAILABLE, result.diagnostics.single().code)
    }

    @Test
    fun unavailableCheckWithholdsARequiredResult() {
        val result = evaluate(
            "2+2",
            verification = VerificationRequirement.REQUIRED,
            engine = engineReturning(VerificationOutcome.Unavailable(emptyList())),
        )

        assertState(ResultState.INCONCLUSIVE, DiagnosticCode.VERIFY_UNAVAILABLE, result)
        assertEquals(VerificationDisposition.INCONCLUSIVE, result.metadata.verification.disposition)
    }

    @Test
    fun exhaustedVerifierBudgetIsNotAFailureWhenOptional() {
        val result = exact(evaluate("1+2+3", Budget(maxVerificationOperations = 4)))

        assertEquals("6", result.value.text)
        assertEquals(VerificationDisposition.NOT_CHECKED, result.metadata.verification.disposition)
    }

    @Test
    fun exhaustedVerifierBudgetFailsClosedWhenRequired() {
        val result = evaluate(
            "1+2+3",
            Budget(maxVerificationOperations = 4),
            verification = VerificationRequirement.REQUIRED,
        )

        assertState(ResultState.INCONCLUSIVE, DiagnosticCode.VERIFY_UNAVAILABLE, result)
    }

    @Test
    fun aVerifierThatBreaksCannotProduceSuccess() {
        val broken = ExactEngine({ _, _ -> error("verifier defect") }, MonotonicClock.SYSTEM)

        assertState(ResultState.ERROR, DiagnosticCode.INTERNAL_ERROR, evaluate("1", engine = broken))
    }

    @Test
    fun completedCheckIsRecordedAsFullExpressionScope() {
        val record = exact(
            evaluate("(1.5-1/3)^2", verification = VerificationRequirement.REQUIRED),
        ).metadata.verification

        assertEquals(VerificationDisposition.VERIFIED_EXACT, record.disposition)
        assertEquals(VerificationScope.FULL_EXPRESSION, record.scope)
        assertTrue(record.limitations.isNotEmpty())
        assertEquals(
            setOf(
                Operation.DECIMAL_LITERAL, Operation.INTEGER_LITERAL, Operation.DIVIDE,
                Operation.SUBTRACT, Operation.POWER, Operation.CANONICAL_FORM, Operation.SOURCE_CORRESPONDENCE,
            ),
            record.checks.map { it.operation }.toSet(),
        )
    }
}
