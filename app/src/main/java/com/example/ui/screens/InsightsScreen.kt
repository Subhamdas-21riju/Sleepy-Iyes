package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.healthconnect.HealthConnectAvailability
import com.example.model.SleepSessionSummary
import com.example.ui.SleepUiState
import com.example.ui.components.HypnogramCanvas
import com.example.ui.components.ProportionalStageBar
import com.example.ui.components.WeeklySleepDurationChart
import com.example.ui.components.formatMinutesCompact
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
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun InsightsScreen(
  uiState: SleepUiState,
  onSelectSession: (String) -> Unit,
  onRefreshSessions: () -> Unit,
  onLogSampleNight: () -> Unit,
  onRequestHealthConnectPermissions: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val zoneId = ZoneId.systemDefault()
  val dateFormatter = remember { DateTimeFormatter.ofPattern("EEE, MMM d") }
  val selected = uiState.selectedSession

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
      // Header + Sample Night Debug Action + Refresh
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "Sleep Insights",
            style = MaterialTheme.typography.headlineMedium,
            color = NocturneTextPrimary,
          )
          Text(
            text = "Last 30 days • Health Connect",
            style = MaterialTheme.typography.bodyMedium,
            color = NocturneTextSecondary,
          )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = onRefreshSessions,
            modifier = Modifier.testTag("refresh_insights_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Refresh,
              contentDescription = "Refresh sleep sessions",
              tint = StageRemColor,
              modifier = Modifier.size(22.dp),
            )
          }
        }
      }

      // Debug Action Banner: Log Sample Night
      Surface(
        color = StageDeepColor.copy(alpha = 0.2f),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, StageDeepColor.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
          ) {
            Icon(
              imageVector = Icons.Rounded.Science,
              contentDescription = null,
              tint = StageRemColor,
              modifier = Modifier.size(20.dp),
            )
            Column {
              Text(
                text = "Test Health Connect Sync",
                style = MaterialTheme.typography.labelLarge,
                color = NocturneTextPrimary,
              )
              Text(
                text = "Write & read a realistic 8h sleep cycle",
                style = MaterialTheme.typography.bodyMedium,
                color = NocturneTextSecondary,
              )
            }
          }

          Spacer(modifier = Modifier.width(8.dp))

          Button(
            onClick = onLogSampleNight,
            enabled = !uiState.isLoggingSample,
            colors =
              ButtonDefaults.buttonColors(
                containerColor = StageRemColor,
                contentColor = NocturneBackground,
              ),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier.testTag("log_sample_night_button"),
          ) {
            if (uiState.isLoggingSample) {
              CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = NocturneBackground,
              )
            } else {
              Text("Log Sample Night", style = MaterialTheme.typography.labelLarge)
            }
          }
        }
      }

      if (!uiState.healthConnectStatus.hasSleepPermissions) {
        EmptyInsightsCard(
          title =
            if (uiState.healthConnectStatus.availability == HealthConnectAvailability.AVAILABLE) {
              "Health Connect Access Required"
            } else {
              "Health Connect Unavailable"
            },
          subtitle =
            if (uiState.healthConnectStatus.availability == HealthConnectAvailability.AVAILABLE) {
              "Grant READ_SLEEP & WRITE_SLEEP permissions to inspect sleep stages and wearable history."
            } else {
              "Install or update Google Health Connect on this device to view and sync sleep sessions."
            },
          actionLabel =
            if (uiState.healthConnectStatus.availability == HealthConnectAvailability.AVAILABLE) {
              "Grant Permissions"
            } else null,
          onAction = onRequestHealthConnectPermissions,
        )
      } else if (uiState.isLoadingSessions && uiState.sessions.isEmpty()) {
        Box(
          modifier = Modifier.fillMaxWidth().height(200.dp),
          contentAlignment = Alignment.Center,
        ) {
          CircularProgressIndicator(color = StageRemColor)
        }
      } else if (selected == null) {
        EmptyInsightsCard(
          title = "No Sleep Sessions Yet",
          subtitle =
            "Track a night with Nocturne or tap \"Log Sample Night\" above to preview your Hypnogram and weekly chart.",
          actionLabel = "Log Sample Night",
          onAction = onLogSampleNight,
        )
      } else {
        // Recent Nights Chip Selector
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          items(uiState.sessions, key = { it.id }) { session ->
            val isSelected = session.id == selected.id
            val label = session.endTime.atZone(zoneId).format(dateFormatter)
            FilterChip(
              selected = isSelected,
              onClick = { onSelectSession(session.id) },
              label = { Text(label) },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = StageDeepColor.copy(alpha = 0.45f),
                  selectedLabelColor = NocturneTextPrimary,
                  containerColor = NocturneSurface,
                  labelColor = NocturneTextSecondary,
                ),
            )
          }
        }

        // Hero KPIs: Total Duration & Sleep Efficiency %
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          KpiStatCard(
            icon = Icons.Rounded.Bedtime,
            label = "Total Sleep",
            value = formatMinutesCompact(selected.totalAsleepMinutes),
            subtitle = "In bed ${formatMinutesCompact(selected.totalWindowMinutes)}",
            accentColor = StageRemColor,
            modifier = Modifier.weight(1f),
          )
          KpiStatCard(
            icon = Icons.Rounded.Bolt,
            label = "Sleep Efficiency",
            value = "${selected.sleepEfficiencyPercent}%",
            subtitle = formatSourceName(selected.sourceAppPackage),
            accentColor =
              if (selected.sleepEfficiencyPercent >= 85) StageRemColor else StageAwakeColor,
            modifier = Modifier.weight(1f),
          )
        }

        // Proportional Stage Breakdown Card
        Card(
          shape = MaterialTheme.shapes.medium,
          colors = CardDefaults.cardColors(containerColor = NocturneSurface),
          border = BorderStroke(1.dp, NocturneOutline),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(18.dp)) {
            Text(
              text = "Sleep Architecture",
              style = MaterialTheme.typography.titleLarge,
              color = NocturneTextPrimary,
            )
            Text(
              text = selected.title,
              style = MaterialTheme.typography.bodyMedium,
              color = NocturneTextSecondary,
            )
            Spacer(modifier = Modifier.height(14.dp))
            ProportionalStageBar(session = selected)
          }
        }

        // Hypnogram Card
        Card(
          shape = MaterialTheme.shapes.medium,
          colors = CardDefaults.cardColors(containerColor = NocturneSurface),
          border = BorderStroke(1.dp, NocturneOutline),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(18.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column {
                Text(
                  text = "Hypnogram",
                  style = MaterialTheme.typography.titleLarge,
                  color = NocturneTextPrimary,
                )
                Text(
                  text = "Tap any segment to inspect stage timing",
                  style = MaterialTheme.typography.bodyMedium,
                  color = NocturneTextSecondary,
                )
              }
              Icon(
                imageVector = Icons.Rounded.AutoGraph,
                contentDescription = null,
                tint = StageRemColor,
              )
            }
            Spacer(modifier = Modifier.height(14.dp))
            HypnogramCanvas(
              stages = selected.stages,
              sessionStart = selected.startTime,
              sessionEnd = selected.endTime,
            )
          }
        }

        // Weekly Sleep Duration Bar Chart Card
        Card(
          shape = MaterialTheme.shapes.medium,
          colors = CardDefaults.cardColors(containerColor = NocturneSurface),
          border = BorderStroke(1.dp, NocturneOutline),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(18.dp)) {
            Text(
              text = "7-Day Sleep Duration",
              style = MaterialTheme.typography.titleLarge,
              color = NocturneTextPrimary,
            )
            Text(
              text = "Dashed line marks 8.0h target • Stacked by stage",
              style = MaterialTheme.typography.bodyMedium,
              color = NocturneTextSecondary,
            )
            Spacer(modifier = Modifier.height(14.dp))
            WeeklySleepDurationChart(sessions = uiState.sessions)
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))
    }
  }
}

