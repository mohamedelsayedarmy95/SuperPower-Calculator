package com.superpowercalculator.app.calculator

import com.superpowercalculator.math.contracts.ApproximateValue
import com.superpowercalculator.math.contracts.Assumption
import com.superpowercalculator.math.contracts.Budget
import com.superpowercalculator.math.contracts.CancellationToken
import com.superpowercalculator.math.contracts.ContractVersions
import com.superpowercalculator.math.contracts.Diagnostic
import com.superpowercalculator.math.contracts.DiagnosticCode
import com.superpowercalculator.math.contracts.ExactRepresentation
import com.superpowercalculator.math.contracts.ExactValue
import com.superpowercalculator.math.contracts.LimitBreach
import com.superpowercalculator.math.contracts.LimitKind
import com.superpowercalculator.math.contracts.MathResult
import com.superpowercalculator.math.contracts.Measurement
import com.superpowercalculator.math.contracts.NumberDomain
import com.superpowercalculator.math.contracts.Rational
import com.superpowercalculator.math.contracts.ResultMetadata
import com.superpowercalculator.math.contracts.SolutionEvidence
import com.superpowercalculator.math.contracts.Stage
import com.superpowercalculator.math.contracts.Trace
import com.superpowercalculator.math.contracts.TraceMode
import com.superpowercalculator.math.contracts.VerificationDisposition
import com.superpowercalculator.math.contracts.VerificationRecord
import com.superpowercalculator.math.contracts.VerificationRequirement
import com.superpowercalculator.math.contracts.VerificationScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.math.RoundingMode

class ExactEngineAdapterContractTest {
    private val realEngine = RealExactEngineAdapter()

    private fun runReal(
        expression: String,
        representation: ExactRepresentation = ExactRepresentation.FRACTION,
        verification: VerificationRequirement = VerificationRequirement.OPTIONAL,
        budget: Budget = Budget(),
    ): WorkerEvaluationOutcome {
        val snapshot = CalculationSnapshot(
            identity = RequestIdentity.create(1L, 0L, 1L, 1L),
            rawExpression = expression,
            representation = representation,
            verificationRequirement = verification,
            budget = budget,
        )
        return ExactEngineAdapter.executeOnWorker(realEngine, snapshot, CancellationToken.NEVER)
    }

    @Test
    fun specificationExactScenariosMatchAuthoritativeKernel() {
        val zeroPointOnePlusTwo = runReal("0.1+0.2") as WorkerEvaluationOutcome.Exact
        assertEquals("3/10", zeroPointOnePlusTwo.result.display.canonicalText)
        assertEquals("3", zeroPointOnePlusTwo.result.display.numeratorText)
        assertEquals("10", zeroPointOnePlusTwo.result.display.denominatorText)
        assertEquals(ExactDisplayForm.FRACTION, zeroPointOnePlusTwo.result.display.form)
        assertTrue(zeroPointOnePlusTwo.result.display.canSwitchRepresentation)
        assertTrue(zeroPointOnePlusTwo.result.display.checkSummary.isChecked)

        val asDecimal = runReal("0.1+0.2", ExactRepresentation.DECIMAL) as WorkerEvaluationOutcome.Exact
        assertEquals("0.3", asDecimal.result.display.canonicalText)
        assertEquals(ExactDisplayForm.DECIMAL, asDecimal.result.display.form)
        assertTrue(asDecimal.result.display.checkSummary.isChecked)

        val twoThirds = runReal("2/3") as WorkerEvaluationOutcome.Exact
        assertEquals("2/3", twoThirds.result.display.canonicalText)

        val twoThirdsDecimal = runReal("2/3", ExactRepresentation.DECIMAL) as WorkerEvaluationOutcome.Failure
        assertEquals(MessageKey.SEM_NON_TERMINATING_DECIMAL, twoThirdsDecimal.failure.messageKey)
        assertEquals(listOf(RecoveryAction.ShowFraction), twoThirdsDecimal.failure.recoveryActions)

        val negPow = runReal("-2^2") as WorkerEvaluationOutcome.Exact
        assertEquals("-4", negPow.result.display.canonicalText)
        assertTrue(negPow.result.display.isInteger)
        assertFalse(negPow.result.display.canSwitchRepresentation)

        val parenNegPow = runReal("(-2)^2") as WorkerEvaluationOutcome.Exact
        assertEquals("4", parenNegPow.result.display.canonicalText)

        val negExp = runReal("2^-3") as WorkerEvaluationOutcome.Exact
        assertEquals("1/8", negExp.result.display.canonicalText)

        val chainOne = runReal("1000×1000+1") as WorkerEvaluationOutcome.Exact
        assertEquals("1000001", chainOne.result.display.canonicalText)

        val chainTwo = runReal("2÷3×3") as WorkerEvaluationOutcome.Exact
        assertEquals("2", chainTwo.result.display.canonicalText)
    }

