package com.superpowercalculator.math.contracts

/**
 * Deterministic, byte-equivalent sizes used to charge one invocation's working space before it
 * allocates. They are an accounting model, not JVM measurements: object layout, garbage not yet
 * collected, memory inside JDK primitives and what the caller already holds are not counted.
 * Nor are the few working values held between two operations (quotients, gcds and partial
 * powers); each is at most one integer within the bit budget.
 */
object WorkspaceUnits {
    /** One slot in a list, stack or array. */
    const val REFERENCE = 8L

    /** One small fixed-size record, such as a token, span, node or check. */
    const val RECORD = 48L

    fun text(length: Int): Long = RECORD + 2L * length

    fun integer(bits: Long): Long = RECORD + bits / Byte.SIZE_BITS

    fun rational(value: Rational): Long =
        RECORD + integer(value.numerator.bitLength().toLong()) + integer(value.denominator.bitLength().toLong())
}
