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
import java.math.BigInteger

/** Puts a canonical value into the representation that was asked for, without ever rounding. */
internal class Renderer(private val context: InvocationContext) {
    private val maxUnits = context.budget.maxResultUnits

    fun render(value: Rational, representation: ExactRepresentation, span: SourceSpan): ExactValue {
        context.checkpoint(Stage.FORMATTING)
        return when (representation) {
            ExactRepresentation.FRACTION -> {
                // A bounded value has at most 4936 characters, so measuring the text is safe.
                requireFits(value.toString().length, Measurement.OBSERVED)
                ExactValue.Fraction(value)
            }
            ExactRepresentation.DECIMAL -> ExactValue.Decimal(decimal(value, span))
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
        // "0." and the fraction digits are the least a scaled value needs.
        if (scale > 0) requireFits(scale + 2, Measurement.PREDICTED)
        val unscaled = value.numerator.abs()
            .multiply(BigInteger.valueOf(2).pow(scale - twos))
            .multiply(FIVE.pow(scale - fives))
        val text = withPoint(unscaled.toString(), scale, value.numerator.signum() < 0)
        requireFits(text.length, Measurement.OBSERVED)
        return ExactDecimal(value, text)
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

    private fun requireFits(units: Int, measurement: Measurement) {
        if (units > maxUnits) {
            context.stop(LimitKind.RESULT_SIZE, maxUnits.toLong(), units.toLong(), measurement, Stage.FORMATTING)
        }
    }

    private companion object {
        val FIVE: BigInteger = BigInteger.valueOf(5)
    }
}
