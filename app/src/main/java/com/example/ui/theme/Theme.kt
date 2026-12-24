package com.example.ui.theme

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

private val DarkColors = darkColorScheme(
    primary = ElectricTeal,
    onPrimary = Color(0xFF04221E),
    primaryContainer = ElectricTealMuted,
    onPrimaryContainer = ElectricTeal,
    secondary = WarmAmber,
    onSecondary = Color(0xFF281800),
    secondaryContainer = WarmAmberMuted,
    onSecondaryContainer = WarmAmber,
    tertiary = SoftViolet,
    onTertiary = Color(0xFF150E33),
    tertiaryContainer = SoftVioletMuted,
    onTertiaryContainer = SoftViolet,
    background = SlateBgDark,
    onBackground = TextPrimaryDark,
    surface = SlateSurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = SlateCardDark,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = SlateBgDark,
    surfaceContainerLow = SlateSurfaceDark,
    surfaceContainer = SlateCardDark,
    surfaceContainerHigh = SlateCardElevatedDark,
    surfaceContainerHighest = SlateCardElevatedDark,
    outline = SlateOutlineDark,
    outlineVariant = Color(0xFF222C3B),
    error = SoftCoral,
    onError = Color(0xFF2A0C08),
    errorContainer = SoftCoralMuted,
    onErrorContainer = SoftCoral
)

private val LightColors = lightColorScheme(
    primary = LightTeal,
    onPrimary = Color.White,
    primaryContainer = LightTealContainer,
    onPrimaryContainer = Color(0xFF003B33),
    secondary = LightAmber,
    onSecondary = Color.White,
    secondaryContainer = LightAmberContainer,
    onSecondaryContainer = Color(0xFF4F2B00),
    tertiary = Color(0xFF5B4BDB),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE7E4FF),
    onTertiaryContainer = Color(0xFF261B70),
    background = LightBg,
    onBackground = TextPrimaryLight,
    surface = LightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = LightCardElevated,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightSurface,
    surfaceContainer = LightCard,
    surfaceContainerHigh = LightCardElevated,
    surfaceContainerHighest = Color(0xFFE2E8F0),
    outline = LightOutline,
    outlineVariant = Color(0xFFE5ECF4),
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

private val LifeControlShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Immutable
data class AccentPalette(
    val teal: Color,
    val tealSoft: Color,
    val amber: Color,
    val amberSoft: Color,
    val success: Color,
    val violet: Color,
    val violetSoft: Color,
    val coral: Color,
    val coralSoft: Color,
    val isDark: Boolean
)

val LocalAccentPalette = staticCompositionLocalOf {
    AccentPalette(
        teal = ElectricTeal,
        tealSoft = ElectricTealMuted,
        amber = WarmAmber,
        amberSoft = WarmAmberMuted,
        success = MintSuccess,
        violet = SoftViolet,
        violetSoft = SoftVioletMuted,
        coral = SoftCoral,
        coralSoft = SoftCoralMuted,
        isDark = true
    )
}

@Composable
fun LifeControlTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val accents = if (darkTheme) {
        AccentPalette(
            teal = ElectricTeal,
            tealSoft = ElectricTealMuted,
            amber = WarmAmber,
            amberSoft = WarmAmberMuted,
            success = MintSuccess,
            violet = SoftViolet,
            violetSoft = SoftVioletMuted,
            coral = SoftCoral,
            coralSoft = SoftCoralMuted,
            isDark = true
        )
    } else {
        AccentPalette(
            teal = LightTeal,
            tealSoft = LightTealContainer,
            amber = LightAmber,
            amberSoft = LightAmberContainer,
            success = Color(0xFF059669),
            violet = Color(0xFF5B4BDB),
            violetSoft = Color(0xFFE7E4FF),
            coral = Color(0xFFD9534F),
            coralSoft = Color(0xFFFEE2E2),
            isDark = false
        )
    }

    CompositionLocalProvider(LocalAccentPalette provides accents) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = LifeControlTypography,
            shapes = LifeControlShapes,
            content = content
        )
    }
}
