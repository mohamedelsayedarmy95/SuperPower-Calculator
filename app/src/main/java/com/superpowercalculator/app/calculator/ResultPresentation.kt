package com.superpowercalculator.app.calculator

/**
 * Presentation-only non-overlapping slice of a canonical exact result string.
 * Concatenating all slices in order reproduces the canonical string byte-for-byte.
 */
data class CanonicalLineSlice(
    val lineIndex: Int,
    val startOffset: Int,
    val endOffset: Int,
    val text: String,
)

enum class ExpressionSpeechTokenKind {
    NUMBER,
    DECIMAL_POINT,
    PLUS,
    MINUS,
    MULTIPLY,
    DIVIDE,
    POWER,
    LEFT_PAREN,
    RIGHT_PAREN,
    LITERAL_SYMBOL,
    ANS,
}

data class ExpressionSpeechToken(
    val kind: ExpressionSpeechTokenKind,
    val raw: String,
)

data class ValueSpeechSegment(
    val segmentIndex: Int,
    val totalSegments: Int,
    val startOffset: Int,
    val endOffset: Int,
    val text: String,
)

/**
 * Pure presentation layout, slicing, and deterministic speech helpers.
 * Never performs arithmetic, rounding, or truncation of mathematical values.
 */
object ResultPresentation {
    /** A null measurement means the one-line layout overflowed at the requested width. */
    fun fitsInline(
        display: ExactResultDisplay,
        availableWidthPx: Int,
        measureWidth: (String) -> Int?,
    ): Boolean {
        if (availableWidthPx <= 0) return false
        fun fits(text: String) = measureWidth(text)?.let { it <= availableWidthPx } == true
        return when (display.form) {
            ExactDisplayForm.FRACTION -> fits(display.numeratorText) && fits(display.denominatorText)
            ExactDisplayForm.INTEGER, ExactDisplayForm.DECIMAL -> fits(display.canonicalText)
        }
    }

    /**
     * Conservative starting width using measured glyphs at the render density. Each visible
     * row can still scroll if shaping or fallback makes its laid-out line wider.
     */
    fun readerCharsPerLine(availableWidthPx: Int, widestGlyphPx: Int): Int =
        if (widestGlyphPx > 0) (availableWidthPx / widestGlyphPx).coerceAtLeast(1) else 1

    /**
     * Slices [canonicalText] into contiguous, non-overlapping presentation lines of at most
     * [maxCharsPerLine] UTF-16 code units. Keeps `-`, `/`, and `.` attached to a neighboring
     * digit where width permits (when [maxCharsPerLine] >= 2) so no punctuation sign is
     * stranded alone at a line end.
     */
    fun sliceCanonicalText(canonicalText: String, maxCharsPerLine: Int): List<CanonicalLineSlice> {
        if (canonicalText.isEmpty()) return emptyList()
        if (maxCharsPerLine <= 0) {
            return listOf(CanonicalLineSlice(0, 0, canonicalText.length, canonicalText))
        }
        val slices = ArrayList<CanonicalLineSlice>()
        var offset = 0
        var lineIndex = 0
        while (offset < canonicalText.length) {
            var end = minOf(offset + maxCharsPerLine, canonicalText.length)
            if (end < canonicalText.length && maxCharsPerLine >= 2) {
                val lastChar = canonicalText[end - 1]
                // Avoid stranding '-', '/', or '.' at the very end of a line when room allows.
                if ((lastChar == '-' || lastChar == '/' || lastChar == '.') && end - offset > 1) {
                    end -= 1
                }
            }
            slices.add(
                CanonicalLineSlice(
                    lineIndex = lineIndex,
                    startOffset = offset,
                    endOffset = end,
                    text = canonicalText.substring(offset, end),
                ),
            )
            offset = end
            lineIndex++
        }
        return slices
    }

    /** Use integer layout pixels so a rounded-down cell still fits its measured control. */
    fun keypadColumnCount(availableWidthPx: Int, gutterPx: Int, minCellWidthPx: Int): Int {
        for (columns in 4 downTo 2) {
            val cellWidth = (availableWidthPx - gutterPx * (columns - 1)) / columns
            if (cellWidth >= minCellWidthPx) return columns
        }
        return 1
    }

