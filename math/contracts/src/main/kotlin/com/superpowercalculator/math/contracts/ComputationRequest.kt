package com.superpowercalculator.math.contracts

enum class ExactRequestProfile(val versions: ContractVersions) {
    LITERAL(ContractVersions.CURRENT),
    BOUND(ContractVersions.BOUND),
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
        require((profile == ExactRequestProfile.BOUND) == (bindings != null)) {
            "only a bound request carries a binding snapshot"
        }
        // Source identifiers are repeated in every span, so keep caller metadata small.
        require(sourceId.length in 1..MAX_SOURCE_ID_LENGTH) { "sourceId length must be 1..$MAX_SOURCE_ID_LENGTH" }
    }

    companion object {
        const val MAX_SOURCE_ID_LENGTH = 64
    }
}
