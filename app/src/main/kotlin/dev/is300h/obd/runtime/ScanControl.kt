package dev.is300h.obd.runtime

import dev.is300h.obd.connection.DeviceScanner
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Looks for adapters nearby. */
internal class ScanControl(core: RuntimeCore) {
    private val scope = core.scope
    private val _state = core.state
    private val scanner = DeviceScanner(core.context)
    private var timeout: Job? = null

    init {
        scope.launch {
            scanner.devices.collect { list -> _state.update { it.copy(devices = list) } }
        }
    }

    fun startScan() {
        timeout?.cancel()
        val error = scanner.start()
        if (error != null) {
            _state.update { it.copy(scanning = false, status = error) }
            return
        }
        _state.update { it.copy(scanning = true, status = "Scanning for BLE and Classic adapters…") }
        // A scan drains the phone, so one that nobody stops ends by itself.
        timeout = scope.launch {
            delay(SCAN_MS)
            stopScan()
        }
    }

    fun stopScan() {
        if (!_state.value.scanning) return
        scanner.stop()
        _state.update {
            val result = if (it.devices.isEmpty()) "No adapters found. Plug it in, switch the ignition on, and scan again." else "Scan finished."
            // What a connection says matters more than how the scan ended.
            val connection = it.connectedName != null || it.connecting || it.linkLost
            it.copy(scanning = false, status = if (connection) it.status else result)
        }
        timeout?.cancel()
    }

    private companion object {
        const val SCAN_MS = 30_000L
    }
}
