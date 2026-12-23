package com.superpowercalculator.app.branding

import com.superpowercalculator.app.calculator.CalculationDispatcher
import com.superpowercalculator.app.calculator.CalculationSessionController
import com.superpowercalculator.app.calculator.MainThreadPoster
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM deterministic regression tests for the startup brand intro policy,
 * bounded monotonic deadlines, callback ownership, teardown idempotency, and
 * portrait/landscape viewport fit math (falsification matrix B-01..B-16).
 */
class IntroPolicyTest {
    @Test
    fun b01_freshEligibleLaunchAdmitsMotionIntro() {
        val gate = IntroAdmissionGate()
        assertEquals(
            IntroAdmissionOutcome.ADMIT_MOTION,
            gate.evaluateAndConsume(hasSavedInstanceState = false, reducedMotion = false),
        )
        assertTrue(gate.isConsumed())

        val clock = FakeMonotonicClock()
        val snapshots = mutableListOf<IntroUiSnapshot>()
        val resource = CountingPlaybackResource()
        val machine = IntroSessionStateMachine(
            monotonicNowMs = clock::nowMs,
            scheduler = clock,
            onStateChanged = snapshots::add,
        )

        val token = machine.admit()
        assertNotNull(token)
        assertTrue(machine.attachResource(token!!, resource))
        assertEquals(IntroStage.PREPARING, machine.currentSnapshot().stage)
        assertTrue(machine.currentSnapshot().overlayVisible)
        assertFalse(machine.currentSnapshot().firstFrameRendered)

        clock.advanceBy(120L)
        assertTrue(machine.onPrepared(token))
        clock.advanceBy(30L)
        machine.onFirstFrameRendered(token)
        assertEquals(IntroStage.PLAYING, machine.currentSnapshot().stage)
        assertTrue(machine.currentSnapshot().firstFrameRendered)

        clock.advanceBy(3_500L)
        machine.onPlaybackCompleted(token)
        val finalSnapshot = machine.currentSnapshot()
        assertEquals(IntroStage.SETTLED, finalSnapshot.stage)
        assertEquals(IntroSettlementReason.COMPLETED, finalSnapshot.settlementReason)
        assertFalse(finalSnapshot.overlayVisible)
        assertTrue(finalSnapshot.useSmoothHandoffFade)
        assertEquals(1, resource.releaseCount)
        assertEquals(3, snapshots.size)
    }

    @Test
    fun b02_reducedMotionRefusesVideoAdmissionAndConsumesGate() {
        val gate = IntroAdmissionGate()
        assertEquals(
            IntroAdmissionOutcome.SKIP_REDUCED_MOTION,
            gate.evaluateAndConsume(hasSavedInstanceState = false, reducedMotion = true),
        )
        assertTrue(gate.isConsumed())
        assertEquals(
            IntroAdmissionOutcome.SKIP_ALREADY_CONSUMED,
            gate.evaluateAndConsume(hasSavedInstanceState = false, reducedMotion = false),
        )
    }

    @Test
    fun b03_savedStateRecreationDoesNotReplay() {
        val gate = IntroAdmissionGate()
        assertEquals(
            IntroAdmissionOutcome.SKIP_SAVED_STATE_RECREATION,
            gate.evaluateAndConsume(hasSavedInstanceState = true, reducedMotion = false),
        )
        assertTrue(gate.isConsumed())
        assertEquals(
            IntroAdmissionOutcome.SKIP_ALREADY_CONSUMED,
            gate.evaluateAndConsume(hasSavedInstanceState = false, reducedMotion = false),
        )
    }

