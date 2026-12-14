package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class BijliExtendedColors(
    val isDark: Boolean,
    val cyan: Color,
    val cyanContainer: Color,
    val green: Color,
    val greenContainer: Color,
    val amber: Color,
    val amberContainer: Color,
    val coral: Color,
    val coralContainer: Color
)

private val DarkExtendedColors = BijliExtendedColors(
    isDark = true,
    cyan = ElectricCyan,
    cyanContainer = ElectricCyanDim,
    green = EnergyGreen,
    greenContainer = EnergyGreenDim,
    amber = AmberSpark,
    amberContainer = AmberDim,
    coral = CoralAlert,
    coralContainer = CoralDim
)

private val LightExtendedColors = BijliExtendedColors(
    isDark = false,
    cyan = LightCyanPrimary,
    cyanContainer = LightCyanContainer,
    green = LightGreenSecondary,
    greenContainer = LightGreenContainer,
    amber = LightAmber,
    amberContainer = LightAmberContainer,
    coral = LightCoral,
    coralContainer = LightCoralContainer
)

val LocalBijliColors = staticCompositionLocalOf { DarkExtendedColors }

private val BijliDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = DeepNavy,
    primaryContainer = ElectricCyanDim,
    onPrimaryContainer = CleanWhite,
    secondary = EnergyGreen,
    onSecondary = DeepNavy,
    secondaryContainer = EnergyGreenDim,
    onSecondaryContainer = CleanWhite,
    tertiary = AmberSpark,
    onTertiary = DeepNavy,
    tertiaryContainer = AmberDim,
    onTertiaryContainer = CleanWhite,
    error = CoralAlert,
    onError = DeepNavy,
    errorContainer = CoralDim,
    onErrorContainer = CleanWhite,
    background = DeepNavy,
    onBackground = CleanWhite,
    surface = SecondaryNavy,
    onSurface = CleanWhite,
    surfaceVariant = ElevatedNavy,
    onSurfaceVariant = MutedGrey,
    outline = BorderNavy,
    outlineVariant = BorderNavy.copy(alpha = 0.55f)
)

private val BijliLightColorScheme = lightColorScheme(
    primary = LightCyanPrimary,
    onPrimary = PureWhite,
    primaryContainer = LightCyanContainer,
    onPrimaryContainer = DeepNavy,
    secondary = LightGreenSecondary,
    onSecondary = PureWhite,
    secondaryContainer = LightGreenContainer,
    onSecondaryContainer = DeepNavy,
    tertiary = LightAmber,
    onTertiary = PureWhite,
    tertiaryContainer = LightAmberContainer,
    onTertiaryContainer = DeepNavy,
    error = LightCoral,
    onError = PureWhite,
    errorContainer = LightCoralContainer,
    onErrorContainer = DeepNavy,
    background = CleanWhite,
    onBackground = DeepNavy,
    surface = PureWhite,
    onSurface = DeepNavy,
    surfaceVariant = LightSurfaceTint,
    onSurfaceVariant = LightMutedGrey,
    outline = LightBorder,
    outlineVariant = LightBorder.copy(alpha = 0.7f)
)

val BijliShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

object BijliTheme {
    val extended: BijliExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalBijliColors.current
}

@Composable
fun BijliHisabTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) BijliDarkColorScheme else BijliLightColorScheme
    val extended = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalBijliColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = BijliTypography,
            shapes = BijliShapes,
            content = content
        )
    }
}
