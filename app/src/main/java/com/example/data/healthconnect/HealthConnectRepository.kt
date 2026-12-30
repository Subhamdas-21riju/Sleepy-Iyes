package com.example.data.healthconnect

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.metadata.Device
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.example.data.sensors.SleepStageClassifier
import com.example.model.SleepSessionSummary
import com.example.model.SleepStageBlock
import com.example.model.SleepStageType
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

enum class HealthConnectAvailability {
  AVAILABLE,
  UPDATE_REQUIRED,
  NOT_INSTALLED,
}

data class HealthConnectStatus(
  val availability: HealthConnectAvailability = HealthConnectAvailability.NOT_INSTALLED,
  val hasSleepPermissions: Boolean = false,
  val errorMessage: String? = null,
)

class HealthConnectRepository(private val context: Context) {
  companion object {
    private const val PROVIDER_PACKAGE_NAME = "com.google.android.apps.healthdata"

    val REQUIRED_PERMISSIONS: Set<String> =
      setOf(
        HealthPermission.getReadPermission(SleepSessionRecord::class),
        HealthPermission.getWritePermission(SleepSessionRecord::class),
      )

    fun buildRealistic8HourNight(startTime: Instant): List<SleepStageBlock> {
      // 480 minutes distributed across 5 natural ultradian sleep cycles
      val cyclePlan =
        listOf(
          SleepStageType.AWAKE to 10L,
          SleepStageType.LIGHT to 22L,
          SleepStageType.DEEP to 50L,
          SleepStageType.LIGHT to 14L,
          SleepStageType.REM to 16L,
          SleepStageType.LIGHT to 26L,
          SleepStageType.DEEP to 40L,
          SleepStageType.LIGHT to 18L,
          SleepStageType.REM to 22L,
          SleepStageType.AWAKE to 6L,
          SleepStageType.LIGHT to 34L,
          SleepStageType.DEEP to 24L,
          SleepStageType.LIGHT to 18L,
          SleepStageType.REM to 28L,
          SleepStageType.LIGHT to 36L,
          SleepStageType.DEEP to 12L,
          SleepStageType.LIGHT to 22L,
          SleepStageType.REM to 34L,
          SleepStageType.LIGHT to 20L,
          SleepStageType.REM to 22L,
          SleepStageType.AWAKE to 6L,
        )
      val result = mutableListOf<SleepStageBlock>()
      var cursor = startTime
      for ((stage, mins) in cyclePlan) {
        val next = cursor.plus(mins, ChronoUnit.MINUTES)
        result.add(SleepStageBlock(stage = stage, startTime = cursor, endTime = next))
        cursor = next
      }
      return SleepStageClassifier.mergeConsecutiveStages(result)
    }
  }

  fun getAvailability(): HealthConnectAvailability {
    return when (HealthConnectClient.getSdkStatus(context, PROVIDER_PACKAGE_NAME)) {
      HealthConnectClient.SDK_AVAILABLE -> HealthConnectAvailability.AVAILABLE
      HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED ->
        HealthConnectAvailability.UPDATE_REQUIRED
      else -> HealthConnectAvailability.NOT_INSTALLED
    }
  }

  fun createClientOrNull(): HealthConnectClient? {
    return if (getAvailability() == HealthConnectAvailability.AVAILABLE) {
      runCatching { HealthConnectClient.getOrCreate(context) }.getOrNull()
    } else {
      null
    }
  }

  fun buildInstallOrUpdateIntent(): Intent {
    val uriString =
      "market://details?id=$PROVIDER_PACKAGE_NAME&url=healthconnect%3A%2F%2Fonboarding"
    return Intent(Intent.ACTION_VIEW).apply {
      setPackage("com.android.vending")
      data = Uri.parse(uriString)
      putExtra("overlay", true)
      putExtra("callerId", context.packageName)
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
  }

  fun buildHealthConnectSettingsIntent(): Intent {
    val action =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        "android.health.connect.action.HEALTH_HOME_SETTINGS"
      } else {
        "androidx.health.ACTION_HEALTH_CONNECT_SETTINGS"
      }
    return Intent(action).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
  }

  suspend fun checkStatus(): HealthConnectStatus {
    val availability = getAvailability()
    if (availability != HealthConnectAvailability.AVAILABLE) {
      return HealthConnectStatus(availability = availability, hasSleepPermissions = false)
    }
    val client =
      createClientOrNull()
        ?: return HealthConnectStatus(
          availability = HealthConnectAvailability.NOT_INSTALLED,
          hasSleepPermissions = false,
        )
    return try {
      val granted = client.permissionController.getGrantedPermissions()
      val hasAll = granted.containsAll(REQUIRED_PERMISSIONS)
      HealthConnectStatus(availability = availability, hasSleepPermissions = hasAll)
    } catch (e: Exception) {
      HealthConnectStatus(
        availability = availability,
        hasSleepPermissions = false,
        errorMessage = e.localizedMessage ?: "Unable to verify Health Connect permissions",
      )
    }
  }

