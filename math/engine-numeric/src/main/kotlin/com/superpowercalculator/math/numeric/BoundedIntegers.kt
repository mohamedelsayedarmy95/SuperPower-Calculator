package com.superpowercalculator.math.numeric

import java.math.BigInteger

/**
 * All owned arbitrary-precision integer operations pass through this layer.
 * Upper magnitude uses sign and bitLength without allocating abs() before admission.
 * Negative values may have a one-bit conservative temporary prediction.
 */
internal class BoundedIntegers(private val arena: NumericArena) {
    private val ledger get() = arena.ledger
    private val lane get() = arena.lane

    private fun upper(x: BigInteger): Long =
        x.bitLength().toLong() + if (x.signum() < 0) 1L else 0L

    private fun integer(bits: Long, action: () -> BigInteger): BigInteger =
        arena.primitive(bits) {
            val value = action()
            // Prediction bounds the result, including negative magnitudes; check the actual
            // representation as well. If the prediction was wrong, fail rather than admit it.
            val observed = if (value.signum() < 0) {
                ledger.charge(lane)
                value.abs().bitLength().toLong()
            } else value.bitLength().toLong()
            ledger.temporaryBits(lane, observed, false)
            check(observed <= bits) { "integer prediction violated" }
            arena.retainInteger(bits)
            value
        }

    fun compare(a: BigInteger, b: BigInteger): Int =
        arena.primitive(maxOf(upper(a), upper(b))) { a.compareTo(b) }

    fun add(a: BigInteger, b: BigInteger): BigInteger =
        integer(maxOf(upper(a), upper(b)) + 1L) { a.add(b) }

    fun subtract(a: BigInteger, b: BigInteger): BigInteger =
        integer(maxOf(upper(a), upper(b)) + 1L) { a.subtract(b) }

    fun multiply(a: BigInteger, b: BigInteger): BigInteger =
        integer(upper(a) + upper(b)) { a.multiply(b) }

    fun divide(a: BigInteger, b: BigInteger): BigInteger {
        if (b.signum() == 0) throw UndefinedArithmetic()
        // Bound both operands even when the quotient is small.
        return integer(maxOf(upper(a), upper(b))) { a.divide(b) }
    }

    fun gcd(a: BigInteger, b: BigInteger): BigInteger =
        integer(maxOf(upper(a), upper(b))) { a.gcd(b) }

    fun negate(a: BigInteger): BigInteger = integer(upper(a)) { a.negate() }

    fun magnitude(a: BigInteger): BigInteger =
        if (a.signum() < 0) integer(upper(a)) { a.abs() } else a

    fun bits(a: BigInteger): Int = magnitude(a).bitLength()

    fun shiftLeft(a: BigInteger, count: Int): BigInteger {
        require(count >= 0)
        return integer(upper(a) + count.toLong()) { a.shiftLeft(count) }
    }

    fun shiftRight(a: BigInteger, count: Int): BigInteger {
        require(count >= 0)
        return integer(upper(a)) { a.shiftRight(count) }
    }

    fun loop() = ledger.iterate(lane)

    /** Bounded square-and-multiply. No unguarded BigInteger.pow call. */
    fun power(base: BigInteger, exponent: Int): BigInteger {
        require(exponent >= 0)
        var n = exponent
        var factor = base
        var result = BigInteger.ONE
        while (n != 0) {
            loop()
            if (n and 1 != 0) result = multiply(result, factor)
            n = n ushr 1
            if (n != 0) factor = multiply(factor, factor)
        }
        return result
    }

    fun powerOfTen(exponent: Int): BigInteger {
        require(exponent >= 0)
        val prediction = (3322L * exponent + 999L) / 1000L + 1L
        ledger.temporaryBits(lane, prediction)
        return power(BigInteger.TEN, exponent)
    }

    /** Floor integer square root, descending Newton iteration with a final exact certificate. */
    fun floorRoot(a: BigInteger): BigInteger {
        require(a.signum() >= 0)
        ledger.temporaryBits(lane, upper(a))
        if (compare(a, BigInteger.ONE) <= 0) return a
        var y = shiftLeft(BigInteger.ONE, (a.bitLength() + 1) / 2)
        while (true) {
            loop()
            val next = shiftRight(add(y, divide(a, y)), 1)
            if (compare(next, y) >= 0) break
            y = next
        }
        val successor = add(y, BigInteger.ONE)
        check(compare(multiply(y, y), a) <= 0 &&
            compare(a, multiply(successor, successor)) < 0) { "integer root certificate violated" }
        return y
    }
}
