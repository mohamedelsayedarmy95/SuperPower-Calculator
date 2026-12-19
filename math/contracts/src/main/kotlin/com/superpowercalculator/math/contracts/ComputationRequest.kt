package com.superpowercalculator.math.contracts

/** One evaluation request. The expression is checked by the engine, not here. */
class ComputationRequest(
    val expression: String,
    val budget: Budget = Budget(),
    val verification: VerificationRequirement = VerificationRequirement.OPTIONAL,
    val trace: TraceMode = TraceMode.NONE,
    val representation: ExactRepresentation = ExactRepresentation.FRACTION,
    val cancellation: CancellationToken = CancellationToken.NEVER,
    val sourceId: String = "expression",
) {
    init {
        // Source identifiers are repeated in every span, so keep caller metadata small.
        require(sourceId.length in 1..MAX_SOURCE_ID_LENGTH) { "sourceId length must be 1..$MAX_SOURCE_ID_LENGTH" }
    }

    companion object {
        const val MAX_SOURCE_ID_LENGTH = 64
    }
}
