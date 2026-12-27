package com.northfield.shopfair.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Light Theme — Garage Spec Sheet (WCAG AA >= 4.5:1 verified)
val SpecPaperBackground = Color(0xFFF5F4F0)
val SpecPaperLow = Color(0xFFECEAE3)
val SpecPaperContainer = Color(0xFFE3E0D7)
val SpecPaperHigh = Color(0xFFDAD6CB)
val SpecInkPrimary = Color(0xFF141518)
val SpecInkMuted = Color(0xFF464952)
val SpecDivider = Color(0xFFC6C1B5)

val CaliperAmberLightText = Color(0xFF9A4E00) // 6.07:1 on white, 5.52:1 on #F5F4F0
val CaliperAmberAccent = Color(0xFFD97706) // Signature gauge arc / border accent
val CaliperAmberContainer = Color(0xFFFDE68A)
val CaliperAmberOnContainer = Color(0xFF3B1D00)

val CobaltDiagnosticLight = Color(0xFF1D4ED8) // > 5.5:1 on #F5F4F0 & #ECEAE3
val CobaltContainerLight = Color(0xFFDBEAFE)
val CobaltOnContainerLight = Color(0xFF0F295C)

val FairGreenLight = Color(0xFF166534) // > 5.6:1 on #F5F4F0 & #ECEAE3
val FairGreenContainerLight = Color(0xFFDCFCE7)
val FairGreenOnContainerLight = Color(0xFF052E16)

val OverchargeRedLight = Color(0xFFB91C1C) // 6.21:1 on white
val OverchargeContainerLight = Color(0xFFFEE2E2)
val OverchargeOnContainerLight = Color(0xFF450A0A)

// Dark Theme — Service Bay Obsidian
val BayObsidianBackground = Color(0xFF141518)
val BayObsidianLow = Color(0xFF1C1E23)
val BayObsidianContainer = Color(0xFF23262D)
val BayObsidianHigh = Color(0xFF2C3039)
val BayInkPrimary = Color(0xFFF3F2EE)
val BayInkMuted = Color(0xFFB8BCC6)
val BayDivider = Color(0xFF3A3F4B)

val CaliperAmberDark = Color(0xFFF59E0B)
val CaliperAmberContainerDark = Color(0xFF78350F)
val CaliperAmberOnContainerDark = Color(0xFFFEF3C7)

val CobaltDiagnosticDark = Color(0xFF60A5FA)
val CobaltContainerDark = Color(0xFF1E3A8A)
val CobaltOnContainerDark = Color(0xFFDBEAFE)

val FairGreenDark = Color(0xFF4ADE80)
val FairGreenContainerDark = Color(0xFF14532D)
val FairGreenOnContainerDark = Color(0xFFDCFCE7)

val OverchargeRedDark = Color(0xFFF87171)
val OverchargeContainerDark = Color(0xFF7F1D1D)
val OverchargeOnContainerDark = Color(0xFFFEE2E2)

val ShopFairLightColorScheme = lightColorScheme(
    primary = CaliperAmberLightText,
    onPrimary = Color.White,
    primaryContainer = CaliperAmberContainer,
    onPrimaryContainer = CaliperAmberOnContainer,
    secondary = CobaltDiagnosticLight,
    onSecondary = Color.White,
    secondaryContainer = CobaltContainerLight,
    onSecondaryContainer = CobaltOnContainerLight,
    tertiary = FairGreenLight,
    onTertiary = Color.White,
    tertiaryContainer = FairGreenContainerLight,
    onTertiaryContainer = FairGreenOnContainerLight,
    error = OverchargeRedLight,
    onError = Color.White,
    errorContainer = OverchargeContainerLight,
    onErrorContainer = OverchargeOnContainerLight,
    background = SpecPaperBackground,
    onBackground = SpecInkPrimary,
    surface = SpecPaperBackground,
    onSurface = SpecInkPrimary,
    surfaceVariant = SpecPaperContainer,
    onSurfaceVariant = SpecInkMuted,
    surfaceContainerLowest = Color(0xFFFAF9F6),
    surfaceContainerLow = SpecPaperLow,
    surfaceContainer = SpecPaperContainer,
    surfaceContainerHigh = SpecPaperHigh,
    surfaceContainerHighest = Color(0xFFD0CCC0),
    outline = SpecInkMuted,
    outlineVariant = SpecDivider,
)

val ShopFairDarkColorScheme = darkColorScheme(
    primary = CaliperAmberDark,
    onPrimary = BayObsidianBackground,
    primaryContainer = CaliperAmberContainerDark,
    onPrimaryContainer = CaliperAmberOnContainerDark,
    secondary = CobaltDiagnosticDark,
    onSecondary = Color(0xFF0F172A),
    secondaryContainer = CobaltContainerDark,
    onSecondaryContainer = CobaltOnContainerDark,
    tertiary = FairGreenDark,
    onTertiary = Color(0xFF052E16),
    tertiaryContainer = FairGreenContainerDark,
    onTertiaryContainer = FairGreenOnContainerDark,
    error = OverchargeRedDark,
    onError = Color(0xFF1F0909),
    errorContainer = OverchargeContainerDark,
    onErrorContainer = OverchargeOnContainerDark,
    background = BayObsidianBackground,
    onBackground = BayInkPrimary,
    surface = BayObsidianBackground,
    onSurface = BayInkPrimary,
    surfaceVariant = BayObsidianContainer,
    onSurfaceVariant = BayInkMuted,
    surfaceContainerLowest = Color(0xFF0E0F12),
    surfaceContainerLow = BayObsidianLow,
    surfaceContainer = BayObsidianContainer,
    surfaceContainerHigh = BayObsidianHigh,
    surfaceContainerHighest = Color(0xFF353A45),
    outline = BayInkMuted,
    outlineVariant = BayDivider,
)
