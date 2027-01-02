package io.github.ayankarmakar913.hyperion.ui.glass

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.emptyBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import com.kyant.shapes.RoundedRectangle
import io.github.ayankarmakar913.hyperion.data.WallpaperRepository
import androidx.compose.ui.input.nestedscroll.nestedScroll
import io.github.ayankarmakar913.hyperion.ui.design.hyperionVerticalScrollbar
import io.github.ayankarmakar913.hyperion.ui.design.rememberScrollbarOverscroll
import io.github.ayankarmakar913.hyperion.ui.theme.LocalAppSettings
import io.github.ayankarmakar913.hyperion.ui.theme.LocalFrostedGlassEnabled
import io.github.ayankarmakar913.hyperion.ui.theme.LocalLiquidGlassEnabled
import io.github.ayankarmakar913.hyperion.ui.theme.contrastOn
import kotlin.math.roundToInt
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

@Immutable
data class HyperionGlassColors(
    val isLight: Boolean,
    val background: Color,
    val content: Color,
    val contentSecondary: Color,
    val accent: Color,
    val button: Color,
    val toggle: Color,
    val activeTab: Color,
    val green: Color,
    val amber: Color,
    val red: Color,
    val cardSurface: Color,
    val cardBorder: Color,
    val chromeSurface: Color,
    val chromeBorder: Color,
    val dialogSurface: Color,
    val fieldSurface: Color,
    val fieldBorder: Color,
    val dimColor: Color,
    val divider: Color,
)

val LightGlassColors = HyperionGlassColors(
    isLight = true,
    background = Color(0xFFFFFFFF),
    content = Color(0xFF000000),
    contentSecondary = Color(0xFF636366),
    accent = Color(0xFF007AFF),
    button = Color(0xFFFF9500),
    toggle = Color(0xFF34C759),
    activeTab = Color(0xFF007AFF),
    green = Color(0xFF34C759),
    amber = Color(0xFFD97706),
    red = Color(0xFFFF3B30),
    cardSurface = Color(0xFFF2F2F7),
    cardBorder = Color(0xFF000000).copy(alpha = 0.06f),
    chromeSurface = Color(0xFFFFFFFF).copy(alpha = 0.36f),
    chromeBorder = Color(0xFFFFFFFF).copy(alpha = 0.55f),
    dialogSurface = Color(0xFFFAFAFC).copy(alpha = 0.72f),
    fieldSurface = Color(0xFF000000).copy(alpha = 0.055f),
    fieldBorder = Color(0xFF000000).copy(alpha = 0.12f),
    dimColor = Color(0xFF000000).copy(alpha = 0.28f),
    divider = Color(0xFF000000).copy(alpha = 0.09f),
)

val DarkGlassColors = HyperionGlassColors(
    isLight = false,
    background = Color(0xFF111113),
    content = Color(0xFFFFFFFF),
    contentSecondary = Color(0xFF98989F),
    accent = Color(0xFF0A84FF),
    button = Color(0xFFFF9500),
    toggle = Color(0xFF30D158),
    activeTab = Color(0xFF0A84FF),
    green = Color(0xFF30D158),
    amber = Color(0xFFFFD60A),
    red = Color(0xFFFF453A),
    cardSurface = Color(0xFF1E1E22),
    cardBorder = Color(0xFFFFFFFF).copy(alpha = 0.10f),
    chromeSurface = Color(0xFF1C1C22).copy(alpha = 0.30f),
    chromeBorder = Color(0xFFFFFFFF).copy(alpha = 0.18f),
    dialogSurface = Color(0xFF1C1C1E).copy(alpha = 0.68f),
    fieldSurface = Color(0xFFFFFFFF).copy(alpha = 0.08f),
    fieldBorder = Color(0xFFFFFFFF).copy(alpha = 0.16f),
    dimColor = Color(0xFF000000).copy(alpha = 0.58f),
    divider = Color(0xFFFFFFFF).copy(alpha = 0.11f),
)

val LocalHyperionColors = compositionLocalOf { DarkGlassColors }
val LocalAppBackdrop = compositionLocalOf<Backdrop> { emptyBackdrop() }
val LocalDialogBackdrop = compositionLocalOf<Backdrop> { emptyBackdrop() }

class LiquidOverlayController {
    internal val entries = mutableStateMapOf<Any, @Composable () -> Unit>()

    fun show(key: Any, content: @Composable () -> Unit) {
        entries[key] = content
    }

    fun dismiss(key: Any) {
        entries.remove(key)
    }
}

