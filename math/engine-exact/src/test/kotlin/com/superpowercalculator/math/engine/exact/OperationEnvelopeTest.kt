package com.superpowercalculator.math.engine.exact

import com.superpowercalculator.math.contracts.Budget
import com.superpowercalculator.math.contracts.CancellationToken
import com.superpowercalculator.math.contracts.ExactRepresentation
import com.superpowercalculator.math.contracts.InvocationContext
import com.superpowercalculator.math.contracts.InvocationStopped
import com.superpowercalculator.math.contracts.LimitKind
import com.superpowercalculator.math.contracts.Measurement
import com.superpowercalculator.math.contracts.MonotonicClock
import com.superpowercalculator.math.contracts.Rational
import com.superpowercalculator.math.contracts.SourceSpan
import com.superpowercalculator.math.contracts.Stage
import com.superpowercalculator.math.contracts.StopReason
import com.superpowercalculator.math.contracts.VerificationDisposition
import com.superpowercalculator.math.contracts.VerificationRequirement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

/**
 * The envelope of an operation's values is held before the operation starts, so a request that
 * cannot hold it is refused before the work, not after. Each refusal below is observed through
 * what the refused work would otherwise have reported.
 */
class OperationEnvelopeTest {
    private fun assertRefusedForMemory(stage: Stage, expression: String, budget: Budget) {
        val breach = limitOf(evaluate(expression, budget))

        assertEquals(LimitKind.MEMORY, breach.kind)
        assertEquals(stage, breach.stage)
        assertEquals(Measurement.PREDICTED, breach.measurement)
    }

    @Test
    fun anEvaluationWhoseEnvelopeDoesNotFitNeverRunsTheOperation() {
        val budget = Budget(maxWorkspaceUnits = 20_000)

        assertRefusedForMemory(Stage.EVALUATION, "1/0", budget)
        assertRefusedForMemory(Stage.EVALUATION, "1+1", Budget(maxWorkspaceUnits = 20_000, maxOperations = 0))
    }

    /** Room for the evaluation envelope, not for the wider one the verifier's cap allows. */
    @Test
    fun aVerificationWhoseEnvelopeDoesNotFitNeverRunsItsArithmetic() =
        assertRefusedForMemory(
            Stage.VERIFICATION,
            "1+1",
            Budget(maxWorkspaceUnits = 60_000, maxVerificationOperations = 0),
        )

    private fun renderingBreach(value: Rational, representation: ExactRepresentation, budget: Budget): LimitKind {
        val context = InvocationContext(budget, CancellationToken.NEVER, MonotonicClock.SYSTEM)

        val stopped = assertThrows(InvocationStopped::class.java) {
            Renderer(context).render(value, representation, SourceSpan(0, 3, 1, 1, "expression"))
        }

        return (stopped.reason as StopReason.LimitReached).breach.kind
    }

    /** 1/3 has no finite decimal, which factoring would discover if it ran. */
    @Test
    fun aDecimalIsNotFactoredWithoutItsEnvelope() {
        val kind = renderingBreach(Rational.of(1, 3), ExactRepresentation.DECIMAL, Budget(maxWorkspaceUnits = 100))

        assertEquals(LimitKind.MEMORY, kind)
    }

    /** Counting the digits would discover that the text is too long. */
    @Test
    fun theDigitsOfAFractionAreNotCountedWithoutTheirEnvelope() {
        val budget = Budget(maxWorkspaceUnits = 100, maxResultUnits = 0)

        assertEquals(LimitKind.MEMORY, renderingBreach(Rational.of(1, 3), ExactRepresentation.FRACTION, budget))
    }

    @Test
    fun envelopesFollowTheCapsTheCallerLowered() {
        val budget = Budget(maxBitLength = 64, maxVerificationBits = 194, maxWorkspaceUnits = 20_000)

        val record = exact(evaluate("1/8+2^10*3", budget, VerificationRequirement.REQUIRED)).metadata.verification

        assertEquals(VerificationDisposition.VERIFIED_EXACT, record.disposition)
    }
}
