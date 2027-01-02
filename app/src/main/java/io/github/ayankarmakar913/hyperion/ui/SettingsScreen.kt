package io.github.ayankarmakar913.hyperion.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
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
import io.github.ayankarmakar913.hyperion.data.OnlineWallpaperCategory
import io.github.ayankarmakar913.hyperion.data.OnlineWallpaperItem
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
import io.github.ayankarmakar913.hyperion.ui.design.setHyperionCardExpanded
import io.github.ayankarmakar913.hyperion.ui.glass.LocalAppBackdrop
import io.github.ayankarmakar913.hyperion.ui.glass.LocalHapticsEnabled
import io.github.ayankarmakar913.hyperion.ui.glass.LocalHyperionColors
import io.github.ayankarmakar913.hyperion.ui.glass.LocalTouchSoundsEnabled
import io.github.ayankarmakar913.hyperion.ui.glass.performClickHaptic
import io.github.ayankarmakar913.hyperion.ui.glass.playClickSound
import io.github.ayankarmakar913.hyperion.ui.i18n.LocalHyperionStrings
import io.github.ayankarmakar913.hyperion.ui.theme.LocalAppSettings
import kotlinx.coroutines.launch

private enum class SettingsPaneSection {
    APPEARANCE,
    LANGUAGE_BEHAVIOR,
    TOOLS_UPDATES,
    ABOUT,
}

private fun syncPortraitCardsToSection(section: SettingsPaneSection) {
    setHyperionCardExpanded("settings_appearance", section == SettingsPaneSection.APPEARANCE)
    setHyperionCardExpanded("settings_language_behavior", section == SettingsPaneSection.LANGUAGE_BEHAVIOR)
    setHyperionCardExpanded("settings_tools_updates", section == SettingsPaneSection.TOOLS_UPDATES)
}

