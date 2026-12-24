package com.superpowercalculator.math.contracts

/** Identifiers carried in every result; change the matching one whenever semantics change. */
data class ContractVersions(
    val contract: String,
    val grammar: String,
    val engine: String,
) {
    /** Whether a result under these versions is stated relative to captured exact premises. */
    val acceptsBindings: Boolean get() = this == BOUND || this == BOUND_LOCALIZED

    companion object {
        val CURRENT = ContractVersions(
            contract = "P03-CONTRACT-4",
            grammar = "P03-EBNF-1",
            engine = "P03-EXACT-4",
        )

        /** Separate exact profile; CURRENT remains the literal/schema-1 identity. */
        val BOUND = ContractVersions(
            contract = "P04-CONTRACT-1",
            grammar = "P04-EBNF-1",
            engine = "P04-EXACT-1",
        )

        /** CURRENT's grammar plus Arabic-Indic digits in numbers. CURRENT itself still rejects them. */
        val LITERAL_LOCALIZED = ContractVersions(
            contract = "P04-CONTRACT-2",
            grammar = "P04-EBNF-2",
            engine = "P04-EXACT-2",
        )

        /** BOUND's grammar plus Arabic-Indic digits in numbers. BOUND itself still rejects them. */
        val BOUND_LOCALIZED = ContractVersions(
            contract = "P04-CONTRACT-3",
            grammar = "P04-EBNF-3",
            engine = "P04-EXACT-3",
        )
    }
}
