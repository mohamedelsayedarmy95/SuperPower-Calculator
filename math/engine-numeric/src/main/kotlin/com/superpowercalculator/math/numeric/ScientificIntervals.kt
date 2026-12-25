package com.superpowercalculator.math.numeric

import com.superpowercalculator.math.contracts.Rational
import java.math.RoundingMode

/** A valid enclosure never becomes exact authority merely because its endpoints coincide. */
internal class ScientificIntervals(private val arena: NumericArena, working: Int) {
    val decimals = DirectedDecimals(arena, working)
    private val roots = DirectedRoots(arena, decimals)

    internal class Interval internal constructor(
        val lower: DirectedDecimals.Decimal, val upper: DirectedDecimals.Decimal,
    )

    internal class Rounded internal constructor(
        val value: DirectedDecimals.Decimal, val absoluteError: DirectedDecimals.Decimal,
    )

    /** A new precision pass may resolve the domain or rounding ambiguity. */
    internal class Unresolved : RuntimeException()

    private val floor = RoundingMode.FLOOR
    private val ceil = RoundingMode.CEILING

    // Only used where monotonicity or exact extrema selection already proves ordering.
    private fun ordered(lower: DirectedDecimals.Decimal, upper: DirectedDecimals.Decimal): Interval {
        decimals.endpoint(lower)
        decimals.endpoint(upper)
        arena.retain(NumericUnits.RECORD + 2L * NumericUnits.REFERENCE)
        return Interval(lower, upper)
    }

    fun interval(lower: DirectedDecimals.Decimal, upper: DirectedDecimals.Decimal): Interval {
        decimals.endpoint(lower)
        decimals.endpoint(upper)
        require(decimals.compare(lower, upper) <= 0)
        return ordered(lower, upper)
    }

    fun fromExact(value: Rational): Interval =
        ordered(decimals.fromRational(value, floor), decimals.fromRational(value, ceil))

    fun add(a: Interval, b: Interval): Interval =
        ordered(decimals.add(a.lower, b.lower, floor), decimals.add(a.upper, b.upper, ceil))

    fun subtract(a: Interval, b: Interval): Interval =
        ordered(decimals.subtract(a.lower, b.upper, floor), decimals.subtract(a.upper, b.lower, ceil))

    fun negate(a: Interval): Interval = ordered(decimals.negate(a.upper), decimals.negate(a.lower))

    fun multiply(a: Interval, b: Interval): Interval {
        val ll = decimals.exactMultiply(a.lower, b.lower)
        val lu = decimals.exactMultiply(a.lower, b.upper)
        val ul = decimals.exactMultiply(a.upper, b.lower)
        val uu = decimals.exactMultiply(a.upper, b.upper)
        var low = ll
        var high = ll
        for (index in 0..2) {
            arena.ledger.iterate(arena.lane)
            val corner = when (index) { 0 -> lu; 1 -> ul; else -> uu }
            if (decimals.compare(corner, low) < 0) low = corner
            if (decimals.compare(corner, high) > 0) high = corner
        }
        return ordered(decimals.round(low, decimals.working, floor),
            decimals.round(high, decimals.working, ceil))
    }

    /** Tight square, rather than treating a repeated operand as independent. */
    fun square(a: Interval): Interval {
        val left = decimals.exactMultiply(a.lower, a.lower)
        val right = decimals.exactMultiply(a.upper, a.upper)
        val low: DirectedDecimals.Decimal
        val high: DirectedDecimals.Decimal
        if (a.lower.sign >= 0) {
            low = left; high = right
        } else if (a.upper.sign <= 0) {
            low = right; high = left
        } else {
            low = decimals.zero()
            high = if (decimals.compare(left, right) >= 0) left else right
        }
        return ordered(decimals.round(low, decimals.working, floor),
            decimals.round(high, decimals.working, ceil))
    }

    private class Corner(val n: DirectedDecimals.Decimal, val d: DirectedDecimals.Decimal)

    private fun corner(n: DirectedDecimals.Decimal, d: DirectedDecimals.Decimal): Corner {
        arena.retain(NumericUnits.RECORD + 2L * NumericUnits.REFERENCE)
        return Corner(n, d)
    }

    private fun compare(a: Corner, b: Corner): Int = decimals.compare(
        decimals.exactMultiply(a.n, b.d), decimals.exactMultiply(b.n, a.d),
    )

    fun divide(a: Interval, b: Interval): Interval {
        arena.ledger.checkpoint()
        if (b.lower.sign == 0 && b.upper.sign == 0) throw UndefinedArithmetic()
        if (b.lower.sign <= 0 && b.upper.sign >= 0) throw Unresolved()
        // Both denominator endpoints have the same nonzero sign.
        val negative = b.upper.sign < 0
        val bl = if (negative) decimals.negate(b.lower) else b.lower
        val bu = if (negative) decimals.negate(b.upper) else b.upper
        val al = if (negative) decimals.negate(a.lower) else a.lower
        val au = if (negative) decimals.negate(a.upper) else a.upper
        val ll = corner(al, bl)
        val lu = corner(al, bu)
        val ul = corner(au, bl)
        val uu = corner(au, bu)
        var low = ll
        var high = ll
        // R-07: 6 comparisons * 3 exact credits, then 2 directed quotients.
        for (index in 0..2) {
            arena.ledger.iterate(arena.lane)
            val candidate = when (index) { 0 -> lu; 1 -> ul; else -> uu }
            if (compare(candidate, low) < 0) low = candidate
            if (compare(candidate, high) > 0) high = candidate
        }
        return ordered(decimals.quotient(low.n, low.d, floor),
            decimals.quotient(high.n, high.d, ceil))
    }

    fun root(a: Interval): Interval {
        arena.ledger.checkpoint()
        if (a.upper.sign < 0) throw UndefinedArithmetic()
        if (a.lower.sign < 0) throw Unresolved()
        return ordered(roots.endpoint(a.lower, floor), roots.endpoint(a.upper, ceil))
    }

    /** Called only after exact-root recognition and exactness-mode handling. */
    fun rootOfExact(a: Rational): Interval {
        val bounds = roots.endpoints(a)
        return ordered(bounds.lower, bounds.upper)
    }

    /**
     * The absolute error is itself a retained decimal endpoint. Its exponent
     * can reach the same 4096 ceiling before the value does (including a
     * representable value near 2E-4000 at P100); report the honest limit.
     */
    fun rounded(a: Interval, precision: Int): Rounded {
        val left = decimals.round(a.lower, precision, RoundingMode.HALF_EVEN)
        val right = decimals.round(a.upper, precision, RoundingMode.HALF_EVEN)
        if (decimals.compare(left, right) != 0) throw Unresolved()
        val lo = decimals.exactSubtract(left, a.lower)
        val hi = decimals.exactSubtract(a.upper, left)
        val loAbs = if (lo.sign < 0) decimals.negate(lo) else lo
        val hiAbs = if (hi.sign < 0) decimals.negate(hi) else hi
        val max = if (decimals.compare(loAbs, hiAbs) >= 0) loAbs else hiAbs
        val error = decimals.round(max, decimals.working, ceil)
        arena.retain(NumericUnits.RECORD + 2L * NumericUnits.REFERENCE)
        return Rounded(left, error)
    }
}
