package io.github.ayankarmakar913.hyperion.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val HyperionBg = Color(0xFF0D131A)
val HyperionSurface = Color(0xFF151E28)
val HyperionSurfaceHigh = Color(0xFF1D2936)
val HyperionCyan = Color(0xFF00E5FF)
val HyperionCyanDim = Color(0xFF0E4A56)
val HyperionGreen = Color(0xFF38D399)
val HyperionAmber = Color(0xFFF59E0B)
val HyperionRed = Color(0xFFEF4444)
val HyperionText = Color(0xFFE6EDF3)
val HyperionMuted = Color(0xFF8B9AB0)

private val DarkColors = darkColorScheme(
    primary = HyperionCyan,
    onPrimary = Color(0xFF002026),
    primaryContainer = HyperionCyanDim,
    onPrimaryContainer = Color(0xFFB5F7FF),
    secondary = HyperionGreen,
    onSecondary = Color(0xFF002116),
    background = HyperionBg,
    onBackground = HyperionText,
    surface = HyperionBg,
    onSurface = HyperionText,
    surfaceVariant = HyperionSurface,
    onSurfaceVariant = HyperionMuted,
    surfaceContainerHigh = HyperionSurfaceHigh,
    error = HyperionRed,
    onError = Color.White,
    outline = Color(0xFF2B3948),
)

@Composable
fun HyperionTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors,
        content = content,
    )
}
