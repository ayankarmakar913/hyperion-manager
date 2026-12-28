package io.github.ayankarmakar913.hyperion.ui.glass

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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

@Immutable
data class HyperionGlassColors(
    val isLight: Boolean,
    val content: Color,
    val contentSecondary: Color,
    val accent: Color,
    val green: Color,
    val amber: Color,
    val red: Color,
    val cardSurface: Color,
    val dialogSurface: Color,
    val fieldSurface: Color,
    val fieldBorder: Color,
    val dimColor: Color,
    val divider: Color,
)

val LightGlassColors = HyperionGlassColors(
    isLight = true,
    content = Color(0xFF0E131D),
    contentSecondary = Color(0xFF4F5A6E),
    accent = Color(0xFF007AFF),
    green = Color(0xFF159B46),
    amber = Color(0xFFC27200),
    red = Color(0xFFD92D20),
    cardSurface = Color(0xFFFFFFFF).copy(alpha = 0.56f),
    dialogSurface = Color(0xFFFAFAFC).copy(alpha = 0.72f),
    fieldSurface = Color(0xFF0E131D).copy(alpha = 0.055f),
    fieldBorder = Color(0xFF0E131D).copy(alpha = 0.14f),
    dimColor = Color(0xFF1D2433).copy(alpha = 0.28f),
    divider = Color(0xFF0E131D).copy(alpha = 0.09f),
)

val DarkGlassColors = HyperionGlassColors(
    isLight = false,
    content = Color(0xFFF3F6FC),
    contentSecondary = Color(0xFFA0AEC4),
    accent = Color(0xFF339DFF),
    green = Color(0xFF32D76D),
    amber = Color(0xFFFFB020),
    red = Color(0xFFFF5A52),
    cardSurface = Color(0xFF161B26).copy(alpha = 0.52f),
    dialogSurface = Color(0xFF141822).copy(alpha = 0.68f),
    fieldSurface = Color(0xFFFFFFFF).copy(alpha = 0.075f),
    fieldBorder = Color(0xFFFFFFFF).copy(alpha = 0.16f),
    dimColor = Color(0xFF04060B).copy(alpha = 0.60f),
    divider = Color(0xFFFFFFFF).copy(alpha = 0.10f),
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

@Composable
fun LiquidOverlayHost(
    controller: LiquidOverlayController,
    modifier: Modifier = Modifier,
) {
    if (controller.entries.isNotEmpty()) {
        Box(modifier = modifier.fillMaxSize()) {
            controller.entries.values.forEach { entry ->
                entry()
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
    val isLight = LocalHyperionColors.current.isLight
    Box(modifier = modifier.fillMaxSize()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop),
        ) {
            val w = size.width
            val h = size.height
            // Base vertical atmospheric gradient
            drawRect(
                brush = Brush.verticalGradient(
                    colors = if (isLight) {
                        listOf(
                            Color(0xFFEBF2FC),
                            Color(0xFFDCE8F8),
                            Color(0xFFE9E6F7),
                            Color(0xFFDDEEF7),
                        )
                    } else {
                        listOf(
                            Color(0xFF060A14),
                            Color(0xFF0B1325),
                            Color(0xFF121029),
                            Color(0xFF07131E),
                        )
                    },
                ),
            )
            // Soft luminous ambient orbs for crisp glass refraction
            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (isLight) {
                        listOf(Color(0xFF56B4FF).copy(alpha = 0.52f), Color.Transparent)
                    } else {
                        listOf(Color(0xFF007BFF).copy(alpha = 0.44f), Color.Transparent)
                    },
                    center = Offset(w * 0.14f, h * 0.12f),
                    radius = w * 0.85f,
                ),
                radius = w * 0.85f,
                center = Offset(w * 0.14f, h * 0.12f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (isLight) {
                        listOf(Color(0xFF7B8BFF).copy(alpha = 0.36f), Color.Transparent)
                    } else {
                        listOf(Color(0xFF6B3FFF).copy(alpha = 0.32f), Color.Transparent)
                    },
                    center = Offset(w * 0.90f, h * 0.34f),
                    radius = w * 0.78f,
                ),
                radius = w * 0.78f,
                center = Offset(w * 0.90f, h * 0.34f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (isLight) {
                        listOf(Color(0xFF2ED3B7).copy(alpha = 0.34f), Color.Transparent)
                    } else {
                        listOf(Color(0xFF00B8D9).copy(alpha = 0.28f), Color.Transparent)
                    },
                    center = Offset(w * 0.22f, h * 0.78f),
                    radius = w * 0.75f,
                ),
                radius = w * 0.75f,
                center = Offset(w * 0.22f, h * 0.78f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (isLight) {
                        listOf(Color(0xFFFF8EC7).copy(alpha = 0.24f), Color.Transparent)
                    } else {
                        listOf(Color(0xFF2A62FF).copy(alpha = 0.26f), Color.Transparent)
                    },
                    center = Offset(w * 0.82f, h * 0.90f),
                    radius = w * 0.65f,
                ),
                radius = w * 0.65f,
                center = Offset(w * 0.82f, h * 0.90f),
            )
        }
        content()
    }
}

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    backdrop: Backdrop = LocalAppBackdrop.current,
    cornerRadius: Dp = 26.dp,
    surfaceColor: Color = Color.Unspecified,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalHyperionColors.current
    val fill = if (surfaceColor != Color.Unspecified) surfaceColor else colors.cardSurface
    val shape = remember(cornerRadius) { RoundedRectangle(cornerRadius) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .drawBackdrop(
                backdrop = backdrop,
                shape = { shape },
                effects = {
                    vibrancy()
                    blur(10.dp.toPx())
                    lens(10.dp.toPx(), 18.dp.toPx())
                },
                highlight = { Highlight.Default },
                shadow = {
                    Shadow(
                        radius = 12.dp,
                        color = Color.Black.copy(alpha = if (colors.isLight) 0.08f else 0.28f),
                    )
                },
                onDrawSurface = { drawRect(fill) },
            )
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
    backdrop: Backdrop = LocalAppBackdrop.current,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalHyperionColors.current
    var expanded by rememberSaveable { mutableStateOf(initiallyExpanded) }
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "glass_chevron",
    )

    LiquidGlassCard(
        modifier = modifier.animateContentSize(),
        backdrop = backdrop,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedRectangle(22.dp))
                .clickable { expanded = !expanded }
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
                imageVector = Icons.Filled.ExpandMore,
                contentDescription = if (expanded) "Collapse" else "Expand",
                tint = colors.contentSecondary,
                modifier = Modifier
                    .size(22.dp)
                    .rotate(rotation),
            )
        }
        AnimatedVisibility(visible = expanded) {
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
    backdrop: Backdrop = LocalAppBackdrop.current,
    size: Dp = 38.dp,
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
            .drawBackdrop(
                backdrop = backdrop,
                shape = { Capsule() },
                effects = {
                    vibrancy()
                    blur(4.dp.toPx())
                    lens(8.dp.toPx(), 14.dp.toPx())
                },
                highlight = { Highlight.Default },
                onDrawSurface = { drawRect(colors.cardSurface) },
            )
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

@Composable
fun LiquidSpinner(
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    strokeWidth: Dp = 2.5.dp,
    color: Color = Color.Unspecified,
) {
    val colors = LocalHyperionColors.current
    val effectiveColor = if (color != Color.Unspecified) color else colors.accent
    val transition = rememberInfiniteTransition(label = "liquid_spinner")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "liquid_spinner_angle",
    )
    Canvas(modifier = modifier.size(size)) {
        val strokePx = strokeWidth.toPx()
        val inset = strokePx / 2f
        val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
        drawArc(
            color = effectiveColor.copy(alpha = 0.22f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Round),
        )
        drawArc(
            color = effectiveColor,
            startAngle = angle,
            sweepAngle = 92f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Round),
        )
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
                    imageVector = if (revealed) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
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
    val ringColor by animateColorAsState(
        targetValue = if (selected) colors.accent else colors.contentSecondary.copy(alpha = 0.55f),
        label = "glass_radio_ring",
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedRectangle(14.dp))
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .border(width = if (selected) 2.dp else 1.5.dp, color = ringColor, shape = Capsule()),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(colors.accent, Capsule()),
                )
            }
        }
        Spacer(Modifier.width(11.dp))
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
    val shape = remember { RoundedRectangle(7.dp) }
    val fill by animateColorAsState(
        targetValue = if (checked) colors.accent else Color.Transparent,
        label = "glass_check_fill",
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) colors.accent else colors.contentSecondary.copy(alpha = 0.6f),
        label = "glass_check_border",
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.45f)
            .clip(RoundedRectangle(14.dp))
            .clickable(enabled = enabled, role = Role.Checkbox) { onCheckedChange(!checked) }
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
                    imageVector = Icons.Filled.Check,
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

