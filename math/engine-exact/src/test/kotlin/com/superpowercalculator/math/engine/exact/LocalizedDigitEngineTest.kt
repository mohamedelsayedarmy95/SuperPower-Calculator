package com.superpowercalculator.math.engine.exact

import com.superpowercalculator.math.contracts.BindingOrigin
import com.superpowercalculator.math.contracts.BindingOriginKind
import com.superpowercalculator.math.contracts.BindingSlot
import com.superpowercalculator.math.contracts.Budget
import com.superpowercalculator.math.contracts.CancellationToken
import com.superpowercalculator.math.contracts.ComputationRequest
import com.superpowercalculator.math.contracts.ContractVersions
import com.superpowercalculator.math.contracts.DiagnosticCode
import com.superpowercalculator.math.contracts.ExactBinding
import com.superpowercalculator.math.contracts.ExactBindingSnapshot
import com.superpowercalculator.math.contracts.ExactRepresentation
import com.superpowercalculator.math.contracts.ExactRequestProfile
import com.superpowercalculator.math.contracts.InvocationContext
import com.superpowercalculator.math.contracts.MathResult
import com.superpowercalculator.math.contracts.MonotonicClock
import com.superpowercalculator.math.contracts.Operation
import com.superpowercalculator.math.contracts.Rational
import com.superpowercalculator.math.contracts.ResultState
import com.superpowercalculator.math.contracts.SourceSpan
import com.superpowercalculator.math.contracts.VerificationDisposition
import com.superpowercalculator.math.contracts.VerificationRequirement
import com.superpowercalculator.math.contracts.VerificationScope
import com.superpowercalculator.math.parser.Expr
import java.math.BigInteger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Arabic-Indic digits from raw text to checked result, and the disclosure of premises that came
 * from saved history. Expected values are worked out by hand.
 */
class LocalizedDigitEngineTest {
    private val savedPremise = "At least one premise was read from saved history, and its origin is unverified."

    private fun binding(slot: BindingSlot, value: Rational, kind: BindingOriginKind = BindingOriginKind.EXPLICIT_STORE_ACTION) =
        ExactBinding(
            slot, value,
            BindingOrigin(
                kind, "earlier-1", ContractVersions.BOUND,
                VerificationDisposition.NOT_CHECKED, VerificationScope.NONE,
            ),
        )

    private fun run(
        expression: String,
        bindings: ExactBindingSnapshot? = null,
        verification: VerificationRequirement = VerificationRequirement.REQUIRED,
        representation: ExactRepresentation = ExactRepresentation.FRACTION,
        budget: Budget = Budget(),
        cancellation: CancellationToken = CancellationToken.NEVER,
    ): MathResult = ExactEngine().evaluate(
        ComputationRequest(
            expression, budget, verification, representation = representation, cancellation = cancellation,
            sourceId = "localized-1", bindings = bindings,
            profile = if (bindings == null) ExactRequestProfile.LITERAL_LOCALIZED else ExactRequestProfile.BOUND_LOCALIZED,
        ),
    )

    /** Rejects a localized result published under CURRENT, or as unchecked, or with rewritten digits. */
    @Test
    fun localizedLiteralIsCheckedUnderItsOwnVersions() {
        val vectors = listOf(
            "\u0661\u0662+3" to Rational.of(15),
            "\u0660.\u0661+0.2" to Rational.of(3, 10),
            "(\u0661\u2212\u0664)\u00D7\u0662\u00F7\u0669" to Rational.of(-2, 3), // (1 - 4) * 2 / 9
            "-\u0662^\u0662" to Rational.of(-4),
            "2^-\u0663" to Rational.of(1, 8),
        )
        for ((expression, expected) in vectors) {
            val result = exact(run(expression))
            assertEquals(expected, result.value.rational)
            assertEquals(ContractVersions.LITERAL_LOCALIZED, result.metadata.versions)
            val check = result.metadata.verification
            assertEquals(VerificationDisposition.VERIFIED_EXACT, check.disposition)
            assertEquals(VerificationScope.FULL_EXPRESSION, check.scope)
            assertEquals(ContractVersions.LITERAL_LOCALIZED, check.versions)
            assertNull(result.metadata.bindingEvidence)
        }
        assertEquals("0.3", exact(run("\u0660.\u0661+0.2", representation = ExactRepresentation.DECIMAL)).value.text)
    }

    /** Rejects a change that lets the P03 profile accept, and so relabel, the new digits. */
    @Test
    fun theOriginalProfileStillRefusesTheDigits() {
        assertState(ResultState.ERROR, DiagnosticCode.LEX_UNSUPPORTED_UNICODE, evaluate("\u0661+1"))
        assertState(ResultState.UNDEFINED, DiagnosticCode.ARITH_DIVISION_BY_ZERO, run("\u0661/\u0660"))
        assertEquals(ContractVersions.LITERAL_LOCALIZED, run("\u0661/\u0660").metadata.versions)
    }

