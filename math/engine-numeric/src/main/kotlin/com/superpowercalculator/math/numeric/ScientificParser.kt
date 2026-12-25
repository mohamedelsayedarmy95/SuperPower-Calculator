package com.superpowercalculator.math.numeric

internal enum class ScientificNodeKind {
    LITERAL, GROUP, ROOT, POSITIVE, NEGATIVE, ADD, SUBTRACT, MULTIPLY, DIVIDE, POWER,
    // Widened forms are for classification only and never escape a successful parse.
    UNKNOWN, UNKNOWN_CALL, IMPLICIT_MULTIPLY, PERCENT, FACTORIAL, EQUAL,
}

/** Postorder node identity is its index. Child indices always precede their parent. */
internal class ScientificNode(
    val kind: ScientificNodeKind,
    val token: ScientificToken,
    val span: ScientificSpan,
    val left: Int,
    val right: Int,
    val depth: Int,
)

internal class ScientificTree(val nodes: List<ScientificNode>) {
    val rootIndex: Int get() = nodes.size - 1
}

/**
 * Iterative shunting-yard parser. It validates the widened grammar first
 * (R-02) and rejects all widened forms before returning an evaluable tree.
 * Groups retain explicit raw spans and count toward AST limits.
 */
internal class ScientificParser(private val arena: NumericArena) {
    private val ledger get() = arena.ledger
    private val lane get() = arena.lane
    private var firstUnsupported: ScientificSpan? = null
    private var parsed = false

    private class Pending(
        val kind: ScientificNodeKind,
        val token: ScientificToken,
        val precedence: Int,
        val opening: ScientificToken? = null,
        val baseValues: Int = 0,
    ) {
        val marker: Boolean get() = opening != null
    }

    private fun fail(code: ScientificDiagnosticCode, span: ScientificSpan): Nothing {
        ledger.checkpoint()
        arena.retain(2L * NumericUnits.RECORD + NumericUnits.REFERENCE)
        throw ScientificSyntaxFailure(ScientificDiagnostic(code, span))
    }

    private fun unsupported(span: ScientificSpan) {
        val previous = firstUnsupported
        if (previous == null || span.start < previous.start) firstUnsupported = span
    }

    private fun join(first: ScientificSpan, last: ScientificSpan): ScientificSpan {
        arena.retain(NumericUnits.RECORD + NumericUnits.REFERENCE)
        return ScientificSpan(first.sourceId, first.start, last.endExclusive,
            first.line, first.column, last.endLine, last.endColumn)
    }