    @Test
    fun b04_warmForegroundReturnDoesNotReplay() {
        val gate = IntroAdmissionGate()
        assertEquals(
            IntroAdmissionOutcome.ADMIT_MOTION,
            gate.evaluateAndConsume(hasSavedInstanceState = false, reducedMotion = false),
        )
        assertEquals(
            IntroAdmissionOutcome.SKIP_ALREADY_CONSUMED,
            gate.evaluateAndConsume(hasSavedInstanceState = false, reducedMotion = false),
        )

        val clock = FakeMonotonicClock()
        val snapshots = mutableListOf<IntroUiSnapshot>()
        val resource = CountingPlaybackResource()
        val machine = IntroSessionStateMachine(
            monotonicNowMs = clock::nowMs,
            scheduler = clock,
            onStateChanged = snapshots::add,
        )
        val token = requireNotNull(machine.admit())
        assertTrue(machine.attachResource(token, resource))
        machine.onHostStopped()

        assertEquals(IntroStage.SETTLED, machine.currentSnapshot().stage)
        assertEquals(IntroSettlementReason.HOST_STOPPED, machine.currentSnapshot().settlementReason)
        assertFalse(machine.currentSnapshot().overlayVisible)
        assertEquals(1, resource.releaseCount)
        assertNull(machine.admit())
    }

    @Test
    fun b05_rotationOrConfigurationChangeTerminatesWithoutRestarting() {
        val clock = FakeMonotonicClock()
        val resource = CountingPlaybackResource()
        val machine = IntroSessionStateMachine(
            monotonicNowMs = clock::nowMs,
            scheduler = clock,
            onStateChanged = {},
        )
        val token = requireNotNull(machine.admit())
        assertTrue(machine.attachResource(token, resource))
        clock.advanceBy(100L)
        assertTrue(machine.onPrepared(token))
        machine.onFirstFrameRendered(token)

        machine.onConfigurationChanged()
        assertEquals(IntroStage.SETTLED, machine.currentSnapshot().stage)
        assertEquals(IntroSettlementReason.CONFIGURATION_CHANGED, machine.currentSnapshot().settlementReason)
        assertFalse(machine.currentSnapshot().overlayVisible)
        assertFalse(machine.currentSnapshot().useSmoothHandoffFade)
        assertEquals(1, resource.releaseCount)
        assertNull(machine.admit())
    }

    @Test
    fun b06_userSkipSettlesIntroExactlyOnce() {
        val clock = FakeMonotonicClock()
        val snapshots = mutableListOf<IntroUiSnapshot>()
        val resource = CountingPlaybackResource()
        val machine = IntroSessionStateMachine(
            monotonicNowMs = clock::nowMs,
            scheduler = clock,
            onStateChanged = snapshots::add,
        )
        val token = requireNotNull(machine.admit())
        assertTrue(machine.attachResource(token, resource))

        machine.onUserSkip()
        val countAfterSkip = snapshots.size
        machine.onUserSkip()
        machine.onPlaybackCompleted(token)

        assertEquals(IntroStage.SETTLED, machine.currentSnapshot().stage)
        assertEquals(IntroSettlementReason.USER_SKIP, machine.currentSnapshot().settlementReason)
        assertFalse(machine.currentSnapshot().overlayVisible)
        assertFalse(machine.currentSnapshot().useSmoothHandoffFade)
        assertEquals(countAfterSkip, snapshots.size)
        assertEquals(1, resource.releaseCount)
    }

    @Test
    fun b07_backDuringIntroDismissesIntroToCalculator() {
        val clock = FakeMonotonicClock()
        val snapshots = mutableListOf<IntroUiSnapshot>()
        val resource = CountingPlaybackResource()
        val machine = IntroSessionStateMachine(
            monotonicNowMs = clock::nowMs,
            scheduler = clock,
            onStateChanged = snapshots::add,
        )
        val token = requireNotNull(machine.admit())
        assertTrue(machine.attachResource(token, resource))
        clock.advanceBy(80L)
        assertTrue(machine.onPrepared(token))
        machine.onFirstFrameRendered(token)

        machine.onBackPressed()
        val settledCount = snapshots.size
        machine.onBackPressed()

        assertEquals(IntroStage.SETTLED, machine.currentSnapshot().stage)
        assertEquals(IntroSettlementReason.BACK_PRESSED, machine.currentSnapshot().settlementReason)
        assertFalse(machine.currentSnapshot().overlayVisible)
        assertFalse(machine.currentSnapshot().useSmoothHandoffFade)
        assertEquals(settledCount, snapshots.size)
        assertEquals(1, resource.releaseCount)
    }

