package com.superpowercalculator.math.engine.exact

import org.junit.Assert.assertEquals
import org.junit.Test

class PropertyVectorTest {
    /** The expected hash comes from the Python port of java.util.Random in the oracle script. */
    @Test
    fun seededTriplesMatchTheIndependentlyComputedFingerprint() {
        val serialized = PropertyVectors.generated().joinToString("") { (x, y, z) -> "$x $y $z\n" }

        assertEquals(
            "497c817b09e25e549e5d840542ad9e67ee99af2aaa2f2ca7772b2c833c5c0aff",
            sha256(serialized.toByteArray(Charsets.US_ASCII)),
        )
    }
}
