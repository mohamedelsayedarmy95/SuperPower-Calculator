package com.superpowercalculator.app.branding

import android.content.res.AssetFileDescriptor
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Surface
import android.view.TextureView
import com.superpowercalculator.app.R
import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean

internal class MainLooperDeadlineScheduler(
    private val handler: Handler = Handler(Looper.getMainLooper()),
) : IntroDeadlineScheduler {
    override fun schedule(delayMs: Long, task: Runnable): IntroCancellable {
        val clampedDelay = delayMs.coerceAtLeast(0L)
        handler.postDelayed(task, clampedDelay)
        return IntroCancellable {
            handler.removeCallbacks(task)
        }
    }
}

internal interface CloseableDescriptor {
    fun close()
}

internal interface ManagedSurface {
    fun release()
}

internal interface ManagedMediaPlayer<D : CloseableDescriptor, S : ManagedSurface> {
    fun setDataSource(descriptor: D)
    fun setSurface(surface: S?)
    fun setVolume(left: Float, right: Float)
    fun setLooping(looping: Boolean)
    fun registerListeners(
        onVideoSizeChanged: (Int, Int) -> Unit,
        onRenderingStart: () -> Unit,
        onCompletion: () -> Unit,
        onError: () -> Unit,
        onPrepared: () -> Unit,
    )
    fun prepareAsync()
    fun start()
    fun clearListeners()
    fun stopIfPlaying()
    fun reset()
    fun release()
}

internal fun runBestEffortMediaCleanup(action: () -> Unit) {
    try {
        action()
    } catch (_: IOException) {
        // Best-effort cleanup; never block release of remaining resources.
    } catch (_: RuntimeException) {
        // Best-effort cleanup; never block release of remaining resources.
    }
}

internal fun <D : CloseableDescriptor, S : ManagedSurface> releaseMediaResourcesBestEffort(
    player: ManagedMediaPlayer<D, S>?,
    surface: S?,
) {
    if (player != null) {
        runBestEffortMediaCleanup { player.clearListeners() }
        runBestEffortMediaCleanup { player.setSurface(null) }
        runBestEffortMediaCleanup { player.stopIfPlaying() }
        runBestEffortMediaCleanup { player.reset() }
        runBestEffortMediaCleanup { player.release() }
    }
    if (surface != null) {
        runBestEffortMediaCleanup { surface.release() }
    }
}

/**
 * Single production-owned atomic acquisition and preparation path for native intro playback.
 * Guarantees that any recoverable failure (IOException or RuntimeException) at any step
 * closes the descriptor, releases partially constructed player/surface resources, and settles
 * the intro without leaking handles or crashing startup. Fatal JVM Errors propagate normally.
 */
internal fun <D : CloseableDescriptor, S : ManagedSurface> acquireAndPrepareIntroMedia(
    openDescriptor: () -> D?,
    createPlayer: () -> ManagedMediaPlayer<D, S>,
    createSurface: () -> S,
    transferOwnership: (ManagedMediaPlayer<D, S>, S) -> Boolean,
    releaseTransferred: () -> Unit,
    onVideoSizeChanged: (Int, Int) -> Unit,
    onRenderingStart: () -> Unit,
    onCompletion: () -> Unit,
    onError: () -> Unit,
    onPrepared: () -> Unit,
    onMissingResource: () -> Unit,
    onRecoverableFailure: () -> Unit,
): Boolean {
    var descriptor: D? = null
    var player: ManagedMediaPlayer<D, S>? = null
    var surface: S? = null
    var ownershipTransferred = false

    try {
        descriptor = openDescriptor()
        if (descriptor == null) {
            onMissingResource()
            return false
        }

        val createdPlayer = createPlayer()
        player = createdPlayer

        val createdSurface = createSurface()
        surface = createdSurface

        createdPlayer.setDataSource(descriptor)
        val openedDescriptor = descriptor
        descriptor = null
        runBestEffortMediaCleanup { openedDescriptor.close() }

        createdPlayer.setSurface(createdSurface)
        createdPlayer.setVolume(0f, 0f)
        createdPlayer.setLooping(false)
        createdPlayer.registerListeners(
            onVideoSizeChanged = onVideoSizeChanged,
            onRenderingStart = onRenderingStart,
            onCompletion = onCompletion,
            onError = onError,
            onPrepared = onPrepared,
        )

        if (!transferOwnership(createdPlayer, createdSurface)) {
            return false
        }
        ownershipTransferred = true

        createdPlayer.prepareAsync()
        return true
    } catch (_: IOException) {
        if (ownershipTransferred) {
            releaseTransferred()
        }
        onRecoverableFailure()
        return false
    } catch (_: RuntimeException) {
        if (ownershipTransferred) {
            releaseTransferred()
        }
        onRecoverableFailure()
        return false
    } finally {
        val remainingDescriptor = descriptor
        if (remainingDescriptor != null) {
            runBestEffortMediaCleanup { remainingDescriptor.close() }
        }
        if (!ownershipTransferred) {
            releaseMediaResourcesBestEffort(player = player, surface = surface)
        }
    }
}