@Composable
private fun KpiStatCard(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  value: String,
  subtitle: String,
  accentColor: androidx.compose.ui.graphics.Color,
  modifier: Modifier = Modifier,
) {
  Card(
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = NocturneSurface),
    border = BorderStroke(1.dp, NocturneOutline),
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = accentColor,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = label,
          style = MaterialTheme.typography.bodyMedium,
          color = NocturneTextSecondary,
        )
      }
      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = value,
        style =
          MaterialTheme.typography.headlineLarge.copy(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
          ),
        color = NocturneTextPrimary,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = NocturneTextSecondary,
      )
    }
  }
}

@Composable
private fun EmptyInsightsCard(
  title: String,
  subtitle: String,
  actionLabel: String?,
  onAction: () -> Unit,
) {
  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = NocturneSurfaceElevated),
    border = BorderStroke(1.dp, NocturneOutline),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.NightsStay,
        contentDescription = null,
        tint = StageRemColor,
        modifier = Modifier.size(44.dp),
      )
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        color = NocturneTextPrimary,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = NocturneTextSecondary,
      )
      if (actionLabel != null) {
        Spacer(modifier = Modifier.height(4.dp))
        Button(
          onClick = onAction,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = StageRemColor,
              contentColor = NocturneBackground,
            ),
        ) {
          Text(actionLabel)
        }
      }
    }
  }
}

private fun formatSourceName(packageName: String): String {
  return when {
    packageName.contains("nocturne", ignoreCase = true) -> "Source: Nocturne"
    packageName.contains("fitbit", ignoreCase = true) -> "Source: Fitbit"
    packageName.contains("samsung", ignoreCase = true) -> "Source: Samsung Health"
    packageName.contains("google", ignoreCase = true) -> "Source: Google Fit"
    else -> "Source: ${packageName.substringAfterLast('.')}"
  }
}
