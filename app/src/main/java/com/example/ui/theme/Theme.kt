package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val NocDarkColorScheme =
  darkColorScheme(
    primary = CyanTelemetry,
    onPrimary = NocNavyCanvas,
    primaryContainer = CyanContainerDark,
    onPrimaryContainer = CyanTelemetry,
    secondary = EmeraldOnline,
    onSecondary = NocNavyCanvas,
    secondaryContainer = EmeraldContainerDark,
    onSecondaryContainer = EmeraldOnline,
    tertiary = AmberUpload,
    onTertiary = NocNavyCanvas,
    tertiaryContainer = AmberContainerDark,
    onTertiaryContainer = AmberUpload,
    error = CoralAlert,
    onError = SlateTextPrimary,
    errorContainer = CoralContainerDark,
    onErrorContainer = CoralAlert,
    background = NocNavyCanvas,
    onBackground = SlateTextPrimary,
    surface = NocSurface,
    onSurface = SlateTextPrimary,
    surfaceVariant = NocSurfaceElevated,
    onSurfaceVariant = SlateTextSecondary,
    surfaceContainerLowest = NocNavyCanvas,
    surfaceContainerLow = NocSurface,
    surfaceContainer = NocSurfaceElevated,
    surfaceContainerHigh = NocSurfaceVariant,
    outline = NocBorder,
    outlineVariant = NocSurfaceVariant,
  )

private val NocLightColorScheme =
  lightColorScheme(
    primary = CyanLightPrimary,
    onPrimary = LightSurface,
    primaryContainer = CyanLightContainer,
    onPrimaryContainer = CyanLightPrimary,
    secondary = EmeraldLight,
    onSecondary = LightSurface,
    secondaryContainer = EmeraldLightContainer,
    onSecondaryContainer = EmeraldLight,
    tertiary = AmberLight,
    onTertiary = LightSurface,
    error = CoralLight,
    onError = LightSurface,
    background = LightCanvas,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightCanvas,
    surfaceContainer = LightSurfaceVariant,
    outline = LightBorder,
    outlineVariant = LightSurfaceVariant,
  )

val HikRouterShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun HikRouterTheme(
  darkTheme: Boolean = true,
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) NocDarkColorScheme else NocLightColorScheme
  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    shapes = HikRouterShapes,
    content = content,
  )
}
