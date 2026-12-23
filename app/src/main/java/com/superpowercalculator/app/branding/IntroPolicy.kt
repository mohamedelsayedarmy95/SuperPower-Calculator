package com.superpowercalculator.app.branding

import java.util.concurrent.atomic.AtomicBoolean

const val INTRO_PREPARATION_TIMEOUT_MS: Long = 350L
const val INTRO_MAX_OVERLAY_LIFETIME_MS: Long = 4_000L
const val INTRO_HANDOFF_FADE_MS: Int = 180
const val INTRO_MIN_JUSTIFIED_HANDOFF_MS: Long = 16L
const val BRAND_SURFACE_COLOR_ARGB: Long = 0xFF040B1AL
const val PORTRAIT_VIDEO_WIDTH: Int = 1080
const val PORTRAIT_VIDEO_HEIGHT: Int = 1920
const val LANDSCAPE_VIDEO_WIDTH: Int = 1920
const val LANDSCAPE_VIDEO_HEIGHT: Int = 1080

/**
 * Computes the bounded natural-completion fade duration strictly within the remaining
 * monotonic overlay budget. Returns 0 (immediate dismissal) when reduced motion is active
 * or when remaining budget is below one 60 Hz frame ([minJustifiedMs]).
 */
fun computeBoundedHandoffDurationMs(
    requestedFadeMs: Int = INTRO_HANDOFF_FADE_MS,
    remainingBudgetMs: Long,
    reducedMotion: Boolean,
    minJustifiedMs: Long = INTRO_MIN_JUSTIFIED_HANDOFF_MS,
): Int {
    if (reducedMotion || requestedFadeMs <= 0 || remainingBudgetMs < minJustifiedMs) {
        return 0
    }
    return minOf(requestedFadeMs.toLong(), remainingBudgetMs).toInt()
}

enum class IntroOrientation(
    val videoWidth: Int,
    val videoHeight: Int,
    val rawResourceDirectory: String,
    val fallbackDrawableDirectory: String,
) {
    PORTRAIT(
        videoWidth = PORTRAIT_VIDEO_WIDTH,
        videoHeight = PORTRAIT_VIDEO_HEIGHT,
        rawResourceDirectory = "raw",
        fallbackDrawableDirectory = "drawable-nodpi",
    ),
    LANDSCAPE(
        videoWidth = LANDSCAPE_VIDEO_WIDTH,
        videoHeight = LANDSCAPE_VIDEO_HEIGHT,
        rawResourceDirectory = "raw-land",
        fallbackDrawableDirectory = "drawable-land-nodpi",
    ),
    ;

    companion object {
        fun fromViewport(widthPx: Int, heightPx: Int): IntroOrientation =
            if (widthPx > heightPx) LANDSCAPE else PORTRAIT

        fun fromLandscapeFlag(isLandscape: Boolean): IntroOrientation =
            if (isLandscape) LANDSCAPE else PORTRAIT
    }
}

data class IntroViewportFit(
    val scaleX: Float,
    val scaleY: Float,
    val fittedWidth: Float,
    val fittedHeight: Float,
)

fun computeContainedViewportFit(
    viewportWidth: Float,
    viewportHeight: Float,
    videoWidth: Int,
    videoHeight: Int,
): IntroViewportFit {
    if (viewportWidth <= 0f || viewportHeight <= 0f || videoWidth <= 0 || videoHeight <= 0) {
        return IntroViewportFit(
            scaleX = 1f,
            scaleY = 1f,
            fittedWidth = viewportWidth.coerceAtLeast(0f),
            fittedHeight = viewportHeight.coerceAtLeast(0f),
        )
    }
    val viewAspect = viewportWidth / viewportHeight
    val videoAspect = videoWidth.toFloat() / videoHeight.toFloat()
    val scaleX: Float
    val scaleY: Float
    if (videoAspect > viewAspect) {
        scaleX = 1f
        scaleY = viewAspect / videoAspect
    } else {
        scaleX = videoAspect / viewAspect
        scaleY = 1f
    }
    return IntroViewportFit(
        scaleX = scaleX,
        scaleY = scaleY,
        fittedWidth = viewportWidth * scaleX,
        fittedHeight = viewportHeight * scaleY,
    )
}

enum class IntroAdmissionOutcome {
    ADMIT_MOTION,
    SKIP_REDUCED_MOTION,
    SKIP_SAVED_STATE_RECREATION,
    SKIP_ALREADY_CONSUMED,
}

