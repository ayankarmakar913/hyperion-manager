package io.github.ayankarmakar913.hyperion.ui.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.spring
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.fastRoundToInt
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
import io.github.ayankarmakar913.hyperion.ui.theme.LocalAppSettings
import io.github.ayankarmakar913.hyperion.ui.theme.LocalFrostedGlassEnabled
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

// Adapted from Kyant0/AndroidLiquidGlass (Apache-2.0) — narrow bar with uniform drag-pill expansion
internal val LocalLiquidBottomTabScale = staticCompositionLocalOf { { 1f } }

private const val DRAG_SCALE_MARKER = 1.32f

@Composable
fun RowScope.LiquidBottomTab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scale = LocalLiquidBottomTabScale.current
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val soundEnabled = LocalTouchSoundsEnabled.current
    Column(
        modifier = modifier
            .clip(Capsule())
            .clickable(
                interactionSource = null,
                indication = null,
                role = Role.Tab,
                onClick = {
                    performClickHaptic(view, hapticsEnabled)
                    playClickSound(view, soundEnabled)
                    onClick()
                },
            )
            .fillMaxHeight()
            .weight(1f)
            .graphicsLayer {
                val s = scale()
                scaleX = s
                scaleY = s
            },
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content,
    )
}

@Composable
fun LiquidBottomTabs(
    selectedTabIndex: () -> Int,
    onTabSelected: (index: Int) -> Unit,
    backdrop: Backdrop,
    tabsCount: Int,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val colors = LocalHyperionColors.current
    val isLightTheme = colors.isLight
    val frosted = LocalFrostedGlassEnabled.current
    val settings = LocalAppSettings.current
    val accentColor = colors.activeTab
    // Frosted mode deepens blur and surface translucency while keeping all drag/pill physics untouched
    val containerColor = colors.chromeSurface
    val barBlurDp = if (frosted) settings.frostedBlurDp else settings.glassBlurDp
    val barLensH = settings.glassLensHeightDp
    val barLensAmt = settings.glassLensAmountDp * 0.75f
    val pillLensH = settings.glassLensHeightDp
    val pillLensAmt = settings.glassLensAmountDp * 0.75f
    val glassBrightness = if (frosted) settings.frostedBrightness else settings.glassBrightness
    val glassSaturation = if (frosted) settings.frostedSaturation else settings.glassSaturation
    val glassDepth = settings.glassDepthEffect
    val glassChromatic = settings.glassChromaticAberration

    val tabsBackdrop = rememberLayerBackdrop()

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.CenterStart,
    ) {
        val density = LocalDensity.current
        val tabWidth = with(density) {
            (constraints.maxWidth.toFloat() - 8.dp.toPx()) / tabsCount
        }.coerceAtLeast(1f)

        val offsetAnimation = remember { Animatable(0f) }
        val panelOffset by remember(density) {
            derivedStateOf {
                val fraction = (offsetAnimation.value / constraints.maxWidth.coerceAtLeast(1)).fastCoerceIn(-1f, 1f)
                with(density) {
                    4.dp.toPx() * fraction.sign * EaseOut.transform(abs(fraction))
                }
            }
        }

        val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
        val view = LocalView.current
        val hapticsEnabled = LocalHapticsEnabled.current
        val animationScope = rememberCoroutineScope()
        var currentIndex by remember { mutableIntStateOf(selectedTabIndex()) }
        var lastDragTickIndex by remember { mutableIntStateOf(selectedTabIndex()) }

        val dampedDragAnimation = remember(animationScope) {
            DampedDragAnimation(
                animationScope = animationScope,
                initialValue = selectedTabIndex().toFloat(),
                valueRange = 0f..(tabsCount - 1).toFloat(),
                visibilityThreshold = 0.001f,
                initialScale = 1f,
                pressedScale = DRAG_SCALE_MARKER,
                onDragStarted = {
                    lastDragTickIndex = targetValue.fastRoundToInt().fastCoerceIn(0, tabsCount - 1)
                },
                onDragStopped = {
                    val targetIndex = targetValue.fastRoundToInt().fastCoerceIn(0, tabsCount - 1)
                    currentIndex = targetIndex
                    animateToValue(targetIndex.toFloat())
                    onTabSelected(targetIndex)
                    animationScope.launch {
                        offsetAnimation.animateTo(0f, spring(1f, 300f, 0.5f))
                    }
                },
                onDrag = { _, dragAmount ->
                    val next = (targetValue + dragAmount.x / tabWidth * if (isLtr) 1f else -1f)
                        .fastCoerceIn(0f, (tabsCount - 1).toFloat())
                    val hovered = next.fastRoundToInt().fastCoerceIn(0, tabsCount - 1)
                    if (hovered != lastDragTickIndex) {
                        lastDragTickIndex = hovered
                        performLightToggleHaptic(view, true, hapticsEnabled)
                    }
                    updateValue(next)
                    animationScope.launch {
                        offsetAnimation.snapTo(offsetAnimation.value + dragAmount.x)
                    }
                },
            )
        }

        LaunchedEffect(selectedTabIndex) {
            snapshotFlow { selectedTabIndex() }.collectLatest { index ->
                currentIndex = index
            }
        }

        LaunchedEffect(dampedDragAnimation) {
            snapshotFlow { currentIndex }
                .drop(1)
                .collectLatest { index ->
                    dampedDragAnimation.animateToValue(index.toFloat())
                    onTabSelected(index)
                }
        }

        val interactiveHighlight = remember(animationScope) {
            InteractiveHighlight(
                animationScope = animationScope,
                position = { size, _ ->
                    Offset(
                        if (isLtr) (dampedDragAnimation.value + 0.5f) * tabWidth + panelOffset
                        else size.width - (dampedDragAnimation.value + 0.5f) * tabWidth + panelOffset,
                        size.height / 2f,
                    )
                },
                ambientWashAlpha = 0f,
                glowAlpha = 0f,
                glowRadiusFactor = 0.85f,
            )
        }

        // Base liquid glass capsule matching LiquidButton optics (2.dp slight blur)
        Row(
            Modifier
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
                        if (barBlurDp > 0.1f) {
                            blur(barBlurDp.dp.toPx())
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
                            color = Color.Black.copy(alpha = if (isLightTheme) 0.12f else 0.40f),
                        )
                    },
                    layerBlock = {
                        val progress = dampedDragAnimation.pressProgress
                        val s = lerp(1f, 1f + 6.dp.toPx() / size.width.coerceAtLeast(1f), progress)
                        scaleX = s
                        scaleY = s
                    },
                    onDrawSurface = { drawRect(containerColor) },
                )
                .then(interactiveHighlight.modifier)
                .height(52.dp)
                .fillMaxWidth()
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )

        // Hidden tinted tabs layer refracted through the sliding lens pill
        CompositionLocalProvider(
            LocalLiquidBottomTabScale provides {
                lerp(1f, 1.12f, dampedDragAnimation.pressProgress)
            }
        ) {
            Row(
                Modifier
                    .clearAndSetSemantics {}
                    .alpha(0f)
                    .layerBackdrop(tabsBackdrop)
                    .graphicsLayer { translationX = panelOffset }
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { Capsule() },
                        effects = {
                            val progress = dampedDragAnimation.pressProgress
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
                            if (progress > 0.005f && barLensH > 0.1f && barLensAmt > 0.1f) {
                                lens(
                                    barLensH.dp.toPx() * progress,
                                    barLensAmt.dp.toPx() * progress,
                                    depthEffect = glassDepth,
                                    chromaticAberration = glassChromatic,
                                )
                            }
                        },
                        highlight = {
                            val progress = dampedDragAnimation.pressProgress
                            Highlight.Default.copy(alpha = progress)
                        },
                        onDrawSurface = { drawRect(containerColor) },
                    )
                    .then(interactiveHighlight.modifier)
                    .height(44.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
                    .graphicsLayer(colorFilter = ColorFilter.tint(accentColor)),
                verticalAlignment = Alignment.CenterVertically,
                content = content,
            )
        }

        // Draggable optical-lens active pill
        Box(
            Modifier
                .padding(horizontal = 4.dp)
                .graphicsLayer {
                    translationX = if (isLtr) {
                        dampedDragAnimation.value * tabWidth + panelOffset
                    } else {
                        size.width - (dampedDragAnimation.value + 1f) * tabWidth + panelOffset
                    }
                }
                .then(interactiveHighlight.gestureModifier)
                .then(dampedDragAnimation.modifier)
                .drawBackdrop(
                    backdrop = rememberCombinedBackdrop(backdrop, tabsBackdrop),
                    shape = { Capsule() },
                    effects = {
                        val progress = dampedDragAnimation.pressProgress
                        if (glassBrightness != 0f || glassSaturation != 1f) {
                            colorControls(
                                brightness = glassBrightness,
                                saturation = glassSaturation,
                            )
                        }
                        if (progress > 0.005f && pillLensH > 0.1f && pillLensAmt > 0.1f) {
                            lens(
                                pillLensH.dp.toPx() * progress,
                                pillLensAmt.dp.toPx() * progress,
                                depthEffect = glassDepth,
                                chromaticAberration = glassChromatic,
                            )
                        }
                    },
                    highlight = {
                        val progress = dampedDragAnimation.pressProgress
                        Highlight.Default.copy(alpha = (0.45f + 0.55f * progress).coerceIn(0f, 1f))
                    },
                    shadow = {
                        val progress = dampedDragAnimation.pressProgress
                        Shadow(alpha = progress)
                    },
                    innerShadow = {
                        val progress = dampedDragAnimation.pressProgress
                        InnerShadow(
                            radius = 8.dp * progress,
                            alpha = progress,
                        )
                    },
                    layerBlock = {
                        // Expand by equal dp on ALL 4 sides (7.dp/side => 3.dp outside the 52.dp bar edges)
                        val springRange = DRAG_SCALE_MARKER - 1f
                        val factorX = (dampedDragAnimation.scaleX - 1f) / springRange
                        val factorY = (dampedDragAnimation.scaleY - 1f) / springRange
                        val expandTotalPx = 14.dp.toPx()
                        val w = size.width.coerceAtLeast(1f)
                        val h = size.height.coerceAtLeast(1f)
                        val vel = dampedDragAnimation.velocity / 10f
                        scaleX = ((w + expandTotalPx * factorX) / w) /
                            (1f - (vel * 0.45f).fastCoerceIn(-0.08f, 0.08f))
                        scaleY = ((h + expandTotalPx * factorY) / h) *
                            (1f - (vel * 0.18f).fastCoerceIn(-0.06f, 0.06f))
                    },
                    onDrawSurface = {
                        val progress = dampedDragAnimation.pressProgress
                        drawRect(
                            if (isLightTheme) Color.Black.copy(alpha = 0.13f)
                            else Color.White.copy(alpha = 0.30f),
                            alpha = 1f - progress,
                        )
                        drawRect(Color.Black.copy(alpha = 0.025f * progress))
                    },
                )
                .height(44.dp)
                .fillMaxWidth(1f / tabsCount)
        )
    }
}