/**
 * Activity-scoped startup coordinator bridging the process admission gate,
 * the deterministic intro state machine, and native MediaPlayer playback.
 */
internal class IntroHostCoordinator(
    hasSavedInstanceState: Boolean,
    reducedMotion: Boolean,
    onSnapshotChanged: (IntroUiSnapshot) -> Unit,
) {
    private val interactionHost: StartupInteractionHost
    private val playbackController: NativeIntroPlaybackController?

    val initialSnapshot: IntroUiSnapshot

    init {
        val outcome = ProcessIntroAdmission.evaluateAndConsume(
            hasSavedInstanceState = hasSavedInstanceState,
            reducedMotion = reducedMotion,
        )
        if (outcome == IntroAdmissionOutcome.ADMIT_MOTION) {
            var latest = IntroUiSnapshot.NOT_ADMITTED_SNAPSHOT
            var initialized = false
            val machine = IntroSessionStateMachine(
                monotonicNowMs = SystemClock::elapsedRealtime,
                scheduler = MainLooperDeadlineScheduler(),
                reducedMotion = reducedMotion,
                onStateChanged = { snapshot ->
                    latest = snapshot
                    if (initialized) {
                        onSnapshotChanged(snapshot)
                    }
                },
            )
            val token = machine.admit()
            initialized = true
            if (token != null) {
                interactionHost = StartupInteractionHost(machine)
                playbackController = NativeIntroPlaybackController(
                    token = token,
                    stateMachine = machine,
                )
                initialSnapshot = latest
            } else {
                interactionHost = StartupInteractionHost(null)
                playbackController = null
                initialSnapshot = IntroUiSnapshot.NOT_ADMITTED_SNAPSHOT
            }
        } else {
            interactionHost = StartupInteractionHost(null)
            playbackController = null
            initialSnapshot = IntroUiSnapshot.NOT_ADMITTED_SNAPSHOT
        }
    }

    val isCalculatorInteractionAllowed: Boolean
        get() = interactionHost.isCalculatorInteractionAllowed

    fun dispatchCalculatorAction(action: () -> Unit): Boolean =
        interactionHost.dispatchCalculatorAction(action)

    fun <T> dispatchCalculatorActionOrDefault(defaultValue: T, action: () -> T): T =
        interactionHost.dispatchCalculatorActionOrDefault(defaultValue, action)

    fun bindTextureView(textureView: TextureView) {
        playbackController?.bind(textureView)
    }

    fun onUserSkip() {
        interactionHost.onUserSkip()
    }

    fun onBackPressed() {
        interactionHost.onBackPressed()
    }

    fun onConfigurationChanged() {
        interactionHost.onConfigurationChanged()
    }

    fun onHandoffCompleted() {
        interactionHost.onHandoffCompleted()
    }

    fun onHostStopped() {
        interactionHost.onHostStopped()
    }

    fun onHostDestroyed() {
        interactionHost.onHostDestroyed()
    }
}

private class NativeIntroPlaybackController(
    private val token: Long,
    private val stateMachine: IntroSessionStateMachine,
) {
    private var bound: Boolean = false

    fun bind(textureView: TextureView) {
        if (bound || stateMachine.activeTokenOrNull() != token) {
            return
        }
        bound = true
        val player = NativeIntroPlayer(
            textureView = textureView,
            token = token,
            stateMachine = stateMachine,
        )
        if (!stateMachine.attachResource(token, player)) {
            return
        }
        player.attachListener()
    }
}

