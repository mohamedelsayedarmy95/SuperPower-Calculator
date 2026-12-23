package com.superpowercalculator.app.calculator

import com.superpowercalculator.math.contracts.BindingOrigin
import com.superpowercalculator.math.contracts.BindingOriginKind
import com.superpowercalculator.math.contracts.BindingSlot
import com.superpowercalculator.math.contracts.ContractVersions
import com.superpowercalculator.math.contracts.ExactBinding
import com.superpowercalculator.math.contracts.ExactRepresentation
import com.superpowercalculator.math.contracts.Rational
import com.superpowercalculator.math.contracts.VerificationDisposition
import com.superpowercalculator.math.contracts.VerificationRequirement
import com.superpowercalculator.math.contracts.VerificationScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Falsification tests for A-F01 proving [CalculationHistoryEntry] defensively owns an
 * immutable [CalculationHistoryEntry.capturedValues] list across direct construction,
 * [CalculationHistoryEntry.copy], default Ans-only construction, cast attempts, and
 * frozen session replay.
 */
class HistoryEntryImmutabilityTest {
    @Test
    fun mutatingCallerListAfterDirectConstructionDoesNotAlterEntry() {
        val premiseA = capturedValue(BindingSlot.A, 7L)
        val premiseB = capturedValue(BindingSlot.B, 11L)
        val callerList = mutableListOf(premiseA, premiseB)

        val entry = baseEntry(capturedValues = callerList)
        callerList.clear()
        callerList.add(capturedValue(BindingSlot.C, 99L))

        assertEquals(listOf(premiseA, premiseB), entry.capturedValues)
    }

    @Test
    fun mutatingCallerListAfterCopyDoesNotAlterCopiedOrOriginalEntry() {
        val premiseA = capturedValue(BindingSlot.A, 5L)
        val premiseB = capturedValue(BindingSlot.B, 8L)
        val premiseC = capturedValue(BindingSlot.C, 13L)

        val original = baseEntry(capturedValues = listOf(premiseA))
        val replacement = mutableListOf(premiseB, premiseC)
        val copied = original.copy(capturedValues = replacement)

        replacement.clear()
        replacement.add(premiseA)

        assertEquals(listOf(premiseA), original.capturedValues)
        assertEquals(listOf(premiseB, premiseC), copied.capturedValues)
        assertNotEquals(original, copied)
    }

    @Test
    fun castingExposedListToMutableListCannotMutateEntry() {
        val premiseA = capturedValue(BindingSlot.A, 4L)
        val entry = baseEntry(capturedValues = mutableListOf(premiseA))

        @Suppress("UNCHECKED_CAST")
        assertThrows(UnsupportedOperationException::class.java) {
            (entry.capturedValues as MutableList<CapturedValue>).clear()
        }
        @Suppress("UNCHECKED_CAST")
        assertThrows(UnsupportedOperationException::class.java) {
            (entry.capturedValues as MutableList<CapturedValue>).add(capturedValue(BindingSlot.B, 9L))
        }
        assertEquals(listOf(premiseA), entry.capturedValues)
    }

    @Test
    fun duplicateSlotsAndNonCanonicalOrderingAreRejected() {
        val premiseA1 = capturedValue(BindingSlot.A, 2L)
        val premiseA2 = capturedValue(BindingSlot.A, 3L)
        val premiseB = capturedValue(BindingSlot.B, 5L)

        assertThrows(IllegalArgumentException::class.java) {
            baseEntry(capturedValues = listOf(premiseA1, premiseA2))
        }
        assertThrows(IllegalArgumentException::class.java) {
            baseEntry(capturedValues = listOf(premiseB, premiseA1))
        }

        val valid = baseEntry(capturedValues = listOf(premiseA1))
        assertThrows(IllegalArgumentException::class.java) {
            valid.copy(capturedValues = listOf(premiseB, premiseA1))
        }
        assertThrows(IllegalArgumentException::class.java) {
            valid.copy(capturedValues = listOf(premiseA1, premiseA2))
        }
    }

