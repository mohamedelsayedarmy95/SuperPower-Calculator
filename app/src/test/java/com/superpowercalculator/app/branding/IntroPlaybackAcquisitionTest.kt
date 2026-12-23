package com.superpowercalculator.app.branding

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException

/**
 * Deterministic falsification tests exercising the actual production
 * [acquireAndPrepareIntroMedia] and [releaseMediaResourcesBestEffort] orchestration
 * for B-F02 native media failure atomicity and best-effort partial cleanup.
 */
class IntroPlaybackAcquisitionTest {
    @Test
    fun descriptorAcquiredAndPlayerCreationThrowsClosesDescriptorAndSettlesOnce() {
        val harness = AcquisitionHarness()
        val descriptor = FakeDescriptor()

        val started = harness.acquire(
            openDescriptor = { descriptor },
            createPlayer = { throw IllegalStateException("native player init failed") },
        )

        assertFalse(started)
        assertEquals(1, descriptor.closeCount)
        assertEquals(IntroStage.SETTLED, harness.stateMachine.currentSnapshot().stage)
        assertEquals(IntroSettlementReason.MEDIA_ERROR, harness.stateMachine.currentSnapshot().settlementReason)
        assertEquals(0, harness.surfaceCreatedCount)
    }

    @Test
    fun playerAcquiredAndSurfaceCreationThrowsClosesDescriptorReleasesPlayerAndSettlesOnce() {
        val harness = AcquisitionHarness()
        val descriptor = FakeDescriptor()
        val player = FakePlayer()

        val started = harness.acquire(
            openDescriptor = { descriptor },
            createPlayer = { player },
            createSurface = { throw IllegalArgumentException("surface texture abandoned") },
        )

        assertFalse(started)
        assertEquals(1, descriptor.closeCount)
        assertEquals(1, player.clearListenersCount)
        assertEquals(1, player.resetCount)
        assertEquals(1, player.releaseCount)
        assertEquals(IntroStage.SETTLED, harness.stateMachine.currentSnapshot().stage)
        assertEquals(IntroSettlementReason.MEDIA_ERROR, harness.stateMachine.currentSnapshot().settlementReason)
    }

    @Test
    fun dataSourceFailureClosesDescriptorAndReleasesPlayerAndSurface() {
        val harness = AcquisitionHarness()
        val descriptor = FakeDescriptor()
        val player = FakePlayer(throwOnDataSource = IOException("corrupt fd"))
        val surface = FakeSurface()

        val started = harness.acquire(
            openDescriptor = { descriptor },
            createPlayer = { player },
            createSurface = { surface },
        )

        assertFalse(started)
        assertEquals(1, descriptor.closeCount)
        assertEquals(1, player.releaseCount)
        assertEquals(1, surface.releaseCount)
        assertEquals(IntroStage.SETTLED, harness.stateMachine.currentSnapshot().stage)
        assertEquals(IntroSettlementReason.MEDIA_ERROR, harness.stateMachine.currentSnapshot().settlementReason)
    }

    @Test
    fun listenerOrPrepareAsyncFailureReleasesAllOwnedResourcesAndSettlesOnce() {
        for (failAtPrepare in listOf(false, true)) {
            val harness = AcquisitionHarness()
            val descriptor = FakeDescriptor()
            val player = FakePlayer(
                throwOnListeners = if (failAtPrepare) null else IllegalStateException("listener failed"),
                throwOnPrepareAsync = if (failAtPrepare) IllegalStateException("decoder unavailable") else null,
            )
            val surface = FakeSurface()

            val started = harness.acquire(
                openDescriptor = { descriptor },
                createPlayer = { player },
                createSurface = { surface },
            )

            assertFalse(started)
            assertEquals(1, descriptor.closeCount)
            assertEquals(1, player.clearListenersCount)
            assertEquals(1, player.releaseCount)
            assertEquals(1, surface.releaseCount)
            assertEquals(IntroStage.SETTLED, harness.stateMachine.currentSnapshot().stage)
            assertEquals(IntroSettlementReason.MEDIA_ERROR, harness.stateMachine.currentSnapshot().settlementReason)
        }
    }

