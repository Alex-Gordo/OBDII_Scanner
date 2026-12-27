package dev.is300h.obd.connection

import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.content.Context
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.withContext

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

    override suspend fun connect() {
        disconnect()
        closing = false
        cancelDiscovery(context)
        val sock = withIoTimeout(CONNECT_TIMEOUT_MS, "Classic SPP connect timed out for ${device.address}") {
            openSppSocket(device)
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

    private companion object {
        const val CONNECT_TIMEOUT_MS = 12_000L
    }
}
