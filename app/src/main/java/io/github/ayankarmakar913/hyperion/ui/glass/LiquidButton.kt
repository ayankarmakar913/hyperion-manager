package io.github.ayankarmakar913.hyperion.ui.glass

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceAtMost
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.shapes.Capsule
import io.github.ayankarmakar913.hyperion.ui.theme.LocalAppSettings
import io.github.ayankarmakar913.hyperion.ui.theme.LocalFrostedGlassEnabled
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tanh

// Adapted from Kyant0/AndroidLiquidGlass (Apache-2.0)
@Composable
fun LiquidButton(
    onClick: () -> Unit,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isInteractive: Boolean = true,
    tint: Color = Color.Unspecified,
    surfaceColor: Color = Color.Unspecified,
    height: Dp = 46.dp,
    horizontalPadding: Dp = 18.dp,
    content: @Composable RowScope.() -> Unit,
) {
    val isLight = LocalHyperionColors.current.isLight
    val frosted = LocalFrostedGlassEnabled.current
    val settings = LocalAppSettings.current
    val gAlpha = settings.glassTintAlpha.coerceIn(0.05f, 0.80f)
    val fAlpha = settings.frostedTintAlpha.coerceIn(0.10f, 0.90f)
    val defaultSurface = when {
        frosted && isLight -> Color.White.copy(alpha = (fAlpha + 0.06f).coerceIn(0.10f, 0.92f))
        frosted && !isLight -> Color(0xFF282A33).copy(alpha = fAlpha)
        isLight -> Color(0xFFFAFAFA).copy(alpha = (gAlpha + 0.23f).coerceIn(0.10f, 0.90f))
        else -> Color(0xFF22242B).copy(alpha = (gAlpha + 0.13f).coerceIn(0.08f, 0.85f))
    }
    val btnBlurDp = if (frosted) settings.frostedBlurDp else settings.glassBlurDp
    val lensH = settings.glassLensHeightDp
    val lensAmt = settings.glassLensAmountDp
    val glassBrightness = if (frosted) settings.frostedBrightness else settings.glassBrightness
    val glassSaturation = if (frosted) settings.frostedSaturation else settings.glassSaturation
    val glassDepth = settings.glassDepthEffect
    val glassChromatic = settings.glassChromaticAberration
    val effectiveSurface = if (surfaceColor.isSpecified) surfaceColor else if (tint.isSpecified) Color.Unspecified else defaultSurface
    val animationScope = rememberCoroutineScope()
    val interactiveHighlight = remember(animationScope) {
        InteractiveHighlight(animationScope = animationScope)
    }
    val interactive = isInteractive && enabled

    Row(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.45f)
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
                    if (btnBlurDp > 0.1f) {
                        blur(btnBlurDp.dp.toPx())
                    }
                    if (lensH > 0.1f && lensAmt > 0.1f) {
                        lens(
                            lensH.dp.toPx(),
                            lensAmt.dp.toPx(),
                            depthEffect = glassDepth,
                            chromaticAberration = glassChromatic,
                        )
                    }
                },
                highlight = { Highlight.Default },
                layerBlock = if (interactive) {
                    {
                        val width = size.width
                        val heightPx = size.height
                        val progress = interactiveHighlight.pressProgress
                        val scale = lerp(1f, 1f + 4.dp.toPx() / heightPx.coerceAtLeast(1f), progress)

                        val maxOffset = size.minDimension.coerceAtLeast(1f)
                        val initialDerivative = 0.05f
                        val offset = interactiveHighlight.offset
                        translationX = maxOffset * tanh(initialDerivative * offset.x / maxOffset)
                        translationY = maxOffset * tanh(initialDerivative * offset.y / maxOffset)

                        val maxDragScale = 4.dp.toPx() / heightPx.coerceAtLeast(1f)
                        val offsetAngle = atan2(offset.y, offset.x)
                        scaleX = scale + maxDragScale * abs(cos(offsetAngle) * offset.x / size.maxDimension.coerceAtLeast(1f)) *
                            (width / heightPx.coerceAtLeast(1f)).fastCoerceAtMost(1f)
                        scaleY = scale + maxDragScale * abs(sin(offsetAngle) * offset.y / size.maxDimension.coerceAtLeast(1f)) *
                            (heightPx / width.coerceAtLeast(1f)).fastCoerceAtMost(1f)
                    }
                } else {
                    null
                },
                onDrawSurface = {
                    if (tint.isSpecified) {
                        drawRect(tint, blendMode = BlendMode.Hue)
                        drawRect(tint.copy(alpha = 0.78f))
                    }
                    if (effectiveSurface.isSpecified) {
                        drawRect(effectiveSurface)
                    }
                },
            )
            .clickable(
                enabled = enabled,
                interactionSource = null,
                indication = if (interactive) null else LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            )
            .then(
                if (interactive) {
                    Modifier
                        .then(interactiveHighlight.modifier)
                        .then(interactiveHighlight.gestureModifier)
                } else {
                    Modifier
                }
            )
            .height(height)
            .padding(horizontal = horizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}
