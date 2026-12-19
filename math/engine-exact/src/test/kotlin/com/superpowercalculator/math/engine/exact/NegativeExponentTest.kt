package com.superpowercalculator.math.engine.exact

import com.superpowercalculator.math.contracts.Rational
import java.math.BigInteger
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/** T5, T6 and R5': the reciprocal keeps a positive denominator and the right overall sign. */
@RunWith(Parameterized::class)
class NegativeExponentTest(
    private val base: String,
    private val exponent: Int,
    private val expected: String,
) {
    @Test
    fun reciprocalPowerHasTheIndependentlyComputedSign() {
        val value: Rational = exact(evaluate("($base)^($exponent)")).value.rational
        val baseValue = exact(evaluate(base)).value.rational
        val expectedSign = if (baseValue.numerator.signum() < 0 && exponent % 2 != 0) -1 else 1

        assertEquals(expected, value.toString())
        assertEquals(expectedSign, value.numerator.signum())
        assertEquals(1, value.denominator.signum())
        assertEquals(BigInteger.ONE, value.numerator.gcd(value.denominator))
    }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "({0})^({1})")
        fun vectors(): List<Array<Any>> = listOf(
            arrayOf("2", -3, "1/8"),
            arrayOf("-2", -3, "-1/8"),
            arrayOf("-2", -2, "1/4"),
            arrayOf("2/3", -2, "9/4"),
            arrayOf("-2/3", -3, "-27/8"),
            arrayOf("1/2", -10, "1024"),
            arrayOf("-1/5", -1, "-5"),
            arrayOf("1", -1000, "1"),
            arrayOf("-1", -999, "-1"),
            arrayOf("0.5", -2, "4"),
            arrayOf("10", -6, "1/1000000"),
            arrayOf("7/9", -1, "9/7"),
        )
    }
}
