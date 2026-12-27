package dev.is300h.obd.runtime

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import dev.is300h.obd.audio.EngineAudioRoute
import dev.is300h.obd.audio.EngineSoundPlayer
import kotlinx.coroutines.flow.update

/** Follows the sound output of the phone: which one it is, and how late it plays. */
internal class EngineRouteWatcher(
    core: RuntimeCore,
    private val player: EngineSoundPlayer,
    private val onChange: () -> Unit,
) {
    private val context = core.context
    private val _state = core.state
    @Volatile private var registered = false
    private val callback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) = refresh()
        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) = refresh()
    }

    init {
        player.onRoute = { route -> apply(route) }
    }

    fun chooseOutput(activityContext: Context) {
        EngineSoundPlayer.openOutputSwitcher(activityContext)
        refresh()
    }

    fun register() {
        if (registered) return
        context.getSystemService(AudioManager::class.java)
            .registerAudioDeviceCallback(callback, Handler(Looper.getMainLooper()))
        registered = true
    }

    fun unregister() {
        if (!registered) return
        runCatching {
            context.getSystemService(AudioManager::class.java)
                .unregisterAudioDeviceCallback(callback)
        }
        registered = false
    }

    fun refresh() {
        if (player.route.latencyMs > 0f || _state.value.engineSound || _state.value.engineDemoRpm != null) {
            apply(player.route)
        } else {
            apply(EngineSoundPlayer.snapshotOutput(context))
        }
    }

    private fun apply(route: EngineAudioRoute) {
        val state = _state.value
        val latencyChanged = kotlin.math.abs(state.engineLatencyMs - route.latencyMs) >= 5f
        if (state.engineOutputLabel == route.label &&
            state.engineOutputBluetooth == route.bluetooth &&
            state.engineAudioPaused == route.paused &&
            state.engineAudioDucked == route.ducked &&
            !latencyChanged
        ) {
            return
        }
        _state.update {
            it.copy(
                engineOutputLabel = route.label,
                engineOutputBluetooth = route.bluetooth,
                engineLatencyMs = route.latencyMs,
                engineAudioPaused = route.paused,
                engineAudioDucked = route.ducked,
            )
        }
        // A pause also decides whether the needle shows the simulated gears.
        if (latencyChanged || state.engineAudioPaused != route.paused) onChange()
    }
}
