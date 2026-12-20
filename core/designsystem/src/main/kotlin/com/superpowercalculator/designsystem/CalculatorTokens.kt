package com.superpowercalculator.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Approved opaque Android ARGB tokens for the Instrument visual direction.
 *
 * Stored as plain ARGB constants so static contrast and opacity invariants can be
 * verified directly by JVM unit tests without an Android runtime.
 */
object InstrumentPalette {
    // Light theme (28 roles)
    const val LIGHT_CANVAS: Long = 0xFFF3F1EBL
    const val LIGHT_PANEL: Long = 0xFFFFFDF8L
    const val LIGHT_INK: Long = 0xFF182525L
    const val LIGHT_SECONDARY: Long = 0xFF475B56L
    const val LIGHT_LINE: Long = 0xFF697B72L
    const val LIGHT_FOCUS: Long = 0xFF125E56L
    const val LIGHT_KEY: Long = 0xFFFFFDF8L
    const val LIGHT_KEY_PRESSED: Long = 0xFFE3E9E1L
    const val LIGHT_OP: Long = 0xFFE2ECE5L
    const val LIGHT_OP_PRESSED: Long = 0xFFCFDFD5L
    const val LIGHT_ACTION: Long = 0xFF165C50L
    const val LIGHT_ACTION_PRESSED: Long = 0xFF10483FL
    const val LIGHT_ON_ACTION: Long = 0xFFFFFFFFL
    const val LIGHT_DISABLED: Long = 0xFFE1E6DEL
    const val LIGHT_DISABLED_INK: Long = 0xFF4D5C55L
    const val LIGHT_WELL: Long = 0xFF172D2CL
    const val LIGHT_WELL_INK: Long = 0xFFF4F7F1L
    const val LIGHT_WELL_MUTED: Long = 0xFFBDD0C7L
    const val LIGHT_WELL_LINK: Long = 0xFFA2EED2L
    const val LIGHT_SELECT: Long = 0xFFBEE5D6L
    const val LIGHT_POSITIVE_BG: Long = 0xFFDFF0E6L
    const val LIGHT_POSITIVE_INK: Long = 0xFF205941L
    const val LIGHT_WARN_BG: Long = 0xFFFFF0D3L
    const val LIGHT_WARN_INK: Long = 0xFF704B12L
    const val LIGHT_ERROR_BG: Long = 0xFFFCE9E6L
    const val LIGHT_ERROR_INK: Long = 0xFF872F35L
    const val LIGHT_INFO_BG: Long = 0xFFE5EEF0L
    const val LIGHT_INFO_INK: Long = 0xFF315860L

    // Dark theme (28 roles)
    const val DARK_CANVAS: Long = 0xFF111A1AL
    const val DARK_PANEL: Long = 0xFF182322L
    const val DARK_INK: Long = 0xFFF2F6F2L
    const val DARK_SECONDARY: Long = 0xFFB4C8BFL
    const val DARK_LINE: Long = 0xFF94ABA2L
    const val DARK_FOCUS: Long = 0xFFA2EED2L
    const val DARK_KEY: Long = 0xFF202F2DL
    const val DARK_KEY_PRESSED: Long = 0xFF344944L
    const val DARK_OP: Long = 0xFF28443FL
    const val DARK_OP_PRESSED: Long = 0xFF395952L
    const val DARK_ACTION: Long = 0xFF93E1C5L
    const val DARK_ACTION_PRESSED: Long = 0xFF75C4A9L
    const val DARK_ON_ACTION: Long = 0xFF132B26L
    const val DARK_DISABLED: Long = 0xFF2A3937L
    const val DARK_DISABLED_INK: Long = 0xFF9AAEA5L
    const val DARK_WELL: Long = 0xFF182A29L
    const val DARK_WELL_INK: Long = 0xFFF4F7F1L
    const val DARK_WELL_MUTED: Long = 0xFFBDD0C7L
    const val DARK_WELL_LINK: Long = 0xFFA2EED2L
    const val DARK_SELECT: Long = 0xFF31564CL
    const val DARK_POSITIVE_BG: Long = 0xFF224138L
    const val DARK_POSITIVE_INK: Long = 0xFFB8F0D1L
    const val DARK_WARN_BG: Long = 0xFF493C25L
    const val DARK_WARN_INK: Long = 0xFFFFE0A0L
    const val DARK_ERROR_BG: Long = 0xFF4B2C2CL
    const val DARK_ERROR_INK: Long = 0xFFFFD0CDL
    const val DARK_INFO_BG: Long = 0xFF263C40L
    const val DARK_INFO_INK: Long = 0xFFC1E6EDL

    const val OPAQUE_ALPHA_MASK: Long = 0xFF000000L

