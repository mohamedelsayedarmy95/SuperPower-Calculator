package com.superpowercalculator.math.numeric

import com.superpowercalculator.math.contracts.Rational
import java.math.BigDecimal
import java.math.BigInteger

/**
 * Independent exact-ratio proof algebra. No evaluator decimal operations,
 * exact normalization, root routine or interval arithmetic is called here.
 * Ratios are temporary, not retained Rational values: the wider verifier
 * temporary cap applies to cross products. Shared BigInteger is intentional.
 */
internal class IndependentArithmetic(private val arena: NumericArena, private val working: Int?) {
    private val ints = BoundedIntegers(arena)
    private val ledger get() = arena.ledger

    internal class Ratio(val n: BigInteger, val d: BigInteger)
    internal class Range(val lo: Ratio, val hi: Ratio)

    private fun claim(ok: Boolean) = verifyClaim(ok)

    fun ratio(n: BigInteger, d: BigInteger): Ratio {
        claim(d.signum() != 0)
        arena.retain(NumericUnits.RECORD + 2L * NumericUnits.REFERENCE)
        return if (d.signum() > 0) Ratio(n, d) else Ratio(ints.negate(n), ints.negate(d))
    }

    fun zero(): Ratio = ratio(BigInteger.ZERO, BigInteger.ONE)
    fun one(): Ratio = ratio(BigInteger.ONE, BigInteger.ONE)

    // Exact magnitude bound without allocation, including negative powers of two.
    private fun magnitudeBits(n: BigInteger): Long {
        val bits = n.bitLength()
        return bits.toLong() + if (n.signum() < 0 && n.getLowestSetBit() == bits) 1L else 0L
    }

    fun exact(value: Rational): Ratio {
        val n = value.numerator
        val d = value.denominator
        claim(n.javaClass == BigInteger::class.java && d.javaClass == BigInteger::class.java)
        claim(d.signum() > 0)
        claim(magnitudeBits(n) <= ledger.budget.componentBits && magnitudeBits(d) <= ledger.budget.componentBits)
        claim(ints.bits(n) <= ledger.budget.componentBits && ints.bits(d) <= ledger.budget.componentBits)
        claim(ints.compare(ints.gcd(n, d), BigInteger.ONE) == 0)
        return ratio(n, d)
    }

    fun decimal(endpoint: DirectedDecimals.Decimal): Ratio {
        val w = working ?: throw ScientificVerificationMismatch()
        val decimal = endpoint.value
        claim(decimal.javaClass == BigDecimal::class.java)
        val scale = decimal.scale()
        claim(scale in -4096..4351)
        val coefficient = decimal.unscaledValue()
        claim(coefficient.javaClass == BigInteger::class.java)
        claim(magnitudeBits(coefficient) <= 851L)
        val bits = ints.bits(coefficient)
        // 256 decimal digits occupy at most 851 bits.
        claim(bits <= 851)
        val digits = arena.primitive(bits.toLong()) { decimal.precision() }
        val adjusted = if (coefficient.signum() == 0) 0L else digits.toLong() - 1L - scale
        claim(digits in 1..w && adjusted in -4096L..4096L)
        claim(coefficient.signum() != 0 || scale == 0)
        claim(endpoint.bits == bits.toLong() && endpoint.digits == digits && endpoint.adjusted == adjusted)
        return if (scale >= 0) ratio(coefficient, ints.powerOfTen(scale))
            else ratio(ints.multiply(coefficient, ints.powerOfTen(-scale)), BigInteger.ONE)
    }

    fun range(value: ScientificIntervals.Interval): Range {
        val lower = decimal(value.lower)
        val upper = decimal(value.upper)
        claim(compare(lower, upper) <= 0)
        arena.retain(NumericUnits.RECORD + 2L * NumericUnits.REFERENCE)
        return Range(lower, upper)
    }

    fun compare(a: Ratio, b: Ratio): Int =
        ints.compare(ints.multiply(a.n, b.d), ints.multiply(b.n, a.d))

    fun equal(a: Ratio, b: Ratio) = claim(compare(a, b) == 0)
    fun equal(a: Range, b: Range) { equal(a.lo, b.lo); equal(a.hi, b.hi) }

    fun add(a: Ratio, b: Ratio): Ratio =
        ratio(ints.add(ints.multiply(a.n, b.d), ints.multiply(b.n, a.d)), ints.multiply(a.d, b.d))

