package dev.makkii.speedvolume.engine

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

enum class SpeedSource {
    IDLE,
    GPS,
    TUNNEL_MOVING,
    TUNNEL_DECAY,
    GPS_LOST_DECAY,
    SIMULATION,
    NO_PERMISSION,
    GPS_DISABLED,
}

data class SpeedReading(
    val estimatedSpeedKmh: Float = 0f,
    val rawGpsSpeedKmh: Float = 0f,
    val source: SpeedSource = SpeedSource.IDLE,
    val statusText: String = "停止中",
)

/**
 * Estimates travel speed from GPS, with an optional linear-acceleration vibration
 * fallback to hold/decay smoothly when GPS signal is lost inside tunnels.
 */
class SpeedEstimator(context: Context) : LocationListener, SensorEventListener {
    private companion object {
        const val GPS_MIN_TIME_MS = 2_000L
        const val GPS_MIN_DISTANCE_M = 10f
        const val GPS_STALE_TIMEOUT_MS = 5_000L
        const val VIBRATION_MOVING_RMS = 0.12f
        const val STATIONARY_DECAY_MS = 3_000L
    }

    private val appContext = context.applicationContext
    private val locationManager = appContext.getSystemService(LocationManager::class.java)
    private val sensorManager = appContext.getSystemService(SensorManager::class.java)
    private val linearAccelSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)

    private var gpsActive = false
    private var accelActive = false
    private var vibRmsSq = 0f
    private var quietSinceMs = 0L

    @Volatile private var lastGpsSpeedKmh = 0f
    @Volatile private var lastGpsUpdateMs = 0L
    @Volatile private var estimatedSpeedKmh = 0f
    @Volatile var simulatedSpeedKmh: Float? = null

    @Synchronized
    fun startGps(): SpeedReading {
        if (gpsActive) {
            return SpeedReading(estimatedSpeedKmh, lastGpsSpeedKmh, SpeedSource.GPS, "GPS 監視中")
        }
        if (!hasLocationPermission()) {
            return SpeedReading(source = SpeedSource.NO_PERMISSION, statusText = "位置情報権限が未許可")
        }
        val lm = locationManager ?: return SpeedReading(source = SpeedSource.GPS_DISABLED, statusText = "GPS 利用不可")
        if (!lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            return SpeedReading(source = SpeedSource.GPS_DISABLED, statusText = "位置情報 (GPS) がオフ")
        }
        return runCatching {
            lm.requestLocationUpdates(
                LocationManager.GPS_PROVIDER,
                GPS_MIN_TIME_MS,
                GPS_MIN_DISTANCE_M,
                this,
                Looper.getMainLooper(),
            )
            gpsActive = true
            lastGpsUpdateMs = System.currentTimeMillis()
            SpeedReading(source = SpeedSource.GPS, statusText = "GPS 測位待ち")
        }.getOrElse {
            SpeedReading(source = SpeedSource.GPS_DISABLED, statusText = "GPS 開始エラー")
        }
    }

    @Synchronized
    fun stopAll() {
        if (gpsActive) {
            runCatching { locationManager?.removeUpdates(this) }
            gpsActive = false
        }
        stopAccelerometer()
        estimatedSpeedKmh = 0f
        lastGpsSpeedKmh = 0f
    }

    @Synchronized
    fun tick1Hz(tunnelBridgeEnabled: Boolean): SpeedReading {
        simulatedSpeedKmh?.let { sim ->
            estimatedSpeedKmh = sim.coerceIn(0f, 180f)
            return SpeedReading(
                estimatedSpeedKmh = estimatedSpeedKmh,
                rawGpsSpeedKmh = estimatedSpeedKmh,
                source = SpeedSource.SIMULATION,
                statusText = String.format(Locale.US, "シミュレーション %.0f km/h", estimatedSpeedKmh),
            )
        }

        if (!gpsActive) {
            val started = startGps()
            if (!gpsActive) return started
        }

        val now = System.currentTimeMillis()
        val gpsStale = (now - lastGpsUpdateMs) > GPS_STALE_TIMEOUT_MS
        return if (gpsStale) {
            estimateWhenGpsStale(now, tunnelBridgeEnabled)
        } else {
            stopAccelerometer()
            estimatedSpeedKmh = estimatedSpeedKmh * 0.5f + lastGpsSpeedKmh * 0.5f
            SpeedReading(
                estimatedSpeedKmh = estimatedSpeedKmh,
                rawGpsSpeedKmh = lastGpsSpeedKmh,
                source = SpeedSource.GPS,
                statusText = String.format(Locale.US, "GPS %.0f km/h", estimatedSpeedKmh),
            )
        }
    }

    private fun estimateWhenGpsStale(now: Long, tunnelBridgeEnabled: Boolean): SpeedReading {
        if (tunnelBridgeEnabled && linearAccelSensor != null && lastGpsSpeedKmh > 5f) {
            startAccelerometerIfNeeded()
            val vibRms = sqrt(max(0f, vibRmsSq))
            if (vibRms >= VIBRATION_MOVING_RMS) {
                quietSinceMs = 0L
                estimatedSpeedKmh = min(lastGpsSpeedKmh, estimatedSpeedKmh * 0.9f + lastGpsSpeedKmh * 0.1f)
                return SpeedReading(
                    estimatedSpeedKmh,
                    lastGpsSpeedKmh,
                    SpeedSource.TUNNEL_MOVING,
                    String.format(Locale.US, "トンネル補完 (走行) %.0f km/h", estimatedSpeedKmh),
                )
            }
            if (quietSinceMs == 0L) quietSinceMs = now
            if ((now - quietSinceMs) >= STATIONARY_DECAY_MS) {
                estimatedSpeedKmh *= 0.72f
                if (estimatedSpeedKmh < 2f) estimatedSpeedKmh = 0f
                return SpeedReading(
                    estimatedSpeedKmh,
                    lastGpsSpeedKmh,
                    SpeedSource.TUNNEL_DECAY,
                    String.format(Locale.US, "トンネル補完 (減速) %.0f km/h", estimatedSpeedKmh),
                )
            }
            return SpeedReading(
                estimatedSpeedKmh,
                lastGpsSpeedKmh,
                SpeedSource.TUNNEL_MOVING,
                String.format(Locale.US, "トンネル補完 (保持) %.0f km/h", estimatedSpeedKmh),
            )
        }

        estimatedSpeedKmh *= 0.85f
        if (estimatedSpeedKmh < 1f) estimatedSpeedKmh = 0f
        val label = if (lastGpsSpeedKmh < 1f) {
            "GPS 待機中 (停車)"
        } else {
            String.format(Locale.US, "GPS 喪失・減衰 %.0f km/h", estimatedSpeedKmh)
        }
        return SpeedReading(estimatedSpeedKmh, lastGpsSpeedKmh, SpeedSource.GPS_LOST_DECAY, label)
    }

    private fun hasLocationPermission(): Boolean {
        val fine = appContext.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = appContext.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    private fun startAccelerometerIfNeeded() {
        if (!accelActive && sensorManager != null && linearAccelSensor != null) {
            sensorManager.registerListener(this, linearAccelSensor, SensorManager.SENSOR_DELAY_NORMAL)
            accelActive = true
            vibRmsSq = VIBRATION_MOVING_RMS * VIBRATION_MOVING_RMS
            quietSinceMs = 0L
        }
    }

    private fun stopAccelerometer() {
        if (accelActive) {
            sensorManager?.unregisterListener(this)
            accelActive = false
        }
    }

    override fun onLocationChanged(location: Location) {
        if (location.hasSpeed()) {
            lastGpsSpeedKmh = max(0f, location.speed * 3.6f)
            lastGpsUpdateMs = System.currentTimeMillis()
        }
    }

    @Deprecated("Deprecated in Android API")
    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
    override fun onProviderEnabled(provider: String) {}
    override fun onProviderDisabled(provider: String) {}

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type == Sensor.TYPE_LINEAR_ACCELERATION && event.values.size >= 3) {
            val magSq = event.values[0] * event.values[0] +
                event.values[1] * event.values[1] +
                event.values[2] * event.values[2]
            vibRmsSq = 0.85f * vibRmsSq + 0.15f * min(magSq, 4.0f)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}
