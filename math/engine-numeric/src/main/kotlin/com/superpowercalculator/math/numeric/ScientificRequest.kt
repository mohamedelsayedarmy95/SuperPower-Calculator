package com.superpowercalculator.math.numeric

import com.superpowercalculator.math.contracts.CancellationToken

/** Only this version tuple is admitted by B1. No legacy profile fallback. */
enum class ScientificProfile(
    val contractVersion: String, val grammarVersion: String, val numericVersion: String,
) {
    REAL_LITERAL_V1("P05-CONTRACT-1", "P05-EBNF-1", "P05-NUMERIC-1"),
}

enum class ScientificPrecision(val significantDigits: Int) {
    P16(16), P34(34), P50(50), P100(100),
}

enum class ScientificExactness { EXACT_ONLY, ALLOW_APPROXIMATE }
enum class ScientificVerification { OPTIONAL, REQUIRED }

/**
 * Immutable input context. The caller explicitly chooses the only supported
 * profile, precision, exactness and check policy. The domain is REAL, angle
 * and bindings are inapplicable, trace is NONE, rounding is HALF_EVEN.
 * Expression size is checked by the request ledger, not truncated here.
 */
class ScientificRequest(
    val expression: String,
    val sourceId: String,
    val profile: ScientificProfile,
    val precision: ScientificPrecision,
    val exactness: ScientificExactness,
    val verification: ScientificVerification,
    val budget: ScientificBudget = ScientificBudget(),
    val cancellation: CancellationToken = CancellationToken.NEVER,
) {
    init {
        require(sourceId.length in 1..64) { "sourceId must contain 1..64 UTF-16 units" }
    }
}

/** Raw UTF-16 half-open range; line and column are one-based. */
class ScientificSpan internal constructor(
    val sourceId: String,
    val start: Int,
    val endExclusive: Int,
    val line: Int,
    val column: Int,
    val endLine: Int,
    val endColumn: Int,
)

enum class ScientificDiagnosticCode {
    MALFORMED_TOKEN, EXPECTED_OPERAND, EXPECTED_OPERATOR, EXPECTED_OPEN_PAREN,
    UNMATCHED_OPEN_PAREN, UNMATCHED_CLOSE_PAREN, UNSUPPORTED_SYNTAX,
}

/** Syntax diagnostic only; never carries a reusable numeric value. */
class ScientificDiagnostic internal constructor(
    val code: ScientificDiagnosticCode,
    val span: ScientificSpan,
)

internal class ScientificSyntaxFailure(val diagnostic: ScientificDiagnostic) : RuntimeException()
