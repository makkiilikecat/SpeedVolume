package dev.makkii.speedvolume.audio

import android.media.audiofx.DynamicsProcessing
import android.util.Log
import dev.makkii.speedvolume.data.SpeedVolumeSettings

data class GainEngineStatus(
    val attached: Boolean = false,
    val enabled: Boolean = false,
    val hasControl: Boolean = false,
    val errorMessage: String? = null,
)

/**
 * Global audio output gain controller backed by Android's [DynamicsProcessing] (session 0).
 */
class GainEngine {
    private companion object {
        const val TAG = "SpeedVolumeGain"
        const val LIMITER_THRESHOLD_DB = -1.0f
    }

    private var dp: DynamicsProcessing? = null
    private var limiterEnabledCache = true

    var status: GainEngineStatus = GainEngineStatus()
        private set

    fun attach(limiterEnabled: Boolean): GainEngineStatus {
        release()
        limiterEnabledCache = limiterEnabled
        return try {
            val cfg = DynamicsProcessing.Config.Builder(
                DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                2,
                false, 0,
                false, 0,
                false, 0,
                true,
            ).build()
            val instance = DynamicsProcessing(0, 0, cfg)
            instance.setLimiterAllChannelsTo(createLimiter(limiterEnabled))
            instance.setInputGainAllChannelsTo(0.0f)
            val result = instance.setEnabled(true)
            dp = instance
            status = GainEngineStatus(
                attached = true,
                enabled = instance.enabled && result == 0,
                hasControl = instance.hasControl(),
            )
            Log.i(TAG, "Attached DP(session=0): $status")
            status
        } catch (t: Throwable) {
            status = GainEngineStatus(errorMessage = "${t.javaClass.simpleName}: ${t.message}")
            Log.e(TAG, "Failed to attach DP(session=0)", t)
            status
        }
    }

    fun updateLimiter(enabled: Boolean) {
        if (limiterEnabledCache == enabled) return
        limiterEnabledCache = enabled
        val instance = dp ?: return
        runCatching { instance.setLimiterAllChannelsTo(createLimiter(enabled)) }
    }

    fun setGainDb(db: Float) {
        val safeDb = db.coerceIn(SpeedVolumeSettings.HARD_MIN_DB, SpeedVolumeSettings.HARD_MAX_DB)
        val instance = dp ?: return
        runCatching { instance.setInputGainAllChannelsTo(safeDb) }
            .onFailure { Log.w(TAG, "setInputGainAllChannelsTo failed: ${it.message}") }
    }

    fun release() {
        val instance = dp ?: return
        dp = null
        runCatching {
            instance.setInputGainAllChannelsTo(0.0f)
            instance.setEnabled(false)
            instance.release()
        }
        status = GainEngineStatus()
    }

    private fun createLimiter(enabled: Boolean) = DynamicsProcessing.Limiter(
        true,
        enabled,
        0,
        1.0f,
        60.0f,
        10.0f,
        LIMITER_THRESHOLD_DB,
        0.0f,
    )
}
