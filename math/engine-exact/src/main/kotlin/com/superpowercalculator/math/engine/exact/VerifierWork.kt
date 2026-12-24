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

    // The verifier's cap bounds every integer it builds.
    private val envelope = WorkspaceUnits.operation(context.budget.maxVerificationBits.toLong())

    /** Holds the envelope around one comparison: the arithmetic below charges no space itself. */
    fun <T> holding(comparison: () -> T): T = context.reserve(Stage.VERIFICATION, envelope, comparison)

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

    /**
     * The integer the digits spell, ignoring any decimal point (Horner's scheme). The first
     * digit is taken as it is; each later one costs a multiplication and an addition, counted
     * like any other.
     */
    fun fromDigits(text: String): BigInteger {
        requireWithinCap(BITS_PER_DIGIT * text.length)
        var total: BigInteger? = null
        for (character in text) {
            iterate()
            if (character == '.') continue
            val digit = BigInteger.valueOf(digitValue(character))
            total = total?.let { add(multiply(it, BigInteger.TEN), digit) } ?: digit
        }
        return checkNotNull(total) { "a literal has a digit" }
    }

    /**
     * The value of one written digit, worked out from the raw text and not from the parser's ASCII
     * copy. The source check has already refused digits that the profile does not allow.
     */
    private fun digitValue(character: Char): Long = when (character) {
        in '0'..'9' -> character.code - 0x30L
        in '\u0660'..'\u0669' -> character.code - 0x660L
        else -> error("not a digit of a checked literal")
    }

    /** [resultBits] bounds the result, so an integer above the cap is never built. */
    private fun operate(resultBits: Long, compute: () -> BigInteger): BigInteger {
        context.checkpoint(Stage.VERIFICATION)
        if (++operations > context.budget.maxVerificationOperations) throw VerifierExhausted()
        requireWithinCap(resultBits)
        return compute()
    }

    private fun requireWithinCap(bits: Long) {
        if (bits > context.budget.maxVerificationBits) throw VerifierExhausted()
    }

    private fun bits(x: BigInteger): Long = x.abs().bitLength().toLong()

    private companion object {
        const val BITS_PER_DIGIT = 4L
    }
}
