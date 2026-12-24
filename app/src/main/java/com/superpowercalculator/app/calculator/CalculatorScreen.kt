package com.superpowercalculator.app.calculator

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.superpowercalculator.app.R
import com.superpowercalculator.designsystem.BackspaceIcon
import com.superpowercalculator.designsystem.InstrumentKeyButton
import com.superpowercalculator.designsystem.InstrumentKeyTone
import com.superpowercalculator.designsystem.InstrumentMetrics
import com.superpowercalculator.designsystem.InstrumentPrimaryActionButton
import com.superpowercalculator.designsystem.InstrumentResultWell
import com.superpowercalculator.designsystem.InstrumentStatusCard
import com.superpowercalculator.designsystem.InstrumentStatusTone
import com.superpowercalculator.designsystem.InstrumentSurfaceCard
import com.superpowercalculator.designsystem.InstrumentTextAction
import com.superpowercalculator.designsystem.InstrumentTheme
import com.superpowercalculator.math.contracts.BindingSlot
import com.superpowercalculator.math.contracts.ExactRepresentation
import com.superpowercalculator.math.contracts.ExactRequestProfile
import com.superpowercalculator.math.contracts.VerificationScope

private enum class WorkspaceLayoutClass {
    COMPACT_PORTRAIT,
    SHORT_LANDSCAPE,
    MEDIUM,
    EXPANDED,
}

private enum class OverlayOpener {
    EDITOR,
    INPUT_RULES,
    HISTORY,
    CHECK_DETAILS,
    FULL_RESULT_READER,
    LIMIT_DETAILS,
    VARIABLES,
}

/** The memory and variable callbacks, grouped because every layout passes them on unchanged. */
internal class LiveValueActions(
    val onMemoryStore: (VisibleResultContext) -> Unit,
    val onMemoryAdd: (VisibleResultContext) -> Unit,
    val onMemorySubtract: (VisibleResultContext) -> Unit,
    val onMemoryClear: () -> Unit,
    val onVariableRecall: (BindingSlot) -> Unit,
    val onVariableStore: (BindingSlot, VisibleResultContext) -> Unit,
    val onVariableClear: (BindingSlot) -> Unit,
)

/**
 * Top-level Instrument calculator route hosting the primary calculator workspace
 * and app-local contextual views (Input rules, Check details, Full result reader,
 * Limit details, Variables).
 */
@Composable
internal fun CalculatorRoute(
    state: CalculationUiState,
    onKeypadPress: (KeypadKey) -> Unit,
    liveValueActions: LiveValueActions,
    onUseLiveValues: () -> Unit,
    onExternalTextChange: (EditorInput) -> Unit,
    onClear: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onCalculate: () -> Unit,
    onCancel: () -> Unit,
    onRequestRepresentation: (ExactRepresentation) -> Unit,
    onRequireCheck: () -> Unit,
    onCalculateWithOptionalCheck: () -> Unit,
    onRetry: () -> Unit,
    onCopyResult: (RequestIdentity) -> Unit,
    onRecallHistory: (Long, HistoryReuse) -> Boolean,
    onClearHistory: () -> Unit,
    historyPersistence: HistoryPersistenceUi,
    onHistoryPersistenceAction: (HistoryPersistenceAction, HistoryPersistenceUi) -> Unit,
    onRecallSavedHistory: (java.util.UUID, HistoryPersistenceUi, HistoryReuse) -> Boolean,
    onOpenOverlay: (ContextualView) -> Unit,
    onCloseOverlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = InstrumentTheme.colors
    val editorFocusRequester = remember { FocusRequester() }
    val rulesOpenerFocusRequester = remember { FocusRequester() }
    val historyOpenerFocusRequester = remember { FocusRequester() }
    val checkDetailsOpenerFocusRequester = remember { FocusRequester() }
    val readerOpenerFocusRequester = remember { FocusRequester() }
    val limitDetailsOpenerFocusRequester = remember { FocusRequester() }
    val variablesOpenerFocusRequester = remember { FocusRequester() }
    var lastOpener by remember { mutableStateOf(OverlayOpener.EDITOR) }
    var previousOverlay by remember { mutableStateOf(ContextualView.NONE) }

    LaunchedEffect(state.activeOverlay) {
        if (previousOverlay != ContextualView.NONE && state.activeOverlay == ContextualView.NONE) {
            val targetRequester = when (lastOpener) {
                OverlayOpener.INPUT_RULES -> rulesOpenerFocusRequester
                OverlayOpener.HISTORY -> historyOpenerFocusRequester
                OverlayOpener.CHECK_DETAILS -> if (state.outcome is CalculationOutcome.Exact) {
                    checkDetailsOpenerFocusRequester
                } else {
                    editorFocusRequester
                }
                OverlayOpener.FULL_RESULT_READER -> if (state.outcome is CalculationOutcome.Exact) {
                    readerOpenerFocusRequester
                } else {
                    editorFocusRequester
                }
                OverlayOpener.LIMIT_DETAILS -> if ((state.outcome as? CalculationOutcome.Failure)?.failure?.limitDetail != null) {
                    limitDetailsOpenerFocusRequester
                } else {
                    editorFocusRequester
                }
                OverlayOpener.VARIABLES -> variablesOpenerFocusRequester
                OverlayOpener.EDITOR -> editorFocusRequester
            }
            runCatching { targetRequester.requestFocus() }
        }
        previousOverlay = state.activeOverlay
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = colors.canvas,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding(),
        ) {
            when (state.activeOverlay) {
                ContextualView.NONE -> CalculatorWorkspace(
                    state = state,
                    storage = historyPersistence,
                    editorFocusRequester = editorFocusRequester,
                    rulesOpenerFocusRequester = rulesOpenerFocusRequester,
                    historyOpenerFocusRequester = historyOpenerFocusRequester,
                    checkDetailsOpenerFocusRequester = checkDetailsOpenerFocusRequester,
                    readerOpenerFocusRequester = readerOpenerFocusRequester,
                    limitDetailsOpenerFocusRequester = limitDetailsOpenerFocusRequester,
                    variablesOpenerFocusRequester = variablesOpenerFocusRequester,
                    onKeypadPress = onKeypadPress,
                    liveValueActions = liveValueActions,
                    onUseLiveValues = onUseLiveValues,
                    onExternalTextChange = onExternalTextChange,
                    onClear = onClear,
                    onUndo = onUndo,
                    onRedo = onRedo,
                    onCalculate = onCalculate,
                    onCancel = onCancel,
                    onRequestRepresentation = onRequestRepresentation,
                    onRequireCheck = onRequireCheck,
                    onCalculateWithOptionalCheck = onCalculateWithOptionalCheck,
                    onRetry = onRetry,
                    onCopyResult = onCopyResult,
                    onOpenOverlay = { overlay, opener ->
                        lastOpener = opener
                        onOpenOverlay(overlay)
                    },
                )

                ContextualView.INPUT_RULES -> InputRulesView(
                    onBack = onCloseOverlay,
                )

                ContextualView.HISTORY -> SessionHistoryView(
                    entries = state.historyEntries,
                    hasPendingCalculation = state.isRunning,
                    onRecall = { id, reuse ->
                        if (onRecallHistory(id, reuse)) {
                            lastOpener = OverlayOpener.EDITOR
                        }
                    },
                    onClear = onClearHistory,
                    storage = historyPersistence,
                    onStorageAction = onHistoryPersistenceAction,
                    onRecallSaved = { id, expected, reuse ->
                        if (onRecallSavedHistory(id, expected, reuse)) lastOpener = OverlayOpener.EDITOR
                    },
                    onBack = onCloseOverlay,
                )

                ContextualView.CHECK_DETAILS -> {
                    val exact = (state.outcome as? CalculationOutcome.Exact)?.result
                    if (exact != null) {
                        CheckDetailsView(
                            summary = exact.display.checkSummary,
                            restsOnSavedPremise = exact.restsOnSavedPremise,
                            capturedValues = state.capturedValues,
                            canRequireCheck = state.recoveryAvailable,
                            onRequireCheck = {
                                onCloseOverlay()
                                onRequireCheck()
                            },
                            onBack = onCloseOverlay,
                        )
                    } else {
                        LaunchedEffect(Unit) { onCloseOverlay() }
                    }
                }

                ContextualView.FULL_RESULT_READER -> {
                    val exact = (state.outcome as? CalculationOutcome.Exact)?.result
                    if (exact != null) {
                        FullResultReaderView(
                            accepted = exact,
                            clipboardFeedback = state.clipboardFeedback,
                            onCopy = { onCopyResult(exact.identity) },
                            onBack = onCloseOverlay,
                        )
                    } else {
                        LaunchedEffect(Unit) { onCloseOverlay() }
                    }
                }

                ContextualView.LIMIT_DETAILS -> {
                    val detail = (state.outcome as? CalculationOutcome.Failure)?.failure?.limitDetail
                    if (detail != null) {
                        LimitDetailsView(
                            detail = detail,
                            onBack = onCloseOverlay,
                        )
                    } else {
                        LaunchedEffect(Unit) { onCloseOverlay() }
                    }
                }

                ContextualView.VARIABLES -> VariablesView(
                    state = state,
                    storage = historyPersistence,
                    actions = liveValueActions,
                    onRecall = { slot ->
                        // An accepted recall edits the expression and closes this view.
                        lastOpener = OverlayOpener.EDITOR
                        liveValueActions.onVariableRecall(slot)
                    },
                    onBack = onCloseOverlay,
                )
            }
            LiveStatusAnnouncer(state, Modifier.align(Alignment.BottomEnd))
        }
    }
}

@Composable
private fun LiveStatusAnnouncer(state: CalculationUiState, modifier: Modifier) {
    val announcement = state.announcement ?: return
    val memoryNotice = state.memoryNotice?.takeIf { it.id == announcement.id }
    val text = if (memoryNotice != null) memoryNoticeText(memoryNotice) else when (announcement.kind) {
        AnnouncementKind.EXACT_CHECKED -> stringResource(R.string.announce_exact_checked)
        AnnouncementKind.EXACT_UNCHECKED -> stringResource(R.string.announce_exact_unchecked)
        AnnouncementKind.EXACT_CHECKED_WITH_BINDINGS -> stringResource(R.string.announce_bound_checked)
        AnnouncementKind.EXACT_UNCHECKED_WITH_BINDINGS -> stringResource(R.string.announce_bound_unchecked)
        AnnouncementKind.FAILURE -> announcement.messageKey?.let {
            stringResource(CalculatorUiText.messageRes(it))
        } ?: stringResource(R.string.diag_internal_error)
        AnnouncementKind.CANCELLED -> stringResource(R.string.calc_cancelled_title)
        AnnouncementKind.BUSY -> stringResource(R.string.calc_busy_title)
        AnnouncementKind.COPIED -> stringResource(R.string.calc_result_copied)
        AnnouncementKind.COPY_FAILED -> stringResource(R.string.calc_copy_failed)
        AnnouncementKind.EDITOR_REJECTED -> when (announcement.editRejectionReason) {
            EditRejectionReason.EXCEEDS_INPUT_LIMIT ->
                pluralStringResource(
                    R.plurals.calc_editor_limit_length,
                    ExpressionEdit.MAX_INPUT_UTF16_UNITS,
                    ExpressionEdit.MAX_INPUT_UTF16_UNITS,
                )
            EditRejectionReason.DISALLOWED_CONTROL_OR_BIDI, null ->
                stringResource(R.string.calc_editor_limit_bidi)
        }
        // Published only together with the notice handled above.
        AnnouncementKind.MEMORY_STORED,
        AnnouncementKind.MEMORY_UPDATED,
        AnnouncementKind.MEMORY_CLEARED,
        AnnouncementKind.VARIABLE_STORED,
        AnnouncementKind.VARIABLE_CLEARED,
        AnnouncementKind.MEMORY_FAILED,
        -> return
    }
    key(announcement.id) {
        Box(
            modifier = modifier.width(1.dp).height(1.dp).semantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = text
            },
        )
    }
}

