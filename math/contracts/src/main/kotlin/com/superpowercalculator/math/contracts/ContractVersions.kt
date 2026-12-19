package com.superpowercalculator.math.contracts

/** Identifiers carried in every result; change the matching one whenever semantics change. */
data class ContractVersions(
    val contract: String,
    val grammar: String,
    val engine: String,
) {
    companion object {
        val CURRENT = ContractVersions(
            contract = "P03-CONTRACT-1",
            grammar = "P03-EBNF-1",
            engine = "P03-EXACT-1",
        )
    }
}
