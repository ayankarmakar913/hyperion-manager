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

// Semantic accent colors shared across screens and glass surfaces
val HyperionAccent = Color(0xFF007AFF)
val HyperionGreen = Color(0xFF22C55E)
val HyperionAmber = Color(0xFFF59E0B)
val HyperionRed = Color(0xFFEF4444)

private val MinimalDarkScheme = darkColorScheme(
    primary = Color(0xFF339DFF),
    background = Color(0xFF060A14),
    surface = Color(0xFF0B1325),
    onSurface = Color(0xFFF3F6FC),
    onSurfaceVariant = Color(0xFFA0AEC4),
    error = HyperionRed,
)

private val MinimalLightScheme = lightColorScheme(
    primary = HyperionAccent,
    background = Color(0xFFEBF2FC),
    surface = Color(0xFFFAFAFC),
    onSurface = Color(0xFF0E131D),
    onSurfaceVariant = Color(0xFF4F5A6E),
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
