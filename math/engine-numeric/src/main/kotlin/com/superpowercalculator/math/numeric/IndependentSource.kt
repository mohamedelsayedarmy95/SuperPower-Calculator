package com.superpowercalculator.math.numeric

/** A concrete contradiction, never a verifier-quota exception. */
internal class ScientificVerificationMismatch : RuntimeException()

internal fun verifyClaim(condition: Boolean) {
    if (!condition) throw ScientificVerificationMismatch()
}

/** Independent source structures; evaluator tokens and trees are never inputs. */
internal class CheckedSourceNode(
    val kind: ScientificNodeKind,
    val span: ScientificSpan,
    val operator: ScientificSpan,
    val left: Int = -1,
    val right: Int = -1,
    val depth: Int = 1,
    val mantissaEnd: Int = -1,
    val fraction: Int = 0,
    val exponent: Int = 0,
)

/**
 * Success-proof grammar only. A candidate claiming success for malformed or
 * unsupported source is a mismatch. This is a separate binding-power parser
 * implemented with explicit continuation frames, not shunting-yard.
 */
internal class IndependentSource(private val request: ScientificRequest, private val arena: NumericArena) {
    private val ledger get() = arena.ledger
    private val raw = request.expression
    private var used = false
    private var cursor = 0
    private var line = 1
    private var column = 1
    private var cr = false
    private var emitted = 0
    private var groups = 0

    private enum class Kind { NUMBER, ROOT, OPEN, CLOSE, PLUS, MINUS, MUL, DIV, POW, END }

    private class Lexeme(
        val kind: Kind, val span: ScientificSpan, val mantissaEnd: Int = -1,
        val fraction: Int = 0, val exponent: Int = 0,
    )

    private fun step() = ledger.iterate(NumericLane.VERIFIER)

    private fun digit(c: Char): Int {
        val code = c.code
        return when (code) {
            in 48..57 -> code - 48
            in 1632..1641 -> code - 1632
            else -> -1
        }
    }

    private fun digitAt(): Int = if (cursor < raw.length) digit(raw[cursor]) else -1

    private fun advance() {
        step()
        val c = raw[cursor++]
        if (c == '\r') {
            line++
            column = 1
        } else if (c == '\n') {
            if (!cr) line++
            column = 1
        } else {
            column++
        }
        cr = c == '\r'
    }

    private fun next(): Lexeme {
        while (cursor < raw.length) {
            val c = raw[cursor]
            if (c != ' ' && c != '\t' && c != '\r' && c != '\n') break
            advance()
        }
        step()
        val start = cursor
        val firstLine = line
        val firstColumn = column
        var endMantissa = -1
        var fraction = 0
        var exponent = 0
        val kind: Kind
        if (cursor == raw.length) {
            kind = Kind.END
        } else {
            emitted++
            // The independently reconstructed source must meet the same admitted caps.
            verifyClaim(emitted <= ledger.budget.tokens)
            val c = raw[cursor]
            if (digit(c) >= 0) {
                var count = 0
                fun consumeDigit() {
                    count++
                    verifyClaim(count <= ledger.budget.literalDigits)
                    advance()
                }
                while (digitAt() >= 0) consumeDigit()
                if (cursor < raw.length && raw[cursor] == '.') {
                    advance()
                    verifyClaim(digitAt() >= 0)
                    while (digitAt() >= 0) {
                        fraction++
                        consumeDigit()
                    }
                }
                endMantissa = cursor
                if (cursor < raw.length && raw[cursor] == 'e') {
                    advance()
                    var negative = false
                    if (cursor < raw.length) {
                        val sign = raw[cursor]
                        if (sign == '+' || sign == '-' || sign == '\u2212') {
                            negative = sign != '+'
                            advance()
                        }
                    }
                    verifyClaim(digitAt() >= 0)
                    while (digitAt() >= 0) {
                        exponent = exponent * 10 + digitAt()
                        verifyClaim(exponent <= ledger.budget.exponentMagnitude)
                        consumeDigit()
                    }
                    if (negative) exponent = -exponent
                }
                kind = Kind.NUMBER
            } else if (c == 's') {
                val name = "sqrt"
                for (expected in name) {
                    verifyClaim(cursor < raw.length && raw[cursor] == expected)
                    advance()
                }
                // Only exact lowercase sqrt followed by a group can succeed.
                kind = Kind.ROOT
            } else {
                kind = when (c) {
                    '(' -> Kind.OPEN
                    ')' -> Kind.CLOSE
                    '+' -> Kind.PLUS
                    '-', '\u2212' -> Kind.MINUS
                    '*', '\u00d7' -> Kind.MUL
                    '/', '\u00f7' -> Kind.DIV
                    '^' -> Kind.POW
                    else -> throw ScientificVerificationMismatch()
                }
                advance()
            }
        }
        arena.retain(2L * NumericUnits.RECORD + 3L * NumericUnits.REFERENCE)
        return Lexeme(kind, ScientificSpan(request.sourceId, start, cursor, firstLine,
            firstColumn, line, column), endMantissa, fraction, exponent)
    }

    private enum class State { PREFIX, INFIX, AFTER_PREFIX, AFTER_GROUP, AFTER_RIGHT }

    private class Frame(val minimum: Int) {
        var state = State.PREFIX
        var left = -1
        var op: Lexeme? = null
    }

