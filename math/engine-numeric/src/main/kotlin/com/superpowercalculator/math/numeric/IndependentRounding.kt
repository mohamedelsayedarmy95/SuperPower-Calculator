package com.superpowercalculator.math.numeric

import java.math.BigDecimal
import java.math.BigInteger

/**
 * Independent decimal rounding proof using integer quotient/remainder and
 * parity, never BigDecimal.round or the evaluator's directed rounding code.
 */
internal class IndependentRounding(
    private val arena: NumericArena,
    private val math: IndependentArithmetic,
    private val target: Int,
    private val working: Int,
) {
    private val ints = BoundedIntegers(arena)

    private class Scaled(val coefficient: BigInteger, val scale: Int)

    private fun scaled(n: BigInteger, scale: Int): Scaled {
        arena.retain(NumericUnits.RECORD + NumericUnits.REFERENCE)
        return Scaled(n, scale)
    }

    private fun asRatio(x: Scaled): IndependentArithmetic.Ratio =
        if (x.scale >= 0) math.ratio(x.coefficient, ints.powerOfTen(x.scale))
        else math.ratio(ints.multiply(x.coefficient, ints.powerOfTen(-x.scale)), BigInteger.ONE)

    private fun decimalDigits(n: BigInteger): Int {
        val bits = ints.bits(n)
        // Exact decimal digit count under the bounded primitive envelope;
        // no text formatting or floating logarithm, no directed rounding.
        return arena.primitive(bits.toLong()) { BigDecimal(n, 0).precision() }
    }

    private fun rounded(x: Scaled, precision: Int, outward: Boolean): IndependentArithmetic.Ratio {
        verifyClaim(precision in 1..256)
        if (x.coefficient.signum() == 0) return math.zero()
        val digits = decimalDigits(x.coefficient)
        val discard = digits - precision
        if (discard <= 0) return asRatio(x)
        val magnitude = ints.magnitude(x.coefficient)
        val divisor = ints.powerOfTen(discard)
        var quotient = ints.divide(magnitude, divisor)
        val remainder = ints.subtract(magnitude, ints.multiply(quotient, divisor))
        val increment = if (outward) {
            verifyClaim(x.coefficient.signum() >= 0)
            remainder.signum() != 0
        } else {
            val comparison = ints.compare(ints.add(remainder, remainder), divisor)
            comparison > 0 || (comparison == 0 && quotient.testBit(0))
        }
        if (increment) quotient = ints.add(quotient, BigInteger.ONE)
        if (x.coefficient.signum() < 0) quotient = ints.negate(quotient)
        return asRatio(scaled(quotient, x.scale - discard))
    }

    private fun difference(a: DirectedDecimals.Decimal, b: DirectedDecimals.Decimal): Scaled {
        val scale = maxOf(a.value.scale(), b.value.scale())
        fun aligned(x: DirectedDecimals.Decimal): BigInteger {
            val shift = scale - x.value.scale()
            val coefficient = x.value.unscaledValue()
            return if (shift == 0 || coefficient.signum() == 0) coefficient
                else ints.multiply(coefficient, ints.powerOfTen(shift))
        }
        return scaled(ints.magnitude(ints.subtract(aligned(a), aligned(b))), scale)
    }

    private fun from(d: DirectedDecimals.Decimal): Scaled =
        scaled(d.value.unscaledValue(), d.value.scale())

    fun check(original: ScientificIntervals.Interval, range: IndependentArithmetic.Range,
        claim: ScientificIntervals.Rounded) {
        verifyClaim(target in 1..working)
        val display = math.decimal(claim.value)
        val error = math.decimal(claim.absoluteError)
        verifyClaim(claim.value.digits <= target && error.n.signum() >= 0)
        // Independently prove both inclusive endpoints round to the same display.
        math.equal(rounded(from(original.lower), target, false), display)
        math.equal(rounded(from(original.upper), target, false), display)
        // Independently bound the distance to both endpoints, even when display
        // lies outside the enclosure. Require the exact maximum or its outward
        // working-precision rounding, not an arbitrary inflated error.
        val left = difference(claim.value, original.lower)
        val right = difference(claim.value, original.upper)
        val leftRatio = asRatio(left)
        val rightRatio = asRatio(right)
        val max = if (math.compare(leftRatio, rightRatio) >= 0) left else right
        val exactMax = asRatio(max)
        verifyClaim(math.compare(error, exactMax) >= 0)
        if (math.compare(error, exactMax) != 0)
            math.equal(error, rounded(max, working, true))
        // Tie the independent distances to the checked interval, not just raw fields.
        val a = math.subtract(display, range.lo)
        val b = math.subtract(range.hi, display)
        math.equal(leftRatio, if (a.n.signum() < 0) math.negate(a) else a)
        math.equal(rightRatio, if (b.n.signum() < 0) math.negate(b) else b)
    }
}
