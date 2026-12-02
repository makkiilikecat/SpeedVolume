package dev.makkii.speedvolume.audio

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AudioRouteState(
    val isHeadphoneConnected: Boolean = false,
    val routeLabel: String = "本体スピーカー",
    val deviceName: String? = null,
    val mediaVolume: Int = 0,
    val mediaMaxVolume: Int = 15,
)

class AudioRouteMonitor(context: Context) {
    private companion object {
        val HEADPHONE_ROUTES = listOf(
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP to "Bluetooth (A2DP)",
            AudioDeviceInfo.TYPE_BLE_HEADSET to "Bluetooth LE Audio",
            AudioDeviceInfo.TYPE_USB_HEADSET to "USB オーディオ",
            AudioDeviceInfo.TYPE_USB_DEVICE to "USB オーディオ",
            AudioDeviceInfo.TYPE_WIRED_HEADSET to "有線イヤホン",
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES to "有線イヤホン",
        )
    }

    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val _state = MutableStateFlow(snapshot())
    val state: StateFlow<AudioRouteState> = _state.asStateFlow()

    private val callback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            refresh()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            refresh()
        }
    }

    init {
        audioManager?.registerAudioDeviceCallback(callback, Handler(Looper.getMainLooper()))
    }

    fun refresh(): AudioRouteState = snapshot().also { _state.value = it }

    private fun snapshot(): AudioRouteState {
        val am = audioManager ?: return AudioRouteState()
        val outputs = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        val vol = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)

        for ((type, label) in HEADPHONE_ROUTES) {
            val matched = outputs.firstOrNull { it.type == type }
            if (matched != null) {
                return AudioRouteState(
                    isHeadphoneConnected = true,
                    routeLabel = label,
                    deviceName = matched.productName?.toString(),
                    mediaVolume = vol,
                    mediaMaxVolume = maxVol,
                )
            }
        }
        return AudioRouteState(
            isHeadphoneConnected = false,
            routeLabel = "本体スピーカー",
            deviceName = null,
            mediaVolume = vol,
            mediaMaxVolume = maxVol,
        )
    }
}
