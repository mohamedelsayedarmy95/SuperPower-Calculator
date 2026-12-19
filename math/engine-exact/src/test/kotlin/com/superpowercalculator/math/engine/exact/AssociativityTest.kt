package com.superpowercalculator.math.engine.exact

import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/** + - * / group to the left and ^ groups to the right; the other grouping gives another value. */
@RunWith(Parameterized::class)
class AssociativityTest(private val expression: String, private val expected: String) {
    @Test
    fun evaluatesWithTheGrammarsGrouping() = assertExact(expression, expected)

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun vectors(): List<Array<String>> = listOf(
            arrayOf("8-4-2", "2"),
            arrayOf("8/4/2", "1"),
            arrayOf("100-10-1", "89"),
            arrayOf("1-2+3", "2"),
            arrayOf("6/2*3", "9"),
            arrayOf("6*2/3", "4"),
            arrayOf("2-3-4-5", "-10"),
            arrayOf("64/4/4/2", "2"),
            arrayOf("(2^3)^2", "64"),
            arrayOf("2^(3^2)", "512"),
            arrayOf("2^1^3", "2"),
            arrayOf("10-2*3-1", "3"),
        )
    }
}
