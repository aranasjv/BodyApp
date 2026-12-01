package com.improvement.bodyapp.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Athletic Emerald / Teal Primary Palette
val EmeraldPrimaryLight = Color(0xFF006C51)
val OnEmeraldPrimaryLight = Color(0xFFFFFFFF)
val EmeraldPrimaryContainerLight = Color(0xFF9DF7D4)
val OnEmeraldPrimaryContainerLight = Color(0xFF002116)

val EmeraldPrimaryDark = Color(0xFF38BDF8)
val OnEmeraldPrimaryDark = Color(0xFF031926)
val EmeraldPrimaryContainerDark = Color(0xFF0C2E4A)
val OnEmeraldPrimaryContainerDark = Color(0xFFBAE6FD)

// Crisp Slate / Soft Indigo Secondary Palette
val SlateSecondaryLight = Color(0xFF476258)
val OnSlateSecondaryLight = Color(0xFFFFFFFF)
val SlateSecondaryContainerLight = Color(0xFFCDE9DD)
val OnSlateSecondaryContainerLight = Color(0xFF072018)

val SlateSecondaryDark = Color(0xFF818CF8)
val OnSlateSecondaryDark = Color(0xFF11153A)
val SlateSecondaryContainerDark = Color(0xFF1F2752)
val OnSlateSecondaryContainerDark = Color(0xFFE0E7FF)

// Vibrant Coral / Amber Tertiary Palette (Energy & Nutrition)
val CoralTertiaryLight = Color(0xFFB84C27)
val OnCoralTertiaryLight = Color(0xFFFFFFFF)
val CoralTertiaryContainerLight = Color(0xFFFFDBD0)
val OnCoralTertiaryContainerLight = Color(0xFF3B0D00)

val CoralTertiaryDark = Color(0xFFFB7185)
val OnCoralTertiaryDark = Color(0xFF3D0614)
val CoralTertiaryContainerDark = Color(0xFF4C1121)
val OnCoralTertiaryContainerDark = Color(0xFFFFE4E6)

// Error Palette
val ErrorLight = Color(0xFFBA1A1A)
val OnErrorLight = Color(0xFFFFFFFF)
val ErrorContainerLight = Color(0xFFFFDAD6)
val OnErrorContainerLight = Color(0xFF410002)

val ErrorDark = Color(0xFFFFB4AB)
val OnErrorDark = Color(0xFF690005)
val ErrorContainerDark = Color(0xFF93000A)
val OnErrorContainerDark = Color(0xFFFFDAD6)

// Crisp Athletic Neutrals (Light) — subtle cool canvas so white cards pop cleanly
val BackgroundLight = Color(0xFFF3F7F5)
val OnBackgroundLight = Color(0xFF141B18)
val SurfaceLight = Color(0xFFF3F7F5)
val OnSurfaceLight = Color(0xFF141B18)
val SurfaceVariantLight = Color(0xFFD9E3DD)
val OnSurfaceVariantLight = Color(0xFF3B4742)
val SurfaceContainerLowestLight = Color(0xFFFFFFFF)
val SurfaceContainerLowLight = Color(0xFFFFFFFF)
val SurfaceContainerLight = Color(0xFFEBEFF0)
val SurfaceContainerHighLight = Color(0xFFE2E8E5)
val SurfaceContainerHighestLight = Color(0xFFD9E0DC)
val OutlineLight = Color(0xFF6A7570)
val OutlineVariantLight = Color(0xFFDDE5E1)

// Glacier Sky & Deep Navy Neutrals (Dark) — WCAG AA+ surface separation & borders
val BackgroundDark = Color(0xFF070B12)
val OnBackgroundDark = Color(0xFFF8FAFC)
val SurfaceDark = Color(0xFF070B12)
val OnSurfaceDark = Color(0xFFF8FAFC)
val SurfaceVariantDark = Color(0xFF1B263B)
val OnSurfaceVariantDark = Color(0xFF8FA2BE)
val SurfaceContainerLowestDark = Color(0xFF0B111C)
val SurfaceContainerLowDark = Color(0xFF0F1623)
val SurfaceContainerDark = Color(0xFF141D2E)
val SurfaceContainerHighDark = Color(0xFF1A2538)
val SurfaceContainerHighestDark = Color(0xFF223047)
val OutlineDark = Color(0xFF475569)
val OutlineVariantDark = Color(0xFF182234)

// Rose / Pink Mode Palette
val RosePinkPrimary = Color(0xFFC2185B)
val OnRosePinkPrimary = Color(0xFFFFFFFF)
val RosePinkPrimaryContainer = Color(0xFFFFD8E4)
val OnRosePinkPrimaryContainer = Color(0xFF3E001D)

