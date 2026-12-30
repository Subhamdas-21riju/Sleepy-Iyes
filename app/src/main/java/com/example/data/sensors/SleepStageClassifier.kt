package com.example.data.sensors

import com.example.model.MinuteSensorSample
import com.example.model.SleepStageBlock
import com.example.model.SleepStageType
import java.time.Instant
import java.time.ZoneId

/**
 * Fuses 1-minute acoustic + accelerometer windows into sleep stage estimates,
 * merges consecutive identical stages for Health Connect, and manages
 * Auto-Start / Auto-Stop stillness & pickup detection.
 */
object SleepStageClassifier {
  const val AUTO_START_STILLNESS_MINUTES = 10
  const val AUTO_STOP_MOVEMENT_MINUTES = 5
  const val AUTO_STOP_MIN_SLEEP_MINUTES = 30

  fun classifyMinute(sample: MinuteSensorSample): SleepStageType {
    val avgMove = sample.avgMovementDelta
    val peakMove = sample.peakMovementDelta
    val rustles = sample.rustleBurstCount
    val snores = sample.snoreBurstCount

    // High physical movement or sustained tossing/rustling indicates Awake
    if (avgMove >= 0.45f || peakMove >= 1.6f || (avgMove >= 0.22f && rustles >= 4)) {
      return SleepStageType.AWAKE
    }

    // Ultra-stillness with minimal rustling
    if (avgMove <= 0.045f && peakMove <= 0.18f && rustles <= 1) {
      // Ultradian ~90-minute REM window heuristic (approx. minutes 70-95 of each 90m cycle)
      val cycleMinute = sample.elapsedMinutesInSession % 90L
      val isRemWindow = sample.elapsedMinutesInSession >= 55L && cycleMinute in 68L..89L
      return if (isRemWindow && snores <= 2) {
        SleepStageType.REM
      } else {
        SleepStageType.DEEP
      }
    }

    // Micro-twitch / REM bursts after sleep onset
    if (avgMove <= 0.09f && sample.elapsedMinutesInSession >= 45L && snores == 0 && rustles in 1..2) {
      val cycleMinute = sample.elapsedMinutesInSession % 90L
      if (cycleMinute in 60L..89L) {
        return SleepStageType.REM
      }
    }

    return SleepStageType.LIGHT
  }

  /**
   * Merges adjacent [SleepStageBlock] entries with the same [SleepStageType] into single
   * contiguous blocks so Health Connect SleepSessionRecord stages are clean and compact.
   */
  fun mergeConsecutiveStages(blocks: List<SleepStageBlock>): List<SleepStageBlock> {
    if (blocks.isEmpty()) return emptyList()
    val sorted = blocks.sortedBy { it.startTime }
    val merged = mutableListOf<SleepStageBlock>()
    var current = sorted.first()

    for (i in 1 until sorted.size) {
      val next = sorted[i]
      if (next.stage == current.stage && !next.startTime.isBefore(current.endTime)) {
        current = current.copy(endTime = maxOf(current.endTime, next.endTime))
      } else {
        val safeStart =
          if (next.startTime.isBefore(current.endTime)) current.endTime else next.startTime
        merged.add(current)
        current =
          if (safeStart.isBefore(next.endTime)) {
            next.copy(startTime = safeStart)
          } else {
            next.copy(startTime = current.endTime, endTime = current.endTime.plusSeconds(60))
          }
      }
    }
    merged.add(current)
    return merged
  }

  fun isWithinBedtimeHours(
    instant: Instant,
    bedtimeStartHour: Int = 20,
    bedtimeEndHour: Int = 6,
    zoneId: ZoneId = ZoneId.systemDefault(),
  ): Boolean {
    val hour = instant.atZone(zoneId).hour
    return if (bedtimeStartHour > bedtimeEndHour) {
      hour >= bedtimeStartHour || hour < bedtimeEndHour
    } else {
      hour in bedtimeStartHour until bedtimeEndHour
    }
  }

  fun isLowMovementForAutoStart(
    avgMovementDelta: Float,
    peakMovementDelta: Float,
    movementSensitivity: Float,
  ): Boolean {
    // Higher sensitivity = slightly more permissive stillness threshold
    val clamped = movementSensitivity.coerceIn(0f, 1f)
    val avgThreshold = 0.04f + (clamped * 0.06f) // 0.04 .. 0.10 m/s^2 delta
    val peakThreshold = 0.22f + (clamped * 0.25f)
    return avgMovementDelta <= avgThreshold && peakMovementDelta <= peakThreshold
  }

  fun isSustainedPickupMovement(
    avgMovementDelta: Float,
    peakMovementDelta: Float,
  ): Boolean {
    return avgMovementDelta >= 0.35f || peakMovementDelta >= 1.25f
  }
}
