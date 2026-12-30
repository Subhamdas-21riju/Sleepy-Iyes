package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val NocturneDarkColorScheme =
  darkColorScheme(
    primary = NocturnePrimary,
    onPrimary = NocturneOnPrimary,
    primaryContainer = NocturnePrimaryContainer,
    onPrimaryContainer = NocturneOnPrimaryContainer,
    secondary = NocturneSecondary,
    onSecondary = NocturneOnSecondary,
    secondaryContainer = NocturneSecondaryContainer,
    onSecondaryContainer = NocturneOnSecondaryContainer,
    tertiary = NocturneTertiary,
    onTertiary = NocturneOnTertiary,
    tertiaryContainer = NocturneTertiaryContainer,
    onTertiaryContainer = NocturneOnTertiaryContainer,
    background = NocturneBackground,
    onBackground = NocturneTextPrimary,
    surface = NocturneBackground,
    onSurface = NocturneTextPrimary,
    surfaceVariant = NocturneSurfaceHigh,
    onSurfaceVariant = NocturneTextSecondary,
    surfaceContainerLowest = NocturneSurfaceLowest,
    surfaceContainerLow = NocturneSurfaceLow,
    surfaceContainer = NocturneSurface,
    surfaceContainerHigh = NocturneSurfaceHigh,
    surfaceContainerHighest = NocturneSurfaceHighest,
    outline = NocturneOutline,
    outlineVariant = NocturneOutlineVariant,
    error = NocturneError,
    onError = NocturneOnError,
    errorContainer = NocturneErrorContainer,
    onErrorContainer = NocturneOnErrorContainer,
  )

private val NocturneShapes =
  Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun NocturneTheme(
  dynamicColor: Boolean = true,
  content: @Composable () -> Unit,
) {
  val context = LocalContext.current
  val colorScheme =
    if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      val dynamic = dynamicDarkColorScheme(context)
      // Adopt full Material You dynamic accents & containers while anchoring surfaces to deep night slate
      dynamic.copy(
        background = NocturneBackground,
        surface = NocturneBackground,
        surfaceContainerLowest = NocturneSurfaceLowest,
        surfaceContainerLow = NocturneSurfaceLow,
        surfaceContainer = NocturneSurface,
        surfaceContainerHigh = NocturneSurfaceHigh,
        surfaceContainerHighest = NocturneSurfaceHighest,
      )
    } else {
      NocturneDarkColorScheme
    }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = NocturneTypography,
    shapes = NocturneShapes,
    content = content,
  )
}