val LocalLiquidOverlay = compositionLocalOf<LiquidOverlayController?> { null }

/** When > 0f (e.g. 0.38f on tablet dual-pane Settings), centers modals in the right pane. */
val LocalDialogStartPaneFraction = compositionLocalOf { 0f }

@Composable
fun LiquidOverlayHost(
    controller: LiquidOverlayController,
    modifier: Modifier = Modifier,
) {
    if (controller.entries.isNotEmpty()) {
        Box(modifier = modifier.fillMaxSize()) {
            controller.entries.forEach { (entryKey, entry) ->
                androidx.compose.runtime.key(entryKey) {
                    entry()
                }
            }
        }
    }
}

@Composable
fun LiquidGlassBackground(
    backdrop: LayerBackdrop,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val bg = LocalHyperionColors.current.background
    val settings = LocalAppSettings.current
    val context = LocalContext.current
    val activeFile = settings.activeWallpaperFile
    val blurBucket = settings.wallpaperBlur.coerceIn(0f, 30f).roundToInt().toFloat()

    val activeBitmap by produceState<ImageBitmap?>(
        initialValue = activeFile?.let { WallpaperRepository.peekCachedWallpaperBitmap(it, blurBucket) },
        key1 = activeFile,
        key2 = blurBucket,
    ) {
        value = if (activeFile != null) {
            WallpaperRepository.peekCachedWallpaperBitmap(activeFile, blurBucket)
                ?: WallpaperRepository.loadWallpaperBitmap(context, activeFile, blurBucket)
        } else {
            null
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop)
                .background(bg),
        ) {
            Crossfade(
                targetState = activeBitmap,
                animationSpec = tween(durationMillis = 480),
                label = "wallpaper_crossfade",
            ) { bmp ->
                if (bmp != null) {
                    // Keep dim overlay inside Crossfade so turning custom wallpaper off never flashes undimmed
                    Box(modifier = Modifier.fillMaxSize()) {
                        Image(
                            bitmap = bmp,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        if (settings.wallpaperDim > 0.005f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = settings.wallpaperDim.coerceIn(0f, 0.90f))),
                            )
                        }
                    }
                }
            }
        }
        content()
    }
}

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    surfaceColor: Color = Color.Unspecified,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalHyperionColors.current
    val frosted = LocalFrostedGlassEnabled.current
    val liquidGlass = LocalLiquidGlassEnabled.current
    val settings = LocalAppSettings.current
    val bgBackdrop = LocalAppBackdrop.current
    val fill = if (surfaceColor != Color.Unspecified) surfaceColor else colors.cardSurface
    val shape = remember(cornerRadius) { RoundedRectangle(cornerRadius) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (liquidGlass || frosted) {
                    Modifier.drawBackdrop(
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
                        onDrawSurface = { drawRect(fill) },
                    )
                } else {
                    Modifier
                        .then(
                            if (colors.isLight) {
                                Modifier.shadow(
                                    elevation = if (frosted) 8.dp else 4.dp,
                                    shape = shape,
                                    ambientColor = Color.Black.copy(alpha = if (frosted) 0.08f else 0.06f),
                                    spotColor = Color.Black.copy(alpha = if (frosted) 0.08f else 0.06f),
                                )
                            } else {
                                Modifier
                            }
                        )
                        .clip(shape)
                        .background(fill, shape)
                }
            )
            .border(if (frosted) 1.dp else 0.75.dp, colors.cardBorder, shape)
            .padding(vertical = 4.dp),
        content = content,
    )
}

@Composable
fun LiquidCollapsibleCard(
    title: String,
    subtitle: String? = null,
    initiallyExpanded: Boolean = false,
    modifier: Modifier = Modifier,
    expanded: Boolean? = null,
    onExpandedChange: ((Boolean) -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalHyperionColors.current
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val soundEnabled = LocalTouchSoundsEnabled.current
    var internalExpanded by rememberSaveable { mutableStateOf(initiallyExpanded) }
    val isExpanded = expanded ?: internalExpanded
    val rotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        label = "glass_chevron",
    )

    LiquidGlassCard(modifier = modifier.animateContentSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedRectangle(20.dp))
                .clickable {
                    performClickHaptic(view, hapticsEnabled)
                    playClickSound(view, soundEnabled)
                    val next = !isExpanded
                    if (onExpandedChange != null) onExpandedChange(next) else internalExpanded = next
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
                contentDescription = if (isExpanded) "Collapse" else "Expand",
                tint = colors.contentSecondary,
                modifier = Modifier
                    .size(22.dp)
                    .rotate(rotation),
            )
        }
        AnimatedVisibility(visible = isExpanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 18.dp, bottom = 14.dp),
                content = content,
            )
        }
    }
}

