package com.superpowercalculator.app.calculator

/**
 * An expression prepared for drawing strictly from left to right.
 *
 * Unicode text layout orders Arabic-Indic numbers right to left around an operator even inside a
 * left-to-right paragraph. Twelve minus three would be drawn as three minus twelve, which is a
 * different calculation, so each paragraph of such an expression starts with an override.
 *
 * [text] is for drawing only. The raw expression, its selection, its diagnostics and anything that
 * is calculated, copied or saved never contain the override and keep their own offsets.
 */
internal class LeftToRightExpression(val source: String) {
    /** Drawn position of each raw offset, or null when the raw text is already drawn in order. */
    private val drawnOffsets: IntArray? =
        if (source.none { it in '\u0660'..'\u0669' }) null else IntArray(source.length + 1)

    val isTransformed: Boolean get() = drawnOffsets != null

    val text: String = if (drawnOffsets == null) source else buildString {
        for ((offset, character) in source.withIndex()) {
            val previous = source.getOrNull(offset - 1)
            // Put the mark before the next paragraph's content, never between CR and LF.
            if (offset == 0 || previous == '\n' || (previous == '\r' && character != '\n')) {
                append(LEFT_TO_RIGHT_OVERRIDE)
            }
            drawnOffsets[offset] = length
            append(character)
        }
        drawnOffsets[source.length] = length
    }

    fun toDrawn(rawOffset: Int): Int = drawnOffsets?.get(rawOffset) ?: rawOffset

    /** End of a nonempty drawn range, before any mark inserted after its last raw character. */
    fun endOfDrawnRange(rawEndExclusive: Int): Int = toDrawn(rawEndExclusive - 1) + 1

    /** Both boundaries of an inserted mark belong to the raw boundary it was inserted at. */
    fun toRaw(drawnOffset: Int): Int {
        val offsets = drawnOffsets ?: return drawnOffset
        val found = offsets.binarySearch(drawnOffset)
        return if (found >= 0) found else -found - 1
    }

    private companion object {
        const val LEFT_TO_RIGHT_OVERRIDE = '\u202D'
    }
}