/** Shared by the visible notice and the screen-reader announcement, so both say the same thing. */
@Composable
private fun memoryNoticeText(notice: MemoryNotice): String {
    val status = stringResource(
        CalculatorUiText.memoryStatusRes(notice.status),
        CalculatorUiText.isolateLtrForDisplay(notice.slot.spelling),
    )
    val reason = notice.messageKey?.let { stringResource(CalculatorUiText.memoryFailureRes(it)) }
    return if (reason == null) status else "$status $reason"
}

@Composable
private fun CalculatorWorkspace(
    state: CalculationUiState,
    storage: HistoryPersistenceUi,
    editorFocusRequester: FocusRequester,
    rulesOpenerFocusRequester: FocusRequester,
    historyOpenerFocusRequester: FocusRequester,
    checkDetailsOpenerFocusRequester: FocusRequester,
    readerOpenerFocusRequester: FocusRequester,
    limitDetailsOpenerFocusRequester: FocusRequester,
    variablesOpenerFocusRequester: FocusRequester,
    onKeypadPress: (KeypadKey) -> Unit,
    liveValueActions: LiveValueActions,
    onUseLiveValues: () -> Unit,
    onExternalTextChange: (EditorInput) -> Unit,
    onClear: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onCalculate: () -> Unit,
    onCancel: () -> Unit,
    onRequestRepresentation: (ExactRepresentation) -> Unit,
    onRequireCheck: () -> Unit,
    onCalculateWithOptionalCheck: () -> Unit,
    onRetry: () -> Unit,
    onCopyResult: (RequestIdentity) -> Unit,
    onOpenOverlay: (ContextualView, OverlayOpener) -> Unit,
) {
    val fontScale = LocalDensity.current.fontScale

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val usableWidth = maxWidth
        val usableHeight = maxHeight

        val layoutClass = when {
            usableHeight < 480.dp && usableWidth >= 540.dp -> WorkspaceLayoutClass.SHORT_LANDSCAPE
            usableWidth >= 840.dp && usableHeight >= 480.dp -> WorkspaceLayoutClass.EXPANDED
            usableWidth >= 600.dp && usableHeight >= 480.dp -> WorkspaceLayoutClass.MEDIUM
            else -> WorkspaceLayoutClass.COMPACT_PORTRAIT
        }

        val horizontalMargin = when (layoutClass) {
            WorkspaceLayoutClass.COMPACT_PORTRAIT ->
                if (usableWidth < 360.dp) InstrumentMetrics.narrowCompactMargin else InstrumentMetrics.compactMargin
            WorkspaceLayoutClass.SHORT_LANDSCAPE -> InstrumentMetrics.compactMargin
            WorkspaceLayoutClass.MEDIUM, WorkspaceLayoutClass.EXPANDED -> InstrumentMetrics.wideMargin
        }

        val isMediumOrUp = layoutClass == WorkspaceLayoutClass.MEDIUM || layoutClass == WorkspaceLayoutClass.EXPANDED
        val isShortLandscape = layoutClass == WorkspaceLayoutClass.SHORT_LANDSCAPE

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = horizontalMargin, vertical = InstrumentMetrics.space12),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val contentWidthCap = when (layoutClass) {
                WorkspaceLayoutClass.COMPACT_PORTRAIT -> InstrumentMetrics.compactMaxColumnWidth
                WorkspaceLayoutClass.EXPANDED -> InstrumentMetrics.expandedMaxContentWidth
                else -> usableWidth
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = contentWidthCap),
                verticalArrangement = Arrangement.spacedBy(InstrumentMetrics.blockGap),
            ) {
                WorkspaceHeader(
                    stackVertically = fontScale >= 1.5f || usableWidth < 340.dp,
                    rulesOpenerFocusRequester = rulesOpenerFocusRequester,
                    onOpenRules = { onOpenOverlay(ContextualView.INPUT_RULES, OverlayOpener.INPUT_RULES) },
                )
                InstrumentTextAction(
                    label = stringResource(if (storage.operationFailed) R.string.calc_history_issue else R.string.calc_history_title),
                    onClick = { onOpenOverlay(ContextualView.HISTORY, OverlayOpener.HISTORY) },
                    modifier = Modifier.focusRequester(historyOpenerFocusRequester),
                )

                val remainingWidth = (usableWidth - horizontalMargin * 2).coerceAtMost(contentWidthCap)
                val canFitTwoPanes = when (layoutClass) {
                    WorkspaceLayoutClass.SHORT_LANDSCAPE -> remainingWidth >= 480.dp
                    WorkspaceLayoutClass.MEDIUM -> remainingWidth >= 500.dp
                    WorkspaceLayoutClass.EXPANDED -> remainingWidth >= 712.dp
                    WorkspaceLayoutClass.COMPACT_PORTRAIT -> false
                }

                if (canFitTwoPanes) {
                    val paneGap = if (layoutClass == WorkspaceLayoutClass.EXPANDED) {
                        InstrumentMetrics.space32
                    } else {
                        InstrumentMetrics.space16
                    }
                    val keypadPaneWidth: Dp = when (layoutClass) {
                        WorkspaceLayoutClass.SHORT_LANDSCAPE ->
                            ((remainingWidth - paneGap) * 0.48f).coerceIn(224.dp, 344.dp)
                        WorkspaceLayoutClass.MEDIUM ->
                            ((remainingWidth - paneGap) * 0.48f).coerceAtLeast(224.dp)
                        WorkspaceLayoutClass.EXPANDED ->
                            ((remainingWidth - paneGap) * 0.38f).coerceIn(320.dp, 400.dp)
                        WorkspaceLayoutClass.COMPACT_PORTRAIT -> remainingWidth
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(paneGap),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(InstrumentMetrics.blockGap),
                        ) {
                            ReadoutPane(
                                state = state,
                                isMediumOrUp = isMediumOrUp,
                                stackActions = fontScale >= 1.5f || (remainingWidth - keypadPaneWidth - paneGap) < 320.dp,
                                editorFocusRequester = editorFocusRequester,
                                checkDetailsOpenerFocusRequester = checkDetailsOpenerFocusRequester,
                                readerOpenerFocusRequester = readerOpenerFocusRequester,
                                limitDetailsOpenerFocusRequester = limitDetailsOpenerFocusRequester,
                                onExternalTextChange = onExternalTextChange,
                                onClear = onClear,
                                onUndo = onUndo,
                                onRedo = onRedo,
                                onCalculate = onCalculate,
                                onRequestRepresentation = onRequestRepresentation,
                                onRequireCheck = onRequireCheck,
                                onCalculateWithOptionalCheck = onCalculateWithOptionalCheck,
                                onRetry = onRetry,
                                onCopyResult = onCopyResult,
                                onOpenOverlay = onOpenOverlay,
                            )
                        }

                        Column(
                            modifier = Modifier.width(keypadPaneWidth),
                            verticalArrangement = Arrangement.spacedBy(InstrumentMetrics.blockGap),
                        ) {
                            KeypadAndActionPane(
                                state = state,
                                storage = storage,
                                compactShort = isShortLandscape,
                                variablesOpenerFocusRequester = variablesOpenerFocusRequester,
                                onKeypadPress = onKeypadPress,
                                liveValueActions = liveValueActions,
                                onOpenOverlay = onOpenOverlay,
                                onUseLiveValues = onUseLiveValues,
                                onCalculate = onCalculate,
                                onCancel = onCancel,
                            )
                        }
                    }
                } else {
                    ReadoutPane(
                        state = state,
                        isMediumOrUp = isMediumOrUp,
                        stackActions = fontScale >= 1.5f || remainingWidth < 320.dp,
                        editorFocusRequester = editorFocusRequester,
                        checkDetailsOpenerFocusRequester = checkDetailsOpenerFocusRequester,
                        readerOpenerFocusRequester = readerOpenerFocusRequester,
                        limitDetailsOpenerFocusRequester = limitDetailsOpenerFocusRequester,
                        onExternalTextChange = onExternalTextChange,
                        onClear = onClear,
                        onUndo = onUndo,
                        onRedo = onRedo,
                        onCalculate = onCalculate,
                        onRequestRepresentation = onRequestRepresentation,
                        onRequireCheck = onRequireCheck,
                        onCalculateWithOptionalCheck = onCalculateWithOptionalCheck,
                        onRetry = onRetry,
                        onCopyResult = onCopyResult,
                        onOpenOverlay = onOpenOverlay,
                    )

                    KeypadAndActionPane(
                        state = state,
                        storage = storage,
                        compactShort = usableHeight < 640.dp,
                        variablesOpenerFocusRequester = variablesOpenerFocusRequester,
                        onKeypadPress = onKeypadPress,
                        liveValueActions = liveValueActions,
                        onOpenOverlay = onOpenOverlay,
                        onUseLiveValues = onUseLiveValues,
                        onCalculate = onCalculate,
                        onCancel = onCancel,
                    )
                }
            }
        }
    }
}

@Composable
private fun WorkspaceHeader(
    stackVertically: Boolean,
    rulesOpenerFocusRequester: FocusRequester,
    onOpenRules: () -> Unit,
) {
    val colors = InstrumentTheme.colors
    val typography = InstrumentTheme.typography
    val titleText = stringResource(R.string.app_name)
    val rulesLabel = stringResource(R.string.calc_input_rules)

    if (stackVertically) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(InstrumentMetrics.space4),
        ) {
            Text(
                text = titleText,
                style = typography.appTitle,
                color = colors.ink,
                modifier = Modifier
                    .defaultMinSize(minHeight = InstrumentMetrics.space32)
                    .semantics { heading() },
            )
            InstrumentTextAction(
                label = rulesLabel,
                onClick = onOpenRules,
                modifier = Modifier.focusRequester(rulesOpenerFocusRequester),
                contentPadding = PaddingValues(horizontal = InstrumentMetrics.space8, vertical = InstrumentMetrics.space12),
            )
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = InstrumentMetrics.minTouchTarget),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = titleText,
                style = typography.appTitle,
                color = colors.ink,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
            )
            InstrumentTextAction(
                label = rulesLabel,
                onClick = onOpenRules,
                modifier = Modifier.focusRequester(rulesOpenerFocusRequester),
                contentPadding = PaddingValues(horizontal = InstrumentMetrics.space12, vertical = InstrumentMetrics.space12),
            )
        }
    }
}

