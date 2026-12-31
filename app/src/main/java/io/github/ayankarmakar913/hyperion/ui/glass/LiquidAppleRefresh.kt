package io.github.ayankarmakar913.hyperion.ui.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import io.github.ayankarmakar913.hyperion.ui.design.LocalHyperionChromeState
import io.github.ayankarmakar913.hyperion.ui.design.LocalHyperionContentShiftPx
import io.github.ayankarmakar913.hyperion.ui.design.LocalHyperionOverscrollPx
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

// Classic Apple UIRefreshControl 12-tick radial spinner with smooth content shift
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiquidApplePullToRefresh(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    topInset: Dp = 84.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val state = rememberPullToRefreshState()
    val chromeState = LocalHyperionChromeState.current
    val density = LocalDensity.current
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val curHaptics by rememberUpdatedState(hapticsEnabled)
    val scope = rememberCoroutineScope()

    val pullFraction = state.distanceFraction.coerceIn(0f, 1.5f)
    val dragShiftPx = with(density) { 58.dp.toPx() }
    val restingShiftPx = with(density) { 56.dp.toPx() }
    val maxUpStretchPx = with(density) { 165.dp.toPx() }
    val upHapticThresholdPx = with(density) { 26.dp.toPx() }
    val upOverscroll = remember { mutableFloatStateOf(0f) }
    var upSpringJob by remember { mutableStateOf<Job?>(null) }
    var triggerTicked by remember { mutableStateOf(false) }

    val upElasticConnection = remember(scope, maxUpStretchPx, upHapticThresholdPx) {
        var upEdgeHapticFired = false
        var rawUpDrag = 0f
        val resistance = 0.52f
        fun rubberBandNeg(rawNeg: Float): Float {
            if (rawNeg >= 0f) return 0f
            val a = (-rawNeg) * resistance
            return -(maxUpStretchPx * (1f - 1f / (1f + a / maxUpStretchPx)))
        }
        fun inverseRubberBandNeg(offNeg: Float): Float {
            if (offNeg >= 0f) return 0f
            val a = (-offNeg).coerceAtMost(maxUpStretchPx * 0.995f)
            return -(maxUpStretchPx * (a / (maxUpStretchPx - a)) / resistance)
        }
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                val cur = upOverscroll.floatValue
                if (cur < 0f && available.y > 0f) {
                    upSpringJob?.cancel()
                    if (rawUpDrag == 0f) rawUpDrag = inverseRubberBandNeg(cur)
                    rawUpDrag = (rawUpDrag + available.y).coerceAtMost(0f)
                    val next = rubberBandNeg(rawUpDrag)
                    if (next == 0f) {
                        rawUpDrag = 0f
                        upEdgeHapticFired = false
                    }
                    upOverscroll.floatValue = next
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (source != NestedScrollSource.UserInput || available.y >= 0f) return Offset.Zero
                upSpringJob?.cancel()
                if (rawUpDrag == 0f && upOverscroll.floatValue < 0f) {
                    rawUpDrag = inverseRubberBandNeg(upOverscroll.floatValue)
                }
                rawUpDrag += available.y
                val next = rubberBandNeg(rawUpDrag)
                if (!upEdgeHapticFired && abs(next) >= upHapticThresholdPx) {
                    upEdgeHapticFired = true
                    performEdgeHaptic(view, curHaptics)
                }
                upOverscroll.floatValue = next
                return Offset(0f, available.y)
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                upEdgeHapticFired = false
                rawUpDrag = 0f
                val start = upOverscroll.floatValue
                if (start != 0f) {
                    upSpringJob?.cancel()
                    upSpringJob = scope.launch {
                        Animatable(start).animateTo(
                            targetValue = 0f,
                            animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
                        ) {
                            upOverscroll.floatValue = value
                        }
                    }
                }
                return Velocity.Zero
            }
        }
    }

    LaunchedEffect(pullFraction, isRefreshing) {
        if (isRefreshing) {
            chromeState?.show()
            triggerTicked = true
        } else if (pullFraction >= 1f && !triggerTicked) {
            triggerTicked = true
            performEdgeHaptic(view, hapticsEnabled)
        } else if (pullFraction < 0.2f) {
            triggerTicked = false
        }
    }

    val targetShiftPx = if (isRefreshing) {
        maxOf(restingShiftPx, pullFraction.coerceIn(0f, 1.25f) * dragShiftPx)
    } else {
        pullFraction.coerceIn(0f, 1.25f) * dragShiftPx
    }
    val contentShiftY by animateFloatAsState(
        targetValue = targetShiftPx,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = if (isRefreshing || pullFraction > 0.01f) {
                Spring.StiffnessHigh
            } else {
                Spring.StiffnessMediumLow
            },
        ),
        label = "apple_pull_content_shift",
    )

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = {
            chromeState?.show()
            onRefresh()
        },
        state = state,
        modifier = modifier.nestedScroll(upElasticConnection),
        indicator = {
            AppleRefreshIndicator(
                isRefreshing = isRefreshing,
                pullFraction = pullFraction,
                contentShiftPx = contentShiftY,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = topInset),
            )
        },
        content = {
            CompositionLocalProvider(
                LocalHyperionOverscrollPx provides {
                    if (upOverscroll.floatValue < -0.5f) upOverscroll.floatValue else contentShiftY
                },
                LocalHyperionContentShiftPx provides { contentShiftY + upOverscroll.floatValue },
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { translationY = contentShiftY + upOverscroll.floatValue },
                    content = content,
                )
            }
        },
    )
}