/**
 * Narrowly scoped process-lifetime admission gate for the cold-launch brand intro.
 * Holds only a single atomic consumption flag and retains no Activity or calculator state.
 */
class IntroAdmissionGate {
    private val consumed = AtomicBoolean(false)

    fun evaluateAndConsume(
        hasSavedInstanceState: Boolean,
        reducedMotion: Boolean,
    ): IntroAdmissionOutcome {
        if (hasSavedInstanceState) {
            consumed.set(true)
            return IntroAdmissionOutcome.SKIP_SAVED_STATE_RECREATION
        }
        if (reducedMotion) {
            consumed.set(true)
            return IntroAdmissionOutcome.SKIP_REDUCED_MOTION
        }
        return if (consumed.compareAndSet(false, true)) {
            IntroAdmissionOutcome.ADMIT_MOTION
        } else {
            IntroAdmissionOutcome.SKIP_ALREADY_CONSUMED
        }
    }

    fun isConsumed(): Boolean = consumed.get()
}

object ProcessIntroAdmission {
    private val processGate = IntroAdmissionGate()

    fun evaluateAndConsume(
        hasSavedInstanceState: Boolean,
        reducedMotion: Boolean,
    ): IntroAdmissionOutcome = processGate.evaluateAndConsume(
        hasSavedInstanceState = hasSavedInstanceState,
        reducedMotion = reducedMotion,
    )
}

enum class IntroKeyType {
    ENTER,
    NUMPAD_ENTER,
    SPACE,
    DPAD_CENTER,
    ESCAPE,
    BACK,
    SYSTEM_VOLUME,
    OTHER,
}

enum class IntroKeyEdge {
    KEY_DOWN,
    KEY_UP,
    OTHER,
}

enum class IntroKeyAction {
    /** Dismiss the obstructive intro via Skip and consume the key event. */
    DISMISS_SKIP,

    /** Consume the key event without dismissing so obscured controls cannot receive it. */
    CONSUME_ONLY,

    /** Do not intercept; allow normal Android / BackHandler dispatch to proceed. */
    PASS_THROUGH,
}

/**
 * Shared production key-handling policy for the cold-launch intro overlay.
 *
 * - Inactive/settled intro never intercepts any key ([IntroKeyAction.PASS_THROUGH]).
 * - While obstructive (PREPARING, PLAYING, or HANDING_OFF), Enter, Numpad Enter, Space,
 *   D-pad Center, and Escape consume press/other edges and trigger Skip exclusively on KEY_UP
 *   so child controls cannot double-activate and no key reaches obscured calculator controls.
 * - Android Back and system volume keys pass through so BackHandler settles with BACK_PRESSED
 *   and system audio controls remain responsive.
 * - All other keys are consumed without side effects while the overlay is obstructive.
 */
fun resolveIntroKeyAction(
    blocksCalculatorInteraction: Boolean,
    key: IntroKeyType,
    edge: IntroKeyEdge,
): IntroKeyAction {
    if (!blocksCalculatorInteraction) {
        return IntroKeyAction.PASS_THROUGH
    }
    return when (key) {
        IntroKeyType.BACK, IntroKeyType.SYSTEM_VOLUME -> IntroKeyAction.PASS_THROUGH
        IntroKeyType.ENTER,
        IntroKeyType.NUMPAD_ENTER,
        IntroKeyType.SPACE,
        IntroKeyType.DPAD_CENTER,
        IntroKeyType.ESCAPE,
        -> if (edge == IntroKeyEdge.KEY_UP) {
            IntroKeyAction.DISMISS_SKIP
        } else {
            IntroKeyAction.CONSUME_ONLY
        }
        IntroKeyType.OTHER -> IntroKeyAction.CONSUME_ONLY
    }
}

enum class IntroFocusAcquisitionDisposition {
    /** Focus is established on Skip (or intro is no longer obstructive); retain current state. */
    RETAIN_INTRO,

    /** Initial Skip focus could not be established safely; dismiss immediately to guarantee access. */
    DISMISS_IMMEDIATELY,
}

/**
 * Shared production focus-failure disposition for the obstructive intro overlay.
 * Never retries or stalls: if the overlay is obstructive and Skip did not safely acquire focus,
 * dismisses immediately so keyboard/accessibility users cannot be trapped behind the overlay.
 */
