package io.github.ayankarmakar913.hyperion.ui.design

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import com.kyant.shapes.RoundedRectangle
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidApplePullToRefresh
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidBadge
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidButton
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidCheckboxRow
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidCollapsibleCard
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidDialog
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidDivider
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidGlassCard
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidIconButton
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidInfoRow
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidRadioRow
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidResultDialog
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidSectionTitle
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidSegmentedTabs
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidSpinner
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidTextField
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidToggle
import io.github.ayankarmakar913.hyperion.ui.glass.LocalAppBackdrop
import io.github.ayankarmakar913.hyperion.ui.glass.LocalDialogBackdrop
import io.github.ayankarmakar913.hyperion.ui.glass.LocalDialogStartPaneFraction
import io.github.ayankarmakar913.hyperion.ui.glass.LocalHapticsEnabled
import io.github.ayankarmakar913.hyperion.ui.glass.LocalHyperionColors
import io.github.ayankarmakar913.hyperion.ui.glass.LocalLiquidOverlay
import io.github.ayankarmakar913.hyperion.ui.glass.LocalTouchSoundsEnabled
import io.github.ayankarmakar913.hyperion.ui.glass.performClickHaptic
import io.github.ayankarmakar913.hyperion.ui.glass.performEdgeHaptic
import io.github.ayankarmakar913.hyperion.ui.glass.performLightToggleHaptic
import io.github.ayankarmakar913.hyperion.ui.glass.playClickSound
import io.github.ayankarmakar913.hyperion.ui.i18n.LocalHyperionStrings
import io.github.ayankarmakar913.hyperion.ui.theme.LocalAmoledEnabled
import io.github.ayankarmakar913.hyperion.ui.theme.LocalAppSettings
import io.github.ayankarmakar913.hyperion.ui.theme.LocalFrostedGlassEnabled
import io.github.ayankarmakar913.hyperion.ui.theme.LocalLiquidGlassEnabled
import io.github.ayankarmakar913.hyperion.ui.theme.NoOpHapticFeedback
import io.github.ayankarmakar913.hyperion.ui.theme.contrastOn
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MiuixButtonDefaults
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.CardDefaults as MiuixCardDefaults
import top.yukonga.miuix.kmp.basic.Checkbox as MiuixCheckbox
import top.yukonga.miuix.kmp.basic.CheckboxDefaults as MiuixCheckboxDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider as MiuixHorizontalDivider
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator as MiuixInfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.RadioButton as MiuixRadioButton
import top.yukonga.miuix.kmp.basic.RadioButtonDefaults as MiuixRadioButtonDefaults
import top.yukonga.miuix.kmp.basic.Slider as MiuixSlider
import top.yukonga.miuix.kmp.basic.SliderDefaults as MiuixSliderDefaults
import top.yukonga.miuix.kmp.basic.SmallTitle as MiuixSmallTitle
import top.yukonga.miuix.kmp.basic.Switch as MiuixSwitch
import top.yukonga.miuix.kmp.basic.SwitchDefaults as MiuixSwitchDefaults
import top.yukonga.miuix.kmp.basic.TabRow as MiuixTabRow
import top.yukonga.miuix.kmp.basic.TabRowDefaults as MiuixTabRowDefaults
import top.yukonga.miuix.kmp.basic.TextField as MiuixTextField

/**
 * Dual-engine UI primitives:
 *  - Enable Liquid Glass = ON  -> AndroidLiquidGlass components
 *  - Enable Liquid Glass = OFF -> 100% native Miuix 0.9.0 components
 * Every screen stays written once while switching engines live without restart.
 */

@Composable
fun HyperionCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    // Single Column node keeps child animations & state alive across live Liquid Glass <-> Miuix switches.
    val colors = LocalHyperionColors.current
    val liquidGlass = LocalLiquidGlassEnabled.current
    val frosted = LocalFrostedGlassEnabled.current
    val amoled = LocalAmoledEnabled.current
    val settings = LocalAppSettings.current
    val bgBackdrop = LocalAppBackdrop.current
    val shape = remember { RoundedRectangle(24.dp) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(
                when {
                    liquidGlass || frosted -> Modifier
                        .drawBackdrop(
                            backdrop = bgBackdrop,
                            shape = { shape },
                            effects = {
                                vibrancy()
                                val cBright = if (frosted) settings.frostedBrightness else settings.glassBrightness
                                val cSat = if (frosted) settings.frostedSaturation else settings.glassSaturation
                                if (cBright != 0f || cSat != 1f) {
                                    colorControls(
                                        brightness = cBright,
                                        saturation = cSat,
                                    )
                                }
                                val cBlurDp = if (frosted) settings.frostedBlurDp else settings.glassBlurDp
                                if (cBlurDp > 0.1f) {
                                    blur(cBlurDp.dp.toPx())
                                }
                                val lh = settings.glassLensHeightDp
                                val la = settings.glassLensAmountDp * 0.75f
                                if (liquidGlass && lh > 0.1f && la > 0.1f) {
                                    lens(
                                        lh.dp.toPx(),
                                        la.dp.toPx(),
                                        depthEffect = settings.glassDepthEffect,
                                        chromaticAberration = settings.glassChromaticAberration,
                                    )
                                }
                            },
                            highlight = { Highlight.Default.copy(alpha = if (liquidGlass) 1f else 0f) },
                            shadow = {
                                Shadow(
                                    radius = if (frosted && !liquidGlass) 8.dp else 12.dp,
                                    color = Color.Black.copy(alpha = if (colors.isLight) 0.08f else 0.30f),
                                )
                            },
                            onDrawSurface = { drawRect(colors.cardSurface) },
                        )
                        .border(
                            width = if (frosted || amoled) 1.dp else 0.75.dp,
                            color = colors.cardBorder,
                            shape = shape,
                        )
                    else -> Modifier
                        .then(
                            if (colors.isLight && amoled) {
                                Modifier
                            } else {
                                Modifier
                            }
                        )
                        .clip(shape)
                        .background(colors.cardSurface, shape)
                        .then(
                            if (amoled) {
                                Modifier.border(
                                    width = 1.dp,
                                    color = colors.cardBorder,
                                    shape = shape,
                                )
                            } else {
                                Modifier
                            }
                        )
                }
            )
            .padding(vertical = 4.dp),
        content = content,
    )
}

private val sessionExpandedCards = mutableStateMapOf<String, Boolean>()

fun setHyperionCardExpanded(stateKey: String, expanded: Boolean) {
    sessionExpandedCards[stateKey] = expanded
}

@Composable
fun HyperionCollapsibleCard(
    title: String,
    subtitle: String? = null,
    initiallyExpanded: Boolean = false,
    modifier: Modifier = Modifier,
    stateKey: String? = null,
    onExpandedChange: ((Boolean) -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    // Single tree across both engines so expanded state AND inner AnimatedVisibility animate cleanly.
    // Persists in memory across screen navigation until the app is freshly launched.
    val colors = LocalHyperionColors.current
    val view = LocalView.current
    val haptics = LocalHapticsEnabled.current
    val sound = LocalTouchSoundsEnabled.current
    val cardKey = stateKey ?: title
    val expanded = sessionExpandedCards[cardKey] ?: initiallyExpanded
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "card_chevron",
    )
    // Keep animateContentSize on inner container (NOT on the drawBackdrop card) to avoid 1-frame backdrop flicker
    HyperionCard(modifier = modifier) {
        Column(modifier = Modifier.fillMaxWidth().animateContentSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedRectangle(20.dp))
                .clickable {
                    performClickHaptic(view, haptics)
                    playClickSound(view, sound)
                    val next = !expanded
                    sessionExpandedCards[cardKey] = next
                    onExpandedChange?.invoke(next)
                }
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                BasicText(
                    text = title,
                    style = TextStyle(
                        color = colors.content,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    BasicText(
                        text = subtitle,
                        style = TextStyle(
                            color = colors.contentSecondary,
                            fontSize = 12.sp,
                        ),
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Rounded.ExpandMore,
                contentDescription = if (expanded) "Collapse" else "Expand",
                tint = colors.contentSecondary,
                modifier = Modifier
                    .size(22.dp)
                    .rotate(rotation),
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(240)) + fadeIn(tween(200)),
            exit = shrinkVertically(tween(200)) + fadeOut(tween(160)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 18.dp, bottom = 14.dp),
                content = content,
            )
        }
        }
    }
}

