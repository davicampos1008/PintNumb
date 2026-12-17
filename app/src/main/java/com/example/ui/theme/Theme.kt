package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightAtelierColorScheme = lightColorScheme(
    primary = CoralRose,
    onPrimary = Color.White,
    primaryContainer = CoralRoseContainer,
    onPrimaryContainer = CoralRoseDark,
    secondary = RoyalAmethyst,
    onSecondary = Color.White,
    secondaryContainer = RoyalAmethystLight,
    onSecondaryContainer = RoyalAmethystDark,
    tertiary = MarigoldGold,
    onTertiary = InkPlum,
    tertiaryContainer = MarigoldContainer,
    onTertiaryContainer = MarigoldDark,
    background = WarmAlabaster,
    onBackground = InkPlum,
    surface = PureCanvas,
    onSurface = InkPlum,
    surfaceVariant = WarmCream,
    onSurfaceVariant = InkMuted,
    surfaceContainerLow = PureCanvas,
    surfaceContainer = WarmCream,
    surfaceContainerHigh = SoftStone,
    outline = BorderWarm,
    outlineVariant = SoftStone
)

private val DarkAtelierColorScheme = darkColorScheme(
    primary = CoralRoseDarkTheme,
    onPrimary = Color(0xFF3E0013),
    primaryContainer = Color(0xFF5D182C),
    onPrimaryContainer = CoralRoseLight,
    secondary = RoyalAmethystDarkTheme,
    onSecondary = Color(0xFF1F1054),
    secondaryContainer = Color(0xFF3A2D74),
    onSecondaryContainer = RoyalAmethystLight,
    tertiary = MarigoldDarkTheme,
    onTertiary = Color(0xFF3E2600),
    tertiaryContainer = Color(0xFF5B3B00),
    onTertiaryContainer = MarigoldContainer,
    background = NightAtelierBg,
    onBackground = NightTextPrimary,
    surface = NightAtelierSurface,
    onSurface = NightTextPrimary,
    surfaceVariant = NightAtelierCard,
    onSurfaceVariant = NightTextSecondary,
    surfaceContainerLow = NightAtelierSurface,
    surfaceContainer = NightAtelierCard,
    surfaceContainerHigh = Color(0xFF342B42),
    outline = NightBorder,
    outlineVariant = Color(0xFF332A40)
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

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AtelierShapes,
        content = content
    )
}
