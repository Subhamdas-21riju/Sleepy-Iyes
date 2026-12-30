package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.model.SleepStageType

// Night-friendly deep slate & indigo surfaces
val NocturneBackground = Color(0xFF0F111A)
val NocturneSurface = Color(0xFF1A1D2E)
val NocturneSurfaceElevated = Color(0xFF22263C)
val NocturneSurfaceHighest = Color(0xFF2B304A)
val NocturneOutline = Color(0xFF333956)
val NocturneOutlineSubtle = Color(0xFF252A40)

val NocturneTextPrimary = Color(0xFFF3F5FF)
val NocturneTextSecondary = Color(0xFFA7B0CE)
val NocturneTextMuted = Color(0xFF70799A)

// Calm Material 3 accents
val NocturnePrimary = Color(0xFF7986CB)
val NocturneSecondary = Color(0xFF00BCD4)
val NocturneTertiary = Color(0xFF3F51B5)
val NocturneError = Color(0xFFFF6B6B)
val NocturneSuccess = Color(0xFF4DD0E1)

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