    /**
     * Deterministic token stream for the explicit "Read expression" accessibility action.
     * Never infers missing parentheses or evaluates the expression.
     */
    fun tokenizeExpressionForSpeech(raw: String): List<ExpressionSpeechToken> {
        if (raw.isEmpty()) return emptyList()
        val tokens = ArrayList<ExpressionSpeechToken>()
        var i = 0
        while (i < raw.length) {
            val ch = raw[i]
            when {
                isDigit(ch) -> {
                    val start = i
                    while (i < raw.length && isDigit(raw[i])) i++
                    tokens.add(ExpressionSpeechToken(ExpressionSpeechTokenKind.NUMBER, raw.substring(start, i)))
                }
                ch == 'A' && raw.startsWith("Ans", i) &&
                    (i == 0 || !isNamePart(raw[i - 1])) &&
                    (i + 3 == raw.length || !isNamePart(raw[i + 3])) -> {
                    tokens.add(ExpressionSpeechToken(ExpressionSpeechTokenKind.ANS, "Ans"))
                    i += 3
                }
                ch == '.' -> {
                    tokens.add(ExpressionSpeechToken(ExpressionSpeechTokenKind.DECIMAL_POINT, "."))
                    i++
                }
                ch == '+' -> {
                    tokens.add(ExpressionSpeechToken(ExpressionSpeechTokenKind.PLUS, "+"))
                    i++
                }
                ch == '-' || ch == '−' -> {
                    tokens.add(ExpressionSpeechToken(ExpressionSpeechTokenKind.MINUS, ch.toString()))
                    i++
                }
                ch == '*' || ch == '×' -> {
                    tokens.add(ExpressionSpeechToken(ExpressionSpeechTokenKind.MULTIPLY, ch.toString()))
                    i++
                }
                ch == '/' || ch == '÷' -> {
                    tokens.add(ExpressionSpeechToken(ExpressionSpeechTokenKind.DIVIDE, ch.toString()))
                    i++
                }
                ch == '^' -> {
                    tokens.add(ExpressionSpeechToken(ExpressionSpeechTokenKind.POWER, "^"))
                    i++
                }
                ch == '(' -> {
                    tokens.add(ExpressionSpeechToken(ExpressionSpeechTokenKind.LEFT_PAREN, "("))
                    i++
                }
                ch == ')' -> {
                    tokens.add(ExpressionSpeechToken(ExpressionSpeechTokenKind.RIGHT_PAREN, ")"))
                    i++
                }
                ch == ' ' || ch in '\t'..'\r' -> i++
                else -> {
                    val cp = Character.codePointAt(raw, i)
                    val charCount = Character.charCount(cp)
                    tokens.add(
                        ExpressionSpeechToken(
                            ExpressionSpeechTokenKind.LITERAL_SYMBOL,
                            raw.substring(i, i + charCount),
                        ),
                    )
                    i += charCount
                }
            }
        }
        return tokens
    }

    private fun isDigit(ch: Char): Boolean = ch in '0'..'9' || ch in '\u0660'..'\u0669'

    private fun isNamePart(ch: Char): Boolean =
        ch in 'A'..'Z' || ch in 'a'..'z' || isDigit(ch) || ch == '_'

    /**
     * Breaks long canonical results into bounded, numbered spoken segments with explicit
     * character positions so screen-reader users can inspect every digit safely.
     */
    fun segmentLongValueForSpeech(
        canonicalText: String,
        segmentLength: Int = 24,
    ): List<ValueSpeechSegment> {
        if (canonicalText.isEmpty()) return emptyList()
        val effectiveSize = segmentLength.coerceAtLeast(1)
        val rawSlices = sliceCanonicalText(canonicalText, effectiveSize)
        val total = rawSlices.size
        return rawSlices.mapIndexed { idx, slice ->
            ValueSpeechSegment(
                segmentIndex = idx + 1,
                totalSegments = total,
                startOffset = slice.startOffset + 1,
                endOffset = slice.endOffset,
                text = slice.text,
            )
        }
    }
}
