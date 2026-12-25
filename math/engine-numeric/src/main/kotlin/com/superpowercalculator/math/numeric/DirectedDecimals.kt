package com.superpowercalculator.math.numeric

import com.superpowercalculator.math.contracts.Rational
import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode

/**
 * Internal arena-owned decimal representations. No public numerical ingress.
 * Every library arithmetic primitive has an explicit conservative integer envelope.
 * Scales and adjusted exponents are checked before retaining any endpoint.
 */
internal class DirectedDecimals(private val arena: NumericArena, val working: Int) {
    private val ledger get() = arena.ledger
    private val lane get() = arena.lane

    init {
        require(working in 1..256)
        ledger.checkLimit(NumericLimit.WORKING_DIGITS, ledger.budget.workingDigits, working)
    }

    internal class Decimal internal constructor(
        val value: BigDecimal,
        val bits: Long,
        val digits: Int,
        val adjusted: Long,
    ) {
        val scale: Int get() = value.scale()
        val sign: Int get() = value.signum()
    }

    // For a negative two's-complement integer, bitLength differs from the
    // absolute magnitude only for a negative power of two. No abs allocation.
    // BigInteger.getLowestSetBit(): API 1; include its descriptor in the final gate.
    private fun magnitudeBits(n: BigInteger): Long {
        val bits = n.bitLength()
        return bits.toLong() + if (n.signum() < 0 && n.getLowestSetBit() == bits) 1L else 0L
    }

    private fun tenBits(n: Long): Long {
        require(n >= 0)
        return (3322L * n + 999L) / 1000L + 1L
    }

    private fun size(kind: NumericLimit, cap: Int, value: Long, predicted: Boolean = false) =
        ledger.sizeLimit(lane, kind, cap, value, predicted)

    private fun temporaryScale(scale: Long) =
        size(NumericLimit.DECIMAL_SCALE, 8702, if (scale < 0) -scale else scale)

    private fun temporaryExponent(exponent: Long) =
        size(NumericLimit.DECIMAL_EXPONENT, 8193, if (exponent < 0) -exponent else exponent)

    // Call only within a reserved primitive. Validate the raw zero representation first.
    private fun observe(raw: BigDecimal, predictedBits: Long, retainedResult: Boolean): Decimal {
        temporaryScale(raw.scale().toLong())
        if (retainedResult) retainedScale(raw.scale())
        val rawBits = magnitudeBits(raw.unscaledValue())
        ledger.temporaryBits(lane, rawBits, false)
        check(rawBits <= predictedBits) { "decimal integer prediction violated" }
        val rawDigits = raw.precision()
        val adjusted = rawDigits.toLong() - 1L - raw.scale()
        if (raw.signum() != 0) temporaryExponent(adjusted)
        val value = if (raw.signum() == 0) BigDecimal(BigInteger.ZERO, 0) else raw
        val bits = if (raw.signum() == 0) 0L else rawBits
        arena.retain(2L * NumericUnits.RECORD + NumericUnits.REFERENCE + NumericUnits.integer(bits))
        return Decimal(value, bits, if (raw.signum() == 0) 1 else rawDigits,
            if (raw.signum() == 0) 0L else adjusted)
    }

    private fun compute(
        bits: Long, credits: Int = 1, retainedResult: Boolean = false, action: () -> BigDecimal,
    ): Decimal = arena.primitive(bits, credits) { observe(action(), bits, retainedResult) }

    fun decimal(coefficient: BigInteger, scale: Int): Decimal {
        temporaryScale(scale.toLong())
        // Raw zero at an out-of-retained-range scale must not evade endpoint admission.
        if (coefficient.signum() == 0) retainedScale(scale)
        return compute(magnitudeBits(coefficient), credits = 0) { BigDecimal(coefficient, scale) }
    }

    private fun retainedScale(scale: Int) {
        if (scale < -4096) size(NumericLimit.DECIMAL_SCALE, 4096, -scale.toLong())
        if (scale > 4351) size(NumericLimit.DECIMAL_SCALE, 4351, scale.toLong())
    }

    fun endpoint(d: Decimal): Decimal {
        ledger.checkpoint()
        retainedScale(d.scale)
        size(NumericLimit.WORKING_DIGITS, working, d.digits.toLong())
        size(NumericLimit.DECIMAL_EXPONENT, 4096, if (d.adjusted < 0) -d.adjusted else d.adjusted)
        return d
    }

    private fun alignedBits(a: Decimal, b: Decimal): Long {
        val scale = maxOf(a.scale, b.scale).toLong()
        temporaryScale(scale)
        fun aligned(d: Decimal): Long {
            val shift = scale - d.scale
            return if (shift == 0L) d.bits else d.bits + tenBits(shift)
        }
        return maxOf(aligned(a), aligned(b))
    }

    fun compare(a: Decimal, b: Decimal): Int {
        // Different signs or adjusted exponents need no coefficient alignment.
        val bits = if (a.sign == b.sign && a.sign != 0 && a.adjusted == b.adjusted)
            alignedBits(a, b) else maxOf(a.bits, b.bits)
        return arena.primitive(bits) { a.value.compareTo(b.value) }
    }

    fun exactAdd(a: Decimal, b: Decimal): Decimal =
        compute(alignedBits(a, b) + 1L) { a.value.add(b.value) }

    fun exactSubtract(a: Decimal, b: Decimal): Decimal =
        compute(alignedBits(a, b) + 1L) { a.value.subtract(b.value) }

    fun exactMultiply(a: Decimal, b: Decimal): Decimal {
        temporaryScale(a.scale.toLong() + b.scale)
        return compute(a.bits + b.bits) { a.value.multiply(b.value) }
    }

    fun negate(a: Decimal): Decimal =
        compute(a.bits) { a.value.negate() }

    fun round(a: Decimal, precision: Int, direction: RoundingMode): Decimal {
        require(precision in 1..working)
        return endpoint(compute(a.bits + 1L, retainedResult = true) { a.value.round(MathContext(precision, direction)) })
    }

    fun add(a: Decimal, b: Decimal, direction: RoundingMode): Decimal =
        endpoint(compute(alignedBits(a, b) + 1L, retainedResult = true) {
            a.value.add(b.value).round(MathContext(working, direction))
        })

    fun subtract(a: Decimal, b: Decimal, direction: RoundingMode): Decimal =
        endpoint(compute(alignedBits(a, b) + 1L, retainedResult = true) {
            a.value.subtract(b.value).round(MathContext(working, direction))
        })

    /**
     * Explicit directed division, never Kotlin BigDecimal.div.
     * Precision alignment is bounded in both directions; a carry can add one digit.
     * Raw scale difference is checked even for a zero quotient.
     */
    fun quotient(a: Decimal, b: Decimal, direction: RoundingMode): Decimal {
        if (b.sign == 0) throw UndefinedArithmetic()
        temporaryScale(a.scale.toLong() - b.scale)
        val shiftA = maxOf(0L, working.toLong() + b.digits - a.digits + 2L)
        val shiftB = maxOf(0L, a.digits.toLong() - b.digits - working + 2L)
        val bits = maxOf(a.bits + tenBits(shiftA), b.bits + tenBits(shiftB),
            tenBits(working.toLong() + 1L))
        return endpoint(compute(bits, retainedResult = true) { a.value.divide(b.value, MathContext(working, direction)) })
    }

    fun fromRational(value: Rational, direction: RoundingMode): Decimal =
        quotient(decimal(value.numerator, 0), decimal(value.denominator, 0), direction)

    fun zero(): Decimal = decimal(BigInteger.ZERO, 0)
}
