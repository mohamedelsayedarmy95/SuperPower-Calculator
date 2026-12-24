package com.superpowercalculator.app.calculator

import com.superpowercalculator.math.contracts.BindingOrigin
import com.superpowercalculator.math.contracts.BindingOriginKind
import com.superpowercalculator.math.contracts.BindingSlot
import com.superpowercalculator.math.contracts.Budget
import com.superpowercalculator.math.contracts.ContractVersions
import com.superpowercalculator.math.contracts.ExactBinding
import com.superpowercalculator.math.contracts.ExactBindingSnapshot
import com.superpowercalculator.math.contracts.ExactRequestProfile
import com.superpowercalculator.math.contracts.Rational
import com.superpowercalculator.math.contracts.VerificationDisposition
import com.superpowercalculator.math.contracts.VerificationScope
import com.superpowercalculator.math.contracts.ExactRepresentation
import com.superpowercalculator.math.contracts.VerificationRequirement
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.SynchronousQueue
import java.util.concurrent.ThreadFactory
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/**
 * Bounded background worker dispatcher. Returns false immediately when all worker slots
 * are occupied instead of queueing or running on the caller thread.
 */
interface CalculationDispatcher {
    fun submit(task: Runnable): Boolean
    fun shutdown()
}

/**
 * Production CPU worker pool: two fixed workers, direct handoff via [SynchronousQueue],
 * zero queued evaluations, and [ThreadPoolExecutor.AbortPolicy] (never CallerRunsPolicy).
 */
class BoundedCalculationExecutor(
    private val maxWorkers: Int = MAX_WORKERS,
) : CalculationDispatcher {
    private val threadCounter = AtomicInteger(1)
    private val executor = ThreadPoolExecutor(
        maxWorkers,
        maxWorkers,
        0L,
        TimeUnit.MILLISECONDS,
        SynchronousQueue(),
        ThreadFactory { runnable ->
            Thread(runnable, "superpower-calc-worker-${threadCounter.getAndIncrement()}").apply {
                isDaemon = true
            }
        },
        ThreadPoolExecutor.AbortPolicy(),
    )

    override fun submit(task: Runnable): Boolean {
        if (executor.isShutdown) return false
        return try {
            executor.execute(task)
            true
        } catch (_: RejectedExecutionException) {
            false
        }
    }

    override fun shutdown() {
        executor.shutdownNow()
    }

    val activeCount: Int get() = executor.activeCount
    val isShutdown: Boolean get() = executor.isShutdown

    companion object {
        const val MAX_WORKERS = 2
    }
}

/**
 * Serializes worker completion delivery onto the main thread.
 */
fun interface MainThreadPoster {
    fun post(action: Runnable)
}

sealed class CalculationOutcome {
    data object Empty : CalculationOutcome()
    data object Editing : CalculationOutcome()

    data class Running(
        val identity: RequestIdentity,
        val representation: ExactRepresentation,
        val verificationRequirement: VerificationRequirement,
        /** Set only while an internal memory update runs in place of a calculation. */
        val memoryActionId: Long? = null,
    ) : CalculationOutcome()

    data class Exact(
        val result: AcceptedExactResult,
    ) : CalculationOutcome()

    data class Failure(
        val failure: AcceptedFailure,
    ) : CalculationOutcome()

    data class Cancelled(
        val identity: RequestIdentity,
        val representation: ExactRepresentation,
        val verificationRequirement: VerificationRequirement,
    ) : CalculationOutcome()

    /**
     * Application scheduler refused admission because both worker slots were occupied.
     * Deliberately distinct from an engine [com.superpowercalculator.math.contracts.LimitBreach].
     */
    data class Busy(
        val representation: ExactRepresentation,
        val verificationRequirement: VerificationRequirement,
    ) : CalculationOutcome()
}

data class EditorComposition(val start: Int, val end: Int)

data class EditorInput(
    val epoch: Long,
    val text: String,
    val selectionStart: Int,
    val selectionEnd: Int,
    val composition: EditorComposition?,
    /** Non-null for a selection-only action against a particular displayed draft. */
    val selectionRevision: Long? = null,
)

private data class CalculationIntent(
    val representation: ExactRepresentation = ExactRepresentation.FRACTION,
    val verificationRequirement: VerificationRequirement = VerificationRequirement.OPTIONAL,
)

/**
 * Presentation plus one bounded, immediate exact premise. Never an authentication token.
 * Only the session's current accepted worker result may mint the live slot.
 * Text is the worker's precomputed exact representation, never an operand.
 */
@ConsistentCopyVisibility
data class CapturedAns internal constructor(
    val binding: ExactBinding,
    val displayText: String,
) {
    init {
        require(binding.slot == BindingSlot.ANS)
        require(displayText.isNotEmpty() && displayText.length <= Budget.MAX_RESULT_UNITS)
    }

    val originChecked: Boolean
        get() = binding.origin.disposition == VerificationDisposition.VERIFIED_EXACT
}

/**
 * The raw characters select a profile: a name character asks for captured values, and an
 * Arabic-Indic digit asks for the localized grammar. The mathematical lexer alone validates syntax.
 */
internal fun requestProfileFor(text: String): ExactRequestProfile {
    val named = text.any { it in 'A'..'Z' || it in 'a'..'z' || it == '_' }
    val localized = text.any { it in '\u0660'..'\u0669' }
    return when {
        named && localized -> ExactRequestProfile.BOUND_LOCALIZED
        named -> ExactRequestProfile.BOUND
        localized -> ExactRequestProfile.LITERAL_LOCALIZED
        else -> ExactRequestProfile.LITERAL
    }
}

/** The origin identifier of every premise read from saved history; it names no earlier request. */
private const val SAVED_PREMISE_SOURCE_ID = "saved-history"

/** [capturedValues] is the display form of exactly the premises in [bindings]. */
private class CapturedInput(
    val expression: String,
    val profile: ExactRequestProfile,
    val bindings: ExactBindingSnapshot?,
    val capturedValues: List<CapturedValue>,
) {
    init {
        require(profile.acceptsBindings == (bindings != null))
        require(capturedValues.map { it.binding } == bindings?.entries.orEmpty())
    }

    /** The captured values named by [evidence], or null if any entry differs from its capture. */
    fun referencedBy(evidence: ExactBindingSnapshot): List<CapturedValue>? {
        val captured = bindings ?: return null
        if (evidence.size == 0) return null
        for (entry in evidence.entries) {
            // Captured values cannot hold a zero baseline; refuse it here as well, so ordinary
            // acceptance never depends on that alone.
            if (entry.origin.kind == BindingOriginKind.EMPTY_MEMORY_ZERO_BASELINE ||
                captured[entry.slot] != entry
            ) return null
        }
        return capturedValues.filter { evidence[it.slot] != null }
    }
}

/** Main-thread-only owner of one deliberate intent, independent of worker attempts. */
private class LogicalCalculation(
    val id: Long,
    val input: CapturedInput,
    val replay: Boolean,
    // Null records a denied admission. Retry and refresh must never ask again for this intent.
    val originalPersistencePermit: Any?,
) {
    var accepted = false
    var historyRevoked = false

    /** An explicit change to a live value ends refresh, check and retry of this intent. */
    var authorityRevoked = false

    /** Premises named by the accepted evidence; null until the first acceptance. */
    var referencedValues: List<CapturedValue>? = null

    val disclosedValues: List<CapturedValue> get() = referencedValues ?: input.capturedValues
}

