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
import io.github.ayankarmakar913.hyperion.ui.design.HyperionDivider
import io.github.ayankarmakar913.hyperion.ui.design.HyperionElasticColumn
import io.github.ayankarmakar913.hyperion.ui.design.HyperionSectionTitle
import io.github.ayankarmakar913.hyperion.ui.design.HyperionSlider
import io.github.ayankarmakar913.hyperion.ui.design.HyperionToggle
import io.github.ayankarmakar913.hyperion.ui.glass.LocalAppBackdrop
import io.github.ayankarmakar913.hyperion.ui.glass.LocalHyperionColors
import io.github.ayankarmakar913.hyperion.ui.theme.LocalAppSettings
import io.github.ayankarmakar913.hyperion.ui.theme.LocalFrostedGlassEnabled
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun LiquidGlassSettingsScreen(
    topClearance: Dp = 84.dp,
) {
    val colors = LocalHyperionColors.current
    val settings = LocalAppSettings.current
    val frosted = LocalFrostedGlassEnabled.current
    val backdrop = LocalAppBackdrop.current
    val previewBackdrop = rememberLayerBackdrop()

    val effectiveBlurDp = if (frosted) {
        (settings.glassBlurDp + 14f).coerceAtMost(30f)
    } else {
        settings.glassBlurDp
    }
    val brightPct = (settings.glassBrightness * 100f).roundToInt()
    val brightLabel = when {
        brightPct > 0 -> "+$brightPct%"
        else -> "$brightPct%"
    }
    val satLabel = String.format(Locale.US, "%.2f×", settings.glassSaturation)
    val tintLabel = "${(settings.glassTintAlpha * 100f).roundToInt()}%"

    HyperionElasticColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = topClearance + 4.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Live interactive optical preview card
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
                // High-contrast backdrop pattern so refraction, blur, brightness & chromatic aberration pop immediately
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .layerBackdrop(previewBackdrop)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    colors.activeTab,
                                    colors.accent,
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
                                if (settings.glassBrightness != 0f || settings.glassSaturation != 1f) {
                                    colorControls(
                                        brightness = settings.glassBrightness,
                                        saturation = settings.glassSaturation,
                                    )
                                }
                                if (effectiveBlurDp > 0.1f) {
                                    blur(effectiveBlurDp.dp.toPx())
                                }
                                if (settings.glassLensHeightDp > 0.1f && settings.glassLensAmountDp > 0.1f) {
                                    lens(
                                        settings.glassLensHeightDp.dp.toPx(),
                                        settings.glassLensAmountDp.dp.toPx(),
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
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = colors.content,
                        modifier = Modifier.size(18.dp),
                    )
                    BasicText(
                        text = "Liquid Glass",
                        style = TextStyle(
                            color = colors.content,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                }
            }
        }

        // Core refraction & color optics sliders
        HyperionSectionTitle("Optics")
        HyperionCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                HyperionSlider(
                    value = settings.glassBlurDp,
                    onValueChange = { AppPreferences.setGlassBlurDp(it.roundToInt().toFloat()) },
                    valueRange = 0f..30f,
                    label = "Blur",
                    valueLabel = if (frosted) {
                        "${settings.glassBlurDp.roundToInt()} dp (${effectiveBlurDp.roundToInt()} frosted)"
                    } else {
                        "${settings.glassBlurDp.roundToInt()} dp"
                    },
                    accent = colors.activeTab,
                )
                HyperionSlider(
                    value = settings.glassLensHeightDp,
                    onValueChange = { AppPreferences.setGlassLensHeightDp(it.roundToInt().toFloat()) },
                    valueRange = 0f..32f,
                    label = "Light Bending Height",
                    valueLabel = "${settings.glassLensHeightDp.roundToInt()} dp",
                    accent = colors.activeTab,
                )
                HyperionSlider(
                    value = settings.glassLensAmountDp,
                    onValueChange = { AppPreferences.setGlassLensAmountDp(it.roundToInt().toFloat()) },
                    valueRange = 0f..48f,
                    label = "Light Bending Amount",
                    valueLabel = "${settings.glassLensAmountDp.roundToInt()} dp",
                    accent = colors.activeTab,
                )
                HyperionSlider(
                    value = settings.glassBrightness,
                    onValueChange = {
                        val snapped = (it * 100f).roundToInt() / 100f
                        AppPreferences.setGlassBrightness(snapped)
                    },
                    valueRange = -0.40f..0.40f,
                    label = "Brightness",
                    valueLabel = brightLabel,
                    accent = colors.accent,
                )
                HyperionSlider(
                    value = settings.glassSaturation,
                    onValueChange = {
                        val snapped = (it * 20f).roundToInt() / 20f
                        AppPreferences.setGlassSaturation(snapped)
                    },
                    valueRange = 0.50f..2.00f,
                    label = "Saturation",
                    valueLabel = satLabel,
                    accent = colors.accent,
                )
                HyperionSlider(
                    value = settings.glassTintAlpha,
                    onValueChange = {
                        val snapped = (it * 100f).roundToInt() / 100f
                        AppPreferences.setGlassTintAlpha(snapped)
                    },
                    valueRange = 0.05f..0.80f,
                    label = "Surface Tint Opacity",
                    valueLabel = tintLabel,
                    accent = colors.activeTab,
                )
            }
        }

        // Optical shader flags
        HyperionSectionTitle("Effects")
        HyperionCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 6.dp),
            ) {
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
                            text = "Adds curved 3D lens edge refraction on pills & dialogs",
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
            }
        }

        Spacer(Modifier.height(2.dp))
        HyperionButton(
            onClick = { AppPreferences.resetLiquidGlassDefaults() },
            backdrop = backdrop,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(
                imageVector = Icons.Rounded.Restore,
                contentDescription = null,
                tint = colors.content,
                modifier = Modifier.size(18.dp),
            )
            BasicText(
                text = "Reset Liquid Glass Defaults",
                style = TextStyle(colors.content, 14.sp, FontWeight.SemiBold),
            )
        }
    }
}
