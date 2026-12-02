package dev.makkii.speedvolume.ui

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.makkii.speedvolume.SpeedVolumeApplication
import dev.makkii.speedvolume.audio.AudioRouteState
import dev.makkii.speedvolume.data.GainPreset
import dev.makkii.speedvolume.data.ResponseSpeed
import dev.makkii.speedvolume.data.SpeedVolumeSettings
import dev.makkii.speedvolume.service.RuntimeTelemetry
import dev.makkii.speedvolume.service.SpeedVolumeService
import dev.makkii.speedvolume.system.PowerUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class SystemChecks(
    val locationGranted: Boolean = false,
    val notificationGranted: Boolean = true,
    val ignoringBatteryOptimizations: Boolean = false,
)

data class MainUiState(
    val settings: SpeedVolumeSettings = SpeedVolumeSettings(),
    val route: AudioRouteState = AudioRouteState(),
    val telemetry: RuntimeTelemetry = RuntimeTelemetry(),
    val checks: SystemChecks = SystemChecks(),
    val simulatedSpeedKmh: Float? = null,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as SpeedVolumeApplication
    private val checksFlow = MutableStateFlow(readSystemChecks())
    private val simSpeedFlow = MutableStateFlow<Float?>(null)

    val uiState: StateFlow<MainUiState> = combine(
        app.settingsRepository.settings,
        app.audioRouteMonitor.state,
        SpeedVolumeService.telemetry,
        checksFlow,
        simSpeedFlow,
    ) { settings, route, telemetry, checks, sim ->
        MainUiState(
            settings = settings,
            route = route,
            telemetry = telemetry,
            checks = checks,
            simulatedSpeedKmh = sim,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState(
            settings = app.settingsRepository.settings.value,
            route = app.audioRouteMonitor.state.value,
            telemetry = SpeedVolumeService.telemetry.value,
            checks = readSystemChecks(),
        ),
    )

    fun refreshSystemState() {
        app.audioRouteMonitor.refresh()
        checksFlow.value = readSystemChecks()
        if (checksFlow.value.locationGranted) SpeedVolumeService.refreshForegroundType(app)
    }

    fun setMasterEnabled(enabled: Boolean) {
        app.settingsRepository.update { it.copy(enabled = enabled) }
        if (enabled) {
            SpeedVolumeService.start(app)
        } else {
            simSpeedFlow.value = null
            SpeedVolumeService.stop(app)
        }
    }

    fun applyPreset(preset: GainPreset) {
        app.settingsRepository.update {
            it.copy(minGainDb = preset.minGainDb, maxGainDb = preset.maxGainDb)
        }
    }

    fun setMinSpeed(kmh: Float) = app.settingsRepository.update { it.copy(minSpeedKmh = kmh) }
    fun setMaxSpeed(kmh: Float) = app.settingsRepository.update { it.copy(maxSpeedKmh = kmh) }
    fun setMinGainDb(db: Float) = app.settingsRepository.update { it.copy(minGainDb = db) }
    fun setMaxGainDb(db: Float) = app.settingsRepository.update { it.copy(maxGainDb = db) }
    fun setResponseSpeed(speed: ResponseSpeed) = app.settingsRepository.update { it.copy(responseSpeed = speed) }
    fun setTunnelBridgeEnabled(enabled: Boolean) = app.settingsRepository.update { it.copy(tunnelBridgeEnabled = enabled) }
    fun setLimiterEnabled(enabled: Boolean) = app.settingsRepository.update { it.copy(limiterEnabled = enabled) }
    fun setHeadphoneOnlyGuard(enabled: Boolean) = app.settingsRepository.update { it.copy(headphoneOnlyGuard = enabled) }

    fun setSimulatedSpeed(kmh: Float?) {
        simSpeedFlow.value = kmh
        if (kmh != null) {
            SpeedVolumeService.setSimulatedSpeed(app, kmh)
        } else if (app.settingsRepository.settings.value.enabled) {
            SpeedVolumeService.setSimulatedSpeed(app, null)
        } else {
            SpeedVolumeService.stop(app)
        }
    }

    fun triggerSweepTest() {
        SpeedVolumeService.triggerSweepTest(app)
    }

    private fun readSystemChecks(): SystemChecks {
        val fine = ContextCompat.checkSelfPermission(
            app, Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            app, Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val notif = if (Build.VERSION.SDK_INT >= 33) {
            ContextCompat.checkSelfPermission(
                app, Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        return SystemChecks(
            locationGranted = fine || coarse,
            notificationGranted = notif,
            ignoringBatteryOptimizations = PowerUtils.isIgnoringBatteryOptimizations(app),
        )
    }
}
