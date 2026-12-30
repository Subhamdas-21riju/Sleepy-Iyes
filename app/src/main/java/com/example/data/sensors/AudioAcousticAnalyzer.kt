package com.example.data.sensors

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import com.example.model.SoundKind
import kotlin.math.log10
import kotlin.math.sqrt

data class AudioFrameAnalysis(
  val rmsNormalized: Float,
  val dbfs: Float,
  val noiseFloorNormalized: Float,
  val noiseFloorDbfs: Float,
  val zeroCrossingRate: Float,
  val isBurst: Boolean,
  val soundKind: SoundKind,
)

/**
 * Real-time adaptive noise-floor filter using an Exponential Moving Average (EMA)
 * and Zero-Crossing Rate (ZCR) heuristic to isolate sleep sound bursts from constant
 * background noise (fans, AC, white noise machines). No audio is ever persisted.
 */
class AdaptiveNoiseFilter(
  private var noiseFloor: Float = 0.015f,
) {
  private var smoothedAudio: Float = noiseFloor

  /**
   * @param samples Raw 16-bit PCM samples at 16kHz.
   * @param sensitivity User setting 0f..1f (higher = more sensitive to quieter bursts).
   */
  fun processFrame(samples: ShortArray, length: Int, sensitivity: Float): AudioFrameAnalysis {
    if (length <= 0) {
      return AudioFrameAnalysis(
        rmsNormalized = 0f,
        dbfs = -90f,
        noiseFloorNormalized = toUiNormalized(noiseFloor),
        noiseFloorDbfs = amplitudeToDbfs(noiseFloor),
        zeroCrossingRate = 0f,
        isBurst = false,
        soundKind = SoundKind.QUIET,
      )
    }

    var sumSquares = 0.0
    var zeroCrossings = 0
    var prevSign = samples[0] >= 0

    for (i in 0 until length) {
      val normalized = samples[i] / 32768.0
      sumSquares += normalized * normalized
      if (i > 0) {
        val sign = samples[i] >= 0
        if (sign != prevSign) {
          zeroCrossings++
          prevSign = sign
        }
      }
    }

    val rms = sqrt(sumSquares / length).toFloat().coerceIn(0.0001f, 1f)
    val zcr = zeroCrossings.toFloat() / (length - 1).coerceAtLeast(1)

    // Smooth live meter slightly for readable UI while keeping transient responsiveness
    smoothedAudio = 0.45f * rms + 0.55f * smoothedAudio

    // Sensitivity maps 0f..1f -> burst multiplier 4.2x..1.6x above adaptive noise floor
    val clampedSens = sensitivity.coerceIn(0f, 1f)
    val burstMultiplier = 4.2f - (clampedSens * 2.6f)
    val minAbsoluteThreshold = 0.018f - (clampedSens * 0.010f)

    val isBurst = rms > (noiseFloor * burstMultiplier) && rms > minAbsoluteThreshold

    // Adaptive EMA: adapt quickly during steady background noise, very slowly during bursts
    // so sudden snores or rustles don't immediately raise the ambient floor.
    val alpha = if (isBurst) 0.003f else 0.035f
    noiseFloor = (alpha * rms + (1f - alpha) * noiseFloor).coerceIn(0.002f, 0.45f)

    val soundKind =
      if (!isBurst) {
        SoundKind.QUIET
      } else if (zcr < 0.085f) {
        // Low-frequency dominant energy (< ~680 Hz at 16kHz) -> snore / vocalization heuristic
        SoundKind.SNORE
      } else {
        // Broadband higher-frequency transient -> sheet rustling / tossing heuristic
        SoundKind.RUSTLE
      }

    return AudioFrameAnalysis(
      rmsNormalized = toUiNormalized(smoothedAudio),
      dbfs = amplitudeToDbfs(smoothedAudio),
      noiseFloorNormalized = toUiNormalized(noiseFloor),
      noiseFloorDbfs = amplitudeToDbfs(noiseFloor),
      zeroCrossingRate = zcr,
      isBurst = isBurst,
      soundKind = soundKind,
    )
  }

  private fun amplitudeToDbfs(amp: Float): Float {
    return (20f * log10(amp.coerceAtLeast(0.00003f))).coerceIn(-90f, 0f)
  }

  private fun toUiNormalized(amp: Float): Float {
    // Map -75 dBFS..0 dBFS onto 0f..1f perceptual scale
    val db = amplitudeToDbfs(amp)
    return ((db + 75f) / 75f).coerceIn(0f, 1f)
  }
}

/**
 * Streams 16kHz mono PCM directly from the microphone into [AdaptiveNoiseFilter].
 * Buffers are immediately overwritten and discarded; no audio files are written.
 */
class AudioAcousticRecorder {
  companion object {
    const val SAMPLE_RATE_HZ = 16_000
    const val FRAME_SIZE_SAMPLES = 1600 // 100ms frames
  }

  private var audioRecord: AudioRecord? = null
  private val filter = AdaptiveNoiseFilter()

  @SuppressLint("MissingPermission")
  fun start(): Boolean {
    stop()
    val minBufferBytes =
      AudioRecord.getMinBufferSize(
        SAMPLE_RATE_HZ,
        AudioFormat.CHANNEL_IN_MONO,
        AudioFormat.ENCODING_PCM_16BIT,
      )
    if (minBufferBytes <= 0) return false

    val bufferSize = maxOf(minBufferBytes, FRAME_SIZE_SAMPLES * 2 * 2)
    val record =
      try {
        AudioRecord(
          MediaRecorder.AudioSource.MIC,
          SAMPLE_RATE_HZ,
          AudioFormat.CHANNEL_IN_MONO,
          AudioFormat.ENCODING_PCM_16BIT,
          bufferSize,
        )
      } catch (_: SecurityException) {
        return false
      } catch (_: IllegalArgumentException) {
        return false
      }

    if (record.state != AudioRecord.STATE_INITIALIZED) {
      record.release()
      return false
    }

    return try {
      record.startRecording()
      audioRecord = record
      true
    } catch (_: IllegalStateException) {
      record.release()
      false
    }
  }

  fun readAndAnalyze(sensitivity: Float): AudioFrameAnalysis? {
    val record = audioRecord ?: return null
    val buffer = ShortArray(FRAME_SIZE_SAMPLES)
    val readCount = record.read(buffer, 0, buffer.size)
    if (readCount <= 0) return null
    return filter.processFrame(buffer, readCount, sensitivity)
  }

  fun stop() {
    val record = audioRecord ?: return
    audioRecord = null
    try {
      if (record.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
        record.stop()
      }
    } catch (_: IllegalStateException) {
      // Safe cleanup
    } finally {
      record.release()
    }
  }
}