@Composable
private fun ReadoutPane(
    state: CalculationUiState,
    isMediumOrUp: Boolean,
    stackActions: Boolean,
    editorFocusRequester: FocusRequester,
    checkDetailsOpenerFocusRequester: FocusRequester,
    readerOpenerFocusRequester: FocusRequester,
    limitDetailsOpenerFocusRequester: FocusRequester,
    onExternalTextChange: (EditorInput) -> Unit,
    onClear: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onCalculate: () -> Unit,
    onRequestRepresentation: (ExactRepresentation) -> Unit,
    onRequireCheck: () -> Unit,
    onCalculateWithOptionalCheck: () -> Unit,
    onRetry: () -> Unit,
    onCopyResult: (RequestIdentity) -> Unit,
    onOpenOverlay: (ContextualView, OverlayOpener) -> Unit,
) {
    ExpressionEditorSection(
        state = state,
        stackHeader = stackActions,
        editorFocusRequester = editorFocusRequester,
        onExternalTextChange = onExternalTextChange,
        onClear = onClear,
        onUndo = onUndo,
        onRedo = onRedo,
        onCalculate = onCalculate,
    )

    state.editorNotice?.let { EditorNoticeCard(it) }
    state.memoryNotice?.let { MemoryNoticeCard(it) }

    when (val outcome = state.outcome) {
        CalculationOutcome.Empty,
        CalculationOutcome.Editing,
        -> Unit

        is CalculationOutcome.Running -> {
            InstrumentStatusCard(
                tone = InstrumentStatusTone.Info,
                title = stringResource(
                    if (state.isMemoryActionRunning) R.string.calc_memory_action_running else R.string.calc_calculating,
                ),
                body = stringResource(
                    if (state.isMemoryActionRunning) {
                        R.string.calc_memory_action_running_body
                    } else {
                        R.string.calc_calculating_body
                    },
                ),
            )
        }

        is CalculationOutcome.Exact -> {
            ExactResultSection(
                accepted = outcome.result,
                recoveryAvailable = state.recoveryAvailable,
                clipboardFeedback = state.clipboardFeedback,
                isMediumOrUp = isMediumOrUp,
                stackActions = stackActions,
                checkDetailsOpenerFocusRequester = checkDetailsOpenerFocusRequester,
                readerOpenerFocusRequester = readerOpenerFocusRequester,
                onRequestRepresentation = onRequestRepresentation,
                onRequireCheck = onRequireCheck,
                onCopyResult = { onCopyResult(outcome.result.identity) },
                onOpenCheckDetails = { onOpenOverlay(ContextualView.CHECK_DETAILS, OverlayOpener.CHECK_DETAILS) },
                onOpenFullReader = { onOpenOverlay(ContextualView.FULL_RESULT_READER, OverlayOpener.FULL_RESULT_READER) },
            )
        }

        is CalculationOutcome.Failure -> {
            FailureSection(
                failure = outcome.failure,
                recoveryAvailable = state.recoveryAvailable,
                stackActions = stackActions,
                limitDetailsOpenerFocusRequester = limitDetailsOpenerFocusRequester,
                onShowFraction = { onRequestRepresentation(ExactRepresentation.FRACTION) },
                onRequireCheck = onRequireCheck,
                onCalculateWithOptionalCheck = onCalculateWithOptionalCheck,
                onRetry = onRetry,
                onOpenLimitDetails = { onOpenOverlay(ContextualView.LIMIT_DETAILS, OverlayOpener.LIMIT_DETAILS) },
            )
        }

        is CalculationOutcome.Cancelled -> {
            InstrumentStatusCard(
                tone = InstrumentStatusTone.Info,
                title = stringResource(R.string.calc_cancelled_title),
                body = stringResource(R.string.calc_cancelled_body),
                actions = retryAction(state.recoveryAvailable, onRetry),
            )
        }

        is CalculationOutcome.Busy -> {
            InstrumentStatusCard(
                tone = InstrumentStatusTone.Warning,
                title = stringResource(R.string.calc_busy_title),
                body = stringResource(R.string.calc_busy_body),
                actions = retryAction(state.recoveryAvailable, onRetry),
            )
        }
    }
}

/** Retry repeats the original request, so it is offered only while that request may still run. */
private fun retryAction(available: Boolean, onRetry: () -> Unit): (@Composable () -> Unit)? =
    if (!available) {
        null
    } else {
        {
            InstrumentTextAction(
                label = stringResource(R.string.calc_try_again),
                onClick = onRetry,
            )
        }
    }

@Composable
private fun EditorNoticeCard(notice: EditorNotice) {
    val body = when (notice.reason) {
        EditRejectionReason.EXCEEDS_INPUT_LIMIT ->
            pluralStringResource(
                R.plurals.calc_editor_limit_length,
                ExpressionEdit.MAX_INPUT_UTF16_UNITS,
                ExpressionEdit.MAX_INPUT_UTF16_UNITS,
            )
        EditRejectionReason.DISALLOWED_CONTROL_OR_BIDI ->
            stringResource(R.string.calc_editor_limit_bidi)
    }
    InstrumentStatusCard(
        tone = InstrumentStatusTone.Warning,
        title = stringResource(R.string.calc_editor_limit_title),
        body = body,
    )
}

/** Informational, never the positive tone, so a stored value cannot look like a passed check. */
@Composable
private fun MemoryNoticeCard(notice: MemoryNotice) {
    InstrumentStatusCard(
        tone = when (notice.status) {
            MemoryStatus.MEMORY_STORED,
            MemoryStatus.MEMORY_UPDATED,
            MemoryStatus.MEMORY_CLEARED,
            MemoryStatus.VARIABLE_STORED,
            MemoryStatus.VARIABLE_CLEARED,
            MemoryStatus.CANCELLED,
            -> InstrumentStatusTone.Info
            MemoryStatus.BUSY -> InstrumentStatusTone.Warning
            MemoryStatus.FAILED -> InstrumentStatusTone.Error
        },
        title = stringResource(R.string.calc_memory_status_title),
        body = memoryNoticeText(notice),
    )
}

/** Changes only how the expression is drawn. Editing and selection keep the raw offsets. */
private object LeftToRightTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val expression = LeftToRightExpression(text.text)
        if (expression.text == text.text) return TransformedText(text, OffsetMapping.Identity)
        return TransformedText(
            AnnotatedString(expression.text),
            object : OffsetMapping {
                override fun originalToTransformed(offset: Int): Int = expression.toDrawn(offset)
                override fun transformedToOriginal(offset: Int): Int = expression.toRaw(offset)
            },
        )
    }
}

