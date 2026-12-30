package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.healthconnect.HealthConnectRepository
import com.example.model.TrackingState
import com.example.ui.SleepUiState
import com.example.ui.SleepViewModel
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InsightsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.NocturneBackground
import com.example.ui.theme.NocturneSurface
import com.example.ui.theme.NocturneSurfaceElevated
import com.example.ui.theme.NocturneTextPrimary
import com.example.ui.theme.NocturneTextSecondary
import com.example.ui.theme.NocturneTheme
import com.example.ui.theme.StageRemColor

enum class NocturneTab(
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
) {
  TRACK("Track", Icons.Rounded.Bedtime, Icons.Outlined.Bedtime, "nav_track"),
  INSIGHTS("Insights", Icons.Rounded.AutoGraph, Icons.Outlined.AutoGraph, "nav_insights"),
  SETTINGS("Settings", Icons.Rounded.Tune, Icons.Outlined.Tune, "nav_settings"),
}

class MainActivity : ComponentActivity() {
  private val viewModel: SleepViewModel by viewModels {
    val app = application as NocturneApplication
    SleepViewModel.factory(app, app.container)
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(NocturneBackground.toArgb()),
      navigationBarStyle = SystemBarStyle.dark(NocturneSurface.toArgb()),
    )
    setContent {
      NocturneTheme {
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
        NocturneAppShell(
          uiState = uiState,
          viewModel = viewModel,
          onOpenBatterySettings = ::openBatteryOptimizationSettings,
          onInstallOrUpdateHealthConnect = ::openHealthConnectInstall,
          onOpenHealthConnectSettings = ::openHealthConnectSettings,
        )
      }
    }
  }

  override fun onResume() {
    super.onResume()
    viewModel.refreshHealthConnect()
    viewModel.refreshBatteryOptimizationStatus()
  }

  private fun openBatteryOptimizationSettings() {
    val batteryIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
    val fallbackIntent =
      Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", packageName, null)
      }
    runCatching { startActivity(batteryIntent) }
      .onFailure { runCatching { startActivity(fallbackIntent) } }
  }

  private fun openHealthConnectInstall() {
    val repo = (application as NocturneApplication).container.healthConnectRepository
    runCatching { startActivity(repo.buildInstallOrUpdateIntent()) }
  }

  private fun openHealthConnectSettings() {
    val repo = (application as NocturneApplication).container.healthConnectRepository
    runCatching { startActivity(repo.buildHealthConnectSettingsIntent()) }
  }
}

