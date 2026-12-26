package dev.is300h.obd.connection

import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCharacteristic
import java.util.UUID

/**
 * Finds a UART-like GATT channel on a BLE OBD adapter.
 *
 * Known layouts are tried first, then any service with a notify/indicate
 * characteristic (RX) and a write characteristic (TX). Some HM-10 clones use
 * the same characteristic for both.
 *
 *  - Veepeak / many clones: service FFF0, notify FFF1, write FFF2
 *  - HM-10 style:           service FFE0, FFE1 used for both
 *  - Vgate iCar:            service 18F0, notify 18F1, write 18F2
 */
object BleSerialProfile {
    val CCCD: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

    data class Channel(
        val serviceUuid: UUID,
        val rx: BluetoothGattCharacteristic,
        val tx: BluetoothGattCharacteristic,
    )

    private val PREFERRED_SERVICES = listOf(
        uuid16("FFF0"),
        uuid16("FFE0"),
        uuid16("18F0"),
    )

    fun find(gatt: BluetoothGatt): Channel? {
        val services = gatt.services ?: return null
        for (preferred in PREFERRED_SERVICES) {
            val service = services.firstOrNull { it.uuid == preferred } ?: continue
            match(service.uuid, service.characteristics)?.let { return it }
        }
        val skip = setOf(uuid16("1800"), uuid16("1801"), uuid16("180A"), uuid16("180F"))
        for (service in services) {
            if (service.uuid in skip) continue
            match(service.uuid, service.characteristics)?.let { return it }
        }
        return null
    }

    private fun match(
        serviceUuid: UUID,
        chars: List<BluetoothGattCharacteristic>,
    ): Channel? {
        val rx = chars.firstOrNull { it.canNotify() }
        val tx = chars.firstOrNull { it.canWrite() && it.uuid != rx?.uuid }
            ?: chars.firstOrNull { it.canWrite() }
        if (rx == null || tx == null) return null
        return Channel(serviceUuid, rx, tx)
    }

    private fun BluetoothGattCharacteristic.canNotify(): Boolean {
        val p = properties
        return p and BluetoothGattCharacteristic.PROPERTY_NOTIFY != 0 ||
            p and BluetoothGattCharacteristic.PROPERTY_INDICATE != 0
    }

    private fun BluetoothGattCharacteristic.canWrite(): Boolean {
        val p = properties
        return p and BluetoothGattCharacteristic.PROPERTY_WRITE != 0 ||
            p and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE != 0
    }

    fun uuid16(short: String): UUID =
        UUID.fromString("0000${short.uppercase()}-0000-1000-8000-00805F9B34FB")
}
