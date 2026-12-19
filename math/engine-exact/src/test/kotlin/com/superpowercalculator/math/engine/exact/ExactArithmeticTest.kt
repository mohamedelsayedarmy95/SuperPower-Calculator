package com.superpowercalculator.math.engine.exact

import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/** Hand-derived values; the first block is the required behaviour table of the mission. */
@RunWith(Parameterized::class)
class ExactArithmeticTest(private val expression: String, private val expected: String) {
    @Test
    fun evaluatesExactly() = assertExact(expression, expected)

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun vectors(): List<Array<String>> = listOf(
            arrayOf("0.1+0.2", "3/10"),
            arrayOf("1/3", "1/3"),
            arrayOf("2/3*3", "2"),
            arrayOf("1000*1000+1", "1000001"),
            arrayOf("2+3*4", "14"),
            arrayOf("(2+3)*4", "20"),
            arrayOf("2^3^2", "512"),
            arrayOf("-2^2", "-4"),
            arrayOf("(-2)^2", "4"),
            arrayOf("2^-3", "1/8"),
            arrayOf("0", "0"),
            arrayOf("7", "7"),
            arrayOf("0+0", "0"),
            arrayOf("5-9", "-4"),
            arrayOf("12-12", "0"),
            arrayOf("123456789*987654321", "121932631112635269"),
            arrayOf("99999999999999999999+1", "100000000000000000000"),
            arrayOf("10^20", "100000000000000000000"),
            arrayOf("10/4", "5/2"),
            arrayOf("9/3", "3"),
            arrayOf("-9/6", "-3/2"),
            arrayOf("1/6+1/10", "4/15"),
            arrayOf("1/6-1/10", "1/15"),
            arrayOf("1/10-1/6", "-1/15"),
            arrayOf("5/12+7/18", "29/36"),
            arrayOf("1/2+1/2", "1"),
            arrayOf("3/4*8/9", "2/3"),
            arrayOf("(3/4)/(9/8)", "2/3"),
            arrayOf("0*5/7", "0"),
            arrayOf("7/(0-7)", "-1"),
            arrayOf("(1/3)*(3/1)", "1"),
            arrayOf("100000000000000000001/100000000000000000001", "1"),
            arrayOf("2^10", "1024"),
            arrayOf("3^7", "2187"),
            arrayOf("(2/3)^4", "16/81"),
            arrayOf("7^0", "1"),
            arrayOf("0^5", "0"),
            arrayOf("1^1000", "1"),
            arrayOf("(0-1)^999", "-1"),
            arrayOf("(0-1)^1000", "1"),
            arrayOf("2^(4/2)", "4"),
            arrayOf("2^2^3", "256"),
            arrayOf("1.5*1.5", "9/4"),
            arrayOf("0.125*8", "1"),
            arrayOf("22/7-3", "1/7"),
            // 1/p + 1/q for the primes p = 2^61-1 and q = 2^89-1 is (p+q)/(pq), already in lowest terms.
            arrayOf(
                "1/2305843009213693951+1/618970019642690137449562111",
                "618970021948533146663256062/1427247692705959880439315947500961989719490561",
            ),
            // Arithmetic from the legacy audit: T1, T2b, T22, T28, T29, T31 and T33.
            arrayOf("2+3", "5"),
            arrayOf("1000*1000", "1000000"),
            arrayOf("5-8", "-3"),
            arrayOf("(5-8)*2", "-6"),
            arrayOf("2^3", "8"),
            arrayOf("2+3+4", "9"),
            arrayOf("10^2", "100"),
            arrayOf("1/4", "1/4"),
            arrayOf("12^2", "144"),
            arrayOf("9999+1+1", "10001"),
        )
    }
}