    @Test
    fun capturedAnsMismatchIsRejectedAcrossDirectConstructionAndCopy() {
        val ans = capturedAns(12L)
        val premiseA = capturedValue(BindingSlot.A, 3L)

        assertThrows(IllegalArgumentException::class.java) {
            baseEntry(capturedAns = ans, capturedValues = listOf(premiseA))
        }
        assertThrows(IllegalArgumentException::class.java) {
            baseEntry(capturedAns = null, capturedValues = listOf(CapturedValue(ans.binding, ans.displayText)))
        }

        val valid = baseEntry(capturedAns = ans, capturedValues = listOf(CapturedValue(ans.binding, ans.displayText)))
        assertThrows(IllegalArgumentException::class.java) {
            valid.copy(capturedValues = listOf(premiseA))
        }
    }

    @Test
    fun legacyAnsOnlyConstructionRemainsCompatibleAndImmutable() {
        val ans = capturedAns(42L)
        val entry = CalculationHistoryEntry(
            id = 10L,
            latestIdentity = RequestIdentity.create(1L, 0L, 1L, 1L),
            rawExpression = "Ans+1",
            value = Rational.of(43L),
            displayText = "43",
            representation = ExactRepresentation.FRACTION,
            verificationRequirement = VerificationRequirement.OPTIONAL,
            historicalVerification = VerificationDisposition.VERIFIED_EXACT,
            versions = ContractVersions.BOUND,
            capturedAns = ans,
        )

        assertEquals(ans, entry.capturedAns)
        assertEquals(1, entry.capturedValues.size)
        assertEquals(BindingSlot.ANS, entry.capturedValues.single().slot)
        @Suppress("UNCHECKED_CAST")
        assertThrows(UnsupportedOperationException::class.java) {
            (entry.capturedValues as MutableList<CapturedValue>).clear()
        }
    }

    @Test
    fun copiedEntriesPreserveValueEqualityHashCodeAndDestructuring() {
        val premiseA = capturedValue(BindingSlot.A, 7L)
        val entry = baseEntry(capturedValues = mutableListOf(premiseA))
        val identicalCopy = entry.copy()
        val editedCopy = entry.copy(displayText = "15")

        assertEquals(entry, identicalCopy)
        assertEquals(entry.hashCode(), identicalCopy.hashCode())
        assertNotEquals(entry, editedCopy)

        val (id, identity, expr, value, display, rep, req, histVer, versions, ans, values) = entry
        assertEquals(entry.id, id)
        assertEquals(entry.latestIdentity, identity)
        assertEquals(entry.rawExpression, expr)
        assertEquals(entry.value, value)
        assertEquals(entry.displayText, display)
        assertEquals(entry.representation, rep)
        assertEquals(entry.verificationRequirement, req)
        assertEquals(entry.historicalVerification, histVer)
        assertEquals(entry.versions, versions)
        assertEquals(entry.capturedAns, ans)
        assertEquals(entry.capturedValues, values)
    }

