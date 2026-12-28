package dev.is300h.obd.connection

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/**
 * Discovers BLE advertisers and Classic bonded/inquiry devices.
 * Caller must already hold the runtime Bluetooth permissions.
 */
class DeviceScanner(private val context: Context) {
    private val _devices = MutableStateFlow<List<DiscoveredDevice>>(emptyList())
    val devices: StateFlow<List<DiscoveredDevice>> = _devices

    private val bluetooth: BluetoothAdapter?
        get() = context.getSystemService(BluetoothManager::class.java)?.adapter

    private val bleCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val device = result.device ?: return
            found(foundDevice(device, TransportKind.BLE, rssi = result.rssi))
        }
    }

    private val classicReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent?.action != BluetoothDevice.ACTION_FOUND) return
            val device = if (Build.VERSION.SDK_INT >= 33) {
                intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
            } ?: return
            found(foundDevice(device, TransportKind.CLASSIC_SPP))
        }
    }

    /** @return null when the scan started, otherwise a status the UI can show. */
    @SuppressLint("MissingPermission")
    fun start(): String? {
        missingScanPermission(context)?.let { return it }
        val adapter = bluetooth ?: return "Bluetooth is not available on this phone."
        if (!adapter.isEnabled) return "Bluetooth is off. Turn it on and tap Scan again."
        _devices.value = emptyList()
        try {
            adapter.bondedDevices.orEmpty().forEach { device ->
                found(foundDevice(device, TransportKind.CLASSIC_SPP, bonded = true))
            }
        } catch (_: SecurityException) {
            return "Bluetooth permission is required to list paired adapters."
        }
        try {
            adapter.bluetoothLeScanner?.startScan(bleCallback)
        } catch (_: SecurityException) {
            return "Bluetooth permission is required to scan."
        } catch (_: Exception) {
        }
        try {
            context.registerReceiver(classicReceiver, IntentFilter(BluetoothDevice.ACTION_FOUND))
            adapter.startDiscovery()
        } catch (_: SecurityException) {
            return "Bluetooth permission is required to scan."
        } catch (_: Exception) {
        }
        return null
    }

    @SuppressLint("MissingPermission")
    fun stop() {
        try {
            bluetooth?.bluetoothLeScanner?.stopScan(bleCallback)
        } catch (_: Exception) {
        }
        try {
            bluetooth?.cancelDiscovery()
        } catch (_: Exception) {
        }
        try {
            context.unregisterReceiver(classicReceiver)
        } catch (_: Exception) {
        }
    }

    private fun found(device: DiscoveredDevice) = _devices.update { it.withFound(device) }
}
