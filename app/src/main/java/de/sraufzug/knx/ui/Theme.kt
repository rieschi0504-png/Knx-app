package de.sraufzug.knx.ui

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import de.sraufzug.knx.R

// ---- Farben „Futuristic“: Nachtblau, Glaslinien, Cyan für System, Bernstein für Licht an
val Night = Color(0xFF070A12)
val Panel = Color(0xFF0E1422)
val PanelHigh = Color(0xFF151D2E)
val PanelBorder = Color(0x2978C8FF)
val Cyan = Color(0xFF4FD8FF)
val Amber = Color(0xFFFFB547)
val AmberPanel = Color(0xFF13100B)
val AmberBorder = Color(0x73FFB547)
val AmberMuted = Color(0xFFB9A88C)
val Muted = Color(0xFF8A9BB8)
val TextBright = Color(0xFFF2F6FC)
val OnlineGreen = Cyan
val OfflineRed = Color(0xFFFF6B6B)

// ---- Schriften (SIL Open Font License, siehe licenses/)
val Grotesk = FontFamily(
    Font(R.font.space_grotesk_500, FontWeight.Medium),
    Font(R.font.space_grotesk_600, FontWeight.SemiBold),
    Font(R.font.space_grotesk_700, FontWeight.Bold),
)

val InterFamily = FontFamily(
    Font(R.font.inter_400, FontWeight.Normal),
    Font(R.font.inter_500, FontWeight.Medium),
    Font(R.font.inter_600, FontWeight.SemiBold),
)

private val base = Typography()

private val KnxTypography = Typography(
    displayLarge = base.displayLarge.copy(fontFamily = Grotesk),
    displayMedium = base.displayMedium.copy(fontFamily = Grotesk),
    displaySmall = base.displaySmall.copy(fontFamily = Grotesk),
    headlineLarge = base.headlineLarge.copy(fontFamily = Grotesk),
    headlineMedium = base.headlineMedium.copy(fontFamily = Grotesk),
    headlineSmall = base.headlineSmall.copy(fontFamily = Grotesk),
    titleLarge = base.titleLarge.copy(fontFamily = Grotesk, fontWeight = FontWeight.SemiBold),
    titleMedium = base.titleMedium.copy(fontFamily = Grotesk, fontWeight = FontWeight.SemiBold),
    titleSmall = base.titleSmall.copy(fontFamily = Grotesk, fontWeight = FontWeight.SemiBold),
    bodyLarge = base.bodyLarge.copy(fontFamily = InterFamily),
    bodyMedium = base.bodyMedium.copy(fontFamily = InterFamily),
    bodySmall = base.bodySmall.copy(fontFamily = InterFamily),
    labelLarge = base.labelLarge.copy(fontFamily = InterFamily),
    labelMedium = base.labelMedium.copy(fontFamily = InterFamily),
    labelSmall = base.labelSmall.copy(fontFamily = InterFamily),
)

private val KnxColors = darkColorScheme(
    primary = Cyan,
    onPrimary = Night,
    primaryContainer = AmberPanel,
    onPrimaryContainer = Color(0xFFFFE3B0),
    secondary = Amber,
    onSecondary = Night,
    secondaryContainer = PanelHigh,
    onSecondaryContainer = TextBright,
    background = Night,
    onBackground = TextBright,
    surface = Night,
    onSurface = TextBright,
    surfaceVariant = Panel,
    onSurfaceVariant = Muted,
    surfaceContainerLowest = Night,
    surfaceContainerLow = Panel,
    surfaceContainer = Panel,
    surfaceContainerHigh = PanelHigh,
    surfaceContainerHighest = Color(0xFF1C2436),
    outline = Color(0xFF2A3550),
    outlineVariant = Color(0xFF1C2436),
    error = OfflineRed,
)

@Composable
fun KnxTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = KnxColors, typography = KnxTypography) {
        // Helle Standard-Schrift überall, wo eine Fläche keine eigene Schriftfarbe vorgibt
        CompositionLocalProvider(LocalContentColor provides TextBright, content = content)
    }
}
