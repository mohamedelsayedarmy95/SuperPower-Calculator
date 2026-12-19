package com.superpowercalculator.math.engine.exact

import com.superpowercalculator.math.contracts.Rational
import java.math.BigInteger
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

private typealias Law = (Operand, Operand, Operand) -> Pair<String, String>

/** Field laws over the seeded and edge triples: both sides must give the same canonical value. */
@RunWith(Parameterized::class)
class PropertyTest(private val law: String, private val index: Int) {
    private fun value(expression: String): Rational = exact(evaluate(expression)).value.rational

    @Test
    fun bothSidesAgreeInCanonicalForm() {
        val (x, y, z) = PropertyVectors.all()[index]
        val (left, right) = LAWS.getValue(law).invoke(x, y, z)

        val result = value(left)

        assertEquals("$left == $right", value(right), result)
        assertEquals(1, result.denominator.signum())
        assertEquals(BigInteger.ONE, result.numerator.gcd(result.denominator))
    }

    companion object {
        private val SIX = BigInteger.valueOf(6)

        private val LAWS: Map<String, Law> = mapOf(
            "addition commutes" to { x, y, _ -> "${x.source}+${y.source}" to "${y.source}+${x.source}" },
            "multiplication commutes" to { x, y, _ -> "${x.source}*${y.source}" to "${y.source}*${x.source}" },
            "addition associates" to { x, y, z ->
                "(${x.source}+${y.source})+${z.source}" to "${x.source}+(${y.source}+${z.source})"
            },
            "multiplication distributes" to { x, y, z ->
                "${x.source}*(${y.source}+${z.source})" to "${x.source}*${y.source}+${x.source}*${z.source}"
            },
            "canonical form is stable" to { x, _, _ ->
                "(${x.numerator * SIX}/${x.denominator * SIX})" to x.source
            },
            "self difference is zero" to { x, _, _ -> "${x.source}-${x.source}" to "0" },
            "reciprocal product is one" to { x, _, _ -> "${x.source}*(1/${x.source})" to "1" },
            "double negation cancels" to { x, _, _ -> "-(-${x.source})" to x.source },
            "zero is the additive identity" to { x, _, _ -> "${x.source}+0" to x.source },
            "one is the multiplicative identity" to { x, _, _ -> "${x.source}*1" to x.source },
        )

        @JvmStatic
        @Parameterized.Parameters(name = "{0} #{1}")
        fun cases(): List<Array<Any>> =
            LAWS.keys.flatMap { law -> PropertyVectors.all().indices.map { arrayOf<Any>(law, it) } }
    }
}