/**
 * One memory addition or subtraction in flight. [snapshot] carries both exact premises, and
 * [visible] is the committed result shown again when the action ends.
 */
private class PendingMemoryAction(
    val id: Long,
    val snapshot: CalculationSnapshot,
    val visible: AcceptedExactResult,
    val memoryPresent: Boolean,
    val memoryGeneration: Long,
    val bankGeneration: Long,
)

/**
 * What a store or memory-arithmetic control was showing when it was drawn. The controller acts
 * only if all of it still holds, so a delayed tap cannot reach a different result, host or bank.
 */
data class VisibleResultContext(
    val identity: RequestIdentity,
    val hostEpoch: Long,
    val bankGeneration: Long,
)

data class EditorNotice(
    val id: Long,
    val reason: EditRejectionReason,
    val attemptedUtf16Length: Int? = null,
)

enum class ClipboardStatus {
    COPIED,
    FAILED,
}

data class ClipboardFeedback(
    val id: Long,
    val status: ClipboardStatus,
)

enum class ContextualView {
    NONE,
    INPUT_RULES,
    HISTORY,
    CHECK_DETAILS,
    FULL_RESULT_READER,
    LIMIT_DETAILS,
    VARIABLES,
}

enum class AnnouncementKind {
    EXACT_CHECKED,
    EXACT_UNCHECKED,
    FAILURE,
    CANCELLED,
    BUSY,
    COPIED,
    COPY_FAILED,
    EDITOR_REJECTED,
    EXACT_CHECKED_WITH_BINDINGS,
    EXACT_UNCHECKED_WITH_BINDINGS,
    MEMORY_STORED,
    MEMORY_UPDATED,
    MEMORY_CLEARED,
    VARIABLE_STORED,
    VARIABLE_CLEARED,
    MEMORY_FAILED,
}

/** Outcome of an explicit memory or variable action, separate from the calculation's outcome. */
enum class MemoryStatus(val announcement: AnnouncementKind) {
    MEMORY_STORED(AnnouncementKind.MEMORY_STORED),
    MEMORY_UPDATED(AnnouncementKind.MEMORY_UPDATED),
    MEMORY_CLEARED(AnnouncementKind.MEMORY_CLEARED),
    VARIABLE_STORED(AnnouncementKind.VARIABLE_STORED),
    VARIABLE_CLEARED(AnnouncementKind.VARIABLE_CLEARED),
    FAILED(AnnouncementKind.MEMORY_FAILED),
    CANCELLED(AnnouncementKind.CANCELLED),
    BUSY(AnnouncementKind.BUSY),
}

/** Visible status of the latest memory or variable action, until the next edit or action. */
data class MemoryNotice(
    val id: Long,
    val status: MemoryStatus,
    val slot: BindingSlot,
    val messageKey: MessageKey? = null,
)

data class AccessibilityAnnouncement(
    val id: Long,
    val kind: AnnouncementKind,
    val messageKey: MessageKey? = null,
    val editRejectionReason: EditRejectionReason? = null,
)

/**
 * Single immutable state snapshot rendered by the Instrument UI.
 * Holds zero Android Context, zero persisted handles, and zero raw formatting secrets.
 */
data class CalculationUiState(
    val sessionId: Long,
    val hostEpoch: Long = 0L,
    val revision: Long = 0L,
    val draft: ExpressionDraft = ExpressionDraft(),
    // An IME callback may update only the editor binding that produced it.
    val editorInputEpoch: Long = 0L,
    val editorComposition: EditorComposition? = null,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val historyEntries: List<CalculationHistoryEntry> = emptyList(),
    val outcome: CalculationOutcome = CalculationOutcome.Empty,
    val editorNotice: EditorNotice? = null,
    val clipboardFeedback: ClipboardFeedback? = null,
    val activeOverlay: ContextualView = ContextualView.NONE,
    val announcement: AccessibilityAnnouncement? = null,
    val ansAvailable: Boolean = false,
    val capturedAns: CapturedAns? = null,
    val ansIsCaptured: Boolean = false,
    val frozenReplay: Boolean = false,
    val replayDiscarded: Boolean = false,
    /** The live bank in canonical slot order. An absent slot is missing, never zero. */
    val liveValues: List<CapturedValue> = emptyList(),
    /** Premises of the accepted result or frozen replay; empty for a live, unaccepted draft. */
    val capturedValues: List<CapturedValue> = emptyList(),
    /** Non-null exactly when a store, M+ or M− would be admitted now. */
    val visibleResultContext: VisibleResultContext? = null,
    /** False when an explicit live-value change ended refresh, check and retry. */
    val recoveryAvailable: Boolean = false,
    val memoryNotice: MemoryNotice? = null,
) {
    fun liveValue(slot: BindingSlot): CapturedValue? = liveValues.firstOrNull { it.slot == slot }
    val isMemoryActionRunning: Boolean
        get() = (outcome as? CalculationOutcome.Running)?.memoryActionId != null
    val boundDraft: Boolean get() = requestProfileFor(draft.text).acceptsBindings
    val isRunning: Boolean get() = outcome is CalculationOutcome.Running
    val canClear: Boolean get() = !draft.isEmpty || outcome !is CalculationOutcome.Empty
    val canCalculate: Boolean
        get() {
            if (isRunning) return false
            if (draft.isEmpty) return false
            val currentFailure = outcome as? CalculationOutcome.Failure
            if (currentFailure != null && currentFailure.failure.requiresEditBeforeRetry) {
                return false
            }
            return true
        }

    val activeDiagnosticSpan: ValidatedSpan?
        get() = (outcome as? CalculationOutcome.Failure)?.failure?.span
}

/**
 * Main-thread-serialized session controller owning one [CalculatorEngine] and one
 * [CalculationDispatcher]. Implements identity-based latest-wins publication across
 * `(sessionId, hostEpoch, revision, requestId, sourceId)`.
 */
