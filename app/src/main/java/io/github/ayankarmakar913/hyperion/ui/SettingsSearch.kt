package io.github.ayankarmakar913.hyperion.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.Home
import io.github.ayankarmakar913.hyperion.data.OnlineWallpaperCategory
import io.github.ayankarmakar913.hyperion.ui.i18n.HyperionStrings

internal sealed class SearchTarget {
    data class SettingsSection(val sectionIndex: Int) : SearchTarget()
    data object ThemePage : SearchTarget()
    data object GlassSettingsPage : SearchTarget()
    data object OnlineWallpapersPage : SearchTarget()
    data object SelectedWallpapersPage : SearchTarget()
    data class OnlineCategory(val categoryId: String, val categoryIndex: Int) : SearchTarget()
    data class MainTab(val tabIndex: Int) : SearchTarget()
    data object OpenLanguagePicker : SearchTarget()
    data object CheckUpdates : SearchTarget()
    data object ExportDiagnostics : SearchTarget()
    data object ResetSettings : SearchTarget()
}

internal data class SettingsSearchEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val categoryLabel: String,
    val keywords: String,
    val icon: ImageVector,
    val target: SearchTarget,
)

internal data class RankedSearchResult(
    val entry: SettingsSearchEntry,
    val tier: Int,
    val matchPos: Int,
    val matchedInTitle: Boolean,
)

private fun isWordStart(text: String, index: Int): Boolean {
    if (index <= 0) return true
    val prev = text[index - 1]
    return prev.isWhitespace() || prev == '/' || prev == '-' || prev == '&' ||
        prev == '(' || prev == '_' || prev == '•' || prev == ',' || prev == ':'
}

/**
 * Strict contiguous substring matcher (characters must appear one after another — never shuffled).
 * Priority:
 *  0 = starts at beginning of title
 *  1 = starts at beginning of a word inside title
 *  2 = contiguous substring inside middle/end of title
 *  3 = starts at beginning of a word inside subtitle/keywords
 *  4 = contiguous substring inside middle/end of subtitle/keywords
 */
internal fun rankSettingsSearch(
    entries: List<SettingsSearchEntry>,
    rawQuery: String,
): List<RankedSearchResult> {
    val q = rawQuery.trim().lowercase()
    if (q.isEmpty()) return emptyList()

    val matches = ArrayList<RankedSearchResult>()
    for (entry in entries) {
        val tLow = entry.title.lowercase()
        val sLow = entry.subtitle.lowercase()
        val kLow = entry.keywords.lowercase()

        val titleIdx = tLow.indexOf(q)
        if (titleIdx >= 0) {
            val tier = when {
                titleIdx == 0 -> 0
                isWordStart(tLow, titleIdx) -> 1
                else -> 2
            }
            matches.add(
                RankedSearchResult(
                    entry = entry,
                    tier = tier,
                    matchPos = titleIdx,
                    matchedInTitle = true,
                )
            )
            continue
        }

        val subIdx = sLow.indexOf(q)
        val kwIdx = kLow.indexOf(q)
        val bestMetaIdx = when {
            subIdx >= 0 && kwIdx >= 0 -> if (isWordStart(sLow, subIdx)) subIdx else kwIdx
            subIdx >= 0 -> subIdx
            kwIdx >= 0 -> kwIdx
            else -> -1
        }
        if (bestMetaIdx >= 0) {
            val wordAligned = (subIdx >= 0 && isWordStart(sLow, subIdx)) ||
                (kwIdx >= 0 && isWordStart(kLow, kwIdx))
            matches.add(
                RankedSearchResult(
                    entry = entry,
                    tier = if (wordAligned) 3 else 4,
                    matchPos = bestMetaIdx,
                    matchedInTitle = false,
                )
            )
        }
    }

    return matches.sortedWith(
        compareBy<RankedSearchResult>(
            { it.tier },
            { it.matchPos },
            { it.entry.title.length },
            { it.entry.title.lowercase() },
        )
    )
}

