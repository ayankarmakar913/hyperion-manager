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
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import io.github.ayankarmakar913.hyperion.data.AppPreferences
import io.github.ayankarmakar913.hyperion.data.AppSettings
import io.github.ayankarmakar913.hyperion.data.DEFAULT_ACCENT_COLOR_HEX
import io.github.ayankarmakar913.hyperion.data.DEFAULT_BUTTON_COLOR_HEX
import io.github.ayankarmakar913.hyperion.data.DEFAULT_TOGGLE_COLOR_HEX
import io.github.ayankarmakar913.hyperion.data.ThemeMode
import io.github.ayankarmakar913.hyperion.data.parseHexColor
import io.github.ayankarmakar913.hyperion.ui.glass.DarkGlassColors
import io.github.ayankarmakar913.hyperion.ui.glass.LightGlassColors
import io.github.ayankarmakar913.hyperion.ui.glass.LocalHapticsEnabled
import io.github.ayankarmakar913.hyperion.ui.glass.LocalHyperionColors
import io.github.ayankarmakar913.hyperion.ui.glass.LocalTouchSoundsEnabled
import io.github.ayankarmakar913.hyperion.ui.i18n.LocalHyperionStrings
import io.github.ayankarmakar913.hyperion.ui.i18n.stringsFor
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme as miuixDarkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme as miuixLightColorScheme

// Semantic defaults shared across screens
val HyperionAccent = Color(0xFFFF9500)
val HyperionGreen = Color(0xFF34C759)
val HyperionAmber = Color(0xFFF59E0B)
val HyperionRed = Color(0xFFFF3B30)

val LocalLiquidGlassEnabled = compositionLocalOf { false }
val LocalFrostedGlassEnabled = compositionLocalOf { false }
val LocalProgressiveStatusBlurEnabled = compositionLocalOf { false }
val LocalAmoledEnabled = compositionLocalOf { false }
val LocalAppSettings = compositionLocalOf { AppSettings() }

