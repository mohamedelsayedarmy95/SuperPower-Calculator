package com.superpowercalculator.app.calculator

import com.superpowercalculator.math.contracts.BindingOrigin
import com.superpowercalculator.math.contracts.BindingOriginKind
import com.superpowercalculator.math.contracts.BindingSlot
import com.superpowercalculator.math.contracts.Budget
import com.superpowercalculator.math.contracts.ComputationRequest
import com.superpowercalculator.math.contracts.ContractVersions
import com.superpowercalculator.math.contracts.ExactBinding
import com.superpowercalculator.math.contracts.ExactBindingSnapshot
import com.superpowercalculator.math.contracts.ExactRepresentation
import com.superpowercalculator.math.contracts.LimitKind
import com.superpowercalculator.math.contracts.MathResult
import com.superpowercalculator.math.contracts.Measurement
import com.superpowercalculator.math.contracts.Rational
import com.superpowercalculator.math.contracts.ResultMetadata
import com.superpowercalculator.math.contracts.Stage
import com.superpowercalculator.math.contracts.VerificationDisposition
import com.superpowercalculator.math.contracts.VerificationRequirement
import com.superpowercalculator.math.contracts.VerificationScope
import java.math.BigInteger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Memory and variables through the real controller, adapter and engine. Expected rationals are
 * worked out by hand; no expectation is read back from the evaluator under test.
 */
class MemorySessionTest {
    private class ManualDispatcher : CalculationDispatcher {
        val pending = ArrayDeque<Runnable>()
        var admit = true
        var inline = false
        override fun submit(task: Runnable): Boolean {
            if (!admit) return false
            if (inline) task.run() else pending.addLast(task)
            return true
        }
        fun runNext() = pending.removeFirst().run()
        override fun shutdown() = Unit
    }

    private class Harness {
        val dispatcher = ManualDispatcher()
        var budget = Budget()
        val requests = mutableListOf<ComputationRequest>()
        var tamper: ((MathResult.Exact) -> MathResult)? = null
        var deliveries = 1
        var holdCallbacks = false
        val held = ArrayDeque<Runnable>()
        var permitCalls = 0
        val saved = mutableListOf<CalculationHistoryEntry>()
        private val engine = RealExactEngineAdapter()
        val controller = CalculationSessionController(
            engine = CalculatorEngine { request ->
                requests.add(request)
                val actual = engine.evaluate(request)
                tamper?.invoke(actual as MathResult.Exact) ?: actual
            },
            dispatcher = dispatcher,
            mainPoster = MainThreadPoster { action ->
                if (holdCallbacks) held.addLast(action) else repeat(deliveries) { action.run() }
            },
            budgetProvider = { budget },
            sessionId = 1L,
            persistencePermit = { permitCalls++; this },
            onPersistableHistory = { _, entry, _ -> saved.add(entry) },
        )
        val state get() = controller.currentState
        val context get() = requireNotNull(state.visibleResultContext) { "no admissible visible result" }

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
        fun storeMemory(expression: String) {
            evaluate(expression)
            controller.onMemoryStore(context)
        }
        fun storeVariable(slot: BindingSlot, expression: String) {
            evaluate(expression)
            controller.onVariableStore(slot, context)
        }
        fun addToMemory() {
            controller.onMemoryAdd(context)
            dispatcher.runNext()
        }
        fun subtractFromMemory() {
            controller.onMemorySubtract(context)
            dispatcher.runNext()
        }
        fun recall(id: Long) {
            controller.onOpenOverlay(ContextualView.HISTORY)
            assertTrue(controller.onRecallHistory(id))
        }
        fun live(slot: BindingSlot): Rational? = state.liveValue(slot)?.binding?.value
        fun exact(): AcceptedExactResult = (state.outcome as CalculationOutcome.Exact).result
        fun value(): Rational = exact().engineResult.value.rational
        fun failure(): AcceptedFailure = (state.outcome as CalculationOutcome.Failure).failure
    }

    private val variables = BindingSlot.entries.filter { it != BindingSlot.ANS && it != BindingSlot.MEM }

    private fun withEvidence(result: MathResult.Exact, evidence: ExactBindingSnapshot) = MathResult.Exact(
        result.value,
        ResultMetadata(
            result.metadata.span, result.metadata.budget, result.metadata.verification,
            versions = ContractVersions.BOUND, bindingEvidence = evidence,
        ),
    )

    // Missing, zero, storing and recalling

