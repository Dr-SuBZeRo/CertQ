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

    // Accessible Light Neutrals & Semantic Tints
    val PureWhite = Color(0xFFFFFFFF)
    val OffWhiteSurface = Color(0xFFF7FAFD)
    val SubtleBorder = Color(0xFFC8DAE8)
    val MutedGraphite = Color(0xFF4B5D6E) // >= 4.5:1 on OffWhiteSurface & IceSurface
    val SoftBlueContainer = Color(0xFFD8E9F7)
    val SoftAquaContainer = Color(0xFFD7F0F8)
    val SoftGreenContainer = Color(0xFFD7F0E9)
    val DarkGreenText = Color(0xFF0E5A47)
    val ClinicalError = Color(0xFFB3261E)
    val SoftErrorContainer = Color(0xFFF9DEDC)
    val ClinicalAmber = Color(0xFF92400E)
    val SoftAmberContainer = Color(0xFFFEF3C7)

    // Accessible Dark Surfaces & Semantic Tints
    val DarkBackground = Color(0xFF0D1721)
    val DarkSurface = Color(0xFF132230)
    val DarkSurfaceVariant = Color(0xFF1B2E40)
    val DarkBorder = Color(0xFF2B4156)
    val DarkOnSurface = Color(0xFFEAF1F8)
    val DarkMutedText = Color(0xFFACC0D3) // >= 4.5:1 on DarkBackground & DarkSurface
    val DarkPrimary = Color(0xFF5BC4E6)
    val DarkPrimaryContainer = Color(0xFF16436E)
    val DarkWarningContainer = Color(0xFF3B2A10)
    val DarkWarningText = Color(0xFFFCD34D)
    val DarkSuccessContainer = Color(0xFF0E382D)
    val DarkSuccessText = Color(0xFF6EE7B7)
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
    disabledContainer = Color(0xFFE3E9EF),
    disabledContent = Color(0xFF6C7B8A),
)

val DarkExtendedColors = CertQExtendedColors(
    infoSurface = CertQColors.DarkSurfaceVariant,
    onInfoSurface = CertQColors.DarkOnSurface,
    warningSurface = CertQColors.DarkWarningContainer,
    onWarningSurface = CertQColors.DarkWarningText,
    successSurface = CertQColors.DarkSuccessContainer,
    onSuccessSurface = CertQColors.DarkSuccessText,
    selectedSurface = CertQColors.DarkPrimaryContainer,
    onSelectedSurface = CertQColors.DarkOnSurface,
    subtleBorder = CertQColors.DarkBorder,
    mutedText = CertQColors.DarkMutedText,
    disabledContainer = Color(0xFF1E2B38),
    disabledContent = Color(0xFF7B8E9F),
)