fun resolveIntroFocusAcquisitionDisposition(
    blocksCalculatorInteraction: Boolean,
    focusRequestSucceeded: Boolean,
    skipControlFocused: Boolean,
): IntroFocusAcquisitionDisposition {
    if (!blocksCalculatorInteraction) {
        return IntroFocusAcquisitionDisposition.RETAIN_INTRO
    }
    return if (focusRequestSucceeded && skipControlFocused) {
        IntroFocusAcquisitionDisposition.RETAIN_INTRO
    } else {
        IntroFocusAcquisitionDisposition.DISMISS_IMMEDIATELY
    }
}

enum class IntroStage {
    IDLE,
    PREPARING,
    PLAYING,
    HANDING_OFF,
    SETTLED,
}

enum class IntroSettlementReason {
    COMPLETED,
    USER_SKIP,
    BACK_PRESSED,
    PREPARATION_TIMEOUT,
    ABSOLUTE_DEADLINE,
    MEDIA_ERROR,
    MISSING_RESOURCE,
    SURFACE_DESTROYED,
    HOST_STOPPED,
    CONFIGURATION_CHANGED,
    HOST_DESTROYED,
    NOT_ADMITTED,
}

data class IntroUiSnapshot(
    val stage: IntroStage,
    val firstFrameRendered: Boolean,
    val handoffDurationMs: Int = 0,
    val settlementReason: IntroSettlementReason? = null,
) {
    /** True while the intro visually obstructs the calculator, including any bounded handoff fade. */
    val blocksCalculatorInteraction: Boolean
        get() = stage == IntroStage.PREPARING ||
            stage == IntroStage.PLAYING ||
            stage == IntroStage.HANDING_OFF

    /** Alias for visual overlay presence; always matches [blocksCalculatorInteraction]. */
    val overlayVisible: Boolean
        get() = blocksCalculatorInteraction

    /** True while the Skip dismissal control must remain rendered and actionable. */
    val skipControlVisible: Boolean
        get() = blocksCalculatorInteraction

    /** True while active native video playback surface is mounted. */
    val mediaSurfaceActive: Boolean
        get() = stage == IntroStage.PREPARING || stage == IntroStage.PLAYING

    /** True while the bounded natural-completion handoff fade is running within the 4,000 ms budget. */
    val isHandingOff: Boolean
        get() = stage == IntroStage.HANDING_OFF

    companion object {
        val NOT_ADMITTED_SNAPSHOT = IntroUiSnapshot(
            stage = IntroStage.SETTLED,
            firstFrameRendered = false,
            handoffDurationMs = 0,
            settlementReason = IntroSettlementReason.NOT_ADMITTED,
        )
    }
}

fun interface IntroPlaybackResource {
    fun release()
}

fun interface IntroCancellable {
    fun cancel()
}

fun interface IntroDeadlineScheduler {
    fun schedule(delayMs: Long, task: Runnable): IntroCancellable
}

/**
 * Production-connected startup interaction boundary shared between [IntroHostCoordinator] /
 * `MainActivity` and deterministic unit tests. Refuses obscured calculator actions while the
 * intro is visually active or handing off, and routes dismissal strictly to the intro state
 * machine without touching calculator session state.
 */