val BlushSecondary = Color(0xFF7D5260)
val OnBlushSecondary = Color(0xFFFFFFFF)
val BlushSecondaryContainer = Color(0xFFFFD9E3)
val OnBlushSecondaryContainer = Color(0xFF31101D)

val BerryTertiary = Color(0xFF9C4146)
val OnBerryTertiary = Color(0xFFFFFFFF)
val BerryTertiaryContainer = Color(0xFFFFDAD9)
val OnBerryTertiaryContainer = Color(0xFF40000A)

val BackgroundPink = Color(0xFFFFF4F8)
val OnBackgroundPink = Color(0xFF26141C)
val SurfacePink = Color(0xFFFFF4F8)
val OnSurfacePink = Color(0xFF26141C)
val SurfaceVariantPink = Color(0xFFF3DDE5)
val OnSurfaceVariantPink = Color(0xFF563B46)
val SurfaceContainerLowestPink = Color(0xFFFFFFFF)
val SurfaceContainerLowPink = Color(0xFFFFFFFF)
val SurfaceContainerPink = Color(0xFFFDE6EF)
val SurfaceContainerHighPink = Color(0xFFF9D8E5)
val SurfaceContainerHighestPink = Color(0xFFF3CCDC)
val OutlinePink = Color(0xFF8A6875)
val OutlineVariantPink = Color(0xFFEFE0E7)

// Semantic Fitness & Nutrition Colors (exported both top-level and via FitnessColors)
val HitGreen = Color(0xFF15803D)
val PartialAmber = Color(0xFFD97706)
val OverRed = Color(0xFFDC2626)
val WorkoutBlue = Color(0xFF1D4ED8)
val ProteinColor = Color(0xFFE11D48)
val CarbsColor = Color(0xFFD97706)
val FatColor = Color(0xFF7C3AED)
val WaterCyan = Color(0xFF0891B2)
val PrGold = Color(0xFFCA8A04)

@Immutable
data class FitnessColorPalette(
    val hitGreen: Color,
    val partialAmber: Color,
    val overRed: Color,
    val workoutBlue: Color,
    val proteinColor: Color,
    val carbsColor: Color,
    val fatColor: Color,
    val waterCyan: Color,
    val prGold: Color
)

val LightFitnessPalette = FitnessColorPalette(
    hitGreen = Color(0xFF15803D),
    partialAmber = Color(0xFFD97706),
    overRed = Color(0xFFDC2626),
    workoutBlue = Color(0xFF1D4ED8),
    proteinColor = Color(0xFFE11D48),
    carbsColor = Color(0xFFD97706),
    fatColor = Color(0xFF7C3AED),
    waterCyan = Color(0xFF0891B2),
    prGold = Color(0xFFCA8A04)
)

val DarkFitnessPalette = FitnessColorPalette(
    hitGreen = Color(0xFF34D399),
    partialAmber = Color(0xFFFBBF24),
    overRed = Color(0xFFF43F5E),
    workoutBlue = Color(0xFF38BDF8),
    proteinColor = Color(0xFFFB7185),
    carbsColor = Color(0xFFF59E0B),
    fatColor = Color(0xFFA78BFA),
    waterCyan = Color(0xFF22D3EE),
    prGold = Color(0xFFFBBF24)
)

val PinkFitnessPalette = FitnessColorPalette(
    hitGreen = Color(0xFF15803D),
    partialAmber = Color(0xFFD97706),
    overRed = Color(0xFFBE123C),
    workoutBlue = Color(0xFF2563EB),
    proteinColor = Color(0xFFC2185B),
    carbsColor = Color(0xFFD97706),
    fatColor = Color(0xFF7E22CE),
    waterCyan = Color(0xFF0E7490),
    prGold = Color(0xFFCA8A04)
)

@Deprecated("Use MaterialTheme.fitnessColors instead")
object FitnessColors {
    val HitGreen: Color = com.improvement.bodyapp.ui.theme.HitGreen
    val PartialAmber: Color = com.improvement.bodyapp.ui.theme.PartialAmber
    val OverRed: Color = com.improvement.bodyapp.ui.theme.OverRed
    val WorkoutBlue: Color = com.improvement.bodyapp.ui.theme.WorkoutBlue
    val ProteinColor: Color = com.improvement.bodyapp.ui.theme.ProteinColor
    val CarbsColor: Color = com.improvement.bodyapp.ui.theme.CarbsColor
    val FatColor: Color = com.improvement.bodyapp.ui.theme.FatColor
    val WaterCyan: Color = com.improvement.bodyapp.ui.theme.WaterCyan
    val PrGold: Color = com.improvement.bodyapp.ui.theme.PrGold
}
