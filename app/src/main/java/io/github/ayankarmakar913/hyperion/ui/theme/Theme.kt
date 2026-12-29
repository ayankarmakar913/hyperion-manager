package io.github.ayankarmakar913.hyperion.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import io.github.ayankarmakar913.hyperion.data.AppPreferences
import io.github.ayankarmakar913.hyperion.data.AppSettings
import io.github.ayankarmakar913.hyperion.data.DEFAULT_ACCENT_COLOR_HEX
import io.github.ayankarmakar913.hyperion.data.DEFAULT_ACTIVE_TAB_COLOR_HEX
import io.github.ayankarmakar913.hyperion.data.DEFAULT_TOGGLE_COLOR_HEX
import io.github.ayankarmakar913.hyperion.data.ThemeMode
import io.github.ayankarmakar913.hyperion.data.parseHexColor
import io.github.ayankarmakar913.hyperion.ui.glass.DarkGlassColors
import io.github.ayankarmakar913.hyperion.ui.glass.LightGlassColors
import io.github.ayankarmakar913.hyperion.ui.glass.LocalHapticsEnabled
import io.github.ayankarmakar913.hyperion.ui.glass.LocalHyperionColors
import io.github.ayankarmakar913.hyperion.ui.i18n.LocalHyperionStrings
import io.github.ayankarmakar913.hyperion.ui.i18n.stringsFor
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme as miuixDarkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme as miuixLightColorScheme

// Semantic defaults shared across screens
val HyperionAccent = Color(0xFFFFCC00)
val HyperionGreen = Color(0xFF34C759)
val HyperionAmber = Color(0xFFF59E0B)
val HyperionRed = Color(0xFFFF3B30)

val LocalLiquidGlassEnabled = compositionLocalOf { false }
val LocalFrostedGlassEnabled = compositionLocalOf { false }
val LocalAppSettings = compositionLocalOf { AppSettings() }

/** Returns dark ink on bright fills (e.g. yellow accent), white ink on dark/saturated fills. */
fun contrastOn(background: Color): Color =
    if (background.luminance() > 0.52f) Color(0xFF141416) else Color.White

@Composable
fun HyperionTheme(content: @Composable () -> Unit) {
    val settings by AppPreferences.settings.collectAsState()
    val systemDark = isSystemInDarkTheme()
    val isDark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val base = if (isDark) DarkGlassColors else LightGlassColors
    val frosted = settings.frostedGlassEnabled
    val accent = parseHexColor(settings.accentColorHex, parseHexColor(DEFAULT_ACCENT_COLOR_HEX, HyperionAccent))
    val toggle = parseHexColor(settings.toggleColorHex, parseHexColor(DEFAULT_TOGGLE_COLOR_HEX, HyperionGreen))
    val activeTab = parseHexColor(settings.activeTabColorHex, parseHexColor(DEFAULT_ACTIVE_TAB_COLOR_HEX, Color(0xFF007AFF)))

    val resolvedColors = base.copy(
        accent = accent,
        toggle = toggle,
        activeTab = activeTab,
        background = when {
            frosted && !isDark -> Color(0xFFECEFF5)
            frosted && isDark -> Color(0xFF000000)
            settings.liquidGlassEnabled -> base.background
            isDark -> Color(0xFF000000)
            else -> Color(0xFFF7F7F7)
        },
        cardSurface = when {
            frosted && !isDark -> Color(0xFFFFFFFF).copy(alpha = 0.62f)
            frosted && isDark -> Color(0xFF1C1C22).copy(alpha = 0.56f)
            settings.liquidGlassEnabled -> base.cardSurface
            isDark -> Color(0xFF1A1A1C)
            else -> Color(0xFFFFFFFF)
        },
        cardBorder = when {
            frosted && !isDark -> Color.White.copy(alpha = 0.72f)
            frosted && isDark -> Color.White.copy(alpha = 0.22f)
            else -> base.cardBorder
        },
        chromeSurface = when {
            frosted && !isDark -> Color.White.copy(alpha = 0.58f)
            frosted && isDark -> Color(0xFF1C1C22).copy(alpha = 0.54f)
            else -> base.chromeSurface
        },
        dialogSurface = when {
            frosted && !isDark -> Color(0xFFFAFAFC).copy(alpha = 0.68f)
            frosted && isDark -> Color(0xFF1C1C22).copy(alpha = 0.64f)
            else -> base.dialogSurface
        },
        fieldSurface = when {
            frosted && !isDark -> Color.White.copy(alpha = 0.45f)
            frosted && isDark -> Color.White.copy(alpha = 0.10f)
            else -> base.fieldSurface
        },
    )

    val m3Scheme = if (isDark) {
        darkColorScheme(
            primary = accent,
            background = resolvedColors.background,
            surface = resolvedColors.cardSurface,
            onSurface = resolvedColors.content,
            onSurfaceVariant = resolvedColors.contentSecondary,
            error = resolvedColors.red,
        )
    } else {
        lightColorScheme(
            primary = accent,
            background = resolvedColors.background,
            surface = resolvedColors.cardSurface,
            onSurface = resolvedColors.content,
            onSurfaceVariant = resolvedColors.contentSecondary,
            error = resolvedColors.red,
        )
    }

    val miuixColors = if (isDark) {
        miuixDarkColorScheme(primary = accent)
    } else {
        miuixLightColorScheme(primary = accent)
    }

    CompositionLocalProvider(
        LocalHyperionColors provides resolvedColors,
        LocalLiquidGlassEnabled provides settings.liquidGlassEnabled,
        LocalFrostedGlassEnabled provides frosted,
        LocalHapticsEnabled provides settings.hapticsEnabled,
        LocalHyperionStrings provides stringsFor(settings.language),
        LocalAppSettings provides settings,
    ) {
        MiuixTheme(colors = miuixColors) {
            MaterialTheme(
                colorScheme = m3Scheme,
                content = content,
            )
        }
    }
}