private fun rubberBandOffset(raw: Float, limit: Float, resistance: Float = 0.52f): Float {
    if (limit <= 0f || raw == 0f) return 0f
    val damped = limit * (1f - 1f / (1f + kotlin.math.abs(raw) * resistance / limit))
    return if (raw < 0f) -damped else damped
}

private fun inverseRubberBand(offset: Float, limit: Float, resistance: Float = 0.52f): Float {
    if (limit <= 0f || offset == 0f) return 0f
    val absOff = kotlin.math.abs(offset).coerceAtMost(limit * 0.995f)
    val raw = limit * (absOff / (limit - absOff)) / resistance
    return if (offset < 0f) -raw else raw
}

/**
 * Scrollable column with iOS/HyperOS-style dual-edge elastic rubber-band stretch
 * that works even when content fits entirely on screen (scrollState.maxValue == 0).
 */
@Composable
fun HyperionElasticColumn(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(10.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val view = LocalView.current
    val hapticsEnabled by rememberUpdatedState(LocalHapticsEnabled.current)
    val scrollState = rememberScrollState()
    val offsetPx = remember { mutableFloatStateOf(0f) }
    var springJob by remember { mutableStateOf<Job?>(null) }
    val maxStretchPx = with(density) { 165.dp.toPx() }
    val hapticThresholdPx = with(density) { 26.dp.toPx() }

    val connection = remember(scope, maxStretchPx, hapticThresholdPx) {
        var edgeHapticFired = false
        var rawDrag = 0f
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                val cur = offsetPx.floatValue
                if (cur == 0f || available.y == 0f) return Offset.Zero
                val pullingBack = (cur > 0f && available.y < 0f) || (cur < 0f && available.y > 0f)
                if (!pullingBack) return Offset.Zero
                springJob?.cancel()
                if (rawDrag == 0f) rawDrag = inverseRubberBand(cur, maxStretchPx)
                val nextRaw = rawDrag + available.y
                val clampedRaw = if (cur > 0f) nextRaw.coerceAtLeast(0f) else nextRaw.coerceAtMost(0f)
                val next = rubberBandOffset(clampedRaw, maxStretchPx)
                rawDrag = clampedRaw
                if (next == 0f) {
                    rawDrag = 0f
                    edgeHapticFired = false
                }
                offsetPx.floatValue = next
                return Offset(0f, available.y)
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (source != NestedScrollSource.UserInput || available.y == 0f) return Offset.Zero
                springJob?.cancel()
                if (rawDrag == 0f && offsetPx.floatValue != 0f) {
                    rawDrag = inverseRubberBand(offsetPx.floatValue, maxStretchPx)
                }
                rawDrag += available.y
                val next = rubberBandOffset(rawDrag, maxStretchPx)
                if (!edgeHapticFired && kotlin.math.abs(next) >= hapticThresholdPx) {
                    edgeHapticFired = true
                    performEdgeHaptic(view, hapticsEnabled)
                }
                offsetPx.floatValue = next
                return Offset(0f, available.y)
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                edgeHapticFired = false
                rawDrag = 0f
                val start = offsetPx.floatValue
                if (start != 0f) {
                    springJob?.cancel()
                    springJob = scope.launch {
                        Animatable(start).animateTo(
                            targetValue = 0f,
                            animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
                        ) {
                            offsetPx.floatValue = value
                        }
                    }
                }
                return Velocity.Zero
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(connection),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .graphicsLayer { translationY = offsetPx.floatValue }
                .padding(contentPadding),
            verticalArrangement = verticalArrangement,
            content = content,
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .hyperionVerticalScrollbar(
                    scrollState = scrollState,
                    topPadding = contentPadding.calculateTopPadding(),
                    bottomPadding = contentPadding.calculateBottomPadding(),
                    overscrollProvider = { offsetPx.floatValue },
                ),
        )
    }
}

