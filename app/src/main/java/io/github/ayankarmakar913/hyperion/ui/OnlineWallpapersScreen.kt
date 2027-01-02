package io.github.ayankarmakar913.hyperion.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import io.github.ayankarmakar913.hyperion.data.AppPreferences
import io.github.ayankarmakar913.hyperion.data.OnlineWallpaperCategory
import io.github.ayankarmakar913.hyperion.data.OnlineWallpaperDownloadController
import io.github.ayankarmakar913.hyperion.data.OnlineWallpaperItem
import io.github.ayankarmakar913.hyperion.data.OnlineWallpaperRepository
import io.github.ayankarmakar913.hyperion.data.WallpaperRepository
import io.github.ayankarmakar913.hyperion.ui.design.HyperionCard
import io.github.ayankarmakar913.hyperion.ui.design.HyperionIconButton
import io.github.ayankarmakar913.hyperion.ui.design.HyperionPullToRefresh
import io.github.ayankarmakar913.hyperion.ui.design.hyperionLazyScrollbar
import io.github.ayankarmakar913.hyperion.ui.design.HyperionSectionTitle
import io.github.ayankarmakar913.hyperion.ui.design.HyperionSpinner
import io.github.ayankarmakar913.hyperion.ui.glass.LocalHapticsEnabled
import io.github.ayankarmakar913.hyperion.ui.glass.LocalHyperionColors
import io.github.ayankarmakar913.hyperion.ui.glass.LocalTouchSoundsEnabled
import io.github.ayankarmakar913.hyperion.ui.glass.performClickHaptic
import io.github.ayankarmakar913.hyperion.ui.glass.performEdgeHaptic
import io.github.ayankarmakar913.hyperion.ui.glass.performLightToggleHaptic
import io.github.ayankarmakar913.hyperion.ui.glass.playClickSound
import io.github.ayankarmakar913.hyperion.ui.theme.LocalAmoledEnabled
import io.github.ayankarmakar913.hyperion.ui.theme.LocalAppSettings
import io.github.ayankarmakar913.hyperion.ui.theme.LocalFrostedGlassEnabled
import io.github.ayankarmakar913.hyperion.ui.theme.LocalLiquidGlassEnabled
import io.github.ayankarmakar913.hyperion.ui.theme.contrastOn
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

private const val ONLINE_WP_PAGE_SIZE = 30

