package com.superpowercalculator.math.contracts

import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Modifier
import java.math.BigInteger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** No construction path, including JVM-synthetic ones, may produce a non-canonical value. */
class RationalConstructionTest {
    private val limit = BigInteger.ONE.shiftLeft(8192)

    @Test
    fun zeroDenominatorIsRejected() {
        assertThrows(IllegalArgumentException::class.java) { Rational.of(1, 0) }
    }

    @Test
    fun zeroOverZeroIsRejected() {
        assertThrows(IllegalArgumentException::class.java) { Rational.of(0, 0) }
    }

    @Test
    fun oversizedPositiveNumeratorIsRejected() {
        assertThrows(IllegalArgumentException::class.java) { Rational.of(limit, BigInteger.ONE) }
    }

    @Test
    fun oversizedNegativeNumeratorIsRejected() {
        // -2^8192 has a two's-complement bitLength of 8192 but a magnitude of 8193 bits.
        assertEquals(8192, limit.negate().bitLength())
        assertThrows(IllegalArgumentException::class.java) { Rational.of(limit.negate(), BigInteger.ONE) }
    }

    @Test
    fun oversizedDenominatorIsRejectedEvenWhenTheValueWouldReduce() {
        assertThrows(IllegalArgumentException::class.java) { Rational.of(limit, limit) }
    }

    @Test
    fun largestNegativeFractionKeepsBothComponentsAndRendersIn4936Characters() {
        val numerator = limit.subtract(BigInteger.ONE).negate()
        val denominator = limit.subtract(BigInteger.TWO)

        val value = Rational.of(numerator, denominator)

        assertEquals(8192, value.numerator.abs().bitLength())
        assertEquals(8192, value.denominator.bitLength())
        assertEquals(4936, value.toString().length)
    }

    @Test
    fun largestPositiveFractionRendersIn4935Characters() {
        val value = Rational.of(limit.subtract(BigInteger.ONE), limit.subtract(BigInteger.TWO))

        assertEquals(4935, value.toString().length)
    }

    @Test
    fun bigIntegerSubclassesAreRejected() {
        val disguised = object : BigInteger("4") {
            // Kotlin's Number mapping requires these overrides even though Java supplies them.
            override fun toByte(): Byte = 4
            override fun toShort(): Short = 4
        }

        assertThrows(IllegalArgumentException::class.java) { Rational.of(disguised, BigInteger.ONE) }
        assertThrows(IllegalArgumentException::class.java) { Rational.of(BigInteger.ONE, disguised) }
    }

    @Test
    fun noGeneratedCopyOrComponentMethodExists() {
        val names = Rational::class.java.declaredMethods.map { it.name }

        assertTrue(names.toString(), names.none { it.startsWith("copy") || it.startsWith("component") })
    }

    @Test
    fun instanceStateIsPrivateAndFinal() {
        val instanceFields = Rational::class.java.declaredFields.filterNot { Modifier.isStatic(it.modifiers) }

        assertEquals(setOf("numerator", "denominator"), instanceFields.map { it.name }.toSet())
        instanceFields.forEach {
            assertTrue(it.name, Modifier.isPrivate(it.modifiers) && Modifier.isFinal(it.modifiers))
        }
    }

    @Test
    fun onlySyntheticConstructorsAreJvmPublic() {
        val publicConstructors = Rational::class.java.declaredConstructors.filter { Modifier.isPublic(it.modifiers) }

        assertTrue(publicConstructors.toString(), publicConstructors.all { it.isSynthetic })
    }

    @Test
    fun everyDeclaredConstructorRejectsNonCanonicalComponents() {
        val invalidPairs = listOf(2 to 4, 1 to 0, 1 to -1, 0 to 5)
        val constructors = Rational::class.java.declaredConstructors

        assertTrue(constructors.isNotEmpty())
        for (constructor in constructors) {
            constructor.isAccessible = true
            for ((numerator, denominator) in invalidPairs) {
                val arguments = arrayOfNulls<Any>(constructor.parameterCount)
                arguments[0] = BigInteger.valueOf(numerator.toLong())
                arguments[1] = BigInteger.valueOf(denominator.toLong())

                val failure = assertThrows(InvocationTargetException::class.java) {
                    constructor.newInstance(*arguments)
                }

                assertTrue("$numerator/$denominator", failure.cause is IllegalArgumentException)
            }
        }
    }

    @Test
    fun constantsAreCanonical() {
        assertEquals(BigInteger.ZERO, Rational.ZERO.numerator)
        assertEquals(BigInteger.ONE, Rational.ZERO.denominator)
        assertEquals(BigInteger.ONE, Rational.ONE.numerator)
        assertEquals(BigInteger.ONE, Rational.ONE.denominator)
    }

    @Test
    fun textFormOmitsAUnitDenominator() {
        assertEquals("3", Rational.of(6, 2).toString())
        assertEquals("-1/2", Rational.of(3, -6).toString())
        assertEquals("0", Rational.of(0, 9).toString())
    }
}
