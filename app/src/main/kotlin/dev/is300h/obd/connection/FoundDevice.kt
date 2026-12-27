package dev.is300h.obd.connection

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice

@SuppressLint("MissingPermission")
internal fun foundDevice(
    device: BluetoothDevice,
    kind: TransportKind,
    rssi: Int? = null,
    bonded: Boolean = device.bondState == BluetoothDevice.BOND_BONDED,
): DiscoveredDevice {
    val name = device.safeName()
    return DiscoveredDevice(
        id = (if (kind == TransportKind.BLE) "ble:" else "spp:") + device.address,
        name = name,
        kind = kind,
        address = device.address,
        rssi = rssi,
        bonded = bonded,
        likelyObd = AdapterNames.looksLikeObdAdapter(name),
    )
}

/** Adds or refreshes one row. Likely OBD adapters come first, then by name. */
internal fun List<DiscoveredDevice>.withFound(device: DiscoveredDevice): List<DiscoveredDevice> =
    (filterNot { it.id == device.id } + device).sortedWith(
        compareByDescending<DiscoveredDevice> { it.likelyObd }.thenBy { it.name.lowercase() },
    )