@Composable
fun HyperionSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    label: String,
    valueLabel: String,
    accent: Color = Color.Unspecified,
    modifier: Modifier = Modifier,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    val colors = LocalHyperionColors.current
    // Sliders belong to the toggle color category everywhere
    val sliderColor = colors.toggle
    val frosted = LocalFrostedGlassEnabled.current
    val liquidGlass = LocalLiquidGlassEnabled.current
    val settings = LocalAppSettings.current
    val amoled = LocalAmoledEnabled.current
    val backdrop = LocalAppBackdrop.current
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val density = LocalDensity.current

    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val frac = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val trackBg = when {
        liquidGlass && colors.isLight -> Color.Black.copy(alpha = 0.12f)
        liquidGlass && !colors.isLight -> Color.White.copy(alpha = 0.18f)
        frosted && colors.isLight -> Color.Black.copy(alpha = 0.14f)
        frosted && !colors.isLight -> Color.White.copy(alpha = 0.22f)
        colors.isLight -> Color(0xFFD8D8DC)
        amoled -> Color(0xFF26262C)
        else -> Color(0xFF3A3A3E)
    }

    var pressed by remember { mutableStateOf(false) }
    val pressProgress by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "slider_thumb_press",
    )

    val curOnChange by rememberUpdatedState(onValueChange)
    val curOnFinished by rememberUpdatedState(onValueChangeFinished)
    val curStart by rememberUpdatedState(valueRange.start)
    val curSpan by rememberUpdatedState(span)
    val curHaptics by rememberUpdatedState(hapticsEnabled)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                text = label,
                style = TextStyle(colors.content, 14.5.sp, FontWeight.SemiBold),
            )
            BasicText(
                text = valueLabel,
                style = TextStyle(sliderColor, 12.5.sp, FontWeight.SemiBold, fontFamily = FontFamily.Monospace),
            )
        }
        if (liquidGlass) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                val thumbW = 38.dp
                val thumbH = 24.dp
                val trackH = 8.dp
                val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
                val thumbPx = with(density) { thumbW.toPx() }
                val usablePx = (widthPx - thumbPx).coerceAtLeast(1f)

                fun emitFromX(x: Float, lastBucket: Int): Int {
                    val f = ((x - thumbPx / 2f) / usablePx).coerceIn(0f, 1f)
                    val bucket = (f * 10f).roundToInt()
                    if (bucket != lastBucket) {
                        performLightToggleHaptic(view, f > 0.01f, curHaptics)
                    }
                    curOnChange(curStart + f * curSpan)
                    return bucket
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(thumbPx, usablePx) {
                            detectTapGestures { offset ->
                                emitFromX(offset.x, -1)
                                curOnFinished?.invoke()
                            }
                        }
                        .pointerInput(thumbPx, usablePx) {
                            var lastBucket = -1
                            detectHorizontalDragGestures(
                                onDragStart = { start ->
                                    pressed = true
                                    lastBucket = emitFromX(start.x, -1)
                                },
                                onHorizontalDrag = { change, _ ->
                                    change.consume()
                                    lastBucket = emitFromX(change.position.x, lastBucket)
                                },
                                onDragEnd = {
                                    pressed = false
                                    curOnFinished?.invoke()
                                },
                                onDragCancel = {
                                    pressed = false
                                    curOnFinished?.invoke()
                                },
                            )
                        },
                    contentAlignment = Alignment.CenterStart,
                ) {
                    // Track bar (translucent glass bar in Liquid Glass mode)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(trackH)
                            .clip(CircleShape)
                            .background(trackBg, CircleShape)
                            .border(0.75.dp, colors.chromeBorder.copy(alpha = 0.45f), CircleShape),
                    )
                    // Active filled track bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(frac.coerceAtLeast(0.03f))
                            .height(trackH)
                            .clip(CircleShape)
                            .background(sliderColor, CircleShape),
                    )
                    // Head chip / thumb
                    Box(
                        modifier = Modifier
                            .graphicsLayer {
                                translationX = usablePx * frac
                                val sx = lerp(1f, 1.18f, pressProgress)
                                val sy = lerp(1f, 1.24f, pressProgress)
                                scaleX = sx
                                scaleY = sy
                            }
                            .size(width = thumbW, height = thumbH)
                            .drawBackdrop(
                                backdrop = backdrop,
                                shape = { Capsule() },
                                effects = {
                                    vibrancy()
                                    val thumbLh = settings.glassLensHeightDp * 0.667f
                                    val thumbLa = settings.glassLensAmountDp * 0.667f
                                    if (pressProgress > 0.005f && thumbLh > 0.1f && thumbLa > 0.1f) {
                                        lens(
                                            thumbLh.dp.toPx() * pressProgress,
                                            thumbLa.dp.toPx() * pressProgress,
                                            depthEffect = settings.glassDepthEffect,
                                            chromaticAberration = settings.glassChromaticAberration,
                                        )
                                    }
                                },
                                highlight = { Highlight.Default },
                                shadow = {
                                    Shadow(
                                        radius = lerp(6f, 12f, pressProgress).dp,
                                        color = Color.Black.copy(alpha = if (colors.isLight) 0.16f else 0.42f),
                                    )
                                },
                                onDrawSurface = {
                                    drawRect(Color.White.copy(alpha = lerp(0.96f, 0.22f, pressProgress)))
                                },
                            )
                            .border(
                                width = 0.75.dp,
                                color = if (colors.isLight) Color.Black.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.35f),
                                shape = Capsule(),
                            ),
                    )
                }
            }
        } else {
            // Native Miuix v0.9.0 thick volume-style slider with inner draggable thumb ball & stepped haptics
            val lastHapticBucket = remember { intArrayOf(-1) }
            MiuixSlider(
                value = value,
                onValueChange = { next ->
                    val nextFrac = ((next - valueRange.start) / span).coerceIn(0f, 1f)
                    val bucket = (nextFrac * 10f).roundToInt()
                    if (bucket != lastHapticBucket[0]) {
                        lastHapticBucket[0] = bucket
                        performLightToggleHaptic(view, nextFrac > 0.01f, curHaptics)
                    }
                    curOnChange(next)
                },
                modifier = Modifier.fillMaxWidth(),
                valueRange = valueRange,
                onValueChangeFinished = {
                    lastHapticBucket[0] = -1
                    curOnFinished?.invoke()
                },
                height = MiuixSliderDefaults.MinHeight,
                colors = MiuixSliderDefaults.sliderColors(
                    foregroundColor = sliderColor,
                    backgroundColor = trackBg,
                    thumbColor = Color.White,
                ),
                hapticEffect = MiuixSliderDefaults.SliderHapticEffect.Edge,
            )
        }
    }
}

@Composable
fun HyperionSectionTitle(
    title: String,
    modifier: Modifier = Modifier,
) {
    if (LocalLiquidGlassEnabled.current) {
        LiquidSectionTitle(title = title, modifier = modifier)
    } else {
        val colors = LocalHyperionColors.current
        MiuixSmallTitle(
            text = title,
            modifier = modifier.padding(top = 8.dp, bottom = 2.dp),
            textColor = colors.contentSecondary,
        )
    }
}

@Composable
fun HyperionDivider(modifier: Modifier = Modifier) {
    if (LocalLiquidGlassEnabled.current) {
        LiquidDivider(modifier)
    } else {
        val colors = LocalHyperionColors.current
        MiuixHorizontalDivider(
            modifier = modifier.padding(horizontal = 18.dp),
            thickness = 0.75.dp,
            color = colors.divider,
        )
    }
}

@Composable
fun HyperionBadge(label: String, color: Color, modifier: Modifier = Modifier) =
    LiquidBadge(label = label, color = color, modifier = modifier)

@Composable
fun HyperionInfoRow(
    label: String,
    value: String,
    valueColor: Color = Color.Unspecified,
    modifier: Modifier = Modifier,
) = LiquidInfoRow(label = label, value = value, valueColor = valueColor, modifier = modifier)

@Composable
fun HyperionToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop = LocalAppBackdrop.current,
    enabled: Boolean = true,
    accentColor: Color = Color.Unspecified,
) {
    val colors = LocalHyperionColors.current
    val resolvedAccent = if (accentColor.isSpecified) accentColor else colors.toggle
    if (LocalLiquidGlassEnabled.current) {
        LiquidToggle(
            checked = checked,
            onCheckedChange = onCheckedChange,
            backdrop = backdrop,
            modifier = modifier,
            enabled = enabled,
            accentColor = resolvedAccent,
        )
    } else {
        val view = LocalView.current
        val density = LocalDensity.current
        val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
        val haptics = LocalHapticsEnabled.current
        val sound = LocalTouchSoundsEnabled.current
        val curChecked by rememberUpdatedState(checked)
        val curOnChange by rememberUpdatedState(onCheckedChange)
        val curEnabled by rememberUpdatedState(enabled)
        val curHaptics by rememberUpdatedState(haptics)
        val curSound by rememberUpdatedState(sound)

        val uncheckedTrackColor = if (colors.isLight) Color(0xFFD1D1D6) else Color(0xFF39393D)
        val trackW = 50.dp
        val trackH = 28.dp
        val thumbPad = 3.dp
        val thumbBase = 22.dp
        val travelPx = with(density) { (trackW - thumbBase - thumbPad * 2).toPx() }.coerceAtLeast(1f)

        val scope = rememberCoroutineScope()
        var dragging by remember { mutableStateOf(false) }
        var dragFraction by remember { mutableFloatStateOf(if (checked) 1f else 0f) }
        // Single Animatable keeps thumb strictly at the lifted position with zero snap-back glitch
        val thumbAnim = remember { Animatable(if (checked) 1f else 0f) }
        LaunchedEffect(checked) {
            if (!dragging) {
                thumbAnim.animateTo(
                    targetValue = if (checked) 1f else 0f,
                    animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow),
                )
            }
        }
        val visualFraction = thumbAnim.value.coerceIn(0f, 1f)
        // Live continuous color blend between grey and active toggle color while dragging or animating
        val trackColor = androidx.compose.ui.graphics.lerp(uncheckedTrackColor, resolvedAccent, visualFraction)
        val thumbWidth = thumbBase
        val maxOffsetPx = with(density) { (trackW - thumbBase - thumbPad * 2).toPx() }.coerceAtLeast(0f)

        Box(
            modifier = modifier
                .size(width = trackW, height = trackH)
                .alpha(if (enabled) 1f else 0.45f)
                .clip(CircleShape)
                .background(trackColor, CircleShape)
                .pointerInput(isLtr, travelPx) {
                    detectTapGestures {
                        if (!curEnabled) return@detectTapGestures
                        val next = !curChecked
                        performLightToggleHaptic(view, next, curHaptics)
                        playClickSound(view, curSound)
                        curOnChange(next)
                        scope.launch {
                            thumbAnim.animateTo(
                                targetValue = if (next) 1f else 0f,
                                animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow),
                            )
                        }
                    }
                }
                .pointerInput(isLtr, travelPx) {
                    detectHorizontalDragGestures(
                        onDragStart = {
                            if (!curEnabled) return@detectHorizontalDragGestures
                            dragging = true
                            dragFraction = thumbAnim.value.coerceIn(0f, 1f)
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            if (!dragging || !curEnabled) return@detectHorizontalDragGestures
                            change.consume()
                            val delta = (dragAmount / travelPx) * if (isLtr) 1f else -1f
                            val next = (dragFraction + delta).coerceIn(0f, 1f)
                            dragFraction = next
                            scope.launch { thumbAnim.snapTo(next) }
                        },
                        onDragEnd = {
                            if (!dragging) return@detectHorizontalDragGestures
                            val desired = dragFraction >= 0.5f
                            val target = if (desired) 1f else 0f
                            dragging = false
                            if (desired != curChecked) {
                                performLightToggleHaptic(view, desired, curHaptics)
                                playClickSound(view, curSound)
                                curOnChange(desired)
                            }
                            scope.launch {
                                thumbAnim.animateTo(
                                    targetValue = target,
                                    animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow),
                                )
                            }
                        },
                        onDragCancel = {
                            dragging = false
                            val target = if (curChecked) 1f else 0f
                            scope.launch {
                                thumbAnim.animateTo(
                                    targetValue = target,
                                    animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow),
                                )
                            }
                        },
                    )
                }
                .padding(thumbPad),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        translationX = maxOffsetPx * visualFraction * if (isLtr) 1f else -1f
                    }
                    .size(width = thumbWidth, height = thumbBase)
                    .shadow(
                        elevation = 2.dp,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = 0.18f),
                        spotColor = Color.Black.copy(alpha = 0.18f),
                    )
                    .background(Color.White, CircleShape),
            )
        }
    }
}

