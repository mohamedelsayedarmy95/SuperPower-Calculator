package com.superpowercalculator.app.calculator

import com.superpowercalculator.math.contracts.*
import com.superpowercalculator.math.engine.exact.ExactEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BoundEngineAdapterTest {
    private val origin = BindingOrigin(BindingOriginKind.ACCEPTED_RESULT, "prior-1", ContractVersions.CURRENT,
        VerificationDisposition.NOT_CHECKED, VerificationScope.NONE)
    private val ans = ExactBinding(BindingSlot.ANS, Rational.of(1, 3), origin)
    private val mem = ExactBinding(BindingSlot.MEM, Rational.of(7), origin)
    private val capture = CalculationSnapshot(
        RequestIdentity.create(1, 1, 1, 1), "Ans*3", ExactRepresentation.FRACTION,
        VerificationRequirement.REQUIRED, profile = ExactRequestProfile.BOUND,
        bindings = ExactBindingSnapshot.of(ans, mem),
    )
    private fun map(result: MathResult, snapshot: CalculationSnapshot = capture) =
        ExactEngineAdapter.mapResultOnWorker(result, snapshot)

    private fun failure(result: WorkerEvaluationOutcome, key: MessageKey) {
        assertTrue(result is WorkerEvaluationOutcome.Failure)
        assertEquals(key, (result as WorkerEvaluationOutcome.Failure).failure.messageKey)
    }

    @Test
    fun actualEngineUsesSnapshotAndReportsPremiseRelativeCheckedScope() {
        val outcome = ExactEngineAdapter.executeOnWorker(RealExactEngineAdapter(), capture, CancellationToken.NEVER)
        val result = (outcome as WorkerEvaluationOutcome.Exact).result
        assertEquals("1", result.display.canonicalText)
        assertTrue(result.display.checkSummary.isChecked)
        assertEquals(VerificationScope.FULL_EXPRESSION_WITH_BINDINGS, result.display.checkSummary.scope)
        assertEquals(ExactBindingSnapshot.of(ans), result.engineResult.metadata.bindingEvidence)
    }

    @Test
    fun engineAndSnapshotProfilesCannotBeInterchanged() {
        failure(map(ExactEngine().evaluate(ComputationRequest("1"))), MessageKey.UNAVAILABLE_RESULT_TYPE)
        val bound = ExactEngine().evaluate(ComputationRequest("Ans*3", profile = ExactRequestProfile.BOUND, bindings = capture.bindings))
        val literal = capture.copy(profile = ExactRequestProfile.LITERAL, bindings = null, rawExpression = "1")
        failure(map(bound, literal), MessageKey.UNAVAILABLE_RESULT_TYPE)
    }

    private fun unchecked(evidence: ExactBindingSnapshot): MathResult.Exact {
        val record = VerificationRecord(VerificationDisposition.NOT_CHECKED, VerificationScope.NONE, versions = ContractVersions.BOUND)
        return MathResult.Exact(ExactValue.Fraction(Rational.ONE),
            ResultMetadata(null, Budget(), record, versions = ContractVersions.BOUND, bindingEvidence = evidence))
    }

    @Test
    fun changedValueChangedOriginAndExtraneousOrWrongSlotEvidenceAreRejected() {
        val optional = capture.copy(verificationRequirement = VerificationRequirement.OPTIONAL)
        for (wrong in listOf(
            ExactBindingSnapshot.of(ans.copy(value = Rational.of(2, 3))),
            ExactBindingSnapshot.of(ans.copy(origin = origin.copy(sourceId = "other"))),
            ExactBindingSnapshot.of(ans, mem),
            ExactBindingSnapshot.of(mem),
        )) failure(map(unchecked(wrong), optional), MessageKey.INTERNAL_ERROR)
    }

    @Test
    fun uncheckedBoundResultDoesNotSatisfyRequiredCheck() {
        failure(map(unchecked(ExactBindingSnapshot.of(ans))), MessageKey.VERIFY_REQUIRED_INCOMPLETE)
        val optional = capture.copy(verificationRequirement = VerificationRequirement.OPTIONAL)
        val exact = map(unchecked(ExactBindingSnapshot.of(ans)), optional) as WorkerEvaluationOutcome.Exact
        assertEquals(VerificationScope.NONE, exact.result.display.checkSummary.scope)
        assertEquals(false, exact.result.display.checkSummary.isChecked)
    }

    @Test
    fun wrongReferenceOccurrenceCannotEarnCheckedBadge() {
        val actual = ExactEngine().evaluate(ComputationRequest(
            capture.rawExpression, verification = VerificationRequirement.REQUIRED, sourceId = capture.identity.sourceId,
            profile = capture.profile, bindings = capture.bindings,
        )) as MathResult.Exact
        val record = actual.metadata.verification
        val forged = VerificationRecord(record.disposition, record.scope, record.checks.map {
            if (it.operation == Operation.BOUND_OPERAND) it.copy(span = it.span.copy(sourceId = "other")) else it
        }, record.limitations, versions = record.versions)
        val result = MathResult.Exact(actual.value,
            ResultMetadata(actual.metadata.span, actual.metadata.budget, forged,
                versions = ContractVersions.BOUND, bindingEvidence = actual.metadata.bindingEvidence))
        failure(map(result), MessageKey.INTERNAL_ERROR)
    }

    @Test
    fun typedMissingBindingAndUnknownNameReachLocalizedAdapterKeys() {
        val missing = capture.copy(bindings = ExactBindingSnapshot.EMPTY)
        failure(ExactEngineAdapter.executeOnWorker(RealExactEngineAdapter(), missing, CancellationToken.NEVER),
            MessageKey.SEM_MISSING_BINDING)
        val unknown = capture.copy(rawExpression = "Ans2")
        failure(ExactEngineAdapter.executeOnWorker(RealExactEngineAdapter(), unknown, CancellationToken.NEVER),
            MessageKey.SEM_UNKNOWN_NAME)
    }

    private fun memorySnapshot(operation: MemoryOperation): CalculationSnapshot {
        val identity = RequestIdentity.create(1, 1, 1, 2)
        val baseline = ExactBinding(BindingSlot.MEM, Rational.ZERO, BindingOrigin(
            BindingOriginKind.EMPTY_MEMORY_ZERO_BASELINE, identity.sourceId, ContractVersions.BOUND,
            VerificationDisposition.NOT_CHECKED, VerificationScope.NONE,
        ))
        val visible = ExactBinding(BindingSlot.A, Rational.of(2, 5),
            origin.copy(kind = BindingOriginKind.EXPLICIT_STORE_ACTION))
        return CalculationSnapshot(
            identity, operation.expression, ExactRepresentation.FRACTION, VerificationRequirement.REQUIRED,
            profile = ExactRequestProfile.BOUND, bindings = ExactBindingSnapshot.of(baseline, visible),
            purpose = DispatchPurpose.Memory(1L, operation),
        )
    }

    @Test
    fun memoryRequestReportsBothExactPremisesIncludingItsZeroBaseline() {
        for ((operation, expected) in listOf(
            MemoryOperation.ADD to Rational.of(2, 5),
            MemoryOperation.SUBTRACT to Rational.of(-2, 5),
        )) {
            val snapshot = memorySnapshot(operation)
            val outcome = ExactEngineAdapter.executeOnWorker(RealExactEngineAdapter(), snapshot, CancellationToken.NEVER)
            val result = (outcome as WorkerEvaluationOutcome.Exact).result
            assertEquals(expected, result.engineResult.value.rational)
            assertTrue(result.display.checkSummary.isChecked)
            assertEquals(snapshot.bindings, result.engineResult.metadata.bindingEvidence)
        }
    }

    @Test
    fun memoryRequestRejectsReplacedOrMissingPremisesAndAnUncheckedResult() {
        val snapshot = memorySnapshot(MemoryOperation.ADD)
        val optional = snapshot.copy(verificationRequirement = VerificationRequirement.OPTIONAL)
        val visible = snapshot.bindings!![BindingSlot.A]!!
        val storedZero = ExactBinding(BindingSlot.MEM, Rational.ZERO, visible.origin)
        failure(map(unchecked(ExactBindingSnapshot.of(storedZero, visible)), optional), MessageKey.INTERNAL_ERROR)
        failure(map(unchecked(ExactBindingSnapshot.of(visible)), optional), MessageKey.INTERNAL_ERROR)
        failure(map(unchecked(snapshot.bindings!!), snapshot), MessageKey.VERIFY_REQUIRED_INCOMPLETE)
    }
}
