package com.superpowercalculator.app.calculator

import com.superpowercalculator.math.contracts.BindingOriginKind
import com.superpowercalculator.math.contracts.BindingSlot
import com.superpowercalculator.math.contracts.ContractVersions
import com.superpowercalculator.math.contracts.ExactRepresentation
import com.superpowercalculator.math.contracts.Rational
import com.superpowercalculator.math.contracts.VerificationDisposition
import com.superpowercalculator.math.contracts.VerificationRequirement
import com.superpowercalculator.math.contracts.VerificationScope
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Editing and replaying past calculations through the real controller, adapter and engine. Values
 * are worked out by hand; Arabic-Indic digits are written as escapes.
 */
class HistoryReuseSessionTest {
    private class ManualDispatcher : CalculationDispatcher {
        val pending = ArrayDeque<Runnable>()
        override fun submit(task: Runnable): Boolean {
            pending.addLast(task)
            return true
        }
        fun runNext() = pending.removeFirst().run()
        override fun shutdown() = Unit
    }

    private class Harness {
        val dispatcher = ManualDispatcher()
        val literalPermit = Any()
        val extendedPermit = Any()
        var literalPermitCalls = 0
        var extendedPermitCalls = 0
        val saved = mutableListOf<Pair<Any, CalculationHistoryEntry>>()
        val controller = CalculationSessionController(
            dispatcher = dispatcher,
            mainPoster = MainThreadPoster { it.run() },
            persistencePermit = { literalPermitCalls++; literalPermit },
            onPersistableHistory = { permit, entry, _ -> saved.add(permit to entry) },
            extendedPersistencePermit = { extendedPermitCalls++; extendedPermit },
        )
        val state get() = controller.currentState

        fun edit(expression: String) {
            controller.onClear()
            controller.onInsertText(expression)
        }
        fun calculate() {
            controller.onCalculate()
            dispatcher.runNext()
        }
        fun evaluate(expression: String): CalculationHistoryEntry {
            edit(expression)
            calculate()
            return state.historyEntries.first()
        }
        fun store(slot: BindingSlot, expression: String) {
            evaluate(expression)
            controller.onVariableStore(slot, requireNotNull(state.visibleResultContext))
        }
        /** Opens history first, as the screen does. */
        fun reuse(action: CalculationSessionController.() -> Boolean): Boolean {
            controller.onOpenOverlay(ContextualView.HISTORY)
            return controller.action()
        }
        fun exact(): AcceptedExactResult = (state.outcome as CalculationOutcome.Exact).result
        fun value(): Rational = exact().engineResult.value.rational
        fun failure(): AcceptedFailure = (state.outcome as CalculationOutcome.Failure).failure
        fun liveAns(): Rational? = state.liveValue(BindingSlot.ANS)?.binding?.value
    }

    private fun premise(
        value: Rational,
        slot: BindingSlot = BindingSlot.ANS,
        kind: BindingOriginKind = BindingOriginKind.ACCEPTED_RESULT,
    ) = StoredPremise(slot, value, kind, VerificationDisposition.VERIFIED_EXACT, ContractVersions.CURRENT)

    private fun stored(
        expression: String,
        premises: List<StoredPremise>,
        value: Rational = Rational.of(99),
        representation: ExactRepresentation = ExactRepresentation.FRACTION,
        versions: ContractVersions = ContractVersions.BOUND,
    ) = StoredHistoryRecord(
        UUID(4, 2), expression, value, representation, VerificationRequirement.OPTIONAL,
        VerificationDisposition.VERIFIED_EXACT, versions, premises,
    )

    // Editing a session entry

    /** Rejects an edit that reuses the captured premise, shows the old answer, or changes the entry. */
    @Test
    fun editingANamedCalculationReadsLiveValuesAndLeavesTheEntryAlone() {
        val h = Harness()
        h.evaluate("3")
        val entry = h.evaluate("Ans/2")
        h.evaluate("10")
        assertTrue(h.reuse { onEditHistory(entry.id) })
        assertEquals("Ans/2", h.state.draft.text)
        assertEquals(CalculationOutcome.Editing, h.state.outcome)
        assertFalse(h.state.frozenReplay)
        assertNull(h.controller.currentCopyPayload())
        assertEquals(Rational.of(10), h.state.capturedAns?.binding?.value)
        h.calculate()
        assertEquals(Rational.of(5), h.value())
        assertEquals(4, h.state.historyEntries.size)
        val untouched = h.state.historyEntries.single { it.id == entry.id }
        assertSame(entry, untouched)
        assertEquals(Rational.of(3), untouched.capturedValues.single().binding.value)
        assertEquals(Rational.of(3, 2), untouched.value)
    }