    fun parse(tokens: List<ScientificToken>): ScientificTree {
        check(!parsed) { "scientific parser is single-use" }
        parsed = true
        require(tokens.isNotEmpty() && tokens.last().kind == ScientificTokenKind.END)
        val capacity = minOf(ledger.budget.astNodes, 2 * tokens.size)
        arena.retain(3L * NumericUnits.RECORD + capacity.toLong() * (NumericUnits.REFERENCE + 4L) +
            tokens.size.toLong() * NumericUnits.REFERENCE)
        val nodes = ArrayList<ScientificNode>(capacity)
        val values = IntArray(capacity)
        var valueCount = 0
        val operators = ArrayList<Pending>(tokens.size)
        var grouping = 0
        var needsOperand = true

        fun push(
            kind: ScientificNodeKind, token: ScientificToken, precedence: Int,
            opening: ScientificToken? = null, baseValues: Int = 0,
        ) {
            arena.retain(NumericUnits.RECORD + 3L * NumericUnits.REFERENCE)
            operators.add(Pending(kind, token, precedence, opening, baseValues))
        }

        fun popValue(): Int {
            check(valueCount > 0) { "parser value stack underflow" }
            return values[--valueCount]
        }

        fun node(
            kind: ScientificNodeKind, token: ScientificToken, span: ScientificSpan,
            left: Int = -1, right: Int = -1,
        ) {
            ledger.iterate(lane)
            ledger.checkLimit(NumericLimit.AST_NODES, ledger.budget.astNodes, nodes.size + 1)
            val depth = 1 + maxOf(if (left < 0) 0 else nodes[left].depth,
                if (right < 0) 0 else nodes[right].depth)
            ledger.checkLimit(NumericLimit.AST_DEPTH, ledger.budget.astDepth, depth)
            arena.retain(NumericUnits.RECORD + 3L * NumericUnits.REFERENCE)
            values[valueCount++] = nodes.size
            nodes.add(ScientificNode(kind, token, span, left, right, depth))
        }

        fun reduce() {
            ledger.iterate(lane)
            val pending = operators.removeAt(operators.lastIndex)
            check(!pending.marker)
            val right = popValue()
            if (pending.kind == ScientificNodeKind.POSITIVE || pending.kind == ScientificNodeKind.NEGATIVE) {
                node(pending.kind, pending.token, join(pending.token.span, nodes[right].span), right)
            } else {
                val left = popValue()
                node(pending.kind, pending.token, join(nodes[left].span, nodes[right].span), left, right)
            }
        }

        fun binary(kind: ScientificNodeKind, token: ScientificToken, precedence: Int, rightAssociative: Boolean) {
            while (operators.isNotEmpty()) {
                ledger.iterate(lane)
                val top = operators.last()
                if (top.marker || top.precedence < precedence ||
                    (rightAssociative && top.precedence == precedence)) break
                reduce()
            }
            push(kind, token, precedence)
            needsOperand = true
        }

        fun open(kind: ScientificNodeKind, token: ScientificToken, opening: ScientificToken = token) {
            grouping++
            ledger.checkLimit(NumericLimit.GROUPING, ledger.budget.groupingDepth, grouping)
            push(kind, token, -1, opening = opening, baseValues = valueCount)
            needsOperand = true
        }

        fun close(token: ScientificToken) {
            if (grouping == 0) fail(ScientificDiagnosticCode.UNMATCHED_CLOSE_PAREN, token.span)
            while (operators.isNotEmpty() && !operators.last().marker) reduce()
            check(operators.isNotEmpty())
            val pending = operators.removeAt(operators.lastIndex)
            check(valueCount == pending.baseValues + 1)
            val child = popValue()
            node(pending.kind, pending.token, join(pending.token.span, token.span), child)
            grouping--
            needsOperand = false
        }

        var i = 0
        while (i < tokens.size) {
            ledger.iterate(lane)
            val token = tokens[i]
            val kind = token.kind
            if (kind == ScientificTokenKind.END) {
                if (grouping != 0) {
                    // Earliest still-open group in raw order.
                    for (pending in operators) {
                        ledger.iterate(lane)
                        val opening = pending.opening
                        if (opening != null) fail(ScientificDiagnosticCode.UNMATCHED_OPEN_PAREN, opening.span)
                    }
                    error("missing group marker")
                }
                if (needsOperand) fail(ScientificDiagnosticCode.EXPECTED_OPERAND, token.span)
                while (operators.isNotEmpty()) reduce()
                check(valueCount == 1 && values[0] == nodes.lastIndex)
                ledger.checkpoint()
                firstUnsupported?.let { fail(ScientificDiagnosticCode.UNSUPPORTED_SYNTAX, it) }
                arena.retain(NumericUnits.RECORD + NumericUnits.REFERENCE)
                return ScientificTree(nodes)
            }

            if (kind == ScientificTokenKind.CLOSE && grouping == 0)
                fail(ScientificDiagnosticCode.UNMATCHED_CLOSE_PAREN, token.span)

            val atom = when (kind) {
                ScientificTokenKind.NUMBER, ScientificTokenKind.NAME, ScientificTokenKind.SQRT,
                ScientificTokenKind.PI, ScientificTokenKind.OPEN -> true
                else -> false
            }
            if (!needsOperand && atom) {
                unsupported(token.span)
                binary(ScientificNodeKind.IMPLICIT_MULTIPLY, token, 2, false)
            }

            if (needsOperand) {
                when (kind) {
                    ScientificTokenKind.PLUS, ScientificTokenKind.MINUS ->
                        push(if (kind == ScientificTokenKind.PLUS) ScientificNodeKind.POSITIVE
                            else ScientificNodeKind.NEGATIVE, token, 3)
                    ScientificTokenKind.NUMBER -> {
                        node(ScientificNodeKind.LITERAL, token, token.span)
                        needsOperand = false
                    }
                    ScientificTokenKind.OPEN -> open(ScientificNodeKind.GROUP, token)
                    ScientificTokenKind.SQRT, ScientificTokenKind.NAME -> {
                        val call = tokens[i + 1].kind == ScientificTokenKind.OPEN
                        if (kind == ScientificTokenKind.SQRT && !call)
                            fail(ScientificDiagnosticCode.EXPECTED_OPEN_PAREN, token.span)
                        if (kind == ScientificTokenKind.NAME) unsupported(token.span)
                        if (call) {
                            ledger.iterate(lane)
                            i++ // consume '('; the call's span starts at its name.
                            open(if (kind == ScientificTokenKind.SQRT) ScientificNodeKind.ROOT
                                else ScientificNodeKind.UNKNOWN_CALL, token, tokens[i])
                        } else {
                            node(ScientificNodeKind.UNKNOWN, token, token.span)
                            needsOperand = false
                        }
                    }
                    ScientificTokenKind.PI -> {
                        unsupported(token.span)
                        node(ScientificNodeKind.UNKNOWN, token, token.span)
                        needsOperand = false
                    }
                    else -> fail(ScientificDiagnosticCode.EXPECTED_OPERAND, token.span)
                }
            } else {
                when (kind) {
                    ScientificTokenKind.PLUS -> binary(ScientificNodeKind.ADD, token, 1, false)
                    ScientificTokenKind.MINUS -> binary(ScientificNodeKind.SUBTRACT, token, 1, false)
                    ScientificTokenKind.TIMES -> binary(ScientificNodeKind.MULTIPLY, token, 2, false)
                    ScientificTokenKind.DIVIDE -> binary(ScientificNodeKind.DIVIDE, token, 2, false)
                    ScientificTokenKind.POWER -> binary(ScientificNodeKind.POWER, token, 4, true)
                    ScientificTokenKind.CLOSE -> close(token)
                    ScientificTokenKind.EQUAL -> {
                        unsupported(token.span)
                        binary(ScientificNodeKind.EQUAL, token, 0, false)
                    }
                    ScientificTokenKind.PERCENT, ScientificTokenKind.FACTORIAL -> {
                        unsupported(token.span)
                        val child = popValue()
                        node(if (kind == ScientificTokenKind.PERCENT) ScientificNodeKind.PERCENT
                            else ScientificNodeKind.FACTORIAL, token, join(nodes[child].span, token.span), child)
                    }
                    else -> fail(ScientificDiagnosticCode.EXPECTED_OPERATOR, token.span)
                }
            }
            i++
        }
        error("missing END token")
    }
}
