package com.superpowercalculator.app.calculator

import com.superpowercalculator.math.contracts.BindingOriginKind
import com.superpowercalculator.math.contracts.BindingSlot
import com.superpowercalculator.math.contracts.Budget
import com.superpowercalculator.math.contracts.ExactBinding
import com.superpowercalculator.math.contracts.ExactBindingSnapshot
import com.superpowercalculator.math.contracts.VerificationDisposition

/**
 * One exact named premise with the worker's precomputed text for display. Like [CapturedAns] it
 * describes a value; it is not an authentication token, and its text is never an operand.
 */
@ConsistentCopyVisibility
data class CapturedValue internal constructor(
    val binding: ExactBinding,
    val displayText: String,
) {
    init {
        // The empty-memory baseline is a request-local premise, not a value anyone stored.
        require(binding.origin.kind != BindingOriginKind.EMPTY_MEMORY_ZERO_BASELINE) {
            "a zero baseline is never a stored value"
        }
        require(displayText.isNotEmpty() && displayText.length <= Budget.MAX_RESULT_UNITS)
    }

    val slot: BindingSlot get() = binding.slot

    val originChecked: Boolean
        get() = binding.origin.disposition == VerificationDisposition.VERIFIED_EXACT
}

/** The specialized Ans view of a capture. A change of representation, not a new value. */
internal fun List<CapturedValue>.capturedAns(): CapturedAns? =
    firstOrNull { it.slot == BindingSlot.ANS }?.let { CapturedAns(it.binding, it.displayText) }

/**
 * The live exact values of one session: Ans, Mem and A to Z. A missing value is not zero.
 *
 * Confined to the main thread and owned by [CalculationSessionController], which is the only
 * caller of the mutators. Workers receive immutable snapshots, never the bank.
 *
 * Generations count effective changes and are never derived from values, so clearing a slot and
 * storing the same value again is still a change. A change whose generation cannot advance is
 * refused before anything is modified.
 */
internal class LiveValueBank(initialGeneration: Long = 0L) {
    private val slots = arrayOfNulls<CapturedValue>(ExactBindingSnapshot.CAPACITY)
    private val slotGenerations = LongArray(ExactBindingSnapshot.CAPACITY) { initialGeneration }

    var generation: Long = initialGeneration
        private set

    operator fun get(slot: BindingSlot): CapturedValue? = slots[slot.ordinal]

    /** Counted for missing slots too, so a store followed by a clear is visible. */
    fun generationOf(slot: BindingSlot): Long = slotGenerations[slot.ordinal]

    /** Every populated value in canonical slot order. */
    fun values(): List<CapturedValue> = slots.filterNotNull()

    fun snapshotBindings(): ExactBindingSnapshot = values().toBindingSnapshot()

    /** Returns false, with nothing changed, when a generation is exhausted. */
    fun put(value: CapturedValue): Boolean {
        require(value.binding.origin.kind != BindingOriginKind.HISTORICAL_UNTRUSTED) {
            "a premise read from saved history is never a live value"
        }
        require((value.slot == BindingSlot.ANS) == (value.binding.origin.kind == BindingOriginKind.ACCEPTED_RESULT)) {
            "only Ans holds an accepted result directly; every other slot needs an explicit store"
        }
        return replace(value.slot, value)
    }

    /** Clearing a missing slot is not a change. Returns whether the slot was cleared. */
    fun clearSlot(slot: BindingSlot): Boolean = this[slot] != null && replace(slot, null)

    /**
     * Terminal: used only when the session is disposed. Values are always dropped; an exhausted
     * generation stays where it is, because no capture can be honoured after disposal.
     */
    fun reset() {
        for (index in slots.indices) {
            if (slots[index] == null) continue
            slots[index] = null
            if (slotGenerations[index] < Long.MAX_VALUE) slotGenerations[index]++
        }
        if (generation < Long.MAX_VALUE) generation++
    }

    private fun replace(slot: BindingSlot, value: CapturedValue?): Boolean {
        val index = slot.ordinal
        if (generation == Long.MAX_VALUE || slotGenerations[index] == Long.MAX_VALUE) return false
        slots[index] = value
        slotGenerations[index]++
        generation++
        return true
    }
}

internal fun List<CapturedValue>.toBindingSnapshot(): ExactBindingSnapshot =
    ExactBindingSnapshot.of(*map { it.binding }.toTypedArray())