    @Test
    fun specificationUndefinedUnsupportedAndSyntaxScenariosProduceTypedDiagnostics() {
        val divZero = runReal("1/0") as WorkerEvaluationOutcome.Failure
        assertEquals(MessageKey.ARITH_DIVISION_BY_ZERO, divZero.failure.messageKey)
        assertNotNull(divZero.failure.span)

        val zeroToZero = runReal("0^0") as WorkerEvaluationOutcome.Failure
        assertEquals(MessageKey.ARITH_ZERO_TO_ZERO, zeroToZero.failure.messageKey)
        assertNotNull(zeroToZero.failure.span)

        val zeroToNeg = runReal("0^-1") as WorkerEvaluationOutcome.Failure
        assertEquals(MessageKey.ARITH_ZERO_TO_NEG, zeroToNeg.failure.messageKey)
        assertNotNull(zeroToNeg.failure.span)

        val nonIntExp = runReal("2^0.5") as WorkerEvaluationOutcome.Failure
        assertEquals(MessageKey.SEM_NON_INTEGER_EXPONENT, nonIntExp.failure.messageKey)

        assertEquals(MessageKey.SEM_UNKNOWN_FUNCTION, (runReal("sin(1)") as WorkerEvaluationOutcome.Failure).failure.messageKey)
        assertEquals(MessageKey.SEM_UNSUPPORTED_OPERATOR, (runReal("5%") as WorkerEvaluationOutcome.Failure).failure.messageKey)
        assertEquals(MessageKey.SEM_UNSUPPORTED_OPERATOR, (runReal("2=2") as WorkerEvaluationOutcome.Failure).failure.messageKey)
        assertEquals(MessageKey.LEX_UNSUPPORTED_CHARACTER, (runReal(".5") as WorkerEvaluationOutcome.Failure).failure.messageKey)
        assertEquals(MessageKey.LEX_INVALID_DECIMAL, (runReal("1.") as WorkerEvaluationOutcome.Failure).failure.messageKey)
        assertEquals(MessageKey.SEM_AMBIGUOUS_INPUT, (runReal("1,5") as WorkerEvaluationOutcome.Failure).failure.messageKey)
        assertEquals(MessageKey.LEX_UNSUPPORTED_CHARACTER, (runReal("١٢") as WorkerEvaluationOutcome.Failure).failure.messageKey)
        assertEquals(MessageKey.LEX_EMPTY_INPUT, (runReal("   ") as WorkerEvaluationOutcome.Failure).failure.messageKey)
    }

    @Test
    fun longFractionWitnessProduces4933CharsAnd1025DigitLiteralIsRejectedByLexer() {
        val witness = runReal("-(512^910)/(511^910)") as WorkerEvaluationOutcome.Exact
        assertEquals(4933, witness.result.display.canonicalText.length)
        assertEquals(4933, witness.result.display.characterCount)
        assertTrue(witness.result.display.canonicalText.startsWith("-"))
        assertTrue(witness.result.display.canonicalText.contains("/"))
        assertFalse(ResultPresentation.fitsInline(witness.result.display, 360) { it.length * 12 })
        val slices = ResultPresentation.sliceCanonicalText(witness.result.display.canonicalText, 30)
        assertEquals(witness.result.display.canonicalText, slices.joinToString("") { it.text })

        val hugeLiteral = runReal("9".repeat(1025)) as WorkerEvaluationOutcome.Failure
        assertEquals(MessageKey.LIMIT_DIGITS, hugeLiteral.failure.messageKey)
        assertEquals(LimitKind.DIGITS, hugeLiteral.failure.limitDetail?.kind)
        assertEquals(Stage.LEXING, hugeLiteral.failure.limitDetail?.stage)
    }

