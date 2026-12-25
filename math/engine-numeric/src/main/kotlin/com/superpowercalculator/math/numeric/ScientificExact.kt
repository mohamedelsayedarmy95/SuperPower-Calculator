package com.superpowercalculator.math.numeric

import com.superpowercalculator.math.contracts.Rational
import java.math.BigInteger

internal sealed class ExactRoot {
    class Square(val value: Rational) : ExactRoot()
    class Nonsquare(val witness: NonsquareWitness) : ExactRoot()
}

/**
 * Exact operations owned by the scientific kernel, not adapters to the old text engine.
 * Reduce before applying the component cap; the wider temporary cap is applied before
 * every integer allocation. All values remain scoped to the request arena.
 */
internal class ScientificExact(private val arena: NumericArena) {
    private val ints = BoundedIntegers(arena)
    private val ledger get() = arena.ledger

    fun canonical(numerator: BigInteger, denominator: BigInteger): Rational {
        if (denominator.signum() == 0) throw UndefinedArithmetic()
        val divisor = ints.gcd(numerator, denominator)
        var n = ints.divide(numerator, divisor)
        var d = ints.divide(denominator, divisor)
        if (d.signum() < 0) {
            n = ints.negate(n)
            d = ints.negate(d)
        }
        val nb = ints.bits(n)
        val db = ints.bits(d)
        val cap = ledger.budget.componentBits
        // Component checking is based on actual reduced magnitudes (R-05).
        ledger.sizeLimit(arena.lane, NumericLimit.COMPONENT_BITS, cap, maxOf(nb, db).toLong())
        // Rational.of does its own reduction and invariant check even on canonical inputs.
        // Charge its two gcds, two divisions, potential negations, and magnitude copies.
        return arena.primitive(maxOf(nb, db).toLong(), credits = 10) {
            val result = Rational.of(n, d)
            arena.retain(NumericUnits.RECORD + NumericUnits.REFERENCE +
                NumericUnits.integer(nb.toLong()) + NumericUnits.integer(db.toLong()))
            result
        }
    }

    fun add(a: Rational, b: Rational): Rational = canonical(
        ints.add(ints.multiply(a.numerator, b.denominator), ints.multiply(b.numerator, a.denominator)),
        ints.multiply(a.denominator, b.denominator),
    )

    fun subtract(a: Rational, b: Rational): Rational = canonical(
        ints.subtract(ints.multiply(a.numerator, b.denominator), ints.multiply(b.numerator, a.denominator)),
        ints.multiply(a.denominator, b.denominator),
    )

    fun multiply(a: Rational, b: Rational): Rational = canonical(
        ints.multiply(a.numerator, b.numerator), ints.multiply(a.denominator, b.denominator),
    )

    fun divide(a: Rational, b: Rational): Rational {
        if (b.numerator.signum() == 0) throw UndefinedArithmetic()
        return canonical(ints.multiply(a.numerator, b.denominator), ints.multiply(a.denominator, b.numerator))
    }

    fun negate(a: Rational): Rational = canonical(ints.negate(a.numerator), a.denominator)

    fun power(a: Rational, exponent: Int): Rational {
        ledger.checkpoint()
        val magnitude = if (exponent < 0) -exponent.toLong() else exponent.toLong()
        if (magnitude > ledger.budget.exponentMagnitude) {
            ledger.hard(NumericLimit.EXPONENT, ledger.budget.exponentMagnitude.toLong(), magnitude, false)
        }
        if (a.numerator.signum() == 0 && exponent <= 0) throw UndefinedArithmetic()
        val n = magnitude.toInt()
        val base = if (exponent < 0) canonical(a.denominator, a.numerator) else a
        var factor = base
        var result = canonical(BigInteger.ONE, BigInteger.ONE)
        var remaining = n
        while (remaining != 0) {
            ints.loop()
            if (remaining and 1 != 0) result = multiply(result, factor)
            remaining = remaining ushr 1
            if (remaining != 0) factor = multiply(factor, factor)
        }
        return result
    }

    private fun nonsquare(component: RootComponent, floor: BigInteger): ExactRoot.Nonsquare {
        arena.retain(2L * NumericUnits.RECORD + 3L * NumericUnits.REFERENCE)
        return ExactRoot.Nonsquare(NonsquareWitness(component, floor))
    }

    /** Distinguish a rational root from a defined irrational root with a checked witness. */
    fun exactRoot(a: Rational): ExactRoot {
        ledger.checkpoint()
        if (a.numerator.signum() < 0) throw UndefinedArithmetic()
        val n = ints.floorRoot(a.numerator)
        if (ints.compare(ints.multiply(n, n), a.numerator) != 0)
            return nonsquare(RootComponent.NUMERATOR, n)
        val d = ints.floorRoot(a.denominator)
        if (ints.compare(ints.multiply(d, d), a.denominator) != 0)
            return nonsquare(RootComponent.DENOMINATOR, d)
        val value = canonical(n, d)
        arena.retain(NumericUnits.RECORD + NumericUnits.REFERENCE)
        return ExactRoot.Square(value)
    }
}