@Composable
private fun ExpressionEditorSection(
    state: CalculationUiState,
    stackHeader: Boolean,
    editorFocusRequester: FocusRequester,
    onExternalTextChange: (EditorInput) -> Unit,
    onClear: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onCalculate: () -> Unit,
) {
    val colors = InstrumentTheme.colors
    val typography = InstrumentTheme.typography
    val isRtlShell = LocalLayoutDirection.current == LayoutDirection.Rtl

    val draft = state.draft
    val fieldValue = TextFieldValue(
        text = draft.text,
        selection = TextRange(draft.selectionStart, draft.selectionEnd),
        composition = state.editorComposition?.let { TextRange(it.start, it.end) },
    )

    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    var spokenReadoutText by remember { mutableStateOf<String?>(null) }
    val drawnExpression = remember(draft.text) { LeftToRightExpression(draft.text) }
    val diagnosticSpan = state.activeDiagnosticSpan
    val errorSummary = (state.outcome as? CalculationOutcome.Failure)?.let {
        stringResource(CalculatorUiText.messageRes(it.failure.messageKey))
    }

    val readExpressionLabel = stringResource(R.string.calc_read_expression)
    val expressionLabel = stringResource(R.string.calc_expression_label)
    val editExpressionLabel = stringResource(R.string.calc_edit_expression_action)
    val placeholderText = stringResource(R.string.calc_expression_placeholder)
    val clearLabel = stringResource(R.string.calc_clear)

    val spokenTokens = remember(draft.text) { ResultPresentation.tokenizeExpressionForSpeech(draft.text) }
    val spokenParts = spokenTokens.map { token ->
        when (token.kind) {
            ExpressionSpeechTokenKind.NUMBER -> token.raw
            ExpressionSpeechTokenKind.DECIMAL_POINT -> stringResource(R.string.key_decimal)
            ExpressionSpeechTokenKind.PLUS -> stringResource(R.string.key_plus)
            ExpressionSpeechTokenKind.MINUS -> stringResource(R.string.key_minus)
            ExpressionSpeechTokenKind.MULTIPLY -> stringResource(R.string.key_multiply)
            ExpressionSpeechTokenKind.DIVIDE -> stringResource(R.string.key_divide)
            ExpressionSpeechTokenKind.POWER -> stringResource(R.string.key_power)
            ExpressionSpeechTokenKind.LEFT_PAREN -> stringResource(R.string.key_left_paren)
            ExpressionSpeechTokenKind.RIGHT_PAREN -> stringResource(R.string.key_right_paren)
            ExpressionSpeechTokenKind.LITERAL_SYMBOL -> token.raw
            ExpressionSpeechTokenKind.ANS -> stringResource(R.string.calc_ans_operand_spoken)
        }
    }
    val spokenExpressionSummary = remember(spokenParts) { spokenParts.joinToString(separator = " ") }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(InstrumentMetrics.space8),
    ) {
        if (stackHeader) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(InstrumentMetrics.space4),
            ) {
                Text(
                    text = expressionLabel,
                    style = typography.sectionLabel,
                    color = colors.ink,
                    modifier = Modifier.semantics { heading() },
                )
                InstrumentTextAction(
                    label = clearLabel,
                    enabled = state.canClear,
                    onClick = onClear,
                    contentPadding = PaddingValues(horizontal = InstrumentMetrics.space8, vertical = InstrumentMetrics.space12),
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = expressionLabel,
                    style = typography.sectionLabel,
                    color = colors.ink,
                    modifier = Modifier.semantics { heading() },
                )
                InstrumentTextAction(
                    label = clearLabel,
                    enabled = state.canClear,
                    onClick = onClear,
                    contentPadding = PaddingValues(horizontal = InstrumentMetrics.space12, vertical = InstrumentMetrics.space12),
                )
            }
        }

        // Use the same responsive policy as the existing editor header. These actions
        // are real reducer commands; disabled states are derived from the bounded journal.
        if (stackHeader) {
            Column(modifier = Modifier.fillMaxWidth()) {
                InstrumentTextAction(
                    label = stringResource(R.string.calc_undo_edit),
                    enabled = state.canUndo,
                    onClick = onUndo,
                )
                InstrumentTextAction(
                    label = stringResource(R.string.calc_redo_edit),
                    enabled = state.canRedo,
                    onClick = onRedo,
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(InstrumentMetrics.space8),
            ) {
                InstrumentTextAction(
                    label = stringResource(R.string.calc_undo_edit),
                    enabled = state.canUndo,
                    onClick = onUndo,
                    modifier = Modifier.weight(1f),
                )
                InstrumentTextAction(
                    label = stringResource(R.string.calc_redo_edit),
                    enabled = state.canRedo,
                    onClick = onRedo,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        val borderColor = if (diagnosticSpan != null) colors.errorInk else colors.line
        InstrumentSurfaceCard(
            modifier = Modifier.fillMaxWidth(),
            radius = InstrumentMetrics.editorRadius,
            borderColor = borderColor,
            backgroundColor = colors.panel,
            contentPadding = PaddingValues(horizontal = InstrumentMetrics.space16, vertical = InstrumentMetrics.space12),
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                BasicTextField(
                    value = fieldValue,
                    onValueChange = { incoming ->
                        onExternalTextChange(
                            EditorInput(
                                epoch = state.editorInputEpoch,
                                text = incoming.text,
                                selectionStart = incoming.selection.start,
                                selectionEnd = incoming.selection.end,
                                composition = incoming.composition?.let { EditorComposition(it.start, it.end) },
                            ),
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = InstrumentMetrics.editorMinHeight)
                        .focusRequester(editorFocusRequester)
                        .onPreviewKeyEvent { keyEvent ->
                            if (keyEvent.type != KeyEventType.KeyDown) {
                                false
                            } else if (keyEvent.isCtrlPressed) {
                                when (keyEvent.key) {
                                    Key.Z -> {
                                        if (keyEvent.isShiftPressed) onRedo() else onUndo()
                                        true
                                    }
                                    Key.Y -> {
                                        onRedo()
                                        true
                                    }
                                    else -> false
                                }
                            } else if (!keyEvent.isShiftPressed) {
                                when (keyEvent.key) {
                                    Key.Enter, Key.NumPadEnter, Key.Equals -> {
                                        onCalculate()
                                        true
                                    }
                                    else -> false
                                }
                            } else {
                                false
                            }
                        }
                        .drawBehind {
                            val layout = textLayoutResult ?: return@drawBehind
                            val span = diagnosticSpan ?: return@drawBehind
                            if (layout.layoutInput.text.text != drawnExpression.text) return@drawBehind
                            if (span.start !in 0..draft.text.length || span.end !in span.start..draft.text.length) {
                                return@drawBehind
                            }
                            val spanStart = drawnExpression.toDrawn(span.start)
                            val strokePx = 2.5.dp.toPx()
                            if (span.isEmpty) {
                                val cursorRect = layout.getCursorRect(spanStart)
                                drawLine(
                                    color = colors.errorInk,
                                    start = Offset(cursorRect.left, cursorRect.bottom + 2.dp.toPx()),
                                    end = Offset(cursorRect.left + 10.dp.toPx(), cursorRect.bottom + 2.dp.toPx()),
                                    strokeWidth = strokePx,
                                )
                                drawLine(
                                    color = colors.errorInk,
                                    start = Offset(cursorRect.left, cursorRect.top),
                                    end = Offset(cursorRect.left, cursorRect.bottom),
                                    strokeWidth = strokePx,
                                )
                            } else {
                                val spanEnd = drawnExpression.endOfDrawnRange(span.end)
                                val startLine = layout.getLineForOffset(spanStart)
                                val endLine = layout.getLineForOffset((spanEnd - 1).coerceAtLeast(spanStart))
                                for (line in startLine..endLine) {
                                    val segStart = if (line == startLine) spanStart else layout.getLineStart(line)
                                    val segEnd = if (line == endLine) spanEnd else layout.getLineEnd(line, visibleEnd = true)
                                    val left = layout.getHorizontalPosition(segStart, usePrimaryDirection = true)
                                    val right = layout.getHorizontalPosition(segEnd, usePrimaryDirection = true)
                                        .coerceAtLeast(left + 8.dp.toPx())
                                    val bottom = layout.getLineBottom(line)
                                    drawLine(
                                        color = colors.errorInk,
                                        start = Offset(left, bottom),
                                        end = Offset(right, bottom),
                                        strokeWidth = strokePx,
                                    )
                                }
                            }
                        }
                        .semantics {
                            if (drawnExpression.isTransformed) {
                                // The Compose accessibility delegate traverses contentDescription
                                // instead of editable text when both are set on this node.
                                rawExpressionEditor(draft, state.editorInputEpoch, state.revision, onExternalTextChange)
                            } else {
                                contentDescription = editExpressionLabel
                            }
                            if (errorSummary != null) {
                                error(errorSummary)
                            }
                            if (draft.text.isNotEmpty()) {
                                customActions = listOf(
                                    CustomAccessibilityAction(label = readExpressionLabel) {
                                        spokenReadoutText = spokenExpressionSummary
                                        true
                                    },
                                )
                            }
                        },
                    textStyle = typography.expression.copy(color = colors.ink),
                    cursorBrush = SolidColor(colors.focus),
                    visualTransformation = LeftToRightTransformation,
                    keyboardOptions = KeyboardOptions(
                        // An ASCII-only keyboard would keep Arabic-Indic digits out of reach.
                        keyboardType = KeyboardType.Text,
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { onCalculate() },
                    ),
                    minLines = 1,
                    maxLines = 4,
                    onTextLayout = { textLayoutResult = it },
                    decorationBox = { innerTextField ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = InstrumentMetrics.editorMinHeight),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (draft.isEmpty) {
                                Text(
                                    text = placeholderText,
                                    style = typography.diagnosticProse,
                                    color = colors.secondary,
                                )
                            }
                            innerTextField()
                        }
                    },
                )
            }
        }

        if (isRtlShell && draft.isEmpty) {
            Text(
                text = stringResource(R.string.calc_digit_guidance),
                style = typography.helper,
                color = colors.secondary,
            )
        }

        // Ephemeral live region when assistive tech explicitly invokes "Read expression".
        spokenReadoutText?.let { speech ->
            Box(
                modifier = Modifier
                    .sizeZero()
                    .semantics {
                        liveRegion = LiveRegionMode.Polite
                        contentDescription = speech
                    },
            )
        }
    }
}

private fun TextMeasurer.measureMathLine(text: String, style: TextStyle, maxWidthPx: Int = Constraints.Infinity) =
    measure(
        text = text,
        style = style,
        softWrap = false,
        maxLines = 1,
        constraints = Constraints(maxWidth = maxWidthPx),
        layoutDirection = LayoutDirection.Ltr,
    )

private fun Modifier.sizeZero(): Modifier = this.width(0.dp).height(0.dp)

@Composable
private fun ExactResultSection(
    accepted: AcceptedExactResult,
    recoveryAvailable: Boolean,
    clipboardFeedback: ClipboardFeedback?,
    isMediumOrUp: Boolean,
    stackActions: Boolean,
    checkDetailsOpenerFocusRequester: FocusRequester,
    readerOpenerFocusRequester: FocusRequester,
    onRequestRepresentation: (ExactRepresentation) -> Unit,
    onRequireCheck: () -> Unit,
    onCopyResult: () -> Unit,
    onOpenCheckDetails: () -> Unit,
    onOpenFullReader: () -> Unit,
) {
    val colors = InstrumentTheme.colors
    val typography = InstrumentTheme.typography
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val display = accepted.display
    val valueStyle = when {
        display.form == ExactDisplayForm.FRACTION -> typography.stackedFraction
        isMediumOrUp -> typography.exactResultExpanded
        else -> typography.exactResultCompact
    }
    val checkSummary = display.checkSummary
    val canRequireCheck = recoveryAvailable && !checkSummary.isChecked
    val canSwitchRepresentation = recoveryAvailable && display.canSwitchRepresentation

    InstrumentResultWell {
        Text(
            text = stringResource(R.string.calc_exact_result),
            style = typography.sectionLabel,
            color = colors.wellMuted,
            modifier = Modifier.semantics { heading() },
        )

        Spacer(modifier = Modifier.height(InstrumentMetrics.space8))

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val minimumBarWidth = minOf(maxWidth, 48.dp)
            val availableWidthPx = with(density) { maxWidth.roundToPx() }
            val inlineFits = ResultPresentation.fitsInline(display, availableWidthPx) { text ->
                val layout = textMeasurer.measureMathLine(text, valueStyle, availableWidthPx)
                val fullLineWidth = layout.multiParagraph.intrinsics.maxIntrinsicWidth
                layout.size.width.takeIf { !layout.didOverflowWidth && fullLineWidth <= availableWidthPx }
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                if (inlineFits) {
                    InlineExactValue(
                        display = display,
                        valueStyle = valueStyle,
                        minimumBarWidth = minimumBarWidth,
                    )
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(InstrumentMetrics.space8),
                    ) {
                        Text(
                            text = pluralStringResource(
                                R.plurals.calc_long_result_summary,
                                display.characterCount,
                                display.characterCount,
                            ),
                            style = typography.diagnosticProse,
                            color = colors.wellInk,
                        )
                        InstrumentTextAction(
                            label = stringResource(R.string.calc_read_full_result),
                            onClick = onOpenFullReader,
                            onDarkWell = true,
                            modifier = Modifier.focusRequester(readerOpenerFocusRequester),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(InstrumentMetrics.space12))

                // Check disclosure row: separate exactness from verification evidence.
                val checkLabel = when {
                    checkSummary.isChecked && accepted.restsOnSavedPremise ->
                        stringResource(R.string.calc_saved_premises_checked_details)
                    checkSummary.scope == VerificationScope.FULL_EXPRESSION_WITH_BINDINGS ->
                        stringResource(R.string.calc_bound_checked_details)
                    checkSummary.isChecked -> stringResource(R.string.calc_checked_with_details)
                    checkSummary.versions.acceptsBindings ->
                        stringResource(R.string.calc_bound_unchecked_details)
                    else -> stringResource(R.string.calc_not_checked_with_details)
                }

                if (stackActions) {
                    Column(verticalArrangement = Arrangement.spacedBy(InstrumentMetrics.space4)) {
                        InstrumentTextAction(
                            label = checkLabel,
                            onClick = onOpenCheckDetails,
                            onDarkWell = true,
                            modifier = Modifier.focusRequester(checkDetailsOpenerFocusRequester),
                        )
                        if (canRequireCheck) {
                            InstrumentTextAction(
                                label = stringResource(R.string.calc_require_check),
                                onClick = onRequireCheck,
                                onDarkWell = true,
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        InstrumentTextAction(
                            label = checkLabel,
                            onClick = onOpenCheckDetails,
                            onDarkWell = true,
                            modifier = Modifier.focusRequester(checkDetailsOpenerFocusRequester),
                        )
                        if (canRequireCheck) {
                            InstrumentTextAction(
                                label = stringResource(R.string.calc_require_check),
                                onClick = onRequireCheck,
                                onDarkWell = true,
                            )
                        }
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = InstrumentMetrics.space8),
                    thickness = InstrumentMetrics.borderWidth,
                    color = colors.wellMuted.copy(alpha = 0.45f),
                )

                val formatLabel = if (display.representation == ExactRepresentation.FRACTION) {
                    stringResource(R.string.calc_show_decimal)
                } else {
                    stringResource(R.string.calc_show_fraction)
                }
                val copyLabel = stringResource(R.string.calc_copy_result)
                val showReaderInActionBar = inlineFits && display.characterCount > 18

                if (stackActions) {
                    Column(verticalArrangement = Arrangement.spacedBy(InstrumentMetrics.space4)) {
                        if (canSwitchRepresentation) {
                            InstrumentTextAction(
                                label = formatLabel,
                                onClick = { onRequestRepresentation(display.oppositeRepresentation) },
                                onDarkWell = true,
                            )
                        }
                        if (showReaderInActionBar) {
                            InstrumentTextAction(
                                label = stringResource(R.string.calc_read_full_result),
                                onClick = onOpenFullReader,
                                onDarkWell = true,
                                modifier = Modifier.focusRequester(readerOpenerFocusRequester),
                            )
                        }
                        InstrumentTextAction(
                            label = copyLabel,
                            onClick = onCopyResult,
                            onDarkWell = true,
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(InstrumentMetrics.space8)) {
                            if (canSwitchRepresentation) {
                                InstrumentTextAction(
                                    label = formatLabel,
                                    onClick = { onRequestRepresentation(display.oppositeRepresentation) },
                                    onDarkWell = true,
                                )
                            }
                            if (showReaderInActionBar) {
                                InstrumentTextAction(
                                    label = stringResource(R.string.calc_read_full_result),
                                    onClick = onOpenFullReader,
                                    onDarkWell = true,
                                    modifier = Modifier.focusRequester(readerOpenerFocusRequester),
                                )
                            }
                        }
                        InstrumentTextAction(
                            label = copyLabel,
                            onClick = onCopyResult,
                            onDarkWell = true,
                        )
                    }
                }

                if (!recoveryAvailable && (!checkSummary.isChecked || display.canSwitchRepresentation)) {
                    Spacer(modifier = Modifier.height(InstrumentMetrics.space4))
                    Text(
                        text = stringResource(R.string.calc_result_actions_ended),
                        style = typography.helper,
                        color = colors.wellMuted,
                    )
                }

                clipboardFeedback?.let { feedback ->
                    Spacer(modifier = Modifier.height(InstrumentMetrics.space4))
                    val feedbackText = when (feedback.status) {
                        ClipboardStatus.COPIED -> stringResource(R.string.calc_result_copied)
                        ClipboardStatus.FAILED -> stringResource(R.string.calc_copy_failed)
                    }
                    Text(
                        text = feedbackText,
                        style = typography.helper,
                        color = colors.wellLink,
                    )
                }
            }
        }
    }
}

@Composable
private fun InlineExactValue(
    display: ExactResultDisplay,
    valueStyle: TextStyle,
    minimumBarWidth: Dp,
) {
    val colors = InstrumentTheme.colors

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        when (display.form) {
            ExactDisplayForm.FRACTION -> {
                val spokenFraction = stringResource(
                    R.string.calc_fraction_spoken,
                    display.numeratorText,
                    display.denominatorText,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics(mergeDescendants = true) {
                            contentDescription = spokenFraction
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .widthIn(min = minimumBarWidth)
                            .width(IntrinsicSize.Max),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(InstrumentMetrics.space4),
                    ) {
                        Text(
                            text = display.numeratorText,
                            style = valueStyle,
                            color = colors.wellInk,
                            softWrap = false,
                            maxLines = 1,
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(InstrumentMetrics.fractionBarHeight)
                                .background(colors.wellInk),
                        )
                        Text(
                            text = display.denominatorText,
                            style = valueStyle,
                            color = colors.wellInk,
                            softWrap = false,
                            maxLines = 1,
                        )
                    }
                }
            }

            ExactDisplayForm.INTEGER,
            ExactDisplayForm.DECIMAL,
            -> {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Text(
                        text = display.canonicalText,
                        style = valueStyle,
                        color = colors.wellInk,
                        softWrap = false,
                        maxLines = 1,
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                    )
                }
            }
        }
    }
}