/** Highlights every contiguous case-insensitive match of [rawQuery] inside [text]. */
internal fun highlightContiguousMatches(
    text: String,
    rawQuery: String,
    highlightColor: Color,
): AnnotatedString {
    val q = rawQuery.trim()
    if (q.isEmpty() || text.isEmpty()) return AnnotatedString(text)
    val lowerText = text.lowercase()
    val lowerQ = q.lowercase()
    return buildAnnotatedString {
        append(text)
        var start = 0
        while (start <= lowerText.length - lowerQ.length) {
            val idx = lowerText.indexOf(lowerQ, startIndex = start)
            if (idx < 0) break
            addStyle(
                style = SpanStyle(
                    color = highlightColor,
                    fontWeight = FontWeight.Bold,
                ),
                start = idx,
                end = idx + lowerQ.length,
            )
            start = idx + lowerQ.length
        }
    }
}

internal fun buildGlobalSearchIndex(
    s: HyperionStrings,
    onlineCategories: List<OnlineWallpaperCategory>,
): List<SettingsSearchEntry> = buildList {
    // 1. Settings sections & Appearance options
    add(SettingsSearchEntry("sec_appearance", s.sectionAppearance, "Liquid Glass, Frosted Glass, Theme Mode, AMOLED", "Settings", "ui style look engine", Icons.Rounded.Palette, SearchTarget.SettingsSection(0)))
    add(SettingsSearchEntry("opt_liquid_glass", s.enableLiquidGlass, s.enableLiquidGlassSub, s.sectionAppearance, "glass refraction lens miuix engine", Icons.Rounded.AutoAwesome, SearchTarget.SettingsSection(0)))
    add(SettingsSearchEntry("opt_frosted_glass", s.frostedGlass, s.frostedGlassSub, s.sectionAppearance, "blur translucent frost opacity", Icons.Rounded.AutoAwesome, SearchTarget.SettingsSection(0)))
    add(SettingsSearchEntry("opt_glass_settings", s.glassSettings, s.glassSettingsSub, s.sectionAppearance, "blur radius lens height bending amount brightness saturation tint depth chromatic aberration", Icons.Rounded.AutoAwesome, SearchTarget.GlassSettingsPage))
    add(SettingsSearchEntry("opt_status_blur", s.progressiveStatusBlur, s.progressiveStatusBlurSub, s.sectionAppearance, "status bar top gradient progressive blur", Icons.Rounded.AutoAwesome, SearchTarget.SettingsSection(0)))
    add(SettingsSearchEntry("opt_theme_mode", s.themeMode, "${s.themeSystem} / ${s.themeLight} / ${s.themeDark}", s.sectionAppearance, "appearance dark light system mode background", Icons.Rounded.Palette, SearchTarget.SettingsSection(0)))
    add(SettingsSearchEntry("opt_amoled", s.amoledMode, s.amoledModeSub, s.sectionAppearance, "pure black oled dark background battery", Icons.Rounded.Palette, SearchTarget.SettingsSection(0)))

    // 2. Theme, Colors & Wallpapers
    add(SettingsSearchEntry("page_theme", s.themeSection, s.themeSectionSub, s.sectionAppearance, "colors wallpaper background dim blur timer", Icons.Rounded.Palette, SearchTarget.ThemePage))
    add(SettingsSearchEntry("opt_custom_wp", s.enableWallpaper, s.enableWallpaperSub, s.themeSection, "background image photo wallpaper", Icons.Rounded.PhotoLibrary, SearchTarget.ThemePage))
    add(SettingsSearchEntry("opt_selected_wp", "Selected Wallpapers", "Browse & manage local and downloaded wallpapers", s.themeSection, "remove delete gallery folder manage", Icons.Rounded.PhotoLibrary, SearchTarget.SelectedWallpapersPage))
    add(SettingsSearchEntry("opt_local_wp", s.addWallpaper, "Import images from device storage", s.themeSection, "gallery picker photo offline local", Icons.Rounded.PhotoLibrary, SearchTarget.ThemePage))
    add(SettingsSearchEntry("opt_local_folder", "Local Folder", "Import a full folder of wallpapers", s.themeSection, "directory album offline batch", Icons.Rounded.PhotoLibrary, SearchTarget.ThemePage))
    add(SettingsSearchEntry("opt_online_wp", s.onlineWallpaper, "Browse & download wallpapers from GitHub catalogs", s.themeSection, "catalog internet cloud download gallery", Icons.Rounded.CloudDownload, SearchTarget.OnlineWallpapersPage))
    add(SettingsSearchEntry("opt_wp_dim", s.wallpaperDim, "Adjust background dimming over wallpapers", s.themeSection, "darken opacity brightness overlay", Icons.Rounded.Palette, SearchTarget.ThemePage))
    add(SettingsSearchEntry("opt_wp_blur", s.wallpaperBlur, "Blur radius behind UI cards", s.themeSection, "soften background frost", Icons.Rounded.Palette, SearchTarget.ThemePage))
    add(SettingsSearchEntry("opt_wp_switch", s.wallpaperSwitching, "${s.wpSwitchManual} / ${s.wpSwitchOnOpen} / ${s.wpSwitchTimer}", s.themeSection, "rotate interval hours minutes auto switch", Icons.Rounded.Palette, SearchTarget.ThemePage))
    add(SettingsSearchEntry("opt_wp_cache", "Wallpaper Cache", "Cache size/count limit & clear previews", s.themeSection, "storage mb gb clear thumbnails preview", Icons.Rounded.Storage, SearchTarget.ThemePage))
    add(SettingsSearchEntry("opt_colors", s.sectionColors, "Toggle, button & accent colors", s.themeSection, "hex palette swatch rgb opacity", Icons.Rounded.Palette, SearchTarget.ThemePage))
    add(SettingsSearchEntry("opt_toggle_color", s.toggleColor, "Toggles & sliders color", s.themeSection, "switch slider hex picker green", Icons.Rounded.Palette, SearchTarget.ThemePage))
    add(SettingsSearchEntry("opt_button_color", s.buttonColor, "Primary action button color", s.themeSection, "hex picker orange yellow", Icons.Rounded.Palette, SearchTarget.ThemePage))
    add(SettingsSearchEntry("opt_accent_color", s.accentColor, "Active tabs & highlights color", s.themeSection, "tab blue highlight hex picker", Icons.Rounded.Palette, SearchTarget.ThemePage))

    // 3. Language & Behavior
    add(SettingsSearchEntry("sec_lang_behavior", s.sectionLanguageBehavior, "Language, haptics, touch sounds & predictive back", "Settings", "vibration click gesture", Icons.Rounded.Language, SearchTarget.SettingsSection(1)))
    add(SettingsSearchEntry("opt_language", s.language, "Choose from 38 world languages (RTL supported)", s.sectionLanguageBehavior, "locale translation english hindi bengali chinese spanish arabic french rtl", Icons.Rounded.Language, SearchTarget.OpenLanguagePicker))
    add(SettingsSearchEntry("opt_haptics", s.hapticFeedback, s.hapticFeedbackSub, s.sectionLanguageBehavior, "vibration tick feedback motor", Icons.Rounded.Language, SearchTarget.SettingsSection(1)))
    add(SettingsSearchEntry("opt_sounds", s.touchSounds, s.touchSoundsSub, s.sectionLanguageBehavior, "audio click sound tap", Icons.Rounded.Language, SearchTarget.SettingsSection(1)))
    add(SettingsSearchEntry("opt_predictive_back", s.predictiveBack, s.predictiveBackSub, s.sectionLanguageBehavior, "swipe gesture back preview animation tablet landscape", Icons.Rounded.Language, SearchTarget.SettingsSection(1)))

    // 4. Tools & Updates
    add(SettingsSearchEntry("sec_tools", s.sectionToolsUpdates, "Updates, diagnostics ZIP export & reset", "Settings", "version beta stable backup", Icons.Rounded.Build, SearchTarget.SettingsSection(2)))
    add(SettingsSearchEntry("opt_updates", s.checkForUpdates, "Check GitHub Releases (Beta / Stable channel)", s.sectionToolsUpdates, "download self update apk version latest", Icons.Rounded.CloudDownload, SearchTarget.CheckUpdates))
    add(SettingsSearchEntry("opt_export_diag", s.exportReport, s.exportReportSub, s.sectionToolsUpdates, "bug report log zip debug export", Icons.Rounded.Build, SearchTarget.ExportDiagnostics))
    add(SettingsSearchEntry("opt_reset", s.resetSettings, s.resetSettingsSub, s.sectionToolsUpdates, "restore defaults clear preferences", Icons.Rounded.Build, SearchTarget.ResetSettings))

    // 5. About
    add(SettingsSearchEntry("sec_about", s.sectionAbout, "Version, developer, license, repository & Telegram", "Settings", "zed on mit github repo info", Icons.Rounded.Info, SearchTarget.SettingsSection(3)))
    add(SettingsSearchEntry("opt_repo", s.repository, "Open GitHub source repository", s.sectionAbout, "github source code link", Icons.Rounded.Info, SearchTarget.SettingsSection(3)))
    add(SettingsSearchEntry("opt_telegram", s.telegram, "Open Telegram contact link", s.sectionAbout, "t.me chat support zed on", Icons.Rounded.Info, SearchTarget.SettingsSection(3)))

    // 6. Online Wallpaper Catalogs (dynamic from loaded GitHub folders)
    if (onlineCategories.isNotEmpty()) {
        onlineCategories.forEachIndexed { idx, cat ->
            add(
                SettingsSearchEntry(
                    id = "cat_${cat.id}",
                    title = cat.label,
                    subtitle = "Online Wallpaper catalog",
                    categoryLabel = "Catalog",
                    keywords = "wallpaper online category folder ${cat.id}",
                    icon = Icons.Rounded.PhotoLibrary,
                    target = SearchTarget.OnlineCategory(cat.id, idx),
                )
            )
        }
    } else {
        listOf("Abstract", "AMOLED", "Anime", "Gaming", "Landscape", "Minimal", "Mobile", "Nature", "Portrait").forEach { name ->
            add(
                SettingsSearchEntry(
                    id = "cat_static_${name.lowercase()}",
                    title = name,
                    subtitle = "Online Wallpaper catalog",
                    categoryLabel = "Catalog",
                    keywords = "wallpaper online category folder ${name.lowercase()}",
                    icon = Icons.Rounded.PhotoLibrary,
                    target = SearchTarget.OnlineCategory(name.lowercase(), 0),
                )
            )
        }
    }

    // 7. Main App Tabs & Features
    add(SettingsSearchEntry("tab_home", s.tabHome, "Device & OS, Kernel & Compiler, Stack, Quick Status", "App Tab", "android kernel root selinux ram storage uptime", Icons.Rounded.Home, SearchTarget.MainTab(0)))
    add(SettingsSearchEntry("tab_drives", s.tabDrives, "Auto-Mount, External Drives, SMB, NFS, SAF, LUKS2", "App Tab", "mount unmount format sd otg ntfs ext4 exfat f2fs btrfs cifs cryptsetup encrypted", Icons.Rounded.Storage, SearchTarget.MainTab(1)))
    add(SettingsSearchEntry("tab_hid", s.tabHid, "Virtual Keyboard (hid.usb0) & Mouse (hid.usb1)", "App Tab", "usb gadget configfs hidg udc keyboard mouse", Icons.Rounded.Usb, SearchTarget.MainTab(2)))
    add(SettingsSearchEntry("tab_diag", s.tabDiagnostics, "Kernel Features, USB/Net, ACM, Gamepads & Firmware", "App Tab", "config.gz flags missing namespaces usb network wifi firmware dmesg", Icons.Rounded.Memory, SearchTarget.MainTab(3)))
}
