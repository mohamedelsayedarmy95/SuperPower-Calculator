package com.superpowercalculator.math.contracts

import java.math.BigInteger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class BoundContractTest {
    private val span = SourceSpan(0, 3, 1, 1, "request")
    private val origin = BindingOrigin(
        BindingOriginKind.ACCEPTED_RESULT, "session-1", ContractVersions.CURRENT,
        VerificationDisposition.NOT_CHECKED, VerificationScope.NONE,
    )
    private val ans = ExactBinding(BindingSlot.ANS, Rational.of(1, 3), origin)
    private val mem = ExactBinding(BindingSlot.MEM, Rational.ZERO, origin)
    private val evidence = ExactBindingSnapshot.of(ans)

    private fun rejects(block: () -> Unit) {
        assertThrows(IllegalArgumentException::class.java) { block() }
    }

    private fun unchecked() = VerificationRecord(
        VerificationDisposition.NOT_CHECKED, VerificationScope.NONE, versions = ContractVersions.BOUND,
    )

    private fun boundMetadata(
        bindings: ExactBindingSnapshot? = evidence,
        record: VerificationRecord = unchecked(),
        trace: Trace = Trace.NOT_REQUESTED,
    ) = ResultMetadata(span, Budget(), record, trace, versions = ContractVersions.BOUND, bindingEvidence = bindings)

    private val source = VerificationCheck(
        VerificationMethod.STRUCTURAL_CHECK, Operation.SOURCE_CORRESPONDENCE, span, true,
    )
    private val canonical = VerificationCheck(
        VerificationMethod.STRUCTURAL_CHECK, Operation.CANONICAL_FORM, span, true,
    )
    private val premise = VerificationCheck(
        VerificationMethod.INDEPENDENT_REIMPLEMENTATION, Operation.BOUND_OPERAND, span, true,
    )

    private fun checked(
        checks: List<VerificationCheck> = listOf(source, premise, canonical),
        scope: VerificationScope = VerificationScope.FULL_EXPRESSION_WITH_BINDINGS,
        versions: ContractVersions = ContractVersions.BOUND,
    ) = VerificationRecord(VerificationDisposition.VERIFIED_EXACT, scope, checks, versions = versions)

    @Test
    fun literalIdentityRemainsUnchangedAndBoundIdentityIsSeparate() {
        assertEquals(ContractVersions("P03-CONTRACT-4", "P03-EBNF-1", "P03-EXACT-4"), ContractVersions.CURRENT)
        assertEquals(ContractVersions("P04-CONTRACT-1", "P04-EBNF-1", "P04-EXACT-1"), ContractVersions.BOUND)
        assertNotEquals(ContractVersions.CURRENT, ContractVersions.BOUND)
    }

    @Test
    fun namespaceIsExactlyTwentyEightCaseSensitiveSlots() {
        val expected = listOf("Ans", "Mem") + ('A'..'Z').map { it.toString() }
        assertEquals(expected, BindingSlot.entries.map { it.spelling })
        assertEquals(28, ExactBindingSnapshot.CAPACITY)
        for (slot in BindingSlot.entries) assertEquals(slot, BindingSlot.fromSpelling(slot.spelling))
        for (name in listOf("ans", "MEM", "AA", "Ans2", "Mem_1", "", "Ａ")) {
            assertNull(BindingSlot.fromSpelling(name))
        }
    }

    @Test
    fun snapshotPreservesExactValueAndCanonicalOrderWithoutCallerMutation() {
        val input = arrayOf(mem, ans)
        val snapshot = ExactBindingSnapshot.of(*input)
        input[1] = mem
        assertEquals(listOf(ans, mem), snapshot.entries)
        assertEquals(Rational.of(1, 3), snapshot[BindingSlot.ANS]?.value)
        assertEquals(snapshot, ExactBindingSnapshot.of(ans, mem))
        assertEquals(snapshot.hashCode(), ExactBindingSnapshot.of(ans, mem).hashCode())
        assertThrows(UnsupportedOperationException::class.java) {
            (snapshot.entries as MutableList<ExactBinding>).clear()
        }
        assertEquals(2, snapshot.size)
    }

    @Test
    fun zeroAndAbsenceRemainDistinct() {
        val snapshot = ExactBindingSnapshot.of(mem)
        assertEquals(Rational.ZERO, snapshot[BindingSlot.MEM]?.value)
        assertNull(snapshot[BindingSlot.ANS])
        assertEquals(0, ExactBindingSnapshot.EMPTY.size)
        assertNull(ExactBindingSnapshot.EMPTY[BindingSlot.MEM])
    }

    @Test
    fun allSlotsFitAndOversizedOrDuplicateInputIsRejected() {
        val bindings = BindingSlot.entries.map { ExactBinding(it, Rational.ONE, origin) }
        val snapshot = ExactBindingSnapshot.of(*bindings.reversed().toTypedArray())
        assertEquals(28, snapshot.size)
        assertEquals(BindingSlot.entries.toList(), snapshot.entries.map { it.slot })
        rejects { ExactBindingSnapshot.of(ans, ans) }
        rejects { ExactBindingSnapshot.of(*Array(29) { ans }) }
    }

    @Test
    fun wideRationalIsCapturedWithoutTextConversionOrRounding() {
        val numerator = BigInteger.ONE.shiftLeft(8000)
        val denominator = numerator.subtract(BigInteger.ONE)
        val value = Rational.of(numerator, denominator)
        val captured = ExactBindingSnapshot.of(ExactBinding(BindingSlot.ANS, value, origin))[BindingSlot.ANS]
        assertEquals(numerator, captured?.value?.numerator)
        assertEquals(denominator, captured?.value?.denominator)
        assertTrue(value.toString().length > Budget.MAX_INPUT_UNITS)
    }

    @Test
    fun originMatrixRejectsUnsupportedVersionsDispositionsAndScopes() {
        for (kind in BindingOriginKind.entries) {
            for (versions in listOf(ContractVersions.CURRENT, ContractVersions.BOUND)) {
                val expected = if (versions == ContractVersions.CURRENT) VerificationScope.FULL_EXPRESSION
                    else VerificationScope.FULL_EXPRESSION_WITH_BINDINGS
                for (disposition in VerificationDisposition.entries) {
                    for (scope in VerificationScope.entries) {
                        val valid = (disposition == VerificationDisposition.VERIFIED_EXACT && scope == expected) ||
                            (disposition == VerificationDisposition.NOT_CHECKED && scope == VerificationScope.NONE)
                        if (valid) {
                            assertEquals(scope, BindingOrigin(kind, "id_1", versions, disposition, scope).scope)
                        } else {
                            rejects { BindingOrigin(kind, "id_1", versions, disposition, scope) }
                        }
                    }
                }
            }
        }
        rejects { origin.copy(versions = ContractVersions("unknown", "unknown", "unknown")) }
        rejects { origin.copy(versions = ContractVersions.CURRENT.copy(grammar = ContractVersions.BOUND.grammar)) }
    }

    @Test
    fun opaqueOriginIdentityRejectsUnboundedAndNonAsciiInput() {
        for (invalid in listOf("", "x".repeat(65), "a b", "1+2", "a\n", "ع", "a\u202e")) {
            rejects { origin.copy(sourceId = invalid) }
        }
        assertEquals("a".repeat(64), origin.copy(sourceId = "a".repeat(64)).sourceId)
    }

    @Test
    fun checkedBindingScopeRequiresRealStructuralAndPremiseCheckRecords() {
        assertEquals(VerificationScope.FULL_EXPRESSION_WITH_BINDINGS, checked().scope)
        rejects { checked(scope = VerificationScope.FULL_EXPRESSION) }
        rejects { checked(versions = ContractVersions.CURRENT) }
        rejects { checked(listOf(source, canonical)) }
        rejects { checked(listOf(source, premise)) }
        rejects { checked(listOf(source, canonical, premise, premise)) }
        rejects { checked(listOf(source, canonical, premise.copy(passed = false))) }
        rejects { checked(listOf(source, canonical, premise.copy(method = VerificationMethod.STRUCTURAL_CHECK))) }
    }

    @Test
    fun boundExactRequiresNonemptyEvidenceAndMatchingVerificationVersion() {
        val value = ExactValue.Fraction(Rational.of(1, 3))
        assertEquals(evidence, MathResult.Exact(value, boundMetadata()).metadata.bindingEvidence)
        assertEquals(checked().scope, MathResult.Exact(value, boundMetadata(record = checked())).metadata.verification.scope)
        rejects { MathResult.Exact(value, boundMetadata(bindings = null)) }
        rejects { MathResult.Exact(value, boundMetadata(bindings = ExactBindingSnapshot.EMPTY)) }
        rejects { boundMetadata(record = VerificationRecord.NOT_CHECKED) }
        rejects { ResultMetadata(span, Budget(), bindingEvidence = evidence) }
        rejects { ResultMetadata(span, Budget(), verification = unchecked()) }
        rejects { boundMetadata(trace = Trace.Available(emptyList())) }
    }

    @Test
    fun nonValueBoundResultsNeverCarryPremiseEvidence() {
        val reason = Diagnostic(DiagnosticCode.INTERNAL_ERROR)
        assertNull(MathResult.Error(reason, boundMetadata(bindings = null)).metadata.bindingEvidence)
        rejects { MathResult.Error(reason, boundMetadata()) }
        rejects { MathResult.Cancelled(Stage.INPUT, "caller", null, boundMetadata()) }
        rejects {
            MathResult.NoSolution(SolutionEvidence(NumberDomain.REAL, "unsupported state"), boundMetadata(bindings = null))
        }
    }

    @Test
    fun requestProfileCannotSilentlyAcceptOrDropPremises() {
        val literal = ComputationRequest("1")
        assertEquals(ExactRequestProfile.LITERAL, literal.profile)
        assertNull(literal.bindings)
        val bound = ComputationRequest("Ans", profile = ExactRequestProfile.BOUND, bindings = evidence)
        assertEquals(ContractVersions.BOUND, bound.profile.versions)
        assertEquals(evidence, bound.bindings)
        rejects { ComputationRequest("1", bindings = evidence) }
        rejects { ComputationRequest("Ans", profile = ExactRequestProfile.BOUND) }
        assertEquals(ExactBindingSnapshot.EMPTY,
            ComputationRequest("Ans", profile = ExactRequestProfile.BOUND, bindings = ExactBindingSnapshot.EMPTY).bindings)
    }
}
