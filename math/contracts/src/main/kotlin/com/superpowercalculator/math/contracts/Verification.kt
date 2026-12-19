package com.superpowercalculator.math.contracts

/** OPTIONAL may answer unchecked and says so; REQUIRED returns no value without a full check. */
enum class VerificationRequirement { OPTIONAL, REQUIRED }

/** [contractName] is the ENGINE_CONTRACT spelling; FAILED is its CHECK_FAILED. */
enum class VerificationDisposition(val contractName: String) {
    VERIFIED_EXACT("VERIFIED_EXACT"),
    VERIFIED_APPROXIMATE("VERIFIED_APPROXIMATE"),
    NOT_CHECKED("NOT_CHECKED"),
    FAILED("CHECK_FAILED"),
    INCONCLUSIVE("INCONCLUSIVE"),
}

/** How a check was made. Only the first two can happen while serving a request. */
enum class VerificationMethod {
    INDEPENDENT_REIMPLEMENTATION,
    STRUCTURAL_CHECK,
    DIFFERENTIAL_ORACLE,
    GOLDEN_HAND_DERIVED,
}

/** What a disposition speaks about: the whole expression, one operation, or nothing. */
enum class VerificationScope { FULL_EXPRESSION, NODE, NONE }

/** The things the exact engine does, and therefore the things a check can cover. */
enum class Operation {
    INTEGER_LITERAL,
    DECIMAL_LITERAL,
    UNARY_PLUS,
    UNARY_MINUS,
    ADD,
    SUBTRACT,
    MULTIPLY,
    DIVIDE,
    POWER,
    CANONICAL_FORM,

    /** The parsed tree is the one the source text spells. */
    SOURCE_CORRESPONDENCE,
}

/** One check that actually ran, over one source range. Carries no values. */
data class VerificationCheck(
    val method: VerificationMethod,
    val operation: Operation,
    val span: SourceSpan,
    val passed: Boolean,
)

class VerificationRecord(
    val disposition: VerificationDisposition,
    val scope: VerificationScope,
    checks: List<VerificationCheck> = emptyList(),
    limitations: List<String> = emptyList(),
    assumptions: List<Assumption> = emptyList(),
    val versions: ContractVersions = ContractVersions.CURRENT,
) {
    val checks: List<VerificationCheck> = checks.snapshot()
    val limitations: List<String> = limitations.snapshot()
    val assumptions: List<Assumption> = assumptions.snapshot()

    init {
        if (disposition == VerificationDisposition.VERIFIED_EXACT) {
            require(scope == VerificationScope.FULL_EXPRESSION) { "a verified result needs full-expression scope" }
            require(this.checks.isNotEmpty() && this.checks.all { it.passed }) { "every check must have passed" }
            require(this.checks.any { it.method == VerificationMethod.INDEPENDENT_REIMPLEMENTATION }) {
                "structural checks alone do not establish a value"
            }
            require(this.checks.any { it.operation == Operation.SOURCE_CORRESPONDENCE }) {
                "a full expression needs the check that the tree is the one written"
            }
        }
    }

    companion object {
        val NOT_CHECKED = VerificationRecord(VerificationDisposition.NOT_CHECKED, VerificationScope.NONE)
    }
}
