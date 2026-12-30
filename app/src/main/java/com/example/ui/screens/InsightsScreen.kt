package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.healthconnect.HealthConnectAvailability
import com.example.ui.SleepUiState
import com.example.ui.components.HypnogramCanvas
import com.example.ui.components.ProportionalStageBar
import com.example.ui.components.WeeklySleepDurationChart
import com.example.ui.components.formatMinutesCompact
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.StageAwakeColor
import com.example.ui.theme.StageRemColor
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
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
              text = "Sleep Insights",
              style = MaterialTheme.typography.headlineMedium,
            )
            Text(
              text = "Last 30 days · Health Connect",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        },
        actions = {
          FilledTonalButton(
            onClick = onLogSampleNight,
            enabled = !uiState.isLoggingSample,
            modifier = Modifier.padding(end = 6.dp).testTag("log_sample_night_button"),
          ) {
            if (uiState.isLoggingSample) {
              CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
              )
            } else {
              Icon(
                imageVector = Icons.Rounded.Science,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Log Sample Night")
            }
          }

          FilledTonalIconButton(
            onClick = onRefreshSessions,
            modifier = Modifier.padding(end = 8.dp).testTag("refresh_insights_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Refresh,
              contentDescription = "Refresh sleep sessions",
            )
          }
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
        if (!uiState.healthConnectStatus.hasSleepPermissions) {
          EmptyInsightsCard(
            title =
              if (uiState.healthConnectStatus.availability == HealthConnectAvailability.AVAILABLE) {
                "Connect Health Connect"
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
            CircularProgressIndicator()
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
          // Recent Nights M3 FilterChip Row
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
                leadingIcon =
                  if (isSelected) {
                    {
                      Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(FilterChipDefaults.IconSize),
                      )
                    }
                  } else null,
                label = { Text(label) },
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
              containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
              accentColor = MaterialTheme.colorScheme.primary,
              modifier = Modifier.weight(1f),
            )
            KpiStatCard(
              icon = Icons.Rounded.Bolt,
              label = "Sleep Efficiency",
              value = "${selected.sleepEfficiencyPercent}%",
              subtitle = formatSourceName(selected.sourceAppPackage),
              containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
              accentColor =
                if (selected.sleepEfficiencyPercent >= 85) StageRemColor else StageAwakeColor,
              modifier = Modifier.weight(1f),
            )
          }

          // Sleep Architecture Card (Borderless M3 tonal surface)
          Card(
            shape = MaterialTheme.shapes.large,
            colors =
              CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
              ),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(20.dp)) {
              Text(
                text = "Sleep Architecture",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = selected.title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(modifier = Modifier.height(16.dp))
              ProportionalStageBar(session = selected)
            }
          }

          // Hypnogram Card
          Card(
            shape = MaterialTheme.shapes.large,
            colors =
              CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
              ),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(20.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column {
                  Text(
                    text = "Hypnogram",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text = "Tap any stage band to inspect timing",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Icon(
                  imageVector = Icons.Rounded.AutoGraph,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
              Spacer(modifier = Modifier.height(16.dp))
              HypnogramCanvas(
                stages = selected.stages,
                sessionStart = selected.startTime,
                sessionEnd = selected.endTime,
              )
            }
          }

          // Weekly Sleep Duration Bar Chart Card
          Card(
            shape = MaterialTheme.shapes.large,
            colors =
              CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
              ),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(20.dp)) {
              Text(
                text = "7-Day Sleep Duration",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = "Dashed line marks 8.0h target · Stacked by stage",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(modifier = Modifier.height(16.dp))
              WeeklySleepDurationChart(sessions = uiState.sessions)
            }
          }
        }

        Spacer(modifier = Modifier.height(8.dp))
      }
    }
  }
}

@Composable
private fun KpiStatCard(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  value: String,
  subtitle: String,
  containerColor: Color,
  accentColor: Color,
  modifier: Modifier = Modifier,
) {
  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = containerColor),
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(18.dp)) {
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
          color = MaterialTheme.colorScheme.onSurfaceVariant,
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
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
    shape = MaterialTheme.shapes.extraLarge,
    colors =
      CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
      ),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.NightsStay,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(48.dp),
      )
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (actionLabel != null) {
        Spacer(modifier = Modifier.height(4.dp))
        Button(onClick = onAction) {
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
