package com.superpowercalculator.math.contracts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

/** Promises the result types make by construction, so no engine can break them by accident. */
class ContractInvariantTest {
    private val span = SourceSpan(0, 1, 1, 1, "expression")
    private val reason = Diagnostic(DiagnosticCode.ARITH_DIVISION_BY_ZERO)
    private val value = ExactValue.Fraction(Rational.ONE)

    private fun metadata(
        verification: VerificationRecord = VerificationRecord.NOT_CHECKED,
        trace: Trace = Trace.NOT_REQUESTED,
        assumptions: List<Assumption> = emptyList(),
    ) = ResultMetadata(null, Budget(), verification, trace, assumptions = assumptions)

    private fun check(method: VerificationMethod, passed: Boolean = true) =
        VerificationCheck(method, Operation.ADD, span, passed)

    private val sourceCheck = VerificationCheck(
        VerificationMethod.STRUCTURAL_CHECK,
        Operation.SOURCE_CORRESPONDENCE,
        span,
        passed = true,
    )

    /** A full-expression record with the source check in place, so tests can vary the rest. */
    private fun verified(vararg checks: VerificationCheck) = VerificationRecord(
        VerificationDisposition.VERIFIED_EXACT,
        VerificationScope.FULL_EXPRESSION,
        checks.toList() + sourceCheck,
    )

    private fun step(index: Int, operandStep: Int? = null) = TraceStep(
        stepIndex = index,
        rule = TraceRule.UNARY_PLUS,
        operands = listOf(TraceOperand(Rational.ONE, span, operandStep)),
        result = Rational.ONE,
        sourceSpan = span,
        verification = StepVerification(VerificationDisposition.NOT_CHECKED, null, VerificationScope.NONE),
    )

    private fun rejects(block: () -> Unit) {
        assertThrows(IllegalArgumentException::class.java) { block() }
    }

    @Test
    fun aResultWithoutAValueRefusesATrace() = rejects {
        MathResult.Undefined(reason, metadata(trace = Trace.Available(emptyList())))
    }

    @Test
    fun aResultWithoutAValueRefusesAVerifiedRecord() = rejects {
        val record = verified(check(VerificationMethod.INDEPENDENT_REIMPLEMENTATION))
        MathResult.Undefined(reason, metadata(verification = record))
    }

    @Test
    fun anExactValueRefusesAFailedCheck() = rejects {
        val failed = VerificationRecord(VerificationDisposition.FAILED, VerificationScope.NODE)
        MathResult.Exact(value, metadata(verification = failed))
    }

    @Test
    fun aConditionalResultNeedsItsConditions() = rejects {
        MathResult.ConditionallyValid(value, emptyList(), metadata())
    }

    @Test
    fun structuralChecksAloneCannotEstablishAVerifiedRecord() = rejects {
        verified(check(VerificationMethod.STRUCTURAL_CHECK))
    }

    @Test
    fun aVerifiedRecordCannotContainAFailedCheck() = rejects {
        verified(
            check(VerificationMethod.INDEPENDENT_REIMPLEMENTATION),
            check(VerificationMethod.STRUCTURAL_CHECK, passed = false),
        )
    }

    @Test
    fun solverStatesExistWithoutAnyValue() {
        val evidence = SolutionEvidence(NumberDomain.REAL, "declared for a later phase")

        assertEquals(ResultState.NO_SOLUTION, MathResult.NoSolution(evidence, metadata()).state)
        assertEquals(ResultState.INFINITE_SOLUTIONS, MathResult.InfiniteSolutions(evidence, metadata()).state)
    }

    @Test
    fun metadataKeepsItsOwnCopyOfAssumptions() {
        val assumptions = mutableListOf(Assumption("x", "x != 0", "test"))
        val kept = metadata(assumptions = assumptions)

        assumptions.clear()

        assertEquals(1, kept.assumptions.size)
    }

    @Test
    fun diagnosticKeepsItsOwnCopyOfArguments() {
        val arguments = mutableMapOf("name" to "sin")
        val diagnostic = Diagnostic(DiagnosticCode.SEM_UNKNOWN_FUNCTION, arguments = arguments)

        arguments.clear()

        assertEquals(mapOf("name" to "sin"), diagnostic.arguments)
    }

    @Test
    fun aTraceCannotSkipAStep() = rejects { Trace.Available(listOf(step(0), step(2))) }

