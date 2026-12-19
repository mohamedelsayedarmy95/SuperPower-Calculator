package com.superpowercalculator.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BuildConfigContractTest {
    @Test
    fun applicationIdMatchesProvisionalFoundationIdentifier() {
        assertEquals("com.superpowercalculator.app", BuildConfig.APPLICATION_ID)
    }

    @Test
    fun foundationVersionIsInitialRelease() {
        assertEquals("0.1.0", BuildConfig.VERSION_NAME)
        assertEquals(1, BuildConfig.VERSION_CODE)
    }

    @Test
    fun unitTestsRunAgainstDebuggableDebugVariant() {
        assertEquals("debug", BuildConfig.BUILD_TYPE)
        assertTrue(BuildConfig.DEBUG)
    }
}
