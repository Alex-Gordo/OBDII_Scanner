package dev.is300h.obd.runtime

import dev.is300h.obd.connection.DeviceScanner
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Looks for adapters nearby. */
internal class ScanControl(core: RuntimeCore) {
    private val scope = core.scope
    private val _state = core.state
    private val scanner = DeviceScanner(core.context)

    init {
        scope.launch {
            scanner.devices.collect { list -> _state.update { it.copy(devices = list) } }
        }
    }

    fun startScan() {
        val error = scanner.start()
        if (error != null) {
            _state.update { it.copy(scanning = false, status = error) }
            return
        }
        _state.update { it.copy(scanning = true, status = "Scanning for BLE and Classic adapters…") }
    }

    fun stopScan() {
        scanner.stop()
        _state.update { it.copy(scanning = false) }
    }
}
