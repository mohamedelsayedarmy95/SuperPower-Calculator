package com.superpowercalculator.math.contracts

import java.util.Locale

/**
 * Half-open range [start, end) in UTF-16 code units of the input. [line] and [column] are
 * 1-based and locate [start]; CR LF counts as one line break and tabs are not expanded.
 */
data class SourceSpan(
    val start: Int,
    val end: Int,
    val line: Int,
    val column: Int,
    val sourceId: String,
) {
    init {
        require(start in 0..end) { "invalid span [$start, $end)" }
        require(line >= 1 && column >= 1) { "line and column are 1-based" }
    }
}

enum class Severity { INFO, WARNING, ERROR }

/**
 * Stable diagnostic identifiers. [contractCategory] maps each one onto the ENGINE_CONTRACT
 * section 8 taxonomy without changing what an existing category means.
 */
enum class DiagnosticCode(
    val contractCategory: String,
    val fallbackText: String,
    val defaultSeverity: Severity = Severity.ERROR,
) {
    LEX_UNEXPECTED_CHAR("INPUT_ILLEGAL_CHARACTER", "This character is not part of an expression."),
    LEX_INVALID_DECIMAL("NUMBER_MALFORMED", "This number is malformed."),
    LEX_UNSUPPORTED_UNICODE("INPUT_ILLEGAL_CHARACTER", "This non-ASCII character is not supported."),
    LEX_EMPTY_INPUT("INPUT_EMPTY", "The expression is empty."),
    PARSE_UNEXPECTED_TOKEN("SYNTAX_UNEXPECTED_TOKEN", "This symbol is not expected here."),
    PARSE_UNCLOSED_PAREN("DELIMITER_UNBALANCED", "This parenthesis is not closed."),
    PARSE_TRAILING_TOKENS("SYNTAX_UNEXPECTED_TOKEN", "There is extra input after the expression."),
    PARSE_INCOMPLETE_EXPR("SYNTAX_UNEXPECTED_TOKEN", "The expression is incomplete."),
    SEM_UNKNOWN_FUNCTION("UNKNOWN_FUNCTION", "Functions are not supported in this version."),
    SEM_UNSUPPORTED_OPERATOR("OPERATION_UNSUPPORTED", "This operator is not supported in this version."),
    SEM_AMBIGUOUS_INPUT("SYNTAX_UNEXPECTED_TOKEN", "A comma is ambiguous. Write numbers without separators."),
    SEM_NON_INTEGER_EXPONENT("OPERATION_UNSUPPORTED", "Only integer exponents are supported."),
    SEM_NON_TERMINATING_DECIMAL("OPERATION_UNSUPPORTED", "This value has no finite decimal form."),
    ARITH_DIVISION_BY_ZERO("DIVISION_BY_ZERO", "Division by zero is undefined."),
    ARITH_ZERO_TO_NEG("DIVISION_BY_ZERO", "Zero cannot be raised to a negative power."),
    ARITH_ZERO_TO_ZERO("INDETERMINATE_FORM", "Zero to the power zero is treated as undefined."),
    ARITH_OVERFLOW_LIMIT("OVERFLOW", "A value exceeded the supported size."),
    LIMIT_INPUT_LENGTH("BUDGET_INPUT", "The expression is too long."),
    LIMIT_DIGITS("BUDGET_PRECISION", "A number has too many digits."),
    LIMIT_EXPONENT("BUDGET_PRECISION", "The exponent is too large."),
    LIMIT_TOKENS("BUDGET_INPUT", "The expression has too many symbols."),
    LIMIT_NESTING("BUDGET_DEPTH", "Parentheses are nested too deeply."),
    LIMIT_AST_DEPTH("BUDGET_DEPTH", "The expression is too deep."),
    LIMIT_AST_NODES("BUDGET_MEMORY", "The expression has too many parts."),
    LIMIT_BIT_LENGTH("BUDGET_PRECISION", "A number would exceed the supported size."),
    LIMIT_OPERATIONS("BUDGET_ITERATIONS", "The calculation needs too many operations."),
    LIMIT_ITERATIONS("BUDGET_ITERATIONS", "The calculation needs too many steps."),
    LIMIT_RESULT_SIZE("BUDGET_MEMORY", "The result is too long to show."),
    LIMIT_TRACE_SIZE("BUDGET_MEMORY", "The solution steps are too long to keep."),
    LIMIT_DEADLINE("BUDGET_TIME", "The calculation took too long."),
    LIMIT_MEMORY("BUDGET_MEMORY", "The calculation needs too much working space."),
    LIMIT_CONCURRENCY("BUDGET_CONCURRENCY", "Too many calculations are already running."),
    VERIFY_MISMATCH("INTERNAL_ERROR", "An internal check disagreed, so no result is shown."),
    VERIFY_UNAVAILABLE("VERIFICATION", "The result could not be checked.", Severity.WARNING),
    VERIFY_INCONCLUSIVE("VERIFICATION", "The check could not reach a conclusion.", Severity.WARNING),
    VERIFY_NOT_RUN("VERIFICATION", "The result was not checked.", Severity.INFO),
    TRACE_UNAVAILABLE("TRACE", "Solution steps are not available.", Severity.INFO),
    TRACE_LIMIT("BUDGET_MEMORY", "The solution steps were too long, so none are shown.", Severity.WARNING),
    TRACE_ORIGIN_INVALID("INTERNAL_ERROR", "A solution step did not come from the calculation."),
    CANCELLED("CANCELLED", "The calculation was cancelled.", Severity.INFO),
    INTERNAL_ERROR("INTERNAL_ERROR", "Something went wrong inside the calculator."),
    SEM_UNKNOWN_NAME("UNKNOWN_IDENTIFIER", "This name is not supported."),
    SEM_MISSING_BINDING("MISSING_BINDING", "This value has not been set."),
    SEM_BINDING_REFERENCE_REQUIRED("SYNTAX_UNEXPECTED_TOKEN", "This calculation requires a named value."),
    TRACE_BINDING_UNAVAILABLE("TRACE", "Solution steps for named values are not available yet.", Severity.INFO),
    TRACE_BINDING_UNSUPPORTED("OPERATION_UNSUPPORTED", "Required solution steps for named values are not supported yet."),
}

class Diagnostic(
    val code: DiagnosticCode,
    val span: SourceSpan? = null,
    arguments: Map<String, String> = emptyMap(),
    val severity: Severity = code.defaultSeverity,
) {
    val arguments: Map<String, String> = arguments.snapshot()

    /** Localization key; [fallbackText] is the safe English default. */
    val messageKey: String get() = "diagnostic." + code.name.lowercase(Locale.ROOT)
    val fallbackText: String get() = code.fallbackText

    override fun equals(other: Any?): Boolean =
        other is Diagnostic && code == other.code && span == other.span &&
            arguments == other.arguments && severity == other.severity

    override fun hashCode(): Int = 31 * (31 * code.hashCode() + span.hashCode()) + arguments.hashCode()

    override fun toString(): String = "$code${span?.let { "[${it.start},${it.end})" } ?: ""}$arguments"
}
