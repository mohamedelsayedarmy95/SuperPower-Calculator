package com.superpowercalculator.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

enum class InstrumentKeyTone {
    DigitOrEdit,
    Operator,
}

enum class InstrumentStatusTone {
    Positive,
    Warning,
    Error,
    Info,
}

/**
 * Outlined calculator keypad control with explicit pressed, focus-ring, and
 * minimum 48 dp touch-target invariants. No math or business logic lives here.
 */
@Composable
fun InstrumentKeyButton(
    contentDescription: String,
    tone: InstrumentKeyTone,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    compactShort: Boolean = false,
    glyphText: String? = null,
    glyphContent: (@Composable (Color) -> Unit)? = null,
) {
    val colors = InstrumentTheme.colors
    val typography = InstrumentTheme.typography
    val reducedMotion = InstrumentTheme.reducedMotion
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()

    val targetBackground = when {
        !enabled -> colors.disabled
        tone == InstrumentKeyTone.Operator && isPressed -> colors.opPressed
        tone == InstrumentKeyTone.Operator -> colors.op
        isPressed -> colors.keyPressed
        else -> colors.key
    }
    val containerColor by animateColorAsState(
        targetValue = targetBackground,
        animationSpec = tween(durationMillis = InstrumentMetrics.pressDurationMillis(reducedMotion)),
        label = "instrumentKeyColor",
    )
    val labelColor = if (enabled) colors.ink else colors.disabledInk
    val shape = RoundedCornerShape(InstrumentMetrics.keyRadius)
    val verticalPadding = if (compactShort) {
        InstrumentMetrics.compactKeyVerticalPadding
    } else {
        InstrumentMetrics.defaultKeyVerticalPadding
    }
    val minHeight = if (compactShort) {
        InstrumentMetrics.minTouchTarget
    } else {
        InstrumentMetrics.nominalKeyHeight
    }

    val focusOuterShape = RoundedCornerShape(InstrumentMetrics.keyRadius + InstrumentMetrics.focusRingInset)

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = InstrumentMetrics.minTouchTarget, minHeight = minHeight)
            .focusable(enabled = enabled, interactionSource = interactionSource)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {
                this.contentDescription = contentDescription
            }
            .then(
                if (isFocused) {
                    Modifier
                        .border(
                            width = InstrumentMetrics.focusRingWidth,
                            color = colors.focus,
                            shape = focusOuterShape,
                        )
                        .padding(InstrumentMetrics.focusRingInset)
                } else {
                    Modifier
                },
            )
            .clip(shape)
            .background(containerColor)
            .border(
                width = InstrumentMetrics.borderWidth,
                color = colors.line,
                shape = shape,
            )
            .padding(horizontal = InstrumentMetrics.space8, vertical = verticalPadding),
        contentAlignment = Alignment.Center,
    ) {
        if (glyphContent != null) {
            glyphContent(labelColor)
        } else if (glyphText != null) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = glyphText,
                    style = typography.keyGlyph,
                    color = labelColor,
                    textAlign = TextAlign.Center,
                    softWrap = false,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * Primary action button (Calculate or Cancel) with clear disabled state and
 * high-contrast focus indicator.
 */
@Composable
fun InstrumentPrimaryActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentDescription: String? = null,
) {
    val colors = InstrumentTheme.colors
    val typography = InstrumentTheme.typography
    val reducedMotion = InstrumentTheme.reducedMotion
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()

    val targetBackground = when {
        !enabled -> colors.disabled
        isPressed -> colors.actionPressed
        else -> colors.action
    }
    val containerColor by animateColorAsState(
        targetValue = targetBackground,
        animationSpec = tween(durationMillis = InstrumentMetrics.pressDurationMillis(reducedMotion)),
        label = "instrumentActionColor",
    )
    val foregroundColor = if (enabled) colors.onAction else colors.disabledInk
    val shape = RoundedCornerShape(InstrumentMetrics.actionRadius)
    val focusOuterShape = RoundedCornerShape(InstrumentMetrics.actionRadius + InstrumentMetrics.focusRingInset)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minWidth = InstrumentMetrics.minTouchTarget, minHeight = InstrumentMetrics.primaryActionHeight)
            .then(
                if (isFocused) {
                    Modifier
                        .border(
                            width = InstrumentMetrics.focusRingWidth,
                            color = colors.focus,
                            shape = focusOuterShape,
                        )
                        .padding(InstrumentMetrics.focusRingInset)
                } else {
                    Modifier
                },
            )
            .clip(shape)
            .background(containerColor)
            .focusable(enabled = enabled, interactionSource = interactionSource)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {
                if (contentDescription != null) {
                    this.contentDescription = contentDescription
                }
            }
            .padding(horizontal = InstrumentMetrics.space16, vertical = InstrumentMetrics.space12),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = typography.primaryAction,
            color = foregroundColor,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Accessible text action with guaranteed >=48 dp touch target, explicit focus ring,
 * and wrapping label support so scaled typography never clips.
 */
