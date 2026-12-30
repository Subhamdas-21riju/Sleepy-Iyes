package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.SleepSessionSummary
import com.example.model.SleepStageBlock
import com.example.model.SleepStageType
import com.example.model.SoundKind
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NocturneOutline
import com.example.ui.theme.NocturneSurfaceElevated
import com.example.ui.theme.NocturneTextMuted
import com.example.ui.theme.NocturneTextSecondary
import com.example.ui.theme.StageAwakeColor
import com.example.ui.theme.StageDeepColor
import com.example.ui.theme.StageLightColor
import com.example.ui.theme.StageRemColor
import com.example.ui.theme.stageColor
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

/**
 * Live audio telemetry bar showing the adaptive EMA Noise Floor vs. real-time acoustic energy
 * and detected Sleep Sound Spikes (snoring vs. rustling).
 */
@Composable
fun LiveAcousticMonitorBar(
  noiseFloorNormalized: Float,
  currentAudioNormalized: Float,
  noiseFloorDbfs: Float,
  currentAudioDbfs: Float,
  isBurstDetected: Boolean,
  lastSoundKind: SoundKind,
  isActive: Boolean,
  modifier: Modifier = Modifier,
) {
  val animatedLevel by
    animateFloatAsState(
      targetValue = if (isActive) currentAudioNormalized.coerceIn(0.02f, 1f) else 0.04f,
      animationSpec = spring(stiffness = 500f),
      label = "audio_level",
    )
  val animatedFloor by
    animateFloatAsState(
      targetValue = if (isActive) noiseFloorNormalized.coerceIn(0.02f, 0.95f) else 0.04f,
      animationSpec = spring(stiffness = 220f),
      label = "noise_floor",
    )
  val spikeColor by
    animateColorAsState(
      targetValue =
        when {
          !isActive -> NocturneTextMuted
          isBurstDetected && lastSoundKind == SoundKind.SNORE -> StageRemColor
          isBurstDetected -> StageAwakeColor
          else -> StageLightColor
        },
      label = "spike_color",
    )

  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column {
        Text(
          text = "Real-Time Acoustic Monitor",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = "Processed in RAM • No audio saved",
          style = MaterialTheme.typography.bodyMedium,
          color = NocturneTextSecondary,
        )
      }

      Surface(
        color = spikeColor.copy(alpha = 0.16f),
        shape = RoundedCornerShape(50),
      ) {
        Text(
          text =
            when {
              !isActive -> "Standby"
              isBurstDetected -> lastSoundKind.label
              else -> "Ambient Quiet"
            },
          style = MaterialTheme.typography.labelSmall,
          color = spikeColor,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
      }
    }

    Spacer(modifier = Modifier.height(14.dp))

    Canvas(
      modifier =
        Modifier
          .fillMaxWidth()
          .height(34.dp)
          .clip(RoundedCornerShape(12.dp))
    ) {
      // Background track
      drawRoundRect(
        color = NocturneSurfaceElevated,
        cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
      )

      // Ambient Noise Floor region (adaptive EMA baseline)
      val floorWidth = size.width * animatedFloor
      drawRoundRect(
        color = StageDeepColor.copy(alpha = 0.55f),
        size = Size(floorWidth.coerceAtLeast(8f), size.height),
        cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
      )

      // Live audio / spike bar above floor
      val levelWidth = size.width * animatedLevel
      if (levelWidth > floorWidth && isActive) {
        drawRect(
          brush =
            Brush.horizontalGradient(
              colors = listOf(StageLightColor.copy(alpha = 0.7f), spikeColor),
              startX = floorWidth,
              endX = levelWidth,
            ),
          topLeft = Offset(floorWidth, 4.dp.toPx()),
          size = Size((levelWidth - floorWidth).coerceAtLeast(4f), size.height - 8.dp.toPx()),
        )
      }

      // Crisp Noise Floor marker line
      drawLine(
        color = Color.White.copy(alpha = 0.85f),
        start = Offset(floorWidth, 3.dp.toPx()),
        end = Offset(floorWidth, size.height - 3.dp.toPx()),
        strokeWidth = 2.dp.toPx(),
        cap = StrokeCap.Round,
      )
    }

    Spacer(modifier = Modifier.height(8.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text =
          if (isActive) {
            "Noise Floor: ${noiseFloorDbfs.roundToInt()} dBFS"
          } else {
            "Noise Floor: -- dBFS"
          },
        style = MaterialTheme.typography.labelSmall,
        color = NocturneTextSecondary,
      )
      Text(
        text =
          if (isActive) {
            "Live Peak: ${currentAudioDbfs.roundToInt()} dBFS"
          } else {
            "Live Peak: -- dBFS"
          },
        style = MaterialTheme.typography.labelSmall,
        color = if (isBurstDetected && isActive) spikeColor else NocturneTextSecondary,
      )
    }
  }
}