internal class StartupInteractionHost(
    private val stateMachine: IntroSessionStateMachine?,
) {
    val currentSnapshot: IntroUiSnapshot
        get() = stateMachine?.currentSnapshot() ?: IntroUiSnapshot.NOT_ADMITTED_SNAPSHOT

    val isCalculatorInteractionAllowed: Boolean
        get() = !currentSnapshot.blocksCalculatorInteraction

    fun dispatchCalculatorAction(action: () -> Unit): Boolean {
        if (!isCalculatorInteractionAllowed) {
            return false
        }
        action()
        return true
    }

    fun <T> dispatchCalculatorActionOrDefault(defaultValue: T, action: () -> T): T {
        if (!isCalculatorInteractionAllowed) {
            return defaultValue
        }
        return action()
    }

    fun onUserSkip() {
        stateMachine?.onUserSkip()
    }

    fun handleIntroKeyEvent(key: IntroKeyType, edge: IntroKeyEdge): Boolean =
        when (resolveIntroKeyAction(currentSnapshot.blocksCalculatorInteraction, key, edge)) {
            IntroKeyAction.DISMISS_SKIP -> {
                onUserSkip()
                true
            }
            IntroKeyAction.CONSUME_ONLY -> true
            IntroKeyAction.PASS_THROUGH -> false
        }

    fun handleSkipFocusAcquisitionResult(
        focusRequestSucceeded: Boolean,
        skipControlFocused: Boolean,
    ): IntroFocusAcquisitionDisposition {
        val disposition = resolveIntroFocusAcquisitionDisposition(
            blocksCalculatorInteraction = currentSnapshot.blocksCalculatorInteraction,
            focusRequestSucceeded = focusRequestSucceeded,
            skipControlFocused = skipControlFocused,
        )
        if (disposition == IntroFocusAcquisitionDisposition.DISMISS_IMMEDIATELY) {
            onUserSkip()
        }
        return disposition
    }

    fun onBackPressed() {
        stateMachine?.onBackPressed()
    }

    fun onConfigurationChanged() {
        stateMachine?.onConfigurationChanged()
    }

    fun onHandoffCompleted() {
        val machine = stateMachine ?: return
        val token = machine.activeTokenOrNull() ?: return
        machine.onHandoffCompleted(token)
    }

    fun onHostStopped() {
        stateMachine?.onHostStopped()
    }

    fun onHostDestroyed() {
        stateMachine?.onHostDestroyed()
    }
}

/**
 * Deterministic bounded state machine for a single admitted brand intro presentation.
 * Enforces one monotonic preparation deadline (350 ms) and one monotonic absolute overlay
 * deadline (4,000 ms covering preparation, playback, and any natural-completion fade handoff),
 * ownership tokens, single idempotent settlement, single resource release, and stopped/destroyed
 * host silence.
 */