    /** Rejects an edit that captures a frozen intent, which would stop the new answer becoming Ans. */
    @Test
    fun anEditedCalculationIsAnOrdinaryNewCalculation() {
        val h = Harness()
        val entry = h.evaluate("7+1")
        h.evaluate("10")
        assertTrue(h.reuse { onEditHistory(entry.id) })
        h.controller.onInsertText("+2")
        assertEquals("7+1+2", h.state.draft.text)
        h.calculate()
        assertEquals(Rational.of(10), h.value())
        assertTrue(h.reuse { onEditHistory(entry.id) })
        h.calculate()
        assertEquals(Rational.of(8), h.liveAns())
    }

    /** Rejects treating a missing name as zero, or quietly falling back to the captured value. */
    @Test
    fun editingReportsAMissingValueWhileReplayStillHasIt() {
        val h = Harness()
        h.store(BindingSlot.A, "4")
        val entry = h.evaluate("A+1")
        h.controller.onVariableClear(BindingSlot.A)
        assertTrue(h.reuse { onEditHistory(entry.id) })
        h.calculate()
        assertEquals(MessageKey.SEM_MISSING_BINDING, h.failure().messageKey)
        assertTrue(h.reuse { onRecallHistory(entry.id) })
        assertTrue(h.state.frozenReplay)
        h.calculate()
        assertEquals(Rational.of(5), h.value())
    }

    /** Rejects an edit accepted outside the history view or for an entry that is gone. */
    @Test
    fun editReportsAcceptanceOnlyForAnExistingEntryInTheHistoryView() {
        val h = Harness()
        val entry = h.evaluate("7+3")
        val before = h.state
        assertFalse(h.controller.onEditHistory(entry.id))
        assertFalse(h.controller.onEditStoredHistory(stored("Ans", listOf(premise(Rational.ONE)))))
        assertEquals(before, h.state)
        assertFalse(h.reuse { onEditHistory(Long.MIN_VALUE) })
        assertEquals(before.draft, h.state.draft)
        h.controller.onClearHistory()
        assertFalse(h.controller.onEditHistory(entry.id))
        assertEquals("10", h.controller.currentCopyPayload())
    }

    /** Rejects an undo or redo that brings back the frozen premises along with the text. */
    @Test
    fun undoAndRedoRestoreTextButNeverFrozenPremises() {
        val h = Harness()
        h.evaluate("3")
        val entry = h.evaluate("Ans/2")
        h.evaluate("10")
        assertTrue(h.reuse { onRecallHistory(entry.id) })
        assertTrue(h.state.frozenReplay)
        h.controller.onUndo()
        assertEquals("10", h.state.draft.text)
        h.controller.onRedo()
        assertEquals("Ans/2", h.state.draft.text)
        assertFalse(h.state.frozenReplay)
        h.calculate()
        assertEquals(Rational.of(5), h.value())

        assertTrue(h.reuse { onRecallHistory(entry.id) })
        h.controller.onInsertText("+1")
        h.controller.onUndo()
        assertEquals("Ans/2", h.state.draft.text)
        assertFalse(h.state.frozenReplay)
    }

    // Saved records are untrusted

    /** Rejects trusting the stored answer, the stored origin claim, or live Ans in place of the premise. */
    @Test
    fun savedReplayUsesItsOwnPremisesAndCallsThemUnverified() {
        val h = Harness()
        h.evaluate("10")
        assertTrue(h.reuse { onRecallStoredHistory(stored("Ans/2", listOf(premise(Rational.of(3))))) })
        assertTrue(h.state.frozenReplay)
        val captured = h.state.capturedValues.single()
        assertEquals(BindingOriginKind.HISTORICAL_UNTRUSTED, captured.binding.origin.kind)
        assertFalse(captured.originChecked)
        assertNull(h.controller.currentCopyPayload())
        h.calculate()
        assertEquals(Rational.of(3, 2), h.value()) // not the stored 99, and not 10/2
        val result = h.exact()
        assertTrue(result.restsOnSavedPremise)
        assertTrue(result.display.checkSummary.isChecked)
        assertEquals(VerificationScope.FULL_EXPRESSION_WITH_BINDINGS, result.display.checkSummary.scope)
        assertTrue(
            "At least one premise was read from saved history, and its origin is unverified." in
                result.engineResult.metadata.verification.limitations,
        )
        assertEquals(Rational.of(10), h.liveAns())
        assertEquals(BindingOriginKind.HISTORICAL_UNTRUSTED, h.saved.last().second.capturedValues.single().binding.origin.kind)
    }