/**
 * Proportional stacked horizontal stage bar with legend chips.
 */
@Composable
fun ProportionalStageBar(
  session: SleepSessionSummary,
  modifier: Modifier = Modifier,
) {
  val total =
    (session.awakeMinutes + session.lightMinutes + session.deepMinutes + session.remMinutes)
      .coerceAtLeast(1L)

  val segments =
    listOf(
      SleepStageType.DEEP to session.deepMinutes,
      SleepStageType.LIGHT to session.lightMinutes,
      SleepStageType.REM to session.remMinutes,
      SleepStageType.AWAKE to session.awakeMinutes,
    )

  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .height(16.dp)
          .clip(RoundedCornerShape(8.dp))
          .background(NocturneSurfaceElevated),
      horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      segments.forEach { (stage, mins) ->
        if (mins > 0L) {
          val weight = (mins.toFloat() / total.toFloat()).coerceAtLeast(0.03f)
          Box(
            modifier =
              Modifier
                .weight(weight)
                .height(16.dp)
                .background(stage.stageColor())
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(12.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      segments.forEach { (stage, mins) ->
        val pct = ((mins.toFloat() / total.toFloat()) * 100f).roundToInt()
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Box(
            modifier =
              Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(stage.stageColor())
          )
          Column {
            Text(
              text = stage.label,
              style = MaterialTheme.typography.labelSmall,
              color = NocturneTextSecondary,
            )
            Text(
              text = "${formatMinutesCompact(mins)} ($pct%)",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }
    }
  }
}

/**
 * Custom Compose Canvas stepped Hypnogram timeline of Awake / REM / Light / Deep over the night.
 */
@Composable
fun HypnogramCanvas(
  stages: List<SleepStageBlock>,
  sessionStart: Instant,
  sessionEnd: Instant,
  modifier: Modifier = Modifier,
) {
  val zoneId = ZoneId.systemDefault()
  val timeFormatter = remember { DateTimeFormatter.ofPattern("h:mm a") }
  var selectedBlock by remember(stages) { mutableStateOf<SleepStageBlock?>(null) }

  val totalDurationMs =
    Duration.between(sessionStart, sessionEnd).toMillis().coerceAtLeast(60_000L)
  val stageOrder = listOf(SleepStageType.AWAKE, SleepStageType.REM, SleepStageType.LIGHT, SleepStageType.DEEP)

  Column(modifier = modifier.fillMaxWidth()) {
    if (selectedBlock != null) {
      val block = selectedBlock!!
      val startLabel = block.startTime.atZone(zoneId).format(timeFormatter)
      val endLabel = block.endTime.atZone(zoneId).format(timeFormatter)
      Surface(
        color = block.stage.stageColor().copy(alpha = 0.16f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.padding(bottom = 8.dp),
      ) {
        Text(
          text = "${block.stage.label} • $startLabel – $endLabel (${block.durationMinutes}m)",
          style = MaterialTheme.typography.labelSmall,
          color = block.stage.stageColor(),
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      // Y-axis stage labels
      Column(
        modifier = Modifier.padding(end = 8.dp).height(168.dp),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        stageOrder.forEach { stage ->
          Text(
            text = stage.label,
            style = MaterialTheme.typography.labelSmall,
            color = stage.stageColor(),
          )
        }
      }

      Canvas(
        modifier =
          Modifier
            .weight(1f)
            .height(176.dp)
            .pointerInput(stages, sessionStart, sessionEnd) {
              detectTapGestures { offset ->
                val fraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                val targetMs = (totalDurationMs * fraction).toLong()
                val targetTime = sessionStart.plusMillis(targetMs)
                selectedBlock =
                  stages.firstOrNull {
                    !targetTime.isBefore(it.startTime) && !targetTime.isAfter(it.endTime)
                  }
              }
            }
      ) {
        val topPad = 10.dp.toPx()
        val bottomPad = 10.dp.toPx()
        val usableHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)

        fun yForStage(stage: SleepStageType): Float {
          val rowIndex =
            when (stage) {
              SleepStageType.AWAKE -> 0f
              SleepStageType.REM -> 1f
              SleepStageType.LIGHT -> 2f
              SleepStageType.DEEP -> 3f
            }
          return topPad + (rowIndex / 3f) * usableHeight
        }

        // Subtle horizontal stage guide lines
        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 8f), 0f)
        stageOrder.forEach { stage ->
          val y = yForStage(stage)
          drawLine(
            color = NocturneOutline.copy(alpha = 0.55f),
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 1.dp.toPx(),
            pathEffect = dashEffect,
          )
        }

        if (stages.isEmpty()) return@Canvas

        // Draw shaded stage columns & glowing stepped path
        val stepPath = Path()
        var firstPoint = true

        stages.forEach { block ->
          val startFrac =
            (Duration.between(sessionStart, block.startTime).toMillis().toFloat() /
                totalDurationMs.toFloat())
              .coerceIn(0f, 1f)
          val endFrac =
            (Duration.between(sessionStart, block.endTime).toMillis().toFloat() /
                totalDurationMs.toFloat())
              .coerceIn(0f, 1f)

          val x1 = startFrac * size.width
          val x2 = (endFrac * size.width).coerceAtLeast(x1 + 2f)
          val y = yForStage(block.stage)
          val color = block.stage.stageColor()

          // Soft vertical gradient column from stage line down to Deep baseline
          drawRect(
            brush =
              Brush.verticalGradient(
                colors = listOf(color.copy(alpha = 0.34f), color.copy(alpha = 0.04f)),
                startY = y,
                endY = size.height - bottomPad,
              ),
            topLeft = Offset(x1, y),
            size = Size((x2 - x1).coerceAtLeast(1f), (size.height - bottomPad - y).coerceAtLeast(2f)),
          )

          // Highlight stage horizontal band
          drawLine(
            color = color,
            start = Offset(x1, y),
            end = Offset(x2, y),
            strokeWidth = 3.5.dp.toPx(),
            cap = StrokeCap.Round,
          )

          if (firstPoint) {
            stepPath.moveTo(x1, y)
            firstPoint = false
          } else {
            stepPath.lineTo(x1, y)
          }
          stepPath.lineTo(x2, y)
        }

        // Subtle connecting vertical risers
        drawPath(
          path = stepPath,
          color = Color.White.copy(alpha = 0.25f),
          style =
            Stroke(
              width = 1.5.dp.toPx(),
              cap = StrokeCap.Round,
              join = StrokeJoin.Round,
            ),
        )
      }
    }

    Spacer(modifier = Modifier.height(6.dp))

    // Timeline axis labels (Bedtime, Midpoint, Wake)
    val midTime = sessionStart.plusMillis(totalDurationMs / 2L)
    Row(
      modifier = Modifier.fillMaxWidth().padding(start = 46.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = sessionStart.atZone(zoneId).format(timeFormatter),
        style = MaterialTheme.typography.labelSmall,
        color = NocturneTextMuted,
      )
      Text(
        text = midTime.atZone(zoneId).format(timeFormatter),
        style = MaterialTheme.typography.labelSmall,
        color = NocturneTextMuted,
      )
      Text(
        text = sessionEnd.atZone(zoneId).format(timeFormatter),
        style = MaterialTheme.typography.labelSmall,
        color = NocturneTextMuted,
      )
    }
  }
}

/**
 * 7-day Sleep Duration bar chart pulled from Health Connect sessions.
 */
@Composable
fun WeeklySleepDurationChart(
  sessions: List<SleepSessionSummary>,
  modifier: Modifier = Modifier,
) {
  val zoneId = ZoneId.systemDefault()
  val today = remember { java.time.LocalDate.now(zoneId) }
  val days = remember(today) { (6 downTo 0).map { today.minusDays(it.toLong()) } }
  val dayFormatter = remember { DateTimeFormatter.ofPattern("EEE") }

  val dailyData =
    remember(sessions, days) {
      days.map { date ->
        val matching =
          sessions.filter { it.endTime.atZone(zoneId).toLocalDate() == date }
        val deepMin = matching.sumOf { it.deepMinutes }
        val lightMin = matching.sumOf { it.lightMinutes }
        val remMin = matching.sumOf { it.remMinutes }
        val totalAsleepMin =
          if (deepMin + lightMin + remMin > 0L) {
            deepMin + lightMin + remMin
          } else {
            matching.sumOf { it.totalAsleepMinutes }
          }
        DailySleepBar(
          dayLabel = date.format(dayFormatter),
          totalHours = totalAsleepMin / 60f,
          deepHours = deepMin / 60f,
          lightHours = lightMin / 60f,
          remHours = remMin / 60f,
        )
      }
    }

  val maxHours =
    maxOf(10f, (dailyData.maxOfOrNull { it.totalHours } ?: 8f) + 1f)

  Column(modifier = modifier.fillMaxWidth()) {
    Canvas(modifier = Modifier.fillMaxWidth().height(150.dp)) {
      val bottomPad = 6.dp.toPx()
      val chartHeight = size.height - bottomPad
      val target8hY = chartHeight * (1f - (8f / maxHours))

      // 8h target guide line
      drawLine(
        color = StageRemColor.copy(alpha = 0.45f),
        start = Offset(0f, target8hY),
        end = Offset(size.width, target8hY),
        strokeWidth = 1.2.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f),
      )

      val slotWidth = size.width / dailyData.size.toFloat()
      val barWidth = (slotWidth * 0.48f).coerceIn(14.dp.toPx(), 32.dp.toPx())

      dailyData.forEachIndexed { idx, day ->
        val x = idx * slotWidth + (slotWidth - barWidth) / 2f
        // Empty slot ghost bar
        drawRoundRect(
          color = NocturneSurfaceElevated,
          topLeft = Offset(x, 0f),
          size = Size(barWidth, chartHeight),
          cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
        )

        if (day.totalHours > 0f) {
          var currentBottom = chartHeight
          val segments =
            listOf(
              StageDeepColor to day.deepHours,
              StageLightColor to day.lightHours,
              StageRemColor to day.remHours,
            )
          val sumStages = day.deepHours + day.lightHours + day.remHours
          if (sumStages > 0f) {
            segments.forEach { (color, hrs) ->
              if (hrs > 0f) {
                val h = (hrs / maxHours) * chartHeight
                drawRoundRect(
                  color = color,
                  topLeft = Offset(x, (currentBottom - h).coerceAtLeast(0f)),
                  size = Size(barWidth, h),
                  cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                )
                currentBottom -= h
              }
            }
          } else {
            val h = ((day.totalHours / maxHours) * chartHeight).coerceAtMost(chartHeight)
            drawRoundRect(
              color = StageLightColor,
              topLeft = Offset(x, chartHeight - h),
              size = Size(barWidth, h),
              cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
            )
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(6.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceAround,
    ) {
      dailyData.forEach { day ->
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = day.dayLabel,
            style = MaterialTheme.typography.labelSmall,
            color = NocturneTextSecondary,
          )
          Text(
            text = if (day.totalHours > 0f) String.format("%.1fh", day.totalHours) else "–",
            style =
              MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFamily,
                fontSize = MaterialTheme.typography.labelSmall.fontSize,
              ),
            color = if (day.totalHours > 0f) StageRemColor else NocturneTextMuted,
          )
        }
      }
    }
  }
}

private data class DailySleepBar(
  val dayLabel: String,
  val totalHours: Float,
  val deepHours: Float,
  val lightHours: Float,
  val remHours: Float,
)

fun formatMinutesCompact(totalMinutes: Long): String {
  val hours = totalMinutes / 60L
  val mins = totalMinutes % 60L
  return when {
    hours > 0L && mins > 0L -> "${hours}h ${mins}m"
    hours > 0L -> "${hours}h"
    else -> "${mins}m"
  }
}
