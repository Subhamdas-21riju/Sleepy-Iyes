package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.healthconnect.HealthConnectAvailability
import com.example.data.sensors.SleepStageClassifier
import com.example.model.TrackingMode
import com.example.model.TrackingState
import com.example.ui.SleepUiState
import com.example.ui.components.LiveAcousticMonitorBar
import com.example.ui.components.ModeSegmentedPill
import com.example.ui.components.TrackingHeroButton
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NocturneBackground
import com.example.ui.theme.NocturneOutline
import com.example.ui.theme.NocturneSurface
import com.example.ui.theme.NocturneSurfaceElevated
import com.example.ui.theme.NocturneTextPrimary
import com.example.ui.theme.NocturneTextSecondary
import com.example.ui.theme.StageAwakeColor
import com.example.ui.theme.StageDeepColor
import com.example.ui.theme.StageRemColor
import com.example.ui.theme.stageColor
import java.util.Locale

@Composable
fun HomeScreen(
  uiState: SleepUiState,
  hasAudioPermission: Boolean,
  onToggleTracking: () -> Unit,
  onModeSelected: (TrackingMode) -> Unit,
  onRequestHealthConnectPermissions: () -> Unit,
  onRequestAudioPermission: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val telemetry = uiState.telemetry
  val isTrackingOrMonitoring =
    telemetry.trackingState == TrackingState.TRACKING ||
      telemetry.trackingState == TrackingState.MONITORING_FOR_SLEEP

  Box(
    modifier = modifier.fillMaxSize().background(NocturneBackground),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier =
        Modifier
          .widthIn(max = 600.dp)
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Hero Status Card with serene night horizon backdrop
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = NocturneSurface),
        border = BorderStroke(1.dp, NocturneOutline),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Box(modifier = Modifier.fillMaxWidth()) {
          val previewPainter =
            if (LocalInspectionMode.current) {
              painterResource(R.drawable.img_night_horizon_1798615702650)
            } else {
              null
            }

          AsyncImage(
            model = R.drawable.img_night_horizon_1798615702650,
            contentDescription = "Night horizon ambient artwork",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 7.5f),
          )

          // Gradient fade into card surface for crisp high-contrast typography
          Box(
            modifier =
              Modifier
                .matchParentSize()
                .background(
                  Brush.verticalGradient(
                    colors =
                      listOf(
                        NocturneBackground.copy(alpha = 0.25f),
                        NocturneSurface.copy(alpha = 0.96f),
                      )
                  )
                )
          )

          Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "NOCTURNE SLEEP",
                style = MaterialTheme.typography.labelSmall,
                color = StageRemColor,
              )
              StatusPill(trackingState = telemetry.trackingState)
            }

            Text(
              text =
                when (telemetry.trackingState) {
                  TrackingState.IDLE -> "Ready for Tonight"
                  TrackingState.MONITORING_FOR_SLEEP -> "Listening for Sleep Onset"
                  TrackingState.TRACKING -> formatElapsedTime(telemetry.elapsedSeconds)
                  TrackingState.SYNCING -> "Syncing Session..."
                },
              style =
                MaterialTheme.typography.displayLarge.copy(
                  fontFamily =
                    if (telemetry.trackingState == TrackingState.TRACKING) {
                      JetBrainsMonoFamily
                    } else {
                      MaterialTheme.typography.displayLarge.fontFamily
                    }
                ),
              color = NocturneTextPrimary,
            )

            Text(
              text =
                when (telemetry.trackingState) {
                  TrackingState.IDLE ->
                    if (uiState.settings.trackingMode == TrackingMode.AUTO) {
                      "Auto Mode armed: begins recording after 10m of bedtime stillness."
                    } else {
                      "Manual Mode ready: tap Start Sleep when you get into bed."
                    }
                  TrackingState.MONITORING_FOR_SLEEP ->
                    "Stillness progress: ${telemetry.stillnessMinutesProgress}/${SleepStageClassifier.AUTO_START_STILLNESS_MINUTES} min (bedtime 8 PM–6 AM)"
                  TrackingState.TRACKING -> {
                    val stage = telemetry.currentEstimatedStage?.label ?: "Light"
                    "Current stage: $stage • ${telemetry.snoreBurstCount} snore bursts • ${telemetry.liveBlocks.size} stage blocks"
                  }
                  TrackingState.SYNCING ->
                    "Merging sleep stages and writing SleepSessionRecord to Health Connect..."
                },
              style = MaterialTheme.typography.bodyMedium,
              color = NocturneTextSecondary,
            )

            AnimatedVisibility(
              visible = telemetry.trackingState == TrackingState.MONITORING_FOR_SLEEP
            ) {
              LinearProgressIndicator(
                progress = {
                  (telemetry.stillnessMinutesProgress.toFloat() /
                      SleepStageClassifier.AUTO_START_STILLNESS_MINUTES.toFloat())
                    .coerceIn(0f, 1f)
                },
                color = StageRemColor,
                trackColor = NocturneSurfaceElevated,
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
              )
            }

            AnimatedVisibility(
              visible =
                telemetry.trackingState == TrackingState.TRACKING &&
                  telemetry.sustainedMovementMinutesProgress > 0
            ) {
              Text(
                text =
                  "Wake-up detected (${telemetry.sustainedMovementMinutesProgress}/${SleepStageClassifier.AUTO_STOP_MOVEMENT_MINUTES} min movement before Auto-Stop)",
                style = MaterialTheme.typography.labelSmall,
                color = StageAwakeColor,
              )
            }
          }
        }
      }

      // Permission readiness banners (Mic & Health Connect)
      if (!hasAudioPermission) {
        PermissionCalloutCard(
          title = "Microphone Permission Needed",
          description =
            "Required for real-time acoustic sleep stage fusion (nothing is recorded or saved).",
          buttonLabel = "Grant Mic Access",
          accentColor = StageAwakeColor,
          onClick = onRequestAudioPermission,
          testTag = "grant_mic_button",
        )
      }

      if (
        uiState.healthConnectStatus.availability == HealthConnectAvailability.AVAILABLE &&
          !uiState.healthConnectStatus.hasSleepPermissions
      ) {
        PermissionCalloutCard(
          title = "Connect Google Health Connect",
          description =
            "Allow Nocturne to read your sleep history and save overnight sleep stages.",
          buttonLabel = "Grant Health Access",
          accentColor = StageRemColor,
          onClick = onRequestHealthConnectPermissions,
          testTag = "grant_hc_button",
        )
      }

      // Central Hero Circular Start/Stop Button + Mode Toggle
      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        TrackingHeroButton(
          trackingState = telemetry.trackingState,
          trackingMode = uiState.settings.trackingMode,
          onClick = onToggleTracking,
        )

        ModeSegmentedPill(
          selectedMode = uiState.settings.trackingMode,
          enabled = !isTrackingOrMonitoring && telemetry.trackingState != TrackingState.SYNCING,
          onModeSelected = onModeSelected,
        )
      }

      // Live Acoustic Monitor Card
      Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = NocturneSurface),
        border = BorderStroke(1.dp, NocturneOutline),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(18.dp)) {
          LiveAcousticMonitorBar(
            noiseFloorNormalized = telemetry.noiseFloorNormalized,
            currentAudioNormalized = telemetry.currentAudioNormalized,
            noiseFloorDbfs = telemetry.noiseFloorDbfs,
            currentAudioDbfs = telemetry.currentAudioDbfs,
            isBurstDetected = telemetry.isBurstDetected,
            lastSoundKind = telemetry.lastSoundKind,
            isActive = isTrackingOrMonitoring,
          )

          Spacer(modifier = Modifier.height(14.dp))

          // Sensor Fusion Live Readout Chips
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            MetricMiniTile(
              icon = Icons.Rounded.Sensors,
              label = "Motion Delta",
              value =
                if (isTrackingOrMonitoring) {
                  String.format(Locale.US, "%.2f m/s²", telemetry.movementMagnitudeDelta)
                } else {
                  "0.00 m/s²"
                },
              accent =
                telemetry.currentEstimatedStage?.stageColor() ?: StageDeepColor,
              modifier = Modifier.weight(1f),
            )
            MetricMiniTile(
              icon = Icons.Rounded.GraphicEq,
              label = "Sound Spikes",
              value = "${telemetry.burstCount} (${telemetry.snoreBurstCount} snore)",
              accent = StageRemColor,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))
    }
  }
}