    @Test
    fun b08_decoderPreparationTimeoutRevealsCalculator() {
        val clock = FakeMonotonicClock()
        val resource = CountingPlaybackResource()
        val machine = IntroSessionStateMachine(
            monotonicNowMs = clock::nowMs,
            scheduler = clock,
            onStateChanged = {},
        )
        val token = requireNotNull(machine.admit())
        assertTrue(machine.attachResource(token, resource))

        clock.advanceBy(INTRO_PREPARATION_TIMEOUT_MS - 1L)
        assertEquals(IntroStage.PREPARING, machine.currentSnapshot().stage)

        clock.advanceBy(1L)
        assertEquals(IntroStage.SETTLED, machine.currentSnapshot().stage)
        assertEquals(IntroSettlementReason.PREPARATION_TIMEOUT, machine.currentSnapshot().settlementReason)
        assertFalse(machine.currentSnapshot().overlayVisible)
        assertEquals(1, resource.releaseCount)
        assertFalse(machine.onPrepared(token))
    }

    @Test
    fun b09_absoluteOverlayDeadlineCannotBeExtended() {
        val clock = FakeMonotonicClock(initialMs = 10_000L)
        val resource = CountingPlaybackResource()
        val machine = IntroSessionStateMachine(
            monotonicNowMs = clock::nowMs,
            scheduler = clock,
            onStateChanged = {},
        )
        val token = requireNotNull(machine.admit())
        assertTrue(machine.attachResource(token, resource))

        clock.advanceBy(250L)
        assertTrue(machine.onPrepared(token))
        machine.onFirstFrameRendered(token)
        assertEquals(IntroStage.PLAYING, machine.currentSnapshot().stage)

        // Advance to 1 ms before the original admission + 4,000 ms deadline.
        clock.advanceBy(INTRO_MAX_OVERLAY_LIFETIME_MS - 251L)
        assertEquals(IntroStage.PLAYING, machine.currentSnapshot().stage)

        // At exact admission + 4,000 ms, the overlay must settle regardless of preparation offset.
        clock.advanceBy(1L)
        assertEquals(IntroStage.SETTLED, machine.currentSnapshot().stage)
        assertEquals(IntroSettlementReason.ABSOLUTE_DEADLINE, machine.currentSnapshot().settlementReason)
        assertFalse(machine.currentSnapshot().overlayVisible)
        assertEquals(1, resource.releaseCount)
    }

    @Test
    fun b10_decoderFailureAndMissingResourceRevealCalculator() {
        for (missing in listOf(false, true)) {
            val clock = FakeMonotonicClock()
            val resource = CountingPlaybackResource()
            val machine = IntroSessionStateMachine(
                monotonicNowMs = clock::nowMs,
                scheduler = clock,
                onStateChanged = {},
            )
            val token = requireNotNull(machine.admit())
            assertTrue(machine.attachResource(token, resource))

            machine.onPlaybackError(token, missingResource = missing)
            assertEquals(IntroStage.SETTLED, machine.currentSnapshot().stage)
            assertEquals(
                if (missing) IntroSettlementReason.MISSING_RESOURCE else IntroSettlementReason.MEDIA_ERROR,
                machine.currentSnapshot().settlementReason,
            )
            assertFalse(machine.currentSnapshot().overlayVisible)
            assertEquals(1, resource.releaseCount)
        }

        val clock = FakeMonotonicClock()
        val resource = CountingPlaybackResource()
        val machine = IntroSessionStateMachine(
            monotonicNowMs = clock::nowMs,
            scheduler = clock,
            onStateChanged = {},
        )
        val token = requireNotNull(machine.admit())
        assertTrue(machine.attachResource(token, resource))
        machine.onSurfaceDestroyed(token)
        assertEquals(IntroSettlementReason.SURFACE_DESTROYED, machine.currentSnapshot().settlementReason)
        assertEquals(1, resource.releaseCount)
    }