/** Suppresses internal Compose/Miuix haptic feedback when app Haptics toggle is OFF (or replaced). */
object NoOpHapticFeedback : HapticFeedback {
    override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) = Unit
}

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
    val amoled = isDark && settings.amoledEnabled
    val button = parseHexColor(settings.buttonColorHex, parseHexColor(DEFAULT_BUTTON_COLOR_HEX, HyperionAccent))
    val accent = parseHexColor(settings.accentColorHex, parseHexColor(DEFAULT_ACCENT_COLOR_HEX, Color(0xFF007AFF)))
    val toggle = parseHexColor(settings.toggleColorHex, parseHexColor(DEFAULT_TOGGLE_COLOR_HEX, HyperionGreen))
    // Active tabs fall directly under Accent Color
    val activeTab = accent

    val gAlpha = settings.glassTintAlpha.coerceIn(0.05f, 0.80f)
    val fAlpha = settings.frostedTintAlpha.coerceIn(0.10f, 0.90f)
    val resolvedColors = base.copy(
        accent = accent,
        button = button,
        toggle = toggle,
        activeTab = activeTab,
        background = when {
            amoled -> Color(0xFF000000)
            frosted && !isDark -> Color(0xFFECEFF5)
            frosted && isDark -> Color(0xFF000000)
            settings.liquidGlassEnabled -> base.background
            isDark -> Color(0xFF000000)
            else -> Color(0xFFF7F7F7)
        },
        cardSurface = when {
            amoled && frosted -> Color(0xFF0B0B0F).copy(alpha = (fAlpha + 0.10f).coerceIn(0.12f, 0.92f))
            amoled && settings.liquidGlassEnabled -> Color(0xFF0C0C10).copy(alpha = (gAlpha - 0.02f).coerceIn(0.05f, 0.85f))
            amoled -> Color(0xFF000000)
            frosted && !isDark -> Color(0xFFFFFFFF).copy(alpha = (fAlpha + 0.06f).coerceIn(0.12f, 0.92f))
            frosted && isDark -> Color(0xFF1C1C22).copy(alpha = fAlpha)
            settings.liquidGlassEnabled && !isDark -> Color(0xFFFFFFFF).copy(alpha = (gAlpha + 0.06f).coerceIn(0.05f, 0.88f))
            settings.liquidGlassEnabled && isDark -> Color(0xFF1C1C22).copy(alpha = gAlpha)
            isDark -> Color(0xFF1A1A1C)
            else -> Color(0xFFFFFFFF)
        },
        cardBorder = when {
            amoled && frosted -> Color.White.copy(alpha = 0.24f)
            amoled -> Color.White.copy(alpha = 0.20f)
            frosted && !isDark -> Color.White.copy(alpha = 0.72f)
            frosted && isDark -> Color.White.copy(alpha = 0.22f)
            settings.liquidGlassEnabled -> base.cardBorder
            else -> Color.Transparent
        },
        chromeSurface = when {
            amoled && frosted -> Color(0xFF0A0A0D).copy(alpha = fAlpha)
            amoled && settings.liquidGlassEnabled -> Color(0xFF0C0C10).copy(alpha = (gAlpha - 0.04f).coerceIn(0.04f, 0.85f))
            amoled -> Color(0xFF000000).copy(alpha = 0.96f)
            frosted && !isDark -> Color.White.copy(alpha = (fAlpha + 0.02f).coerceIn(0.10f, 0.92f))
            frosted && isDark -> Color(0xFF1C1C22).copy(alpha = (fAlpha - 0.02f).coerceIn(0.08f, 0.90f))
            settings.liquidGlassEnabled && !isDark -> Color.White.copy(alpha = (gAlpha + 0.04f).coerceIn(0.05f, 0.88f))
            settings.liquidGlassEnabled && isDark -> Color(0xFF1C1C22).copy(alpha = (gAlpha - 0.02f).coerceIn(0.04f, 0.85f))
            else -> base.chromeSurface
        },
        dialogSurface = when {
            amoled && frosted -> Color(0xFF0C0C10).copy(alpha = (fAlpha + 0.16f).coerceIn(0.16f, 0.94f))
            amoled && settings.liquidGlassEnabled -> Color(0xFF0C0C10).copy(alpha = 0.66f)
            amoled -> Color(0xFF08080A)
            frosted && !isDark -> Color(0xFFFAFAFC).copy(alpha = (fAlpha + 0.12f).coerceIn(0.16f, 0.94f))
            frosted && isDark -> Color(0xFF1C1C22).copy(alpha = (fAlpha + 0.08f).coerceIn(0.14f, 0.94f))
            else -> base.dialogSurface
        },
        fieldSurface = when {
            amoled -> Color.White.copy(alpha = 0.08f)
            frosted && !isDark -> Color.White.copy(alpha = 0.45f)
            frosted && isDark -> Color.White.copy(alpha = 0.10f)
            else -> base.fieldSurface
        },
        divider = if (amoled) Color.White.copy(alpha = 0.16f) else base.divider,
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

    val systemHaptics = LocalHapticFeedback.current
    val effectiveHaptics = remember(settings.hapticsEnabled, systemHaptics) {
        if (settings.hapticsEnabled) systemHaptics else NoOpHapticFeedback
    }

    CompositionLocalProvider(
        LocalHyperionColors provides resolvedColors,
        LocalLiquidGlassEnabled provides settings.liquidGlassEnabled,
        LocalFrostedGlassEnabled provides frosted,
        LocalProgressiveStatusBlurEnabled provides settings.progressiveStatusBlurEnabled,
        LocalAmoledEnabled provides amoled,
        LocalHapticsEnabled provides settings.hapticsEnabled,
        LocalTouchSoundsEnabled provides settings.touchSoundsEnabled,
        LocalHapticFeedback provides effectiveHaptics,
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
