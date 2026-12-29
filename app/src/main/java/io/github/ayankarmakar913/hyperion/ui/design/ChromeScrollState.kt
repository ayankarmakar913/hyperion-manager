package io.github.ayankarmakar913.hyperion.ui.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp

/**
 * Shared scroll-linked chrome visibility state + top/bottom overscroll haptic bounce.
 * Never consumes scroll deltas so LazyColumn, verticalScroll, and pull-to-refresh work uninterrupted.
 */
@Stable
class HyperionChromeState(
    private val hideThresholdPx: Float,
    private val showThresholdPx: Float,
    private val edgeHapticThresholdPx: Float,
    private val onEdgeBounce: () -> Unit,
) {
    var barsVisible by mutableStateOf(true)
        private set

    private var accumulatedY = 0f
    private var topEdgeFired = false
    private var bottomEdgeFired = false

    fun show() {
        accumulatedY = 0f
        if (!barsVisible) barsVisible = true
    }

    val nestedScrollConnection: NestedScrollConnection = object : NestedScrollConnection {
        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource,
        ): Offset {
            if (source == NestedScrollSource.UserInput) {
                // Pull-down overscroll at the top always reveals chrome + triggers edge haptic once
                if (available.y > edgeHapticThresholdPx) {
                    show()
                    if (!topEdgeFired) {
                        topEdgeFired = true
                        onEdgeBounce()
                    }
                    return Offset.Zero
                }
                // Pulling up past the bottom edge triggers edge haptic once
                if (available.y < -edgeHapticThresholdPx) {
                    if (!bottomEdgeFired) {
                        bottomEdgeFired = true
                        onEdgeBounce()
                    }
                    return Offset.Zero
                }
            }

            // Track actual vertical scroll movement (negative = scrolling down into content)
            val dy = consumed.y
            if (dy == 0f) return Offset.Zero

            // Re-arm edge haptics as soon as content moves away from the edge
            if (dy < 0f) topEdgeFired = false
            if (dy > 0f) bottomEdgeFired = false

            if ((dy < 0f && accumulatedY > 0f) || (dy > 0f && accumulatedY < 0f)) {
                accumulatedY = 0f
            }
            accumulatedY += dy

            if (accumulatedY < -hideThresholdPx && barsVisible) {
                barsVisible = false
                accumulatedY = 0f
            } else if (accumulatedY > showThresholdPx && !barsVisible) {
                barsVisible = true
                accumulatedY = 0f
            }
            return Offset.Zero
        }

        override suspend fun onPreFling(available: Velocity): Velocity {
            topEdgeFired = false
            bottomEdgeFired = false
            return Velocity.Zero
        }
    }
}

@Composable
fun rememberHyperionChromeState(onEdgeBounce: () -> Unit = {}): HyperionChromeState {
    val density = LocalDensity.current
    val curEdgeBounce by rememberUpdatedState(onEdgeBounce)
    val hidePx = with(density) { 24.dp.toPx() }
    val showPx = with(density) { 14.dp.toPx() }
    val edgePx = with(density) { 6.dp.toPx() }
    return remember(hidePx, showPx, edgePx) {
        HyperionChromeState(hidePx, showPx, edgePx) { curEdgeBounce() }
    }
}

val LocalHyperionChromeState = compositionLocalOf<HyperionChromeState?> { null }
