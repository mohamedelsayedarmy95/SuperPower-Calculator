package com.superpowercalculator.math.engine.exact

import com.superpowercalculator.math.contracts.ComputationRequest
import com.superpowercalculator.math.contracts.DiagnosticCode
import com.superpowercalculator.math.contracts.LimitKind
import com.superpowercalculator.math.contracts.Measurement
import com.superpowercalculator.math.contracts.ResultState
import java.math.BigInteger
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

/** Hostile and boundary inputs: each ends exactly, or with its own typed refusal. */
class AdversarialBoundaryTest {
    private val two = BigInteger.valueOf(2)

    /** 2^8191, the largest power of two that fits, built within the exponent cap. */
    private val largestPowerOfTwo = List(8) { "2^1000" }.joinToString("*") + "*2^191"

    private fun chain(terms: Int, operator: String, operand: String = "1") =
        List(terms) { operand }.joinToString(operator)

    private fun kind(expression: String) = limitOf(evaluate(expression)).kind

    @Test
    fun aHundredOpeningParenthesesStopAtTheNestingCap() =
        assertEquals(LimitKind.NESTING, kind("(".repeat(100)))

    @Test
    fun literalOf1024DigitsIsExact() = assertExact("1".repeat(1024), "1".repeat(1024))

    @Test
    fun literalOf1025DigitsIsRefused() = assertEquals(LimitKind.DIGITS, kind("1".repeat(1025)))

    @Test
    fun inputOf5000UnitsIsRefused() = assertEquals(LimitKind.INPUT_LENGTH, kind("1".repeat(5000)))

    @Test
    fun denseOperatorInputStopsAtTheTokenCap() = assertEquals(LimitKind.TOKENS, kind("+".repeat(4096)))

    @Test
    fun power999IsExact() = assertExact("2^999", two.pow(999).toString())

    @Test
    fun power1000IsExact() = assertExact("2^1000", two.pow(1000).toString())

    @Test
    fun power1001IsRefused() = assertEquals(LimitKind.EXPONENT, kind("2^1001"))

    @Test
    fun power100000IsRefused() = assertEquals(LimitKind.EXPONENT, kind("2^100000"))

    @Test
    fun powerOfOneMillionIsRefused() = assertEquals(LimitKind.EXPONENT, kind("2^1000000"))

    @Test
    fun exponentTowerIsRefusedQuickly() {
        val breach = limitOf(evaluate("2^(2^100)"))

        assertEquals(LimitKind.EXPONENT, breach.kind)
        assertEquals(Long.MAX_VALUE, breach.observed)
    }

    @Test
    fun largestSmallBasePowerThatFitsIsExact() = assertExact("(1/512)^910", "1/${two.pow(8190)}")

    @Test
    fun oneStepFurtherExceedsTheBitCap() = assertEquals(LimitKind.BIT_LENGTH, kind("(1/512)^911"))

    @Test
    fun maximumExponentOfAWideBaseExceedsTheBitCap() = assertEquals(LimitKind.BIT_LENGTH, kind("(1/512)^1000"))

    @Test
    fun powerOfAHugeBaseIsRefusedByPrediction() {
        val breach = limitOf(evaluate("(10^1000)^1000"))

        assertEquals(LimitKind.BIT_LENGTH, breach.kind)
        assertEquals(Measurement.PREDICTED, breach.measurement)
    }

    @Test
    fun productOfThreeMaximumLiteralsIsRefused() =
        assertEquals(LimitKind.BIT_LENGTH, kind(chain(3, "*", "9".repeat(1024))))

    @Test
    fun largestSignedFractionIsRenderedWhole() {
        val half = "(($largestPowerOfTwo)-1)*2"
        val numerator = two.pow(8192) - BigInteger.ONE
        val denominator = two.pow(8192) - two

        val text = exact(evaluate("-($half+1)/($half)")).value.text

        assertEquals("-$numerator/$denominator", text)
        assertEquals(4936, text.length)
    }

    @Test
    fun oneMoreThanTheLargestNumeratorIsRefused() {
        val half = "(($largestPowerOfTwo)-1)*2"

        assertEquals(LimitKind.BIT_LENGTH, kind("$half+1+1"))
    }

    @Test
    fun reciprocalPowersCancelExactly() = assertExact("(2/3)^10*(3/2)^10", "1")

