package com.superpowercalculator.app.branding

import com.superpowercalculator.app.calculator.CalculationDispatcher
import com.superpowercalculator.app.calculator.CalculationSessionController
import com.superpowercalculator.app.calculator.ContextualView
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

    @Test
    fun fc01_synchronousMediaErrorDuringReleaseCannotResurrectOrOrphanHandoff() {
        // Case 1: Playback completes with ample handoff budget while release() synchronously fires
        // onPlaybackError(token). Media callback authority is already retired before release(), so
        // the teardown error is ignored, the active token and original 4,000 ms deadline owner remain
        // valid during HANDING_OFF, and handoff settles cleanly as COMPLETED.
        val clock = FakeMonotonicClock()
        val snapshots = mutableListOf<IntroUiSnapshot>()
        lateinit var machine: IntroSessionStateMachine
        var token = 0L
        var releaseCount = 0
        machine = IntroSessionStateMachine(
            monotonicNowMs = clock::nowMs,
            scheduler = clock,
            onStateChanged = snapshots::add,
        )
        token = requireNotNull(machine.admit())
        val host = StartupInteractionHost(machine)
        assertTrue(
            machine.attachResource(
                token,
                IntroPlaybackResource {
                    releaseCount += 1
                    machine.onPlaybackError(token)
                },
            ),
        )
        clock.advanceBy(100L)
        assertTrue(machine.onPrepared(token))
        machine.onFirstFrameRendered(token)

        clock.advanceBy(3_400L)
        machine.onPlaybackCompleted(token)

        val duringHandoff = machine.currentSnapshot()
        assertEquals(IntroStage.HANDING_OFF, duringHandoff.stage)
        assertEquals(token, machine.activeTokenOrNull())
        assertNull(duringHandoff.settlementReason)
        assertTrue(duringHandoff.overlayVisible)
        assertFalse(host.isCalculatorInteractionAllowed)
        assertEquals(1, releaseCount)
        assertEquals(2, clock.pendingTaskCount())

        clock.advanceBy(INTRO_HANDOFF_FADE_MS.toLong())
        val settled = machine.currentSnapshot()
        assertEquals(IntroStage.SETTLED, settled.stage)
        assertNull(machine.activeTokenOrNull())
        assertEquals(IntroSettlementReason.COMPLETED, settled.settlementReason)
        assertFalse(settled.overlayVisible)
        assertTrue(host.isCalculatorInteractionAllowed)
        assertEquals(1, releaseCount)
        assertEquals(0, clock.pendingTaskCount())

        // Case 2: Zero-fade immediate completion at 3,999 ms with reentrant onPlaybackError during
        // release() must remain terminal with COMPLETED and zero pending deadlines.
        val zeroFadeClock = FakeMonotonicClock()
        lateinit var zeroFadeMachine: IntroSessionStateMachine
        var zeroFadeToken = 0L
        var zeroFadeReleases = 0
        zeroFadeMachine = IntroSessionStateMachine(
            monotonicNowMs = zeroFadeClock::nowMs,
            scheduler = zeroFadeClock,
            onStateChanged = {},
        )
        zeroFadeToken = requireNotNull(zeroFadeMachine.admit())
        val zeroFadeHost = StartupInteractionHost(zeroFadeMachine)
        assertTrue(
            zeroFadeMachine.attachResource(
                zeroFadeToken,
                IntroPlaybackResource {
                    zeroFadeReleases += 1
                    zeroFadeMachine.onPlaybackError(zeroFadeToken)
                },
            ),
        )
        zeroFadeClock.advanceBy(100L)
        assertTrue(zeroFadeMachine.onPrepared(zeroFadeToken))
        zeroFadeMachine.onFirstFrameRendered(zeroFadeToken)
        zeroFadeClock.advanceBy(3_899L)
        zeroFadeMachine.onPlaybackCompleted(zeroFadeToken)

        assertEquals(IntroStage.SETTLED, zeroFadeMachine.currentSnapshot().stage)
        assertNull(zeroFadeMachine.activeTokenOrNull())
        assertEquals(IntroSettlementReason.COMPLETED, zeroFadeMachine.currentSnapshot().settlementReason)
        assertFalse(zeroFadeMachine.currentSnapshot().overlayVisible)
        assertTrue(zeroFadeHost.isCalculatorInteractionAllowed)
        assertEquals(1, zeroFadeReleases)
        assertEquals(0, zeroFadeClock.pendingTaskCount())
    }

    @Test
    fun fc01_synchronousDuplicatePlaybackCompletedDuringReleaseCannotDuplicateHandoff() {
        val clock = FakeMonotonicClock()
        val snapshots = mutableListOf<IntroUiSnapshot>()
        lateinit var machine: IntroSessionStateMachine
        var token = 0L
        var releaseCount = 0
        machine = IntroSessionStateMachine(
            monotonicNowMs = clock::nowMs,
            scheduler = clock,
            onStateChanged = snapshots::add,
        )
        token = requireNotNull(machine.admit())
        val host = StartupInteractionHost(machine)
        assertTrue(
            machine.attachResource(
                token,
                IntroPlaybackResource {
                    releaseCount += 1
                    machine.onPlaybackCompleted(token)
                },
            ),
        )
        clock.advanceBy(100L)
        assertTrue(machine.onPrepared(token))
        machine.onFirstFrameRendered(token)
        val snapshotsBeforeCompletion = snapshots.size

        clock.advanceBy(3_400L)
        machine.onPlaybackCompleted(token)

        assertEquals(snapshotsBeforeCompletion + 1, snapshots.size)
        assertEquals(IntroStage.HANDING_OFF, machine.currentSnapshot().stage)
        assertEquals(token, machine.activeTokenOrNull())
        assertNull(machine.currentSnapshot().settlementReason)
        assertTrue(machine.currentSnapshot().overlayVisible)
        assertFalse(host.isCalculatorInteractionAllowed)
        assertEquals(1, releaseCount)
        assertEquals(2, clock.pendingTaskCount())

        clock.advanceBy(INTRO_HANDOFF_FADE_MS.toLong())
        assertEquals(IntroStage.SETTLED, machine.currentSnapshot().stage)
        assertNull(machine.activeTokenOrNull())
        assertEquals(IntroSettlementReason.COMPLETED, machine.currentSnapshot().settlementReason)
        assertFalse(machine.currentSnapshot().overlayVisible)
        assertTrue(host.isCalculatorInteractionAllowed)
        assertEquals(1, releaseCount)
        assertEquals(0, clock.pendingTaskCount())
    }

    @Test
    fun fc01_synchronousSkipBackAndConfigChangeDuringReleaseRemainTerminalWithoutResurrection() {
        val cases = listOf(
            IntroSettlementReason.USER_SKIP to { m: IntroSessionStateMachine -> m.onUserSkip() },
            IntroSettlementReason.BACK_PRESSED to { m: IntroSessionStateMachine -> m.onBackPressed() },
            IntroSettlementReason.CONFIGURATION_CHANGED to { m: IntroSessionStateMachine ->
                m.onConfigurationChanged()
            },
        )

        for ((expectedReason, reentrantAction) in cases) {
            val clock = FakeMonotonicClock()
            val snapshots = mutableListOf<IntroUiSnapshot>()
            lateinit var machine: IntroSessionStateMachine
            var releaseCount = 0
            machine = IntroSessionStateMachine(
                monotonicNowMs = clock::nowMs,
                scheduler = clock,
                onStateChanged = snapshots::add,
            )
            val token = requireNotNull(machine.admit())
            val host = StartupInteractionHost(machine)
            assertTrue(
                machine.attachResource(
                    token,
                    IntroPlaybackResource {
                        releaseCount += 1
                        reentrantAction(machine)
                    },
                ),
            )
            clock.advanceBy(100L)
            assertTrue(machine.onPrepared(token))
            machine.onFirstFrameRendered(token)
            clock.advanceBy(3_400L)

            machine.onPlaybackCompleted(token)

            val snapshot = machine.currentSnapshot()
            assertEquals("$expectedReason: terminal stage", IntroStage.SETTLED, snapshot.stage)
            assertNull("$expectedReason: token retired", machine.activeTokenOrNull())
            assertEquals("$expectedReason: reason preserved", expectedReason, snapshot.settlementReason)
            assertFalse("$expectedReason: overlay hidden", snapshot.overlayVisible)
            assertTrue("$expectedReason: calculator interactive", host.isCalculatorInteractionAllowed)
            assertEquals("$expectedReason: single release", 1, releaseCount)
            assertEquals("$expectedReason: no pending deadlines", 0, clock.pendingTaskCount())
            assertEquals("$expectedReason: final snapshot settled", IntroStage.SETTLED, snapshots.last().stage)

            // Advancing well past original handoff and absolute deadlines changes nothing.
            val countAfterSettle = snapshots.size
            clock.advanceBy(10_000L)
            assertEquals(countAfterSettle, snapshots.size)
            assertEquals(IntroStage.SETTLED, machine.currentSnapshot().stage)
            assertEquals(expectedReason, machine.currentSnapshot().settlementReason)
        }
    }

    @Test
    fun fc01_hostStopAndDestroyDuringReleaseRemainTerminalAndSilent() {
        // Host stop during release emits terminal HOST_STOPPED once and never resurrects HANDING_OFF.
        val stopClock = FakeMonotonicClock()
        val stopSnapshots = mutableListOf<IntroUiSnapshot>()
        lateinit var stopMachine: IntroSessionStateMachine
        var stopReleases = 0
        stopMachine = IntroSessionStateMachine(
            monotonicNowMs = stopClock::nowMs,
            scheduler = stopClock,
            onStateChanged = stopSnapshots::add,
        )
        val stopToken = requireNotNull(stopMachine.admit())
        val stopHost = StartupInteractionHost(stopMachine)
        assertTrue(
            stopMachine.attachResource(
                stopToken,
                IntroPlaybackResource {
                    stopReleases += 1
                    stopMachine.onHostStopped()
                },
            ),
        )
        stopClock.advanceBy(100L)
        assertTrue(stopMachine.onPrepared(stopToken))
        stopMachine.onFirstFrameRendered(stopToken)
        stopClock.advanceBy(3_400L)

        stopMachine.onPlaybackCompleted(stopToken)

        assertEquals(IntroStage.SETTLED, stopMachine.currentSnapshot().stage)
        assertNull(stopMachine.activeTokenOrNull())
        assertEquals(IntroSettlementReason.HOST_STOPPED, stopMachine.currentSnapshot().settlementReason)
        assertFalse(stopMachine.currentSnapshot().overlayVisible)
        assertTrue(stopHost.isCalculatorInteractionAllowed)
        assertEquals(1, stopReleases)
        assertEquals(0, stopClock.pendingTaskCount())
        assertEquals(IntroStage.SETTLED, stopSnapshots.last().stage)
        val countAtStop = stopSnapshots.size
        stopClock.advanceBy(10_000L)
        assertEquals(countAtStop, stopSnapshots.size)

        // Host destroy during release settles silently without publishing HANDING_OFF or SETTLED.
        val destroyClock = FakeMonotonicClock()
        val destroySnapshots = mutableListOf<IntroUiSnapshot>()
        lateinit var destroyMachine: IntroSessionStateMachine
        var destroyReleases = 0
        destroyMachine = IntroSessionStateMachine(
            monotonicNowMs = destroyClock::nowMs,
            scheduler = destroyClock,
            onStateChanged = destroySnapshots::add,
        )
        val destroyToken = requireNotNull(destroyMachine.admit())
        val destroyHost = StartupInteractionHost(destroyMachine)
        assertTrue(
            destroyMachine.attachResource(
                destroyToken,
                IntroPlaybackResource {
                    destroyReleases += 1
                    destroyMachine.onHostDestroyed()
                },
            ),
        )
        destroyClock.advanceBy(100L)
        assertTrue(destroyMachine.onPrepared(destroyToken))
        destroyMachine.onFirstFrameRendered(destroyToken)
        destroyClock.advanceBy(3_400L)
        val countBeforeDestroy = destroySnapshots.size

        destroyMachine.onPlaybackCompleted(destroyToken)

        assertEquals(IntroStage.SETTLED, destroyMachine.currentSnapshot().stage)
        assertNull(destroyMachine.activeTokenOrNull())
        assertEquals(IntroSettlementReason.HOST_DESTROYED, destroyMachine.currentSnapshot().settlementReason)
        assertFalse(destroyMachine.currentSnapshot().overlayVisible)
        assertTrue(destroyHost.isCalculatorInteractionAllowed)
        assertEquals(1, destroyReleases)
        assertEquals(0, destroyClock.pendingTaskCount())
        assertEquals(countBeforeDestroy, destroySnapshots.size)
        destroyClock.advanceBy(10_000L)
        assertEquals(countBeforeDestroy, destroySnapshots.size)
    }

    @Test
    fun fc01_absoluteDeadlineOrBudgetShrinkageDuringCleanupIsEnforcedWithoutExtension() {
        // Case 1: Slow blocking release() crosses the 4,000 ms monotonic budget before returning
        // without the scheduled timer firing yet -> post-cleanup reevaluation settles ABSOLUTE_DEADLINE.
        val stallClock = FakeMonotonicClock()
        val stallSnapshots = mutableListOf<IntroUiSnapshot>()
        var stallReleases = 0
        val stallMachine = IntroSessionStateMachine(
            monotonicNowMs = stallClock::nowMs,
            scheduler = stallClock,
            onStateChanged = stallSnapshots::add,
        )
        val stallToken = requireNotNull(stallMachine.admit())
        val stallHost = StartupInteractionHost(stallMachine)
        assertTrue(
            stallMachine.attachResource(
                stallToken,
                IntroPlaybackResource {
                    stallReleases += 1
                    stallClock.jumpWithoutDispatch(500L) // 3,500 -> 4,000 ms during cleanup
                },
            ),
        )
        stallClock.advanceBy(100L)
        assertTrue(stallMachine.onPrepared(stallToken))
        stallMachine.onFirstFrameRendered(stallToken)
        stallClock.advanceBy(3_400L)

        stallMachine.onPlaybackCompleted(stallToken)

        assertEquals(IntroStage.SETTLED, stallMachine.currentSnapshot().stage)
        assertNull(stallMachine.activeTokenOrNull())
        assertEquals(IntroSettlementReason.ABSOLUTE_DEADLINE, stallMachine.currentSnapshot().settlementReason)
        assertFalse(stallMachine.currentSnapshot().overlayVisible)
        assertTrue(stallHost.isCalculatorInteractionAllowed)
        assertEquals(1, stallReleases)
        assertEquals(0, stallClock.pendingTaskCount())
        assertFalse(stallSnapshots.any { it.stage == IntroStage.HANDING_OFF })

        // Case 2: Scheduled absolute deadline fires synchronously during release() -> stays terminal.
        val firedClock = FakeMonotonicClock()
        val firedSnapshots = mutableListOf<IntroUiSnapshot>()
        var firedReleases = 0
        val firedMachine = IntroSessionStateMachine(
            monotonicNowMs = firedClock::nowMs,
            scheduler = firedClock,
            onStateChanged = firedSnapshots::add,
        )
        val firedToken = requireNotNull(firedMachine.admit())
        val firedHost = StartupInteractionHost(firedMachine)
        assertTrue(
            firedMachine.attachResource(
                firedToken,
                IntroPlaybackResource {
                    firedReleases += 1
                    firedClock.advanceBy(500L) // dispatches 4,000 ms absolute deadline synchronously
                },
            ),
        )
        firedClock.advanceBy(100L)
        assertTrue(firedMachine.onPrepared(firedToken))
        firedMachine.onFirstFrameRendered(firedToken)
        firedClock.advanceBy(3_400L)

        firedMachine.onPlaybackCompleted(firedToken)

        assertEquals(IntroStage.SETTLED, firedMachine.currentSnapshot().stage)
        assertNull(firedMachine.activeTokenOrNull())
        assertEquals(IntroSettlementReason.ABSOLUTE_DEADLINE, firedMachine.currentSnapshot().settlementReason)
        assertFalse(firedMachine.currentSnapshot().overlayVisible)
        assertTrue(firedHost.isCalculatorInteractionAllowed)
        assertEquals(1, firedReleases)
        assertEquals(0, firedClock.pendingTaskCount())
        assertEquals(IntroStage.SETTLED, firedSnapshots.last().stage)

        // Case 3: Cleanup consumes 420 ms (3,500 -> 3,920 ms) -> remaining 80 ms clamps handoff fade
        // so settlement still happens strictly at 4,000 ms (never 4,100 ms).
        val clampClock = FakeMonotonicClock()
        var clampReleases = 0
        val clampMachine = IntroSessionStateMachine(
            monotonicNowMs = clampClock::nowMs,
            scheduler = clampClock,
            onStateChanged = {},
        )
        val clampToken = requireNotNull(clampMachine.admit())
        assertTrue(
            clampMachine.attachResource(
                clampToken,
                IntroPlaybackResource {
                    clampReleases += 1
                    clampClock.jumpWithoutDispatch(420L)
                },
            ),
        )
        clampClock.advanceBy(100L)
        assertTrue(clampMachine.onPrepared(clampToken))
        clampMachine.onFirstFrameRendered(clampToken)
        clampClock.advanceBy(3_400L)

        clampMachine.onPlaybackCompleted(clampToken)

        assertEquals(IntroStage.HANDING_OFF, clampMachine.currentSnapshot().stage)
        assertEquals(80, clampMachine.currentSnapshot().handoffDurationMs)
        assertEquals(clampToken, clampMachine.activeTokenOrNull())
        assertEquals(1, clampReleases)
        assertEquals(2, clampClock.pendingTaskCount())

        clampClock.advanceBy(80L)
        assertEquals(INTRO_MAX_OVERLAY_LIFETIME_MS, clampClock.nowMs())
        assertEquals(IntroStage.SETTLED, clampMachine.currentSnapshot().stage)
        assertEquals(IntroSettlementReason.ABSOLUTE_DEADLINE, clampMachine.currentSnapshot().settlementReason)
        assertNull(clampMachine.activeTokenOrNull())
        assertEquals(0, clampClock.pendingTaskCount())

        // Case 4: Cleanup leaves 10 ms (< 16 ms minimum fade) -> settles immediately as COMPLETED.
        val subFrameClock = FakeMonotonicClock()
        val subFrameSnapshots = mutableListOf<IntroUiSnapshot>()
        var subFrameReleases = 0
        val subFrameMachine = IntroSessionStateMachine(
            monotonicNowMs = subFrameClock::nowMs,
            scheduler = subFrameClock,
            onStateChanged = subFrameSnapshots::add,
        )
        val subFrameToken = requireNotNull(subFrameMachine.admit())
        val subFrameHost = StartupInteractionHost(subFrameMachine)
        assertTrue(
            subFrameMachine.attachResource(
                subFrameToken,
                IntroPlaybackResource {
                    subFrameReleases += 1
                    subFrameClock.jumpWithoutDispatch(490L) // 3,500 -> 3,990 ms (10 ms left)
                },
            ),
        )
        subFrameClock.advanceBy(100L)
        assertTrue(subFrameMachine.onPrepared(subFrameToken))
        subFrameMachine.onFirstFrameRendered(subFrameToken)
        subFrameClock.advanceBy(3_400L)

        subFrameMachine.onPlaybackCompleted(subFrameToken)

        assertEquals(IntroStage.SETTLED, subFrameMachine.currentSnapshot().stage)
        assertEquals(IntroSettlementReason.COMPLETED, subFrameMachine.currentSnapshot().settlementReason)
        assertEquals(0, subFrameMachine.currentSnapshot().handoffDurationMs)
        assertNull(subFrameMachine.activeTokenOrNull())
        assertFalse(subFrameMachine.currentSnapshot().overlayVisible)
        assertTrue(subFrameHost.isCalculatorInteractionAllowed)
        assertEquals(1, subFrameReleases)
        assertEquals(0, subFrameClock.pendingTaskCount())
        assertFalse(subFrameSnapshots.any { it.stage == IntroStage.HANDING_OFF })
    }

    @Test
    fun fc01_lateCallbacksAfterNestedSettlementDuringReleaseCannotReviveIntro() {
        val clock = FakeMonotonicClock()
        val snapshots = mutableListOf<IntroUiSnapshot>()
        lateinit var machine: IntroSessionStateMachine
        var releaseCount = 0
        machine = IntroSessionStateMachine(
            monotonicNowMs = clock::nowMs,
            scheduler = clock,
            onStateChanged = snapshots::add,
        )
        val token = requireNotNull(machine.admit())
        val host = StartupInteractionHost(machine)
        assertTrue(
            machine.attachResource(
                token,
                IntroPlaybackResource {
                    releaseCount += 1
                    machine.onUserSkip()
                },
            ),
        )
        clock.advanceBy(100L)
        assertTrue(machine.onPrepared(token))
        machine.onFirstFrameRendered(token)
        clock.advanceBy(3_400L)

        machine.onPlaybackCompleted(token)
        val settledCount = snapshots.size

        // Every possible late callback after nested settlement must be rejected harmlessly.
        val lateResource = CountingPlaybackResource()
        assertFalse(machine.attachResource(token, lateResource))
        assertEquals(1, lateResource.releaseCount)
        assertFalse(machine.onPrepared(token))
        machine.onFirstFrameRendered(token)
        machine.onPlaybackCompleted(token)
        machine.onPlaybackError(token)
        machine.onSurfaceDestroyed(token)
        machine.onHandoffCompleted(token)
        machine.onUserSkip()
        machine.onBackPressed()
        machine.onConfigurationChanged()
        assertNull(machine.admit())
        clock.advanceBy(10_000L)

        assertEquals(settledCount, snapshots.size)
        assertEquals(IntroStage.SETTLED, machine.currentSnapshot().stage)
        assertNull(machine.activeTokenOrNull())
        assertEquals(IntroSettlementReason.USER_SKIP, machine.currentSnapshot().settlementReason)
        assertFalse(machine.currentSnapshot().overlayVisible)
        assertTrue(host.isCalculatorInteractionAllowed)
        assertEquals(1, releaseCount)
        assertEquals(0, clock.pendingTaskCount())
    }

    @Test
    fun fc02_skipControlRemainsAvailableAcrossAllObstructiveStagesAndHiddenWhenSettled() {
        val clock = FakeMonotonicClock()
        val machine = IntroSessionStateMachine(
            monotonicNowMs = clock::nowMs,
            scheduler = clock,
            onStateChanged = {},
        )

        // IDLE -> not obstructive, Skip hidden
        assertEquals(IntroStage.IDLE, machine.currentSnapshot().stage)
        assertFalse(machine.currentSnapshot().skipControlVisible)
        assertFalse(machine.currentSnapshot().blocksCalculatorInteraction)

        // PREPARING -> obstructive, Skip visible
        val token = requireNotNull(machine.admit())
        assertEquals(IntroStage.PREPARING, machine.currentSnapshot().stage)
        assertTrue(machine.currentSnapshot().skipControlVisible)
        assertTrue(machine.currentSnapshot().mediaSurfaceActive)

        // PLAYING -> obstructive, Skip visible
        clock.advanceBy(100L)
        assertTrue(machine.onPrepared(token))
        machine.onFirstFrameRendered(token)
        assertEquals(IntroStage.PLAYING, machine.currentSnapshot().stage)
        assertTrue(machine.currentSnapshot().skipControlVisible)
        assertTrue(machine.currentSnapshot().mediaSurfaceActive)

        // HANDING_OFF -> media surface retired, yet overlay still obstructive so Skip MUST stay visible
        clock.advanceBy(3_400L)
        machine.onPlaybackCompleted(token)
        assertEquals(IntroStage.HANDING_OFF, machine.currentSnapshot().stage)
        assertFalse(machine.currentSnapshot().mediaSurfaceActive)
        assertTrue(machine.currentSnapshot().blocksCalculatorInteraction)
        assertTrue(machine.currentSnapshot().skipControlVisible)

        // SETTLED -> calculator interactive, Skip hidden
        machine.onUserSkip()
        assertEquals(IntroStage.SETTLED, machine.currentSnapshot().stage)
        assertFalse(machine.currentSnapshot().blocksCalculatorInteraction)
        assertFalse(machine.currentSnapshot().skipControlVisible)
    }

    @Test
    fun fc02_keyPolicyDismissesOnKeyUpForAllIntendedKeysPassesBackAndBlocksOtherKeys() {
        val dismissalKeys = listOf(
            IntroKeyType.ENTER,
            IntroKeyType.NUMPAD_ENTER,
            IntroKeyType.SPACE,
            IntroKeyType.DPAD_CENTER,
            IntroKeyType.ESCAPE,
        )

        for (key in dismissalKeys) {
            assertEquals(
                "$key KeyDown must be consumed without dismissing",
                IntroKeyAction.CONSUME_ONLY,
                resolveIntroKeyAction(blocksCalculatorInteraction = true, key = key, edge = IntroKeyEdge.KEY_DOWN),
            )
            assertEquals(
                "$key KeyUp must dismiss via Skip and consume",
                IntroKeyAction.DISMISS_SKIP,
                resolveIntroKeyAction(blocksCalculatorInteraction = true, key = key, edge = IntroKeyEdge.KEY_UP),
            )
            assertEquals(
                "$key Other/cancelled edge must be consumed without dismissing",
                IntroKeyAction.CONSUME_ONLY,
                resolveIntroKeyAction(blocksCalculatorInteraction = true, key = key, edge = IntroKeyEdge.OTHER),
            )
        }

        // Back and system volume pass through while obstructive.
        for (passKey in listOf(IntroKeyType.BACK, IntroKeyType.SYSTEM_VOLUME)) {
            for (edge in IntroKeyEdge.entries) {
                assertEquals(
                    "$passKey $edge passes through",
                    IntroKeyAction.PASS_THROUGH,
                    resolveIntroKeyAction(blocksCalculatorInteraction = true, key = passKey, edge = edge),
                )
            }
        }

        // Unrecognized/navigation/calculator keys are consumed while obstructive.
        for (edge in IntroKeyEdge.entries) {
            assertEquals(
                IntroKeyAction.CONSUME_ONLY,
                resolveIntroKeyAction(blocksCalculatorInteraction = true, key = IntroKeyType.OTHER, edge = edge),
            )
        }

        // Once settled (blocksCalculatorInteraction == false), every key passes through cleanly.
        for (key in IntroKeyType.entries) {
            for (edge in IntroKeyEdge.entries) {
                assertEquals(
                    "Post-settlement $key $edge must pass through",
                    IntroKeyAction.PASS_THROUGH,
                    resolveIntroKeyAction(blocksCalculatorInteraction = false, key = key, edge = edge),
                )
            }
        }
    }

    @Test
    fun fc02_startupHostKeyDispatchSettlesOnceWithoutDuplicateSideEffectsAcrossObstructiveStages() {
        val dismissalKeys = listOf(
            IntroKeyType.ENTER,
            IntroKeyType.NUMPAD_ENTER,
            IntroKeyType.SPACE,
            IntroKeyType.DPAD_CENTER,
            IntroKeyType.ESCAPE,
        )
        val obstructiveStages = listOf(IntroStage.PREPARING, IntroStage.PLAYING, IntroStage.HANDING_OFF)

        for (targetStage in obstructiveStages) {
            for (key in dismissalKeys) {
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
                if (targetStage == IntroStage.PLAYING || targetStage == IntroStage.HANDING_OFF) {
                    clock.advanceBy(100L)
                    assertTrue(machine.onPrepared(token))
                    machine.onFirstFrameRendered(token)
                }
                if (targetStage == IntroStage.HANDING_OFF) {
                    clock.advanceBy(3_400L)
                    machine.onPlaybackCompleted(token)
                }
                assertEquals(targetStage, machine.currentSnapshot().stage)
                val host = StartupInteractionHost(machine)

                // KeyDown is consumed without dismissing; calculator stays blocked.
                assertTrue(host.handleIntroKeyEvent(key, IntroKeyEdge.KEY_DOWN))
                assertEquals(targetStage, host.currentSnapshot.stage)
                assertFalse(host.isCalculatorInteractionAllowed)

                // KeyUp settles immediately with USER_SKIP and consumes the event.
                assertTrue(host.handleIntroKeyEvent(key, IntroKeyEdge.KEY_UP))
                val settledCount = snapshots.size
                assertEquals(IntroStage.SETTLED, host.currentSnapshot.stage)
                assertEquals(IntroSettlementReason.USER_SKIP, host.currentSnapshot.settlementReason)
                assertTrue(host.isCalculatorInteractionAllowed)
                assertEquals(1, resource.releaseCount)
                assertEquals(0, clock.pendingTaskCount())

                // Subsequent keys after settlement pass through (false) and emit zero duplicate events.
                assertFalse(host.handleIntroKeyEvent(key, IntroKeyEdge.KEY_DOWN))
                assertFalse(host.handleIntroKeyEvent(key, IntroKeyEdge.KEY_UP))
                assertFalse(host.handleIntroKeyEvent(IntroKeyType.OTHER, IntroKeyEdge.KEY_DOWN))
                assertEquals(settledCount, snapshots.size)
            }
        }
    }

    @Test
    fun fc02_focusAcquisitionFailureImmediatelyDismissesIntroWithoutTrappingAccess() {
        // Policy matrix verification.
        assertEquals(
            IntroFocusAcquisitionDisposition.RETAIN_INTRO,
            resolveIntroFocusAcquisitionDisposition(
                blocksCalculatorInteraction = true,
                focusRequestSucceeded = true,
                skipControlFocused = true,
            ),
        )
        assertEquals(
            IntroFocusAcquisitionDisposition.DISMISS_IMMEDIATELY,
            resolveIntroFocusAcquisitionDisposition(
                blocksCalculatorInteraction = true,
                focusRequestSucceeded = false,
                skipControlFocused = false,
            ),
        )
        assertEquals(
            IntroFocusAcquisitionDisposition.DISMISS_IMMEDIATELY,
            resolveIntroFocusAcquisitionDisposition(
                blocksCalculatorInteraction = true,
                focusRequestSucceeded = true,
                skipControlFocused = false,
            ),
        )
        assertEquals(
            IntroFocusAcquisitionDisposition.RETAIN_INTRO,
            resolveIntroFocusAcquisitionDisposition(
                blocksCalculatorInteraction = false,
                focusRequestSucceeded = false,
                skipControlFocused = false,
            ),
        )

        // End-to-end host focus-failure disposition settles immediately and frees calculator access.
        val failureCases = listOf(
            false to false, // requestFocus threw
            true to false,  // requestFocus returned without granting focus to Skip
        )
        for ((requestSucceeded, controlFocused) in failureCases) {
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
            val host = StartupInteractionHost(machine)

            val disposition = host.handleSkipFocusAcquisitionResult(
                focusRequestSucceeded = requestSucceeded,
                skipControlFocused = controlFocused,
            )
            assertEquals(IntroFocusAcquisitionDisposition.DISMISS_IMMEDIATELY, disposition)
            assertEquals(IntroStage.SETTLED, host.currentSnapshot.stage)
            assertEquals(IntroSettlementReason.USER_SKIP, host.currentSnapshot.settlementReason)
            assertFalse(host.currentSnapshot.overlayVisible)
            assertTrue(host.isCalculatorInteractionAllowed)
            assertEquals(1, resource.releaseCount)
            assertEquals(0, clock.pendingTaskCount())

            // Re-evaluating after settlement is a no-op with zero duplicate side effects.
            val settledCount = snapshots.size
            assertEquals(
                IntroFocusAcquisitionDisposition.RETAIN_INTRO,
                host.handleSkipFocusAcquisitionResult(
                    focusRequestSucceeded = false,
                    skipControlFocused = false,
                ),
            )
            assertEquals(settledCount, snapshots.size)
        }
    }

    @Test
    fun fc03_sessionHistoryRecallPreservesActualBooleanAcrossObstructedRejectedAndAcceptedPaths() {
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
            sessionId = 19L,
        )
        controller.onInsertText("2+3")
        controller.onCalculate()
        pending.removeFirst().run()
        val validEntryId = controller.currentState.historyEntries.single().id
        val nonexistentEntryId = validEntryId + 999L
        controller.onOpenOverlay(ContextualView.HISTORY)
        assertEquals(ContextualView.HISTORY, controller.currentState.activeOverlay)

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

        var recallInvocationCount = 0
        val recallThroughHost: (Long) -> Boolean = { entryId ->
            host.dispatchCalculatorActionOrDefault(defaultValue = false) {
                recallInvocationCount += 1
                controller.onRecallHistory(entryId)
            }
        }

        // 1. Obstructed interaction across PREPARING, PLAYING, and HANDING_OFF:
        // underlying recall is NOT invoked and callback returns false.
        assertFalse(recallThroughHost(validEntryId))
        assertEquals(0, recallInvocationCount)
        assertFalse(controller.currentState.frozenReplay)
        assertEquals(ContextualView.HISTORY, controller.currentState.activeOverlay)

        clock.advanceBy(100L)
        assertTrue(machine.onPrepared(token))
        machine.onFirstFrameRendered(token)
        assertFalse(recallThroughHost(validEntryId))
        assertEquals(0, recallInvocationCount)

        clock.advanceBy(3_400L)
        machine.onPlaybackCompleted(token)
        assertEquals(IntroStage.HANDING_OFF, host.currentSnapshot.stage)
        assertFalse(recallThroughHost(validEntryId))
        assertEquals(0, recallInvocationCount)

        // Settle intro -> calculator interaction is now unobstructed.
        host.onUserSkip()
        assertTrue(host.isCalculatorInteractionAllowed)

        // 2a. Unobstructed rejected recall (nonexistent entry while History is open):
        // underlying recall IS invoked and callback preserves false (not admission true).
        assertFalse(recallThroughHost(nonexistentEntryId))
        assertEquals(1, recallInvocationCount)
        assertFalse(controller.currentState.frozenReplay)
        assertEquals(ContextualView.HISTORY, controller.currentState.activeOverlay)

        // 2b. Unobstructed rejected recall (valid entry while History overlay is closed):
        // underlying recall IS invoked and callback preserves false.
        controller.onCloseOverlay()
        assertEquals(ContextualView.NONE, controller.currentState.activeOverlay)
        assertFalse(recallThroughHost(validEntryId))
        assertEquals(2, recallInvocationCount)
        assertFalse(controller.currentState.frozenReplay)

        // 3. Unobstructed accepted recall (History overlay open + valid entry):
        // underlying recall IS invoked and callback preserves true.
        controller.onOpenOverlay(ContextualView.HISTORY)
        assertEquals(ContextualView.HISTORY, controller.currentState.activeOverlay)
        assertTrue(recallThroughHost(validEntryId))
        assertEquals(3, recallInvocationCount)
        assertTrue(controller.currentState.frozenReplay)
        assertEquals("2+3", controller.currentState.draft.text)
        assertEquals(ContextualView.NONE, controller.currentState.activeOverlay)

        // Saved-history recall uses the identical result-preserving contract across all 3 paths.
        val savedClock = FakeMonotonicClock()
        val savedMachine = IntroSessionStateMachine(
            monotonicNowMs = savedClock::nowMs,
            scheduler = savedClock,
            onStateChanged = {},
        )
        requireNotNull(savedMachine.admit())
        val savedHost = StartupInteractionHost(savedMachine)
        var savedCalls = 0
        assertFalse(
            savedHost.dispatchCalculatorActionOrDefault(defaultValue = false) {
                savedCalls += 1
                true
            },
        )
        assertEquals(0, savedCalls)
        savedHost.onUserSkip()
        assertFalse(
            savedHost.dispatchCalculatorActionOrDefault(defaultValue = false) {
                savedCalls += 1
                false
            },
        )
        assertEquals(1, savedCalls)
        assertTrue(
            savedHost.dispatchCalculatorActionOrDefault(defaultValue = false) {
                savedCalls += 1
                true
            },
        )
        assertEquals(2, savedCalls)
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

        fun pendingTaskCount(): Int = scheduled.count { !it.cancelled && !it.executed }

        fun jumpWithoutDispatch(deltaMs: Long) {
            require(deltaMs >= 0L)
            currentMs += deltaMs
        }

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