    @Test
    fun missingResourceSettlesWithoutCreatingPlayerOrSurface() {
        val harness = AcquisitionHarness()

        val started = harness.acquire(
            openDescriptor = { null },
        )

        assertFalse(started)
        assertEquals(0, harness.playerCreatedCount)
        assertEquals(0, harness.surfaceCreatedCount)
        assertEquals(IntroStage.SETTLED, harness.stateMachine.currentSnapshot().stage)
        assertEquals(IntroSettlementReason.MISSING_RESOURCE, harness.stateMachine.currentSnapshot().settlementReason)
    }

    @Test
    fun successfulAcquisitionFollowedByTerminalAndDuplicateReleaseReleasesOnce() {
        val harness = AcquisitionHarness()
        val descriptor = FakeDescriptor()
        val player = FakePlayer()
        val surface = FakeSurface()

        val started = harness.acquire(
            openDescriptor = { descriptor },
            createPlayer = { player },
            createSurface = { surface },
        )

        assertTrue(started)
        assertEquals(1, descriptor.closeCount)
        assertEquals(1, player.prepareAsyncCount)
        assertEquals(0, player.releaseCount)
        assertEquals(0, surface.releaseCount)

        harness.stateMachine.onUserSkip()
        harness.stateMachine.onPlaybackError(harness.token)
        harness.stateMachine.onPlaybackCompleted(harness.token)
        harness.releaseOwned()

        assertEquals(1, player.clearListenersCount)
        assertEquals(1, player.releaseCount)
        assertEquals(1, surface.releaseCount)
        assertEquals(IntroSettlementReason.USER_SKIP, harness.stateMachine.currentSnapshot().settlementReason)
    }

    @Test
    fun cleanupFailureInPlayerStillReleasesRemainingSurfaceAndDescriptor() {
        val harness = AcquisitionHarness()
        val descriptor = FakeDescriptor(throwOnClose = IOException("close failed"))
        val player = FakePlayer(
            throwOnDataSource = IOException("bad data source"),
            throwOnClearListeners = RuntimeException("clear failed"),
            throwOnReset = RuntimeException("reset failed"),
            throwOnRelease = RuntimeException("player release failed"),
        )
        val surface = FakeSurface()

        val started = harness.acquire(
            openDescriptor = { descriptor },
            createPlayer = { player },
            createSurface = { surface },
        )

        assertFalse(started)
        assertEquals(1, descriptor.closeCount)
        assertEquals(1, player.clearListenersCount)
        assertEquals(1, player.resetCount)
        assertEquals(1, player.releaseCount)
        assertEquals(1, surface.releaseCount)
        assertEquals(IntroSettlementReason.MEDIA_ERROR, harness.stateMachine.currentSnapshot().settlementReason)
    }

    @Test
    fun fatalJvmErrorIsNotSwallowedByAcquisitionBoundary() {
        val harness = AcquisitionHarness()
        val descriptor = FakeDescriptor()
        val fatal = AssertionError("simulated fatal error")

        try {
            harness.acquire(
                openDescriptor = { descriptor },
                createPlayer = { throw fatal },
            )
            fail("Expected fatal Error to propagate")
        } catch (caught: AssertionError) {
            assertEquals("simulated fatal error", caught.message)
        }
        assertEquals(1, descriptor.closeCount)
    }

    private class AcquisitionHarness {
        private var nowMs: Long = 0L
        var playerCreatedCount: Int = 0
        var surfaceCreatedCount: Int = 0
        private var ownedPlayer: FakePlayer? = null
        private var ownedSurface: FakeSurface? = null
        private var released: Boolean = false

