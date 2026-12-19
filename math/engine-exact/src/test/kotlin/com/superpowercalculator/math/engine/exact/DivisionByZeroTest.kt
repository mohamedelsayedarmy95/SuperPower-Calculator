package com.superpowercalculator.math.engine.exact

import com.superpowercalculator.math.contracts.DiagnosticCode
import com.superpowercalculator.math.contracts.DiagnosticCode.ARITH_DIVISION_BY_ZERO
import com.superpowercalculator.math.contracts.DiagnosticCode.ARITH_ZERO_TO_NEG
import com.superpowercalculator.math.contracts.DiagnosticCode.ARITH_ZERO_TO_ZERO
import com.superpowercalculator.math.contracts.ResultState
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/** Division by zero, 0^negative and 0^0 are UNDEFINED with their own identifiers and ranges. */
@RunWith(Parameterized::class)
class DivisionByZeroTest(
    private val expression: String,
    private val code: DiagnosticCode,
    private val start: Int,
    private val end: Int,
) {
    @Test
    fun undefinedWithTheOffendingOperation() {
        val result = evaluate(expression)

        assertState(ResultState.UNDEFINED, code, result)
        val span = requireNotNull(result.diagnostics.first().span)
        assertEquals(start to end, span.start to span.end)
    }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun vectors(): List<Array<Any>> = listOf(
            arrayOf("1/0", ARITH_DIVISION_BY_ZERO, 0, 3),
            arrayOf("0/0", ARITH_DIVISION_BY_ZERO, 0, 3),
            arrayOf("1/(1-1)", ARITH_DIVISION_BY_ZERO, 0, 7),
            arrayOf("5/0.0", ARITH_DIVISION_BY_ZERO, 0, 5),
            arrayOf("2+3/(2*0)", ARITH_DIVISION_BY_ZERO, 2, 9),
            arrayOf("(1/0)*0", ARITH_DIVISION_BY_ZERO, 1, 4),
            arrayOf("0^-1", ARITH_ZERO_TO_NEG, 0, 4),
            arrayOf("0^-5", ARITH_ZERO_TO_NEG, 0, 4),
            arrayOf("(2-2)^-3", ARITH_ZERO_TO_NEG, 0, 8),
            arrayOf("0^0", ARITH_ZERO_TO_ZERO, 0, 3),
            arrayOf("(1-1)^(2-2)", ARITH_ZERO_TO_ZERO, 0, 11),
            arrayOf("1/0^1", ARITH_DIVISION_BY_ZERO, 0, 5),
        )
    }
}
