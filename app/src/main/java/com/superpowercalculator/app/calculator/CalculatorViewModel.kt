package com.superpowercalculator.app.calculator

import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel

/**
 * Activity-scoped in-memory lifecycle owner for the calculator session.
 *
 * Stores NO expression, result, or clipboard data in SavedStateHandle, Bundles,
 * SharedPreferences, or disk. Process death starts with a clean empty draft; rotation
 * retains the session while retiring any in-flight calculation cleanly.
 */
class CalculatorViewModel : ViewModel() {
    private val mainHandler = Handler(Looper.getMainLooper())
    internal val controller: CalculationSessionController = CalculationSessionController(
        engine = RealExactEngineAdapter(),
        dispatcher = BoundedCalculationExecutor(),
        mainPoster = MainThreadPoster { action -> mainHandler.post(action) },
    )

    private val _uiState = mutableStateOf(controller.currentState)
    val uiState: State<CalculationUiState> get() = _uiState

    private val stateListener: (CalculationUiState) -> Unit = { updated ->
        _uiState.value = updated
    }

    init {
        controller.addListener(stateListener)
    }

    fun onKeypadPress(key: KeypadKey) = controller.onKeypadPress(key)

    fun onExternalTextChange(input: EditorInput) =
        controller.onExternalTextChange(
            candidateText = input.text,
            selectionStart = input.selectionStart,
            selectionEnd = input.selectionEnd,
            inputEpoch = input.epoch,
            composition = input.composition,
        )

    fun onClear() = controller.onClear()

    fun onUndo() = controller.onUndo()

    fun onRedo() = controller.onRedo()

    fun onRecallHistory(id: Long) = controller.onRecallHistory(id)

    fun onClearHistory() = controller.onClearHistory()

    fun onCalculate() = controller.onCalculate()

    fun onRequestRepresentation(representation: com.superpowercalculator.math.contracts.ExactRepresentation) =
        controller.onRequestRepresentation(representation)

    fun onRequireCheck() = controller.onRequireCheck()

    fun onCalculateWithOptionalCheck() = controller.onCalculateWithOptionalCheck()

    fun onRetry() = controller.onRetry()

    fun onCancel() = controller.onCancel()

    fun onHostStoppedOrReplaced() = controller.onHostStoppedOrReplaced()

    fun onOpenOverlay(overlay: ContextualView) = controller.onOpenOverlay(overlay)

    fun onCloseOverlay() = controller.onCloseOverlay()

    fun currentCopyPayload(expectedIdentity: RequestIdentity? = null): String? =
        controller.currentCopyPayload(expectedIdentity)

    fun onCopyAttemptCompleted(succeeded: Boolean) = controller.onCopyAttemptCompleted(succeeded)

    override fun onCleared() {
        controller.removeListener(stateListener)
        controller.dispose()
        super.onCleared()
    }
}
