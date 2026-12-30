package com.example.model

import androidx.health.connect.client.records.SleepSessionRecord
import java.time.Duration
import java.time.Instant

enum class SleepStageType(
  val label: String,
  val healthConnectStage: Int,
  val levelIndex: Int,
) {
  AWAKE("Awake", SleepSessionRecord.STAGE_TYPE_AWAKE, 3),
  REM("REM", SleepSessionRecord.STAGE_TYPE_REM, 2),
  LIGHT("Light", SleepSessionRecord.STAGE_TYPE_LIGHT, 1),
  DEEP("Deep", SleepSessionRecord.STAGE_TYPE_DEEP, 0);

  companion object {
    fun fromHealthConnectStage(stage: Int): SleepStageType {
      return when (stage) {
        SleepSessionRecord.STAGE_TYPE_AWAKE,
        SleepSessionRecord.STAGE_TYPE_AWAKE_IN_BED,
        SleepSessionRecord.STAGE_TYPE_OUT_OF_BED -> AWAKE
        SleepSessionRecord.STAGE_TYPE_REM -> REM
        SleepSessionRecord.STAGE_TYPE_DEEP -> DEEP
        SleepSessionRecord.STAGE_TYPE_LIGHT,
        SleepSessionRecord.STAGE_TYPE_SLEEPING -> LIGHT
        else -> LIGHT
      }
    }
  }
}

data class SleepStageBlock(
  val stage: SleepStageType,
  val startTime: Instant,
  val endTime: Instant,
) {
  val durationMinutes: Long
    get() = Duration.between(startTime, endTime).toMinutes().coerceAtLeast(0L)
}

data class SleepSessionSummary(
  val id: String,
  val title: String,
  val startTime: Instant,
  val endTime: Instant,
  val stages: List<SleepStageBlock>,
  val sourceAppPackage: String,
  val notes: String? = null,
) {
  val totalWindowMinutes: Long
    get() = Duration.between(startTime, endTime).toMinutes().coerceAtLeast(1L)

  val awakeMinutes: Long
    get() = stages.filter { it.stage == SleepStageType.AWAKE }.sumOf { it.durationMinutes }

  val lightMinutes: Long
    get() = stages.filter { it.stage == SleepStageType.LIGHT }.sumOf { it.durationMinutes }

  val deepMinutes: Long
    get() = stages.filter { it.stage == SleepStageType.DEEP }.sumOf { it.durationMinutes }

  val remMinutes: Long
    get() = stages.filter { it.stage == SleepStageType.REM }.sumOf { it.durationMinutes }

  val totalAsleepMinutes: Long
    get() =
      if (stages.isEmpty()) {
        totalWindowMinutes
      } else {
        (lightMinutes + deepMinutes + remMinutes).coerceAtLeast(0L)
      }

  val sleepEfficiencyPercent: Int
    get() {
      val totalStageMinutes = stages.sumOf { it.durationMinutes }
      if (totalStageMinutes <= 0L) return 100
      return ((totalAsleepMinutes.toFloat() / totalStageMinutes.toFloat()) * 100f)
        .toInt()
        .coerceIn(0, 100)
    }
}

enum class TrackingMode {
  AUTO,
  MANUAL,
}

enum class TrackingState(val label: String) {
  IDLE("Ready to Sleep"),
  MONITORING_FOR_SLEEP("Monitoring for Sleep"),
  TRACKING("Tracking Sleep"),
  SYNCING("Syncing to Health Connect"),
}

enum class SoundKind(val label: String) {
  QUIET("Quiet"),
  SNORE("Low-Freq Snore"),
  RUSTLE("Movement Rustle"),
}

data class MinuteSensorSample(
  val startTime: Instant,
  val endTime: Instant,
  val avgMovementDelta: Float,
  val peakMovementDelta: Float,
  val soundBurstCount: Int,
  val snoreBurstCount: Int,
  val rustleBurstCount: Int,
  val elapsedMinutesInSession: Long,
)

data class LiveTelemetry(
  val trackingState: TrackingState = TrackingState.IDLE,
  val trackingMode: TrackingMode = TrackingMode.MANUAL,
  val sessionStartTime: Instant? = null,
  val elapsedSeconds: Long = 0L,
  val noiseFloorNormalized: Float = 0.08f,
  val currentAudioNormalized: Float = 0.08f,
  val noiseFloorDbfs: Float = -55f,
  val currentAudioDbfs: Float = -55f,
  val isBurstDetected: Boolean = false,
  val lastSoundKind: SoundKind = SoundKind.QUIET,
  val burstCount: Int = 0,
  val snoreBurstCount: Int = 0,
  val movementMagnitudeDelta: Float = 0f,
  val currentEstimatedStage: SleepStageType? = null,
  val stillnessMinutesProgress: Int = 0,
  val sustainedMovementMinutesProgress: Int = 0,
  val liveBlocks: List<SleepStageBlock> = emptyList(),
  val lastSyncMessage: String? = null,
  val hasAudioError: Boolean = false,
)

data class UserSettings(
  val trackingMode: TrackingMode = TrackingMode.MANUAL,
  val noiseBurstSensitivity: Float = 0.55f, // 0f (low sensitivity / high threshold) .. 1f (high sensitivity / low threshold)
  val movementAutoStartSensitivity: Float = 0.55f, // 0f..1f
  val bedtimeStartHour: Int = 20, // 8:00 PM
  val bedtimeEndHour: Int = 6, // 6:00 AM
)