@Composable
fun InstrumentTextAction(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onDarkWell: Boolean = false,
    contentDescription: String? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = InstrumentMetrics.space12, vertical = InstrumentMetrics.space12),
) {
    val colors = InstrumentTheme.colors
    val typography = InstrumentTheme.typography
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()

    val accent = if (onDarkWell) colors.wellLink else colors.focus
    val foreground = when {
        !enabled && onDarkWell -> colors.wellMuted
        !enabled -> colors.disabledInk
        else -> accent
    }
    val pressedContainer = when {
        !isPressed || !enabled -> Color.Transparent
        onDarkWell -> colors.select.copy(alpha = 0.25f)
        else -> colors.keyPressed
    }
    val shape = RoundedCornerShape(InstrumentMetrics.space8)

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = InstrumentMetrics.minTouchTarget, minHeight = InstrumentMetrics.minTouchTarget)
            .then(
                if (isFocused) {
                    Modifier.border(
                        width = InstrumentMetrics.focusRingWidth,
                        color = accent,
                        shape = shape,
                    )
                } else {
                    Modifier
                },
            )
            .clip(shape)
            .background(pressedContainer)
            .focusable(enabled = enabled, interactionSource = interactionSource)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {
                if (contentDescription != null) {
                    this.contentDescription = contentDescription
                }
            }
            .padding(contentPadding),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = label,
            style = typography.controlLabel,
            color = foreground,
        )
    }
}

/**
 * Outlined neutral surface container (0 dp elevation, 1 dp line border).
 */
@Composable
fun InstrumentSurfaceCard(
    modifier: Modifier = Modifier,
    radius: Dp = InstrumentMetrics.editorRadius,
    borderColor: Color = InstrumentTheme.colors.line,
    backgroundColor: Color = InstrumentTheme.colors.panel,
    contentPadding: PaddingValues = PaddingValues(InstrumentMetrics.space16),
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(radius)
    Column(
        modifier = modifier
            .clip(shape)
            .background(backgroundColor)
            .border(width = InstrumentMetrics.borderWidth, color = borderColor, shape = shape)
            .padding(contentPadding),
        content = content,
    )
}

/**
 * Signature Instrument result well: deep ink-green readout surface (0 dp elevation).
 */
@Composable
fun InstrumentResultWell(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = InstrumentTheme.colors
    val shape = RoundedCornerShape(InstrumentMetrics.resultRadius)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = InstrumentMetrics.populatedResultMinHeight)
            .clip(shape)
            .background(colors.well)
            .padding(InstrumentMetrics.resultPadding),
        content = content,
    )
}

/**
 * Semantic status panel pairing its own foreground/background tokens with a distinct
 * geometric indicator so state is never conveyed by color alone.
 */