    @Test
    fun missingMemoryIsNotZeroAndClearingReturnsItToMissing() {
        val h = Harness()
        h.controller.onKeypadPress(KeypadKey.MEM)
        assertTrue(h.state.draft.isEmpty)
        h.storeMemory("2-2")
        assertEquals("0", h.state.liveValue(BindingSlot.MEM)?.displayText)
        assertEquals(Rational.ZERO, h.live(BindingSlot.MEM))
        h.controller.onClear()
        h.controller.onKeypadPress(KeypadKey.MEM)
        assertEquals("Mem", h.state.draft.text)
        h.evaluate("Mem+0")
        assertEquals(Rational.ZERO, h.value())
        h.controller.onMemoryClear()
        assertEquals(MemoryStatus.MEMORY_CLEARED, h.state.memoryNotice?.status)
        assertNull(h.state.liveValue(BindingSlot.MEM))
        h.evaluate("Mem")
        assertEquals(MessageKey.SEM_MISSING_BINDING, h.failure().messageKey)
    }

    @Test
    fun everyVariableStoresRecallsByNameAndClearsIndependently() {
        val h = Harness()
        variables.forEachIndexed { index, slot ->
            h.storeVariable(slot, "${index + 1}/${index + 2}")
            assertEquals(MemoryNotice(h.state.memoryNotice!!.id, MemoryStatus.VARIABLE_STORED, slot), h.state.memoryNotice)
        }
        variables.forEachIndexed { index, slot ->
            h.controller.onClear()
            h.controller.onVariableRecall(slot)
            assertEquals(slot.spelling, h.state.draft.text)
            h.calculate()
            assertEquals(Rational.of(index + 1L, index + 2L), h.value())
        }
        // A = 1/2, B = 2/3, Z = 26/27, so A+B*Z+1 = 1/2 + 52/81 + 1 = 347/162.
        h.evaluate("A+B*Z+1")
        assertEquals(Rational.of(347, 162), h.value())
        for (slot in variables) h.controller.onVariableClear(slot)
        assertEquals(listOf(BindingSlot.ANS), h.state.liveValues.map { it.slot })
    }

    @Test
    fun storesCopyTheVisibleValueInsteadOfFollowingAns() {
        val h = Harness()
        h.storeMemory("1/3")
        h.storeVariable(BindingSlot.A, "1/5")
        h.storeVariable(BindingSlot.B, "1/7")
        h.evaluate("9")
        assertEquals(Rational.of(1, 3), h.live(BindingSlot.MEM))
        assertEquals(Rational.of(1, 5), h.live(BindingSlot.A))
        assertEquals(Rational.of(1, 7), h.live(BindingSlot.B))
        val replaced = h.state.liveValue(BindingSlot.A)!!.binding.origin
        h.controller.onVariableStore(BindingSlot.A, h.context)
        val replacement = h.state.liveValue(BindingSlot.A)!!.binding
        assertEquals(Rational.of(9), replacement.value)
        assertEquals(h.exact().identity.sourceId, replacement.origin.sourceId)
        assertNotEquals(replaced, replacement.origin)
        assertEquals(Rational.of(1, 7), h.live(BindingSlot.B))
    }

    @Test
    fun variableActionsRefuseAnsMemoryAndMissingSlots() {
        val h = Harness()
        h.evaluate("4")
        val before = h.state
        h.controller.onVariableStore(BindingSlot.ANS, h.context)
        h.controller.onVariableStore(BindingSlot.MEM, h.context)
        h.controller.onVariableRecall(BindingSlot.ANS)
        h.controller.onVariableRecall(BindingSlot.C)
        h.controller.onVariableClear(BindingSlot.ANS)
        h.controller.onVariableClear(BindingSlot.C)
        h.controller.onMemoryClear()
        assertEquals(before, h.state)
    }

    // Exact arithmetic

    @Test
    fun memoryAdditionAndSubtractionAreExactAndKeepACancelledZero() {
        val sum = Harness()
        sum.storeMemory("1/3")
        sum.evaluate("1/6")
        sum.addToMemory()
        assertEquals(Rational.of(1, 2), sum.live(BindingSlot.MEM))
        assertEquals(MemoryStatus.MEMORY_UPDATED, sum.state.memoryNotice?.status)

        val difference = Harness()
        difference.storeMemory("1/3")
        difference.evaluate("1/6")
        difference.subtractFromMemory()
        assertEquals(Rational.of(1, 6), difference.live(BindingSlot.MEM))

        val cancelled = Harness()
        cancelled.storeMemory("1/3")
        cancelled.evaluate("-1/3")
        cancelled.addToMemory()
        assertEquals(Rational.ZERO, cancelled.live(BindingSlot.MEM))
        assertEquals("0", cancelled.state.liveValue(BindingSlot.MEM)?.displayText)
    }

    @Test
    fun emptyMemoryStartsFromARequestLocalZeroForBothOperations() {
        val add = Harness()
        add.evaluate("5/7")
        add.addToMemory()
        assertEquals(Rational.of(5, 7), add.live(BindingSlot.MEM))
        val premise = add.requests.last().bindings!![BindingSlot.MEM]!!
        assertEquals(BindingOriginKind.EMPTY_MEMORY_ZERO_BASELINE, premise.origin.kind)
        assertEquals(BindingOriginKind.EXPLICIT_STORE_ACTION, add.state.liveValue(BindingSlot.MEM)!!.binding.origin.kind)

        val subtract = Harness()
        subtract.evaluate("5/7")
        subtract.subtractFromMemory()
        assertEquals(Rational.of(-5, 7), subtract.live(BindingSlot.MEM))
    }