        val stateMachine = IntroSessionStateMachine(
            monotonicNowMs = { nowMs },
            scheduler = IntroDeadlineScheduler { _, _ -> IntroCancellable {} },
            onStateChanged = {},
        )
        val token: Long = requireNotNull(stateMachine.admit())

        init {
            assertTrue(stateMachine.attachResource(token, IntroPlaybackResource(::releaseOwned)))
        }

        fun releaseOwned() {
            if (released) return
            released = true
            val player = ownedPlayer
            ownedPlayer = null
            val surface = ownedSurface
            ownedSurface = null
            releaseMediaResourcesBestEffort(player = player, surface = surface)
        }

        fun acquire(
            openDescriptor: () -> FakeDescriptor?,
            createPlayer: () -> FakePlayer = { FakePlayer() },
            createSurface: () -> FakeSurface = { FakeSurface() },
        ): Boolean = acquireAndPrepareIntroMedia(
            openDescriptor = openDescriptor,
            createPlayer = {
                playerCreatedCount += 1
                createPlayer()
            },
            createSurface = {
                surfaceCreatedCount += 1
                createSurface()
            },
            transferOwnership = { player, surface ->
                if (released) {
                    false
                } else {
                    ownedPlayer = player as FakePlayer
                    ownedSurface = surface as FakeSurface
                    true
                }
            },
            releaseTransferred = ::releaseOwned,
            onVideoSizeChanged = { _, _ -> },
            onRenderingStart = { stateMachine.onFirstFrameRendered(token) },
            onCompletion = { stateMachine.onPlaybackCompleted(token) },
            onError = { stateMachine.onPlaybackError(token, missingResource = false) },
            onPrepared = { stateMachine.onPrepared(token) },
            onMissingResource = { stateMachine.onPlaybackError(token, missingResource = true) },
            onRecoverableFailure = { stateMachine.onPlaybackError(token, missingResource = false) },
        )
    }

    private class FakeDescriptor(
        private val throwOnClose: Throwable? = null,
    ) : CloseableDescriptor {
        var closeCount: Int = 0

        override fun close() {
            closeCount += 1
            throwOnClose?.let { throw it }
        }
    }

    private class FakeSurface : ManagedSurface {
        var releaseCount: Int = 0

        override fun release() {
            releaseCount += 1
        }
    }

    private class FakePlayer(
        private val throwOnDataSource: Throwable? = null,
        private val throwOnListeners: Throwable? = null,
        private val throwOnPrepareAsync: Throwable? = null,
        private val throwOnClearListeners: Throwable? = null,
        private val throwOnReset: Throwable? = null,
        private val throwOnRelease: Throwable? = null,
    ) : ManagedMediaPlayer<FakeDescriptor, FakeSurface> {
        var prepareAsyncCount: Int = 0
        var clearListenersCount: Int = 0
        var resetCount: Int = 0
        var releaseCount: Int = 0

        override fun setDataSource(descriptor: FakeDescriptor) {
            throwOnDataSource?.let { throw it }
        }

        override fun setSurface(surface: FakeSurface?) = Unit
        override fun setVolume(left: Float, right: Float) = Unit
        override fun setLooping(looping: Boolean) = Unit

        override fun registerListeners(
            onVideoSizeChanged: (Int, Int) -> Unit,
            onRenderingStart: () -> Unit,
            onCompletion: () -> Unit,
            onError: () -> Unit,
            onPrepared: () -> Unit,
        ) {
            throwOnListeners?.let { throw it }
        }

        override fun prepareAsync() {
            prepareAsyncCount += 1
            throwOnPrepareAsync?.let { throw it }
        }

        override fun start() = Unit

        override fun clearListeners() {
            clearListenersCount += 1
            throwOnClearListeners?.let { throw it }
        }

        override fun stopIfPlaying() = Unit

        override fun reset() {
            resetCount += 1
            throwOnReset?.let { throw it }
        }

        override fun release() {
            releaseCount += 1
            throwOnRelease?.let { throw it }
        }
    }
}
