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
data class VeilSemanticColors(
  val protectedAccent: Color,
  val protectedContainer: Color,
  val onProtectedContainer: Color,
  val connectingAccent: Color,
  val connectingContainer: Color,
  val onConnectingContainer: Color,
  val idleAccent: Color,
  val idleContainer: Color,
  val onIdleContainer: Color,
  val cardBorder: Color,
)

private val DarkVeilSemanticColors =
  VeilSemanticColors(
    protectedAccent = EmeraldPrimary,
    protectedContainer = EmeraldContainer,
    onProtectedContainer = OnEmeraldContainer,
    connectingAccent = AmberConnecting,
    connectingContainer = AmberContainer,
    onConnectingContainer = OnAmberContainer,
    idleAccent = CyanAccent,
    idleContainer = CyanContainer,
    onIdleContainer = OnCyanContainer,
    cardBorder = ObsidianBorder,
  )

private val LightVeilSemanticColors =
  VeilSemanticColors(
    protectedAccent = EmeraldDeep,
    protectedContainer = EmeraldLightContainer,
    onProtectedContainer = OnEmeraldLightContainer,
    connectingAccent = AmberConnecting,
    connectingContainer = Color(0xFFFEF3C7),
    onConnectingContainer = Color(0xFF78350F),
    idleAccent = CobaltDeep,
    idleContainer = CobaltLightContainer,
    onIdleContainer = OnCobaltLightContainer,
    cardBorder = ArcticBorder,
  )

val LocalVeilColors = staticCompositionLocalOf { DarkVeilSemanticColors }

private val DarkColorScheme =
  darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = ObsidianBg,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = OnEmeraldContainer,
    secondary = CyanAccent,
    onSecondary = ObsidianBg,
    secondaryContainer = CyanContainer,
    onSecondaryContainer = OnCyanContainer,
    tertiary = AmberConnecting,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = IceWhite,
    surface = ObsidianSurface,
    onSurface = IceWhite,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = SteelMuted,
    outline = ObsidianBorder,
    error = RoseError,
    onError = IceWhite,
    errorContainer = RoseContainer,
    onErrorContainer = OnRoseContainer,
  )

private val LightColorScheme =
  lightColorScheme(
    primary = EmeraldDeep,
    onPrimary = Color.White,
    primaryContainer = EmeraldLightContainer,
    onPrimaryContainer = OnEmeraldLightContainer,
    secondary = CobaltDeep,
    onSecondary = Color.White,
    secondaryContainer = CobaltLightContainer,
    onSecondaryContainer = OnCobaltLightContainer,
    tertiary = AmberConnecting,
    onTertiary = Color.White,
    background = ArcticBg,
    onBackground = InkPrimary,
    surface = ArcticSurface,
    onSurface = InkPrimary,
    surfaceVariant = ArcticSurfaceVariant,
    onSurfaceVariant = InkMuted,
    outline = ArcticBorder,
    error = RoseError,
    onError = Color.White,
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF881337),
  )

val VeilShapes =
  Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
  )

@Composable
fun VeilVpnTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  val semanticColors = if (darkTheme) DarkVeilSemanticColors else LightVeilSemanticColors

  CompositionLocalProvider(LocalVeilColors provides semanticColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = VeilTypography,
      shapes = VeilShapes,
      content = content,
    )
  }
}