@Composable
fun InstrumentStatusCard(
    tone: InstrumentStatusTone,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actions: (@Composable () -> Unit)? = null,
) {
    val colors = InstrumentTheme.colors
    val typography = InstrumentTheme.typography
    val (bg, fg) = when (tone) {
        InstrumentStatusTone.Positive -> colors.positiveBg to colors.positiveInk
        InstrumentStatusTone.Warning -> colors.warnBg to colors.warnInk
        InstrumentStatusTone.Error -> colors.errorBg to colors.errorInk
        InstrumentStatusTone.Info -> colors.infoBg to colors.infoInk
    }
    val shape = RoundedCornerShape(InstrumentMetrics.statusRadius)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bg)
            .border(width = InstrumentMetrics.borderWidth, color = fg, shape = shape)
            .padding(InstrumentMetrics.space16),
        verticalArrangement = Arrangement.spacedBy(InstrumentMetrics.space8),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(InstrumentMetrics.space8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StatusGlyph(tone = tone, color = fg)
            Text(
                text = title,
                style = typography.primaryAction,
                color = fg,
            )
        }
        Text(
            text = body,
            style = typography.diagnosticProse,
            color = fg,
        )
        if (actions != null) {
            actions()
        }
    }
}

@Composable
private fun StatusGlyph(
    tone: InstrumentStatusTone,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(18.dp)) {
        val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val w = size.width
        val h = size.height
        when (tone) {
            InstrumentStatusTone.Positive -> {
                drawCircle(color = color, radius = w * 0.45f, style = stroke)
                val path = Path().apply {
                    moveTo(w * 0.28f, h * 0.52f)
                    lineTo(w * 0.44f, h * 0.68f)
                    lineTo(w * 0.74f, h * 0.34f)
                }
                drawPath(path, color = color, style = stroke)
            }
            InstrumentStatusTone.Warning -> {
                val tri = Path().apply {
                    moveTo(w * 0.5f, h * 0.12f)
                    lineTo(w * 0.9f, h * 0.86f)
                    lineTo(w * 0.1f, h * 0.86f)
                    close()
                }
                drawPath(tri, color = color, style = stroke)
                drawLine(color, Offset(w * 0.5f, h * 0.38f), Offset(w * 0.5f, h * 0.62f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawCircle(color, radius = 1.2.dp.toPx(), center = Offset(w * 0.5f, h * 0.75f))
            }
            InstrumentStatusTone.Error -> {
                drawCircle(color = color, radius = w * 0.45f, style = stroke)
                drawLine(color, Offset(w * 0.34f, h * 0.34f), Offset(w * 0.66f, h * 0.66f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.66f, h * 0.34f), Offset(w * 0.34f, h * 0.66f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }
            InstrumentStatusTone.Info -> {
                drawCircle(color = color, radius = w * 0.45f, style = stroke)
                drawCircle(color, radius = 1.2.dp.toPx(), center = Offset(w * 0.5f, h * 0.31f))
                drawLine(color, Offset(w * 0.5f, h * 0.46f), Offset(w * 0.5f, h * 0.72f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }
        }
    }
}

/**
 * Vector backspace glyph matching the Instrument concept (no extra icon dependency).
 */
@Composable
fun BackspaceIcon(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(width = InstrumentMetrics.backspaceIconWidth, height = 20.dp)) {
        val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val w = size.width
        val h = size.height
        val outline = Path().apply {
            moveTo(w * 0.08f, h * 0.5f)
            lineTo(w * 0.36f, h * 0.14f)
            lineTo(w * 0.92f, h * 0.14f)
            lineTo(w * 0.92f, h * 0.86f)
            lineTo(w * 0.36f, h * 0.86f)
            close()
        }
        drawPath(outline, color = color, style = stroke)
        drawLine(
            color = color,
            start = Offset(w * 0.50f, h * 0.34f),
            end = Offset(w * 0.74f, h * 0.66f),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = Offset(w * 0.74f, h * 0.34f),
            end = Offset(w * 0.50f, h * 0.66f),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round,
        )
    }
}
