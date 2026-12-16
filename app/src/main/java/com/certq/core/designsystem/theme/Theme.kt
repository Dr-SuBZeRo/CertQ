package com.certq.core.designsystem.theme

import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

object CertQSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
}

val CertQShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

private val LightColorScheme = lightColorScheme(
    primary = CertQColors.ClinicalBlue,
    onPrimary = CertQColors.PureWhite,
    primaryContainer = CertQColors.SoftBlueContainer,
    onPrimaryContainer = CertQColors.MidnightMedicalBlue,
    secondary = CertQColors.AquaAccent,
    onSecondary = CertQColors.PureWhite,
    secondaryContainer = CertQColors.SoftAquaContainer,
    onSecondaryContainer = CertQColors.MidnightMedicalBlue,
    tertiary = CertQColors.ClinicalGreen,
    onTertiary = CertQColors.PureWhite,
    tertiaryContainer = CertQColors.SoftGreenContainer,
    onTertiaryContainer = CertQColors.Graphite,
    background = CertQColors.OffWhiteSurface,
    onBackground = CertQColors.Graphite,
    surface = CertQColors.PureWhite,
    onSurface = CertQColors.Graphite,
    surfaceVariant = CertQColors.IceSurface,
    onSurfaceVariant = CertQColors.MutedGraphite,
    outline = CertQColors.SubtleBorder,
    error = CertQColors.ClinicalError,
    onError = CertQColors.PureWhite,
    errorContainer = CertQColors.SoftErrorContainer,
    onErrorContainer = CertQColors.ClinicalError,
)

private val DarkColorScheme = darkColorScheme(
    primary = CertQColors.AquaAccent,
    onPrimary = CertQColors.MidnightMedicalBlue,
    primaryContainer = CertQColors.MidnightMedicalBlue,
    onPrimaryContainer = CertQColors.IceSurface,
    secondary = CertQColors.ClinicalBlue,
    onSecondary = CertQColors.PureWhite,
    secondaryContainer = CertQColors.DarkSurfaceVariant,
    onSecondaryContainer = CertQColors.IceSurface,
    tertiary = CertQColors.ClinicalGreen,
    onTertiary = CertQColors.PureWhite,
    background = CertQColors.DarkBackground,
    onBackground = CertQColors.DarkOnSurface,
    surface = CertQColors.DarkSurface,
    onSurface = CertQColors.DarkOnSurface,
    surfaceVariant = CertQColors.DarkSurfaceVariant,
    onSurfaceVariant = CertQColors.DarkMutedText,
    outline = CertQColors.DarkSurfaceVariant,
)

@Composable
fun rememberReducedMotionEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        val scale = runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            )
        }.getOrDefault(1f)
        scale == 0f
    }
}

@Composable
fun CertQTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = CertQTypography,
        shapes = CertQShapes,
        content = content,
    )
}