// Same-window refractive modal dialog modeled after Kyant0/AndroidLiquidGlass DialogContent.kt
@Composable
fun LiquidDialog(
    title: String,
    onDismissRequest: () -> Unit,
    titleColor: Color = Color.Unspecified,
    icon: (@Composable () -> Unit)? = null,
    dismissOnBackdropClick: Boolean = true,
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
    val currentActions by rememberUpdatedState(actions)
    val currentContent by rememberUpdatedState(content)

    val modalContent: @Composable () -> Unit = remember(key) {
        {
            val modalColors = LocalHyperionColors.current
            val modalBackdrop = LocalDialogBackdrop.current
            BackHandler(onBack = { currentOnDismiss() })
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(modalColors.dimColor)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { if (currentDismissOnBackdrop) currentOnDismiss() },
                    )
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
                    modifier = Modifier.clickable(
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
    actions: @Composable RowScope.(dialogBackdrop: Backdrop) -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalHyperionColors.current
    val effectiveTitleColor = if (titleColor != Color.Unspecified) titleColor else colors.content
    val shape = remember { RoundedRectangle(36.dp) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .drawBackdrop(
                backdrop = backdrop,
                shape = { shape },
                effects = {
                    colorControls(
                        brightness = if (colors.isLight) 0.14f else 0f,
                        saturation = 1.45f,
                    )
                    blur(if (colors.isLight) 16.dp.toPx() else 12.dp.toPx())
                    lens(20.dp.toPx(), 36.dp.toPx(), depthEffect = true)
                },
                highlight = { Highlight.Plain },
                shadow = {
                    Shadow(
                        radius = 28.dp,
                        color = Color.Black.copy(alpha = if (colors.isLight) 0.18f else 0.45f),
                    )
                },
                onDrawSurface = { drawRect(colors.dialogSurface) },
            )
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 380.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content,
        )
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
                tint = colors.accent,
                modifier = Modifier.fillMaxWidth(),
            ) {
                BasicText(
                    text = "OK",
                    style = TextStyle(Color.White, 14.5.sp, FontWeight.SemiBold),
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