class IntroSessionStateMachine(
    private val monotonicNowMs: () -> Long,
    private val scheduler: IntroDeadlineScheduler,
    private val preparationTimeoutMs: Long = INTRO_PREPARATION_TIMEOUT_MS,
    private val maxOverlayLifetimeMs: Long = INTRO_MAX_OVERLAY_LIFETIME_MS,
    private val handoffFadeMs: Int = INTRO_HANDOFF_FADE_MS,
    private val reducedMotion: Boolean = false,
    private val onStateChanged: (IntroUiSnapshot) -> Unit,
) {
    init {
        require(preparationTimeoutMs > 0L) { "preparationTimeoutMs must be positive" }
        require(maxOverlayLifetimeMs >= preparationTimeoutMs) {
            "maxOverlayLifetimeMs must be >= preparationTimeoutMs"
        }
        require(handoffFadeMs >= 0) { "handoffFadeMs must be non-negative" }
    }

    private var stage: IntroStage = IntroStage.IDLE
    private var firstFrameRendered: Boolean = false
    private var handoffDurationMs: Int = 0
    private var settlementReason: IntroSettlementReason? = null
    private var generation: Long = 0L
    private var activeToken: Long = 0L
    private var mediaAuthorityActive: Boolean = false
    private var ownerActive: Boolean = true
    private var admittedAtMs: Long = -1L
    private var preparationDeadlineMs: Long = -1L
    private var absoluteDeadlineMs: Long = -1L
    private var attachedResource: IntroPlaybackResource? = null
    private var resourceReleased: Boolean = false
    private var prepDeadlineHandle: IntroCancellable? = null
    private var handoffDeadlineHandle: IntroCancellable? = null
    private var absoluteDeadlineHandle: IntroCancellable? = null

    fun currentSnapshot(): IntroUiSnapshot = IntroUiSnapshot(
        stage = stage,
        firstFrameRendered = firstFrameRendered,
        handoffDurationMs = handoffDurationMs,
        settlementReason = settlementReason,
    )

    fun activeTokenOrNull(): Long? =
        if (ownerActive && isOverlayActive()) {
            activeToken
        } else {
            null
        }

    fun admit(): Long? {
        if (!ownerActive || stage != IntroStage.IDLE) {
            return null
        }
        val now = monotonicNowMs()
        admittedAtMs = now
        preparationDeadlineMs = now + preparationTimeoutMs
        absoluteDeadlineMs = now + maxOverlayLifetimeMs
        generation += 1L
        val token = generation
        activeToken = token
        mediaAuthorityActive = true
        stage = IntroStage.PREPARING
        firstFrameRendered = false
        handoffDurationMs = 0
        settlementReason = null

        prepDeadlineHandle = scheduler.schedule(preparationTimeoutMs) {
            onPreparationDeadlineReached(token)
        }
        absoluteDeadlineHandle = scheduler.schedule(maxOverlayLifetimeMs) {
            onAbsoluteDeadlineReached(token)
        }
        publishToActiveOwner()
        return token
    }

    fun attachResource(token: Long, resource: IntroPlaybackResource): Boolean {
        if (!isMediaStageActive(token)) {
            resource.release()
            return false
        }
        val existing = attachedResource
        if (existing != null && existing !== resource) {
            attachedResource = null
            existing.release()
            if (!isMediaStageActive(token)) {
                resource.release()
                return false
            }
        }
        attachedResource = resource
        resourceReleased = false
        return true
    }

    fun onPrepared(token: Long): Boolean {
        if (!isMediaStageActive(token) || stage != IntroStage.PREPARING) {
            return false
        }
        val now = monotonicNowMs()
        if (now >= absoluteDeadlineMs) {
            settle(IntroSettlementReason.ABSOLUTE_DEADLINE, notifyOwner = true)
            return false
        }
        if (now >= preparationDeadlineMs) {
            settle(IntroSettlementReason.PREPARATION_TIMEOUT, notifyOwner = true)
            return false
        }
        return true
    }

    fun onFirstFrameRendered(token: Long) {
        if (!isMediaStageActive(token) || stage != IntroStage.PREPARING) {
            return
        }
        val now = monotonicNowMs()
        if (now >= absoluteDeadlineMs) {
            settle(IntroSettlementReason.ABSOLUTE_DEADLINE, notifyOwner = true)
            return
        }
        if (now >= preparationDeadlineMs) {
            settle(IntroSettlementReason.PREPARATION_TIMEOUT, notifyOwner = true)
            return
        }
        cancelPreparationDeadline()
        stage = IntroStage.PLAYING
        firstFrameRendered = true
        publishToActiveOwner()
    }

    fun onPlaybackCompleted(token: Long) {
        if (!isMediaStageActive(token)) return
        cancelPreparationDeadline()

        val preCleanupRemainingMs = absoluteDeadlineMs - monotonicNowMs()
        if (preCleanupRemainingMs <= 0L) {
            settle(IntroSettlementReason.ABSOLUTE_DEADLINE, notifyOwner = true)
            return
        }
        val preCleanupFadeMs = computeBoundedHandoffDurationMs(
            requestedFadeMs = handoffFadeMs,
            remainingBudgetMs = preCleanupRemainingMs,
            reducedMotion = reducedMotion,
        )
        if (preCleanupFadeMs <= 0) {
            settle(IntroSettlementReason.COMPLETED, notifyOwner = true)
            return
        }

        // Retire media callback authority and enter HANDING_OFF before invoking external
        // resource cleanup, while preserving the active token and original absolute deadline.
        mediaAuthorityActive = false
        stage = IntroStage.HANDING_OFF
        handoffDurationMs = preCleanupFadeMs

        releaseResourceOnce()

        // Revalidate ownership, active stage, and token after cleanup; any nested settlement
        // (Skip, Back, configuration change, deadline, host stop/destroy) must remain terminal.
        if (!ownerActive || stage != IntroStage.HANDING_OFF || activeToken != token) {
            return
        }

        val postCleanupRemainingMs = absoluteDeadlineMs - monotonicNowMs()
        if (postCleanupRemainingMs <= 0L) {
            settle(IntroSettlementReason.ABSOLUTE_DEADLINE, notifyOwner = true)
            return
        }
        val postCleanupFadeMs = computeBoundedHandoffDurationMs(
            requestedFadeMs = handoffFadeMs,
            remainingBudgetMs = postCleanupRemainingMs,
            reducedMotion = reducedMotion,
        )
        if (postCleanupFadeMs <= 0) {
            settle(IntroSettlementReason.COMPLETED, notifyOwner = true)
            return
        }

        handoffDurationMs = postCleanupFadeMs
        val handle = scheduler.schedule(postCleanupFadeMs.toLong()) {
            onHandoffCompleted(token)
        }
        if (!ownerActive || stage != IntroStage.HANDING_OFF || activeToken != token) {
            handle.cancel()
            return
        }
        handoffDeadlineHandle = handle
        publishToActiveOwner()
    }

    fun onHandoffCompleted(token: Long) {
        if (!isActiveToken(token) || stage != IntroStage.HANDING_OFF) return
        val reason = if (monotonicNowMs() > absoluteDeadlineMs) {
            IntroSettlementReason.ABSOLUTE_DEADLINE
        } else {
            IntroSettlementReason.COMPLETED
        }
        settle(reason, notifyOwner = true)
    }

    fun onPlaybackError(token: Long, missingResource: Boolean = false) {
        if (!isMediaStageActive(token)) return
        val reason = if (missingResource) {
            IntroSettlementReason.MISSING_RESOURCE
        } else {
            IntroSettlementReason.MEDIA_ERROR
        }
        settle(reason, notifyOwner = true)
    }

    fun onSurfaceDestroyed(token: Long) {
        if (!isMediaStageActive(token)) return
        settle(IntroSettlementReason.SURFACE_DESTROYED, notifyOwner = true)
    }

    fun onUserSkip() {
        if (!ownerActive || !isOverlayActive()) return
        settle(IntroSettlementReason.USER_SKIP, notifyOwner = true)
    }

    fun onBackPressed() {
        if (!ownerActive || !isOverlayActive()) return
        settle(IntroSettlementReason.BACK_PRESSED, notifyOwner = true)
    }

    fun onConfigurationChanged() {
        if (!ownerActive || !isOverlayActive()) return
        settle(IntroSettlementReason.CONFIGURATION_CHANGED, notifyOwner = true)
    }

    fun onHostStopped() {
        val wasActive = ownerActive && isOverlayActive()
        if (wasActive) {
            // Clear overlay state once so warm return reveals the calculator immediately.
            settle(IntroSettlementReason.HOST_STOPPED, notifyOwner = true)
        } else if (stage != IntroStage.SETTLED) {
            settle(IntroSettlementReason.HOST_STOPPED, notifyOwner = false)
        }
        ownerActive = false
    }

    fun onHostDestroyed() {
        ownerActive = false
        settle(IntroSettlementReason.HOST_DESTROYED, notifyOwner = false)
    }

    private fun onPreparationDeadlineReached(token: Long) {
        if (!isMediaStageActive(token) || stage != IntroStage.PREPARING) return
        settle(IntroSettlementReason.PREPARATION_TIMEOUT, notifyOwner = true)
    }

    private fun onAbsoluteDeadlineReached(token: Long) {
        if (!isActiveToken(token)) return
        settle(IntroSettlementReason.ABSOLUTE_DEADLINE, notifyOwner = true)
    }

    private fun isOverlayActive(): Boolean =
        stage == IntroStage.PREPARING ||
            stage == IntroStage.PLAYING ||
            stage == IntroStage.HANDING_OFF

    private fun isActiveToken(token: Long): Boolean =
        ownerActive && token != 0L && token == activeToken && isOverlayActive()

    private fun isMediaStageActive(token: Long): Boolean =
        ownerActive && mediaAuthorityActive && token != 0L && token == activeToken &&
            (stage == IntroStage.PREPARING || stage == IntroStage.PLAYING)

    private fun settle(reason: IntroSettlementReason, notifyOwner: Boolean) {
        if (stage == IntroStage.SETTLED) {
            cancelAllDeadlines()
            releaseResourceOnce()
            return
        }
        stage = IntroStage.SETTLED
        handoffDurationMs = 0
        settlementReason = reason
        mediaAuthorityActive = false
        generation += 1L
        activeToken = 0L
        cancelAllDeadlines()
        releaseResourceOnce()
        if (notifyOwner && ownerActive) {
            publishToActiveOwner()
        }
    }

    private fun cancelPreparationDeadline() {
        prepDeadlineHandle?.cancel()
        prepDeadlineHandle = null
    }

    private fun cancelHandoffDeadline() {
        handoffDeadlineHandle?.cancel()
        handoffDeadlineHandle = null
    }

    private fun cancelAllDeadlines() {
        cancelPreparationDeadline()
        cancelHandoffDeadline()
        absoluteDeadlineHandle?.cancel()
        absoluteDeadlineHandle = null
    }

    private fun releaseResourceOnce() {
        val resource = attachedResource
        attachedResource = null
        if (resource != null && !resourceReleased) {
            resourceReleased = true
            resource.release()
        }
    }

    private fun publishToActiveOwner() {
        if (ownerActive) {
            onStateChanged(currentSnapshot())
        }
    }
}