    @Test
    fun ordinaryCalculationNeverAcceptsAZeroBaselinePremise() {
        val h = Harness()
        h.storeMemory("0")
        h.evaluate("8")
        h.tamper = { result ->
            withEvidence(result, ExactBindingSnapshot.of(ExactBinding(
                BindingSlot.MEM, Rational.ZERO,
                BindingOrigin(BindingOriginKind.EMPTY_MEMORY_ZERO_BASELINE, "forged", ContractVersions.BOUND,
                    VerificationDisposition.NOT_CHECKED, VerificationScope.NONE),
            )))
        }
        h.evaluate("Mem")
        assertEquals(MessageKey.INTERNAL_ERROR, h.failure().messageKey)
        assertEquals(Rational.of(8), h.live(BindingSlot.ANS))
    }

    @Test
    fun memoryUsesTheVisibleReplayRatherThanAns() {
        val h = Harness()
        h.evaluate("1/2")
        val id = h.state.historyEntries.first().id
        h.evaluate("1/3")
        h.recall(id)
        h.calculate()
        assertEquals(Rational.of(1, 2), h.value())
        h.addToMemory()
        assertEquals(Rational.of(1, 2), h.live(BindingSlot.MEM))
        h.evaluate("Ans")
        assertEquals(Rational.of(1, 3), h.value())
    }

    @Test
    fun aHistoryRecordAloneCannotFillASlotButItsFreshReplayCan() {
        val h = Harness()
        h.evaluate("1/2")
        val id = h.state.historyEntries.first().id
        h.evaluate("10")
        val stale = h.context
        h.recall(id)
        assertNull(h.state.visibleResultContext)
        h.controller.onMemoryStore(stale)
        h.controller.onVariableStore(BindingSlot.A, stale)
        assertEquals(listOf(BindingSlot.ANS), h.state.liveValues.map { it.slot })
        h.calculate()
        assertEquals(listOf(BindingSlot.ANS), h.state.liveValues.map { it.slot })
        h.controller.onMemoryStore(h.context)
        assertEquals(Rational.of(1, 2), h.live(BindingSlot.MEM))
        assertEquals(h.exact().identity.sourceId, h.state.liveValue(BindingSlot.MEM)!!.binding.origin.sourceId)
        assertEquals(Rational.of(10), h.live(BindingSlot.ANS))
    }

    // Isolation

    @Test
    fun internalOperandNeverReadsOrReplacesTheUsersVariableA() {
        val h = Harness()
        h.storeMemory("10")
        h.storeVariable(BindingSlot.A, "7")
        h.evaluate("5")
        h.addToMemory()
        assertEquals(Rational.of(15), h.live(BindingSlot.MEM))
        assertEquals(Rational.of(5), h.live(BindingSlot.ANS))
        h.evaluate("A")
        assertEquals(Rational.of(7), h.value())
    }

    @Test
    fun memoryActionsLeaveAnsDraftRevisionHistoryAndPersistenceAlone() {
        val h = Harness()
        h.evaluate("3/4")
        val before = h.state
        val permits = h.permitCalls
        val saved = h.saved.toList()
        h.controller.onMemoryStore(h.context)
        h.addToMemory()
        h.subtractFromMemory()
        h.controller.onVariableStore(BindingSlot.Q, h.context)
        h.controller.onVariableClear(BindingSlot.Q)
        h.controller.onMemoryClear()
        val after = h.state
        assertEquals(before.outcome, after.outcome)
        assertEquals(before.draft, after.draft)
        assertEquals(before.revision, after.revision)
        assertEquals(before.editorInputEpoch, after.editorInputEpoch)
        assertEquals(before.historyEntries, after.historyEntries)
        assertEquals(before.liveValues, after.liveValues)
        assertEquals(permits, h.permitCalls)
        assertEquals(saved, h.saved)
        h.evaluate("Ans")
        assertEquals(Rational.of(3, 4), h.value())
    }

    @Test
    fun namedCalculationsNeverRequestOrReachPersistenceWhileLiteralsStillDo() {
        val h = Harness()
        h.storeMemory("2")
        h.storeVariable(BindingSlot.B, "3")
        assertEquals(2, h.permitCalls)
        assertEquals(2, h.saved.size)
        h.evaluate("Mem*B")
        assertEquals(Rational.of(6), h.value())
        h.controller.onMemoryAdd(h.context)
        h.dispatcher.runNext()
        assertEquals(2, h.permitCalls)
        assertEquals(2, h.saved.size)
        h.evaluate("4")
        assertEquals(3, h.permitCalls)
        assertEquals(3, h.saved.size)
    }

    // Failure and evidence

