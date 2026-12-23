package com.superpowercalculator.app

import android.animation.ValueAnimator
import android.content.ClipData
import android.content.ClipboardManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.superpowercalculator.app.calculator.CalculatorRoute
import com.superpowercalculator.app.calculator.CalculatorViewModel
import com.superpowercalculator.app.calculator.LiveValueActions
import com.superpowercalculator.app.calculator.RequestIdentity
import com.superpowercalculator.app.ui.theme.SuperpowerCalculatorTheme

class MainActivity : ComponentActivity() {
    private lateinit var viewModel: CalculatorViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Keep the OS soft keyboard closed at launch so the in-app keypad is immediately usable.
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN)
        viewModel = ViewModelProvider(this)[CalculatorViewModel::class.java]

        val reducedMotion = isReducedMotionEnabled()
        val liveValueActions = LiveValueActions(
            onMemoryStore = viewModel::onMemoryStore,
            onMemoryAdd = viewModel::onMemoryAdd,
            onMemorySubtract = viewModel::onMemorySubtract,
            onMemoryClear = viewModel::onMemoryClear,
            onVariableRecall = viewModel::onVariableRecall,
            onVariableStore = viewModel::onVariableStore,
            onVariableClear = viewModel::onVariableClear,
        )
        setContent {
            SuperpowerCalculatorTheme(reducedMotion = reducedMotion) {
                CalculatorRoute(
                    state = viewModel.uiState.value,
                    onKeypadPress = viewModel::onKeypadPress,
                    liveValueActions = liveValueActions,
                    onUseLiveValues = viewModel::onUseLiveValues,
                    onExternalTextChange = viewModel::onExternalTextChange,
                    onClear = viewModel::onClear,
                    onUndo = viewModel::onUndo,
                    onRedo = viewModel::onRedo,
                    onRecallHistory = viewModel::onRecallHistory,
                    onClearHistory = viewModel::onClearHistory,
                    historyPersistence = viewModel.historyPersistence.value,
                    onHistoryPersistenceAction = viewModel::onHistoryPersistenceAction,
                    onRecallSavedHistory = viewModel::onRecallSavedHistory,
                    onCalculate = viewModel::onCalculate,
                    onCancel = viewModel::onCancel,
                    onRequestRepresentation = viewModel::onRequestRepresentation,
                    onRequireCheck = viewModel::onRequireCheck,
                    onCalculateWithOptionalCheck = viewModel::onCalculateWithOptionalCheck,
                    onRetry = viewModel::onRetry,
                    onCopyResult = ::copyCanonicalResult,
                    onOpenOverlay = viewModel::onOpenOverlay,
                    onCloseOverlay = viewModel::onCloseOverlay,
                )
            }
        }
    }

    override fun onStop() {
        // Retire any in-flight work and close contextual overlays on background/rotation.
        if (::viewModel.isInitialized) {
            viewModel.onHostStoppedOrReplaced()
        }
        super.onStop()
    }

    private fun copyCanonicalResult(expectedIdentity: RequestIdentity) {
        val payload = viewModel.currentCopyPayload(expectedIdentity)
        if (payload == null) {
            viewModel.onCopyAttemptCompleted(succeeded = false)
            return
        }
        val copied = try {
            val clipboard = getSystemService(ClipboardManager::class.java)
            if (clipboard != null) {
                clipboard.setPrimaryClip(ClipData.newPlainText(CLIPBOARD_LABEL, payload))
                true
            } else {
                false
            }
        } catch (_: RuntimeException) {
            false
        }
        viewModel.onCopyAttemptCompleted(succeeded = copied)
    }

    private fun isReducedMotionEnabled(): Boolean = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            !ValueAnimator.areAnimatorsEnabled()
        } else {
            Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }
    } catch (_: RuntimeException) {
        false
    }

    private companion object {
        const val CLIPBOARD_LABEL = "exact_result"
    }
}
