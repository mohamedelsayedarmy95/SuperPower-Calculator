package com.superpowercalculator.app.branding

import android.view.TextureView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.superpowercalculator.app.R

private val BrandBackdropColor = Color(BRAND_SURFACE_COLOR_ARGB)
private val SkipPillBackgroundColor = Color(0xCC0D1B36)
private val SkipPillContentColor = Color(0xFFF4F8FF)
private val SkipPillBorderColor = Color(0x66A7D8FF)

/**
 * Bounded presentation overlay for the cold-launch cinematic brand reveal.
 * Renders above the already-initialized calculator without owning calculator state,
 * retains exclusive pointer/keyboard/focus/Back ownership for the entire obstructed
 * period (including any bounded natural-completion fade within the 4,000 ms deadline),
 * preserves LTR brand geometry in RTL locales, and hands off cleanly to the calculator.
 */
@Composable
internal fun BrandIntroOverlay(
    snapshot: IntroUiSnapshot,
    reducedMotion: Boolean,
    onAttachTextureView: (TextureView) -> Unit,
    onSkip: () -> Unit,
    onBack: () -> Unit,
    onConfigurationChanged: () -> Unit,
    onHandoffCompleted: () -> Unit,
) {
    if (!snapshot.blocksCalculatorInteraction) {
        return
    }

    val focusManager = LocalFocusManager.current
    val skipFocusRequester = remember { FocusRequester() }
    val skipFocusedRef = remember { BooleanArray(1) }
    LaunchedEffect(Unit) {
        focusManager.clearFocus(force = true)
        val focusRequestSucceeded = try {
            skipFocusRequester.requestFocus()
            true
        } catch (_: RuntimeException) {
            false
        }
        if (
            resolveIntroFocusAcquisitionDisposition(
                blocksCalculatorInteraction = snapshot.blocksCalculatorInteraction,
                focusRequestSucceeded = focusRequestSucceeded,
                skipControlFocused = skipFocusedRef[0],
            ) == IntroFocusAcquisitionDisposition.DISMISS_IMMEDIATELY
        ) {
            onSkip()
        }
    }

    BackHandler(enabled = true, onBack = onBack)

    val configuration = LocalConfiguration.current
    val initialOrientation = remember { configuration.orientation }
    val initialUiMode = remember { configuration.uiMode }
    LaunchedEffect(configuration.orientation, configuration.uiMode) {
        if (configuration.orientation != initialOrientation ||
            configuration.uiMode != initialUiMode
        ) {
            onConfigurationChanged()
        }
    }

    val fadeTargetAlpha = if (snapshot.isHandingOff) 0f else 1f
    val fadeDurationMs = if (snapshot.isHandingOff && !reducedMotion) snapshot.handoffDurationMs else 0
    val overlayAlpha by animateFloatAsState(
        targetValue = fadeTargetAlpha,
        animationSpec = tween(durationMillis = fadeDurationMs),
        finishedListener = { finalAlpha ->
            if (snapshot.isHandingOff && finalAlpha <= 0f) {
                onHandoffCompleted()
            }
        },
        label = "brand_intro_handoff",
    )

    val introDescription = stringResource(R.string.brand_intro_content_description)
    val skipLabel = stringResource(R.string.brand_skip_intro)
    val skipDescription = stringResource(R.string.brand_skip_intro_description)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = overlayAlpha }
            .background(BrandBackdropColor)
            .onPreviewKeyEvent { keyEvent ->
                when (
                    resolveIntroKeyAction(
                        blocksCalculatorInteraction = snapshot.blocksCalculatorInteraction,
                        key = mapComposeKeyToIntroKeyType(keyEvent.key),
                        edge = mapComposeKeyEventToIntroKeyEdge(keyEvent),
                    )
                ) {
                    IntroKeyAction.DISMISS_SKIP -> {
                        onSkip()
                        true
                    }
                    IntroKeyAction.CONSUME_ONLY -> true
                    IntroKeyAction.PASS_THROUGH -> false
                }
            }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        event.changes.forEach { change -> change.consume() }
                    }
                }
            },
    ) {
        // Brand artwork and wordmark remain LTR in all locales so glyphs and curves never mirror.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clearAndSetSemantics {
                        if (snapshot.mediaSurfaceActive) {
                            contentDescription = introDescription
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (snapshot.mediaSurfaceActive) {
                    AndroidView(
                        factory = { context ->
                            TextureView(context).also { textureView ->
                                textureView.isOpaque = false
                                onAttachTextureView(textureView)
                            }
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                alpha = if (snapshot.firstFrameRendered) 1f else 0f
                            },
                    )
                } else {
                    // Bounded natural-completion handoff uses frame 104 in portrait or landscape.
                    Image(
                        painter = painterResource(id = R.drawable.superpower_intro_final),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }

        if (snapshot.skipControlVisible) {
            Surface(
                onClick = onSkip,
                shape = RoundedCornerShape(999.dp),
                color = SkipPillBackgroundColor,
                contentColor = SkipPillContentColor,
                border = BorderStroke(width = 1.dp, color = SkipPillBorderColor),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .focusRequester(skipFocusRequester)
                    .onFocusChanged { focusState ->
                        skipFocusedRef[0] = focusState.isFocused || focusState.hasFocus
                    }
                    .focusable()
                    .semantics {
                        role = Role.Button
                        contentDescription = skipDescription
                    },
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                ) {
                    Text(
                        text = skipLabel,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

private fun mapComposeKeyToIntroKeyType(key: Key): IntroKeyType = when (key) {
    Key.Enter -> IntroKeyType.ENTER
    Key.NumPadEnter -> IntroKeyType.NUMPAD_ENTER
    Key.Spacebar -> IntroKeyType.SPACE
    Key.DirectionCenter -> IntroKeyType.DPAD_CENTER
    Key.Escape -> IntroKeyType.ESCAPE
    Key.Back -> IntroKeyType.BACK
    Key.VolumeUp, Key.VolumeDown, Key.VolumeMute -> IntroKeyType.SYSTEM_VOLUME
    else -> IntroKeyType.OTHER
}

private fun mapComposeKeyEventToIntroKeyEdge(keyEvent: KeyEvent): IntroKeyEdge = when (keyEvent.type) {
    KeyEventType.KeyDown -> IntroKeyEdge.KEY_DOWN
    KeyEventType.KeyUp -> if (keyEvent.nativeKeyEvent.isCanceled) {
        IntroKeyEdge.OTHER
    } else {
        IntroKeyEdge.KEY_UP
    }
    else -> IntroKeyEdge.OTHER
}
