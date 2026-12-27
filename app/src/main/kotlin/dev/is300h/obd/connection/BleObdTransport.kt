package dev.is300h.obd.connection

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.os.Build
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

/**
 * Bluetooth LE transport for ELM327 adapters that expose a serial GATT service.
 *
 * Sequence:
 *  1. connectGatt (TRANSPORT_LE)
 *  2. discoverServices
 *  3. [BleSerialProfile.find] RX notify + TX write
 *  4. enable notifications via CCCD
 *  5. optional MTU request so ELM replies are less likely to fragment
 *
 * Caller must hold BLUETOOTH_CONNECT (API 31+) before [connect].
 */
class BleObdTransport(
    private val context: Context,
    private val device: BluetoothDevice,
    override val displayName: String = device.safeName(),
) : ObdTransport {

    override val id: String = "ble:${device.address}"
    override val kind: TransportKind = TransportKind.BLE

    private val _incoming = MutableSharedFlow<ByteArray>(extraBufferCapacity = 64)
    override val incoming: Flow<ByteArray> = _incoming

    private val _linkDrops = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    override val linkDrops: Flow<Unit> = _linkDrops

    @Volatile
    override var isConnected: Boolean = false
        private set

    @Volatile
    private var closing = false

    private var gatt: BluetoothGatt? = null
    private var tx: BluetoothGattCharacteristic? = null
    private var writeType: Int = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
    private var mtu: Int = 23

    private val writeMutex = Mutex()
    private var connectWait: CompletableDeferred<Unit>? = null
    private var writeWait: CompletableDeferred<Unit>? = null

    private val callback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) {
            if (newState == BluetoothProfile.STATE_CONNECTED && status == BluetoothGatt.GATT_SUCCESS) {
                g.discoverServices()
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                val established = isConnected
                isConnected = false
                connectWait?.completeExceptionally(IllegalStateException("BLE disconnected (status=$status)"))
                if (established && !closing) _linkDrops.tryEmit(Unit)
            }
        }

        override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) {
                connectWait?.completeExceptionally(IllegalStateException("Service discovery failed: $status"))
                return
            }
            val channel = BleSerialProfile.find(g)
            if (channel == null) {
                connectWait?.completeExceptionally(
                    IllegalStateException("No serial notify+write characteristics found on ${device.address}"),
                )
                return
            }
            tx = channel.tx
            writeType = if (channel.tx.properties and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE != 0) {
                BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
            } else {
                BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
            }
            enableNotifications(g, channel.rx)
        }

        override fun onDescriptorWrite(g: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int) {
            if (descriptor.uuid == BleSerialProfile.CCCD) {
                if (status == BluetoothGatt.GATT_SUCCESS) {
                    // Ask for a larger MTU; connect even if the MTU callback never arrives.
                    isConnected = true
                    connectWait?.complete(Unit)
                    g.requestMtu(185)
                } else {
                    connectWait?.completeExceptionally(IllegalStateException("Failed to enable notifications"))
                }
            }
        }

        override fun onMtuChanged(g: BluetoothGatt, newMtu: Int, status: Int) {
            if (status == BluetoothGatt.GATT_SUCCESS) mtu = newMtu
        }

        @Deprecated("Deprecated in API 33")
        override fun onCharacteristicChanged(g: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
            val value = characteristic.value ?: return
            _incoming.tryEmit(value.copyOf())
        }

        override fun onCharacteristicChanged(
            g: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray,
        ) {
            _incoming.tryEmit(value.copyOf())
        }

        override fun onCharacteristicWrite(
            g: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int,
        ) {
            if (status == BluetoothGatt.GATT_SUCCESS) writeWait?.complete(Unit)
            else writeWait?.completeExceptionally(IllegalStateException("GATT write failed: $status"))
        }
    }

    @SuppressLint("MissingPermission")
    override suspend fun connect() {
        disconnect()
        closing = false
        val waiter = CompletableDeferred<Unit>()
        connectWait = waiter
        val manager = context.getSystemService(BluetoothManager::class.java)
        val adapter = manager?.adapter ?: error("Bluetooth adapter unavailable")
        if (!adapter.isEnabled) error("Bluetooth is off")

        gatt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            device.connectGatt(context, false, callback, BluetoothDevice.TRANSPORT_LE)
        } else {
            device.connectGatt(context, false, callback)
        }
        try {
            withIoTimeout(15_000, "BLE connect timed out for ${device.address}") { waiter.await() }
        } catch (t: Throwable) {
            disconnect()
            throw t
        }
    }

    @SuppressLint("MissingPermission")
    override suspend fun disconnect() {
        closing = true
        isConnected = false
        try {
            gatt?.disconnect()
            gatt?.close()
        } catch (_: Exception) {
        }
        gatt = null
        tx = null
    }

    @SuppressLint("MissingPermission")
    override suspend fun write(data: ByteArray) {
        val g = gatt ?: error("BLE not connected")
        val characteristic = tx ?: error("TX characteristic missing")
        val chunkSize = (mtu - 3).coerceAtLeast(20)
        writeMutex.withLock {
            var offset = 0
            while (offset < data.size) {
                val end = (offset + chunkSize).coerceAtMost(data.size)
                val chunk = data.copyOfRange(offset, end)
                val waiter = CompletableDeferred<Unit>()
                writeWait = waiter
                val ok = writeChunk(g, characteristic, chunk)
                if (!ok) error("GATT writeCharacteristic returned false")
                withIoTimeout(3_000, "BLE write timed out") { waiter.await() }
                offset = end
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun enableNotifications(g: BluetoothGatt, rx: BluetoothGattCharacteristic) {
        g.setCharacteristicNotification(rx, true)
        val cccd = rx.getDescriptor(BleSerialProfile.CCCD)
        if (cccd == null) {
            connectWait?.completeExceptionally(IllegalStateException("RX characteristic has no CCCD descriptor"))
            return
        }
        val enable = if (rx.properties and BluetoothGattCharacteristic.PROPERTY_INDICATE != 0 &&
            rx.properties and BluetoothGattCharacteristic.PROPERTY_NOTIFY == 0
        ) {
            BluetoothGattDescriptor.ENABLE_INDICATION_VALUE
        } else {
            BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            g.writeDescriptor(cccd, enable)
        } else {
            @Suppress("DEPRECATION")
            cccd.value = enable
            @Suppress("DEPRECATION")
            g.writeDescriptor(cccd)
        }
    }

    @SuppressLint("MissingPermission")
    private fun writeChunk(
        g: BluetoothGatt,
        characteristic: BluetoothGattCharacteristic,
        chunk: ByteArray,
    ): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            g.writeCharacteristic(characteristic, chunk, writeType) == BluetoothGatt.GATT_SUCCESS
        } else {
            @Suppress("DEPRECATION")
            characteristic.writeType = writeType
            @Suppress("DEPRECATION")
            characteristic.value = chunk
            @Suppress("DEPRECATION")
            g.writeCharacteristic(characteristic)
        }
    }
}

@SuppressLint("MissingPermission")
internal fun BluetoothDevice.safeName(): String = try {
    name ?: address
} catch (_: SecurityException) {
    address
}

internal fun uuidEquals(a: UUID, short: String): Boolean =
    a == BleSerialProfile.uuid16(short)
