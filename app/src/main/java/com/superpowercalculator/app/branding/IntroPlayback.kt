package com.superpowercalculator.app.branding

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

/**
 * Activity-scoped startup coordinator bridging the process admission gate,
 * the deterministic intro state machine, and native MediaPlayer playback.
 */
internal class IntroHostCoordinator(
    hasSavedInstanceState: Boolean,
    reducedMotion: Boolean,
    onSnapshotChanged: (IntroUiSnapshot) -> Unit,
) {
    private val stateMachine: IntroSessionStateMachine?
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
                stateMachine = machine
                playbackController = NativeIntroPlaybackController(
                    token = token,
                    stateMachine = machine,
                )
                initialSnapshot = latest
            } else {
                stateMachine = null
                playbackController = null
                initialSnapshot = IntroUiSnapshot.NOT_ADMITTED_SNAPSHOT
            }
        } else {
            stateMachine = null
            playbackController = null
            initialSnapshot = IntroUiSnapshot.NOT_ADMITTED_SNAPSHOT
        }
    }

    fun bindTextureView(textureView: TextureView) {
        playbackController?.bind(textureView)
    }

    fun onUserSkip() {
        stateMachine?.onUserSkip()
    }

    fun onBackPressed() {
        stateMachine?.onBackPressed()
    }

    fun onConfigurationChanged() {
        stateMachine?.onConfigurationChanged()
    }

    fun onHostStopped() {
        stateMachine?.onHostStopped()
    }

    fun onHostDestroyed() {
        stateMachine?.onHostDestroyed()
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

private class NativeIntroPlayer(
    textureView: TextureView,
    private val token: Long,
    private val stateMachine: IntroSessionStateMachine,
) : IntroPlaybackResource {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val released = AtomicBoolean(false)

    private var textureViewRef: TextureView? = textureView
    private var surface: Surface? = null
    private var mediaPlayer: MediaPlayer? = null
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

        val afd = try {
            view.resources.openRawResourceFd(R.raw.superpower_intro)
        } catch (_: Resources.NotFoundException) {
            null
        }
        if (afd == null) {
            stateMachine.onPlaybackError(token, missingResource = true)
            return
        }

        val player = MediaPlayer()
        val newSurface = Surface(surfaceTexture)
        mediaPlayer = player
        surface = newSurface

        try {
            try {
                player.setDataSource(
                    afd.fileDescriptor,
                    afd.startOffset,
                    afd.declaredLength,
                )
            } finally {
                try {
                    afd.close()
                } catch (_: IOException) {
                    // Best-effort descriptor close after MediaPlayer duped the fd.
                }
            }
            player.setSurface(newSurface)
            player.setVolume(0f, 0f)
            player.isLooping = false
            player.setOnVideoSizeChangedListener { _, width, height ->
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
            }
            player.setOnInfoListener { _, what, _ ->
                if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) {
                    runOnMainIfActive {
                        if (!firstFrameNotified) {
                            firstFrameNotified = true
                            stateMachine.onFirstFrameRendered(token)
                        }
                    }
                }
                false
            }
            player.setOnCompletionListener {
                runOnMainIfActive {
                    stateMachine.onPlaybackCompleted(token)
                }
            }
            player.setOnErrorListener { _, _, _ ->
                runOnMainIfActive {
                    stateMachine.onPlaybackError(token, missingResource = false)
                }
                true
            }
            player.setOnPreparedListener { preparedPlayer ->
                runOnMainIfActive {
                    if (stateMachine.onPrepared(token)) {
                        val currentView = textureViewRef
                        if (currentView != null) {
                            applyAspectTransform(currentView.width, currentView.height)
                        }
                        try {
                            preparedPlayer.start()
                            playbackStarted = true
                        } catch (_: IllegalStateException) {
                            stateMachine.onPlaybackError(token, missingResource = false)
                        }
                    }
                }
            }
            player.prepareAsync()
        } catch (_: IOException) {
            stateMachine.onPlaybackError(token, missingResource = false)
        } catch (_: IllegalArgumentException) {
            stateMachine.onPlaybackError(token, missingResource = false)
        } catch (_: IllegalStateException) {
            stateMachine.onPlaybackError(token, missingResource = false)
        } catch (_: SecurityException) {
            stateMachine.onPlaybackError(token, missingResource = false)
        }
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

        val player = mediaPlayer
        mediaPlayer = null
        if (player != null) {
            try {
                player.setOnPreparedListener(null)
                player.setOnCompletionListener(null)
                player.setOnErrorListener(null)
                player.setOnInfoListener(null)
                player.setOnVideoSizeChangedListener(null)
            } catch (_: RuntimeException) {
                // Ignore listener cleanup errors on an already-failed native player.
            }
            try {
                player.setSurface(null)
            } catch (_: RuntimeException) {
                // Ignore surface detach failure during teardown.
            }
            try {
                if (player.isPlaying) {
                    player.stop()
                }
            } catch (_: IllegalStateException) {
                // Player was not in a stoppable state.
            }
            try {
                player.reset()
            } catch (_: RuntimeException) {
                // Ignore reset error during teardown.
            }
            try {
                player.release()
            } catch (_: RuntimeException) {
                // Ignore release error during teardown.
            }
        }

        val surf = surface
        surface = null
        if (surf != null) {
            try {
                surf.release()
            } catch (_: RuntimeException) {
                // Ignore surface release failure during teardown.
            }
        }
    }
}