@Composable
private fun FailureSection(
    failure: AcceptedFailure,
    recoveryAvailable: Boolean,
    stackActions: Boolean,
    limitDetailsOpenerFocusRequester: FocusRequester,
    onShowFraction: () -> Unit,
    onRequireCheck: () -> Unit,
    onCalculateWithOptionalCheck: () -> Unit,
    onRetry: () -> Unit,
    onOpenLimitDetails: () -> Unit,
) {
    val tone = when (failure.tone) {
        MessageTone.Error -> InstrumentStatusTone.Error
        MessageTone.Warning -> InstrumentStatusTone.Warning
        MessageTone.Info -> InstrumentStatusTone.Info
    }
    val title = when (failure.tone) {
        MessageTone.Error -> stringResource(R.string.calc_failure_error_title)
        MessageTone.Warning -> stringResource(R.string.calc_failure_warning_title)
        MessageTone.Info -> stringResource(R.string.calc_failure_info_title)
    }
    val message = stringResource(CalculatorUiText.messageRes(failure.messageKey))
    val positionNote = failure.span?.let { span ->
        stringResource(R.string.calc_diagnostic_position, span.line, span.column)
    }
    val fullBody = if (positionNote != null) "$message\n$positionNote" else message
    // Reading the limit details needs no new request; every other action does.
    val recoveryActions = failure.recoveryActions.filter {
        recoveryAvailable || it == RecoveryAction.ViewLimitDetails
    }

    InstrumentStatusCard(
        tone = tone,
        title = title,
        body = fullBody,
        actions = if (recoveryActions.isEmpty()) {
            null
        } else {
            {
                if (stackActions) {
                    Column(verticalArrangement = Arrangement.spacedBy(InstrumentMetrics.space4)) {
                        for (action in recoveryActions) {
                            RecoveryActionButton(
                                action = action,
                                limitDetailsOpenerFocusRequester = limitDetailsOpenerFocusRequester,
                                onShowFraction = onShowFraction,
                                onRequireCheck = onRequireCheck,
                                onCalculateWithOptionalCheck = onCalculateWithOptionalCheck,
                                onRetry = onRetry,
                                onOpenLimitDetails = onOpenLimitDetails,
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(InstrumentMetrics.space8),
                    ) {
                        for (action in recoveryActions) {
                            RecoveryActionButton(
                                action = action,
                                limitDetailsOpenerFocusRequester = limitDetailsOpenerFocusRequester,
                                onShowFraction = onShowFraction,
                                onRequireCheck = onRequireCheck,
                                onCalculateWithOptionalCheck = onCalculateWithOptionalCheck,
                                onRetry = onRetry,
                                onOpenLimitDetails = onOpenLimitDetails,
                            )
                        }
                    }
                }
            }
        },
    )
}

@Composable
private fun RecoveryActionButton(
    action: RecoveryAction,
    limitDetailsOpenerFocusRequester: FocusRequester,
    onShowFraction: () -> Unit,
    onRequireCheck: () -> Unit,
    onCalculateWithOptionalCheck: () -> Unit,
    onRetry: () -> Unit,
    onOpenLimitDetails: () -> Unit,
) {
    when (action) {
        RecoveryAction.ShowFraction -> InstrumentTextAction(
            label = stringResource(R.string.calc_show_fraction),
            onClick = onShowFraction,
        )
        RecoveryAction.RequireCheck -> InstrumentTextAction(
            label = stringResource(R.string.calc_require_check),
            onClick = onRequireCheck,
        )
        RecoveryAction.CalculateWithOptionalCheck -> InstrumentTextAction(
            label = stringResource(R.string.calc_optional_check_action),
            onClick = onCalculateWithOptionalCheck,
        )
        RecoveryAction.Retry -> InstrumentTextAction(
            label = stringResource(R.string.calc_try_again),
            onClick = onRetry,
        )
        RecoveryAction.ViewLimitDetails -> InstrumentTextAction(
            label = stringResource(R.string.calc_view_details),
            onClick = onOpenLimitDetails,
            modifier = Modifier.focusRequester(limitDetailsOpenerFocusRequester),
        )
    }
}

@Composable
private fun KeypadAndActionPane(
    state: CalculationUiState,
    storage: HistoryPersistenceUi,
    compactShort: Boolean,
    variablesOpenerFocusRequester: FocusRequester,
    onKeypadPress: (KeypadKey) -> Unit,
    liveValueActions: LiveValueActions,
    onOpenOverlay: (ContextualView, OverlayOpener) -> Unit,
    onUseLiveValues: () -> Unit,
    onCalculate: () -> Unit,
    onCancel: () -> Unit,
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val keyStyle = InstrumentTheme.typography.keyGlyph
    val maxGlyphPx = KeypadKey.ORDERED_KEYS.maxOf { key ->
        if (key == KeypadKey.BACKSPACE) {
            with(density) { InstrumentMetrics.backspaceIconWidth.roundToPx() }
        } else {
            textMeasurer.measureMathLine(key.glyph, keyStyle).size.width
        }
    }
    val minKeyWidthPx = with(density) {
        val insetPx = InstrumentMetrics.space8.roundToPx() +
            InstrumentMetrics.focusRingInset.roundToPx() + InstrumentMetrics.borderWidth.roundToPx()
        maxOf(InstrumentMetrics.minTouchTarget.roundToPx(), maxGlyphPx + 2 * insetPx)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(InstrumentMetrics.blockGap),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val viewportWidthPx = with(density) { maxWidth.roundToPx() }
            val columns = ResultPresentation.keypadColumnCount(
                availableWidthPx = viewportWidthPx,
                gutterPx = with(density) { InstrumentMetrics.keypadGutter.roundToPx() },
                minCellWidthPx = minKeyWidthPx,
            )

            // Keypad stays strictly LTR in fixed mathematical order across all locales.
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                if (columns == 4) {
                    FourColumnKeypadGrid(
                        compactShort = compactShort,
                        onKeypadPress = onKeypadPress,
                    )
                } else {
                    val gridModifier = if (viewportWidthPx < minKeyWidthPx) {
                        Modifier.horizontalScroll(rememberScrollState())
                            .width(with(density) { minKeyWidthPx.toDp() })
                    } else {
                        Modifier.fillMaxWidth()
                    }
                    ReflowedKeypadGrid(
                        columns = columns,
                        compactShort = compactShort,
                        onKeypadPress = onKeypadPress,
                        modifier = gridModifier,
                    )
                }
            }
        }

        // Ans, memory and variables are deliberately outside the fixed mathematical keypad grid.
        Column(verticalArrangement = Arrangement.spacedBy(InstrumentMetrics.space4)) {
            InstrumentTextAction(
                label = stringResource(R.string.calc_insert_ans),
                enabled = state.ansAvailable,
                onClick = { onKeypadPress(KeypadKey.ANS) },
            )
            Text(
                stringResource(if (state.ansAvailable) R.string.calc_ans_session_only else R.string.calc_ans_unavailable),
                style = InstrumentTheme.typography.helper,
                color = InstrumentTheme.colors.secondary,
            )
            CalculatorUiText.draftSavingRes(requestProfileFor(state.draft.text), storage)?.let { saving ->
                Text(stringResource(saving),
                    style = InstrumentTheme.typography.diagnosticProse, color = InstrumentTheme.colors.secondary)
            }
            if (state.boundDraft) {
                // Until a result establishes which names it used, only Ans is previewed here.
                val disclosed = state.capturedValues.ifEmpty {
                    listOfNotNull(state.capturedAns?.let { CapturedValue(it.binding, it.displayText) })
                }
                for (value in disclosed) {
                    CapturedValueDisclosure(value, state.ansIsCaptured, previewOnly = true)
                }
            }
            if (state.replayDiscarded) {
                Text(
                    stringResource(R.string.calc_replay_discarded),
                    style = InstrumentTheme.typography.diagnosticProse,
                    color = InstrumentTheme.colors.secondary,
                )
            }
            if (state.frozenReplay) {
                Text(
                    stringResource(if (state.outcome is CalculationOutcome.Exact)
                        R.string.calc_replay_completed else R.string.calc_replay_pending),
                    style = InstrumentTheme.typography.diagnosticProse,
                    color = InstrumentTheme.colors.secondary,
                )
                InstrumentTextAction(
                    label = stringResource(R.string.calc_use_live_values),
                    onClick = onUseLiveValues,
                )
            }
        }
        MemoryControls(
            state = state,
            actions = liveValueActions,
            onRecall = { onKeypadPress(KeypadKey.MEM) },
        )
        InstrumentTextAction(
            label = stringResource(R.string.calc_open_variables),
            onClick = { onOpenOverlay(ContextualView.VARIABLES, OverlayOpener.VARIABLES) },
            modifier = Modifier.focusRequester(variablesOpenerFocusRequester),
        )
        if (state.isRunning) {
            InstrumentPrimaryActionButton(
                label = stringResource(R.string.calc_cancel),
                onClick = onCancel,
                enabled = true,
            )
        } else {
            InstrumentPrimaryActionButton(
                label = stringResource(R.string.calc_calculate),
                onClick = onCalculate,
                enabled = state.canCalculate,
            )
        }
    }
}

