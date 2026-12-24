package com.superpowercalculator.math.parser

import com.superpowercalculator.math.contracts.BindingSlot
import com.superpowercalculator.math.contracts.DiagnosticCode
import com.superpowercalculator.math.contracts.ExactRequestProfile
import com.superpowercalculator.math.contracts.InvocationContext
import com.superpowercalculator.math.contracts.LimitKind
import com.superpowercalculator.math.contracts.Measurement
import com.superpowercalculator.math.contracts.SourceSpan
import com.superpowercalculator.math.contracts.Stage
import com.superpowercalculator.math.contracts.WorkspaceUnits

internal enum class TokenKind { INTEGER, DECIMAL, PLUS, MINUS, STAR, SLASH, CARET, LPAREN, RPAREN, END, NAME }

/**
 * [text] is always the raw spelling. For a number, [digits] is the same number in ASCII, one
 * character for one, so an offset into one is an offset into the other.
 */
internal class Token(val kind: TokenKind, val text: String, val span: SourceSpan, val digits: String = text)

/**
 * Turns input into tokens. The only characters accepted outside ASCII are the three operator
 * aliases and, in a localized profile, Arabic-Indic digits inside numbers. Nothing is
 * Unicode-normalised, so every offset refers to the raw input.
 */
internal class Lexer(
    private val source: String,
    private val sourceId: String,
    private val context: InvocationContext,
    private val profile: ExactRequestProfile,
) {
    private val tokens = ArrayList<Token>()
    private var position = 0
    private var line = 1
    private var lineStart = 0

    /** Returns the tokens followed by one END token. */
    fun tokenize(): List<Token> {
        while (position < source.length) {
            val character = source[position]
            when {
                isWhitespace(character) -> skipWhitespace()
                isDigit(character) -> readNumber()
                profile.acceptsBindings && (isLetter(character) || character == '_') -> readName()
                isLetter(character) -> rejectName()
                else -> readSymbol(character)
            }
        }
        if (tokens.isEmpty()) {
            reject(DiagnosticCode.LEX_EMPTY_INPUT, SourceSpan(0, source.length, 1, 1, sourceId))
        }
        tokens.add(Token(TokenKind.END, "", span(source.length, source.length)))
        return tokens
    }

    private fun advance() {
        context.iterate(Stage.LEXING)
        position++
    }

    private fun skipWhitespace() {
        val character = source[position]
        advance()
        // CR LF is one break: the CR of a pair waits for its LF to count it.
        val endsLine = character == '\n' || (character == '\r' && source.getOrNull(position) != '\n')
        if (endsLine) {
            line++
            lineStart = position
        }
    }

    private fun readNumber() {
        val start = position
        skipDigits()
        var kind = TokenKind.INTEGER
        var digits = position - start
        if (source.getOrNull(position) == '.') {
            advance()
            val fractionStart = position
            skipDigits()
            if (position == fractionStart || source.getOrNull(position) == '.') rejectDecimal(start)
            kind = TokenKind.DECIMAL
            digits += position - fractionStart
        }
        val limit = context.budget.maxDigitsPerLiteral
        if (digits > limit) {
            context.stop(LimitKind.DIGITS, limit.toLong(), digits.toLong(), Measurement.OBSERVED, Stage.LEXING)
        }
        emit(kind, start)
    }

    private fun skipDigits() {
        while (position < source.length && isDigit(source[position])) advance()
    }

    /** Reports the whole run of digits and points as one malformed number. */
    private fun rejectDecimal(start: Int): Nothing {
        while (position < source.length && (isDigit(source[position]) || source[position] == '.')) advance()
        reject(DiagnosticCode.LEX_INVALID_DECIMAL, span(start, position))
    }

    private fun readName() {
        val start = position
        while (position < source.length &&
            (isLetter(source[position]) || isDigit(source[position]) || source[position] == '_')
        ) advance()
        // No accepted name exceeds three characters. Avoid copying an unknown long token.
        if (position - start > 3 || BindingSlot.fromSpelling(source.substring(start, position)) == null) {
            reject(DiagnosticCode.SEM_UNKNOWN_NAME, span(start, position))
        }
        emit(TokenKind.NAME, start)
    }

    /** Names are never valid in the literal profile; a call shape is reported as the unsupported function it is. */
    private fun rejectName(): Nothing {
        val start = position
        while (position < source.length && isLetter(source[position])) advance()
        var lookahead = position
        while (lookahead < source.length && isWhitespace(source[lookahead])) {
            context.iterate(Stage.LEXING)
            lookahead++
        }
        if (source.getOrNull(lookahead) == '(') {
            reject(DiagnosticCode.SEM_UNKNOWN_FUNCTION, span(start, position))
        }
        reject(DiagnosticCode.LEX_UNEXPECTED_CHAR, span(start, start + 1))
    }

    private fun readSymbol(character: Char) {
        val kind = when (character) {
            '+' -> TokenKind.PLUS
            '-', MINUS_SIGN -> TokenKind.MINUS
            '*', MULTIPLICATION_SIGN -> TokenKind.STAR
            '/', DIVISION_SIGN -> TokenKind.SLASH
            '^' -> TokenKind.CARET
            '(' -> TokenKind.LPAREN
            ')' -> TokenKind.RPAREN
            else -> rejectSymbol(character)
        }
        val start = position
        advance()
        emit(kind, start)
    }

    private fun rejectSymbol(character: Char): Nothing {
        val code = when {
            character == ',' -> DiagnosticCode.SEM_AMBIGUOUS_INPUT
            character == '%' || character == '!' || character == '=' -> DiagnosticCode.SEM_UNSUPPORTED_OPERATOR
            character.code < ASCII_END -> DiagnosticCode.LEX_UNEXPECTED_CHAR
            else -> DiagnosticCode.LEX_UNSUPPORTED_UNICODE
        }
        val isPair = character.isHighSurrogate() && source.getOrNull(position + 1)?.isLowSurrogate() == true
        reject(code, span(position, position + if (isPair) 2 else 1))
    }

    private fun emit(kind: TokenKind, start: Int) {
        val limit = context.budget.maxTokens
        if (tokens.size >= limit) {
            context.stop(LimitKind.TOKENS, limit.toLong(), tokens.size + 1L, Measurement.OBSERVED, Stage.LEXING)
        }
        // The token, its span and its own copy of the text.
        context.retain(Stage.LEXING, 2 * WorkspaceUnits.RECORD + WorkspaceUnits.text(position - start))
        val text = source.substring(start, position)
        val isNumber = kind == TokenKind.INTEGER || kind == TokenKind.DECIMAL
        tokens.add(Token(kind, text, span(start, position), if (isNumber) asciiDigits(text) else text))
    }

    /** Reads each Arabic-Indic digit of one number as the ASCII digit of the same value. */
    private fun asciiDigits(text: String): String {
        if (text.none(::isArabicIndicDigit)) return text
        context.retain(Stage.LEXING, WorkspaceUnits.text(text.length))
        val ascii = CharArray(text.length)
        for (index in text.indices) {
            context.iterate(Stage.LEXING)
            val character = text[index]
            ascii[index] = if (isArabicIndicDigit(character)) '0' + (character - ARABIC_INDIC_ZERO) else character
        }
        return ascii.concatToString()
    }

    /** No token or diagnostic crosses a line break, so the current line locates [start]. */
    private fun span(start: Int, end: Int) = SourceSpan(start, end, line, start - lineStart + 1, sourceId)

    private fun isDigit(character: Char) = character in '0'..'9' ||
        (profile.acceptsArabicIndicDigits && isArabicIndicDigit(character))

    private fun isArabicIndicDigit(character: Char) = character in ARABIC_INDIC_ZERO..ARABIC_INDIC_NINE

    private fun isLetter(character: Char) = character in 'a'..'z' || character in 'A'..'Z'

    /** ASCII whitespace only: U+0009 to U+000D and U+0020. */
    private fun isWhitespace(character: Char) = character == ' ' || character in '\t'..'\r'

    private companion object {
        const val MINUS_SIGN = '\u2212'
        const val MULTIPLICATION_SIGN = '\u00D7'
        const val DIVISION_SIGN = '\u00F7'
        const val ARABIC_INDIC_ZERO = '\u0660'
        const val ARABIC_INDIC_NINE = '\u0669'
        const val ASCII_END = 128
    }
}
