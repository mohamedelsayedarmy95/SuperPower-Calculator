package com.superpowercalculator.math.engine.exact

import com.superpowercalculator.math.contracts.ResultState
import com.superpowercalculator.math.contracts.VerificationRequirement
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/** Rows written by src/test/python/generate_fraction_vectors.py. */
internal object OracleVectors {
    private const val RESOURCE = "/differential/python-fraction-vectors.tsv"

    fun bytes(): ByteArray =
        requireNotNull(OracleVectors::class.java.getResourceAsStream(RESOURCE)) { "missing $RESOURCE" }
            .use { it.readBytes() }

    fun rows(): List<Pair<String, String>> =
        String(bytes(), Charsets.US_ASCII).lines().filter { it.isNotEmpty() }.map {
            val (expression, expected) = it.split('\t')
            expression to expected
        }
}

/**
 * Compares every generated row with Python's Fraction. Both sides reduce by greatest common
 * divisor, so the oracle is independent in parsing and arithmetic code, not in mathematics.
 */
@RunWith(Parameterized::class)
class DifferentialOracleTest(
    private val row: Int,
    private val expression: String,
    private val expected: String,
) {
    @Test
    fun agreesWithThePythonOracle() {
        val result = evaluate(expression, verification = VerificationRequirement.REQUIRED)

        if (expected == "UNDEFINED") {
            assertEquals("row $row: ${describe(result)}", ResultState.UNDEFINED, result.state)
        } else {
            val value = exact(result).value.rational
            assertEquals("row $row: $expression", expected, "${value.numerator}/${value.denominator}")
        }
    }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "row {0}")
        fun vectors(): List<Array<Any>> =
            OracleVectors.rows().mapIndexed { row, (expression, expected) -> arrayOf(row, expression, expected) }
    }
}
