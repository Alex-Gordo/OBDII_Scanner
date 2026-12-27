package dev.is300h.obd.connection

import java.io.Closeable
import java.io.IOException

/**
 * Try each way to open a connection and return the first that works.
 *
 * [cancelled] is checked before and after every attempt. An open call blocks and
 * cannot be interrupted, so it can succeed after the caller gave up. Such a
 * connection has no owner, would hold the adapter, and is closed here.
 *
 * [onAttempt] gets the connection being opened, so a cancel can close it.
 */
internal fun <T : Closeable> openFirst(
    attempts: List<() -> T>,
    open: (T) -> Unit,
    cancelled: () -> Boolean,
    onAttempt: (T) -> Unit,
): T {
    var last: Exception? = null
    for (create in attempts) {
        if (cancelled()) break
        var candidate: T? = null
        try {
            candidate = create()
            onAttempt(candidate)
            // A cancel before onAttempt had nothing to close, so do not start the blocking call.
            if (!cancelled()) open(candidate)
            if (!cancelled()) return candidate
            closeQuietly(candidate)
        } catch (e: Exception) {
            closeQuietly(candidate)
            last = e
        }
    }
    throw IOException(if (cancelled()) "Connect cancelled" else "No connection method worked", last)
}

internal fun closeQuietly(connection: Closeable?) {
    try {
        connection?.close()
    } catch (_: IOException) {
    }
}
