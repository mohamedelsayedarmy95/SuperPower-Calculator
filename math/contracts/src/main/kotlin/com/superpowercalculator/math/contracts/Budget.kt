package com.superpowercalculator.math.contracts

/**
 * Resource limits for one request. The defaults are the production maxima; a caller may only
 * lower them, so a budget that exists is always safe to run.
 */
data class Budget(
    val maxInputUnits: Int = MAX_INPUT_UNITS,
    val maxDigitsPerLiteral: Int = MAX_DIGITS_PER_LITERAL,
    val maxAbsExponent: Int = MAX_ABS_EXPONENT,
    val maxTokens: Int = MAX_TOKENS,
    val maxParenDepth: Int = MAX_PAREN_DEPTH,
    val maxAstDepth: Int = MAX_AST_DEPTH,
    val maxAstNodes: Int = MAX_AST_NODES,
    val maxBitLength: Int = MAX_BIT_LENGTH,
    val maxOperations: Int = MAX_OPERATIONS,
    val maxIterations: Int = MAX_ITERATIONS,
    val maxResultUnits: Int = MAX_RESULT_UNITS,
    val maxTraceSteps: Int = MAX_TRACE_STEPS,
    val maxTracePayloadUnits: Int = MAX_TRACE_PAYLOAD_UNITS,
    val maxVerificationOperations: Int = MAX_VERIFICATION_OPERATIONS,
    val deadlineMillis: Long = MAX_DEADLINE_MILLIS,
    val maxWorkspaceUnits: Int = MAX_WORKSPACE_UNITS,
    val maxVerificationIterations: Int = MAX_VERIFICATION_ITERATIONS,
    val maxVerificationBits: Int = MAX_VERIFICATION_BITS,
) {
    init {
        requireWithin("maxInputUnits", maxInputUnits.toLong(), MAX_INPUT_UNITS.toLong())
        requireWithin("maxDigitsPerLiteral", maxDigitsPerLiteral.toLong(), MAX_DIGITS_PER_LITERAL.toLong())
        requireWithin("maxAbsExponent", maxAbsExponent.toLong(), MAX_ABS_EXPONENT.toLong())
        requireWithin("maxTokens", maxTokens.toLong(), MAX_TOKENS.toLong())
        requireWithin("maxParenDepth", maxParenDepth.toLong(), MAX_PAREN_DEPTH.toLong())
        requireWithin("maxAstDepth", maxAstDepth.toLong(), MAX_AST_DEPTH.toLong())
        requireWithin("maxAstNodes", maxAstNodes.toLong(), MAX_AST_NODES.toLong())
        requireWithin("maxBitLength", maxBitLength.toLong(), MAX_BIT_LENGTH.toLong())
        requireWithin("maxOperations", maxOperations.toLong(), MAX_OPERATIONS.toLong())
        requireWithin("maxIterations", maxIterations.toLong(), MAX_ITERATIONS.toLong())
        requireWithin("maxResultUnits", maxResultUnits.toLong(), MAX_RESULT_UNITS.toLong())
        requireWithin("maxTraceSteps", maxTraceSteps.toLong(), MAX_TRACE_STEPS.toLong())
        requireWithin("maxTracePayloadUnits", maxTracePayloadUnits.toLong(), MAX_TRACE_PAYLOAD_UNITS.toLong())
        requireWithin(
            "maxVerificationOperations",
            maxVerificationOperations.toLong(),
            MAX_VERIFICATION_OPERATIONS.toLong(),
        )
        requireWithin("deadlineMillis", deadlineMillis, MAX_DEADLINE_MILLIS)
        requireWithin("maxWorkspaceUnits", maxWorkspaceUnits.toLong(), MAX_WORKSPACE_UNITS.toLong())
        requireWithin(
            "maxVerificationIterations",
            maxVerificationIterations.toLong(),
            MAX_VERIFICATION_ITERATIONS.toLong(),
        )
        requireWithin("maxVerificationBits", maxVerificationBits.toLong(), MAX_VERIFICATION_BITS.toLong())
    }

    companion object {
        /** Bounds the lexer before it starts. Boundary: ParserLimitTest. */
        const val MAX_INPUT_UNITS = 4096

        /** Bounds decimal construction. Boundary: ParserLimitTest. */
        const val MAX_DIGITS_PER_LITERAL = 1024

        /** Bounds the work of a power. Boundary: AdversarialBoundaryTest, EngineLimitTest. */
        const val MAX_ABS_EXPONENT = 1000

        /** Bounds token storage. Boundary: ParserLimitTest. */
        const val MAX_TOKENS = 2048

        /** Bounds grouping. Boundary: ParserLimitTest. */
        const val MAX_PAREN_DEPTH = 64

        /**
         * 4096 rather than 64 so ordinary left-associative chains are accepted (decision D-03).
         * Traversals are iterative. Boundary, with a lowered cap: ParserLimitTest.
         */
        const val MAX_AST_DEPTH = 4096

        /** Bounds tree allocation. Boundary, with a lowered cap: ParserLimitTest. */
        const val MAX_AST_NODES = 4096

        /** Bounds each component, about 2467 digits. Boundary: AdversarialBoundaryTest. */
        const val MAX_BIT_LENGTH = Rational.MAX_COMPONENT_BITS

        /** Bounds arithmetic work. Boundary, with a lowered cap: EngineLimitTest. */
        const val MAX_OPERATIONS = 10_000

        /** Bounds the engine's own loops. Boundary, with a lowered cap: ParserLimitTest. */
        const val MAX_ITERATIONS = 100_000

        /** Bounds rendered text. Boundary: EngineLimitTest. */
        const val MAX_RESULT_UNITS = ExactDecimal.MAX_LENGTH

        /** Bounds the number of trace steps. Boundary: TraceIntegrityTest. */
        const val MAX_TRACE_STEPS = 1024

        /**
         * Caps retained trace content, which a step count alone does not bound (decision D-33).
         * Boundary, with a lowered cap: TraceIntegrityTest.
         */
        const val MAX_TRACE_PAYLOAD_UNITS = 65_536

        /**
         * The verifier's own integer operations, so checking cannot spend the evaluator's.
         * Reading a literal costs two for each digit after the first, so a large enough
         * expression of legal size can run out and is then reported as unchecked.
         * Boundary, at this cap and lowered: VerifierBudgetTest.
         */
        const val MAX_VERIFICATION_OPERATIONS = 10_000

        /** The verifier's own loop passes. Boundary, with a lowered cap: VerifierBudgetTest. */
        const val MAX_VERIFICATION_ITERATIONS = 100_000

        /**
         * Largest integer the verifier may build: a sum of two cross products of canonical
         * components. Boundary, with a lowered cap: VerifierBudgetTest.
         */
        const val MAX_VERIFICATION_BITS = 3 * Rational.MAX_COMPONENT_BITS + 2

        /**
         * Logical working space, see [WorkspaceUnits]. It is not a heap limit.
         * Boundary, with a lowered cap: ResourceGovernanceTest.
         */
        const val MAX_WORKSPACE_UNITS = 16_777_216

        /** A cooperative safety net, not a real-time promise. Boundary: EngineLimitTest. */
        const val MAX_DEADLINE_MILLIS = 5_000L
    }
}

