package com.superpowercalculator.app.calculator

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsConfiguration
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.copyText
import androidx.compose.ui.semantics.editableText
import androidx.compose.ui.semantics.getTextLayoutResult
import androidx.compose.ui.semantics.setSelection
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import java.text.Bidi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The platform's own Unicode bidirectional algorithm decides what a reader would see. */
class LeftToRightExpressionTest {
    /** One line of [text] in drawn order, laid out in a left-to-right paragraph. */
    private fun drawnOrder(text: String): String {
        val layout = Bidi(text, Bidi.DIRECTION_LEFT_TO_RIGHT)
        val levels = ByteArray(text.length) { layout.getLevelAt(it).toByte() }
        val characters = Array<Any>(text.length) { text[it] }
        Bidi.reorderVisually(levels, 0, characters, 0, characters.size)
        return characters.joinToString("").replace("\u202D", "")
    }

    /** Rejects drawing the raw text: twelve minus three would read as three minus twelve. */
    @Test
    fun arabicDigitsAreDrawnInCalculationOrder() {
        assertEquals("\u0663\u2212\u0661\u0662", drawnOrder("\u0661\u0662\u2212\u0663"))
        for (operator in listOf("+", "-", "\u2212", "*", "\u00D7", "/", "\u00F7", "^")) {
            val expression = "(\u0661\u0662$operator\u0663.5)${operator}Ans$operator\u0664"
            assertEquals(expression, drawnOrder(LeftToRightExpression(expression).text))
        }
    }

    /** Rejects an override that covers only the first line. */
    @Test
    fun everyLineIsDrawnInOrder() {
        val lines = LeftToRightExpression("\u0661+\u0662\n\u0663\u2212\u0664").text.split('\n')
        assertEquals(listOf("\u0661+\u0662", "\u0663\u2212\u0664"), lines.map(::drawnOrder))
    }

    /** Rejects changing text that is already drawn in order. */
    @Test
    fun ordinaryExpressionsAreUntouched() {
        for (source in listOf("", "12\u22123.5", "Ans\u00D73\n+A")) {
            val expression = LeftToRightExpression(source)
            assertEquals(source, expression.text)
            for (offset in 0..source.length) {
                assertEquals(offset, expression.toDrawn(offset))
                assertEquals(offset, expression.toRaw(offset))
            }
        }
    }

    /** Rejects a cursor, selection or error mark that is off by the characters added for drawing. */
    @Test
    fun rawOffsetsSurviveDrawing() {
        val source = "\u0661\u0662\n\u0663"
        val expression = LeftToRightExpression(source)
        assertEquals("\u202D\u0661\u0662\n\u202D\u0663", expression.text)
        assertEquals(listOf(1, 2, 3, 5, 6), (0..source.length).map(expression::toDrawn))
        assertEquals(listOf(0, 0, 1, 2, 3, 3, 4), (0..expression.text.length).map(expression::toRaw))
    }

    /** Rejects breaking a CRLF pair or mapping either side of an inserted mark to the last line. */
    @Test
    fun crlfAndIsolatedCrKeepTheirRawBoundary() {
        assertMapping(
            source = "\u0661\r\n\u0662", drawn = "\u202D\u0661\r\n\u202D\u0662",
            forward = listOf(1, 2, 3, 5, 6), inverse = listOf(0, 0, 1, 2, 3, 3, 4),
        )
        assertMapping(
            source = "\u0661\r\u0662", drawn = "\u202D\u0661\r\u202D\u0662",
            forward = listOf(1, 2, 4, 5), inverse = listOf(0, 0, 1, 2, 2, 3),
        )
    }

    /** Rejects marks beyond the trailing break or lost boundaries across empty paragraphs. */
    @Test
    fun consecutiveAndTrailingBreaksKeepBothEndsBounded() {
        assertMapping(
            source = "\u0661\n\n\u0662\r\n", drawn = "\u202D\u0661\n\u202D\n\u202D\u0662\r\n",
            forward = listOf(1, 2, 4, 6, 7, 8, 9), inverse = listOf(0, 0, 1, 2, 2, 3, 3, 4, 5, 6),
        )
    }

    /** Rejects splitting a surrogate pair or extending a half-open diagnostic through an inserted mark. */
    @Test
    fun surrogateSelectionAndDiagnosticRangesStayInTheirParagraph() {
        val source = "\u0661\uD83D\uDE00\n\u0662"
        val expression = assertMapping(
            source, "\u202D\u0661\uD83D\uDE00\n\u202D\u0662",
            forward = listOf(1, 2, 3, 4, 6, 7), inverse = listOf(0, 0, 1, 2, 3, 4, 4, 5),
        )
        assertEquals("\uD83D\uDE00", expression.text.substring(expression.toDrawn(1), expression.endOfDrawnRange(3)))
        assertEquals("\n", expression.text.substring(expression.toDrawn(3), expression.endOfDrawnRange(4)))
        assertEquals(6, expression.toDrawn(4)) // A caret at the next line goes after its mark.
    }

