package dev.is300h.obd.runtime

import kotlinx.coroutines.flow.update

/** Settings that only change what the screens show. */
internal class DisplaySettings(core: RuntimeCore) {
    private val store = core.store
    private val _state = core.state

    fun setLfaCluster(enabled: Boolean) {
        store.lfaCluster = enabled
        _state.update { it.copy(lfaCluster = enabled) }
    }

    fun setLfaSport(enabled: Boolean) {
        store.lfaSport = enabled
        _state.update { it.copy(lfaSport = enabled) }
    }

    fun saveFuelPrice(price: Double) {
        store.saveFuelPrice(price)
        _state.update { it.copy(fuelSettings = store.fuelSettings()) }
    }
}
