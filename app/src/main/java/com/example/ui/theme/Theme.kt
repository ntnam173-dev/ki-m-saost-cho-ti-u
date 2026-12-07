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

private val LightColorScheme =
  lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = OnEmeraldContainer,
    secondary = TerracottaSecondary,
    onSecondary = Color.White,
    secondaryContainer = TerracottaContainer,
    onSecondaryContainer = OnTerracottaContainer,
    tertiary = AmberTertiary,
    onTertiary = Color.White,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = OnAmberContainer,
    background = WarmIvoryBackground,
    onBackground = DeepForestInk,
    surface = CrispWhiteSurface,
    onSurface = DeepForestInk,
    surfaceVariant = WarmSandSurfaceVariant,
    onSurfaceVariant = MutedSageText,
    outline = SubtleBorderLight,
    outlineVariant = SubtleBorderLight,
    error = ExpenseCoral,
    onError = Color.White,
  )

private val DarkColorScheme =
  darkColorScheme(
    primary = EmeraldLight,
    onPrimary = EmeraldDeep,
    primaryContainer = Color(0xFF15452F),
    onPrimaryContainer = EmeraldContainer,
    secondary = Color(0xFFF09878),
    onSecondary = Color(0xFF471605),
    secondaryContainer = Color(0xFF5A2614),
    onSecondaryContainer = TerracottaContainer,
    tertiary = Color(0xFFF4B942),
    onTertiary = Color(0xFF3E2900),
    tertiaryContainer = Color(0xFF563B00),
    onTertiaryContainer = AmberContainer,
    background = DarkForestBackground,
    onBackground = DarkOnSurface,
    surface = DarkMossSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkMossVariant,
    onSurfaceVariant = DarkMutedText,
    outline = DarkSubtleBorder,
    outlineVariant = DarkSubtleBorder,
    error = Color(0xFFFF897D),
    onError = Color(0xFF5B120C),
  )

private val AppShapes =
  Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun QuyGiaDinhTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  MaterialTheme(
    colorScheme = colorScheme,
    typography = AppTypography,
    shapes = AppShapes,
    content = content,
  )
}