    /** Rejects a first acceptance through fraction recovery, retry or refresh that would mint Ans. */
    @Test
    fun savedReplayNeverBecomesAnsByAnyRoute() {
        val h = Harness()
        h.evaluate("10")
        // The record claims a finite decimal; 2/3 has none, so the replay fails and offers a fraction.
        val record = stored("Ans/3", listOf(premise(Rational.of(2))), representation = ExactRepresentation.DECIMAL)
        assertTrue(h.reuse { onRecallStoredHistory(record) })
        h.controller.onCalculate()
        h.controller.onCancel()
        h.dispatcher.runNext()
        h.controller.onRetry()
        h.dispatcher.runNext()
        assertEquals(MessageKey.SEM_NON_TERMINATING_DECIMAL, h.failure().messageKey)
        assertTrue(RecoveryAction.ShowFraction in h.failure().recoveryActions)
        h.controller.onRequestRepresentation(ExactRepresentation.FRACTION)
        h.dispatcher.runNext()
        assertEquals(Rational.of(2, 3), h.value())
        assertEquals(Rational.of(10), h.liveAns())
        // The next deliberate calculation of the same text is live again.
        h.calculate()
        assertFalse(h.state.frozenReplay)
        assertEquals(Rational.of(10, 3), h.value())
        assertEquals(Rational.of(10, 3), h.liveAns())
    }

    /** Rejects a saved edit that carries stored premises into the live calculation. */
    @Test
    fun editingASavedRecordStartsFromLiveValuesOnly() {
        val h = Harness()
        val record = stored("Ans+\u0661", listOf(premise(Rational.of(3))), versions = ContractVersions.BOUND_LOCALIZED)
        assertTrue(h.reuse { onEditStoredHistory(record) })
        assertEquals("Ans+\u0661", h.state.draft.text)
        assertFalse(h.state.frozenReplay)
        assertTrue(h.state.capturedValues.isEmpty())
        h.calculate()
        assertEquals(MessageKey.SEM_MISSING_BINDING, h.failure().messageKey)
        h.evaluate("20")
        assertTrue(h.reuse { onEditStoredHistory(record) })
        h.calculate()
        assertEquals(Rational.of(21), h.value())
        assertFalse(h.exact().restsOnSavedPremise)
    }

    /** Rejects a controller that relies on the codec having been the only way in. */
    @Test
    fun recordsThatBreakTheStorageRulesAreNeitherReplayedNorEdited() {
        val h = Harness()
        val ans = premise(Rational.of(3))
        val broken = listOf(
            stored("Ans/2", emptyList()),
            stored("Ans/2", listOf(ans, premise(Rational.ONE, BindingSlot.MEM, BindingOriginKind.EXPLICIT_STORE_ACTION))),
            stored("Ans/2", listOf(premise(Rational.ONE, BindingSlot.MEM, BindingOriginKind.EXPLICIT_STORE_ACTION))),
            stored("Ans/2", listOf(ans), versions = ContractVersions.CURRENT),
            stored("Ans/2", listOf(ans), versions = ContractVersions.BOUND_LOCALIZED),
            stored("Ans/2", listOf(ans), versions = ContractVersions("P04-CONTRACT-9", "P04-EBNF-9", "P04-EXACT-9")),
            stored("Mem", listOf(premise(Rational.ZERO, BindingSlot.MEM, BindingOriginKind.EMPTY_MEMORY_ZERO_BASELINE))),
            stored("Ans/2\u202E", listOf(ans)),
            stored("Ans/3", listOf(ans), value = Rational.of(1, 3), representation = ExactRepresentation.DECIMAL),
        )
        h.controller.onOpenOverlay(ContextualView.HISTORY)
        val open = h.state
        for (record in broken) {
            assertFalse(h.controller.onRecallStoredHistory(record))
            assertFalse(h.controller.onEditStoredHistory(record))
        }
        assertEquals(open, h.state)
        assertTrue(h.controller.onRecallStoredHistory(stored("Ans/2", listOf(ans))))
    }

    /** Rejects laundering a file's value into a checked-looking live value through MS, M+ or a variable. */
    @Test
    fun storingAResultThatRestsOnSavedValuesIsMarkedUnchecked() {
        val h = Harness()
        assertTrue(h.reuse { onRecallStoredHistory(stored("Ans/2", listOf(premise(Rational.of(3))))) })
        h.calculate()
        assertTrue(h.exact().display.checkSummary.isChecked)
        h.controller.onVariableStore(BindingSlot.B, requireNotNull(h.state.visibleResultContext))
        h.controller.onMemoryAdd(requireNotNull(h.state.visibleResultContext))
        h.dispatcher.runNext()
        for (slot in listOf(BindingSlot.B, BindingSlot.MEM)) {
            val live = requireNotNull(h.state.liveValue(slot))
            assertEquals(Rational.of(3, 2), live.binding.value)
            assertEquals(BindingOriginKind.EXPLICIT_STORE_ACTION, live.binding.origin.kind)
            assertFalse(live.originChecked)
        }
        // An ordinary checked result still stores as checked.
        h.store(BindingSlot.C, "1+1")
        assertTrue(requireNotNull(h.state.liveValue(BindingSlot.C)).originChecked)
    }

