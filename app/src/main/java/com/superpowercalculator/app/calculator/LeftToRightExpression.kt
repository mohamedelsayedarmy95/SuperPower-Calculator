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
internal class LeftToRightExpression(source: String) {
    /** Drawn position of each raw offset, or null when the raw text is already drawn in order. */
    private val drawnOffsets: IntArray? =
        if (source.none { it in '\u0660'..'\u0669' }) null else IntArray(source.length + 1)

    val text: String = if (drawnOffsets == null) source else buildString {
        append(LEFT_TO_RIGHT_OVERRIDE)
        for ((offset, character) in source.withIndex()) {
            drawnOffsets[offset] = length
            append(character)
            // An override ends with its paragraph.
            if (character == '\n' || character == '\r') append(LEFT_TO_RIGHT_OVERRIDE)
        }
        drawnOffsets[source.length] = length
    }

    fun toDrawn(rawOffset: Int): Int = drawnOffsets?.get(rawOffset) ?: rawOffset

    /** A position beside an override belongs to the nearest raw offset before it. */
    fun toRaw(drawnOffset: Int): Int {
        val offsets = drawnOffsets ?: return drawnOffset
        val found = offsets.binarySearch(drawnOffset)
        return if (found >= 0) found else (-found - 2).coerceAtLeast(0)
    }

    private companion object {
        const val LEFT_TO_RIGHT_OVERRIDE = '\u202D'
    }
}
