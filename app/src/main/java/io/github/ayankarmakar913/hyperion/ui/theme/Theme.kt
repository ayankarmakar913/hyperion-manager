package io.github.ayankarmakar913.hyperion.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme as miuixDarkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme as miuixLightColorScheme

// Accent & semantic colors
val HyperionAccent = Color(0xFF0D84FF)
val HyperionGreen = Color(0xFF22C55E)
val HyperionAmber = Color(0xFFF59E0B)
val HyperionRed = Color(0xFFEF4444)

private val M3Dark = darkColorScheme(
    primary = Color(0xFF3498FF),
    onPrimary = Color.White,
    background = Color(0xFF000000),
    onBackground = Color(0xFFF2F2F7),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFF2F2F7),
    surfaceVariant = Color(0xFF1C1C1E),
    onSurfaceVariant = Color(0xFF98989D),
    surfaceContainerHigh = Color(0xFF2C2C2E),
    outline = Color(0xFF38383A),
    error = HyperionRed,
)

private val M3Light = lightColorScheme(
    primary = HyperionAccent,
    onPrimary = Color.White,
    background = Color(0xFFF2F2F7),
    onBackground = Color(0xFF111114),
    surface = Color(0xFFF2F2F7),
    onSurface = Color(0xFF111114),
    surfaceVariant = Color(0xFFFFFFFF),
    onSurfaceVariant = Color(0xFF6E6E73),
    surfaceContainerHigh = Color(0xFFE5E5EA),
    outline = Color(0xFFD1D1D6),
    error = HyperionRed,
)

@Composable
fun HyperionTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val miuixColors = if (dark) miuixDarkColorScheme() else miuixLightColorScheme()
    val m3Colors = if (dark) M3Dark else M3Light
    MiuixTheme(colors = miuixColors) {
        MaterialTheme(
            colorScheme = m3Colors,
            content = content,
        )
    }
}
