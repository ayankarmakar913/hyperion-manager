package io.github.ayankarmakar913.hyperion.ui.glass

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.SoundEffectConstants
import android.view.View
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import kotlinx.coroutines.flow.collectLatest

val LocalHapticsEnabled = compositionLocalOf { true }
val LocalTouchSoundsEnabled = compositionLocalOf { true }

/** Plays standard Android UI click sound when app toggle is ON (still respects system sound settings). */
fun playClickSound(view: View, soundEnabled: Boolean = true) {
    if (!soundEnabled) return
    view.playSoundEffect(SoundEffectConstants.CLICK)
}

// Adapted from Kyant0/AndroidLiquidGlass (Apache-2.0)
fun performLightToggleHaptic(view: View, nextChecked: Boolean, hapticsEnabled: Boolean = true) {
    if (!hapticsEnabled) return
    val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        if (nextChecked) HapticFeedbackConstants.TOGGLE_ON else HapticFeedbackConstants.TOGGLE_OFF
    } else {
        HapticFeedbackConstants.CLOCK_TICK
    }
    // Omit FLAG_IGNORE_* so Android automatically respects device vibration settings.
    view.performHapticFeedback(constant)
}

/** Single crisp tactile tick for buttons, icon buttons, tabs, collapsible cards, rows & swatches. */
fun performClickHaptic(view: View, hapticsEnabled: Boolean = true) {
    if (!hapticsEnabled) return
    view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
}

/** Edge/boundary tick for pull-to-refresh trigger and top/bottom overscroll bounce. */
fun performEdgeHaptic(view: View, hapticsEnabled: Boolean = true) {
    if (!hapticsEnabled) return
    val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        HapticFeedbackConstants.GESTURE_END
    } else {
        HapticFeedbackConstants.CLOCK_TICK
    }
    view.performHapticFeedback(constant)
}

