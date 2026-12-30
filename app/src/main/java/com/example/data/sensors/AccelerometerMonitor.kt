package com.example.data.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Pure accelerometer delta accumulator that tracks Euclidean magnitude deltas
 * over 1-minute aggregation windows.
 */
class MovementAccumulator {
  private var lastMagnitude: Float? = null
  private var sumDelta = 0f
  private var peakDelta = 0f
  private var sampleCount = 0
  private var latestDelta = 0f

  fun onAccelerationSample(x: Float, y: Float, z: Float): Float {
    val magnitude = sqrt(x * x + y * y + z * z)
    val prev = lastMagnitude
    lastMagnitude = magnitude
    if (prev == null) return 0f

    val delta = abs(magnitude - prev)
    latestDelta = delta
    sumDelta += delta
    if (delta > peakDelta) {
      peakDelta = delta
    }
    sampleCount++
    return delta
  }

  fun currentDelta(): Float = latestDelta

  fun drainMinuteStats(): Pair<Float, Float> {
    if (sampleCount == 0) return 0f to 0f
    val avg = sumDelta / sampleCount.toFloat()
    val peak = peakDelta
    sumDelta = 0f
    peakDelta = 0f
    sampleCount = 0
    return avg to peak
  }

  fun reset() {
    lastMagnitude = null
    sumDelta = 0f
    peakDelta = 0f
    sampleCount = 0
    latestDelta = 0f
  }
}

class AccelerometerMonitor(context: Context) : SensorEventListener {
  private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
  private val accelerometer: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
  private val accumulator = MovementAccumulator()
  private var isRegistered = false

  fun start(): Boolean {
    if (accelerometer == null) return false
    if (isRegistered) return true
    accumulator.reset()
    isRegistered =
      sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_NORMAL)
    return isRegistered
  }

  fun stop() {
    if (isRegistered) {
      sensorManager.unregisterListener(this)
      isRegistered = false
    }
    accumulator.reset()
  }

  fun currentDelta(): Float = accumulator.currentDelta()

  fun drainMinuteStats(): Pair<Float, Float> = accumulator.drainMinuteStats()

  override fun onSensorChanged(event: SensorEvent) {
    if (event.sensor.type == Sensor.TYPE_ACCELEROMETER && event.values.size >= 3) {
      accumulator.onAccelerationSample(event.values[0], event.values[1], event.values[2])
    }
  }

  override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
