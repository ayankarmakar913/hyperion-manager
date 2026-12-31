package io.github.ayankarmakar913.hyperion.ui

import android.graphics.Color as AndroidColor
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.shapes.RoundedRectangle
import io.github.ayankarmakar913.hyperion.data.HYPERION_COLOR_SWATCHES
import io.github.ayankarmakar913.hyperion.data.normalizeHexOrEmpty
import io.github.ayankarmakar913.hyperion.data.parseHexColor
import io.github.ayankarmakar913.hyperion.ui.design.HyperionButton
import io.github.ayankarmakar913.hyperion.ui.design.HyperionDialog
import io.github.ayankarmakar913.hyperion.ui.design.HyperionSegmentedControl
import io.github.ayankarmakar913.hyperion.ui.design.HyperionTextField
import io.github.ayankarmakar913.hyperion.ui.glass.LocalHapticsEnabled
import io.github.ayankarmakar913.hyperion.ui.glass.LocalHyperionColors
import io.github.ayankarmakar913.hyperion.ui.glass.LocalTouchSoundsEnabled
import io.github.ayankarmakar913.hyperion.ui.glass.performClickHaptic
import io.github.ayankarmakar913.hyperion.ui.glass.playClickSound
import io.github.ayankarmakar913.hyperion.ui.theme.contrastOn
import java.util.Locale
import kotlin.math.roundToInt

private fun colorToHex(color: Color): String {
    val argb = color.toArgb()
    val a = (argb ushr 24) and 0xFF
    val rgb = argb and 0xFFFFFF
    return if (a >= 255) {
        String.format(Locale.US, "#%06X", rgb)
    } else {
        String.format(Locale.US, "#%08X", argb)
    }
}

private fun hsvToColor(h: Float, s: Float, v: Float, a: Float = 1f): Color =
    Color(
        AndroidColor.HSVToColor(
            (a.coerceIn(0f, 1f) * 255f).roundToInt(),
            floatArrayOf(h.coerceIn(0f, 360f), s.coerceIn(0f, 1f), v.coerceIn(0f, 1f)),
        ),
    )

private fun colorToHsvArray(color: Color): FloatArray {
    val out = FloatArray(3)
    AndroidColor.colorToHSV(color.toArgb(), out)
    return out
}

@Composable
internal fun ColorPickerEntryRow(
    title: String,
    subtitle: String,
    colorHex: String,
    fallbackColor: Color,
    onClick: () -> Unit,
) {
    val colors = LocalHyperionColors.current
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val touchSoundsEnabled = LocalTouchSoundsEnabled.current
    val swatch = remember(colorHex, fallbackColor) { parseHexColor(colorHex, fallbackColor) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                performClickHaptic(view, hapticsEnabled)
                playClickSound(view, touchSoundsEnabled)
                onClick()
            }
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            BasicText(
                text = title,
                style = TextStyle(colors.content, 15.sp, FontWeight.SemiBold),
            )
            Spacer(Modifier.height(2.dp))
            BasicText(
                text = "${colorHex.uppercase(Locale.US)} • $subtitle",
                style = TextStyle(colors.contentSecondary, 12.sp, fontFamily = FontFamily.Monospace),
            )
        }
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(swatch, CircleShape)
                .border(
                    width = 1.dp,
                    color = if (colors.isLight) Color.Black.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.28f),
                    shape = CircleShape,
                ),
        )
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = colors.contentSecondary,
            modifier = Modifier.size(19.dp),
        )
    }
}

