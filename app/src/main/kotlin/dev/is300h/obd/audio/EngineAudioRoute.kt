package dev.is300h.obd.audio

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaRouter2
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat

data class EngineAudioRoute(
    val label: String,
    val bluetooth: Boolean,
    val latencyMs: Float,
    val paused: Boolean = false,
    val ducked: Boolean = false,
)

/** Where media sound plays now, and the system screen to change it. */
internal object AudioOutputs {
    fun route(context: Context, routed: AudioDeviceInfo? = null): EngineAudioRoute {
        val device = routed ?: preferredOutput(context)
        val bluetooth = isBluetooth(device)
        return EngineAudioRoute(label(context, device, bluetooth), bluetooth, latencyMs = 0f)
    }

    fun openSwitcher(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 34) {
            val shown = runCatching { MediaRouter2.getInstance(context).showSystemOutputSwitcher() }.getOrDefault(false)
            if (shown) return true
        }
        val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { context.startActivity(intent) }.isSuccess
    }

    private fun preferredOutput(context: Context): AudioDeviceInfo? {
        val audioManager = context.getSystemService(AudioManager::class.java)
        val devices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        return devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP }
            ?: devices.firstOrNull {
                it.type == AudioDeviceInfo.TYPE_BLE_HEADSET || it.type == AudioDeviceInfo.TYPE_BLE_SPEAKER
            }
            ?: devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
    }

    private fun isBluetooth(device: AudioDeviceInfo?): Boolean {
        val type = device?.type ?: return false
        return type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
            type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
            type == AudioDeviceInfo.TYPE_BLE_SPEAKER
    }

    private fun label(context: Context, device: AudioDeviceInfo?, bluetooth: Boolean): String {
        if (!bluetooth || device == null) return "Phone speaker"
        return productName(context, device).ifEmpty { "Bluetooth audio" }
    }

    private fun productName(context: Context, bluetoothDevice: AudioDeviceInfo): String {
        if (Build.VERSION.SDK_INT >= 31 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return ""
        }
        return runCatching { bluetoothDevice.productName?.toString()?.trim().orEmpty() }.getOrDefault("")
    }
}