    @Test
    fun futureResultStatesAndUnknownVersionTupleFailClosed() {
        val snapshot = CalculationSnapshot(
            identity = RequestIdentity.create(1L, 0L, 1L, 1L),
            rawExpression = "1",
            representation = ExactRepresentation.FRACTION,
            verificationRequirement = VerificationRequirement.OPTIONAL,
        )
        val meta = ResultMetadata(span = null, budget = Budget())
        val futureResults = listOf(
            MathResult.Approximate(ApproximateValue(BigDecimal("1.5"), 2, RoundingMode.HALF_UP, "test"), meta),
            MathResult.ConditionallyValid(
                ExactValue.Fraction(Rational.ONE),
                listOf(Assumption("x", "x != 0", "test")),
                meta,
            ),
            MathResult.NoSolution(SolutionEvidence(NumberDomain.REAL, "proven"), meta),
            MathResult.InfiniteSolutions(SolutionEvidence(NumberDomain.REAL, "proven"), meta),
        )
        for (result in futureResults) {
            val mapped = ExactEngineAdapter.mapResultOnWorker(result, snapshot) as WorkerEvaluationOutcome.Failure
            assertEquals(MessageKey.UNAVAILABLE_RESULT_TYPE, mapped.failure.messageKey)
        }

        val badVersions = ResultMetadata(
            span = null,
            budget = Budget(),
            versions = ContractVersions("P99-CONTRACT-9", "P99-EBNF-9", "P99-EXACT-9"),
        )
        val unknownExact = MathResult.Exact(ExactValue.Fraction(Rational.ONE), badVersions)
        val mappedUnknown = ExactEngineAdapter.mapResultOnWorker(unknownExact, snapshot) as WorkerEvaluationOutcome.Failure
        assertEquals(MessageKey.UNAVAILABLE_RESULT_TYPE, mappedUnknown.failure.messageKey)
    }

    @Test
    fun requiredCheckWithoutCompletedVerificationFailsClosed() {
        val snapshot = CalculationSnapshot(
            identity = RequestIdentity.create(1L, 0L, 1L, 1L),
            rawExpression = "1+1",
            representation = ExactRepresentation.FRACTION,
            verificationRequirement = VerificationRequirement.REQUIRED,
        )
        val uncheckedExact = MathResult.Exact(
            value = ExactValue.Fraction(Rational.of(2)),
            metadata = ResultMetadata(
                span = null,
                budget = Budget(),
                verification = VerificationRecord.NOT_CHECKED,
            ),
        )
        val mapped = ExactEngineAdapter.mapResultOnWorker(uncheckedExact, snapshot) as WorkerEvaluationOutcome.Failure
        assertEquals(MessageKey.VERIFY_REQUIRED_INCOMPLETE, mapped.failure.messageKey)
        assertTrue(RecoveryAction.RequireCheck in mapped.failure.recoveryActions)
        assertTrue(RecoveryAction.CalculateWithOptionalCheck in mapped.failure.recoveryActions)
    }

    @Test
    fun verifyMismatchRequiresEditAndSuppressesRecovery() {
        val snapshot = CalculationSnapshot(
            identity = RequestIdentity.create(1L, 0L, 1L, 1L),
            rawExpression = "1+1",
            representation = ExactRepresentation.FRACTION,
            verificationRequirement = VerificationRequirement.OPTIONAL,
        )
        val mismatch = MathResult.Error(
            reason = Diagnostic(DiagnosticCode.VERIFY_MISMATCH),
            metadata = ResultMetadata(
                span = null,
                budget = Budget(),
                verification = VerificationRecord(VerificationDisposition.FAILED, VerificationScope.NODE),
            ),
        )
        val mapped = ExactEngineAdapter.mapResultOnWorker(mismatch, snapshot) as WorkerEvaluationOutcome.Failure
        assertEquals(MessageKey.VERIFY_MISMATCH, mapped.failure.messageKey)
        assertTrue(mapped.failure.requiresEditBeforeRetry)
        assertTrue(mapped.failure.recoveryActions.isEmpty())
    }

