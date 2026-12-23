package com.superpowercalculator.math.engine.exact

import com.superpowercalculator.math.contracts.*
import java.math.BigInteger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BoundExactEngineTest {
    private val engine = ExactEngine()
    private val origin = BindingOrigin(BindingOriginKind.ACCEPTED_RESULT, "prior-1", ContractVersions.CURRENT,
        VerificationDisposition.NOT_CHECKED, VerificationScope.NONE)
    private fun binding(slot: BindingSlot, value: Rational) = ExactBinding(slot, value, origin)
    private fun snapshot(value: Rational = Rational.of(1, 3)) =
        ExactBindingSnapshot.of(binding(BindingSlot.ANS, value))
    private fun run(
        expression: String,
        bindings: ExactBindingSnapshot = snapshot(),
        budget: Budget = Budget(),
        verification: VerificationRequirement = VerificationRequirement.REQUIRED,
        trace: TraceMode = TraceMode.NONE,
        cancellation: CancellationToken = CancellationToken.NEVER,
        target: ExactEngine = engine,
    ): MathResult = target.evaluate(ComputationRequest(
        expression, budget, verification, trace, cancellation = cancellation, sourceId = "bound-1",
        profile = ExactRequestProfile.BOUND, bindings = bindings,
    ))

    private fun value(result: MathResult, expected: Rational): MathResult.Exact {
        assertEquals(ResultState.EXACT, result.state)
        val exact = result as MathResult.Exact
        assertEquals(expected, exact.value.rational)
        assertEquals(ContractVersions.BOUND, exact.metadata.versions)
        assertEquals(ContractVersions.BOUND, exact.metadata.verification.versions)
        return exact
    }

    private fun failure(result: MathResult, state: ResultState, code: DiagnosticCode? = null) {
        assertEquals(state, result.state)
        assertEquals(ContractVersions.BOUND, result.metadata.versions)
        assertEquals(ContractVersions.BOUND, result.metadata.verification.versions)
        assertNull(result.metadata.bindingEvidence)
        assertTrue(result.metadata.trace is Trace.Unavailable)
        if (code != null) assertEquals(code, result.diagnostics.single().code)
    }

    @Test
    fun thirdsReuseExactlyAndCheckedScopeIsRelativeToCapturedPremises() {
        val bindings = snapshot()
        val exact = value(run("Ans*3", bindings), Rational.ONE)
        assertEquals(bindings, exact.metadata.bindingEvidence)
        val verification = exact.metadata.verification
        assertEquals(VerificationDisposition.VERIFIED_EXACT, verification.disposition)
        assertEquals(VerificationScope.FULL_EXPRESSION_WITH_BINDINGS, verification.scope)
        assertEquals(5, verification.checks.size)
        assertEquals(1, verification.checks.count { it.operation == Operation.BOUND_OPERAND })
        assertEquals(VerificationDisposition.NOT_CHECKED, exact.metadata.bindingEvidence!![BindingSlot.ANS]!!.origin.disposition)
    }

    @Test
    fun negativePremiseIsAnAtomNotUnparenthesizedSubstitution() {
        val bindings = snapshot(Rational.of(-3, 2))
        value(run("Ans^2", bindings), Rational.of(9, 4))
        value(run("-Ans^2", bindings), Rational.of(-9, 4))
        value(run("Ans^-2", bindings), Rational.of(4, 9))
    }

    @Test
    fun wideRationalCanBeUsedWithoutIncreasingLiteralOrInputLimits() {
        val n = BigInteger.ONE.shiftLeft(8000)
        val d = n.subtract(BigInteger.ONE)
        val input = Rational.of(n, d)
        assertTrue(input.toString().length > Budget.MAX_INPUT_UNITS)
        value(run("Ans-1", snapshot(input)), Rational.of(BigInteger.ONE, d))
    }

    @Test
    fun evidenceContainsOnlyReferencedSlotsInCanonicalOrder() {
        val bindings = ExactBindingSnapshot.of(
            binding(BindingSlot.Z, Rational.of(9)),
            binding(BindingSlot.MEM, Rational.of(2)),
            binding(BindingSlot.ANS, Rational.of(3)),
        )
        val result = value(run("Mem+Ans+Mem", bindings), Rational.of(7))
        assertEquals(listOf(BindingSlot.ANS, BindingSlot.MEM), result.metadata.bindingEvidence!!.entries.map { it.slot })
        assertEquals(3, result.metadata.verification.checks.count { it.operation == Operation.BOUND_OPERAND })
    }

    @Test
    fun emptyKnownAndUnknownNamesAndNoReferenceHaveDifferentOutcomes() {
        failure(run("Ans", ExactBindingSnapshot.EMPTY), ResultState.ERROR, DiagnosticCode.SEM_MISSING_BINDING)
        failure(run("1+Ans2"), ResultState.UNSUPPORTED, DiagnosticCode.SEM_UNKNOWN_NAME)
        failure(run("1+1"), ResultState.ERROR, DiagnosticCode.SEM_BINDING_REFERENCE_REQUIRED)
        value(run("Ans", snapshot(Rational.ZERO)), Rational.ZERO)
    }

    @Test
    fun emptyMemoryBaselineIsAnOrdinaryCheckedPremiseOnlyWhenSupplied() {
        val zero = ExactBinding(BindingSlot.MEM, Rational.ZERO, BindingOrigin(
            BindingOriginKind.EMPTY_MEMORY_ZERO_BASELINE, "memory-1", ContractVersions.BOUND,
            VerificationDisposition.NOT_CHECKED, VerificationScope.NONE,
        ))
        val visible = binding(BindingSlot.A, Rational.of(5))
        val bindings = ExactBindingSnapshot.of(zero, visible)
        for ((expression, expected) in listOf("Mem+A" to Rational.of(5), "Mem-A" to Rational.of(-5))) {
            val exact = value(run(expression, bindings), expected)
            val verification = exact.metadata.verification
            assertEquals(VerificationDisposition.VERIFIED_EXACT, verification.disposition)
            assertEquals(VerificationScope.FULL_EXPRESSION_WITH_BINDINGS, verification.scope)
            assertEquals(2, verification.checks.count { it.operation == Operation.BOUND_OPERAND })
            assertEquals(listOf(zero, visible), exact.metadata.bindingEvidence!!.entries)
        }
        // The engine never invents the baseline: absent memory in a request stays missing.
        for (expression in listOf("Mem+A", "Mem-A")) {
            failure(run(expression, ExactBindingSnapshot.of(visible)),
                ResultState.ERROR, DiagnosticCode.SEM_MISSING_BINDING)
        }
    }

    @Test
    fun memoryOperandsKeepExactFractionsAndCancelToCanonicalZero() {
        val bindings = ExactBindingSnapshot.of(
            binding(BindingSlot.MEM, Rational.of(1, 3)), binding(BindingSlot.A, Rational.of(1, 6)),
        )
        value(run("Mem+A", bindings), Rational.of(1, 2))
        value(run("Mem-A", bindings), Rational.of(1, 6))
        val equal = ExactBindingSnapshot.of(
            binding(BindingSlot.MEM, Rational.of(-7, 9)), binding(BindingSlot.A, Rational.of(-7, 9)),
        )
        value(run("Mem-A", equal), Rational.ZERO)
    }

    @Test
    fun missingLaterReferenceIsRejectedBeforeAnyArithmeticAndHasItsOwnSpan() {
        val result = run("1/0+Mem+Z", snapshot())
        failure(result, ResultState.ERROR, DiagnosticCode.SEM_MISSING_BINDING)
        assertEquals(SourceSpan(4, 7, 1, 5, "bound-1"), result.diagnostics.single().span)
        failure(run("1/0+Mem", snapshot(), trace = TraceMode.REQUIRED),
            ResultState.ERROR, DiagnosticCode.SEM_MISSING_BINDING)
    }

    @Test
    fun boundArithmeticRetainsDomainAndExponentRules() {
        failure(run("1/Ans", snapshot(Rational.ZERO)), ResultState.UNDEFINED, DiagnosticCode.ARITH_DIVISION_BY_ZERO)
        failure(run("Ans^0", snapshot(Rational.ZERO)), ResultState.UNDEFINED, DiagnosticCode.ARITH_ZERO_TO_ZERO)
        failure(run("2^Ans"), ResultState.UNSUPPORTED, DiagnosticCode.SEM_NON_INTEGER_EXPONENT)
        failure(run("2^Ans", snapshot(Rational.of(3)), budget = Budget(maxAbsExponent = 2)),
            ResultState.RESOURCE_LIMIT, DiagnosticCode.LIMIT_EXPONENT)
    }

    @Test
    fun referenceReadChargesEachOccurrenceAndLoweredMagnitudeCapIsEnforced() {
        failure(run("Ans", budget = Budget(maxOperations = 0)), ResultState.RESOURCE_LIMIT, DiagnosticCode.LIMIT_OPERATIONS)
        failure(run("Ans+Ans", budget = Budget(maxOperations = 2)), ResultState.RESOURCE_LIMIT, DiagnosticCode.LIMIT_OPERATIONS)
        value(run("Ans+Ans", budget = Budget(maxOperations = 3)), Rational.of(2, 3))
        failure(run("Ans", snapshot(Rational.of(-2)), budget = Budget(maxBitLength = 1)),
            ResultState.RESOURCE_LIMIT, DiagnosticCode.LIMIT_BIT_LENGTH)
    }

    @Test
    fun unusedWideValuesDoNotTriggerLoweredArithmeticBitCapButAreChargedAtInput() {
        val bindings = ExactBindingSnapshot.of(binding(BindingSlot.ANS, Rational.ONE),
            binding(BindingSlot.Z, Rational.of(BigInteger.ONE.shiftLeft(8000), BigInteger.ONE)))
        value(run("Ans", bindings, budget = Budget(maxBitLength = 1)), Rational.ONE)
        val limited = run("Ans", bindings, budget = Budget(maxWorkspaceUnits = 400))
        failure(limited, ResultState.RESOURCE_LIMIT, DiagnosticCode.LIMIT_MEMORY)
        assertEquals(Stage.INPUT, (limited as MathResult.ResourceLimit).breach.stage)
    }

    @Test
    fun unusedWideSlotsAloneCanExhaustWorkspaceBeforeEvaluation() {
        // All captures use the same expression, origin, referenced value, and arithmetic cap.
        // The compact and wide banks also have identical slot membership and record count.
        val referencedOnly = snapshot(Rational.ONE)
        val compactBank = ExactBindingSnapshot.of(*BindingSlot.entries.map {
            binding(it, Rational.ONE)
        }.toTypedArray())
        val numerator = BigInteger.ONE.shiftLeft(8000)
        val wide = Rational.of(numerator, numerator.subtract(BigInteger.ONE))
        val wideBank = ExactBindingSnapshot.of(*BindingSlot.entries.map {
            binding(it, if (it == BindingSlot.ANS) Rational.ONE else wide)
        }.toTypedArray())

        // Bound the verifier's temporary envelope too, so its default 24,578-bit
        // reservation cannot mask the unused-input workspace charge.
        val constrained = Budget(maxBitLength = 1, maxVerificationBits = 64, maxWorkspaceUnits = 32_768)
        val expectedEvidence = ExactBindingSnapshot.of(binding(BindingSlot.ANS, Rational.ONE))

        for (control in listOf(referencedOnly, compactBank)) {
            val exact = value(run("Ans", control, budget = constrained), Rational.ONE)
            assertEquals(expectedEvidence, exact.metadata.bindingEvidence)
            assertEquals(VerificationScope.FULL_EXPRESSION_WITH_BINDINGS, exact.metadata.verification.scope)
        }

        // 27 unused wide premises exceed 32 Ki logical units in aggregate even by their
        // component-byte charges alone. A compact bank fits; ignoring unused values would
        // incorrectly make the wide bank fit as well.
        val rejected = run("Ans", wideBank, budget = constrained)
        failure(rejected, ResultState.RESOURCE_LIMIT, DiagnosticCode.LIMIT_MEMORY)
        val breach = (rejected as MathResult.ResourceLimit).breach
        assertEquals(LimitKind.MEMORY, breach.kind)
        assertEquals(Stage.INPUT, breach.stage)
        assertEquals(Measurement.PREDICTED, breach.measurement)
        assertEquals(32_768L, breach.limit)
        assertTrue(breach.observed > breach.limit)

        // Relax only workspace, keeping the 1-bit arithmetic cap. Unused values are not
        // evaluated or exported as evidence and must not trigger a bit-length rejection.
        val exact = value(run("Ans", wideBank, budget = constrained.copy(
            maxWorkspaceUnits = Budget.MAX_WORKSPACE_UNITS,
        )), Rational.ONE)
        assertEquals(expectedEvidence, exact.metadata.bindingEvidence)
        assertEquals(VerificationScope.FULL_EXPRESSION_WITH_BINDINGS, exact.metadata.verification.scope)
    }

    @Test
    fun requiredAndOptionalVerificationExhaustionHaveHonestOutcomes() {
        val budget = Budget(maxVerificationOperations = 0)
        failure(run("Ans", budget = budget), ResultState.INCONCLUSIVE, DiagnosticCode.VERIFY_UNAVAILABLE)
        val optional = value(run("Ans", budget = budget, verification = VerificationRequirement.OPTIONAL), Rational.of(1, 3))
        assertEquals(VerificationDisposition.NOT_CHECKED, optional.metadata.verification.disposition)
        assertEquals(VerificationScope.NONE, optional.metadata.verification.scope)
        assertEquals(DiagnosticCode.VERIFY_UNAVAILABLE, optional.diagnostics.single().code)
    }

    @Test
    fun requiredTraceFailsAndOptionalTraceDisclosesUnavailability() {
        failure(run("Ans", trace = TraceMode.REQUIRED), ResultState.UNSUPPORTED, DiagnosticCode.TRACE_BINDING_UNSUPPORTED)
        val result = value(run("Ans", trace = TraceMode.OPTIONAL), Rational.of(1, 3))
        assertEquals(DiagnosticCode.TRACE_BINDING_UNAVAILABLE, (result.metadata.trace as Trace.Unavailable).reason.code)
        assertEquals(DiagnosticCode.TRACE_BINDING_UNAVAILABLE, result.diagnostics.single().code)
    }

    @Test
    fun cancellationCarriesBoundVersionAndNoPremiseEvidence() {
        failure(run("Ans", cancellation = CancellationToken { true }), ResultState.CANCELLED, DiagnosticCode.CANCELLED)
    }

    @Test
    fun duplicateOccurrenceCannotSubstituteForMissingCheck() {
        val corrupt = ExactEngine({ input, context ->
            val outcome = IndependentVerifier.verify(input, context)
            val checks = outcome.checks.toMutableList()
            val refs = checks.indices.filter { checks[it].operation == Operation.BOUND_OPERAND }
            checks[refs[1]] = checks[refs[0]]
            VerificationOutcome.Passed(checks)
        }, MonotonicClock.SYSTEM)
        failure(run("Ans+Ans", target = corrupt), ResultState.INCONCLUSIVE, DiagnosticCode.VERIFY_UNAVAILABLE)
        val optional = value(run("Ans+Ans", target = corrupt, verification = VerificationRequirement.OPTIONAL), Rational.of(2, 3))
        assertEquals(VerificationDisposition.NOT_CHECKED, optional.metadata.verification.disposition)
    }

    @Test
    fun wrongPremiseEvenWithConsistentArithmeticProducesMismatch() {
        val corrupt = ExactEngine({ input, context ->
            input.values[0] = Rational.of(2, 3)
            input.values[input.root.index] = Rational.of(2)
            IndependentVerifier.verify(input, context)
        }, MonotonicClock.SYSTEM)
        for (requirement in VerificationRequirement.entries) {
            val result = run("Ans*3", verification = requirement, target = corrupt)
            failure(result, ResultState.ERROR, DiagnosticCode.VERIFY_MISMATCH)
            assertEquals(Operation.BOUND_OPERAND, result.metadata.verification.checks.single { !it.passed }.operation)
        }
    }

    @Test
    fun literalPathKeepsVersionAndHasNoBindingEvidence() {
        val result = engine.evaluate(ComputationRequest("1/3*3", verification = VerificationRequirement.REQUIRED))
        assertEquals(Rational.ONE, (result as MathResult.Exact).value.rational)
        assertEquals(ContractVersions.CURRENT, result.metadata.versions)
        assertEquals(VerificationScope.FULL_EXPRESSION, result.metadata.verification.scope)
        assertNull(result.metadata.bindingEvidence)
    }
}