private class AndroidDescriptorAdapter(
    val afd: AssetFileDescriptor,
) : CloseableDescriptor {
    override fun close() {
        afd.close()
    }
}

private class AndroidSurfaceAdapter(
    val nativeSurface: Surface,
) : ManagedSurface {
    override fun release() {
        nativeSurface.release()
    }
}

private class AndroidMediaPlayerAdapter(
    private val nativePlayer: MediaPlayer,
) : ManagedMediaPlayer<AndroidDescriptorAdapter, AndroidSurfaceAdapter> {
    override fun setDataSource(descriptor: AndroidDescriptorAdapter) {
        nativePlayer.setDataSource(
            descriptor.afd.fileDescriptor,
            descriptor.afd.startOffset,
            descriptor.afd.declaredLength,
        )
    }

    override fun setSurface(surface: AndroidSurfaceAdapter?) {
        nativePlayer.setSurface(surface?.nativeSurface)
    }

    override fun setVolume(left: Float, right: Float) {
        nativePlayer.setVolume(left, right)
    }

    override fun setLooping(looping: Boolean) {
        nativePlayer.isLooping = looping
    }

    override fun registerListeners(
        onVideoSizeChanged: (Int, Int) -> Unit,
        onRenderingStart: () -> Unit,
        onCompletion: () -> Unit,
        onError: () -> Unit,
        onPrepared: () -> Unit,
    ) {
        nativePlayer.setOnVideoSizeChangedListener { _, width, height ->
            onVideoSizeChanged(width, height)
        }
        nativePlayer.setOnInfoListener { _, what, _ ->
            if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) {
                onRenderingStart()
            }
            false
        }
        nativePlayer.setOnCompletionListener { onCompletion() }
        nativePlayer.setOnErrorListener { _, _, _ ->
            onError()
            true
        }
        nativePlayer.setOnPreparedListener { onPrepared() }
    }

    override fun prepareAsync() {
        nativePlayer.prepareAsync()
    }

    override fun start() {
        nativePlayer.start()
    }

    override fun clearListeners() {
        nativePlayer.setOnPreparedListener(null)
        nativePlayer.setOnCompletionListener(null)
        nativePlayer.setOnErrorListener(null)
        nativePlayer.setOnInfoListener(null)
        nativePlayer.setOnVideoSizeChangedListener(null)
    }

    override fun stopIfPlaying() {
        if (nativePlayer.isPlaying) {
            nativePlayer.stop()
        }
    }

    override fun reset() {
        nativePlayer.reset()
    }

    override fun release() {
        nativePlayer.release()
    }
}

