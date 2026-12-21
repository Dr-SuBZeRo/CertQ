package com.certq.core.designsystem.theme

import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import com.certq.core.data.preferences.AppThemeMode

val CertQShapes = Shapes(
    small = RoundedCornerShape(CertQRadius.small),
    medium = RoundedCornerShape(CertQRadius.medium),
    large = RoundedCornerShape(CertQRadius.large),
    extraLarge = RoundedCornerShape(CertQRadius.pill),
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
    onTertiaryContainer = CertQColors.DarkGreenText,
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
    // Clinical Bento electric-blue primary & dark slate hierarchy
    primary = CertQColors.DarkAltAccent,
    onPrimary = CertQColors.PureWhite,
    primaryContainer = CertQColors.DarkPrimaryContainer,
    onPrimaryContainer = CertQColors.DarkOnSurface,
    secondary = CertQColors.DarkInteractiveAccent,
    onSecondary = CertQColors.DarkBackground,
    secondaryContainer = CertQColors.DarkSurfaceVariant,
    onSecondaryContainer = CertQColors.DarkOnSurface,
    tertiary = CertQColors.DarkSuccessText,
    onTertiary = CertQColors.DarkSuccessContainer,
    tertiaryContainer = CertQColors.DarkSuccessContainer,
    onTertiaryContainer = CertQColors.DarkSuccessText,
    background = CertQColors.DarkBackground,
    onBackground = CertQColors.DarkOnSurface,
    surface = CertQColors.DarkSurface,
    onSurface = CertQColors.DarkOnSurface,
    surfaceVariant = CertQColors.DarkSurfaceVariant,
    onSurfaceVariant = CertQColors.DarkMutedText,
    outline = CertQColors.DarkBorder,
    error = CertQColors.DarkError,
    onError = CertQColors.DarkErrorContainer,
    errorContainer = CertQColors.DarkErrorContainer,
    onErrorContainer = CertQColors.DarkError,
)

private val LocalCertQExtendedColors = staticCompositionLocalOf { LightExtendedColors }

object CertQTheme {
    val colors: CertQExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalCertQExtendedColors.current
}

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
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalCertQExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = CertQTypography,
            shapes = CertQShapes,
            content = content,
        )
    }
}
