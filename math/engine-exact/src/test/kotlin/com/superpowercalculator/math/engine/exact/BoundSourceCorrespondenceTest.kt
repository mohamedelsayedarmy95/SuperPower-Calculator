package com.superpowercalculator.math.engine.exact

import com.superpowercalculator.math.contracts.*
import com.superpowercalculator.math.parser.Expr
import com.superpowercalculator.math.parser.ExpressionParser
import com.superpowercalculator.math.parser.ParseOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BoundSourceCorrespondenceTest {
    private val origin = BindingOrigin(BindingOriginKind.ACCEPTED_RESULT, "prior-1", ContractVersions.CURRENT,
        VerificationDisposition.NOT_CHECKED, VerificationScope.NONE)
    private val bindings = ExactBindingSnapshot.of(
        ExactBinding(BindingSlot.ANS, Rational.of(7), origin),
        ExactBinding(BindingSlot.MEM, Rational.of(7), origin),
    )
    private fun context() = InvocationContext(Budget(), CancellationToken.NEVER, MonotonicClock.SYSTEM)

    private fun reference(slot: BindingSlot, raw: String, span: SourceSpan, groups: List<SourceSpan> = emptyList()): Expr {
        val constructor = Expr.BindingReference::class.java.declaredConstructors.single { it.parameterCount == 5 }
        return constructor.newInstance(0, slot, raw, span, groups) as Expr
    }

    private fun verify(source: String, root: Expr, values: Array<Rational?> = arrayOf(Rational.of(7))): VerificationOutcome =
        IndependentVerifier.verify(VerificationInput(source, root, values, values[root.index]!!, bindings, "bound-1"), context())

    private fun sourceMismatch(source: String, root: Expr) {
        val outcome = verify(source, root)
        assertTrue(outcome is VerificationOutcome.Mismatch)
        assertEquals(Operation.SOURCE_CORRESPONDENCE, outcome.checks.single { !it.passed }.operation)
    }

    @Test
    fun forgedSlotWithSameNumericValueStillFailsSourceCorrespondence() {
        sourceMismatch("Ans", reference(BindingSlot.MEM, "Ans", SourceSpan(0, 3, 1, 1, "bound-1")))
    }

    @Test
    fun forgedRawSpellingAndMaximalTokenSuffixAreDetected() {
        sourceMismatch("Ans", reference(BindingSlot.ANS, "Mem", SourceSpan(0, 3, 1, 1, "bound-1")))
        sourceMismatch("Ans2", reference(BindingSlot.ANS, "Ans", SourceSpan(0, 3, 1, 1, "bound-1")))
        sourceMismatch("Ans_A", reference(BindingSlot.ANS, "Ans", SourceSpan(0, 3, 1, 1, "bound-1")))
    }

    @Test
    fun wrongSourceIdLineColumnAndGroupingAreRejected() {
        sourceMismatch("Ans", reference(BindingSlot.ANS, "Ans", SourceSpan(0, 3, 1, 1, "other")))
        sourceMismatch("\r\nAns", reference(BindingSlot.ANS, "Ans", SourceSpan(2, 5, 1, 3, "bound-1")))
        sourceMismatch(" Ans", reference(BindingSlot.ANS, "Ans", SourceSpan(1, 4, 1, 1, "bound-1")))
        sourceMismatch("(Ans)", reference(BindingSlot.ANS, "Ans", SourceSpan(1, 4, 1, 2, "bound-1")))
        sourceMismatch("(Ans)", reference(BindingSlot.ANS, "Ans", SourceSpan(1, 4, 1, 2, "bound-1"),
            listOf(SourceSpan(0, 5, 2, 1, "bound-1"))))
    }

    @Test
    fun wrongLeafWithCorrectSourceAndConsistentDownstreamEquationsFailsPremiseCheck() {
        val root = (ExpressionParser().parse("Ans+1", "bound-1", context(), ExactRequestProfile.BOUND) as ParseOutcome.Parsed).root
        val outcome = verify("Ans+1", root, arrayOf(Rational.of(9), Rational.ONE, Rational.of(10)))
        assertTrue(outcome is VerificationOutcome.Mismatch)
        assertEquals(Operation.BOUND_OPERAND, outcome.checks.single { !it.passed }.operation)
    }

    @Test
    fun actualGroupedMultilineSourceAndMatchingCapturedPremisesPass() {
        val source = " (\r\nAns)+Mem"
        val root = (ExpressionParser().parse(source, "bound-1", context(), ExactRequestProfile.BOUND) as ParseOutcome.Parsed).root
        val outcome = verify(source, root, arrayOf(Rational.of(7), Rational.of(7), Rational.of(14)))
        assertTrue(outcome is VerificationOutcome.Passed)
        assertEquals(5, outcome.checks.size)
    }
}