private class NativeIntroPlayer(
    textureView: TextureView,
    private val token: Long,
    private val stateMachine: IntroSessionStateMachine,
) : IntroPlaybackResource {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val released = AtomicBoolean(false)

    private var textureViewRef: TextureView? = textureView
    private var ownedSurface: AndroidSurfaceAdapter? = null
    private var ownedPlayer: AndroidMediaPlayerAdapter? = null
    private var prepareStarted: Boolean = false
    private var playbackStarted: Boolean = false
    private var firstFrameNotified: Boolean = false
    private var videoWidth: Int = 0
    private var videoHeight: Int = 0

    fun attachListener() {
        val view = textureViewRef ?: return
        if (released.get()) return
        view.isOpaque = false
        view.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
            override fun onSurfaceTextureAvailable(
                surfaceTexture: SurfaceTexture,
                width: Int,
                height: Int,
            ) {
                startPlaybackAsync(surfaceTexture, width, height)
            }

            override fun onSurfaceTextureSizeChanged(
                surfaceTexture: SurfaceTexture,
                width: Int,
                height: Int,
            ) {
                applyAspectTransform(width, height)
            }

            override fun onSurfaceTextureDestroyed(surfaceTexture: SurfaceTexture): Boolean {
                runOnMainIfActive {
                    stateMachine.onSurfaceDestroyed(token)
                }
                release()
                return true
            }

            override fun onSurfaceTextureUpdated(surfaceTexture: SurfaceTexture) {
                if (playbackStarted && !firstFrameNotified && !released.get()) {
                    firstFrameNotified = true
                    stateMachine.onFirstFrameRendered(token)
                }
            }
        }
        val existingSurfaceTexture = view.surfaceTexture
        if (view.isAvailable && existingSurfaceTexture != null) {
            startPlaybackAsync(existingSurfaceTexture, view.width, view.height)
        }
    }

    private fun startPlaybackAsync(
        surfaceTexture: SurfaceTexture,
        viewWidth: Int,
        viewHeight: Int,
    ) {
        if (released.get() || prepareStarted) return
        val view = textureViewRef ?: return
        prepareStarted = true

        val orientation = IntroOrientation.fromLandscapeFlag(
            view.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE,
        )
        videoWidth = orientation.videoWidth
        videoHeight = orientation.videoHeight
        applyAspectTransform(viewWidth, viewHeight)

        acquireAndPrepareIntroMedia(
            openDescriptor = {
                try {
                    view.resources.openRawResourceFd(R.raw.superpower_intro)?.let(::AndroidDescriptorAdapter)
                } catch (_: Resources.NotFoundException) {
                    null
                }
            },
            createPlayer = { AndroidMediaPlayerAdapter(MediaPlayer()) },
            createSurface = { AndroidSurfaceAdapter(Surface(surfaceTexture)) },
            transferOwnership = { player, surface ->
                if (released.get()) {
                    false
                } else {
                    ownedPlayer = player as AndroidMediaPlayerAdapter
                    ownedSurface = surface as AndroidSurfaceAdapter
                    true
                }
            },
            releaseTransferred = ::release,
            onVideoSizeChanged = { width, height ->
                runOnMainIfActive {
                    if (width > 0 && height > 0) {
                        videoWidth = width
                        videoHeight = height
                        val currentView = textureViewRef
                        if (currentView != null) {
                            applyAspectTransform(currentView.width, currentView.height)
                        }
                    }
                }
            },
            onRenderingStart = {
                runOnMainIfActive {
                    if (!firstFrameNotified) {
                        firstFrameNotified = true
                        stateMachine.onFirstFrameRendered(token)
                    }
                }
            },
            onCompletion = {
                runOnMainIfActive {
                    stateMachine.onPlaybackCompleted(token)
                }
            },
            onError = {
                runOnMainIfActive {
                    stateMachine.onPlaybackError(token, missingResource = false)
                }
            },
            onPrepared = {
                runOnMainIfActive {
                    val activePlayer = ownedPlayer ?: return@runOnMainIfActive
                    if (stateMachine.onPrepared(token)) {
                        val currentView = textureViewRef
                        if (currentView != null) {
                            applyAspectTransform(currentView.width, currentView.height)
                        }
                        try {
                            activePlayer.start()
                            playbackStarted = true
                        } catch (_: RuntimeException) {
                            stateMachine.onPlaybackError(token, missingResource = false)
                        }
                    }
                }
            },
            onMissingResource = {
                stateMachine.onPlaybackError(token, missingResource = true)
            },
            onRecoverableFailure = {
                stateMachine.onPlaybackError(token, missingResource = false)
            },
        )
    }

    private fun applyAspectTransform(viewWidth: Int, viewHeight: Int) {
        val view = textureViewRef ?: return
        if (released.get() || viewWidth <= 0 || viewHeight <= 0 || videoWidth <= 0 || videoHeight <= 0) {
            return
        }
        val fit = computeContainedViewportFit(
            viewportWidth = viewWidth.toFloat(),
            viewportHeight = viewHeight.toFloat(),
            videoWidth = videoWidth,
            videoHeight = videoHeight,
        )
        val matrix = Matrix().apply {
            setScale(fit.scaleX, fit.scaleY, viewWidth / 2f, viewHeight / 2f)
        }
        view.setTransform(matrix)
    }

    private fun runOnMainIfActive(action: () -> Unit) {
        if (released.get()) return
        if (Looper.myLooper() == Looper.getMainLooper()) {
            if (!released.get()) action()
        } else {
            mainHandler.post {
                if (!released.get()) action()
            }
        }
    }

    override fun release() {
        if (!released.compareAndSet(false, true)) return
        val view = textureViewRef
        textureViewRef = null
        if (view != null) {
            view.surfaceTextureListener = null
        }

        val player = ownedPlayer
        ownedPlayer = null
        val surface = ownedSurface
        ownedSurface = null
        releaseMediaResourcesBestEffort(player = player, surface = surface)
    }
}