@Composable
fun SettingsScreen(
    topClearance: Dp = 84.dp,
    isDualPane: Boolean = false,
    showTheme: Boolean = false,
    showGlassSettings: Boolean = false,
    showOnlineWallpapers: Boolean = false,
    showSelectedWallpapers: Boolean = false,
    onlineCategories: List<OnlineWallpaperCategory> = emptyList(),
    onlineSelectedIdx: Int = 0,
    onlineItems: List<OnlineWallpaperItem> = emptyList(),
    onlineLoadingCats: Boolean = false,
    onlineLoadingItems: Boolean = false,
    onlineError: String? = null,
    onRefreshOnline: () -> Unit = {},
    onOpenTheme: () -> Unit = {},
    onOpenGlassSettings: () -> Unit = {},
    onOpenOnlineWallpapers: () -> Unit = {},
    onOpenSelectedWallpapers: () -> Unit = {},
    onOpenOnlineCategory: (String) -> Unit = {},
    onNavigateToTab: (Int) -> Unit = {},
    onClearSubRoutes: () -> Unit = {},
    activeSectionIndex: Int = 0,
    onSelectSection: (Int) -> Unit = {},
    selectedWpSelectionMode: Boolean = false,
    selectedWpFiles: Set<String> = emptySet(),
    selectedWpConfirmRemove: Boolean = false,
    onSelectedWpSelectionModeChange: (Boolean) -> Unit = {},
    onSelectedWpFilesChange: (Set<String>) -> Unit = {},
    onSelectedWpConfirmRemoveChange: (Boolean) -> Unit = {},
) {
    val context = LocalContext.current
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val touchSoundsEnabled = LocalTouchSoundsEnabled.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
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
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val searchIndex = remember(s, onlineCategories) { buildGlobalSearchIndex(s, onlineCategories) }
    val searchResults = remember(searchIndex, searchQuery) { rankSettingsSearch(searchIndex, searchQuery) }
    // Hoisted to MainActivity so reopening Settings resets to Appearance while rotations preserve it
    val activeSection = SettingsPaneSection.entries[activeSectionIndex.coerceIn(0, SettingsPaneSection.entries.lastIndex)]

    fun openUrl(url: String) {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun checkUpdates() {
        if (checkingUpdate) return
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
    }

    fun exportReport() {
        if (exportingReport) return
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
    }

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
    val curLang = settings.language
    val langDisplay = if (curLang.nativeName == curLang.englishName) {
        curLang.nativeName
    } else {
        "${curLang.nativeName} (${curLang.englishName})"
    }
    val channelLabel = if (BuildConfig.IS_PRERELEASE) "Beta" else "Stable"
    val channelColor = if (BuildConfig.IS_PRERELEASE) colors.amber else colors.green
    val toolsSummary = "v${BuildConfig.VERSION_NAME} • $channelLabel • Updates, diagnostics & reset"
    val aboutSummary = "v${BuildConfig.VERSION_NAME} • Zed On"

    fun handleSearchTarget(target: SearchTarget, clearQuery: Boolean) {
        when (target) {
            is SearchTarget.SettingsSection -> {
                val sec = SettingsPaneSection.entries[target.sectionIndex.coerceIn(0, SettingsPaneSection.entries.lastIndex)]
                syncPortraitCardsToSection(sec)
                onSelectSection(sec.ordinal)
                if (showOnlineWallpapers || showSelectedWallpapers || showGlassSettings || showTheme) {
                    onClearSubRoutes()
                }
            }
            SearchTarget.ThemePage -> {
                syncPortraitCardsToSection(SettingsPaneSection.APPEARANCE)
                onSelectSection(SettingsPaneSection.APPEARANCE.ordinal)
                if (showOnlineWallpapers || showSelectedWallpapers || showGlassSettings) onClearSubRoutes()
                if (!showTheme) onOpenTheme()
            }
            SearchTarget.GlassSettingsPage -> {
                syncPortraitCardsToSection(SettingsPaneSection.APPEARANCE)
                onSelectSection(SettingsPaneSection.APPEARANCE.ordinal)
                if (showOnlineWallpapers || showSelectedWallpapers || showTheme) onClearSubRoutes()
                if (!showGlassSettings) onOpenGlassSettings()
            }
            SearchTarget.OnlineWallpapersPage -> {
                syncPortraitCardsToSection(SettingsPaneSection.APPEARANCE)
                onSelectSection(SettingsPaneSection.APPEARANCE.ordinal)
                onOpenOnlineWallpapers()
            }
            SearchTarget.SelectedWallpapersPage -> {
                syncPortraitCardsToSection(SettingsPaneSection.APPEARANCE)
                onSelectSection(SettingsPaneSection.APPEARANCE.ordinal)
                onOpenSelectedWallpapers()
            }
            is SearchTarget.OnlineCategory -> {
                syncPortraitCardsToSection(SettingsPaneSection.APPEARANCE)
                onSelectSection(SettingsPaneSection.APPEARANCE.ordinal)
                onOpenOnlineCategory(target.categoryId)
            }
            is SearchTarget.MainTab -> {
                searchQuery = ""
                onNavigateToTab(target.tabIndex)
            }
            SearchTarget.OpenLanguagePicker -> showLanguageDialog = true
            SearchTarget.CheckUpdates -> checkUpdates()
            SearchTarget.ExportDiagnostics -> exportReport()
            SearchTarget.ResetSettings -> showResetConfirm = true
        }
        if (clearQuery && target !is SearchTarget.MainTab) {
            searchQuery = ""
        }
    }

    if (isDualPane) {
        val inSubRoute = showOnlineWallpapers || showSelectedWallpapers || showGlassSettings || showTheme
        val rightRoute = when {
            showSelectedWallpapers -> 104
            showGlassSettings -> 103
            showOnlineWallpapers -> 102
            showTheme -> 101
            else -> activeSection.ordinal
        }

        Row(modifier = Modifier.fillMaxSize()) {
            // Left pane: global search + compact main Settings category list (never expands inline on tablet)
            HyperionElasticColumn(
                modifier = Modifier
                    .weight(0.38f)
                    .fillMaxHeight()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(start = 16.dp, end = 6.dp, top = topClearance + 4.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SettingsGlobalSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                )
                if (searchQuery.isNotBlank()) {
                    SettingsSearchResultsList(
                        query = searchQuery,
                        results = searchResults,
                        onSelect = { handleSearchTarget(it, clearQuery = false) },
                    )
                } else {
                SettingsPaneNavCard(
                    icon = Icons.Rounded.Palette,
                    title = s.sectionAppearance,
                    subtitle = appearanceSummary,
                    selected = activeSection == SettingsPaneSection.APPEARANCE || inSubRoute,
                    onClick = {
                        syncPortraitCardsToSection(SettingsPaneSection.APPEARANCE)
                        onSelectSection(SettingsPaneSection.APPEARANCE.ordinal)
                        if (inSubRoute) onClearSubRoutes()
                    },
                )
                SettingsPaneNavCard(
                    icon = Icons.Rounded.Language,
                    title = s.sectionLanguageBehavior,
                    subtitle = langDisplay,
                    selected = !inSubRoute && activeSection == SettingsPaneSection.LANGUAGE_BEHAVIOR,
                    onClick = {
                        syncPortraitCardsToSection(SettingsPaneSection.LANGUAGE_BEHAVIOR)
                        onSelectSection(SettingsPaneSection.LANGUAGE_BEHAVIOR.ordinal)
                        if (inSubRoute) onClearSubRoutes()
                    },
                )
                SettingsPaneNavCard(
                    icon = Icons.Rounded.Build,
                    title = s.sectionToolsUpdates,
                    subtitle = toolsSummary,
                    selected = !inSubRoute && activeSection == SettingsPaneSection.TOOLS_UPDATES,
                    onClick = {
                        syncPortraitCardsToSection(SettingsPaneSection.TOOLS_UPDATES)
                        onSelectSection(SettingsPaneSection.TOOLS_UPDATES.ordinal)
                        if (inSubRoute) onClearSubRoutes()
                    },
                )
                SettingsPaneNavCard(
                    icon = Icons.Rounded.Info,
                    title = s.sectionAbout,
                    subtitle = aboutSummary,
                    selected = !inSubRoute && activeSection == SettingsPaneSection.ABOUT,
                    onClick = {
                        syncPortraitCardsToSection(SettingsPaneSection.ABOUT)
                        onSelectSection(SettingsPaneSection.ABOUT.ordinal)
                        if (inSubRoute) onClearSubRoutes()
                    },
                )
                }
            }

            // Right pane: active Settings section OR nested sub-screen (Theme, Glass Settings, Wallpapers)
            Box(
                modifier = Modifier
                    .weight(0.62f)
                    .fillMaxHeight(),
            ) {
                AnimatedContent(
                    targetState = rightRoute,
                    transitionSpec = {
                        val dir = if (isRtl) -1 else 1
                        val forward = targetState > initialState
                        val enter = if (targetState >= 100 || initialState >= 100) {
                            slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { w ->
                                if (forward) dir * w / 2 else -dir * w / 4
                            } + fadeIn(tween(180))
                        } else {
                            fadeIn(tween(180))
                        }
                        val exit = if (targetState >= 100 || initialState >= 100) {
                            slideOutHorizontally(tween(240, easing = FastOutSlowInEasing)) { w ->
                                if (forward) -dir * w / 4 else dir * w / 2
                            } + fadeOut(tween(140))
                        } else {
                            fadeOut(tween(120))
                        }
                        enter togetherWith exit
                    },
                    label = "settings_dual_right_pane",
                ) { route ->
                    when (route) {
                        104 -> SelectedWallpapersScreen(
                            topClearance = topClearance,
                            selectionMode = selectedWpSelectionMode,
                            selectedFiles = selectedWpFiles,
                            confirmRemove = selectedWpConfirmRemove,
                            onSelectionModeChange = onSelectedWpSelectionModeChange,
                            onSelectedFilesChange = onSelectedWpFilesChange,
                            onConfirmRemoveChange = onSelectedWpConfirmRemoveChange,
                        )
                        103 -> GlassSettingsScreen(topClearance = topClearance)
                        102 -> OnlineWallpapersScreen(
                            categories = onlineCategories,
                            selectedCategoryIndex = onlineSelectedIdx,
                            items = onlineItems,
                            loadingCategories = onlineLoadingCats,
                            loadingItems = onlineLoadingItems,
                            error = onlineError,
                            topClearance = topClearance,
                            onRefresh = onRefreshOnline,
                        )
                        101 -> ThemeScreen(
                            topClearance = topClearance,
                            onOpenOnlineWallpapers = onOpenOnlineWallpapers,
                            onOpenSelectedWallpapers = onOpenSelectedWallpapers,
                        )
                        SettingsPaneSection.LANGUAGE_BEHAVIOR.ordinal -> HyperionElasticColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .navigationBarsPadding(),
                            contentPadding = PaddingValues(start = 6.dp, end = 16.dp, top = topClearance + 4.dp, bottom = 36.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            HyperionSectionTitle(s.sectionLanguageBehavior)
                            HyperionCard {
                                Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)) {
                                    SettingsLanguageBehaviorContent(
                                        langDisplay = langDisplay,
                                        onOpenLanguageDialog = { showLanguageDialog = true },
                                    )
                                }
                            }
                        }
                        SettingsPaneSection.TOOLS_UPDATES.ordinal -> HyperionElasticColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .navigationBarsPadding(),
                            contentPadding = PaddingValues(start = 6.dp, end = 16.dp, top = topClearance + 4.dp, bottom = 36.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            HyperionSectionTitle(s.sectionToolsUpdates)
                            HyperionCard {
                                Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)) {
                                    SettingsToolsUpdatesContent(
                                        channelLabel = channelLabel,
                                        channelColor = channelColor,
                                        checkingUpdate = checkingUpdate,
                                        exportingReport = exportingReport,
                                        onCheckUpdates = { checkUpdates() },
                                        onExportReport = { exportReport() },
                                        onRequestReset = { showResetConfirm = true },
                                    )
                                }
                            }
                        }
                        SettingsPaneSection.ABOUT.ordinal -> HyperionElasticColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .navigationBarsPadding(),
                            contentPadding = PaddingValues(start = 6.dp, end = 16.dp, top = topClearance + 4.dp, bottom = 36.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            HyperionSectionTitle(s.sectionAbout)
                            HyperionCard {
                                SettingsAboutContent(
                                    channelLabel = channelLabel,
                                    onOpenUrl = { openUrl(it) },
                                )
                            }
                        }
                        else -> HyperionElasticColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .navigationBarsPadding(),
                            contentPadding = PaddingValues(start = 6.dp, end = 16.dp, top = topClearance + 4.dp, bottom = 36.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            HyperionSectionTitle(s.sectionAppearance)
                            HyperionCard {
                                Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)) {
                                    SettingsAppearanceContent(
                                        onOpenGlassSettings = onOpenGlassSettings,
                                        onOpenTheme = onOpenTheme,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    } else {
        HyperionElasticColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = topClearance + 4.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SettingsGlobalSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
            )
            if (searchQuery.isNotBlank()) {
                SettingsSearchResultsList(
                    query = searchQuery,
                    results = searchResults,
                    onSelect = { handleSearchTarget(it, clearQuery = true) },
                )
            } else {
            // 1. Appearance (collapsible, closed by default on phone)
            HyperionCollapsibleCard(
                title = s.sectionAppearance,
                subtitle = appearanceSummary,
                initiallyExpanded = false,
                stateKey = "settings_appearance",
                onExpandedChange = { expanded ->
                    if (expanded) onSelectSection(SettingsPaneSection.APPEARANCE.ordinal)
                },
            ) {
                SettingsAppearanceContent(
                    onOpenGlassSettings = onOpenGlassSettings,
                    onOpenTheme = onOpenTheme,
                )
            }

            // 2. Language & Behavior (collapsible, closed by default on phone)
            HyperionCollapsibleCard(
                title = s.sectionLanguageBehavior,
                subtitle = langDisplay,
                initiallyExpanded = false,
                stateKey = "settings_language_behavior",
                onExpandedChange = { expanded ->
                    if (expanded) onSelectSection(SettingsPaneSection.LANGUAGE_BEHAVIOR.ordinal)
                },
            ) {
                SettingsLanguageBehaviorContent(
                    langDisplay = langDisplay,
                    onOpenLanguageDialog = { showLanguageDialog = true },
                )
            }

            // 3. Tools & Updates (collapsed by default on phone)
            HyperionCollapsibleCard(
                title = s.sectionToolsUpdates,
                subtitle = toolsSummary,
                initiallyExpanded = false,
                stateKey = "settings_tools_updates",
                onExpandedChange = { expanded ->
                    if (expanded) onSelectSection(SettingsPaneSection.TOOLS_UPDATES.ordinal)
                },
            ) {
                SettingsToolsUpdatesContent(
                    channelLabel = channelLabel,
                    channelColor = channelColor,
                    checkingUpdate = checkingUpdate,
                    exportingReport = exportingReport,
                    onCheckUpdates = { checkUpdates() },
                    onExportReport = { exportReport() },
                    onRequestReset = { showResetConfirm = true },
                )
            }

            // 4. About
            HyperionSectionTitle(s.sectionAbout)
            HyperionCard {
                SettingsAboutContent(
                    channelLabel = channelLabel,
                    onOpenUrl = { openUrl(it) },
                )
            }
            }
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
private fun SettingsGlobalSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
) {
    val colors = LocalHyperionColors.current
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val touchSoundsEnabled = LocalTouchSoundsEnabled.current

    HyperionCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "Search",
                tint = colors.contentSecondary,
                modifier = Modifier.size(19.dp),
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (query.isEmpty()) {
                    BasicText(
                        text = "Search settings, toggles, catalogs…",
                        maxLines = 1,
                        style = TextStyle(colors.contentSecondary.copy(alpha = 0.72f), 13.5.sp),
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    cursorBrush = SolidColor(colors.accent),
                    textStyle = TextStyle(
                        color = colors.content,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (query.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(colors.fieldSurface, CircleShape)
                        .clickable {
                            performClickHaptic(view, hapticsEnabled)
                            playClickSound(view, touchSoundsEnabled)
                            onQueryChange("")
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = colors.contentSecondary,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSearchResultsList(
    query: String,
    results: List<RankedSearchResult>,
    onSelect: (SearchTarget) -> Unit,
) {
    val colors = LocalHyperionColors.current
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val touchSoundsEnabled = LocalTouchSoundsEnabled.current

    if (results.isEmpty()) {
        HyperionCard {
            BasicText(
                text = "No matching settings or catalogs for \"$query\".",
                style = TextStyle(colors.contentSecondary, 13.sp),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            )
        }
        return
    }

    HyperionCard {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
            results.forEachIndexed { idx, res ->
                if (idx > 0) HyperionDivider()
                val entry = res.entry
                val highlightedTitle = remember(entry.title, query, colors.accent) {
                    highlightContiguousMatches(entry.title, query, colors.accent)
                }
                val highlightedSub = remember(entry.subtitle, query, colors.accent) {
                    highlightContiguousMatches(entry.subtitle, query, colors.accent)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            performClickHaptic(view, hapticsEnabled)
                            playClickSound(view, touchSoundsEnabled)
                            onSelect(entry.target)
                        }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(colors.fieldSurface, RoundedCornerShape(9.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = entry.icon,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        BasicText(
                            text = highlightedTitle,
                            maxLines = 1,
                            style = TextStyle(colors.content, 14.sp, FontWeight.SemiBold),
                        )
                        Spacer(Modifier.height(1.dp))
                        BasicText(
                            text = highlightedSub,
                            maxLines = 1,
                            style = TextStyle(colors.contentSecondary, 11.5.sp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.fieldSurface, CircleShape)
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    ) {
                        BasicText(
                            text = entry.categoryLabel,
                            maxLines = 1,
                            style = TextStyle(colors.contentSecondary, 9.5.sp, FontWeight.Medium),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsPaneNavCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = LocalHyperionColors.current
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val touchSoundsEnabled = LocalTouchSoundsEnabled.current
    val shape = RoundedCornerShape(24.dp)

    HyperionCard(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (selected) {
                    Modifier.border(1.25.dp, colors.accent.copy(alpha = 0.55f), shape)
                } else {
                    Modifier
                }
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(
                    if (selected) colors.accent.copy(alpha = if (colors.isLight) 0.10f else 0.16f) else Color.Transparent,
                    shape,
                )
                .clickable {
                    performClickHaptic(view, hapticsEnabled)
                    playClickSound(view, touchSoundsEnabled)
                    onClick()
                }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (selected) colors.accent.copy(alpha = 0.22f) else colors.fieldSurface,
                        RoundedCornerShape(10.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) colors.accent else colors.contentSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                BasicText(
                    text = title,
                    maxLines = 1,
                    style = TextStyle(
                        color = if (selected) colors.accent else colors.content,
                        fontSize = 14.5.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    ),
                )
                Spacer(Modifier.height(2.dp))
                BasicText(
                    text = subtitle,
                    maxLines = 1,
                    style = TextStyle(colors.contentSecondary, 11.5.sp),
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = if (selected) colors.accent else colors.contentSecondary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun SettingsAppearanceContent(
    onOpenGlassSettings: () -> Unit,
    onOpenTheme: () -> Unit,
) {
    val colors = LocalHyperionColors.current
    val s = LocalHyperionStrings.current
    val settings = LocalAppSettings.current
    val backdrop = LocalAppBackdrop.current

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

@Composable
private fun SettingsLanguageBehaviorContent(
    langDisplay: String,
    onOpenLanguageDialog: () -> Unit,
) {
    val colors = LocalHyperionColors.current
    val s = LocalHyperionStrings.current
    val settings = LocalAppSettings.current
    val backdrop = LocalAppBackdrop.current
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val touchSoundsEnabled = LocalTouchSoundsEnabled.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                performClickHaptic(view, hapticsEnabled)
                playClickSound(view, touchSoundsEnabled)
                onOpenLanguageDialog()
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
    val cfg = LocalConfiguration.current
    val predictiveToggleEnabled = cfg.smallestScreenWidthDp < 600 && cfg.screenWidthDp <= cfg.screenHeightDp
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (predictiveToggleEnabled) 1f else 0.45f)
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
                text = if (predictiveToggleEnabled) s.predictiveBackSub else "${s.predictiveBackSub} • Disabled on tablets/landscape",
                style = TextStyle(colors.contentSecondary, 12.sp),
            )
        }
        HyperionToggle(
            checked = settings.predictiveBackEnabled,
            enabled = predictiveToggleEnabled,
            onCheckedChange = { AppPreferences.setPredictiveBackEnabled(it) },
            backdrop = backdrop,
            accentColor = colors.toggle,
        )
    }
}

@Composable
private fun SettingsToolsUpdatesContent(
    channelLabel: String,
    channelColor: Color,
    checkingUpdate: Boolean,
    exportingReport: Boolean,
    onCheckUpdates: () -> Unit,
    onExportReport: () -> Unit,
    onRequestReset: () -> Unit,
) {
    val colors = LocalHyperionColors.current
    val s = LocalHyperionStrings.current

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
        onClick = onCheckUpdates,
    )
    HyperionDivider()
    ActionRow(
        icon = Icons.Rounded.IosShare,
        title = s.exportReport,
        subtitle = s.exportReportSub,
        tint = colors.accent,
        busy = exportingReport,
        horizontalPadding = 0.dp,
        onClick = onExportReport,
    )
    HyperionDivider()
    ActionRow(
        icon = Icons.Rounded.Restore,
        title = s.resetSettings,
        subtitle = s.resetSettingsSub,
        tint = colors.red,
        busy = false,
        horizontalPadding = 0.dp,
        onClick = onRequestReset,
    )
}

@Composable
private fun SettingsAboutContent(
    channelLabel: String,
    onOpenUrl: (String) -> Unit,
) {
    val s = LocalHyperionStrings.current
    Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
        HyperionInfoRow(s.version, "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) • $channelLabel")
        HyperionInfoRow(s.developer, "Zed On")
        HyperionInfoRow(s.license, "MIT License")
    }
    HyperionDivider()
    LinkRow(
        title = s.repository,
        url = null,
        onClick = { onOpenUrl(UpdateRepository.REPO_URL) },
    )
    HyperionDivider()
    LinkRow(
        title = s.telegram,
        url = null,
        onClick = { onOpenUrl("https://t.me/Khabylame7") },
    )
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
