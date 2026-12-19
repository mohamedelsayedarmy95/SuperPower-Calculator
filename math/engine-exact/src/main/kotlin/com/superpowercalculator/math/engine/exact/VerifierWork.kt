package com.superpowercalculator.math.engine.exact

import com.superpowercalculator.math.contracts.InvocationContext
import com.superpowercalculator.math.contracts.Stage
import com.superpowercalculator.math.contracts.WorkspaceUnits
import java.math.BigInteger

/** The verifier ran out of its own allowance, so the expression is unchecked, not wrong. */
internal class VerifierExhausted : RuntimeException(null, null, false, false)

/**
 * The verifier's counters and integer arithmetic. Running out of these is local to the check;
 * the request's deadline, cancellation and working space are shared and still stop the request.
 */
internal class VerifierWork(private val context: InvocationContext) {
    private var operations = 0
    private var iterations = 0

    /** Charges one pass of a verifier loop. */
    fun iterate() {
        context.checkpoint(Stage.VERIFICATION)
        if (++iterations > context.budget.maxVerificationIterations) throw VerifierExhausted()
    }

    /** Charges working space the check keeps. */
    fun keep(units: Long) = context.retain(Stage.VERIFICATION, units)

    fun multiply(x: BigInteger, y: BigInteger): BigInteger = operate(bits(x) + bits(y)) { x.multiply(y) }

    fun add(x: BigInteger, y: BigInteger): BigInteger = operate(maxOf(bits(x), bits(y)) + 1) { x.add(y) }

    fun subtract(x: BigInteger, y: BigInteger): BigInteger = operate(maxOf(bits(x), bits(y)) + 1) { x.subtract(y) }

    fun negate(x: BigInteger): BigInteger = operate(bits(x)) { x.negate() }

    fun power(x: BigInteger, m: Int): BigInteger = operate(bits(x) * m) { x.pow(m) }

    fun gcd(x: BigInteger, y: BigInteger): BigInteger = operate(maxOf(bits(x), bits(y))) { x.gcd(y) }

    /** The integer the digits spell, ignoring any decimal point (Horner's scheme). */
    fun fromDigits(text: String): BigInteger {
        val size = BITS_PER_DIGIT * text.length
        requireWithinCap(size)
        return context.reserve(Stage.VERIFICATION, 2 * WorkspaceUnits.integer(size)) {
            var total = BigInteger.ZERO
            for (character in text) {
                iterate()
                if (character != '.') {
                    total = total.multiply(BigInteger.TEN).add(BigInteger.valueOf((character - '0').toLong()))
                }
            }
            total
        }
    }

    /** [resultBits] bounds the result, so an integer above the cap is never built. */
    private fun operate(resultBits: Long, compute: () -> BigInteger): BigInteger {
        context.checkpoint(Stage.VERIFICATION)
        if (++operations > context.budget.maxVerificationOperations) throw VerifierExhausted()
        requireWithinCap(resultBits)
        return context.reserve(Stage.VERIFICATION, WorkspaceUnits.integer(resultBits), compute)
    }

    private fun requireWithinCap(bits: Long) {
        if (bits > context.budget.maxVerificationBits) throw VerifierExhausted()
    }

    private fun bits(x: BigInteger): Long = x.abs().bitLength().toLong()

    private companion object {
        const val BITS_PER_DIGIT = 4L
    }
}