    fun subtract(a: Ratio, b: Ratio): Ratio =
        ratio(ints.subtract(ints.multiply(a.n, b.d), ints.multiply(b.n, a.d)), ints.multiply(a.d, b.d))

    fun multiply(a: Ratio, b: Ratio): Ratio = ratio(ints.multiply(a.n, b.n), ints.multiply(a.d, b.d))
    fun divide(a: Ratio, b: Ratio): Ratio = ratio(ints.multiply(a.n, b.d), ints.multiply(a.d, b.n))
    fun negate(a: Ratio): Ratio = ratio(ints.negate(a.n), a.d)

    fun contains(r: Range, v: Ratio) {
        claim(compare(r.lo, v) <= 0 && compare(v, r.hi) <= 0)
    }

    fun nonzero(r: Range) = claim(r.lo.n.signum() > 0 || r.hi.n.signum() < 0)

    fun binary(kind: ScientificNodeKind, a: Ratio, b: Ratio): Ratio = when (kind) {
        ScientificNodeKind.ADD -> add(a, b)
        ScientificNodeKind.SUBTRACT -> subtract(a, b)
        ScientificNodeKind.MULTIPLY -> multiply(a, b)
        ScientificNodeKind.DIVIDE -> divide(a, b)
        else -> throw ScientificVerificationMismatch()
    }

    fun encloseBinary(kind: ScientificNodeKind, a: Range, b: Range, result: Range) {
        when (kind) {
            ScientificNodeKind.ADD -> {
                contains(result, add(a.lo, b.lo))
                contains(result, add(a.hi, b.hi))
            }
            ScientificNodeKind.SUBTRACT -> {
                contains(result, subtract(a.lo, b.hi))
                contains(result, subtract(a.hi, b.lo))
            }
            ScientificNodeKind.MULTIPLY, ScientificNodeKind.DIVIDE -> {
                if (kind == ScientificNodeKind.DIVIDE) nonzero(b)
                // Every corner must be contained; no reliance on evaluator extrema selection.
                contains(result, binary(kind, a.lo, b.lo))
                contains(result, binary(kind, a.lo, b.hi))
                contains(result, binary(kind, a.hi, b.lo))
                contains(result, binary(kind, a.hi, b.hi))
            }
            else -> throw ScientificVerificationMismatch()
        }
    }

    fun encloseSquare(a: Range, result: Range) {
        contains(result, multiply(a.lo, a.lo))
        contains(result, multiply(a.hi, a.hi))
        if (a.lo.n.signum() <= 0 && a.hi.n.signum() >= 0) contains(result, zero())
    }

    fun encloseRoot(lo: Ratio, hi: Ratio, result: Range) {
        claim(lo.n.signum() >= 0 && result.lo.n.signum() >= 0)
        claim(compare(multiply(result.lo, result.lo), lo) <= 0)
        claim(compare(multiply(result.hi, result.hi), hi) >= 0)
    }

    /**
     * A reduced rational is a square iff both integer components are squares.
     * Prove a nonsquare component by a strict adjacent-square bracket; never
     * trust the evaluator's root routine or recompute its iteration.
     */
    fun provesNonsquare(n: BigInteger, floor: BigInteger) {
        claim(floor.javaClass == BigInteger::class.java)
        claim(n.signum() >= 0 && floor.signum() >= 0)
        claim(floor.bitLength() <= (n.bitLength() + 1) / 2)
        claim(ints.compare(ints.multiply(floor, floor), n) < 0)
        val successor = ints.add(floor, BigInteger.ONE)
        claim(ints.compare(n, ints.multiply(successor, successor)) < 0)
    }

    fun integerExponent(value: Ratio): Int {
        claim(ints.compare(value.d, BigInteger.ONE) == 0)
        val magnitude = ints.magnitude(value.n)
        claim(magnitude.bitLength() <= 10)
        val small = magnitude.toInt()
        claim(small <= ledger.budget.exponentMagnitude)
        return if (value.n.signum() < 0) -small else small
    }

    fun exactPower(base: Ratio, exponent: Int): Ratio {
        claim(base.n.signum() != 0 || exponent > 0)
        val magnitude = if (exponent < 0) -exponent else exponent
        // Integer components of the checked reduced rational are raised separately.
        val n = ints.power(base.n, magnitude)
        val d = ints.power(base.d, magnitude)
        return if (exponent < 0) ratio(d, n) else ratio(n, d)
    }
}
