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
import io.github.ayankarmakar913.hyperion.data.AppPreferences
import io.github.ayankarmakar913.hyperion.data.AppSettings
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
val HyperionAccent = Color(0xFF007AFF)
val HyperionGreen = Color(0xFF34C759)
val HyperionAmber = Color(0xFFF59E0B)
val HyperionRed = Color(0xFFFF3B30)

val LocalLiquidGlassEnabled = compositionLocalOf { true }
val LocalAppSettings = compositionLocalOf { AppSettings() }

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
    val accent = parseHexColor(settings.accentColorHex, base.accent)
    val toggle = parseHexColor(settings.toggleColorHex, base.toggle)
    val activeTab = parseHexColor(settings.activeTabColorHex, accent)

    val resolvedColors = base.copy(
        accent = accent,
        toggle = toggle,
        activeTab = activeTab,
        cardSurface = if (settings.liquidGlassEnabled) {
            base.cardSurface
        } else {
            if (isDark) Color(0xFF1A1A1C) else Color(0xFFFFFFFF)
        },
        background = if (settings.liquidGlassEnabled) {
            base.background
        } else {
            if (isDark) Color(0xFF000000) else Color(0xFFF7F7F7)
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
