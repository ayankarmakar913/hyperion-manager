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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import io.github.ayankarmakar913.hyperion.data.AppPreferences
import io.github.ayankarmakar913.hyperion.data.AppSettings
import io.github.ayankarmakar913.hyperion.data.DEFAULT_ACCENT_COLOR_HEX
import io.github.ayankarmakar913.hyperion.data.DEFAULT_BUTTON_COLOR_HEX
import io.github.ayankarmakar913.hyperion.data.DEFAULT_TOGGLE_COLOR_HEX
import io.github.ayankarmakar913.hyperion.data.ThemeMode
import io.github.ayankarmakar913.hyperion.data.WallpaperRepository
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
fun contrastOn(background: Color, behind: Color = Color(0xFF141416)): Color {
    val effective = if (background.alpha < 0.99f) background.compositeOver(behind) else background
    return if (effective.luminance() > 0.50f) Color(0xFF141416) else Color.White
}

@Composable
fun HyperionTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val settings by AppPreferences.settings.collectAsState()
    val frosted = settings.frostedGlassEnabled
    val pureLiquidGlass = settings.liquidGlassEnabled && !frosted
    val systemDark = isSystemInDarkTheme()
    val isDark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    // Background follows Theme Mode & AMOLED Black across ALL modes (visible when no wallpaper is selected)
    val amoledBg = isDark && settings.amoledEnabled
    // Adapt text ink to actual dimmed wallpaper luminance when background shows directly through glass
    val activeWall = settings.activeWallpaperFile
    val wallLum by produceState(
        initialValue = activeWall?.let { WallpaperRepository.peekWallpaperLuminance(it) },
        key1 = activeWall,
    ) {
        value = if (activeWall != null) {
            WallpaperRepository.getWallpaperLuminance(context, activeWall)
        } else {
            null
        }
    }
    val effectiveWallIsDark = if (activeWall != null && wallLum != null) {
        val effLum = wallLum!! * (1f - settings.wallpaperDim.coerceIn(0f, 0.90f))
        effLum <= 0.46f
    } else {
        isDark
    }
    val uiIsDark = when {
        pureLiquidGlass && activeWall != null -> effectiveWallIsDark
        frosted && activeWall != null && settings.frostedTintAlpha < 0.35f -> effectiveWallIsDark
        else -> isDark
    }
    val base = if (uiIsDark) DarkGlassColors else LightGlassColors
    // AMOLED only affects options/tabs in plain Miuix (never in Liquid Glass or Frosted Glass)
    val amoledControls = !settings.liquidGlassEnabled && !frosted && amoledBg
    val button = parseHexColor(settings.buttonColorHex, parseHexColor(DEFAULT_BUTTON_COLOR_HEX, HyperionAccent))
    val accent = parseHexColor(settings.accentColorHex, parseHexColor(DEFAULT_ACCENT_COLOR_HEX, Color(0xFF007AFF)))
    val toggle = parseHexColor(settings.toggleColorHex, parseHexColor(DEFAULT_TOGGLE_COLOR_HEX, HyperionGreen))
    // Active tabs fall directly under Accent Color
    val activeTab = accent

    val fAlpha = settings.frostedTintAlpha.coerceIn(0.10f, 0.90f)
    val resolvedColors = base.copy(
        isLight = !uiIsDark,
        accent = accent,
        button = button,
        toggle = toggle,
        activeTab = activeTab,
        background = when {
            amoledBg -> Color(0xFF000000)
            frosted && !isDark -> Color(0xFFECEFF5)
            isDark -> Color(0xFF111113)
            else -> Color(0xFFF7F7F7)
        },
        cardSurface = when {
            pureLiquidGlass -> Color.Transparent
            frosted && !uiIsDark -> Color(0xFFFFFFFF).copy(alpha = (fAlpha + 0.06f).coerceIn(0.12f, 0.92f))
            frosted && uiIsDark -> Color(0xFF202026).copy(alpha = fAlpha)
            amoledControls -> Color(0xFF000000)
            uiIsDark -> Color(0xFF1E1E22)
            else -> Color(0xFFFFFFFF)
        },
        cardBorder = when {
            pureLiquidGlass && uiIsDark -> Color.White.copy(alpha = 0.16f)
            pureLiquidGlass && !uiIsDark -> Color.Black.copy(alpha = 0.12f)
            frosted && !uiIsDark -> Color.White.copy(alpha = 0.72f)
            frosted && uiIsDark -> Color.White.copy(alpha = 0.22f)
            amoledControls -> Color.White.copy(alpha = 0.20f)
            else -> Color.Transparent
        },
        chromeSurface = when {
            pureLiquidGlass -> Color.Transparent
            frosted && !uiIsDark -> Color.White.copy(alpha = (fAlpha + 0.02f).coerceIn(0.10f, 0.92f))
            frosted && uiIsDark -> Color(0xFF202026).copy(alpha = (fAlpha - 0.02f).coerceIn(0.08f, 0.90f))
            amoledControls -> Color(0xFF000000).copy(alpha = 0.96f)
            else -> base.chromeSurface
        },
        dialogSurface = when {
            pureLiquidGlass && uiIsDark -> Color.Black.copy(alpha = 0.28f)
            pureLiquidGlass && !uiIsDark -> Color.White.copy(alpha = 0.42f)
            frosted && !uiIsDark -> Color(0xFFFAFAFC).copy(alpha = (fAlpha + 0.12f).coerceIn(0.16f, 0.94f))
            frosted && uiIsDark -> Color(0xFF202026).copy(alpha = (fAlpha + 0.08f).coerceIn(0.14f, 0.94f))
            amoledControls -> Color(0xFF000000)
            else -> base.dialogSurface
        },
        fieldSurface = when {
            amoledControls -> Color.White.copy(alpha = 0.08f)
            frosted && !uiIsDark -> Color.White.copy(alpha = 0.45f)
            frosted && uiIsDark -> Color.White.copy(alpha = 0.10f)
            else -> base.fieldSurface
        },
        divider = if (amoledControls) Color.White.copy(alpha = 0.16f) else base.divider,
    )

    val m3Scheme = if (uiIsDark) {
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

    val miuixColors = if (uiIsDark) {
        miuixDarkColorScheme(primary = accent)
    } else {
        miuixLightColorScheme(primary = accent)
    }

    val systemHaptics = LocalHapticFeedback.current
    val effectiveHaptics = remember(settings.hapticsEnabled, systemHaptics) {
        if (settings.hapticsEnabled) systemHaptics else NoOpHapticFeedback
    }

    val layoutDirection = if (settings.language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalHyperionColors provides resolvedColors,
        LocalLiquidGlassEnabled provides settings.liquidGlassEnabled,
        LocalFrostedGlassEnabled provides frosted,
        LocalProgressiveStatusBlurEnabled provides settings.progressiveStatusBlurEnabled,
        LocalAmoledEnabled provides amoledControls,
        LocalHapticsEnabled provides settings.hapticsEnabled,
        LocalTouchSoundsEnabled provides settings.touchSoundsEnabled,
        LocalHapticFeedback provides effectiveHaptics,
        LocalLayoutDirection provides layoutDirection,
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