    @Test
    fun anIncompleteRequiredCheckLeavesMemoryAndTheVisibleResultUnchanged() {
        val h = Harness()
        h.storeMemory("1/3")
        h.evaluate("1/6")
        val visible = h.exact()
        val issued = h.requests.size
        h.budget = Budget(maxVerificationOperations = 0)
        h.addToMemory()
        assertEquals(Rational.of(1, 3), h.live(BindingSlot.MEM))
        assertEquals(visible, h.exact())
        assertEquals(AnnouncementKind.MEMORY_FAILED, h.state.announcement?.kind)
        assertEquals(MessageKey.VERIFY_REQUIRED_INCOMPLETE, h.state.memoryNotice?.messageKey)
        // One required request, and no weaker second attempt.
        assertEquals(listOf(VerificationRequirement.REQUIRED), h.requests.drop(issued).map { it.verification })
        assertTrue(h.dispatcher.pending.isEmpty())
        assertTrue(h.state.recoveryAvailable)
    }

    @Test
    fun forgedMemoryEvidenceIsRejectedAndSettlesTheAction() {
        val forgeries = listOf<(ExactBindingSnapshot) -> ExactBindingSnapshot>(
            { ExactBindingSnapshot.of(it[BindingSlot.MEM]!!, it[BindingSlot.A]!!.copy(value = Rational.of(99))) },
            // Equal value and origin under a slot that was never captured.
            { ExactBindingSnapshot.of(it[BindingSlot.MEM]!!, it[BindingSlot.A]!!.copy(slot = BindingSlot.B)) },
            {
                val a = it[BindingSlot.A]!!
                ExactBindingSnapshot.of(it[BindingSlot.MEM]!!, a.copy(origin = a.origin.copy(sourceId = "other")))
            },
            {
                val a = it[BindingSlot.A]!!
                ExactBindingSnapshot.of(it[BindingSlot.MEM]!!, a, a.copy(slot = BindingSlot.C))
            },
            { ExactBindingSnapshot.of(it[BindingSlot.A]!!) },
        )
        for (forge in forgeries) {
            val h = Harness()
            h.storeMemory("1/3")
            h.evaluate("1/6")
            val visible = h.exact()
            h.tamper = { withEvidence(it, forge(it.metadata.bindingEvidence!!)) }
            h.addToMemory()
            assertEquals(MemoryStatus.FAILED, h.state.memoryNotice?.status)
            assertEquals(MessageKey.INTERNAL_ERROR, h.state.memoryNotice?.messageKey)
            assertEquals(Rational.of(1, 3), h.live(BindingSlot.MEM))
            assertEquals(visible, h.exact())
            h.tamper = null
            h.addToMemory()
            assertEquals(Rational.of(1, 2), h.live(BindingSlot.MEM))
        }
    }

    @Test
    fun storedOriginStatesOnlyTheCheckThatActuallyHappened() {
        val h = Harness()
        h.budget = Budget(maxVerificationOperations = 0)
        h.storeMemory("1/3")
        val stored = h.state.liveValue(BindingSlot.MEM)!!
        assertFalse(stored.originChecked)
        assertEquals(VerificationScope.NONE, stored.binding.origin.scope)
        h.budget = Budget()
        h.addToMemory()
        val updated = h.state.liveValue(BindingSlot.MEM)!!
        assertEquals(Rational.of(2, 3), updated.binding.value)
        assertEquals(
            BindingOrigin(BindingOriginKind.EXPLICIT_STORE_ACTION, h.requests.last().sourceId, ContractVersions.BOUND,
                VerificationDisposition.VERIFIED_EXACT, VerificationScope.FULL_EXPRESSION_WITH_BINDINGS),
            updated.binding.origin,
        )
        // The unchecked premise stays recorded as unchecked in the request that used it.
        assertEquals(VerificationDisposition.NOT_CHECKED,
            h.requests.last().bindings!![BindingSlot.A]!!.origin.disposition)
    }

    // Stale work, cancellation and lifecycle

    @Test
    fun aCompletionThatArrivesAfterAnEditIsDropped() {
        val h = Harness()
        h.storeMemory("1/3")
        h.evaluate("1/6")
        h.holdCallbacks = true
        h.addToMemory()
        h.controller.onInsertText("+1")
        val edited = h.state
        assertEquals(CalculationOutcome.Editing, edited.outcome)
        h.held.removeFirst().run()
        assertEquals(edited, h.state)
        assertNull(h.state.announcement)
        assertEquals(Rational.of(1, 3), h.live(BindingSlot.MEM))
    }

    @Test
    fun storesDuringAMemoryActionAreRefusedWithoutChangingAGeneration() {
        val h = Harness()
        h.storeMemory("1/3")
        h.evaluate("1/6")
        val context = h.context
        h.controller.onMemoryAdd(context)
        val running = h.state
        assertTrue(running.isMemoryActionRunning)
        assertNull(running.visibleResultContext)
        h.controller.onMemoryStore(context)
        h.controller.onVariableStore(BindingSlot.A, context)
        h.controller.onMemoryAdd(context)
        h.controller.onKeypadPress(KeypadKey.MEM)
        h.controller.onCalculate()
        assertEquals(running, h.state)
        assertEquals(1, h.dispatcher.pending.size)
        h.dispatcher.runNext()
        assertEquals(Rational.of(1, 2), h.live(BindingSlot.MEM))
        assertEquals(context.bankGeneration + 1, h.context.bankGeneration)
    }

