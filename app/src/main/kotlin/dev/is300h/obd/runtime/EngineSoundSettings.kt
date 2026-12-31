package dev.is300h.obd.runtime

import dev.is300h.obd.audio.EngineSoundSync
import dev.is300h.obd.audio.NativeEngineSound
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The engine sound switches and sliders. Each one is saved and applied at once. */
internal class EngineSoundSettings(core: RuntimeCore, private val sound: EngineSoundControl) {
    private val scope = core.scope
    private val store = core.store
    private val _state = core.state

    init {
        repair()
    }

    /** The saved settings were replaced, and the screen shows the new ones already. */
    fun reload() {
        repair()
        sound.output.run { sound.output.player.setEngine(_state.value.engineIndex) }
        sound.sync()
    }

    /** Exactly one of the two is on. */
    private fun repair() {
        if (store.engineParkedOnly == store.engineAllowDriving) {
            store.engineParkedOnly = !store.engineAllowDriving
            _state.update {
                it.copy(
                    engineParkedOnly = store.engineParkedOnly,
                    engineAllowDriving = store.engineAllowDriving,
                )
            }
        }
    }

    /** Switching it on again takes the sound back from an app that paused it. */
    fun setEngineSound(enabled: Boolean) {
        if (enabled && _state.value.engineSound) sound.output.run(sound.output.player::resume)
        store.engineSound = enabled
        _state.update { it.copy(engineSound = enabled) }
        sound.sync()
    }

    fun setEngineVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        store.engineVolume = clamped
        _state.update { it.copy(engineVolume = clamped) }
        sound.sync()
    }

    fun setEngineParkedOnly(enabled: Boolean) {
        store.engineParkedOnly = enabled
        store.engineAllowDriving = !enabled
        _state.update { it.copy(engineParkedOnly = enabled, engineAllowDriving = !enabled) }
        sound.sync()
    }

    fun setEngineAllowDriving(enabled: Boolean) {
        store.engineAllowDriving = enabled
        store.engineParkedOnly = !enabled
        _state.update { it.copy(engineAllowDriving = enabled, engineParkedOnly = !enabled) }
        sound.sync()
    }

    fun setEngineGears(enabled: Boolean) {
        store.engineGears = enabled
        _state.update { it.copy(engineGears = enabled) }
        sound.sync()
    }

    fun setEngineSyncAuto(enabled: Boolean) {
        store.engineSyncAuto = enabled
        _state.update { it.copy(engineSyncAuto = enabled) }
        sound.sync()
    }

    fun setEngineSyncMs(latencyMs: Float) {
        val clamped = latencyMs.coerceIn(0f, EngineSoundSync.MAX_LATENCY_MS)
        store.engineSyncMs = clamped
        store.engineSyncAuto = false
        _state.update { it.copy(engineSyncMs = clamped, engineSyncAuto = false) }
        sound.sync()
    }

    fun setIndex(index: Int) {
        sound.output.run {
            val names = NativeEngineSound.engineNames
            val wrapped = if (names.isEmpty()) 0 else ((index % names.size) + names.size) % names.size
            store.engineIndex = wrapped
            sound.output.player.setEngine(wrapped)
            _state.update { it.copy(engineIndex = wrapped, engineName = engineNameFor(wrapped)) }
            scope.launch { sound.sync() }
        }
    }
}