    /** Rejects a bound localized request that loses its premise, its scope or its missing-value error. */
    @Test
    fun localizedBoundExpressionIsCheckedAgainstItsPremises() {
        val bindings = ExactBindingSnapshot.of(binding(BindingSlot.A, Rational.of(1, 3)), binding(BindingSlot.B, Rational.of(9)))
        val result = exact(run("A*\u0663", bindings))
        assertEquals(Rational.ONE, result.value.rational)
        assertEquals(ContractVersions.BOUND_LOCALIZED, result.metadata.versions)
        assertEquals(VerificationScope.FULL_EXPRESSION_WITH_BINDINGS, result.metadata.verification.scope)
        assertEquals(ExactBindingSnapshot.of(binding(BindingSlot.A, Rational.of(1, 3))), result.metadata.bindingEvidence)
        assertState(ResultState.ERROR, DiagnosticCode.SEM_MISSING_BINDING, run("Z+\u0661", bindings))
        assertState(ResultState.UNSUPPORTED, DiagnosticCode.SEM_UNKNOWN_NAME, run("A\u0663", bindings))
    }

    /** Rejects a verifier that trusts the parser's value instead of reading the raw digits itself. */
    @Test
    fun aWrongDigitValueIsCaughtFromTheRawText() {
        for (wrong in listOf(6L, 8L)) {
            val outcome = verify("\u0667", number("\u0667", wrong), wrong)
            assertTrue(outcome is VerificationOutcome.Mismatch)
            assertEquals(Operation.INTEGER_LITERAL, outcome.checks.single { !it.passed }.operation)
        }
        assertTrue(verify("\u0667", number("\u0667", 7L), 7L) is VerificationOutcome.Passed)
    }

    /** Rejects a verifier that takes its digit policy from the tree, or accepts an ASCII copy as the source. */
    @Test
    fun theSourceCheckUsesTheRequestPolicyAndTheRawSpelling() {
        for (outcome in listOf(
            verify("\u0667", number("\u0667", 7L), 7L, localized = false),
            verify("\u0667", number("7", 7L), 7L),
            verify("\u06F7", number("\u06F7", 7L), 7L),
        )) {
            assertTrue(outcome is VerificationOutcome.Mismatch)
            assertEquals(Operation.SOURCE_CORRESPONDENCE, outcome.checks.single { !it.passed }.operation)
        }
    }

    /** Rejects a source check that lets a reference stand for only part of a written name. */
    @Test
    fun aReferenceCannotHideTheDigitWrittenAfterIt() {
        val constructor = Expr.BindingReference::class.java.declaredConstructors.single { it.parameterCount == 5 }
        val forged = constructor.newInstance(
            0, BindingSlot.ANS, "Ans", SourceSpan(0, 3, 1, 1, "localized-1"), emptyList<SourceSpan>(),
        ) as Expr
        val bindings = ExactBindingSnapshot.of(
            binding(BindingSlot.ANS, Rational.of(7), BindingOriginKind.ACCEPTED_RESULT),
        )
        val outcome = verify("Ans\u0662", forged, 7L, bindings = bindings)
        assertTrue(outcome is VerificationOutcome.Mismatch)
        assertEquals(Operation.SOURCE_CORRESPONDENCE, outcome.checks.single { !it.passed }.operation)
        assertTrue(verify("Ans", forged, 7L, bindings = bindings) is VerificationOutcome.Passed)
    }

    /** Rejects a check that is silent about saved premises, or blames an unused one. */
    @Test
    fun aUsedPremiseFromSavedHistoryIsDisclosedWithOrWithoutACheck() {
        val bindings = ExactBindingSnapshot.of(
            binding(BindingSlot.ANS, Rational.of(3), BindingOriginKind.HISTORICAL_UNTRUSTED),
            binding(BindingSlot.MEM, Rational.of(5)),
        )
        val checked = exact(run("Ans/\u0662", bindings)).metadata.verification
        assertEquals(VerificationDisposition.VERIFIED_EXACT, checked.disposition)
        assertTrue(savedPremise in checked.limitations)

        val unchecked = exact(
            run(
                "Ans/2", bindings, VerificationRequirement.OPTIONAL,
                budget = Budget(maxVerificationOperations = 0),
            ),
        ).metadata.verification
        assertEquals(VerificationDisposition.NOT_CHECKED, unchecked.disposition)
        assertTrue(savedPremise in unchecked.limitations)

        assertTrue(savedPremise !in exact(run("Mem/2", bindings)).metadata.verification.limitations)
    }

