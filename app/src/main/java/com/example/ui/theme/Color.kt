package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.model.SleepStageType

// Night-friendly deep slate & indigo fallback palette (Material 3 tonal surface ladder)
val NocturneBackground = Color(0xFF0F111A)
val NocturneSurfaceLowest = Color(0xFF0B0D14)
val NocturneSurfaceLow = Color(0xFF141724)
val NocturneSurface = Color(0xFF1A1D2E)
val NocturneSurfaceHigh = Color(0xFF23273D)
val NocturneSurfaceHighest = Color(0xFF2C314B)

val NocturneOutline = Color(0xFF434968)
val NocturneOutlineVariant = Color(0xFF2C314A)

val NocturnePrimary = Color(0xFF9FA8DA)
val NocturneOnPrimary = Color(0xFF131B4A)
val NocturnePrimaryContainer = Color(0xFF2C387E)
val NocturneOnPrimaryContainer = Color(0xFFE0E4FF)

val NocturneSecondary = Color(0xFF80DEEA)
val NocturneOnSecondary = Color(0xFF00363D)
val NocturneSecondaryContainer = Color(0xFF004F58)
val NocturneOnSecondaryContainer = Color(0xFFB2EBF2)

val NocturneTertiary = Color(0xFFFFB74D)
val NocturneOnTertiary = Color(0xFF452700)
val NocturneTertiaryContainer = Color(0xFF633B00)
val NocturneOnTertiaryContainer = Color(0xFFFFDDB3)

val NocturneTextPrimary = Color(0xFFECEEFE)
val NocturneTextSecondary = Color(0xFFC0C6E0)

val NocturneError = Color(0xFFFFB4AB)
val NocturneOnError = Color(0xFF690005)
val NocturneErrorContainer = Color(0xFF93000A)
val NocturneOnErrorContainer = Color(0xFFFFDAD6)

// Sleep stage semantic palette
val StageDeepColor = Color(0xFF3F51B5) // Indigo
val StageLightColor = Color(0xFF2196F3) // Blue
val StageRemColor = Color(0xFF00BCD4) // Cyan
val StageAwakeColor = Color(0xFFFF9800) // Warm Amber

fun SleepStageType.stageColor(): Color {
  return when (this) {
    SleepStageType.DEEP -> StageDeepColor
    SleepStageType.LIGHT -> StageLightColor
    SleepStageType.REM -> StageRemColor
    SleepStageType.AWAKE -> StageAwakeColor
  }
}