    fun relativeLuminance(argb: Long): Double {
        fun linearChannel(shift: Int): Double {
            val srgb = ((argb shr shift) and 0xFFL) / 255.0
            return if (srgb <= 0.04045) srgb / 12.92 else ((srgb + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * linearChannel(16) + 0.7152 * linearChannel(8) + 0.0722 * linearChannel(0)
    }

    fun contrastRatio(foreground: Long, background: Long): Double {
        val l1 = relativeLuminance(foreground)
        val l2 = relativeLuminance(background)
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }
}

@Immutable
data class InstrumentColors(
    val isDark: Boolean,
    val canvas: Color,
    val panel: Color,
    val ink: Color,
    val secondary: Color,
    val line: Color,
    val focus: Color,
    val key: Color,
    val keyPressed: Color,
    val op: Color,
    val opPressed: Color,
    val action: Color,
    val actionPressed: Color,
    val onAction: Color,
    val disabled: Color,
    val disabledInk: Color,
    val well: Color,
    val wellInk: Color,
    val wellMuted: Color,
    val wellLink: Color,
    val select: Color,
    val positiveBg: Color,
    val positiveInk: Color,
    val warnBg: Color,
    val warnInk: Color,
    val errorBg: Color,
    val errorInk: Color,
    val infoBg: Color,
    val infoInk: Color,
)

fun lightInstrumentColors(): InstrumentColors = InstrumentColors(
    isDark = false,
    canvas = Color(InstrumentPalette.LIGHT_CANVAS),
    panel = Color(InstrumentPalette.LIGHT_PANEL),
    ink = Color(InstrumentPalette.LIGHT_INK),
    secondary = Color(InstrumentPalette.LIGHT_SECONDARY),
    line = Color(InstrumentPalette.LIGHT_LINE),
    focus = Color(InstrumentPalette.LIGHT_FOCUS),
    key = Color(InstrumentPalette.LIGHT_KEY),
    keyPressed = Color(InstrumentPalette.LIGHT_KEY_PRESSED),
    op = Color(InstrumentPalette.LIGHT_OP),
    opPressed = Color(InstrumentPalette.LIGHT_OP_PRESSED),
    action = Color(InstrumentPalette.LIGHT_ACTION),
    actionPressed = Color(InstrumentPalette.LIGHT_ACTION_PRESSED),
    onAction = Color(InstrumentPalette.LIGHT_ON_ACTION),
    disabled = Color(InstrumentPalette.LIGHT_DISABLED),
    disabledInk = Color(InstrumentPalette.LIGHT_DISABLED_INK),
    well = Color(InstrumentPalette.LIGHT_WELL),
    wellInk = Color(InstrumentPalette.LIGHT_WELL_INK),
    wellMuted = Color(InstrumentPalette.LIGHT_WELL_MUTED),
    wellLink = Color(InstrumentPalette.LIGHT_WELL_LINK),
    select = Color(InstrumentPalette.LIGHT_SELECT),
    positiveBg = Color(InstrumentPalette.LIGHT_POSITIVE_BG),
    positiveInk = Color(InstrumentPalette.LIGHT_POSITIVE_INK),
    warnBg = Color(InstrumentPalette.LIGHT_WARN_BG),
    warnInk = Color(InstrumentPalette.LIGHT_WARN_INK),
    errorBg = Color(InstrumentPalette.LIGHT_ERROR_BG),
    errorInk = Color(InstrumentPalette.LIGHT_ERROR_INK),
    infoBg = Color(InstrumentPalette.LIGHT_INFO_BG),
    infoInk = Color(InstrumentPalette.LIGHT_INFO_INK),
)

fun darkInstrumentColors(): InstrumentColors = InstrumentColors(
    isDark = true,
    canvas = Color(InstrumentPalette.DARK_CANVAS),
    panel = Color(InstrumentPalette.DARK_PANEL),
    ink = Color(InstrumentPalette.DARK_INK),
    secondary = Color(InstrumentPalette.DARK_SECONDARY),
    line = Color(InstrumentPalette.DARK_LINE),
    focus = Color(InstrumentPalette.DARK_FOCUS),
    key = Color(InstrumentPalette.DARK_KEY),
    keyPressed = Color(InstrumentPalette.DARK_KEY_PRESSED),
    op = Color(InstrumentPalette.DARK_OP),
    opPressed = Color(InstrumentPalette.DARK_OP_PRESSED),
    action = Color(InstrumentPalette.DARK_ACTION),
    actionPressed = Color(InstrumentPalette.DARK_ACTION_PRESSED),
    onAction = Color(InstrumentPalette.DARK_ON_ACTION),
    disabled = Color(InstrumentPalette.DARK_DISABLED),
    disabledInk = Color(InstrumentPalette.DARK_DISABLED_INK),
    well = Color(InstrumentPalette.DARK_WELL),
    wellInk = Color(InstrumentPalette.DARK_WELL_INK),
    wellMuted = Color(InstrumentPalette.DARK_WELL_MUTED),
    wellLink = Color(InstrumentPalette.DARK_WELL_LINK),
    select = Color(InstrumentPalette.DARK_SELECT),
    positiveBg = Color(InstrumentPalette.DARK_POSITIVE_BG),
    positiveInk = Color(InstrumentPalette.DARK_POSITIVE_INK),
    warnBg = Color(InstrumentPalette.DARK_WARN_BG),
    warnInk = Color(InstrumentPalette.DARK_WARN_INK),
    errorBg = Color(InstrumentPalette.DARK_ERROR_BG),
    errorInk = Color(InstrumentPalette.DARK_ERROR_INK),
    infoBg = Color(InstrumentPalette.DARK_INFO_BG),
    infoInk = Color(InstrumentPalette.DARK_INFO_INK),
)

@Immutable
data class InstrumentTypography(
    val appTitle: TextStyle,
    val sectionLabel: TextStyle,
    val expression: TextStyle,
    val exactResultCompact: TextStyle,
    val exactResultExpanded: TextStyle,
    val stackedFraction: TextStyle,
    val longResultReader: TextStyle,
    val keyGlyph: TextStyle,
    val primaryAction: TextStyle,
    val controlLabel: TextStyle,
    val diagnosticProse: TextStyle,
    val helper: TextStyle,
)

fun defaultInstrumentTypography(): InstrumentTypography = InstrumentTypography(
    appTitle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 30.sp,
    ),
    sectionLabel = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    expression = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 26.sp,
        lineHeight = 36.sp,
        fontFeatureSettings = "tnum",
    ),
    exactResultCompact = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
        fontSize = 44.sp,
        lineHeight = 52.sp,
        fontFeatureSettings = "tnum",
    ),
    exactResultExpanded = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
        fontSize = 52.sp,
        lineHeight = 62.sp,
        fontFeatureSettings = "tnum",
    ),
    stackedFraction = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        fontFeatureSettings = "tnum",
    ),
    longResultReader = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 22.sp,
        lineHeight = 32.sp,
        fontFeatureSettings = "tnum",
    ),
    keyGlyph = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        fontFeatureSettings = "tnum",
    ),
    primaryAction = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    controlLabel = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    diagnosticProse = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    helper = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
)

