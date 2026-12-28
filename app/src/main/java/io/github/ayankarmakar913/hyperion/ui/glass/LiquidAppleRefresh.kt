package io.github.ayankarmakar913.hyperion.ui.glass

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

// Classic Apple UIRefreshControl 12-tick radial spinner replacing Material 3 circular arrow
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
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        state = state,
        modifier = modifier,
        indicator = {
            AppleRefreshIndicator(
                isRefreshing = isRefreshing,
                state = state,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = topInset),
            )
        },
        content = content,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppleRefreshIndicator(
    isRefreshing: Boolean,
    state: PullToRefreshState,
    modifier: Modifier = Modifier,
) {
    val colors = LocalHyperionColors.current
    val tickColor = if (colors.isLight) Color(0xFF3C3C43) else Color(0xFFEBEBF5)
    val pullFraction = state.distanceFraction.coerceIn(0f, 1.5f)
    if (!isRefreshing && pullFraction <= 0.02f) return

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

    val visibleFraction = if (isRefreshing) 1f else pullFraction.coerceIn(0f, 1f)
    val offsetYDp = if (isRefreshing) 14.dp else (pullFraction.coerceIn(0f, 1.2f) * 32f).dp
    val scale = if (isRefreshing) 1f else (0.76f + 0.24f * visibleFraction)

    Canvas(
        modifier = modifier
            .graphicsLayer {
                translationY = offsetYDp.toPx()
                scaleX = scale
                scaleY = scale
                alpha = if (isRefreshing) 1f else (visibleFraction * 1.15f).coerceIn(0f, 1f)
            }
            .size(28.dp),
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
