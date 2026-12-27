package dev.is300h.obd.connection

import android.bluetooth.BluetoothManager
import android.content.Context

/** Opens the adapter the user picked. Tests replace it, so no Bluetooth is needed there. */
fun interface TransportFactory {
    /** @return null when the phone has no Bluetooth. */
    fun create(kind: TransportKind, address: String, name: String): ObdTransport?
}

class BluetoothTransportFactory(private val context: Context) : TransportFactory {
    override fun create(kind: TransportKind, address: String, name: String): ObdTransport? {
        val device = context.getSystemService(BluetoothManager::class.java)?.adapter
            ?.getRemoteDevice(address) ?: return null
        return when (kind) {
            TransportKind.BLE -> BleObdTransport(context, device, name)
            TransportKind.CLASSIC_SPP -> ClassicSppObdTransport(context, device, name)
            TransportKind.MOCK -> null
        }
    }
}
