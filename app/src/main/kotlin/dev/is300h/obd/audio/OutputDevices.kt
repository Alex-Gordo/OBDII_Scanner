package dev.is300h.obd.audio

import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo

/** Says when a speaker, headset or head unit comes or goes. */
internal class OutputDevices(private val onChange: () -> Unit) : AudioDeviceCallback() {
    override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) = onChange()
    override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) = onChange()
}
