package com.superpowercalculator.math.contracts

import java.math.BigInteger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/** R1-R4 and R5': every accepted input pair has exactly one canonical form. */
@RunWith(Parameterized::class)
class RationalNormalizationTest(
    private val numerator: String,
    private val denominator: String,
    private val expectedNumerator: String,
    private val expectedDenominator: String,
) {
    @Test
    fun factoryProducesTheCanonicalPair() {
        val input = BigInteger(numerator)
        val divisor = BigInteger(denominator)
        val value = Rational.of(input, divisor)

        assertEquals(BigInteger(expectedNumerator), value.numerator)
        assertEquals(BigInteger(expectedDenominator), value.denominator)
        assertTrue("denominator must be positive", value.denominator.signum() > 0)
        assertEquals(BigInteger.ONE, value.numerator.gcd(value.denominator))
        assertEquals("sign is carried by the numerator", input.signum() * divisor.signum(), value.numerator.signum())
    }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0} over {1}")
        fun vectors(): List<Array<String>> = listOf(
            arrayOf("2", "4", "1", "2"),
            arrayOf("-2", "4", "-1", "2"),
            arrayOf("2", "-4", "-1", "2"),
            arrayOf("-2", "-4", "1", "2"),
            arrayOf("0", "5", "0", "1"),
            arrayOf("0", "-5", "0", "1"),
            arrayOf("7", "1", "7", "1"),
            arrayOf("-7", "1", "-7", "1"),
            arrayOf("7", "-1", "-7", "1"),
            arrayOf("100", "100", "1", "1"),
            arrayOf("-100", "100", "-1", "1"),
            arrayOf("13", "17", "13", "17"),
            arrayOf("48", "18", "8", "3"),
            arrayOf("1024", "4096", "1", "4"),
            arrayOf("5", "25", "1", "5"),
            arrayOf("6", "-3", "-2", "1"),
            arrayOf("9223372036854775807", "9223372036854775807", "1", "1"),
            arrayOf("-9223372036854775808", "2", "-4611686018427387904", "1"),
            arrayOf("-9223372036854775808", "-1", "9223372036854775808", "1"),
            // Large primes, p = 2^61-1 and q = 2^89-1: 2p/3p reduces to 2/3 and p/q cannot reduce.
            arrayOf("4611686018427387902", "6917529027641081853", "2", "3"),
            arrayOf(
                "2305843009213693951",
                "-618970019642690137449562111",
                "-2305843009213693951",
                "618970019642690137449562111",
            ),
        )
    }
}
