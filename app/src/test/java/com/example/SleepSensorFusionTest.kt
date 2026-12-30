package com.example

import com.example.data.healthconnect.HealthConnectRepository
import com.example.data.sensors.AdaptiveNoiseFilter
import com.example.data.sensors.MovementAccumulator
import com.example.data.sensors.SleepStageClassifier
import com.example.model.MinuteSensorSample
import com.example.model.SleepStageBlock
import com.example.model.SleepStageType
import com.example.model.SoundKind
import java.time.Instant
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
import kotlin.math.PI
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SleepSensorFusionTest {

  @Test
  fun `adaptive noise filter ignores steady fan noise and detects low-frequency snore burst`() {
    val filter = AdaptiveNoiseFilter(noiseFloor = 0.01f)
    val fanFrame = ShortArray(1600) { i -> (320 * sin(2 * PI * 400.0 * i / 16000.0)).toInt().toShort() }

    // Warm up EMA on steady fan hum
    repeat(30) {
      val steady = filter.processFrame(fanFrame, fanFrame.size, sensitivity = 0.55f)
      if (it > 10) {
        assertFalse("Steady fan hum should not trigger burst", steady.isBurst)
      }
    }

    // Low-frequency snore burst (~180 Hz, high amplitude)
    val snoreFrame =
      ShortArray(1600) { i -> (6000 * sin(2 * PI * 180.0 * i / 16000.0)).toInt().toShort() }
    val snoreResult = filter.processFrame(snoreFrame, snoreFrame.size, sensitivity = 0.55f)
    assertTrue("Snore spike should trigger burst", snoreResult.isBurst)
    assertEquals(SoundKind.SNORE, snoreResult.soundKind)

    // High-frequency rustle burst (~3200 Hz, high ZCR)
    val rustleFrame =
      ShortArray(1600) { i -> (5500 * sin(2 * PI * 3200.0 * i / 16000.0)).toInt().toShort() }
    val rustleResult = filter.processFrame(rustleFrame, rustleFrame.size, sensitivity = 0.55f)
    assertTrue("Rustle spike should trigger burst", rustleResult.isBurst)
    assertEquals(SoundKind.RUSTLE, rustleResult.soundKind)
  }

  @Test
  fun `accelerometer accumulator computes zero delta on constant gravity`() {
    val acc = MovementAccumulator()
    acc.onAccelerationSample(0f, 0f, 9.81f)
    val d1 = acc.onAccelerationSample(0f, 0f, 9.81f)
    assertEquals(0f, d1, 0.001f)

    val d2 = acc.onAccelerationSample(0f, 1.5f, 11.31f)
    assertTrue("Movement delta should be positive", d2 > 1.0f)

    val (avg, peak) = acc.drainMinuteStats()
    assertTrue(avg > 0f && peak >= avg)
  }

  @Test
  fun `sleep stage classifier merges consecutive identical stages`() {
    val t0 = Instant.parse("2026-12-29T23:00:00Z")
    val raw =
      listOf(
        SleepStageBlock(SleepStageType.LIGHT, t0, t0.plusSeconds(60)),
        SleepStageBlock(SleepStageType.LIGHT, t0.plusSeconds(60), t0.plusSeconds(120)),
        SleepStageBlock(SleepStageType.DEEP, t0.plusSeconds(120), t0.plusSeconds(180)),
        SleepStageBlock(SleepStageType.DEEP, t0.plusSeconds(180), t0.plusSeconds(240)),
        SleepStageBlock(SleepStageType.REM, t0.plusSeconds(240), t0.plusSeconds(300)),
      )

    val merged = SleepStageClassifier.mergeConsecutiveStages(raw)
    assertEquals(3, merged.size)
    assertEquals(SleepStageType.LIGHT, merged[0].stage)
    assertEquals(2L, merged[0].durationMinutes)
    assertEquals(SleepStageType.DEEP, merged[1].stage)
    assertEquals(2L, merged[1].durationMinutes)
    assertEquals(SleepStageType.REM, merged[2].stage)
    assertEquals(1L, merged[2].durationMinutes)
  }

  @Test
  fun `sleep stage classifier distinguishes awake deep and rem windows`() {
    val t0 = Instant.parse("2026-12-29T23:00:00Z")
    val awake =
      SleepStageClassifier.classifyMinute(
        MinuteSensorSample(t0, t0.plusSeconds(60), 0.7f, 2.1f, 3, 0, 3, 15)
      )
    val deep =
      SleepStageClassifier.classifyMinute(
        MinuteSensorSample(t0, t0.plusSeconds(60), 0.01f, 0.05f, 1, 1, 0, 25)
      )
    val rem =
      SleepStageClassifier.classifyMinute(
        MinuteSensorSample(t0, t0.plusSeconds(60), 0.015f, 0.06f, 0, 0, 0, 75)
      )

    assertEquals(SleepStageType.AWAKE, awake)
    assertEquals(SleepStageType.DEEP, deep)
    assertEquals(SleepStageType.REM, rem)
  }

  @Test
  fun `bedtime hours and sample 8 hour night span 480 minutes`() {
    val nightTime = Instant.parse("2026-12-29T23:30:00Z")
    assertTrue(
      SleepStageClassifier.isWithinBedtimeHours(nightTime, 20, 6, ZoneOffset.UTC)
    )
    val noonTime = Instant.parse("2026-12-29T12:00:00Z")
    assertFalse(
      SleepStageClassifier.isWithinBedtimeHours(noonTime, 20, 6, ZoneOffset.UTC)
    )

    val sample = HealthConnectRepository.buildRealistic8HourNight(nightTime)
    val totalMinutes = sample.sumOf { it.durationMinutes }
    assertEquals(480L, totalMinutes)
    assertEquals(nightTime.plus(480, ChronoUnit.MINUTES), sample.last().endTime)
  }
}
