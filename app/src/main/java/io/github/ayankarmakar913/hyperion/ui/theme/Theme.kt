package io.github.ayankarmakar913.hyperion.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import io.github.ayankarmakar913.hyperion.ui.glass.DarkGlassColors
import io.github.ayankarmakar913.hyperion.ui.glass.LightGlassColors
import io.github.ayankarmakar913.hyperion.ui.glass.LocalHyperionColors

// Semantic accent colors shared across screens
val HyperionAccent = Color(0xFF007AFF)
val HyperionGreen = Color(0xFF34C759)
val HyperionAmber = Color(0xFFF59E0B)
val HyperionRed = Color(0xFFFF3B30)

private val MinimalDarkScheme = darkColorScheme(
    primary = Color(0xFF0A84FF),
    background = Color(0xFF000000),
    surface = Color(0xFF1C1C1E),
    onSurface = Color(0xFFFFFFFF),
    onSurfaceVariant = Color(0xFF98989F),
    error = Color(0xFFFF453A),
)

private val MinimalLightScheme = lightColorScheme(
    primary = HyperionAccent,
    background = Color(0xFFFFFFFF),
    surface = Color(0xFFF2F2F7),
    onSurface = Color(0xFF000000),
    onSurfaceVariant = Color(0xFF636366),
    error = HyperionRed,
)

@Composable
fun HyperionTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val glassColors = if (dark) DarkGlassColors else LightGlassColors
    CompositionLocalProvider(LocalHyperionColors provides glassColors) {
        MaterialTheme(
            colorScheme = if (dark) MinimalDarkScheme else MinimalLightScheme,
            content = content,
        )
    }
}
