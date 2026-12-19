package com.superpowercalculator.math.contracts

/** NONE keeps nothing; OPTIONAL drops the trace if it is too large; REQUIRED then fails. */
enum class TraceMode { NONE, OPTIONAL, REQUIRED }

/** Rules the exact engine really executes. An identifier never changes its meaning. */
enum class TraceRule(val id: String, val version: Int, val operation: Operation) {
    DECIMAL_TO_RATIONAL("decimal.to-rational", 1, Operation.DECIMAL_LITERAL),
    UNARY_PLUS("T7.unary-plus", 1, Operation.UNARY_PLUS),
    UNARY_MINUS("T7.unary-minus", 1, Operation.UNARY_MINUS),
    ADD_LCM("T3.add-lcm", 1, Operation.ADD),
    SUBTRACT_LCM("T3.subtract-lcm", 1, Operation.SUBTRACT),
    MULTIPLY_CROSS_CANCEL("T2.multiply-cross-cancel", 1, Operation.MULTIPLY),
    DIVIDE_BY_RECIPROCAL("T5.divide-by-reciprocal", 1, Operation.DIVIDE),
    POWER_POSITIVE("T4.power-positive", 1, Operation.POWER),
    POWER_NEGATIVE("T6.power-negative", 1, Operation.POWER),
    POWER_ZERO_EXPONENT("power.zero-exponent", 1, Operation.POWER),
    POWER_ZERO_BASE("power.zero-base", 1, Operation.POWER),
}

/** Preconditions that held when a rule was applied. */
enum class TraceCondition { DIVISOR_NONZERO, BASE_NONZERO, EXPONENT_IS_BOUNDED_INTEGER }

enum class Exactness { EXACT }

/** A value a step consumed; [stepIndex] is the step that produced it, if any did. */
data class TraceOperand(val value: Rational, val span: SourceSpan, val stepIndex: Int?) {
    init {
        require(stepIndex == null || stepIndex >= 0) { "operand step index must not be negative" }
    }
}

data class StepVerification(
    val disposition: VerificationDisposition,
    val method: VerificationMethod?,
    val scope: VerificationScope,
)

/** One operation as the engine performed it. [operands] are in source order. */
class TraceStep(
    val stepIndex: Int,
    val rule: TraceRule,
    operands: List<TraceOperand>,
    val result: Rational,
    val sourceSpan: SourceSpan,
    conditions: List<TraceCondition> = emptyList(),
    assumptions: List<Assumption> = emptyList(),
    val verification: StepVerification,
    limitations: List<String> = emptyList(),
    val exactness: Exactness = Exactness.EXACT,
) {
    val operands: List<TraceOperand> = operands.snapshot()
    val conditions: List<TraceCondition> = conditions.snapshot()
    val assumptions: List<Assumption> = assumptions.snapshot()
    val limitations: List<String> = limitations.snapshot()

    init {
        require(stepIndex >= 0) { "step index must not be negative" }
        require(this.operands.all { it.stepIndex == null || it.stepIndex in 0 until stepIndex }) {
            "a step can only consume earlier steps"
        }
    }
}

/** Either the complete trace or a reason there is none; never a partial one. */
sealed class Trace {
    class Available(steps: List<TraceStep>) : Trace() {
        val steps: List<TraceStep> = steps.snapshot()

        init {
            require(this.steps.indices.all { this.steps[it].stepIndex == it }) { "steps must be complete and ordered" }
        }
    }

    data class Unavailable(val reason: Diagnostic) : Trace()

    companion object {
        val NOT_REQUESTED = Unavailable(Diagnostic(DiagnosticCode.TRACE_UNAVAILABLE))
    }
}
