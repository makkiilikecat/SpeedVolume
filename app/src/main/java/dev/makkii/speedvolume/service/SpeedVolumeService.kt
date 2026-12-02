package dev.makkii.speedvolume.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import dev.makkii.speedvolume.MainActivity
import dev.makkii.speedvolume.R
import dev.makkii.speedvolume.SpeedVolumeApplication
import dev.makkii.speedvolume.audio.GainEngine
import dev.makkii.speedvolume.audio.GainEngineStatus
import dev.makkii.speedvolume.data.SpeedVolumeSettings
import dev.makkii.speedvolume.engine.SpeedEstimator
import dev.makkii.speedvolume.engine.SpeedReading
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sin

data class RuntimeTelemetry(
    val serviceRunning: Boolean = false,
    val speedReading: SpeedReading = SpeedReading(),
    val targetGainDb: Float = 0f,
    val appliedGainDb: Float = 0f,
    val guardedBypass: Boolean = false,
    val sweepRunning: Boolean = false,
    val engineStatus: GainEngineStatus = GainEngineStatus(),
)

class SpeedVolumeService : Service() {
    companion object {
        private const val TAG = "SpeedVolumeService"
        private const val CHANNEL_ID = "speed_volume_service"
        private const val NOTIF_ID = 201
        private const val TICK_INTERVAL_MS = 20L
        private const val SWEEP_DURATION_MS = 4_000L
        private const val SWEEP_PEAK_DB = -8.0

        private const val ACTION_SWEEP_TEST = "dev.makkii.speedvolume.SWEEP_TEST"
        private const val ACTION_SET_SIM_SPEED = "dev.makkii.speedvolume.SET_SIM_SPEED"
        private const val ACTION_REFRESH_FGS = "dev.makkii.speedvolume.REFRESH_FGS"
        private const val EXTRA_SIM_SPEED = "sim_speed"

        private val _telemetry = MutableStateFlow(RuntimeTelemetry())
        val telemetry: StateFlow<RuntimeTelemetry> = _telemetry.asStateFlow()

        fun start(context: Context) = startCompat(context, Intent(context, SpeedVolumeService::class.java))

        fun stop(context: Context) {
            context.stopService(Intent(context, SpeedVolumeService::class.java))
        }

        fun refreshForegroundType(context: Context) {
            if (_telemetry.value.serviceRunning) {
                runCatching {
                    context.startService(Intent(context, SpeedVolumeService::class.java).setAction(ACTION_REFRESH_FGS))
                }
            }
        }

        fun triggerSweepTest(context: Context) =
            startCompat(context, Intent(context, SpeedVolumeService::class.java).setAction(ACTION_SWEEP_TEST))

        fun setSimulatedSpeed(context: Context, kmh: Float?) =
            startCompat(
                context,
                Intent(context, SpeedVolumeService::class.java)
                    .setAction(ACTION_SET_SIM_SPEED)
                    .putExtra(EXTRA_SIM_SPEED, kmh ?: -1f),
            )

        private fun startCompat(context: Context, intent: Intent) {
            if (Build.VERSION.SDK_INT >= 26) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }

    private val app get() = application as SpeedVolumeApplication
    private val gainEngine = GainEngine()
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var speedEstimator: SpeedEstimator

    private var appliedGainDb = 0f
    private var targetGainDb = 0f
    private var latestReading = SpeedReading()
    private var sweepStartMs = 0L
    private var sweepRunning = false
    private var tickCount = 0

    private val loopRunnable = object : Runnable {
        override fun run() {
            stepControlLoop()
            handler.postDelayed(this, TICK_INTERVAL_MS)
        }
    }

    override fun onCreate() {
        super.onCreate()
        speedEstimator = SpeedEstimator(this)
        ensureNotificationChannel()
        promoteForeground(buildNotification("初期化中…"))
        gainEngine.attach(app.settingsRepository.settings.value.limiterEnabled)
        handler.post(loopRunnable)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_SWEEP_TEST -> {
                sweepStartMs = System.currentTimeMillis()
                sweepRunning = true
            }
            ACTION_SET_SIM_SPEED -> {
                val value = intent.getFloatExtra(EXTRA_SIM_SPEED, -1f)
                speedEstimator.simulatedSpeedKmh = if (value < 0f) null else value
                latestReading = speedEstimator.tick1Hz(app.settingsRepository.settings.value.tunnelBridgeEnabled)
            }
            ACTION_REFRESH_FGS -> {
                promoteForeground(buildNotification("GPS 権限を更新しました"))
                latestReading = speedEstimator.tick1Hz(app.settingsRepository.settings.value.tunnelBridgeEnabled)
            }
        }
        return START_STICKY
    }

