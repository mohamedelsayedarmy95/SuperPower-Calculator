package com.superpowercalculator.math.engine.exact

import java.math.BigInteger
import java.security.MessageDigest
import java.util.Random

internal fun sha256(bytes: ByteArray): String =
    MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

internal class Operand(val numerator: BigInteger, val denominator: BigInteger) {
    /** Parenthesised so that it stays one operand wherever it is placed. */
    val source: String get() = "($numerator/$denominator)"

    override fun toString() = "$numerator/$denominator"
}

internal object PropertyVectors {
    private const val SEED = 0x5EEDL
    private const val GENERATED = 10

    /**
     * java.util.Random(0x5EED). For each of ten triples, for x, y and z in that order:
     * numerator = nextLong(), then denominator = (nextLong() ushr 1) + 1. Numerators span
     * [-2^63, 2^63) and denominators [1, 2^63].
     */
    fun generated(): List<Triple<Operand, Operand, Operand>> {
        val random = Random(SEED)
        fun next(): Operand {
            val numerator = BigInteger.valueOf(random.nextLong())
            val denominator = BigInteger.valueOf(random.nextLong() ushr 1).add(BigInteger.ONE)
            return Operand(numerator, denominator)
        }
        return List(GENERATED) { Triple(next(), next(), next()) }
    }

    /** Hand-picked extremes. x is never zero, because one law divides by it. */
    private fun edges(): List<Triple<Operand, Operand, Operand>> {
        fun operand(numerator: BigInteger, denominator: BigInteger = BigInteger.ONE) = Operand(numerator, denominator)
        val twoTo64 = BigInteger.ONE.shiftLeft(64)
        val longMaximum = BigInteger.valueOf(Long.MAX_VALUE)
        val longMinimum = BigInteger.valueOf(Long.MIN_VALUE)
        return listOf(
            Triple(operand(-BigInteger.ONE), operand(BigInteger.ZERO), operand(BigInteger.ONE, longMaximum)),
            Triple(operand(twoTo64), operand(-BigInteger.ONE, twoTo64), operand(longMinimum)),
        )
    }

    fun all(): List<Triple<Operand, Operand, Operand>> = generated() + edges()
}
