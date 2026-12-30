package com.example.service

import com.example.data.healthconnect.HealthConnectRepository
import com.example.data.sensors.SleepStageClassifier
import com.example.data.settings.SettingsRepository
import com.example.model.LiveTelemetry
import com.example.model.MinuteSensorSample
import com.example.model.SleepStageBlock
import com.example.model.SleepStageType
import com.example.model.SoundKind
import com.example.model.TrackingMode
import com.example.model.TrackingState
import com.example.model.UserSettings
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Shared coordinator bridging [SleepTrackingService] and ViewModels.
 * Manages session state, 1-minute stage windows, Auto-Start/Auto-Stop progression,
 * and automatic Health Connect synchronization upon session completion.
 */
class SleepTrackingCoordinator(
  private val healthConnectRepository: HealthConnectRepository,
  private val settingsRepository: SettingsRepository,
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  private val _telemetry = MutableStateFlow(LiveTelemetry())
  val telemetry: StateFlow<LiveTelemetry> = _telemetry.asStateFlow()

  private val _sessionsUpdatedEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
  val sessionsUpdatedEvents: SharedFlow<Unit> = _sessionsUpdatedEvents.asSharedFlow()

  @Volatile
  var latestSettings: UserSettings = UserSettings()
    private set

  private val recordedBlocks = mutableListOf<SleepStageBlock>()
  private var sessionStartTime: Instant? = null
  private var stillnessMinutes = 0
  private var stillnessWindowStart: Instant? = null
  private var sustainedMovementMinutes = 0
  private var totalSoundBursts = 0
  private var totalSnoreBursts = 0

  init {
    scope.launch {
      settingsRepository.settingsFlow.collect { settings ->
        latestSettings = settings
        _telemetry.update { it.copy(trackingMode = settings.trackingMode) }
      }
    }
  }

  fun onServiceStarted(mode: TrackingMode) {
    synchronized(this) {
      recordedBlocks.clear()
      stillnessMinutes = 0
      stillnessWindowStart = null
      sustainedMovementMinutes = 0
      totalSoundBursts = 0
      totalSnoreBursts = 0

      if (mode == TrackingMode.MANUAL) {
        val now = Instant.now()
        sessionStartTime = now
        _telemetry.update {
          LiveTelemetry(
            trackingState = TrackingState.TRACKING,
            trackingMode = mode,
            sessionStartTime = now,
            elapsedSeconds = 0L,
            currentEstimatedStage = SleepStageType.AWAKE,
          )
        }
      } else {
        sessionStartTime = null
        _telemetry.update {
          LiveTelemetry(
            trackingState = TrackingState.MONITORING_FOR_SLEEP,
            trackingMode = mode,
            sessionStartTime = null,
            elapsedSeconds = 0L,
          )
        }
      }
    }
  }

  fun onLiveAcousticAndMotionTick(
    noiseFloorNormalized: Float,
    currentAudioNormalized: Float,
    noiseFloorDbfs: Float,
    currentAudioDbfs: Float,
    isBurst: Boolean,
    soundKind: SoundKind,
    movementDelta: Float,
    hasAudioError: Boolean,
  ) {
    _telemetry.update { current ->
      val elapsedSec =
        if (current.trackingState == TrackingState.TRACKING && current.sessionStartTime != null) {
          Duration.between(current.sessionStartTime, Instant.now()).seconds.coerceAtLeast(0L)
        } else {
          0L
        }
      current.copy(
        elapsedSeconds = elapsedSec,
        noiseFloorNormalized = noiseFloorNormalized,
        currentAudioNormalized = currentAudioNormalized,
        noiseFloorDbfs = noiseFloorDbfs,
        currentAudioDbfs = currentAudioDbfs,
        isBurstDetected = isBurst,
        lastSoundKind = soundKind,
        movementMagnitudeDelta = movementDelta,
        hasAudioError = hasAudioError,
      )
    }
  }

  /**
   * Processes one completed 1-minute sensor fusion window.
   * @return `true` if Auto-Stop triggered and the service should stop & sync.
   */
  fun onMinuteWindowCompleted(
    windowStart: Instant,
    windowEnd: Instant,
    avgMovementDelta: Float,
    peakMovementDelta: Float,
    burstCount: Int,
    snoreBurstCount: Int,
    rustleBurstCount: Int,
  ): Boolean {
    synchronized(this) {
      val state = _telemetry.value.trackingState
      val settings = latestSettings

      if (state == TrackingState.MONITORING_FOR_SLEEP) {
        val inBedtime =
          SleepStageClassifier.isWithinBedtimeHours(
            windowEnd,
            settings.bedtimeStartHour,
            settings.bedtimeEndHour,
          )
        val isStill =
          SleepStageClassifier.isLowMovementForAutoStart(
            avgMovementDelta = avgMovementDelta,
            peakMovementDelta = peakMovementDelta,
            movementSensitivity = settings.movementAutoStartSensitivity,
          )

        if (inBedtime && isStill) {
          if (stillnessMinutes == 0) {
            stillnessWindowStart = windowStart
          }
          stillnessMinutes++

          if (stillnessMinutes >= SleepStageClassifier.AUTO_START_STILLNESS_MINUTES) {
            val onsetStart = stillnessWindowStart ?: windowStart
            sessionStartTime = onsetStart
            // Backfill the 10-minute stillness onset as Light sleep
            recordedBlocks.add(
              SleepStageBlock(
                stage = SleepStageType.LIGHT,
                startTime = onsetStart,
                endTime = windowEnd,
              )
            )
            _telemetry.update {
              it.copy(
                trackingState = TrackingState.TRACKING,
                sessionStartTime = onsetStart,
                stillnessMinutesProgress = SleepStageClassifier.AUTO_START_STILLNESS_MINUTES,
                currentEstimatedStage = SleepStageType.LIGHT,
                liveBlocks = SleepStageClassifier.mergeConsecutiveStages(recordedBlocks),
              )
            }
          } else {
            _telemetry.update { it.copy(stillnessMinutesProgress = stillnessMinutes) }
          }
        } else {
          stillnessMinutes = 0
          stillnessWindowStart = null
          _telemetry.update { it.copy(stillnessMinutesProgress = 0) }
        }
        return false
      }

      if (state == TrackingState.TRACKING) {
        val start = sessionStartTime ?: windowStart
        val elapsedMinutes = Duration.between(start, windowEnd).toMinutes().coerceAtLeast(1L)
        totalSoundBursts += burstCount
        totalSnoreBursts += snoreBurstCount

        val sample =
          MinuteSensorSample(
            startTime = windowStart,
            endTime = windowEnd,
            avgMovementDelta = avgMovementDelta,
            peakMovementDelta = peakMovementDelta,
            soundBurstCount = burstCount,
            snoreBurstCount = snoreBurstCount,
            rustleBurstCount = rustleBurstCount,
            elapsedMinutesInSession = elapsedMinutes,
          )
        val stage = SleepStageClassifier.classifyMinute(sample)
        recordedBlocks.add(SleepStageBlock(stage = stage, startTime = windowStart, endTime = windowEnd))
        val merged = SleepStageClassifier.mergeConsecutiveStages(recordedBlocks)

        var shouldAutoStop = false
        if (
          settings.trackingMode == TrackingMode.AUTO &&
            elapsedMinutes >= SleepStageClassifier.AUTO_STOP_MIN_SLEEP_MINUTES
        ) {
          if (SleepStageClassifier.isSustainedPickupMovement(avgMovementDelta, peakMovementDelta)) {
            sustainedMovementMinutes++
            if (sustainedMovementMinutes >= SleepStageClassifier.AUTO_STOP_MOVEMENT_MINUTES) {
              shouldAutoStop = true
            }
          } else {
            sustainedMovementMinutes = 0
          }
        } else {
          sustainedMovementMinutes = 0
        }

        _telemetry.update {
          it.copy(
            burstCount = totalSoundBursts,
            snoreBurstCount = totalSnoreBursts,
            currentEstimatedStage = stage,
            sustainedMovementMinutesProgress = sustainedMovementMinutes,
            liveBlocks = merged,
          )
        }
        return shouldAutoStop
      }

      return false
    }
  }

  suspend fun finishAndSyncSession(autoStopped: Boolean) {
    val snapshotStart: Instant?
    val snapshotBlocks: List<SleepStageBlock>
    val mode: TrackingMode
    val snores: Int
    val stateBeforeFinish: TrackingState

    synchronized(this) {
      stateBeforeFinish = _telemetry.value.trackingState
      snapshotStart = sessionStartTime
      snapshotBlocks = SleepStageClassifier.mergeConsecutiveStages(recordedBlocks)
      mode = latestSettings.trackingMode
      snores = totalSnoreBursts
    }

    if (stateBeforeFinish != TrackingState.TRACKING || snapshotStart == null) {
      resetToIdle("Monitoring stopped")
      return
    }

    val endTime = Instant.now()
    val durationMinutes = Duration.between(snapshotStart, endTime).toMinutes()

    // Ensure at least a 1-minute stage block if stopped shortly after manual start
    val finalStages =
      if (snapshotBlocks.isEmpty()) {
        val safeEnd = if (endTime.isAfter(snapshotStart)) endTime else snapshotStart.plusSeconds(60)
        listOf(SleepStageBlock(SleepStageType.LIGHT, snapshotStart, safeEnd))
      } else {
        snapshotBlocks
      }

    if (durationMinutes < 1 && !autoStopped) {
      // Allow immediate manual test sessions by padding to 1 minute for Health Connect validity
    }

    _telemetry.update { it.copy(trackingState = TrackingState.SYNCING) }

    val safeEnd = if (endTime.isAfter(snapshotStart)) endTime else snapshotStart.plusSeconds(60)
    val notes =
      "Tracked via Nocturne (${if (mode == TrackingMode.AUTO) "Auto" else "Manual"}) • $snores low-freq acoustic bursts"

    val syncResult =
      healthConnectRepository.writeSleepSession(
        startTime = snapshotStart,
        endTime = safeEnd,
        rawStages = finalStages,
        title = if (autoStopped) "Overnight Sleep (Auto)" else "Nocturne Sleep",
        notes = notes,
        isAutoMode = mode == TrackingMode.AUTO,
      )

    val message =
      syncResult.fold(
        onSuccess = {
          _sessionsUpdatedEvents.tryEmit(Unit)
          "Synced sleep session to Health Connect"
        },
        onFailure = { err ->
          "Saved locally; Health Connect sync skipped: ${err.message ?: "check permissions"}"
        },
      )

    resetToIdle(message)
  }

  private fun resetToIdle(syncMessage: String?) {
    synchronized(this) {
      recordedBlocks.clear()
      sessionStartTime = null
      stillnessMinutes = 0
      stillnessWindowStart = null
      sustainedMovementMinutes = 0
      totalSoundBursts = 0
      totalSnoreBursts = 0
    }
    _telemetry.update {
      LiveTelemetry(
        trackingState = TrackingState.IDLE,
        trackingMode = latestSettings.trackingMode,
        lastSyncMessage = syncMessage,
      )
    }
  }

  fun clearSyncMessage() {
    _telemetry.update { it.copy(lastSyncMessage = null) }
  }
}