    private fun stepControlLoop() {
        val settings = app.settingsRepository.settings.value
        val route = app.audioRouteMonitor.state.value
        gainEngine.updateLimiter(settings.limiterEnabled)

        if (tickCount % 50 == 0) {
            latestReading = if (settings.enabled || speedEstimator.simulatedSpeedKmh != null) {
                speedEstimator.tick1Hz(settings.tunnelBridgeEnabled)
            } else {
                SpeedReading()
            }
        }
        tickCount++

        val guardedBypass = settings.headphoneOnlyGuard && !route.isHeadphoneConnected
        targetGainDb = resolveTargetGainDb(settings, guardedBypass)

        val alpha = if (sweepRunning) 0.45f else settings.responseSpeed.alphaPerTick
        val diff = targetGainDb - appliedGainDb
        appliedGainDb = if (abs(diff) < 0.01f) targetGainDb else appliedGainDb + diff * alpha
        gainEngine.setGainDb(appliedGainDb)

        if (tickCount % 5 == 0) {
            _telemetry.value = RuntimeTelemetry(
                serviceRunning = true,
                speedReading = latestReading,
                targetGainDb = targetGainDb,
                appliedGainDb = appliedGainDb,
                guardedBypass = guardedBypass,
                sweepRunning = sweepRunning,
                engineStatus = gainEngine.status,
            )
        }
        if (tickCount % 100 == 0) {
            updateNotification(guardedBypass)
        }
    }

    private fun resolveTargetGainDb(settings: SpeedVolumeSettings, guardedBypass: Boolean): Float {
        if (guardedBypass) {
            sweepRunning = false
            return 0f
        }
        if (sweepRunning) {
            val elapsed = System.currentTimeMillis() - sweepStartMs
            if (elapsed < SWEEP_DURATION_MS) {
                val phase = elapsed.toDouble() / SWEEP_DURATION_MS.toDouble()
                return (SWEEP_PEAK_DB * sin(Math.PI * phase)).toFloat()
            }
            sweepRunning = false
        }
        return if (settings.enabled || speedEstimator.simulatedSpeedKmh != null) {
            settings.computeTargetGainDb(latestReading.estimatedSpeedKmh)
        } else {
            0f
        }
    }

    private fun hasLocationPermission(): Boolean {
        val fine = checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    private fun promoteForeground(notification: Notification) {
        if (Build.VERSION.SDK_INT >= 34) {
            if (hasLocationPermission()) {
                try {
                    startForeground(
                        NOTIF_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE or ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION,
                    )
                    return
                } catch (se: SecurityException) {
                    Log.w(TAG, "Location FGS unavailable, falling back to SPECIAL_USE", se)
                }
            }
            startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, notification)
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val nm = getSystemService(NotificationManager::class.java) ?: return
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "速度連動音量サービス", NotificationManager.IMPORTANCE_LOW),
            )
        }
    }

    private fun buildNotification(contentText: String): Notification {
        val pi = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return Notification.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(contentText)
            .setSmallIcon(R.drawable.ic_tile_speed)
            .setContentIntent(pi)
            .setOngoing(true)
            .build()
    }

    private fun updateNotification(guardedBypass: Boolean) {
        val text = if (guardedBypass) {
            "スピーカー出力ガード中 (0.0 dB)"
        } else {
            String.format(Locale.US, "%s ・ ゲイン %+.1f dB", latestReading.statusText, appliedGainDb)
        }
        getSystemService(NotificationManager::class.java)?.notify(NOTIF_ID, buildNotification(text))
    }

    override fun onDestroy() {
        handler.removeCallbacks(loopRunnable)
        speedEstimator.stopAll()
        gainEngine.release()
        _telemetry.value = RuntimeTelemetry(serviceRunning = false)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
