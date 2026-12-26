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

    @SuppressLint("MissingPermission")
    fun start() {
        val adapter = bluetooth ?: return
        _devices.value = emptyList()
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
        try {
            adapter.bluetoothLeScanner?.startScan(bleCallback)
        } catch (_: Exception) {
        }
        try {
            context.registerReceiver(classicReceiver, IntentFilter(BluetoothDevice.ACTION_FOUND))
            adapter.startDiscovery()
        } catch (_: Exception) {
        }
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
