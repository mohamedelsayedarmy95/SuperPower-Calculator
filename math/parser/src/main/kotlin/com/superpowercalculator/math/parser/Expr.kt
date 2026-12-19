package com.superpowercalculator.math.parser

import com.superpowercalculator.math.contracts.Rational
import com.superpowercalculator.math.contracts.SourceSpan
import java.math.BigInteger

enum class UnaryOperator { PLUS, MINUS }

enum class BinaryOperator { ADD, SUB, MUL, DIV, POW }

/**
 * Immutable expression tree, built only by [ExpressionParser].
 *
 * [index] is the construction order, so every child has a smaller index than its parent. [span]
 * excludes surrounding parentheses, which are kept in [groupingSpans] innermost first. Nodes keep
 * identity equality and a shallow toString: generated recursive members would overflow the call
 * stack on a long chain.
 */
sealed class Expr {
    abstract val index: Int
    abstract val span: SourceSpan
    abstract val groupingSpans: List<SourceSpan>

    /** Nodes on the longest path from this node to a leaf. */
    abstract val depth: Int

    /** The source range of the node together with its parentheses. */
    val extent: SourceSpan get() = groupingSpans.lastOrNull() ?: span

    internal abstract fun grouped(parentheses: SourceSpan): Expr

    final override fun toString(): String = "${javaClass.simpleName}#$index[${span.start},${span.end})"

    class IntegerLiteral internal constructor(
        override val index: Int,
        val raw: String,
        val value: BigInteger,
        override val span: SourceSpan,
        override val groupingSpans: List<SourceSpan> = emptyList(),
    ) : Expr() {
        override val depth: Int get() = 1

        override fun grouped(parentheses: SourceSpan) =
            IntegerLiteral(index, raw, value, span, groupingSpans + parentheses)
    }

    /** [raw] keeps the written spelling; [exact] is its value. */
    class DecimalLiteral internal constructor(
        override val index: Int,
        val raw: String,
        val exact: Rational,
        override val span: SourceSpan,
        override val groupingSpans: List<SourceSpan> = emptyList(),
    ) : Expr() {
        override val depth: Int get() = 1

        override fun grouped(parentheses: SourceSpan) =
            DecimalLiteral(index, raw, exact, span, groupingSpans + parentheses)
    }

    class UnaryOp internal constructor(
        override val index: Int,
        val op: UnaryOperator,
        val operand: Expr,
        override val span: SourceSpan,
        override val groupingSpans: List<SourceSpan> = emptyList(),
    ) : Expr() {
        override val depth: Int = operand.depth + 1

        override fun grouped(parentheses: SourceSpan) =
            UnaryOp(index, op, operand, span, groupingSpans + parentheses)
    }

    class BinaryOp internal constructor(
        override val index: Int,
        val op: BinaryOperator,
        val left: Expr,
        val right: Expr,
        override val span: SourceSpan,
        override val groupingSpans: List<SourceSpan> = emptyList(),
    ) : Expr() {
        override val depth: Int = maxOf(left.depth, right.depth) + 1

        override fun grouped(parentheses: SourceSpan) =
            BinaryOp(index, op, left, right, span, groupingSpans + parentheses)
    }
}
