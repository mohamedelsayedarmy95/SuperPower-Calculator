package com.superpowercalculator.app.calculator

import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.editableText
import androidx.compose.ui.semantics.getTextLayoutResult
import androidx.compose.ui.semantics.setSelection
import androidx.compose.ui.semantics.text
import androidx.compose.ui.semantics.textSelectionRange
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange

/**
 * Applied on the outer semantics modifier of the existing BasicTextField. Compose 1.7.6 otherwise
 * combines transformed EditableText with a raw selection and maps traversal offsets as if that text
 * still contained the inserted marks. Publish one raw coordinate system for both kinds of action.
 */
internal fun SemanticsPropertyReceiver.rawExpressionEditor(
    draft: ExpressionDraft,
    inputEpoch: Long,
    revision: Long,
    onSelection: (EditorInput) -> Unit,
) {
    editableText = AnnotatedString(draft.text)
    textSelectionRange = TextRange(draft.selectionStart, draft.selectionEnd)
    setSelection { start, end, _ ->
        if (start !in 0..draft.text.length || end !in 0..draft.text.length ||
            ExpressionEdit.isInsideSurrogatePair(draft.text, start) ||
            ExpressionEdit.isInsideSurrogatePair(draft.text, end) ||
            (start == draft.selectionStart && end == draft.selectionEnd)
        ) {
            false
        } else {
            onSelection(EditorInput(inputEpoch, draft.text, start, end, composition = null, selectionRevision = revision))
            true
        }
    }
    // This platform result has drawn offsets. Returning false avoids reporting those as raw
    // character bounds or using them for line/page traversal against a different string.
    getTextLayoutResult { false }
}

/** The visible preview and its raw semantic text are peers on one node. */
internal fun SemanticsPropertyReceiver.rawExpressionPreview(source: String) {
    text = AnnotatedString(source)
    getTextLayoutResult { false }
}
