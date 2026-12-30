package io.github.ayankarmakar913.hyperion.ui.glass

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

private const val SEG_DRAG_SCALE_MARKER = 1.32f

/**
 * Draggable Liquid Glass segmented control matching LiquidBottomTabs optics:
 *  - Slight frosted capsule track with subtle lens/vibrancy
 *  - Optical-lens active pill with DampedDragAnimation + uniform expansion + no middle drag glow
 *  - Simple flat white-grey resting tint fading into clear refractive glass while dragging
 */
@Composable
fun LiquidSegmentedTabs(
    options: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    backdrop: Backdrop,
    accent: Color,
    modifier: Modifier = Modifier,
    barHeight: Dp = 44.dp,
) {
    val count = options.size.coerceAtLeast(1)
    val safeSelected = selectedIndex.coerceIn(0, count - 1)
    val colors = LocalHyperionColors.current
    val isLightTheme = colors.isLight
    val frosted = LocalFrostedGlassEnabled.current
    val settings = LocalAppSettings.current
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val soundEnabled = LocalTouchSoundsEnabled.current
    val containerColor = when {
        frosted -> colors.chromeSurface
        isLightTheme -> Color.Black.copy(alpha = 0.06f)
        else -> Color.White.copy(alpha = 0.10f)
    }
    val segBlurDp = if (frosted) settings.frostedBlurDp else settings.glassBlurDp
    val barLensH = settings.glassLensHeightDp * 0.833f
    val barLensAmt = settings.glassLensAmountDp * 0.833f
    val pillLensH = settings.glassLensHeightDp * 0.833f
    val pillLensAmt = settings.glassLensAmountDp * 0.667f
    val glassBrightness = if (frosted) settings.frostedBrightness else settings.glassBrightness
    val glassSaturation = if (frosted) settings.frostedSaturation else settings.glassSaturation
    val glassDepth = settings.glassDepthEffect
    val glassChromatic = settings.glassChromaticAberration
    val innerHeight = (barHeight - 8.dp).coerceAtLeast(24.dp)

    val segBackdrop = rememberLayerBackdrop()
    val curOnSelected by rememberUpdatedState(onSelected)
    val curSelected by rememberUpdatedState(safeSelected)

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.CenterStart,
    ) {
        val density = LocalDensity.current
        val itemWidth = with(density) {
            (constraints.maxWidth.toFloat() - 8.dp.toPx()) / count
        }.coerceAtLeast(1f)

        val offsetAnimation = remember { Animatable(0f) }
        val panelOffset by remember(density) {
            derivedStateOf {
                val fraction = (offsetAnimation.value / constraints.maxWidth.coerceAtLeast(1)).fastCoerceIn(-1f, 1f)
                with(density) {
                    3.dp.toPx() * fraction.sign * EaseOut.transform(abs(fraction))
                }
            }
        }

        val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
        val animationScope = rememberCoroutineScope()
        var currentIndex by remember { mutableIntStateOf(safeSelected) }
        var lastTickIndex by remember { mutableIntStateOf(safeSelected) }

        val dampedDragAnimation = remember(animationScope, count) {
            DampedDragAnimation(
                animationScope = animationScope,
                initialValue = curSelected.toFloat(),
                valueRange = 0f..(count - 1).toFloat(),
                visibilityThreshold = 0.001f,
                initialScale = 1f,
                pressedScale = SEG_DRAG_SCALE_MARKER,
                onDragStarted = {
                    lastTickIndex = targetValue.fastRoundToInt().fastCoerceIn(0, count - 1)
                },
                onDragStopped = {
                    val targetIndex = targetValue.fastRoundToInt().fastCoerceIn(0, count - 1)
                    val changed = targetIndex != currentIndex
                    currentIndex = targetIndex
                    animateToValue(targetIndex.toFloat())
                    if (changed) {
                        playClickSound(view, soundEnabled)
                        curOnSelected(targetIndex)
                    }
                    animationScope.launch {
                        offsetAnimation.animateTo(0f, spring(1f, 300f, 0.5f))
                    }
                },
                onDrag = { _, dragAmount ->
                    val next = (targetValue + dragAmount.x / itemWidth * if (isLtr) 1f else -1f)
                        .fastCoerceIn(0f, (count - 1).toFloat())
                    val hovered = next.fastRoundToInt().fastCoerceIn(0, count - 1)
                    if (hovered != lastTickIndex) {
                        lastTickIndex = hovered
                        performLightToggleHaptic(view, true, hapticsEnabled)
                    }
                    updateValue(next)
                    animationScope.launch {
                        offsetAnimation.snapTo(offsetAnimation.value + dragAmount.x)
                    }
                },
            )
        }

        // Keep pill synced if selectedIndex changes externally (e.g. Reset to Defaults or tap)
        LaunchedEffect(safeSelected, dampedDragAnimation) {
            snapshotFlow { curSelected }.collectLatest { idx ->
                currentIndex = idx
                dampedDragAnimation.animateToValue(idx.toFloat())
            }
        }

        val interactiveHighlight = remember(animationScope) {
            InteractiveHighlight(
                animationScope = animationScope,
                position = { size, _ ->
                    Offset(
                        if (isLtr) (dampedDragAnimation.value + 0.5f) * itemWidth + panelOffset
                        else size.width - (dampedDragAnimation.value + 0.5f) * itemWidth + panelOffset,
                        size.height / 2f,
                    )
                },
                ambientWashAlpha = 0f,
                glowAlpha = 0f,
                glowRadiusFactor = 0.85f,
            )
        }

        // 1. Base liquid glass capsule bar
        Row(
            modifier = Modifier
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
                        if (segBlurDp > 0.1f) {
                            blur(segBlurDp.dp.toPx())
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
                            radius = 10.dp,
                            color = Color.Black.copy(alpha = if (isLightTheme) 0.08f else 0.30f),
                        )
                    },
                    layerBlock = {
                        val progress = dampedDragAnimation.pressProgress
                        val s = lerp(1f, 1f + 4.dp.toPx() / size.width.coerceAtLeast(1f), progress)
                        scaleX = s
                        scaleY = s
                    },
                    onDrawSurface = { drawRect(containerColor) },
                )
                .then(interactiveHighlight.modifier)
                .height(barHeight)
                .fillMaxWidth()
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            options.forEachIndexed { index, label ->
                val isSelected = index == currentIndex
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) accent else colors.contentSecondary,
                    label = "seg_tab_color",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(Capsule())
                        .clickable(
                            interactionSource = null,
                            indication = null,
                            role = Role.RadioButton,
                        ) {
                            if (index != currentIndex) {
                                currentIndex = index
                                performLightToggleHaptic(view, true, hapticsEnabled)
                                playClickSound(view, soundEnabled)
                                animationScope.launch {
                                    dampedDragAnimation.animateToValue(index.toFloat())
                                }
                                curOnSelected(index)
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = label,
                        maxLines = 1,
                        style = TextStyle(
                            color = textColor,
                            fontSize = 12.5.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                    )
                }
            }
        }

        // 2. Hidden accent-tinted labels layer refracted through the lens while dragging
        Row(
            modifier = Modifier
                .clearAndSetSemantics {}
                .alpha(0f)
                .layerBackdrop(segBackdrop)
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
                .height(innerHeight)
                .fillMaxWidth()
                .padding(horizontal = 4.dp)
                .graphicsLayer(colorFilter = ColorFilter.tint(accent)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            options.forEach { label ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = label,
                        maxLines = 1,
                        style = TextStyle(
                            color = accent,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                }
            }
        }

        // 3. Draggable optical-lens active pill
        Box(
            modifier = Modifier
                .padding(horizontal = 4.dp)
                .graphicsLayer {
                    translationX = if (isLtr) {
                        dampedDragAnimation.value * itemWidth + panelOffset
                    } else {
                        size.width - (dampedDragAnimation.value + 1f) * itemWidth + panelOffset
                    }
                }
                .then(interactiveHighlight.gestureModifier)
                .then(dampedDragAnimation.modifier)
                .drawBackdrop(
                    backdrop = rememberCombinedBackdrop(backdrop, segBackdrop),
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
                            radius = 6.dp * progress,
                            alpha = progress,
                        )
                    },
                    layerBlock = {
                        // Uniform expansion on all 4 sides while dragging (10.dp total => 5.dp/side)
                        val springRange = SEG_DRAG_SCALE_MARKER - 1f
                        val factorX = (dampedDragAnimation.scaleX - 1f) / springRange
                        val factorY = (dampedDragAnimation.scaleY - 1f) / springRange
                        val expandTotalPx = 10.dp.toPx()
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
                .height(innerHeight)
                .fillMaxWidth(1f / count),
        )
    }
}
