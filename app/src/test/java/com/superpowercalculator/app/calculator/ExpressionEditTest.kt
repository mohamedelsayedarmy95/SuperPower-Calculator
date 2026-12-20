package com.superpowercalculator.app.calculator

import com.superpowercalculator.math.contracts.SourceSpan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpressionEditTest {
    @Test
    fun insertAndReplaceAtSelectionPreserveExactCaretAndRawCharacters() {
        val initial = ExpressionDraft("0.1+0.2", selectionStart = 3, selectionEnd = 4)
        val replaced = ExpressionEdit.insertAtSelection(initial, "−") as EditOutcome.Accepted
        assertTrue(replaced.textChanged)
        assertEquals("0.1−0.2", replaced.draft.text)
        assertEquals(4, replaced.draft.selectionStart)
        assertEquals(4, replaced.draft.selectionEnd)
    }

    @Test
    fun backspaceAtZeroIsNoOpAndSurrogatePairDeletesWholeCodePoint() {
        val atZero = ExpressionEdit.deleteBackward(ExpressionDraft("12", 0, 0)) as EditOutcome.Accepted
        assertFalse(atZero.textChanged)
        assertEquals("12", atZero.draft.text)

        val emoji = "\uD83D\uDE00" // U+1F600 (2 UTF-16 code units)
        val draft = ExpressionDraft("1${emoji}2", 3, 3)
        val deleted = ExpressionEdit.deleteBackward(draft) as EditOutcome.Accepted
        assertTrue(deleted.textChanged)
        assertEquals("12", deleted.draft.text)
        assertEquals(1, deleted.draft.selectionStart)
        assertFalse(deleted.draft.text.any { Character.isSurrogate(it) })
    }

    @Test
    fun inputLengthCapAccepts4096AndRejects4097Atomically() {
        val exactCap = "1".repeat(4096)
        val accepted = ExpressionEdit.insertAtSelection(ExpressionDraft(), exactCap) as EditOutcome.Accepted
        assertEquals(4096, accepted.draft.text.length)

        val overCap = ExpressionEdit.insertAtSelection(accepted.draft, "2") as EditOutcome.Rejected
        assertEquals(EditRejectionReason.EXCEEDS_INPUT_LIMIT, overCap.reason)
        assertEquals(4097, overCap.attemptedUtf16Length)

        val externalOverCap = ExpressionEdit.applyExternalEdit(
            current = ExpressionDraft("2+2", 3, 3),
            candidateText = "9".repeat(4933),
            candidateSelectionStart = 4933,
            candidateSelectionEnd = 4933,
        ) as EditOutcome.Rejected
        assertEquals(EditRejectionReason.EXCEEDS_INPUT_LIMIT, externalOverCap.reason)
        assertEquals(4933, externalOverCap.attemptedUtf16Length)
    }

    @Test
    fun disallowedBidiAndInvisibleControlsAreRejectedAtomicallyWhileAsciiWhitespaceIsPreserved() {
        val hostileControls = listOf(
            "1\u202E+2", // RLO
            "1\u2066+2\u2069", // LRI/PDI
            "1\u200F+2", // RLM
            "1\u200E+2", // LRM
            "1\u061C+2", // ALM
            "1\u200B+2", // ZWSP
            "1\uFEFF+2", // BOM
            "1\u00AD+2", // Soft hyphen
            "1\u0000+2", // NUL
            "1\u007F+2", // DEL
        )
        val base = ExpressionDraft("1+1", 3, 3)
        for (candidate in hostileControls) {
            val outcome = ExpressionEdit.applyExternalEdit(base, candidate, candidate.length, candidate.length)
            assertTrue("Expected rejection for hostile input", outcome is EditOutcome.Rejected)
            assertEquals(EditRejectionReason.DISALLOWED_CONTROL_OR_BIDI, (outcome as EditOutcome.Rejected).reason)
        }

        val withWhitespace = " 1\t+\r\n2\u000B\u000C "
        val allowed = ExpressionEdit.applyExternalEdit(base, withWhitespace, 2, 2) as EditOutcome.Accepted
        assertTrue(allowed.textChanged)
        assertEquals(withWhitespace, allowed.draft.text)
    }

    @Test
    fun visibleUnsupportedSymbolsStayRawWithoutSilentNormalization() {
        val visibleSamples = listOf("١٢", "sin(1)", "5%", "1,5", "2=2")
        for (sample in visibleSamples) {
            val outcome = ExpressionEdit.insertAtSelection(ExpressionDraft(), sample) as EditOutcome.Accepted
            assertEquals(sample, outcome.draft.text)
        }
    }

    @Test
    fun diagnosticSpanValidationRejectsWrongSourceOutOfBoundsAndMidSurrogate() {
        val emoji = "\uD83D\uDE00"
        val raw = "1+${emoji}" // length 4; surrogate occupies indices 2 and 3

        val valid = ExpressionEdit.validateDiagnosticSpan(
            span = SourceSpan(2, 4, 1, 3, "src-1"),
            expectedSourceId = "src-1",
            rawText = raw,
        )
        assertEquals(ValidatedSpan(2, 4, 1, 3), valid)

        val emptyInsertion = ExpressionEdit.validateDiagnosticSpan(
            span = SourceSpan(4, 4, 1, 5, "src-1"),
            expectedSourceId = "src-1",
            rawText = raw,
        )
        assertTrue(emptyInsertion != null && emptyInsertion.isEmpty)

        assertNull(
            ExpressionEdit.validateDiagnosticSpan(
                span = SourceSpan(2, 4, 1, 3, "wrong-src"),
                expectedSourceId = "src-1",
                rawText = raw,
            ),
        )
        assertNull(
            ExpressionEdit.validateDiagnosticSpan(
                span = SourceSpan(2, 5, 1, 3, "src-1"),
                expectedSourceId = "src-1",
                rawText = raw,
            ),
        )
        // Index 3 is between high surrogate (2) and low surrogate (3) -> must be rejected.
        assertNull(
            ExpressionEdit.validateDiagnosticSpan(
                span = SourceSpan(2, 3, 1, 3, "src-1"),
                expectedSourceId = "src-1",
                rawText = raw,
            ),
        )
        assertNull(
            ExpressionEdit.validateDiagnosticSpan(
                span = SourceSpan(3, 4, 1, 4, "src-1"),
                expectedSourceId = "src-1",
                rawText = raw,
            ),
        )
    }

    @Test
    fun keypadOrderIsFixedAndCoversAllSupportedSymbolsOnly() {
        assertEquals(
            listOf("(", ")", "^", "⌫", "7", "8", "9", "÷", "4", "5", "6", "×", "1", "2", "3", "−", "0", ".", "+"),
            KeypadKey.ORDERED_KEYS.map { it.glyph },
        )
    }
}
