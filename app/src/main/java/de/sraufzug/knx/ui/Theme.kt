package de.sraufzug.knx.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Amber = Color(0xFFFFB300)
val OnlineGreen = Color(0xFF4CAF50)
val OfflineRed = Color(0xFFE57373)

private val KnxColors = darkColorScheme(
    primary = Amber,
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF4A3A12),
    onPrimaryContainer = Color(0xFFFFE08A),
    secondary = Color(0xFF9E9E9E),
    background = Color(0xFF121212),
    onBackground = Color(0xFFEDEDED),
    surface = Color(0xFF121212),
    onSurface = Color(0xFFEDEDED),
    surfaceVariant = Color(0xFF262626),
    onSurfaceVariant = Color(0xFFB8B8B8),
    surfaceContainerLowest = Color(0xFF0E0E0E),
    surfaceContainerLow = Color(0xFF1A1A1A),
    surfaceContainer = Color(0xFF1E1E1E),
    surfaceContainerHigh = Color(0xFF262626),
    surfaceContainerHighest = Color(0xFF303030),
    outline = Color(0xFF5A5A5A),
)

@Composable
fun KnxTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = KnxColors, content = content)
}