    @Test
    fun clearingALiveValueDuringAMemoryActionRestoresTheResultAndDropsTheAction() {
        for (cleared in listOf(BindingSlot.MEM, BindingSlot.D)) {
            val h = Harness()
            h.storeVariable(BindingSlot.D, "4")
            h.storeMemory("1/3")
            h.evaluate("1/6")
            val visible = h.exact()
            h.holdCallbacks = true
            h.addToMemory()
            if (cleared == BindingSlot.MEM) h.controller.onMemoryClear() else h.controller.onVariableClear(cleared)
            assertEquals(visible, h.exact())
            assertFalse(h.state.recoveryAvailable)
            val settled = h.state
            h.held.removeFirst().run()
            assertEquals(settled, h.state)
            assertNull(h.live(cleared))
            assertEquals(if (cleared == BindingSlot.MEM) null else Rational.of(1, 3), h.live(BindingSlot.MEM))
        }
    }

    @Test
    fun clearingALiveValueDuringACalculationReturnsToEditingAndCapturesAfresh() {
        val h = Harness()
        h.storeMemory("4")
        h.edit("Mem+1")
        h.holdCallbacks = true
        h.calculate()
        val entries = h.state.historyEntries
        h.controller.onMemoryClear()
        assertEquals(CalculationOutcome.Editing, h.state.outcome)
        h.held.removeFirst().run()
        assertEquals(CalculationOutcome.Editing, h.state.outcome)
        assertEquals(entries, h.state.historyEntries)
        h.holdCallbacks = false
        h.calculate()
        assertEquals(MessageKey.SEM_MISSING_BINDING, h.failure().messageKey)
    }

    @Test
    fun generationsSeparateAnEqualReplacementFromTheOriginal() {
        val bank = LiveValueBank()
        val value = CapturedValue(
            ExactBinding(BindingSlot.MEM, Rational.of(3), BindingOrigin(
                BindingOriginKind.EXPLICIT_STORE_ACTION, "source", ContractVersions.CURRENT,
                VerificationDisposition.NOT_CHECKED, VerificationScope.NONE,
            )),
            "3",
        )
        assertFalse(bank.clearSlot(BindingSlot.MEM))
        assertEquals(0L, bank.generation)
        assertTrue(bank.put(value))
        val slot = bank.generationOf(BindingSlot.MEM)
        val whole = bank.generation
        assertTrue(bank.clearSlot(BindingSlot.MEM))
        assertTrue(bank.put(value))
        assertEquals(value, bank[BindingSlot.MEM])
        assertEquals(slot + 2, bank.generationOf(BindingSlot.MEM))
        assertEquals(whole + 2, bank.generation)
        assertEquals(0L, bank.generationOf(BindingSlot.A))
        bank.reset()
        assertTrue(bank.values().isEmpty())
        assertEquals(slot + 3, bank.generationOf(BindingSlot.MEM))
    }

    @Test
    fun anExhaustedGenerationRefusesTheChangeWithoutPartialMutation() {
        val origin = BindingOrigin(BindingOriginKind.EXPLICIT_STORE_ACTION, "source", ContractVersions.CURRENT,
            VerificationDisposition.NOT_CHECKED, VerificationScope.NONE)
        fun value(slot: BindingSlot) = CapturedValue(ExactBinding(slot, Rational.ONE, origin), "1")
        val bank = LiveValueBank(initialGeneration = Long.MAX_VALUE - 1)
        assertTrue(bank.put(value(BindingSlot.A)))
        assertFalse(bank.put(value(BindingSlot.B)))
        assertFalse(bank.clearSlot(BindingSlot.A))
        assertEquals(listOf(value(BindingSlot.A)), bank.values())
        assertEquals(Long.MAX_VALUE - 1, bank.generationOf(BindingSlot.B))
        assertEquals(Long.MAX_VALUE, bank.generation)
        bank.reset()
        assertTrue(bank.values().isEmpty())
        assertEquals(Long.MAX_VALUE, bank.generation)
    }