    @Test
    fun allSixteenLimitKindsAndAllDiagnosticCodesMapExplicitly() {
        val snapshotFraction = CalculationSnapshot(
            identity = RequestIdentity.create(1L, 0L, 1L, 1L),
            rawExpression = "1",
            representation = ExactRepresentation.FRACTION,
            verificationRequirement = VerificationRequirement.OPTIONAL,
        )
        val snapshotDecimal = snapshotFraction.copy(representation = ExactRepresentation.DECIMAL)
        val meta = ResultMetadata(span = null, budget = Budget())

        for (kind in LimitKind.entries) {
            val breach = LimitBreach(kind, 10L, 11L, Measurement.PREDICTED, Stage.EVALUATION)
            val result = MathResult.ResourceLimit(breach, Diagnostic(kind.code), meta)
            val mapped = ExactEngineAdapter.mapResultOnWorker(result, snapshotFraction) as WorkerEvaluationOutcome.Failure
            assertEquals(kind, mapped.failure.limitDetail?.kind)
            assertTrue(RecoveryAction.ViewLimitDetails in mapped.failure.recoveryActions)
            assertTrue(CalculatorUiText.limitKindRes(kind) != 0)
            assertTrue(CalculatorUiText.messageRes(mapped.failure.messageKey) != 0)
        }

        // RESULT_SIZE after DECIMAL explicitly offers ShowFraction recovery.
        val decimalOverflow = MathResult.ResourceLimit(
            LimitBreach(LimitKind.RESULT_SIZE, 8192L, 9000L, Measurement.PREDICTED, Stage.FORMATTING),
            Diagnostic(DiagnosticCode.LIMIT_RESULT_SIZE),
            meta,
        )
        val mappedDec = ExactEngineAdapter.mapResultOnWorker(decimalOverflow, snapshotDecimal) as WorkerEvaluationOutcome.Failure
        assertEquals(MessageKey.LIMIT_RESULT_SIZE_DECIMAL, mappedDec.failure.messageKey)
        assertTrue(RecoveryAction.ShowFraction in mappedDec.failure.recoveryActions)

        // Every DiagnosticCode (including declared-but-unused codes) maps cleanly to a MessageKey and @StringRes.
        for (code in DiagnosticCode.entries) {
            val key = ExactEngineAdapter.mapDiagnosticCode(code)
            assertTrue(CalculatorUiText.messageRes(key) != 0)
        }
        for (stage in Stage.entries) {
            assertTrue(CalculatorUiText.stageRes(stage) != 0)
        }
        for (measurement in Measurement.entries) {
            assertTrue(CalculatorUiText.measurementRes(measurement) != 0)
        }
    }

    @Test
    fun traceMappingBoundaryDistinguishesNoneUnavailableLimitAndInvalidOrigin() {
        assertEquals(
            TraceDisposition.NoneRequested,
            ExactEngineAdapter.mapTraceDisposition(TraceMode.NONE, Trace.NOT_REQUESTED),
        )
        assertEquals(
            TraceDisposition.Unavailable,
            ExactEngineAdapter.mapTraceDisposition(TraceMode.OPTIONAL, Trace.Unavailable(Diagnostic(DiagnosticCode.TRACE_UNAVAILABLE))),
        )
        assertEquals(
            TraceDisposition.BudgetExceeded,
            ExactEngineAdapter.mapTraceDisposition(TraceMode.OPTIONAL, Trace.Unavailable(Diagnostic(DiagnosticCode.TRACE_LIMIT))),
        )
        assertEquals(
            TraceDisposition.OriginRejected,
            ExactEngineAdapter.mapTraceDisposition(TraceMode.OPTIONAL, Trace.Unavailable(Diagnostic(DiagnosticCode.TRACE_ORIGIN_INVALID))),
        )
    }
}
