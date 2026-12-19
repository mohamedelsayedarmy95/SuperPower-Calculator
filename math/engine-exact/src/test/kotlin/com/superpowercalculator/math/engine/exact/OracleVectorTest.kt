package com.superpowercalculator.math.engine.exact

import org.junit.Assert.assertEquals
import org.junit.Test

class OracleVectorTest {
    /** The committed rows are exactly what the oracle script wrote; none were removed or edited. */
    @Test
    fun committedVectorFileIsTheGeneratedOne() {
        assertEquals("13c4fa479a3d72101fd01da57bc0bca07f398e696212111ef12b342fc3abb170", sha256(OracleVectors.bytes()))
        assertEquals(120, OracleVectors.rows().size)
    }
}
