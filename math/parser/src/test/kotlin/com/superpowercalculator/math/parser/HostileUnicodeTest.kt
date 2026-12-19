package com.superpowercalculator.math.parser

import com.superpowercalculator.math.contracts.DiagnosticCode
import com.superpowercalculator.math.contracts.DiagnosticCode.LEX_UNEXPECTED_CHAR
import com.superpowercalculator.math.contracts.DiagnosticCode.LEX_UNSUPPORTED_UNICODE
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/**
 * Look-alike, invisible and broken characters are rejected where they stand. Nothing is
 * normalised into ASCII behind the user's back.
 */
@RunWith(Parameterized::class)
class HostileUnicodeTest(
    private val label: String,
    private val source: String,
    private val code: DiagnosticCode,
    private val start: Int,
    private val end: Int,
) {
    @Test
    fun characterIsRejectedWithItsExactRange() {
        val diagnostic = rejection(source)

        assertEquals(label, code, diagnostic.code)
        assertEquals("start", start, diagnostic.span?.start)
        assertEquals("end", end, diagnostic.span?.end)
    }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun vectors(): List<Array<Any>> = listOf(
            arrayOf("superscript two", "3\u00B2", LEX_UNSUPPORTED_UNICODE, 1, 2),
            arrayOf("square root sign", "\u221A4", LEX_UNSUPPORTED_UNICODE, 0, 1),
            arrayOf("greek pi", "2*\u03C0", LEX_UNSUPPORTED_UNICODE, 2, 3),
            arrayOf("summation sign", "\u22111", LEX_UNSUPPORTED_UNICODE, 0, 1),
            arrayOf("arabic-indic digits", "\u0661+\u0661", LEX_UNSUPPORTED_UNICODE, 0, 1),
            arrayOf("no-break space", "1\u00A0+1", LEX_UNSUPPORTED_UNICODE, 1, 2),
            arrayOf("byte order mark", "\uFEFF1", LEX_UNSUPPORTED_UNICODE, 0, 1),
            arrayOf("zero width space", "1\u200B+1", LEX_UNSUPPORTED_UNICODE, 1, 2),
            arrayOf("right-to-left override", "\u202E1", LEX_UNSUPPORTED_UNICODE, 0, 1),
            arrayOf("fullwidth digit", "\uFF11", LEX_UNSUPPORTED_UNICODE, 0, 1),
            arrayOf("astral pair", "1+\uD83D\uDE00", LEX_UNSUPPORTED_UNICODE, 2, 4),
            arrayOf("isolated high surrogate", "1+\uD800", LEX_UNSUPPORTED_UNICODE, 2, 3),
            arrayOf("isolated low surrogate", "\uDC00", LEX_UNSUPPORTED_UNICODE, 0, 1),
            arrayOf("file separator control", "1\u001C2", LEX_UNEXPECTED_CHAR, 1, 2),
            arrayOf("null control", "\u00001", LEX_UNEXPECTED_CHAR, 0, 1),
        )
    }
}
