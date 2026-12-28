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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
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
import io.github.ayankarmakar913.hyperion.ui.glass.performLightToggleHaptic
import io.github.ayankarmakar913.hyperion.ui.i18n.LocalHyperionStrings
import io.github.ayankarmakar913.hyperion.ui.theme.LocalLiquidGlassEnabled
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MiuixButtonDefaults
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.CardDefaults as MiuixCardDefaults
import top.yukonga.miuix.kmp.basic.Checkbox as MiuixCheckbox
import top.yukonga.miuix.kmp.basic.CheckboxDefaults as MiuixCheckboxDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider as MiuixHorizontalDivider
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator as MiuixInfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.PullToRefresh as MiuixPullToRefresh
import top.yukonga.miuix.kmp.basic.RadioButton as MiuixRadioButton
import top.yukonga.miuix.kmp.basic.RadioButtonDefaults as MiuixRadioButtonDefaults
import top.yukonga.miuix.kmp.basic.SmallTitle as MiuixSmallTitle
import top.yukonga.miuix.kmp.basic.Switch as MiuixSwitch
import top.yukonga.miuix.kmp.basic.SwitchDefaults as MiuixSwitchDefaults
import top.yukonga.miuix.kmp.basic.TabRow as MiuixTabRow
import top.yukonga.miuix.kmp.basic.TabRowDefaults as MiuixTabRowDefaults
import top.yukonga.miuix.kmp.basic.TextField as MiuixTextField
import top.yukonga.miuix.kmp.basic.rememberPullToRefreshState
import top.yukonga.miuix.kmp.window.WindowDialog as MiuixWindowDialog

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
    if (LocalLiquidGlassEnabled.current) {
        LiquidGlassCard(modifier = modifier, content = content)
    } else {
        val colors = LocalHyperionColors.current
        MiuixCard(
            modifier = modifier.fillMaxWidth(),
            cornerRadius = 16.dp,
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
        val fg = if (tint.isSpecified) Color.White else colors.content
        MiuixButton(
            onClick = onClick,
            modifier = modifier.alpha(if (enabled) 1f else 0.55f),
            enabled = enabled,
            cornerRadius = 14.dp,
            minWidth = 0.dp,
            minHeight = height,
            colors = MiuixButtonDefaults.buttonColors(
                color = bg,
                disabledColor = bg.copy(alpha = 0.5f),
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
        val bg = if (colors.isLight) Color(0xFFEBEBF0) else Color(0xFF2C2C2E)
        MiuixIconButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            backgroundColor = bg,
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
        MiuixTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier.fillMaxWidth(),
            insideMargin = DpSize(14.dp, 12.dp),
            backgroundColor = colors.fieldSurface,
            cornerRadius = 12.dp,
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
        Row(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable(role = Role.RadioButton) {
                    performLightToggleHaptic(view, true, haptics)
                    onClick()
                }
                .padding(horizontal = 4.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MiuixRadioButton(
                selected = selected,
                onClick = {
                    performLightToggleHaptic(view, true, haptics)
                    onClick()
                },
                colors = MiuixRadioButtonDefaults.radioButtonColors(
                    selectedColor = colors.toggle,
                    disabledSelectedColor = colors.toggle.copy(alpha = 0.45f),
                ),
            )
            BasicText(
                text = label,
                style = TextStyle(
                    color = colors.content,
                    fontSize = 13.5.sp,
                    fontFamily = if (monospace) FontFamily.Monospace else FontFamily.Default,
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
        val uncheckedBg = if (colors.isLight) Color(0xFFD1D1D6) else Color(0xFF39393D)
        Row(
            modifier = modifier
                .fillMaxWidth()
                .alpha(if (enabled) 1f else 0.45f)
                .clip(RoundedCornerShape(10.dp))
                .clickable(enabled = enabled, role = Role.Checkbox) {
                    val next = !checked
                    performLightToggleHaptic(view, next, haptics)
                    onCheckedChange(next)
                }
                .padding(horizontal = 4.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MiuixCheckbox(
                state = ToggleableState(checked),
                onClick = {
                    val next = !checked
                    performLightToggleHaptic(view, next, haptics)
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
        val colors = LocalHyperionColors.current
        val pullState = rememberPullToRefreshState()
        MiuixPullToRefresh(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = modifier.fillMaxSize(),
            pullToRefreshState = pullState,
            contentPadding = PaddingValues(top = topInset),
            color = colors.accent,
            content = {
                Box(modifier = Modifier.fillMaxSize(), content = content)
            },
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
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            options.forEachIndexed { index, label ->
                val selected = index == selectedIndex
                val shape = RoundedCornerShape(12.dp)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(shape)
                        .background(if (selected) accent else colors.fieldSurface, shape)
                        .border(
                            width = 0.75.dp,
                            color = if (selected) accent else colors.cardBorder,
                            shape = shape,
                        )
                        .clickable { onSelected(index) }
                        .padding(vertical = 9.dp, horizontal = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = label,
                        maxLines = 1,
                        style = TextStyle(
                            color = if (selected) Color.White else colors.content,
                            fontSize = 12.5.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                    )
                }
            }
        }
    } else {
        MiuixTabRow(
            tabs = options,
            selectedTabIndex = selectedIndex,
            onTabSelected = onSelected,
            modifier = modifier.fillMaxWidth(),
            colors = MiuixTabRowDefaults.tabRowColors(
                backgroundColor = colors.fieldSurface,
                contentColor = colors.content,
                selectedBackgroundColor = accent,
                selectedContentColor = Color.White,
            ),
            height = 38.dp,
            cornerRadius = 10.dp,
        )
    }
}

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
        val colors = LocalHyperionColors.current
        val backdrop = LocalAppBackdrop.current
        val effectiveTitle = if (titleColor.isSpecified) titleColor else colors.content
        MiuixWindowDialog(
            show = true,
            title = title,
            titleColor = effectiveTitle,
            backgroundColor = if (colors.isLight) Color.White else Color(0xFF1C1C1E),
            enableWindowDim = true,
            onDismissRequest = { if (dismissOnBackdropClick) onDismissRequest() },
            defaultWindowInsetsPadding = true,
        ) {
            if (icon != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    icon()
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                content = content,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                actions(backdrop)
            }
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
                    fontFamily = FontFamily.Monospace,
                    lineHeight = 18.sp,
                ),
            )
        }
    }
}
