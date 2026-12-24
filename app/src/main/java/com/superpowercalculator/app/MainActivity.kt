package com.superpowercalculator.app

import android.animation.ValueAnimator
import android.content.ClipData
import android.content.ClipboardManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.ActionMode
import android.view.KeyEvent
import android.view.KeyboardShortcutGroup
import android.view.Menu
import android.view.MenuItem
import android.view.MotionEvent
import android.view.SearchEvent
import android.view.View
import android.view.Window
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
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
    private var windowCallbackController: IntroWindowCallbackController? = null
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
            onSnapshotChanged = { updated ->
                introSnapshot.value = updated
                if (!updated.blocksCalculatorInteraction) {
                    windowCallbackController?.detach()
                }
            },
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
                            onRecallHistory = { entryId, reuse ->
                                coordinator.dispatchCalculatorActionOrDefault(defaultValue = false) {
                                    viewModel.onRecallHistory(entryId, reuse)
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
                            onRecallSavedHistory = { id, expected, reuse ->
                                coordinator.dispatchCalculatorActionOrDefault(defaultValue = false) {
                                    viewModel.onRecallSavedHistory(id, expected, reuse)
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

        if (!coordinator.isCalculatorInteractionAllowed) {
            val callbackController = IntroWindowCallbackController(
                getWindowCallback = { window.callback },
                setWindowCallback = { callback -> window.callback = callback },
                isCalculatorInteractionAllowed = { coordinator.isCalculatorInteractionAllowed },
                resolveKeyAction = { keyCode, action, isCanceled ->
                    resolveIntroAndroidKeyAction(
                        blocksCalculatorInteraction = !coordinator.isCalculatorInteractionAllowed,
                        keyCode = keyCode,
                        action = action,
                        isCanceled = isCanceled,
                    )
                },
                onSkip = coordinator::onUserSkip,
            )
            windowCallbackController = callbackController
            callbackController.installIfObstructed()
        }
    }

    override fun onStop() {
        // Retire any active brand intro overlay before stopping so warm returns open the calculator.
        introCoordinator?.onHostStopped()
        windowCallbackController?.detach()
        // Retire any in-flight work and close contextual overlays on background/rotation.
        if (::viewModel.isInitialized) {
            viewModel.onHostStoppedOrReplaced()
        }
        super.onStop()
    }

    override fun onDestroy() {
        introCoordinator?.onHostDestroyed()
        windowCallbackController?.detach()
        windowCallbackController = null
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

internal fun mapAndroidKeyCodeToIntroKeyType(keyCode: Int): IntroKeyType = when (keyCode) {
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

internal fun mapAndroidKeyActionToIntroKeyEdge(
    action: Int,
    isCanceled: Boolean,
): IntroKeyEdge = when (action) {
    KeyEvent.ACTION_DOWN -> IntroKeyEdge.KEY_DOWN
    KeyEvent.ACTION_UP -> if (isCanceled) IntroKeyEdge.OTHER else IntroKeyEdge.KEY_UP
    else -> IntroKeyEdge.OTHER
}

internal fun resolveIntroAndroidKeyAction(
    blocksCalculatorInteraction: Boolean,
    keyCode: Int,
    action: Int,
    isCanceled: Boolean,
): IntroKeyAction = resolveIntroKeyAction(
    blocksCalculatorInteraction = blocksCalculatorInteraction,
    key = mapAndroidKeyCodeToIntroKeyType(keyCode),
    edge = mapAndroidKeyActionToIntroKeyEdge(action = action, isCanceled = isCanceled),
)

/**
 * Coordinates installation, single-owner cleanup, and non-clobbering restoration of
 * [IntroWindowCallbackAdapter] over the public [Window.setCallback] contract.
 */
internal class IntroWindowCallbackController(
    private val getWindowCallback: () -> Window.Callback?,
    private val setWindowCallback: (Window.Callback?) -> Unit,
    private val isCalculatorInteractionAllowed: () -> Boolean,
    private val resolveKeyAction: (keyCode: Int, action: Int, isCanceled: Boolean) -> IntroKeyAction,
    private val onSkip: () -> Unit,
) {
    private var activeAdapter: IntroWindowCallbackAdapter? = null
    private var detaching: Boolean = false

    val hasActiveAdapter: Boolean
        get() = activeAdapter != null

    fun installIfObstructed(): Boolean {
        if (isCalculatorInteractionAllowed()) {
            return false
        }
        val existingAdapter = activeAdapter
        if (existingAdapter != null) {
            if (existingAdapter.isActive && getWindowCallback() === existingAdapter) {
                // Already installed at the head of the Window callback chain; refuse duplicate wrap.
                return false
            }
            // Retire any stale or externally wrapped adapter before re-evaluating the slot.
            detach()
            if (isCalculatorInteractionAllowed()) {
                return false
            }
        }
        val currentCallback = getWindowCallback()
        if (currentCallback == null) {
            // Fail open if no Window.Callback slot exists so intro cannot trap keyboard access.
            onSkip()
            return false
        }
        if (currentCallback is IntroWindowCallbackAdapter) {
            if (currentCallback.isActive) {
                // Another active IntroWindowCallbackAdapter already guards the slot; refuse nesting.
                return false
            }
            val unwrapped = currentCallback.originalCallback
            if (unwrapped is IntroWindowCallbackAdapter) {
                onSkip()
                return false
            }
            return installOver(unwrapped)
        }
        return installOver(currentCallback)
    }

    private fun installOver(originalCallback: Window.Callback): Boolean {
        val adapter = IntroWindowCallbackAdapter(
            originalCallback = originalCallback,
            shouldInterceptKey = { !isCalculatorInteractionAllowed() },
            resolveKeyAction = resolveKeyAction,
            onSkip = onSkip,
        )
        activeAdapter = adapter
        setWindowCallback(adapter)
        if (activeAdapter !== adapter) {
            // Synchronous settlement detached the adapter during installation; avoid duplicate cleanup.
            adapter.deactivate()
            return false
        }
        if (getWindowCallback() !== adapter) {
            activeAdapter = null
            adapter.deactivate()
            onSkip()
            return false
        }
        if (isCalculatorInteractionAllowed()) {
            detach()
            return false
        }
        return true
    }

    fun detach() {
        if (detaching) {
            activeAdapter?.deactivate()
            return
        }
        detaching = true
        try {
            val adapter = activeAdapter ?: return
            activeAdapter = null
            adapter.deactivate()
            if (getWindowCallback() === adapter) {
                setWindowCallback(adapter.originalCallback)
            }
        } finally {
            detaching = false
        }
    }
}

/**
 * Non-inner public-[Window.Callback] wrapper active strictly during cold-launch intro
 * obstruction. Explicitly delegates all 25 platform methods without holding Activity references
 * and clears its interception closures permanently upon [deactivate].
 */
internal class IntroWindowCallbackAdapter(
    val originalCallback: Window.Callback,
    shouldInterceptKey: () -> Boolean,
    resolveKeyAction: (keyCode: Int, action: Int, isCanceled: Boolean) -> IntroKeyAction,
    onSkip: () -> Unit,
) : Window.Callback {
    private var shouldInterceptKeyRef: (() -> Boolean)? = shouldInterceptKey
    private var resolveKeyActionRef: ((Int, Int, Boolean) -> IntroKeyAction)? = resolveKeyAction
    private var onSkipRef: (() -> Unit)? = onSkip

    val isActive: Boolean
        get() = shouldInterceptKeyRef != null &&
            resolveKeyActionRef != null &&
            onSkipRef != null

    fun deactivate() {
        shouldInterceptKeyRef = null
        resolveKeyActionRef = null
        onSkipRef = null
    }

    override fun dispatchKeyEvent(event: KeyEvent?): Boolean {
        if (event == null) {
            return originalCallback.dispatchKeyEvent(null)
        }
        return handleKeyEventPrimitives(
            keyCode = event.keyCode,
            action = event.action,
            isCanceled = event.isCanceled,
            forwardToOriginal = { originalCallback.dispatchKeyEvent(event) },
        )
    }

    internal fun dispatchKeyEventDescriptor(
        keyCode: Int,
        action: Int,
        isCanceled: Boolean,
        forwardToOriginal: () -> Boolean = { originalCallback.dispatchKeyEvent(null) },
    ): Boolean = handleKeyEventPrimitives(
        keyCode = keyCode,
        action = action,
        isCanceled = isCanceled,
        forwardToOriginal = forwardToOriginal,
    )

    private inline fun handleKeyEventPrimitives(
        keyCode: Int,
        action: Int,
        isCanceled: Boolean,
        forwardToOriginal: () -> Boolean,
    ): Boolean {
        val shouldIntercept = shouldInterceptKeyRef
        val resolve = resolveKeyActionRef
        val skip = onSkipRef
        if (shouldIntercept != null && resolve != null && skip != null && shouldIntercept()) {
            when (resolve(keyCode, action, isCanceled)) {
                IntroKeyAction.DISMISS_SKIP -> {
                    skip()
                    return true
                }
                IntroKeyAction.CONSUME_ONLY -> return true
                IntroKeyAction.PASS_THROUGH -> Unit
            }
        }
        return forwardToOriginal()
    }

    override fun dispatchKeyShortcutEvent(event: KeyEvent?): Boolean =
        originalCallback.dispatchKeyShortcutEvent(event)

    override fun dispatchTouchEvent(event: MotionEvent?): Boolean =
        originalCallback.dispatchTouchEvent(event)

    override fun dispatchTrackballEvent(event: MotionEvent?): Boolean =
        originalCallback.dispatchTrackballEvent(event)

    override fun dispatchGenericMotionEvent(event: MotionEvent?): Boolean =
        originalCallback.dispatchGenericMotionEvent(event)

    override fun dispatchPopulateAccessibilityEvent(event: AccessibilityEvent?): Boolean =
        originalCallback.dispatchPopulateAccessibilityEvent(event)

    override fun onCreatePanelView(featureId: Int): View? =
        originalCallback.onCreatePanelView(featureId)

    override fun onCreatePanelMenu(featureId: Int, menu: Menu): Boolean =
        originalCallback.onCreatePanelMenu(featureId, menu)

    override fun onPreparePanel(featureId: Int, view: View?, menu: Menu): Boolean =
        originalCallback.onPreparePanel(featureId, view, menu)

    override fun onMenuOpened(featureId: Int, menu: Menu): Boolean =
        originalCallback.onMenuOpened(featureId, menu)

    override fun onMenuItemSelected(featureId: Int, item: MenuItem): Boolean =
        originalCallback.onMenuItemSelected(featureId, item)

    override fun onWindowAttributesChanged(attrs: WindowManager.LayoutParams?) {
        originalCallback.onWindowAttributesChanged(attrs)
    }

    override fun onContentChanged() {
        originalCallback.onContentChanged()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        originalCallback.onWindowFocusChanged(hasFocus)
    }

    override fun onAttachedToWindow() {
        originalCallback.onAttachedToWindow()
    }

    override fun onDetachedFromWindow() {
        originalCallback.onDetachedFromWindow()
    }

    override fun onPanelClosed(featureId: Int, menu: Menu) {
        originalCallback.onPanelClosed(featureId, menu)
    }

    override fun onSearchRequested(): Boolean =
        originalCallback.onSearchRequested()

    override fun onSearchRequested(searchEvent: SearchEvent?): Boolean =
        originalCallback.onSearchRequested(searchEvent)

    override fun onWindowStartingActionMode(callback: ActionMode.Callback?): ActionMode? =
        originalCallback.onWindowStartingActionMode(callback)

    override fun onWindowStartingActionMode(callback: ActionMode.Callback?, type: Int): ActionMode? =
        originalCallback.onWindowStartingActionMode(callback, type)

    override fun onActionModeStarted(mode: ActionMode?) {
        originalCallback.onActionModeStarted(mode)
    }

    override fun onActionModeFinished(mode: ActionMode?) {
        originalCallback.onActionModeFinished(mode)
    }

    override fun onProvideKeyboardShortcuts(
        data: MutableList<KeyboardShortcutGroup>?,
        menu: Menu?,
        deviceId: Int,
    ) {
        originalCallback.onProvideKeyboardShortcuts(data, menu, deviceId)
    }

    override fun onPointerCaptureChanged(hasCapture: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            originalCallback.onPointerCaptureChanged(hasCapture)
        }
    }
}
