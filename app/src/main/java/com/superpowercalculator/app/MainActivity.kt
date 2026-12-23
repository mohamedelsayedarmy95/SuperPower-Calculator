package com.superpowercalculator.app

import android.animation.ValueAnimator
import android.content.ClipData
import android.content.ClipboardManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.lifecycle.ViewModelProvider
import com.superpowercalculator.app.branding.BrandIntroOverlay
import com.superpowercalculator.app.branding.IntroHostCoordinator
import com.superpowercalculator.app.branding.IntroKeyAction
import com.superpowercalculator.app.branding.IntroKeyEdge
import com.superpowercalculator.app.branding.IntroKeyType
import com.superpowercalculator.app.branding.IntroUiSnapshot
import com.superpowercalculator.app.branding.resolveIntroKeyAction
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
            onMemoryStore = { visible ->
                coordinator.dispatchCalculatorAction { viewModel.onMemoryStore(visible) }
            },
            onMemoryAdd = { visible ->
                coordinator.dispatchCalculatorAction { viewModel.onMemoryAdd(visible) }
            },
            onMemorySubtract = { visible ->
                coordinator.dispatchCalculatorAction { viewModel.onMemorySubtract(visible) }
            },
            onMemoryClear = {
                coordinator.dispatchCalculatorAction { viewModel.onMemoryClear() }
            },
            onVariableRecall = { slot ->
                coordinator.dispatchCalculatorAction { viewModel.onVariableRecall(slot) }
            },
            onVariableStore = { slot, visible ->
                coordinator.dispatchCalculatorAction { viewModel.onVariableStore(slot, visible) }
            },
            onVariableClear = { slot ->
                coordinator.dispatchCalculatorAction { viewModel.onVariableClear(slot) }
            },
        )
        setContent {
            SuperpowerCalculatorTheme(reducedMotion = reducedMotion) {
                val activeIntroSnapshot = introSnapshot.value
                val blocksCalculatorInteraction = activeIntroSnapshot.blocksCalculatorInteraction
                val focusManager = LocalFocusManager.current
                var wasObstructed by remember { mutableStateOf(blocksCalculatorInteraction) }
                LaunchedEffect(blocksCalculatorInteraction) {
                    if (wasObstructed && !blocksCalculatorInteraction) {
                        // Release intro focus cleanly without focusing the text field or opening IME.
                        focusManager.clearFocus(force = true)
                    }
                    wasObstructed = blocksCalculatorInteraction
                }

                val calculatorIsolationModifier = if (blocksCalculatorInteraction) {
                    Modifier
                        .fillMaxSize()
                        .clearAndSetSemantics {}
                        .onPreviewKeyEvent { true }
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    event.changes.forEach { change -> change.consume() }
                                }
                            }
                        }
                } else {
                    Modifier.fillMaxSize()
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = calculatorIsolationModifier) {
                        CalculatorRoute(
                            state = viewModel.uiState.value,
                            onKeypadPress = { key ->
                                coordinator.dispatchCalculatorAction { viewModel.onKeypadPress(key) }
                            },
                            liveValueActions = liveValueActions,
                            onUseLiveValues = {
                                coordinator.dispatchCalculatorAction { viewModel.onUseLiveValues() }
                            },
                            onExternalTextChange = { input ->
                                coordinator.dispatchCalculatorAction {
                                    viewModel.onExternalTextChange(input)
                                }
                            },
                            onClear = {
                                coordinator.dispatchCalculatorAction { viewModel.onClear() }
                            },
                            onUndo = {
                                coordinator.dispatchCalculatorAction { viewModel.onUndo() }
                            },
                            onRedo = {
                                coordinator.dispatchCalculatorAction { viewModel.onRedo() }
                            },
                            onRecallHistory = { entryId ->
                                coordinator.dispatchCalculatorActionOrDefault(defaultValue = false) {
                                    viewModel.onRecallHistory(entryId)
                                }
                            },
                            onClearHistory = {
                                coordinator.dispatchCalculatorAction { viewModel.onClearHistory() }
                            },
                            historyPersistence = viewModel.historyPersistence.value,
                            onHistoryPersistenceAction = { action, expected ->
                                coordinator.dispatchCalculatorAction {
                                    viewModel.onHistoryPersistenceAction(action, expected)
                                }
                            },
                            onRecallSavedHistory = { id, expected ->
                                coordinator.dispatchCalculatorActionOrDefault(defaultValue = false) {
                                    viewModel.onRecallSavedHistory(id, expected)
                                }
                            },
                            onCalculate = {
                                coordinator.dispatchCalculatorAction { viewModel.onCalculate() }
                            },
                            onCancel = {
                                coordinator.dispatchCalculatorAction { viewModel.onCancel() }
                            },
                            onRequestRepresentation = { representation ->
                                coordinator.dispatchCalculatorAction {
                                    viewModel.onRequestRepresentation(representation)
                                }
                            },
                            onRequireCheck = {
                                coordinator.dispatchCalculatorAction { viewModel.onRequireCheck() }
                            },
                            onCalculateWithOptionalCheck = {
                                coordinator.dispatchCalculatorAction {
                                    viewModel.onCalculateWithOptionalCheck()
                                }
                            },
                            onRetry = {
                                coordinator.dispatchCalculatorAction { viewModel.onRetry() }
                            },
                            onCopyResult = { identity ->
                                coordinator.dispatchCalculatorAction { copyCanonicalResult(identity) }
                            },
                            onOpenOverlay = { overlay ->
                                coordinator.dispatchCalculatorAction { viewModel.onOpenOverlay(overlay) }
                            },
                            onCloseOverlay = {
                                coordinator.dispatchCalculatorAction { viewModel.onCloseOverlay() }
                            },
                        )
                    }
                    BrandIntroOverlay(
                        snapshot = activeIntroSnapshot,
                        reducedMotion = motionPreference.introReducedMotion,
                        onAttachTextureView = coordinator::bindTextureView,
                        onSkip = coordinator::onUserSkip,
                        onBack = coordinator::onBackPressed,
                        onConfigurationChanged = coordinator::onConfigurationChanged,
                        onHandoffCompleted = coordinator::onHandoffCompleted,
                    )
                }
            }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val coordinator = introCoordinator
        if (coordinator != null && !coordinator.isCalculatorInteractionAllowed) {
            when (
                resolveIntroKeyAction(
                    blocksCalculatorInteraction = true,
                    key = mapAndroidKeyCodeToIntroKeyType(event.keyCode),
                    edge = mapAndroidKeyEventToIntroKeyEdge(event),
                )
            ) {
                IntroKeyAction.DISMISS_SKIP -> {
                    coordinator.onUserSkip()
                    return true
                }
                IntroKeyAction.CONSUME_ONLY -> return true
                IntroKeyAction.PASS_THROUGH -> Unit
            }
        }
        return super.dispatchKeyEvent(event)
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

    private fun mapAndroidKeyCodeToIntroKeyType(keyCode: Int): IntroKeyType = when (keyCode) {
        KeyEvent.KEYCODE_ENTER -> IntroKeyType.ENTER
        KeyEvent.KEYCODE_NUMPAD_ENTER -> IntroKeyType.NUMPAD_ENTER
        KeyEvent.KEYCODE_SPACE -> IntroKeyType.SPACE
        KeyEvent.KEYCODE_DPAD_CENTER -> IntroKeyType.DPAD_CENTER
        KeyEvent.KEYCODE_ESCAPE -> IntroKeyType.ESCAPE
        KeyEvent.KEYCODE_BACK -> IntroKeyType.BACK
        KeyEvent.KEYCODE_VOLUME_UP,
        KeyEvent.KEYCODE_VOLUME_DOWN,
        KeyEvent.KEYCODE_VOLUME_MUTE,
        -> IntroKeyType.SYSTEM_VOLUME
        else -> IntroKeyType.OTHER
    }

    private fun mapAndroidKeyEventToIntroKeyEdge(event: KeyEvent): IntroKeyEdge = when (event.action) {
        KeyEvent.ACTION_DOWN -> IntroKeyEdge.KEY_DOWN
        KeyEvent.ACTION_UP -> if (event.isCanceled) IntroKeyEdge.OTHER else IntroKeyEdge.KEY_UP
        else -> IntroKeyEdge.OTHER
    }

    private data class MotionPreference(
        val themeReducedMotion: Boolean,
        val introReducedMotion: Boolean,
    )

    private companion object {
        const val CLIPBOARD_LABEL = "exact_result"
    }
}
