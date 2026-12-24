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
 *
 * Defensively owns an unmodifiable copy of [capturedValues] at the type boundary so neither
 * direct construction, [copy], nor casting can mutate historical premises after validation.
 */
class CalculationHistoryEntry(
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
    capturedValues: List<CapturedValue> =
        listOfNotNull(capturedAns?.let { CapturedValue(it.binding, it.displayText) }),
) {
    /**
     * Every premise the accepted result referenced, in canonical order. [capturedAns] is the Ans
     * member of this list, kept for callers that only know Ans.
     */
    val capturedValues: List<CapturedValue> =
        Collections.unmodifiableList(ArrayList(capturedValues))

    init {
        require(
            this.capturedValues.size <= BindingSlot.entries.size &&
                this.capturedValues.zipWithNext().all { (first, second) -> first.slot < second.slot },
        ) { "captured premises must be distinct and in canonical order" }
        require(this.capturedValues.capturedAns() == capturedAns) { "captured Ans must match its premise" }
    }

    fun copy(
        id: Long = this.id,
        latestIdentity: RequestIdentity = this.latestIdentity,
        rawExpression: String = this.rawExpression,
        value: Rational = this.value,
        displayText: String = this.displayText,
        representation: ExactRepresentation = this.representation,
        verificationRequirement: VerificationRequirement = this.verificationRequirement,
        historicalVerification: VerificationDisposition = this.historicalVerification,
        versions: ContractVersions = this.versions,
        capturedAns: CapturedAns? = this.capturedAns,
        capturedValues: List<CapturedValue> = this.capturedValues,
    ): CalculationHistoryEntry = CalculationHistoryEntry(
        id = id,
        latestIdentity = latestIdentity,
        rawExpression = rawExpression,
        value = value,
        displayText = displayText,
        representation = representation,
        verificationRequirement = verificationRequirement,
        historicalVerification = historicalVerification,
        versions = versions,
        capturedAns = capturedAns,
        capturedValues = capturedValues,
    )

    operator fun component1(): Long = id
    operator fun component2(): RequestIdentity = latestIdentity
    operator fun component3(): String = rawExpression
    operator fun component4(): Rational = value
    operator fun component5(): String = displayText
    operator fun component6(): ExactRepresentation = representation
    operator fun component7(): VerificationRequirement = verificationRequirement
    operator fun component8(): VerificationDisposition = historicalVerification
    operator fun component9(): ContractVersions = versions
    operator fun component10(): CapturedAns? = capturedAns
    operator fun component11(): List<CapturedValue> = capturedValues

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is CalculationHistoryEntry) return false
        return id == other.id &&
            latestIdentity == other.latestIdentity &&
            rawExpression == other.rawExpression &&
            value == other.value &&
            displayText == other.displayText &&
            representation == other.representation &&
            verificationRequirement == other.verificationRequirement &&
            historicalVerification == other.historicalVerification &&
            versions == other.versions &&
            capturedAns == other.capturedAns &&
            capturedValues == other.capturedValues
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + latestIdentity.hashCode()
        result = 31 * result + rawExpression.hashCode()
        result = 31 * result + value.hashCode()
        result = 31 * result + displayText.hashCode()
        result = 31 * result + representation.hashCode()
        result = 31 * result + verificationRequirement.hashCode()
        result = 31 * result + historicalVerification.hashCode()
        result = 31 * result + versions.hashCode()
        result = 31 * result + (capturedAns?.hashCode() ?: 0)
        result = 31 * result + capturedValues.hashCode()
        return result
    }

    override fun toString(): String =
        "CalculationHistoryEntry(id=$id, latestIdentity=$latestIdentity, " +
            "rawExpression=$rawExpression, value=$value, displayText=$displayText, " +
            "representation=$representation, verificationRequirement=$verificationRequirement, " +
            "historicalVerification=$historicalVerification, versions=$versions, " +
            "capturedAns=$capturedAns, capturedValues=$capturedValues)"
}

/** What the user asked for when opening a past calculation. Neither one changes the past entry. */
internal enum class HistoryReuse {
    /** The same expression with the values it used then. */
    REPLAY,
    /** A new draft of the expression; names read the live values. */
    EDIT,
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
            capturedValues = referencedValues,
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
