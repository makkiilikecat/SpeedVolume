package dev.makkii.speedvolume.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class SettingsRepository(context: Context) {
    private companion object {
        const val PREF_NAME = "speed_volume_prefs"
        const val KEY_ENABLED = "enabled"
        const val KEY_MIN_SPEED = "minSpeedKmh"
        const val KEY_MAX_SPEED = "maxSpeedKmh"
        const val KEY_MIN_GAIN = "minGainDb"
        const val KEY_MAX_GAIN = "maxGainDb"
        const val KEY_RESPONSE = "responseSpeed"
        const val KEY_TUNNEL = "tunnelBridgeEnabled"
        const val KEY_LIMITER = "limiterEnabled"
        const val KEY_HEADPHONE_GUARD = "headphoneOnlyGuard"
    }

    private val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<SpeedVolumeSettings> = _settings.asStateFlow()

    private fun load(): SpeedVolumeSettings {
        val responseName = prefs.getString(KEY_RESPONSE, ResponseSpeed.BALANCED.name)
        val response = ResponseSpeed.entries.firstOrNull { it.name == responseName } ?: ResponseSpeed.BALANCED
        return SpeedVolumeSettings(
            enabled = prefs.getBoolean(KEY_ENABLED, false),
            minSpeedKmh = prefs.getFloat(KEY_MIN_SPEED, 15f),
            maxSpeedKmh = prefs.getFloat(KEY_MAX_SPEED, 95f),
            minGainDb = prefs.getFloat(KEY_MIN_GAIN, -6.0f),
            maxGainDb = prefs.getFloat(KEY_MAX_GAIN, 0.0f),
            responseSpeed = response,
            tunnelBridgeEnabled = prefs.getBoolean(KEY_TUNNEL, true),
            limiterEnabled = prefs.getBoolean(KEY_LIMITER, true),
            headphoneOnlyGuard = prefs.getBoolean(KEY_HEADPHONE_GUARD, true),
        ).normalized()
    }

    fun update(transform: (SpeedVolumeSettings) -> SpeedVolumeSettings) {
        _settings.update { current ->
            transform(current).normalized().also(::save)
        }
    }

    private fun save(s: SpeedVolumeSettings) {
        prefs.edit()
            .putBoolean(KEY_ENABLED, s.enabled)
            .putFloat(KEY_MIN_SPEED, s.minSpeedKmh)
            .putFloat(KEY_MAX_SPEED, s.maxSpeedKmh)
            .putFloat(KEY_MIN_GAIN, s.minGainDb)
            .putFloat(KEY_MAX_GAIN, s.maxGainDb)
            .putString(KEY_RESPONSE, s.responseSpeed.name)
            .putBoolean(KEY_TUNNEL, s.tunnelBridgeEnabled)
            .putBoolean(KEY_LIMITER, s.limiterEnabled)
            .putBoolean(KEY_HEADPHONE_GUARD, s.headphoneOnlyGuard)
            .apply()
    }
}
