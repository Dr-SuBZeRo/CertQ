package com.certq.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

object CertQColors {
    // Approved Core Brand Palette
    val MidnightMedicalBlue = Color(0xFF123B67)
    val ClinicalBlue = Color(0xFF1769AA)
    val AquaAccent = Color(0xFF20A7CF)
    val IceSurface = Color(0xFFEAF3F9)
    val Graphite = Color(0xFF263442)
    val ClinicalGreen = Color(0xFF16866A)

    // Restrained Light Neutrals & Semantic Tints
    val PureWhite = Color(0xFFFFFFFF)
    val OffWhiteSurface = Color(0xFFF8FAFC)
    val SubtleBorder = Color(0xFFD5E1EB)
    val MutedGraphite = Color(0xFF526373) // >= 4.5:1 on OffWhiteSurface & IceSurface
    val SoftBlueContainer = Color(0xFFE3EFF8)
    val SoftAquaContainer = Color(0xFFE1F3F8)
    val SoftGreenContainer = Color(0xFFE2F2ED)
    val DarkGreenText = Color(0xFF0E5A47)
    val ClinicalError = Color(0xFFB3261E)
    val SoftErrorContainer = Color(0xFFF9DEDC)
    val ClinicalAmber = Color(0xFF8A4B08)
    val SoftAmberContainer = Color(0xFFFEF6E6)

    // Clinical Bento Dark Slate Surfaces & Electric-Blue Accents
    val DarkBackground = Color(0xFF0B131A)
    val DarkAltBackground = Color(0xFF0F172A)
    val DarkSurface = Color(0xFF131C26)
    val DarkSurfaceVariant = Color(0xFF1E293B)
    val DarkHeroSurface = Color(0xFF172330)
    val DarkBorder = Color(0xFF233244)
    val DarkHairlineBorder = Color(0xFF283646)
    val DarkOnSurface = Color(0xFFF8FAFC)
    val DarkMutedText = Color(0xFF94A3B8) // >= 4.5:1 on DarkBackground & DarkSurface
    val DarkSubtleText = Color(0xFF64748B)
    val DarkInteractiveAccent = Color(0xFF38BDF8)
    val DarkAltAccent = Color(0xFF0EA5E9)
    val DarkPrimaryBlueStart = Color(0xFF1976D2)
    val DarkPrimaryBlueEnd = Color(0xFF1E88E5)
    val DarkClinicalTeal = Color(0xFF2DD4BF)
    val DarkPrimaryContainer = Color(0xFF16324F)
    val DarkWarningContainer = Color(0xFF2B2214)
    val DarkWarningText = Color(0xFFF2C97D)
    val DarkAmberContainer = Color(0xFF2C2210)
    val DarkAmberText = Color(0xFFFCD34D)
    val DarkSuccessContainer = Color(0xFF132E27)
    val DarkSuccessText = Color(0xFF6CD4B5)
    val DarkError = Color(0xFFF87171)
    val DarkErrorContainer = Color(0xFF601410)
}

@Immutable
data class CertQExtendedColors(
    val altBackground: Color,
    val heroSurface: Color,
    val infoSurface: Color,
    val onInfoSurface: Color,
    val warningSurface: Color,
    val onWarningSurface: Color,
    val successSurface: Color,
    val onSuccessSurface: Color,
    val selectedSurface: Color,
    val onSelectedSurface: Color,
    val subtleBorder: Color,
    val topSpecular: Color,
    val pressBorder: Color,
    val buttonSubtleBorder: Color,
    val mutedText: Color,
    val subtleText: Color,
    val interactiveAccent: Color,
    val primaryGradientStart: Color,
    val primaryGradientEnd: Color,
    val clinicalTeal: Color,
    val amberSurface: Color,
    val onAmberSurface: Color,
    val disabledContainer: Color,
    val disabledContent: Color,
)

val LightExtendedColors = CertQExtendedColors(
    altBackground = CertQColors.IceSurface,
    heroSurface = Color(0xFFF1F6FB),
    infoSurface = CertQColors.IceSurface,
    onInfoSurface = CertQColors.Graphite,
    warningSurface = CertQColors.SoftAmberContainer,
    onWarningSurface = CertQColors.ClinicalAmber,
    successSurface = CertQColors.SoftGreenContainer,
    onSuccessSurface = CertQColors.DarkGreenText,
    selectedSurface = CertQColors.SoftBlueContainer,
    onSelectedSurface = CertQColors.MidnightMedicalBlue,
    subtleBorder = CertQColors.SubtleBorder,
    topSpecular = Color(0x99FFFFFF),
    pressBorder = CertQColors.ClinicalBlue.copy(alpha = 0.45f),
    buttonSubtleBorder = Color(0x281769AA),
    mutedText = CertQColors.MutedGraphite,
    subtleText = Color(0xFF64748B),
    interactiveAccent = CertQColors.ClinicalBlue,
    primaryGradientStart = CertQColors.ClinicalBlue,
    primaryGradientEnd = Color(0xFF1E88E5),
    clinicalTeal = CertQColors.ClinicalGreen,
    amberSurface = Color(0xFFFEF3C7),
    onAmberSurface = Color(0xFF92400E),
    disabledContainer = Color(0xFFE5EBF0),
    disabledContent = Color(0xFF6E7E8D),
)

val DarkExtendedColors = CertQExtendedColors(
    altBackground = CertQColors.DarkAltBackground,
    heroSurface = CertQColors.DarkHeroSurface,
    infoSurface = CertQColors.DarkSurface,
    onInfoSurface = CertQColors.DarkOnSurface,
    warningSurface = CertQColors.DarkWarningContainer,
    onWarningSurface = CertQColors.DarkWarningText,
    successSurface = CertQColors.DarkSuccessContainer,
    onSuccessSurface = CertQColors.DarkSuccessText,
    selectedSurface = CertQColors.DarkPrimaryContainer,
    onSelectedSurface = CertQColors.DarkOnSurface,
    subtleBorder = CertQColors.DarkHairlineBorder,
    topSpecular = Color(0x14FFFFFF),
    pressBorder = Color(0x4D38BDF8),
    buttonSubtleBorder = Color(0x2494B3CE),
    mutedText = CertQColors.DarkMutedText,
    subtleText = CertQColors.DarkSubtleText,
    interactiveAccent = CertQColors.DarkInteractiveAccent,
    primaryGradientStart = CertQColors.DarkPrimaryBlueStart,
    primaryGradientEnd = CertQColors.DarkPrimaryBlueEnd,
    clinicalTeal = CertQColors.DarkClinicalTeal,
    amberSurface = CertQColors.DarkAmberContainer,
    onAmberSurface = CertQColors.DarkAmberText,
    disabledContainer = Color(0xFF1F2B37),
    disabledContent = Color(0xFF7B8E9F),
)
