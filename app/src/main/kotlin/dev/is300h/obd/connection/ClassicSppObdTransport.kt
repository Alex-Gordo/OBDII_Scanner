package dev.is300h.obd.connection

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.UUID
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.resumeWithException

/**
 * Bluetooth Classic Serial Port Profile transport.
 *
 * Veepeak OBDCheck BLE+ supports Classic SPP on Android. Pair in system settings
 * first (PIN is usually 1234). The well-known SPP UUID is
 * 00001101-0000-1000-8000-00805F9B34FB.
 *
 * Some clones fail the secure UUID lookup; we fall back to an insecure socket
 * and finally to reflection on channel 1, which is a common ELM327 workaround.
 */
class ClassicSppObdTransport(
    private val context: Context,
    private val device: BluetoothDevice,
    override val displayName: String = device.safeName(),
) : ObdTransport {

    override val id: String = "spp:${device.address}"
    override val kind: TransportKind = TransportKind.CLASSIC_SPP

    private val _incoming = MutableSharedFlow<ByteArray>(extraBufferCapacity = 64)
    override val incoming: Flow<ByteArray> = _incoming

    private val _linkDrops = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    override val linkDrops: Flow<Unit> = _linkDrops

    @Volatile
    override var isConnected: Boolean = false
        private set

    @Volatile
    private var closing = false

    @Volatile
    private var socket: BluetoothSocket? = null

    private var reader: Thread? = null

    @SuppressLint("MissingPermission")
    override suspend fun connect() {
        disconnect()
        closing = false
        cancelDiscovery()
        val sock = withIoTimeout(CONNECT_TIMEOUT_MS, "Classic SPP connect timed out for ${device.address}") {
            connectCancellable()
        }
        socket = sock
        isConnected = true
        reader = Thread({ readLoop(sock) }, "obd-spp-reader").also { it.start() }
    }

    override suspend fun disconnect() = withContext(Dispatchers.IO) {
        closing = true
        isConnected = false
        closeQuietly(socket)
        socket = null
        reader = null
    }

    override suspend fun write(data: ByteArray) = withContext(Dispatchers.IO) {
        val out = socket?.outputStream ?: error("SPP not connected")
        out.write(data)
        out.flush()
    }

    private suspend fun connectCancellable(): BluetoothSocket = suspendCancellableCoroutine { cont ->
        val attempt = AtomicReference<BluetoothSocket?>()
        // Closing the socket is the only way to stop a blocked connect().
        cont.invokeOnCancellation { closeQuietly(attempt.get()) }
        Thread({
            try {
                val sock = openFirst(
                    attempts = socketFactories(device),
                    open = { it.connect() },
                    cancelled = { !cont.isActive },
                    onAttempt = { attempt.set(it) },
                )
                // If the caller gave up in the meantime, the socket has no owner.
                cont.resume(sock) { _, unused, _ -> closeQuietly(unused) }
            } catch (e: Exception) {
                if (cont.isActive) {
                    cont.resumeWithException(IOException("Classic SPP connect failed for ${device.address}", e))
                }
            }
        }, "obd-spp-connect").start()
    }

    @SuppressLint("MissingPermission")
    private fun socketFactories(device: BluetoothDevice): List<() -> BluetoothSocket> =
        listOf(
            { device.createRfcommSocketToServiceRecord(SPP_UUID) },
            { device.createInsecureRfcommSocketToServiceRecord(SPP_UUID) },
            {
                val m = device.javaClass.getMethod("createRfcommSocket", Int::class.javaPrimitiveType)
                m.invoke(device, 1) as BluetoothSocket
            },
        )

    private fun readLoop(sock: BluetoothSocket) {
        val buf = ByteArray(1024)
        val input = sock.inputStream
        try {
            while (isConnected) {
                val n = input.read(buf)
                if (n <= 0) break
                _incoming.tryEmit(buf.copyOf(n))
            }
        } catch (_: IOException) {
            // Socket closed or adapter unplugged.
        } finally {
            val dropped = !closing && isConnected
            isConnected = false
            if (dropped) _linkDrops.tryEmit(Unit)
        }
    }

    @SuppressLint("MissingPermission")
    private fun cancelDiscovery() {
        try {
            context.getSystemService(BluetoothManager::class.java)?.adapter?.cancelDiscovery()
        } catch (_: SecurityException) {
        } catch (_: Exception) {
        }
    }

    companion object {
        val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
        private const val CONNECT_TIMEOUT_MS = 12_000L
    }
}
