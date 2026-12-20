package com.superpowercalculator.app.calculator

import com.superpowercalculator.math.contracts.Budget
import com.superpowercalculator.math.contracts.Diagnostic
import com.superpowercalculator.math.contracts.DiagnosticCode
import com.superpowercalculator.math.contracts.ExactRepresentation
import com.superpowercalculator.math.contracts.MathResult
import com.superpowercalculator.math.contracts.ResultMetadata
import com.superpowercalculator.math.contracts.VerificationDisposition
import com.superpowercalculator.math.contracts.VerificationRecord
import com.superpowercalculator.math.contracts.VerificationRequirement
import com.superpowercalculator.math.contracts.VerificationScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

class CalculationSessionTest {
    private class ImmediateDispatcher : CalculationDispatcher {
        val submitted = ArrayList<Runnable>()
        var admit = true
        var shutdownCalled = false

        override fun submit(task: Runnable): Boolean {
            if (!admit) return false
            submitted.add(task)
            task.run()
            return true
        }

        override fun shutdown() {
            shutdownCalled = true
        }
    }

    private class ManualDispatcher : CalculationDispatcher {
        val pending = ArrayDeque<Runnable>()
        var admit = true
        var shutdownCalled = false

        override fun submit(task: Runnable): Boolean {
            if (!admit) return false
            pending.addLast(task)
            return true
        }

        fun runNext() {
            pending.removeFirst().run()
        }

        override fun shutdown() {
            shutdownCalled = true
        }
    }

    private val immediateMain = MainThreadPoster { it.run() }

    @Test
    fun freshSessionStartsEmptyAndEvaluatesFractionThenDecimalAndClearsCleanly() {
        val controller = CalculationSessionController(
            engine = RealExactEngineAdapter(),
            dispatcher = ImmediateDispatcher(),
            mainPoster = immediateMain,
        )

        assertEquals(CalculationOutcome.Empty, controller.currentState.outcome)
        assertFalse(controller.currentState.canCalculate)
        assertFalse(controller.currentState.canClear)
        assertNull(controller.currentCopyPayload())

        controller.onInsertText("0.1+0.2")
        assertEquals(CalculationOutcome.Editing, controller.currentState.outcome)
        assertTrue(controller.currentState.canCalculate)

        controller.onCalculate()
        val exactFraction = controller.currentState.outcome as CalculationOutcome.Exact
        assertEquals("3/10", exactFraction.result.display.canonicalText)
        assertTrue(exactFraction.result.display.checkSummary.isChecked)
        assertEquals("3/10", controller.currentCopyPayload(exactFraction.result.identity))

        // Moving caret alone does not invalidate the accepted result.
        controller.onExternalTextChange("0.1+0.2", 1, 1)
        assertTrue(controller.currentState.outcome is CalculationOutcome.Exact)
        assertEquals("3/10", controller.currentCopyPayload())

        // Explicit Show decimal sends a fresh evaluation and replaces identity.
        controller.onRequestRepresentation(ExactRepresentation.DECIMAL)
        val exactDecimal = controller.currentState.outcome as CalculationOutcome.Exact
        assertEquals("0.3", exactDecimal.result.display.canonicalText)
        assertTrue(exactDecimal.result.identity.requestId > exactFraction.result.identity.requestId)
        assertNull(controller.currentCopyPayload(exactFraction.result.identity))
        assertEquals("0.3", controller.currentCopyPayload(exactDecimal.result.identity))

        controller.onClear()
        assertEquals(CalculationOutcome.Empty, controller.currentState.outcome)
        assertEquals("", controller.currentState.draft.text)
        assertNull(controller.currentCopyPayload())
    }