@Composable
fun HyperionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop = LocalAppBackdrop.current,
    enabled: Boolean = true,
    tint: Color = Color.Unspecified,
    height: Dp = 44.dp,
    content: @Composable RowScope.() -> Unit,
) {
    val view = LocalView.current
    val haptics = LocalHapticsEnabled.current
    val sound = LocalTouchSoundsEnabled.current
    val hapticClick = {
        performClickHaptic(view, haptics)
        playClickSound(view, sound)
        onClick()
    }
    if (LocalLiquidGlassEnabled.current) {
        LiquidButton(
            onClick = hapticClick,
            backdrop = backdrop,
            modifier = modifier,
            enabled = enabled,
            tint = tint,
            height = height,
            content = content,
        )
    } else {
        val colors = LocalHyperionColors.current
        val frosted = LocalFrostedGlassEnabled.current
        val amoled = LocalAmoledEnabled.current
        val settings = LocalAppSettings.current
        val fAlpha = settings.frostedTintAlpha.coerceIn(0.10f, 0.90f)
        val bg = when {
            tint.isSpecified -> tint
            frosted && colors.isLight -> Color.White.copy(alpha = (fAlpha + 0.06f).coerceIn(0.12f, 0.92f))
            frosted && !colors.isLight -> Color(0xFF282A33).copy(alpha = fAlpha)
            amoled -> Color(0xFF141418)
            colors.isLight -> Color(0xFFE5E5EA)
            else -> Color(0xFF2C2C2E)
        }
        val useBackdrop = frosted && !tint.isSpecified
        val fg = if (tint.isSpecified) contrastOn(bg) else colors.content
        MiuixButton(
            onClick = hapticClick,
            modifier = modifier
                .alpha(if (enabled) 1f else 0.55f)
                .then(
                    if (useBackdrop) {
                        Modifier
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
                                onDrawSurface = { drawRect(bg) },
                            )
                            .border(0.75.dp, colors.cardBorder, CircleShape)
                    } else if (amoled && !tint.isSpecified) {
                        Modifier.border(0.75.dp, colors.cardBorder, CircleShape)
                    } else {
                        Modifier
                    }
                ),
            enabled = enabled,
            cornerRadius = height / 2,
            minWidth = 0.dp,
            minHeight = height,
            colors = MiuixButtonDefaults.buttonColors(
                color = if (useBackdrop) Color.Transparent else bg,
                disabledColor = if (useBackdrop) Color.Transparent else bg.copy(alpha = 0.5f),
                contentColor = fg,
                disabledContentColor = fg.copy(alpha = 0.6f),
            ),
            insideMargin = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            content = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                    content = content,
                )
            },
        )
    }
}

@Composable
fun HyperionIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val view = LocalView.current
    val haptics = LocalHapticsEnabled.current
    val sound = LocalTouchSoundsEnabled.current
    val hapticClick = {
        performClickHaptic(view, haptics)
        playClickSound(view, sound)
        onClick()
    }
    if (LocalLiquidGlassEnabled.current) {
        LiquidIconButton(
            onClick = hapticClick,
            modifier = modifier,
            size = size,
            enabled = enabled,
            content = content,
        )
    } else {
        val colors = LocalHyperionColors.current
        val frosted = LocalFrostedGlassEnabled.current
        val amoled = LocalAmoledEnabled.current
        val settings = LocalAppSettings.current
        val bgBackdrop = LocalAppBackdrop.current
        val fAlpha = settings.frostedTintAlpha.coerceIn(0.10f, 0.90f)
        val bg = when {
            frosted && colors.isLight -> Color.White.copy(alpha = (fAlpha + 0.02f).coerceIn(0.10f, 0.92f))
            frosted && !colors.isLight -> Color(0xFF282A33).copy(alpha = (fAlpha - 0.02f).coerceIn(0.10f, 0.90f))
            amoled -> Color(0xFF141418)
            colors.isLight -> Color(0xFFEBEBF0)
            else -> Color(0xFF2C2C2E)
        }
        MiuixIconButton(
            onClick = hapticClick,
            modifier = modifier.then(
                when {
                    frosted -> Modifier
                        .drawBackdrop(
                            backdrop = bgBackdrop,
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
                            onDrawSurface = { drawRect(bg) },
                        )
                        .border(0.75.dp, colors.cardBorder, CircleShape)
                    amoled -> Modifier.border(0.75.dp, colors.cardBorder, CircleShape)
                    else -> Modifier
                }
            ),
            enabled = enabled,
            backgroundColor = if (frosted) Color.Transparent else bg,
            cornerRadius = size / 2,
            minHeight = size,
            minWidth = size,
            content = {
                Box(
                    modifier = Modifier.size(size),
                    contentAlignment = Alignment.Center,
                    content = content,
                )
            },
        )
    }
}

