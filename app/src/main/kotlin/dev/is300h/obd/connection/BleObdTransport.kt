package dev.is300h.obd.connection

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothManager
import android.content.Context
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Bluetooth LE transport for ELM327 adapters that expose a serial GATT service.
 *
 * Sequence:
 *  1. connectGatt (TRANSPORT_LE)
 *  2. discoverServices
 *  3. [BleSerialProfile.find] RX notify + TX write
 *  4. enable notifications via CCCD
 *  5. optional MTU request so ELM replies are less likely to fragment.
 *     [connect] waits for the answer, so it cannot overlap the first write
 *  6. ask for a fast link. The default one makes every command wait longer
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

    private val link = BleGattLink(
        address = device.address,
        onBytes = { _incoming.tryEmit(it) },
        onDrop = { _linkDrops.tryEmit(Unit) },
    )
    override val isConnected: Boolean get() = link.isConnected

    private var gatt: BluetoothGatt? = null
    private val writeMutex = Mutex()

    /** Android often fails the first attempt with a general error, mostly right after a scan. So there is a second one. */
    override suspend fun connect() {
        try {
            connectOnce()
        } catch (_: LinkNotMade) {
            delay(RETRY_AFTER_MS)
            connectOnce()
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun connectOnce() {
        disconnect()
        val waiter = link.prepare()
        val manager = context.getSystemService(BluetoothManager::class.java)
        val adapter = manager?.adapter ?: error("Bluetooth adapter unavailable")
        if (!adapter.isEnabled) error("Bluetooth is off")
        gatt = device.connectGatt(context, false, link, BluetoothDevice.TRANSPORT_LE)
        try {
            withIoTimeout(15_000, "BLE connect timed out for ${device.address}") { waiter.await() }
            // Some adapters never answer. The default size still works, so go on without it.
            withTimeoutOrNull(2_000) { link.mtuWait.await() }
            check(isConnected) { "BLE disconnected while connecting" }
            requestFastLink()
        } catch (t: Throwable) {
            disconnect()
            throw t
        }
    }

    /** Uses a little more battery. Without it the readings still come, only slower, so a refusal is no failure. */
    @SuppressLint("MissingPermission")
    override fun requestFastLink() {
        runCatching { gatt?.requestConnectionPriority(BluetoothGatt.CONNECTION_PRIORITY_HIGH) }
    }

    @SuppressLint("MissingPermission")
    override suspend fun disconnect() {
        link.closing = true
        link.isConnected = false
        runCatching {
            gatt?.disconnect()
            gatt?.close()
        }
        gatt = null
        link.tx = null
    }

    @SuppressLint("MissingPermission")
    override suspend fun write(data: ByteArray) {
        val g = gatt ?: error("BLE not connected")
        val characteristic = link.tx ?: error("TX characteristic missing")
        val chunkSize = (link.mtu - 3).coerceAtLeast(20)
        writeMutex.withLock {
            var offset = 0
            while (offset < data.size) {
                val end = (offset + chunkSize).coerceAtMost(data.size)
                val waiter = CompletableDeferred<Unit>()
                link.writeWait = waiter
                if (!g.writeChunk(characteristic, data.copyOfRange(offset, end), link.writeType)) error("GATT writeCharacteristic returned false")
                withIoTimeout(3_000, "BLE write timed out") { waiter.await() }
                offset = end
            }
        }
    }

    private companion object {
        const val RETRY_AFTER_MS = 600L
    }
}
