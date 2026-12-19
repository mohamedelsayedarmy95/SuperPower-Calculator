package com.superpowercalculator.math.engine.exact

import com.superpowercalculator.math.contracts.DiagnosticCode
import com.superpowercalculator.math.contracts.InvocationContext
import com.superpowercalculator.math.contracts.LimitKind
import com.superpowercalculator.math.contracts.Measurement
import com.superpowercalculator.math.contracts.Rational
import com.superpowercalculator.math.contracts.ResultState
import com.superpowercalculator.math.contracts.Stage
import com.superpowercalculator.math.contracts.WorkspaceUnits
import java.math.BigInteger

/**
 * Canonical rational arithmetic under a budget.
 *
 * Every integer is sized from its operands and charged to the workspace before it is built. A
 * result component above the bit budget is refused before it is allocated; only the sum inside
 * an addition may reach 2 * budget + 1 bits, because cancellation can shrink it again.
 */
internal class ExactArithmetic(private val context: InvocationContext) {
    private val maxBits = context.budget.maxBitLength
    private val maxSumBits = 2L * maxBits + 1
    private val largestMagnitude by lazy { BigInteger.ONE.shiftLeft(maxBits) - BigInteger.ONE }

    /** Accepts a value that did not come from these operations, such as a literal. */
    fun admit(value: Rational): Rational {
        bounded(value.numerator)
        bounded(value.denominator)
        return value
    }

    fun negate(value: Rational): Rational = Rational.of(value.numerator.negate(), value.denominator)

    fun add(left: Rational, right: Rational): Rational = sum(left, right.numerator, right.denominator)

    fun subtract(left: Rational, right: Rational): Rational =
        sum(left, right.numerator.negate(), right.denominator)

    /**
     * T3: add over the least common denominator, then remove the one factor that can remain.
     *
     * For a/b and c/d in lowest terms, g = gcd(b, d), b1 = b/g, d1 = d/g and
     * t = a*d1 + c*b1. gcd(t, b1) = gcd(a*d1, b1) = 1, and likewise gcd(t, d1) = 1, so t can
     * share factors with the denominator g*b1*d1 only through g.
     * Tests: ExactArithmeticTest, PropertyTest, DifferentialOracleTest, TraceIntegrityTest.
     */
    private fun sum(left: Rational, numerator: BigInteger, denominator: BigInteger): Rational {
        val common = left.denominator.gcd(denominator)
        val leftPart = left.denominator.divide(common)
        val rightPart = denominator.divide(common)
        val total = crossSum(left.numerator, rightPart, numerator, leftPart)
        if (total.signum() == 0) return Rational.ZERO
        val remaining = total.gcd(common)
        return Rational.of(
            bounded(total.divide(remaining)),
            product(leftPart, denominator.divide(remaining)),
        )
    }

    /** a*b + c*d, sized from the operands before either product is built. */
    private fun crossSum(a: BigInteger, b: BigInteger, c: BigInteger, d: BigInteger): BigInteger {
        val bits = maxOf(productBits(a, b), productBits(c, d)) + 1
        if (bits > maxSumBits) tooLong(bits, Measurement.PREDICTED)
        return context.reserve(Stage.EVALUATION, 3 * WorkspaceUnits.integer(bits)) {
            a.multiply(b).add(c.multiply(d))
        }
    }

    /**
     * T2: cancel across the two fractions before multiplying.
     *
     * For a/b and c/d in lowest terms, dividing a and d by gcd(a, d), and c and b by
     * gcd(c, b), leaves each numerator factor coprime to each denominator factor, so the
     * product is already in lowest terms.
     * Tests: ExactArithmeticTest, PropertyTest, DifferentialOracleTest, TraceIntegrityTest.
     */
    fun multiply(left: Rational, right: Rational): Rational {
        val first = left.numerator.gcd(right.denominator)
        val second = right.numerator.gcd(left.denominator)
        return Rational.of(
            product(left.numerator.divide(first), right.numerator.divide(second)),
            product(left.denominator.divide(second), right.denominator.divide(first)),
        )
    }

    /**
     * T5: multiply by the reciprocal, keeping its denominator positive.
     *
     * For c != 0 the reciprocal of c/d is (sign(c)*d)/|c|, which is in lowest terms because
     * c/d is. Tests: NegativeExponentTest, ExactArithmeticTest, TraceIntegrityTest.
     */
    fun divide(left: Rational, right: Rational): Rational {
        if (right.numerator.signum() == 0) {
            throw OperationRejected(ResultState.UNDEFINED, DiagnosticCode.ARITH_DIVISION_BY_ZERO)
        }
        val reciprocal = Rational.of(
            if (right.numerator.signum() < 0) right.denominator.negate() else right.denominator,
            right.numerator.abs(),
        )
        return multiply(left, reciprocal)
    }