@Composable
private fun NocturneAppShell(
  uiState: SleepUiState,
  viewModel: SleepViewModel,
  onOpenBatterySettings: () -> Unit,
  onInstallOrUpdateHealthConnect: () -> Unit,
  onOpenHealthConnectSettings: () -> Unit,
) {
  val context = LocalContext.current
  var selectedTab by rememberSaveable { mutableStateOf(NocturneTab.TRACK) }
  val snackbarHostState = remember { SnackbarHostState() }

  var hasAudioPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
        PackageManager.PERMISSION_GRANTED
    )
  }

  val runtimePermissionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
      val audioGranted =
        results[Manifest.permission.RECORD_AUDIO]
          ?: (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED)
      hasAudioPermission = audioGranted
      if (audioGranted) {
        viewModel.startTracking()
      }
    }

  val audioOnlyLauncher =
    rememberLauncherForActivityResult(contract = ActivityResultContracts.RequestPermission()) {
      granted ->
      hasAudioPermission = granted
    }

  val healthConnectPermissionLauncher =
    rememberLauncherForActivityResult(
      contract = PermissionController.createRequestPermissionResultContract()
    ) {
      viewModel.refreshHealthConnect()
    }

  fun launchStartTrackingWithPermissions() {
    val requiredPerms = buildList {
      add(Manifest.permission.RECORD_AUDIO)
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        add(Manifest.permission.POST_NOTIFICATIONS)
      }
    }
    val allGranted =
      requiredPerms.all {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
      }
    if (allGranted) {
      hasAudioPermission = true
      viewModel.startTracking()
    } else {
      runtimePermissionLauncher.launch(requiredPerms.toTypedArray())
    }
  }

  LaunchedEffect(uiState.feedbackMessage) {
    val msg = uiState.feedbackMessage
    if (!msg.isNullOrBlank()) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearFeedbackMessage()
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavigationRail = maxWidth >= 600.dp

    Scaffold(
      containerColor = NocturneBackground,
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      bottomBar = {
        if (!useNavigationRail) {
          NavigationBar(containerColor = NocturneSurface) {
            NocturneTab.entries.forEach { tab ->
              val isSelected = selectedTab == tab
              NavigationBarItem(
                selected = isSelected,
                onClick = { selectedTab = tab },
                icon = {
                  Icon(
                    imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tab.label,
                  )
                },
                label = { Text(tab.label) },
                colors =
                  NavigationBarItemDefaults.colors(
                    selectedIconColor = StageRemColor,
                    selectedTextColor = NocturneTextPrimary,
                    indicatorColor = NocturneSurfaceElevated,
                    unselectedIconColor = NocturneTextSecondary,
                    unselectedTextColor = NocturneTextSecondary,
                  ),
                modifier = Modifier.testTag(tab.testTag),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (useNavigationRail) {
          NavigationRail(containerColor = NocturneSurface) {
            NocturneTab.entries.forEach { tab ->
              val isSelected = selectedTab == tab
              NavigationRailItem(
                selected = isSelected,
                onClick = { selectedTab = tab },
                icon = {
                  Icon(
                    imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tab.label,
                  )
                },
                label = { Text(tab.label) },
                colors =
                  NavigationRailItemDefaults.colors(
                    selectedIconColor = StageRemColor,
                    selectedTextColor = NocturneTextPrimary,
                    indicatorColor = NocturneSurfaceElevated,
                    unselectedIconColor = NocturneTextSecondary,
                    unselectedTextColor = NocturneTextSecondary,
                  ),
                modifier = Modifier.testTag(tab.testTag),
              )
            }
          }
        }

        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
          when (selectedTab) {
            NocturneTab.TRACK -> {
              HomeScreen(
                uiState = uiState,
                hasAudioPermission = hasAudioPermission,
                onToggleTracking = {
                  val state = uiState.telemetry.trackingState
                  if (
                    state == TrackingState.TRACKING ||
                      state == TrackingState.MONITORING_FOR_SLEEP
                  ) {
                    viewModel.stopTracking()
                  } else {
                    launchStartTrackingWithPermissions()
                  }
                },
                onModeSelected = viewModel::setTrackingMode,
                onRequestHealthConnectPermissions = {
                  healthConnectPermissionLauncher.launch(
                    HealthConnectRepository.REQUIRED_PERMISSIONS
                  )
                },
                onRequestAudioPermission = {
                  audioOnlyLauncher.launch(Manifest.permission.RECORD_AUDIO)
                },
              )
            }
            NocturneTab.INSIGHTS -> {
              InsightsScreen(
                uiState = uiState,
                onSelectSession = viewModel::selectSession,
                onRefreshSessions = viewModel::refreshHealthConnect,
                onLogSampleNight = viewModel::logSampleNight,
                onRequestHealthConnectPermissions = {
                  healthConnectPermissionLauncher.launch(
                    HealthConnectRepository.REQUIRED_PERMISSIONS
                  )
                },
              )
            }
            NocturneTab.SETTINGS -> {
              SettingsScreen(
                uiState = uiState,
                onRequestHealthConnectPermissions = {
                  healthConnectPermissionLauncher.launch(
                    HealthConnectRepository.REQUIRED_PERMISSIONS
                  )
                },
                onInstallOrUpdateHealthConnect = onInstallOrUpdateHealthConnect,
                onOpenHealthConnectSettings = onOpenHealthConnectSettings,
                onQuickResync = viewModel::refreshHealthConnect,
                onNoiseSensitivityChanged = viewModel::setNoiseBurstSensitivity,
                onMovementSensitivityChanged = viewModel::setMovementAutoStartSensitivity,
                onOpenBatteryOptimizationSettings = onOpenBatterySettings,
                onLogSampleNight = viewModel::logSampleNight,
              )
            }
          }
        }
      }
    }
  }
}