    @Test
    fun aStepCannotConsumeItselfOrALaterStep() = rejects { step(1, operandStep = 1) }

    /** PA-02: zero is the first producer index; null denotes a source operand. */
    @Test
    fun traceOperandIndexesAreNonnegativeAndReferOnlyToEarlierSteps() {
        rejects { TraceOperand(Rational.ONE, span, -1) }
        rejects { step(0, operandStep = -1) }
        rejects { step(1, operandStep = 2) }

        val first = step(0)
        val second = step(1, operandStep = 0)
        assertNull(first.operands.single().stepIndex)
        assertEquals(0, second.operands.single().stepIndex)
        assertEquals(listOf(first, second), Trace.Available(listOf(first, second)).steps)
    }

    @Test
    fun exactDecimalRefusesTextThatIsNotTheValue() = rejects { ExactDecimal(Rational.of(1, 3), "0.3333333333") }

    @Test
    fun requestSourceIdentifierIsBounded() = rejects { ComputationRequest("1", sourceId = "x".repeat(65)) }

    @Test
    fun theDeadlineExpiresExactlyAtTheBudget() {
        var now = 0L
        val context = InvocationContext(Budget(), CancellationToken.NEVER) { now }

        now = 4_999_999_999L
        assertNull(context.deadlineBreachAt(Stage.EVALUATION))
        now = 5_000_000_000L
        assertEquals(5000L, context.deadlineBreachAt(Stage.EVALUATION)?.observed)
    }

    @Test
    fun aRequestedCancellationIsReportedInsteadOfALimit() {
        val context = InvocationContext(Budget(), { true }, MonotonicClock.SYSTEM)

        val stopped = assertThrows(InvocationStopped::class.java) {
            context.stop(LimitKind.BIT_LENGTH, 1, 2, Measurement.PREDICTED, Stage.EVALUATION)
        }

        assertEquals(StopReason.CancellationRequested(Stage.EVALUATION, "caller", null), stopped.reason)
    }

    @Test
    fun aFullExpressionRecordNeedsTheSourceCheck() = rejects {
        VerificationRecord(
            VerificationDisposition.VERIFIED_EXACT,
            VerificationScope.FULL_EXPRESSION,
            listOf(check(VerificationMethod.INDEPENDENT_REIMPLEMENTATION)),
        )
    }

    @Test
    fun aResultWithoutAValueRefusesAnApproximateVerification() = rejects {
        val record = VerificationRecord(VerificationDisposition.VERIFIED_APPROXIMATE, VerificationScope.NODE)
        MathResult.Undefined(reason, metadata(verification = record))
    }

    @Test
    fun workspaceIsBoundedAcrossKeptAndTemporaryCharges() {
        val context = InvocationContext(Budget(maxWorkspaceUnits = 100), CancellationToken.NEVER, MonotonicClock.SYSTEM)
        context.retain(Stage.PARSING, 60)

        assertEquals("done", context.reserve(Stage.EVALUATION, 40) { "done" })
        val over = assertThrows(InvocationStopped::class.java) { context.reserve(Stage.EVALUATION, 41) { } }
        val breach = (over.reason as StopReason.LimitReached).breach
        assertEquals(LimitKind.MEMORY, breach.kind)
        assertEquals(101L, breach.observed)

        assertThrows(IllegalStateException::class.java) {
            context.reserve(Stage.EVALUATION, 40) { error("temporary work failed") }
        }
        context.retain(Stage.TRACE, 40)
        assertThrows(InvocationStopped::class.java) { context.retain(Stage.TRACE, 1) }
    }

    @Test
    fun anEnormousChargeSaturatesInsteadOfWrappingAround() {
        val context = InvocationContext(Budget(), CancellationToken.NEVER, MonotonicClock.SYSTEM)
        context.retain(Stage.PARSING, 1)

        val over = assertThrows(InvocationStopped::class.java) { context.retain(Stage.PARSING, Long.MAX_VALUE) }

        assertEquals(Long.MAX_VALUE, (over.reason as StopReason.LimitReached).breach.observed)
    }

    @Test
    fun exactDecimalRefusesMorePlacesThanTheDenominatorCanNeed() {
        val places = "0." + "1".repeat(8000)

        val refused = assertThrows(IllegalArgumentException::class.java) { ExactDecimal(Rational.of(1, 2), places) }

        assertEquals("more decimal places than the value can have", refused.message)
    }
}
