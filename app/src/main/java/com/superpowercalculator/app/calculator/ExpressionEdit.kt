package com.superpowercalculator.app.calculator

import com.superpowercalculator.math.contracts.Budget
import com.superpowercalculator.math.contracts.SourceSpan

/**
 * Immutable raw UTF-16 expression draft and selection state.
 * Preserves raw user characters without silent normalization or display grouping.
 */
data class ExpressionDraft(
    val text: String = "",
    val selectionStart: Int = 0,
    val selectionEnd: Int = 0,
) {
    init {
        require(text.length <= ExpressionEdit.MAX_INPUT_UTF16_UNITS) {
            "draft exceeds ${ExpressionEdit.MAX_INPUT_UTF16_UNITS} UTF-16 units"
        }
        require(selectionStart in 0..text.length) {
            "selectionStart $selectionStart out of bounds 0..${text.length}"
        }
        require(selectionEnd in 0..text.length) {
            "selectionEnd $selectionEnd out of bounds 0..${text.length}"
        }
    }

    val minSelection: Int get() = minOf(selectionStart, selectionEnd)
    val maxSelection: Int get() = maxOf(selectionStart, selectionEnd)
    val hasSelection: Boolean get() = selectionStart != selectionEnd
    val isEmpty: Boolean get() = text.isEmpty()
}

enum class EditRejectionReason {
    EXCEEDS_INPUT_LIMIT,
    DISALLOWED_CONTROL_OR_BIDI,
}

sealed class EditOutcome {
    data class Accepted(
        val draft: ExpressionDraft,
        val textChanged: Boolean,
    ) : EditOutcome()

    data class Rejected(
        val reason: EditRejectionReason,
        val attemptedUtf16Length: Int? = null,
    ) : EditOutcome()
}

/**
 * Validated half-open UTF-16 diagnostic range guaranteed to belong to the exact
 * originating [sourceId] and valid code-point boundaries inside the current raw draft.
 */
data class ValidatedSpan(
    val start: Int,
    val end: Int,
    val line: Int,
    val column: Int,
) {
    val isEmpty: Boolean get() = start == end
}

/**
 * Supported keypad controls in fixed mathematical layout order (unchanged in RTL locales).
 */
enum class KeypadKey(
    val glyph: String,
    val insertedText: String?,
    val isOperator: Boolean,
    val spansTwoColumnsInFourColumnGrid: Boolean = false,
) {
    LEFT_PAREN("(", "(", isOperator = false),
    RIGHT_PAREN(")", ")", isOperator = false),
    POWER("^", "^", isOperator = false),
    BACKSPACE("⌫", null, isOperator = false),
    SEVEN("7", "7", isOperator = false),
    EIGHT("8", "8", isOperator = false),
    NINE("9", "9", isOperator = false),
    DIVIDE("÷", "÷", isOperator = true),
    FOUR("4", "4", isOperator = false),
    FIVE("5", "5", isOperator = false),
    SIX("6", "6", isOperator = false),
    MULTIPLY("×", "×", isOperator = true),
    ONE("1", "1", isOperator = false),
    TWO("2", "2", isOperator = false),
    THREE("3", "3", isOperator = false),
    MINUS("−", "−", isOperator = true),
    ZERO("0", "0", isOperator = false, spansTwoColumnsInFourColumnGrid = true),
    DECIMAL(".", ".", isOperator = false),
    PLUS("+", "+", isOperator = true),
    /** Dedicated action outside the fixed mathematical grid. */
    ANS("Ans", "Ans", isOperator = false),
    /** Memory recall inserts the name, never the stored value's text. */
    MEM("Mem", "Mem", isOperator = false),
    ;

    companion object {
        val ORDERED_KEYS: List<KeypadKey> = entries.filter { it != ANS && it != MEM }
    }
}

/**
 * Pure, deterministic UTF-16 editing and diagnostic-span validation rules.
 */
object ExpressionEdit {
    const val MAX_INPUT_UTF16_UNITS: Int = Budget.MAX_INPUT_UNITS

    fun insertAtSelection(draft: ExpressionDraft, insertion: String): EditOutcome {
        if (insertion.isEmpty()) {
            return EditOutcome.Accepted(draft, textChanged = false)
        }
        val start = expandStartOutOfSurrogate(draft.text, draft.minSelection)
        val end = expandEndOutOfSurrogate(draft.text, draft.maxSelection)
        val mergedLengthLong = draft.text.length.toLong() - (end - start).toLong() + insertion.length.toLong()
        if (mergedLengthLong > MAX_INPUT_UTF16_UNITS) {
            return EditOutcome.Rejected(
                reason = EditRejectionReason.EXCEEDS_INPUT_LIMIT,
                attemptedUtf16Length = mergedLengthLong.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
            )
        }
        if (containsDisallowedControlOrBidi(insertion)) {
            return EditOutcome.Rejected(reason = EditRejectionReason.DISALLOWED_CONTROL_OR_BIDI)
        }
        val merged = buildString(mergedLengthLong.toInt()) {
            append(draft.text, 0, start)
            append(insertion)
            append(draft.text, end, draft.text.length)
        }
        val caret = start + insertion.length
        return EditOutcome.Accepted(
            draft = ExpressionDraft(merged, caret, caret),
            textChanged = true,
        )
    }

