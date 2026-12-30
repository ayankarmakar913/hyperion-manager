package io.github.ayankarmakar913.hyperion.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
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
import io.github.ayankarmakar913.hyperion.data.OnlineWallpaperItem
import io.github.ayankarmakar913.hyperion.data.OnlineWallpaperRepository
import io.github.ayankarmakar913.hyperion.ui.design.HyperionCard
import io.github.ayankarmakar913.hyperion.ui.design.HyperionIconButton
import io.github.ayankarmakar913.hyperion.ui.design.HyperionPullToRefresh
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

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
    val scope = rememberCoroutineScope()
    val colors = LocalHyperionColors.current

    var downloadingKey by remember { mutableStateOf<String?>(null) }
    var downloadedKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    var downloadError by remember { mutableStateOf<String?>(null) }

    val activeCat = categories.getOrNull(selectedCategoryIndex.coerceIn(0, (categories.size - 1).coerceAtLeast(0)))
    val density = LocalDensity.current
    val curHaptics by rememberUpdatedState(hapticsEnabled)
    val overscrollUp = remember { Animatable(0f) }
    val maxUpStretchPx = with(density) { 120.dp.toPx() }
    val upHapticThresholdPx = with(density) { 26.dp.toPx() }

    val upElasticConnection = remember(scope, maxUpStretchPx, upHapticThresholdPx) {
        var edgeHapticFired = false
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                val cur = overscrollUp.value
                if (cur < 0f && available.y > 0f) {
                    val next = (cur + available.y * 0.6f).coerceAtMost(0f)
                    val consumedY = (next - cur) / 0.6f
                    if (next == 0f) edgeHapticFired = false
                    scope.launch { overscrollUp.snapTo(next) }
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (source != NestedScrollSource.UserInput || available.y >= 0f) return Offset.Zero
                val next = (overscrollUp.value + available.y * 0.40f).coerceIn(-maxUpStretchPx, 0f)
                if (!edgeHapticFired && abs(next) >= upHapticThresholdPx) {
                    edgeHapticFired = true
                    performEdgeHaptic(view, curHaptics)
                }
                scope.launch { overscrollUp.snapTo(next) }
                return Offset(0f, available.y)
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                edgeHapticFired = false
                if (overscrollUp.value != 0f) {
                    overscrollUp.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(dampingRatio = 0.70f, stiffness = Spring.StiffnessMediumLow),
                    )
                }
                return Velocity.Zero
            }
        }
    }

    HyperionPullToRefresh(
        isRefreshing = loadingCategories || loadingItems,
        onRefresh = onRefresh,
        topInset = topClearance,
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(upElasticConnection),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .graphicsLayer { translationY = overscrollUp.value }
                .padding(start = 16.dp, end = 16.dp, top = topClearance + 4.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HyperionSectionTitle(
                    title = activeCat?.label ?: "Online Wallpapers",
                    modifier = Modifier.weight(1f),
                )
                HyperionIconButton(onClick = onRefresh, size = 34.dp) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh",
                        tint = colors.content,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            if (!downloadError.isNullOrBlank()) {
                HyperionCard {
                    BasicText(
                        text = downloadError.orEmpty(),
                        style = TextStyle(colors.red, 12.5.sp),
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                    )
                }
            }

            when {
                loadingCategories && categories.isEmpty() -> {
                    HyperionCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            HyperionSpinner(size = 20.dp, strokeWidth = 2.dp, color = colors.accent)
                            BasicText(
                                text = "Loading wallpaper categories from GitHub…",
                                style = TextStyle(colors.contentSecondary, 13.sp),
                            )
                        }
                    }
                }
                error != null && items.isEmpty() -> {
                    HyperionCard {
                        BasicText(
                            text = error,
                            style = TextStyle(colors.red, 13.sp),
                            modifier = Modifier.padding(20.dp),
                        )
                    }
                }
                loadingItems && items.isEmpty() -> {
                    HyperionCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            HyperionSpinner(size = 20.dp, strokeWidth = 2.dp, color = colors.accent)
                            BasicText(
                                text = "Loading ${activeCat?.label.orEmpty()} wallpapers…",
                                style = TextStyle(colors.contentSecondary, 13.sp),
                            )
                        }
                    }
                }
                items.isEmpty() -> {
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
                else -> {
                    items.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            rowItems.forEach { item ->
                                val key = "${item.category}/${item.name}"
                                val downloading = downloadingKey == key
                                val saved = key in downloadedKeys
                                OnlineWallpaperGridTile(
                                    item = item,
                                    downloading = downloading,
                                    saved = saved,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        if (downloadingKey != null) return@OnlineWallpaperGridTile
                                        performClickHaptic(view, hapticsEnabled)
                                        playClickSound(view, touchSoundsEnabled)
                                        downloadingKey = key
                                        downloadError = null
                                        scope.launch {
                                            OnlineWallpaperRepository.downloadWallpaper(context, item)
                                                .onSuccess { savedName ->
                                                    AppPreferences.addWallpapers(listOf(savedName))
                                                    val idx = AppPreferences.settings.value.wallpapers.indexOf(savedName)
                                                    if (idx >= 0) AppPreferences.selectWallpaper(idx)
                                                    downloadedKeys = downloadedKeys + key
                                                }
                                                .onFailure {
                                                    downloadError = it.message ?: "Download failed."
                                                }
                                            downloadingKey = null
                                        }
                                    },
                                )
                            }
                            if (rowItems.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnlineWallpaperGridTile(
    item: OnlineWallpaperItem,
    downloading: Boolean,
    saved: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val colors = LocalHyperionColors.current
    val shape = RoundedCornerShape(18.dp)

    val thumb by produceState<ImageBitmap?>(initialValue = null, key1 = "${item.category}/${item.name}:${item.sha}") {
        value = OnlineWallpaperRepository.loadRemoteThumbnail(context, item)
    }

    Box(
        modifier = modifier
            .aspectRatio(0.64f)
            .clip(shape)
            .background(colors.fieldSurface, shape)
            .border(0.75.dp, colors.cardBorder, shape)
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
            HyperionSpinner(
                size = 18.dp,
                strokeWidth = 2.dp,
                color = colors.contentSecondary,
                modifier = Modifier.align(Alignment.Center),
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp)
                .size(30.dp)
                .clip(CircleShape)
                .background(
                    if (saved) colors.green else Color.Black.copy(alpha = 0.62f),
                    CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            when {
                downloading -> HyperionSpinner(size = 15.dp, strokeWidth = 2.dp, color = Color.White)
                saved -> Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Applied",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                )
                else -> Icon(
                    imageVector = Icons.Rounded.CloudDownload,
                    contentDescription = "Download & apply",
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
    val view = LocalView.current
    val density = LocalDensity.current
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val hapticsEnabled = LocalHapticsEnabled.current
    val soundEnabled = LocalTouchSoundsEnabled.current
    val scope = rememberCoroutineScope()

    val count = categories.size
    val safeIndex = selectedIndex.coerceIn(0, count - 1)
    val slotWidthDp = 88.dp
    val slotWidthPx = with(density) { slotWidthDp.toPx() }.coerceAtLeast(1f)

    val pos = remember(count) { Animatable(safeIndex.toFloat()) }
    var dragging by remember { mutableStateOf(false) }
    var dragPos by remember(count) { mutableFloatStateOf(safeIndex.toFloat()) }
    var lastDragTickIdx by remember(count) { mutableStateOf(safeIndex) }
    var edgePullPx by remember { mutableFloatStateOf(0f) }
    var viewportWidthPx by remember { mutableFloatStateOf(0f) }
    val scrollState = rememberScrollState()
    val hitSlopPx = with(density) { 10.dp.toPx() }
    val edgeMarginPx = with(density) { 48.dp.toPx() }
    val maxPanelPullPx = with(density) { 6.dp.toPx() }

    val pressAnim by animateFloatAsState(
        targetValue = if (dragging) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "online_cat_press_progress",
    )
    val panelOffset by animateFloatAsState(
        targetValue = if (dragging) edgePullPx else 0f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMedium),
        label = "online_cat_panel_offset",
    )

    val curEnabled by rememberUpdatedState(enabled)
    val curSafeIndex by rememberUpdatedState(safeIndex)
    val curOnSelect by rememberUpdatedState(onSelect)
    val curHaptics by rememberUpdatedState(hapticsEnabled)

    LaunchedEffect(safeIndex, dragging) {
        if (!dragging) {
            dragPos = safeIndex.toFloat()
            pos.animateTo(
                targetValue = safeIndex.toFloat(),
                animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
            )
            // Keep selected category cleanly visible after tap or drag commit
            val targetScroll = ((safeIndex - 1) * slotWidthPx).roundToInt().coerceIn(0, scrollState.maxValue)
            scrollState.animateScrollTo(targetScroll)
        }
    }

    // Continuous smooth edge auto-scroll when holding/dragging the pill near either end of the bar
    LaunchedEffect(dragging, viewportWidthPx) {
        if (!dragging || viewportWidthPx <= 1f) {
            edgePullPx = 0f
            return@LaunchedEffect
        }
        while (dragging) {
            val pillCenterPx = (dragPos + 0.5f) * slotWidthPx
            val viewLeft = scrollState.value.toFloat()
            val viewRight = viewLeft + viewportWidthPx
            val desiredDelta = when {
                pillCenterPx > viewRight - edgeMarginPx && scrollState.value < scrollState.maxValue -> {
                    val depth = ((pillCenterPx - (viewRight - edgeMarginPx)) / edgeMarginPx).coerceIn(0.15f, 1.4f)
                    depth * 14f
                }
                pillCenterPx < viewLeft + edgeMarginPx && scrollState.value > 0 -> {
                    val depth = (((viewLeft + edgeMarginPx) - pillCenterPx) / edgeMarginPx).coerceIn(0.15f, 1.4f)
                    -depth * 14f
                }
                else -> 0f
            }
            if (desiredDelta != 0f) {
                val consumed = scrollState.dispatchRawDelta(desiredDelta)
                if (consumed != 0f) {
                    val next = (dragPos + consumed / slotWidthPx).coerceIn(0f, (count - 1).toFloat())
                    dragPos = next
                    val hovered = next.roundToInt().coerceIn(0, count - 1)
                    if (hovered != lastDragTickIdx) {
                        lastDragTickIdx = hovered
                        performLightToggleHaptic(view, true, curHaptics)
                    }
                    pos.snapTo(next)
                }
                edgePullPx = (desiredDelta.coerceIn(-1f, 1f) * maxPanelPullPx * 0.65f)
            } else {
                edgePullPx = when {
                    dragPos >= (count - 1) - 0.05f -> maxPanelPullPx * 0.55f
                    dragPos <= 0.05f -> -maxPanelPullPx * 0.55f
                    else -> 0f
                }
            }
            delay(16L)
        }
    }

    val pillScale by animateFloatAsState(
        targetValue = if (dragging) 1.09f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "online_cat_pill_scale",
    )
    val activeVisualIndex = if (dragging) pos.value.roundToInt().coerceIn(0, count - 1) else safeIndex

    val barPillBg = when {
        amoled -> Color(0xFF000000)
        colors.isLight -> Color(0xFFFFFFFF)
        else -> Color(0xFF1C1C1E)
    }
    val settings = LocalAppSettings.current
    val catsBackdrop = rememberLayerBackdrop()
    val effectiveBarBlurDp = if (frosted) settings.frostedBlurDp else settings.glassBlurDp
    val barLensH = settings.glassLensHeightDp
    val barLensAmt = settings.glassLensAmountDp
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

    // Outer Box stays UNCLIPPED so the dragged Liquid Glass pill floats above/outside bar edges
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        // 1. Base capsule bar + visible scrollable category labels (clipped cleanly inside bar)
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
                                val s = lerp(1f, 1f + 6.dp.toPx() / size.width.coerceAtLeast(1f), pressAnim)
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
                .padding(4.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .onSizeChanged { viewportWidthPx = it.width.toFloat() }
                    .horizontalScroll(scrollState),
            ) {
                Box(
                    modifier = Modifier
                        .width(slotWidthDp * count)
                        .fillMaxHeight()
                        .pointerInput(count, slotWidthPx, isLtr, hitSlopPx, edgeMarginPx) {
                            awaitEachGesture {
                                if (!curEnabled) return@awaitEachGesture
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val xEff = if (isLtr) down.position.x else (slotWidthPx * count - down.position.x)
                                val pillStart = pos.value * slotWidthPx - hitSlopPx
                                val pillEnd = (pos.value + 1f) * slotWidthPx + hitSlopPx
                                // Outside the active pill: do NOT consume so horizontalScroll scrolls the bar sideways freely
                                if (xEff !in pillStart..pillEnd) return@awaitEachGesture

                                val slop = awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ ->
                                    change.consume()
                                } ?: return@awaitEachGesture

                                dragging = true
                                dragPos = pos.value
                                lastDragTickIdx = pos.value.roundToInt().coerceIn(0, count - 1)

                                fun moveBy(dx: Float) {
                                    val delta = (dx / slotWidthPx) * if (isLtr) 1f else -1f
                                    val next = (dragPos + delta).coerceIn(0f, (count - 1).toFloat())
                                    dragPos = next
                                    val hovered = next.roundToInt().coerceIn(0, count - 1)
                                    if (hovered != lastDragTickIdx) {
                                        lastDragTickIdx = hovered
                                        performLightToggleHaptic(view, true, curHaptics)
                                    }
                                    scope.launch { pos.snapTo(next) }
                                }

                                moveBy(slop.positionChange().x)
                                val finished = horizontalDrag(slop.id) { change ->
                                    val dx = change.positionChange().x
                                    if (dx != 0f) {
                                        change.consume()
                                        moveBy(dx)
                                    }
                                }
                                dragging = false
                                edgePullPx = 0f
                                val targetIdx = if (finished) dragPos.roundToInt().coerceIn(0, count - 1) else curSafeIndex
                                scope.launch {
                                    pos.animateTo(
                                        targetValue = targetIdx.toFloat(),
                                        animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
                                    )
                                }
                                if (finished && targetIdx != curSafeIndex) {
                                    playClickSound(view, soundEnabled)
                                    curOnSelect(targetIdx)
                                }
                            }
                        },
                ) {
                    // Miuix mode renders its opaque solid pill BEHIND the visible text labels
                    if (!glassEnabled) {
                        Box(
                            modifier = Modifier
                                .width(slotWidthDp)
                                .fillMaxHeight()
                                .graphicsLayer {
                                    translationX = pos.value * slotWidthPx * if (isLtr) 1f else -1f
                                    scaleX = pillScale
                                    scaleY = pillScale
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
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .clickable(
                                        enabled = enabled,
                                        interactionSource = null,
                                        indication = null,
                                        role = Role.Tab,
                                    ) {
                                        if (index != safeIndex) {
                                            performLightToggleHaptic(view, true, hapticsEnabled)
                                            playClickSound(view, soundEnabled)
                                            onSelect(index)
                                        }
                                    },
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
                            if (barLensH > 0.1f && barLensAmt > 0.1f) {
                                lens(
                                    barLensH.dp.toPx() * pressAnim,
                                    barLensAmt.dp.toPx() * pressAnim,
                                    depthEffect = glassDepth,
                                    chromaticAberration = glassChromatic,
                                )
                            }
                        },
                        highlight = { Highlight.Default.copy(alpha = pressAnim) },
                        onDrawSurface = { drawRect(colors.chromeSurface) },
                    )
                    .padding(4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape),
                ) {
                    Row(
                        modifier = Modifier
                            .wrapContentWidth(align = if (isLtr) Alignment.Start else Alignment.End, unbounded = true)
                            .width(slotWidthDp * count)
                            .fillMaxHeight()
                            .graphicsLayer {
                                translationX = if (isLtr) -scrollState.value.toFloat() else scrollState.value.toFloat()
                                colorFilter = ColorFilter.tint(colors.activeTab)
                            },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val labelScale = lerp(1f, 1.12f, pressAnim)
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

            // Unclipped vertically (plus bleed horizontally at ends for expansion) while clipping scrolled-away pills
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { translationX = panelOffset }
                    .padding(4.dp)
                    .drawWithContent {
                        val bleedX = 12.dp.toPx()
                        val bleedY = 24.dp.toPx()
                        clipRect(
                            left = -bleedX,
                            top = -bleedY,
                            right = size.width + bleedX,
                            bottom = size.height + bleedY,
                        ) {
                            this@drawWithContent.drawContent()
                        }
                    },
                contentAlignment = Alignment.CenterStart,
            ) {
                val pillTrackX = if (isLtr) {
                    pos.value * slotWidthPx - scrollState.value
                } else {
                    viewportWidthPx - (pos.value + 1f) * slotWidthPx + scrollState.value
                }
                val isPillInView = viewportWidthPx <= 1f ||
                    (pillTrackX + slotWidthPx >= -24f && pillTrackX <= viewportWidthPx + 24f)

                Box(
                    modifier = Modifier
                        .width(slotWidthDp)
                        .fillMaxHeight()
                        .graphicsLayer {
                            translationX = pillTrackX
                            alpha = if (isPillInView) 1f else 0f
                        }
                        .drawBackdrop(
                            backdrop = rememberCombinedBackdrop(backdrop, catsBackdrop),
                            shape = { Capsule() },
                            effects = {
                                if (glassBrightness != 0f || glassSaturation != 1f) {
                                    colorControls(
                                        brightness = glassBrightness,
                                        saturation = glassSaturation,
                                    )
                                }
                                if (pressAnim > 0.005f && pillLensH > 0.1f && pillLensAmt > 0.1f) {
                                    lens(
                                        pillLensH.dp.toPx() * pressAnim,
                                        pillLensAmt.dp.toPx() * pressAnim,
                                        depthEffect = glassDepth,
                                        chromaticAberration = glassChromatic,
                                    )
                                }
                            },
                            highlight = {
                                Highlight.Default.copy(alpha = (0.45f + 0.55f * pressAnim).coerceIn(0f, 1f))
                            },
                            shadow = { Shadow(alpha = pressAnim) },
                            innerShadow = {
                                InnerShadow(
                                    radius = 8.dp * pressAnim,
                                    alpha = pressAnim,
                                )
                            },
                            layerBlock = {
                                // Uniform expansion on ALL 4 sides (7.dp/side => 4.dp above/below 50.dp bar edges)
                                val expandTotalPx = 14.dp.toPx() * pressAnim
                                val w = size.width.coerceAtLeast(1f)
                                val h = size.height.coerceAtLeast(1f)
                                scaleX = (w + expandTotalPx) / w
                                scaleY = (h + expandTotalPx) / h
                            },
                            onDrawSurface = {
                                drawRect(pillColor, alpha = 1f - pressAnim)
                                drawRect(Color.Black.copy(alpha = 0.025f * pressAnim))
                            },
                        ),
                )
            }
        }
    }
}
