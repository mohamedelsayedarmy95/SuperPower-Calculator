package com.superpowercalculator.math.contracts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/** R6 and R7: equality holds exactly when the canonical components match, and hashCode agrees. */
@RunWith(Parameterized::class)
class RationalEqualityTest(
    private val left: Pair<Long, Long>,
    private val right: Pair<Long, Long>,
    private val equal: Boolean,
) {
    @Test
    fun equalityHashAndTextAgree() {
        val a = Rational.of(left.first, left.second)
        val b = Rational.of(right.first, right.second)

        assertEquals(equal, a == b)
        assertEquals(equal, b == a)
        assertEquals("canonical text is equal exactly for equal values", equal, a.toString() == b.toString())
        assertEquals(if (equal) 1 else 2, hashSetOf(a, b).size)
        if (equal) assertEquals(a.hashCode(), b.hashCode())
        assertNotEquals(a, null)
        assertNotEquals(a, a.toString())
    }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0} vs {1}")
        fun pairs(): List<Array<Any>> = listOf(
            arrayOf(1L to 2L, 2L to 4L, true),
            arrayOf(-1L to 2L, 1L to -2L, true),
            arrayOf(0L to 1L, 0L to 7L, true),
            arrayOf(2L to 1L, 4L to 2L, true),
            arrayOf(5L to 10L, 50L to 100L, true),
            arrayOf(1L to 8L, 125L to 1000L, true),
            arrayOf(-4L to 6L, 2L to -3L, true),
            arrayOf(Long.MAX_VALUE to 3L, Long.MAX_VALUE to 3L, true),
            arrayOf(1L to 2L, -1L to 2L, false),
            arrayOf(1L to 2L, 1L to 3L, false),
            arrayOf(3L to 7L, 7L to 3L, false),
            arrayOf(0L to 1L, 1L to 1L, false),
        )
    }
}
