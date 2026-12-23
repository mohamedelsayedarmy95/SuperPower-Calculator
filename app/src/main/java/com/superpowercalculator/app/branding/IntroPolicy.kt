package com.superpowercalculator.app.branding

import java.util.concurrent.atomic.AtomicBoolean

const val INTRO_PREPARATION_TIMEOUT_MS: Long = 350L
const val INTRO_MAX_OVERLAY_LIFETIME_MS: Long = 4_000L
const val INTRO_HANDOFF_FADE_MS: Int = 180
const val BRAND_SURFACE_COLOR_ARGB: Long = 0xFF040B1AL
const val PORTRAIT_VIDEO_WIDTH: Int = 1080
const val PORTRAIT_VIDEO_HEIGHT: Int = 1920
const val LANDSCAPE_VIDEO_WIDTH: Int = 1920
const val LANDSCAPE_VIDEO_HEIGHT: Int = 1080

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

enum class IntroStage {
    IDLE,
    PREPARING,
    PLAYING,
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
    val settlementReason: IntroSettlementReason?,
) {
    val overlayVisible: Boolean
        get() = stage == IntroStage.PREPARING || stage == IntroStage.PLAYING

    val useSmoothHandoffFade: Boolean
        get() = stage == IntroStage.SETTLED && settlementReason == IntroSettlementReason.COMPLETED

    companion object {
        val NOT_ADMITTED_SNAPSHOT = IntroUiSnapshot(
            stage = IntroStage.SETTLED,
            firstFrameRendered = false,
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
 * Deterministic bounded state machine for a single admitted brand intro presentation.
 * Enforces monotonic preparation and absolute deadlines, ownership tokens, single
 * idempotent settlement, single resource release, and stopped/destroyed host silence.
 */
class IntroSessionStateMachine(
    private val monotonicNowMs: () -> Long,
    private val scheduler: IntroDeadlineScheduler,
    private val preparationTimeoutMs: Long = INTRO_PREPARATION_TIMEOUT_MS,
    private val maxOverlayLifetimeMs: Long = INTRO_MAX_OVERLAY_LIFETIME_MS,
    private val onStateChanged: (IntroUiSnapshot) -> Unit,
) {
    init {
        require(preparationTimeoutMs > 0L) { "preparationTimeoutMs must be positive" }
        require(maxOverlayLifetimeMs >= preparationTimeoutMs) {
            "maxOverlayLifetimeMs must be >= preparationTimeoutMs"
        }
    }

    private var stage: IntroStage = IntroStage.IDLE
    private var firstFrameRendered: Boolean = false
    private var settlementReason: IntroSettlementReason? = null
    private var generation: Long = 0L
    private var activeToken: Long = 0L
    private var ownerActive: Boolean = true
    private var admittedAtMs: Long = -1L
    private var preparationDeadlineMs: Long = -1L
    private var absoluteDeadlineMs: Long = -1L
    private var attachedResource: IntroPlaybackResource? = null
    private var resourceReleased: Boolean = false
    private var prepDeadlineHandle: IntroCancellable? = null
    private var absoluteDeadlineHandle: IntroCancellable? = null

    fun currentSnapshot(): IntroUiSnapshot = IntroUiSnapshot(
        stage = stage,
        firstFrameRendered = firstFrameRendered,
        settlementReason = settlementReason,
    )

    fun activeTokenOrNull(): Long? =
        if (ownerActive && (stage == IntroStage.PREPARING || stage == IntroStage.PLAYING)) {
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
        stage = IntroStage.PREPARING
        firstFrameRendered = false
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
        if (!isActiveToken(token)) {
            resource.release()
            return false
        }
        val existing = attachedResource
        if (existing != null && existing !== resource) {
            existing.release()
        }
        attachedResource = resource
        resourceReleased = false
        return true
    }

    fun onPrepared(token: Long): Boolean {
        if (!isActiveToken(token) || stage != IntroStage.PREPARING) {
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
        if (!isActiveToken(token) || stage != IntroStage.PREPARING) {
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
        if (!isActiveToken(token)) return
        settle(IntroSettlementReason.COMPLETED, notifyOwner = true)
    }

    fun onPlaybackError(token: Long, missingResource: Boolean = false) {
        if (!isActiveToken(token)) return
        val reason = if (missingResource) {
            IntroSettlementReason.MISSING_RESOURCE
        } else {
            IntroSettlementReason.MEDIA_ERROR
        }
        settle(reason, notifyOwner = true)
    }

    fun onSurfaceDestroyed(token: Long) {
        if (!isActiveToken(token)) return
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
        if (!isActiveToken(token) || stage != IntroStage.PREPARING) return
        settle(IntroSettlementReason.PREPARATION_TIMEOUT, notifyOwner = true)
    }

    private fun onAbsoluteDeadlineReached(token: Long) {
        if (!isActiveToken(token)) return
        settle(IntroSettlementReason.ABSOLUTE_DEADLINE, notifyOwner = true)
    }

    private fun isOverlayActive(): Boolean =
        stage == IntroStage.PREPARING || stage == IntroStage.PLAYING

    private fun isActiveToken(token: Long): Boolean =
        ownerActive && token != 0L && token == activeToken && isOverlayActive()

    private fun settle(reason: IntroSettlementReason, notifyOwner: Boolean) {
        if (stage == IntroStage.SETTLED) {
            cancelAllDeadlines()
            releaseResourceOnce()
            return
        }
        stage = IntroStage.SETTLED
        settlementReason = reason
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

    private fun cancelAllDeadlines() {
        cancelPreparationDeadline()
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
