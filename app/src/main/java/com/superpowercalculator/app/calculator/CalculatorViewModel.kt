package com.superpowercalculator.app.calculator

import android.app.Application
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import com.superpowercalculator.math.contracts.BindingSlot

/**
 * Activity-scoped in-memory lifecycle owner for the calculator session.
 *
 * The editor and result stay in memory. Only explicitly enabled history is persisted
 * by a process-owned separate IO coordinator. Process death starts a clean draft.
 */
class CalculatorViewModel(application: Application) : AndroidViewModel(application) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val persistence = AndroidHistoryOwner.get(application)
    internal val controller: CalculationSessionController = CalculationSessionController(
        engine = RealExactEngineAdapter(),
        dispatcher = BoundedCalculationExecutor(),
        mainPoster = MainThreadPoster { action -> mainHandler.post(action) },
        persistencePermit = persistence::admissionPermit,
        onPersistableHistory = persistence::accept,
        extendedPersistencePermit = persistence::extendedAdmissionPermit,
    )

    private val _uiState = mutableStateOf(controller.currentState)
    val uiState: State<CalculationUiState> get() = _uiState

    private val stateListener: (CalculationUiState) -> Unit = { updated ->
        _uiState.value = updated
    }

    private val _historyPersistence = mutableStateOf(persistence.ui)
    internal val historyPersistence: State<HistoryPersistenceUi> get() = _historyPersistence
    private val persistenceListener: (HistoryPersistenceUi) -> Unit = { _historyPersistence.value = it }

    init {
        controller.addListener(stateListener)
        persistence.addListener(persistenceListener)
    }

    fun onKeypadPress(key: KeypadKey) = controller.onKeypadPress(key)
    fun onUseLiveValues() = controller.onUseLiveValues()

    fun onMemoryStore(expected: VisibleResultContext) = controller.onMemoryStore(expected)

    fun onMemoryAdd(expected: VisibleResultContext) = controller.onMemoryAdd(expected)

    fun onMemorySubtract(expected: VisibleResultContext) = controller.onMemorySubtract(expected)

    fun onMemoryClear() = controller.onMemoryClear()

    fun onVariableRecall(slot: BindingSlot) = controller.onVariableRecall(slot)

    fun onVariableStore(slot: BindingSlot, expected: VisibleResultContext) =
        controller.onVariableStore(slot, expected)

    fun onVariableClear(slot: BindingSlot) = controller.onVariableClear(slot)

    fun onExternalTextChange(input: EditorInput) =
        controller.onExternalTextChange(
            candidateText = input.text,
            selectionStart = input.selectionStart,
            selectionEnd = input.selectionEnd,
            inputEpoch = input.epoch,
            composition = input.composition,
            selectionRevision = input.selectionRevision,
        )

    fun onClear() = controller.onClear()

    fun onUndo() = controller.onUndo()

    fun onRedo() = controller.onRedo()

    internal fun onRecallHistory(id: Long, reuse: HistoryReuse): Boolean = when (reuse) {
        HistoryReuse.REPLAY -> controller.onRecallHistory(id)
        HistoryReuse.EDIT -> controller.onEditHistory(id)
    }

    fun onClearHistory() = controller.onClearHistory()

    internal fun onHistoryPersistenceAction(action: HistoryPersistenceAction, expected: HistoryPersistenceUi) {
        if (controller.currentState.activeOverlay == ContextualView.HISTORY) persistence.action(action, expected)
    }

    internal fun onRecallSavedHistory(
        id: java.util.UUID,
        expected: HistoryPersistenceUi,
        reuse: HistoryReuse,
    ): Boolean {
        val record = persistence.recall(id, expected) ?: return false
        return when (reuse) {
            HistoryReuse.REPLAY -> controller.onRecallStoredHistory(record)
            HistoryReuse.EDIT -> controller.onEditStoredHistory(record)
        }
    }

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
        persistence.removeListener(persistenceListener)
        controller.removeListener(stateListener)
        controller.dispose()
        super.onCleared()
    }
}
