package com.improvement.bodyapp.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import com.improvement.bodyapp.domain.ThemeMode

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldPrimaryDark,
    onPrimary = OnEmeraldPrimaryDark,
    primaryContainer = EmeraldPrimaryContainerDark,
    onPrimaryContainer = OnEmeraldPrimaryContainerDark,
    secondary = SlateSecondaryDark,
    onSecondary = OnSlateSecondaryDark,
    secondaryContainer = SlateSecondaryContainerDark,
    onSecondaryContainer = OnSlateSecondaryContainerDark,
    tertiary = CoralTertiaryDark,
    onTertiary = OnCoralTertiaryDark,
    tertiaryContainer = CoralTertiaryContainerDark,
    onTertiaryContainer = OnCoralTertiaryContainerDark,
    error = ErrorDark,
    onError = OnErrorDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark,
    background = BackgroundDark,
    onBackground = OnBackgroundDark,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    surfaceContainerLowest = SurfaceContainerLowestDark,
    surfaceContainerLow = SurfaceContainerLowDark,
    surfaceContainer = SurfaceContainerDark,
    surfaceContainerHigh = SurfaceContainerHighDark,
    surfaceContainerHighest = SurfaceContainerHighestDark,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark
)

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimaryLight,
    onPrimary = OnEmeraldPrimaryLight,
    primaryContainer = EmeraldPrimaryContainerLight,
    onPrimaryContainer = OnEmeraldPrimaryContainerLight,
    secondary = SlateSecondaryLight,
    onSecondary = OnSlateSecondaryLight,
    secondaryContainer = SlateSecondaryContainerLight,
    onSecondaryContainer = OnSlateSecondaryContainerLight,
    tertiary = CoralTertiaryLight,
    onTertiary = OnCoralTertiaryLight,
    tertiaryContainer = CoralTertiaryContainerLight,
    onTertiaryContainer = OnCoralTertiaryContainerLight,
    error = ErrorLight,
    onError = OnErrorLight,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight,
    background = BackgroundLight,
    onBackground = OnBackgroundLight,
    surface = SurfaceLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    surfaceContainerLowest = SurfaceContainerLowestLight,
    surfaceContainerLow = SurfaceContainerLowLight,
    surfaceContainer = SurfaceContainerLight,
    surfaceContainerHigh = SurfaceContainerHighLight,
    surfaceContainerHighest = SurfaceContainerHighestLight,
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight
)

private val PinkColorScheme = lightColorScheme(
    primary = RosePinkPrimary,
    onPrimary = OnRosePinkPrimary,
    primaryContainer = RosePinkPrimaryContainer,
    onPrimaryContainer = OnRosePinkPrimaryContainer,
    secondary = BlushSecondary,
    onSecondary = OnBlushSecondary,
    secondaryContainer = BlushSecondaryContainer,
    onSecondaryContainer = OnBlushSecondaryContainer,
    tertiary = BerryTertiary,
    onTertiary = OnBerryTertiary,
    tertiaryContainer = BerryTertiaryContainer,
    onTertiaryContainer = OnBerryTertiaryContainer,
    error = ErrorLight,
    onError = OnErrorLight,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight,
    background = BackgroundPink,
    onBackground = OnBackgroundPink,
    surface = SurfacePink,
    onSurface = OnSurfacePink,
    surfaceVariant = SurfaceVariantPink,
    onSurfaceVariant = OnSurfaceVariantPink,
    surfaceContainerLowest = SurfaceContainerLowestPink,
    surfaceContainerLow = SurfaceContainerLowPink,
    surfaceContainer = SurfaceContainerPink,
    surfaceContainerHigh = SurfaceContainerHighPink,
    surfaceContainerHighest = SurfaceContainerHighestPink,
    outline = OutlinePink,
    outlineVariant = OutlineVariantPink
)

val LocalFitnessColors = staticCompositionLocalOf { LightFitnessPalette }

val MaterialTheme.fitnessColors: FitnessColorPalette
    @Composable
    @ReadOnlyComposable
    get() = LocalFitnessColors.current

@Composable
fun BodyAppTheme(
    themeMode: ThemeMode = if (isSystemInDarkTheme()) ThemeMode.DARK else ThemeMode.LIGHT,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val isDark = themeMode == ThemeMode.DARK
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        themeMode == ThemeMode.DARK -> DarkColorScheme
        themeMode == ThemeMode.PINK -> PinkColorScheme
        else -> LightColorScheme
    }

    val fitnessPalette = when (themeMode) {
        ThemeMode.DARK -> DarkFitnessPalette
        ThemeMode.PINK -> PinkFitnessPalette
        ThemeMode.LIGHT -> LightFitnessPalette
    }

    CompositionLocalProvider(LocalFitnessColors provides fitnessPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
