package com.superpowercalculator.math.contracts

import java.math.BigInteger

/**
 * Canonical exact rational number.
 *
 * Invariants, enforced by [init] on every construction path including synthetic ones:
 * R1 denominator != 0, R2 denominator > 0, R3 gcd(|numerator|, denominator) = 1,
 * R4 zero is 0/1, and R5' the sign lives entirely in the numerator. Both magnitudes are
 * bounded by [MAX_COMPONENT_BITS].
 *
 * T1: a rational value has exactly one coprime pair with a positive denominator, so equality
 * over the two components (R6) and the matching hashCode (R7) are value equality. Proof: if
 * a/b = c/d are both in lowest terms with b, d > 0, then a*d = c*b; b is coprime to a, so it
 * divides d, and d likewise divides b, hence b = d and a = c.
 * Tests: RationalNormalizationTest, RationalEqualityTest, RationalConstructionTest.
 *
 * This is deliberately not a data class: a generated copy() would bypass [of].
 */
class Rational private constructor(
    val numerator: BigInteger,
    val denominator: BigInteger,
) {
    init {
        requireBoundedComponent(numerator)
        requireBoundedComponent(denominator)
        require(denominator.signum() > 0) { "denominator must be positive" }
        require(numerator.gcd(denominator) == BigInteger.ONE) { "components must be coprime" }
    }

    val isInteger: Boolean get() = denominator == BigInteger.ONE

    override fun equals(other: Any?): Boolean =
        this === other ||
            (other is Rational && numerator == other.numerator && denominator == other.denominator)

    override fun hashCode(): Int = 31 * numerator.hashCode() + denominator.hashCode()

    /** Canonical text: "n" for integers, otherwise "n/d". At most 4936 characters. */
    override fun toString(): String = if (isInteger) numerator.toString() else "$numerator/$denominator"

    companion object {
        /** Largest accepted bit length of |numerator| and of |denominator|. */
        const val MAX_COMPONENT_BITS = 8192

        val ZERO: Rational = Rational(BigInteger.ZERO, BigInteger.ONE)
        val ONE: Rational = Rational(BigInteger.ONE, BigInteger.ONE)

        /**
         * Returns the canonical value of numerator/denominator.
         *
         * @throws IllegalArgumentException if the denominator is zero or an input is too large.
         */
        fun of(numerator: BigInteger, denominator: BigInteger): Rational {
            // Bound the raw inputs before gcd() does any work on them.
            requireBoundedComponent(numerator)
            requireBoundedComponent(denominator)
            require(denominator.signum() != 0) { "denominator must not be zero" }
            if (numerator.signum() == 0) return ZERO
            val divisor = numerator.gcd(denominator)
            val reducedNumerator = numerator.divide(divisor)
            val reducedDenominator = denominator.divide(divisor)
            return if (reducedDenominator.signum() < 0) {
                Rational(reducedNumerator.negate(), reducedDenominator.negate())
            } else {
                Rational(reducedNumerator, reducedDenominator)
            }
        }

        fun of(numerator: Long, denominator: Long = 1L): Rational =
            of(BigInteger.valueOf(numerator), BigInteger.valueOf(denominator))
    }
}

private fun requireBoundedComponent(value: BigInteger) {
    // A subclass could override the very methods the invariants rely on.
    require(value.javaClass == BigInteger::class.java) { "BigInteger subclasses are not accepted" }
    // bitLength() of a negative number can be one short of its magnitude's, so this first test
    // turns away huge inputs before abs() copies them; the second test is exact.
    require(value.bitLength() <= Rational.MAX_COMPONENT_BITS && value.abs().bitLength() <= Rational.MAX_COMPONENT_BITS) {
        "component exceeds ${Rational.MAX_COMPONENT_BITS} bits"
    }
}