  suspend fun readSleepSessions(days: Long = 30): Result<List<SleepSessionSummary>> {
    val client =
      createClientOrNull()
        ?: return Result.failure(IllegalStateException("Health Connect is unavailable"))

    return try {
      val granted = client.permissionController.getGrantedPermissions()
      if (!granted.contains(HealthPermission.getReadPermission(SleepSessionRecord::class))) {
        return Result.failure(SecurityException("Health Connect READ_SLEEP permission not granted"))
      }

      val now = Instant.now()
      val start = now.minus(days, ChronoUnit.DAYS)
      val response =
        client.readRecords(
          ReadRecordsRequest(
            recordType = SleepSessionRecord::class,
            timeRangeFilter = TimeRangeFilter.between(start, now.plus(1, ChronoUnit.MINUTES)),
          )
        )

      val summaries =
        response.records
          .map { record -> mapRecordToSummary(record) }
          .sortedByDescending { it.startTime }

      Result.success(summaries)
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun writeSleepSession(
    startTime: Instant,
    endTime: Instant,
    rawStages: List<SleepStageBlock>,
    title: String = "Nocturne Sleep",
    notes: String? = null,
    isAutoMode: Boolean = false,
    clientRecordId: String? = null,
  ): Result<Unit> {
    val client =
      createClientOrNull()
        ?: return Result.failure(IllegalStateException("Health Connect is unavailable"))

    return try {
      val granted = client.permissionController.getGrantedPermissions()
      if (!granted.contains(HealthPermission.getWritePermission(SleepSessionRecord::class))) {
        return Result.failure(SecurityException("Health Connect WRITE_SLEEP permission not granted"))
      }

      val safeEnd = if (endTime.isAfter(startTime)) endTime else startTime.plusSeconds(60)
      val sanitizedStages = sanitizeStagesForHealthConnect(startTime, safeEnd, rawStages)

      val zoneRules = ZoneId.systemDefault().rules
      val startOffset = zoneRules.getOffset(startTime)
      val endOffset = zoneRules.getOffset(safeEnd)
      val device =
        Device(
          manufacturer = Build.MANUFACTURER ?: "Android",
          model = Build.MODEL ?: "Phone",
          type = Device.TYPE_PHONE,
        )
      val recordId = clientRecordId ?: "nocturne_sleep_${startTime.epochSecond}"
      val metadata =
        if (isAutoMode) {
          Metadata.autoRecorded(clientRecordId = recordId, device = device)
        } else {
          Metadata.activelyRecorded(clientRecordId = recordId, device = device)
        }

      val record =
        SleepSessionRecord(
          startTime = startTime,
          startZoneOffset = startOffset,
          endTime = safeEnd,
          endZoneOffset = endOffset,
          title = title,
          notes = notes,
          stages =
            sanitizedStages.map { block ->
              SleepSessionRecord.Stage(
                startTime = block.startTime,
                endTime = block.endTime,
                stage = block.stage.healthConnectStage,
              )
            },
          metadata = metadata,
        )

      client.insertRecords(listOf(record))
      Result.success(Unit)
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  /**
   * Generates a realistic 8-hour (480 min) multi-cycle sleep session ending just before
   * now and writes it to Health Connect for instant end-to-end verification.
   */
  suspend fun logSampleNight(): Result<SleepSessionSummary> {
    val endTime = Instant.now().minus(5, ChronoUnit.MINUTES).truncatedTo(ChronoUnit.MINUTES)
    val startTime = endTime.minus(480, ChronoUnit.MINUTES)
    val sampleBlocks = buildRealistic8HourNight(startTime)
    val dateTag = startTime.atZone(ZoneId.systemDefault()).toLocalDate().toString()
    val clientId = "nocturne_sample_${dateTag}_${endTime.epochSecond / 600}"

    val writeResult =
      writeSleepSession(
        startTime = startTime,
        endTime = endTime,
        rawStages = sampleBlocks,
        title = "Sample Night (Nocturne)",
        notes = "8h multi-cycle sleep generated via Nocturne debug sync • 14 low-freq snore bursts",
        isAutoMode = false,
        clientRecordId = clientId,
      )

    return writeResult.map {
      SleepSessionSummary(
        id = clientId,
        title = "Sample Night (Nocturne)",
        startTime = startTime,
        endTime = endTime,
        stages = sampleBlocks,
        sourceAppPackage = context.packageName,
        notes = "8h multi-cycle sleep generated via Nocturne debug sync",
      )
    }
  }

  private fun mapRecordToSummary(record: SleepSessionRecord): SleepSessionSummary {
    val blocks =
      if (record.stages.isNotEmpty()) {
        SleepStageClassifier.mergeConsecutiveStages(
          record.stages.map {
            SleepStageBlock(
              stage = SleepStageType.fromHealthConnectStage(it.stage),
              startTime = it.startTime,
              endTime = it.endTime,
            )
          }
        )
      } else {
        listOf(
          SleepStageBlock(
            stage = SleepStageType.LIGHT,
            startTime = record.startTime,
            endTime = record.endTime,
          )
        )
      }

    return SleepSessionSummary(
      id = record.metadata.id,
      title = record.title?.takeIf { it.isNotBlank() } ?: "Sleep Session",
      startTime = record.startTime,
      endTime = record.endTime,
      stages = blocks,
      sourceAppPackage = record.metadata.dataOrigin.packageName,
      notes = record.notes,
    )
  }

  private fun sanitizeStagesForHealthConnect(
    sessionStart: Instant,
    sessionEnd: Instant,
    rawStages: List<SleepStageBlock>,
  ): List<SleepStageBlock> {
    if (rawStages.isEmpty()) {
      return listOf(SleepStageBlock(SleepStageType.LIGHT, sessionStart, sessionEnd))
    }

    val merged = SleepStageClassifier.mergeConsecutiveStages(rawStages)
    val bounded = mutableListOf<SleepStageBlock>()
    var cursor = sessionStart

    for (block in merged) {
      val clampedStart = maxOf(cursor, maxOf(sessionStart, block.startTime))
      val clampedEnd = minOf(sessionEnd, block.endTime)
      if (clampedEnd.isAfter(clampedStart)) {
        bounded.add(block.copy(startTime = clampedStart, endTime = clampedEnd))
        cursor = clampedEnd
      }
    }

    if (bounded.isEmpty()) {
      return listOf(SleepStageBlock(SleepStageType.LIGHT, sessionStart, sessionEnd))
    }

    return SleepStageClassifier.mergeConsecutiveStages(bounded)
  }
}
