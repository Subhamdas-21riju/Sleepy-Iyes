package com.example.ui

import android.app.Application
import android.content.Context
import android.os.PowerManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.healthconnect.HealthConnectAvailability
import com.example.data.healthconnect.HealthConnectStatus
import com.example.model.LiveTelemetry
import com.example.model.SleepSessionSummary
import com.example.model.TrackingMode
import com.example.model.UserSettings
import com.example.service.SleepTrackingService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SleepUiState(
  val telemetry: LiveTelemetry = LiveTelemetry(),
  val settings: UserSettings = UserSettings(),
  val healthConnectStatus: HealthConnectStatus = HealthConnectStatus(),
  val sessions: List<SleepSessionSummary> = emptyList(),
  val selectedSessionId: String? = null,
  val isLoadingSessions: Boolean = false,
  val isLoggingSample: Boolean = false,
  val isBatteryUnrestricted: Boolean = false,
  val feedbackMessage: String? = null,
) {
  val selectedSession: SleepSessionSummary?
    get() = sessions.firstOrNull { it.id == selectedSessionId } ?: sessions.firstOrNull()
}

class SleepViewModel(
  private val application: Application,
  private val container: AppContainer,
) : ViewModel() {

  private val _uiState = MutableStateFlow(SleepUiState())
  val uiState: StateFlow<SleepUiState> = _uiState.asStateFlow()

  init {
    viewModelScope.launch {
      container.sleepTrackingCoordinator.telemetry.collect { telemetry ->
        _uiState.update { state ->
          val nextFeedback = telemetry.lastSyncMessage ?: state.feedbackMessage
          state.copy(telemetry = telemetry, feedbackMessage = nextFeedback)
        }
      }
    }

    viewModelScope.launch {
      container.settingsRepository.settingsFlow.collect { settings ->
        _uiState.update { it.copy(settings = settings) }
      }
    }

    viewModelScope.launch {
      container.sleepTrackingCoordinator.sessionsUpdatedEvents.collect {
        refreshHealthConnect()
      }
    }

    refreshHealthConnect()
    refreshBatteryOptimizationStatus()
  }

  fun refreshHealthConnect() {
    viewModelScope.launch {
      _uiState.update { it.copy(isLoadingSessions = true) }
      val status = container.healthConnectRepository.checkStatus()
      val sessions =
        if (status.availability == HealthConnectAvailability.AVAILABLE && status.hasSleepPermissions) {
          container.healthConnectRepository.readSleepSessions(days = 30).getOrDefault(emptyList())
        } else {
          emptyList()
        }

      _uiState.update { state ->
        val currentSelectionStillValid =
          state.selectedSessionId != null && sessions.any { it.id == state.selectedSessionId }
        state.copy(
          healthConnectStatus = status,
          sessions = sessions,
          selectedSessionId =
            if (currentSelectionStillValid) state.selectedSessionId
            else sessions.firstOrNull()?.id,
          isLoadingSessions = false,
        )
      }
    }
  }

  fun refreshBatteryOptimizationStatus() {
    val pm = application.getSystemService(Context.POWER_SERVICE) as PowerManager
    val unrestricted = pm.isIgnoringBatteryOptimizations(application.packageName)
    _uiState.update { it.copy(isBatteryUnrestricted = unrestricted) }
  }

  fun selectSession(sessionId: String) {
    _uiState.update { it.copy(selectedSessionId = sessionId) }
  }

  fun setTrackingMode(mode: TrackingMode) {
    viewModelScope.launch { container.settingsRepository.setTrackingMode(mode) }
  }

  fun setNoiseBurstSensitivity(value: Float) {
    viewModelScope.launch { container.settingsRepository.setNoiseBurstSensitivity(value) }
  }

  fun setMovementAutoStartSensitivity(value: Float) {
    viewModelScope.launch { container.settingsRepository.setMovementAutoStartSensitivity(value) }
  }

  fun startTracking() {
    SleepTrackingService.start(application)
  }

  fun stopTracking() {
    SleepTrackingService.stop(application)
  }

  fun logSampleNight() {
    viewModelScope.launch {
      _uiState.update { it.copy(isLoggingSample = true) }
      val result = container.healthConnectRepository.logSampleNight()
      result.fold(
        onSuccess = { sample ->
          refreshHealthConnect()
          _uiState.update {
            it.copy(
              isLoggingSample = false,
              selectedSessionId = sample.id,
              feedbackMessage = "Logged 8h sample night to Health Connect",
            )
          }
        },
        onFailure = { error ->
          _uiState.update {
            it.copy(
              isLoggingSample = false,
              feedbackMessage =
                error.message ?: "Grant Health Connect permissions to log sample night",
            )
          }
        },
      )
    }
  }

  fun clearFeedbackMessage() {
    container.sleepTrackingCoordinator.clearSyncMessage()
    _uiState.update { it.copy(feedbackMessage = null) }
  }

  companion object {
    fun factory(application: Application, container: AppContainer): ViewModelProvider.Factory {
      return object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
          return SleepViewModel(application, container) as T
        }
      }
    }
  }
}
