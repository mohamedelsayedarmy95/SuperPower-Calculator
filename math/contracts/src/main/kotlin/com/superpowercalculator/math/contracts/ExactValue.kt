package com.superpowercalculator.math.contracts

import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode

/** Which exact representation a caller asks for. Neither one ever rounds. */
enum class ExactRepresentation { FRACTION, DECIMAL }

/**
 * A finite decimal spelling of [value], checked for exact equality when constructed. Only
 * rationals whose reduced denominator is 2^i * 5^j have one (T8).
 *
 * The check's work is bounded before it starts: the text has at most [MAX_LENGTH] characters and
 * no more places than the denominator has bits, so no integer it builds exceeds about
 * 4 * [MAX_LENGTH] + [Rational.MAX_COMPONENT_BITS] bits.
 */
class ExactDecimal(val value: Rational, val text: String) {
    init {
        require(text.length <= MAX_LENGTH) { "decimal text exceeds $MAX_LENGTH characters" }
        require(CANONICAL_DECIMAL.matches(text)) { "not a canonical decimal" }
        require(text.startsWith("-") == (value.numerator.signum() < 0)) { "sign mismatch" }
        // 2^i * 5^j has at least max(i, j) + 1 bits, and that many places are all it needs.
        val places = if ('.' in text) text.length - text.indexOf('.') - 1 else 0
        require(places < value.denominator.bitLength()) { "more decimal places than the value can have" }
        val parsed = BigDecimal(text)
        require(
            parsed.unscaledValue().multiply(value.denominator) ==
                value.numerator.multiply(BigInteger.TEN.pow(parsed.scale())),
        ) { "decimal text does not equal the value" }
    }

    override fun equals(other: Any?): Boolean = other is ExactDecimal && value == other.value && text == other.text

    override fun hashCode(): Int = 31 * value.hashCode() + text.hashCode()

    override fun toString(): String = text

    companion object {
        /** Production result-size budget, in UTF-16 code units. */
        const val MAX_LENGTH = 8192

        private val CANONICAL_DECIMAL = Regex("-?(0|[1-9][0-9]*)(\\.[0-9]*[1-9])?")
    }
}

/** The payload of an exact result: one value in the representation that was requested. */
sealed class ExactValue {
    abstract val rational: Rational
    abstract val text: String

    data class Fraction(override val rational: Rational) : ExactValue() {
        override val text: String get() = rational.toString()
    }

    data class Decimal(val decimal: ExactDecimal) : ExactValue() {
        override val rational: Rational get() = decimal.value
        override val text: String get() = decimal.text
    }
}

/**
 * Shape of an approximate value. It is part of the contract so that exact and approximate
 * results can never be confused; no P03 component produces it.
 */
class ApproximateValue(
    val value: BigDecimal,
    val precision: Int,
    val rounding: RoundingMode,
    val origin: String,
) {
    init {
        require(precision > 0) { "precision must be positive" }
        require(value.precision() <= precision) { "value has more digits than the stated precision" }
        require(origin.isNotBlank()) { "origin is required" }
    }
}
