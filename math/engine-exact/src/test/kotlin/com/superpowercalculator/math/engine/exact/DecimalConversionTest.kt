package com.superpowercalculator.math.engine.exact

import com.superpowercalculator.math.contracts.DiagnosticCode
import com.superpowercalculator.math.contracts.ExactRepresentation
import com.superpowercalculator.math.contracts.ExactValue
import com.superpowercalculator.math.contracts.ResultState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/**
 * T8: a decimal literal is read exactly, and a decimal result exists only when the reduced
 * denominator is 2^i * 5^j. Asking for a decimal never rounds or switches to a fraction.
 */
@RunWith(Parameterized::class)
class DecimalConversionTest(
    private val expression: String,
    private val fraction: String,
    private val decimal: String?,
) {
    @Test
    fun literalOrResultConvertsWithoutRounding() {
        assertEquals(fraction, exact(evaluate(expression)).value.text)

        val asDecimal = evaluate(expression, representation = ExactRepresentation.DECIMAL)

        if (decimal == null) {
            assertState(ResultState.UNSUPPORTED, DiagnosticCode.SEM_NON_TERMINATING_DECIMAL, asDecimal)
        } else {
            val value = exact(asDecimal).value
            assertTrue(value is ExactValue.Decimal)
            assertEquals(decimal, value.text)
            assertEquals(fraction, value.rational.toString())
        }
    }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun vectors(): List<Array<String?>> = listOf(
            arrayOf("0.1", "1/10", "0.1"),
            arrayOf("3.14", "157/50", "3.14"),
            arrayOf("1.250", "5/4", "1.25"),
            arrayOf("007.5", "15/2", "7.5"),
            arrayOf("0.000", "0", "0"),
            arrayOf("12.00", "12", "12"),
            arrayOf("1/8", "1/8", "0.125"),
            arrayOf("-1/8", "-1/8", "-0.125"),
            arrayOf("3/40", "3/40", "0.075"),
            arrayOf("1/625", "1/625", "0.0016"),
            arrayOf("-7/2", "-7/2", "-3.5"),
            arrayOf("123456.789", "123456789/1000", "123456.789"),
            arrayOf("0.00000000000000000001", "1/100000000000000000000", "0.00000000000000000001"),
            arrayOf("10^3", "1000", "1000"),
            arrayOf("1/3", "1/3", null),
            arrayOf("1/7", "1/7", null),
            arrayOf("5/6", "5/6", null),
            arrayOf("-2/15", "-2/15", null),
        )
    }
}
