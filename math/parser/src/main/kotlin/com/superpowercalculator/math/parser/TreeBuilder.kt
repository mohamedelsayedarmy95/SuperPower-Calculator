package com.superpowercalculator.math.parser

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
        // Grouping copies the node together with every span it already carries.
        val copied = operands.last().groupingSpans.size + 1
        context.retain(Stage.PARSING, 2 * WorkspaceUnits.RECORD + WorkspaceUnits.REFERENCE * copied)
        val parentheses = between(opening.span, token.span)
        operands[operands.lastIndex] = operands.last().grouped(parentheses)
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

    /** Digit counts are already bounded by the lexer, which bounds these conversions. */
    private fun literal(token: Token): Expr {
        val index = nextIndex()
        // A digit needs under four bits; a decimal also holds the matching power of ten.
        val components = if (token.kind == TokenKind.INTEGER) 1 else 2
        context.retain(Stage.PARSING, components * WorkspaceUnits.integer(BITS_PER_DIGIT * token.text.length))
        if (token.kind == TokenKind.INTEGER) {
            return Expr.IntegerLiteral(index, token.text, BigInteger(token.text), token.span)
        }
        // Converting builds a decimal, a power of ten and their reduction before the value exists.
        return context.reserve(Stage.PARSING, WorkspaceUnits.operation(BITS_PER_DIGIT * token.text.length)) {
            val decimal = BigDecimal(token.text)
            val value = Rational.of(decimal.unscaledValue(), BigInteger.TEN.pow(decimal.scale()))
            Expr.DecimalLiteral(index, token.text, value, token.span)
        }
    }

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
