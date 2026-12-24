package com.superpowercalculator.math.contracts

/** Fixed public name space. Ordinal order is the canonical evidence order, not a wire format. */
enum class BindingSlot(val spelling: String) {
    ANS("Ans"), MEM("Mem"),
    A("A"), B("B"), C("C"), D("D"), E("E"), F("F"), G("G"), H("H"), I("I"),
    J("J"), K("K"), L("L"), M("M"), N("N"), O("O"), P("P"), Q("Q"), R("R"),
    S("S"), T("T"), U("U"), V("V"), W("W"), X("X"), Y("Y"), Z("Z");

    companion object {
        /** Parser spelling lookup; the independent source checker must use its own mapping. */
        fun fromSpelling(spelling: String): BindingSlot? = entries.firstOrNull { it.spelling == spelling }
    }
}

/**
 * How a premise came to exist. [EMPTY_MEMORY_ZERO_BASELINE] marks the request-local zero that an
 * explicit memory addition or subtraction starts from when memory is empty. It records that no
 * earlier result exists, so it can never be verified and can never be a stored value.
 * [HISTORICAL_UNTRUSTED] marks a premise read back from saved history for one explicit replay. The
 * file may have been altered, so whatever it says about an earlier check is never repeated here.
 */
enum class BindingOriginKind {
    ACCEPTED_RESULT,
    EXPLICIT_STORE_ACTION,
    EMPTY_MEMORY_ZERO_BASELINE,
    HISTORICAL_UNTRUSTED,
}

/**
 * Immediate descriptive origin of an exact premise. It is not an authentication token or proof
 * of the prior result. Application-level admission must establish actual live authority.
 */
data class BindingOrigin(
    val kind: BindingOriginKind,
    val sourceId: String,
    val versions: ContractVersions,
    val disposition: VerificationDisposition,
    val scope: VerificationScope,
) {
    init {
        require(sourceId.length in 1..ComputationRequest.MAX_SOURCE_ID_LENGTH &&
            sourceId.all { it in 'a'..'z' || it in 'A'..'Z' || it in '0'..'9' || it == '-' || it == '_' }
        ) { "origin identifier must be bounded opaque ASCII" }
        val checkedScope = when (versions) {
            ContractVersions.CURRENT, ContractVersions.LITERAL_LOCALIZED -> VerificationScope.FULL_EXPRESSION
            ContractVersions.BOUND, ContractVersions.BOUND_LOCALIZED ->
                VerificationScope.FULL_EXPRESSION_WITH_BINDINGS
            else -> throw IllegalArgumentException("unsupported origin version")
        }
        require(
            (disposition == VerificationDisposition.VERIFIED_EXACT && scope == checkedScope) ||
                (disposition == VerificationDisposition.NOT_CHECKED && scope == VerificationScope.NONE)
        ) { "invalid exact premise origin disposition and scope" }
        if (kind == BindingOriginKind.EMPTY_MEMORY_ZERO_BASELINE) {
            require(
                versions == ContractVersions.BOUND &&
                    disposition == VerificationDisposition.NOT_CHECKED &&
                    scope == VerificationScope.NONE
            ) { "zero-baseline origin is bound/unchecked only" }
        }
        if (kind == BindingOriginKind.HISTORICAL_UNTRUSTED) {
            // The versions name the bound contract of the replay, not the stored record's claim.
            require(versions.acceptsBindings && disposition == VerificationDisposition.NOT_CHECKED) {
                "historical premise origin is bound/unchecked only"
            }
        }
    }
}

/** Value and immediate origin are immutable; no reference to a previous result or expression. */
data class ExactBinding(
    val slot: BindingSlot,
    val value: Rational,
    val origin: BindingOrigin,
) {
    init {
        if (origin.kind == BindingOriginKind.EMPTY_MEMORY_ZERO_BASELINE) {
            require(slot == BindingSlot.MEM && value == Rational.ZERO) {
                "zero-baseline premise is canonical 0/1 in Mem only"
            }
        }
    }
}

/**
 * Bounded immutable capture. Fixed slot lookup, distinct absence from explicit zero, canonical
 * ordering and no caller-owned collection retained. This is a value boundary, not live app state.
 */
class ExactBindingSnapshot private constructor(
    private val slots: Array<ExactBinding?>,
) {
    val entries: List<ExactBinding> = slots.filterNotNull().snapshot()
    val size: Int get() = entries.size

    operator fun get(slot: BindingSlot): ExactBinding? = slots[slot.ordinal]

    override fun equals(other: Any?): Boolean =
        this === other || (other is ExactBindingSnapshot && entries == other.entries)

    override fun hashCode(): Int = entries.hashCode()

    companion object {
        const val CAPACITY = 28

        val EMPTY: ExactBindingSnapshot = of()

        /** Check cardinality before reading input, then reject duplicate slots. */
        fun of(vararg bindings: ExactBinding): ExactBindingSnapshot {
            require(bindings.size <= CAPACITY) { "too many exact bindings" }
            val slots = arrayOfNulls<ExactBinding>(CAPACITY)
            for (binding in bindings) {
                val index = binding.slot.ordinal
                require(slots[index] == null) { "duplicate exact binding slot" }
                slots[index] = binding
            }
            return ExactBindingSnapshot(slots)
        }
    }
}