    @Test
    fun b11_lateCallbackCannotReviveSettledIntro() {
        val clock = FakeMonotonicClock()
        val snapshots = mutableListOf<IntroUiSnapshot>()
        val resource = CountingPlaybackResource()
        val machine = IntroSessionStateMachine(
            monotonicNowMs = clock::nowMs,
            scheduler = clock,
            onStateChanged = snapshots::add,
        )
        val token = requireNotNull(machine.admit())
        assertTrue(machine.attachResource(token, resource))
        machine.onUserSkip()

        val countAfterSettle = snapshots.size
        val lateResource = CountingPlaybackResource()
        assertFalse(machine.attachResource(token, lateResource))
        assertEquals(1, lateResource.releaseCount)
        assertFalse(machine.onPrepared(token))
        machine.onFirstFrameRendered(token)
        machine.onPlaybackCompleted(token)
        machine.onPlaybackError(token)
        clock.advanceBy(10_000L)
        assertNull(machine.admit())

        assertEquals(countAfterSettle, snapshots.size)
        assertEquals(IntroStage.SETTLED, machine.currentSnapshot().stage)
        assertEquals(IntroSettlementReason.USER_SKIP, machine.currentSnapshot().settlementReason)
        assertFalse(machine.currentSnapshot().overlayVisible)
    }

    @Test
    fun b12_duplicateTerminalCallbacksAreHarmless() {
        val clock = FakeMonotonicClock()
        val snapshots = mutableListOf<IntroUiSnapshot>()
        val resource = CountingPlaybackResource()
        val machine = IntroSessionStateMachine(
            monotonicNowMs = clock::nowMs,
            scheduler = clock,
            onStateChanged = snapshots::add,
        )
        val token = requireNotNull(machine.admit())
        assertTrue(machine.attachResource(token, resource))
        assertTrue(machine.onPrepared(token))
        machine.onFirstFrameRendered(token)

        machine.onPlaybackCompleted(token)
        val countAfterFirstTerminal = snapshots.size

        machine.onPlaybackCompleted(token)
        machine.onPlaybackError(token)
        machine.onUserSkip()
        machine.onBackPressed()
        machine.onSurfaceDestroyed(token)
        machine.onConfigurationChanged()

        assertEquals(countAfterFirstTerminal, snapshots.size)
        assertEquals(IntroSettlementReason.COMPLETED, machine.currentSnapshot().settlementReason)
        assertEquals(1, resource.releaseCount)
    }

    @Test
    fun b13_resourceReleaseIsIdempotentAcrossSettlementAndTeardown() {
        val clock = FakeMonotonicClock()
        val resource = CountingPlaybackResource()
        val machine = IntroSessionStateMachine(
            monotonicNowMs = clock::nowMs,
            scheduler = clock,
            onStateChanged = {},
        )
        val token = requireNotNull(machine.admit())
        assertTrue(machine.attachResource(token, resource))

        machine.onUserSkip()
        machine.onHostStopped()
        machine.onHostDestroyed()
        clock.advanceBy(10_000L)

        assertEquals(1, resource.releaseCount)
    }

