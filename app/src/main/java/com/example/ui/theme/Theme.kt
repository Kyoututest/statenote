package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.model.AppThemeMode

private val SlateDarkColorScheme = darkColorScheme(
    primary = AccentBlueDark,
    onPrimary = ObsidianBg,
    primaryContainer = AccentBlueContainerDark,
    onPrimaryContainer = ObsidianTextPrimary,
    secondary = AccentMintDark,
    onSecondary = ObsidianBg,
    tertiary = AccentAmberDark,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = ObsidianTextPrimary,
    surface = ObsidianSurface,
    onSurface = ObsidianTextPrimary,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = ObsidianTextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    outline = ObsidianBorder,
    outlineVariant = ObsidianSurfaceHighest,
    error = AccentRoseDark,
    onError = ObsidianBg
)

private val SlateLightColorScheme = lightColorScheme(
    primary = AccentBlueLight,
    onPrimary = StudioLightSurface,
    primaryContainer = AccentBlueContainerLight,
    onPrimaryContainer = StudioLightTextPrimary,
    secondary = AccentMintLight,
    onSecondary = StudioLightSurface,
    tertiary = AccentAmberLight,
    onTertiary = StudioLightSurface,
    background = StudioLightBg,
    onBackground = StudioLightTextPrimary,
    surface = StudioLightSurface,
    onSurface = StudioLightTextPrimary,
    surfaceVariant = StudioLightSurfaceHigh,
    onSurfaceVariant = StudioLightTextSecondary,
    surfaceContainerLowest = StudioLightSurface,
    surfaceContainerLow = StudioLightBg,
    surfaceContainer = StudioLightSurfaceHigh,
    surfaceContainerHigh = StudioLightBorder,
    outline = StudioLightBorder,
    outlineVariant = StudioLightSurfaceHigh,
    error = AccentRoseLight,
    onError = StudioLightSurface
)

val SlateShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SlateNoteTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (useDark) SlateDarkColorScheme else SlateLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = SlateShapes,
        content = content
    )
}
