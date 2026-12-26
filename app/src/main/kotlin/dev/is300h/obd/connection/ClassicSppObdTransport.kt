package dev.is300h.obd.connection

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.UUID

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
    private val device: BluetoothDevice,
    override val displayName: String = device.safeName(),
) : ObdTransport {

    override val id: String = "spp:${device.address}"
    override val kind: TransportKind = TransportKind.CLASSIC_SPP

    private val _incoming = MutableSharedFlow<ByteArray>(extraBufferCapacity = 64)
    override val incoming: Flow<ByteArray> = _incoming

    @Volatile
    override var isConnected: Boolean = false
        private set

    private var socket: BluetoothSocket? = null
    private var reader: Thread? = null

    @SuppressLint("MissingPermission")
    override suspend fun connect() = withContext(Dispatchers.IO) {
        disconnect()
        val sock = openSocket(device)
        socket = sock
        isConnected = true
        reader = Thread({ readLoop(sock) }, "obd-spp-reader").also { it.start() }
    }

    override suspend fun disconnect() = withContext(Dispatchers.IO) {
        isConnected = false
        try {
            socket?.close()
        } catch (_: IOException) {
        }
        socket = null
        reader = null
    }

    override suspend fun write(data: ByteArray) = withContext(Dispatchers.IO) {
        val out = socket?.outputStream ?: error("SPP not connected")
        out.write(data)
        out.flush()
    }

    @SuppressLint("MissingPermission")
    private fun openSocket(device: BluetoothDevice): BluetoothSocket {
        val attempts = listOf(
            { device.createRfcommSocketToServiceRecord(SPP_UUID) },
            { device.createInsecureRfcommSocketToServiceRecord(SPP_UUID) },
            {
                val m = device.javaClass.getMethod("createRfcommSocket", Int::class.javaPrimitiveType)
                m.invoke(device, 1) as BluetoothSocket
            },
        )
        var last: Exception? = null
        for (factory in attempts) {
            try {
                val sock = factory()
                sock.connect()
                return sock
            } catch (e: Exception) {
                last = e
            }
        }
        throw IOException("Classic SPP connect failed for ${device.address}", last)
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
            isConnected = false
        }
    }

    companion object {
        val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    }
}
