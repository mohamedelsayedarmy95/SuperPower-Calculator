package com.superpowercalculator.math.parser

import com.superpowercalculator.math.contracts.DiagnosticCode
import com.superpowercalculator.math.contracts.DiagnosticCode.LEX_EMPTY_INPUT
import com.superpowercalculator.math.contracts.DiagnosticCode.LEX_INVALID_DECIMAL
import com.superpowercalculator.math.contracts.DiagnosticCode.LEX_UNEXPECTED_CHAR
import com.superpowercalculator.math.contracts.DiagnosticCode.PARSE_INCOMPLETE_EXPR
import com.superpowercalculator.math.contracts.DiagnosticCode.PARSE_TRAILING_TOKENS
import com.superpowercalculator.math.contracts.DiagnosticCode.PARSE_UNCLOSED_PAREN
import com.superpowercalculator.math.contracts.DiagnosticCode.PARSE_UNEXPECTED_TOKEN
import com.superpowercalculator.math.contracts.DiagnosticCode.SEM_AMBIGUOUS_INPUT
import com.superpowercalculator.math.contracts.DiagnosticCode.SEM_UNKNOWN_FUNCTION
import com.superpowercalculator.math.contracts.DiagnosticCode.SEM_UNSUPPORTED_OPERATOR
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/** Every malformed or unsupported input gets an exact identifier and range, never a guess. */
@RunWith(Parameterized::class)
class InvalidExpressionTest(
    private val source: String,
    private val code: DiagnosticCode,
    private val start: Int,
    private val end: Int,
) {
    @Test
    fun rejectionNamesTheProblemAndItsRange() {
        val diagnostic = rejection(source)

        assertEquals(code, diagnostic.code)
        assertEquals("start", start, diagnostic.span?.start)
        assertEquals("end", end, diagnostic.span?.end)
    }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "[{0}] {1}")
        fun vectors(): List<Array<Any>> = listOf(
            arrayOf("", LEX_EMPTY_INPUT, 0, 0),
            arrayOf("   ", LEX_EMPTY_INPUT, 0, 3),
            arrayOf("\t\r\n", LEX_EMPTY_INPUT, 0, 3),
            arrayOf("2+", PARSE_INCOMPLETE_EXPR, 2, 2),
            arrayOf("(", PARSE_INCOMPLETE_EXPR, 1, 1),
            arrayOf("-", PARSE_INCOMPLETE_EXPR, 1, 1),
            arrayOf("2^", PARSE_INCOMPLETE_EXPR, 2, 2),
            arrayOf("(2", PARSE_UNCLOSED_PAREN, 0, 1),
            arrayOf("((1+2)", PARSE_UNCLOSED_PAREN, 0, 1),
            arrayOf("2)", PARSE_UNEXPECTED_TOKEN, 1, 2),
            arrayOf(")", PARSE_UNEXPECTED_TOKEN, 0, 1),
            arrayOf("()", PARSE_UNEXPECTED_TOKEN, 1, 2),
            arrayOf("/", PARSE_UNEXPECTED_TOKEN, 0, 1),
            arrayOf("^", PARSE_UNEXPECTED_TOKEN, 0, 1),
            arrayOf("*2", PARSE_UNEXPECTED_TOKEN, 0, 1),
            arrayOf("2**3", PARSE_UNEXPECTED_TOKEN, 2, 3),
            arrayOf("(2 3)", PARSE_UNEXPECTED_TOKEN, 3, 4),
            arrayOf("2+3 4", PARSE_TRAILING_TOKENS, 4, 5),
            arrayOf("2(3)", PARSE_TRAILING_TOKENS, 1, 2),
            arrayOf("1.", LEX_INVALID_DECIMAL, 0, 2),
            arrayOf("1..2", LEX_INVALID_DECIMAL, 0, 4),
            arrayOf("1.2.3", LEX_INVALID_DECIMAL, 0, 5),
            arrayOf(".1", LEX_UNEXPECTED_CHAR, 0, 1),
            arrayOf("2+.", LEX_UNEXPECTED_CHAR, 2, 3),
            arrayOf("pi", LEX_UNEXPECTED_CHAR, 0, 1),
            arrayOf("1e5", LEX_UNEXPECTED_CHAR, 1, 2),
            arrayOf("1#2", LEX_UNEXPECTED_CHAR, 1, 2),
            arrayOf("sin(1)", SEM_UNKNOWN_FUNCTION, 0, 3),
            arrayOf("sqrt (4)", SEM_UNKNOWN_FUNCTION, 0, 4),
            arrayOf("50%", SEM_UNSUPPORTED_OPERATOR, 2, 3),
            arrayOf("5!", SEM_UNSUPPORTED_OPERATOR, 1, 2),
            arrayOf("1+1=2", SEM_UNSUPPORTED_OPERATOR, 3, 4),
            arrayOf("1,000", SEM_AMBIGUOUS_INPUT, 1, 2),
        )
    }
}
