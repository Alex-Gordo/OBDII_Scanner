package dev.is300h.obd.connection

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import java.io.IOException
import java.util.UUID
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

/** Tries each kind of socket in turn. Cancelling closes the one that is still connecting. */
internal suspend fun openSppSocket(device: BluetoothDevice): BluetoothSocket = suspendCancellableCoroutine { cont ->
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

/** A running scan slows the connection down, so stop it first. */
@SuppressLint("MissingPermission")
internal fun cancelDiscovery(context: Context) {
    try {
        context.getSystemService(BluetoothManager::class.java)?.adapter?.cancelDiscovery()
    } catch (_: Exception) {
    }
}
