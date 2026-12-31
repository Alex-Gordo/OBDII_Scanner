package dev.is300h.obd.connection

import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothProfile
import kotlinx.coroutines.CompletableDeferred

/** Android could not make the link, or lost it before the adapter was ready. Another try often works. */
internal class LinkNotMade(message: String) : IllegalStateException(message)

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

    // Android runs one GATT request at a time. Each waiter ends when its answer arrives or the link is lost.
    var connectWait: CompletableDeferred<Unit>? = null
    var writeWait: CompletableDeferred<Unit>? = null
    var mtuWait = CompletableDeferred<Unit>()
        private set

    /** Forget the previous connection. Returns the waiter for the new one. */
    fun prepare(): CompletableDeferred<Unit> {
        closing = false
        mtu = 23
        mtuWait = CompletableDeferred()
        return CompletableDeferred<Unit>().also { connectWait = it }
    }

    override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) {
        if (newState == BluetoothProfile.STATE_CONNECTED && status == BluetoothGatt.GATT_SUCCESS) {
            g.discoverServices()
        } else if (newState == BluetoothProfile.STATE_DISCONNECTED || status != BluetoothGatt.GATT_SUCCESS) {
            val established = isConnected
            isConnected = false
            connectWait?.completeExceptionally(LinkNotMade("BLE disconnected (status=$status)"))
            writeWait?.completeExceptionally(IllegalStateException("BLE disconnected (status=$status)"))
            mtuWait.complete(Unit)
            if (established && !closing) onDrop()
        }
    }

    private fun failConnect(reason: String) {
        connectWait?.completeExceptionally(IllegalStateException(reason))
    }

    override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
        if (status != BluetoothGatt.GATT_SUCCESS) return failConnect("Service discovery failed: $status")
        val channel = BleSerialProfile.find(g)
            ?: return failConnect("No serial notify+write characteristics found on $address")
        tx = channel.tx
        writeType = if (channel.tx.properties and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE != 0) {
            BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
        } else {
            BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
        }
        if (!g.enableNotifications(channel.rx)) failConnect("RX characteristic has no CCCD descriptor")
    }

    override fun onDescriptorWrite(g: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int) {
        if (descriptor.uuid != BleSerialProfile.CCCD) return
        if (status != BluetoothGatt.GATT_SUCCESS) return failConnect("Failed to enable notifications")
        isConnected = true
        if (!g.requestMtu(185)) mtuWait.complete(Unit)
        connectWait?.complete(Unit)
    }

    override fun onMtuChanged(g: BluetoothGatt, newMtu: Int, status: Int) {
        if (status == BluetoothGatt.GATT_SUCCESS) mtu = newMtu
        mtuWait.complete(Unit)
    }

    @Deprecated("Deprecated in API 33")
    override fun onCharacteristicChanged(g: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
        characteristic.value?.let { onBytes(it.copyOf()) }
    }

    override fun onCharacteristicChanged(g: BluetoothGatt, characteristic: BluetoothGattCharacteristic, value: ByteArray) {
        onBytes(value.copyOf())
    }

    override fun onCharacteristicWrite(g: BluetoothGatt, characteristic: BluetoothGattCharacteristic, status: Int) {
        if (status == BluetoothGatt.GATT_SUCCESS) writeWait?.complete(Unit)
        else writeWait?.completeExceptionally(IllegalStateException("GATT write failed: $status"))
    }
}
