package com.superpowercalculator.app.branding

import android.view.TextureView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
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
 * preserves LTR brand geometry in RTL locales, supports immediate skip and Back dismissal,
 * and hands off smoothly from frame 104 to the ready calculator.
 */
@Composable
internal fun BrandIntroOverlay(
    snapshot: IntroUiSnapshot,
    reducedMotion: Boolean,
    onAttachTextureView: (TextureView) -> Unit,
    onSkip: () -> Unit,
    onBack: () -> Unit,
    onConfigurationChanged: () -> Unit,
) {
    val shouldFadeHandoff = snapshot.useSmoothHandoffFade && !reducedMotion
    if (!snapshot.overlayVisible && !shouldFadeHandoff) {
        return
    }

    var handoffComplete by remember { mutableStateOf(false) }
    val targetAlpha = if (snapshot.overlayVisible) 1f else 0f
    val overlayAlpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else INTRO_HANDOFF_FADE_MS),
        finishedListener = { finalAlpha ->
            if (finalAlpha <= 0f) {
                handoffComplete = true
            }
        },
        label = "brand_intro_handoff",
    )

    if (!snapshot.overlayVisible && (handoffComplete || overlayAlpha <= 0.001f)) {
        return
    }

    if (snapshot.overlayVisible) {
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
    }

    val introDescription = stringResource(R.string.brand_intro_content_description)
    val skipLabel = stringResource(R.string.brand_skip_intro)
    val skipDescription = stringResource(R.string.brand_skip_intro_description)

    val pointerBlockingModifier = if (snapshot.overlayVisible) {
        Modifier.pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent()
                    event.changes.forEach { change -> change.consume() }
                }
            }
        }
    } else {
        Modifier
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = overlayAlpha }
            .background(BrandBackdropColor)
            .then(pointerBlockingModifier),
    ) {
        // Brand artwork and wordmark remain LTR in all locales so glyphs and curves never mirror.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clearAndSetSemantics {
                        if (snapshot.overlayVisible) {
                            contentDescription = introDescription
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (snapshot.overlayVisible) {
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
                    // Natural completion handoff uses the matching final frame (frame 104)
                    // in portrait (drawable-nodpi) or landscape (drawable-land-nodpi).
                    Image(
                        painter = painterResource(id = R.drawable.superpower_intro_final),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }

        if (snapshot.overlayVisible) {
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
