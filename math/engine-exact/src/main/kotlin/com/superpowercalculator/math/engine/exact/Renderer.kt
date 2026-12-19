package com.superpowercalculator.math.engine.exact

import com.superpowercalculator.math.contracts.Diagnostic
import com.superpowercalculator.math.contracts.DiagnosticCode
import com.superpowercalculator.math.contracts.ExactDecimal
import com.superpowercalculator.math.contracts.ExactRepresentation
import com.superpowercalculator.math.contracts.ExactValue
import com.superpowercalculator.math.contracts.InvocationContext
import com.superpowercalculator.math.contracts.LimitKind
import com.superpowercalculator.math.contracts.Measurement
import com.superpowercalculator.math.contracts.Rational
import com.superpowercalculator.math.contracts.ResultState
import com.superpowercalculator.math.contracts.SourceSpan
import com.superpowercalculator.math.contracts.Stage
import com.superpowercalculator.math.contracts.WorkspaceUnits
import java.math.BigInteger

/**
 * Puts a canonical value into the representation that was asked for, without ever rounding. The
 * workspace envelope is held before any work starts, and the exact length is known and checked
 * before any text of that length is built.
 */
internal class Renderer(private val context: InvocationContext) {
    private val maxUnits = context.budget.maxResultUnits

    // Factoring and counting digits build nothing wider than a power of ten just past a component.
    private val envelope = WorkspaceUnits.operation(context.budget.maxBitLength.toLong() + BITS_PER_DIGIT)

    fun render(value: Rational, representation: ExactRepresentation, span: SourceSpan): ExactValue {
        context.checkpoint(Stage.FORMATTING)
        return context.reserve(Stage.FORMATTING, envelope) {
            when (representation) {
                ExactRepresentation.FRACTION -> {
                    val length = fractionLength(value)
                    requireFits(length)
                    context.retain(Stage.FORMATTING, WorkspaceUnits.text(length))
                    ExactValue.Fraction(value)
                }
                ExactRepresentation.DECIMAL -> ExactValue.Decimal(decimal(value, span))
            }
        }
    }

    /**
     * T8: a finite decimal exists exactly when the reduced denominator is 2^i * 5^j.
     *
     * Such a denominator divides 10^max(i, j). Any other prime factor divides no power of ten,
     * and it cannot cancel against the coprime numerator.
     * Tests: DecimalConversionTest, EngineLimitTest.
     */
    private fun decimal(value: Rational, span: SourceSpan): ExactDecimal {
        val twos = value.denominator.getLowestSetBit()
        var rest = value.denominator.shiftRight(twos)
        var fives = 0
        while (true) {
            context.iterate(Stage.FORMATTING)
            val (quotient, remainder) = rest.divideAndRemainder(FIVE)
            if (remainder.signum() != 0) break
            rest = quotient
            fives++
        }
        if (rest != BigInteger.ONE) {
            val diagnostic = Diagnostic(DiagnosticCode.SEM_NON_TERMINATING_DECIMAL, span)
            throw EvaluationRejected(ResultState.UNSUPPORTED, diagnostic)
        }

        val scale = maxOf(twos, fives)
        val whole = value.numerator.abs().divide(value.denominator)
        val length = signLength(value) + decimalDigits(whole) + if (scale > 0) 1 + scale else 0
        requireFits(length)

        // The unscaled digits fit in the text, and checking the result multiplies them by the
        // value. The text passes through several copies before the result is built.
        val textBits = BITS_PER_DIGIT * length
        val workspace = WorkspaceUnits.operation(textBits + context.budget.maxBitLength) +
            TEXT_COPIES * WorkspaceUnits.text(length)
        return context.reserve(Stage.FORMATTING, workspace) {
            val unscaled = value.numerator.abs()
                .multiply(BigInteger.valueOf(2).pow(scale - twos))
                .multiply(FIVE.pow(scale - fives))
            val text = withPoint(unscaled.toString(), scale, value.numerator.signum() < 0)
            check(text.length == length) { "decimal length was mispredicted" }
            context.retain(Stage.FORMATTING, WorkspaceUnits.text(length))
            ExactDecimal(value, text)
        }
    }

    private fun signLength(value: Rational): Int = if (value.numerator.signum() < 0) 1 else 0

    private fun fractionLength(value: Rational): Int {
        val numerator = signLength(value) + decimalDigits(value.numerator.abs())
        return if (value.isInteger) numerator else numerator + 1 + decimalDigits(value.denominator)
    }

    /** The number of decimal digits of x >= 0, found without writing it out. */
    private fun decimalDigits(x: BigInteger): Int {
        if (x.signum() == 0) return 1
        // The constant is just under log10 2, so the first estimate never overshoots.
        var digits = ((x.bitLength() - 1) * LOG10_OF_2_SCALED / LOG_SCALE).toInt() + 1
        while (x >= BigInteger.TEN.pow(digits)) digits++
        return digits
    }

    private fun withPoint(digits: String, scale: Int, negative: Boolean): String {
        val padded = digits.padStart(scale + 1, '0')
        val point = padded.length - scale
        return buildString {
            if (negative) append('-')
            append(padded, 0, point)
            if (scale > 0) append('.').append(padded, point, padded.length)
        }
    }

    private fun requireFits(units: Int) {
        if (units > maxUnits) {
            context.stop(
                LimitKind.RESULT_SIZE,
                maxUnits.toLong(),
                units.toLong(),
                Measurement.PREDICTED,
                Stage.FORMATTING,
            )
        }
    }

    private companion object {
        val FIVE: BigInteger = BigInteger.valueOf(5)
        const val BITS_PER_DIGIT = 4L

        // Plain digits, padded digits, the buffer that joins them and the parse that checks them.
        const val TEXT_COPIES = 4
        const val LOG10_OF_2_SCALED = 30_102_999_566L
        const val LOG_SCALE = 100_000_000_000L
    }
}
