package com.superpowercalculator.app.calculator

import com.superpowercalculator.math.contracts.BindingSlot
import com.superpowercalculator.math.contracts.Budget
import com.superpowercalculator.math.contracts.ExactBindingSnapshot
import com.superpowercalculator.math.contracts.ExactValue
import com.superpowercalculator.math.contracts.MathResult
import com.superpowercalculator.math.contracts.ResultMetadata
import com.superpowercalculator.math.contracts.VerificationDisposition
import com.superpowercalculator.math.contracts.VerificationRecord
import com.superpowercalculator.math.contracts.VerificationRequirement
import java.util.UUID
import com.superpowercalculator.math.contracts.ContractVersions
import com.superpowercalculator.math.contracts.ExactRepresentation
import com.superpowercalculator.math.contracts.Rational
import com.superpowercalculator.math.contracts.VerificationScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Independent expected rational values and actual session/engine routing, no synthetic acceptance. */
class AnsSessionTest {
    private class ManualDispatcher : CalculationDispatcher {
        val pending = ArrayDeque<Runnable>()
        var admit = true
        override fun submit(task: Runnable): Boolean {
            if (!admit) return false
            pending.addLast(task)
            return true
        }
        fun runNext() = pending.removeFirst().run()
        override fun shutdown() = Unit
    }

    private class Harness(engine: CalculatorEngine = RealExactEngineAdapter()) {
        val dispatcher = ManualDispatcher()
        var budget = Budget()
        var permitCalls = 0
        val saved = mutableListOf<CalculationHistoryEntry>()
        private val permit = Any()
        val controller = CalculationSessionController(
            engine = engine,
            dispatcher = dispatcher,
            mainPoster = MainThreadPoster { it.run() },
            budgetProvider = { budget },
            persistencePermit = { permitCalls++; permit },
            onPersistableHistory = { observed, entry, _ ->
                assertTrue(observed === permit)
                saved.add(entry)
            },
        )
        fun edit(expression: String) {
            controller.onClear()
            controller.onInsertText(expression)
        }
        fun calculate() {
            controller.onCalculate()
            dispatcher.runNext()
        }
        fun evaluate(expression: String) {
            edit(expression)
            calculate()
        }
        fun exact(): AcceptedExactResult =
            (controller.currentState.outcome as CalculationOutcome.Exact).result
        fun value(): Rational = exact().engineResult.value.rational
        fun recall(id: Long) {
            controller.onOpenOverlay(ContextualView.HISTORY)
            assertTrue(controller.onRecallHistory(id))
        }
    }

