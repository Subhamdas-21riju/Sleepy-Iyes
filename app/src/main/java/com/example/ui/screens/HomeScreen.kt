package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.MicNone
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.nestedscroll.nestedScroll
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
import com.example.ui.theme.StageRemColor
import com.example.ui.theme.stageColor
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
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
  val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

  Scaffold(
    modifier = modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
    topBar = {
      TopAppBar(
        windowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        title = {
          Column {
            Text(
              text = "Nocturne",
              style = MaterialTheme.typography.headlineMedium,
            )
            Text(
              text = telemetry.trackingState.label,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        },
        actions = {
          val hcConnected =
            uiState.healthConnectStatus.availability == HealthConnectAvailability.AVAILABLE &&
              uiState.healthConnectStatus.hasSleepPermissions
          AssistChip(
            onClick = {
              if (!hcConnected) onRequestHealthConnectPermissions()
            },
            label = {
              Text(
                text = if (hcConnected) "Health Synced" else "Connect Health",
                style = MaterialTheme.typography.labelMedium,
              )
            },
            leadingIcon = {
              Icon(
                imageVector = Icons.Rounded.HealthAndSafety,
                contentDescription = null,
                modifier = Modifier.size(AssistChipDefaults.IconSize),
              )
            },
            colors =
              AssistChipDefaults.assistChipColors(
                containerColor =
                  if (hcConnected) MaterialTheme.colorScheme.secondaryContainer
                  else MaterialTheme.colorScheme.surfaceContainerHigh,
                labelColor =
                  if (hcConnected) MaterialTheme.colorScheme.onSecondaryContainer
                  else MaterialTheme.colorScheme.onSurfaceVariant,
                leadingIconContentColor =
                  if (hcConnected) MaterialTheme.colorScheme.onSecondaryContainer
                  else MaterialTheme.colorScheme.primary,
              ),
            border = null,
            modifier = Modifier.padding(end = 12.dp),
          )
        },
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
          ),
        scrollBehavior = scrollBehavior,
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier =
          Modifier
            .widthIn(max = 600.dp)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        // Borderless Material 3 Tonal Hero Card
        Card(
          shape = MaterialTheme.shapes.extraLarge,
          colors =
            CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.surfaceContainer
            ),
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
              alpha = 0.45f,
              modifier = Modifier.fillMaxWidth().aspectRatio(16f / 6.5f),
            )

            Box(
              modifier =
                Modifier
                  .matchParentSize()
                  .background(
                    Brush.verticalGradient(
                      colors =
                        listOf(
                          Color.Transparent,
                          MaterialTheme.colorScheme.surfaceContainer,
                        )
                    )
                  )
            )

            Column(
              modifier = Modifier.fillMaxWidth().padding(22.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                shape = RoundedCornerShape(50),
              ) {
                Text(
                  text =
                    when (telemetry.trackingState) {
                      TrackingState.IDLE ->
                        if (uiState.settings.trackingMode == TrackingMode.AUTO) "Auto Armed"
                        else "Manual Mode"
                      TrackingState.MONITORING_FOR_SLEEP -> "Detecting Sleep Onset"
                      TrackingState.TRACKING ->
                        "Stage: ${telemetry.currentEstimatedStage?.label ?: "Light"}"
                      TrackingState.SYNCING -> "Syncing to Health Connect"
                    },
                  style = MaterialTheme.typography.labelMedium,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
              }

              Text(
                text =
                  when (telemetry.trackingState) {
                    TrackingState.IDLE -> "Ready for Tonight"
                    TrackingState.MONITORING_FOR_SLEEP -> "Listening..."
                    TrackingState.TRACKING -> formatElapsedTime(telemetry.elapsedSeconds)
                    TrackingState.SYNCING -> "Saving Session"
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
                color = MaterialTheme.colorScheme.onSurface,
              )

              Text(
                text =
                  when (telemetry.trackingState) {
                    TrackingState.IDLE ->
                      if (uiState.settings.trackingMode == TrackingMode.AUTO) {
                        "Starts automatically after 10 minutes of stillness during bedtime."
                      } else {
                        "Tap Start Sleep below when you are ready to rest."
                      }
                    TrackingState.MONITORING_FOR_SLEEP ->
                      "Stillness: ${telemetry.stillnessMinutesProgress}/${SleepStageClassifier.AUTO_START_STILLNESS_MINUTES} min (bedtime 8 PM–6 AM)"
                    TrackingState.TRACKING ->
                      "${telemetry.snoreBurstCount} snore bursts · ${telemetry.liveBlocks.size} sleep stage blocks"
                    TrackingState.SYNCING ->
                      "Merging consecutive stages and writing to Health Connect..."
                  },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                  strokeCap = StrokeCap.Round,
                  color = MaterialTheme.colorScheme.primary,
                  trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                  modifier = Modifier.fillMaxWidth().padding(top = 6.dp).height(8.dp),
                )
              }

              AnimatedVisibility(
                visible =
                  telemetry.trackingState == TrackingState.TRACKING &&
                    telemetry.sustainedMovementMinutesProgress > 0
              ) {
                Text(
                  text =
                    "Wake-up movement detected (${telemetry.sustainedMovementMinutesProgress}/${SleepStageClassifier.AUTO_STOP_MOVEMENT_MINUTES} min)",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.tertiary,
                )
              }
            }
          }
        }

        // Permission callouts styled with M3 ListItem inside tonal Cards
        if (!hasAudioPermission) {
          PermissionListCard(
            icon = Icons.Rounded.MicNone,
            title = "Microphone access needed",
            subtitle = "Real-time acoustic analysis only. No audio is saved.",
            actionText = "Allow",
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            onClick = onRequestAudioPermission,
            testTag = "grant_mic_button",
          )
        }

        if (
          uiState.healthConnectStatus.availability == HealthConnectAvailability.AVAILABLE &&
            !uiState.healthConnectStatus.hasSleepPermissions
        ) {
          PermissionListCard(
            icon = Icons.Rounded.HealthAndSafety,
            title = "Enable Health Connect sync",
            subtitle = "Read & write your sleep stages automatically.",
            actionText = "Grant",
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            onClick = onRequestHealthConnectPermissions,
            testTag = "grant_hc_button",
          )
        }

        // Expressive M3 Hero Button + Official SingleChoiceSegmentedButtonRow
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

        // Live Acoustic & Motion Sensor Fusion Card
        Card(
          shape = MaterialTheme.shapes.large,
          colors =
            CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.surfaceContainer
            ),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(20.dp)) {
            LiveAcousticMonitorBar(
              noiseFloorNormalized = telemetry.noiseFloorNormalized,
              currentAudioNormalized = telemetry.currentAudioNormalized,
              noiseFloorDbfs = telemetry.noiseFloorDbfs,
              currentAudioDbfs = telemetry.currentAudioDbfs,
              isBurstDetected = telemetry.isBurstDetected,
              lastSoundKind = telemetry.lastSoundKind,
              isActive = isTrackingOrMonitoring,
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              TonalMetricTile(
                icon = Icons.Rounded.Sensors,
                label = "Motion Delta",
                value =
                  if (isTrackingOrMonitoring) {
                    String.format(Locale.US, "%.2f m/s²", telemetry.movementMagnitudeDelta)
                  } else {
                    "0.00 m/s²"
                  },
                accent = telemetry.currentEstimatedStage?.stageColor()
                  ?: MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
              )
              TonalMetricTile(
                icon = Icons.Rounded.GraphicEq,
                label = "Sound Spikes",
                value = "${telemetry.burstCount} · ${telemetry.snoreBurstCount} snore",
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
}

@Composable
private fun TonalMetricTile(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    shape = MaterialTheme.shapes.medium,
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Surface(
        color = accent.copy(alpha = 0.16f),
        shape = CircleShape,
        modifier = Modifier.size(34.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(18.dp),
          )
        }
      }
      Column {
        Text(
          text = label,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = value,
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
    }
  }
}

@Composable
private fun PermissionListCard(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  subtitle: String,
  actionText: String,
  containerColor: Color,
  contentColor: Color,
  onClick: () -> Unit,
  testTag: String,
) {
  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = containerColor),
    modifier = Modifier.fillMaxWidth(),
  ) {
    ListItem(
      colors =
        ListItemDefaults.colors(
          containerColor = Color.Transparent,
          headlineColor = contentColor,
          supportingColor = contentColor.copy(alpha = 0.85f),
          leadingIconColor = contentColor,
        ),
      leadingContent = {
        Icon(
          imageVector = icon,
          contentDescription = null,
          modifier = Modifier.size(24.dp),
        )
      },
      headlineContent = {
        Text(text = title, style = MaterialTheme.typography.titleMedium)
      },
      supportingContent = {
        Text(text = subtitle, style = MaterialTheme.typography.bodyMedium)
      },
      trailingContent = {
        FilledTonalButton(
          onClick = onClick,
          modifier = Modifier.testTag(testTag),
        ) {
          Text(actionText)
        }
      },
    )
  }
}

private fun formatElapsedTime(totalSeconds: Long): String {
  val hours = totalSeconds / 3600L
  val minutes = (totalSeconds % 3600L) / 60L
  val secs = totalSeconds % 60L
  return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, secs)
}
