package com.superpowercalculator.math.engine.exact

import com.superpowercalculator.math.contracts.DiagnosticCode
import com.superpowercalculator.math.contracts.DiagnosticCode.ARITH_DIVISION_BY_ZERO
import com.superpowercalculator.math.contracts.DiagnosticCode.ARITH_ZERO_TO_NEG
import com.superpowercalculator.math.contracts.DiagnosticCode.ARITH_ZERO_TO_ZERO
import com.superpowercalculator.math.contracts.DiagnosticCode.LEX_EMPTY_INPUT
import com.superpowercalculator.math.contracts.DiagnosticCode.LEX_INVALID_DECIMAL
import com.superpowercalculator.math.contracts.DiagnosticCode.LEX_UNEXPECTED_CHAR
import com.superpowercalculator.math.contracts.DiagnosticCode.LEX_UNSUPPORTED_UNICODE
import com.superpowercalculator.math.contracts.DiagnosticCode.LIMIT_EXPONENT
import com.superpowercalculator.math.contracts.DiagnosticCode.LIMIT_NESTING
import com.superpowercalculator.math.contracts.DiagnosticCode.PARSE_INCOMPLETE_EXPR
import com.superpowercalculator.math.contracts.DiagnosticCode.PARSE_TRAILING_TOKENS
import com.superpowercalculator.math.contracts.DiagnosticCode.PARSE_UNCLOSED_PAREN
import com.superpowercalculator.math.contracts.DiagnosticCode.PARSE_UNEXPECTED_TOKEN
import com.superpowercalculator.math.contracts.DiagnosticCode.SEM_AMBIGUOUS_INPUT
import com.superpowercalculator.math.contracts.DiagnosticCode.SEM_NON_INTEGER_EXPONENT
import com.superpowercalculator.math.contracts.DiagnosticCode.SEM_UNKNOWN_FUNCTION
import com.superpowercalculator.math.contracts.DiagnosticCode.SEM_UNSUPPORTED_OPERATOR
import com.superpowercalculator.math.contracts.ResultState
import com.superpowercalculator.math.contracts.ResultState.ERROR
import com.superpowercalculator.math.contracts.ResultState.RESOURCE_LIMIT
import com.superpowercalculator.math.contracts.ResultState.UNDEFINED
import com.superpowercalculator.math.contracts.ResultState.UNSUPPORTED
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/** Each failure reports one stable identifier with the state its meaning calls for. */
@RunWith(Parameterized::class)
class DiagnosticsTest(
    private val expression: String,
    private val state: ResultState,
    private val code: DiagnosticCode,
    private val category: String,
) {
    @Test
    fun failureIsTypedLocalizableAndCarriesNoValue() {
        val result = evaluate(expression)

        assertState(state, code, result)
        val diagnostic = result.diagnostics.single()
        assertEquals(category, diagnostic.code.contractCategory)
        assertEquals("diagnostic." + code.name.lowercase(), diagnostic.messageKey)
        assertTrue(diagnostic.fallbackText.isNotBlank())
        assertEquals("expression", diagnostic.span?.sourceId ?: "expression")
    }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun vectors(): List<Array<Any>> = listOf(
            arrayOf("", ERROR, LEX_EMPTY_INPUT, "INPUT_EMPTY"),
            arrayOf("1..2", ERROR, LEX_INVALID_DECIMAL, "NUMBER_MALFORMED"),
            arrayOf("x", ERROR, LEX_UNEXPECTED_CHAR, "INPUT_ILLEGAL_CHARACTER"),
            arrayOf("\u03C0", ERROR, LEX_UNSUPPORTED_UNICODE, "INPUT_ILLEGAL_CHARACTER"),
            arrayOf("2+", ERROR, PARSE_INCOMPLETE_EXPR, "SYNTAX_UNEXPECTED_TOKEN"),
            arrayOf("(1", ERROR, PARSE_UNCLOSED_PAREN, "DELIMITER_UNBALANCED"),
            arrayOf("1 2", ERROR, PARSE_TRAILING_TOKENS, "SYNTAX_UNEXPECTED_TOKEN"),
            arrayOf(")", ERROR, PARSE_UNEXPECTED_TOKEN, "SYNTAX_UNEXPECTED_TOKEN"),
            arrayOf("1,000", ERROR, SEM_AMBIGUOUS_INPUT, "SYNTAX_UNEXPECTED_TOKEN"),
            arrayOf("sin(1)", UNSUPPORTED, SEM_UNKNOWN_FUNCTION, "UNKNOWN_FUNCTION"),
            arrayOf("5!", UNSUPPORTED, SEM_UNSUPPORTED_OPERATOR, "OPERATION_UNSUPPORTED"),
            arrayOf("2^0.5", UNSUPPORTED, SEM_NON_INTEGER_EXPONENT, "OPERATION_UNSUPPORTED"),
            arrayOf("2^(1/2)", UNSUPPORTED, SEM_NON_INTEGER_EXPONENT, "OPERATION_UNSUPPORTED"),
            arrayOf("1/0", UNDEFINED, ARITH_DIVISION_BY_ZERO, "DIVISION_BY_ZERO"),
            arrayOf("0^-2", UNDEFINED, ARITH_ZERO_TO_NEG, "DIVISION_BY_ZERO"),
            arrayOf("0^0", UNDEFINED, ARITH_ZERO_TO_ZERO, "INDETERMINATE_FORM"),
            arrayOf("2^1001", RESOURCE_LIMIT, LIMIT_EXPONENT, "BUDGET_PRECISION"),
            arrayOf("(".repeat(65) + "1" + ")".repeat(65), RESOURCE_LIMIT, LIMIT_NESTING, "BUDGET_DEPTH"),
        )
    }
}
