package com.superpowercalculator.math.engine.exact

import com.superpowercalculator.math.contracts.Diagnostic
import com.superpowercalculator.math.contracts.ExactBindingSnapshot
import com.superpowercalculator.math.contracts.InvocationContext
import com.superpowercalculator.math.contracts.Rational
import com.superpowercalculator.math.contracts.Stage
import com.superpowercalculator.math.contracts.TraceCondition
import com.superpowercalculator.math.contracts.TraceRule
import com.superpowercalculator.math.contracts.WorkspaceUnits
import com.superpowercalculator.math.parser.BinaryOperator
import com.superpowercalculator.math.parser.Expr
import com.superpowercalculator.math.parser.UnaryOperator
import java.math.BigInteger

/** One operation as it actually ran: the only source a trace is built from. */
internal class ExecutionEvent(
    val node: Expr,
    val rule: TraceRule,
    val conditions: List<TraceCondition> = emptyList(),
)

/** [values] holds one value per node at [Expr.index]; [events] is in execution order. */
internal class Evaluation(val values: Array<Rational?>, val events: List<ExecutionEvent>)

/** The direct operands of a node, in source order. */
internal fun operandsOf(node: Expr): List<Expr> = when (node) {
    is Expr.UnaryOp -> listOf(node.operand)
    is Expr.BinaryOp -> listOf(node.left, node.right)
    is Expr.IntegerLiteral, is Expr.DecimalLiteral, is Expr.BindingReference -> emptyList()
}

/** Evaluates one tree, left operand first, with an explicit stack. Use once. */
internal class Evaluator(
    private val nodeCount: Int,
    private val context: InvocationContext,
    private val bindings: ExactBindingSnapshot? = null,
) {
    private val arithmetic = ExactArithmetic(context)

    // No operation builds an integer wider than the sum inside an addition.
    private val envelope = WorkspaceUnits.operation(2L * context.budget.maxBitLength + 1)
    private lateinit var values: Array<Rational?>
    private val events = ArrayList<ExecutionEvent>()

    fun evaluate(root: Expr): Evaluation {
        // Per node: its value slot, its place on the stack and its execution event.
        val perNode = 2 * WorkspaceUnits.REFERENCE + WorkspaceUnits.RECORD
        context.retain(Stage.EVALUATION, perNode * nodeCount)
        values = arrayOfNulls(nodeCount)
        val pending = ArrayList<Expr>()
        pending.add(root)
        while (pending.isNotEmpty()) {
            context.iterate(Stage.EVALUATION)
            val node = pending.last()
            val missing = operandsOf(node).filter { values[it.index] == null }
            if (missing.isEmpty()) {
                pending.removeAt(pending.lastIndex)
                // Held while the value is built and until it has its own charge.
                context.reserve(Stage.EVALUATION, envelope) {
                    val value = valueAt(node)
                    context.retain(Stage.EVALUATION, WorkspaceUnits.rational(value))
                    values[node.index] = value
                }
            } else {
                pending.addAll(missing.asReversed())
            }
        }
        return Evaluation(values, events)
    }

    private fun valueAt(node: Expr): Rational =
        try {
            when (node) {
                is Expr.IntegerLiteral -> arithmetic.admit(Rational.of(node.value, BigInteger.ONE))
                is Expr.DecimalLiteral -> decimal(node)
                is Expr.BindingReference -> binding(node)
                is Expr.UnaryOp -> unary(node)
                is Expr.BinaryOp -> binary(node)
            }
        } catch (rejected: OperationRejected) {
            throw EvaluationRejected(rejected.state, Diagnostic(rejected.code, node.span))
        }

    private fun binding(node: Expr.BindingReference): Rational {
        context.chargeOperation(Stage.EVALUATION)
        val entry = checkNotNull(bindings?.get(node.slot)) { "missing preflight binding" }
        return arithmetic.admit(entry.value)
    }

    private fun decimal(node: Expr.DecimalLiteral): Rational {
        val value = arithmetic.admit(node.exact)
        events.add(ExecutionEvent(node, TraceRule.DECIMAL_TO_RATIONAL))
        return value
    }

    /**
     * T7: stacked signs compose by parity. Nothing is folded: each sign runs as its own step,
     * minus negating only the numerator, so the result is negative for an odd count of minus
     * signs on a positive operand. Tests: UnarySignTest, TraceIntegrityTest.
     */
    private fun unary(node: Expr.UnaryOp): Rational {
        context.chargeOperation(Stage.EVALUATION)
        val operand = valueOf(node.operand)
        val negates = node.op == UnaryOperator.MINUS
        events.add(ExecutionEvent(node, if (negates) TraceRule.UNARY_MINUS else TraceRule.UNARY_PLUS))
        return if (negates) arithmetic.negate(operand) else operand
    }

    private fun binary(node: Expr.BinaryOp): Rational {
        context.chargeOperation(Stage.EVALUATION)
        val left = valueOf(node.left)
        val right = valueOf(node.right)
        val result = when (node.op) {
            BinaryOperator.ADD -> arithmetic.add(left, right)
            BinaryOperator.SUB -> arithmetic.subtract(left, right)
            BinaryOperator.MUL -> arithmetic.multiply(left, right)
            BinaryOperator.DIV -> arithmetic.divide(left, right)
            BinaryOperator.POW -> arithmetic.power(left, right)
        }
        events.add(eventFor(node, left, right))
        return result
    }

    /** Called only after the operation succeeded, so the conditions it names did hold. */
    private fun eventFor(node: Expr.BinaryOp, left: Rational, right: Rational): ExecutionEvent = when (node.op) {
        BinaryOperator.ADD -> ExecutionEvent(node, TraceRule.ADD_LCM)
        BinaryOperator.SUB -> ExecutionEvent(node, TraceRule.SUBTRACT_LCM)
        BinaryOperator.MUL -> ExecutionEvent(node, TraceRule.MULTIPLY_CROSS_CANCEL)
        BinaryOperator.DIV ->
            ExecutionEvent(node, TraceRule.DIVIDE_BY_RECIPROCAL, listOf(TraceCondition.DIVISOR_NONZERO))
        BinaryOperator.POW -> powerEvent(node, left, right)
    }

    private fun powerEvent(node: Expr.BinaryOp, base: Rational, exponent: Rational): ExecutionEvent {
        val bounded = TraceCondition.EXPONENT_IS_BOUNDED_INTEGER
        val nonzeroBase = listOf(bounded, TraceCondition.BASE_NONZERO)
        return when {
            base.numerator.signum() == 0 -> ExecutionEvent(node, TraceRule.POWER_ZERO_BASE, listOf(bounded))
            exponent.numerator.signum() == 0 -> ExecutionEvent(node, TraceRule.POWER_ZERO_EXPONENT, nonzeroBase)
            exponent.numerator.signum() < 0 -> ExecutionEvent(node, TraceRule.POWER_NEGATIVE, nonzeroBase)
            else -> ExecutionEvent(node, TraceRule.POWER_POSITIVE, listOf(bounded))
        }
    }

    private fun valueOf(node: Expr): Rational = checkNotNull(values[node.index]) { "operand not evaluated" }
}