@Composable
fun LiquidSectionTitle(
    title: String,
    modifier: Modifier = Modifier,
) {
    val colors = LocalHyperionColors.current
    BasicText(
        text = title.uppercase(),
        modifier = modifier.padding(start = 10.dp, top = 8.dp, bottom = 2.dp),
        style = TextStyle(
            color = colors.contentSecondary,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
        ),
    )
}

@Composable
fun LiquidDivider(modifier: Modifier = Modifier) {
    val colors = LocalHyperionColors.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .height(0.75.dp)
            .background(colors.divider),
    )
}

@Composable
fun LiquidBadge(
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(Capsule())
            .background(color.copy(alpha = 0.16f))
            .border(0.75.dp, color.copy(alpha = 0.35f), Capsule())
            .padding(horizontal = 9.dp, vertical = 3.dp),
    ) {
        BasicText(
            text = label,
            style = TextStyle(
                color = color,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
            ),
        )
    }
}

@Composable
fun LiquidInfoRow(
    label: String,
    value: String,
    valueColor: Color = Color.Unspecified,
    modifier: Modifier = Modifier,
) {
    val colors = LocalHyperionColors.current
    val effectiveValueColor = if (valueColor != Color.Unspecified) valueColor else colors.content
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        BasicText(
            text = label,
            style = TextStyle(
                color = colors.contentSecondary,
                fontSize = 12.5.sp,
            ),
            modifier = Modifier.weight(0.45f),
        )
        BasicText(
            text = value,
            style = TextStyle(
                color = effectiveValueColor,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
            ),
            modifier = Modifier
                .weight(0.55f)
                .padding(start = 10.dp),
        )
    }
}