    /** Rejects digit conversion that ignores cancellation or turns it into a value. */
    @Test
    fun cancellingAtAnyPollOfALocalizedRequestNeverYieldsAValue() {
        fun token(cancelAt: Int, count: IntArray) = CancellationToken { ++count[0] >= cancelAt }
        val polls = IntArray(1)
        exact(run("\u0661\u0662.\u0665*\u0664", cancellation = token(Int.MAX_VALUE, polls)))
        assertTrue(polls[0] > 1)
        for (poll in 1..polls[0]) {
            val result = run("\u0661\u0662.\u0665*\u0664", cancellation = token(poll, IntArray(1)))
            assertEquals("poll $poll", ResultState.CANCELLED, result.state)
            assertEquals(ContractVersions.LITERAL_LOCALIZED, result.metadata.versions)
        }
    }

    /** Rejects a localized literal check that trusts any coordinate supplied by the AST. */
    @Test
    fun localizedLiteralChecksTheEntireRawSpan() {
        val source = "\r\n \u0667"
        val correct = SourceSpan(3, 4, 2, 2, "localized-1")
        assertTrue(verify(source, number("\u0667", 7, correct), 7) is VerificationOutcome.Passed)
        for (span in listOf(
            correct.copy(start = 2),
            correct.copy(end = 5),
            correct.copy(sourceId = "other"),
            correct.copy(line = 1),
            correct.copy(column = 1),
        )) {
            assertSourceMismatch(verify(source, number("\u0667", 7, span), 7))
        }

        // The legacy literal check still accepts correct raw offsets with its historical metadata policy.
        val legacy = correct.copy(sourceId = "other", line = 1, column = 1)
        assertTrue(verify("\r\n 7", number("7", 7, legacy), 7, localized = false) is VerificationOutcome.Passed)
    }

    /** Rejects accepting incorrect grouping metadata around an otherwise valid localized literal. */
    @Test
    fun localizedLiteralChecksGroupingIdentityAndBothBoundaries() {
        val source = "\r\n  (\u0667)"
        val leaf = SourceSpan(5, 6, 2, 4, "localized-1")
        val group = SourceSpan(4, 7, 2, 3, "localized-1")
        assertTrue(verify(source, number("\u0667", 7, leaf, listOf(group)), 7) is VerificationOutcome.Passed)
        for (badGroup in listOf(
            group.copy(sourceId = "other"),
            group.copy(start = 3),
            group.copy(end = 6),
            group.copy(line = 1),
            group.copy(column = 2),
        )) {
            assertSourceMismatch(verify(source, number("\u0667", 7, leaf, listOf(badGroup)), 7))
        }
    }

    /** Rejects using strict source-coordinate verification as permission to read a bound name. */
    @Test
    fun localizedLiteralStillRejectsAWellMappedBoundNameNode() {
        val constructor = Expr.BindingReference::class.java.declaredConstructors.single { it.parameterCount == 5 }
        val reference = constructor.newInstance(
            0, BindingSlot.ANS, "Ans", SourceSpan(0, 3, 1, 1, "localized-1"), emptyList<SourceSpan>(),
        ) as Expr
        assertSourceMismatch(verify("Ans", reference, 7))
        val bound = ExactBindingSnapshot.of(binding(BindingSlot.ANS, Rational.of(7), BindingOriginKind.ACCEPTED_RESULT))
        assertTrue(verify("Ans", reference, 7, bindings = bound) is VerificationOutcome.Passed)
    }

    private fun assertSourceMismatch(outcome: VerificationOutcome) {
        assertTrue(outcome is VerificationOutcome.Mismatch)
        assertEquals(Operation.SOURCE_CORRESPONDENCE, outcome.checks.single { !it.passed }.operation)
    }

    /** A literal node the parser would not build; its constructor is internal to the parser. */
    private fun number(
        raw: String,
        value: Long,
        span: SourceSpan = SourceSpan(0, raw.length, 1, 1, "localized-1"),
        groups: List<SourceSpan> = emptyList(),
    ): Expr {
        val constructor = Expr.IntegerLiteral::class.java.declaredConstructors.single { it.parameterCount == 5 }
        return constructor.newInstance(
            0, raw, BigInteger.valueOf(value), span, groups,
        ) as Expr
    }

    private fun verify(
        source: String,
        root: Expr,
        value: Long,
        localized: Boolean = true,
        bindings: ExactBindingSnapshot? = null,
    ): VerificationOutcome {
        val published = Rational.of(value)
        return IndependentVerifier.verify(
            VerificationInput(source, root, arrayOf(published), published, bindings, "localized-1", localized),
            InvocationContext(Budget(), CancellationToken.NEVER, MonotonicClock.SYSTEM),
        )
    }
}