private class MemoryKey(
    val glyph: String,
    @StringRes val description: Int,
    val enabled: Boolean,
    val onClick: () -> Unit,
)

@Composable
private fun MemoryControls(
    state: CalculationUiState,
    actions: LiveValueActions,
    onRecall: () -> Unit,
) {
    val memory = state.liveValue(BindingSlot.MEM)
    // Each action carries the context it was drawn with, so a late tap cannot reach a newer result.
    val context = state.visibleResultContext
    val keys = listOf(
        MemoryKey("MR", R.string.calc_memory_recall, memory != null && !state.isRunning, onRecall),
        MemoryKey("MC", R.string.calc_memory_clear, memory != null, actions.onMemoryClear),
        MemoryKey("MS", R.string.calc_memory_store, context != null) { context?.let(actions.onMemoryStore) },
        MemoryKey("M+", R.string.calc_memory_add, context != null) { context?.let(actions.onMemoryAdd) },
        MemoryKey("M−", R.string.calc_memory_subtract, context != null) { context?.let(actions.onMemorySubtract) },
    )
    val keysPerRow = if (LocalDensity.current.fontScale >= 1.5f) 1 else 3

    Column(verticalArrangement = Arrangement.spacedBy(InstrumentMetrics.space4)) {
        for (row in keys.chunked(keysPerRow)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(InstrumentMetrics.space4),
            ) {
                for (key in row) {
                    InstrumentTextAction(
                        label = CalculatorUiText.isolateLtrForDisplay(key.glyph),
                        onClick = key.onClick,
                        modifier = Modifier.weight(1f),
                        enabled = key.enabled,
                        contentDescription = stringResource(key.description),
                    )
                }
            }
        }
        if (context == null && !state.isRunning) {
            Text(
                stringResource(R.string.calc_memory_needs_result),
                style = InstrumentTheme.typography.helper,
                color = InstrumentTheme.colors.secondary,
            )
        }
        // An empty memory is stated in words; a stored zero shows its value.
        if (memory == null) {
            Text(
                stringResource(R.string.calc_mem_unavailable),
                style = InstrumentTheme.typography.helper,
                color = InstrumentTheme.colors.secondary,
            )
        } else {
            CapturedValueDisclosure(memory, isCaptured = false, previewOnly = true)
        }
    }
}

@Composable
private fun FourColumnKeypadGrid(
    compactShort: Boolean,
    onKeypadPress: (KeypadKey) -> Unit,
) {
    val rows: List<List<KeypadKey>> = listOf(
        listOf(KeypadKey.LEFT_PAREN, KeypadKey.RIGHT_PAREN, KeypadKey.POWER, KeypadKey.BACKSPACE),
        listOf(KeypadKey.SEVEN, KeypadKey.EIGHT, KeypadKey.NINE, KeypadKey.DIVIDE),
        listOf(KeypadKey.FOUR, KeypadKey.FIVE, KeypadKey.SIX, KeypadKey.MULTIPLY),
        listOf(KeypadKey.ONE, KeypadKey.TWO, KeypadKey.THREE, KeypadKey.MINUS),
        listOf(KeypadKey.ZERO, KeypadKey.DECIMAL, KeypadKey.PLUS),
    )
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(InstrumentMetrics.keypadGutter),
    ) {
        for (row in rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(InstrumentMetrics.keypadGutter),
            ) {
                for (key in row) {
                    val weight = if (key.spansTwoColumnsInFourColumnGrid) 2f else 1f
                    KeypadCell(
                        key = key,
                        compactShort = compactShort,
                        onClick = { onKeypadPress(key) },
                        modifier = Modifier.weight(weight),
                    )
                }
            }
        }
    }
}

@Composable
private fun ReflowedKeypadGrid(
    columns: Int,
    compactShort: Boolean,
    onKeypadPress: (KeypadKey) -> Unit,
    modifier: Modifier,
) {
    val rows = KeypadKey.ORDERED_KEYS.chunked(columns)
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(InstrumentMetrics.keypadGutter),
    ) {
        for (row in rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(InstrumentMetrics.keypadGutter),
            ) {
                for (key in row) {
                    KeypadCell(
                        key = key,
                        compactShort = compactShort,
                        onClick = { onKeypadPress(key) },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(columns - row.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun KeypadCell(
    key: KeypadKey,
    compactShort: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = CalculatorUiText.keypadContentDescriptionRes(key)?.let { resId ->
        stringResource(resId)
    } ?: stringResource(R.string.key_digit, key.glyph)

    InstrumentKeyButton(
        contentDescription = description,
        tone = if (key.isOperator) InstrumentKeyTone.Operator else InstrumentKeyTone.DigitOrEdit,
        onClick = onClick,
        compactShort = compactShort,
        glyphText = if (key == KeypadKey.BACKSPACE) null else key.glyph,
        glyphContent = if (key == KeypadKey.BACKSPACE) {
            { iconColor -> BackspaceIcon(color = iconColor) }
        } else {
            null
        },
        modifier = modifier,
    )
}

@Composable
private fun ContextualScreenScaffold(
    title: String,
    onBack: () -> Unit,
    trailingAction: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    BackHandler(onBack = onBack)
    val colors = InstrumentTheme.colors
    val typography = InstrumentTheme.typography
    val headingFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { headingFocusRequester.requestFocus() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
                    onBack()
                    true
                } else {
                    false
                }
            }
            .padding(horizontal = InstrumentMetrics.compactMargin, vertical = InstrumentMetrics.space12),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = InstrumentMetrics.expandedMaxContentWidth),
            verticalArrangement = Arrangement.spacedBy(InstrumentMetrics.blockGap),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                InstrumentTextAction(
                    label = stringResource(R.string.calc_back),
                    onClick = onBack,
                )
                if (trailingAction != null) {
                    trailingAction()
                }
            }
            Text(
                text = title,
                style = typography.appTitle,
                color = colors.ink,
                modifier = Modifier
                    .focusRequester(headingFocusRequester)
                    .focusable()
                    .semantics { heading() },
            )
            content()
        }
    }
}

@Composable
private fun SessionHistoryView(
    entries: List<CalculationHistoryEntry>,
    hasPendingCalculation: Boolean,
    onRecall: (Long, HistoryReuse) -> Unit,
    onClear: () -> Unit,
    storage: HistoryPersistenceUi,
    onStorageAction: (HistoryPersistenceAction, HistoryPersistenceUi) -> Unit,
    onRecallSaved: (java.util.UUID, HistoryPersistenceUi, HistoryReuse) -> Unit,
    onBack: () -> Unit,
) {
    val colors = InstrumentTheme.colors
    val typography = InstrumentTheme.typography
    var showSaved by remember { mutableStateOf(false) }
    ContextualScreenScaffold(
        title = stringResource(R.string.calc_history_title),
        onBack = onBack,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(InstrumentMetrics.blockGap),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(InstrumentMetrics.space4)) {
                    InstrumentTextAction(
                        label = stringResource(R.string.calc_show_session_history),
                        enabled = showSaved,
                        onClick = { showSaved = false },
                    )
                    InstrumentTextAction(
                        label = stringResource(R.string.calc_show_saved_history),
                        enabled = !showSaved,
                        onClick = { showSaved = true },
                    )
                    if (storage.operationFailed) {
                        Text(stringResource(R.string.calc_saved_failed), style = typography.diagnosticProse, color = colors.errorInk)
                    }
                }
            }
            if (showSaved) {
                item { HistoryStorageControls(storage, onStorageAction) }
                if (storage.mode == HistoryPersistenceMode.ENABLED && !storage.operationFailed &&
                    storage.entries.isEmpty() && storage.work == null
                ) {
                    item {
                        Text(stringResource(R.string.calc_saved_empty), style = typography.diagnosticProse, color = colors.ink)
                    }
                }
                items(storage.entries, key = { "saved-${it.id}" }) { entry ->
                    SavedRecordCard(entry, enabled = storage.canRecall) { reuse ->
                        onRecallSaved(entry.id, storage, reuse)
                    }
                }
            } else {
                item {
                    Text(
                        text = stringResource(R.string.calc_history_scope),
                        style = typography.diagnosticProse,
                        color = colors.secondary,
                    )
                    InstrumentTextAction(
                        label = stringResource(R.string.calc_history_clear),
                        enabled = entries.isNotEmpty() || hasPendingCalculation,
                        onClick = onClear,
                    )
                }
                if (entries.isEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.calc_history_empty),
                            style = typography.diagnosticProse,
                            color = colors.ink,
                        )
                    }
                }
                items(entries, key = { it.id }) { entry ->
                    InstrumentSurfaceCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(InstrumentMetrics.space12),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(InstrumentMetrics.space8),
                        ) {
                            Text(
                                text = stringResource(R.string.calc_history_expression_preview),
                                style = typography.sectionLabel,
                                color = colors.secondary,
                            )
                            HistoryExpressionPreview(historyPreview(entry.rawExpression))
                            Text(
                                text = stringResource(R.string.calc_history_result_preview),
                                style = typography.sectionLabel,
                                color = colors.secondary,
                            )
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = historyPreview(entry.displayText),
                                    style = typography.longResultReader,
                                    color = colors.ink,
                                )
                            }
                            for (value in entry.capturedValues) {
                                CapturedValueDisclosure(value, previewOnly = true)
                            }
                            if (entry.capturedValues.isNotEmpty()) {
                                Text(
                                    text = stringResource(R.string.calc_history_reuse_values),
                                    style = typography.diagnosticProse,
                                    color = colors.secondary,
                                )
                            }
                            InstrumentTextAction(
                                label = stringResource(R.string.calc_history_replay),
                                onClick = { onRecall(entry.id, HistoryReuse.REPLAY) },
                            )
                            InstrumentTextAction(
                                label = stringResource(R.string.calc_history_edit),
                                onClick = { onRecall(entry.id, HistoryReuse.EDIT) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedRecordCard(entry: SavedHistoryPreview, enabled: Boolean, onReuse: (HistoryReuse) -> Unit) {
    val colors = InstrumentTheme.colors
    val typography = InstrumentTheme.typography
    InstrumentSurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(InstrumentMetrics.space8),
        ) {
            Text(stringResource(R.string.calc_saved_record), style = typography.sectionLabel, color = colors.secondary)
            HistoryExpressionPreview(entry.expression)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(entry.value, style = typography.longResultReader, color = colors.ink)
            }
            for (premise in entry.premises) SavedPremiseDisclosure(premise)
            if (entry.premises.isNotEmpty()) {
                Text(
                    stringResource(R.string.calc_saved_reuse_values),
                    style = typography.diagnosticProse, color = colors.secondary,
                )
            }
            InstrumentTextAction(
                label = stringResource(R.string.calc_history_recall),
                enabled = enabled,
                onClick = { onReuse(HistoryReuse.REPLAY) },
            )
            InstrumentTextAction(
                label = stringResource(R.string.calc_saved_edit),
                enabled = enabled,
                onClick = { onReuse(HistoryReuse.EDIT) },
            )
        }
    }
}