private fun requireWithin(name: String, value: Long, maximum: Long) {
    require(value in 0..maximum) { "$name must be between 0 and $maximum" }
}

/** Where in the pipeline something happened. */
enum class Stage { INPUT, LEXING, PARSING, EVALUATION, VERIFICATION, FORMATTING, TRACE, COMPLETION }

enum class LimitKind(val code: DiagnosticCode) {
    INPUT_LENGTH(DiagnosticCode.LIMIT_INPUT_LENGTH),
    DIGITS(DiagnosticCode.LIMIT_DIGITS),
    EXPONENT(DiagnosticCode.LIMIT_EXPONENT),
    TOKENS(DiagnosticCode.LIMIT_TOKENS),
    NESTING(DiagnosticCode.LIMIT_NESTING),
    AST_DEPTH(DiagnosticCode.LIMIT_AST_DEPTH),
    AST_NODES(DiagnosticCode.LIMIT_AST_NODES),
    BIT_LENGTH(DiagnosticCode.LIMIT_BIT_LENGTH),
    OPERATIONS(DiagnosticCode.LIMIT_OPERATIONS),
    ITERATIONS(DiagnosticCode.LIMIT_ITERATIONS),
    RESULT_SIZE(DiagnosticCode.LIMIT_RESULT_SIZE),
    TRACE_STEPS(DiagnosticCode.LIMIT_TRACE_SIZE),
    TRACE_PAYLOAD(DiagnosticCode.LIMIT_TRACE_SIZE),
    DEADLINE(DiagnosticCode.LIMIT_DEADLINE),
    MEMORY(DiagnosticCode.LIMIT_MEMORY),
    CONCURRENCY(DiagnosticCode.LIMIT_CONCURRENCY),
}

/** Whether [LimitBreach.observed] was measured or conservatively predicted before allocating. */
enum class Measurement { OBSERVED, PREDICTED }

data class LimitBreach(
    val kind: LimitKind,
    val limit: Long,
    val observed: Long,
    val measurement: Measurement,
    val stage: Stage,
)
