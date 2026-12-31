package io.github.ayankarmakar913.hyperion.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.ayankarmakar913.hyperion.BuildConfig
import io.github.ayankarmakar913.hyperion.data.AppLanguage
import io.github.ayankarmakar913.hyperion.data.AppPreferences
import io.github.ayankarmakar913.hyperion.data.DEFAULT_ACCENT_COLOR_HEX
import io.github.ayankarmakar913.hyperion.data.DEFAULT_BUTTON_COLOR_HEX
import io.github.ayankarmakar913.hyperion.data.DEFAULT_TOGGLE_COLOR_HEX
import io.github.ayankarmakar913.hyperion.data.DeviceInfoRepository
import io.github.ayankarmakar913.hyperion.data.HYPERION_COLOR_SWATCHES
import io.github.ayankarmakar913.hyperion.data.ReleaseInfo
import io.github.ayankarmakar913.hyperion.data.ThemeMode
import io.github.ayankarmakar913.hyperion.data.UpdateRepository
import io.github.ayankarmakar913.hyperion.data.WallpaperRepository
import io.github.ayankarmakar913.hyperion.data.normalizeHexOrEmpty
import io.github.ayankarmakar913.hyperion.ui.theme.contrastOn
import io.github.ayankarmakar913.hyperion.ui.design.HyperionButton
import io.github.ayankarmakar913.hyperion.ui.design.HyperionCard
import io.github.ayankarmakar913.hyperion.ui.design.HyperionCollapsibleCard
import io.github.ayankarmakar913.hyperion.ui.design.HyperionDialog
import io.github.ayankarmakar913.hyperion.ui.design.HyperionDivider
import io.github.ayankarmakar913.hyperion.ui.design.HyperionElasticColumn
import io.github.ayankarmakar913.hyperion.ui.design.HyperionInfoRow
import io.github.ayankarmakar913.hyperion.ui.design.HyperionRadioRow
import io.github.ayankarmakar913.hyperion.ui.design.HyperionResultDialog
import io.github.ayankarmakar913.hyperion.ui.design.HyperionSectionTitle
import io.github.ayankarmakar913.hyperion.ui.design.HyperionSegmentedControl
import io.github.ayankarmakar913.hyperion.ui.design.HyperionSpinner
import io.github.ayankarmakar913.hyperion.ui.design.HyperionTextField
import io.github.ayankarmakar913.hyperion.ui.design.HyperionToggle
import io.github.ayankarmakar913.hyperion.ui.glass.LocalAppBackdrop
import io.github.ayankarmakar913.hyperion.ui.glass.LocalHapticsEnabled
import io.github.ayankarmakar913.hyperion.ui.glass.LocalHyperionColors
import io.github.ayankarmakar913.hyperion.ui.glass.LocalTouchSoundsEnabled
import io.github.ayankarmakar913.hyperion.ui.glass.performClickHaptic
import io.github.ayankarmakar913.hyperion.ui.glass.playClickSound
import io.github.ayankarmakar913.hyperion.ui.i18n.LocalHyperionStrings
import io.github.ayankarmakar913.hyperion.ui.theme.LocalAppSettings
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    topClearance: Dp = 84.dp,
    onOpenTheme: () -> Unit = {},
    onOpenGlassSettings: () -> Unit = {},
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

    var checkingUpdate by remember { mutableStateOf(false) }
    var exportingReport by remember { mutableStateOf(false) }
    var pendingRelease by remember { mutableStateOf<ReleaseInfo?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var dialogResult by remember { mutableStateOf<Triple<String, String, Color>?>(null) }

    fun openUrl(url: String) {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    HyperionElasticColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = topClearance + 4.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // 1. Appearance (collapsible, closed by default)
        val appearanceSummary = buildString {
            append(if (settings.liquidGlassEnabled) "Liquid Glass" else "Miuix")
            append(" • ")
            append(
                when (settings.themeMode) {
                    ThemeMode.SYSTEM -> s.themeSystem
                    ThemeMode.LIGHT -> s.themeLight
                    ThemeMode.DARK -> s.themeDark
                }
            )
            if (settings.amoledEnabled) append(" • AMOLED")
        }
        HyperionCollapsibleCard(
            title = s.sectionAppearance,
            subtitle = appearanceSummary,
            initiallyExpanded = false,
            stateKey = "settings_appearance",
        ) {
            // Enable Liquid Glass toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    BasicText(
                        text = s.enableLiquidGlass,
                        style = TextStyle(colors.content, 15.sp, FontWeight.SemiBold),
                    )
                    Spacer(Modifier.height(2.dp))
                    BasicText(
                        text = s.enableLiquidGlassSub,
                        style = TextStyle(colors.contentSecondary, 12.sp),
                    )
                }
                HyperionToggle(
                    checked = settings.liquidGlassEnabled,
                    onCheckedChange = { AppPreferences.setLiquidGlassEnabled(it) },
                    backdrop = backdrop,
                    accentColor = colors.toggle,
                )
            }
            HyperionDivider()

            // Frosted Glass toggle (applies across both Liquid Glass and Miuix modes)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    BasicText(
                        text = s.frostedGlass,
                        style = TextStyle(colors.content, 15.sp, FontWeight.SemiBold),
                    )
                    Spacer(Modifier.height(2.dp))
                    BasicText(
                        text = s.frostedGlassSub,
                        style = TextStyle(colors.contentSecondary, 12.sp),
                    )
                }
                HyperionToggle(
                    checked = settings.frostedGlassEnabled,
                    onCheckedChange = { AppPreferences.setFrostedGlassEnabled(it) },
                    backdrop = backdrop,
                    accentColor = colors.toggle,
                )
            }
            AnimatedVisibility(
                visible = settings.liquidGlassEnabled || settings.frostedGlassEnabled,
                enter = expandVertically(tween(240)) + fadeIn(tween(200)),
                exit = shrinkVertically(tween(200)) + fadeOut(tween(160)),
            ) {
                Column {
                    HyperionDivider()
                    ActionRow(
                        icon = Icons.Rounded.AutoAwesome,
                        title = s.glassSettings,
                        subtitle = s.glassSettingsSub,
                        tint = colors.accent,
                        busy = false,
                        horizontalPadding = 0.dp,
                        onClick = onOpenGlassSettings,
                    )
                }
            }
            HyperionDivider()

            // Progressive blur on status bars (applies across both modes)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    BasicText(
                        text = s.progressiveStatusBlur,
                        style = TextStyle(colors.content, 15.sp, FontWeight.SemiBold),
                    )
                    Spacer(Modifier.height(2.dp))
                    BasicText(
                        text = s.progressiveStatusBlurSub,
                        style = TextStyle(colors.contentSecondary, 12.sp),
                    )
                }
                HyperionToggle(
                    checked = settings.progressiveStatusBlurEnabled,
                    onCheckedChange = { AppPreferences.setProgressiveStatusBlurEnabled(it) },
                    backdrop = backdrop,
                    accentColor = colors.toggle,
                )
            }
            HyperionDivider()

            // Theme Mode: System / Light / Dark (applies to background when no wallpaper is selected)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BasicText(
                    text = s.themeMode,
                    style = TextStyle(colors.content, 14.5.sp, FontWeight.SemiBold),
                )
                val themeModes = listOf(
                    ThemeMode.SYSTEM to s.themeSystem,
                    ThemeMode.LIGHT to s.themeLight,
                    ThemeMode.DARK to s.themeDark,
                )
                HyperionSegmentedControl(
                    options = themeModes.map { it.second },
                    selectedIndex = themeModes.indexOfFirst { it.first == settings.themeMode }.coerceAtLeast(0),
                    onSelected = { AppPreferences.setThemeMode(themeModes[it].first) },
                    accent = colors.accent,
                )
            }
            HyperionDivider()

            // AMOLED Black toggle (background-only in Liquid Glass & Frosted Glass modes)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    BasicText(
                        text = s.amoledMode,
                        style = TextStyle(colors.content, 15.sp, FontWeight.SemiBold),
                    )
                    Spacer(Modifier.height(2.dp))
                    BasicText(
                        text = s.amoledModeSub,
                        style = TextStyle(colors.contentSecondary, 12.sp),
                    )
                }
                HyperionToggle(
                    checked = settings.amoledEnabled,
                    onCheckedChange = { AppPreferences.setAmoledEnabled(it) },
                    backdrop = backdrop,
                    accentColor = colors.toggle,
                )
            }
            HyperionDivider()

            // Theme sub-page entry inside Appearance under AMOLED Black toggle
            ActionRow(
                icon = Icons.Rounded.Palette,
                title = s.themeSection,
                subtitle = if (settings.wallpaperEnabled && settings.wallpapers.isNotEmpty()) {
                    "${s.themeSectionSub} (${settings.wallpapers.size})"
                } else {
                    s.themeSectionSub
                },
                tint = colors.accent,
                busy = false,
                horizontalPadding = 0.dp,
                onClick = onOpenTheme,
            )
        }

        // 2. Language & Behavior (collapsible, closed by default)
        val curLang = settings.language
        val langDisplay = if (curLang.nativeName == curLang.englishName) {
            curLang.nativeName
        } else {
            "${curLang.nativeName} (${curLang.englishName})"
        }
        HyperionCollapsibleCard(
            title = s.sectionLanguageBehavior,
            subtitle = langDisplay,
            initiallyExpanded = false,
            stateKey = "settings_language_behavior",
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        performClickHaptic(view, hapticsEnabled)
                        playClickSound(view, touchSoundsEnabled)
                        showLanguageDialog = true
                    }
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    BasicText(
                        text = s.language,
                        style = TextStyle(colors.content, 15.sp, FontWeight.SemiBold),
                    )
                    Spacer(Modifier.height(2.dp))
                    BasicText(
                        text = langDisplay,
                        style = TextStyle(colors.contentSecondary, 12.sp),
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = colors.contentSecondary,
                    modifier = Modifier.size(19.dp),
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
                        text = s.hapticFeedback,
                        style = TextStyle(colors.content, 15.sp, FontWeight.SemiBold),
                    )
                    Spacer(Modifier.height(2.dp))
                    BasicText(
                        text = s.hapticFeedbackSub,
                        style = TextStyle(colors.contentSecondary, 12.sp),
                    )
                }
                HyperionToggle(
                    checked = settings.hapticsEnabled,
                    onCheckedChange = { AppPreferences.setHapticsEnabled(it) },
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
                        text = s.touchSounds,
                        style = TextStyle(colors.content, 15.sp, FontWeight.SemiBold),
                    )
                    Spacer(Modifier.height(2.dp))
                    BasicText(
                        text = s.touchSoundsSub,
                        style = TextStyle(colors.contentSecondary, 12.sp),
                    )
                }
                HyperionToggle(
                    checked = settings.touchSoundsEnabled,
                    onCheckedChange = { AppPreferences.setTouchSoundsEnabled(it) },
                    backdrop = backdrop,
                    accentColor = colors.toggle,
                )
            }
            HyperionDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    BasicText(
                        text = s.predictiveBack,
                        style = TextStyle(colors.content, 15.sp, FontWeight.SemiBold),
                    )
                    Spacer(Modifier.height(2.dp))
                    BasicText(
                        text = s.predictiveBackSub,
                        style = TextStyle(colors.contentSecondary, 12.sp),
                    )
                }
                HyperionToggle(
                    checked = settings.predictiveBackEnabled,
                    onCheckedChange = { AppPreferences.setPredictiveBackEnabled(it) },
                    backdrop = backdrop,
                    accentColor = colors.toggle,
                )
            }
        }

        // 3. Tools & Updates (collapsed by default)
        val channelLabel = if (BuildConfig.IS_PRERELEASE) "Beta" else "Stable"
        val channelColor = if (BuildConfig.IS_PRERELEASE) colors.amber else colors.green
        HyperionCollapsibleCard(
            title = s.sectionToolsUpdates,
            subtitle = "v${BuildConfig.VERSION_NAME} • $channelLabel • Updates, diagnostics & reset",
            initiallyExpanded = false,
            stateKey = "settings_tools_updates",
        ) {
            ActionRow(
                icon = Icons.Rounded.CloudDownload,
                title = s.checkForUpdates,
                subtitle = if (checkingUpdate) s.checkingUpdates else "${s.currentVersionPrefix}: v${BuildConfig.VERSION_NAME}",
                tint = colors.activeTab,
                busy = checkingUpdate,
                horizontalPadding = 0.dp,
                trailing = {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(channelColor.copy(alpha = 0.16f), CircleShape)
                            .border(0.75.dp, channelColor.copy(alpha = 0.40f), CircleShape)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        BasicText(
                            text = channelLabel,
                            style = TextStyle(channelColor, 10.5.sp, FontWeight.SemiBold),
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                },
                onClick = {
                    if (checkingUpdate) return@ActionRow
                    checkingUpdate = true
                    scope.launch {
                        val res = UpdateRepository.checkLatestRelease()
                        checkingUpdate = false
                        res.onSuccess { rel ->
                            if (rel != null && rel.isNewer) {
                                pendingRelease = rel
                            } else {
                                dialogResult = Triple(
                                    s.upToDateTitle,
                                    s.upToDateBody,
                                    colors.green,
                                )
                            }
                        }.onFailure { exc ->
                            dialogResult = Triple(
                                s.updateErrorTitle,
                                exc.message ?: "Failed to check GitHub Releases.",
                                colors.red,
                            )
                        }
                    }
                },
            )
            HyperionDivider()
            ActionRow(
                icon = Icons.Rounded.IosShare,
                title = s.exportReport,
                subtitle = s.exportReportSub,
                tint = colors.accent,
                busy = exportingReport,
                horizontalPadding = 0.dp,
                onClick = {
                    if (exportingReport) return@ActionRow
                    exportingReport = true
                    scope.launch {
                        val res = DeviceInfoRepository.exportDiagnosticsReport(context)
                        exportingReport = false
                        res.onSuccess { path ->
                            dialogResult = Triple(s.reportSavedTitle, path, colors.green)
                        }.onFailure { exc ->
                            dialogResult = Triple("Export Failed", exc.message ?: "Error writing report.", colors.red)
                        }
                    }
                },
            )
            HyperionDivider()
            ActionRow(
                icon = Icons.Rounded.Restore,
                title = s.resetSettings,
                subtitle = s.resetSettingsSub,
                tint = colors.red,
                busy = false,
                horizontalPadding = 0.dp,
                onClick = { showResetConfirm = true },
            )
        }

        // 4. About
        HyperionSectionTitle(s.sectionAbout)
        HyperionCard {
            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
                HyperionInfoRow(s.version, "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) • $channelLabel")
                HyperionInfoRow(s.developer, "Zed On")
                HyperionInfoRow(s.license, "MIT License")
            }
            HyperionDivider()
            LinkRow(
                title = s.repository,
                url = null,
                onClick = { openUrl(UpdateRepository.REPO_URL) },
            )
            HyperionDivider()
            LinkRow(
                title = s.telegram,
                url = null,
                onClick = { openUrl("https://t.me/Khabylame7") },
            )
        }
    }

    pendingRelease?.let { rel ->
        UpdateAvailableDialog(
            release = rel,
            onLater = {
                AppPreferences.setDismissedUpdateTag(rel.tagName)
                pendingRelease = null
            },
            onDismiss = { pendingRelease = null },
        )
    }

    if (showLanguageDialog) {
        LanguagePickerDialog(
            title = s.language,
            closeLabel = s.close,
            selectedLanguage = settings.language,
            onSelect = { lang ->
                AppPreferences.setLanguage(lang)
                showLanguageDialog = false
            },
            onDismiss = { showLanguageDialog = false },
        )
    }

    if (showResetConfirm) {
        HyperionDialog(
            title = s.resetConfirmTitle,
            titleColor = colors.red,
            onDismissRequest = { showResetConfirm = false },
            actions = { dlgBackdrop ->
                HyperionButton(
                    onClick = { showResetConfirm = false },
                    backdrop = dlgBackdrop,
                    modifier = Modifier.weight(1f),
                ) {
                    BasicText(s.cancel, style = TextStyle(colors.content, 14.sp, FontWeight.Medium))
                }
                HyperionButton(
                    onClick = {
                        AppPreferences.resetToDefaults()
                        WallpaperRepository.clearAllWallpapers(context)
                        showResetConfirm = false
                    },
                    backdrop = dlgBackdrop,
                    tint = colors.red,
                    modifier = Modifier.weight(1f),
                ) {
                    BasicText(s.reset, style = TextStyle(Color.White, 14.sp, FontWeight.SemiBold))
                }
            },
        ) {
            BasicText(
                text = s.resetConfirmBody,
                style = TextStyle(colors.contentSecondary, 13.5.sp),
            )
        }
    }

    dialogResult?.let { (title, message, color) ->
        HyperionResultDialog(
            title = title,
            message = message,
            accent = color,
            onDismiss = { dialogResult = null },
        )
    }
}

