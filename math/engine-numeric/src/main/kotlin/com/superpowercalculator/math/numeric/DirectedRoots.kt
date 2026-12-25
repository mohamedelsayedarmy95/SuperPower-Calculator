package com.superpowercalculator.math.numeric

import com.superpowercalculator.math.contracts.Rational
import java.math.BigInteger
import java.math.RoundingMode

/** Decimal-grid root enclosure using integer comparisons and Newton; no floating-point math. */
internal class DirectedRoots(private val arena: NumericArena, private val decimals: DirectedDecimals) {
    private val ints = BoundedIntegers(arena)
    private val ledger get() = arena.ledger

    private class Ratio(val n: BigInteger, val d: BigInteger)

    /**
     * Apply 10^exponent without allocating an uncancelled full power against
     * the opposite component. Cancel bounded chunks, then multiply only residuals.
     * If a chunk is coprime, every further power of ten is coprime as well.
     */
    private fun scaled(n: BigInteger, d: BigInteger, exponent: Int): Ratio {
        require(n.signum() >= 0 && d.signum() > 0)
        require(exponent in -8702..8702)
        var left = if (exponent < 0) d else n
        var right = if (exponent < 0) n else d
        var remaining = if (exponent < 0) -exponent else exponent
        while (remaining > 0) {
            ints.loop()
            if (right.bitLength() == 1 || right.signum() == 0) {
                left = ints.multiply(left, ints.powerOfTen(remaining))
                break
            }
            val chunk = minOf(remaining, 64)
            val power = ints.powerOfTen(chunk)
            val divisor = ints.gcd(power, right)
            if (divisor.bitLength() == 1) {
                left = ints.multiply(left, ints.powerOfTen(remaining))
                break
            }
            right = ints.divide(right, divisor)
            left = ints.multiply(left, ints.divide(power, divisor))
            remaining -= chunk
        }
        arena.retain(NumericUnits.RECORD + 2L * NumericUnits.REFERENCE)
        return if (exponent < 0) Ratio(right, left) else Ratio(left, right)
    }

    private fun exponent(n: BigInteger, d: BigInteger): Int {
        val guess = decimals.decimal(n, 0).digits - decimals.decimal(d, 0).digits
        val comparison = scaled(n, d, -guess)
        return if (ints.compare(comparison.n, comparison.d) < 0) guess - 1 else guess
    }

    private fun rootGrid(
        n: BigInteger, d: BigInteger, decimalShift: Int, adjusted: Int, direction: RoundingMode,
    ): DirectedDecimals.Decimal {
        require(direction == RoundingMode.FLOOR || direction == RoundingMode.CEILING)
        ledger.checkpoint()
        if (n.signum() < 0) throw UndefinedArithmetic()
        if (n.signum() == 0) return decimals.zero()
        // Integer division truncates toward zero: subtract one on the negative side
        // before dividing to obtain floor(adjusted / 2), including negative odd e.
        val half = (adjusted - if (adjusted < 0) 1 else 0) / 2
        val k = half - decimals.working + 1
        val ratio = scaled(n, d, decimalShift - 2 * k)
        val y = ints.floorRoot(ints.divide(ratio.n, ratio.d))
        val coefficient = if (direction == RoundingMode.FLOOR) y else {
            val square = ints.multiply(ints.multiply(y, y), ratio.d)
            if (ints.compare(square, ratio.n) == 0) y else ints.add(y, BigInteger.ONE)
        }
        return decimals.round(decimals.decimal(coefficient, -k), decimals.working, direction)
    }

    fun endpoint(value: Rational, direction: RoundingMode): DirectedDecimals.Decimal {
        if (value.numerator.signum() < 0) throw UndefinedArithmetic()
        if (value.numerator.signum() == 0) return decimals.zero()
        return rootGrid(value.numerator, value.denominator, 0,
            exponent(value.numerator, value.denominator), direction)
    }

    fun endpoint(value: DirectedDecimals.Decimal, direction: RoundingMode): DirectedDecimals.Decimal {
        decimals.endpoint(value)
        // The retained exponent and scale have already been checked; narrowing is bounded.
        return rootGrid(value.value.unscaledValue(), BigInteger.ONE, -value.scale,
            value.adjusted.toInt(), direction)
    }
}
