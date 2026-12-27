package dev.is300h.obd.connection

import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothProfile
import kotlinx.coroutines.CompletableDeferred

/** GATT callbacks for one adapter: finds the serial service, turns on notifications, and wakes the waiters. */
internal class BleGattLink(
    private val address: String,
    private val onBytes: (ByteArray) -> Unit,
    private val onDrop: () -> Unit,
) : BluetoothGattCallback() {
    @Volatile
    var isConnected = false

    @Volatile
    var closing = false

    var tx: BluetoothGattCharacteristic? = null
    var writeType: Int = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
        private set
    var mtu: Int = 23
        private set
    var connectWait: CompletableDeferred<Unit>? = null
    var writeWait: CompletableDeferred<Unit>? = null

    override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) {
        if (newState == BluetoothProfile.STATE_CONNECTED && status == BluetoothGatt.GATT_SUCCESS) {
            g.discoverServices()
        } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
            val established = isConnected
            isConnected = false
            failConnect("BLE disconnected (status=$status)")
            if (established && !closing) onDrop()
        }
    }

    private fun failConnect(reason: String) {
        connectWait?.completeExceptionally(IllegalStateException(reason))
    }

    override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
        if (status != BluetoothGatt.GATT_SUCCESS) {
            failConnect("Service discovery failed: $status")
            return
        }
        val channel = BleSerialProfile.find(g)
        if (channel == null) {
            failConnect("No serial notify+write characteristics found on $address")
            return
        }
        tx = channel.tx
        writeType = if (channel.tx.properties and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE != 0) {
            BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
        } else {
            BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
        }
        if (!g.enableNotifications(channel.rx)) {
            failConnect("RX characteristic has no CCCD descriptor")
        }
    }

    override fun onDescriptorWrite(g: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int) {
        if (descriptor.uuid == BleSerialProfile.CCCD) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                // Ask for a larger MTU; connect even if the MTU callback never arrives.
                isConnected = true
                connectWait?.complete(Unit)
                g.requestMtu(185)
            } else {
                failConnect("Failed to enable notifications")
            }
        }
    }

    override fun onMtuChanged(g: BluetoothGatt, newMtu: Int, status: Int) {
        if (status == BluetoothGatt.GATT_SUCCESS) mtu = newMtu
    }

    @Deprecated("Deprecated in API 33")
    override fun onCharacteristicChanged(g: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
        val value = characteristic.value ?: return
        onBytes(value.copyOf())
    }

    override fun onCharacteristicChanged(g: BluetoothGatt, characteristic: BluetoothGattCharacteristic, value: ByteArray) {
        onBytes(value.copyOf())
    }

    override fun onCharacteristicWrite(g: BluetoothGatt, characteristic: BluetoothGattCharacteristic, status: Int) {
        if (status == BluetoothGatt.GATT_SUCCESS) writeWait?.complete(Unit)
        else writeWait?.completeExceptionally(IllegalStateException("GATT write failed: $status"))
    }
}
