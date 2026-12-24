package com.superpowercalculator.math.parser

import com.superpowercalculator.math.contracts.BindingSlot
import com.superpowercalculator.math.contracts.DiagnosticCode
import com.superpowercalculator.math.contracts.InvocationContext
import com.superpowercalculator.math.contracts.LimitKind
import com.superpowercalculator.math.contracts.Measurement
import com.superpowercalculator.math.contracts.Rational
import com.superpowercalculator.math.contracts.SourceSpan
import com.superpowercalculator.math.contracts.Stage
import com.superpowercalculator.math.contracts.WorkspaceUnits
import java.math.BigDecimal
import java.math.BigInteger

/**
 * Operator-precedence construction with explicit stacks, so neither long chains nor stacked
 * signs use call-stack depth. It alternates between expecting an operand and an operator.
 *
 * Binding strength from loose to tight: + - (left), * / (left), prefix signs, ^ (right). A
 * prefix sign never reduces anything when pushed, which lets `2^-3` read the sign as part of
 * the exponent while `-2^2` negates the whole power.
 */
internal class TreeBuilder(private val tokens: List<Token>, private val context: InvocationContext) {
    private sealed class Pending(val token: Token) {
        class Sign(token: Token, val op: UnaryOperator) : Pending(token)

        class Infix(token: Token, val op: BinaryOperator) : Pending(token)

        class Open(token: Token) : Pending(token)
    }

    private val operands = ArrayList<Expr>()
    private val pending = ArrayList<Pending>()
    private var nodeCount = 0
    private var parenthesisDepth = 0

    fun build(): ParseOutcome.Parsed {
        var expectingOperand = true
        for (token in tokens) {
            context.iterate(Stage.PARSING)
            // Room for the stack entry this token may add.
            context.retain(Stage.PARSING, WorkspaceUnits.RECORD)
            expectingOperand = if (expectingOperand) acceptOperand(token) else acceptOperator(token)
        }
        return ParseOutcome.Parsed(operands.single(), nodeCount)
    }

    /** Returns whether another operand is still expected. */
    private fun acceptOperand(token: Token): Boolean {
        when (token.kind) {
            TokenKind.INTEGER, TokenKind.DECIMAL -> {
                operands.add(admit(literal(token)))
                return false
            }
            TokenKind.NAME -> {
                val slot = checkNotNull(BindingSlot.fromSpelling(token.text))
                operands.add(admit(Expr.BindingReference(nextIndex(), slot, token.text, token.span)))
                return false
            }
            TokenKind.PLUS -> pending.add(Pending.Sign(token, UnaryOperator.PLUS))
            TokenKind.MINUS -> pending.add(Pending.Sign(token, UnaryOperator.MINUS))
            TokenKind.LPAREN -> open(token)
            TokenKind.END -> reject(DiagnosticCode.PARSE_INCOMPLETE_EXPR, token.span)
            else -> reject(DiagnosticCode.PARSE_UNEXPECTED_TOKEN, token.span)
        }
        return true
    }

    private fun acceptOperator(token: Token): Boolean {
        when (token.kind) {
            TokenKind.PLUS -> push(token, BinaryOperator.ADD)
            TokenKind.MINUS -> push(token, BinaryOperator.SUB)
            TokenKind.STAR -> push(token, BinaryOperator.MUL)
            TokenKind.SLASH -> push(token, BinaryOperator.DIV)
            TokenKind.CARET -> push(token, BinaryOperator.POW)
            TokenKind.RPAREN -> {
                close(token)
                return false
            }
            TokenKind.END -> {
                finish()
                return false
            }
            else -> reject(
                if (parenthesisDepth > 0) {
                    DiagnosticCode.PARSE_UNEXPECTED_TOKEN
                } else {
                    DiagnosticCode.PARSE_TRAILING_TOKENS
                },
                token.span,
            )
        }
        return true
    }

    private fun open(token: Token) {
        parenthesisDepth++
        val limit = context.budget.maxParenDepth
        if (parenthesisDepth > limit) {
            context.stop(
                LimitKind.NESTING,
                limit.toLong(),
                parenthesisDepth.toLong(),
                Measurement.OBSERVED,
                Stage.PARSING,
            )
        }
        pending.add(Pending.Open(token))
    }

    private fun close(token: Token) {
        while (pending.isNotEmpty() && pending.last() !is Pending.Open) reduce()
        if (pending.isEmpty()) reject(DiagnosticCode.PARSE_UNEXPECTED_TOKEN, token.span)
        val opening = pending.removeAt(pending.lastIndex).token
        parenthesisDepth--
        val node = operands.last()
        val spanSlots = WorkspaceUnits.REFERENCE * (node.groupingSpans.size + 1)
        // Keep charges for the node, new span, snapshot and wrapper. The append list is temporary.
        context.retain(Stage.PARSING, 4 * WorkspaceUnits.RECORD + spanSlots)
        context.reserve(Stage.PARSING, WorkspaceUnits.RECORD + spanSlots) {
            val parentheses = between(opening.span, token.span)
            operands[operands.lastIndex] = node.grouped(parentheses)
        }
    }

    private fun push(token: Token, op: BinaryOperator) {
        val incoming = precedence(op)
        while (true) {
            val top = pending.lastOrNull() ?: break
            val reducesFirst = when (top) {
                is Pending.Open -> false
                is Pending.Sign -> SIGN_PRECEDENCE > incoming
                is Pending.Infix -> precedence(top.op) > incoming ||
                    (precedence(top.op) == incoming && op != BinaryOperator.POW)
            }
            if (!reducesFirst) break
            reduce()
        }
        pending.add(Pending.Infix(token, op))
    }

