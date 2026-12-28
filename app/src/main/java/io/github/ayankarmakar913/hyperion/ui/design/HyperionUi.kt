package io.github.ayankarmakar913.hyperion.ui.design

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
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
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidSpinner
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidTextField
import io.github.ayankarmakar913.hyperion.ui.glass.LiquidToggle
import io.github.ayankarmakar913.hyperion.ui.glass.LocalAppBackdrop
import io.github.ayankarmakar913.hyperion.ui.glass.LocalHapticsEnabled
import io.github.ayankarmakar913.hyperion.ui.glass.LocalHyperionColors
import io.github.ayankarmakar913.hyperion.ui.glass.LocalLiquidOverlay
import io.github.ayankarmakar913.hyperion.ui.glass.performLightToggleHaptic
import io.github.ayankarmakar913.hyperion.ui.theme.LocalLiquidGlassEnabled
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.CardDefaults as MiuixCardDefaults
import top.yukonga.miuix.kmp.basic.SmallTitle as MiuixSmallTitle
import top.yukonga.miuix.kmp.basic.Switch as MiuixSwitch
import top.yukonga.miuix.kmp.basic.SwitchDefaults as MiuixSwitchDefaults

/**
 * Dual-engine UI primitives:
 *  - Enable Liquid Glass = ON  -> AndroidLiquidGlass components
 *  - Enable Liquid Glass = OFF -> Miuix components
 * Every screen stays written once while switching engines live without restart.
 */

@Composable
fun HyperionCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (LocalLiquidGlassEnabled.current) {
        LiquidGlassCard(modifier = modifier, content = content)
    } else {
        val colors = LocalHyperionColors.current
        MiuixCard(
            modifier = modifier.fillMaxWidth(),
            cornerRadius = 18.dp,
            colors = MiuixCardDefaults.defaultColors(color = colors.cardSurface),
            content = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    content = content,
                )
            },
        )
    }
}