    fun deleteBackward(draft: ExpressionDraft): EditOutcome {
        val start = draft.minSelection
        val end = draft.maxSelection
        if (start != end) {
            val safeStart = expandStartOutOfSurrogate(draft.text, start)
            val safeEnd = expandEndOutOfSurrogate(draft.text, end)
            val updated = buildString(draft.text.length - (safeEnd - safeStart)) {
                append(draft.text, 0, safeStart)
                append(draft.text, safeEnd, draft.text.length)
            }
            return EditOutcome.Accepted(
                draft = ExpressionDraft(updated, safeStart, safeStart),
                textChanged = true,
            )
        }
        if (start == 0) {
            return EditOutcome.Accepted(draft, textChanged = false)
        }
        val deleteFrom = previousCodePointBoundary(draft.text, start)
        val updated = buildString(draft.text.length - (start - deleteFrom)) {
            append(draft.text, 0, deleteFrom)
            append(draft.text, start, draft.text.length)
        }
        return EditOutcome.Accepted(
            draft = ExpressionDraft(updated, deleteFrom, deleteFrom),
            textChanged = true,
        )
    }

    /**
     * Validates a candidate text/selection update from the platform editor (IME, hardware
     * keyboard, or paste). Bounds UTF-16 length before retaining and atomically rejects
     * disallowed invisible or bidi formatting characters while preserving prior state.
     */
    fun applyExternalEdit(
        current: ExpressionDraft,
        candidateText: String,
        candidateSelectionStart: Int,
        candidateSelectionEnd: Int,
    ): EditOutcome {
        if (candidateText.length > MAX_INPUT_UTF16_UNITS) {
            return EditOutcome.Rejected(
                reason = EditRejectionReason.EXCEEDS_INPUT_LIMIT,
                attemptedUtf16Length = candidateText.length,
            )
        }
        val clampedStart = clampToValidBoundary(candidateText, candidateSelectionStart)
        val clampedEnd = clampToValidBoundary(candidateText, candidateSelectionEnd)
        if (candidateText == current.text) {
            return EditOutcome.Accepted(
                draft = ExpressionDraft(current.text, clampedStart, clampedEnd),
                textChanged = false,
            )
        }
        if (containsDisallowedControlOrBidi(candidateText)) {
            return EditOutcome.Rejected(reason = EditRejectionReason.DISALLOWED_CONTROL_OR_BIDI)
        }
        return EditOutcome.Accepted(
            draft = ExpressionDraft(candidateText, clampedStart, clampedEnd),
            textChanged = true,
        )
    }

    /**
     * Checks whether [text] contains any invisible formatting control, bidi control/isolate/override,
     * or C0/C1 control outside the accepted ASCII whitespace set (U+0009..U+000D and U+0020).
     */
    fun containsDisallowedControlOrBidi(text: String): Boolean {
        var index = 0
        while (index < text.length) {
            val codePoint = Character.codePointAt(text, index)
            if (isDisallowedControlOrBidi(codePoint)) {
                return true
            }
            index += Character.charCount(codePoint)
        }
        return false
    }

    fun isDisallowedControlOrBidi(codePoint: Int): Boolean {
        if (codePoint in 0x0009..0x000D || codePoint == 0x0020) {
            return false
        }
        if (codePoint in 0x0000..0x001F || codePoint in 0x007F..0x009F) {
            return true
        }
        if (codePoint == 0x00AD || codePoint == 0x061C || codePoint == 0xFEFF) {
            return true
        }
        if (codePoint in 0x200B..0x200F || codePoint in 0x202A..0x202E || codePoint in 0x2060..0x2069) {
            return true
        }
        if (codePoint in 0xFFF9..0xFFFB) {
            return true
        }
        val type = Character.getType(codePoint).toByte()
        return type == Character.CONTROL || type == Character.FORMAT
    }

    /**
     * Validates an engine diagnostic [SourceSpan] against the exact originating snapshot.
     * Never shifts or synthesizes a span when invalid or misaligned with UTF-16 surrogates.
     */
    fun validateDiagnosticSpan(
        span: SourceSpan?,
        expectedSourceId: String,
        rawText: String,
    ): ValidatedSpan? {
        if (span == null) return null
        if (span.sourceId != expectedSourceId) return null
        if (span.start < 0 || span.end < span.start || span.end > rawText.length) return null
        if (isInsideSurrogatePair(rawText, span.start) || isInsideSurrogatePair(rawText, span.end)) {
            return null
        }
        return ValidatedSpan(
            start = span.start,
            end = span.end,
            line = span.line,
            column = span.column,
        )
    }

    fun isInsideSurrogatePair(text: String, offset: Int): Boolean =
        offset > 0 &&
            offset < text.length &&
            Character.isHighSurrogate(text[offset - 1]) &&
            Character.isLowSurrogate(text[offset])

    private fun previousCodePointBoundary(text: String, offset: Int): Int {
        val prev = offset - 1
        return if (prev > 0 && Character.isLowSurrogate(text[prev]) && Character.isHighSurrogate(text[prev - 1])) {
            prev - 1
        } else {
            prev
        }
    }

    private fun expandStartOutOfSurrogate(text: String, offset: Int): Int =
        if (isInsideSurrogatePair(text, offset)) offset - 1 else offset

    private fun expandEndOutOfSurrogate(text: String, offset: Int): Int =
        if (isInsideSurrogatePair(text, offset)) offset + 1 else offset

    private fun clampToValidBoundary(text: String, rawOffset: Int): Int {
        val clamped = rawOffset.coerceIn(0, text.length)
        return if (isInsideSurrogatePair(text, clamped)) clamped + 1 else clamped
    }
}
