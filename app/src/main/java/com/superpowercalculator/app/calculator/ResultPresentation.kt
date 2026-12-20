package com.superpowercalculator.app.calculator

import kotlin.math.floor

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
    private const val MONOSPACE_WIDTH_RATIO: Float = 0.62f

    /**
     * Computes whether an exact value fits inline at its full scaled typography size
     * without shrinking or clipping. When false, the UI routes cleanly to Full Result Reader.
     */
    fun fitsInline(
        display: ExactResultDisplay,
        availableWidthDp: Float,
        fontScale: Float,
        isMediumOrUp: Boolean,
    ): Boolean {
        if (availableWidthDp <= 0f || fontScale <= 0f) return false
        val safeScale = fontScale.coerceAtLeast(1f)
        return when (display.form) {
            ExactDisplayForm.FRACTION -> {
                val componentSizeDp = 30f * safeScale
                val charWidthDp = componentSizeDp * MONOSPACE_WIDTH_RATIO
                val maxComponentLength = maxOf(display.numeratorText.length, display.denominatorText.length)
                maxComponentLength * charWidthDp <= availableWidthDp
            }
            ExactDisplayForm.INTEGER,
            ExactDisplayForm.DECIMAL,
            -> {
                val baseSizeDp = if (isMediumOrUp) 52f else 44f
                val charWidthDp = (baseSizeDp * safeScale) * MONOSPACE_WIDTH_RATIO
                display.canonicalText.length * charWidthDp <= availableWidthDp
            }
        }
    }

    /**
     * Estimates character capacity per line in the Full Result Reader from available width
     * and the scaled monospace reader font size (22 sp). Returns 0 if even one glyph cannot fit,
     * signalling the UI to provide an accessible horizontal viewport for that line.
     */
    fun readerCharsPerLine(availableWidthDp: Float, fontScale: Float): Int {
        if (availableWidthDp <= 0f || fontScale <= 0f) return 0
        val glyphAdvanceDp = (22f * fontScale) * MONOSPACE_WIDTH_RATIO
        return floor(availableWidthDp / glyphAdvanceDp).toInt().coerceAtLeast(0)
    }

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

    /**
     * Computes how many columns the keypad can fit while guaranteeing every key is at least
     * 48 dp wide and can display its scaled 24 sp glyph with horizontal padding.
     */
    fun keypadColumnCount(
        availableWidthDp: Float,
        gutterDp: Float = 8f,
        fontScale: Float = 1f,
    ): Int {
        val glyphWidthDp = (24f * fontScale.coerceAtLeast(1f)) * MONOSPACE_WIDTH_RATIO
        // Account for 8 dp horizontal padding per side + 3 dp focus-ring inset + 1 dp border per side.
        val minCellWidthDp = maxOf(48f, glyphWidthDp + 24f)
        for (columns in listOf(4, 3, 2)) {
            val totalGutters = gutterDp * (columns - 1)
            val cellWidth = (availableWidthDp - totalGutters) / columns
            if (cellWidth >= minCellWidthDp) return columns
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
                ch in '0'..'9' -> {
                    val start = i
                    while (i < raw.length && raw[i] in '0'..'9') i++
                    tokens.add(ExpressionSpeechToken(ExpressionSpeechTokenKind.NUMBER, raw.substring(start, i)))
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