@Composable
private fun StatusPill(trackingState: TrackingState) {
  val dotColor =
    when (trackingState) {
      TrackingState.IDLE -> NocturneTextSecondary
      TrackingState.MONITORING_FOR_SLEEP -> StageDeepColor
      TrackingState.TRACKING -> StageRemColor
      TrackingState.SYNCING -> StageAwakeColor
    }
  Surface(
    color = dotColor.copy(alpha = 0.18f),
    shape = RoundedCornerShape(50),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.VerifiedUser,
        contentDescription = null,
        tint = dotColor,
        modifier = Modifier.size(14.dp),
      )
      Text(
        text = trackingState.label,
        style = MaterialTheme.typography.labelSmall,
        color = dotColor,
      )
    }
  }
}

@Composable
private fun MetricMiniTile(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = NocturneSurfaceElevated,
    shape = MaterialTheme.shapes.small,
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = accent,
        modifier = Modifier.size(20.dp),
      )
      Column {
        Text(
          text = label,
          style = MaterialTheme.typography.bodyMedium,
          color = NocturneTextSecondary,
        )
        Text(
          text = value,
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
          color = NocturneTextPrimary,
        )
      }
    }
  }
}

@Composable
private fun PermissionCalloutCard(
  title: String,
  description: String,
  buttonLabel: String,
  accentColor: Color,
  onClick: () -> Unit,
  testTag: String,
) {
  Card(
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = NocturneSurface),
    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(
        imageVector =
          if (accentColor == StageAwakeColor) Icons.Rounded.WarningAmber
          else Icons.Rounded.HealthAndSafety,
        contentDescription = null,
        tint = accentColor,
        modifier = Modifier.size(28.dp),
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          color = NocturneTextPrimary,
        )
        Text(
          text = description,
          style = MaterialTheme.typography.bodyMedium,
          color = NocturneTextSecondary,
        )
        Spacer(modifier = Modifier.height(10.dp))
        FilledTonalButton(
          onClick = onClick,
          colors =
            ButtonDefaults.filledTonalButtonColors(
              containerColor = accentColor.copy(alpha = 0.2f),
              contentColor = accentColor,
            ),
          modifier = Modifier.testTag(testTag),
        ) {
          Text(buttonLabel)
        }
      }
    }
  }
}

private fun formatElapsedTime(totalSeconds: Long): String {
  val hours = totalSeconds / 3600L
  val minutes = (totalSeconds % 3600L) / 60L
  val secs = totalSeconds % 60L
  return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, secs)
}
