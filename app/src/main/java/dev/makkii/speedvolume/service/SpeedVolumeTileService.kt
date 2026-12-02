package dev.makkii.speedvolume.service

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import dev.makkii.speedvolume.R
import dev.makkii.speedvolume.SpeedVolumeApplication

class SpeedVolumeTileService : TileService() {
    private val app get() = application as SpeedVolumeApplication

    override fun onStartListening() {
        super.onStartListening()
        updateTile()
    }

    override fun onClick() {
        super.onClick()
        unlockAndRun {
            val next = !app.settingsRepository.settings.value.enabled
            app.settingsRepository.update { it.copy(enabled = next) }
            if (next) {
                SpeedVolumeService.start(this)
            } else {
                SpeedVolumeService.stop(this)
            }
            updateTile()
        }
    }

    private fun updateTile() {
        val enabled = app.settingsRepository.settings.value.enabled
        qsTile?.apply {
            state = if (enabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            label = getString(R.string.tile_label)
            updateTile()
        }
    }
}
