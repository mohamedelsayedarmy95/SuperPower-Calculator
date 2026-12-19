package com.superpowercalculator.math.engine.exact

import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

@RunWith(Parameterized::class)
class ParenthesesTest(private val expression: String, private val expected: String) {
    @Test
    fun parenthesesOverridePrecedence() = assertExact(expression, expected)

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun vectors(): List<Array<String>> = listOf(
            arrayOf("(5)", "5"),
            arrayOf("((((5))))", "5"),
            arrayOf("(1+2)*(3+4)", "21"),
            arrayOf("2*(3+4)*5", "70"),
            arrayOf("8-(4-2)", "6"),
            arrayOf("8/(4/2)", "4"),
            arrayOf("(2+3)^2", "25"),
            arrayOf("2^(1+2)", "8"),
            arrayOf("-(3-5)", "2"),
            arrayOf("((1+2)*(3+(4*5)))-6", "63"),
            arrayOf("(1/(1/(1/2)))", "1/2"),
            arrayOf("(  7  )", "7"),
        )
    }
}