/**
 * Spacing, shape, touch-target, focus-ring, and motion timings for Instrument.
 * All metrics are concrete dp/ms values so JVM contract tests can verify them.
 */
object InstrumentMetrics {
    val space4: Dp = 4.dp
    val space8: Dp = 8.dp
    val space12: Dp = 12.dp
    val space16: Dp = 16.dp
    val space24: Dp = 24.dp
    val space32: Dp = 32.dp
    val space48: Dp = 48.dp

    val keypadGutter: Dp = 8.dp
    val blockGap: Dp = 12.dp
    val compactMargin: Dp = 16.dp
    val narrowCompactMargin: Dp = 12.dp
    val wideMargin: Dp = 24.dp
    val resultPadding: Dp = 16.dp

    val keyRadius: Dp = 12.dp
    val editorRadius: Dp = 16.dp
    val resultRadius: Dp = 20.dp
    val actionRadius: Dp = 14.dp
    val statusRadius: Dp = 16.dp

    val borderWidth: Dp = 1.dp
    val fractionBarHeight: Dp = 2.dp
    val focusRingGap: Dp = 1.dp
    val focusRingWidth: Dp = 2.dp
    val focusRingInset: Dp = 3.dp

    val minTouchTarget: Dp = 48.dp
    val nominalKeyHeight: Dp = 56.dp
    val backspaceIconWidth: Dp = 26.dp
    val compactKeyVerticalPadding: Dp = 6.dp
    val defaultKeyVerticalPadding: Dp = 8.dp
    val primaryActionHeight: Dp = 56.dp
    val editorMinHeight: Dp = 52.dp
    val populatedResultMinHeight: Dp = 132.dp

    val compactMaxColumnWidth: Dp = 560.dp
    val expandedMaxContentWidth: Dp = 1120.dp

    const val PRESS_SETTLE_MS: Int = 80
    const val DETAIL_FADE_MS: Int = 120

    fun pressDurationMillis(reducedMotion: Boolean): Int =
        if (reducedMotion) 0 else PRESS_SETTLE_MS

    fun revealDurationMillis(reducedMotion: Boolean): Int =
        if (reducedMotion) 0 else DETAIL_FADE_MS
}