    @Test
    fun staleCompletionsAfterEditCancelClearFormatAndRotationAreDroppedSilently() {
        val dispatcher = ManualDispatcher()
        val controller = CalculationSessionController(
            engine = RealExactEngineAdapter(),
            dispatcher = dispatcher,
            mainPoster = immediateMain,
        )

        // 1. Stale completion after edit
        controller.onInsertText("2+3")
        controller.onCalculate()
        assertTrue(controller.currentState.outcome is CalculationOutcome.Running)
        // Duplicate Calculate while running does not submit a second job.
        controller.onCalculate()
        assertEquals(1, dispatcher.pending.size)

        controller.onKeypadPress(KeypadKey.PLUS)
        assertEquals(CalculationOutcome.Editing, controller.currentState.outcome)
        dispatcher.runNext() // stale worker finishes
        assertEquals(CalculationOutcome.Editing, controller.currentState.outcome)
        assertNull(controller.currentCopyPayload())

        // 2. Stale completion after explicit Cancel
        controller.onClear()
        controller.onInsertText("4+5")
        controller.onCalculate()
        controller.onCancel()
        val cancelAnnouncementId = controller.currentState.announcement?.id
        assertTrue(controller.currentState.outcome is CalculationOutcome.Cancelled)
        dispatcher.runNext() // tardy completion must not overwrite or duplicate announcement
        assertTrue(controller.currentState.outcome is CalculationOutcome.Cancelled)
        assertEquals(cancelAnnouncementId, controller.currentState.announcement?.id)

        // 3. Stale completion after rotation / host stop
        controller.onRetry()
        assertTrue(controller.currentState.outcome is CalculationOutcome.Running)
        controller.onHostStoppedOrReplaced()
        assertEquals(CalculationOutcome.Editing, controller.currentState.outcome)
        dispatcher.runNext() // old hostEpoch completion drops silently
        assertEquals(CalculationOutcome.Editing, controller.currentState.outcome)

        // 4. Committed result survives rotation while contextual overlay closes
        controller.onCalculate()
        dispatcher.runNext()
        val committed = controller.currentState.outcome as CalculationOutcome.Exact
        controller.onOpenOverlay(ContextualView.CHECK_DETAILS)
        assertEquals(ContextualView.CHECK_DETAILS, controller.currentState.activeOverlay)
        controller.onHostStoppedOrReplaced()
        assertEquals(ContextualView.NONE, controller.currentState.activeOverlay)
        val afterRotate = controller.currentState.outcome as CalculationOutcome.Exact
        assertEquals(committed.result.identity, afterRotate.result.identity)
        assertEquals("9", afterRotate.result.display.canonicalText)
    }

    @Test
    fun verifierBudgetExhaustionSeparatesOptionalUncheckedAndRequiredInconclusive() {
        val tightVerifierBudget = Budget(maxVerificationOperations = 1)
        val controller = CalculationSessionController(
            engine = RealExactEngineAdapter(),
            dispatcher = ImmediateDispatcher(),
            mainPoster = immediateMain,
            budgetProvider = { tightVerifierBudget },
        )

        // "123+456" exceeds 1 verifier operation during literal/add check while exact arithmetic succeeds.
        controller.onInsertText("123+456")
        controller.onCalculate()
        val unchecked = controller.currentState.outcome as CalculationOutcome.Exact
        assertEquals("579", unchecked.result.display.canonicalText)
        assertFalse(unchecked.result.display.checkSummary.isChecked)

        // Explicit Require a check runs REQUIRED and returns INCONCLUSIVE with no value.
        controller.onRequireCheck()
        val inconclusive = controller.currentState.outcome as CalculationOutcome.Failure
        assertEquals(MessageKey.VERIFY_REQUIRED_INCOMPLETE, inconclusive.failure.messageKey)
        assertNull(controller.currentCopyPayload())
        assertTrue(RecoveryAction.RequireCheck in inconclusive.failure.recoveryActions)
        assertTrue(RecoveryAction.CalculateWithOptionalCheck in inconclusive.failure.recoveryActions)

        // Explicit Calculate with an optional check returns the exact unchecked value again.
        controller.onCalculateWithOptionalCheck()
        val optionalAgain = controller.currentState.outcome as CalculationOutcome.Exact
        assertEquals("579", optionalAgain.result.display.canonicalText)
        assertFalse(optionalAgain.result.display.checkSummary.isChecked)
    }

    @Test
    fun verifyMismatchBlocksReevaluationUntilDraftIsEdited() {
        val mismatchEngine = CalculatorEngine { request ->
            MathResult.Error(
                reason = Diagnostic(DiagnosticCode.VERIFY_MISMATCH),
                metadata = ResultMetadata(
                    span = null,
                    budget = request.budget,
                    verification = VerificationRecord(VerificationDisposition.FAILED, VerificationScope.NODE),
                ),
            )
        }
        val controller = CalculationSessionController(
            engine = mismatchEngine,
            dispatcher = ImmediateDispatcher(),
            mainPoster = immediateMain,
        )
        controller.onInsertText("2+2")
        controller.onCalculate()
        val failure = controller.currentState.outcome as CalculationOutcome.Failure
        assertEquals(MessageKey.VERIFY_MISMATCH, failure.failure.messageKey)
        assertFalse(controller.currentState.canCalculate)
        assertNull(controller.currentCopyPayload())

        // Editing clears the mismatch lock and re-enables Calculate.
        controller.onKeypadPress(KeypadKey.PLUS)
        assertEquals(CalculationOutcome.Editing, controller.currentState.outcome)
        assertTrue(controller.currentState.canCalculate)
    }

