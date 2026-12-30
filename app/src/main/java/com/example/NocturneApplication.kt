package com.example

import android.app.Application
import com.example.data.healthconnect.HealthConnectRepository
import com.example.data.settings.SettingsRepository
import com.example.service.SleepTrackingCoordinator

class AppContainer(application: Application) {
  val settingsRepository = SettingsRepository(application)
  val healthConnectRepository = HealthConnectRepository(application)
  val sleepTrackingCoordinator =
    SleepTrackingCoordinator(
      healthConnectRepository = healthConnectRepository,
      settingsRepository = settingsRepository,
    )
}

class NocturneApplication : Application() {
  lateinit var container: AppContainer
    private set

  override fun onCreate() {
    super.onCreate()
    container = AppContainer(this)
  }
}
