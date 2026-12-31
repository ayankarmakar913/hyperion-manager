package io.github.ayankarmakar913.hyperion.ui.design

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import io.github.ayankarmakar913.hyperion.ui.glass.LocalHyperionColors
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlin.math.abs

private const val SCROLLBAR_IDLE_MS = 1100L

/** Live vertical overscroll offset in px (> 0 pulled down past top, < 0 pulled up past bottom). */
val LocalHyperionOverscrollPx = compositionLocalOf<() -> Float> { { 0f } }

/** Live parent container vertical shift in px (pull-to-refresh / overscroll translation) to keep scrollbars viewport-pinned. */
val LocalHyperionContentShiftPx = compositionLocalOf<() -> Float> { { 0f } }

/** Lightweight non-translating rubber-band overscroll state for compressing scrollbars in dialogs. */
@Composable
fun rememberScrollbarOverscroll(maxPxDp: Dp = 96.dp): Pair<() -> Float, NestedScrollConnection> {
    val overscroll = remember { mutableFloatStateOf(0f) }
    val scope = rememberCoroutineScope()
    val limitPx = with(LocalDensity.current) { maxPxDp.toPx() }
    val connection = remember(scope, limitPx) {
        var springJob: Job? = null
        var raw = 0f
        val res = 0.52f
        fun rb(r: Float): Float {
            if (limitPx <= 0f || r == 0f) return 0f
            val d = limitPx * (1f - 1f / (1f + abs(r) * res / limitPx))
            return if (r < 0f) -d else d
        }
        fun irb(o: Float): Float {
            if (limitPx <= 0f || o == 0f) return 0f
            val a = abs(o).coerceAtMost(limitPx * 0.995f)
            val r = limitPx * (a / (limitPx - a)) / res
            return if (o < 0f) -r else r
        }
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                val cur = overscroll.floatValue
                if (cur == 0f || available.y == 0f) return Offset.Zero
                if (!((cur > 0f && available.y < 0f) || (cur < 0f && available.y > 0f))) return Offset.Zero
                springJob?.cancel()
                if (raw == 0f) raw = irb(cur)
                raw = if (cur > 0f) (raw + available.y).coerceAtLeast(0f) else (raw + available.y).coerceAtMost(0f)
                overscroll.floatValue = rb(raw)
                if (overscroll.floatValue == 0f) raw = 0f
                return Offset(0f, available.y)
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput || available.y == 0f) return Offset.Zero
                springJob?.cancel()
                if (raw == 0f && overscroll.floatValue != 0f) raw = irb(overscroll.floatValue)
                raw += available.y
                overscroll.floatValue = rb(raw)
                return Offset(0f, available.y)
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                raw = 0f
                val start = overscroll.floatValue
                if (start != 0f) {
                    springJob?.cancel()
                    springJob = scope.launch {
                        Animatable(start).animateTo(0f, spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)) {
                            overscroll.floatValue = value
                        }
                    }
                }
                return Velocity.Zero
            }
        }
    }
    return remember(connection) { { overscroll.floatValue } to connection }
}

/**
 * Draws an auto-hiding rounded vertical scrollbar pinned to the physical right edge
 * whenever a [ScrollState] overflows its viewport, compressing smoothly at top/bottom overscroll.
 */
