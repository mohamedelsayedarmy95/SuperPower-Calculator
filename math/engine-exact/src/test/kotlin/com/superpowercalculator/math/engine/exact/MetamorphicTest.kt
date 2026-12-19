package com.superpowercalculator.math.engine.exact

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/** Rewrites that cannot change the meaning must not change the value or its canonical text. */
@RunWith(Parameterized::class)
class MetamorphicTest(
    private val rewrite: String,
    private val original: String,
    private val rewritten: String,
) {
    @Test
    fun rewrittenExpressionGivesTheSameCanonicalResult() {
        val before = exact(evaluate(original)).value
        val after = exact(evaluate(rewritten)).value

        assertEquals("$rewrite: $rewritten", before, after)
        assertEquals(before.text, after.text)
    }

    companion object {
        private val BASES = listOf(
            "1/3+2/5*7",
            "0.1+0.2*3-4/7",
            "2^3^2-10/4",
            "-2^2+(3-5)*1.25",
            "(7/8-1/3)/(2/9)",
            "100-33*3+1/1000",
            "2^-3*16+5",
            "(1.5+2.25)^3/4",
        )

        private val COMMUTED_ADDENDS = listOf(
            "1/3+2/7" to "2/7+1/3",
            "0.5+9" to "9+0.5",
            "2*3+4*5" to "4*5+2*3",
            "-7+(1/9)" to "(1/9)+-7",
            "2^10+3^-2" to "3^-2+2^10",
            "(1-4)+(2/3)" to "(2/3)+(1-4)",
        )

        private fun spaced(expression: String) = buildString {
            for (character in expression) {
                if (character in "+-*/^()") append('\t').append(character).append("\r\n") else append(character)
            }
        }

        private fun aliased(expression: String) =
            expression.replace('*', '\u00D7').replace('/', '\u00F7').replace('-', '\u2212')

        @JvmStatic
        @Parameterized.Parameters(name = "{0}: {1}")
        fun cases(): List<Array<String>> =
            BASES.flatMap {
                listOf(
                    arrayOf("redundant parentheses", it, "(($it))"),
                    arrayOf("added whitespace", it, spaced(it)),
                    arrayOf("operator aliases", it, aliased(it)),
                    arrayOf("equal subtraction", "0", "($it)-($it)"),
                )
            } + COMMUTED_ADDENDS.map { (left, right) -> arrayOf("commuted addends", left, right) }
    }
}
