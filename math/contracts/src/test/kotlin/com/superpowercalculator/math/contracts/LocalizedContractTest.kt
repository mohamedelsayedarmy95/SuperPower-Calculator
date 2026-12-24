package com.superpowercalculator.math.contracts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

/** The two localized profiles and the origin of a premise that was read from saved history. */
class LocalizedContractTest {
    private val span = SourceSpan(0, 3, 1, 1, "request")
    private val savedOrigin = BindingOrigin(
        BindingOriginKind.HISTORICAL_UNTRUSTED, "saved-history", ContractVersions.BOUND_LOCALIZED,
        VerificationDisposition.NOT_CHECKED, VerificationScope.NONE,
    )
    private val evidence = ExactBindingSnapshot.of(ExactBinding(BindingSlot.ANS, Rational.of(1, 3), savedOrigin))
    private val value = ExactValue.Fraction(Rational.of(1, 3))

    private fun rejects(block: () -> Unit) {
        assertThrows(IllegalArgumentException::class.java) { block() }
    }

    private fun unchecked(versions: ContractVersions) =
        VerificationRecord(VerificationDisposition.NOT_CHECKED, VerificationScope.NONE, versions = versions)

    private fun metadata(
        versions: ContractVersions,
        verification: ContractVersions = versions,
        bindings: ExactBindingSnapshot? = null,
    ) = ResultMetadata(span, Budget(), unchecked(verification), versions = versions, bindingEvidence = bindings)

    /** Rejects a localized grammar that is added to, or reuses the identity of, an older profile. */
    @Test
    fun fourProfilesHaveSeparateFixedIdentities() {
        val expected = listOf(
            Triple("LITERAL", ContractVersions("P03-CONTRACT-4", "P03-EBNF-1", "P03-EXACT-4"), false to false),
            Triple("BOUND", ContractVersions("P04-CONTRACT-1", "P04-EBNF-1", "P04-EXACT-1"), true to false),
            Triple("LITERAL_LOCALIZED", ContractVersions("P04-CONTRACT-2", "P04-EBNF-2", "P04-EXACT-2"), false to true),
            Triple("BOUND_LOCALIZED", ContractVersions("P04-CONTRACT-3", "P04-EBNF-3", "P04-EXACT-3"), true to true),
        )
        assertEquals(expected, ExactRequestProfile.entries.map {
            Triple(it.name, it.versions, it.acceptsBindings to it.acceptsArabicIndicDigits)
        })
    }

    /** Rejects a lookup that compares only part of a tuple, or that falls back to a default profile. */
    @Test
    fun onlyACompleteVersionTupleNamesAProfile() {
        for (profile in ExactRequestProfile.entries) {
            assertEquals(profile, ExactRequestProfile.of(profile.versions))
            for (other in ExactRequestProfile.entries.filter { it != profile }) {
                assertNull(ExactRequestProfile.of(profile.versions.copy(contract = other.versions.contract)))
                assertNull(ExactRequestProfile.of(profile.versions.copy(grammar = other.versions.grammar)))
                assertNull(ExactRequestProfile.of(profile.versions.copy(engine = other.versions.engine)))
            }
        }
        assertNull(ExactRequestProfile.of(ContractVersions("unknown", "unknown", "unknown")))
    }

    /** Rejects a localized request that silently drops premises or invents an empty capture. */
    @Test
    fun localizedRequestsKeepTheSameSnapshotRule() {
        assertNull(ComputationRequest("\u0661", profile = ExactRequestProfile.LITERAL_LOCALIZED).bindings)
        assertEquals(
            evidence,
            ComputationRequest("Ans", profile = ExactRequestProfile.BOUND_LOCALIZED, bindings = evidence).bindings,
        )
        rejects { ComputationRequest("\u0661", profile = ExactRequestProfile.LITERAL_LOCALIZED, bindings = evidence) }
        rejects { ComputationRequest("Ans", profile = ExactRequestProfile.BOUND_LOCALIZED) }
    }

    /** Rejects metadata that shows one profile's check beside another profile's result. */
    @Test
    fun localizedResultsCannotBorrowAnotherProfilesCheck() {
        for (result in ExactRequestProfile.entries) {
            for (check in ExactRequestProfile.entries) {
                val bindings = evidence.takeIf { result.acceptsBindings }
                if (result == check) {
                    assertEquals(result.versions, metadata(result.versions, bindings = bindings).verification.versions)
                } else {
                    rejects { metadata(result.versions, check.versions, bindings) }
                }
            }
        }
    }

    /** Rejects a localized bound result that hides its premises, and a literal one that shows some. */
    @Test
    fun onlyLocalizedBoundValuesCarryPremiseEvidence() {
        val versions = ContractVersions.BOUND_LOCALIZED
        assertEquals(evidence, MathResult.Exact(value, metadata(versions, bindings = evidence)).metadata.bindingEvidence)
        rejects { MathResult.Exact(value, metadata(versions)) }
        rejects { MathResult.Exact(value, metadata(versions, bindings = ExactBindingSnapshot.EMPTY)) }
        rejects { MathResult.Error(Diagnostic(DiagnosticCode.INTERNAL_ERROR), metadata(versions, bindings = evidence)) }
        rejects { metadata(ContractVersions.LITERAL_LOCALIZED, bindings = evidence) }
    }

    /** Rejects a localized bound check that never looked at its premises. */
    @Test
    fun localizedBoundCheckNeedsAPremiseCheck() {
        fun structural(operation: Operation) =
            VerificationCheck(VerificationMethod.STRUCTURAL_CHECK, operation, span, true)
        val structure = listOf(structural(Operation.SOURCE_CORRESPONDENCE), structural(Operation.CANONICAL_FORM))
        val premise = VerificationCheck(
            VerificationMethod.INDEPENDENT_REIMPLEMENTATION, Operation.BOUND_OPERAND, span, true,
        )
        fun record(checks: List<VerificationCheck>, scope: VerificationScope) = VerificationRecord(
            VerificationDisposition.VERIFIED_EXACT, scope, checks, versions = ContractVersions.BOUND_LOCALIZED,
        )
        val scope = VerificationScope.FULL_EXPRESSION_WITH_BINDINGS
        assertEquals(scope, record(structure + premise, scope).scope)
        rejects { record(structure, scope) }
        rejects { record(structure + premise, VerificationScope.FULL_EXPRESSION) }
    }

    /** Rejects a saved premise that repeats the file's claim of an earlier check. */
    @Test
    fun savedPremiseOriginNeverClaimsAnEarlierCheck() {
        assertEquals(ContractVersions.BOUND, savedOrigin.copy(versions = ContractVersions.BOUND).versions)
        rejects {
            savedOrigin.copy(
                disposition = VerificationDisposition.VERIFIED_EXACT,
                scope = VerificationScope.FULL_EXPRESSION_WITH_BINDINGS,
            )
        }
        for (literal in listOf(ContractVersions.CURRENT, ContractVersions.LITERAL_LOCALIZED)) {
            rejects { savedOrigin.copy(versions = literal) }
        }
    }
}