    @Test
    fun internalCapturedAnsCopyPreservesValueSemanticsAndValidatesEveryNewInstance() {
        val h = Harness()
        h.evaluate("1/3")
        h.edit("Ans")
        val original = requireNotNull(h.controller.currentState.capturedAns)
        val equalCopy = original.copy()
        assertFalse(original === equalCopy)
        assertEquals(original, equalCopy)
        assertEquals(original.hashCode(), equalCopy.hashCode())
        assertEquals(Rational.of(1, 3), equalCopy.binding.value)

        // The module-internal copy still invokes the same validated constructor.
        // Kotlin visibility is not a JVM authentication boundary.
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            original.copy(binding = original.binding.copy(slot = BindingSlot.MEM))
        }
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            original.copy(displayText = "")
        }
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            original.copy(displayText = "1".repeat(Budget.MAX_RESULT_UNITS + 1))
        }
        assertEquals(original, h.controller.currentState.capturedAns)
        h.calculate()
        assertEquals(Rational.of(1, 3), h.value())
    }

    @Test
    fun absentAnsIsNotZeroAndTheInsertionActionIsUnavailable() {
        val h = Harness()
        assertFalse(h.controller.currentState.ansAvailable)
        h.controller.onKeypadPress(KeypadKey.ANS)
        assertTrue(h.controller.currentState.draft.isEmpty)
        h.evaluate("Ans+1")
        val failure = h.controller.currentState.outcome as CalculationOutcome.Failure
        assertEquals(MessageKey.SEM_MISSING_BINDING, failure.failure.messageKey)
        assertFalse(h.controller.currentState.ansAvailable)
        assertTrue(h.controller.currentState.historyEntries.isEmpty())
        assertEquals(0, h.permitCalls)
    }

    @Test
    fun typedExactThirdSurvivesClearAndUsesRationalRatherThanDisplayedText() {
        val h = Harness()
        h.evaluate("1/3")
        assertEquals(Rational.of(1, 3), h.value())
        h.controller.onClear()
        h.controller.onKeypadPress(KeypadKey.ANS)
        h.controller.onInsertText("*3")
        assertEquals("Ans*3", h.controller.currentState.draft.text)
        h.calculate()
        assertEquals(Rational.ONE, h.value())
        assertEquals(ContractVersions.BOUND, h.exact().display.checkSummary.versions)
        assertEquals(VerificationScope.FULL_EXPRESSION_WITH_BINDINGS, h.exact().display.checkSummary.scope)
        assertEquals(Rational.of(1, 3), h.controller.currentState.capturedAns?.binding?.value)
        assertEquals(AnnouncementKind.EXACT_CHECKED_WITH_BINDINGS, h.controller.currentState.announcement?.kind)
        assertEquals(1, h.permitCalls)
        assertEquals(1, h.saved.size)
    }

    @Test
    fun repeatedDeliberateCalculationMintsOnceButRepresentationRefreshUsesOriginalPremise() {
        val h = Harness()
        h.evaluate("1")
        h.evaluate("Ans/2")
        assertEquals(Rational.of(1, 2), h.value())
        val firstId = h.controller.currentState.historyEntries.first().id
        val original = h.controller.currentState.capturedAns
        h.controller.onRequestRepresentation(ExactRepresentation.DECIMAL)
        h.dispatcher.runNext()
        assertEquals(Rational.of(1, 2), h.value())
        assertEquals(original, h.controller.currentState.capturedAns)
        assertEquals(firstId, h.controller.currentState.historyEntries.first().id)
        h.calculate()
        assertEquals(Rational.of(1, 4), h.value())
        assertTrue(firstId != h.controller.currentState.historyEntries.first().id)
        assertEquals(Rational.of(1, 2), h.controller.currentState.capturedAns?.binding?.value)
        assertEquals(1, h.permitCalls)
        assertEquals(1, h.saved.size)
    }

    @Test
    fun boundReplayUsesFrozenPremiseAndDoesNotMintAcrossRefreshAndRetry() {
        val h = Harness()
        h.evaluate("3")
        h.evaluate("Ans/2")
        val entry = h.controller.currentState.historyEntries.first()
        h.evaluate("10")
        h.recall(entry.id)
        assertTrue(h.controller.currentState.frozenReplay)
        assertEquals(Rational.of(3), h.controller.currentState.capturedAns?.binding?.value)
        h.controller.onCalculate()
        h.controller.onCancel()
        h.dispatcher.runNext()
        h.controller.onRetry()
        h.dispatcher.runNext()
        assertEquals(Rational.of(3, 2), h.value())
        val replayId = h.controller.currentState.historyEntries.first().id
        h.controller.onRequestRepresentation(ExactRepresentation.DECIMAL)
        h.dispatcher.runNext()
        assertEquals("1.5", h.controller.currentCopyPayload())
        assertEquals(replayId, h.controller.currentState.historyEntries.first().id)
        assertEquals(2, h.permitCalls)
        assertEquals(2, h.saved.size)
        // Neither replay, retry nor format refresh replaced live Ans=10.
        h.calculate()
        assertEquals(Rational.of(5), h.value())
        assertFalse(h.controller.currentState.frozenReplay)
        assertEquals(Rational.of(10), h.controller.currentState.capturedAns?.binding?.value)
    }

    @Test
    fun explicitLiveSwitchAndTextEditDiscardFrozenReplay() {
        val h = Harness()
        h.evaluate("2")
        h.evaluate("Ans+1")
        val id = h.controller.currentState.historyEntries.first().id
        h.evaluate("10")
        h.recall(id)
        h.controller.onUseLiveValues()
        assertFalse(h.controller.currentState.frozenReplay)
        assertEquals(Rational.of(10), h.controller.currentState.capturedAns?.binding?.value)
        h.calculate()
        assertEquals(Rational.of(11), h.value())
        h.recall(id)
        h.controller.onInsertText("+2")
        assertFalse(h.controller.currentState.frozenReplay)
        h.calculate()
        assertEquals(Rational.of(14), h.value())
    }

    @Test
    fun literalHistoryReplayNeverPromotesStoredResultToLiveAns() {
        val h = Harness()
        h.evaluate("2")
        val id = h.controller.currentState.historyEntries.first().id
        h.evaluate("10")
        h.recall(id)
        h.calculate()
        assertEquals(Rational.of(2), h.value())
        h.evaluate("Ans")
        assertEquals(Rational.of(10), h.value())
    }

    @Test
    fun cancelledBoundAttemptAndRetiredHostCannotMintFromLateCompletion() {
        val h = Harness()
        h.evaluate("3")
        h.edit("Ans+1")
        h.controller.onCalculate()
        h.controller.onCancel()
        h.dispatcher.runNext()
        h.edit("Ans+2")
        h.controller.onCalculate()
        h.controller.onHostStoppedOrReplaced()
        h.dispatcher.runNext()
        h.evaluate("Ans")
        assertEquals(Rational.of(3), h.value())
        assertEquals(1, h.permitCalls)
        assertEquals(1, h.saved.size)
    }

    @Test
    fun busyRetryRetainsOriginalCaptureAndAcceptsOnlyOnce() {
        val h = Harness()
        h.evaluate("3")
        h.edit("Ans+1")
        h.dispatcher.admit = false
        h.controller.onCalculate()
        assertTrue(h.controller.currentState.outcome is CalculationOutcome.Busy)
        val captured = h.controller.currentState.capturedAns
        h.dispatcher.admit = true
        h.controller.onRetry()
        h.dispatcher.runNext()
        assertEquals(Rational.of(4), h.value())
        assertEquals(captured, h.controller.currentState.capturedAns)
        h.calculate()
        assertEquals(Rational.of(5), h.value())
    }

    @Test
    fun clearHistoryDuringBoundWorkerDoesNotResurrectThroughRefresh() {
        val h = Harness()
        h.evaluate("3")
        h.edit("Ans/2")
        h.controller.onCalculate()
        h.controller.onOpenOverlay(ContextualView.HISTORY)
        h.controller.onClearHistory()
        h.controller.onCloseOverlay()
        h.dispatcher.runNext()
        assertEquals(Rational.of(3, 2), h.value())
        assertTrue(h.controller.currentState.historyEntries.isEmpty())
        h.controller.onRequestRepresentation(ExactRepresentation.DECIMAL)
        h.dispatcher.runNext()
        assertTrue(h.controller.currentState.historyEntries.isEmpty())
        assertEquals(Rational.of(3, 2), h.value())
        assertEquals(1, h.permitCalls)
        assertEquals(1, h.saved.size)
        h.calculate()
        assertEquals(Rational.of(3, 4), h.value())
        assertEquals(1, h.controller.currentState.historyEntries.size)
    }

    @Test
    fun boundVerificationRefreshDoesNotOverwriteTheOriginalOriginOfLiveAns() {
        val h = Harness()
        h.evaluate("2")
        h.budget = Budget(maxVerificationOperations = 0)
        h.evaluate("Ans+1")
        assertEquals(Rational.of(3), h.value())
        assertFalse(h.exact().display.checkSummary.isChecked)
        h.budget = Budget()
        h.controller.onRequireCheck()
        h.dispatcher.runNext()
        assertTrue(h.exact().display.checkSummary.isChecked)
        h.edit("Ans")
        assertNotNull(h.controller.currentState.capturedAns)
        assertFalse(h.controller.currentState.capturedAns!!.originChecked)
        h.calculate()
        assertEquals(Rational.of(3), h.value())
        assertEquals(1, h.permitCalls)
        assertEquals(1, h.saved.size)
    }

    @Test
    fun failuresAndUnknownNamesNeverReplaceTheLiveSlotOrReachDisk() {
        val h = Harness()
        h.evaluate("7")
        for (expression in listOf("Ans/0", "Ans2", "Mem", "A", "Ans(2)")) {
            h.evaluate(expression)
            assertTrue(h.controller.currentState.outcome is CalculationOutcome.Failure)
        }
        assertEquals(1, h.saved.size)
        assertEquals(1, h.permitCalls)
        h.evaluate("Ans")
        assertEquals(Rational.of(7), h.value())
    }

    @Test
    fun explicitZeroIsPresentAndNegativeAnsRemainsAnAtom() {
        val h = Harness()
        h.evaluate("0")
        assertTrue(h.controller.currentState.ansAvailable)
        h.evaluate("Ans+1")
        assertEquals(Rational.ONE, h.value())
        h.evaluate("-3/2")
        h.evaluate("Ans^2")
        assertEquals(Rational.of(9, 4), h.value())
        h.evaluate("-3/2")
        h.evaluate("-Ans^2")
        assertEquals(Rational.of(-9, 4), h.value())
    }

    @Test
    fun fractionRecoveryOfUnacceptedDeliberateIntentPublishesExactlyOnce() {
        val h = Harness()
        h.evaluate("3/2")
        h.evaluate("Ans/3")
        assertEquals(Rational.of(1, 2), h.value())
        h.controller.onRequestRepresentation(ExactRepresentation.DECIMAL)
        h.dispatcher.runNext()
        assertEquals("0.5", h.controller.currentCopyPayload())
        h.calculate() // new deliberate calculation: (1/2)/3 has no finite decimal
        val failure = h.controller.currentState.outcome as CalculationOutcome.Failure
        assertTrue(RecoveryAction.ShowFraction in failure.failure.recoveryActions)
        h.controller.onRequestRepresentation(ExactRepresentation.FRACTION)
        h.dispatcher.runNext()
        assertEquals(Rational.of(1, 6), h.value())
        h.evaluate("Ans")
        assertEquals(Rational.of(1, 6), h.value())
    }

    @Test
    fun savedHistoryRecallRecalculatesButNeverImportsOrMintsItsValue() {
        val h = Harness()
        h.evaluate("10")
        val stored = StoredHistoryRecord(
            UUID(1, 2), "2+3", Rational.of(99), ExactRepresentation.FRACTION,
            VerificationRequirement.REQUIRED, VerificationDisposition.VERIFIED_EXACT,
            ContractVersions.CURRENT,
        )
        h.controller.onOpenOverlay(ContextualView.HISTORY)
        assertTrue(h.controller.onRecallStoredHistory(stored))
        h.calculate()
        assertEquals(Rational.of(5), h.value())
        assertEquals(Rational.of(5), h.saved.last().value)
        h.evaluate("Ans")
        assertEquals(Rational.of(10), h.value())
    }

    @Test
    fun forgedBoundEvidenceCannotPublishOrReplaceThePreviouslyAcceptedSlot() {
        val real = RealExactEngineAdapter()
        var forge = false
        val h = Harness(CalculatorEngine { request ->
            if (!forge) real.evaluate(request)
            else {
                val premise = requireNotNull(request.bindings?.get(BindingSlot.ANS))
                MathResult.Exact(
                    ExactValue.Fraction(Rational.of(99)),
                    ResultMetadata(
                        null, request.budget,
                        VerificationRecord(VerificationDisposition.NOT_CHECKED,
                            VerificationScope.NONE, versions = ContractVersions.BOUND),
                        versions = ContractVersions.BOUND,
                        bindingEvidence = ExactBindingSnapshot.of(premise.copy(value = Rational.of(8))),
                    ),
                )
            }
        })
        h.evaluate("7")
        forge = true
        h.evaluate("Ans")
        val failure = h.controller.currentState.outcome as CalculationOutcome.Failure
        assertEquals(MessageKey.INTERNAL_ERROR, failure.failure.messageKey)
        assertEquals(1, h.saved.size)
        assertEquals(1, h.permitCalls)
        forge = false
        h.evaluate("Ans")
        assertEquals(Rational.of(7), h.value())
    }

    @Test
    fun clearPendingReplayDisclosesDiscardAndNextDeliberateCalculateUsesLiveValue() {
        val h = Harness()
        h.evaluate("2")
        h.evaluate("Ans+1")
        val id = h.controller.currentState.historyEntries.first().id
        h.evaluate("10")
        h.recall(id)
        h.controller.onOpenOverlay(ContextualView.HISTORY)
        h.controller.onClearHistory()
        h.controller.onCloseOverlay()
        assertTrue(h.controller.currentState.replayDiscarded)
        assertFalse(h.controller.currentState.frozenReplay)
        h.calculate()
        assertEquals(Rational.of(11), h.value())
        assertFalse(h.controller.currentState.replayDiscarded)
    }

    @Test
    fun literalRefreshCannotResurrectClearedRecordOrReadmitPersistence() {
        val h = Harness()
        h.evaluate("3/2")
        h.controller.onOpenOverlay(ContextualView.HISTORY)
        h.controller.onClearHistory()
        h.controller.onCloseOverlay()
        h.controller.onRequestRepresentation(ExactRepresentation.DECIMAL)
        h.dispatcher.runNext()
        assertEquals("1.5", h.controller.currentCopyPayload())
        assertTrue(h.controller.currentState.historyEntries.isEmpty())
        assertEquals(1, h.permitCalls)
        assertEquals(1, h.saved.size)
    }

    @Test
    fun wideExactResultIsReusedWithoutReenteringItsOverLimitDisplayText() {
        val h = Harness()
        val numerator = java.math.BigInteger.ONE.shiftLeft(8000)
        val denominator = numerator.subtract(java.math.BigInteger.ONE)
        h.evaluate("(2^1000)^8/((2^1000)^8-1)")
        assertEquals(Rational.of(numerator, denominator), h.value())
        assertTrue(h.exact().display.canonicalText.length > Budget.MAX_INPUT_UNITS)
        h.evaluate("Ans-1")
        assertEquals(Rational.of(java.math.BigInteger.ONE, denominator), h.value())
        assertEquals(1, h.saved.size)
        assertEquals(1, h.permitCalls)
    }

    @Test
    fun disposalDropsAnsAndFrozenReplayWithoutPersistingBoundResults() {
        val h = Harness()
        h.evaluate("2")
        h.evaluate("Ans+1")
        val id = h.controller.currentState.historyEntries.first().id
        h.recall(id)
        h.controller.dispose()
        assertFalse(h.controller.currentState.ansAvailable)
        assertFalse(h.controller.currentState.frozenReplay)
        assertNull(h.controller.currentState.capturedAns)
        assertTrue(h.controller.currentState.historyEntries.isEmpty())
        assertEquals(1, h.saved.size)
        assertEquals(1, h.permitCalls)
    }
}
