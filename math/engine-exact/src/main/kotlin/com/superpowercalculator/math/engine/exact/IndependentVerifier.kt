package com.superpowercalculator.math.engine.exact

import com.superpowercalculator.math.contracts.InvocationContext
import com.superpowercalculator.math.contracts.Operation
import com.superpowercalculator.math.contracts.Rational
import com.superpowercalculator.math.contracts.SourceSpan
import com.superpowercalculator.math.contracts.Stage
import com.superpowercalculator.math.contracts.VerificationCheck
import com.superpowercalculator.math.contracts.VerificationMethod
import com.superpowercalculator.math.parser.BinaryOperator
import com.superpowercalculator.math.parser.Expr
import com.superpowercalculator.math.parser.UnaryOperator
import java.math.BigInteger

/**
 * Checks every node's value by a second route: each rule is restated as an equation between
 * integers and tested by cross-multiplication, without reducing anything, and powers use the
 * JDK's own exponentiation.
 *
 * It does not share the evaluator's arithmetic. It does share the parsed tree and BigInteger,
 * so a parsing error or a defect in BigInteger would be invisible to it.
 */
internal object IndependentVerifier : Verifier {
    override fun verify(input: VerificationInput, context: InvocationContext): VerificationOutcome =
        Verification(input, context).run()
}

private class Verification(
    private val input: VerificationInput,
    private val context: InvocationContext,
) {
    private val checks = ArrayList<VerificationCheck>()

    fun run(): VerificationOutcome {
        for (node in childrenFirst(input.root)) {
            if (exhausted()) return VerificationOutcome.Unavailable(checks)
            val holds = satisfies(node, valueOf(node))
            record(VerificationMethod.INDEPENDENT_REIMPLEMENTATION, operationOf(node), node.span, holds)
            if (!holds) return VerificationOutcome.Mismatch(checks)
        }
        if (exhausted()) return VerificationOutcome.Unavailable(checks)
        val published = input.published == valueOf(input.root) && isCanonical(input.published)
        record(VerificationMethod.STRUCTURAL_CHECK, Operation.CANONICAL_FORM, input.root.span, published)
        return if (published) VerificationOutcome.Passed(checks) else VerificationOutcome.Mismatch(checks)
    }

    /** One check per node and one for the published form, against the verifier's own budget. */
    private fun exhausted(): Boolean {
        context.checkpoint(Stage.VERIFICATION)
        return checks.size >= context.budget.maxVerificationOperations
    }

    private fun record(method: VerificationMethod, operation: Operation, span: SourceSpan, passed: Boolean) {
        checks.add(VerificationCheck(method, operation, span, passed))
    }

    /** Post-order with an explicit stack: the reverse of a root, right, left walk. */
    private fun childrenFirst(root: Expr): List<Expr> {
        val order = ArrayList<Expr>()
        val pending = ArrayList<Expr>()
        pending.add(root)
        while (pending.isNotEmpty()) {
            context.checkpoint(Stage.VERIFICATION)
            val node = pending.removeAt(pending.lastIndex)
            order.add(node)
            pending.addAll(operandsOf(node))
        }
        order.reverse()
        return order
    }

    private fun satisfies(node: Expr, value: Rational): Boolean = when (node) {
        is Expr.IntegerLiteral -> equalsRatio(value, fromDigits(node.raw), BigInteger.ONE)
        is Expr.DecimalLiteral -> matchesDecimal(node, value)
        is Expr.UnaryOp -> matchesUnary(node.op, valueOf(node.operand), value)
        is Expr.BinaryOp -> matchesBinary(node.op, valueOf(node.left), valueOf(node.right), value)
    }

    private fun matchesDecimal(node: Expr.DecimalLiteral, value: Rational): Boolean {
        val fractionDigits = node.raw.length - node.raw.indexOf('.') - 1
        return equalsRatio(value, fromDigits(node.raw), BigInteger.TEN.pow(fractionDigits))
    }

    /** The integer the digits spell, ignoring any decimal point (Horner's scheme). */
    private fun fromDigits(text: String): BigInteger =
        text.fold(BigInteger.ZERO) { total, character ->
            if (character == '.') {
                total
            } else {
                total.multiply(BigInteger.TEN).add(BigInteger.valueOf((character - '0').toLong()))
            }
        }

    private fun matchesUnary(op: UnaryOperator, operand: Rational, value: Rational): Boolean {
        val numerator = if (op == UnaryOperator.MINUS) operand.numerator.negate() else operand.numerator
        return equalsRatio(value, numerator, operand.denominator)
    }

    private fun matchesBinary(op: BinaryOperator, left: Rational, right: Rational, value: Rational): Boolean {
        val a = left.numerator
        val b = left.denominator
        val c = right.numerator
        val d = right.denominator
        return when (op) {
            BinaryOperator.ADD -> equalsRatio(value, a * d + c * b, b * d)
            BinaryOperator.SUB -> equalsRatio(value, a * d - c * b, b * d)
            BinaryOperator.MUL -> equalsRatio(value, a * c, b * d)
            BinaryOperator.DIV -> c.signum() != 0 && equalsRatio(value, a * d, b * c)
            BinaryOperator.POW -> matchesPower(left, right, value)
        }
    }

    private fun matchesPower(base: Rational, exponent: Rational, value: Rational): Boolean {
        val limit = BigInteger.valueOf(context.budget.maxAbsExponent.toLong())
        if (!exponent.isInteger || exponent.numerator.abs() > limit) return false
        val k = exponent.numerator.toInt()
        if (base.numerator.signum() == 0) return k > 0 && value.numerator.signum() == 0
        val m = if (k < 0) -k else k
        if (!fits(base.numerator.abs(), m) || !fits(base.denominator, m)) return false
        val numerator = base.numerator.pow(m)
        val denominator = base.denominator.pow(m)
        return if (k >= 0) {
            equalsRatio(value, numerator, denominator)
        } else {
            equalsRatio(value, denominator, numerator)
        }
    }

    /** Keeps the JDK power bounded: a value that cannot fit was never produced correctly. */
    private fun fits(magnitude: BigInteger, m: Int): Boolean =
        m.toLong() * (magnitude.bitLength() - 1) + 1 <= context.budget.maxBitLength

    /** value == numerator / denominator, by cross-multiplication; either side may be unreduced. */
    private fun equalsRatio(value: Rational, numerator: BigInteger, denominator: BigInteger): Boolean =
        value.numerator * denominator == numerator * value.denominator

    private fun isCanonical(value: Rational): Boolean =
        value.denominator.signum() > 0 && value.numerator.gcd(value.denominator) == BigInteger.ONE

    private fun operationOf(node: Expr): Operation = when (node) {
        is Expr.IntegerLiteral -> Operation.INTEGER_LITERAL
        is Expr.DecimalLiteral -> Operation.DECIMAL_LITERAL
        is Expr.UnaryOp -> if (node.op == UnaryOperator.MINUS) Operation.UNARY_MINUS else Operation.UNARY_PLUS
        is Expr.BinaryOp -> when (node.op) {
            BinaryOperator.ADD -> Operation.ADD
            BinaryOperator.SUB -> Operation.SUBTRACT
            BinaryOperator.MUL -> Operation.MULTIPLY
            BinaryOperator.DIV -> Operation.DIVIDE
            BinaryOperator.POW -> Operation.POWER
        }
    }

    private fun valueOf(node: Expr): Rational = checkNotNull(input.values[node.index]) { "node has no value" }
}
