package com.superpowercalculator.math.engine.exact

import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/** T7: signs compose by parity, bind looser than ^ on the left and are allowed after it. */
@RunWith(Parameterized::class)
class UnarySignTest(private val expression: String, private val expected: String) {
    @Test
    fun signsComposeAndBindAsSpecified() = assertExact(expression, expected)

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun vectors(): List<Array<String>> = listOf(
            arrayOf("-5", "-5"),
            arrayOf("+5", "5"),
            arrayOf("--5", "5"),
            arrayOf("---5", "-5"),
            arrayOf("+-+-5", "5"),
            arrayOf("-0", "0"),
            arrayOf("2*-3", "-6"),
            arrayOf("2--3", "5"),
            arrayOf("2+-3", "-1"),
            arrayOf("-2*-3", "6"),
            arrayOf("---2^2", "-4"),
            arrayOf("-2^-2", "-1/4"),
            arrayOf("-(-(-1.5))", "-3/2"),
            arrayOf("-3^3", "-27"),
            arrayOf("+2^+2", "4"),
            arrayOf("1/-4", "-1/4"),
            arrayOf("\u22127+10", "3"),
        )
    }
}