    // Admission to storage

    /** Rejects asking the wrong gate, or handing the older format something it cannot hold. */
    @Test
    fun eachProfileAsksForItsOwnStoragePermit() {
        val h = Harness()
        h.evaluate("3")
        h.evaluate("Ans+1")
        h.evaluate("\u0661+1")
        h.evaluate("Ans+\u0661")
        assertEquals(1, h.literalPermitCalls)
        assertEquals(3, h.extendedPermitCalls)
        assertEquals(
            listOf(
                h.literalPermit to ContractVersions.CURRENT,
                h.extendedPermit to ContractVersions.BOUND,
                h.extendedPermit to ContractVersions.LITERAL_LOCALIZED,
                h.extendedPermit to ContractVersions.BOUND_LOCALIZED,
            ),
            h.saved.map { (permit, entry) -> permit to entry.versions },
        )
        // Ans is 3 for the second calculation and 1+1 for the fourth.
        assertEquals(
            listOf(emptyList<Rational>(), listOf(Rational.of(3)), emptyList(), listOf(Rational.of(2))),
            h.saved.map { (_, entry) -> entry.capturedValues.map { it.binding.value } },
        )
        assertEquals(Rational.of(3), h.value())
    }

    /** Rejects persistence of a completion whose request was cancelled, retired, repeated or revoked. */
    @Test
    fun aNamedCompletionThatLostItsAuthorityNeverReachesStorage() {
        val h = Harness()
        h.evaluate("3")
        h.saved.clear()
        val retire = listOf<(CalculationSessionController) -> Unit>(
            { it.onCancel() },
            { it.onHostStoppedOrReplaced() },
            { it.onInsertText("1") },
            { it.onOpenOverlay(ContextualView.HISTORY); it.onClearHistory(); it.onCloseOverlay() },
        )
        for (action in retire) {
            h.edit("Ans+1")
            h.controller.onCalculate()
            action(h.controller)
            h.dispatcher.runNext()
        }
        assertTrue(h.saved.isEmpty())
        h.edit("Ans+1")
        h.controller.onCalculate()
        val completion = h.dispatcher.pending.removeFirst()
        completion.run()
        completion.run()
        assertEquals(1, h.saved.size)
        h.controller.onCalculate()
        h.controller.dispose()
        h.dispatcher.runNext()
        assertEquals(1, h.saved.size)
    }

    /** Rejects reading admission before publication only: a listener may clear history in between. */
    @Test
    fun clearingHistoryWhileTheResultIsPublishedStopsTheSave() {
        val h = Harness()
        h.evaluate("3")
        h.saved.clear()
        var armed = true
        h.controller.addListener { state ->
            if (armed && state.outcome is CalculationOutcome.Exact && state.draft.text == "Ans+1") {
                armed = false
                h.controller.onOpenOverlay(ContextualView.HISTORY)
                h.controller.onClearHistory()
            }
        }
        h.edit("Ans+1")
        h.calculate()
        assertFalse(armed)
        assertEquals(Rational.of(4), h.value())
        assertTrue(h.state.historyEntries.isEmpty())
        assertTrue(h.saved.isEmpty())
    }

    // Arabic-Indic digits in the editor

    /** Rejects a draft, history entry or answer whose digits were rewritten on the way. */
    @Test
    fun arabicDigitsKeepTheirRawTextThroughCalculationUndoHistoryAndCopy() {
        val h = Harness()
        val raw = "\u0661\u0662.5\u2212\u0663"
        val entry = h.evaluate(raw)
        assertEquals(raw, entry.rawExpression)
        assertEquals(ContractVersions.LITERAL_LOCALIZED, entry.versions)
        assertEquals("19/2", h.controller.currentCopyPayload())
        assertEquals(raw.length, h.state.draft.selectionEnd)
        h.controller.onClear()
        h.controller.onUndo()
        assertEquals(raw, h.state.draft.text)
        h.controller.onRedo()
        assertTrue(h.state.draft.isEmpty)
        assertTrue(h.reuse { onRecallHistory(entry.id) })
        assertEquals(raw, h.state.draft.text)
        h.calculate()
        assertEquals(Rational.of(19, 2), h.value())
    }

    /** Rejects an error position counted in a converted copy of the draft. */
    @Test
    fun aDiagnosticPointsAtTheRawPosition() {
        val h = Harness()
        h.edit("\u0661\u0662+\u066B")
        h.calculate()
        assertEquals(MessageKey.LEX_UNSUPPORTED_CHARACTER, h.failure().messageKey)
        assertEquals(3, h.failure().span?.start)
        assertEquals(4, h.failure().span?.end)
        assertTrue(h.state.historyEntries.isEmpty())
        assertTrue(h.saved.isEmpty())
    }
}