    /**
     * T4 and T6, with the undefined and out-of-reach cases decided before any multiplication.
     *
     * T4: a and b have no common prime, so a^k and b^k have none, and (a/b)^k = a^k/b^k is in
     * lowest terms. T6: for a != 0, (a/b)^-k is the reciprocal (T5) of a^k/b^k, with the sign
     * of a^k in the numerator.
     * Tests: NegativeExponentTest, AdversarialBoundaryTest, EngineLimitTest.
     */
    fun power(base: Rational, exponent: Rational): Rational {
        val magnitude = boundedExponent(exponent)
        val sign = exponent.numerator.signum()
        if (base.numerator.signum() == 0) {
            if (sign == 0) throw OperationRejected(ResultState.UNDEFINED, DiagnosticCode.ARITH_ZERO_TO_ZERO)
            if (sign < 0) throw OperationRejected(ResultState.UNDEFINED, DiagnosticCode.ARITH_ZERO_TO_NEG)
            return Rational.ZERO
        }
        if (magnitude == 0) return Rational.ONE

        // The larger component has the larger power: if that one fits so does the other, and if
        // it does not, no work has been spent on the other.
        val absolute = base.numerator.abs()
        val numeratorIsLarger = absolute >= base.denominator
        val larger = magnitudePower(if (numeratorIsLarger) absolute else base.denominator, magnitude)
        val smaller = magnitudePower(if (numeratorIsLarger) base.denominator else absolute, magnitude)
        val numerator = if (numeratorIsLarger) larger else smaller
        val denominator = if (numeratorIsLarger) smaller else larger
        val negative = base.numerator.signum() < 0 && magnitude % 2 == 1
        val top = if (sign < 0) denominator else numerator
        val bottom = if (sign < 0) numerator else denominator
        return Rational.of(if (negative) top.negate() else top, bottom)
    }

    /** The absolute value of an integer exponent within the budget. */
    private fun boundedExponent(exponent: Rational): Int {
        if (!exponent.isInteger) {
            throw OperationRejected(ResultState.UNSUPPORTED, DiagnosticCode.SEM_NON_INTEGER_EXPONENT)
        }
        val magnitude = exponent.numerator.abs()
        val limit = context.budget.maxAbsExponent
        if (magnitude > BigInteger.valueOf(limit.toLong())) {
            val observed = if (magnitude.bitLength() < Long.SIZE_BITS) magnitude.toLong() else Long.MAX_VALUE
            context.stop(LimitKind.EXPONENT, limit.toLong(), observed, Measurement.OBSERVED, Stage.EVALUATION)
        }
        return magnitude.toInt()
    }

    /**
     * x^m for x >= 1 and m >= 1 by left-to-right square-and-multiply, which never squares past
     * the last exponent bit. x^m has at least m * (bits(x) - 1) + 1 bits.
     */
    private fun magnitudePower(x: BigInteger, m: Int): BigInteger {
        if (x == BigInteger.ONE) return x
        val least = m.toLong() * (x.bitLength() - 1) + 1
        if (least > maxBits) tooLong(least, Measurement.PREDICTED)
        var result = x
        for (bit in Int.SIZE_BITS - 2 - Integer.numberOfLeadingZeros(m) downTo 0) {
            result = powerStep(result, result)
            if (m and (1 shl bit) != 0) result = powerStep(result, x)
        }
        return result
    }

    private fun powerStep(a: BigInteger, b: BigInteger): BigInteger {
        context.chargeOperation(Stage.EVALUATION)
        return product(a, b)
    }

    /**
     * |x*y| has bits(x) + bits(y) bits, or one fewer. When that one bit decides, comparing |x|
     * with (2^budget - 1) / |y| settles it without building anything above the budget.
     */
    private fun product(x: BigInteger, y: BigInteger): BigInteger {
        if (x.signum() == 0 || y.signum() == 0) return BigInteger.ZERO
        val most = productBits(x, y)
        if (most - 1 > maxBits) tooLong(most - 1, Measurement.PREDICTED)
        if (most > maxBits && x.abs() > largestMagnitude.divide(y.abs())) {
            tooLong(maxBits + 1L, Measurement.PREDICTED)
        }
        return context.reserve(Stage.EVALUATION, WorkspaceUnits.integer(most)) { x.multiply(y) }
    }

    /** An upper bound on the bit length of |x*y|. */
    private fun productBits(x: BigInteger, y: BigInteger): Long =
        if (x.signum() == 0 || y.signum() == 0) 0 else x.abs().bitLength().toLong() + y.abs().bitLength()

    private fun bounded(value: BigInteger): BigInteger {
        val bits = value.abs().bitLength()
        if (bits > maxBits) tooLong(bits.toLong(), Measurement.OBSERVED)
        return value
    }

    private fun tooLong(bits: Long, measurement: Measurement): Nothing =
        context.stop(LimitKind.BIT_LENGTH, maxBits.toLong(), bits, measurement, Stage.EVALUATION)
}