    @Test
    fun aZeroBaselineOrAnImplicitResultCannotEnterTheBankOutsideAns() {
        val baseline = ExactBinding(BindingSlot.MEM, Rational.ZERO, BindingOrigin(
            BindingOriginKind.EMPTY_MEMORY_ZERO_BASELINE, "source", ContractVersions.BOUND,
            VerificationDisposition.NOT_CHECKED, VerificationScope.NONE,
        ))
        assertThrows(IllegalArgumentException::class.java) { CapturedValue(baseline, "0") }
        val implicit = CapturedValue(ExactBinding(BindingSlot.MEM, Rational.ONE, BindingOrigin(
            BindingOriginKind.ACCEPTED_RESULT, "source", ContractVersions.CURRENT,
            VerificationDisposition.NOT_CHECKED, VerificationScope.NONE,
        )), "1")
        val bank = LiveValueBank()
        assertThrows(IllegalArgumentException::class.java) { bank.put(implicit) }
        assertTrue(bank.values().isEmpty())
        assertEquals(0L, bank.generation)
    }

    @Test
    fun cancellingAMemoryActionRestoresTheResultAndKeepsMemory() {
        val h = Harness()
        h.storeMemory("1/3")
        h.evaluate("1/6")
        val visible = h.exact()
        h.holdCallbacks = true
        h.addToMemory()
        h.controller.onCancel()
        assertEquals(visible, h.exact())
        assertEquals(MemoryStatus.CANCELLED, h.state.memoryNotice?.status)
        assertEquals(AnnouncementKind.CANCELLED, h.state.announcement?.kind)
        val cancelled = h.state
        h.held.removeFirst().run()
        assertEquals(cancelled, h.state)
        assertEquals(Rational.of(1, 3), h.live(BindingSlot.MEM))
    }

    @Test
    fun aHostChangeRestoresTheResultAndAllowsOnlyAFreshAction() {
        val h = Harness()
        h.storeMemory("1/3")
        h.evaluate("1/6")
        val visible = h.exact()
        val staleContext = h.context
        h.holdCallbacks = true
        h.addToMemory()
        h.controller.onHostStoppedOrReplaced()
        h.holdCallbacks = false
        h.held.removeFirst().run()
        assertEquals(visible, h.exact())
        assertEquals(Rational.of(1, 3), h.live(BindingSlot.MEM))
        val stopped = h.state
        h.controller.onMemoryStore(staleContext)
        h.controller.onMemoryAdd(staleContext)
        assertEquals(stopped, h.state)
        h.addToMemory()
        assertEquals(Rational.of(1, 2), h.live(BindingSlot.MEM))
        // The restored result was not relabelled as belonging to the new host.
        assertEquals(visible.identity, h.exact().identity)
    }

    @Test
    fun disposalEmptiesTheBankAndIgnoresLateMemoryWork() {
        val h = Harness()
        h.storeMemory("1/3")
        val context = h.context
        h.holdCallbacks = true
        h.addToMemory()
        h.controller.dispose()
        val disposed = h.state
        assertTrue(disposed.liveValues.isEmpty())
        assertNull(disposed.visibleResultContext)
        h.held.removeFirst().run()
        h.controller.onMemoryStore(context)
        h.controller.onMemoryClear()
        assertEquals(disposed, h.state)
    }

    @Test
    fun aListenerThatCancelsBeforeSubmissionPreventsTheWork() {
        val h = Harness()
        h.storeMemory("1/3")
        h.evaluate("1/6")
        val issued = h.requests.size
        h.controller.addListener { if (it.isMemoryActionRunning) h.controller.onCancel() }
        h.controller.onMemoryAdd(h.context)
        assertTrue(h.dispatcher.pending.isEmpty())
        assertEquals(issued, h.requests.size)
        assertEquals(MemoryStatus.CANCELLED, h.state.memoryNotice?.status)
        assertEquals(Rational.of(1, 3), h.live(BindingSlot.MEM))
    }

    @Test
    fun anInlineDispatcherCommitsOnceWithoutALaterBusyState() {
        val h = Harness()
        h.storeMemory("1/3")
        h.evaluate("1/6")
        val generation = h.context.bankGeneration
        h.dispatcher.inline = true
        h.controller.onMemoryAdd(h.context)
        assertEquals(MemoryStatus.MEMORY_UPDATED, h.state.memoryNotice?.status)
        assertEquals(Rational.of(1, 2), h.live(BindingSlot.MEM))
        assertEquals(generation + 1, h.context.bankGeneration)
    }

    @Test
    fun aDuplicateCompletionChangesMemoryOnce() {
        val h = Harness()
        h.storeMemory("1/3")
        h.evaluate("1/6")
        val generation = h.context.bankGeneration
        h.deliveries = 2
        h.addToMemory()
        assertEquals(Rational.of(1, 2), h.live(BindingSlot.MEM))
        assertEquals(generation + 1, h.context.bankGeneration)
    }

    @Test
    fun anOlderCompletionCannotSettleANewerMemoryAction() {
        val h = Harness()
        h.storeMemory("1/3")
        h.evaluate("1/6")
        h.holdCallbacks = true
        h.addToMemory()
        h.controller.onCancel()
        h.subtractFromMemory()
        val newer = h.state
        h.held.removeFirst().run()
        assertEquals(newer, h.state)
        assertTrue(h.state.isMemoryActionRunning)
        h.held.removeFirst().run()
        assertEquals(Rational.of(1, 6), h.live(BindingSlot.MEM))
    }

