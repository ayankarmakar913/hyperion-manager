package io.github.ayankarmakar913.hyperion.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import io.github.ayankarmakar913.hyperion.data.AppPreferences
import io.github.ayankarmakar913.hyperion.ui.design.HyperionButton
import io.github.ayankarmakar913.hyperion.ui.design.HyperionCard
import io.github.ayankarmakar913.hyperion.ui.design.HyperionCollapsibleCard
import io.github.ayankarmakar913.hyperion.ui.design.HyperionDivider
import io.github.ayankarmakar913.hyperion.ui.design.HyperionElasticColumn
import io.github.ayankarmakar913.hyperion.ui.design.HyperionSectionTitle
import io.github.ayankarmakar913.hyperion.ui.design.HyperionSlider
import io.github.ayankarmakar913.hyperion.ui.design.HyperionToggle
import io.github.ayankarmakar913.hyperion.ui.glass.LocalAppBackdrop
import io.github.ayankarmakar913.hyperion.ui.glass.LocalHyperionColors
import io.github.ayankarmakar913.hyperion.ui.theme.LocalAppSettings
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun GlassSettingsScreen(
    topClearance: Dp = 84.dp,
) {
    val colors = LocalHyperionColors.current
    val settings = LocalAppSettings.current
    val backdrop = LocalAppBackdrop.current
    val previewBackdrop = rememberLayerBackdrop()

    val isFrosted = settings.frostedGlassEnabled
    val isLiquid = settings.liquidGlassEnabled

    val lgBrightPct = (settings.glassBrightness * 100f).roundToInt()
    val lgBrightLabel = if (lgBrightPct > 0) "+$lgBrightPct%" else "$lgBrightPct%"
    val lgSatLabel = String.format(Locale.US, "%.2f×", settings.glassSaturation)
    val lgTintLabel = "${(settings.glassTintAlpha * 100f).roundToInt()}%"

    val frBrightPct = (settings.frostedBrightness * 100f).roundToInt()
    val frBrightLabel = if (frBrightPct > 0) "+$frBrightPct%" else "$frBrightPct%"
    val frSatLabel = String.format(Locale.US, "%.2f×", settings.frostedSaturation)
    val frTintLabel = "${(settings.frostedTintAlpha * 100f).roundToInt()}%"

    val previewBlurDp = if (isFrosted) settings.frostedBlurDp else settings.glassBlurDp
    val previewBright = if (isFrosted) settings.frostedBrightness else settings.glassBrightness
    val previewSat = if (isFrosted) settings.frostedSaturation else settings.glassSaturation
    val previewLabel = when {
        isLiquid && isFrosted -> "Liquid + Frosted"
        isLiquid -> "Liquid Glass"
        else -> "Frosted Glass"
    }

    HyperionElasticColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = topClearance + 4.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Live optical preview card
        HyperionSectionTitle("Preview")
        HyperionCard {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
                    .height(106.dp)
                    .clip(RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .layerBackdrop(previewBackdrop)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    colors.accent,
                                    colors.button,
                                    colors.toggle,
                                ),
                            ),
                        ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.85f)),
                        )
                        BasicText(
                            text = "HYPERION",
                            style = TextStyle(
                                color = Color.White,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 2.sp,
                            ),
                        )
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.Black.copy(alpha = 0.72f)),
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth(0.76f)
                        .height(54.dp)
                        .drawBackdrop(
                            backdrop = previewBackdrop,
                            shape = { Capsule() },
                            effects = {
                                vibrancy()
                                if (previewBright != 0f || previewSat != 1f) {
                                    colorControls(
                                        brightness = previewBright,
                                        saturation = previewSat,
                                    )
                                }
                                if (previewBlurDp > 0.1f) {
                                    blur(previewBlurDp.dp.toPx())
                                }
                                if (isLiquid && settings.glassLensHeightDp > 0.1f && settings.glassLensAmountDp > 0.1f) {
                                    lens(
                                        settings.glassLensHeightDp.dp.toPx(),
                                        (settings.glassLensAmountDp * 0.75f).dp.toPx(),
                                        depthEffect = settings.glassDepthEffect,
                                        chromaticAberration = settings.glassChromaticAberration,
                                    )
                                }
                            },
                            highlight = { Highlight.Default },
                            shadow = {
                                Shadow(
                                    radius = 14.dp,
                                    color = Color.Black.copy(alpha = 0.28f),
                                )
                            },
                            onDrawSurface = { drawRect(colors.chromeSurface) },
                        )
                        .border(0.75.dp, colors.chromeBorder, Capsule()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                ) {
                    Icon(
                        imageVector = if (isLiquid) Icons.Rounded.AutoAwesome else Icons.Rounded.BlurOn,
                        contentDescription = null,
                        tint = colors.content,
                        modifier = Modifier.size(18.dp),
                    )
                    BasicText(
                        text = previewLabel,
                        style = TextStyle(
                            color = colors.content,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                }
            }
        }

        // 1. Liquid Glass controls (collapsed by default)
        HyperionCollapsibleCard(
            title = "Liquid Glass",
            subtitle = "Blur ${settings.glassBlurDp.roundToInt()} dp • Bend ${settings.glassLensHeightDp.roundToInt()}/${settings.glassLensAmountDp.roundToInt()} dp • Bright $lgBrightLabel",
            initiallyExpanded = false,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                HyperionSlider(
                    value = settings.glassBlurDp,
                    onValueChange = { AppPreferences.setGlassBlurDp(it.roundToInt().toFloat()) },
                    valueRange = 0f..30f,
                    label = "Blur",
                    valueLabel = "${settings.glassBlurDp.roundToInt()} dp",
                )
                HyperionSlider(
                    value = settings.glassLensHeightDp,
                    onValueChange = { AppPreferences.setGlassLensHeightDp(it.roundToInt().toFloat()) },
                    valueRange = 0f..32f,
                    label = "Light Bending Height",
                    valueLabel = "${settings.glassLensHeightDp.roundToInt()} dp",
                )
                HyperionSlider(
                    value = settings.glassLensAmountDp,
                    onValueChange = { AppPreferences.setGlassLensAmountDp(it.roundToInt().toFloat()) },
                    valueRange = 0f..48f,
                    label = "Light Bending Amount",
                    valueLabel = "${settings.glassLensAmountDp.roundToInt()} dp",
                )
                HyperionSlider(
                    value = settings.glassBrightness,
                    onValueChange = {
                        AppPreferences.setGlassBrightness((it * 100f).roundToInt() / 100f)
                    },
                    valueRange = -0.40f..0.40f,
                    label = "Brightness",
                    valueLabel = lgBrightLabel,
                )
                HyperionSlider(
                    value = settings.glassSaturation,
                    onValueChange = {
                        AppPreferences.setGlassSaturation((it * 20f).roundToInt() / 20f)
                    },
                    valueRange = 0.50f..2.00f,
                    label = "Saturation",
                    valueLabel = lgSatLabel,
                )
                HyperionSlider(
                    value = settings.glassTintAlpha,
                    onValueChange = {
                        AppPreferences.setGlassTintAlpha((it * 100f).roundToInt() / 100f)
                    },
                    valueRange = 0.05f..0.80f,
                    label = "Surface Tint Opacity",
                    valueLabel = lgTintLabel,
                )
            }
            HyperionDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    BasicText(
                        text = "Depth Effect",
                        style = TextStyle(colors.content, 15.sp, FontWeight.SemiBold),
                    )
                    Spacer(Modifier.height(2.dp))
                    BasicText(
                        text = "Curved 3D lens edge refraction on pills & dialogs",
                        style = TextStyle(colors.contentSecondary, 12.sp),
                    )
                }
                HyperionToggle(
                    checked = settings.glassDepthEffect,
                    onCheckedChange = { AppPreferences.setGlassDepthEffect(it) },
                    backdrop = backdrop,
                    accentColor = colors.toggle,
                )
            }
            HyperionDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    BasicText(
                        text = "Chromatic Aberration",
                        style = TextStyle(colors.content, 15.sp, FontWeight.SemiBold),
                    )
                    Spacer(Modifier.height(2.dp))
                    BasicText(
                        text = "Subtle prism color fringing when dragging glass pills",
                        style = TextStyle(colors.contentSecondary, 12.sp),
                    )
                }
                HyperionToggle(
                    checked = settings.glassChromaticAberration,
                    onCheckedChange = { AppPreferences.setGlassChromaticAberration(it) },
                    backdrop = backdrop,
                    accentColor = colors.toggle,
                )
            }
            Spacer(Modifier.height(6.dp))
            HyperionButton(
                onClick = { AppPreferences.resetLiquidGlassDefaults() },
                backdrop = backdrop,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Restore,
                    contentDescription = null,
                    tint = colors.content,
                    modifier = Modifier.size(17.dp),
                )
                BasicText(
                    text = "Reset Liquid Glass Defaults",
                    style = TextStyle(colors.content, 13.5.sp, FontWeight.SemiBold),
                )
            }
        }

        // 2. Frosted Glass controls (collapsed by default)
        HyperionCollapsibleCard(
            title = "Frosted Glass",
            subtitle = "Blur ${settings.frostedBlurDp.roundToInt()} dp • Opacity $frTintLabel • Bright $frBrightLabel",
            initiallyExpanded = false,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                HyperionSlider(
                    value = settings.frostedBlurDp,
                    onValueChange = { AppPreferences.setFrostedBlurDp(it.roundToInt().toFloat()) },
                    valueRange = 0f..36f,
                    label = "Blur",
                    valueLabel = "${settings.frostedBlurDp.roundToInt()} dp",
                )
                HyperionSlider(
                    value = settings.frostedTintAlpha,
                    onValueChange = {
                        AppPreferences.setFrostedTintAlpha((it * 100f).roundToInt() / 100f)
                    },
                    valueRange = 0.10f..0.90f,
                    label = "Surface Tint Opacity",
                    valueLabel = frTintLabel,
                )
                HyperionSlider(
                    value = settings.frostedBrightness,
                    onValueChange = {
                        AppPreferences.setFrostedBrightness((it * 100f).roundToInt() / 100f)
                    },
                    valueRange = -0.40f..0.40f,
                    label = "Brightness",
                    valueLabel = frBrightLabel,
                )
                HyperionSlider(
                    value = settings.frostedSaturation,
                    onValueChange = {
                        AppPreferences.setFrostedSaturation((it * 20f).roundToInt() / 20f)
                    },
                    valueRange = 0.50f..2.00f,
                    label = "Saturation",
                    valueLabel = frSatLabel,
                )
            }
            Spacer(Modifier.height(6.dp))
            HyperionButton(
                onClick = { AppPreferences.resetFrostedGlassDefaults() },
                backdrop = backdrop,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Restore,
                    contentDescription = null,
                    tint = colors.content,
                    modifier = Modifier.size(17.dp),
                )
                BasicText(
                    text = "Reset Frosted Glass Defaults",
                    style = TextStyle(colors.content, 13.5.sp, FontWeight.SemiBold),
                )
            }
        }
    }
}
