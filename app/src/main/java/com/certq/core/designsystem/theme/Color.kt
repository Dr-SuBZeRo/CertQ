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
    val DarkBorder = Color(0xFF233244)
    val DarkOnSurface = Color(0xFFF8FAFC)
    val DarkMutedText = Color(0xFF94A3B8) // >= 4.5:1 on DarkBackground & DarkSurface
    val DarkInteractiveAccent = Color(0xFF38BDF8)
    val DarkAltAccent = Color(0xFF0EA5E9)
    val DarkPrimaryContainer = Color(0xFF16324F)
    val DarkWarningContainer = Color(0xFF2B2214)
    val DarkWarningText = Color(0xFFF2C97D)
    val DarkSuccessContainer = Color(0xFF132E27)
    val DarkSuccessText = Color(0xFF6CD4B5)
    val DarkError = Color(0xFFF2B8B5)
    val DarkErrorContainer = Color(0xFF601410)
}

@Immutable
data class CertQExtendedColors(
    val infoSurface: Color,
    val onInfoSurface: Color,
    val warningSurface: Color,
    val onWarningSurface: Color,
    val successSurface: Color,
    val onSuccessSurface: Color,
    val selectedSurface: Color,
    val onSelectedSurface: Color,
    val subtleBorder: Color,
    val mutedText: Color,
    val interactiveAccent: Color,
    val disabledContainer: Color,
    val disabledContent: Color,
)

val LightExtendedColors = CertQExtendedColors(
    infoSurface = CertQColors.IceSurface,
    onInfoSurface = CertQColors.Graphite,
    warningSurface = CertQColors.SoftAmberContainer,
    onWarningSurface = CertQColors.ClinicalAmber,
    successSurface = CertQColors.SoftGreenContainer,
    onSuccessSurface = CertQColors.DarkGreenText,
    selectedSurface = CertQColors.SoftBlueContainer,
    onSelectedSurface = CertQColors.MidnightMedicalBlue,
    subtleBorder = CertQColors.SubtleBorder,
    mutedText = CertQColors.MutedGraphite,
    interactiveAccent = CertQColors.ClinicalBlue,
    disabledContainer = Color(0xFFE5EBF0),
    disabledContent = Color(0xFF6E7E8D),
)

val DarkExtendedColors = CertQExtendedColors(
    infoSurface = CertQColors.DarkSurface,
    onInfoSurface = CertQColors.DarkOnSurface,
    warningSurface = CertQColors.DarkWarningContainer,
    onWarningSurface = CertQColors.DarkWarningText,
    successSurface = CertQColors.DarkSuccessContainer,
    onSuccessSurface = CertQColors.DarkSuccessText,
    selectedSurface = CertQColors.DarkPrimaryContainer,
    onSelectedSurface = CertQColors.DarkOnSurface,
    subtleBorder = CertQColors.DarkBorder,
    mutedText = CertQColors.DarkMutedText,
    interactiveAccent = CertQColors.DarkInteractiveAccent,
    disabledContainer = Color(0xFF1F2B37),
    disabledContent = Color(0xFF7B8E9F),
)
