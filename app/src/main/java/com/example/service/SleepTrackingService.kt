package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.MainActivity
import com.example.NocturneApplication
import com.example.R
import com.example.data.sensors.AccelerometerMonitor
import com.example.data.sensors.AudioAcousticRecorder
import com.example.model.SoundKind
import com.example.model.TrackingMode
import com.example.model.TrackingState
import java.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class SleepTrackingService : Service() {
  companion object {
    const val ACTION_START = "com.example.action.START_SLEEP_TRACKING"
    const val ACTION_STOP = "com.example.action.STOP_SLEEP_TRACKING"
    private const val CHANNEL_ID = "nocturne_sleep_tracking"
    private const val NOTIFICATION_ID = 1042

    fun start(context: Context) {
      val intent = Intent(context, SleepTrackingService::class.java).apply { action = ACTION_START }
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        context.startForegroundService(intent)
      } else {
        context.startService(intent)
      }
    }

    fun stop(context: Context) {
      val intent = Intent(context, SleepTrackingService::class.java).apply { action = ACTION_STOP }
      context.startService(intent)
    }
  }

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
  private var trackingJob: Job? = null
  private var wakeLock: PowerManager.WakeLock? = null
  private var audioRecorder: AudioAcousticRecorder? = null
  private var accelerometerMonitor: AccelerometerMonitor? = null
  private var isStopping = false

  private val coordinator: SleepTrackingCoordinator
    get() = (application as NocturneApplication).container.sleepTrackingCoordinator

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onCreate() {
    super.onCreate()
    createNotificationChannel()
    audioRecorder = AudioAcousticRecorder()
    accelerometerMonitor = AccelerometerMonitor(this)
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
      ACTION_STOP -> {
        stopAndSync(autoStopped = false)
        return START_NOT_STICKY
      }
      ACTION_START,
      null -> {
        startForegroundTracking()
      }
    }
    return START_STICKY
  }

  private fun startForegroundTracking() {
    if (trackingJob?.isActive == true) return
    isStopping = false

    val mode = coordinator.latestSettings.trackingMode
    coordinator.onServiceStarted(mode)

    val notification = buildNotification(mode, elapsedSeconds = 0L)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      ServiceCompat.startForeground(
        this,
        NOTIFICATION_ID,
        notification,
        ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE,
      )
    } else {
      startForeground(NOTIFICATION_ID, notification)
    }

    acquireWakeLock()

    val audioStarted = audioRecorder?.start() ?: false
    accelerometerMonitor?.start()

    trackingJob =
      serviceScope.launch {
        var windowStart = Instant.now()
        var minuteBursts = 0
        var minuteSnores = 0
        var minuteRustles = 0
        var lastNotificationTick = 0L

        while (isActive && !isStopping) {
          val settings = coordinator.latestSettings
          val analysis =
            if (audioStarted) {
              audioRecorder?.readAndAnalyze(settings.noiseBurstSensitivity)
            } else {
              delay(100)
              null
            }

          if (analysis != null) {
            if (analysis.isBurst) {
              minuteBursts++
              when (analysis.soundKind) {
                SoundKind.SNORE -> minuteSnores++
                SoundKind.RUSTLE -> minuteRustles++
                SoundKind.QUIET -> Unit
              }
            }
          }

          val movementDelta = accelerometerMonitor?.currentDelta() ?: 0f

          coordinator.onLiveAcousticAndMotionTick(
            noiseFloorNormalized = analysis?.noiseFloorNormalized ?: 0.08f,
            currentAudioNormalized = analysis?.rmsNormalized ?: 0.08f,
            noiseFloorDbfs = analysis?.noiseFloorDbfs ?: -55f,
            currentAudioDbfs = analysis?.dbfs ?: -55f,
            isBurst = analysis?.isBurst ?: false,
            soundKind = analysis?.soundKind ?: SoundKind.QUIET,
            movementDelta = movementDelta,
            hasAudioError = !audioStarted,
          )

          val now = Instant.now()
          if (now.epochSecond - windowStart.epochSecond >= 60L) {
            val (avgMove, peakMove) = accelerometerMonitor?.drainMinuteStats() ?: (0f to 0f)
            val autoStopTriggered =
              coordinator.onMinuteWindowCompleted(
                windowStart = windowStart,
                windowEnd = now,
                avgMovementDelta = avgMove,
                peakMovementDelta = peakMove,
                burstCount = minuteBursts,
                snoreBurstCount = minuteSnores,
                rustleBurstCount = minuteRustles,
              )
            windowStart = now
            minuteBursts = 0
            minuteSnores = 0
            minuteRustles = 0

            if (autoStopTriggered) {
              stopAndSync(autoStopped = true)
              break
            }
          }

          val telemetry = coordinator.telemetry.value
          if (telemetry.elapsedSeconds - lastNotificationTick >= 30L) {
            lastNotificationTick = telemetry.elapsedSeconds
            updateNotification(telemetry.trackingState, telemetry.elapsedSeconds)
          }

          if (audioStarted) {
            // AudioRecord.read() blocks for ~100ms, yield gently
            delay(10)
          }
        }
      }
  }

  private fun stopAndSync(autoStopped: Boolean) {
    if (isStopping) return
    isStopping = true
    trackingJob?.cancel()
    trackingJob = null
    audioRecorder?.stop()
    accelerometerMonitor?.stop()
    releaseWakeLock()

    serviceScope.launch {
      coordinator.finishAndSyncSession(autoStopped = autoStopped)
      ServiceCompat.stopForeground(this@SleepTrackingService, ServiceCompat.STOP_FOREGROUND_REMOVE)
      stopSelf()
    }
  }

  private fun acquireWakeLock() {
    if (wakeLock?.isHeld == true) return
    val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
    wakeLock =
      pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Nocturne::OvernightSleepWakeLock").apply {
        setReferenceCounted(false)
        acquire(12 * 60 * 60 * 1000L) // Max 12h safety timeout
      }
  }

  private fun releaseWakeLock() {
    wakeLock?.let {
      if (it.isHeld) {
        runCatching { it.release() }
      }
    }
    wakeLock = null
  }

  private fun createNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val channel =
        NotificationChannel(
            CHANNEL_ID,
            "Sleep Tracking",
            NotificationManager.IMPORTANCE_LOW,
          )
          .apply {
            description = "Keeps real-time acoustic and motion sleep fusion active overnight."
            setShowBadge(false)
          }
      val manager = getSystemService(NotificationManager::class.java)
      manager.createNotificationChannel(channel)
    }
  }

  private fun buildNotification(mode: TrackingMode, elapsedSeconds: Long): Notification {
    val openIntent =
      PendingIntent.getActivity(
        this,
        0,
        Intent(this, MainActivity::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
      )

    val stopIntent =
      PendingIntent.getService(
        this,
        1,
        Intent(this, SleepTrackingService::class.java).apply { action = ACTION_STOP },
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
      )

    val statusText =
      if (mode == TrackingMode.AUTO && coordinator.telemetry.value.trackingState == TrackingState.MONITORING_FOR_SLEEP) {
        "Monitoring for sleep onset..."
      } else {
        val h = elapsedSeconds / 3600
        val m = (elapsedSeconds % 3600) / 60
        "Tracking sleep • ${h}h ${m}m"
      }

    return NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_launcher_foreground)
      .setContentTitle("Nocturne Active")
      .setContentText(statusText)
      .setOngoing(true)
      .setOnlyAlertOnce(true)
      .setContentIntent(openIntent)
      .addAction(0, "Stop & Sync", stopIntent)
      .build()
  }

  private fun updateNotification(state: TrackingState, elapsedSeconds: Long) {
    val manager = getSystemService(NotificationManager::class.java)
    val mode =
      if (state == TrackingState.MONITORING_FOR_SLEEP) TrackingMode.AUTO else TrackingMode.MANUAL
    manager.notify(NOTIFICATION_ID, buildNotification(mode, elapsedSeconds))
  }

  override fun onDestroy() {
    trackingJob?.cancel()
    audioRecorder?.stop()
    accelerometerMonitor?.stop()
    releaseWakeLock()
    serviceScope.cancel()
    super.onDestroy()
  }
}
