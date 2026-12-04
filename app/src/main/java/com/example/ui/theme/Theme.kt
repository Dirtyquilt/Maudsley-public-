package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class ClinicalSemanticColors(
    val alert: Color,
    val alertContainer: Color,
    val caution: Color,
    val cautionContainer: Color,
    val positive: Color,
    val positiveContainer: Color,
    val resistant: Color,
    val resistantContainer: Color,
)

val LocalClinicalColors = staticCompositionLocalOf {
    ClinicalSemanticColors(
        alert = AlertRedLight,
        alertContainer = AlertRedContainerLight,
        caution = CautionAmberLight,
        cautionContainer = CautionAmberContainerLight,
        positive = ClinicalEmeraldLight,
        positiveContainer = ClinicalEmeraldContainerLight,
        resistant = ClinicalVioletLight,
        resistantContainer = ClinicalVioletContainerLight,
    )
}

private val LightColorScheme = lightColorScheme(
    primary = ClinicalTealPrimary,
    onPrimary = ClinicalTealOnPrimary,
    primaryContainer = ClinicalTealContainer,
    onPrimaryContainer = ClinicalTealOnContainer,
    secondary = ClinicalSlateSecondary,
    onSecondary = ClinicalSlateOnSecondary,
    secondaryContainer = ClinicalSlateContainer,
    onSecondaryContainer = ClinicalSlateOnContainer,
    tertiary = ClinicalIndigoTertiary,
    onTertiary = ClinicalIndigoOnTertiary,
    tertiaryContainer = ClinicalIndigoContainer,
    onTertiaryContainer = ClinicalIndigoOnContainer,
    background = ClinicalLightBackground,
    onBackground = ClinicalLightOnSurface,
    surface = ClinicalLightSurface,
    onSurface = ClinicalLightOnSurface,
    surfaceVariant = ClinicalLightSurfaceVariant,
    onSurfaceVariant = ClinicalLightOnSurfaceVariant,
    outline = ClinicalLightOutline,
    outlineVariant = ClinicalLightOutlineVariant,
    error = AlertRedLight,
    errorContainer = AlertRedContainerLight,
)

private val DarkColorScheme = darkColorScheme(
    primary = ClinicalTealDarkPrimary,
    onPrimary = ClinicalTealDarkOnPrimary,
    primaryContainer = ClinicalTealDarkContainer,
    onPrimaryContainer = ClinicalTealDarkOnContainer,
    secondary = ClinicalSlateDarkSecondary,
    onSecondary = ClinicalSlateDarkOnSecondary,
    secondaryContainer = ClinicalSlateDarkContainer,
    onSecondaryContainer = ClinicalSlateDarkOnContainer,
    tertiary = ClinicalIndigoDarkTertiary,
    onTertiary = ClinicalIndigoDarkOnTertiary,
    tertiaryContainer = ClinicalIndigoDarkContainer,
    onTertiaryContainer = ClinicalIndigoDarkOnContainer,
    background = ClinicalDarkBackground,
    onBackground = ClinicalDarkOnSurface,
    surface = ClinicalDarkSurface,
    onSurface = ClinicalDarkOnSurface,
    surfaceVariant = ClinicalDarkSurfaceVariant,
    onSurfaceVariant = ClinicalDarkOnSurfaceVariant,
    outline = ClinicalDarkOutline,
    outlineVariant = ClinicalDarkOutlineVariant,
    error = AlertRedDark,
    errorContainer = AlertRedContainerDark,
)

private val ClinicalShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

enum class ThemePreference { SYSTEM, LIGHT, DARK }

@Composable
fun MaudsleyTheme(
    themePreference: ThemePreference = ThemePreference.SYSTEM,
    fontScale: Float = 1.0f,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themePreference) {
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    }

    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val clinicalColors = if (darkTheme) {
        ClinicalSemanticColors(
            alert = AlertRedDark,
            alertContainer = AlertRedContainerDark,
            caution = CautionAmberDark,
            cautionContainer = CautionAmberContainerDark,
            positive = ClinicalEmeraldDark,
            positiveContainer = ClinicalEmeraldContainerDark,
            resistant = ClinicalVioletDark,
            resistantContainer = ClinicalVioletContainerDark,
        )
    } else {
        ClinicalSemanticColors(
            alert = AlertRedLight,
            alertContainer = AlertRedContainerLight,
            caution = CautionAmberLight,
            cautionContainer = CautionAmberContainerLight,
            positive = ClinicalEmeraldLight,
            positiveContainer = ClinicalEmeraldContainerLight,
            resistant = ClinicalVioletLight,
            resistantContainer = ClinicalVioletContainerLight,
        )
    }

    CompositionLocalProvider(LocalClinicalColors provides clinicalColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildMaudsleyTypography(fontScale),
            shapes = ClinicalShapes,
            content = content,
        )
    }
}