    @Test
    fun b14_stoppedOrDestroyedOwnerCannotPublishNewPlaybackState() {
        // Stopped owner clears overlay once on stop and emits nothing afterwards.
        val stopClock = FakeMonotonicClock()
        val stopSnapshots = mutableListOf<IntroUiSnapshot>()
        val stopResource = CountingPlaybackResource()
        val stopMachine = IntroSessionStateMachine(
            monotonicNowMs = stopClock::nowMs,
            scheduler = stopClock,
            onStateChanged = stopSnapshots::add,
        )
        val stopToken = requireNotNull(stopMachine.admit())
        assertTrue(stopMachine.attachResource(stopToken, stopResource))
        stopMachine.onHostStopped()
        val countAtStop = stopSnapshots.size

        assertFalse(stopMachine.onPrepared(stopToken))
        stopMachine.onFirstFrameRendered(stopToken)
        stopMachine.onPlaybackCompleted(stopToken)
        stopMachine.onPlaybackError(stopToken)
        stopClock.advanceBy(10_000L)
        assertNull(stopMachine.admit())
        assertEquals(countAtStop, stopSnapshots.size)
        assertEquals(1, stopResource.releaseCount)

        // Destroyed owner receives zero callbacks on destroy or afterwards.
        val destroyClock = FakeMonotonicClock()
        val destroySnapshots = mutableListOf<IntroUiSnapshot>()
        val destroyResource = CountingPlaybackResource()
        val destroyMachine = IntroSessionStateMachine(
            monotonicNowMs = destroyClock::nowMs,
            scheduler = destroyClock,
            onStateChanged = destroySnapshots::add,
        )
        val destroyToken = requireNotNull(destroyMachine.admit())
        assertTrue(destroyMachine.attachResource(destroyToken, destroyResource))
        val countBeforeDestroy = destroySnapshots.size

        destroyMachine.onHostDestroyed()
        assertFalse(destroyMachine.onPrepared(destroyToken))
        destroyMachine.onFirstFrameRendered(destroyToken)
        destroyMachine.onPlaybackCompleted(destroyToken)
        destroyClock.advanceBy(10_000L)
        assertNull(destroyMachine.admit())

        assertEquals(countBeforeDestroy, destroySnapshots.size)
        assertEquals(1, destroyResource.releaseCount)
    }

    @Test
    fun b15_introDismissalDoesNotMutateOrRecreateCalculationSession() {
        val noOpDispatcher = object : CalculationDispatcher {
            override fun submit(task: Runnable): Boolean = false
            override fun shutdown() = Unit
        }
        val controller = CalculationSessionController(
            dispatcher = noOpDispatcher,
            mainPoster = MainThreadPoster { action -> action.run() },
        )
        controller.onInsertText("2+3*4")
        val beforeSessionId = controller.currentState.sessionId
        val beforeHostEpoch = controller.currentState.hostEpoch
        val beforeRevision = controller.currentState.revision
        assertEquals("2+3*4", controller.currentState.draft.text)

        val clock = FakeMonotonicClock()
        val resource = CountingPlaybackResource()
        val machine = IntroSessionStateMachine(
            monotonicNowMs = clock::nowMs,
            scheduler = clock,
            onStateChanged = {},
        )
        val token = requireNotNull(machine.admit())
        assertTrue(machine.attachResource(token, resource))
        machine.onUserSkip()

        assertEquals(beforeSessionId, controller.currentState.sessionId)
        assertEquals(beforeHostEpoch, controller.currentState.hostEpoch)
        assertEquals(beforeRevision, controller.currentState.revision)
        assertEquals("2+3*4", controller.currentState.draft.text)
        assertEquals(IntroStage.SETTLED, machine.currentSnapshot().stage)
    }