@Composable
fun OnlineWallpapersScreen(
    categories: List<OnlineWallpaperCategory>,
    selectedCategoryIndex: Int,
    items: List<OnlineWallpaperItem>,
    loadingCategories: Boolean,
    loadingItems: Boolean,
    error: String?,
    topClearance: Dp = 84.dp,
    onRefresh: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val touchSoundsEnabled = LocalTouchSoundsEnabled.current
    val colors = LocalHyperionColors.current
    val settings = LocalAppSettings.current

    // App-scoped downloads continue & auto-apply even after navigating back
    val downloadProgress by OnlineWallpaperDownloadController.progress.collectAsState()
    val downloadError by OnlineWallpaperDownloadController.lastError.collectAsState()

    val activeCat = categories.getOrNull(selectedCategoryIndex.coerceIn(0, (categories.size - 1).coerceAtLeast(0)))
    val switchingCategory = loadingItems &&
        activeCat != null &&
        items.isNotEmpty() &&
        !items.first().category.equals(activeCat.id, ignoreCase = true)
    val showPlaceholders = (loadingCategories && categories.isEmpty()) ||
        (loadingItems && items.isEmpty()) ||
        switchingCategory

    // Progressive batching + LazyColumn virtualization keeps large catalogs (e.g. Mobile) smooth
    val listState = rememberLazyListState()
    var visibleCount by remember(activeCat?.id) { mutableIntStateOf(ONLINE_WP_PAGE_SIZE) }
    val displayedItems = remember(items, visibleCount) { items.take(visibleCount) }
    val rows = remember(displayedItems) { displayedItems.chunked(2) }
    val hasMore = !showPlaceholders && visibleCount < items.size

    LaunchedEffect(activeCat?.id) {
        listState.scrollToItem(0)
    }

    val shouldLoadMore by remember(items.size, visibleCount, showPlaceholders) {
        derivedStateOf {
            if (showPlaceholders || visibleCount >= items.size) return@derivedStateOf false
            val info = listState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            info.totalItemsCount > 0 && lastVisible >= info.totalItemsCount - 4
        }
    }
    LaunchedEffect(shouldLoadMore, visibleCount, items.size) {
        if (shouldLoadMore) {
            visibleCount = (visibleCount + ONLINE_WP_PAGE_SIZE).coerceAtMost(items.size)
        }
    }

    // Single shared draw-phase shimmer animation that stops completely once visible tiles finish loading
    var activePlaceholderCount by remember { mutableIntStateOf(0) }
    val shimmerShift: State<Float>? = if (showPlaceholders || activePlaceholderCount > 0) {
        val transition = rememberInfiniteTransition(label = "online_wp_shimmer")
        transition.animateFloat(
            initialValue = -1f,
            targetValue = 2f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1250, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "online_wp_shimmer_shift",
        )
    } else {
        null
    }

    HyperionPullToRefresh(
        isRefreshing = loadingCategories || loadingItems,
        onRefresh = onRefresh,
        topInset = topClearance,
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .hyperionLazyScrollbar(listState, topPadding = topClearance + 2.dp, bottomPadding = 108.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = topClearance + 4.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "header") {
                HyperionSectionTitle(
                    title = activeCat?.label ?: "Online Wallpapers",
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (!downloadError.isNullOrBlank()) {
                item(key = "dl_error") {
                    HyperionCard {
                        BasicText(
                            text = downloadError.orEmpty(),
                            style = TextStyle(colors.red, 12.5.sp),
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                        )
                    }
                }
            }

            when {
                showPlaceholders -> {
                    item(key = "placeholders") {
                        OnlineWallpaperPlaceholderGrid(count = 6, shimmerShift = shimmerShift)
                    }
                }
                error != null && items.isEmpty() -> {
                    item(key = "error") {
                        HyperionCard {
                            BasicText(
                                text = error,
                                style = TextStyle(colors.red, 13.sp),
                                modifier = Modifier.padding(20.dp),
                            )
                        }
                    }
                }
                items.isEmpty() -> {
                    item(key = "empty") {
                        HyperionCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                BasicText(
                                    text = "No wallpapers yet",
                                    style = TextStyle(colors.content, 14.5.sp, FontWeight.SemiBold),
                                )
                                BasicText(
                                    text = "Upload .jpg, .jpeg, .png, or .webp images to wallpapers/${activeCat?.id.orEmpty()}/ on GitHub and pull to refresh.",
                                    style = TextStyle(colors.contentSecondary, 12.5.sp, lineHeight = 18.sp),
                                )
                            }
                        }
                    }
                }
                else -> {
                    itemsIndexed(
                        items = rows,
                        key = { idx, rowItems ->
                            val first = rowItems.first()
                            "r_${first.category}_${first.sha.take(12).ifBlank { first.name }}_$idx"
                        },
                    ) { _, rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            rowItems.forEach { item ->
                                val localName = OnlineWallpaperRepository.onlineLocalFileName(item)
                                val progress = downloadProgress[localName]
                                val downloading = progress != null
                                val isDownloaded = localName in settings.wallpapers
                                val isApplied = settings.wallpaperEnabled && settings.activeWallpaperFile == localName
                                OnlineWallpaperGridTile(
                                    item = item,
                                    downloadProgress = progress,
                                    downloaded = isDownloaded,
                                    saved = isApplied,
                                    shimmerShift = shimmerShift,
                                    onPlaceholderActiveChange = { active ->
                                        activePlaceholderCount = if (active) {
                                            activePlaceholderCount + 1
                                        } else {
                                            (activePlaceholderCount - 1).coerceAtLeast(0)
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        if (downloading) return@OnlineWallpaperGridTile
                                        performClickHaptic(view, hapticsEnabled)
                                        playClickSound(view, touchSoundsEnabled)
                                        OnlineWallpaperDownloadController.clearError()
                                        val existingIdx = AppPreferences.settings.value.wallpapers.indexOf(localName)
                                        if (existingIdx >= 0) {
                                            // Tap downloaded wallpaper to apply (must tap top-right trash to delete)
                                            AppPreferences.selectWallpaper(existingIdx)
                                            return@OnlineWallpaperGridTile
                                        }
                                        OnlineWallpaperDownloadController.startDownloadAndApply(context, item)
                                    },
                                    onDelete = {
                                        if (downloading) return@OnlineWallpaperGridTile
                                        performClickHaptic(view, hapticsEnabled)
                                        playClickSound(view, touchSoundsEnabled)
                                        AppPreferences.removeWallpaper(localName)
                                        WallpaperRepository.deleteWallpaper(context, localName)
                                    },
                                )
                            }
                            if (rowItems.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }

                    if (hasMore) {
                        item(key = "load_more") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(colors.fieldSurface, CircleShape)
                                        .border(0.75.dp, colors.cardBorder, CircleShape)
                                        .clickable {
                                            performClickHaptic(view, hapticsEnabled)
                                            playClickSound(view, touchSoundsEnabled)
                                            visibleCount = (visibleCount + ONLINE_WP_PAGE_SIZE).coerceAtMost(items.size)
                                        }
                                        .padding(horizontal = 16.dp, vertical = 9.dp),
                                ) {
                                    BasicText(
                                        text = "Showing ${displayedItems.size} of ${items.size} • Load more",
                                        style = TextStyle(colors.contentSecondary, 12.sp, FontWeight.Medium),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun Modifier.wallpaperShimmer(
    shimmerShift: State<Float>?,
    baseColor: Color,
    edgeSheenColor: Color,
    peakSheenColor: Color,
): Modifier = drawBehind {
    val shift = shimmerShift?.value
    if (shift == null) {
        drawRect(baseColor)
    } else {
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(baseColor, edgeSheenColor, peakSheenColor, edgeSheenColor, baseColor),
                start = Offset(shift * 620f, 0f),
                end = Offset(shift * 620f + 440f, 560f),
            ),
        )
    }
}

@Composable
private fun rememberWallpaperShimmerPalette(): Triple<Color, Color, Color> {
    val colors = LocalHyperionColors.current
    return if (colors.isLight) {
        Triple(
            colors.fieldSurface,
            Color.White.copy(alpha = 0.26f),
            Color.White.copy(alpha = 0.62f),
        )
    } else {
        // Explicit elevated dark base & brighter specular sheen so shimmer pops in Dark & AMOLED modes
        Triple(
            Color(0xFF1F1F26),
            Color.White.copy(alpha = 0.14f),
            Color.White.copy(alpha = 0.30f),
        )
    }
}

@Composable
private fun OnlineWallpaperPlaceholderGrid(
    count: Int = 6,
    shimmerShift: State<Float>?,
) {
    val colors = LocalHyperionColors.current
    val shape = RoundedCornerShape(18.dp)
    val (baseColor, edgeSheenColor, peakSheenColor) = rememberWallpaperShimmerPalette()

    val totalRows = (count + 1) / 2
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        repeat(totalRows) { rowIdx ->
            val tilesInRow = if (rowIdx == totalRows - 1 && count % 2 == 1) 1 else 2
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                repeat(tilesInRow) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(0.64f)
                            .clip(shape)
                            .wallpaperShimmer(shimmerShift, baseColor, edgeSheenColor, peakSheenColor)
                            .border(0.75.dp, colors.cardBorder, shape),
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(
                                    if (colors.isLight) {
                                        Color.Black.copy(alpha = 0.08f)
                                    } else {
                                        Color.White.copy(alpha = 0.10f)
                                    },
                                    CircleShape,
                                ),
                        )
                    }
                }
                if (tilesInRow == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun OnlineWallpaperGridTile(
    item: OnlineWallpaperItem,
    downloadProgress: Float?,
    downloaded: Boolean,
    saved: Boolean,
    shimmerShift: State<Float>?,
    onPlaceholderActiveChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val context = LocalContext.current
    val colors = LocalHyperionColors.current
    val shape = RoundedCornerShape(18.dp)
    val downloading = downloadProgress != null
    val thumbKey = "${item.category}/${item.name}:${item.sha}"
    val cachedInitial = remember(thumbKey) { OnlineWallpaperRepository.peekThumbnail(item) }

    val thumb by produceState<ImageBitmap?>(initialValue = cachedInitial, key1 = thumbKey) {
        if (value == null) {
            value = OnlineWallpaperRepository.loadRemoteThumbnail(context, item)
        }
    }

    Box(
        modifier = modifier
            .aspectRatio(0.64f)
            .clip(shape)
            .background(colors.fieldSurface, shape)
            .border(
                width = if (saved) 2.5.dp else 0.75.dp,
                color = if (saved) colors.accent else colors.cardBorder,
                shape = shape,
            )
            .clickable(enabled = !downloading, onClick = onClick),
    ) {
        val img = thumb
        if (img != null) {
            Image(
                bitmap = img,
                contentDescription = item.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            DisposableEffect(Unit) {
                onPlaceholderActiveChange(true)
                onDispose { onPlaceholderActiveChange(false) }
            }
            val (baseColor, edgeSheenColor, peakSheenColor) = rememberWallpaperShimmerPalette()
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .wallpaperShimmer(shimmerShift, baseColor, edgeSheenColor, peakSheenColor),
            )
        }

        // Top-right action badge: circular progress bar while downloading, red trash when downloaded, cloud otherwise
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
                .size(30.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.62f), CircleShape)
                .then(
                    if (!downloading && downloaded) {
                        Modifier.clickable(role = Role.Button, onClick = onDelete)
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center,
        ) {
            when {
                downloading -> {
                    val prog = downloadProgress ?: 0f
                    if (prog < 0f) {
                        val inf = rememberInfiniteTransition(label = "tile_dl_spin")
                        val spin by inf.animateFloat(
                            initialValue = 0f,
                            targetValue = 360f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(780, easing = LinearEasing),
                                repeatMode = RepeatMode.Restart,
                            ),
                            label = "tile_dl_angle",
                        )
                        Canvas(modifier = Modifier.size(18.dp)) {
                            val sw = 2.2.dp.toPx()
                            val r = (size.minDimension - sw) / 2f
                            drawCircle(
                                color = Color.White.copy(alpha = 0.28f),
                                radius = r,
                                style = Stroke(width = sw, cap = StrokeCap.Round),
                            )
                            drawArc(
                                color = Color.White,
                                startAngle = spin - 90f,
                                sweepAngle = 110f,
                                useCenter = false,
                                topLeft = Offset(sw / 2f, sw / 2f),
                                size = Size(r * 2f, r * 2f),
                                style = Stroke(width = sw, cap = StrokeCap.Round),
                            )
                        }
                    } else {
                        val animProg by animateFloatAsState(
                            targetValue = prog.coerceIn(0f, 1f),
                            animationSpec = tween(120, easing = LinearEasing),
                            label = "tile_dl_prog",
                        )
                        Canvas(modifier = Modifier.size(18.dp)) {
                            val sw = 2.2.dp.toPx()
                            val r = (size.minDimension - sw) / 2f
                            drawCircle(
                                color = Color.White.copy(alpha = 0.28f),
                                radius = r,
                                style = Stroke(width = sw, cap = StrokeCap.Round),
                            )
                            drawArc(
                                color = colors.accent,
                                startAngle = -90f,
                                sweepAngle = 360f * animProg.coerceAtLeast(0.06f),
                                useCenter = false,
                                topLeft = Offset(sw / 2f, sw / 2f),
                                size = Size(r * 2f, r * 2f),
                                style = Stroke(width = sw, cap = StrokeCap.Round),
                            )
                        }
                    }
                }
                downloaded -> Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = "Delete downloaded wallpaper",
                    tint = colors.red,
                    modifier = Modifier.size(16.dp),
                )
                else -> Icon(
                    imageVector = Icons.Rounded.CloudDownload,
                    contentDescription = "Download wallpaper",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

/**
 * Floating draggable category bottom bar for Online Wallpapers.
 * Matches Liquid Glass bar + resting frosted pill (no static bending) and Miuix pill bar,
 * and supports horizontal scrolling + drag scrubbing across any number of GitHub folders.
 */
@Composable
fun OnlineCategoryBottomBar(
    categories: List<OnlineWallpaperCategory>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    enabled: Boolean,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
) {
    if (categories.isEmpty()) return
    val colors = LocalHyperionColors.current
    val glassEnabled = LocalLiquidGlassEnabled.current
    val frosted = LocalFrostedGlassEnabled.current
    val amoled = LocalAmoledEnabled.current
    val settings = LocalAppSettings.current
    val view = LocalView.current
    val density = LocalDensity.current
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val hapticsEnabled = LocalHapticsEnabled.current
    val soundEnabled = LocalTouchSoundsEnabled.current
    val scope = rememberCoroutineScope()

    val count = categories.size
    val safeIndex = selectedIndex.coerceIn(0, count - 1)
    val slotWidthDp = 88.dp
    val padDp = 4.dp
    val slotWidthPx = with(density) { slotWidthDp.toPx() }.coerceAtLeast(1f)
    val padPx = with(density) { padDp.toPx() }
    val hitSlopPx = with(density) { 10.dp.toPx() }
    val edgePadPx = with(density) { 12.dp.toPx() }
    val maxOverscrollPx = with(density) { 28.dp.toPx() }
    val maxPanelPullPx = with(density) { 6.dp.toPx() }

    // Single source of truth for bar position + overscroll keeps labels, catsBackdrop, and pill locked together
    val pos = remember(count) { Animatable(safeIndex.toFloat()) }
    val scrollX = remember(count) { Animatable(0f) }
    val overscrollX = remember { Animatable(0f) }
    val tapJumpAnim = remember { Animatable(0f) }
    var dragging by remember { mutableStateOf(false) }
    var dragPos by remember(count) { mutableFloatStateOf(safeIndex.toFloat()) }
    var lastDragTickIdx by remember(count) { mutableIntStateOf(safeIndex) }
    var lastDispatchedIdx by remember(count) { mutableIntStateOf(safeIndex) }
    var edgePullPx by remember { mutableFloatStateOf(0f) }
    var barWidthPx by remember { mutableFloatStateOf(0f) }
    var jumpJob by remember { mutableStateOf<Job?>(null) }
    var flingJob by remember { mutableStateOf<Job?>(null) }

    val viewportWidthPx = (barWidthPx - padPx * 2f).coerceAtLeast(0f)
    val maxScrollPx = (slotWidthPx * count - viewportWidthPx).coerceAtLeast(0f)
    val maxPillX = (viewportWidthPx - slotWidthPx).coerceAtLeast(0f)
    val visualScrollX = scrollX.value - overscrollX.value

    val pressAnim by animateFloatAsState(
        targetValue = if (dragging) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "online_cat_press_progress",
    )
    // Shared lens progress drives BOTH drag refraction AND tap jump (frosted -> liquid glass -> frosted)
    val lensProgress = max(pressAnim, tapJumpAnim.value)
    val panelOffset by animateFloatAsState(
        targetValue = if (dragging) edgePullPx else 0f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMedium),
        label = "online_cat_panel_offset",
    )

    val curEnabled by rememberUpdatedState(enabled)
    val curSafeIndex by rememberUpdatedState(safeIndex)
    val curOnSelect by rememberUpdatedState(onSelect)
    val curHaptics by rememberUpdatedState(hapticsEnabled)
    val curSound by rememberUpdatedState(soundEnabled)
    val curViewportPx by rememberUpdatedState(viewportWidthPx)
    val curMaxScrollPx by rememberUpdatedState(maxScrollPx)

    fun startJumpTo(targetIdx: Int, dispatchSelect: Boolean) {
        val clamped = targetIdx.coerceIn(0, count - 1)
        val vp = curViewportPx
        val maxSc = curMaxScrollPx
        val targetScroll = if (vp > 1f) {
            ((clamped + 0.5f) * slotWidthPx - vp / 2f).coerceIn(0f, maxSc)
        } else {
            0f
        }
        jumpJob?.cancel()
        jumpJob = scope.launch {
            coroutineScope {
                val liftJob = launch {
                    tapJumpAnim.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
                    )
                }
                val movePos = launch {
                    pos.animateTo(
                        targetValue = clamped.toFloat(),
                        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
                    )
                }
                val moveScroll = launch {
                    scrollX.animateTo(
                        targetValue = targetScroll,
                        animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
                    )
                }
                launch { overscrollX.animateTo(0f, spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMedium)) }
                movePos.join()
                moveScroll.join()
                liftJob.join()
            }
            tapJumpAnim.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow),
            )
        }
        if (dispatchSelect && clamped != curSafeIndex) {
            lastDispatchedIdx = clamped
            performLightToggleHaptic(view, true, curHaptics)
            playClickSound(view, curSound)
            curOnSelect(clamped)
        }
    }

    LaunchedEffect(safeIndex, maxScrollPx) {
        if (!dragging) {
            dragPos = safeIndex.toFloat()
            if (safeIndex != lastDispatchedIdx) {
                lastDispatchedIdx = safeIndex
                startJumpTo(safeIndex, dispatchSelect = false)
            } else if (scrollX.value > maxScrollPx) {
                scrollX.snapTo(maxScrollPx)
            }
        }
    }

    val activeVisualIndex = if (dragging) pos.value.roundToInt().coerceIn(0, count - 1) else safeIndex
    val pillScale by animateFloatAsState(
        targetValue = 1f + 0.09f * lensProgress,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "online_cat_pill_scale",
    )

    val barPillBg = when {
        amoled -> Color(0xFF000000)
        colors.isLight -> Color(0xFFFFFFFF)
        else -> Color(0xFF1E1E22)
    }
    val catsBackdrop = rememberLayerBackdrop()
    val effectiveBarBlurDp = if (frosted) settings.frostedBlurDp else settings.glassBlurDp
    val barLensH = settings.glassLensHeightDp
    val barLensAmt = settings.glassLensAmountDp * 0.75f
    val pillLensH = settings.glassLensHeightDp
    val pillLensAmt = settings.glassLensAmountDp * 0.75f
    val glassBrightness = if (frosted) settings.frostedBrightness else settings.glassBrightness
    val glassSaturation = if (frosted) settings.frostedSaturation else settings.glassSaturation
    val glassDepth = settings.glassDepthEffect
    val glassChromatic = settings.glassChromaticAberration
    val pillColor = if (glassEnabled) {
        if (colors.isLight) Color.Black.copy(alpha = 0.13f) else Color.White.copy(alpha = 0.30f)
    } else {
        colors.activeTab
    }

    // Single outer container handles all touch gestures in bar coordinates so scrolling,
    // overscroll stretch, pill drag, and tap-jumps stay 100% locked together.
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .onSizeChanged { barWidthPx = it.width.toFloat() }
            .pointerInput(count, slotWidthPx, isLtr, hitSlopPx, padPx, edgePadPx, maxOverscrollPx) {
                awaitEachGesture {
                    if (!curEnabled) return@awaitEachGesture
                    val down = awaitFirstDown(requireUnconsumed = false)
                    flingJob?.cancel()
                    val curBarW = size.width.toFloat()
                    val vp = (curBarW - padPx * 2f).coerceAtLeast(1f)
                    val maxSc = (slotWidthPx * count - vp).coerceAtLeast(0f)
                    val xTrack = (if (isLtr) down.position.x else curBarW - down.position.x) - padPx
                    val curVisualScroll = scrollX.value - overscrollX.value
                    val pillLeftTrack = pos.value * slotWidthPx - curVisualScroll
                    val pillVisible = pillLeftTrack + slotWidthPx > 0f && pillLeftTrack < vp
                    val grabbedPill = pillVisible &&
                        xTrack in (pillLeftTrack - hitSlopPx)..(pillLeftTrack + slotWidthPx + hitSlopPx)

                    val slop = awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ ->
                        change.consume()
                    }
                    if (slop == null) {
                        // Clean tap — trigger jump animation (frosted -> liquid glass -> move -> frosted)
                        if (xTrack in 0f..vp) {
                            val tappedIdx = ((xTrack + curVisualScroll) / slotWidthPx).toInt().coerceIn(0, count - 1)
                            if (tappedIdx != curSafeIndex) {
                                startJumpTo(tappedIdx, dispatchSelect = true)
                            }
                        }
                        return@awaitEachGesture
                    }

                    jumpJob?.cancel()
                    if (grabbedPill) {
                        dragging = true
                        dragPos = pos.value
                        lastDragTickIdx = pos.value.roundToInt().coerceIn(0, count - 1)
                        var curScrollTarget = scrollX.value
                        var fingerTrackX = xTrack
                        val autoEdgeZonePx = with(density) { 46.dp.toPx() }
                        val maxAutoSpeedPxPerSec = with(density) { 190.dp.toPx() }
                        scope.launch {
                            tapJumpAnim.snapTo(0f)
                            overscrollX.snapTo(0f)
                        }

                        // Continuously auto-scroll catalog tabs while holding dragged pill near either edge
                        val autoScrollJob = scope.launch {
                            var lastFrameNanos = 0L
                            while (true) {
                                withFrameNanos { frameNanos ->
                                    if (lastFrameNanos == 0L) {
                                        lastFrameNanos = frameNanos
                                        return@withFrameNanos
                                    }
                                    val dt = ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                                    lastFrameNanos = frameNanos
                                    if (maxSc <= 0f) return@withFrameNanos

                                    var nextScroll = curScrollTarget
                                    when {
                                        fingerTrackX > vp - autoEdgeZonePx && curScrollTarget < maxSc -> {
                                            val depth = ((fingerTrackX - (vp - autoEdgeZonePx)) / autoEdgeZonePx)
                                                .coerceIn(0.12f, 1.0f)
                                            nextScroll = (curScrollTarget + maxAutoSpeedPxPerSec * depth * dt)
                                                .coerceIn(0f, maxSc)
                                        }
                                        fingerTrackX < autoEdgeZonePx && curScrollTarget > 0f -> {
                                            val depth = ((autoEdgeZonePx - fingerTrackX) / autoEdgeZonePx)
                                                .coerceIn(0.12f, 1.0f)
                                            nextScroll = (curScrollTarget - maxAutoSpeedPxPerSec * depth * dt)
                                                .coerceIn(0f, maxSc)
                                        }
                                    }

                                    if (nextScroll != curScrollTarget) {
                                        curScrollTarget = nextScroll
                                        val snapScroll = curScrollTarget
                                        val nextPos = ((fingerTrackX + snapScroll - slotWidthPx * 0.5f) / slotWidthPx)
                                            .coerceIn(0f, (count - 1).toFloat())
                                        dragPos = nextPos
                                        val hovered = nextPos.roundToInt().coerceIn(0, count - 1)
                                        if (hovered != lastDragTickIdx) {
                                            lastDragTickIdx = hovered
                                            performLightToggleHaptic(view, true, curHaptics)
                                        }
                                        scope.launch {
                                            scrollX.snapTo(snapScroll)
                                            pos.snapTo(nextPos)
                                        }
                                    }
                                }
                            }
                        }

                        fun movePillBy(dx: Float, pointerX: Float) {
                            fingerTrackX = (if (isLtr) pointerX else curBarW - pointerX) - padPx
                            val delta = (dx / slotWidthPx) * if (isLtr) 1f else -1f
                            val next = (dragPos + delta).coerceIn(0f, (count - 1).toFloat())
                            dragPos = next
                            val hovered = next.roundToInt().coerceIn(0, count - 1)
                            if (hovered != lastDragTickIdx) {
                                lastDragTickIdx = hovered
                                performLightToggleHaptic(view, true, curHaptics)
                            }
                            // Synchronously update scroll target so dragged pill stays strictly inside the bar
                            var nextScroll = curScrollTarget
                            val desiredLeft = next * slotWidthPx
                            val desiredRight = desiredLeft + slotWidthPx
                            if (desiredLeft < nextScroll + edgePadPx) {
                                nextScroll = (desiredLeft - edgePadPx).coerceIn(0f, maxSc)
                            } else if (desiredRight > nextScroll + vp - edgePadPx) {
                                nextScroll = (desiredRight - vp + edgePadPx).coerceIn(0f, maxSc)
                            }
                            curScrollTarget = nextScroll
                            edgePullPx = when {
                                next <= 0.02f && curScrollTarget <= 0.5f && dx * (if (isLtr) 1f else -1f) < 0f -> -maxPanelPullPx
                                next >= count - 1.02f && curScrollTarget >= maxSc - 0.5f && dx * (if (isLtr) 1f else -1f) > 0f -> maxPanelPullPx
                                next <= 0.02f && curScrollTarget <= 0.5f -> -maxPanelPullPx * 0.45f
                                next >= count - 1.02f && curScrollTarget >= maxSc - 0.5f -> maxPanelPullPx * 0.45f
                                else -> 0f
                            }
                            scope.launch {
                                pos.snapTo(next)
                                scrollX.snapTo(nextScroll)
                            }
                        }

                        val finished = try {
                            movePillBy(slop.positionChange().x, slop.position.x)
                            horizontalDrag(slop.id) { change ->
                                val dx = change.positionChange().x
                                fingerTrackX = (if (isLtr) change.position.x else curBarW - change.position.x) - padPx
                                if (dx != 0f) {
                                    change.consume()
                                    movePillBy(dx, change.position.x)
                                }
                            }
                        } finally {
                            autoScrollJob.cancel()
                        }
                        dragging = false
                        edgePullPx = 0f
                        val targetIdx = if (finished) dragPos.roundToInt().coerceIn(0, count - 1) else curSafeIndex
                        lastDispatchedIdx = targetIdx
                        scope.launch {
                            pos.animateTo(
                                targetValue = targetIdx.toFloat(),
                                animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
                            )
                        }
                        if (finished && targetIdx != curSafeIndex) {
                            playClickSound(view, curSound)
                            curOnSelect(targetIdx)
                        }
                    } else {
                        // Outside pill: pan track + rubber-band overscroll moving labels AND pill together
                        fun panBy(dx: Float) {
                            val dirDx = if (isLtr) dx else -dx
                            var nextScroll = scrollX.value
                            var nextOver = overscrollX.value
                            if (nextOver != 0f && ((nextOver > 0f && dirDx < 0f) || (nextOver < 0f && dirDx > 0f))) {
                                val cand = nextOver + dirDx * 0.55f
                                if ((nextOver > 0f && cand <= 0f) || (nextOver < 0f && cand >= 0f)) {
                                    nextOver = 0f
                                } else {
                                    nextOver = cand
                                }
                            } else {
                                val rawScroll = nextScroll - dirDx
                                when {
                                    rawScroll < 0f -> {
                                        val extra = -rawScroll
                                        nextScroll = 0f
                                        nextOver = (nextOver + extra * 0.42f).coerceIn(-maxOverscrollPx, maxOverscrollPx)
                                    }
                                    rawScroll > maxSc -> {
                                        val extra = rawScroll - maxSc
                                        nextScroll = maxSc
                                        nextOver = (nextOver - extra * 0.42f).coerceIn(-maxOverscrollPx, maxOverscrollPx)
                                    }
                                    else -> {
                                        nextScroll = rawScroll
                                        nextOver = 0f
                                    }
                                }
                            }
                            scope.launch {
                                scrollX.snapTo(nextScroll)
                                overscrollX.snapTo(nextOver)
                            }
                        }

                        val tracker = VelocityTracker()
                        tracker.addPosition(down.uptimeMillis, down.position)
                        tracker.addPosition(slop.uptimeMillis, slop.position)
                        panBy(slop.positionChange().x)
                        horizontalDrag(slop.id) { change ->
                            tracker.addPosition(change.uptimeMillis, change.position)
                            val dx = change.positionChange().x
                            if (dx != 0f) {
                                change.consume()
                                panBy(dx)
                            }
                        }
                        val rawVelX = tracker.calculateVelocity().x
                        val dirVel = if (isLtr) -rawVelX else rawVelX
                        flingJob?.cancel()
                        if (abs(dirVel) > 80f && overscrollX.value == 0f && maxSc > 0f) {
                            flingJob = scope.launch {
                                val startScroll = scrollX.value
                                val decay = exponentialDecay<Float>(frictionMultiplier = 1.25f)
                                var edgeTarget = -1f
                                var edgeOverflow = 0f
                                AnimationState(initialValue = startScroll, initialVelocity = dirVel).animateDecay(decay) {
                                    when {
                                        value < 0f -> {
                                            edgeTarget = 0f
                                            edgeOverflow = (-value * 0.14f).coerceAtMost(maxOverscrollPx)
                                            cancelAnimation()
                                        }
                                        value > maxSc -> {
                                            edgeTarget = maxSc
                                            edgeOverflow = -((value - maxSc) * 0.14f).coerceAtMost(maxOverscrollPx)
                                            cancelAnimation()
                                        }
                                        else -> {
                                            val v = value
                                            scope.launch { scrollX.snapTo(v) }
                                        }
                                    }
                                }
                                if (edgeTarget >= 0f) {
                                    scrollX.snapTo(edgeTarget)
                                    overscrollX.snapTo(edgeOverflow)
                                }
                                if (overscrollX.value != 0f) {
                                    overscrollX.animateTo(
                                        targetValue = 0f,
                                        animationSpec = spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessMediumLow),
                                    )
                                }
                            }
                        } else {
                            scope.launch {
                                overscrollX.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
                                )
                            }
                        }
                    }
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        val trackW = (slotWidthPx * count).roundToInt().coerceAtLeast(1)
        // 1. Base capsule bar + visible synchronized category labels (clipped inside capsule)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { translationX = panelOffset }
                .then(
                    when {
                        glassEnabled -> Modifier.drawBackdrop(
                            backdrop = backdrop,
                            shape = { Capsule() },
                            effects = {
                                vibrancy()
                                if (glassBrightness != 0f || glassSaturation != 1f) {
                                    colorControls(
                                        brightness = glassBrightness,
                                        saturation = glassSaturation,
                                    )
                                }
                                if (effectiveBarBlurDp > 0.1f) {
                                    blur(effectiveBarBlurDp.dp.toPx())
                                }
                                if (barLensH > 0.1f && barLensAmt > 0.1f) {
                                    lens(
                                        barLensH.dp.toPx(),
                                        barLensAmt.dp.toPx(),
                                        depthEffect = glassDepth,
                                        chromaticAberration = glassChromatic,
                                    )
                                }
                            },
                            highlight = { Highlight.Default },
                            shadow = {
                                Shadow(
                                    radius = 16.dp,
                                    color = Color.Black.copy(alpha = if (colors.isLight) 0.12f else 0.40f),
                                )
                            },
                            layerBlock = {
                                val s = lerp(1f, 1f + 6.dp.toPx() / size.width.coerceAtLeast(1f), lensProgress)
                                scaleX = s
                                scaleY = s
                            },
                            onDrawSurface = { drawRect(colors.chromeSurface) },
                        )
                        frosted -> Modifier
                            .drawBackdrop(
                                backdrop = backdrop,
                                shape = { CircleShape },
                                effects = {
                                    vibrancy()
                                    if (settings.frostedBrightness != 0f || settings.frostedSaturation != 1f) {
                                        colorControls(
                                            brightness = settings.frostedBrightness,
                                            saturation = settings.frostedSaturation,
                                        )
                                    }
                                    if (settings.frostedBlurDp > 0.1f) {
                                        blur(settings.frostedBlurDp.dp.toPx())
                                    }
                                },
                                shadow = {
                                    Shadow(
                                        radius = 12.dp,
                                        color = Color.Black.copy(alpha = if (colors.isLight) 0.10f else 0.36f),
                                    )
                                },
                                onDrawSurface = { drawRect(colors.chromeSurface) },
                            )
                            .border(0.75.dp, colors.cardBorder, CircleShape)
                        else -> Modifier
                            .shadow(
                                elevation = 6.dp,
                                shape = CircleShape,
                                ambientColor = Color.Black.copy(alpha = if (colors.isLight) 0.12f else 0.45f),
                                spotColor = Color.Black.copy(alpha = if (colors.isLight) 0.12f else 0.45f),
                            )
                            .clip(CircleShape)
                            .background(barPillBg, CircleShape)
                            .border(0.75.dp, colors.cardBorder, CircleShape)
                    }
                )
                .padding(padDp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape),
            ) {
                Box(
                    modifier = Modifier
                        .layout { measurable, constraints ->
                            val placeable = measurable.measure(
                                constraints.copy(
                                    minWidth = trackW,
                                    maxWidth = trackW,
                                )
                            )
                            val shift = (if (isLtr) -visualScrollX else visualScrollX)
                                .takeIf { it.isFinite() }?.roundToInt() ?: 0
                            layout(constraints.maxWidth.coerceAtLeast(0), placeable.height) {
                                val x = if (isLtr) shift else constraints.maxWidth - trackW + shift
                                placeable.place(x, 0)
                            }
                        }
                        .fillMaxHeight(),
                ) {
                    // Miuix mode renders its opaque solid pill BEHIND the visible labels inside the same shifted layer
                    if (!glassEnabled) {
                        Box(
                            modifier = Modifier
                                .width(slotWidthDp)
                                .fillMaxHeight()
                                .graphicsLayer {
                                    translationX = pos.value * slotWidthPx * if (isLtr) 1f else -1f
                                }
                                .clip(CircleShape)
                                .background(pillColor, CircleShape),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        categories.forEachIndexed { index, cat ->
                            val selected = index == activeVisualIndex
                            val targetTint = when {
                                selected && glassEnabled -> colors.activeTab
                                selected -> contrastOn(colors.activeTab)
                                else -> colors.contentSecondary
                            }
                            val tint by animateColorAsState(targetValue = targetTint, label = "cat_item_tint")
                            Box(
                                modifier = Modifier
                                    .width(slotWidthDp)
                                    .fillMaxHeight(),
                                contentAlignment = Alignment.Center,
                            ) {
                                BasicText(
                                    text = cat.label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(
                                        color = tint,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    ),
                                    modifier = Modifier.padding(horizontal = 6.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2 & 3. Liquid Glass hidden tinted-labels backdrop + unclipped floating lens pill (matches LiquidBottomTabs)
        if (glassEnabled) {
            val combinedBackdrop = rememberCombinedBackdrop(backdrop, catsBackdrop)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clearAndSetSemantics {}
                    .alpha(0f)
                    .layerBackdrop(catsBackdrop)
                    .graphicsLayer { translationX = panelOffset }
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { Capsule() },
                        effects = {
                            vibrancy()
                            if (glassBrightness != 0f || glassSaturation != 1f) {
                                colorControls(
                                    brightness = glassBrightness,
                                    saturation = glassSaturation,
                                )
                            }
                            if (settings.glassBlurDp > 0.1f) {
                                blur(settings.glassBlurDp.dp.toPx())
                            }
                            if (lensProgress > 0.005f && barLensH > 0.1f && barLensAmt > 0.1f) {
                                lens(
                                    barLensH.dp.toPx() * lensProgress,
                                    barLensAmt.dp.toPx() * lensProgress,
                                    depthEffect = glassDepth,
                                    chromaticAberration = glassChromatic,
                                )
                            }
                        },
                        highlight = { Highlight.Default.copy(alpha = lensProgress) },
                        onDrawSurface = { drawRect(colors.chromeSurface) },
                    )
                    .padding(padDp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape),
                ) {
                    Row(
                        modifier = Modifier
                            .layout { measurable, constraints ->
                                val placeable = measurable.measure(
                                    constraints.copy(
                                        minWidth = trackW,
                                        maxWidth = trackW,
                                    )
                                )
                                val shift = (if (isLtr) -visualScrollX else visualScrollX)
                                    .takeIf { it.isFinite() }?.roundToInt() ?: 0
                                layout(constraints.maxWidth.coerceAtLeast(0), placeable.height) {
                                    val x = if (isLtr) shift else constraints.maxWidth - trackW + shift
                                    placeable.place(x, 0)
                                }
                            }
                            .fillMaxHeight()
                            .graphicsLayer(colorFilter = ColorFilter.tint(colors.activeTab)),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val labelScale = lerp(1f, 1.12f, lensProgress)
                        categories.forEach { cat ->
                            Box(
                                modifier = Modifier
                                    .width(slotWidthDp)
                                    .fillMaxHeight()
                                    .graphicsLayer {
                                        scaleX = labelScale
                                        scaleY = labelScale
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                BasicText(
                                    text = cat.label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(
                                        color = colors.activeTab,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    modifier = Modifier.padding(horizontal = 6.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Pill stays attached inside the bar border while resting/scrolling (clipped to CircleShape
            // identically to Miuix mode), and expands freely above/below the bar only while refracting.
            val rawPillX = if (isLtr) {
                pos.value * slotWidthPx - visualScrollX
            } else {
                viewportWidthPx - (pos.value + 1f) * slotWidthPx + visualScrollX
            }.takeIf { it.isFinite() } ?: 0f
            val isLensActive = dragging || lensProgress > 0.01f
            val drawPillX = if (dragging) rawPillX.coerceIn(0f, maxPillX) else rawPillX
            val pillAlpha = if (viewportWidthPx <= 1f) 0f else 1f

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { translationX = panelOffset }
                    .padding(padDp)
                    .then(if (isLensActive) Modifier else Modifier.clip(CircleShape)),
                contentAlignment = Alignment.CenterStart,
            ) {
                Box(
                    modifier = Modifier
                        .width(slotWidthDp)
                        .fillMaxHeight()
                        .graphicsLayer {
                            translationX = drawPillX
                            alpha = pillAlpha
                        }
                        .drawBackdrop(
                            backdrop = combinedBackdrop,
                            shape = { Capsule() },
                            effects = {
                                if (glassBrightness != 0f || glassSaturation != 1f) {
                                    colorControls(
                                        brightness = glassBrightness,
                                        saturation = glassSaturation,
                                    )
                                }
                                if (lensProgress > 0.005f && pillLensH > 0.1f && pillLensAmt > 0.1f) {
                                    lens(
                                        pillLensH.dp.toPx() * lensProgress,
                                        pillLensAmt.dp.toPx() * lensProgress,
                                        depthEffect = glassDepth,
                                        chromaticAberration = glassChromatic,
                                    )
                                }
                            },
                            highlight = {
                                Highlight.Default.copy(alpha = (0.45f + 0.55f * lensProgress).coerceIn(0f, 1f))
                            },
                            shadow = { Shadow(alpha = lensProgress) },
                            innerShadow = {
                                InnerShadow(
                                    radius = 8.dp * lensProgress,
                                    alpha = lensProgress,
                                )
                            },
                            layerBlock = {
                                // Uniform expansion on ALL 4 sides (7.dp/side => 3.dp above/below 50.dp bar edges)
                                val expandTotalPx = 14.dp.toPx() * lensProgress
                                val w = size.width.coerceAtLeast(1f)
                                val h = size.height.coerceAtLeast(1f)
                                scaleX = (w + expandTotalPx) / w
                                scaleY = (h + expandTotalPx) / h
                            },
                            onDrawSurface = {
                                drawRect(pillColor, alpha = 1f - lensProgress)
                                drawRect(Color.Black.copy(alpha = 0.025f * lensProgress))
                            },
                        ),
                )
            }
        }
    }
}
