package dev.makkii.speedvolume.data

enum class ResponseSpeed(val label: String, val alphaPerTick: Float) {
    GENTLE("ゆっくり", 0.04f),
    BALANCED("標準", 0.09f),
    RESPONSIVE("機敏", 0.18f),
}

enum class GainPreset(
    val label: String,
    val minGainDb: Float,
    val maxGainDb: Float,
) {
    ATTENUATE("減衰ベース (推奨)", -6.0f, 0.0f),
    HYBRID("ハイブリッド", -4.0f, 2.0f),
    BOOST("控えめブースト", 0.0f, 3.0f),
}

data class SpeedVolumeSettings(
    val enabled: Boolean = false,
    val minSpeedKmh: Float = 15f,
    val maxSpeedKmh: Float = 95f,
    val minGainDb: Float = -6.0f,
    val maxGainDb: Float = 0.0f,
    val responseSpeed: ResponseSpeed = ResponseSpeed.BALANCED,
    val tunnelBridgeEnabled: Boolean = true,
    val limiterEnabled: Boolean = true,
    val headphoneOnlyGuard: Boolean = true,
) {
    companion object {
        const val HARD_MIN_DB = -24.0f
        const val HARD_MAX_DB = 3.0f
        const val MIN_SPEED_SPAN_KMH = 10f
    }

    fun normalized(): SpeedVolumeSettings {
        val minSpd = minSpeedKmh.coerceIn(0f, 110f)
        val maxSpd = maxSpeedKmh.coerceIn(minSpd + MIN_SPEED_SPAN_KMH, 180f)
        val minDb = minGainDb.coerceIn(-18.0f, 0.0f)
        val maxDb = maxGainDb.coerceIn(minDb, HARD_MAX_DB)
        return copy(
            minSpeedKmh = minSpd,
            maxSpeedKmh = maxSpd,
            minGainDb = minDb,
            maxGainDb = maxDb,
        )
    }

    fun computeTargetGainDb(speedKmh: Float): Float {
        val span = (maxSpeedKmh - minSpeedKmh).coerceAtLeast(MIN_SPEED_SPAN_KMH)
        val ratio = ((speedKmh - minSpeedKmh) / span).coerceIn(0f, 1f)
        return (minGainDb + (maxGainDb - minGainDb) * ratio).coerceIn(HARD_MIN_DB, HARD_MAX_DB)
    }
}