    @Test
    fun aRefusedDispatchReportsBusyAndKeepsTheResultUsable() {
        val h = Harness()
        h.storeMemory("1/3")
        h.evaluate("1/2")
        h.dispatcher.admit = false
        h.controller.onMemoryAdd(h.context)
        assertEquals(MemoryStatus.BUSY, h.state.memoryNotice?.status)
        assertEquals(AnnouncementKind.BUSY, h.state.announcement?.kind)
        assertEquals(Rational.of(1, 3), h.live(BindingSlot.MEM))
        h.dispatcher.admit = true
        // Nothing changed, so the ordinary result keeps its own authority.
        h.controller.onRequestRepresentation(ExactRepresentation.DECIMAL)
        h.dispatcher.runNext()
        assertEquals("0.5", h.controller.currentCopyPayload())
    }

    // Authority after an explicit change

    @Test
    fun anExplicitChangeEndsRefreshCheckAndRetryButNotNewActions() {
        val h = Harness()
        h.budget = Budget(maxVerificationOperations = 0)
        h.evaluate("1/2")
        h.budget = Budget()
        val delayed = h.context
        h.controller.onMemoryStore(delayed)
        val stored = h.state
        assertFalse(stored.recoveryAvailable)
        h.controller.onRequestRepresentation(ExactRepresentation.DECIMAL)
        h.controller.onRequireCheck()
        h.controller.onRetry()
        // The first context names a bank that no longer exists.
        h.controller.onMemoryStore(delayed)
        h.controller.onMemoryAdd(delayed)
        assertEquals(stored, h.state)
        assertTrue(h.dispatcher.pending.isEmpty())

        h.controller.onVariableStore(BindingSlot.A, h.context)
        h.addToMemory()
        h.addToMemory()
        assertEquals(Rational.of(3, 2), h.live(BindingSlot.MEM))
        assertEquals(Rational.of(1, 2), h.live(BindingSlot.A))
        h.calculate()
        assertEquals(Rational.of(1, 2), h.value())
        assertTrue(h.state.recoveryAvailable)
    }

    @Test
    fun aContextForAnEarlierResultIsRefused() {
        val h = Harness()
        h.evaluate("1")
        val earlier = h.context
        h.evaluate("2")
        val identityOnly = h.context.copy(identity = earlier.identity)
        val before = h.state
        h.controller.onMemoryStore(earlier)
        h.controller.onMemoryStore(identityOnly)
        h.controller.onMemoryAdd(identityOnly)
        assertEquals(before, h.state)
    }

    @Test
    fun clearingAfterABusyCalculationEndsItsRetryAndUsesLiveValues() {
        val h = Harness()
        h.storeVariable(BindingSlot.A, "4")
        h.storeVariable(BindingSlot.B, "5")
        h.edit("A+1")
        h.dispatcher.admit = false
        h.controller.onCalculate()
        h.dispatcher.admit = true
        h.controller.onVariableClear(BindingSlot.B)
        h.controller.onRetry()
        assertTrue(h.dispatcher.pending.isEmpty())
        h.calculate()
        assertEquals(Rational.of(5), h.value())
        assertNull(h.requests.last().bindings!![BindingSlot.B])
    }

    // Variables view

    @Test
    fun theVariablesViewStaysOpenForStoresAndClearsAndClosesOnRecall() {
        val h = Harness()
        h.controller.onOpenOverlay(ContextualView.VARIABLES)
        assertEquals(ContextualView.VARIABLES, h.state.activeOverlay)
        assertNull(h.state.visibleResultContext)
        h.controller.onCloseOverlay()
        h.evaluate("3/8")
        h.controller.onOpenOverlay(ContextualView.VARIABLES)
        h.controller.onVariableStore(BindingSlot.X, h.context)
        assertEquals(ContextualView.VARIABLES, h.state.activeOverlay)
        assertEquals(MemoryStatus.VARIABLE_STORED, h.state.memoryNotice?.status)
        h.controller.onVariableClear(BindingSlot.X)
        assertEquals(ContextualView.VARIABLES, h.state.activeOverlay)
        assertEquals(MemoryStatus.VARIABLE_CLEARED, h.state.memoryNotice?.status)
        h.controller.onVariableStore(BindingSlot.Y, h.context)
        h.controller.onVariableRecall(BindingSlot.Y)
        assertEquals(ContextualView.NONE, h.state.activeOverlay)
        assertEquals("3/8Y", h.state.draft.text)
        assertNull(h.state.memoryNotice)
    }

    // History

