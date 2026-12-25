package com.superpowercalculator.math.numeric

import com.superpowercalculator.math.contracts.Rational
import java.math.BigInteger

/** Evaluator-side literal conversion; only called on a fully accepted raw tree. */
internal class ScientificLiteral(private val arena: NumericArena) {
    private val ints = BoundedIntegers(arena)
    private val exact = ScientificExact(arena)
    private val ledger get() = arena.ledger
    private val lane get() = arena.lane

    fun decode(raw: String, token: ScientificToken): Rational {
        require(token.kind == ScientificTokenKind.NUMBER)
        var first = -1
        var last = -1
        var significantDigits = 0
        var trailing = 0
        // Determine actual significant digits before allocating a normalized coefficient.
        for (i in token.span.start until token.mantissaEnd) {
            ledger.iterate(lane)
            if (raw[i] == '.') continue
            val digit = scientificDigit(raw[i])
            check(digit >= 0)
            if (digit != 0) {
                if (first < 0) first = i
                last = i
                trailing = 0
            } else if (first >= 0) trailing++
            if (first >= 0) significantDigits++
        }
        if (first < 0) return exact.canonical(BigInteger.ZERO, BigInteger.ONE)
        significantDigits -= trailing
        val decimalExponent = token.writtenExponent - token.fractionalDigits + trailing
        val predicted = (3322L * significantDigits + 999L) / 1000L + 1L
        ledger.temporaryBits(lane, predicted)
        // Reserve the builder and resulting String separately; no unbounded text parsing.
        arena.retain(2L * NumericUnits.text(significantDigits) + NumericUnits.RECORD)
        val coefficient = StringBuilder(significantDigits)
        for (i in first..last) {
            ledger.iterate(lane)
            if (raw[i] != '.') coefficient.append(('0'.code + scientificDigit(raw[i])).toChar())
        }
        check(coefficient.length == significantDigits)
        val n = arena.primitive(predicted) {
            val parsed = BigInteger(coefficient.toString())
            val actual = parsed.bitLength().toLong()
            ledger.temporaryBits(lane, actual, false)
            check(actual <= predicted)
            arena.retainInteger(predicted)
            parsed
        }
        return if (decimalExponent >= 0) {
            exact.canonical(ints.multiply(n, ints.powerOfTen(decimalExponent)), BigInteger.ONE)
        } else {
            exact.canonical(n, ints.powerOfTen(-decimalExponent))
        }
    }
}
