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
data class AtelierExtraColors(
    val coinAccent: Color,
    val coinChipBg: Color,
    val coinChipText: Color,
    val successAccent: Color,
    val successBadgeBg: Color,
    val infoAccent: Color,
    val warningAccent: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val canvasStageBg: Color
)

private val LightExtraColors = AtelierExtraColors(
    coinAccent = MarigoldDark,
    coinChipBg = MarigoldContainer,
    coinChipText = Color(0xFF6B4200),
    successAccent = EmeraldMint,
    successBadgeBg = EmeraldMint,
    infoAccent = SkyCerulean,
    warningAccent = Color(0xFF9A5B13),
    warningContainer = Color(0xFFFFF1DC),
    onWarningContainer = Color(0xFF6E3E06),
    canvasStageBg = Color(0xFFF2EAE1)
)

private val DarkExtraColors = AtelierExtraColors(
    coinAccent = MarigoldDarkTheme,
    coinChipBg = Color(0xFF493514),
    coinChipText = Color(0xFFFFE4A3),
    successAccent = EmeraldMintBright,
    successBadgeBg = EmeraldMint,
    infoAccent = SkyCeruleanBright,
    warningAccent = Color(0xFFFFBE5C),
    warningContainer = Color(0xFF4B3009),
    onWarningContainer = Color(0xFFFFE0AE),
    canvasStageBg = Color(0xFF100D14)
)

val LocalAtelierColors = staticCompositionLocalOf { LightExtraColors }

private val LightAtelierColorScheme = lightColorScheme(
    primary = CoralRose,
    onPrimary = Color.White,
    primaryContainer = CoralRoseContainer,
    onPrimaryContainer = Color(0xFF8E1633),
    secondary = RoyalAmethyst,
    onSecondary = Color.White,
    secondaryContainer = RoyalAmethystLight,
    onSecondaryContainer = RoyalAmethystDark,
    tertiary = MarigoldDark,
    onTertiary = Color.White,
    tertiaryContainer = MarigoldContainer,
    onTertiaryContainer = Color(0xFF5E3A00),
    background = WarmAlabaster,
    onBackground = InkPlum,
    surface = PureCanvas,
    onSurface = InkPlum,
    surfaceVariant = WarmCream,
    onSurfaceVariant = InkMuted,
    surfaceContainerLow = PureCanvas,
    surfaceContainer = WarmCream,
    surfaceContainerHigh = SoftStone,
    surfaceContainerHighest = BorderWarm,
    outline = BorderWarm,
    outlineVariant = SoftStone,
    error = Color(0xFFC62828),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF5F0D0D),
    inverseSurface = InkPlum,
    inverseOnSurface = Color(0xFFF9F3FC)
)

private val DarkAtelierColorScheme = darkColorScheme(
    primary = CoralRoseDarkTheme,
    onPrimary = Color(0xFF2B000B),
    primaryContainer = Color(0xFF6A1D33),
    onPrimaryContainer = CoralRoseLight,
    secondary = RoyalAmethystDarkTheme,
    onSecondary = Color(0xFF1E1159),
    secondaryContainer = Color(0xFF3A2F73),
    onSecondaryContainer = Color(0xFFEBE7FF),
    tertiary = MarigoldDarkTheme,
    onTertiary = Color(0xFF362100),
    tertiaryContainer = Color(0xFF543700),
    onTertiaryContainer = Color(0xFFFFE6B0),
    background = NightAtelierBg,
    onBackground = NightTextPrimary,
    surface = NightAtelierSurface,
    onSurface = NightTextPrimary,
    surfaceVariant = NightAtelierCard,
    onSurfaceVariant = NightTextSecondary,
    surfaceContainerLow = NightAtelierSurface,
    surfaceContainer = NightAtelierCard,
    surfaceContainerHigh = NightAtelierHigh,
    surfaceContainerHighest = NightBorder,
    outline = NightBorder,
    outlineVariant = NightOutlineSubtle,
    error = Color(0xFFFF897D),
    onError = Color(0xFF4F0706),
    errorContainer = Color(0xFF731A17),
    onErrorContainer = Color(0xFFFFDAD6),
    inverseSurface = Color(0xFFF2EAF8),
    inverseOnSurface = NightAtelierSurface
)

val AtelierShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun PintaNumTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkAtelierColorScheme else LightAtelierColorScheme
    val extraColors = if (darkTheme) DarkExtraColors else LightExtraColors

    CompositionLocalProvider(LocalAtelierColors provides extraColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = AtelierShapes,
            content = content
        )
    }
}

