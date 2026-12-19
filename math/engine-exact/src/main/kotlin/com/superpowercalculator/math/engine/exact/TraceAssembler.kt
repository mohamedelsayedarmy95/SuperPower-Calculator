package com.superpowercalculator.math.engine.exact

import com.superpowercalculator.math.contracts.InvocationContext
import com.superpowercalculator.math.contracts.LimitKind
import com.superpowercalculator.math.contracts.Rational
import com.superpowercalculator.math.contracts.Stage
import com.superpowercalculator.math.contracts.StepVerification
import com.superpowercalculator.math.contracts.TraceOperand
import com.superpowercalculator.math.contracts.TraceStep
import com.superpowercalculator.math.contracts.VerificationDisposition
import com.superpowercalculator.math.contracts.VerificationMethod
import com.superpowercalculator.math.contracts.VerificationScope
import com.superpowercalculator.math.contracts.WorkspaceUnits
import java.math.BigInteger

internal sealed class TraceOutcome {
    class Complete(val steps: List<TraceStep>) : TraceOutcome()

    class TooLarge(val kind: LimitKind, val limit: Int, val observed: Long) : TraceOutcome()
}

/**
 * Turns recorded execution events into steps. Nothing is recomputed: every value is the one the
 * evaluator produced. A trace is complete or absent.
 *
 * Payload units, charged before a step is kept: 16 per step, 4 per operand reference, the size of
 * each operand value that no earlier step produced, the size of the result, and 4 per condition.
 * A value's size is the upper bound on its numerator and denominator digits plus 2.
 */
internal class TraceAssembler(
    private val evaluation: Evaluation,
    private val verified: Boolean,
    private val context: InvocationContext,
) {
    fun assemble(): TraceOutcome {
        val maxSteps = context.budget.maxTraceSteps
        if (evaluation.events.size > maxSteps) {
            return TraceOutcome.TooLarge(LimitKind.TRACE_STEPS, maxSteps, evaluation.events.size.toLong())
        }
        val maxPayload = context.budget.maxTracePayloadUnits
        val stepOfNode = HashMap<Int, Int>()
        val steps = ArrayList<TraceStep>()
        var payload = 0L
        for (event in evaluation.events) {
            context.iterate(Stage.TRACE)
            val operands = operandsOf(event.node).map {
                TraceOperand(valueAt(it.index), it.span, stepOfNode[it.index])
            }
            val result = valueAt(event.node.index)
            payload += STEP_UNITS + CONDITION_UNITS * event.conditions.size + sizeOf(result) +
                operands.sumOf { REFERENCE_UNITS + if (it.stepIndex == null) sizeOf(it.value) else 0 }
            if (payload > maxPayload) {
                return TraceOutcome.TooLarge(LimitKind.TRACE_PAYLOAD, maxPayload, payload)
            }
            // The step, its operand references and its conditions; the values are already charged.
            val workspace = 2 * WorkspaceUnits.RECORD + operands.size * WorkspaceUnits.RECORD +
                event.conditions.size * WorkspaceUnits.REFERENCE
            context.retain(Stage.TRACE, workspace)
            stepOfNode[event.node.index] = steps.size
            steps.add(
                TraceStep(
                    stepIndex = steps.size,
                    rule = event.rule,
                    operands = operands,
                    result = result,
                    sourceSpan = event.node.span,
                    conditions = event.conditions,
                    verification = stepVerification(),
                ),
            )
        }
        return TraceOutcome.Complete(steps)
    }

    private fun stepVerification(): StepVerification =
        if (verified) {
            StepVerification(
                VerificationDisposition.VERIFIED_EXACT,
                VerificationMethod.INDEPENDENT_REIMPLEMENTATION,
                VerificationScope.NODE,
            )
        } else {
            StepVerification(VerificationDisposition.NOT_CHECKED, null, VerificationScope.NONE)
        }

    private fun sizeOf(value: Rational): Long = digitBound(value.numerator) + digitBound(value.denominator) + 2

    /** At least the number of decimal digits, from the bit length (log10 2 is 0.30103). */
    private fun digitBound(value: BigInteger): Long = value.abs().bitLength() * 30_103L / 100_000 + 1

    private fun valueAt(index: Int): Rational = checkNotNull(evaluation.values[index]) { "node has no value" }

    private companion object {
        const val STEP_UNITS = 16L
        const val REFERENCE_UNITS = 4L
        const val CONDITION_UNITS = 4L
    }
}