@Composable
fun LiquidIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = LocalHyperionColors.current
    val animationScope = rememberCoroutineScope()
    val interactiveHighlight = remember(animationScope) {
        InteractiveHighlight(animationScope = animationScope)
    }
    Box(
        modifier = modifier
            .size(size)
            .alpha(if (enabled) 1f else 0.45f)
            .clip(Capsule())
            .background(colors.fieldSurface, Capsule())
            .border(0.75.dp, colors.cardBorder, Capsule())
            .clickable(
                enabled = enabled,
                interactionSource = null,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .then(if (enabled) interactiveHighlight.modifier.then(interactiveHighlight.gestureModifier) else Modifier),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

// Apple-style 12-tick radial spinner used across dialogs and loading states
@Composable
fun LiquidSpinner(
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    strokeWidth: Dp = 2.dp,
    color: Color = Color.Unspecified,
) {
    val colors = LocalHyperionColors.current
    val effectiveColor = if (color != Color.Unspecified) color else colors.contentSecondary
    val transition = rememberInfiniteTransition(label = "apple_spinner")
    val spinStep by transition.animateFloat(
        initialValue = 0f,
        targetValue = 12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 840, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "apple_spinner_step",
    )
    Canvas(modifier = modifier.size(size)) {
        val tickCount = 12
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val innerR = this.size.minDimension * 0.26f
        val outerR = this.size.minDimension * 0.48f
        val tickW = strokeWidth.toPx().coerceAtLeast(this.size.minDimension * 0.085f)
        val activeStep = floor(spinStep).toInt() % tickCount
        for (i in 0 until tickCount) {
            val angleRad = (-90.0 + i * (360.0 / tickCount)) * (PI / 180.0)
            val dist = (activeStep - i + tickCount) % tickCount
            val tickAlpha = (1f - dist / tickCount.toFloat() * 0.82f).coerceIn(0.18f, 1f)
            drawLine(
                color = effectiveColor.copy(alpha = tickAlpha),
                start = Offset(cx + cos(angleRad).toFloat() * innerR, cy + sin(angleRad).toFloat() * innerR),
                end = Offset(cx + cos(angleRad).toFloat() * outerR, cy + sin(angleRad).toFloat() * outerR),
                strokeWidth = tickW,
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
fun LiquidTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    monospace: Boolean = false,
    isPassword: Boolean = false,
    singleLine: Boolean = true,
) {
    val colors = LocalHyperionColors.current
    var revealed by rememberSaveable { mutableStateOf(false) }
    val shape = remember { RoundedRectangle(16.dp) }
    val textStyle = TextStyle(
        color = colors.content,
        fontSize = 14.sp,
        fontFamily = if (monospace) FontFamily.Monospace else FontFamily.Default,
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.5f)
            .clip(shape)
            .background(colors.fieldSurface, shape)
            .border(1.dp, colors.fieldBorder, shape)
            .padding(start = 14.dp, end = if (isPassword) 6.dp else 14.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.weight(1f)) {
            if (value.isEmpty()) {
                BasicText(
                    text = placeholder,
                    style = textStyle.copy(color = colors.contentSecondary.copy(alpha = 0.72f)),
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                enabled = enabled,
                singleLine = singleLine,
                textStyle = textStyle,
                cursorBrush = SolidColor(colors.accent),
                visualTransformation = if (isPassword && !revealed) {
                    PasswordVisualTransformation()
                } else {
                    VisualTransformation.None
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (isPassword) {
            Spacer(Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(Capsule())
                    .clickable(enabled = enabled) { revealed = !revealed },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (revealed) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription = if (revealed) "Hide password" else "Show password",
                    tint = colors.contentSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
fun LiquidRadioRow(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    monospace: Boolean = false,
) {
    val colors = LocalHyperionColors.current
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val soundEnabled = LocalTouchSoundsEnabled.current
    val unselectedBorder = if (colors.isLight) Color.Black.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.42f)
    val fill by animateColorAsState(
        targetValue = if (selected) colors.toggle else Color.Transparent,
        label = "glass_radio_fill",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) colors.toggle else unselectedBorder,
        label = "glass_radio_border",
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedRectangle(14.dp))
            .clickable(role = Role.RadioButton) {
                performClickHaptic(view, hapticsEnabled)
                playClickSound(view, soundEnabled)
                onClick()
            }
            .padding(horizontal = 6.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .background(fill, Capsule())
                .border(width = 1.5.dp, color = borderColor, shape = Capsule()),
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
        Spacer(Modifier.width(12.dp))
        BasicText(
            text = label,
            style = TextStyle(
                color = colors.content,
                fontSize = 13.sp,
                fontFamily = if (monospace) FontFamily.Monospace else FontFamily.Default,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            ),
        )
    }
}

@Composable
fun LiquidCheckboxRow(
    checked: Boolean,
    label: String,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = LocalHyperionColors.current
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val soundEnabled = LocalTouchSoundsEnabled.current
    val shape = remember { RoundedRectangle(7.dp) }
    val fill by animateColorAsState(
        targetValue = if (checked) colors.toggle else Color.Transparent,
        label = "glass_check_fill",
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) colors.toggle else colors.contentSecondary.copy(alpha = 0.6f),
        label = "glass_check_border",
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.45f)
            .clip(RoundedRectangle(14.dp))
            .clickable(enabled = enabled, role = Role.Checkbox) {
                val next = !checked
                performLightToggleHaptic(view, next, hapticsEnabled)
                playClickSound(view, soundEnabled)
                onCheckedChange(next)
            }
            .padding(horizontal = 6.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .background(fill, shape)
                .border(1.5.dp, borderColor, shape),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
        Spacer(Modifier.width(11.dp))
        BasicText(
            text = label,
            style = TextStyle(
                color = colors.content,
                fontSize = 13.sp,
            ),
        )
    }
}

// Same-window frosted refractive modal dialog modeled after Kyant0/AndroidLiquidGlass DialogContent.kt
@Composable
fun LiquidDialog(
    title: String,
    onDismissRequest: () -> Unit,
    titleColor: Color = Color.Unspecified,
    icon: (@Composable () -> Unit)? = null,
    dismissOnBackdropClick: Boolean = true,
    scrollable: Boolean = true,
    actions: @Composable RowScope.(dialogBackdrop: Backdrop) -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val overlay = LocalLiquidOverlay.current
    val key = remember { Any() }

    val currentTitle by rememberUpdatedState(title)
    val currentTitleColor by rememberUpdatedState(titleColor)
    val currentIcon by rememberUpdatedState(icon)
    val currentOnDismiss by rememberUpdatedState(onDismissRequest)
    val currentDismissOnBackdrop by rememberUpdatedState(dismissOnBackdropClick)
    val currentScrollable by rememberUpdatedState(scrollable)
    val currentActions by rememberUpdatedState(actions)
    val currentContent by rememberUpdatedState(content)

    val modalContent: @Composable () -> Unit = remember(key) {
        {
            val modalColors = LocalHyperionColors.current
            val modalBackdrop = LocalDialogBackdrop.current
            val startPaneFraction = LocalDialogStartPaneFraction.current.coerceIn(0f, 0.6f)
            BackHandler(onBack = { currentOnDismiss() })
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(modalColors.dimColor)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { if (currentDismissOnBackdrop) currentOnDismiss() },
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
                            .padding(horizontal = 24.dp, vertical = 28.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        LiquidDialogCard(
                            title = currentTitle,
                            titleColor = currentTitleColor,
                            icon = currentIcon,
                            backdrop = modalBackdrop,
                            scrollable = currentScrollable,
                            modifier = Modifier
                                .widthIn(max = 520.dp)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {},
                                ),
                            actions = currentActions,
                            content = currentContent,
                        )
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

@Composable
fun LiquidDialogCard(
    title: String,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    titleColor: Color = Color.Unspecified,
    icon: (@Composable () -> Unit)? = null,
    scrollable: Boolean = true,
    actions: @Composable RowScope.(dialogBackdrop: Backdrop) -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalHyperionColors.current
    val frosted = LocalFrostedGlassEnabled.current
    val settings = LocalAppSettings.current
    val effectiveTitleColor = if (titleColor != Color.Unspecified) titleColor else colors.content
    val shape = remember { RoundedRectangle(34.dp) }
    val baseBlurDp = if (frosted) {
        settings.frostedBlurDp
    } else if (colors.isLight) {
        (settings.glassBlurDp + 18f).coerceAtMost(32f)
    } else {
        (settings.glassBlurDp + 16f).coerceAtMost(32f)
    }
    val dlgBright = if (frosted) settings.frostedBrightness else settings.glassBrightness
    val dlgSat = if (frosted) settings.frostedSaturation else settings.glassSaturation

    Column(
        modifier = modifier
            .fillMaxWidth()
            .drawBackdrop(
                backdrop = backdrop,
                shape = { shape },
                effects = {
                    colorControls(
                        brightness = (if (colors.isLight) 0.12f else 0f) + dlgBright,
                        saturation = (if (frosted) dlgSat else (1.35f * dlgSat)).coerceIn(0f, 3f),
                    )
                    if (baseBlurDp > 0.1f) {
                        blur(baseBlurDp.dp.toPx())
                    }
                    val dlgLh = settings.glassLensHeightDp
                    val dlgLa = settings.glassLensAmountDp * 0.75f
                    if (dlgLh > 0.1f && dlgLa > 0.1f) {
                        lens(
                            dlgLh.dp.toPx(),
                            dlgLa.dp.toPx(),
                            depthEffect = settings.glassDepthEffect,
                            chromaticAberration = settings.glassChromaticAberration,
                        )
                    }
                },
                highlight = { Highlight.Plain },
                shadow = {
                    Shadow(
                        radius = 28.dp,
                        color = Color.Black.copy(alpha = if (colors.isLight) 0.18f else 0.50f),
                    )
                },
                onDrawSurface = { drawRect(colors.dialogSurface) },
            )
            .border(0.75.dp, colors.chromeBorder, shape)
            .padding(22.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (icon != null) icon()
            BasicText(
                text = title,
                style = TextStyle(
                    color = effectiveTitleColor,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
            )
        }
        Spacer(Modifier.height(14.dp))
        if (scrollable) {
            val dlgScrollState = rememberScrollState()
            val (dlgOverscrollProvider, dlgOverscrollConn) = rememberScrollbarOverscroll()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .nestedScroll(dlgOverscrollConn)
                    .hyperionVerticalScrollbar(
                        dlgScrollState,
                        topPadding = 2.dp,
                        bottomPadding = 2.dp,
                        endMargin = (-13).dp,
                        overscrollProvider = dlgOverscrollProvider,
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
                            .graphicsLayer { translationY = dlgOverscrollProvider() },
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        content = content,
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                content = content,
            )
        }
        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            actions(backdrop)
        }
    }
}

@Composable
fun LiquidResultDialog(
    title: String,
    message: String,
    accent: Color,
    onDismiss: () -> Unit,
) {
    val colors = LocalHyperionColors.current
    LiquidDialog(
        title = title,
        titleColor = accent,
        onDismissRequest = onDismiss,
        actions = { dlgBackdrop ->
            LiquidButton(
                onClick = onDismiss,
                backdrop = dlgBackdrop,
                tint = colors.button,
                modifier = Modifier.fillMaxWidth(),
            ) {
                BasicText(
                    text = "OK",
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
