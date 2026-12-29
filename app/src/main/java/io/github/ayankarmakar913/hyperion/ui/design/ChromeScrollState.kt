package io.github.ayankarmakar913.hyperion.ui.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

/**
 * Shared scroll-linked chrome visibility state for auto-hiding floating top & bottom bars.
 * Never consumes scroll deltas so LazyColumn, verticalScroll, and pull-to-refresh work uninterrupted.
 */
@Stable
class HyperionChromeState(
    private val hideThresholdPx: Float,
    private val showThresholdPx: Float,
) {
    var barsVisible by mutableStateOf(true)
        private set

    private var accumulatedY = 0f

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
            // Pull-down overscroll at the top always reveals chrome immediately
            if (source == NestedScrollSource.UserInput && available.y > 4f) {
                show()
                return Offset.Zero
            }

            // Track actual vertical scroll movement (negative = scrolling down into content)
            val dy = consumed.y
            if (dy == 0f) return Offset.Zero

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
    }
}

@Composable
fun rememberHyperionChromeState(): HyperionChromeState {
    val density = LocalDensity.current
    val hidePx = with(density) { 24.dp.toPx() }
    val showPx = with(density) { 14.dp.toPx() }
    return remember(hidePx, showPx) { HyperionChromeState(hidePx, showPx) }
}

val LocalHyperionChromeState = compositionLocalOf<HyperionChromeState?> { null }