    @Test
    fun historyKeepsOnlyReferencedPremisesAndReplaysTheirOriginalValues() {
        val h = Harness()
        h.storeMemory("100")
        h.storeVariable(BindingSlot.B, "3")
        h.storeVariable(BindingSlot.A, "2")
        h.evaluate("B*A")
        // Ans, Mem, A and B were all captured; only the two named ones are kept.
        assertEquals(4, h.requests.last().bindings!!.size)
        assertEquals(listOf(BindingSlot.A, BindingSlot.B), h.state.capturedValues.map { it.slot })
        val entry = h.state.historyEntries.first()
        assertEquals(listOf(BindingSlot.A, BindingSlot.B), entry.capturedValues.map { it.slot })
        assertNull(entry.capturedAns)
        assertThrows(UnsupportedOperationException::class.java) {
            (entry.capturedValues as MutableList<CapturedValue>).clear()
        }
        h.storeVariable(BindingSlot.A, "50")
        h.controller.onMemoryClear()
        h.recall(entry.id)
        assertEquals(entry.capturedValues, h.state.capturedValues)
        // An undispatched replay owns its recorded premises, so a live change does not end it.
        h.controller.onVariableClear(BindingSlot.B)
        assertTrue(h.state.frozenReplay)
        h.calculate()
        assertEquals(Rational.of(6), h.value())
        assertEquals(Rational.of(50), h.live(BindingSlot.A))
        assertNull(h.live(BindingSlot.B))
        h.calculate()
        assertEquals(MessageKey.SEM_MISSING_BINDING, h.failure().messageKey)
    }

    @Test
    fun clearingALiveValueWhileAReplayRunsDisclosesThatItWasDropped() {
        val h = Harness()
        h.storeVariable(BindingSlot.A, "2")
        h.evaluate("A+1")
        val id = h.state.historyEntries.first().id
        h.recall(id)
        h.controller.onCalculate()
        h.controller.onVariableClear(BindingSlot.A)
        assertTrue(h.state.replayDiscarded)
        assertFalse(h.state.frozenReplay)
        assertEquals(CalculationOutcome.Editing, h.state.outcome)
        h.dispatcher.runNext()
        assertEquals(CalculationOutcome.Editing, h.state.outcome)
    }

    // Resource limits

    @Test
    fun everyPopulatedSlotReachesTheEngineAndIsCharged() {
        fun populated(expression: String): Harness {
            val h = Harness()
            h.storeMemory(expression)
            for (slot in variables) h.controller.onVariableStore(slot, h.context)
            h.evaluate("1")
            return h
        }
        val constrained = Budget(maxBitLength = 1, maxVerificationBits = 64, maxWorkspaceUnits = 32_768)

        val compact = populated("1")
        compact.budget = constrained
        compact.evaluate("Ans")
        assertEquals(Rational.ONE, compact.value())
        assertEquals(ExactBindingSnapshot.CAPACITY, compact.requests.last().bindings!!.size)

        // 27 unused values of about 2000 bytes each exceed 32768 units by themselves.
        val wide = populated("(2^1000)^8/((2^1000)^8-1)")
        val numerator = BigInteger.ONE.shiftLeft(8000)
        assertEquals(Rational.of(numerator, numerator - BigInteger.ONE), wide.live(BindingSlot.Z))
        wide.budget = constrained
        wide.evaluate("Ans")
        assertEquals(MessageKey.LIMIT_MEMORY, wide.failure().messageKey)
        val detail = requireNotNull(wide.failure().limitDetail)
        assertEquals(LimitKind.MEMORY, detail.kind)
        assertEquals(Stage.INPUT, detail.stage)
        assertEquals(Measurement.PREDICTED, detail.measurement)
        assertEquals(32_768L, detail.limit)
        assertTrue(detail.observed > detail.limit)

        wide.budget = constrained.copy(maxWorkspaceUnits = Budget.MAX_WORKSPACE_UNITS)
        wide.evaluate("Ans")
        assertEquals(Rational.ONE, wide.value())
        assertEquals(listOf(BindingSlot.ANS), wide.state.capturedValues.map { it.slot })
    }

    @Test
    fun aMemorySumOverTheBitLimitFailsWhileTheLargestSumThatFitsSucceeds() {
        // With two bits per component, 3 + 1 = 4 needs three bits and 2 + 1 = 3 needs two.
        val over = Harness()
        over.storeMemory("3")
        over.evaluate("1")
        val visible = over.exact()
        over.budget = Budget(maxBitLength = 2)
        over.addToMemory()
        assertEquals(MemoryStatus.FAILED, over.state.memoryNotice?.status)
        assertEquals(MessageKey.LIMIT_BIT_LENGTH, over.state.memoryNotice?.messageKey)
        assertEquals(Rational.of(3), over.live(BindingSlot.MEM))
        assertEquals(visible, over.exact())

        val fits = Harness()
        fits.storeMemory("2")
        fits.evaluate("1")
        fits.budget = Budget(maxBitLength = 2)
        fits.addToMemory()
        assertEquals(MemoryStatus.MEMORY_UPDATED, fits.state.memoryNotice?.status)
        assertEquals(Rational.of(3), fits.live(BindingSlot.MEM))
        assertNotNull(fits.state.visibleResultContext)
    }
}