@Composable
fun HyperionTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    monospace: Boolean = false,
    isPassword: Boolean = false,
    singleLine: Boolean = true,
) {
    if (LocalLiquidGlassEnabled.current) {
        LiquidTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = placeholder,
            modifier = modifier,
            enabled = enabled,
            monospace = monospace,
            isPassword = isPassword,
            singleLine = singleLine,
        )
    } else {
        val colors = LocalHyperionColors.current
        val frosted = LocalFrostedGlassEnabled.current
        val amoled = LocalAmoledEnabled.current
        MiuixTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier
                .fillMaxWidth()
                .then(
                    if (frosted || amoled) Modifier.border(0.75.dp, colors.cardBorder, RoundedRectangle(16.dp))
                    else Modifier
                ),
            insideMargin = DpSize(14.dp, 12.dp),
            backgroundColor = colors.fieldSurface,
            cornerRadius = 16.dp,
            label = placeholder,
            labelColor = colors.contentSecondary,
            useLabelAsPlaceholder = true,
            enabled = enabled,
            textStyle = TextStyle(
                color = colors.content,
                fontSize = 13.5.sp,
                fontFamily = if (monospace) FontFamily.Monospace else FontFamily.Default,
            ),
            singleLine = singleLine,
            visualTransformation = if (isPassword) {
                PasswordVisualTransformation()
            } else {
                VisualTransformation.None
            },
        )
    }
}

@Composable
fun HyperionRadioRow(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    monospace: Boolean = false,
) {
    if (LocalLiquidGlassEnabled.current) {
        LiquidRadioRow(
            selected = selected,
            label = label,
            onClick = onClick,
            modifier = modifier,
            monospace = monospace,
        )
    } else {
        val colors = LocalHyperionColors.current
        val view = LocalView.current
        val haptics = LocalHapticsEnabled.current
        val sound = LocalTouchSoundsEnabled.current
        val unselectedBorder = if (colors.isLight) Color.Black.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.42f)
        val fill by animateColorAsState(
            targetValue = if (selected) colors.toggle else Color.Transparent,
            label = "miuix_radio_fill",
        )
        val borderColor by animateColorAsState(
            targetValue = if (selected) colors.toggle else unselectedBorder,
            label = "miuix_radio_border",
        )
        Row(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedRectangle(14.dp))
                .clickable(role = Role.RadioButton) {
                    performClickHaptic(view, haptics)
                    playClickSound(view, sound)
                    onClick()
                }
                .padding(horizontal = 6.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .background(fill, CircleShape)
                    .border(width = 1.5.dp, color = borderColor, shape = CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = contrastOn(colors.toggle),
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
            BasicText(
                text = label,
                style = TextStyle(
                    color = colors.content,
                    fontSize = 13.5.sp,
                    fontFamily = if (monospace) FontFamily.Monospace else FontFamily.Default,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                ),
            )
        }
    }
}