@Composable
internal fun HyperionColorPickerDialog(
    title: String,
    initialHex: String,
    defaultHex: String,
    defaultLabel: String,
    cancelLabel: String,
    applyLabel: String,
    hexPlaceholder: String,
    onDismiss: () -> Unit,
    onApply: (String) -> Unit,
) {
    val colors = LocalHyperionColors.current
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val touchSoundsEnabled = LocalTouchSoundsEnabled.current

    val startColor = remember {
        parseHexColor(initialHex, parseHexColor(defaultHex, colors.accent))
    }
    val startHsv = remember { colorToHsvArray(startColor) }

    var hue by remember { mutableFloatStateOf(startHsv[0]) }
    var sat by remember { mutableFloatStateOf(startHsv[1]) }
    var value by remember { mutableFloatStateOf(startHsv[2]) }
    var alpha by remember { mutableFloatStateOf(startColor.alpha) }
    var hexDraft by remember { mutableStateOf(colorToHex(startColor)) }
    var closing by remember { mutableStateOf(false) }
    var pickerTab by remember {
        mutableIntStateOf(
            if (HYPERION_COLOR_SWATCHES.any { it.hex.equals(colorToHex(startColor), ignoreCase = true) }) 0 else 1,
        )
    }

    val previewColor = remember(hue, sat, value, alpha) { hsvToColor(hue, sat, value, alpha) }
    val opaquePreviewColor = remember(hue, sat, value) { hsvToColor(hue, sat, value, 1f) }
    val previewHex = remember(previewColor) { colorToHex(previewColor) }
    val pureHueColor = remember(hue) { hsvToColor(hue, 1f, 1f) }
    val padShape = remember { RoundedRectangle(16.dp) }
    val hueStops = remember {
        listOf(
            Color(0xFFFF0000),
            Color(0xFFFFFF00),
            Color(0xFF00FF00),
            Color(0xFF00FFFF),
            Color(0xFF0000FF),
            Color(0xFFFF00FF),
            Color(0xFFFF0000),
        )
    }

    fun applyHexToHsv(hex: String) {
        val norm = normalizeHexOrEmpty(hex)
        if (norm.isNotEmpty()) {
            val c = parseHexColor(norm, previewColor)
            val hsv = colorToHsvArray(c)
            hue = hsv[0]
            sat = hsv[1]
            value = hsv[2]
            alpha = c.alpha
        }
    }

    HyperionDialog(
        title = title,
        onDismissRequest = {
            if (!closing) {
                closing = true
                onDismiss()
            }
        },
        actions = { dlgBackdrop ->
            HyperionButton(
                onClick = {
                    if (!closing) {
                        closing = true
                        onDismiss()
                    }
                },
                backdrop = dlgBackdrop,
                modifier = Modifier.weight(1f),
            ) {
                BasicText(
                    text = cancelLabel,
                    style = TextStyle(colors.content, 14.sp, FontWeight.Medium),
                )
            }
            HyperionButton(
                onClick = {
                    if (!closing) {
                        closing = true
                        val normalized = normalizeHexOrEmpty(hexDraft).ifEmpty { previewHex }
                        onApply(normalized)
                    }
                },
                backdrop = dlgBackdrop,
                tint = previewColor,
                modifier = Modifier.weight(1f),
            ) {
                BasicText(
                    text = applyLabel,
                    style = TextStyle(contrastOn(previewColor, colors.background), 14.sp, FontWeight.SemiBold),
                )
            }
        },
    ) {
        // Top draggable mode selector: Presets | Custom (Liquid Glass or Miuix bar)
        HyperionSegmentedControl(
            options = listOf("Presets", "Custom"),
            selectedIndex = pickerTab,
            onSelected = { pickerTab = it },
            accent = previewColor,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(8.dp))

        // Preview chip + Reset to Default
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(previewColor, CircleShape)
                        .border(
                            width = 1.dp,
                            color = if (colors.isLight) Color.Black.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.30f),
                            shape = CircleShape,
                        ),
                )
                BasicText(
                    text = previewHex,
                    style = TextStyle(
                        color = colors.content,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace,
                    ),
                )
            }
            val showDefault = !previewHex.equals(defaultHex, ignoreCase = true)
            BasicText(
                text = defaultLabel,
                style = TextStyle(
                    color = colors.accent.copy(alpha = if (showDefault) 1f else 0f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(enabled = showDefault && !closing) {
                        performClickHaptic(view, hapticsEnabled)
                        playClickSound(view, touchSoundsEnabled)
                        hexDraft = defaultHex.uppercase(Locale.US)
                        applyHexToHsv(defaultHex)
                    }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }

        Spacer(Modifier.height(6.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(),
        ) {
            if (pickerTab == 0) {
                // Preset color swatch grid (4 columns)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HYPERION_COLOR_SWATCHES.chunked(4).forEach { rowSwatches ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            rowSwatches.forEach { swatch ->
                                val isSelected = previewHex.equals(swatch.hex, ignoreCase = true)
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedRectangle(12.dp))
                                        .clickable {
                                            performClickHaptic(view, hapticsEnabled)
                                            playClickSound(view, touchSoundsEnabled)
                                            hexDraft = swatch.hex.uppercase(Locale.US)
                                            applyHexToHsv(swatch.hex)
                                        }
                                        .padding(vertical = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(swatch.color, CircleShape)
                                            .border(
                                                width = if (isSelected) 2.5.dp else 1.dp,
                                                color = if (isSelected) {
                                                    if (colors.isLight) Color.Black.copy(alpha = 0.72f) else Color.White
                                                } else {
                                                    if (colors.isLight) Color.Black.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.24f)
                                                },
                                                shape = CircleShape,
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = swatch.name,
                                                tint = contrastOn(swatch.color),
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                    BasicText(
                                        text = swatch.name,
                                        maxLines = 1,
                                        style = TextStyle(
                                            color = if (isSelected) colors.content else colors.contentSecondary,
                                            fontSize = 10.5.sp,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        ),
                                    )
                                }
                            }
                            repeat(4 - rowSwatches.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            } else {
                // 2D Saturation / Value gradient pad
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                        .clip(padShape)
                        .border(
                            width = 0.75.dp,
                            color = if (colors.isLight) Color.Black.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.22f),
                            shape = padShape,
                        )
                        .pointerInput(Unit) {
                            detectTapGestures { pos ->
                                sat = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                value = (1f - pos.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                hexDraft = colorToHex(hsvToColor(hue, sat, value, alpha))
                            }
                        }
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                sat = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                value = (1f - change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                hexDraft = colorToHex(hsvToColor(hue, sat, value, alpha))
                            }
                        },
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val r = 16.dp.toPx()
                        drawRoundRect(
                            brush = Brush.horizontalGradient(listOf(Color.White, pureHueColor)),
                            cornerRadius = CornerRadius(r, r),
                        )
                        drawRoundRect(
                            brush = Brush.verticalGradient(listOf(Color.Transparent, Color.Black)),
                            cornerRadius = CornerRadius(r, r),
                        )
                        val cx = (sat * size.width).coerceIn(0f, size.width)
                        val cy = ((1f - value) * size.height).coerceIn(0f, size.height)
                        drawCircle(
                            color = Color.Black.copy(alpha = 0.45f),
                            radius = 11.dp.toPx(),
                            center = Offset(cx, cy),
                            style = Stroke(width = 3.dp.toPx()),
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 10.dp.toPx(),
                            center = Offset(cx, cy),
                            style = Stroke(width = 2.2.dp.toPx()),
                        )
                        drawCircle(
                            color = previewColor,
                            radius = 7.5.dp.toPx(),
                            center = Offset(cx, cy),
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Full-spectrum Hue gradient slider bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp)
                        .clip(CircleShape)
                        .border(
                            width = 0.75.dp,
                            color = if (colors.isLight) Color.Black.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.22f),
                            shape = CircleShape,
                        )
                        .pointerInput(Unit) {
                            detectTapGestures { pos ->
                                hue = ((pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)) * 360f
                                hexDraft = colorToHex(hsvToColor(hue, sat, value, alpha))
                            }
                        }
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                hue = ((change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)) * 360f
                                hexDraft = colorToHex(hsvToColor(hue, sat, value, alpha))
                            }
                        },
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        drawRoundRect(
                            brush = Brush.horizontalGradient(hueStops),
                            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                        )
                        val hx = ((hue / 360f) * size.width).coerceIn(size.height / 2f, (size.width - size.height / 2f).coerceAtLeast(size.height / 2f))
                        val hy = size.height / 2f
                        drawCircle(
                            color = Color.Black.copy(alpha = 0.35f),
                            radius = size.height * 0.44f,
                            center = Offset(hx, hy),
                            style = Stroke(width = 3.dp.toPx()),
                        )
                        drawCircle(
                            color = Color.White,
                            radius = size.height * 0.40f,
                            center = Offset(hx, hy),
                            style = Stroke(width = 2.4.dp.toPx()),
                        )
                        drawCircle(
                            color = pureHueColor,
                            radius = size.height * 0.28f,
                            center = Offset(hx, hy),
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Paste / edit HEX code directly (#RRGGBB or #AARRGGBB)
                HyperionTextField(
                    value = hexDraft,
                    onValueChange = { raw ->
                        val cleaned = raw.trim().uppercase(Locale.US).take(9)
                        hexDraft = cleaned
                        if (normalizeHexOrEmpty(cleaned).isNotEmpty()) {
                            applyHexToHsv(cleaned)
                        }
                    },
                    placeholder = hexPlaceholder,
                    monospace = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Transparency / Opacity slider bar (available on both Presets & Custom tabs)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                text = "Opacity",
                style = TextStyle(colors.contentSecondary, 12.sp, FontWeight.Medium),
            )
            BasicText(
                text = "${(alpha * 100f).roundToInt()}%",
                style = TextStyle(colors.content, 12.sp, FontWeight.SemiBold, fontFamily = FontFamily.Monospace),
            )
        }
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .clip(CircleShape)
                .border(
                    width = 0.75.dp,
                    color = if (colors.isLight) Color.Black.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.22f),
                    shape = CircleShape,
                )
                .pointerInput(Unit) {
                    detectTapGestures { pos ->
                        alpha = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        hexDraft = colorToHex(hsvToColor(hue, sat, value, alpha))
                    }
                }
                .pointerInput(Unit) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        alpha = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        hexDraft = colorToHex(hsvToColor(hue, sat, value, alpha))
                    }
                },
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val cell = size.height / 3f
                val lightCell = if (colors.isLight) Color(0xFFFFFFFF) else Color(0xFF3A3A40)
                val darkCell = if (colors.isLight) Color(0xFFD5D5DC) else Color(0xFF232328)
                val cols = (size.width / cell).toInt() + 1
                val rows = 3
                for (r in 0 until rows) {
                    for (c in 0 until cols) {
                        drawRect(
                            color = if ((r + c) % 2 == 0) lightCell else darkCell,
                            topLeft = Offset(c * cell, r * cell),
                            size = androidx.compose.ui.geometry.Size(cell, cell),
                        )
                    }
                }
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(opaquePreviewColor.copy(alpha = 0f), opaquePreviewColor)),
                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                )
                val ax = (alpha * size.width).coerceIn(
                    size.height / 2f,
                    (size.width - size.height / 2f).coerceAtLeast(size.height / 2f),
                )
                val ay = size.height / 2f
                drawCircle(
                    color = Color.Black.copy(alpha = 0.35f),
                    radius = size.height * 0.44f,
                    center = Offset(ax, ay),
                    style = Stroke(width = 3.dp.toPx()),
                )
                drawCircle(
                    color = Color.White,
                    radius = size.height * 0.40f,
                    center = Offset(ax, ay),
                    style = Stroke(width = 2.4.dp.toPx()),
                )
                drawCircle(
                    color = previewColor,
                    radius = size.height * 0.28f,
                    center = Offset(ax, ay),
                )
            }
        }
    }
}
