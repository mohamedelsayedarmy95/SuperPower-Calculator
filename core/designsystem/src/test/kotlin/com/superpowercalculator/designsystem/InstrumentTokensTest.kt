package com.superpowercalculator.designsystem

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InstrumentTokensTest {
    @Test
    fun allLightAndDarkTokensAreOpaque() {
        val all = lightTokens() + darkTokens()
        assertEquals(56, all.size)
        for ((name, value) in all) {
            assertEquals(
                "Token $name must be opaque ARGB",
                InstrumentPalette.OPAQUE_ALPHA_MASK,
                value and InstrumentPalette.OPAQUE_ALPHA_MASK,
            )
        }
    }

    @Test
    fun allThirtySixLightContrastPairsMeetSpecificationFloors() {
        assertContrastPairs(
            themeName = "light",
            textPairs = listOf(
                "ink on canvas" to (InstrumentPalette.LIGHT_INK to InstrumentPalette.LIGHT_CANVAS),
                "ink on panel" to (InstrumentPalette.LIGHT_INK to InstrumentPalette.LIGHT_PANEL),
                "secondary on panel" to (InstrumentPalette.LIGHT_SECONDARY to InstrumentPalette.LIGHT_PANEL),
                "secondary on canvas" to (InstrumentPalette.LIGHT_SECONDARY to InstrumentPalette.LIGHT_CANVAS),
                "ink on key" to (InstrumentPalette.LIGHT_INK to InstrumentPalette.LIGHT_KEY),
                "ink on keyPressed" to (InstrumentPalette.LIGHT_INK to InstrumentPalette.LIGHT_KEY_PRESSED),
                "ink on op" to (InstrumentPalette.LIGHT_INK to InstrumentPalette.LIGHT_OP),
                "ink on opPressed" to (InstrumentPalette.LIGHT_INK to InstrumentPalette.LIGHT_OP_PRESSED),
                "onAction on action" to (InstrumentPalette.LIGHT_ON_ACTION to InstrumentPalette.LIGHT_ACTION),
                "onAction on actionPressed" to (InstrumentPalette.LIGHT_ON_ACTION to InstrumentPalette.LIGHT_ACTION_PRESSED),
                "disabledInk on disabled" to (InstrumentPalette.LIGHT_DISABLED_INK to InstrumentPalette.LIGHT_DISABLED),
                "wellInk on well" to (InstrumentPalette.LIGHT_WELL_INK to InstrumentPalette.LIGHT_WELL),
                "wellMuted on well" to (InstrumentPalette.LIGHT_WELL_MUTED to InstrumentPalette.LIGHT_WELL),
                "wellLink on well" to (InstrumentPalette.LIGHT_WELL_LINK to InstrumentPalette.LIGHT_WELL),
                "ink on select" to (InstrumentPalette.LIGHT_INK to InstrumentPalette.LIGHT_SELECT),
                "positiveInk on positiveBg" to (InstrumentPalette.LIGHT_POSITIVE_INK to InstrumentPalette.LIGHT_POSITIVE_BG),
                "warnInk on warnBg" to (InstrumentPalette.LIGHT_WARN_INK to InstrumentPalette.LIGHT_WARN_BG),
                "errorInk on errorBg" to (InstrumentPalette.LIGHT_ERROR_INK to InstrumentPalette.LIGHT_ERROR_BG),
                "infoInk on infoBg" to (InstrumentPalette.LIGHT_INFO_INK to InstrumentPalette.LIGHT_INFO_BG),
                "errorInk on panel" to (InstrumentPalette.LIGHT_ERROR_INK to InstrumentPalette.LIGHT_PANEL),
                "errorInk on select" to (InstrumentPalette.LIGHT_ERROR_INK to InstrumentPalette.LIGHT_SELECT),
                "focus on canvas" to (InstrumentPalette.LIGHT_FOCUS to InstrumentPalette.LIGHT_CANVAS),
                "focus on panel" to (InstrumentPalette.LIGHT_FOCUS to InstrumentPalette.LIGHT_PANEL),
            ),
            nonTextPairs = listOf(
                "line on canvas" to (InstrumentPalette.LIGHT_LINE to InstrumentPalette.LIGHT_CANVAS),
                "line on panel" to (InstrumentPalette.LIGHT_LINE to InstrumentPalette.LIGHT_PANEL),
                "line on key" to (InstrumentPalette.LIGHT_LINE to InstrumentPalette.LIGHT_KEY),
                "line on keyPressed" to (InstrumentPalette.LIGHT_LINE to InstrumentPalette.LIGHT_KEY_PRESSED),
                "line on op" to (InstrumentPalette.LIGHT_LINE to InstrumentPalette.LIGHT_OP),
                "line on opPressed" to (InstrumentPalette.LIGHT_LINE to InstrumentPalette.LIGHT_OP_PRESSED),
                "focus on key" to (InstrumentPalette.LIGHT_FOCUS to InstrumentPalette.LIGHT_KEY),
                "focus on op" to (InstrumentPalette.LIGHT_FOCUS to InstrumentPalette.LIGHT_OP),
                "action on canvas" to (InstrumentPalette.LIGHT_ACTION to InstrumentPalette.LIGHT_CANVAS),
                "action on panel" to (InstrumentPalette.LIGHT_ACTION to InstrumentPalette.LIGHT_PANEL),
                "focus on keyPressed" to (InstrumentPalette.LIGHT_FOCUS to InstrumentPalette.LIGHT_KEY_PRESSED),
                "focus on opPressed" to (InstrumentPalette.LIGHT_FOCUS to InstrumentPalette.LIGHT_OP_PRESSED),
                "focus on select" to (InstrumentPalette.LIGHT_FOCUS to InstrumentPalette.LIGHT_SELECT),
            ),
        )
    }

    @Test
    fun allThirtySixDarkContrastPairsMeetSpecificationFloors() {
        assertContrastPairs(
            themeName = "dark",
            textPairs = listOf(
                "ink on canvas" to (InstrumentPalette.DARK_INK to InstrumentPalette.DARK_CANVAS),
                "ink on panel" to (InstrumentPalette.DARK_INK to InstrumentPalette.DARK_PANEL),
                "secondary on panel" to (InstrumentPalette.DARK_SECONDARY to InstrumentPalette.DARK_PANEL),
                "secondary on canvas" to (InstrumentPalette.DARK_SECONDARY to InstrumentPalette.DARK_CANVAS),
                "ink on key" to (InstrumentPalette.DARK_INK to InstrumentPalette.DARK_KEY),
                "ink on keyPressed" to (InstrumentPalette.DARK_INK to InstrumentPalette.DARK_KEY_PRESSED),
                "ink on op" to (InstrumentPalette.DARK_INK to InstrumentPalette.DARK_OP),
                "ink on opPressed" to (InstrumentPalette.DARK_INK to InstrumentPalette.DARK_OP_PRESSED),
                "onAction on action" to (InstrumentPalette.DARK_ON_ACTION to InstrumentPalette.DARK_ACTION),
                "onAction on actionPressed" to (InstrumentPalette.DARK_ON_ACTION to InstrumentPalette.DARK_ACTION_PRESSED),
                "disabledInk on disabled" to (InstrumentPalette.DARK_DISABLED_INK to InstrumentPalette.DARK_DISABLED),
                "wellInk on well" to (InstrumentPalette.DARK_WELL_INK to InstrumentPalette.DARK_WELL),
                "wellMuted on well" to (InstrumentPalette.DARK_WELL_MUTED to InstrumentPalette.DARK_WELL),
                "wellLink on well" to (InstrumentPalette.DARK_WELL_LINK to InstrumentPalette.DARK_WELL),
                "ink on select" to (InstrumentPalette.DARK_INK to InstrumentPalette.DARK_SELECT),
                "positiveInk on positiveBg" to (InstrumentPalette.DARK_POSITIVE_INK to InstrumentPalette.DARK_POSITIVE_BG),
                "warnInk on warnBg" to (InstrumentPalette.DARK_WARN_INK to InstrumentPalette.DARK_WARN_BG),
                "errorInk on errorBg" to (InstrumentPalette.DARK_ERROR_INK to InstrumentPalette.DARK_ERROR_BG),
                "infoInk on infoBg" to (InstrumentPalette.DARK_INFO_INK to InstrumentPalette.DARK_INFO_BG),
                "errorInk on panel" to (InstrumentPalette.DARK_ERROR_INK to InstrumentPalette.DARK_PANEL),
                "errorInk on select" to (InstrumentPalette.DARK_ERROR_INK to InstrumentPalette.DARK_SELECT),
                "focus on canvas" to (InstrumentPalette.DARK_FOCUS to InstrumentPalette.DARK_CANVAS),
                "focus on panel" to (InstrumentPalette.DARK_FOCUS to InstrumentPalette.DARK_PANEL),
            ),
            nonTextPairs = listOf(
                "line on canvas" to (InstrumentPalette.DARK_LINE to InstrumentPalette.DARK_CANVAS),
                "line on panel" to (InstrumentPalette.DARK_LINE to InstrumentPalette.DARK_PANEL),
                "line on key" to (InstrumentPalette.DARK_LINE to InstrumentPalette.DARK_KEY),
                "line on keyPressed" to (InstrumentPalette.DARK_LINE to InstrumentPalette.DARK_KEY_PRESSED),
                "line on op" to (InstrumentPalette.DARK_LINE to InstrumentPalette.DARK_OP),
                "line on opPressed" to (InstrumentPalette.DARK_LINE to InstrumentPalette.DARK_OP_PRESSED),
                "focus on key" to (InstrumentPalette.DARK_FOCUS to InstrumentPalette.DARK_KEY),
                "focus on op" to (InstrumentPalette.DARK_FOCUS to InstrumentPalette.DARK_OP),
                "action on canvas" to (InstrumentPalette.DARK_ACTION to InstrumentPalette.DARK_CANVAS),
                "action on panel" to (InstrumentPalette.DARK_ACTION to InstrumentPalette.DARK_PANEL),
                "focus on keyPressed" to (InstrumentPalette.DARK_FOCUS to InstrumentPalette.DARK_KEY_PRESSED),
                "focus on opPressed" to (InstrumentPalette.DARK_FOCUS to InstrumentPalette.DARK_OP_PRESSED),
                "focus on select" to (InstrumentPalette.DARK_FOCUS to InstrumentPalette.DARK_SELECT),
            ),
        )
    }

    @Test
    fun touchTargetsAndReducedMotionTimingsMeetSpecification() {
        assertTrue(InstrumentMetrics.minTouchTarget.value >= 48f)
        assertTrue(InstrumentMetrics.nominalKeyHeight.value >= InstrumentMetrics.minTouchTarget.value)
        assertTrue(InstrumentMetrics.primaryActionHeight.value >= InstrumentMetrics.minTouchTarget.value)
        assertTrue(InstrumentMetrics.editorMinHeight.value >= InstrumentMetrics.minTouchTarget.value)
        assertEquals(80, InstrumentMetrics.pressDurationMillis(reducedMotion = false))
        assertEquals(0, InstrumentMetrics.pressDurationMillis(reducedMotion = true))
        assertEquals(120, InstrumentMetrics.revealDurationMillis(reducedMotion = false))
        assertEquals(0, InstrumentMetrics.revealDurationMillis(reducedMotion = true))
    }

    private fun assertContrastPairs(
        themeName: String,
        textPairs: List<Pair<String, Pair<Long, Long>>>,
        nonTextPairs: List<Pair<String, Pair<Long, Long>>>,
    ) {
        assertEquals("Expected 36 contrast pairs for $themeName", 36, textPairs.size + nonTextPairs.size)
        for ((label, pair) in textPairs) {
            val ratio = InstrumentPalette.contrastRatio(pair.first, pair.second)
            assertTrue(
                "$themeName text pair '$label' contrast $ratio below 4.5:1",
                ratio >= 4.5,
            )
        }
        for ((label, pair) in nonTextPairs) {
            val ratio = InstrumentPalette.contrastRatio(pair.first, pair.second)
            assertTrue(
                "$themeName non-text pair '$label' contrast $ratio below 3.0:1",
                ratio >= 3.0,
            )
        }
    }

    private fun lightTokens(): List<Pair<String, Long>> = listOf(
        "LIGHT_CANVAS" to InstrumentPalette.LIGHT_CANVAS,
        "LIGHT_PANEL" to InstrumentPalette.LIGHT_PANEL,
        "LIGHT_INK" to InstrumentPalette.LIGHT_INK,
        "LIGHT_SECONDARY" to InstrumentPalette.LIGHT_SECONDARY,
        "LIGHT_LINE" to InstrumentPalette.LIGHT_LINE,
        "LIGHT_FOCUS" to InstrumentPalette.LIGHT_FOCUS,
        "LIGHT_KEY" to InstrumentPalette.LIGHT_KEY,
        "LIGHT_KEY_PRESSED" to InstrumentPalette.LIGHT_KEY_PRESSED,
        "LIGHT_OP" to InstrumentPalette.LIGHT_OP,
        "LIGHT_OP_PRESSED" to InstrumentPalette.LIGHT_OP_PRESSED,
        "LIGHT_ACTION" to InstrumentPalette.LIGHT_ACTION,
        "LIGHT_ACTION_PRESSED" to InstrumentPalette.LIGHT_ACTION_PRESSED,
        "LIGHT_ON_ACTION" to InstrumentPalette.LIGHT_ON_ACTION,
        "LIGHT_DISABLED" to InstrumentPalette.LIGHT_DISABLED,
        "LIGHT_DISABLED_INK" to InstrumentPalette.LIGHT_DISABLED_INK,
        "LIGHT_WELL" to InstrumentPalette.LIGHT_WELL,
        "LIGHT_WELL_INK" to InstrumentPalette.LIGHT_WELL_INK,
        "LIGHT_WELL_MUTED" to InstrumentPalette.LIGHT_WELL_MUTED,
        "LIGHT_WELL_LINK" to InstrumentPalette.LIGHT_WELL_LINK,
        "LIGHT_SELECT" to InstrumentPalette.LIGHT_SELECT,
        "LIGHT_POSITIVE_BG" to InstrumentPalette.LIGHT_POSITIVE_BG,
        "LIGHT_POSITIVE_INK" to InstrumentPalette.LIGHT_POSITIVE_INK,
        "LIGHT_WARN_BG" to InstrumentPalette.LIGHT_WARN_BG,
        "LIGHT_WARN_INK" to InstrumentPalette.LIGHT_WARN_INK,
        "LIGHT_ERROR_BG" to InstrumentPalette.LIGHT_ERROR_BG,
        "LIGHT_ERROR_INK" to InstrumentPalette.LIGHT_ERROR_INK,
        "LIGHT_INFO_BG" to InstrumentPalette.LIGHT_INFO_BG,
        "LIGHT_INFO_INK" to InstrumentPalette.LIGHT_INFO_INK,
    )

    private fun darkTokens(): List<Pair<String, Long>> = listOf(
        "DARK_CANVAS" to InstrumentPalette.DARK_CANVAS,
        "DARK_PANEL" to InstrumentPalette.DARK_PANEL,
        "DARK_INK" to InstrumentPalette.DARK_INK,
        "DARK_SECONDARY" to InstrumentPalette.DARK_SECONDARY,
        "DARK_LINE" to InstrumentPalette.DARK_LINE,
        "DARK_FOCUS" to InstrumentPalette.DARK_FOCUS,
        "DARK_KEY" to InstrumentPalette.DARK_KEY,
        "DARK_KEY_PRESSED" to InstrumentPalette.DARK_KEY_PRESSED,
        "DARK_OP" to InstrumentPalette.DARK_OP,
        "DARK_OP_PRESSED" to InstrumentPalette.DARK_OP_PRESSED,
        "DARK_ACTION" to InstrumentPalette.DARK_ACTION,
        "DARK_ACTION_PRESSED" to InstrumentPalette.DARK_ACTION_PRESSED,
        "DARK_ON_ACTION" to InstrumentPalette.DARK_ON_ACTION,
        "DARK_DISABLED" to InstrumentPalette.DARK_DISABLED,
        "DARK_DISABLED_INK" to InstrumentPalette.DARK_DISABLED_INK,
        "DARK_WELL" to InstrumentPalette.DARK_WELL,
        "DARK_WELL_INK" to InstrumentPalette.DARK_WELL_INK,
        "DARK_WELL_MUTED" to InstrumentPalette.DARK_WELL_MUTED,
        "DARK_WELL_LINK" to InstrumentPalette.DARK_WELL_LINK,
        "DARK_SELECT" to InstrumentPalette.DARK_SELECT,
        "DARK_POSITIVE_BG" to InstrumentPalette.DARK_POSITIVE_BG,
        "DARK_POSITIVE_INK" to InstrumentPalette.DARK_POSITIVE_INK,
        "DARK_WARN_BG" to InstrumentPalette.DARK_WARN_BG,
        "DARK_WARN_INK" to InstrumentPalette.DARK_WARN_INK,
        "DARK_ERROR_BG" to InstrumentPalette.DARK_ERROR_BG,
        "DARK_ERROR_INK" to InstrumentPalette.DARK_ERROR_INK,
        "DARK_INFO_BG" to InstrumentPalette.DARK_INFO_BG,
        "DARK_INFO_INK" to InstrumentPalette.DARK_INFO_INK,
    )
}
