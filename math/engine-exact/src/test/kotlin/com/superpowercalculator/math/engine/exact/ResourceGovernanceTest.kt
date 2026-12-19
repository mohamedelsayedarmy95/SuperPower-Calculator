package com.superpowercalculator.math.engine.exact

import com.superpowercalculator.math.contracts.Budget
import com.superpowercalculator.math.contracts.CancellationToken
import com.superpowercalculator.math.contracts.ComputationRequest
import com.superpowercalculator.math.contracts.DiagnosticCode
import com.superpowercalculator.math.contracts.ExactRepresentation
import com.superpowercalculator.math.contracts.LimitKind
import com.superpowercalculator.math.contracts.MathResult
import com.superpowercalculator.math.contracts.Measurement
import com.superpowercalculator.math.contracts.MonotonicClock
import com.superpowercalculator.math.contracts.ResultState
import com.superpowercalculator.math.contracts.Stage
import com.superpowercalculator.math.contracts.TraceMode
import com.superpowercalculator.math.contracts.VerificationDisposition
import com.superpowercalculator.math.contracts.VerificationRequirement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

/** Per-request working space and per-engine admission. */
class ResourceGovernanceTest {
    @Test
    fun workspaceBudgetHasTheRatifiedDefaultAndCannotBeRaised() {
        assertEquals(16_777_216, Budget().maxWorkspaceUnits)
        assertThrows(IllegalArgumentException::class.java) { Budget(maxWorkspaceUnits = 16_777_217) }
    }

    @Test
    fun inputBeyondTheWorkspaceIsRefusedBeforeLexing() {
        val result = evaluate("1+1", Budget(maxWorkspaceUnits = 10))

        val breach = limitOf(result)
        assertEquals(LimitKind.MEMORY, breach.kind)
        assertEquals(Stage.INPUT, breach.stage)
        assertEquals(Measurement.PREDICTED, breach.measurement)
        assertEquals(10L, breach.limit)
        assertEquals(DiagnosticCode.LIMIT_MEMORY, result.diagnostics.single().code)
        assertEquals("BUDGET_MEMORY", DiagnosticCode.LIMIT_MEMORY.contractCategory)
    }

    /**
     * Raises the budget in small steps and records which stage runs out. Both output forms are
     * needed: decimal formatting is the peak of its request, so trace never runs out first there.
     */
    @Test
    fun everyStageThatKeepsSomethingIsChargedToTheSameWorkspace() {
        val stages = mutableSetOf<Stage>()
        for (representation in ExactRepresentation.entries) {
            var units = 0
            while (true) {
                // Low numeric caps keep the operation envelopes small, so that what each stage
                // keeps can be the thing that no longer fits.
                val budget = Budget(maxWorkspaceUnits = units, maxBitLength = 64, maxVerificationBits = 194)
                val expression = "1/8+2^10*3+1+1+1+1+1+1"
                val result = evaluate(expression, budget, trace = TraceMode.REQUIRED, representation = representation)
                if (result is MathResult.Exact) break
                val breach = limitOf(result)
                assertEquals(describe(result), LimitKind.MEMORY, breach.kind)
                stages.add(breach.stage)
                units += 8
                assertTrue("never succeeded", units < 100_000)
            }
        }

        val expected = setOf(
            Stage.INPUT, Stage.LEXING, Stage.PARSING, Stage.EVALUATION,
            Stage.VERIFICATION, Stage.FORMATTING, Stage.TRACE,
        )
        assertTrue("stages seen: $stages", stages.containsAll(expected))
    }

    /** Half the production allowance, so the known witnesses keep a margin. */
    @Test
    fun knownFitWitnessesStayInsideHalfTheDefaultWorkspace() {
        val budget = Budget(maxWorkspaceUnits = Budget.MAX_WORKSPACE_UNITS / 2)
        val expressions = listOf(
            powerOfTwoQuotient("1", 8190),
            "(1/512)^910",
            List(1000) { "1" }.joinToString("+"),
            "(2^1000)^8" + "+1".repeat(400),
            "-".repeat(2047) + "1",
        )

        for (expression in expressions) {
            val result = exact(
                evaluate(expression, budget, VerificationRequirement.REQUIRED, TraceMode.OPTIONAL),
            )
            assertEquals(VerificationDisposition.VERIFIED_EXACT, result.metadata.verification.disposition)
        }
    }

    /** Parks every request inside verification until [release] opens. */
    private class Gate(expected: Int) {
        val entered = CountDownLatch(expected)
        val release = CountDownLatch(1)
        val engine = ExactEngine(
            { input, context ->
                entered.countDown()
                release.await(5, TimeUnit.SECONDS)
                IndependentVerifier.verify(input, context)
            },
            MonotonicClock.SYSTEM,
        )
    }

    private fun inBackground(engine: ExactEngine, expression: String): Pair<Thread, AtomicReference<MathResult>> {
        val result = AtomicReference<MathResult>()
        return Thread { result.set(evaluate(expression, engine = engine)) }.apply { start() } to result
    }

    @Test
    fun aThirdRequestIsRefusedWhileTwoAreRunning() {
        val gate = Gate(expected = 2)
        val first = inBackground(gate.engine, "1+1")
        val second = inBackground(gate.engine, "2+2")
        try {
            assertTrue(gate.entered.await(5, TimeUnit.SECONDS))

            val third = evaluate("3+3", engine = gate.engine)
            val breach = limitOf(third)
            assertEquals(LimitKind.CONCURRENCY, breach.kind)
            assertEquals(2L, breach.limit)
            assertEquals(3L, breach.observed)
            assertEquals(Stage.INPUT, breach.stage)
            assertEquals(DiagnosticCode.LIMIT_CONCURRENCY, third.diagnostics.single().code)
            assertEquals("BUDGET_CONCURRENCY", DiagnosticCode.LIMIT_CONCURRENCY.contractCategory)

            val cancelled = gate.engine.evaluate(ComputationRequest("3+3", cancellation = { true }))
            assertEquals(ResultState.CANCELLED, cancelled.state)

            // The scope of the limit is one engine, not the process.
            assertExact("3+3", "6")
        } finally {
            gate.release.countDown()
        }
        first.first.join(10_000)
        second.first.join(10_000)

        assertEquals("2", exact(first.second.get()).value.text)
        assertEquals("4", exact(second.second.get()).value.text)
        assertEquals("6", exact(evaluate("3+3", engine = gate.engine)).value.text)
    }

    @Test
    fun slotsComeBackAfterFailuresCancellationsAndLimits() {
        val engine = ExactEngine(
            { input, context ->
                check(input.source != "9") { "verifier defect" }
                IndependentVerifier.verify(input, context)
            },
            MonotonicClock.SYSTEM,
        )

        repeat(5) {
            assertEquals(ResultState.ERROR, evaluate("9", engine = engine).state)
            val cancellation = CancellationToken { true }
            assertEquals(ResultState.CANCELLED, engine.evaluate(ComputationRequest("1", cancellation = cancellation)).state)
            assertEquals(ResultState.RESOURCE_LIMIT, evaluate("2^1001", engine = engine).state)
            assertEquals(ResultState.UNDEFINED, evaluate("1/0", engine = engine).state)
        }

        assertEquals("2", exact(evaluate("1+1", engine = engine)).value.text)
    }
}
