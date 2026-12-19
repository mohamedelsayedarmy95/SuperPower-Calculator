package com.superpowercalculator.math.engine.exact

import com.superpowercalculator.math.contracts.Budget
import com.superpowercalculator.math.contracts.DiagnosticCode
import com.superpowercalculator.math.contracts.ResultState
import com.superpowercalculator.math.contracts.VerificationDisposition
import com.superpowercalculator.math.contracts.VerificationRequirement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

/** The verifier's own allowances. Running out is "not checked", never "wrong". */
class VerifierBudgetTest {
    private fun assertUncheckable(expression: String, budget: Budget) {
        val optional = exact(evaluate(expression, budget))
        assertEquals(VerificationDisposition.NOT_CHECKED, optional.metadata.verification.disposition)
        assertEquals(DiagnosticCode.VERIFY_UNAVAILABLE, optional.diagnostics.single().code)

        val required = evaluate(expression, budget, VerificationRequirement.REQUIRED)
        assertState(ResultState.INCONCLUSIVE, DiagnosticCode.VERIFY_UNAVAILABLE, required)
    }

    @Test
    fun defaultsAreFiniteAndCannotBeRaised() {
        assertEquals(100_000, Budget().maxVerificationIterations)
        assertEquals(24_578, Budget().maxVerificationBits)
        assertThrows(IllegalArgumentException::class.java) { Budget(maxVerificationIterations = 100_001) }
        assertThrows(IllegalArgumentException::class.java) { Budget(maxVerificationBits = 24_579) }
    }

    @Test
    fun exhaustedIterationsLeaveTheResultUnchecked() =
        assertUncheckable("1+2+3", Budget(maxVerificationIterations = 3))

    /** "1+2" needs eleven integer operations; counting one per check would need only four. */
    @Test
    fun everyIntegerOperationOfTheVerifierIsCounted() {
        assertUncheckable("1+2", Budget(maxVerificationOperations = 10))
        val enough = exact(evaluate("1+2", Budget(maxVerificationOperations = 11), VerificationRequirement.REQUIRED))
        assertEquals(VerificationDisposition.VERIFIED_EXACT, enough.metadata.verification.disposition)
    }

    private fun assertNeedsExactly(operations: Int, expression: String) {
        assertUncheckable(expression, Budget(maxVerificationOperations = operations - 1))
        val budget = Budget(maxVerificationOperations = operations)
        val record = exact(evaluate(expression, budget, VerificationRequirement.REQUIRED)).metadata.verification
        assertEquals(VerificationDisposition.VERIFIED_EXACT, record.disposition)
    }

    /** A multiply and an add for each digit after the first, then two cross products and a gcd. */
    @Test
    fun readingAMultiDigitLiteralIsCounted() = assertNeedsExactly(7, "123")

    /** As above for three digits, plus the power of ten under the decimal point. */
    @Test
    fun readingADecimalLiteralIsCounted() = assertNeedsExactly(8, "12.5")

    /** Many short literals can now use up the unchanged allowance: unchecked, and still right. */
    @Test
    fun theProductionAllowanceEndsBetween1000And1001TwoDigitLiterals() {
        fun sum(terms: Int) = List(terms) { "11" }.joinToString("+")

        val within = exact(evaluate(sum(1000), verification = VerificationRequirement.REQUIRED))
        assertEquals("11000", within.value.text)
        assertEquals(VerificationDisposition.VERIFIED_EXACT, within.metadata.verification.disposition)

        assertUncheckable(sum(1001), Budget())
        assertEquals("11011", exact(evaluate(sum(1001))).value.text)
    }

    @Test
    fun anIntegerAboveTheVerificationCapIsNotBuilt() =
        assertUncheckable("255*255", Budget(maxVerificationBits = 8))

    @Test
    fun theLargestLegalExpressionsStayWithinTheProductionCounters() {
        for (expression in listOf(List(1024) { "1" }.joinToString("+"), "-".repeat(2047) + "1")) {
            val record = exact(evaluate(expression, verification = VerificationRequirement.REQUIRED))
                .metadata.verification
            assertEquals(VerificationDisposition.VERIFIED_EXACT, record.disposition)
        }
    }

    @Test
    fun verifierWorkDoesNotSpendTheEvaluatorsOperations() {
        val record = exact(evaluate("1+1+1+1", Budget(maxOperations = 3), VerificationRequirement.REQUIRED))
            .metadata.verification

        assertEquals(VerificationDisposition.VERIFIED_EXACT, record.disposition)
    }
}
