package com.superpowercalculator.math.engine.exact

import com.superpowercalculator.math.contracts.DiagnosticCode
import com.superpowercalculator.math.contracts.MathResult
import com.superpowercalculator.math.contracts.ResultState
import com.superpowercalculator.math.contracts.TraceMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random

/**
 * Seeded random input. It is not coverage-guided fuzzing: it checks that arbitrary and
 * grammar-shaped text always ends in a stated disposition without escaping the engine.
 */
class RandomInputRobustnessTest {
    private val pieces = listOf(
        "0", "1", "7", "9", ".", "+", "-", "*", "/", "^", "(", ")", " ", "\t", "\r", "\n",
        "\u2212", "\u00D7", "\u00F7", ",", "%", "!", "=", "x", "sin", "\u0000", "\uFEFF", "\u0663",
        "\uD835", "\uDFD9",
    )

    @Test
    fun arbitraryTextAlwaysEndsInAStatedDisposition() {
        val random = Random(SEED)
        repeat(ARBITRARY_CASES) {
            val input = buildString { repeat(random.nextInt(40)) { append(pieces[random.nextInt(pieces.size)]) } }

            checkDisposition(input, evaluate(input, trace = TraceMode.OPTIONAL))
        }
    }

    /** Every exact answer is also re-read: its own text must evaluate back to the same value. */
    @Test
    fun grammarShapedTextNeverFailsInternallyAndExactAnswersReadBack() {
        val random = Random(SEED)
        var exactAnswers = 0
        repeat(SHAPED_CASES) {
            val input = expression(random, depth = 4)
            val result = evaluate(input, trace = TraceMode.OPTIONAL)

            checkDisposition(input, result)
            if (result is MathResult.Exact) {
                exactAnswers++
                val text = result.value.text
                if (text.length <= READABLE_LENGTH) {
                    assertEquals(input, result.value.rational, exact(evaluate(text)).value.rational)
                }
            }
        }
        // Guards the generator: mostly-rejected input would test nothing past the parser.
        assertTrue("only $exactAnswers exact answers", exactAnswers > SHAPED_CASES / 2)
    }

    private fun checkDisposition(input: String, result: MathResult) {
        val shown = "input=${input.map { it.code }} ${describe(result)}"
        assertFalse("a declared-only state was produced: $shown", result.state in DECLARED_ONLY)
        if (result !is MathResult.Exact) assertTrue(shown, result.diagnostics.isNotEmpty())
        for (diagnostic in result.diagnostics) {
            assertNotEquals(shown, DiagnosticCode.INTERNAL_ERROR, diagnostic.code)
            assertNotEquals(shown, DiagnosticCode.VERIFY_MISMATCH, diagnostic.code)
            val span = diagnostic.span ?: continue
            assertTrue(shown, span.start in 0..span.end && span.end <= input.length)
        }
    }

    private fun expression(random: Random, depth: Int): String {
        if (depth == 0 || random.nextInt(4) == 0) {
            val whole = random.nextInt(100)
            return if (random.nextInt(5) == 0) "$whole.${random.nextInt(100)}" else "$whole"
        }
        val left = expression(random, depth - 1)
        return when (random.nextInt(8)) {
            0 -> "$left+${expression(random, depth - 1)}"
            1 -> "$left-${expression(random, depth - 1)}"
            2 -> "$left*${expression(random, depth - 1)}"
            3 -> "$left/${expression(random, depth - 1)}"
            4 -> "($left)^${random.nextInt(7) - 3}"
            5 -> "-($left)"
            6 -> "($left)"
            else -> "+$left"
        }
    }

    private companion object {
        const val SEED = 0x5EEDL
        const val ARBITRARY_CASES = 20_000
        const val SHAPED_CASES = 5_000

        /** A result is re-read only while its literals stay within the digit budget. */
        const val READABLE_LENGTH = 1_000

        /** States the contract declares for later phases; no input may produce one. */
        val DECLARED_ONLY = setOf(
            ResultState.APPROXIMATE,
            ResultState.CONDITIONALLY_VALID,
            ResultState.NO_SOLUTION,
            ResultState.INFINITE_SOLUTIONS,
        )
    }
}