@Composable
fun HyperionCollapsibleCard(
    title: String,
    subtitle: String? = null,
    initiallyExpanded: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (LocalLiquidGlassEnabled.current) {
        LiquidCollapsibleCard(
            title = title,
            subtitle = subtitle,
            initiallyExpanded = initiallyExpanded,
            modifier = modifier,
            content = content,
        )
    } else {
        val colors = LocalHyperionColors.current
        var expanded by rememberSaveable { mutableStateOf(initiallyExpanded) }
        val rotation by animateFloatAsState(
            targetValue = if (expanded) 180f else 0f,
            label = "miuix_chevron",
        )
        HyperionCard(modifier = modifier.animateContentSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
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
fun HyperionDivider(modifier: Modifier = Modifier) = LiquidDivider(modifier)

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
        val haptics = LocalHapticsEnabled.current
        MiuixSwitch(
            checked = checked,
            onCheckedChange = { next ->
                performLightToggleHaptic(view, next, haptics)
                onCheckedChange(next)
            },
            modifier = modifier,
            colors = MiuixSwitchDefaults.switchColors(
                checkedTrackColor = resolvedAccent,
                checkedThumbColor = Color.White,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = if (colors.isLight) Color(0xFFD1D1D6) else Color(0xFF39393D),
            ),
            enabled = enabled,
        )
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
    if (LocalLiquidGlassEnabled.current) {
        LiquidButton(
            onClick = onClick,
            backdrop = backdrop,
            modifier = modifier,
            enabled = enabled,
            tint = tint,
            height = height,
            content = content,
        )
    } else {
        val colors = LocalHyperionColors.current
        val bg = when {
            tint.isSpecified -> tint
            colors.isLight -> Color(0xFFE5E5EA)
            else -> Color(0xFF2C2C2E)
        }
        Row(
            modifier = modifier
                .alpha(if (enabled) 1f else 0.45f)
                .height(height)
                .clip(RoundedCornerShape(14.dp))
                .background(bg, RoundedCornerShape(14.dp))
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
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
    if (LocalLiquidGlassEnabled.current) {
        LiquidIconButton(
            onClick = onClick,
            modifier = modifier,
            size = size,
            enabled = enabled,
            content = content,
        )
    } else {
        val colors = LocalHyperionColors.current
        Box(
            modifier = modifier
                .size(size)
                .alpha(if (enabled) 1f else 0.45f)
                .clip(CircleShape)
                .background(colors.fieldSurface, CircleShape)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center,
            content = content,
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
) = LiquidTextField(
    value = value,
    onValueChange = onValueChange,
    placeholder = placeholder,
    modifier = modifier,
    enabled = enabled,
    monospace = monospace,
    isPassword = isPassword,
    singleLine = singleLine,
)

@Composable
fun HyperionRadioRow(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    monospace: Boolean = false,
) = LiquidRadioRow(
    selected = selected,
    label = label,
    onClick = onClick,
    modifier = modifier,
    monospace = monospace,
)

@Composable
fun HyperionCheckboxRow(
    checked: Boolean,
    label: String,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) = LiquidCheckboxRow(
    checked = checked,
    label = label,
    onCheckedChange = onCheckedChange,
    modifier = modifier,
    enabled = enabled,
)

@Composable
fun HyperionSpinner(
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    strokeWidth: Dp = 2.dp,
    color: Color = Color.Unspecified,
) = LiquidSpinner(modifier = modifier, size = size, strokeWidth = strokeWidth, color = color)

@Composable
fun HyperionPullToRefresh(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    topInset: Dp = 84.dp,
    content: @Composable BoxScope.() -> Unit,
) = LiquidApplePullToRefresh(
    isRefreshing = isRefreshing,
    onRefresh = onRefresh,
    modifier = modifier,
    topInset = topInset,
    content = content,
)

@Composable
fun HyperionDialog(
    title: String,
    onDismissRequest: () -> Unit,
    titleColor: Color = Color.Unspecified,
    icon: (@Composable () -> Unit)? = null,
    dismissOnBackdropClick: Boolean = true,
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
            actions = actions,
            content = content,
        )
    } else {
        // Same-window clean solid Miuix rounded dialog
        val overlay = LocalLiquidOverlay.current
        val colors = LocalHyperionColors.current
        val backdrop = LocalAppBackdrop.current
        val effectiveTitle = if (titleColor.isSpecified) titleColor else colors.content
        val key = androidx.compose.runtime.remember { Any() }

        val curTitle by androidx.compose.runtime.rememberUpdatedState(title)
        val curTitleColor by androidx.compose.runtime.rememberUpdatedState(titleColor)
        val curIcon by androidx.compose.runtime.rememberUpdatedState(icon)
        val curDismiss by androidx.compose.runtime.rememberUpdatedState(onDismissRequest)
        val curBackdropDismiss by androidx.compose.runtime.rememberUpdatedState(dismissOnBackdropClick)
        val curActions by androidx.compose.runtime.rememberUpdatedState(actions)
        val curContent by androidx.compose.runtime.rememberUpdatedState(content)

        val modalContent: @Composable () -> Unit = androidx.compose.runtime.remember(key) {
            {
                val c = LocalHyperionColors.current
                val tColor = if (curTitleColor.isSpecified) curTitleColor else c.content
                androidx.activity.compose.BackHandler(onBack = { curDismiss() })
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(c.dimColor)
                        .clickable(
                            interactionSource = null,
                            indication = null,
                            onClick = { if (curBackdropDismiss) curDismiss() },
                        )
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 24.dp, vertical = 28.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(if (c.isLight) Color(0xFFFFFFFF) else Color(0xFF1C1C1E))
                            .border(0.75.dp, c.cardBorder, RoundedCornerShape(24.dp))
                            .clickable(interactionSource = null, indication = null, onClick = {})
                            .padding(22.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            curIcon?.invoke()
                            BasicText(
                                text = curTitle,
                                style = TextStyle(
                                    color = tColor,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 380.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(bottom = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            content = curContent,
                        )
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
        if (overlay != null) {
            androidx.compose.runtime.DisposableEffect(overlay, key) {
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
        val strings = io.github.ayankarmakar913.hyperion.ui.i18n.LocalHyperionStrings.current
        HyperionDialog(
            title = title,
            titleColor = accent,
            onDismissRequest = onDismiss,
            actions = { dlgBackdrop ->
                HyperionButton(
                    onClick = onDismiss,
                    backdrop = dlgBackdrop,
                    tint = colors.accent,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    BasicText(
                        text = strings.ok,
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
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                    lineHeight = 18.sp,
                ),
            )
        }
    }
}