@Composable
private fun HistoryExpressionPreview(source: String) {
    val expression = remember(source) { LeftToRightExpression(source) }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Text(
            text = expression.text,
            modifier = if (expression.isTransformed) {
                Modifier.clearAndSetSemantics { rawExpressionPreview(expression.source) }
            } else Modifier,
            style = InstrumentTheme.typography.longResultReader,
            color = InstrumentTheme.colors.ink,
        )
    }
}

@Composable
private fun HistoryStorageControls(
    storage: HistoryPersistenceUi,
    onAction: (HistoryPersistenceAction, HistoryPersistenceUi) -> Unit,
) {
    val colors = InstrumentTheme.colors
    val typography = InstrumentTheme.typography
    var confirmation by remember(storage) { mutableStateOf<HistoryPersistenceAction?>(null) }
    InstrumentSurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(InstrumentMetrics.space8)) {
            Text(stringResource(R.string.calc_saved_title), style = typography.sectionLabel, color = colors.ink)
            Text(stringResource(R.string.calc_saved_scope), style = typography.diagnosticProse, color = colors.secondary)
            Text(
                stringResource(CalculatorUiText.namedValueSavingRes(storage)),
                style = typography.diagnosticProse, color = colors.secondary,
            )
            val status = when (storage.work) {
                HistoryPersistenceWork.LOAD -> R.string.calc_saved_loading
                HistoryPersistenceWork.ENABLE -> R.string.calc_saved_enabling
                HistoryPersistenceWork.SAVE -> R.string.calc_saved_saving
                HistoryPersistenceWork.CLEAR -> R.string.calc_saved_clearing
                HistoryPersistenceWork.DISABLE -> R.string.calc_saved_deleting
                HistoryPersistenceWork.UPGRADE -> R.string.calc_saved_upgrading
                null -> when {
                    storage.operationFailed -> R.string.calc_saved_failed
                    storage.mode == HistoryPersistenceMode.ENABLED -> R.string.calc_saved_enabled
                    storage.mode == HistoryPersistenceMode.DISABLED -> R.string.calc_saved_disabled
                    else -> R.string.calc_saved_unavailable
                }
            }
            Text(
                stringResource(status), style = typography.diagnosticProse, color = colors.ink,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            if (storage.failure != null) {
                val reason = when (storage.failure) {
                    HistoryStoreFailure.READ -> R.string.calc_saved_error_read
                    HistoryStoreFailure.SIZE, HistoryStoreFailure.CORRUPT -> R.string.calc_saved_error_corrupt
                    HistoryStoreFailure.UNSUPPORTED_SCHEMA, HistoryStoreFailure.UNSUPPORTED_ENGINE -> R.string.calc_saved_error_version
                    HistoryStoreFailure.CHANGED_OUTSIDE_OWNER -> R.string.calc_saved_error_changed
                    HistoryStoreFailure.WRITE -> R.string.calc_saved_error_write
                    HistoryStoreFailure.DELETE -> R.string.calc_saved_error_delete
                }
                Text(stringResource(reason), style = typography.diagnosticProse, color = colors.errorInk)
            }
            if (storage.canReload) InstrumentTextAction(
                label = stringResource(R.string.calc_saved_reload),
                onClick = { onAction(HistoryPersistenceAction.RELOAD, storage) },
            )
            if (storage.canEnable) {
                Text(
                    stringResource(R.string.calc_saved_enable_scope),
                    style = typography.diagnosticProse, color = colors.ink,
                )
                InstrumentTextAction(
                    label = stringResource(R.string.calc_saved_enable),
                    onClick = { onAction(HistoryPersistenceAction.ENABLE, storage) },
                )
            }
            if (storage.canUpgrade) {
                Text(
                    stringResource(R.string.calc_saved_upgrade_scope),
                    style = typography.diagnosticProse, color = colors.ink,
                )
                InstrumentTextAction(
                    label = stringResource(R.string.calc_saved_upgrade),
                    onClick = { confirmation = HistoryPersistenceAction.UPGRADE },
                )
            }
            if (storage.canClear && storage.entries.isNotEmpty()) InstrumentTextAction(
                label = stringResource(R.string.calc_saved_clear),
                onClick = { confirmation = HistoryPersistenceAction.CLEAR },
            )
            if (storage.canDisable) InstrumentTextAction(
                label = stringResource(R.string.calc_saved_disable),
                onClick = { confirmation = HistoryPersistenceAction.DISABLE },
            )
            confirmation?.let { action ->
                val upgrade = action == HistoryPersistenceAction.UPGRADE
                val question = when {
                    upgrade -> R.string.calc_saved_confirm_upgrade
                    action == HistoryPersistenceAction.CLEAR -> R.string.calc_saved_confirm_clear
                    else -> R.string.calc_saved_confirm_delete
                }
                val answer = if (upgrade) R.string.calc_saved_confirm_upgrade_action else R.string.calc_saved_confirm
                Text(stringResource(question), style = typography.diagnosticProse, color = colors.ink)
                InstrumentTextAction(label = stringResource(answer), onClick = {
                    confirmation = null
                    onAction(action, storage)
                })
                InstrumentTextAction(label = stringResource(R.string.calc_saved_cancel), onClick = { confirmation = null })
            }
        }
    }
}

@Composable
private fun InputRulesView(onBack: () -> Unit) {
    val colors = InstrumentTheme.colors
    val typography = InstrumentTheme.typography
    ContextualScreenScaffold(
        title = stringResource(R.string.rules_title),
        onBack = onBack,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(InstrumentMetrics.blockGap),
        ) {
            RuleSectionCard(
                heading = stringResource(R.string.rules_supported_heading),
                body = stringResource(R.string.rules_supported_body),
            )
            RuleSectionCard(
                heading = stringResource(R.string.rules_numbers_heading),
                body = stringResource(R.string.rules_numbers_body),
            )
            RuleSectionCard(
                heading = stringResource(R.string.rules_ans_heading),
                body = stringResource(R.string.rules_ans_body),
            )
            RuleSectionCard(
                heading = stringResource(R.string.rules_exact_heading),
                body = stringResource(R.string.rules_exact_body),
            )
            RuleSectionCard(
                heading = stringResource(R.string.rules_keyboard_heading),
                body = stringResource(R.string.rules_keyboard_body),
            )
            Text(
                text = ExactRequestProfile.entries.joinToString("\n") { profile ->
                    CalculatorUiText.isolateLtrForDisplay(
                        "${profile.versions.grammar} · ${profile.versions.engine} · ${profile.versions.contract}",
                    )
                },
                style = typography.helper,
                color = colors.secondary,
            )
        }
    }
}

@Composable
private fun RuleSectionCard(heading: String, body: String) {
    val colors = InstrumentTheme.colors
    val typography = InstrumentTheme.typography
    InstrumentSurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = heading,
            style = typography.sectionLabel,
            color = colors.ink,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(modifier = Modifier.height(InstrumentMetrics.space8))
        Text(
            text = body,
            style = typography.diagnosticProse,
            color = colors.ink,
        )
    }
}

@Composable
private fun CapturedValueDisclosure(
    capture: CapturedValue,
    isCaptured: Boolean = true,
    previewOnly: Boolean = false,
) {
    val text = if (previewOnly) historyPreview(capture.displayText) else capture.displayText
    Column(verticalArrangement = Arrangement.spacedBy(InstrumentMetrics.space4)) {
        val label = when {
            !isCaptured -> R.string.calc_live_value_preview
            text != capture.displayText -> R.string.calc_captured_value_preview
            else -> R.string.calc_captured_value
        }
        val name = CalculatorUiText.isolateLtrForDisplay(capture.slot.spelling)
        Text(stringResource(label, name), style = InstrumentTheme.typography.sectionLabel,
            color = InstrumentTheme.colors.secondary)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Text(text, style = InstrumentTheme.typography.longResultReader,
                color = InstrumentTheme.colors.ink)
        }
        Text(
            stringResource(CalculatorUiText.valueOriginRes(capture)),
            style = InstrumentTheme.typography.diagnosticProse,
            color = InstrumentTheme.colors.secondary,
        )
        Text(
            CalculatorUiText.isolateLtrForDisplay(capture.binding.origin.versions.contract),
            style = InstrumentTheme.typography.helper,
            color = InstrumentTheme.colors.secondary,
        )
    }
}

/** A value listed with a saved record. It is a preview and never an operand. */
@Composable
private fun SavedPremiseDisclosure(premise: SavedPremisePreview) {
    val name = CalculatorUiText.isolateLtrForDisplay(premise.slot.spelling)
    Text(
        stringResource(R.string.calc_saved_value_preview, name),
        style = InstrumentTheme.typography.sectionLabel,
        color = InstrumentTheme.colors.secondary,
    )
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Text(
            premise.value,
            style = InstrumentTheme.typography.longResultReader,
            color = InstrumentTheme.colors.ink,
        )
    }
}

