package dev.is300h.obd.connection

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.os.Build

/** Returns false when the characteristic cannot notify because it has no CCCD. */
@SuppressLint("MissingPermission")
internal fun BluetoothGatt.enableNotifications(rx: BluetoothGattCharacteristic): Boolean {
    setCharacteristicNotification(rx, true)
    val cccd = rx.getDescriptor(BleSerialProfile.CCCD) ?: return false
    val enable = if (rx.properties and BluetoothGattCharacteristic.PROPERTY_INDICATE != 0 &&
        rx.properties and BluetoothGattCharacteristic.PROPERTY_NOTIFY == 0
    ) {
        BluetoothGattDescriptor.ENABLE_INDICATION_VALUE
    } else {
        BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        writeDescriptor(cccd, enable)
    } else {
        @Suppress("DEPRECATION")
        cccd.value = enable
        @Suppress("DEPRECATION")
        writeDescriptor(cccd)
    }
    return true
}

@SuppressLint("MissingPermission")
internal fun BluetoothGatt.writeChunk(
    characteristic: BluetoothGattCharacteristic,
    chunk: ByteArray,
    writeType: Int,
): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        writeCharacteristic(characteristic, chunk, writeType) == BluetoothGatt.GATT_SUCCESS
    } else {
        @Suppress("DEPRECATION")
        characteristic.writeType = writeType
        @Suppress("DEPRECATION")
        characteristic.value = chunk
        @Suppress("DEPRECATION")
        writeCharacteristic(characteristic)
    }
}

@SuppressLint("MissingPermission")
internal fun BluetoothDevice.safeName(): String = try {
    name ?: address
} catch (_: SecurityException) {
    address
}
