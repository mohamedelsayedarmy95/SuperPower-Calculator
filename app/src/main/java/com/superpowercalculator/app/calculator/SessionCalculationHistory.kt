package com.superpowercalculator.app.calculator

import com.superpowercalculator.math.contracts.BindingSlot
import com.superpowercalculator.math.contracts.ContractVersions
import com.superpowercalculator.math.contracts.ExactRepresentation
import com.superpowercalculator.math.contracts.Rational
import com.superpowercalculator.math.contracts.VerificationDisposition
import com.superpowercalculator.math.contracts.VerificationRequirement
import java.util.Collections

/**
 * A historical observation, not a current engine result or permission to reuse a value.
 * The rational comes directly from an accepted engine outcome, never from display parsing.
 */
data class CalculationHistoryEntry(
    val id: Long,
    val latestIdentity: RequestIdentity,
    val rawExpression: String,
    val value: Rational,
    val displayText: String,
    val representation: ExactRepresentation,
    val verificationRequirement: VerificationRequirement,
    val historicalVerification: VerificationDisposition,
    val versions: ContractVersions,
    /** Frozen premise from the current accepted result; not a live slot or durable schema field. */
    val capturedAns: CapturedAns? = null,
    /**
     * Every premise the accepted result referenced, in canonical order. [capturedAns] is the Ans
     * member of this list, kept for callers that only know Ans.
     */
    val capturedValues: List<CapturedValue> =
        listOfNotNull(capturedAns?.let { CapturedValue(it.binding, it.displayText) }),
) {
    init {
        require(capturedValues.size <= BindingSlot.entries.size &&
            capturedValues.zipWithNext().all { (first, second) -> first.slot < second.slot }
        ) { "captured premises must be distinct and in canonical order" }
        require(capturedValues.capturedAns() == capturedAns) { "captured Ans must match its premise" }
    }
}

/** Main-thread-confined, bounded session history; no IO and no retained engine traces. */
internal class SessionCalculationHistory {
    private val entries = ArrayList<CalculationHistoryEntry>()
    var snapshot: List<CalculationHistoryEntry> = emptyList()
        private set

    fun record(
        calculationId: Long?,
        request: CalculationSnapshot,
        accepted: AcceptedExactResult,
        referencedValues: List<CapturedValue> = emptyList(),
    ): Long {
        // Called only after the controller accepts the current request.
        require(accepted.identity == request.identity)
        require(referencedValues.map { it.binding } ==
            accepted.engineResult.metadata.bindingEvidence?.entries.orEmpty()
        ) { "history keeps exactly the premises in the accepted evidence" }
        val index = if (calculationId == null) -1 else entries.indexOfFirst { it.id == calculationId }
        val id = calculationId ?: request.identity.requestId
        val entry = CalculationHistoryEntry(
            id = id,
            latestIdentity = accepted.identity,
            rawExpression = request.rawExpression,
            value = accepted.engineResult.value.rational,
            displayText = accepted.display.canonicalText,
            representation = request.representation,
            verificationRequirement = request.verificationRequirement,
            historicalVerification = accepted.display.checkSummary.disposition,
            versions = accepted.display.checkSummary.versions,
            capturedAns = referencedValues.capturedAns(),
            capturedValues = Collections.unmodifiableList(ArrayList(referencedValues)),
        )
        if (index >= 0) entries.removeAt(index)
        entries.add(0, entry)
        if (entries.size > MAX_ENTRIES) entries.removeAt(entries.lastIndex)
        snapshot = Collections.unmodifiableList(ArrayList(entries))
        return id
    }

    fun find(id: Long): CalculationHistoryEntry? = entries.firstOrNull { it.id == id }

    fun clear() {
        entries.clear()
        snapshot = emptyList()
    }

    companion object {
        const val MAX_ENTRIES = 100
    }
}

/** Explicitly labelled preview only. Never used as an expression or calculation operand. */
internal fun historyPreview(text: String, maxUnits: Int = 160): String {
    require(maxUnits > 0)
    if (text.length <= maxUnits) return text
    val end = if (ExpressionEdit.isInsideSurrogatePair(text, maxUnits)) maxUnits - 1 else maxUnits
    return text.substring(0, end) + "…"
}