    /** Rejects publishing drawn text or remapping accessibility traversal offsets a second time. */
    @Test
    fun rawEditorSemanticsUseRawSelectionForBothKindsOfAction() {
        val source = "\u0661\u0662\u2212\u0663"
        val draft = ExpressionDraft(source, 0, 4)
        val requests = mutableListOf<EditorInput>()
        val semantics = SemanticsConfiguration().apply {
            editableText = AnnotatedString(LeftToRightExpression(source).text)
            setSelection { _, _, _ -> error("Drawing-relative selection action was retained") }
            getTextLayoutResult { error("Drawing-relative layout action was retained") }
            copyText { true }
            rawExpressionEditor(draft, 8, revision = 2) { requests.add(it) }
        }
        assertEquals(source, semantics[SemanticsProperties.EditableText].text)
        assertEquals(TextRange(0, 4), semantics[SemanticsProperties.TextSelectionRange])
        val select = requireNotNull(semantics[SemanticsActions.SetSelection].action)
        assertTrue(select(4, 1, true))
        assertTrue(select(1, 3, false))
        assertFalse(select(0, 5, false))
        assertFalse(select(0, 4, true))
        assertEquals(
            listOf(EditorInput(8, source, 4, 1, null, 2), EditorInput(8, source, 1, 3, null, 2)),
            requests,
        )
        assertFalse(requireNotNull(semantics[SemanticsActions.GetTextLayoutResult].action)(mutableListOf()))
        assertTrue(requireNotNull(semantics[SemanticsActions.CopyText].action)())
    }

    /** Rejects a semantic selection that splits a code point or sends visual text to the editor. */
    @Test
    fun rawSemanticSelectionUsesTheNormalEditorEventBoundary() {
        val controller = CalculationSessionController(mainPoster = MainThreadPoster { it.run() })
        val source = "\u0661\uD83D\uDE00+\u0662"
        controller.onInsertText(source)
        val state = controller.currentState
        val semantics = SemanticsConfiguration().apply {
            rawExpressionEditor(state.draft, state.editorInputEpoch, state.revision) { input ->
                controller.onExternalTextChange(
                    input.text, input.selectionStart, input.selectionEnd, input.epoch, input.composition,
                    input.selectionRevision,
                )
            }
        }
        val select = requireNotNull(semantics[SemanticsActions.SetSelection].action)
        assertFalse(select(2, 3, true))
        assertEquals(state.draft, controller.currentState.draft)
        assertTrue(select(3, 1, false))
        assertEquals(ExpressionDraft(source, 3, 1), controller.currentState.draft)

        // An IME can edit the text without rotating the editor epoch.
        val rewritten = "$source+1"
        controller.onExternalTextChange(rewritten, rewritten.length, rewritten.length, state.editorInputEpoch)
        assertEquals(state.editorInputEpoch, controller.currentState.editorInputEpoch)
        select(1, 3, true)
        assertEquals(ExpressionDraft(rewritten, rewritten.length, rewritten.length), controller.currentState.draft)
        controller.dispose()
    }

    /** Rejects exposing LRO characters or drawn geometry on either history preview. */
    @Test
    fun historyPreviewSemanticsExposeOnlyTheOriginalText() {
        val source = "\u0661\u0662\u2212\u0663"
        val expression = LeftToRightExpression(source)
        assertTrue(expression.isTransformed)
        val semantics = SemanticsConfiguration().apply {
            text = AnnotatedString(expression.text)
            rawExpressionPreview(expression.source)
        }
        assertEquals(source, semantics[SemanticsProperties.Text].single().text)
        assertFalse(requireNotNull(semantics[SemanticsActions.GetTextLayoutResult].action)(mutableListOf()))
    }

    private fun assertMapping(source: String, drawn: String, forward: List<Int>, inverse: List<Int>): LeftToRightExpression {
        val expression = LeftToRightExpression(source)
        assertEquals(source, expression.source)
        assertEquals(drawn, expression.text)
        assertEquals(forward, (0..source.length).map(expression::toDrawn))
        assertEquals(inverse, (0..drawn.length).map(expression::toRaw))
        for (offset in 0..source.length) assertEquals(offset, expression.toRaw(expression.toDrawn(offset)))
        return expression
    }
}