@Composable
fun HyperionCheckboxRow(
    checked: Boolean,
    label: String,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    if (LocalLiquidGlassEnabled.current) {
        LiquidCheckboxRow(
            checked = checked,
            label = label,
            onCheckedChange = onCheckedChange,
            modifier = modifier,
            enabled = enabled,
        )
    } else {
        val colors = LocalHyperionColors.current
        val view = LocalView.current
        val haptics = LocalHapticsEnabled.current
        val sound = LocalTouchSoundsEnabled.current
        val uncheckedBg = if (colors.isLight) Color(0xFFD1D1D6) else Color(0xFF39393D)
        Row(
            modifier = modifier
                .fillMaxWidth()
                .alpha(if (enabled) 1f else 0.45f)
                .clip(RoundedRectangle(14.dp))
                .clickable(enabled = enabled, role = Role.Checkbox) {
                    val next = !checked
                    performLightToggleHaptic(view, next, haptics)
                    playClickSound(view, sound)
                    onCheckedChange(next)
                }
                .padding(horizontal = 4.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CompositionLocalProvider(LocalHapticFeedback provides NoOpHapticFeedback) {
                MiuixCheckbox(
                    state = ToggleableState(checked),
                    onClick = {
                        val next = !checked
                        performLightToggleHaptic(view, next, haptics)
                        playClickSound(view, sound)
                        onCheckedChange(next)
                    },
                    enabled = enabled,
                    colors = MiuixCheckboxDefaults.checkboxColors(
                        checkedForegroundColor = Color.White,
                        uncheckedForegroundColor = Color.Transparent,
                        disabledCheckedForegroundColor = Color.White.copy(alpha = 0.6f),
                        disabledUncheckedForegroundColor = Color.Transparent,
                        checkedBackgroundColor = colors.toggle,
                        uncheckedBackgroundColor = uncheckedBg,
                        disabledCheckedBackgroundColor = colors.toggle.copy(alpha = 0.45f),
                        disabledUncheckedBackgroundColor = uncheckedBg.copy(alpha = 0.45f),
                    ),
                )
            }
            BasicText(
                text = label,
                style = TextStyle(color = colors.content, fontSize = 13.5.sp),
            )
        }
    }
}

@Composable
fun HyperionSpinner(
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    strokeWidth: Dp = 2.dp,
    color: Color = Color.Unspecified,
) {
    if (LocalLiquidGlassEnabled.current) {
        LiquidSpinner(modifier = modifier, size = size, strokeWidth = strokeWidth, color = color)
    } else {
        val colors = LocalHyperionColors.current
        val resolved = if (color.isSpecified) color else colors.accent
        MiuixInfiniteProgressIndicator(
            modifier = modifier,
            color = resolved,
            size = size,
            strokeWidth = strokeWidth,
        )
    }
}

@Composable
fun HyperionPullToRefresh(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    topInset: Dp = 84.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    if (LocalLiquidGlassEnabled.current) {
        LiquidApplePullToRefresh(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = modifier,
            topInset = topInset,
            content = content,
        )
    } else {
        // Non-blocking Miuix-styled pull-to-refresh:
        // Shifts content down smoothly, centers Miuix InfiniteProgressIndicator in the revealed gap,
        // and NEVER blocks scrolling, tapping, or tab switching while refreshing.
        val colors = LocalHyperionColors.current
        val chromeState = LocalHyperionChromeState.current
        val density = LocalDensity.current
        val view = LocalView.current
        val hapticsEnabled = LocalHapticsEnabled.current
        val scope = rememberCoroutineScope()
        val curRefreshing by rememberUpdatedState(isRefreshing)
        val curOnRefresh by rememberUpdatedState(onRefresh)

        val triggerPx = with(density) { 68.dp.toPx() }
        val restingPx = with(density) { 56.dp.toPx() }
        val maxDragPx = with(density) { 148.dp.toPx() }
        val maxUpStretchPx = with(density) { 165.dp.toPx() }
        val upHapticThresholdPx = with(density) { 26.dp.toPx() }
        val pullOffset = remember { mutableFloatStateOf(0f) }
        val upOverscroll = remember { mutableFloatStateOf(0f) }
        var pullSpringJob by remember { mutableStateOf<Job?>(null) }
        var upSpringJob by remember { mutableStateOf<Job?>(null) }
        var refreshHoldActive by remember { mutableStateOf(false) }
        var crossedTrigger by remember { mutableStateOf(false) }
        val visualRefreshing = isRefreshing || refreshHoldActive

        LaunchedEffect(refreshHoldActive) {
            if (refreshHoldActive) {
                kotlinx.coroutines.delay(520L)
                refreshHoldActive = false
            }
        }

        LaunchedEffect(visualRefreshing) {
            pullSpringJob?.cancel()
            if (visualRefreshing) {
                chromeState?.show()
                crossedTrigger = true
                val start = pullOffset.floatValue
                pullSpringJob = launch {
                    Animatable(start).animateTo(
                        restingPx,
                        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
                    ) { pullOffset.floatValue = value }
                }
            } else {
                crossedTrigger = false
                val start = pullOffset.floatValue
                pullSpringJob = launch {
                    Animatable(start).animateTo(
                        0f,
                        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
                    ) { pullOffset.floatValue = value }
                }
            }
        }

        val nestedScroll = remember {
            var upEdgeHapticFired = false
            var rawDownDrag = 0f
            var rawUpDrag = 0f
            val upRes = 0.52f
            val downRes = 0.58f
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    if (source != NestedScrollSource.UserInput) return Offset.Zero
                    // Recover upward elastic stretch smoothly before pull-to-refresh
                    if (available.y > 0f && upOverscroll.floatValue < 0f) {
                        upSpringJob?.cancel()
                        val cur = upOverscroll.floatValue
                        if (rawUpDrag == 0f) rawUpDrag = inverseRubberBand(cur, maxUpStretchPx, upRes)
                        rawUpDrag = (rawUpDrag + available.y).coerceAtMost(0f)
                        val next = rubberBandOffset(rawUpDrag, maxUpStretchPx, upRes)
                        if (next == 0f) {
                            rawUpDrag = 0f
                            upEdgeHapticFired = false
                        }
                        upOverscroll.floatValue = next
                        return Offset(0f, available.y)
                    }
                    // Collapse pull offset smoothly when scrolling back up; never lock scrolling while refreshing
                    if (available.y < 0f && !curRefreshing && pullOffset.floatValue > 0f) {
                        pullSpringJob?.cancel()
                        val cur = pullOffset.floatValue
                        if (rawDownDrag == 0f) rawDownDrag = inverseRubberBand(cur, maxDragPx, downRes)
                        rawDownDrag = (rawDownDrag + available.y).coerceAtLeast(0f)
                        val next = rubberBandOffset(rawDownDrag, maxDragPx, downRes)
                        if (next == 0f) rawDownDrag = 0f
                        if (next < triggerPx * 0.85f) crossedTrigger = false
                        pullOffset.floatValue = next
                        return Offset(0f, available.y)
                    }
                    return Offset.Zero
                }

                override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: NestedScrollSource,
                ): Offset {
                    if (source != NestedScrollSource.UserInput) return Offset.Zero
                    if (available.y > 0f && !curRefreshing) {
                        pullSpringJob?.cancel()
                        chromeState?.show()
                        if (rawDownDrag == 0f && pullOffset.floatValue > 0f) {
                            rawDownDrag = inverseRubberBand(pullOffset.floatValue, maxDragPx, downRes)
                        }
                        rawDownDrag += available.y
                        val next = rubberBandOffset(rawDownDrag, maxDragPx, downRes)
                        if (next >= triggerPx && !crossedTrigger) {
                            crossedTrigger = true
                            performEdgeHaptic(view, hapticsEnabled)
                        }
                        pullOffset.floatValue = next
                        return Offset(0f, available.y)
                    }
                    if (available.y < 0f) {
                        upSpringJob?.cancel()
                        if (rawUpDrag == 0f && upOverscroll.floatValue < 0f) {
                            rawUpDrag = inverseRubberBand(upOverscroll.floatValue, maxUpStretchPx, upRes)
                        }
                        rawUpDrag += available.y
                        val next = rubberBandOffset(rawUpDrag, maxUpStretchPx, upRes)
                        if (!upEdgeHapticFired && kotlin.math.abs(next) >= upHapticThresholdPx) {
                            upEdgeHapticFired = true
                            performEdgeHaptic(view, hapticsEnabled)
                        }
                        upOverscroll.floatValue = next
                        return Offset(0f, available.y)
                    }
                    return Offset.Zero
                }

                override suspend fun onPreFling(available: Velocity): Velocity {
                    upEdgeHapticFired = false
                    rawDownDrag = 0f
                    rawUpDrag = 0f
                    if (!curRefreshing && pullOffset.floatValue > 0f) {
                        pullSpringJob?.cancel()
                        if (pullOffset.floatValue >= triggerPx) {
                            chromeState?.show()
                            refreshHoldActive = true
                            curOnRefresh()
                            val start = pullOffset.floatValue
                            pullSpringJob = scope.launch {
                                Animatable(start).animateTo(
                                    restingPx,
                                    spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
                                ) { pullOffset.floatValue = value }
                            }
                        } else {
                            val start = pullOffset.floatValue
                            pullSpringJob = scope.launch {
                                Animatable(start).animateTo(
                                    0f,
                                    spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
                                ) { pullOffset.floatValue = value }
                            }
                        }
                    }
                    return Velocity.Zero
                }

                override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                    upEdgeHapticFired = false
                    val start = upOverscroll.floatValue
                    if (start != 0f) {
                        upSpringJob?.cancel()
                        upSpringJob = scope.launch {
                            Animatable(start).animateTo(
                                targetValue = 0f,
                                animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
                            ) { upOverscroll.floatValue = value }
                        }
                    }
                    return Velocity.Zero
                }
            }
        }

        val curPull = pullOffset.floatValue
        val progress = (curPull / triggerPx).coerceIn(0f, 1f)
        val indicatorAlpha = ((progress - 0.18f) / 0.82f).coerceIn(0f, 1f)
        val showIndicator = curPull > 1f || visualRefreshing
        val circleSize = 24.dp
        val circleSizePx = with(density) { circleSize.toPx() }
        val indicatorY = ((restingPx - circleSizePx) / 2f).coerceAtLeast(with(density) { 4.dp.toPx() })
        val stretchExtraPx = (curPull - triggerPx).coerceIn(0f, maxDragPx - triggerPx)
        val totalIndicatorH = circleSize + with(density) { stretchExtraPx.toDp() }
        val ringColor = if (colors.isLight) colors.content.copy(alpha = 0.82f) else colors.content.copy(alpha = 0.90f)

        Box(modifier = modifier.fillMaxSize().nestedScroll(nestedScroll)) {
            CompositionLocalProvider(
                LocalHyperionOverscrollPx provides {
                    if (upOverscroll.floatValue < -0.5f) upOverscroll.floatValue else pullOffset.floatValue
                },
                LocalHyperionContentShiftPx provides { pullOffset.floatValue + upOverscroll.floatValue },
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { translationY = curPull + upOverscroll.floatValue },
                    content = content,
                )
            }
            if (showIndicator) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = topInset)
                        .graphicsLayer {
                            translationY = indicatorY
                            alpha = if (visualRefreshing) 1f else indicatorAlpha
                        }
                        .width(circleSize)
                        .height(if (visualRefreshing) circleSize else totalIndicatorH),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    if (visualRefreshing) {
                        // Single clean rotating Miuix refresh ring (no dual competing spinners)
                        MiuixSpinningRefreshRing(
                            color = ringColor,
                            size = circleSize,
                        )
                    } else {
                        // Miuix v0.9.0 pulling ring -> vertical stretching capsule ball past threshold
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeW = circleSize.toPx() / 10f
                            val radius = (circleSize.toPx() - strokeW) / 2f
                            val cx = size.width / 2f
                            val topY = radius + strokeW / 2f
                            if (curPull < triggerPx) {
                                val r = radius * (0.55f + 0.45f * progress)
                                drawCircle(
                                    color = ringColor,
                                    radius = r,
                                    center = Offset(cx, topY),
                                    style = Stroke(width = strokeW, cap = StrokeCap.Round),
                                )
                            } else {
                                val bottomY = topY + stretchExtraPx
                                drawArc(
                                    color = ringColor,
                                    startAngle = 180f,
                                    sweepAngle = 180f,
                                    useCenter = false,
                                    topLeft = Offset(cx - radius, topY - radius),
                                    size = Size(radius * 2f, radius * 2f),
                                    style = Stroke(width = strokeW, cap = StrokeCap.Round),
                                )
                                drawArc(
                                    color = ringColor,
                                    startAngle = 0f,
                                    sweepAngle = 180f,
                                    useCenter = false,
                                    topLeft = Offset(cx - radius, bottomY - radius),
                                    size = Size(radius * 2f, radius * 2f),
                                    style = Stroke(width = strokeW, cap = StrokeCap.Round),
                                )
                                drawLine(
                                    color = ringColor,
                                    start = Offset(cx - radius, topY),
                                    end = Offset(cx - radius, bottomY),
                                    strokeWidth = strokeW,
                                    cap = StrokeCap.Round,
                                )
                                drawLine(
                                    color = ringColor,
                                    start = Offset(cx + radius, topY),
                                    end = Offset(cx + radius, bottomY),
                                    strokeWidth = strokeW,
                                    cap = StrokeCap.Round,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiuixSpinningRefreshRing(
    color: Color,
    size: Dp,
) {
    val transition = androidx.compose.animation.core.rememberInfiniteTransition(label = "miuix_refresh_ring")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(
                durationMillis = 780,
                easing = androidx.compose.animation.core.LinearEasing,
            ),
            repeatMode = androidx.compose.animation.core.RepeatMode.Restart,
        ),
        label = "miuix_refresh_angle",
    )
    Canvas(modifier = Modifier.size(size)) {
        val px = size.toPx()
        val strokeW = px / 10f
        val outerR = (px - strokeW) / 2f
        val ballR = px / 8.5f
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        drawCircle(
            color = color,
            radius = outerR,
            center = Offset(cx, cy),
            style = Stroke(width = strokeW),
        )
        val orbitR = (outerR - strokeW / 2f - ballR - px * 0.045f).coerceAtLeast(0f)
        val rad = Math.toRadians((angle - 90f).toDouble())
        val bx = cx + (kotlin.math.cos(rad) * orbitR).toFloat()
        val by = cy + (kotlin.math.sin(rad) * orbitR).toFloat()
        drawCircle(
            color = color,
            radius = ballR,
            center = Offset(bx, by),
        )
    }
}

@Composable
fun HyperionSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val colors = LocalHyperionColors.current
    if (LocalLiquidGlassEnabled.current) {
        LiquidSegmentedTabs(
            options = options,
            selectedIndex = selectedIndex,
            onSelected = onSelected,
            backdrop = LocalAppBackdrop.current,
            accent = accent,
            modifier = modifier,
        )
    } else {
        MiuixDraggableSegmentedBar(
            options = options,
            selectedIndex = selectedIndex,
            onSelected = onSelected,
            accent = accent,
            modifier = modifier,
        )
    }
}

