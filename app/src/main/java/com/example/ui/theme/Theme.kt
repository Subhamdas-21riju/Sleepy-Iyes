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
    primary = NocturneSecondary,
    onPrimary = NocturneBackground,
    primaryContainer = NocturneTertiary,
    onPrimaryContainer = NocturneTextPrimary,
    secondary = NocturnePrimary,
    onSecondary = NocturneBackground,
    secondaryContainer = NocturneSurfaceElevated,
    onSecondaryContainer = NocturneTextPrimary,
    tertiary = StageAwakeColor,
    onTertiary = NocturneBackground,
    background = NocturneBackground,
    onBackground = NocturneTextPrimary,
    surface = NocturneSurface,
    onSurface = NocturneTextPrimary,
    surfaceVariant = NocturneSurfaceElevated,
    onSurfaceVariant = NocturneTextSecondary,
    surfaceContainerLowest = NocturneBackground,
    surfaceContainerLow = NocturneBackground,
    surfaceContainer = NocturneSurface,
    surfaceContainerHigh = NocturneSurfaceElevated,
    surfaceContainerHighest = NocturneSurfaceHighest,
    outline = NocturneOutline,
    outlineVariant = NocturneOutlineSubtle,
    error = NocturneError,
    onError = NocturneBackground,
  )

private val NocturneShapes =
  Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp),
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
      // Preserve signature night-friendly deep slate/indigo surfaces while adopting Material You accents
      dynamic.copy(
        background = NocturneBackground,
        onBackground = NocturneTextPrimary,
        surface = NocturneSurface,
        onSurface = NocturneTextPrimary,
        surfaceVariant = NocturneSurfaceElevated,
        onSurfaceVariant = NocturneTextSecondary,
        surfaceContainerLowest = NocturneBackground,
        surfaceContainerLow = NocturneBackground,
        surfaceContainer = NocturneSurface,
        surfaceContainerHigh = NocturneSurfaceElevated,
        surfaceContainerHighest = NocturneSurfaceHighest,
        outline = NocturneOutline,
        outlineVariant = NocturneOutlineSubtle,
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