@Composable
private fun AppleRefreshIndicator(
    isRefreshing: Boolean,
    pullFraction: Float,
    contentShiftPx: Float,
    modifier: Modifier = Modifier,
) {
    val colors = LocalHyperionColors.current
    val density = LocalDensity.current
    val tickColor = if (colors.isLight) Color(0xFF3C3C43) else Color(0xFFEBEBF5)
    if (!isRefreshing && contentShiftPx <= 1f && pullFraction <= 0.02f) return

    val infinite = rememberInfiniteTransition(label = "apple_refresh")
    val spinStep by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 840, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "apple_refresh_step",
    )

    val spinnerSize = 28.dp
    val spinnerSizePx = with(density) { spinnerSize.toPx() }
    val visibleFraction = if (isRefreshing) 1f else (contentShiftPx / with(density) { 52.dp.toPx() }).coerceIn(0f, 1f)
    val scale = if (isRefreshing) 1f else (0.76f + 0.24f * visibleFraction)
    // Center spinner cleanly inside the gap between topInset and shifted content
    val centeredY = ((contentShiftPx - spinnerSizePx) / 2f).coerceAtLeast(with(density) { 4.dp.toPx() })

    Canvas(
        modifier = modifier
            .graphicsLayer {
                translationY = centeredY
                scaleX = scale
                scaleY = scale
                alpha = if (isRefreshing) 1f else (visibleFraction * 1.15f).coerceIn(0f, 1f)
            }
            .size(spinnerSize),
    ) {
        val tickCount = 12
        val cx = size.width / 2f
        val cy = size.height / 2f
        val innerR = size.minDimension * 0.26f
        val outerR = size.minDimension * 0.48f
        val strokeW = size.minDimension * 0.088f
        val activeStep = floor(spinStep).toInt() % tickCount

        for (i in 0 until tickCount) {
            val angleRad = (-90.0 + i * (360.0 / tickCount)) * (PI / 180.0)
            val cosA = cos(angleRad).toFloat()
            val sinA = sin(angleRad).toFloat()

            val tickAlpha = if (isRefreshing) {
                val dist = (activeStep - i + tickCount) % tickCount
                (1f - dist / tickCount.toFloat() * 0.82f).coerceIn(0.18f, 1f)
            } else {
                val threshold = i.toFloat() / tickCount.toFloat()
                if (visibleFraction >= threshold) {
                    ((visibleFraction - threshold) * tickCount).coerceIn(0.28f, 0.92f)
                } else {
                    0f
                }
            }

            if (tickAlpha > 0f) {
                drawLine(
                    color = tickColor.copy(alpha = tickAlpha),
                    start = Offset(cx + cosA * innerR, cy + sinA * innerR),
                    end = Offset(cx + cosA * outerR, cy + sinA * outerR),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}
