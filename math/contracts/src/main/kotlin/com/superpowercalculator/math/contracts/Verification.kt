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
enum class VerificationScope { FULL_EXPRESSION, NODE, NONE, FULL_EXPRESSION_WITH_BINDINGS }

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

    /** A reference occurrence agrees with its captured exact premise. */
    BOUND_OPERAND,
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
    val checks: List<VerificationCheck> = checks.let {
        if (versions == ContractVersions.BOUND) {
            require(it.size <= Budget.MAX_AST_NODES + 2) { "too many bound verification checks" }
        }
        it.snapshot()
    }
    val limitations: List<String> = limitations.snapshot()
    val assumptions: List<Assumption> = assumptions.snapshot()

    init {
        val bound = versions == ContractVersions.BOUND
        require(bound || scope != VerificationScope.FULL_EXPRESSION_WITH_BINDINGS) {
            "binding scope requires the bound profile"
        }
        if (bound) {
            require(scope != VerificationScope.FULL_EXPRESSION) { "bound results use premise-relative scope" }
            require(disposition != VerificationDisposition.VERIFIED_APPROXIMATE) { "bound profile is exact only" }
            if (disposition == VerificationDisposition.NOT_CHECKED ||
                disposition == VerificationDisposition.INCONCLUSIVE
            ) {
                require(scope == VerificationScope.NONE) { "an incomplete bound check has no verified scope" }
            }
        } else {
            require(this.checks.none { it.operation == Operation.BOUND_OPERAND }) {
                "bound operand checks require the bound profile"
            }
        }
        if (disposition == VerificationDisposition.VERIFIED_EXACT) {
            val expectedScope = if (bound) VerificationScope.FULL_EXPRESSION_WITH_BINDINGS
                else VerificationScope.FULL_EXPRESSION
            require(scope == expectedScope) { "a verified result needs its profile's full-expression scope" }
            require(this.checks.isNotEmpty() && this.checks.all { it.passed }) { "every check must have passed" }
            require(this.checks.any { it.method == VerificationMethod.INDEPENDENT_REIMPLEMENTATION }) {
                "structural checks alone do not establish a value"
            }
            require(this.checks.any { it.operation == Operation.SOURCE_CORRESPONDENCE }) {
                "a full expression needs the check that the tree is the one written"
            }
            if (bound) {
                require(this.checks.count {
                    it.method == VerificationMethod.STRUCTURAL_CHECK &&
                        it.operation == Operation.SOURCE_CORRESPONDENCE
                } == 1) { "bound check needs exactly one structural source check" }
                require(this.checks.count {
                    it.method == VerificationMethod.STRUCTURAL_CHECK && it.operation == Operation.CANONICAL_FORM
                } == 1) { "bound check needs exactly one structural canonical check" }
                require(this.checks.any {
                    it.method == VerificationMethod.INDEPENDENT_REIMPLEMENTATION &&
                        it.operation == Operation.BOUND_OPERAND
                }) { "bound check needs independent premise comparison" }
                require(this.checks.all {
                    when (it.method) {
                        VerificationMethod.STRUCTURAL_CHECK ->
                            it.operation == Operation.SOURCE_CORRESPONDENCE || it.operation == Operation.CANONICAL_FORM
                        VerificationMethod.INDEPENDENT_REIMPLEMENTATION ->
                            it.operation != Operation.SOURCE_CORRESPONDENCE && it.operation != Operation.CANONICAL_FORM
                        else -> false
                    }
                }) { "bound check has an invalid method or operation" }
                require(this.checks.distinct().size == this.checks.size) { "duplicate bound checks are not evidence" }
            }
        }
    }

    companion object {
        val NOT_CHECKED = VerificationRecord(VerificationDisposition.NOT_CHECKED, VerificationScope.NONE)
    }
}
