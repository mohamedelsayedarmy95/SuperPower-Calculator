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

    /** Gradle names the variant of each unit-test task; there is deliberately no fallback. */
    @Test
    fun buildConfigMatchesTheVariantUnderTest() {
        val expected = requireNotNull(System.getProperty("superpower.expectedBuildType")) {
            "the unit-test task did not state its variant"
        }
        assertTrue("unknown variant: $expected", expected == "debug" || expected == "release")
        assertEquals(expected, BuildConfig.BUILD_TYPE)
        assertEquals(expected == "debug", BuildConfig.DEBUG)
    }
}
