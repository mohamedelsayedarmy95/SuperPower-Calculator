package com.superpowercalculator.math.engine.exact

import com.superpowercalculator.math.contracts.Budget
import com.superpowercalculator.math.contracts.CancellationToken
import com.superpowercalculator.math.contracts.ComputationRequest
import com.superpowercalculator.math.contracts.ExactRepresentation
import com.superpowercalculator.math.contracts.MathResult
import com.superpowercalculator.math.contracts.MonotonicClock
import com.superpowercalculator.math.contracts.ResultState
import com.superpowercalculator.math.contracts.Stage
import com.superpowercalculator.math.contracts.TraceMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CancellationTest {
    /** Reports cancellation from poll number [cancelAt] (1-based) onwards. */
    private class CountingToken(private val cancelAt: Int) : CancellationToken {
        var polls = 0
            private set

        override fun isCancelled(): Boolean = ++polls >= cancelAt
    }

    private fun run(
        token: CancellationToken,
        expression: String = "1/8+2^10*3",
        engine: ExactEngine = ExactEngine(),
        budget: Budget = Budget(),
    ): MathResult = engine.evaluate(
        ComputationRequest(
            expression,
            budget = budget,
            trace = TraceMode.REQUIRED,
            representation = ExactRepresentation.DECIMAL,
            cancellation = token,
        ),
    )

    private fun cancelled(result: MathResult) =
        result as? MathResult.Cancelled ?: throw AssertionError("expected CANCELLED, got ${describe(result)}")

    @Test
    fun alreadyCancelledRequestDoesNoWork() {
        assertEquals(Stage.INPUT, cancelled(run(CancellationToken { true })).stage)
    }

    @Test
    fun cancellationDuringVerificationIsReportedThere() {
        var requested = false
        val engine = ExactEngine(
            { input, context ->
                requested = true
                IndependentVerifier.verify(input, context)
            },
            MonotonicClock.SYSTEM,
        )

        val result = cancelled(run(CancellationToken { requested }, engine = engine))

        assertEquals(Stage.VERIFICATION, result.stage)
    }

    @Test
    fun cancellingAtAnyPollNeverYieldsAValue() {
        val probe = CountingToken(Int.MAX_VALUE)
        exact(run(probe))
        val stages = mutableSetOf<Stage>()

        for (poll in 1..probe.polls) {
            val result = cancelled(run(CountingToken(poll)))
            stages.add(result.stage)
        }

        val expected = setOf(
            Stage.INPUT, Stage.LEXING, Stage.PARSING, Stage.EVALUATION,
            Stage.VERIFICATION, Stage.FORMATTING, Stage.TRACE, Stage.COMPLETION,
        )
        assertTrue("stages seen: $stages", stages.containsAll(expected))
    }

    @Test
    fun cancellationWinsOverAnExpiredDeadline() {
        val result = run(CancellationToken { true }, budget = Budget(deadlineMillis = 0))

        assertEquals(ResultState.CANCELLED, result.state)
    }

    @Test
    fun cancellationWinsOverAnotherErrorFoundAtTheSameTime() {
        val result = run(CountingToken(2), expression = "1/0")

        assertEquals(ResultState.CANCELLED, result.state)
    }

    @Test
    fun sourceAndRequestTimeAreReportedWhenTheTokenHasThem() {
        val token = object : CancellationToken {
            override fun isCancelled() = true
            override val source = "user-interface"
            override val requestedAtEpochMillis = 1_700_000_000_000L
        }

        val result = cancelled(run(token))

        assertEquals("user-interface", result.source)
        assertEquals(1_700_000_000_000L, result.requestedAtEpochMillis)
    }
}