    private fun finish() {
        while (pending.isNotEmpty()) {
            val top = pending.last()
            if (top is Pending.Open) reject(DiagnosticCode.PARSE_UNCLOSED_PAREN, top.token.span)
            reduce()
        }
    }

    private fun reduce() {
        context.iterate(Stage.PARSING)
        when (val top = pending.removeAt(pending.lastIndex)) {
            is Pending.Sign -> {
                val operand = operands.removeAt(operands.lastIndex)
                val span = between(top.token.span, operand.extent)
                operands.add(admit(Expr.UnaryOp(nextIndex(), top.op, operand, span)))
            }
            is Pending.Infix -> {
                val right = operands.removeAt(operands.lastIndex)
                val left = operands.removeAt(operands.lastIndex)
                val span = between(left.extent, right.extent)
                operands.add(admit(Expr.BinaryOp(nextIndex(), top.op, left, right, span)))
            }
            is Pending.Open -> error("an open parenthesis is never reduced")
        }
    }

    /** The lexer bounds raw conversion work. The request cap applies to the reduced value. */
    private fun literal(token: Token): Expr {
        val index = nextIndex()
        val maxBits = context.budget.maxBitLength
        // Every canonical denominator is positive, including the denominator of zero.
        if (maxBits == 0) literalTooLong(1, Measurement.PREDICTED)
        // At most 1024 digits and one point. Even 4 bits per character fits the hard factory cap.
        val rawBits = BITS_PER_DIGIT * token.digits.length
        if (token.kind == TokenKind.INTEGER) {
            if (rawBits > maxBits) checkIntegerSpelling(token.digits, maxBits)
            context.checkpoint(Stage.PARSING)
            context.retain(Stage.PARSING, WorkspaceUnits.integer(minOf(rawBits, maxBits.toLong())))
            return Expr.IntegerLiteral(index, token.text, BigInteger(token.digits), token.span)
        }
        return context.reserve(Stage.PARSING, WorkspaceUnits.operation(rawBits)) {
            val decimal = BigDecimal(token.digits)
            val value = Rational.of(decimal.unscaledValue(), BigInteger.TEN.pow(decimal.scale()))
            context.checkpoint(Stage.PARSING)
            val bits = maxOf(value.numerator.bitLength(), value.denominator.bitLength())
            if (bits > maxBits) literalTooLong(bits.toLong(), Measurement.OBSERVED)
            context.retain(Stage.PARSING, WorkspaceUnits.rational(value))
            Expr.DecimalLiteral(index, token.text, value, token.span)
        }
    }

    /** Compare significant decimal digits against 2^maxBits - 1 without constructing the input value. */
    private fun checkIntegerSpelling(ascii: String, maxBits: Int) {
        var first = 0
        while (first < ascii.length && ascii[first] == '0') {
            context.iterate(Stage.PARSING)
            first++
        }
        val digits = ascii.length - first
        if (BITS_PER_DIGIT * digits <= maxBits) return

        // 10^(digits - 1) >= 2^(3 * (digits - 1)); use a lower bound before building a threshold.
        val exceeds = maxBits + 1L
        if (3L * (digits - 1) + 1 > maxBits) literalTooLong(exceeds, Measurement.PREDICTED)
        val workspace = WorkspaceUnits.operation(maxBits + 1L) + WorkspaceUnits.text(maxBits)
        context.reserve(Stage.PARSING, workspace) {
            val threshold = (BigInteger.ONE.shiftLeft(maxBits) - BigInteger.ONE).toString()
            if (digits > threshold.length ||
                (digits == threshold.length && ascii.substring(first) > threshold)
            ) {
                literalTooLong(exceeds, Measurement.PREDICTED)
            }
        }
    }

    private fun literalTooLong(bits: Long, measurement: Measurement): Nothing = context.stop(
        LimitKind.BIT_LENGTH,
        context.budget.maxBitLength.toLong(),
        bits,
        measurement,
        Stage.PARSING,
    )

    /** Checks the node budget before the node is built. */
    private fun nextIndex(): Int {
        val limit = context.budget.maxAstNodes
        if (nodeCount >= limit) {
            context.stop(LimitKind.AST_NODES, limit.toLong(), nodeCount + 1L, Measurement.OBSERVED, Stage.PARSING)
        }
        context.retain(Stage.PARSING, 2 * WorkspaceUnits.RECORD)
        return nodeCount++
    }

    private fun admit(node: Expr): Expr {
        val limit = context.budget.maxAstDepth
        if (node.depth > limit) {
            context.stop(LimitKind.AST_DEPTH, limit.toLong(), node.depth.toLong(), Measurement.OBSERVED, Stage.PARSING)
        }
        return node
    }

    private fun between(first: SourceSpan, last: SourceSpan) = first.copy(end = last.end)

    private fun precedence(op: BinaryOperator): Int = when (op) {
        BinaryOperator.ADD, BinaryOperator.SUB -> 1
        BinaryOperator.MUL, BinaryOperator.DIV -> 2
        BinaryOperator.POW -> 4
    }

    private companion object {
        const val SIGN_PRECEDENCE = 3
        const val BITS_PER_DIGIT = 4L
    }
}
