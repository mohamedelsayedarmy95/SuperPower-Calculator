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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import com.superpowercalculator.app.branding.BrandIntroOverlay
import com.superpowercalculator.app.branding.IntroHostCoordinator
import com.superpowercalculator.app.branding.IntroUiSnapshot
import com.superpowercalculator.app.calculator.CalculatorRoute
import com.superpowercalculator.app.calculator.CalculatorViewModel
import com.superpowercalculator.app.calculator.LiveValueActions
import com.superpowercalculator.app.calculator.RequestIdentity
import com.superpowercalculator.app.ui.theme.SuperpowerCalculatorTheme

class MainActivity : ComponentActivity() {
    private lateinit var viewModel: CalculatorViewModel
    private var introCoordinator: IntroHostCoordinator? = null
    private val introSnapshot = mutableStateOf(IntroUiSnapshot.NOT_ADMITTED_SNAPSHOT)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Keep the OS soft keyboard closed at launch so the in-app keypad is immediately usable.
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN)
        viewModel = ViewModelProvider(this)[CalculatorViewModel::class.java]

        val motionPreference = resolveMotionPreference()
        val reducedMotion = motionPreference.themeReducedMotion
        val coordinator = IntroHostCoordinator(
            hasSavedInstanceState = savedInstanceState != null,
            reducedMotion = motionPreference.introReducedMotion,
            onSnapshotChanged = { updated -> introSnapshot.value = updated },
        )
        introCoordinator = coordinator
        introSnapshot.value = coordinator.initialSnapshot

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
                Box(modifier = Modifier.fillMaxSize()) {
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
                    BrandIntroOverlay(
                        snapshot = introSnapshot.value,
                        reducedMotion = motionPreference.introReducedMotion,
                        onAttachTextureView = coordinator::bindTextureView,
                        onSkip = coordinator::onUserSkip,
                        onBack = coordinator::onBackPressed,
                        onConfigurationChanged = coordinator::onConfigurationChanged,
                    )
                }
            }
        }
    }

    override fun onStop() {
        // Retire any active brand intro overlay before stopping so warm returns open the calculator.
        introCoordinator?.onHostStopped()
        // Retire any in-flight work and close contextual overlays on background/rotation.
        if (::viewModel.isInitialized) {
            viewModel.onHostStoppedOrReplaced()
        }
        super.onStop()
    }

    override fun onDestroy() {
        introCoordinator?.onHostDestroyed()
        introCoordinator = null
        super.onDestroy()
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

    private fun resolveMotionPreference(): MotionPreference = try {
        val disabled = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            !ValueAnimator.areAnimatorsEnabled()
        } else {
            Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }
        MotionPreference(
            themeReducedMotion = disabled,
            introReducedMotion = disabled,
        )
    } catch (_: RuntimeException) {
        // When system animation scale cannot be read safely, prefer the nonanimated intro path.
        MotionPreference(
            themeReducedMotion = false,
            introReducedMotion = true,
        )
    }

    private data class MotionPreference(
        val themeReducedMotion: Boolean,
        val introReducedMotion: Boolean,
    )

    private companion object {
        const val CLIPBOARD_LABEL = "exact_result"
    }
}
