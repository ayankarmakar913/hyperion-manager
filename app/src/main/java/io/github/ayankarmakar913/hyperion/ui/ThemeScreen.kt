package io.github.ayankarmakar913.hyperion.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.ayankarmakar913.hyperion.data.AppPreferences
import io.github.ayankarmakar913.hyperion.data.DEFAULT_ACCENT_COLOR_HEX
import io.github.ayankarmakar913.hyperion.data.DEFAULT_ACTIVE_TAB_COLOR_HEX
import io.github.ayankarmakar913.hyperion.data.DEFAULT_TOGGLE_COLOR_HEX
import io.github.ayankarmakar913.hyperion.data.WallpaperRepository
import io.github.ayankarmakar913.hyperion.data.WallpaperSwitchMode
import io.github.ayankarmakar913.hyperion.ui.design.HyperionButton
import io.github.ayankarmakar913.hyperion.ui.design.HyperionCard
import io.github.ayankarmakar913.hyperion.ui.design.HyperionDivider
import io.github.ayankarmakar913.hyperion.ui.design.HyperionSectionTitle
import io.github.ayankarmakar913.hyperion.ui.design.HyperionSlider
import io.github.ayankarmakar913.hyperion.ui.design.HyperionSpinner
import io.github.ayankarmakar913.hyperion.ui.design.HyperionToggle
import io.github.ayankarmakar913.hyperion.ui.glass.LocalAppBackdrop
import io.github.ayankarmakar913.hyperion.ui.glass.LocalHapticsEnabled
import io.github.ayankarmakar913.hyperion.ui.glass.LocalHyperionColors
import io.github.ayankarmakar913.hyperion.ui.glass.LocalTouchSoundsEnabled
import io.github.ayankarmakar913.hyperion.ui.glass.performClickHaptic
import io.github.ayankarmakar913.hyperion.ui.glass.performLightToggleHaptic
import io.github.ayankarmakar913.hyperion.ui.glass.playClickSound
import io.github.ayankarmakar913.hyperion.ui.i18n.LocalHyperionStrings
import io.github.ayankarmakar913.hyperion.ui.theme.LocalAppSettings
import io.github.ayankarmakar913.hyperion.ui.theme.contrastOn
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun ThemeScreen(topClearance: Dp = 84.dp) {
    val context = LocalContext.current
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val touchSoundsEnabled = LocalTouchSoundsEnabled.current
    val scope = rememberCoroutineScope()
    val colors = LocalHyperionColors.current
    val s = LocalHyperionStrings.current
    val settings = LocalAppSettings.current
    val backdrop = LocalAppBackdrop.current

    var importing by remember { mutableStateOf(false) }

    val multiPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris: List<Uri> ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        importing = true
        scope.launch {
            val saved = WallpaperRepository.importWallpapers(context, uris)
            if (saved.isNotEmpty()) {
                AppPreferences.addWallpapers(saved)
            }
            importing = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = topClearance + 4.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // 1. Custom Wallpapers & Multi-Wallpaper Switching
        HyperionSectionTitle(s.sectionWallpaper)
        HyperionCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    BasicText(
                        text = s.enableWallpaper,
                        style = TextStyle(colors.content, 15.sp, FontWeight.SemiBold),
                    )
                    Spacer(Modifier.height(2.dp))
                    BasicText(
                        text = s.enableWallpaperSub,
                        style = TextStyle(colors.contentSecondary, 12.sp),
                    )
                }
                HyperionToggle(
                    checked = settings.wallpaperEnabled && settings.wallpapers.isNotEmpty(),
                    enabled = settings.wallpapers.isNotEmpty(),
                    onCheckedChange = { AppPreferences.setWallpaperEnabled(it) },
                    backdrop = backdrop,
                    accentColor = colors.toggle,
                )
            }
            HyperionDivider()

            // Saved Wallpaper Thumbnails
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (settings.wallpapers.isEmpty()) {
                    BasicText(
                        text = s.noWallpapers,
                        style = TextStyle(colors.contentSecondary, 12.5.sp, lineHeight = 18.sp),
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        settings.wallpapers.forEachIndexed { idx, fileName ->
                            val isActive = idx == settings.activeWallpaperIndex.coerceIn(0, settings.wallpapers.lastIndex) &&
                                settings.wallpaperEnabled
                            WallpaperThumbCard(
                                fileName = fileName,
                                selected = isActive,
                                onSelect = {
                                    performLightToggleHaptic(view, true, hapticsEnabled)
                                    playClickSound(view, touchSoundsEnabled)
                                    AppPreferences.selectWallpaper(idx)
                                },
                                onDelete = {
                                    performClickHaptic(view, hapticsEnabled)
                                    playClickSound(view, touchSoundsEnabled)
                                    AppPreferences.removeWallpaper(fileName)
                                    WallpaperRepository.deleteWallpaper(context, fileName)
                                },
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HyperionButton(
                        onClick = { multiPicker.launch(arrayOf("image/*")) },
                        backdrop = backdrop,
                        tint = colors.accent,
                        enabled = !importing,
                        height = 42.dp,
                        modifier = Modifier.weight(1f),
                    ) {
                        if (importing) {
                            HyperionSpinner(size = 16.dp, strokeWidth = 2.dp, color = contrastOn(colors.accent))
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = null,
                                tint = contrastOn(colors.accent),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        BasicText(
                            text = s.addWallpaper,
                            style = TextStyle(contrastOn(colors.accent), 13.5.sp, FontWeight.SemiBold),
                        )
                    }
                    if (settings.wallpapers.size >= 2) {
                        HyperionButton(
                            onClick = { AppPreferences.nextWallpaper() },
                            backdrop = backdrop,
                            height = 42.dp,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = s.nextWallpaper,
                                tint = colors.content,
                                modifier = Modifier.size(18.dp),
                            )
                            BasicText(
                                text = s.nextWallpaper,
                                style = TextStyle(colors.content, 13.5.sp, FontWeight.Medium),
                            )
                        }
                    }
                }
            }

            HyperionDivider()

            // Dim & Blur sliders
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                HyperionSlider(
                    value = settings.wallpaperDim,
                    onValueChange = { AppPreferences.setWallpaperDim(it) },
                    valueRange = 0f..0.90f,
                    label = s.wallpaperDim,
                    valueLabel = "${(settings.wallpaperDim * 100f).roundToInt()}%",
                    accent = colors.accent,
                )
                HyperionSlider(
                    value = settings.wallpaperBlur,
                    onValueChange = { AppPreferences.setWallpaperBlur(it) },
                    valueRange = 0f..30f,
                    label = s.wallpaperBlur,
                    valueLabel = "${settings.wallpaperBlur.roundToInt()} dp",
                    accent = colors.accent,
                )
            }

            if (settings.wallpapers.size >= 2) {
                HyperionDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BasicText(
                        text = s.wallpaperSwitching,
                        style = TextStyle(colors.content, 14.5.sp, FontWeight.SemiBold),
                    )
                    val switchOptions = listOf(
                        WallpaperSwitchMode.MANUAL to s.wpSwitchManual,
                        WallpaperSwitchMode.ON_OPEN to s.wpSwitchOnOpen,
                        WallpaperSwitchMode.TIMED_1M to s.wpSwitch1m,
                        WallpaperSwitchMode.TIMED_5M to s.wpSwitch5m,
                        WallpaperSwitchMode.TIMED_15M to s.wpSwitch15m,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        switchOptions.forEach { (mode, label) ->
                            val selected = settings.wallpaperSwitchMode == mode
                            val chipBg = if (selected) colors.accent else colors.fieldSurface
                            val chipFg = if (selected) contrastOn(colors.accent) else colors.content
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(chipBg, CircleShape)
                                    .border(
                                        width = 0.75.dp,
                                        color = if (selected) colors.accent else colors.cardBorder,
                                        shape = CircleShape,
                                    )
                                    .clickable(role = Role.RadioButton) {
                                        if (!selected) {
                                            performLightToggleHaptic(view, true, hapticsEnabled)
                                            playClickSound(view, touchSoundsEnabled)
                                            AppPreferences.setWallpaperSwitchMode(mode)
                                        }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                BasicText(
                                    text = label,
                                    style = TextStyle(
                                        color = chipFg,
                                        fontSize = 12.5.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    ),
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Colors (moved from Settings Appearance)
        HyperionSectionTitle(s.sectionColors)
        HyperionCard {
            ColorPickerSection(
                title = s.toggleColor,
                selectedHex = settings.toggleColorHex,
                defaultHex = DEFAULT_TOGGLE_COLOR_HEX,
                defaultLabel = s.defaultColor,
                applyLabel = s.applyHex,
                hexPlaceholder = s.hexPlaceholder,
                onSelectHex = { AppPreferences.setToggleColorHex(it) },
            )
            HyperionDivider()
            ColorPickerSection(
                title = s.buttonAccentColor,
                selectedHex = settings.accentColorHex,
                defaultHex = DEFAULT_ACCENT_COLOR_HEX,
                defaultLabel = s.defaultColor,
                applyLabel = s.applyHex,
                hexPlaceholder = s.hexPlaceholder,
                onSelectHex = { AppPreferences.setAccentColorHex(it) },
            )
            HyperionDivider()
            ColorPickerSection(
                title = s.activeTabColor,
                selectedHex = settings.activeTabColorHex,
                defaultHex = DEFAULT_ACTIVE_TAB_COLOR_HEX,
                defaultLabel = s.defaultColor,
                applyLabel = s.applyHex,
                hexPlaceholder = s.hexPlaceholder,
                onSelectHex = { AppPreferences.setActiveTabColorHex(it) },
            )
        }
    }
}

@Composable
private fun WallpaperThumbCard(
    fileName: String,
    selected: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
) {
    val context = LocalContext.current
    val colors = LocalHyperionColors.current
    val shape = RoundedCornerShape(14.dp)

    val thumb by produceState<ImageBitmap?>(initialValue = null, key1 = fileName) {
        value = WallpaperRepository.loadThumbnail(context, fileName)
    }

    Box(
        modifier = Modifier
            .width(86.dp)
            .height(136.dp)
            .clip(shape)
            .background(colors.fieldSurface, shape)
            .border(
                width = if (selected) 2.5.dp else 0.75.dp,
                color = if (selected) colors.accent else colors.cardBorder,
                shape = shape,
            )
            .clickable(onClick = onSelect),
    ) {
        val img = thumb
        if (img != null) {
            Image(
                bitmap = img,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        // Delete badge (top-right)
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(5.dp)
                .size(24.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.60f), CircleShape)
                .clickable(role = Role.Button, onClick = onDelete),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Delete,
                contentDescription = "Remove wallpaper",
                tint = colors.red,
                modifier = Modifier.size(14.dp),
            )
        }
        // Active checkmark badge (bottom-right)
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(colors.accent, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Active wallpaper",
                    tint = contrastOn(colors.accent),
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}