    private fun precedence(kind: Kind): Int = when (kind) {
        Kind.PLUS, Kind.MINUS -> 1
        Kind.MUL, Kind.DIV -> 2
        Kind.POW -> 4
        else -> 0
    }

    private fun operation(kind: Kind): ScientificNodeKind = when (kind) {
        Kind.PLUS -> ScientificNodeKind.ADD
        Kind.MINUS -> ScientificNodeKind.SUBTRACT
        Kind.MUL -> ScientificNodeKind.MULTIPLY
        Kind.DIV -> ScientificNodeKind.DIVIDE
        Kind.POW -> ScientificNodeKind.POWER
        else -> throw ScientificVerificationMismatch()
    }

    private fun join(a: ScientificSpan, b: ScientificSpan): ScientificSpan {
        arena.retain(NumericUnits.RECORD + NumericUnits.REFERENCE)
        return ScientificSpan(request.sourceId, a.start, b.endExclusive,
            a.line, a.column, b.endLine, b.endColumn)
    }

    fun reconstruct(): List<CheckedSourceNode> {
        check(!used)
        used = true
        require(arena.lane == NumericLane.VERIFIER && request.budget == ledger.budget)
        ledger.checkpoint()
        verifyClaim(raw.length <= ledger.budget.inputUnits)
        // Active frames cannot outnumber consumed tokens + the initial expression.
        val frameCap = minOf(raw.length, ledger.budget.tokens) + 1
        val nodeCap = minOf(raw.length, ledger.budget.astNodes)
        arena.retain(3L * NumericUnits.RECORD + NumericUnits.text(raw.length) +
            NumericUnits.text(request.sourceId.length) +
            (frameCap.toLong() + nodeCap) * NumericUnits.REFERENCE)
        val frames = ArrayList<Frame>(frameCap)
        val nodes = ArrayList<CheckedSourceNode>(nodeCap)
        var token = next()
        var returned = -1

        fun push(minimum: Int) {
            verifyClaim(frames.size < frameCap)
            arena.retain(NumericUnits.RECORD + NumericUnits.REFERENCE)
            frames.add(Frame(minimum))
        }

        fun emit(kind: ScientificNodeKind, op: Lexeme, span: ScientificSpan,
            left: Int = -1, right: Int = -1): Int {
            step()
            verifyClaim(nodes.size < nodeCap)
            val depth = 1 + maxOf(if (left < 0) 0 else nodes[left].depth,
                if (right < 0) 0 else nodes[right].depth)
            verifyClaim(depth <= ledger.budget.astDepth)
            arena.retain(NumericUnits.RECORD + 3L * NumericUnits.REFERENCE)
            nodes.add(CheckedSourceNode(kind, span, op.span, left, right, depth,
                op.mantissaEnd, op.fraction, op.exponent))
            return nodes.lastIndex
        }

        push(1)
        while (frames.isNotEmpty()) {
            step()
            val frame = frames.last()
            when (frame.state) {
                State.PREFIX -> {
                    val op = token
                    when (op.kind) {
                        Kind.NUMBER -> {
                            frame.left = emit(ScientificNodeKind.LITERAL, op, op.span)
                            token = next()
                            frame.state = State.INFIX
                        }
                        Kind.PLUS, Kind.MINUS -> {
                            frame.op = op
                            frame.state = State.AFTER_PREFIX
                            token = next()
                            push(3)
                        }
                        Kind.OPEN, Kind.ROOT -> {
                            frame.op = op
                            if (op.kind == Kind.ROOT) {
                                token = next()
                                verifyClaim(token.kind == Kind.OPEN)
                            }
                            groups++
                            verifyClaim(groups <= ledger.budget.groupingDepth)
                            token = next()
                            frame.state = State.AFTER_GROUP
                            push(1)
                        }
                        else -> throw ScientificVerificationMismatch()
                    }
                }
                State.AFTER_PREFIX -> {
                    val op = checkNotNull(frame.op)
                    frame.left = emit(if (op.kind == Kind.PLUS) ScientificNodeKind.POSITIVE
                        else ScientificNodeKind.NEGATIVE, op, join(op.span, nodes[returned].span), returned)
                    frame.state = State.INFIX
                }
                State.AFTER_GROUP -> {
                    val op = checkNotNull(frame.op)
                    verifyClaim(token.kind == Kind.CLOSE)
                    frame.left = emit(if (op.kind == Kind.ROOT) ScientificNodeKind.ROOT
                        else ScientificNodeKind.GROUP, op, join(op.span, token.span), returned)
                    groups--
                    token = next()
                    frame.state = State.INFIX
                }
                State.INFIX -> {
                    val priority = precedence(token.kind)
                    if (priority < frame.minimum) {
                        returned = frame.left
                        frames.removeAt(frames.lastIndex)
                    } else {
                        val op = token
                        frame.op = op
                        frame.state = State.AFTER_RIGHT
                        token = next()
                        push(if (op.kind == Kind.POW) priority else priority + 1)
                    }
                }
                State.AFTER_RIGHT -> {
                    val op = checkNotNull(frame.op)
                    frame.left = emit(operation(op.kind), op,
                        join(nodes[frame.left].span, nodes[returned].span), frame.left, returned)
                    frame.state = State.INFIX
                }
            }
        }
        verifyClaim(token.kind == Kind.END && groups == 0 && nodes.isNotEmpty() && returned == nodes.lastIndex)
        ledger.checkpoint()
        return nodes
    }
}