fun Modifier.hyperionVerticalScrollbar(
    scrollState: ScrollState,
    topPadding: Dp = 0.dp,
    bottomPadding: Dp = 0.dp,
    width: Dp = 3.5.dp,
    endMargin: Dp = 3.dp,
    minThumbHeight: Dp = 36.dp,
    overscrollProvider: (() -> Float)? = null,
): Modifier = composed {
    val colors = LocalHyperionColors.current
    val resolvedOverscroll = overscrollProvider ?: LocalHyperionOverscrollPx.current
    val cancelShiftProvider = LocalHyperionContentShiftPx.current
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(scrollState, resolvedOverscroll) {
        snapshotFlow {
            Triple(scrollState.value, scrollState.isScrollInProgress, resolvedOverscroll())
        }
            .drop(1)
            .collectLatest { (_, scrolling, over) ->
                if (scrollState.maxValue > 0) {
                    visible = true
                    if (!scrolling && abs(over) < 1f) {
                        delay(SCROLLBAR_IDLE_MS)
                        visible = false
                    }
                } else {
                    visible = false
                }
            }
    }

    val alpha by animateFloatAsState(
        targetValue = if (visible && scrollState.maxValue > 0) 1f else 0f,
        animationSpec = tween(durationMillis = if (visible) 140 else 380),
        label = "v_scrollbar_alpha",
    )

    val thumbColor = if (colors.isLight) Color.Black.copy(alpha = 0.36f) else Color.White.copy(alpha = 0.44f)

    drawWithContent {
        drawContent()
        val maxVal = scrollState.maxValue
        if (maxVal <= 0 || alpha <= 0.01f) return@drawWithContent
        val barWidthPx = width.toPx()
        val endMarginPx = endMargin.toPx()
        val topPx = topPadding.toPx()
        val bottomPx = bottomPadding.toPx()
        val trackHeight = (size.height - topPx - bottomPx).coerceAtLeast(0f)
        if (trackHeight <= 4f) return@drawWithContent

        val viewportPx = size.height.coerceAtLeast(1f)
        val totalPx = viewportPx + maxVal.toFloat()
        val fractionVisible = (viewportPx / totalPx).coerceIn(0f, 1f)
        val minThumbPx = minThumbHeight.toPx().coerceAtMost(trackHeight)
        val baseThumbHeight = (trackHeight * fractionVisible).coerceIn(minThumbPx, trackHeight)
        val ratio = (scrollState.value.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
        val overscroll = resolvedOverscroll()
        val stretchPx = abs(overscroll)
        // Light physical compression as if rubber-band stretch added extra viewport/content space
        val compressRatio = (trackHeight / (trackHeight + stretchPx * 1.4f)).coerceIn(0.68f, 1f)

        val thumbHeight: Float
        val thumbY: Float
        when {
            overscroll > 0.5f && scrollState.value <= 2 -> {
                thumbHeight = (baseThumbHeight * compressRatio).coerceAtLeast(minThumbPx * 0.65f)
                thumbY = topPx
            }
            overscroll < -0.5f && scrollState.value >= maxVal - 2 -> {
                thumbHeight = (baseThumbHeight * compressRatio).coerceAtLeast(minThumbPx * 0.65f)
                thumbY = topPx + trackHeight - thumbHeight
            }
            else -> {
                thumbHeight = baseThumbHeight
                thumbY = topPx + (trackHeight - baseThumbHeight) * ratio
            }
        }
        val cancelShiftY = if (overscrollProvider != null) 0f else -cancelShiftProvider()
        val thumbX = size.width - barWidthPx - endMarginPx
        val r = barWidthPx / 2f

        drawRoundRect(
            color = thumbColor.copy(alpha = thumbColor.alpha * alpha),
            topLeft = Offset(thumbX, thumbY + cancelShiftY),
            size = Size(barWidthPx, thumbHeight),
            cornerRadius = CornerRadius(r, r),
        )
    }
}

/**
 * Draws an auto-hiding rounded vertical scrollbar pinned to the physical right edge
 * whenever a [LazyListState] overflows its viewport, compressing smoothly at top/bottom overscroll.
 */
fun Modifier.hyperionLazyScrollbar(
    listState: LazyListState,
    topPadding: Dp = 0.dp,
    bottomPadding: Dp = 0.dp,
    width: Dp = 3.5.dp,
    endMargin: Dp = 3.dp,
    minThumbHeight: Dp = 36.dp,
    overscrollProvider: (() -> Float)? = null,
): Modifier = composed {
    val colors = LocalHyperionColors.current
    val resolvedOverscroll = overscrollProvider ?: LocalHyperionOverscrollPx.current
    val cancelShiftProvider = LocalHyperionContentShiftPx.current
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(listState, resolvedOverscroll) {
        snapshotFlow {
            val over = resolvedOverscroll()
            listState.firstVisibleItemIndex to (listState.firstVisibleItemScrollOffset to (listState.isScrollInProgress to over))
        }
            .drop(1)
            .collectLatest { (_, rest) ->
                val (_, statePair) = rest
                val (scrolling, over) = statePair
                val scrollable = listState.canScrollForward || listState.canScrollBackward
                if (scrollable) {
                    visible = true
                    if (!scrolling && abs(over) < 1f) {
                        delay(SCROLLBAR_IDLE_MS)
                        visible = false
                    }
                } else {
                    visible = false
                }
            }
    }

    val scrollable = listState.canScrollForward || listState.canScrollBackward
    val alpha by animateFloatAsState(
        targetValue = if (visible && scrollable) 1f else 0f,
        animationSpec = tween(durationMillis = if (visible) 140 else 380),
        label = "lazy_scrollbar_alpha",
    )

    val thumbColor = if (colors.isLight) Color.Black.copy(alpha = 0.36f) else Color.White.copy(alpha = 0.44f)

    drawWithContent {
        drawContent()
        if (!scrollable || alpha <= 0.01f) return@drawWithContent
        val info = listState.layoutInfo
        val totalItems = info.totalItemsCount
        val visibleItems = info.visibleItemsInfo
        if (totalItems <= 0 || visibleItems.isEmpty()) return@drawWithContent

        val barWidthPx = width.toPx()
        val endMarginPx = endMargin.toPx()
        val topPx = topPadding.toPx()
        val bottomPx = bottomPadding.toPx()
        val trackHeight = (size.height - topPx - bottomPx).coerceAtLeast(0f)
        if (trackHeight <= 4f) return@drawWithContent

        val avgItemPx = visibleItems.sumOf { it.size }.toFloat() / visibleItems.size.coerceAtLeast(1)
        val viewportPx = (info.viewportEndOffset - info.viewportStartOffset).toFloat().coerceAtLeast(1f)
        val estTotalPx = (avgItemPx * totalItems).coerceAtLeast(viewportPx)
        val maxScrollPx = (estTotalPx - viewportPx).coerceAtLeast(1f)
        val estScrollPx = (listState.firstVisibleItemIndex * avgItemPx + listState.firstVisibleItemScrollOffset)
            .coerceIn(0f, maxScrollPx)
        val fractionVisible = (viewportPx / estTotalPx).coerceIn(0f, 1f)
        val minThumbPx = minThumbHeight.toPx().coerceAtMost(trackHeight)
        val baseThumbHeight = (trackHeight * fractionVisible).coerceIn(minThumbPx, trackHeight)
        val ratio = (estScrollPx / maxScrollPx).coerceIn(0f, 1f)
        val overscroll = resolvedOverscroll()
        val stretchPx = abs(overscroll)
        // Light physical compression as if rubber-band stretch added extra viewport/content space
        val compressRatio = (trackHeight / (trackHeight + stretchPx * 1.4f)).coerceIn(0.68f, 1f)

        val thumbHeight: Float
        val thumbY: Float
        when {
            overscroll > 0.5f && !listState.canScrollBackward -> {
                thumbHeight = (baseThumbHeight * compressRatio).coerceAtLeast(minThumbPx * 0.65f)
                thumbY = topPx
            }
            overscroll < -0.5f && !listState.canScrollForward -> {
                thumbHeight = (baseThumbHeight * compressRatio).coerceAtLeast(minThumbPx * 0.65f)
                thumbY = topPx + trackHeight - thumbHeight
            }
            else -> {
                thumbHeight = baseThumbHeight
                thumbY = topPx + (trackHeight - baseThumbHeight) * ratio
            }
        }
        val cancelShiftY = if (overscrollProvider != null) 0f else -cancelShiftProvider()
        val thumbX = size.width - barWidthPx - endMarginPx
        val r = barWidthPx / 2f

        drawRoundRect(
            color = thumbColor.copy(alpha = thumbColor.alpha * alpha),
            topLeft = Offset(thumbX, thumbY + cancelShiftY),
            size = Size(barWidthPx, thumbHeight),
            cornerRadius = CornerRadius(r, r),
        )
    }
}
