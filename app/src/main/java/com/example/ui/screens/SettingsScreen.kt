package com.example.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.healthconnect.HealthConnectAvailability
import com.example.ui.SleepUiState
import kotlin.math.roundToInt

/**
 * Pixel / Android 16 Material 3 Settings screen using LargeTopAppBar, section labels,
 * and grouped borderless surfaceContainer Cards with Material 3 ListItems.
 */
@OptIn(ExperimentalMaterial3Api::class)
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
  val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

  Scaffold(
    modifier = modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
    topBar = {
      LargeTopAppBar(
        windowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        title = { Text("Settings") },
        colors =
          TopAppBarDefaults.largeTopAppBarColors(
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
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Section: Health Connect
        SettingsSectionHeader("Google Health Connect")
        Card(
          shape = MaterialTheme.shapes.large,
          colors =
            CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.surfaceContainer
            ),
          modifier = Modifier.fillMaxWidth(),
        ) {
          val connected =
            hcStatus.availability == HealthConnectAvailability.AVAILABLE &&
              hcStatus.hasSleepPermissions

          ListItem(
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            leadingContent = {
              Icon(
                imageVector = Icons.Rounded.HealthAndSafety,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
            },
            headlineContent = { Text("Connection Status") },
            supportingContent = {
              Text(
                when {
                  hcStatus.availability == HealthConnectAvailability.NOT_INSTALLED ->
                    "Health Connect is not installed on this device"
                  hcStatus.availability == HealthConnectAvailability.UPDATE_REQUIRED ->
                    "Health Connect requires an update"
                  connected -> "Synced · READ_SLEEP & WRITE_SLEEP granted"
                  else -> "Grant permissions to sync sleep stages"
                }
              )
            },
            trailingContent = {
              Surface(
                color =
                  if (connected) MaterialTheme.colorScheme.secondaryContainer
                  else MaterialTheme.colorScheme.tertiaryContainer,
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
                    tint =
                      if (connected) MaterialTheme.colorScheme.onSecondaryContainer
                      else MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(14.dp),
                  )
                  Text(
                    text = if (connected) "Active" else "Setup",
                    style = MaterialTheme.typography.labelSmall,
                    color =
                      if (connected) MaterialTheme.colorScheme.onSecondaryContainer
                      else MaterialTheme.colorScheme.onTertiaryContainer,
                  )
                }
              }
            },
          )

          HorizontalDivider(
            modifier = Modifier.padding(horizontal = 16.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
          )

          when (hcStatus.availability) {
            HealthConnectAvailability.AVAILABLE -> {
              if (!hcStatus.hasSleepPermissions) {
                ListItem(
                  colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                  headlineContent = { Text("Sleep Data Permissions") },
                  supportingContent = { Text("Allow reading & writing sleep stages") },
                  trailingContent = {
                    Button(
                      onClick = onRequestHealthConnectPermissions,
                      modifier = Modifier.testTag("settings_grant_hc_button"),
                    ) {
                      Text("Grant")
                    }
                  },
                )
              } else {
                ListItem(
                  colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                  leadingContent = {
                    Icon(imageVector = Icons.Rounded.Refresh, contentDescription = null)
                  },
                  headlineContent = { Text("Quick Re-Sync") },
                  supportingContent = { Text("Pull latest wearable and app sleep sessions") },
                  modifier =
                    Modifier
                      .clickable(onClick = onQuickResync)
                      .testTag("quick_resync_button"),
                )
              }

              HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
              )

              ListItem(
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                leadingContent = {
                  Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                  )
                },
                headlineContent = { Text("Manage in Health Connect") },
                supportingContent = { Text("Open system permissions and connected sources") },
                modifier =
                  Modifier
                    .clickable(onClick = onOpenHealthConnectSettings)
                    .testTag("open_hc_settings_button"),
              )
            }

            HealthConnectAvailability.NOT_INSTALLED,
            HealthConnectAvailability.UPDATE_REQUIRED -> {
              ListItem(
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                headlineContent = { Text("Install or Update Health Connect") },
                trailingContent = {
                  Button(onClick = onInstallOrUpdateHealthConnect) {
                    Text("Open Play Store")
                  }
                },
              )
            }
          }
        }

        // Section: Sensor Fusion Calibration
        SettingsSectionHeader("Sensor Calibration")
        Card(
          shape = MaterialTheme.shapes.large,
          colors =
            CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.surfaceContainer
            ),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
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
                  imageVector = Icons.Rounded.GraphicEq,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                  text = "Noise-Burst Sensitivity",
                  style = MaterialTheme.typography.titleMedium,
                )
              }
              Text(
                text = "${(uiState.settings.noiseBurstSensitivity * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            Text(
              text = "Threshold above your adaptive EMA ambient noise floor",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(top = 4.dp),
            )
            Slider(
              value = uiState.settings.noiseBurstSensitivity,
              onValueChange = onNoiseSensitivityChanged,
              valueRange = 0f..1f,
              modifier = Modifier.testTag("noise_sensitivity_slider"),
            )
          }

          HorizontalDivider(
            modifier = Modifier.padding(horizontal = 16.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
          )

          Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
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
                  imageVector = Icons.Rounded.Sensors,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.secondary,
                )
                Text(
                  text = "Movement Auto-Start",
                  style = MaterialTheme.typography.titleMedium,
                )
              }
              Text(
                text = "${(uiState.settings.movementAutoStartSensitivity * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary,
              )
            }
            Text(
              text = "Stillness tolerance for 10-minute automatic sleep detection",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(top = 4.dp),
            )
            Slider(
              value = uiState.settings.movementAutoStartSensitivity,
              onValueChange = onMovementSensitivityChanged,
              valueRange = 0f..1f,
              modifier = Modifier.testTag("movement_sensitivity_slider"),
            )
          }
        }

        // Section: Overnight Reliability & Debug
        SettingsSectionHeader("Reliability & Testing")
        Card(
          shape = MaterialTheme.shapes.large,
          colors =
            CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.surfaceContainer
            ),
          modifier = Modifier.fillMaxWidth(),
        ) {
          ListItem(
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            leadingContent = {
              Icon(
                imageVector = Icons.Rounded.BatteryChargingFull,
                contentDescription = null,
                tint =
                  if (uiState.isBatteryUnrestricted) MaterialTheme.colorScheme.secondary
                  else MaterialTheme.colorScheme.tertiary,
              )
            },
            headlineContent = { Text("Battery Optimization") },
            supportingContent = {
              Text(
                if (uiState.isBatteryUnrestricted) {
                  "Unrestricted · Overnight tracking protected"
                } else {
                  "Set to Unrestricted so OS keeps mic service alive overnight"
                }
              )
            },
            trailingContent = {
              FilledTonalButton(
                onClick = onOpenBatteryOptimizationSettings,
                modifier = Modifier.testTag("battery_optimization_button"),
              ) {
                Text(if (uiState.isBatteryUnrestricted) "Review" else "Allow")
              }
            },
          )

          HorizontalDivider(
            modifier = Modifier.padding(horizontal = 16.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
          )

          ListItem(
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            leadingContent = {
              Icon(
                imageVector = Icons.Rounded.Science,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
            },
            headlineContent = { Text("Log Sample Night") },
            supportingContent = {
              Text("Write and read a realistic 8-hour sleep cycle with Health Connect")
            },
            trailingContent = {
              FilledTonalButton(
                onClick = onLogSampleNight,
                enabled = !uiState.isLoggingSample,
                modifier = Modifier.testTag("settings_log_sample_night_button"),
              ) {
                Text("Log 8h")
              }
            },
          )
        }

        Spacer(modifier = Modifier.height(12.dp))
      }
    }
  }
}

@Composable
private fun SettingsSectionHeader(title: String) {
  Text(
    text = title,
    style = MaterialTheme.typography.labelLarge,
    color = MaterialTheme.colorScheme.primary,
    modifier = Modifier.padding(start = 12.dp, top = 6.dp),
  )
}
