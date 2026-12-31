package io.github.ayankarmakar913.hyperion.ui.design

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.ayankarmakar913.hyperion.ui.glass.LocalHyperionColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop

private const val SCROLLBAR_IDLE_MS = 1100L

/**
 * Draws an auto-hiding rounded vertical scrollbar pinned to the physical right edge
 * whenever a [ScrollState] overflows its viewport. Place before `.verticalScroll(...)`
 * (or on a sibling overlay Box) so the thumb stays in viewport coordinates.
 */
fun Modifier.hyperionVerticalScrollbar(
    scrollState: ScrollState,
    topPadding: Dp = 0.dp,
    bottomPadding: Dp = 0.dp,
    width: Dp = 3.5.dp,
    endMargin: Dp = 3.dp,
    minThumbHeight: Dp = 36.dp,
): Modifier = composed {
    val colors = LocalHyperionColors.current
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(scrollState) {
        snapshotFlow { scrollState.value to scrollState.isScrollInProgress }
            .drop(1)
            .collectLatest { (_, scrolling) ->
                if (scrollState.maxValue > 0) {
                    visible = true
                    if (!scrolling) {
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
        val thumbHeight = (trackHeight * fractionVisible).coerceIn(minThumbPx, trackHeight)
        val ratio = (scrollState.value.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
        val thumbY = topPx + (trackHeight - thumbHeight) * ratio
        val thumbX = (size.width - barWidthPx - endMarginPx).coerceAtLeast(0f)
        val r = barWidthPx / 2f

        drawRoundRect(
            color = thumbColor.copy(alpha = thumbColor.alpha * alpha),
            topLeft = Offset(thumbX, thumbY),
            size = Size(barWidthPx, thumbHeight),
            cornerRadius = CornerRadius(r, r),
        )
    }
}

/**
 * Draws an auto-hiding rounded vertical scrollbar pinned to the physical right edge
 * whenever a [LazyListState] overflows its viewport.
 */
fun Modifier.hyperionLazyScrollbar(
    listState: LazyListState,
    topPadding: Dp = 0.dp,
    bottomPadding: Dp = 0.dp,
    width: Dp = 3.5.dp,
    endMargin: Dp = 3.dp,
    minThumbHeight: Dp = 36.dp,
): Modifier = composed {
    val colors = LocalHyperionColors.current
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(listState) {
        snapshotFlow {
            Triple(
                listState.firstVisibleItemIndex,
                listState.firstVisibleItemScrollOffset,
                listState.isScrollInProgress,
            )
        }
            .drop(1)
            .collectLatest { (_, _, scrolling) ->
                val scrollable = listState.canScrollForward || listState.canScrollBackward
                if (scrollable) {
                    visible = true
                    if (!scrolling) {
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
        val thumbHeight = (trackHeight * fractionVisible).coerceIn(minThumbPx, trackHeight)
        val ratio = (estScrollPx / maxScrollPx).coerceIn(0f, 1f)
        val thumbY = topPx + (trackHeight - thumbHeight) * ratio
        val thumbX = (size.width - barWidthPx - endMarginPx).coerceAtLeast(0f)
        val r = barWidthPx / 2f

        drawRoundRect(
            color = thumbColor.copy(alpha = thumbColor.alpha * alpha),
            topLeft = Offset(thumbX, thumbY),
            size = Size(barWidthPx, thumbHeight),
            cornerRadius = CornerRadius(r, r),
        )
    }
}