    @Test
    fun b16_portraitAndLandscapeSelectionAndAspectPreservingFit() {
        val portrait = IntroOrientation.fromViewport(widthPx = 1080, heightPx = 2400)
        assertEquals(IntroOrientation.PORTRAIT, portrait)
        assertEquals("raw", portrait.rawResourceDirectory)
        assertEquals("drawable-nodpi", portrait.fallbackDrawableDirectory)
        assertEquals(1080, portrait.videoWidth)
        assertEquals(1920, portrait.videoHeight)

        val landscape = IntroOrientation.fromViewport(widthPx = 2400, heightPx = 1080)
        assertEquals(IntroOrientation.LANDSCAPE, landscape)
        assertEquals("raw-land", landscape.rawResourceDirectory)
        assertEquals("drawable-land-nodpi", landscape.fallbackDrawableDirectory)
        assertEquals(1920, landscape.videoWidth)
        assertEquals(1080, landscape.videoHeight)

        // Tall 20:9 portrait phone containing 9:16 video without distortion or cropping.
        val tallPortraitFit = computeContainedViewportFit(1080f, 2400f, 1080, 1920)
        assertEquals(1f, tallPortraitFit.scaleX, 1e-5f)
        assertEquals(0.8f, tallPortraitFit.scaleY, 1e-5f)
        assertEquals(1080f, tallPortraitFit.fittedWidth, 1e-3f)
        assertEquals(1920f, tallPortraitFit.fittedHeight, 1e-3f)

        // Wide 20:9 landscape phone containing 16:9 video without distortion or cropping.
        val wideLandscapeFit = computeContainedViewportFit(2400f, 1080f, 1920, 1080)
        assertEquals(0.8f, wideLandscapeFit.scaleX, 1e-5f)
        assertEquals(1f, wideLandscapeFit.scaleY, 1e-5f)
        assertEquals(1920f, wideLandscapeFit.fittedWidth, 1e-3f)
        assertEquals(1080f, wideLandscapeFit.fittedHeight, 1e-3f)

        // 4:3 landscape tablet containing 16:9 video without clipping wordmark.
        val tabletLandscapeFit = computeContainedViewportFit(1600f, 1200f, 1920, 1080)
        assertEquals(1f, tabletLandscapeFit.scaleX, 1e-5f)
        assertEquals(0.75f, tabletLandscapeFit.scaleY, 1e-5f)
        assertEquals(1600f, tabletLandscapeFit.fittedWidth, 1e-3f)
        assertEquals(900f, tabletLandscapeFit.fittedHeight, 1e-3f)

        // Defensive non-positive viewport returns identity scale safely.
        val invalidFit = computeContainedViewportFit(0f, -10f, 1080, 1920)
        assertEquals(1f, invalidFit.scaleX, 1e-5f)
        assertEquals(1f, invalidFit.scaleY, 1e-5f)
        assertEquals(0f, invalidFit.fittedWidth, 1e-5f)
        assertEquals(0f, invalidFit.fittedHeight, 1e-5f)
    }

    private class CountingPlaybackResource : IntroPlaybackResource {
        var releaseCount: Int = 0
            private set

        override fun release() {
            releaseCount += 1
        }
    }

    private class FakeMonotonicClock(initialMs: Long = 0L) : IntroDeadlineScheduler {
        private var currentMs: Long = initialMs
        private var nextId: Long = 0L
        private val scheduled = mutableListOf<ScheduledTask>()

        fun nowMs(): Long = currentMs

        override fun schedule(delayMs: Long, task: Runnable): IntroCancellable {
            val entry = ScheduledTask(
                id = ++nextId,
                dueAtMs = currentMs + delayMs.coerceAtLeast(0L),
                task = task,
            )
            scheduled.add(entry)
            return IntroCancellable {
                entry.cancelled = true
            }
        }

        fun advanceBy(deltaMs: Long) {
            require(deltaMs >= 0L)
            val targetMs = currentMs + deltaMs
            while (true) {
                val next = scheduled
                    .filter { !it.cancelled && !it.executed && it.dueAtMs <= targetMs }
                    .minWithOrNull(compareBy<ScheduledTask> { it.dueAtMs }.thenBy { it.id })
                    ?: break
                currentMs = next.dueAtMs
                next.executed = true
                next.task.run()
            }
            currentMs = targetMs
        }

        private class ScheduledTask(
            val id: Long,
            val dueAtMs: Long,
            val task: Runnable,
            var cancelled: Boolean = false,
            var executed: Boolean = false,
        )
    }
}