@Composable
fun LiquidToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accentColor: Color = Color.Unspecified,
) {
    val isLightTheme = LocalHyperionColors.current.isLight
    val effectiveAccent = if (accentColor != Color.Unspecified) {
        accentColor
    } else {
        LocalHyperionColors.current.toggle
    }
    val trackColor = if (isLightTheme) {
        Color(0xFF787878).copy(alpha = 0.22f)
    } else {
        Color(0xFF787880).copy(alpha = 0.38f)
    }

    val currentChecked by rememberUpdatedState(checked)
    val currentOnChange by rememberUpdatedState(onCheckedChange)
    val currentEnabled by rememberUpdatedState(enabled)

    val density = LocalDensity.current
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val view = LocalView.current
    val hapticsEnabled by rememberUpdatedState(LocalHapticsEnabled.current)
    val touchSoundsEnabled by rememberUpdatedState(LocalTouchSoundsEnabled.current)
    val dragWidth = with(density) { 20.dp.toPx() }
    val animationScope = rememberCoroutineScope()
    var didDrag by remember { mutableStateOf(false) }
    var fraction by remember { mutableFloatStateOf(if (checked) 1f else 0f) }

    val dampedDragAnimation = remember(animationScope) {
        DampedDragAnimation(
            animationScope = animationScope,
            initialValue = if (currentChecked) 1f else 0f,
            valueRange = 0f..1f,
            visibilityThreshold = 0.001f,
            initialScale = 1f,
            pressedScale = 1.45f,
            onDragStarted = {},
            onDragStopped = {
                if (!currentEnabled) {
                    didDrag = false
                    return@DampedDragAnimation
                }
                val desired = if (didDrag) {
                    targetValue >= 0.5f
                } else {
                    !currentChecked
                }
                didDrag = false
                if (desired != currentChecked) {
                    performLightToggleHaptic(view, desired, hapticsEnabled)
                    playClickSound(view, touchSoundsEnabled)
                }
                currentOnChange(desired)
                // Always keep visual thumb synced to source-of-truth `checked`
                val fallback = if (currentChecked) 1f else 0f
                fraction = fallback
                animateToValue(fallback)
            },
            onDrag = { _, dragAmount ->
                if (!currentEnabled) return@DampedDragAnimation
                if (!didDrag) didDrag = dragAmount.x != 0f
                val delta = dragAmount.x / dragWidth
                fraction = if (isLtr) {
                    (fraction + delta).fastCoerceIn(0f, 1f)
                } else {
                    (fraction - delta).fastCoerceIn(0f, 1f)
                }
            },
        )
    }

    LaunchedEffect(dampedDragAnimation) {
        snapshotFlow { fraction }.collectLatest { value ->
            dampedDragAnimation.updateValue(value)
        }
    }

    LaunchedEffect(checked) {
        val target = if (checked) 1f else 0f
        if (target != fraction || dampedDragAnimation.targetValue != target) {
            fraction = target
            dampedDragAnimation.animateToValue(target)
        }
    }

    val trackBackdrop = rememberLayerBackdrop()

    Box(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.45f)
            .semantics { role = Role.Switch }
            .clickable(
                enabled = enabled,
                interactionSource = null,
                indication = null,
                role = Role.Switch,
                onClick = {
                    val next = !checked
                    performLightToggleHaptic(view, next, hapticsEnabled)
                    playClickSound(view, touchSoundsEnabled)
                    onCheckedChange(next)
                },
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .layerBackdrop(trackBackdrop)
                .clip(Capsule())
                .drawBehind {
                    val value = dampedDragAnimation.value
                    drawRect(lerp(trackColor, effectiveAccent, value))
                }
                .size(62.dp, 28.dp)
        )

        Box(
            Modifier
                .graphicsLayer {
                    val value = dampedDragAnimation.value
                    val padding = 2.dp.toPx()
                    translationX = if (isLtr) {
                        lerp(padding, padding + dragWidth, value)
                    } else {
                        lerp(-padding, -(padding + dragWidth), value)
                    }
                }
                .then(if (enabled) dampedDragAnimation.modifier else Modifier)
                .drawBackdrop(
                    backdrop = rememberCombinedBackdrop(
                        backdrop,
                        rememberBackdrop(trackBackdrop) { drawBackdrop ->
                            val progress = dampedDragAnimation.pressProgress
                            val sx = lerp(2f / 3f, 0.75f, progress)
                            val sy = lerp(0f, 0.75f, progress)
                            scale(sx, sy) {
                                drawBackdrop()
                            }
                        },
                    ),
                    shape = { Capsule() },
                    effects = {
                        val progress = dampedDragAnimation.pressProgress
                        blur(8.dp.toPx() * (1f - progress))
                        lens(
                            5.dp.toPx() * progress,
                            10.dp.toPx() * progress,
                            chromaticAberration = true,
                        )
                    },
                    highlight = {
                        val progress = dampedDragAnimation.pressProgress
                        Highlight.Ambient.copy(
                            width = Highlight.Ambient.width / 1.5f,
                            blurRadius = Highlight.Ambient.blurRadius / 1.5f,
                            alpha = progress,
                        )
                    },
                    shadow = {
                        Shadow(
                            radius = 4.dp,
                            color = Color.Black.copy(alpha = 0.08f),
                        )
                    },
                    innerShadow = {
                        val progress = dampedDragAnimation.pressProgress
                        InnerShadow(
                            radius = 4.dp * progress,
                            alpha = progress,
                        )
                    },
                    layerBlock = {
                        scaleX = dampedDragAnimation.scaleX
                        scaleY = dampedDragAnimation.scaleY
                        val vel = dampedDragAnimation.velocity / 50f
                        scaleX /= 1f - (vel * 0.75f).fastCoerceIn(-0.2f, 0.2f)
                        scaleY *= 1f - (vel * 0.25f).fastCoerceIn(-0.2f, 0.2f)
                    },
                    onDrawSurface = {
                        val progress = dampedDragAnimation.pressProgress
                        drawRect(Color.White.copy(alpha = 1f - progress))
                    },
                )
                .size(38.dp, 24.dp)
        )
    }
}
