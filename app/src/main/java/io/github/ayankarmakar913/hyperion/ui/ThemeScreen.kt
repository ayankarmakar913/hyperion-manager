package io.github.ayankarmakar913.hyperion.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import io.github.ayankarmakar913.hyperion.data.CacheLimitMode
import io.github.ayankarmakar913.hyperion.data.DEFAULT_ACCENT_COLOR_HEX
import io.github.ayankarmakar913.hyperion.data.DEFAULT_BUTTON_COLOR_HEX
import io.github.ayankarmakar913.hyperion.data.DEFAULT_TOGGLE_COLOR_HEX
import io.github.ayankarmakar913.hyperion.data.OnlineWallpaperRepository
import io.github.ayankarmakar913.hyperion.data.WallpaperCacheStats
import io.github.ayankarmakar913.hyperion.data.WallpaperRepository
import io.github.ayankarmakar913.hyperion.data.WallpaperSwitchMode
import io.github.ayankarmakar913.hyperion.ui.design.HyperionButton
import io.github.ayankarmakar913.hyperion.ui.design.HyperionCard
import io.github.ayankarmakar913.hyperion.ui.design.HyperionCollapsibleCard
import io.github.ayankarmakar913.hyperion.ui.design.HyperionDivider
import io.github.ayankarmakar913.hyperion.ui.design.HyperionElasticColumn
import io.github.ayankarmakar913.hyperion.ui.design.HyperionResultDialog
import io.github.ayankarmakar913.hyperion.ui.design.HyperionSectionTitle
import io.github.ayankarmakar913.hyperion.ui.design.HyperionSlider
import io.github.ayankarmakar913.hyperion.ui.design.HyperionSpinner
import io.github.ayankarmakar913.hyperion.ui.design.HyperionTextField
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ThemeScreen(
    topClearance: Dp = 84.dp,
    onOpenOnlineWallpapers: () -> Unit = {},
) {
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
    var noticeDialog by remember { mutableStateOf<Pair<String, String>?>(null) }
    var cacheStats by remember { mutableStateOf(WallpaperCacheStats(0, 0, 0L)) }
    var hoursDraft by remember(settings.wallpaperIntervalHours) {
        mutableStateOf(settings.wallpaperIntervalHours.toString())
    }
    var minsDraft by remember(settings.wallpaperIntervalMinutes) {
        mutableStateOf(settings.wallpaperIntervalMinutes.toString())
    }

    LaunchedEffect(Unit) {
        cacheStats = withContext(Dispatchers.IO) { OnlineWallpaperRepository.getCacheStats(context) }
    }

    val multiPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris: List<Uri> ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        importing = true
        scope.launch {
            val prevActive = AppPreferences.settings.value.activeWallpaperFile
            val prevEnabled = AppPreferences.settings.value.wallpaperEnabled
            val res = WallpaperRepository.importWallpapersWithDedup(context, uris)
            if (res.added.isNotEmpty()) {
                AppPreferences.addWallpapers(res.added)
                val firstNewIdx = AppPreferences.settings.value.wallpapers.indexOf(res.added.first())
                if (firstNewIdx >= 0) AppPreferences.selectWallpaper(firstNewIdx)
            }
            if (res.existingMatches.isNotEmpty()) {
                if (res.added.isEmpty() && res.existingMatches.size == 1) {
                    val dupName = res.existingMatches.first()
                    if (prevEnabled && dupName == prevActive) {
                        noticeDialog = "Already Applied" to "This wallpaper is already applied."
                    } else {
                        val dupIdx = AppPreferences.settings.value.wallpapers.indexOf(dupName)
                        if (dupIdx >= 0) AppPreferences.selectWallpaper(dupIdx)
                        noticeDialog = "Already Added" to "This wallpaper was already saved and has been applied."
                    }
                } else if (res.added.isEmpty()) {
                    noticeDialog = "Already Added" to "All selected wallpapers are already saved."
                } else {
                    noticeDialog = "Imported" to "Added ${res.added.size} new wallpaper(s). ${res.existingMatches.size} duplicate(s) already existed."
                }
            }
            importing = false
        }
    }

    HyperionElasticColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = topClearance + 4.dp, bottom = 36.dp),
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
                    checked = settings.wallpaperEnabled,
                    onCheckedChange = { AppPreferences.setWallpaperEnabled(it) },
                    backdrop = backdrop,
                    accentColor = colors.toggle,
                )
            }

            AnimatedVisibility(visible = settings.wallpaperEnabled) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HyperionDivider()

                    // Saved Wallpaper Thumbnails + Local / Online buttons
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
                                    val isActive = idx == settings.activeWallpaperIndex.coerceIn(0, settings.wallpapers.lastIndex)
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
                                tint = colors.button,
                                enabled = !importing,
                                height = 42.dp,
                                modifier = Modifier.weight(1f),
                            ) {
                                if (importing) {
                                    HyperionSpinner(size = 16.dp, strokeWidth = 2.dp, color = contrastOn(colors.button))
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.AddPhotoAlternate,
                                        contentDescription = null,
                                        tint = contrastOn(colors.button),
                                        modifier = Modifier.size(17.dp),
                                    )
                                }
                                BasicText(
                                    text = s.addWallpaper,
                                    maxLines = 1,
                                    style = TextStyle(contrastOn(colors.button), 12.5.sp, FontWeight.SemiBold),
                                )
                            }
                            HyperionButton(
                                onClick = onOpenOnlineWallpapers,
                                backdrop = backdrop,
                                height = 42.dp,
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudDownload,
                                    contentDescription = null,
                                    tint = colors.content,
                                    modifier = Modifier.size(17.dp),
                                )
                                BasicText(
                                    text = s.onlineWallpaper,
                                    maxLines = 1,
                                    style = TextStyle(colors.content, 12.5.sp, FontWeight.SemiBold),
                                )
                            }
                        }
                    }

                    HyperionDivider()

                    // Wallpaper Settings (Dim, Blur & Switching) right under Local / Online Wallpaper
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        BasicText(
                            text = "Wallpaper Settings",
                            style = TextStyle(colors.contentSecondary, 12.sp, FontWeight.SemiBold),
                        )
                        HyperionSlider(
                            value = settings.wallpaperDim,
                            onValueChange = { AppPreferences.setWallpaperDim(it) },
                            valueRange = 0f..0.90f,
                            label = s.wallpaperDim,
                            valueLabel = "${(settings.wallpaperDim * 100f).roundToInt()}%",
                        )
                        HyperionSlider(
                            value = settings.wallpaperBlur,
                            onValueChange = { AppPreferences.setWallpaperBlur(it) },
                            valueRange = 0f..30f,
                            label = s.wallpaperBlur,
                            valueLabel = "${settings.wallpaperBlur.roundToInt()} dp",
                        )

                        if (settings.wallpapers.size >= 2) {
                            HyperionDivider()
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                BasicText(
                                    text = s.wallpaperSwitching,
                                    style = TextStyle(colors.content, 14.5.sp, FontWeight.SemiBold),
                                )
                                val switchOptions = listOf(
                                    WallpaperSwitchMode.MANUAL to s.wpSwitchManual,
                                    WallpaperSwitchMode.ON_OPEN to s.wpSwitchOnOpen,
                                    WallpaperSwitchMode.TIMED to s.wpSwitchTimer,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    switchOptions.forEach { (mode, label) ->
                                        val selected = settings.wallpaperSwitchMode == mode
                                        val chipBg = if (selected) colors.accent else colors.fieldSurface
                                        val chipFg = if (selected) contrastOn(colors.accent) else colors.content
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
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
                                                .padding(horizontal = 10.dp, vertical = 9.dp),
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

                                if (settings.wallpaperSwitchMode == WallpaperSwitchMode.TIMED) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            BasicText(
                                                text = s.hoursLabel,
                                                style = TextStyle(colors.contentSecondary, 11.5.sp, FontWeight.Medium),
                                                modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
                                            )
                                            HyperionTextField(
                                                value = hoursDraft,
                                                onValueChange = { raw ->
                                                    hoursDraft = raw.filter { it.isDigit() }.take(2)
                                                },
                                                placeholder = "0",
                                                monospace = true,
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            BasicText(
                                                text = s.minutesLabel,
                                                style = TextStyle(colors.contentSecondary, 11.5.sp, FontWeight.Medium),
                                                modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
                                            )
                                            HyperionTextField(
                                                value = minsDraft,
                                                onValueChange = { raw ->
                                                    minsDraft = raw.filter { it.isDigit() }.take(2)
                                                },
                                                placeholder = "5",
                                                monospace = true,
                                            )
                                        }
                                        Column {
                                            Spacer(Modifier.height(17.dp))
                                            HyperionButton(
                                                onClick = {
                                                    val h = (hoursDraft.toIntOrNull() ?: 0).coerceIn(0, 99)
                                                    val m = (minsDraft.toIntOrNull() ?: 0).coerceIn(0, 59)
                                                    val finalM = if (h == 0 && m == 0) 1 else m
                                                    hoursDraft = h.toString()
                                                    minsDraft = finalM.toString()
                                                    AppPreferences.setWallpaperInterval(h, finalM)
                                                },
                                                backdrop = backdrop,
                                                tint = colors.button,
                                                height = 44.dp,
                                            ) {
                                                BasicText(
                                                    text = s.applyHex,
                                                    style = TextStyle(contrastOn(colors.button), 13.sp, FontWeight.SemiBold),
                                                )
                                            }
                                        }
                                    }
                                    val activeH = settings.wallpaperIntervalHours
                                    val activeM = settings.wallpaperIntervalMinutes
                                    val summary = buildString {
                                        append("Switches every ")
                                        if (activeH > 0) append("${activeH}h ")
                                        append("${activeM}m")
                                    }
                                    BasicText(
                                        text = summary,
                                        style = TextStyle(colors.contentSecondary, 11.5.sp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Wallpaper Cache (collapsed by default — MB/GB or count limit + clear)
        val usedStr = formatCacheBytes(cacheStats.totalBytes)
        val limitStr = when (settings.wallpaperCacheLimitMode) {
            CacheLimitMode.SIZE -> formatCacheLimitMb(settings.wallpaperCacheLimitMb)
            CacheLimitMode.COUNT -> "${settings.wallpaperCacheLimitCount} wallpapers"
        }
        HyperionCollapsibleCard(
            title = "Wallpaper Cache",
            subtitle = "$usedStr • ${cacheStats.fullCount} cached (Limit: $limitStr)",
            initiallyExpanded = false,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BasicText(
                    text = "Limit Mode",
                    style = TextStyle(colors.content, 14.5.sp, FontWeight.SemiBold),
                )
                val modes = listOf(
                    CacheLimitMode.SIZE to "Size (MB / GB)",
                    CacheLimitMode.COUNT to "Wallpaper Count",
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    modes.forEach { (mode, label) ->
                        val selected = settings.wallpaperCacheLimitMode == mode
                        val chipBg = if (selected) colors.accent else colors.fieldSurface
                        val chipFg = if (selected) contrastOn(colors.accent) else colors.content
                        Box(
                            modifier = Modifier
                                .weight(1f)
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
                                        AppPreferences.setWallpaperCacheLimitMode(mode)
                                        scope.launch {
                                            cacheStats = withContext(Dispatchers.IO) {
                                                OnlineWallpaperRepository.enforceCacheLimit(context)
                                                OnlineWallpaperRepository.getCacheStats(context)
                                            }
                                        }
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            BasicText(
                                text = label,
                                maxLines = 1,
                                style = TextStyle(
                                    color = chipFg,
                                    fontSize = 12.5.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                            )
                        }
                    }
                }
                if (settings.wallpaperCacheLimitMode == CacheLimitMode.SIZE) {
                    HyperionSlider(
                        value = settings.wallpaperCacheLimitMb.toFloat(),
                        onValueChange = { raw ->
                            val snapped = if (raw < 200f) {
                                ((raw / 25f).roundToInt() * 25).coerceIn(25, 2048)
                            } else {
                                ((raw / 64f).roundToInt() * 64).coerceIn(25, 2048)
                            }
                            AppPreferences.setWallpaperCacheLimitMb(snapped)
                        },
                        onValueChangeFinished = {
                            scope.launch {
                                cacheStats = withContext(Dispatchers.IO) {
                                    OnlineWallpaperRepository.enforceCacheLimit(context)
                                    OnlineWallpaperRepository.getCacheStats(context)
                                }
                            }
                        },
                        valueRange = 25f..2048f,
                        label = "Cache Size Limit",
                        valueLabel = formatCacheLimitMb(settings.wallpaperCacheLimitMb),
                    )
                } else {
                    HyperionSlider(
                        value = settings.wallpaperCacheLimitCount.toFloat(),
                        onValueChange = { raw ->
                            val snapped = ((raw / 10f).roundToInt() * 10).coerceIn(10, 500)
                            AppPreferences.setWallpaperCacheLimitCount(snapped)
                        },
                        onValueChangeFinished = {
                            scope.launch {
                                cacheStats = withContext(Dispatchers.IO) {
                                    OnlineWallpaperRepository.enforceCacheLimit(context)
                                    OnlineWallpaperRepository.getCacheStats(context)
                                }
                            }
                        },
                        valueRange = 10f..500f,
                        label = "Wallpaper Count Limit",
                        valueLabel = "${settings.wallpaperCacheLimitCount} wallpapers",
                    )
                }
                BasicText(
                    text = "Previews: ${cacheStats.thumbCount} cached • Full downloads: ${cacheStats.fullCount} cached",
                    style = TextStyle(colors.contentSecondary, 11.5.sp),
                )
                HyperionButton(
                    onClick = {
                        scope.launch {
                            val freedBytes = cacheStats.totalBytes
                            cacheStats = withContext(Dispatchers.IO) {
                                OnlineWallpaperRepository.clearCache(context)
                                OnlineWallpaperRepository.getCacheStats(context)
                            }
                            noticeDialog = "Cache Cleared" to "Freed ${formatCacheBytes(freedBytes)} of cached wallpaper previews and downloads."
                        }
                    },
                    backdrop = backdrop,
                    tint = colors.red,
                    height = 42.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(17.dp),
                    )
                    BasicText(
                        text = "Clear Wallpaper Cache",
                        style = TextStyle(Color.White, 13.sp, FontWeight.SemiBold),
                    )
                }
            }
        }

        // 3. Colors (collapsed by default) — 3 categories: Toggle (incl. sliders), Button, Accent (incl. active tabs)
        HyperionCollapsibleCard(
            title = s.sectionColors,
            subtitle = "Toggle, button & accent colors",
            initiallyExpanded = false,
        ) {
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
                title = s.buttonColor,
                selectedHex = settings.buttonColorHex,
                defaultHex = DEFAULT_BUTTON_COLOR_HEX,
                defaultLabel = s.defaultColor,
                applyLabel = s.applyHex,
                hexPlaceholder = s.hexPlaceholder,
                onSelectHex = { AppPreferences.setButtonColorHex(it) },
            )
            HyperionDivider()
            ColorPickerSection(
                title = s.accentColor,
                selectedHex = settings.accentColorHex,
                defaultHex = DEFAULT_ACCENT_COLOR_HEX,
                defaultLabel = s.defaultColor,
                applyLabel = s.applyHex,
                hexPlaceholder = s.hexPlaceholder,
                onSelectHex = { AppPreferences.setAccentColorHex(it) },
            )
        }
    }

    noticeDialog?.let { (title, message) ->
        HyperionResultDialog(
            title = title,
            message = message,
            accent = colors.accent,
            onDismiss = { noticeDialog = null },
        )
    }
}

private fun formatCacheBytes(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb)
    return String.format(Locale.US, "%.2f GB", mb / 1024.0)
}

private fun formatCacheLimitMb(mb: Int): String =
    if (mb >= 1024) String.format(Locale.US, "%.1f GB", mb / 1024.0) else "$mb MB"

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