private val VARIABLE_SLOTS: List<BindingSlot> =
    BindingSlot.entries.filter { it != BindingSlot.ANS && it != BindingSlot.MEM }

/** Live state of A to Z. It always shows the current bank, never a captured calculation. */
@Composable
private fun VariablesView(
    state: CalculationUiState,
    storage: HistoryPersistenceUi,
    actions: LiveValueActions,
    onRecall: (BindingSlot) -> Unit,
    onBack: () -> Unit,
) {
    val colors = InstrumentTheme.colors
    val typography = InstrumentTheme.typography
    val context = state.visibleResultContext
    ContextualScreenScaffold(
        title = stringResource(R.string.calc_open_variables),
        onBack = onBack,
    ) {
        // Kept above the list so the outcome of an action stays visible while scrolled.
        state.editorNotice?.let { EditorNoticeCard(it) }
        state.memoryNotice?.let { MemoryNoticeCard(it) }
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(InstrumentMetrics.blockGap),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(InstrumentMetrics.space4)) {
                    Text(
                        stringResource(CalculatorUiText.namedValueSavingRes(storage)),
                        style = typography.diagnosticProse,
                        color = colors.secondary,
                    )
                    if (context == null && !state.isRunning) {
                        Text(
                            stringResource(R.string.calc_memory_needs_result),
                            style = typography.helper,
                            color = colors.secondary,
                        )
                    }
                }
            }
            items(VARIABLE_SLOTS, key = { it.spelling }) { slot ->
                VariableCard(
                    slot = slot,
                    value = state.liveValue(slot),
                    canRecall = !state.isRunning,
                    canStore = context != null,
                    onRecall = { onRecall(slot) },
                    onStore = { context?.let { actions.onVariableStore(slot, it) } },
                    onClear = { actions.onVariableClear(slot) },
                )
            }
        }
    }
}

@Composable
private fun VariableCard(
    slot: BindingSlot,
    value: CapturedValue?,
    canRecall: Boolean,
    canStore: Boolean,
    onRecall: () -> Unit,
    onStore: () -> Unit,
    onClear: () -> Unit,
) {
    val name = CalculatorUiText.isolateLtrForDisplay(slot.spelling)
    val stackActions = LocalDensity.current.fontScale >= 1.5f
    InstrumentSurfaceCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(InstrumentMetrics.space12),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(InstrumentMetrics.space8),
        ) {
            if (value == null) {
                Text(
                    stringResource(R.string.calc_variable_unavailable, name),
                    style = InstrumentTheme.typography.sectionLabel,
                    color = InstrumentTheme.colors.secondary,
                )
            } else {
                CapturedValueDisclosure(value, isCaptured = false, previewOnly = true)
            }
            val buttons: @Composable () -> Unit = {
                InstrumentTextAction(
                    label = stringResource(R.string.calc_variable_recall),
                    onClick = onRecall,
                    enabled = value != null && canRecall,
                    contentDescription = stringResource(R.string.calc_variable_recall_named, name),
                )
                InstrumentTextAction(
                    label = stringResource(R.string.calc_variable_store),
                    onClick = onStore,
                    enabled = canStore,
                    contentDescription = stringResource(R.string.calc_variable_store_named, name),
                )
                InstrumentTextAction(
                    label = stringResource(R.string.calc_variable_clear),
                    onClick = onClear,
                    enabled = value != null,
                    contentDescription = stringResource(R.string.calc_variable_clear_named, name),
                )
            }
            if (stackActions) {
                Column(verticalArrangement = Arrangement.spacedBy(InstrumentMetrics.space4)) { buttons() }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(InstrumentMetrics.space4)) { buttons() }
            }
        }
    }
}

@Composable
private fun CheckDetailsView(
    summary: CheckSummary,
    restsOnSavedPremise: Boolean,
    capturedValues: List<CapturedValue>,
    canRequireCheck: Boolean,
    onRequireCheck: () -> Unit,
    onBack: () -> Unit,
) {
    ContextualScreenScaffold(
        title = stringResource(R.string.check_details_title),
        onBack = onBack,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(InstrumentMetrics.blockGap),
        ) {
            InstrumentStatusCard(
                tone = if (summary.isChecked) InstrumentStatusTone.Positive else InstrumentStatusTone.Warning,
                title = when {
                    summary.isChecked && restsOnSavedPremise ->
                        stringResource(R.string.calc_saved_premises_checked_details)
                    summary.scope == VerificationScope.FULL_EXPRESSION_WITH_BINDINGS ->
                        stringResource(R.string.calc_bound_checked_details)
                    summary.isChecked -> stringResource(R.string.check_details_status_checked)
                    summary.versions.acceptsBindings ->
                        stringResource(R.string.calc_bound_unchecked_details)
                    else -> stringResource(R.string.check_details_status_unchecked)
                },
                body = when {
                    summary.isChecked && restsOnSavedPremise ->
                        stringResource(R.string.check_details_saved_premise_limitation)
                    summary.scope == VerificationScope.FULL_EXPRESSION_WITH_BINDINGS ->
                        stringResource(R.string.check_details_bound_limitation)
                    summary.versions.acceptsBindings ->
                        stringResource(R.string.check_details_bound_unchecked_limitation)
                    summary.isChecked -> stringResource(R.string.check_details_limitation_checked)
                    else -> stringResource(R.string.check_details_limitation_unchecked)
                },
                actions = if (canRequireCheck && !summary.isChecked) {
                    {
                        InstrumentTextAction(
                            label = stringResource(R.string.calc_require_check),
                            onClick = onRequireCheck,
                        )
                    }
                } else {
                    null
                },
            )

            DetailRowCard(
                label = stringResource(R.string.check_details_scope_label),
                value = when {
                    summary.scope == VerificationScope.FULL_EXPRESSION_WITH_BINDINGS ->
                        pluralStringResource(
                            R.plurals.check_details_scope_bound, summary.checkCount, summary.checkCount,
                        )
                    summary.isChecked -> pluralStringResource(
                        R.plurals.check_details_scope_full, summary.checkCount, summary.checkCount,
                    )
                    else -> stringResource(R.string.check_details_scope_none)
                },
            )
            DetailRowCard(
                label = stringResource(R.string.check_details_method_label),
                value = if (summary.isChecked) {
                    stringResource(R.string.check_details_method_both)
                } else {
                    stringResource(R.string.check_details_method_none)
                },
            )
            if (summary.versions.acceptsBindings) {
                for (value in capturedValues) CapturedValueDisclosure(value)
            }
            DetailRowCard(
                label = stringResource(R.string.check_details_versions_label),
                value = CalculatorUiText.isolateLtrForDisplay(
                    stringResource(
                        R.string.check_details_versions_value,
                        summary.versions.grammar,
                        summary.versions.engine,
                        summary.versions.contract,
                    ),
                ),
            )
        }
    }
}

@Composable
private fun LimitDetailsView(
    detail: LimitDetail,
    onBack: () -> Unit,
) {
    val colors = InstrumentTheme.colors
    val typography = InstrumentTheme.typography
    ContextualScreenScaffold(
        title = stringResource(R.string.limit_details_title),
        onBack = onBack,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(InstrumentMetrics.blockGap),
        ) {
            DetailRowCard(
                label = stringResource(R.string.limit_details_kind_label),
                value = stringResource(CalculatorUiText.limitKindRes(detail.kind)),
            )
            DetailRowCard(
                label = stringResource(R.string.limit_details_stage_label),
                value = stringResource(CalculatorUiText.stageRes(detail.stage)),
            )
            DetailRowCard(
                label = stringResource(R.string.limit_details_limit_label),
                value = CalculatorUiText.isolateLtrForDisplay(detail.limit.toString()),
            )
            DetailRowCard(
                label = stringResource(R.string.limit_details_amount_label),
                value = CalculatorUiText.isolateLtrForDisplay(detail.observed.toString()),
            )
            DetailRowCard(
                label = stringResource(R.string.limit_details_basis_label),
                value = stringResource(CalculatorUiText.measurementRes(detail.measurement)),
            )
            Text(
                text = stringResource(R.string.limit_details_note),
                style = typography.helper,
                color = colors.secondary,
            )
        }
    }
}

@Composable
private fun DetailRowCard(label: String, value: String) {
    val colors = InstrumentTheme.colors
    val typography = InstrumentTheme.typography
    InstrumentSurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = typography.sectionLabel,
            color = colors.secondary,
        )
        Spacer(modifier = Modifier.height(InstrumentMetrics.space4))
        Text(
            text = value,
            style = typography.diagnosticProse,
            color = colors.ink,
        )
    }
}

@Composable
private fun FullResultReaderView(
    accepted: AcceptedExactResult,
    clipboardFeedback: ClipboardFeedback?,
    onCopy: () -> Unit,
    onBack: () -> Unit,
) {
    val colors = InstrumentTheme.colors
    val typography = InstrumentTheme.typography
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val canonicalText = accepted.display.canonicalText

    ContextualScreenScaffold(
        title = stringResource(R.string.calc_read_full_result),
        onBack = onBack,
        trailingAction = {
            InstrumentTextAction(
                label = stringResource(R.string.calc_copy_result),
                onClick = onCopy,
            )
        },
    ) {
        Text(
            text = pluralStringResource(
                R.plurals.calc_character_count,
                accepted.display.characterCount,
                accepted.display.characterCount,
            ),
            style = typography.helper,
            color = colors.secondary,
        )

        clipboardFeedback?.let { feedback ->
            val msg = when (feedback.status) {
                ClipboardStatus.COPIED -> stringResource(R.string.calc_result_copied)
                ClipboardStatus.FAILED -> stringResource(R.string.calc_copy_failed)
            }
            Text(
                text = msg,
                style = typography.controlLabel,
                color = colors.focus,
            )
        }

        InstrumentResultWell(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val widestGlyphPx = "0123456789-/.".maxOf { glyph ->
                    textMeasurer.measureMathLine(glyph.toString(), typography.longResultReader).size.width
                }
                val charsPerLine = ResultPresentation.readerCharsPerLine(
                    availableWidthPx = with(density) { maxWidth.roundToPx() },
                    widestGlyphPx = widestGlyphPx,
                )
                val slices = remember(canonicalText, charsPerLine) {
                    ResultPresentation.sliceCanonicalText(canonicalText, charsPerLine)
                }

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(InstrumentMetrics.space4),
                    ) {
                        items(slices, key = { it.lineIndex }) { slice ->
                            val spokenLine = stringResource(
                                R.string.calc_reader_line_spoken,
                                slice.startOffset + 1,
                                slice.endOffset,
                                slice.text,
                            )
                            Text(
                                text = slice.text,
                                style = typography.longResultReader,
                                color = colors.wellInk,
                                softWrap = false,
                                maxLines = 1,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .semantics { contentDescription = spokenLine }
                                    .horizontalScroll(rememberScrollState()),
                            )
                        }
                    }
                }
            }
        }
    }
}
