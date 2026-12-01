package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val LumenDarkColorScheme = darkColorScheme(
    primary = OpticalCyan,
    onPrimary = ObsidianVoid,
    primaryContainer = OpticalCyanContainer,
    onPrimaryContainer = OpticalCyan,
    secondary = AcousticAmber,
    onSecondary = ObsidianVoid,
    secondaryContainer = AcousticAmberContainer,
    onSecondaryContainer = AcousticAmber,
    tertiary = MatrixEmerald,
    onTertiary = ObsidianVoid,
    tertiaryContainer = MatrixEmeraldContainer,
    onTertiaryContainer = MatrixEmerald,
    error = SignalCrimson,
    onError = ObsidianVoid,
    errorContainer = SignalCrimsonContainer,
    onErrorContainer = SignalCrimson,
    background = ObsidianVoid,
    onBackground = TelemetryTextPrimary,
    surface = ObsidianSurface,
    onSurface = TelemetryTextPrimary,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = TelemetryTextSecondary,
    outline = TelemetryBorder,
    outlineVariant = TelemetryBorder
)

@Composable
fun LumenLinkTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LumenDarkColorScheme,
        typography = Typography,
        content = content
    )
}
