package com.superpowercalculator.app.calculator

import com.superpowercalculator.math.contracts.Budget
import com.superpowercalculator.math.contracts.Diagnostic
import com.superpowercalculator.math.contracts.DiagnosticCode
import com.superpowercalculator.math.contracts.ExactRepresentation
import com.superpowercalculator.math.contracts.MathResult
import com.superpowercalculator.math.contracts.ResultMetadata
import com.superpowercalculator.math.contracts.Rational
import com.superpowercalculator.math.contracts.ContractVersions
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

        // The shared Calculate/Enter/IME action keeps REQUIRED on exactly the same draft.
        controller.onCalculate()
        val repeated = controller.currentState.outcome as CalculationOutcome.Failure
        assertEquals(MessageKey.VERIFY_REQUIRED_INCOMPLETE, repeated.failure.messageKey)
        assertEquals(VerificationRequirement.REQUIRED, repeated.failure.verificationRequirement)
        assertNull(controller.currentCopyPayload())

        // Explicit Calculate with an optional check returns the exact unchecked value again.
        controller.onCalculateWithOptionalCheck()
        val optionalAgain = controller.currentState.outcome as CalculationOutcome.Exact
        assertEquals("579", optionalAgain.result.display.canonicalText)
        assertFalse(optionalAgain.result.display.checkSummary.isChecked)
    }

    @Test
    fun mainActionKeepsDecimalAndRequiredThroughBusyCancelAndHostStopUntilTextChanges() {
        val dispatcher = ManualDispatcher()
        val controller = CalculationSessionController(
            engine = RealExactEngineAdapter(),
            dispatcher = dispatcher,
            mainPoster = immediateMain,
            budgetProvider = { Budget(maxVerificationOperations = 1) },
        )
        controller.onInsertText("123/16")
        controller.onCalculate()
        dispatcher.runNext()
        controller.onRequestRepresentation(ExactRepresentation.DECIMAL)
        dispatcher.runNext()
        assertEquals("7.6875", controller.currentCopyPayload())

        dispatcher.admit = false
        controller.onRequireCheck()
        val busy = controller.currentState.outcome as CalculationOutcome.Busy
        assertEquals(ExactRepresentation.DECIMAL, busy.representation)
        assertEquals(VerificationRequirement.REQUIRED, busy.verificationRequirement)

        dispatcher.admit = true
        controller.onCalculate()
        val admitted = controller.currentState.outcome as CalculationOutcome.Running
        assertEquals(ExactRepresentation.DECIMAL, admitted.representation)
        assertEquals(VerificationRequirement.REQUIRED, admitted.verificationRequirement)
        controller.onCalculate()
        assertEquals(1, dispatcher.pending.size)

        controller.onCancel()
        controller.onCalculate()
        val restarted = controller.currentState.outcome as CalculationOutcome.Running
        assertEquals(ExactRepresentation.DECIMAL, restarted.representation)
        assertEquals(VerificationRequirement.REQUIRED, restarted.verificationRequirement)
        dispatcher.runNext() // cancelled request cannot publish over restarted
        assertEquals(restarted, controller.currentState.outcome)

        controller.onHostStoppedOrReplaced()
        controller.onExternalTextChange("123/16", 0, 0)
        controller.onCalculate()
        val rebound = controller.currentState.outcome as CalculationOutcome.Running
        assertEquals(ExactRepresentation.DECIMAL, rebound.representation)
        assertEquals(VerificationRequirement.REQUIRED, rebound.verificationRequirement)
        dispatcher.runNext() // old host's request cannot publish
        assertEquals(rebound, controller.currentState.outcome)
        dispatcher.runNext()
        val failure = controller.currentState.outcome as CalculationOutcome.Failure
        assertEquals(MessageKey.VERIFY_REQUIRED_INCOMPLETE, failure.failure.messageKey)

        controller.onExternalTextChange("124/16", 6, 6)
        controller.onCalculate()
        val edited = controller.currentState.outcome as CalculationOutcome.Running
        assertEquals(ExactRepresentation.FRACTION, edited.representation)
        assertEquals(VerificationRequirement.OPTIONAL, edited.verificationRequirement)
        dispatcher.runNext()
        assertEquals("31/4", controller.currentCopyPayload())
    }

    @Test
    fun obsoleteAccessibilityStatusIsClearedOnDispatchEditClearAndHostStop() {
        val dispatcher = ManualDispatcher()
        val controller = CalculationSessionController(
            engine = RealExactEngineAdapter(),
            dispatcher = dispatcher,
            mainPoster = immediateMain,
        )
        controller.onInsertText("2+2")
        controller.onCalculate()
        dispatcher.runNext()
        val exactEvent = controller.currentState.announcement
        assertNotNull(exactEvent)
        controller.onOpenOverlay(ContextualView.CHECK_DETAILS)
        controller.onCloseOverlay()
        assertEquals(exactEvent, controller.currentState.announcement)

        controller.onCalculate()
        assertNull(controller.currentState.announcement)
        controller.onCancel()
        assertEquals(AnnouncementKind.CANCELLED, controller.currentState.announcement?.kind)
        controller.onExternalTextChange("2+3", 3, 3)
        dispatcher.runNext()
        assertNull(controller.currentState.announcement)

        controller.onCalculate()
        dispatcher.runNext()
        controller.onHostStoppedOrReplaced()
        assertNull(controller.currentState.announcement)
        assertEquals("5", controller.currentCopyPayload())

        controller.onCopyAttemptCompleted(true)
        assertEquals(AnnouncementKind.COPIED, controller.currentState.announcement?.kind)
        controller.onClear()
        assertNull(controller.currentState.announcement)
    }

    @Test
    fun ordinaryCalculatePreservesFailedDecimalIntentAndExplicitFractionRecoveryKeepsRequired() {
        var verifierOperations = 1
        val controller = CalculationSessionController(
            engine = RealExactEngineAdapter(),
            dispatcher = ImmediateDispatcher(),
            mainPoster = immediateMain,
            budgetProvider = { Budget(maxVerificationOperations = verifierOperations) },
        )
        controller.onInsertText("2/3")
        controller.onCalculate()
        val unchecked = controller.currentState.outcome as CalculationOutcome.Exact
        assertFalse(unchecked.result.display.checkSummary.isChecked)
        verifierOperations = Budget().maxVerificationOperations
        controller.onRequireCheck()
        controller.onRequestRepresentation(ExactRepresentation.DECIMAL)
        val decimalFailure = (controller.currentState.outcome as CalculationOutcome.Failure).failure
        assertTrue(RecoveryAction.ShowFraction in decimalFailure.recoveryActions)
        assertEquals(VerificationRequirement.REQUIRED, decimalFailure.verificationRequirement)

        controller.onCalculate()
        val repeated = (controller.currentState.outcome as CalculationOutcome.Failure).failure
        assertEquals(decimalFailure.messageKey, repeated.messageKey)
        assertEquals(ExactRepresentation.DECIMAL, repeated.representation)
        assertEquals(VerificationRequirement.REQUIRED, repeated.verificationRequirement)
        assertNull(controller.currentCopyPayload())

        controller.onRequestRepresentation(ExactRepresentation.FRACTION)
        val recovered = (controller.currentState.outcome as CalculationOutcome.Exact).result
        assertEquals("2/3", recovered.display.canonicalText)
        assertEquals(VerificationRequirement.REQUIRED, recovered.verificationRequirement)
        assertTrue(recovered.display.checkSummary.isChecked)
    }

    @Test
    fun compositionBelongsOnlyToAcceptedInputAndCannotCrossAnExternalEditOrRejection() {
        val controller = CalculationSessionController(
            dispatcher = ImmediateDispatcher(),
            mainPoster = immediateMain,
        )
        val composing = EditorComposition(0, 1)
        val initialEpoch = controller.currentState.editorInputEpoch
        controller.onExternalTextChange("12", 0, 1, initialEpoch, composing)
        assertEquals("12", controller.currentState.draft.text)
        assertEquals(composing, controller.currentState.editorComposition)
        val textRevision = controller.currentState.revision

        // A same-length keypad replacement is still a different buffer.
        controller.onKeypadPress(KeypadKey.NINE)
        val keyed = controller.currentState
        assertEquals("92", keyed.draft.text)
        assertEquals(textRevision + 1L, keyed.revision)
        assertNull(keyed.editorComposition)
        controller.onExternalTextChange("12", 1, 1, initialEpoch, composing)
        assertEquals(keyed, controller.currentState)

        controller.onExternalTextChange("92", 1, 1, keyed.editorInputEpoch, composing)
        assertEquals(composing, controller.currentState.editorComposition)
        assertEquals(keyed.revision, controller.currentState.revision)
        controller.onExternalTextChange("9\u202E", 2, 2, keyed.editorInputEpoch, composing)
        val rejected = controller.currentState
        assertEquals("92", rejected.draft.text)
        assertNull(rejected.editorComposition)
        assertEquals(AnnouncementKind.EDITOR_REJECTED, rejected.announcement?.kind)
        controller.onExternalTextChange("93", 2, 2, keyed.editorInputEpoch, composing)
        assertEquals(rejected, controller.currentState)

        controller.onExternalTextChange("93", 2, 2, rejected.editorInputEpoch, EditorComposition(0, 3))
        assertEquals("93", controller.currentState.draft.text)
        assertNull(controller.currentState.editorComposition)
        assertNull(controller.currentState.announcement)
    }

    @Test
    fun dispatchSettlesAcceptedCompositionBeforeSnapshotAndRetiresInputOnHostAndClear() {
        val dispatcher = ManualDispatcher()
        val controller = CalculationSessionController(
            dispatcher = dispatcher,
            mainPoster = immediateMain,
        )
        val composition = EditorComposition(2, 3)
        val inputEpoch = controller.currentState.editorInputEpoch
        controller.onExternalTextChange("8+2", 3, 3, inputEpoch, composition)
        assertEquals(composition, controller.currentState.editorComposition)

        controller.onCalculate()
        val running = controller.currentState
        assertNull(running.editorComposition)
        assertNull(running.announcement)
        controller.onExternalTextChange("8+3", 3, 3, inputEpoch, composition)
        assertEquals(running, controller.currentState)
        dispatcher.runNext()
        assertEquals("10", controller.currentCopyPayload())
        val exactEvent = controller.currentState.announcement
        assertNotNull(exactEvent)

        val completionEpoch = controller.currentState.editorInputEpoch
        controller.onExternalTextChange("8+2", 3, 3, completionEpoch, composition)
        controller.onHostStoppedOrReplaced()
        val stopped = controller.currentState
        assertNull(stopped.editorComposition)
        assertNull(stopped.announcement)
        controller.onExternalTextChange("8+3", 3, 3, completionEpoch, composition)
        assertEquals(stopped, controller.currentState)
        assertEquals("10", controller.currentCopyPayload())
        controller.onClear()
        controller.onExternalTextChange("8+4", 3, 3, stopped.editorInputEpoch, composition)
        assertEquals("", controller.currentState.draft.text)
        assertNull(controller.currentState.editorComposition)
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

    @Test
    fun undoRedoRestoresRawTextAndSelectionButNeverRestoresOldResultAuthority() {
        val controller = CalculationSessionController(
            dispatcher = ImmediateDispatcher(),
            mainPoster = immediateMain,
        )
        assertFalse(controller.currentState.canUndo)
        assertFalse(controller.currentState.canRedo)
        controller.onInsertText("2+3")
        controller.onCalculate()
        assertEquals("5", controller.currentCopyPayload())
        controller.onExternalTextChange("2+3", 2, 3)
        controller.onKeypadPress(KeypadKey.FOUR)
        assertEquals("2+4", controller.currentState.draft.text)
        val editedRevision = controller.currentState.revision
        controller.onUndo()
        assertEquals(ExpressionDraft("2+3", 2, 3), controller.currentState.draft)
        assertEquals(editedRevision + 1, controller.currentState.revision)
        assertEquals(CalculationOutcome.Editing, controller.currentState.outcome)
        assertNull(controller.currentCopyPayload())
        assertTrue(controller.currentState.canRedo)
        controller.onRedo()
        assertEquals(ExpressionDraft("2+4", 3, 3), controller.currentState.draft)
        assertFalse(controller.currentState.canRedo)
        controller.onCalculate()
        assertEquals("6", controller.currentCopyPayload())
    }

    @Test
    fun clearIsUndoableAndNewTextBranchesDiscardRedoButSelectionAndRejectionDoNot() {
        val controller = CalculationSessionController(
            dispatcher = ImmediateDispatcher(),
            mainPoster = immediateMain,
        )
        controller.onInsertText("12")
        controller.onInsertText("3")
        controller.onClear()
        assertEquals(CalculationOutcome.Empty, controller.currentState.outcome)
        controller.onUndo()
        assertEquals("123", controller.currentState.draft.text)
        controller.onExternalTextChange("123", 0, 0)
        controller.onExternalTextChange("123\u202E", 4, 4)
        assertTrue(controller.currentState.canRedo)
        controller.onRedo()
        assertEquals("", controller.currentState.draft.text)
        controller.onUndo()
        controller.onInsertText("4")
        assertEquals("4123", controller.currentState.draft.text)
        assertFalse(controller.currentState.canRedo)
        val unchanged = controller.currentState
        controller.onRedo()
        assertEquals(unchanged, controller.currentState)
    }

    @Test
    fun undoAndRedoRetireRunningWorkAndOldImeBinding() {
        val dispatcher = ManualDispatcher()
        val controller = CalculationSessionController(dispatcher = dispatcher, mainPoster = immediateMain)
        controller.onInsertText("1")
        controller.onInsertText("+2")
        controller.onCalculate()
        val runningEpoch = controller.currentState.editorInputEpoch
        controller.onUndo()
        val undone = controller.currentState
        assertEquals("1", undone.draft.text)
        assertNull(undone.editorComposition)
        controller.onExternalTextChange("1+2", 3, 3, runningEpoch, EditorComposition(0, 1))
        dispatcher.runNext()
        assertEquals(undone, controller.currentState)
        assertNull(controller.currentCopyPayload())
        controller.onCalculate()
        controller.onRedo()
        val redone = controller.currentState
        dispatcher.runNext()
        assertEquals(redone, controller.currentState)
        assertEquals("1+2", redone.draft.text)
        assertNull(controller.currentCopyPayload())
        controller.onCalculate()
        dispatcher.runNext()
        assertEquals("3", controller.currentCopyPayload())
    }

    @Test
    fun boundedJournalEvictsOldestAndSurvivesHostChangeOnlyWithinSession() {
        val controller = CalculationSessionController(
            dispatcher = ImmediateDispatcher(),
            mainPoster = immediateMain,
        )
        repeat(80) { controller.onInsertText("1") }
        controller.onHostStoppedOrReplaced()
        repeat(64) { controller.onUndo() }
        assertEquals("1".repeat(16), controller.currentState.draft.text)
        assertFalse(controller.currentState.canUndo)
        repeat(64) { controller.onRedo() }
        assertEquals("1".repeat(80), controller.currentState.draft.text)
        assertFalse(controller.currentState.canRedo)
        val newSession = CalculationSessionController(dispatcher = ImmediateDispatcher(), mainPoster = immediateMain)
        assertFalse(newSession.currentState.canUndo)
        assertFalse(newSession.currentState.canRedo)
        assertEquals("", newSession.currentState.draft.text)
    }

    @Test
    fun historyKeepsTypedValueAndRefreshesRepresentationWithoutDuplicatingCalculation() {
        val controller = CalculationSessionController(
            dispatcher = ImmediateDispatcher(), mainPoster = immediateMain,
        )
        controller.onInsertText("0.1+0.2")
        controller.onCalculate()
        val initial = controller.currentState.historyEntries.single()
        assertEquals("0.1+0.2", initial.rawExpression)
        assertEquals(Rational.of(3, 10), initial.value)
        assertEquals("3/10", initial.displayText)
        assertEquals(ContractVersions.CURRENT, initial.versions)
        assertEquals(VerificationDisposition.VERIFIED_EXACT, initial.historicalVerification)
        controller.onRequestRepresentation(ExactRepresentation.DECIMAL)
        val refreshed = controller.currentState.historyEntries.single()
        assertEquals(initial.id, refreshed.id)
        assertTrue(refreshed.latestIdentity.requestId > initial.latestIdentity.requestId)
        assertEquals("0.3", refreshed.displayText)
        assertEquals(initial.value, refreshed.value)
        assertEquals(ExactRepresentation.DECIMAL, refreshed.representation)
        controller.onCalculate()
        assertEquals(2, controller.currentState.historyEntries.size)
        assertTrue(controller.currentState.historyEntries.first().id != initial.id)
    }

    @Test
    fun historyExcludesFailedCancelledAndStaleEvaluations() {
        val dispatcher = ManualDispatcher()
        val controller = CalculationSessionController(dispatcher = dispatcher, mainPoster = immediateMain)
        controller.onInsertText("2+2")
        controller.onCalculate()
        controller.onClear()
        dispatcher.runNext()
        assertTrue(controller.currentState.historyEntries.isEmpty())
        controller.onInsertText("1/0")
        controller.onCalculate()
        dispatcher.runNext()
        assertTrue(controller.currentState.historyEntries.isEmpty())
        controller.onClear()
        controller.onInsertText("2+3")
        controller.onCalculate()
        controller.onCancel()
        dispatcher.runNext()
        assertTrue(controller.currentState.historyEntries.isEmpty())
        controller.onCalculate()
        dispatcher.runNext()
        assertEquals(Rational.of(5), controller.currentState.historyEntries.single().value)
    }

    @Test
    fun historyRecallOfIdenticalTextRetiresAuthorityAndPreservesRequestOptions() {
        var operations = 1
        val controller = CalculationSessionController(
            dispatcher = ImmediateDispatcher(),
            mainPoster = immediateMain,
            budgetProvider = { Budget(maxVerificationOperations = operations) },
        )
        controller.onInsertText("123/16")
        controller.onCalculate()
        controller.onRequestRepresentation(ExactRepresentation.DECIMAL)
        operations = Budget().maxVerificationOperations
        controller.onRequireCheck()
        val entry = controller.currentState.historyEntries.single()
        assertEquals(VerificationRequirement.REQUIRED, entry.verificationRequirement)
        assertEquals(ExactRepresentation.DECIMAL, entry.representation)
        val oldRevision = controller.currentState.revision
        controller.onOpenOverlay(ContextualView.HISTORY)
        controller.onRecallHistory(entry.id)
        assertEquals(oldRevision + 1L, controller.currentState.revision)
        assertEquals("123/16", controller.currentState.draft.text)
        assertEquals(CalculationOutcome.Editing, controller.currentState.outcome)
        assertEquals(ContextualView.NONE, controller.currentState.activeOverlay)
        assertNull(controller.currentCopyPayload())
        operations = 1
        controller.onCalculate()
        val failure = (controller.currentState.outcome as CalculationOutcome.Failure).failure
        assertEquals(VerificationRequirement.REQUIRED, failure.verificationRequirement)
        assertEquals(ExactRepresentation.DECIMAL, failure.representation)
        assertEquals(MessageKey.VERIFY_REQUIRED_INCOMPLETE, failure.messageKey)
        assertEquals(listOf(entry), controller.currentState.historyEntries)
    }

    @Test
    fun clearHistorySuppressesPendingAdmissionWithoutErasingDraftOrResult() {
        val dispatcher = ManualDispatcher()
        val controller = CalculationSessionController(dispatcher = dispatcher, mainPoster = immediateMain)
        controller.onInsertText("2+2")
        controller.onCalculate()
        dispatcher.runNext()
        val oldId = controller.currentState.historyEntries.single().id
        controller.onCalculate()
        controller.onOpenOverlay(ContextualView.HISTORY)
        controller.onClearHistory()
        controller.onRecallHistory(oldId)
        assertTrue(controller.currentState.isRunning)
        dispatcher.runNext()
        assertEquals("4", controller.currentCopyPayload())
        assertTrue(controller.currentState.historyEntries.isEmpty())
        assertEquals("2+2", controller.currentState.draft.text)
        assertTrue(controller.currentState.canUndo)
        controller.onCloseOverlay()
        controller.onCalculate()
        dispatcher.runNext()
        assertEquals(1, controller.currentState.historyEntries.size)
    }

    @Test
    fun historyCapRetainsNewestRecordsAndPublishedSnapshotsCannotBeMutated() {
        val controller = CalculationSessionController(
            dispatcher = ImmediateDispatcher(), mainPoster = immediateMain,
        )
        controller.onInsertText("1+1")
        controller.onCalculate()
        val first = controller.currentState.historyEntries.single()
        repeat(100) { controller.onCalculate() }
        val snapshot = controller.currentState.historyEntries
        assertEquals(100, snapshot.size)
        assertFalse(snapshot.any { it.id == first.id })
        assertEquals((101L downTo 2L).toList(), snapshot.map { it.id })
        org.junit.Assert.assertThrows(UnsupportedOperationException::class.java) {
            (snapshot as MutableList<CalculationHistoryEntry>).clear()
        }
        controller.onHostStoppedOrReplaced()
        assertEquals(snapshot, controller.currentState.historyEntries)
        val fresh = CalculationSessionController(dispatcher = ImmediateDispatcher(), mainPoster = immediateMain)
        assertTrue(fresh.currentState.historyEntries.isEmpty())
        controller.dispose()
        assertTrue(controller.currentState.historyEntries.isEmpty())
    }

    @Test
    fun historyPreviewNeverSplitsSurrogateAndLabelsTruncationWithEllipsis() {
        assertEquals("12", historyPreview("12", 2))
        assertEquals("1…", historyPreview("1\uD83D\uDE00" + "2", 2))
        assertEquals("123…", historyPreview("1234", 3))
    }

    @Test
    fun historyRecallReportsAcceptanceOnlyForAnExistingEntryInTheHistoryView() {
        val controller = CalculationSessionController(
            dispatcher = ImmediateDispatcher(), mainPoster = immediateMain,
        )
        controller.onInsertText("7+3")
        controller.onCalculate()
        val id = controller.currentState.historyEntries.single().id
        val before = controller.currentState
        assertFalse(controller.onRecallHistory(id))
        assertEquals(before, controller.currentState)
        controller.onOpenOverlay(ContextualView.HISTORY)
        val open = controller.currentState
        assertFalse(controller.onRecallHistory(Long.MIN_VALUE))
        assertEquals(open, controller.currentState)
        assertTrue(controller.onRecallHistory(id))
        assertEquals(ContextualView.NONE, controller.currentState.activeOverlay)
        assertNull(controller.currentCopyPayload())
        assertEquals("7+3", controller.currentState.draft.text)
    }
}
