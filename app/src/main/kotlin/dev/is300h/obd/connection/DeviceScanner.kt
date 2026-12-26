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
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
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
            upsert(
                DiscoveredDevice(
                    id = "ble:${device.address}",
                    name = device.safeName(),
                    kind = TransportKind.BLE,
                    address = device.address,
                    rssi = result.rssi,
                    bonded = device.bondState == BluetoothDevice.BOND_BONDED,
                    likelyObd = AdapterNames.looksLikeObdAdapter(device.safeName()),
                ),
            )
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
            upsert(
                DiscoveredDevice(
                    id = "spp:${device.address}",
                    name = device.safeName(),
                    kind = TransportKind.CLASSIC_SPP,
                    address = device.address,
                    bonded = device.bondState == BluetoothDevice.BOND_BONDED,
                    likelyObd = AdapterNames.looksLikeObdAdapter(device.safeName()),
                ),
            )
        }
    }

    /** @return null when the scan started, otherwise a status the UI can show. */
    @SuppressLint("MissingPermission")
    fun start(): String? {
        missingPermission()?.let { return it }
        val adapter = bluetooth ?: return "Bluetooth is not available on this phone."
        _devices.value = emptyList()
        try {
            adapter.bondedDevices.orEmpty().forEach { device ->
                upsert(
                    DiscoveredDevice(
                        id = "spp:${device.address}",
                        name = device.safeName(),
                        kind = TransportKind.CLASSIC_SPP,
                        address = device.address,
                        bonded = true,
                        likelyObd = AdapterNames.looksLikeObdAdapter(device.safeName()),
                    ),
                )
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

    private fun missingPermission(): String? {
        val needed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            listOf(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN)
        } else {
            listOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        val missing = needed.any {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }
        return if (missing) "Bluetooth permission is required to scan. Grant it and tap Scan again." else null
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

    @SuppressLint("MissingPermission")
    fun remoteDevice(address: String): BluetoothDevice? =
        bluetooth?.getRemoteDevice(address)

    private fun upsert(device: DiscoveredDevice) {
        _devices.update { current ->
            val without = current.filterNot { it.id == device.id }
            (without + device).sortedWith(
                compareByDescending<DiscoveredDevice> { it.likelyObd }
                    .thenBy { it.name.lowercase() },
            )
        }
    }
}
