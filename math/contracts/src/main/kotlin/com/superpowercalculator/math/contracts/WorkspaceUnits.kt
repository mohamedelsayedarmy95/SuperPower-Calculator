package com.superpowercalculator.math.contracts

/**
 * Deterministic, byte-equivalent sizes used to charge one invocation's working space before it
 * allocates. They are an accounting model, not JVM measurements: object layout, garbage not yet
 * collected, memory inside JDK primitives and what the caller already holds are not counted.
 *
 * Numeric work is charged by envelope: before an operation starts, [operation] integers of the
 * widest size it can build are held, and they stay held until its result has been charged or
 * dropped. That covers intermediates that have names of their own, such as quotients, gcds,
 * partial powers, the two sides of a comparison and the copies made while a result is reduced.
 * Where only one copy can be live, as when a trace sizes a negative value, one integer is held.
 * Short-lived copies of input text made while it is read are not counted.
 */
object WorkspaceUnits {
    /** One slot in a list, stack or array. */
    const val REFERENCE = 8L

    /** One small fixed-size record, such as a token, span, node or check. */
    const val RECORD = 48L

    /** Integers one operation can hold at once: copies, intermediates and result, rounded up. */
    const val OPERATION_INTEGERS = 24

    /** The envelope of one operation that builds no integer wider than [widestBits]. */
    fun operation(widestBits: Long): Long = OPERATION_INTEGERS * integer(widestBits)

    fun text(length: Int): Long = RECORD + 2L * length

    fun integer(bits: Long): Long = RECORD + bits / Byte.SIZE_BITS

    fun rational(value: Rational): Long =
        RECORD + integer(value.numerator.bitLength().toLong()) + integer(value.denominator.bitLength().toLong())
}