class CalculationSessionController(
    private val engine: CalculatorEngine = RealExactEngineAdapter(),
    private val dispatcher: CalculationDispatcher = BoundedCalculationExecutor(),
    private val mainPoster: MainThreadPoster,
    private val budgetProvider: () -> Budget = { Budget() },
    sessionId: Long = NEXT_SESSION_ID.getAndIncrement(),
    private val persistencePermit: () -> Any? = { null },
    private val onPersistableHistory: (Any, CalculationHistoryEntry, DurableHistoryWrite) -> Unit = { _, _, _ -> },
    /** Admission for calculations that only the newer saved-history format can hold. */
    private val extendedPersistencePermit: () -> Any? = { null },
) {
    private var state: CalculationUiState = CalculationUiState(sessionId = sessionId)
    private var intent = CalculationIntent()
    private val editJournal = DraftEditJournal()
    private val history = SessionCalculationHistory()
    private val bank = LiveValueBank()
    private var pendingMemory: PendingMemoryAction? = null
    private var pendingReplay: CapturedInput? = null
    private var logical: LogicalCalculation? = null
    private var nextLogicalId: Long = 1L
    private var activeHistoryRequest: RequestIdentity? = null
    private var nextRequestId: Long = 1L
    private var nextEventId: Long = 1L
    private var activeToken: AtomicCancellationToken? = null
    private var activeIdentity: RequestIdentity? = null
    private var disposed: Boolean = false
    private val listeners = LinkedHashSet<(CalculationUiState) -> Unit>()

    val currentState: CalculationUiState get() = state

    fun addListener(listener: (CalculationUiState) -> Unit) {
        listeners.add(listener)
        listener(state)
    }

    fun removeListener(listener: (CalculationUiState) -> Unit) {
        listeners.remove(listener)
    }

    fun onKeypadPress(key: KeypadKey) {
        if (disposed || (key == KeypadKey.ANS && bank[BindingSlot.ANS] == null)) return
        if (key == KeypadKey.MEM && !canRecall(BindingSlot.MEM)) return
        val outcome = if (key == KeypadKey.BACKSPACE) {
            ExpressionEdit.deleteBackward(state.draft)
        } else {
            ExpressionEdit.insertAtSelection(state.draft, key.insertedText.orEmpty())
        }
        applyEditOutcome(outcome)
    }

    /** Inserts the variable's name, which the next calculation captures as an exact value. */
    fun onVariableRecall(slot: BindingSlot) {
        if (disposed || !isVariable(slot) || !canRecall(slot)) return
        applyEditOutcome(ExpressionEdit.insertAtSelection(state.draft, slot.spelling))
    }

    fun onMemoryStore(expected: VisibleResultContext) =
        storeVisibleResult(BindingSlot.MEM, expected, MemoryStatus.MEMORY_STORED)

    fun onVariableStore(slot: BindingSlot, expected: VisibleResultContext) {
        if (isVariable(slot)) storeVisibleResult(slot, expected, MemoryStatus.VARIABLE_STORED)
    }

    fun onMemoryClear() = clearLiveValue(BindingSlot.MEM, MemoryStatus.MEMORY_CLEARED)

    fun onVariableClear(slot: BindingSlot) {
        if (isVariable(slot)) clearLiveValue(slot, MemoryStatus.VARIABLE_CLEARED)
    }

    fun onMemoryAdd(expected: VisibleResultContext) = updateMemory(MemoryOperation.ADD, expected)

    fun onMemorySubtract(expected: VisibleResultContext) = updateMemory(MemoryOperation.SUBTRACT, expected)

    fun onInsertText(text: String) {
        if (disposed) return
        applyEditOutcome(ExpressionEdit.insertAtSelection(state.draft, text))
    }

    fun onExternalTextChange(
        candidateText: String,
        selectionStart: Int,
        selectionEnd: Int,
        inputEpoch: Long = state.editorInputEpoch,
        composition: EditorComposition? = null,
        selectionRevision: Long? = null,
    ) {
        if (disposed || inputEpoch != state.editorInputEpoch) return
        // An IME edit can change the text within the same editor epoch. A semantic selection
        // action for an older draft must never restore that text as an edit.
        if (selectionRevision != null &&
            (selectionRevision != state.revision || candidateText != state.draft.text)
        ) return
        val outcome = ExpressionEdit.applyExternalEdit(
            current = state.draft,
            candidateText = candidateText,
            candidateSelectionStart = selectionStart,
            candidateSelectionEnd = selectionEnd,
        )
        val validComposition = composition?.takeIf {
            it.start in 0..candidateText.length && it.end in 0..candidateText.length && it.start != it.end
        }
        applyEditOutcome(outcome, fromIme = true, composition = validComposition)
    }

    fun onClear() {
        if (disposed) return
        editJournal.recordChange(state.draft, ExpressionDraft())
        logical = null
        pendingReplay = null
        retireInFlight("clear")
        intent = CalculationIntent()
        val nextRevision = state.revision + 1L
        publish(
            state.copy(
                revision = nextRevision,
                draft = ExpressionDraft(),
                replayDiscarded = false,
                editorInputEpoch = state.editorInputEpoch + 1L,
                editorComposition = null,
                outcome = CalculationOutcome.Empty,
                announcement = null,
                editorNotice = null,
                memoryNotice = null,
                clipboardFeedback = null,
                activeOverlay = if (state.activeOverlay == ContextualView.INPUT_RULES) {
                    ContextualView.INPUT_RULES
                } else {
                    ContextualView.NONE
                },
            ),
        )
    }

    /** Undo and redo restore editor snapshots, never previous calculation authority. */
    fun onUndo() {
        if (disposed) return
        val target = editJournal.undo(state.draft) ?: return
        restoreEditedDraft(target, state.editorInputEpoch + 1L, null)
    }

    fun onRedo() {
        if (disposed) return
        val target = editJournal.redo(state.draft) ?: return
        restoreEditedDraft(target, state.editorInputEpoch + 1L, null)
    }

    /**
     * Shared Calculate/Enter/IME action. An unchanged draft keeps its last dispatched intent.
     * A text edit or Clear starts a new intent. Duplicate taps while running are ignored.
     */
    fun onCalculate() {
        if (disposed) return
        if (!state.canCalculate) return
        // A successful result followed by Calculate is a new deliberate intent.
        // Busy, cancelled, failed and host-retired attempts keep their original capture.
        // An intent whose authority ended captures live values again.
        if (logical?.authorityRevoked != false || state.outcome is CalculationOutcome.Exact) {
            val startingState = state
            val previousCalculation = logical
            val replayInput = pendingReplay
            val input = replayInput ?: liveInput(startingState.draft.text)
            val permit = if (input.profile == ExactRequestProfile.LITERAL) {
                persistencePermit()
            } else {
                extendedPersistencePermit()
            }
            // Settling storage can publish synchronously. Do not replace work started in that callback.
            if (disposed || state !== startingState || logical !== previousCalculation) return
            logical = LogicalCalculation(nextLogicalId++, input, replayInput != null, permit)
            pendingReplay = null
        }
        dispatchEvaluation(
            representation = intent.representation,
            verificationRequirement = intent.verificationRequirement,
        )
    }

    /**
     * Explicit user representation request ("Show decimal" / "Show fraction").
     * Always dispatches a fresh engine evaluation and clears old result/badge authority immediately.
     */
    fun onRequestRepresentation(target: ExactRepresentation) {
        if (disposed) return
        if (state.isRunning || state.draft.isEmpty) return
        val verification = when (val current = state.outcome) {
            is CalculationOutcome.Exact -> {
                if (current.result.display.isInteger) return
                current.result.verificationRequirement
            }
            is CalculationOutcome.Failure -> {
                if (target != ExactRepresentation.FRACTION) return
                if (RecoveryAction.ShowFraction !in current.failure.recoveryActions) return
                current.failure.verificationRequirement
            }
            else -> return
        }
        dispatchEvaluation(
            representation = target,
            verificationRequirement = verification,
            // Fraction recovery of a failed deliberate intent can be its first acceptance.
            // Refresh of an already accepted intent can never mint again.
            mayPublishAns = state.outcome is CalculationOutcome.Failure,
        )
    }

    /**
     * Explicit "Require a check" action from an unchecked Exact result or Inconclusive failure.
     */
    fun onRequireCheck() {
        if (disposed) return
        if (state.isRunning || state.draft.isEmpty) return
        val representation = when (val current = state.outcome) {
            is CalculationOutcome.Exact -> {
                if (current.result.display.checkSummary.isChecked) return
                current.result.display.representation
            }
            is CalculationOutcome.Failure -> {
                if (RecoveryAction.RequireCheck !in current.failure.recoveryActions) return
                current.failure.representation
            }
            else -> return
        }
        dispatchEvaluation(
            representation = representation,
            verificationRequirement = VerificationRequirement.REQUIRED,
        )
    }

    /**
     * Explicit, separately labelled "Calculate with an optional check" recovery from Inconclusive.
     */
    fun onCalculateWithOptionalCheck() {
        if (disposed) return
        if (state.isRunning || state.draft.isEmpty) return
        val current = state.outcome as? CalculationOutcome.Failure ?: return
        if (RecoveryAction.CalculateWithOptionalCheck !in current.failure.recoveryActions) return
        dispatchEvaluation(
            representation = current.failure.representation,
            verificationRequirement = VerificationRequirement.OPTIONAL,
        )
    }

    /**
     * Explicit Retry retaining the prior attempt's representation and verification requirement.
     */
    fun onRetry() {
        if (disposed) return
        if (state.isRunning || state.draft.isEmpty) return
        val (representation, verification) = when (val current = state.outcome) {
            is CalculationOutcome.Cancelled -> current.representation to current.verificationRequirement
            is CalculationOutcome.Busy -> current.representation to current.verificationRequirement
            is CalculationOutcome.Failure -> {
                if (RecoveryAction.Retry !in current.failure.recoveryActions) return
                if (current.failure.requiresEditBeforeRetry) return
                current.failure.representation to current.failure.verificationRequirement
            }
            else -> return
        }
        dispatchEvaluation(
            representation = representation,
            verificationRequirement = verification,
        )
    }

    /**
     * Explicit user Cancel while running. Immediately invalidates UI authority and announces once.
     */
    fun onCancel() {
        if (disposed) return
        val running = state.outcome as? CalculationOutcome.Running ?: return
        val memory = pendingMemory
        retireInFlight("user_cancel")
        if (memory != null) {
            publishMemoryNotice(MemoryStatus.CANCELLED, BindingSlot.MEM, outcome = restoredOutcome(memory))
            return
        }
        publish(
            state.copy(
                outcome = CalculationOutcome.Cancelled(
                    identity = running.identity,
                    representation = running.representation,
                    verificationRequirement = running.verificationRequirement,
                ),
                clipboardFeedback = null,
                announcement = AccessibilityAnnouncement(
                    id = nextEventId++,
                    kind = AnnouncementKind.CANCELLED,
                ),
            ),
        )
    }

    /**
     * Called when the Activity host stops, rotates, or is replaced.
     * Advances [CalculationUiState.hostEpoch], silently retires any in-flight evaluation
     * without automatic restart, closes contextual views, and preserves an already-committed
     * result for the retained draft.
     */
    fun onHostStoppedOrReplaced() {
        if (disposed) return
        val nextEpoch = state.hostEpoch + 1L
        val memory = pendingMemory
        val wasRunning = state.outcome is CalculationOutcome.Running
        if (wasRunning) {
            retireInFlight("host_change")
        }
        val nextOutcome = when {
            memory != null -> restoredOutcome(memory)
            wasRunning -> uncalculatedOutcome()
            else -> state.outcome
        }
        publish(
            state.copy(
                hostEpoch = nextEpoch,
                editorInputEpoch = state.editorInputEpoch + 1L,
                editorComposition = null,
                outcome = nextOutcome,
                activeOverlay = ContextualView.NONE,
                editorNotice = null,
                memoryNotice = null,
                clipboardFeedback = null,
                announcement = null,
            ),
        )
    }

    fun onOpenOverlay(overlay: ContextualView) {
        if (disposed) return
        val allowed = when (overlay) {
            ContextualView.NONE -> true
            ContextualView.INPUT_RULES, ContextualView.HISTORY, ContextualView.VARIABLES -> true
            ContextualView.CHECK_DETAILS,
            ContextualView.FULL_RESULT_READER,
            -> state.outcome is CalculationOutcome.Exact
            ContextualView.LIMIT_DETAILS ->
                (state.outcome as? CalculationOutcome.Failure)?.failure?.limitDetail != null
        }
        if (!allowed || state.activeOverlay == overlay) return
        publish(
            state.copy(
                activeOverlay = overlay,
                editorInputEpoch = state.editorInputEpoch + 1L,
                editorComposition = null,
            ),
        )
    }

    fun onCloseOverlay() {
        if (disposed) return
        if (state.activeOverlay == ContextualView.NONE) return
        publish(state.copy(activeOverlay = ContextualView.NONE))
    }

    /**
     * Recall source, request options and any frozen premise, never a historical answer.
     * Even recalling identical text creates a fresh revision requiring explicit Calculate.
     */
    fun onRecallHistory(id: Long): Boolean {
        if (disposed || state.activeOverlay != ContextualView.HISTORY) return false
        val entry = history.find(id) ?: return false
        return recallExpression(
            entry.rawExpression, entry.representation, entry.verificationRequirement,
            entry.versions, entry.capturedValues,
        )
    }

    /**
     * Replays a saved record against its own saved premises. The file is untrusted, so each
     * premise is captured as [BindingOriginKind.HISTORICAL_UNTRUSTED] whatever the record claims.
     */
    internal fun onRecallStoredHistory(record: StoredHistoryRecord): Boolean {
        if (disposed || state.activeOverlay != ContextualView.HISTORY) return false
        if (!ExactHistoryCodec.isValid(record)) return false
        val captured = record.premises.map { premise ->
            CapturedValue(
                ExactBinding(
                    premise.slot, premise.value,
                    BindingOrigin(
                        BindingOriginKind.HISTORICAL_UNTRUSTED, SAVED_PREMISE_SOURCE_ID, record.versions,
                        VerificationDisposition.NOT_CHECKED, VerificationScope.NONE,
                    ),
                ),
                premise.value.toString(),
            )
        }
        return recallExpression(
            record.expression, record.representation, record.verificationRequirement, record.versions, captured,
        )
    }

    /**
     * Copies a past expression into the editor as a new draft. The entry itself never changes, and
     * its premises are left behind: a name in the new draft reads the live value when calculated.
     */
    fun onEditHistory(id: Long): Boolean {
        if (disposed || state.activeOverlay != ContextualView.HISTORY) return false
        val entry = history.find(id) ?: return false
        return startDraftFromHistory(
            entry.rawExpression, entry.representation, entry.verificationRequirement, entry.versions, replay = null,
        )
    }

    internal fun onEditStoredHistory(record: StoredHistoryRecord): Boolean =
        ExactHistoryCodec.isValid(record) && startDraftFromHistory(
            record.expression, record.representation, record.verificationRequirement, record.versions, replay = null,
        )

    private fun recallExpression(
        expression: String,
        representation: ExactRepresentation,
        verification: VerificationRequirement,
        versions: ContractVersions,
        captured: List<CapturedValue>,
    ): Boolean {
        val profile = ExactRequestProfile.of(versions) ?: return false
        if (profile.acceptsBindings != captured.isNotEmpty()) return false
        return startDraftFromHistory(
            expression, representation, verification, versions,
            replay = CapturedInput(
                expression, profile, captured.toBindingSnapshot().takeIf { profile.acceptsBindings }, captured,
            ),
        )
    }

    private fun startDraftFromHistory(
        expression: String,
        representation: ExactRepresentation,
        verification: VerificationRequirement,
        versions: ContractVersions,
        replay: CapturedInput?,
    ): Boolean {
        if (disposed || state.activeOverlay != ContextualView.HISTORY) return false
        if (requestProfileFor(expression).versions != versions) return false
        val edit = ExpressionEdit.applyExternalEdit(
            current = state.draft,
            candidateText = expression,
            candidateSelectionStart = expression.length,
            candidateSelectionEnd = expression.length,
        ) as? EditOutcome.Accepted ?: return false
        editJournal.recordChange(state.draft, edit.draft)
        restoreEditedDraft(
            draft = edit.draft,
            inputEpoch = state.editorInputEpoch + 1L,
            composition = null,
            restoredIntent = CalculationIntent(representation, verification),
            replay = replay,
        )
        return true
    }

    /** Explicitly abandon frozen replay and retire its current result/worker authority. */
    fun onUseLiveValues() {
        if (disposed || (pendingReplay == null && logical?.replay != true)) return
        restoreEditedDraft(
            state.draft, state.editorInputEpoch + 1L, null,
            restoredIntent = intent,
        )
    }

    /** Clears session history only. A pending result may finish but cannot repopulate it. */
    fun onClearHistory() {
        if (disposed || state.activeOverlay != ContextualView.HISTORY) return
        history.clear()
        val discarded = pendingReplay != null
        pendingReplay = null
        logical?.historyRevoked = true
        activeHistoryRequest = null
        publish(state.copy(announcement = null, replayDiscarded = state.replayDiscarded || discarded))
    }

    /**
     * Returns the exact canonical copy text ONLY when bound to the current accepted result
     * and revision (and optional [expectedIdentity]).
     */
    fun currentCopyPayload(expectedIdentity: RequestIdentity? = null): String? {
        if (disposed) return null
        val exact = (state.outcome as? CalculationOutcome.Exact)?.result ?: return null
        if (exact.identity.sessionId != state.sessionId) return null
        if (exact.identity.revision != state.revision) return null
        if (expectedIdentity != null && exact.identity != expectedIdentity) return null
        return exact.display.canonicalText
    }

    fun onCopyAttemptCompleted(succeeded: Boolean) {
        if (currentCopyPayload() == null) return
        val status = if (succeeded) ClipboardStatus.COPIED else ClipboardStatus.FAILED
        val announcementKind = if (succeeded) AnnouncementKind.COPIED else AnnouncementKind.COPY_FAILED
        val eventId = nextEventId++
        publish(
            state.copy(
                clipboardFeedback = ClipboardFeedback(id = eventId, status = status),
                announcement = AccessibilityAnnouncement(id = eventId, kind = announcementKind),
            ),
        )
    }

    fun dispose() {
        if (disposed) return
        disposed = true
        retireInFlight("session_dispose")
        dispatcher.shutdown()
        editJournal.clear()
        history.clear()
        bank.reset()
        pendingReplay = null
        logical = null
        state = state.copy(
            historyEntries = emptyList(), canUndo = false, canRedo = false,
            ansAvailable = false, capturedAns = null, ansIsCaptured = false, frozenReplay = false,
            outcome = CalculationOutcome.Empty, draft = ExpressionDraft(), announcement = null,
            replayDiscarded = false, liveValues = emptyList(), capturedValues = emptyList(),
            visibleResultContext = null, recoveryAvailable = false, memoryNotice = null,
        )
        listeners.clear()
    }

    private fun applyEditOutcome(
        outcome: EditOutcome,
        fromIme: Boolean = false,
        composition: EditorComposition? = null,
    ) {
        when (outcome) {
            is EditOutcome.Rejected -> {
                val eventId = nextEventId++
                publish(
                    state.copy(
                        editorInputEpoch = state.editorInputEpoch + 1L,
                        editorComposition = null,
                        editorNotice = EditorNotice(
                            id = eventId,
                            reason = outcome.reason,
                            attemptedUtf16Length = outcome.attemptedUtf16Length,
                        ),
                        memoryNotice = null,
                        clipboardFeedback = null,
                        announcement = AccessibilityAnnouncement(
                            id = eventId,
                            kind = AnnouncementKind.EDITOR_REJECTED,
                            editRejectionReason = outcome.reason,
                        ),
                    ),
                )
            }
            is EditOutcome.Accepted -> {
                val inputEpoch = if (fromIme) state.editorInputEpoch else state.editorInputEpoch + 1L
                if (outcome.draft.text == state.draft.text) {
                    val next = state.copy(
                        draft = outcome.draft,
                        editorInputEpoch = inputEpoch,
                        editorComposition = composition,
                    )
                    if (next != state) publish(next)
                    return
                }
                editJournal.recordChange(state.draft, outcome.draft)
                restoreEditedDraft(outcome.draft, inputEpoch, composition)
            }
        }
    }

    private fun restoreEditedDraft(
        draft: ExpressionDraft,
        inputEpoch: Long,
        composition: EditorComposition?,
        restoredIntent: CalculationIntent = CalculationIntent(),
        replay: CapturedInput? = null,
    ) {
        retireInFlight("edit")
        logical = null
        pendingReplay = replay
        intent = restoredIntent
        publish(
            state.copy(
                revision = state.revision + 1L,
                draft = draft,
                replayDiscarded = false,
                editorInputEpoch = inputEpoch,
                editorComposition = composition,
                outcome = if (draft.isEmpty) CalculationOutcome.Empty else CalculationOutcome.Editing,
                announcement = null,
                editorNotice = null,
                memoryNotice = null,
                clipboardFeedback = null,
                activeOverlay = if (state.activeOverlay == ContextualView.INPUT_RULES) {
                    ContextualView.INPUT_RULES
                } else {
                    ContextualView.NONE
                },
            ),
        )
    }

    private fun liveInput(expression: String): CapturedInput {
        val profile = requestProfileFor(expression)
        // Every populated slot is captured and charged; the engine reports the referenced ones.
        return if (profile.acceptsBindings) {
            CapturedInput(expression, profile, bank.snapshotBindings(), bank.values())
        } else {
            CapturedInput(expression, profile, null, emptyList())
        }
    }

    private fun isVariable(slot: BindingSlot): Boolean = slot != BindingSlot.ANS && slot != BindingSlot.MEM

    private fun canRecall(slot: BindingSlot): Boolean = bank[slot] != null && !state.isRunning

    /** The context a store or M± must present for [candidate], or null when none is admissible. */
    private fun visibleResultContext(candidate: CalculationUiState): VisibleResultContext? {
        if (disposed || activeIdentity != null || pendingMemory != null) return null
        val identity = (candidate.outcome as? CalculationOutcome.Exact)?.result?.identity ?: return null
        if (identity.sessionId != candidate.sessionId || identity.revision != candidate.revision) return null
        return VisibleResultContext(identity, candidate.hostEpoch, bank.generation)
    }

    private fun admittedVisibleResult(expected: VisibleResultContext): AcceptedExactResult? {
        if (visibleResultContext(state) != expected) return null
        return (state.outcome as? CalculationOutcome.Exact)?.result
    }

    /**
     * Copies the accepted rational and its actual verification triple. This is not a new check.
     * A result that rests on saved premises is stored as unchecked: its arithmetic was checked, but
     * storing it must not turn data read from a file into a value that looks checked.
     */
    private fun storeBinding(
        slot: BindingSlot,
        source: AcceptedExactResult,
        restsOnSavedPremise: Boolean = source.restsOnSavedPremise,
    ): ExactBinding {
        val verification = source.engineResult.metadata.verification
        return ExactBinding(
            slot, source.engineResult.value.rational,
            BindingOrigin(
                BindingOriginKind.EXPLICIT_STORE_ACTION, source.identity.sourceId, verification.versions,
                if (restsOnSavedPremise) VerificationDisposition.NOT_CHECKED else verification.disposition,
                if (restsOnSavedPremise) VerificationScope.NONE else verification.scope,
            ),
        )
    }

    private fun storeVisibleResult(slot: BindingSlot, expected: VisibleResultContext, status: MemoryStatus) {
        val visible = admittedVisibleResult(expected) ?: return
        if (!bank.put(CapturedValue(storeBinding(slot, visible), visible.display.canonicalText))) {
            publishMemoryNotice(MemoryStatus.FAILED, slot, MessageKey.INTERNAL_ERROR)
            return
        }
        revokeOrdinaryAuthority()
        publishMemoryNotice(status, slot)
    }

    private fun clearLiveValue(slot: BindingSlot, status: MemoryStatus) {
        if (disposed || bank[slot] == null) return
        if (!bank.clearSlot(slot)) {
            publishMemoryNotice(MemoryStatus.FAILED, slot, MessageKey.INTERNAL_ERROR)
            return
        }
        val memory = pendingMemory
        val replayDropped = revokeOrdinaryAuthority()
        val outcome = when {
            memory != null -> restoredOutcome(memory)
            state.isRunning -> uncalculatedOutcome()
            else -> state.outcome
        }
        retireInFlight("live_value_cleared")
        publishMemoryNotice(status, slot, outcome = outcome, replayDropped = replayDropped)
    }

    /**
     * An explicit change to a live value ends every older request's authority. A committed result
     * keeps its captured premises for display; anything unfinished is captured afresh next time.
     * Returns whether an unfinished history replay was dropped.
     */
    private fun revokeOrdinaryAuthority(): Boolean {
        val calculation = logical ?: return false
        if (state.outcome is CalculationOutcome.Exact || pendingMemory != null) {
            calculation.authorityRevoked = true
            return false
        }
        logical = null
        return calculation.replay
    }

    private fun uncalculatedOutcome(): CalculationOutcome =
        if (state.draft.isEmpty) CalculationOutcome.Empty else CalculationOutcome.Editing

    /** The result shown before [action], if it still belongs to the current draft. */
    private fun restoredOutcome(action: PendingMemoryAction): CalculationOutcome {
        val identity = action.visible.identity
        return if (identity.sessionId == state.sessionId && identity.revision == state.revision) {
            CalculationOutcome.Exact(action.visible)
        } else uncalculatedOutcome()
    }

    private fun publishMemoryNotice(
        status: MemoryStatus,
        slot: BindingSlot,
        messageKey: MessageKey? = null,
        outcome: CalculationOutcome = state.outcome,
        replayDropped: Boolean = false,
    ) {
        val eventId = nextEventId++
        publish(
            state.copy(
                outcome = outcome,
                replayDiscarded = state.replayDiscarded || replayDropped,
                clipboardFeedback = null,
                memoryNotice = MemoryNotice(eventId, status, slot, messageKey),
                announcement = AccessibilityAnnouncement(eventId, status.announcement, messageKey),
            ),
        )
    }

    /**
     * M+ and M−. The engine computes a fixed expression over two exact premises: memory, or a
     * request-local zero when memory is empty, and the visible result as an action-local A that
     * neither reads nor writes the user's own A.
     */
    private fun updateMemory(operation: MemoryOperation, expected: VisibleResultContext) {
        val visible = admittedVisibleResult(expected) ?: return
        val identity = RequestIdentity.create(
            sessionId = state.sessionId,
            hostEpoch = state.hostEpoch,
            revision = state.revision,
            requestId = nextRequestId++,
        )
        val stored = bank[BindingSlot.MEM]
        val memoryPremise = stored?.binding ?: ExactBinding(
            BindingSlot.MEM, Rational.ZERO,
            BindingOrigin(
                BindingOriginKind.EMPTY_MEMORY_ZERO_BASELINE, identity.sourceId,
                ContractVersions.BOUND, VerificationDisposition.NOT_CHECKED, VerificationScope.NONE,
            ),
        )
        val actionId = nextEventId++
        val snapshot = CalculationSnapshot(
            identity = identity,
            rawExpression = operation.expression,
            representation = ExactRepresentation.FRACTION,
            verificationRequirement = VerificationRequirement.REQUIRED,
            budget = budgetProvider(),
            profile = ExactRequestProfile.BOUND,
            bindings = ExactBindingSnapshot.of(memoryPremise, storeBinding(BindingSlot.A, visible)),
            purpose = DispatchPurpose.Memory(actionId, operation),
        )
        val action = PendingMemoryAction(
            id = actionId,
            snapshot = snapshot,
            visible = visible,
            memoryPresent = stored != null,
            memoryGeneration = bank.generationOf(BindingSlot.MEM),
            bankGeneration = bank.generation,
        )
        val token = AtomicCancellationToken()
        retireInFlight("superseded")
        activeToken = token
        activeIdentity = identity
        pendingMemory = action
        publish(
            state.copy(
                outcome = CalculationOutcome.Running(
                    identity = identity,
                    representation = snapshot.representation,
                    verificationRequirement = snapshot.verificationRequirement,
                    memoryActionId = actionId,
                ),
                announcement = null,
                editorNotice = null,
                memoryNotice = null,
                clipboardFeedback = null,
                activeOverlay = ContextualView.NONE,
            ),
        )

        // A listener may have cancelled, edited or cleared during that publication.
        if (disposed || pendingMemory !== action) return
        val admitted = submitToWorker(snapshot, token) { onMemoryWorkerCompleted(action, it) }
        if (!admitted && pendingMemory === action) settleMemory(action, MemoryStatus.BUSY)
    }

    private fun onMemoryWorkerCompleted(action: PendingMemoryAction, workerOutcome: WorkerEvaluationOutcome) {
        // Ownership comes from the controller's own record, not from the worker's claims. A
        // retired, foreign or repeated callback must not touch whatever is running now.
        if (disposed || pendingMemory !== action || activeIdentity != action.snapshot.identity) return
        when (workerOutcome) {
            is WorkerEvaluationOutcome.Exact ->
                if (commitMemory(action, workerOutcome.result)) settleMemory(action, MemoryStatus.MEMORY_UPDATED)
                else settleMemory(action, MemoryStatus.FAILED, MessageKey.INTERNAL_ERROR)
            is WorkerEvaluationOutcome.Failure ->
                settleMemory(action, MemoryStatus.FAILED, workerOutcome.failure.messageKey)
            is WorkerEvaluationOutcome.Cancelled -> settleMemory(action, MemoryStatus.CANCELLED)
        }
    }

    /** Checks everything, then changes Mem in one step. Returns false with Mem unchanged. */
    private fun commitMemory(action: PendingMemoryAction, accepted: AcceptedExactResult): Boolean {
        val snapshot = action.snapshot
        val identity = snapshot.identity
        val running = state.outcome as? CalculationOutcome.Running ?: return false
        if (running.memoryActionId != action.id || running.identity != identity ||
            (snapshot.purpose as? DispatchPurpose.Memory)?.actionId != action.id ||
            identity.sessionId != state.sessionId || identity.hostEpoch != state.hostEpoch ||
            identity.revision != state.revision || action.visible.identity.revision != state.revision
        ) return false
        if ((bank[BindingSlot.MEM] != null) != action.memoryPresent ||
            bank.generationOf(BindingSlot.MEM) != action.memoryGeneration ||
            bank.generation != action.bankGeneration
        ) return false
        if (!matchesRequest(snapshot, accepted) || !accepted.display.checkSummary.isChecked ||
            accepted.engineResult.metadata.bindingEvidence != snapshot.bindings
        ) return false
        val text = accepted.display.canonicalText
        if (text.length !in 1..Budget.MAX_RESULT_UNITS) return false
        val binding = storeBinding(BindingSlot.MEM, accepted, action.visible.restsOnSavedPremise)
        return bank.put(CapturedValue(binding, text)).also { stored ->
            if (stored) revokeOrdinaryAuthority()
        }
    }

    /** Ends the owned action exactly once and shows the result it was started from. */
    private fun settleMemory(action: PendingMemoryAction, status: MemoryStatus, messageKey: MessageKey? = null) {
        val outcome = restoredOutcome(action)
        releaseActive()
        publishMemoryNotice(status, BindingSlot.MEM, messageKey, outcome)
    }

    private fun submitToWorker(
        snapshot: CalculationSnapshot,
        token: AtomicCancellationToken,
        onCompleted: (WorkerEvaluationOutcome) -> Unit,
    ): Boolean = dispatcher.submit {
        val workerOutcome = ExactEngineAdapter.executeOnWorker(engine, snapshot, token)
        mainPoster.post { onCompleted(workerOutcome) }
    }

    private fun dispatchEvaluation(
        representation: ExactRepresentation,
        verificationRequirement: VerificationRequirement,
        mayPublishAns: Boolean = true,
    ) {
        val calculation = logical?.takeUnless { it.authorityRevoked } ?: return
        if (calculation.input.expression != state.draft.text) return
        retireInFlight("superseded")
        intent = CalculationIntent(representation, verificationRequirement)
        val requestId = nextRequestId++
        val identity = RequestIdentity.create(
            sessionId = state.sessionId,
            hostEpoch = state.hostEpoch,
            revision = state.revision,
            requestId = requestId,
        )
        val snapshot = CalculationSnapshot(
            identity = identity,
            rawExpression = calculation.input.expression,
            representation = representation,
            verificationRequirement = verificationRequirement,
            budget = budgetProvider(),
            profile = calculation.input.profile,
            bindings = calculation.input.bindings,
        )
        val token = AtomicCancellationToken()

        activeToken = token
        activeIdentity = identity
        activeHistoryRequest = identity.takeUnless { calculation.historyRevoked }
        publish(
            state.copy(
                editorInputEpoch = state.editorInputEpoch + 1L,
                editorComposition = null,
                replayDiscarded = false,
                announcement = null,
                outcome = CalculationOutcome.Running(
                    identity = identity,
                    representation = representation,
                    verificationRequirement = verificationRequirement,
                ),
                editorNotice = null,
                memoryNotice = null,
                clipboardFeedback = null,
                activeOverlay = ContextualView.NONE,
            ),
        )

        // Publication is synchronous; a listener can retire this request before submission.
        if (disposed || activeIdentity != identity || logical !== calculation) return
        val admitted = submitToWorker(snapshot, token) {
            onWorkerCompleted(calculation, snapshot, it, mayPublishAns)
        }

        if (!admitted) {
            // A synchronous observer may already have retired this dispatch.
            if (activeIdentity != identity || logical !== calculation) return
            releaseActive()
            val eventId = nextEventId++
            publish(
                state.copy(
                    outcome = CalculationOutcome.Busy(
                        representation = representation,
                        verificationRequirement = verificationRequirement,
                    ),
                    editorNotice = null,
                    clipboardFeedback = null,
                    activeOverlay = ContextualView.NONE,
                    announcement = AccessibilityAnnouncement(
                        id = eventId,
                        kind = AnnouncementKind.BUSY,
                    ),
                ),
            )
        }
    }

    private fun onWorkerCompleted(
        calculation: LogicalCalculation,
        snapshot: CalculationSnapshot,
        workerOutcome: WorkerEvaluationOutcome,
        mayPublishAns: Boolean,
    ) {
        if (disposed) return
        val currentActive = activeIdentity ?: return
        val incoming = snapshot.identity
        // Strict 5-field identity match + active running state check. Stale completions drop silently.
        val isCurrent = logical === calculation && !calculation.authorityRevoked &&
            snapshot.purpose == DispatchPurpose.Ordinary &&
            calculation.input.expression == snapshot.rawExpression &&
            calculation.input.profile == snapshot.profile &&
            calculation.input.bindings === snapshot.bindings &&
            currentActive == incoming &&
            incoming.sessionId == state.sessionId &&
            incoming.hostEpoch == state.hostEpoch &&
            incoming.revision == state.revision &&
            incoming.sourceId == currentActive.sourceId &&
            (state.outcome as? CalculationOutcome.Running)?.identity == incoming

        if (!isCurrent) return

        val recordHistory = activeHistoryRequest == incoming
        val permit = calculation.originalPersistencePermit
        releaseActive()

        val eventId = nextEventId++
        when (workerOutcome) {
            is WorkerEvaluationOutcome.Exact -> {
                val accepted = workerOutcome.result
                val referenced = referencedValues(calculation, snapshot, accepted)
                // Mint once from the current trusted worker acceptance, not from a history value,
                // rendered text, replay, or a representation-only request.
                val mintsAns = !calculation.accepted && !calculation.replay && mayPublishAns
                if (referenced == null || (mintsAns && !mintAns(accepted))) {
                    publish(
                        state.copy(
                            outcome = CalculationOutcome.Failure(
                                AcceptedFailure(
                                    incoming, snapshot.representation, snapshot.verificationRequirement,
                                    MessageTone.Error, MessageKey.INTERNAL_ERROR, null, null, emptyList(), true,
                                ),
                            ),
                            announcement = AccessibilityAnnouncement(
                                eventId, AnnouncementKind.FAILURE, MessageKey.INTERNAL_ERROR,
                            ),
                        ),
                    )
                    return
                }

                val firstAcceptance = !calculation.accepted
                calculation.accepted = true
                calculation.referencedValues = referenced

                val savedEntry = if (recordHistory && !calculation.historyRevoked &&
                    (firstAcceptance || history.find(calculation.id) != null)
                ) {
                    val id = history.record(calculation.id, snapshot, accepted, referenced)
                    history.find(id)
                } else null
                val checked = accepted.display.checkSummary.isChecked
                val announcementKind = if (snapshot.profile.acceptsBindings) {
                    if (checked) AnnouncementKind.EXACT_CHECKED_WITH_BINDINGS
                    else AnnouncementKind.EXACT_UNCHECKED_WITH_BINDINGS
                } else {
                    if (checked) AnnouncementKind.EXACT_CHECKED else AnnouncementKind.EXACT_UNCHECKED
                }
                publish(
                    state.copy(
                        outcome = CalculationOutcome.Exact(workerOutcome.result),
                        announcement = AccessibilityAnnouncement(
                            id = eventId,
                            kind = announcementKind,
                        ),
                    ),
                )
                // A synchronous listener can retire this host, revoke ordinary authority, or start
                // another attempt (even one that restores this result). Check the issued request
                // sequence as well as the published outcome before handing off the original permit.
                if (permit != null && savedEntry != null && !disposed &&
                    state.sessionId == incoming.sessionId && state.hostEpoch == incoming.hostEpoch &&
                    state.revision == incoming.revision &&
                    (state.outcome as? CalculationOutcome.Exact)?.result === accepted &&
                    nextRequestId == incoming.requestId + 1L && activeIdentity == null &&
                    logical === calculation && !calculation.authorityRevoked && !calculation.historyRevoked &&
                    history.find(calculation.id) === savedEntry &&
                    savedEntry.latestIdentity == incoming &&
                    savedEntry.versions == snapshot.profile.versions &&
                    savedEntry.capturedValues == referenced
                ) {
                    val write = if (firstAcceptance) DurableHistoryWrite.CREATE else DurableHistoryWrite.UPDATE_EXISTING
                    onPersistableHistory(permit, savedEntry, write)
                }
            }
            is WorkerEvaluationOutcome.Failure -> {
                publish(
                    state.copy(
                        outcome = CalculationOutcome.Failure(workerOutcome.failure),
                        announcement = AccessibilityAnnouncement(
                            id = eventId,
                            kind = AnnouncementKind.FAILURE,
                            messageKey = workerOutcome.failure.messageKey,
                        ),
                    ),
                )
            }
            is WorkerEvaluationOutcome.Cancelled -> {
                publish(
                    state.copy(
                        outcome = CalculationOutcome.Cancelled(
                            identity = incoming,
                            representation = snapshot.representation,
                            verificationRequirement = snapshot.verificationRequirement,
                        ),
                        announcement = AccessibilityAnnouncement(
                            id = eventId,
                            kind = AnnouncementKind.CANCELLED,
                        ),
                    ),
                )
            }
        }
    }

    /** Returns false, leaving the previous Ans in place, only when a generation is exhausted. */
    private fun mintAns(accepted: AcceptedExactResult): Boolean {
        val verification = accepted.engineResult.metadata.verification
        val binding = ExactBinding(
            BindingSlot.ANS, accepted.engineResult.value.rational,
            BindingOrigin(
                BindingOriginKind.ACCEPTED_RESULT, accepted.identity.sourceId,
                verification.versions, verification.disposition, verification.scope,
            ),
        )
        return bank.put(CapturedValue(binding, accepted.display.canonicalText))
    }

    /** The premises an acceptable ordinary result used, or null when it must not be accepted. */
    private fun referencedValues(
        calculation: LogicalCalculation,
        snapshot: CalculationSnapshot,
        accepted: AcceptedExactResult,
    ): List<CapturedValue>? {
        if (!matchesRequest(snapshot, accepted)) return null
        val evidence = accepted.engineResult.metadata.bindingEvidence
        return if (snapshot.profile.acceptsBindings) {
            evidence?.let(calculation.input::referencedBy)
        } else {
            if (evidence == null) emptyList() else null
        }
    }

    private fun matchesRequest(snapshot: CalculationSnapshot, accepted: AcceptedExactResult): Boolean {
        if (accepted.identity != snapshot.identity ||
            accepted.verificationRequirement != snapshot.verificationRequirement ||
            accepted.display.representation != snapshot.representation
        ) return false
        val metadata = accepted.engineResult.metadata
        val verification = metadata.verification
        val summary = accepted.display.checkSummary
        if (metadata.versions != snapshot.profile.versions || verification.versions != metadata.versions ||
            summary.versions != metadata.versions || summary.disposition != verification.disposition ||
            summary.scope != verification.scope ||
            summary.isChecked != (verification.disposition == VerificationDisposition.VERIFIED_EXACT)
        ) return false
        val expectedScope = if (summary.isChecked) {
            if (snapshot.profile.acceptsBindings) VerificationScope.FULL_EXPRESSION_WITH_BINDINGS
            else VerificationScope.FULL_EXPRESSION
        } else VerificationScope.NONE
        return verification.scope == expectedScope &&
            (summary.isChecked || snapshot.verificationRequirement != VerificationRequirement.REQUIRED)
    }

    private fun retireInFlight(reason: String) {
        activeToken?.cancel(reason)
        releaseActive()
    }

    private fun releaseActive() {
        activeToken = null
        activeIdentity = null
        activeHistoryRequest = null
        pendingMemory = null
    }

    private fun publish(next: CalculationUiState) {
        val calculation = logical
        val captured = calculation?.disclosedValues ?: pendingReplay?.capturedValues
        val live = bank.values()
        // Only acceptance or a recorded replay establishes which captured values were used.
        val usesAreKnown = calculation == null || calculation.replay || calculation.referencedValues != null
        val published = next.copy(
            ansAvailable = bank[BindingSlot.ANS] != null,
            capturedAns = if (requestProfileFor(next.draft.text).acceptsBindings) {
                (captured ?: live).capturedAns()
            } else null,
            ansIsCaptured = captured != null,
            liveValues = live,
            capturedValues = captured?.takeIf { usesAreKnown }.orEmpty(),
            visibleResultContext = visibleResultContext(next),
            recoveryAvailable = calculation != null && !calculation.authorityRevoked,
            frozenReplay = calculation?.replay == true || pendingReplay != null,
            canUndo = editJournal.canUndo,
            canRedo = editJournal.canRedo,
            historyEntries = history.snapshot,
        )
        state = published
        for (listener in listeners.toList()) {
            listener(published)
        }
    }

    companion object {
        private val NEXT_SESSION_ID = AtomicLong(1L)
    }
}