@Composable
internal fun ColorPickerSection(
    title: String,
    selectedHex: String,
    defaultHex: String,
    defaultLabel: String,
    applyLabel: String,
    hexPlaceholder: String,
    onSelectHex: (String) -> Unit,
) {
    val colors = LocalHyperionColors.current
    val backdrop = LocalAppBackdrop.current
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val touchSoundsEnabled = LocalTouchSoundsEnabled.current
    var hexDraft by remember(selectedHex) { mutableStateOf(selectedHex) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                text = title,
                style = TextStyle(colors.content, 14.5.sp, FontWeight.SemiBold),
            )
            if (!selectedHex.equals(defaultHex, ignoreCase = true)) {
                BasicText(
                    text = defaultLabel,
                    style = TextStyle(colors.accent, 12.sp, FontWeight.Medium),
                    modifier = Modifier.clickable {
                        performClickHaptic(view, hapticsEnabled)
                        playClickSound(view, touchSoundsEnabled)
                        onSelectHex(defaultHex)
                    },
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HYPERION_COLOR_SWATCHES.forEach { swatch ->
                val isSelected = selectedHex.equals(swatch.hex, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(swatch.color, CircleShape)
                        .border(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) colors.content else Color.Black.copy(alpha = 0.16f),
                            shape = CircleShape,
                        )
                        .clickable {
                            performClickHaptic(view, hapticsEnabled)
                            playClickSound(view, touchSoundsEnabled)
                            onSelectHex(swatch.hex)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = swatch.name,
                            tint = contrastOn(swatch.color),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HyperionTextField(
                value = hexDraft,
                onValueChange = { hexDraft = it.take(7) },
                placeholder = hexPlaceholder,
                monospace = true,
                modifier = Modifier.weight(1f),
            )
            HyperionButton(
                onClick = {
                    val norm = normalizeHexOrEmpty(hexDraft)
                    if (norm.isNotBlank()) onSelectHex(norm)
                },
                backdrop = backdrop,
                enabled = normalizeHexOrEmpty(hexDraft).isNotBlank(),
                height = 40.dp,
            ) {
                BasicText(
                    text = applyLabel,
                    style = TextStyle(colors.content, 13.sp, FontWeight.SemiBold),
                )
            }
        }
    }
}

@Composable
private fun ActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
    busy: Boolean,
    horizontalPadding: Dp = 18.dp,
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    val colors = LocalHyperionColors.current
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val touchSoundsEnabled = LocalTouchSoundsEnabled.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !busy) {
                performClickHaptic(view, hapticsEnabled)
                playClickSound(view, touchSoundsEnabled)
                onClick()
            }
            .padding(horizontal = horizontalPadding, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tint.copy(alpha = 0.15f), RoundedCornerShape(10.dp))
                .border(0.75.dp, tint.copy(alpha = 0.28f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            BasicText(
                text = title,
                style = TextStyle(colors.content, 14.5.sp, FontWeight.Medium),
            )
            Spacer(Modifier.height(1.dp))
            BasicText(
                text = subtitle,
                style = TextStyle(colors.contentSecondary, 11.5.sp),
            )
        }
        if (trailing != null) trailing()
        if (busy) {
            HyperionSpinner(size = 18.dp, strokeWidth = 2.dp, color = tint)
        } else {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = colors.contentSecondary,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

@Composable
private fun LinkRow(
    title: String,
    url: String?,
    onClick: () -> Unit,
) {
    val colors = LocalHyperionColors.current
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val touchSoundsEnabled = LocalTouchSoundsEnabled.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                performClickHaptic(view, hapticsEnabled)
                playClickSound(view, touchSoundsEnabled)
                onClick()
            }
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            BasicText(
                text = title,
                style = TextStyle(colors.content, 14.5.sp, FontWeight.Medium),
            )
            if (!url.isNullOrBlank()) {
                BasicText(
                    text = url,
                    style = TextStyle(colors.accent, 11.sp, fontFamily = FontFamily.Monospace),
                )
            }
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = colors.contentSecondary,
            modifier = Modifier.size(19.dp),
        )
    }
}
