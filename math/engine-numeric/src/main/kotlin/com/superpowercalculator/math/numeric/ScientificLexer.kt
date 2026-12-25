package com.superpowercalculator.math.numeric

internal enum class ScientificTokenKind {
    NUMBER, NAME, SQRT, PI, PLUS, MINUS, TIMES, DIVIDE, POWER, OPEN, CLOSE,
    PERCENT, FACTORIAL, EQUAL, INVALID, END,
}

internal class ScientificToken(
    val kind: ScientificTokenKind,
    val span: ScientificSpan,
    val mantissaEnd: Int = 0,
    val fractionalDigits: Int = 0,
    val writtenExponent: Int = 0,
)

/** This digit policy belongs to the evaluator's source interpretation only. */
internal fun scientificDigit(c: Char): Int = when (c) {
    in '0'..'9' -> c - '0'
    in '\u0660'..'\u0669' -> c - '\u0660'
    else -> -1
}

/**
 * Full raw scan before any structural classification or numeric evaluation.
 * An invalid token is remembered while the bounded scan continues, so hard
 * limits/cancellation retain precedence over lexical and structural errors.
 */
internal class ScientificLexer(private val request: ScientificRequest, private val arena: NumericArena) {
    private val ledger get() = arena.ledger
    private val lane get() = arena.lane
    private val raw = request.expression
    private var offset = 0
    private var line = 1
    private var column = 1
    private var previousCR = false
    private var firstMalformed: ScientificSpan? = null
    private var scanned = false

    private class Start(val offset: Int, val line: Int, val column: Int)

    private fun mark(): Start {
        arena.retain(NumericUnits.RECORD)
        return Start(offset, line, column)
    }

    private fun peek(): Char? = if (offset < raw.length) raw[offset] else null
    private fun digit(): Int = peek()?.let { scientificDigit(it) } ?: -1

    private fun consume() {
        ledger.iterate(lane)
        val c = raw[offset++]
        when (c) {
            '\r' -> { line++; column = 1 }
            '\n' -> { if (!previousCR) line++; column = 1 }
            else -> column++
        }
        previousCR = c == '\r'
    }

    private fun span(start: Start): ScientificSpan {
        arena.retain(NumericUnits.RECORD + NumericUnits.REFERENCE)
        return ScientificSpan(request.sourceId, start.offset, offset, start.line, start.column, line, column)
    }

    private fun token(
        kind: ScientificTokenKind, start: Start, mantissaEnd: Int = 0,
        fractionalDigits: Int = 0, exponent: Int = 0,
    ): ScientificToken {
        val location = span(start)
        if (kind == ScientificTokenKind.INVALID && firstMalformed == null) firstMalformed = location
        arena.retain(NumericUnits.RECORD + 2L * NumericUnits.REFERENCE)
        return ScientificToken(kind, location, mantissaEnd, fractionalDigits, exponent)
    }

    private fun number(start: Start): ScientificToken {
        var digits = 0
        var fractional = 0
        fun consumeDigit() {
            digits++
            ledger.checkLimit(NumericLimit.DIGITS, ledger.budget.literalDigits, digits)
            consume()
        }
        while (digit() >= 0) consumeDigit()
        if (peek() == '.') {
            consume()
            if (digit() < 0) return token(ScientificTokenKind.INVALID, start)
            while (digit() >= 0) {
                fractional++
                consumeDigit()
            }
        }
        val mantissaEnd = offset
        var exponent = 0
        if (peek() == 'e') {
            consume()
            val negative = peek() == '-' || peek() == '\u2212'
            if (negative || peek() == '+') consume()
            if (digit() < 0) return token(ScientificTokenKind.INVALID, start)
            while (digit() >= 0) {
                val d = digit()
                // The previous accumulator was <= 1000; this cannot overflow.
                exponent = exponent * 10 + d
                ledger.checkLimit(NumericLimit.EXPONENT, ledger.budget.exponentMagnitude, exponent)
                consumeDigit()
            }
            if (negative) exponent = -exponent
        }
        return token(ScientificTokenKind.NUMBER, start, mantissaEnd, fractional, exponent)
    }

    private fun nameStart(c: Char): Boolean = c in 'a'..'z' || c in 'A'..'Z' || c == '_'

    private fun name(start: Start): ScientificToken {
        consume()
        while (true) {
            val c = peek() ?: break
            if (!nameStart(c) && scientificDigit(c) < 0) break
            consume()
        }
        val s = start.offset
        val sqrt = offset - s == 4 && raw[s] == 's' && raw[s + 1] == 'q' &&
            raw[s + 2] == 'r' && raw[s + 3] == 't'
        return token(if (sqrt) ScientificTokenKind.SQRT else ScientificTokenKind.NAME, start)
    }

    fun scan(): List<ScientificToken> {
        check(!scanned) { "scientific lexer is single-use" }
        scanned = true
        require(ledger.budget == request.budget)
        ledger.checkLimit(NumericLimit.INPUT, ledger.budget.inputUnits, raw.length)
        // Source/context and all list slots are charged before allocation.
        arena.retain(NumericUnits.RECORD + NumericUnits.text(raw.length) +
            NumericUnits.text(request.sourceId.length) + 8L * NumericUnits.REFERENCE)
        val capacity = minOf(raw.length, ledger.budget.tokens) + 1
        arena.retain(NumericUnits.RECORD + capacity.toLong() * NumericUnits.REFERENCE)
        val tokens = ArrayList<ScientificToken>(capacity)
        while (offset < raw.length) {
            val c = raw[offset]
            if (c == ' ' || c == '\t' || c == '\r' || c == '\n') {
                consume()
                continue
            }
            ledger.checkLimit(NumericLimit.TOKENS, ledger.budget.tokens, tokens.size + 1)
            val start = mark()
            val next = when {
                scientificDigit(c) >= 0 -> number(start)
                nameStart(c) -> name(start)
                else -> {
                    consume()
                    val kind = when (c) {
                        '+' -> ScientificTokenKind.PLUS
                        '-', '\u2212' -> ScientificTokenKind.MINUS
                        '*', '\u00d7' -> ScientificTokenKind.TIMES
                        '/', '\u00f7' -> ScientificTokenKind.DIVIDE
                        '^' -> ScientificTokenKind.POWER
                        '(' -> ScientificTokenKind.OPEN
                        ')' -> ScientificTokenKind.CLOSE
                        '\u03c0' -> ScientificTokenKind.PI
                        '%' -> ScientificTokenKind.PERCENT
                        '!' -> ScientificTokenKind.FACTORIAL
                        '=' -> ScientificTokenKind.EQUAL
                        else -> ScientificTokenKind.INVALID
                    }
                    token(kind, start)
                }
            }
            tokens.add(next)
        }
        ledger.iterate(lane)
        tokens.add(token(ScientificTokenKind.END, mark()))
        ledger.checkpoint()
        firstMalformed?.let {
            arena.retain(2L * NumericUnits.RECORD + NumericUnits.REFERENCE)
            throw ScientificSyntaxFailure(ScientificDiagnostic(ScientificDiagnosticCode.MALFORMED_TOKEN, it))
        }
        return tokens
    }
}
