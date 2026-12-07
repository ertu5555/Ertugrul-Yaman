package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val HasWaveDarkColorScheme = darkColorScheme(
    primary = WaveCyan,
    onPrimary = OnWaveCyan,
    primaryContainer = WaveCyanContainer,
    onPrimaryContainer = OnWaveCyanContainer,
    secondary = WarmAmber,
    onSecondary = OnWarmAmber,
    secondaryContainer = WarmAmberContainer,
    onSecondaryContainer = OnWarmAmberContainer,
    tertiary = LocalEmerald,
    onTertiary = ObsidianBase,
    tertiaryContainer = LocalEmeraldContainer,
    onTertiaryContainer = OnLocalEmeraldContainer,
    error = AlertCoral,
    onError = OnAlertCoral,
    errorContainer = AlertCoralContainer,
    onErrorContainer = OnAlertCoralContainer,
    background = ObsidianBase,
    onBackground = SlateTextPrimary,
    surface = ObsidianSurface,
    onSurface = SlateTextPrimary,
    surfaceVariant = ObsidianSurfaceContainer,
    onSurfaceVariant = SlateTextSecondary,
    surfaceContainerLowest = ObsidianBase,
    surfaceContainerLow = ObsidianSurfaceContainerLow,
    surfaceContainer = ObsidianSurfaceContainer,
    surfaceContainerHigh = ObsidianSurfaceContainerHigh,
    surfaceContainerHighest = ObsidianSurfaceContainerHighest,
    outline = SlateOutline,
    outlineVariant = SlateOutlineVariant
)

private val HasWaveLightColorScheme = lightColorScheme(
    primary = DayPrimary,
    onPrimary = DaySurface,
    primaryContainer = DayPrimaryContainer,
    onPrimaryContainer = DayOnPrimaryContainer,
    secondary = WarmAmber,
    onSecondary = OnWarmAmber,
    secondaryContainer = OnWarmAmberContainer,
    onSecondaryContainer = OnWarmAmber,
    tertiary = LocalEmerald,
    onTertiary = DaySurface,
    background = DayBackground,
    onBackground = DayTextPrimary,
    surface = DaySurface,
    onSurface = DayTextPrimary,
    surfaceVariant = DaySurfaceContainer,
    onSurfaceVariant = DayTextSecondary,
    surfaceContainer = DaySurfaceContainer,
    surfaceContainerHigh = DaySurfaceContainerHigh,
    outline = DayOutline
)

val HasWaveShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun HasWaveTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) HasWaveDarkColorScheme else HasWaveLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = HasWaveTypography,
        shapes = HasWaveShapes,
        content = content
    )
}