@Composable
private fun MiuixDraggableSegmentedBar(
    options: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val colors = LocalHyperionColors.current
    val frosted = LocalFrostedGlassEnabled.current
    val settings = LocalAppSettings.current
    val backdrop = LocalAppBackdrop.current
    val view = LocalView.current
    val density = LocalDensity.current
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val hapticsEnabled = LocalHapticsEnabled.current
    val soundEnabled = LocalTouchSoundsEnabled.current
    val scope = rememberCoroutineScope()
    val onAccent = contrastOn(accent)

    val count = options.size.coerceAtLeast(1)
    val safeIndex = selectedIndex.coerceIn(0, count - 1)
    val pos = remember(count) { Animatable(safeIndex.toFloat()) }
    var dragging by remember { mutableStateOf(false) }

    val curSafeIndex by rememberUpdatedState(safeIndex)
    val curOnSelected by rememberUpdatedState(onSelected)

    LaunchedEffect(safeIndex, dragging) {
        if (!dragging) {
            pos.animateTo(
                targetValue = safeIndex.toFloat(),
                animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
            )
        }
    }

    val pillScale by animateFloatAsState(
        targetValue = if (dragging) 1.045f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "miuix_seg_pill_scale",
    )
    val activeVisualIndex = if (dragging) pos.value.roundToInt().coerceIn(0, count - 1) else safeIndex

    // Outer track with 4.dp inset so inner active pill sits inside the bar edges (like homepage bar)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .then(
                if (frosted) {
                    Modifier.drawBackdrop(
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
                        onDrawSurface = { drawRect(colors.chromeSurface) },
                    )
                } else {
                    Modifier
                        .clip(CircleShape)
                        .background(colors.fieldSurface, CircleShape)
                }
            )
            .border(0.75.dp, colors.cardBorder, CircleShape)
            .padding(4.dp),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val slotWidth = maxWidth / count
            val totalWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
            val slotWidthPx = (totalWidthPx / count).coerceAtLeast(1f)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(count, slotWidthPx, isLtr) {
                        var lastTickIdx = curSafeIndex
                        detectHorizontalDragGestures(
                            onDragStart = { startOffset ->
                                val xEff = if (isLtr) startOffset.x else (totalWidthPx - startOffset.x)
                                val pillStart = pos.value * slotWidthPx
                                val pillEnd = pillStart + slotWidthPx
                                // Only start dragging when the user touches directly ON the active pill
                                if (xEff < pillStart || xEff > pillEnd) return@detectHorizontalDragGestures
                                dragging = true
                                lastTickIdx = pos.value.roundToInt().coerceIn(0, count - 1)
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                if (!dragging) return@detectHorizontalDragGestures
                                change.consume()
                                val delta = (dragAmount / slotWidthPx) * if (isLtr) 1f else -1f
                                val next = (pos.value + delta).coerceIn(0f, (count - 1).toFloat())
                                val hovered = next.roundToInt().coerceIn(0, count - 1)
                                if (hovered != lastTickIdx) {
                                    lastTickIdx = hovered
                                    performLightToggleHaptic(view, true, hapticsEnabled)
                                }
                                scope.launch { pos.snapTo(next) }
                            },
                            onDragEnd = {
                                if (!dragging) return@detectHorizontalDragGestures
                                dragging = false
                                val targetIdx = pos.value.roundToInt().coerceIn(0, count - 1)
                                scope.launch {
                                    pos.animateTo(
                                        targetValue = targetIdx.toFloat(),
                                        animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
                                    )
                                }
                                if (targetIdx != curSafeIndex) {
                                    playClickSound(view, soundEnabled)
                                    curOnSelected(targetIdx)
                                }
                            },
                            onDragCancel = {
                                dragging = false
                                scope.launch {
                                    pos.animateTo(
                                        targetValue = curSafeIndex.toFloat(),
                                        animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
                                    )
                                }
                            },
                        )
                    },
            ) {
                Box(
                    modifier = Modifier
                        .width(slotWidth)
                        .fillMaxHeight()
                        .graphicsLayer {
                            translationX = pos.value * slotWidthPx * if (isLtr) 1f else -1f
                        }
                        .clip(CircleShape)
                        .background(accent, CircleShape),
                )

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    options.forEachIndexed { index, label ->
                        val selected = index == activeVisualIndex
                        val textColor by animateColorAsState(
                            targetValue = if (selected) onAccent else colors.content,
                            label = "miuix_seg_text_color",
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = null,
                                    indication = null,
                                    role = Role.RadioButton,
                                ) {
                                    if (index != safeIndex) {
                                        performLightToggleHaptic(view, true, hapticsEnabled)
                                        playClickSound(view, soundEnabled)
                                        onSelected(index)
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
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HyperionDialog(
    title: String,
    onDismissRequest: () -> Unit,
    titleColor: Color = Color.Unspecified,
    icon: (@Composable () -> Unit)? = null,
    dismissOnBackdropClick: Boolean = true,
    scrollable: Boolean = true,
    actions: @Composable RowScope.(dialogBackdrop: Backdrop) -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (LocalLiquidGlassEnabled.current) {
        LiquidDialog(
            title = title,
            onDismissRequest = onDismissRequest,
            titleColor = titleColor,
            icon = icon,
            dismissOnBackdropClick = dismissOnBackdropClick,
            scrollable = scrollable,
            actions = actions,
            content = content,
        )
    } else {
        // Same-window native-styled Miuix dialog (avoids Miuix 0.9.0 WindowDialog crash requiring LocalNavigationEventDispatcherOwner)
        val overlay = LocalLiquidOverlay.current
        val backdrop = LocalAppBackdrop.current
        val key = remember { Any() }

        val curTitle by rememberUpdatedState(title)
        val curTitleColor by rememberUpdatedState(titleColor)
        val curIcon by rememberUpdatedState(icon)
        val curDismiss by rememberUpdatedState(onDismissRequest)
        val curBackdropDismiss by rememberUpdatedState(dismissOnBackdropClick)
        val curScrollable by rememberUpdatedState(scrollable)
        val curActions by rememberUpdatedState(actions)
        val curContent by rememberUpdatedState(content)

        val modalContent: @Composable () -> Unit = remember(key) {
            {
                val c = LocalHyperionColors.current
                val frosted = LocalFrostedGlassEnabled.current
                val settings = LocalAppSettings.current
                val amoled = LocalAmoledEnabled.current
                val dlgBgBackdrop = LocalDialogBackdrop.current
                val startPaneFraction = LocalDialogStartPaneFraction.current.coerceIn(0f, 0.6f)
                val tColor = if (curTitleColor.isSpecified) curTitleColor else c.content
                val dlgShape = RoundedRectangle(34.dp)
                BackHandler(onBack = { if (curBackdropDismiss) curDismiss() })
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(c.dimColor)
                        .clickable(
                            interactionSource = null,
                            indication = null,
                            onClick = { if (curBackdropDismiss) curDismiss() },
                        ),
                ) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        if (startPaneFraction > 0.01f) {
                            Spacer(modifier = Modifier.weight(startPaneFraction))
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f - startPaneFraction)
                                .fillMaxHeight()
                                .statusBarsPadding()
                                .navigationBarsPadding()
                                .imePadding()
                                .padding(horizontal = 20.dp, vertical = 28.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 520.dp)
                            .fillMaxWidth()
                            .then(
                                if (frosted) {
                                    Modifier
                                        .drawBackdrop(
                                            backdrop = dlgBgBackdrop,
                                            shape = { dlgShape },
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
                                            onDrawSurface = { drawRect(c.dialogSurface) },
                                        )
                                        .border(0.75.dp, c.cardBorder, dlgShape)
                                } else {
                                    Modifier
                                        .clip(dlgShape)
                                        .background(
                                            when {
                                                amoled -> Color(0xFF000000)
                                                c.isLight -> Color(0xFFFFFFFF)
                                                else -> Color(0xFF1E1E22)
                                            },
                                        )
                                        .then(
                                            if (amoled) Modifier.border(1.dp, c.cardBorder, dlgShape)
                                            else Modifier
                                        )
                                }
                            )
                            .clickable(interactionSource = null, indication = null, onClick = {})
                            .padding(24.dp),
                    ) {
                        curIcon?.let { ic ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) { ic() }
                        }
                        BasicText(
                            text = curTitle,
                            style = TextStyle(
                                color = tColor,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                        Spacer(Modifier.height(14.dp))
                        if (curScrollable) {
                            val dlgScrollState = rememberScrollState()
                            val dlgOverscroll = remember { mutableFloatStateOf(0f) }
                            val dlgScope = rememberCoroutineScope()
                            val dlgDensity = LocalDensity.current
                            val dlgLimitPx = with(dlgDensity) { 96.dp.toPx() }
                            var dlgSpring by remember { mutableStateOf<Job?>(null) }
                            val dlgConn = remember(dlgScope, dlgLimitPx) {
                                var raw = 0f
                                object : NestedScrollConnection {
                                    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                                        if (source != NestedScrollSource.UserInput) return Offset.Zero
                                        val cur = dlgOverscroll.floatValue
                                        if (cur == 0f || available.y == 0f) return Offset.Zero
                                        if (!((cur > 0f && available.y < 0f) || (cur < 0f && available.y > 0f))) return Offset.Zero
                                        dlgSpring?.cancel()
                                        if (raw == 0f) raw = inverseRubberBand(cur, dlgLimitPx)
                                        val nextRaw = if (cur > 0f) (raw + available.y).coerceAtLeast(0f) else (raw + available.y).coerceAtMost(0f)
                                        raw = nextRaw
                                        dlgOverscroll.floatValue = rubberBandOffset(raw, dlgLimitPx)
                                        if (dlgOverscroll.floatValue == 0f) raw = 0f
                                        return Offset(0f, available.y)
                                    }

                                    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                                        if (source != NestedScrollSource.UserInput || available.y == 0f) return Offset.Zero
                                        dlgSpring?.cancel()
                                        if (raw == 0f && dlgOverscroll.floatValue != 0f) raw = inverseRubberBand(dlgOverscroll.floatValue, dlgLimitPx)
                                        raw += available.y
                                        dlgOverscroll.floatValue = rubberBandOffset(raw, dlgLimitPx)
                                        return Offset(0f, available.y)
                                    }

                                    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                                        raw = 0f
                                        val s = dlgOverscroll.floatValue
                                        if (s != 0f) {
                                            dlgSpring?.cancel()
                                            dlgSpring = dlgScope.launch {
                                                Animatable(s).animateTo(0f, spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)) {
                                                    dlgOverscroll.floatValue = value
                                                }
                                            }
                                        }
                                        return Velocity.Zero
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 380.dp)
                                    .nestedScroll(dlgConn)
                                    .hyperionVerticalScrollbar(
                                        dlgScrollState,
                                        topPadding = 2.dp,
                                        bottomPadding = 18.dp,
                                        endMargin = (-14).dp,
                                        overscrollProvider = { dlgOverscroll.floatValue },
                                    ),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .graphicsLayer { clip = true },
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .verticalScroll(dlgScrollState)
                                            .graphicsLayer { translationY = dlgOverscroll.floatValue }
                                            .padding(bottom = 18.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        content = curContent,
                                    )
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 380.dp)
                                    .padding(bottom = 18.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                content = curContent,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            curActions(backdrop)
                        }
                    }
                        }
                    }
                }
            }
        }
        if (overlay != null) {
            DisposableEffect(overlay, key) {
                overlay.show(key, modalContent)
                onDispose { overlay.dismiss(key) }
            }
        } else {
            modalContent()
        }
    }
}

@Composable
fun HyperionResultDialog(
    title: String,
    message: String,
    accent: Color,
    onDismiss: () -> Unit,
) {
    if (LocalLiquidGlassEnabled.current) {
        LiquidResultDialog(title = title, message = message, accent = accent, onDismiss = onDismiss)
    } else {
        val colors = LocalHyperionColors.current
        val strings = LocalHyperionStrings.current
        HyperionDialog(
            title = title,
            titleColor = accent,
            onDismissRequest = onDismiss,
            actions = { dlgBackdrop ->
                HyperionButton(
                    onClick = onDismiss,
                    backdrop = dlgBackdrop,
                    tint = colors.button,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    BasicText(
                        text = strings.ok,
                        style = TextStyle(contrastOn(colors.button), 14.5.sp, FontWeight.SemiBold),
                    )
                }
            },
        ) {
            BasicText(
                text = message,
                style = TextStyle(
                    color = colors.content,
                    fontSize = 12.5.sp,
                    fontFamily = FontFamily.Monospace,
                    lineHeight = 18.sp,
                ),
            )
        }
    }
}
