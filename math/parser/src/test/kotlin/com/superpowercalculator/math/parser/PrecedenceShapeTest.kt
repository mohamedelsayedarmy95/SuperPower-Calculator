package com.superpowercalculator.math.parser

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/** Tree shapes implied by the P03-EBNF-1 grammar, derived by hand from its productions. */
@RunWith(Parameterized::class)
class PrecedenceShapeTest(private val source: String, private val expected: String) {
    @Test
    fun treeFollowsTheGrammar() {
        assertEquals(expected, shape(parsed(source).root))
    }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun vectors(): List<Array<String>> = listOf(
            arrayOf("2+3*4", "(+ 2 (* 3 4))"),
            arrayOf("2*3+4", "(+ (* 2 3) 4)"),
            arrayOf("8-4-2", "(- (- 8 4) 2)"),
            arrayOf("8/4/2", "(/ (/ 8 4) 2)"),
            arrayOf("2^3^2", "(^ 2 (^ 3 2))"),
            arrayOf("-2^2", "(neg (^ 2 2))"),
            arrayOf("(-2)^2", "(^ (neg 2) 2)"),
            arrayOf("-2*3", "(* (neg 2) 3)"),
            arrayOf("2*-3", "(* 2 (neg 3))"),
            arrayOf("2^-3", "(^ 2 (neg 3))"),
            arrayOf("-2^-2", "(neg (^ 2 (neg 2)))"),
            arrayOf("2^-3^2", "(^ 2 (neg (^ 3 2)))"),
            arrayOf("2^-3*4", "(* (^ 2 (neg 3)) 4)"),
            arrayOf("---2^2", "(neg (neg (neg (^ 2 2))))"),
            arrayOf("1--2", "(- 1 (neg 2))"),
            arrayOf("+-+1", "(pos (neg (pos 1)))"),
            arrayOf("(1+2)*(3-4)", "(* (+ 1 2) (- 3 4))"),
            arrayOf("2*3^2", "(* 2 (^ 3 2))"),
        )
    }
}
