package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.healthconnect.HealthConnectAvailability
import com.example.ui.SleepUiState
import com.example.ui.theme.NocturneBackground
import com.example.ui.theme.NocturneOutline
import com.example.ui.theme.NocturneSurface
import com.example.ui.theme.NocturneSurfaceElevated
import com.example.ui.theme.NocturneTextPrimary
import com.example.ui.theme.NocturneTextSecondary
import com.example.ui.theme.StageAwakeColor
import com.example.ui.theme.StageDeepColor
import com.example.ui.theme.StageRemColor
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
  uiState: SleepUiState,
  onRequestHealthConnectPermissions: () -> Unit,
  onInstallOrUpdateHealthConnect: () -> Unit,
  onOpenHealthConnectSettings: () -> Unit,
  onQuickResync: () -> Unit,
  onNoiseSensitivityChanged: (Float) -> Unit,
  onMovementSensitivityChanged: (Float) -> Unit,
  onOpenBatteryOptimizationSettings: () -> Unit,
  onLogSampleNight: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val hcStatus = uiState.healthConnectStatus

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
      Column {
        Text(
          text = "Settings",
          style = MaterialTheme.typography.headlineMedium,
          color = NocturneTextPrimary,
        )
        Text(
          text = "Health Connect, Sensor Calibration & Battery",
          style = MaterialTheme.typography.bodyMedium,
          color = NocturneTextSecondary,
        )
      }

      // 1. Health Connect Integration Card
      Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = NocturneSurface),
        border = BorderStroke(1.dp, NocturneOutline),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.HealthAndSafety,
                contentDescription = null,
                tint = StageRemColor,
              )
              Text(
                text = "Google Health Connect",
                style = MaterialTheme.typography.titleLarge,
                color = NocturneTextPrimary,
              )
            }

            val connected =
              hcStatus.availability == HealthConnectAvailability.AVAILABLE &&
                hcStatus.hasSleepPermissions
            Surface(
              color =
                (if (connected) StageRemColor else StageAwakeColor).copy(alpha = 0.16f),
              shape = RoundedCornerShape(50),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector =
                    if (connected) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                  contentDescription = null,
                  tint = if (connected) StageRemColor else StageAwakeColor,
                  modifier = Modifier.size(14.dp),
                )
                Text(
                  text =
                    when {
                      hcStatus.availability == HealthConnectAvailability.NOT_INSTALLED ->
                        "Not Installed"
                      hcStatus.availability == HealthConnectAvailability.UPDATE_REQUIRED ->
                        "Update Needed"
                      connected -> "Connected"
                      else -> "Permissions Needed"
                    },
                  style = MaterialTheme.typography.labelSmall,
                  color = if (connected) StageRemColor else StageAwakeColor,
                )
              }
            }
          }

          Text(
            text =
              "Reads and writes SleepSessionRecord entries with Awake, Light, Deep, and REM stages across your connected wearables and apps.",
            style = MaterialTheme.typography.bodyMedium,
            color = NocturneTextSecondary,
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            when (hcStatus.availability) {
              HealthConnectAvailability.AVAILABLE -> {
                if (!hcStatus.hasSleepPermissions) {
                  Button(
                    onClick = onRequestHealthConnectPermissions,
                    colors =
                      ButtonDefaults.buttonColors(
                        containerColor = StageRemColor,
                        contentColor = NocturneBackground,
                      ),
                    modifier = Modifier.weight(1f).testTag("settings_grant_hc_button"),
                  ) {
                    Text("Grant Access")
                  }
                } else {
                  FilledTonalButton(
                    onClick = onQuickResync,
                    colors =
                      ButtonDefaults.filledTonalButtonColors(
                        containerColor = StageDeepColor.copy(alpha = 0.35f),
                        contentColor = NocturneTextPrimary,
                      ),
                    modifier = Modifier.weight(1f).testTag("quick_resync_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Refresh,
                      contentDescription = null,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Quick Re-Sync")
                  }
                }

                OutlinedButton(
                  onClick = onOpenHealthConnectSettings,
                  border = BorderStroke(1.dp, NocturneOutline),
                  modifier = Modifier.weight(1f).testTag("open_hc_settings_button"),
                ) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Manage")
                }
              }
              HealthConnectAvailability.NOT_INSTALLED,
              HealthConnectAvailability.UPDATE_REQUIRED -> {
                Button(
                  onClick = onInstallOrUpdateHealthConnect,
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = StageAwakeColor,
                      contentColor = NocturneBackground,
                    ),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text("Install / Update Health Connect")
                }
              }
            }
          }
        }
      }

      // 2. Sensor Fusion Sensitivity Sliders
      Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = NocturneSurface),
        border = BorderStroke(1.dp, NocturneOutline),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
          Text(
            text = "Sensor Fusion Calibration",
            style = MaterialTheme.typography.titleLarge,
            color = NocturneTextPrimary,
          )

          // Noise Burst Threshold Slider
          Column {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.GraphicEq,
                  contentDescription = null,
                  tint = StageRemColor,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = "Noise-Burst Sensitivity",
                  style = MaterialTheme.typography.titleMedium,
                  color = NocturneTextPrimary,
                )
              }
              Text(
                text = "${(uiState.settings.noiseBurstSensitivity * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelMedium,
                color = StageRemColor,
              )
            }
            Text(
              text =
                "Adjusts how strongly acoustic spikes must exceed your adaptive EMA fan/AC noise floor.",
              style = MaterialTheme.typography.bodyMedium,
              color = NocturneTextSecondary,
            )
            Slider(
              value = uiState.settings.noiseBurstSensitivity,
              onValueChange = onNoiseSensitivityChanged,
              valueRange = 0f..1f,
              colors =
                SliderDefaults.colors(
                  thumbColor = StageRemColor,
                  activeTrackColor = StageRemColor,
                  inactiveTrackColor = NocturneSurfaceElevated,
                ),
              modifier = Modifier.testTag("noise_sensitivity_slider"),
            )
          }

          // Movement Auto-Start Sensitivity Slider
          Column {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Sensors,
                  contentDescription = null,
                  tint = StageDeepColor,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = "Movement Auto-Start Sensitivity",
                  style = MaterialTheme.typography.titleMedium,
                  color = NocturneTextPrimary,
                )
              }
              Text(
                text = "${(uiState.settings.movementAutoStartSensitivity * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelMedium,
                color = StageRemColor,
              )
            }
            Text(
              text =
                "Controls stillness tolerance during the 10-minute Auto-Start window.",
              style = MaterialTheme.typography.bodyMedium,
              color = NocturneTextSecondary,
            )
            Slider(
              value = uiState.settings.movementAutoStartSensitivity,
              onValueChange = onMovementSensitivityChanged,
              valueRange = 0f..1f,
              colors =
                SliderDefaults.colors(
                  thumbColor = StageRemColor,
                  activeTrackColor = StageDeepColor,
                  inactiveTrackColor = NocturneSurfaceElevated,
                ),
              modifier = Modifier.testTag("movement_sensitivity_slider"),
            )
          }
        }
      }

      // 3. Battery Optimization Card
      Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = NocturneSurface),
        border =
          BorderStroke(
            1.dp,
            if (uiState.isBatteryUnrestricted) NocturneOutline
            else StageAwakeColor.copy(alpha = 0.55f),
          ),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.BatteryChargingFull,
                contentDescription = null,
                tint = if (uiState.isBatteryUnrestricted) StageRemColor else StageAwakeColor,
              )
              Text(
                text = "Overnight Battery Mode",
                style = MaterialTheme.typography.titleLarge,
                color = NocturneTextPrimary,
              )
            }
            Text(
              text = if (uiState.isBatteryUnrestricted) "Unrestricted" else "Optimized",
              style = MaterialTheme.typography.labelMedium,
              color = if (uiState.isBatteryUnrestricted) StageRemColor else StageAwakeColor,
            )
          }

          Text(
            text =
              if (uiState.isBatteryUnrestricted) {
                "Battery optimization is set to Unrestricted so Android won't pause Nocturne's overnight sensor service."
              } else {
                "Set Battery usage to \"Unrestricted\" so Android doesn't terminate the microphone foreground service with the screen off."
              },
            style = MaterialTheme.typography.bodyMedium,
            color = NocturneTextSecondary,
          )

          FilledTonalButton(
            onClick = onOpenBatteryOptimizationSettings,
            colors =
              ButtonDefaults.filledTonalButtonColors(
                containerColor =
                  (if (uiState.isBatteryUnrestricted) StageDeepColor else StageAwakeColor)
                    .copy(alpha = 0.25f),
                contentColor = NocturneTextPrimary,
              ),
            modifier = Modifier.fillMaxWidth().testTag("battery_optimization_button"),
          ) {
            Text(
              if (uiState.isBatteryUnrestricted) "Review Battery Settings"
              else "Set Battery to Unrestricted"
            )
          }
        }
      }

      // 4. Developer / Verification Action Card
      Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = NocturneSurface),
        border = BorderStroke(1.dp, NocturneOutline),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Science,
              contentDescription = null,
              tint = StageRemColor,
            )
            Text(
              text = "Health Connect Verification",
              style = MaterialTheme.typography.titleLarge,
              color = NocturneTextPrimary,
            )
          }
          Text(
            text =
              "Immediately write and reload a realistic 8-hour sleep cycle with Awake, Light, Deep, and REM stage blocks.",
            style = MaterialTheme.typography.bodyMedium,
            color = NocturneTextSecondary,
          )
          OutlinedButton(
            onClick = onLogSampleNight,
            enabled = !uiState.isLoggingSample,
            border = BorderStroke(1.dp, StageRemColor.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth().testTag("settings_log_sample_night_button"),
          ) {
            Text("Log Sample Night", color = StageRemColor)
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))
    }
  }
}
