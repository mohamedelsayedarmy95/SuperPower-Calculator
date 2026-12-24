package com.superpowercalculator.math.contracts

/**
 * The closed set of exact grammars. A caller names the one it wants; the engine never switches to
 * another. Only the localized profiles read U+0660 to U+0669, and only as digits of a number.
 */
enum class ExactRequestProfile(val versions: ContractVersions, val acceptsArabicIndicDigits: Boolean) {
    LITERAL(ContractVersions.CURRENT, acceptsArabicIndicDigits = false),
    BOUND(ContractVersions.BOUND, acceptsArabicIndicDigits = false),
    LITERAL_LOCALIZED(ContractVersions.LITERAL_LOCALIZED, acceptsArabicIndicDigits = true),
    BOUND_LOCALIZED(ContractVersions.BOUND_LOCALIZED, acceptsArabicIndicDigits = true);

    val acceptsBindings: Boolean get() = versions.acceptsBindings

    companion object {
        /** Null for every tuple that is not exactly one of the supported profiles. */
        fun of(versions: ContractVersions): ExactRequestProfile? = entries.firstOrNull { it.versions == versions }
    }
}

/** One evaluation request. The expression is checked by the engine, not here. */
class ComputationRequest @JvmOverloads constructor(
    val expression: String,
    val budget: Budget = Budget(),
    val verification: VerificationRequirement = VerificationRequirement.OPTIONAL,
    val trace: TraceMode = TraceMode.NONE,
    val representation: ExactRepresentation = ExactRepresentation.FRACTION,
    val cancellation: CancellationToken = CancellationToken.NEVER,
    val sourceId: String = "expression",
    val profile: ExactRequestProfile = ExactRequestProfile.LITERAL,
    val bindings: ExactBindingSnapshot? = null,
) {
    init {
        require(profile.acceptsBindings == (bindings != null)) {
            "only a bound request carries a binding snapshot"
        }
        // Source identifiers are repeated in every span, so keep caller metadata small.
        require(sourceId.length in 1..MAX_SOURCE_ID_LENGTH) { "sourceId length must be 1..$MAX_SOURCE_ID_LENGTH" }
    }

    companion object {
        const val MAX_SOURCE_ID_LENGTH = 64
    }
}