    @Test
    fun realBoundedExecutorRejectsThirdConcurrentJobAsBusyAndRecoversSlotsWithLatches() {
        val executor = BoundedCalculationExecutor(maxWorkers = 2)
        val worker1Entered = CountDownLatch(1)
        val worker2Entered = CountDownLatch(1)
        val releaseWorkers = CountDownLatch(1)
        val workersFinished = CountDownLatch(2)
        val realEngine = RealExactEngineAdapter()

        val blockingEngine = CalculatorEngine { request ->
            when (request.expression) {
                "HOLD1" -> {
                    worker1Entered.countDown()
                    releaseWorkers.await(5, TimeUnit.SECONDS)
                    workersFinished.countDown()
                    realEngine.evaluate(request)
                }
                "HOLD2" -> {
                    worker2Entered.countDown()
                    releaseWorkers.await(5, TimeUnit.SECONDS)
                    workersFinished.countDown()
                    realEngine.evaluate(request)
                }
                else -> realEngine.evaluate(request)
            }
        }

        val completionLatch = CountDownLatch(1)
        val lastOutcome = AtomicReference<CalculationOutcome>()
        val controller = CalculationSessionController(
            engine = blockingEngine,
            dispatcher = executor,
            mainPoster = MainThreadPoster { action ->
                action.run()
                val outcome = lastOutcome.get()
                if (outcome is CalculationOutcome.Exact) {
                    completionLatch.countDown()
                }
            },
        )
        controller.addListener { state -> lastOutcome.set(state.outcome) }

        // Occupy worker slot 1 deterministically, then cancel (worker still retiring on latch).
        controller.onInsertText("HOLD1")
        controller.onCalculate()
        assertTrue("Worker 1 must enter engine before cancel", worker1Entered.await(5, TimeUnit.SECONDS))
        controller.onCancel()

        // Occupy worker slot 2 deterministically, then cancel (both workers now occupied).
        controller.onClear()
        controller.onInsertText("HOLD2")
        controller.onCalculate()
        assertTrue("Worker 2 must enter engine before cancel", worker2Entered.await(5, TimeUnit.SECONDS))
        controller.onCancel()

        // While both workers are occupied, a 3rd dispatch must immediately refuse as Busy (no queue).
        controller.onClear()
        controller.onInsertText("2+3")
        controller.onCalculate()
        val busy = controller.currentState.outcome
        assertTrue("Expected Busy when both workers occupied, got $busy", busy is CalculationOutcome.Busy)
        assertEquals("2+3", controller.currentState.draft.text)

        // Release both retiring workers and wait deterministically for slots to be free.
        releaseWorkers.countDown()
        assertTrue("Workers should release cleanly", workersFinished.await(5, TimeUnit.SECONDS))

        // Wait deterministically for thread pool to finish retiring before explicit retry.
        val retryDeadlineNanos = System.nanoTime() + TimeUnit.SECONDS.toNanos(5)
        var retriedOutcome: CalculationOutcome = controller.currentState.outcome
        while (retriedOutcome is CalculationOutcome.Busy && System.nanoTime() < retryDeadlineNanos) {
            controller.onRetry()
            retriedOutcome = controller.currentState.outcome
            if (retriedOutcome is CalculationOutcome.Busy) {
                Thread.yield()
            }
        }

        assertTrue("Retry should complete with Exact result", completionLatch.await(5, TimeUnit.SECONDS))
        val exact = controller.currentState.outcome as CalculationOutcome.Exact
        assertEquals("5", exact.result.display.canonicalText)
        assertTrue(exact.result.display.checkSummary.isChecked)

        controller.dispose()
        assertTrue(executor.isShutdown)
    }

    @Test
    fun rejectedLocalEditPreservesDraftAndAcceptedResultSeparately() {
        val controller = CalculationSessionController(
            engine = RealExactEngineAdapter(),
            dispatcher = ImmediateDispatcher(),
            mainPoster = immediateMain,
        )
        controller.onInsertText("1+2")
        controller.onCalculate()
        val accepted = controller.currentState.outcome as CalculationOutcome.Exact
        assertEquals("3", accepted.result.display.canonicalText)

        // Attempt hostile bidi paste -> rejected atomically; prior draft & result stay intact.
        controller.onInsertText("\u202E9")
        assertEquals("1+2", controller.currentState.draft.text)
        assertEquals(EditRejectionReason.DISALLOWED_CONTROL_OR_BIDI, controller.currentState.editorNotice?.reason)
        assertEquals(accepted, controller.currentState.outcome)
    }
}