    @Test
    fun frozenReplayUsesPreservedImmutableHistoricalPremises() {
        val pending = ArrayDeque<Runnable>()
        val controller = CalculationSessionController(
            engine = RealExactEngineAdapter(),
            dispatcher = object : CalculationDispatcher {
                override fun submit(task: Runnable): Boolean {
                    pending.addLast(task)
                    return true
                }

                override fun shutdown() = Unit
            },
            mainPoster = MainThreadPoster { it.run() },
            sessionId = 7L,
        )

        fun eval(expr: String) {
            controller.onClear()
            controller.onInsertText(expr)
            controller.onCalculate()
            pending.removeFirst().run()
        }

        // Store A = 6, then compute A + 4 = 10 -> recorded with immutable premise A = 6.
        eval("6")
        val ctxA = requireNotNull(controller.currentState.visibleResultContext)
        controller.onVariableStore(BindingSlot.A, ctxA)
        assertEquals(Rational.of(6L), controller.currentState.liveValue(BindingSlot.A)?.binding?.value)

        eval("A+4")
        val boundEntry = controller.currentState.historyEntries.first()
        assertEquals("A+4", boundEntry.rawExpression)
        assertEquals(Rational.of(10L), boundEntry.value)
        assertEquals(listOf(BindingSlot.A), boundEntry.capturedValues.map { it.slot })
        assertEquals(Rational.of(6L), boundEntry.capturedValues.single().binding.value)

        // Attempt to tamper with the exposed history list must fail.
        @Suppress("UNCHECKED_CAST")
        assertThrows(UnsupportedOperationException::class.java) {
            (boundEntry.capturedValues as MutableList<CapturedValue>).clear()
        }

        // Overwrite live A = 100 (and live Ans = 100), then legitimately open History and recall
        // the bound entry -> frozen replay still computes 6 + 4 = 10 without minting live authority.
        eval("100")
        val ctxNewA = requireNotNull(controller.currentState.visibleResultContext)
        controller.onVariableStore(BindingSlot.A, ctxNewA)
        assertEquals(Rational.of(100L), controller.currentState.liveValue(BindingSlot.A)?.binding?.value)
        assertEquals(Rational.of(100L), controller.currentState.liveValue(BindingSlot.ANS)?.binding?.value)

        assertEquals(ContextualView.NONE, controller.currentState.activeOverlay)
        controller.onOpenOverlay(ContextualView.HISTORY)
        assertEquals(ContextualView.HISTORY, controller.currentState.activeOverlay)

        assertTrue(controller.onRecallHistory(boundEntry.id))
        assertEquals(ContextualView.NONE, controller.currentState.activeOverlay)
        assertEquals("A+4", controller.currentState.draft.text)
        assertEquals(CalculationOutcome.Editing, controller.currentState.outcome)
        assertTrue(controller.currentState.frozenReplay)
        assertEquals(listOf(BindingSlot.A), controller.currentState.capturedValues.map { it.slot })
        assertEquals(Rational.of(6L), controller.currentState.capturedValues.single().binding.value)
        val liveValuesBeforeReplay = controller.currentState.liveValues

        controller.onCalculate()
        assertEquals(1, pending.size)
        pending.removeFirst().run()

        val outcome = controller.currentState.outcome as CalculationOutcome.Exact
        assertEquals(Rational.of(10L), outcome.result.engineResult.value.rational)
        assertTrue(controller.currentState.frozenReplay)
        assertEquals(listOf(BindingSlot.A), controller.currentState.capturedValues.map { it.slot })
        assertEquals(Rational.of(6L), controller.currentState.capturedValues.single().binding.value)
        assertEquals(Rational.of(100L), controller.currentState.liveValue(BindingSlot.A)?.binding?.value)
        assertEquals(Rational.of(100L), controller.currentState.liveValue(BindingSlot.ANS)?.binding?.value)
        assertEquals(liveValuesBeforeReplay, controller.currentState.liveValues)
        assertTrue(pending.isEmpty())
    }

    private fun capturedValue(slot: BindingSlot, numerator: Long): CapturedValue {
        val kind = if (slot == BindingSlot.ANS) {
            BindingOriginKind.ACCEPTED_RESULT
        } else {
            BindingOriginKind.EXPLICIT_STORE_ACTION
        }
        val origin = BindingOrigin(
            kind = kind,
            sourceId = "s-${slot.spelling.lowercase()}-$numerator",
            versions = ContractVersions.CURRENT,
            disposition = VerificationDisposition.VERIFIED_EXACT,
            scope = VerificationScope.FULL_EXPRESSION,
        )
        return CapturedValue(
            binding = ExactBinding(slot = slot, value = Rational.of(numerator), origin = origin),
            displayText = numerator.toString(),
        )
    }

    private fun capturedAns(numerator: Long): CapturedAns {
        val value = capturedValue(BindingSlot.ANS, numerator)
        return CapturedAns(value.binding, value.displayText)
    }

    private fun baseEntry(
        capturedAns: CapturedAns? = null,
        capturedValues: List<CapturedValue> = emptyList(),
    ): CalculationHistoryEntry = CalculationHistoryEntry(
        id = 1L,
        latestIdentity = RequestIdentity.create(1L, 0L, 1L, 1L),
        rawExpression = "A+B",
        value = Rational.of(18L),
        displayText = "18",
        representation = ExactRepresentation.FRACTION,
        verificationRequirement = VerificationRequirement.OPTIONAL,
        historicalVerification = VerificationDisposition.VERIFIED_EXACT,
        versions = ContractVersions.BOUND,
        capturedAns = capturedAns,
        capturedValues = capturedValues,
    )
}
