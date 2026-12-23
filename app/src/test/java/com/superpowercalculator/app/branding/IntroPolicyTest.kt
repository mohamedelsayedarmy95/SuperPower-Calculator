package com.superpowercalculator.app.branding

import com.superpowercalculator.app.calculator.CalculationDispatcher
import com.superpowercalculator.app.calculator.CalculationSessionController
import com.superpowercalculator.app.calculator.MainThreadPoster
import com.superpowercalculator.app.calculator.RealExactEngineAdapter
import com.superpowercalculator.math.contracts.BindingSlot
import com.superpowercalculator.math.contracts.Rational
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
        val handoffSnapshot = machine.currentSnapshot()
        assertEquals(IntroStage.HANDING_OFF, handoffSnapshot.stage)
        assertEquals(INTRO_HANDOFF_FADE_MS, handoffSnapshot.handoffDurationMs)
        assertTrue(handoffSnapshot.blocksCalculatorInteraction)
        assertFalse(handoffSnapshot.mediaSurfaceActive)
        assertEquals(1, resource.releaseCount)

        clock.advanceBy(INTRO_HANDOFF_FADE_MS.toLong())
        val finalSnapshot = machine.currentSnapshot()
        assertEquals(IntroStage.SETTLED, finalSnapshot.stage)
        assertEquals(IntroSettlementReason.COMPLETED, finalSnapshot.settlementReason)
        assertFalse(finalSnapshot.blocksCalculatorInteraction)
        assertEquals(0, finalSnapshot.handoffDurationMs)
        assertEquals(1, resource.releaseCount)
        assertEquals(4, snapshots.size)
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
        assertFalse(machine.currentSnapshot().blocksCalculatorInteraction)
        assertEquals(0, machine.currentSnapshot().handoffDurationMs)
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
        assertFalse(machine.currentSnapshot().blocksCalculatorInteraction)
        assertEquals(0, machine.currentSnapshot().handoffDurationMs)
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
        assertFalse(machine.currentSnapshot().blocksCalculatorInteraction)
        assertEquals(0, machine.currentSnapshot().handoffDurationMs)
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
        assertEquals(IntroStage.HANDING_OFF, machine.currentSnapshot().stage)
        machine.onHandoffCompleted(token)
        val countAfterFirstTerminal = snapshots.size

        machine.onPlaybackCompleted(token)
        machine.onHandoffCompleted(token)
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
    fun b15_productionStartupHostBlocksObscuredEditsAndPreservesSessionAcrossDismissals() {
        val dismissalPaths = listOf(
            "skip" to { host: StartupInteractionHost, _: IntroSessionStateMachine, _: Long, _: FakeMonotonicClock ->
                host.onUserSkip()
            },
            "back" to { host: StartupInteractionHost, _: IntroSessionStateMachine, _: Long, _: FakeMonotonicClock ->
                host.onBackPressed()
            },
            "natural_handoff" to { host: StartupInteractionHost, machine: IntroSessionStateMachine, token: Long, clock: FakeMonotonicClock ->
                clock.advanceBy(100L)
                assertTrue(machine.onPrepared(token))
                machine.onFirstFrameRendered(token)
                clock.advanceBy(3_400L)
                machine.onPlaybackCompleted(token)
                assertEquals(IntroStage.HANDING_OFF, host.currentSnapshot.stage)
                // Calculator actions remain blocked during handoff fade.
                assertFalse(host.dispatchCalculatorAction { error("must not run during handoff") })
                host.onHandoffCompleted()
            },
            "prep_timeout" to { _: StartupInteractionHost, _: IntroSessionStateMachine, _: Long, clock: FakeMonotonicClock ->
                clock.advanceBy(INTRO_PREPARATION_TIMEOUT_MS)
            },
            "media_error" to { _: StartupInteractionHost, machine: IntroSessionStateMachine, token: Long, _: FakeMonotonicClock ->
                machine.onPlaybackError(token, missingResource = false)
            },
            "host_stop" to { host: StartupInteractionHost, _: IntroSessionStateMachine, _: Long, _: FakeMonotonicClock ->
                host.onHostStopped()
            },
        )

        for ((label, dismiss) in dismissalPaths) {
            val pending = ArrayDeque<Runnable>()
            val controller = CalculationSessionController(
                engine = RealExactEngineAdapter(),
                dispatcher = object : CalculationDispatcher {
                    override fun submit(task: Runnable): Boolean {
                        pending.addLast(task)
                        return true
                    }

                    override fun shutdown() = Unit
                },
                mainPoster = MainThreadPoster { action -> action.run() },
            )
            // Populate real calculator state: accepted exact result (Ans=12), stored Mem=12,
            // history entry, and an active unsaved draft.
            controller.onInsertText("5+7")
            controller.onCalculate()
            pending.removeFirst().run()
            val ctx = requireNotNull(controller.currentState.visibleResultContext)
            controller.onMemoryStore(ctx)
            controller.onClear()
            controller.onInsertText("Ans+3")

            val beforeSessionId = controller.currentState.sessionId
            val beforeHostEpoch = controller.currentState.hostEpoch
            val beforeRevision = controller.currentState.revision
            val beforeHistory = controller.currentState.historyEntries
            val beforeLiveValues = controller.currentState.liveValues
            assertEquals("Ans+3", controller.currentState.draft.text)
            assertEquals(1, beforeHistory.size)
            assertEquals(Rational.of(12L), controller.currentState.liveValue(BindingSlot.MEM)?.binding?.value)

            val clock = FakeMonotonicClock()
            val resource = CountingPlaybackResource()
            val machine = IntroSessionStateMachine(
                monotonicNowMs = clock::nowMs,
                scheduler = clock,
                onStateChanged = {},
            )
            val token = requireNotNull(machine.admit())
            assertTrue(machine.attachResource(token, resource))
            val host = StartupInteractionHost(machine)

            // Obscured calculator mutations routed through the production host boundary must be blocked.
            assertFalse("$label: clear blocked while active", host.dispatchCalculatorAction { controller.onClear() })
            assertFalse("$label: insert blocked while active", host.dispatchCalculatorAction { controller.onInsertText("9") })
            assertFalse("$label: clearHistory blocked while active", host.dispatchCalculatorAction { controller.onClearHistory() })
            assertFalse("$label: clearMemory blocked while active", host.dispatchCalculatorAction { controller.onMemoryClear() })

            // Dismiss intro through the production host boundary.
            dismiss(host, machine, token, clock)
            assertEquals("$label: settled", IntroStage.SETTLED, host.currentSnapshot.stage)
            assertTrue("$label: interaction restored", host.isCalculatorInteractionAllowed)

            // Verify zero unintended calculator mutation occurred across intro dismissal.
            assertEquals("$label: sessionId preserved", beforeSessionId, controller.currentState.sessionId)
            assertEquals("$label: hostEpoch preserved", beforeHostEpoch, controller.currentState.hostEpoch)
            assertEquals("$label: revision preserved", beforeRevision, controller.currentState.revision)
            assertEquals("$label: draft preserved", "Ans+3", controller.currentState.draft.text)
            assertEquals("$label: history preserved", beforeHistory, controller.currentState.historyEntries)
            assertEquals("$label: liveValues preserved", beforeLiveValues, controller.currentState.liveValues)

            // Immediately after dismissal, actions routed through the same production host act on
            // the preserved controller instance.
            assertTrue("$label: post-dismiss edit admitted", host.dispatchCalculatorAction { controller.onInsertText("+1") })
            assertEquals("$label: draft updated on same session", "Ans+3+1", controller.currentState.draft.text)
            assertEquals("$label: sessionId still unchanged", beforeSessionId, controller.currentState.sessionId)
            assertEquals("$label: history still preserved", beforeHistory, controller.currentState.historyEntries)
        }
    }

    @Test
    fun b16_portraitAndLandscapeSelectionAndAspectPreservingFit() {
        // Production selector (IntroPlayback.kt -> Configuration.ORIENTATION_LANDSCAPE).
        val flagPortrait = IntroOrientation.fromLandscapeFlag(isLandscape = false)
        assertEquals(IntroOrientation.PORTRAIT, flagPortrait)
        assertEquals("raw", flagPortrait.rawResourceDirectory)
        assertEquals("drawable-nodpi", flagPortrait.fallbackDrawableDirectory)
        assertEquals(1080, flagPortrait.videoWidth)
        assertEquals(1920, flagPortrait.videoHeight)

        val flagLandscape = IntroOrientation.fromLandscapeFlag(isLandscape = true)
        assertEquals(IntroOrientation.LANDSCAPE, flagLandscape)
        assertEquals("raw-land", flagLandscape.rawResourceDirectory)
        assertEquals("drawable-land-nodpi", flagLandscape.fallbackDrawableDirectory)
        assertEquals(1920, flagLandscape.videoWidth)
        assertEquals(1080, flagLandscape.videoHeight)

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

    @Test
    fun bf03_naturalCompletionWithAmpleBudgetUsesApprovedFadeWithinDeadline() {
        val clock = FakeMonotonicClock()
        val resource = CountingPlaybackResource()
        val machine = IntroSessionStateMachine(
            monotonicNowMs = clock::nowMs,
            scheduler = clock,
            onStateChanged = {},
        )
        val token = requireNotNull(machine.admit())
        assertTrue(machine.attachResource(token, resource))
        clock.advanceBy(150L)
        assertTrue(machine.onPrepared(token))
        machine.onFirstFrameRendered(token)

        // Complete at t = 3,500 ms (500 ms remaining >= 180 ms approved fade).
        clock.advanceBy(3_350L)
        machine.onPlaybackCompleted(token)
        assertEquals(IntroStage.HANDING_OFF, machine.currentSnapshot().stage)
        assertEquals(INTRO_HANDOFF_FADE_MS, machine.currentSnapshot().handoffDurationMs)
        assertTrue(machine.currentSnapshot().blocksCalculatorInteraction)
        assertEquals(1, resource.releaseCount)

        clock.advanceBy(INTRO_HANDOFF_FADE_MS - 1L)
        assertEquals(IntroStage.HANDING_OFF, machine.currentSnapshot().stage)

        clock.advanceBy(1L)
        assertEquals(3_680L, clock.nowMs())
        assertEquals(IntroStage.SETTLED, machine.currentSnapshot().stage)
        assertEquals(IntroSettlementReason.COMPLETED, machine.currentSnapshot().settlementReason)
        assertFalse(machine.currentSnapshot().blocksCalculatorInteraction)
    }

    @Test
    fun bf03_naturalCompletionWithLessThan180MsRemainingClampsFadeToBudget() {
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

        // Complete at t = 3,900 ms -> only 100 ms remain before the 4,000 ms absolute deadline.
        clock.advanceBy(3_800L)
        machine.onPlaybackCompleted(token)
        assertEquals(IntroStage.HANDING_OFF, machine.currentSnapshot().stage)
        assertEquals(100, machine.currentSnapshot().handoffDurationMs)
        assertTrue(machine.currentSnapshot().blocksCalculatorInteraction)
        assertEquals(1, resource.releaseCount)

        // Still bounded at t = 3,999 ms, and must settle by t = 4,000 ms (never 4,080 ms).
        clock.advanceBy(99L)
        assertEquals(IntroStage.HANDING_OFF, machine.currentSnapshot().stage)
        clock.advanceBy(1L)
        assertEquals(INTRO_MAX_OVERLAY_LIFETIME_MS, clock.nowMs())
        assertEquals(IntroStage.SETTLED, machine.currentSnapshot().stage)
        assertFalse(machine.currentSnapshot().blocksCalculatorInteraction)
    }

    @Test
    fun bf03_naturalCompletionAt3999MsDismissesImmediatelyWithoutExceedingDeadline() {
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

        // At t = 3,999 ms only 1 ms remains (< 16 ms minimum single-frame fade) -> immediate settle.
        clock.advanceBy(3_899L)
        assertEquals(3_999L, clock.nowMs())
        machine.onPlaybackCompleted(token)

        assertEquals(IntroStage.SETTLED, machine.currentSnapshot().stage)
        assertEquals(IntroSettlementReason.COMPLETED, machine.currentSnapshot().settlementReason)
        assertEquals(0, machine.currentSnapshot().handoffDurationMs)
        assertFalse(machine.currentSnapshot().blocksCalculatorInteraction)
        assertEquals(1, resource.releaseCount)
    }

    @Test
    fun bf03_naturalCompletionAtOrAfter4000MsSettlesImmediatelyAsAbsoluteDeadline() {
        val clock = FakeMonotonicClock()
        val resource = CountingPlaybackResource()
        // Custom scheduler that withholds automatic timer execution so we directly test
        // late callback arrival at t = 4,000 ms and t = 4,050 ms.
        for (completionTimeMs in listOf(4_000L, 4_050L)) {
            var now = 0L
            val machine = IntroSessionStateMachine(
                monotonicNowMs = { now },
                scheduler = IntroDeadlineScheduler { _, _ -> IntroCancellable {} },
                onStateChanged = {},
            )
            val token = requireNotNull(machine.admit())
            val localResource = CountingPlaybackResource()
            assertTrue(machine.attachResource(token, localResource))
            now = 100L
            assertTrue(machine.onPrepared(token))
            machine.onFirstFrameRendered(token)

            now = completionTimeMs
            machine.onPlaybackCompleted(token)
            assertEquals(IntroStage.SETTLED, machine.currentSnapshot().stage)
            assertEquals(IntroSettlementReason.ABSOLUTE_DEADLINE, machine.currentSnapshot().settlementReason)
            assertEquals(0, machine.currentSnapshot().handoffDurationMs)
            assertFalse(machine.currentSnapshot().blocksCalculatorInteraction)
            assertEquals(1, localResource.releaseCount)
        }
        // Verify helper directly at boundary values as well.
        assertEquals(0, computeBoundedHandoffDurationMs(remainingBudgetMs = 0L, reducedMotion = false))
        assertEquals(0, computeBoundedHandoffDurationMs(remainingBudgetMs = -50L, reducedMotion = false))
        assertEquals(0, computeBoundedHandoffDurationMs(remainingBudgetMs = 1L, reducedMotion = false))
        assertEquals(16, computeBoundedHandoffDurationMs(remainingBudgetMs = 16L, reducedMotion = false))
        assertEquals(100, computeBoundedHandoffDurationMs(remainingBudgetMs = 100L, reducedMotion = false))
        assertEquals(180, computeBoundedHandoffDurationMs(remainingBudgetMs = 500L, reducedMotion = false))
        assertEquals(0, computeBoundedHandoffDurationMs(remainingBudgetMs = 500L, reducedMotion = true))
        assertEquals(0, resource.releaseCount)
        assertEquals(0L, clock.nowMs())
    }

    @Test
    fun bf03_absoluteTimeoutDuringHandoffForcesImmediateSettlementAndRejectsLateCallback() {
        val clock = FakeMonotonicClock()
        val snapshots = mutableListOf<IntroUiSnapshot>()
        val machine = IntroSessionStateMachine(
            monotonicNowMs = clock::nowMs,
            scheduler = clock,
            onStateChanged = snapshots::add,
        )
        val token = requireNotNull(machine.admit())
        clock.advanceBy(100L)
        assertTrue(machine.onPrepared(token))
        machine.onFirstFrameRendered(token)

        // Complete at 3,900 ms; absolute deadline (scheduled earlier at 4,000 ms) fires first.
        clock.advanceBy(3_800L)
        machine.onPlaybackCompleted(token)
        assertEquals(IntroStage.HANDING_OFF, machine.currentSnapshot().stage)

        clock.advanceBy(100L)
        assertEquals(IntroStage.SETTLED, machine.currentSnapshot().stage)
        assertEquals(IntroSettlementReason.ABSOLUTE_DEADLINE, machine.currentSnapshot().settlementReason)
        val countAtDeadline = snapshots.size

        // Late animation finishedListener callback must be ignored.
        machine.onHandoffCompleted(token)
        assertEquals(countAtDeadline, snapshots.size)
        assertEquals(IntroSettlementReason.ABSOLUTE_DEADLINE, machine.currentSnapshot().settlementReason)
    }

    @Test
    fun bf03_skipAndBackDuringHandoffDismissImmediately() {
        for (useBack in listOf(false, true)) {
            val clock = FakeMonotonicClock()
            val snapshots = mutableListOf<IntroUiSnapshot>()
            val machine = IntroSessionStateMachine(
                monotonicNowMs = clock::nowMs,
                scheduler = clock,
                onStateChanged = snapshots::add,
            )
            val token = requireNotNull(machine.admit())
            clock.advanceBy(100L)
            assertTrue(machine.onPrepared(token))
            machine.onFirstFrameRendered(token)
            clock.advanceBy(3_400L)
            machine.onPlaybackCompleted(token)
            assertEquals(IntroStage.HANDING_OFF, machine.currentSnapshot().stage)

            if (useBack) machine.onBackPressed() else machine.onUserSkip()
            val settledCount = snapshots.size
            assertEquals(IntroStage.SETTLED, machine.currentSnapshot().stage)
            assertEquals(
                if (useBack) IntroSettlementReason.BACK_PRESSED else IntroSettlementReason.USER_SKIP,
                machine.currentSnapshot().settlementReason,
            )
            assertFalse(machine.currentSnapshot().blocksCalculatorInteraction)

            // Advancing past original fade/absolute deadlines and firing late callback changes nothing.
            clock.advanceBy(1_000L)
            machine.onHandoffCompleted(token)
            assertEquals(settledCount, snapshots.size)
        }
    }

    @Test
    fun bf03_hostStopAndDestroyDuringHandoffSettleImmediatelyAndSilenceCallbacks() {
        val stopClock = FakeMonotonicClock()
        val stopSnapshots = mutableListOf<IntroUiSnapshot>()
        val stopMachine = IntroSessionStateMachine(
            monotonicNowMs = stopClock::nowMs,
            scheduler = stopClock,
            onStateChanged = stopSnapshots::add,
        )
        val stopToken = requireNotNull(stopMachine.admit())
        stopClock.advanceBy(100L)
        assertTrue(stopMachine.onPrepared(stopToken))
        stopMachine.onFirstFrameRendered(stopToken)
        stopClock.advanceBy(3_400L)
        stopMachine.onPlaybackCompleted(stopToken)
        assertEquals(IntroStage.HANDING_OFF, stopMachine.currentSnapshot().stage)

        stopMachine.onHostStopped()
        val countAtStop = stopSnapshots.size
        assertEquals(IntroStage.SETTLED, stopMachine.currentSnapshot().stage)
        assertEquals(IntroSettlementReason.HOST_STOPPED, stopMachine.currentSnapshot().settlementReason)
        stopClock.advanceBy(1_000L)
        stopMachine.onHandoffCompleted(stopToken)
        assertEquals(countAtStop, stopSnapshots.size)

        val destroyClock = FakeMonotonicClock()
        val destroySnapshots = mutableListOf<IntroUiSnapshot>()
        val destroyMachine = IntroSessionStateMachine(
            monotonicNowMs = destroyClock::nowMs,
            scheduler = destroyClock,
            onStateChanged = destroySnapshots::add,
        )
        val destroyToken = requireNotNull(destroyMachine.admit())
        destroyClock.advanceBy(100L)
        assertTrue(destroyMachine.onPrepared(destroyToken))
        destroyMachine.onFirstFrameRendered(destroyToken)
        destroyClock.advanceBy(3_400L)
        destroyMachine.onPlaybackCompleted(destroyToken)
        val countBeforeDestroy = destroySnapshots.size

        destroyMachine.onHostDestroyed()
        destroyClock.advanceBy(1_000L)
        destroyMachine.onHandoffCompleted(destroyToken)
        assertEquals(countBeforeDestroy, destroySnapshots.size)
    }

    @Test
    fun bf03_duplicatePlaybackCompletedDuringHandoffCannotExtendDeadline() {
        val clock = FakeMonotonicClock()
        val snapshots = mutableListOf<IntroUiSnapshot>()
        val machine = IntroSessionStateMachine(
            monotonicNowMs = clock::nowMs,
            scheduler = clock,
            onStateChanged = snapshots::add,
        )
        val token = requireNotNull(machine.admit())
        clock.advanceBy(100L)
        assertTrue(machine.onPrepared(token))
        machine.onFirstFrameRendered(token)
        clock.advanceBy(3_400L)

        machine.onPlaybackCompleted(token)
        val countAfterFirstComplete = snapshots.size
        clock.advanceBy(90L)
        // Second completion callback mid-handoff must be ignored and must not reschedule fade.
        machine.onPlaybackCompleted(token)
        assertEquals(countAfterFirstComplete, snapshots.size)

        clock.advanceBy(90L)
        assertEquals(3_680L, clock.nowMs())
        assertEquals(IntroStage.SETTLED, machine.currentSnapshot().stage)
        assertEquals(IntroSettlementReason.COMPLETED, machine.currentSnapshot().settlementReason)
    }

    @Test
    fun bf01_startupInteractionHostBlocksActionsThroughPreparingPlayingAndHandoff() {
        val clock = FakeMonotonicClock()
        val machine = IntroSessionStateMachine(
            monotonicNowMs = clock::nowMs,
            scheduler = clock,
            onStateChanged = {},
        )
        val token = requireNotNull(machine.admit())
        val host = StartupInteractionHost(machine)
        var actionCount = 0

        // PREPARING -> blocked
        assertFalse(host.isCalculatorInteractionAllowed)
        assertFalse(host.dispatchCalculatorAction { actionCount += 1 })
        assertFalse(host.dispatchCalculatorActionOrDefault(defaultValue = false) {
            actionCount += 1
            true
        })
        assertEquals(0, actionCount)

        // PLAYING -> blocked
        clock.advanceBy(100L)
        assertTrue(machine.onPrepared(token))
        machine.onFirstFrameRendered(token)
        assertFalse(host.isCalculatorInteractionAllowed)
        assertFalse(host.dispatchCalculatorAction { actionCount += 1 })
        assertEquals(0, actionCount)

        // HANDING_OFF -> still blocked while fade visually obstructs calculator
        clock.advanceBy(3_400L)
        machine.onPlaybackCompleted(token)
        assertEquals(IntroStage.HANDING_OFF, host.currentSnapshot.stage)
        assertFalse(host.isCalculatorInteractionAllowed)
        assertFalse(host.dispatchCalculatorAction { actionCount += 1 })
        assertEquals(0, actionCount)

        // SETTLED -> immediately interactive
        host.onHandoffCompleted()
        assertEquals(IntroStage.SETTLED, host.currentSnapshot.stage)
        assertTrue(host.isCalculatorInteractionAllowed)
        assertTrue(host.dispatchCalculatorAction { actionCount += 1 })
        assertTrue(host.dispatchCalculatorActionOrDefault(defaultValue = false) {
            actionCount += 1
            true
        })
        assertEquals(2, actionCount)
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