    @Test
    fun negativeOddPowerKeepsItsSign() = assertExact("(-2)^-3", "-1/8")

    @Test
    fun rootLikeExponentIsUnsupportedNotApproximated() {
        assertState(ResultState.UNSUPPORTED, DiagnosticCode.SEM_NON_INTEGER_EXPONENT, evaluate("2^(1/2)"))
        assertState(ResultState.UNSUPPORTED, DiagnosticCode.SEM_NON_INTEGER_EXPONENT, evaluate("2^0.5"))
    }

    @Test
    fun exponentThatReducesToAnIntegerIsAccepted() = assertExact("2^(4/2)", "4")

    @Test
    fun sixtyFiveTermSumNeedsNoNesting() = assertExact(chain(65, "+"), "65")

    @Test
    fun hundredFactorProductSucceeds() = assertExact(chain(100, "*"), "1")

    @Test
    fun thousandFactorProductSucceeds() = assertExact(chain(1000, "*"), "1")

    @Test
    fun thousandTermSumSucceeds() = assertExact(chain(1000, "+"), "1000")

    @Test
    fun fiftyStackedSignsCancel() = assertExact("-".repeat(50) + "1", "1")

    @Test
    fun twoHundredAndOneStackedSignsNegate() = assertExact("-".repeat(201) + "1", "-1")

    @Test
    fun thousandLevelPowerTowerUsesNoCallStack() = assertExact(chain(1000, "^"), "1")

    @Test
    fun aliasedOperatorsComputeTheSameValue() = assertExact("\u22122 \u00D7 3 \u00F7 2", "-3")

    @Test
    fun superscriptDigitIsRefusedRatherThanReadAsAPower() =
        assertState(ResultState.ERROR, DiagnosticCode.LEX_UNSUPPORTED_UNICODE, evaluate("2\u00B2"))

    @Test
    fun trailingOperandIsReportedAtItsRange() {
        val result = evaluate("2+3 4")

        assertState(ResultState.ERROR, DiagnosticCode.PARSE_TRAILING_TOKENS, result)
        val span = requireNotNull(result.diagnostics.single().span)
        assertEquals(4 to 5, span.start to span.end)
    }

    @Test
    fun arithmeticDiagnosticsCountWindowsLineBreaks() {
        val result = evaluate("1 +\r\n2/0")

        val span = requireNotNull(result.diagnostics.single().span)
        assertEquals(2 to 1, span.line to span.column)
    }

    @Test
    fun aFailedRequestLeavesNothingBehindInTheEngine() {
        val engine = ExactEngine()
        evaluate("2^100000", engine = engine)
        evaluate("1/0", engine = engine)

        assertEquals("2", exact(evaluate("1+1", engine = engine)).value.text)
    }

    @Test
    fun oneEngineServesConcurrentRequests() {
        val engine = ExactEngine()
        // One engine admits two evaluations at a time, so two callers is the most it serves at once.
        val pool = Executors.newFixedThreadPool(2)
        try {
            val futures = (1..400).map { n ->
                pool.submit<String> { exact(evaluate("$n/7+$n*$n", engine = engine)).value.text }
            }

            futures.forEachIndexed { index, future ->
                val n = BigInteger.valueOf(index + 1L)
                val seven = BigInteger.valueOf(7)
                val numerator = n + n * n * seven
                val divisor = numerator.gcd(seven)
                val expected = if (divisor == seven) "${numerator / seven}" else "$numerator/$seven"
                assertEquals(expected, future.get(60, TimeUnit.SECONDS))
            }
        } finally {
            pool.shutdownNow()
        }
    }

    @Test
    fun aCancellationTokenThatThrowsGivesATypedErrorNotAnException() {
        val request = ComputationRequest("1+1", cancellation = { error("broken token") })

        val result = ExactEngine().evaluate(request)

        assertState(ResultState.ERROR, DiagnosticCode.INTERNAL_ERROR, result)
    }

    @Test
    fun returnedDiagnosticsCannotBeEdited() {
        val diagnostics = evaluate("1/0").diagnostics

        @Suppress("UNCHECKED_CAST")
        val mutable = diagnostics as MutableList<Any>
        assertThrows(UnsupportedOperationException::class.java) { mutable.clear() }
    }
}
