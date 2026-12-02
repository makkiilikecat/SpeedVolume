package dev.makkii.speedvolume

import android.app.Application
import dev.makkii.speedvolume.audio.AudioRouteMonitor
import dev.makkii.speedvolume.data.SettingsRepository

class SpeedVolumeApplication : Application() {
    lateinit var settingsRepository: SettingsRepository
        private set
    lateinit var audioRouteMonitor: AudioRouteMonitor
        private set

    override fun onCreate() {
        super.onCreate()
        settingsRepository = SettingsRepository(this)
        audioRouteMonitor = AudioRouteMonitor(this)
    }
}
