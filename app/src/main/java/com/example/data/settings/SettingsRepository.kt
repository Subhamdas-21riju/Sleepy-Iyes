package com.example.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.TrackingMode
import com.example.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.nocturneDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "nocturne_settings")

class SettingsRepository(private val context: Context) {
  private object Keys {
    val TRACKING_MODE = stringPreferencesKey("tracking_mode")
    val NOISE_BURST_SENSITIVITY = floatPreferencesKey("noise_burst_sensitivity")
    val MOVEMENT_AUTO_START_SENSITIVITY = floatPreferencesKey("movement_auto_start_sensitivity")
  }

  val settingsFlow: Flow<UserSettings> =
    context.nocturneDataStore.data.map { prefs ->
      val modeName = prefs[Keys.TRACKING_MODE] ?: TrackingMode.MANUAL.name
      val mode =
        runCatching { TrackingMode.valueOf(modeName) }.getOrDefault(TrackingMode.MANUAL)
      UserSettings(
        trackingMode = mode,
        noiseBurstSensitivity = prefs[Keys.NOISE_BURST_SENSITIVITY] ?: 0.55f,
        movementAutoStartSensitivity = prefs[Keys.MOVEMENT_AUTO_START_SENSITIVITY] ?: 0.55f,
      )
    }

  suspend fun setTrackingMode(mode: TrackingMode) {
    context.nocturneDataStore.edit { prefs -> prefs[Keys.TRACKING_MODE] = mode.name }
  }

  suspend fun setNoiseBurstSensitivity(value: Float) {
    context.nocturneDataStore.edit { prefs ->
      prefs[Keys.NOISE_BURST_SENSITIVITY] = value.coerceIn(0f, 1f)
    }
  }

  suspend fun setMovementAutoStartSensitivity(value: Float) {
    context.nocturneDataStore.edit { prefs ->
      prefs[Keys.MOVEMENT_AUTO_START_SENSITIVITY] = value.coerceIn(0f, 1f)
    }
  }
}
